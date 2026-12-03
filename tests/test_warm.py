"""Tests for scripts/sandbox.py (the warm sandbox) and its hooks in validate.py / loop.py.
A fake `docker` executable logs every call and runs `exec` jobs locally, so the real job
script, tar streaming, inner_run.sh and output parser all execute. The process-killing
cleanup is tested for real inside an isolated PID namespace (skipped if unshare is not allowed)."""
import os as _os; _os.environ.setdefault("COBOL_MOD_TIMEOUT_SCALE", "6")
import contextlib, io, json, os, stat, subprocess, sys, tarfile, tempfile, time
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
import gen_cases, generate, loop, sandbox, validate

COBOL = ROOT / "samples/cobol/BonusCalc.cbl"
SEED = ROOT / "samples/cobol/golden_outputs.json"
GOOD = ROOT / "samples/java/BonusCalc_v2_fixed.java"
BUGGY = ROOT / "samples/java/BonusCalc_v1_buggy.java"
results, FAILED = [], []
def check(name, ok, extra=""):
    print(("PASS" if ok else "FAIL"), name, extra); results.append(bool(ok))
    if not ok: FAILED.append(name)

FAKE = r'''#!/usr/bin/env bash
echo "$*" >> "$FAKE_DOCKER_LOG"
state="$FAKE_DOCKER_STATE"
case "$1" in
  run) if [ -n "$FAKE_DOCKER_RUN_FAIL" ]; then echo "boom: cannot start" >&2; exit 125; fi
       touch "$state/running"; echo fakeid; exit 0 ;;
  inspect) if [ -f "$state/running" ]; then echo true; else echo false; fi; exit 0 ;;
  rm) rm -f "$state/running"; exit 0 ;;
  exec)
    shift; envs=()
    while true; do
      case "$1" in
        -i) shift ;;
        -e) envs+=("$2"); shift 2 ;;
        -u) shift 2 ;;
        *) break ;;
      esac
    done
    shift   # container name
    if [[ "$*" == *"__cleanup__"* ]]; then rm -rf /tmp/job.* 2>/dev/null; exit 0; fi
    if [ -n "$FAKE_DOCKER_SLEEP" ]; then sleep "$FAKE_DOCKER_SLEEP"; fi
    exec env "${envs[@]}" "$@" ;;
esac
'''
tmp = Path(tempfile.mkdtemp())
(tmp / "bin").mkdir(); (tmp / "state").mkdir()
fake = tmp / "bin" / "docker"; fake.write_text(FAKE); fake.chmod(fake.stat().st_mode | stat.S_IEXEC)
LOG = tmp / "docker.log"
os.environ.update(PATH=f"{tmp / 'bin'}:{os.environ['PATH']}", FAKE_DOCKER_LOG=str(LOG), FAKE_DOCKER_STATE=str(tmp / "state"))
for k in ("FAKE_DOCKER_SLEEP", "FAKE_DOCKER_RUN_FAIL"): os.environ.pop(k, None)
def log_lines(prefix): return [l for l in LOG.read_text().splitlines() if l.startswith(prefix)] if LOG.exists() else []
def reset():
    LOG.write_text(""); (tmp / "state" / "running").unlink(missing_ok=True)

# 1. the tar a job ships in
tar_bytes = sandbox.build_job_tar(GOOD, ["1.00 00", "2.00 01"])
with tarfile.open(fileobj=io.BytesIO(tar_bytes)) as tf:
    names = sorted(tf.getnames()); inputs_txt = tf.extractfile("inputs.txt").read().decode()
    owners = {(m.uid, m.gid) for m in tf.getmembers()}
check("job tar holds source, inputs and inner script", names == ["BonusCalc_v2_fixed.java", "inner_run.sh", "inputs.txt"], str(names))
check("inputs are one per line", inputs_txt == "1.00 00\n2.00 01\n")
check("files are owned by the sandbox user (uid 100 / gid 101)", owners == {(100, 101)})

# 2. container flags: same lockdown as the cold path, and NO host mounts
reset(); ws = sandbox.WarmSandbox(); ws.start()
run_line = log_lines("run ")[0]
want = ["--network=none", "--memory=512m", "--cpus=1", "--read-only", "--cap-drop=ALL",
        "--security-opt=no-new-privileges", "--pids-limit=256", "--tmpfs /tmp", "-u sandbox", "--rm", "-d "]
missing = [f for f in want if f not in run_line]
check("warm container has every lockdown flag" + (f" (missing {missing})" if missing else ""), not missing)
check("warm container mounts NO host directories", " -v " not in run_line and "--volume" not in run_line and "--mount" not in run_line)

# 3. end to end through the real validator in Docker mode (fake docker, real scripts)
reset(); ws = sandbox.WarmSandbox(); validate.set_warm_sandbox(ws)
good = validate.validate(GOOD, SEED, use_docker=True)
bad = validate.validate(BUGGY, SEED, use_docker=True)
check("warm: correct Java passes 5/5 golden cases", good.all_passed and good.pass_count == 5, f"{good.pass_count}/5 {good.compile_error[:100]}")
check("warm: buggy Java fails exactly the 2 senior cases", bad.pass_count == 3 and not bad.infra_error)
check("warm: two validations used ONE container start", len(log_lines("run ")) == 1, str(len(log_lines("run "))))
check("warm: each job was followed by a cleanup", len(log_lines("exec -i")) == 2 and len(log_lines("exec cobolmod-warm")) >= 2)
check("warm: nothing left behind in /tmp", not list(Path("/tmp").glob("job.*")))

# 4. a genuine compile error is a compile failure, not a sandbox problem
broken = tmp / "Broken.java"; broken.write_text("public class Broken { nope }")
r = validate.validate(broken, SEED, use_docker=True)
check("warm: syntax error reported as a real compile failure", (not r.compile_ok) and not r.infra_error and "error" in r.compile_error.lower())

# 5. container dies between jobs -> replaced automatically
(tmp / "state" / "running").unlink()
again = validate.validate(GOOD, SEED, use_docker=True)
check("warm: dead container is replaced and the job still passes", again.all_passed and len(log_lines("run ")) == 2)

# 6. host-side timeout: no verdict, and cleanup still runs
os.environ["FAKE_DOCKER_SLEEP"] = "4"
before = len(log_lines("exec cobolmod-warm"))
ok, err, res = validate.run_docker_batch(GOOD, ["1.00 00"], timeout=1)
os.environ.pop("FAKE_DOCKER_SLEEP")
check("warm: timeout is labeled as a sandbox problem", (not ok) and err.startswith(validate.INFRA_PREFIX))
check("warm: cleanup still runs after a timed-out job", len(log_lines("exec cobolmod-warm")) > before)

# 7. cannot start -> clear infra error, not a crash and not a test failure
reset(); validate.set_warm_sandbox(sandbox.WarmSandbox()); os.environ["FAKE_DOCKER_RUN_FAIL"] = "1"
r = validate.validate(GOOD, SEED, use_docker=True)
os.environ.pop("FAKE_DOCKER_RUN_FAIL")
check("warm: failure to start -> infra_error with docker's message",
      r.infra_error.startswith(validate.INFRA_PREFIX) and "docker run failed" in r.infra_error and "boom" in r.infra_error)
validate.set_warm_sandbox(None)

# 8. the cleanup script really kills strays and wipes job dirs (isolated PID namespace)
probe = r'''
sleep 300 &
nohup sleep 300 >/dev/null 2>&1 &
(setsid sleep 300 >/dev/null 2>&1 &)
mkdir -p /tmp/job.pidns_probe && touch /tmp/job.pidns_probe/f
sleep 1
b=$(grep -l '^sleep$' /proc/[0-9]*/comm 2>/dev/null | wc -l)
sh -c "$CLEAN"; rc=$?
sleep 0.5
a=$(grep -l '^sleep$' /proc/[0-9]*/comm 2>/dev/null | wc -l)
if [ -e /tmp/job.pidns_probe ]; then d=present; else d=gone; fi
echo "rc=$rc before=$b after=$a jobdir=$d init_alive=yes"
'''
p = subprocess.run(["unshare", "--fork", "--pid", "--mount-proc", "sh", "-c", probe],
                   env={**os.environ, "CLEAN": sandbox.CLEANUP_SCRIPT}, capture_output=True, text=True, timeout=60)
if p.returncode != 0 and "ermitted" in p.stderr + p.stdout:
    check("cleanup script kills strays (SKIPPED: unshare not permitted here)", True)
else:
    check("cleanup script kills background, nohup and setsid strays and wipes job dirs; PID 1 survives",
          "rc=0 before=3 after=0 jobdir=gone init_alive=yes" in p.stdout, p.stdout.strip() or p.stderr.strip())

# 9. the loop CLI with --warm: one container for the whole run, removed at the end
cands = [{"input": i, "purpose": "t"} for i in ("1.00 00", "60000.00 4", "60000.00 9", "999999.99 12", "1000000.01 12", "33333.33 03")]
dev, hold, _, _ = gen_cases.build(COBOL, SEED, cands, [], tmp)
gen_cases.write_set(tmp / "dev.json", "b", "dev", dev, "t"); gen_cases.write_set(tmp / "hold.json", "b", "holdout", hold, "t")
good_text = "```java\n" + GOOD.read_text() + "\n```"
def groq_shaped(messages, model, key, max_retries=5, max_tokens=4096, temperature=0.1):
    return {"choices": [{"finish_reason": "stop", "message": {"content": good_text}}], "usage": {"prompt_tokens": 1, "completion_tokens": 1}}
os.environ["GROQ_API_KEY"] = "gsk_TEST"; reset()
argv = ["loop.py", str(COBOL), "--dev", str(tmp / "dev.json"), "--holdout", str(tmp / "hold.json"),
        "--out-dir", str(tmp / "out"), "--warm", "--max-attempts", "2"]
buf, code = io.StringIO(), None
with mock.patch.object(sys, "argv", argv), mock.patch.object(generate, "call_groq", groq_shaped), contextlib.redirect_stdout(buf):
    try: loop.main()
    except SystemExit as e: code = e.code
check("loop --warm succeeds", code == 0 and "Outcome: success" in buf.getvalue(), f"code={code} tail={buf.getvalue()[-250:]!r}")
check("loop --warm: dev + holdout validations shared ONE container start", len(log_lines("run ")) == 1 and len(log_lines("exec -i")) == 2)
for _ in range(50):
    if log_lines("rm -f "): break
    time.sleep(0.1)
check("loop --warm: container removal was requested at the end", len(log_lines("rm -f ")) == 1)
check("loop --warm: validator is back on the cold path afterwards", validate._WARM is None)

print("\nALL PASSED" if all(results) else "\nSOMETHING FAILED: " + "; ".join(FAILED))
sys.exit(0 if all(results) else 1)
