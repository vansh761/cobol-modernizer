#!/usr/bin/env python3
"""
Warm sandbox: ONE locked-down container per loop run, reused for every validation.

Why: on a slow disk, creating and removing a container costs ~20 s each, while
`docker exec` into a running container costs ~0.1 s. The cold path
(sandbox/run_java_sandbox.sh) pays the creation/removal on EVERY validation;
this path pays it once per run.

Isolation, stated honestly:
  * Same lockdown flags as the cold path: no network, read-only root, all
    capabilities dropped, no-new-privileges, memory/CPU/PID caps, non-root user.
  * Stronger in one way: NO host directories are mounted. Each job's files
    (Java source, inputs, the inner script) stream in as a tar over stdin and
    land in a fresh directory on the container's RAM-backed /tmp.
  * Weaker in one way: consecutive jobs within ONE run share a container.
    After every job, every stray process of the sandbox user is killed and the
    job directory is wiped. A new run always gets a new container.
"""

import io
import os
import random
import subprocess
import tarfile
import time
from pathlib import Path

IMAGE = "cobol-modernizer-java-sandbox"
SANDBOX_UID, SANDBOX_GID = 100, 101   # the `sandbox` user baked into the image

# Runs inside the container for each job: fresh dir, unpack, run the inner script.
# CLASS_NAME arrives via `docker exec -e`.
JOB_SCRIPT = """\
JOB=$(mktemp -d /tmp/job.XXXXXX) || exit 97
cd "$JOB" || exit 97
tar -xof - || exit 98
mkdir work
SRC_DIR="$JOB" INPUTS_FILE="$JOB/inputs.txt" WORKDIR="$JOB/work" sh "$JOB/inner_run.sh"
"""

# Runs after every job: kill everything except PID 1 and itself, wipe job dirs.
CLEANUP_SCRIPT = """\
# __cleanup__
me=$$
for p in /proc/[0-9]*; do
  pid=${p#/proc/}
  if [ "$pid" -gt 1 ] 2>/dev/null && [ "$pid" != "$me" ]; then kill -9 "$pid" 2>/dev/null; fi
done
rm -rf /tmp/job.* 2>/dev/null
exit 0
"""


class SandboxError(Exception):
    pass


def build_job_tar(java_file: Path, inputs: list) -> bytes:
    """Everything a job needs, as one in-memory tar: source, inputs, inner script."""
    inner = (Path(__file__).parent.parent / "sandbox" / "inner_run.sh").read_bytes()
    files = ((f"{java_file.stem}.java", java_file.read_bytes()),
             ("inputs.txt", ("\n".join(inputs) + "\n").encode()),
             ("inner_run.sh", inner))
    buf, now = io.BytesIO(), int(time.time())
    with tarfile.open(fileobj=buf, mode="w") as tf:
        for name, data in files:
            ti = tarfile.TarInfo(name)
            ti.size, ti.mode, ti.mtime = len(data), 0o644, now
            ti.uid, ti.gid = SANDBOX_UID, SANDBOX_GID
            tf.addfile(ti, io.BytesIO(data))
    return buf.getvalue()


class WarmSandbox:
    def __init__(self, image: str = IMAGE):
        self.image = image
        self._base = f"cobolmod-warm-{os.getpid()}-{random.randrange(10**6):06d}"
        self._n = 0
        self.name = None
        self.started = False

    @staticmethod
    def _docker(args, **kw):
        return subprocess.run(["docker", *args], **kw)

    def start(self):
        self._n += 1
        self.name = f"{self._base}-{self._n}"
        cmd = ["run", "-d", "--rm", "--name", self.name,
               "--network=none", "--memory=512m", "--cpus=1", "--read-only",
               "--cap-drop=ALL", "--security-opt=no-new-privileges", "--pids-limit=256",
               "--tmpfs", "/tmp", "-u", "sandbox", self.image, "sleep", "14400"]
        try:
            r = self._docker(cmd, capture_output=True, text=True, timeout=180)
        except subprocess.TimeoutExpired:
            raise SandboxError("starting the warm sandbox timed out after 180s")
        except FileNotFoundError:
            raise SandboxError("docker is not installed or not on PATH")
        if r.returncode != 0:
            raise SandboxError(f"docker run failed: {r.stderr.strip()[:300]}")
        self.started = True

    def is_running(self) -> bool:
        if not self.started:
            return False
        try:
            r = self._docker(["inspect", "-f", "{{.State.Running}}", self.name],
                             capture_output=True, text=True, timeout=30)
        except (subprocess.TimeoutExpired, OSError):
            return False
        return r.returncode == 0 and r.stdout.strip() == "true"

    def ensure_running(self):
        if self.is_running():
            return
        if self.started:
            print("  [warm sandbox] container is gone; starting a new one", flush=True)
            self._discard()
        else:
            print("  [warm sandbox] starting one container for this whole run "
                  "(slow once, fast after)", flush=True)
        self.start()

    def cleanup(self) -> bool:
        """Kill strays + wipe job dirs. If that can't be confirmed, discard the container."""
        try:
            r = self._docker(["exec", self.name, "sh", "-c", CLEANUP_SCRIPT],
                             capture_output=True, timeout=60)
            if r.returncode == 0:
                return True
        except (subprocess.TimeoutExpired, OSError):
            pass
        self._discard()
        return False

    def run_job(self, java_file: Path, inputs: list, timeout: int):
        """Returns (stdout, stderr, status); status is 'ok' or 'timeout'."""
        self.ensure_running()
        payload = build_job_tar(java_file, inputs)
        cmd = ["exec", "-i", "-e", f"CLASS_NAME={java_file.stem}", self.name, "sh", "-c", JOB_SCRIPT]
        try:
            r = self._docker(cmd, input=payload, capture_output=True, timeout=timeout)
            out = r.stdout.decode("utf-8", "replace")
            err = r.stderr.decode("utf-8", "replace")
            status = "ok"
        except subprocess.TimeoutExpired:
            out, err, status = "", "", "timeout"
        finally:
            self.cleanup()
        return out, err, status

    def _discard(self):
        if self.name:
            subprocess.Popen(["docker", "rm", "-f", self.name], stdout=subprocess.DEVNULL,
                             stderr=subprocess.DEVNULL, start_new_session=True)
        self.started = False

    def close(self, wait: bool = False):
        if not self.started:
            return
        self.started = False
        if wait:
            self._docker(["rm", "-f", self.name], capture_output=True, timeout=180)
        else:   # removal takes ~20 s on a slow disk; don't make the user wait for it
            subprocess.Popen(["docker", "rm", "-f", self.name], stdout=subprocess.DEVNULL,
                             stderr=subprocess.DEVNULL, start_new_session=True)
            print("  [warm sandbox] removing the container in the background", flush=True)

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        self.close()
        return False
