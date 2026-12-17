"""Tests for scripts/benchmark.py. Three tiny stand-in programs, a scripted LLM, real COBOL and javac:
  ProgA: LLM gets it right        -> success on the first attempt
  ProgB: LLM never gets it right  -> exhausted, no held-out score
  ProgC: LLM call fails (413)     -> llm_error, must be retried (not counted as a failure) on the next invocation"""
import os as _os; _os.environ.setdefault("COBOL_MOD_TIMEOUT_SCALE", "6")
import contextlib, io, json, os, shutil, sys, tempfile
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
import benchmark, generate

COBOL = ROOT / "samples/cobol/BonusCalc.cbl"
SEED = ROOT / "samples/cobol/golden_outputs.json"
GOOD = (ROOT / "samples/java/BonusCalc_v2_fixed.java").read_text()
BUGGY = (ROOT / "samples/java/BonusCalc_v1_buggy.java").read_text()
results, FAILED = [], []
def check(name, ok, extra=""):
    print(("PASS" if ok else "FAIL"), name, extra); results.append(bool(ok))
    if not ok: FAILED.append(name)

tmp = Path(tempfile.mkdtemp())
for n in ("ProgA", "ProgB", "ProgC"):
    (tmp / "src" / n).mkdir(parents=True); shutil.copy(COBOL, tmp / "src" / n / f"{n}.cbl")
cands = tmp / "cands.json"
cands.write_text(json.dumps([{"input": i, "purpose": "t"} for i in ("60000.00 4", "999999.99 12", "1000000.01 12", "33333.33 03")]))
manifest = {"programs": [
    {"name": n, "cobol": str(tmp / "src" / n / f"{n}.cbl"), "seed": str(SEED), "candidates": str(cands),
     "difficulty": d, "features": ["f1", "f2"], "shape": "strict"} for n, d in (("ProgA", "easy"), ("ProgB", "medium"), ("ProgC", "hard"))]}
(tmp / "manifest.json").write_text(json.dumps(manifest))
OUT = tmp / "out"

calls, state = [], {"c_fails": True}
def fake_call_groq(messages, model, key, max_retries=5, max_tokens=4096, temperature=0.1):
    text = " ".join(m["content"] for m in messages)
    prog = next((p for p in ("ProgA", "ProgB", "ProgC") if f"{p}_loop_a" in text), None)
    calls.append(prog)
    if prog == "ProgC" and state["c_fails"]:
        sys.exit("Groq API error 413: too big")
    java = BUGGY if prog == "ProgB" else GOOD
    return {"choices": [{"finish_reason": "stop", "message": {"content": "```java\n" + java + "\n```"}}],
            "usage": {"prompt_tokens": 100, "completion_tokens": 50}}

os.environ["GROQ_API_KEY"] = "gsk_TEST"
def bench(*extra):
    argv = ["benchmark.py", "--manifest", str(tmp / "manifest.json"), "--out-dir", str(OUT), "--local",
            "--max-attempts", "2"] + list(extra)
    buf, code = io.StringIO(), None
    with mock.patch.object(sys, "argv", argv), mock.patch.object(generate, "call_groq", fake_call_groq), contextlib.redirect_stdout(buf):
        try: benchmark.main()
        except SystemExit as e: code = e.code
    return buf.getvalue(), code
def rows(): return json.loads((OUT / "results.json").read_text())
def row(name, run=1): return next((r for r in rows() if r["program"] == name and r["run"] == run), None)

# ---- first invocation
out, _ = bench()
a, b, c = row("ProgA"), row("ProgB"), row("ProgC")
check("A: success on the first attempt, held-out fully passed",
      a["outcome"] == "success" and a["first_try_success"] and a["attempts_used"] == 1 and a["holdout"][0] == a["holdout"][1] > 0, str(a))
check("B: exhausted after max attempts, no held-out score", b["outcome"] == "exhausted" and b["attempts_used"] == 2 and b["holdout"] is None)
check("B: records what the last attempt got wrong", b["last_failure"] and b["last_failure"]["expected"] != b["last_failure"]["actual"])
check("C: LLM failure recorded as llm_error with the message", c["outcome"] == "llm_error" and "413" in (c["error"] or ""))
check("test cases were built from the real COBOL for every program", all((OUT / n / "golden_dev.json").exists() and (OUT / n / "golden_holdout.json").exists() for n in ("ProgA", "ProgB", "ProgC")))
check("case counts recorded", a["cases_dev"] and a["cases_holdout"] and a["cases_dev"] + a["cases_holdout"] >= 8)
md = (OUT / "RESULTS.md").read_text()
check("report lists every program", all(n in md for n in ("ProgA", "ProgB", "ProgC")))
check("report counts only verdicts: first-try 1 of 2, one exhausted", "**1 of 2**" in md and "Failed, out of attempts: **1**" in md)
check("report keeps errors out of the failure count and lists them separately", "Runs that errored" in md and "413" in md and "ProgC" in md.split("Runs that errored")[1])
check("report explains the failure with expected vs actual", "What went wrong" in md and "expected:" in md)

# ---- second invocation: verdicts are kept (no LLM calls for A/B), the errored run is retried
calls.clear(); state["c_fails"] = False
bench()
check("resume: no LLM calls for programs that already have a verdict", "ProgA" not in calls and "ProgB" not in calls, str(calls))
check("resume: the errored program was retried and now succeeds", row("ProgC")["outcome"] == "success" and "ProgC" in calls)
check("resume: the retried run REPLACED its row (no duplicates)", len(rows()) == 3 and len([r for r in rows() if r["program"] == "ProgC"]) == 1)
check("resume: earlier verdicts untouched", row("ProgA")["outcome"] == "success" and row("ProgB")["outcome"] == "exhausted")

# ---- --only / --force / --repeat / --report-only / unknown name
calls.clear(); bench("--only", "ProgB", "--force")
check("--only --force reruns just that program", set(calls) == {"ProgB"} and len(calls) >= 1, str(set(calls)))
calls.clear(); bench("--only", "ProgA", "--repeat", "2")
check("--repeat adds only the missing run", row("ProgA", 2) is not None and len([r for r in rows() if r["program"] == "ProgA"]) == 2 and calls.count("ProgA") == 1, str(calls))
check("report distinguishes runs of the same program", "ProgA (run 1)" in (OUT / "RESULTS.md").read_text())
calls.clear(); (OUT / "RESULTS.md").unlink(); bench("--report-only")
check("--report-only rebuilds the report without touching the LLM", (OUT / "RESULTS.md").exists() and calls == [])
_, code = bench("--only", "Nope")
check("unknown program name is rejected clearly", isinstance(code, str) and "Not in the manifest" in code, str(code))

# ---- missing key fails early with a clear message
with mock.patch.dict(os.environ, {"GROQ_API_KEY": ""}):
    _, code = bench("--only", "ProgA", "--force")
check("missing GROQ_API_KEY fails early and clearly", isinstance(code, str) and "GROQ_API_KEY" in code, str(code))

print("\nALL PASSED" if all(results) else "\nSOMETHING FAILED: " + "; ".join(FAILED))
sys.exit(0 if all(results) else 1)
