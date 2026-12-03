"""Tests for scripts/loop.py. Real LangGraph, real GnuCOBOL (golden sets are built
from the actual legacy binary), real validator + javac. Only the LLM is scripted."""
import os as _os; _os.environ.setdefault("COBOL_MOD_TIMEOUT_SCALE", "6")  # slow machines: host Java may need >10s
import json, sys, tempfile
from pathlib import Path

ROOT = Path(__file__).parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
import gen_cases, loop, validate

COBOL = ROOT / "samples/cobol/BonusCalc.cbl"
SEED = ROOT / "samples/cobol/golden_outputs.json"
GOOD = (ROOT / "samples/java/BonusCalc_v2_fixed.java").read_text()
# the exact flaw gpt-oss-120b made in the real attempt 1: a space added to each label literal
BUGGY = GOOD.replace('"SALARY="', '"SALARY= "').replace('"BONUS="', '"BONUS= "').replace('"TOTAL="', '"TOTAL= "')
BROKEN = "public class Broken { this is not valid java }"
results, FAILED = [], []
def check(name, ok, extra=""):
    print(("PASS" if ok else "FAIL"), name, extra); results.append(bool(ok))
    if not ok: FAILED.append(name)
def fenced(code): return "Here you go:\n```java\n" + code + "\n```"

cands = [{"input": i, "purpose": "t"} for i in (
    "1.00 00", "60000.00 1", "60000.00 2", "60000.00 4", "60000.00 5", "60000.00 9", "60000.00 10",
    "999999.99 12", "1000000.00 12", "1000000.01 12", "33333.33 03", "12345.67 01", "55555.55 07",
    "100 05", "2500000.00 20", "7500.50 14", "800000.00 11")]

def cheat_java(cases):
    arms = "\n".join('            case "%s": return "%s";' % (c["input"], c["expected_stdout"].replace("\n", "\\n")) for c in cases)
    return ("import java.util.Scanner;\npublic class Cheat {\n  static String exp(String in) {\n    switch (in) {\n"
            + arms + "\n      default: return \"UNKNOWN\";\n    }\n  }\n"
            "  public static void main(String[] a) {\n"
            "    String line = new Scanner(System.in).nextLine().trim().replaceAll(\"\\\\s+\", \" \");\n"
            "    System.out.println(exp(line));\n  }\n}\n")

tmp = Path(tempfile.mkdtemp())
dev, hold, _, _ = gen_cases.build(COBOL, SEED, cands, [], tmp)
gen_cases.write_set(tmp / "dev.json", "BonusCalc.cbl", "dev", dev, "t")
gen_cases.write_set(tmp / "hold.json", "BonusCalc.cbl", "holdout", hold, "t")
cobol_text = COBOL.read_text()
host_check = lambda p, g: validate.validate(p, g, use_docker=False)

def scenario(name, script, max_attempts=4, check=None, start_java=None):
    calls, temps, state = [], [], {"i": 0}
    def llm(messages, temperature):
        calls.append(messages); temps.append(temperature)
        text = script[min(state["i"], len(script) - 1)]; state["i"] += 1
        return {"text": text, "usage": {"prompt_tokens": 100, "completion_tokens": 50}, "latency": 0.1, "finish_reason": "stop"}
    out = tmp / name; 
    d = loop.Deps(cobol_text, "BonusCalc", out, tmp / "dev.json", tmp / "hold.json", max_attempts, llm, check or host_check, start_java)
    print(f"--- scenario: {name}")
    return loop.run_loop(d, "fake-model"), calls, temps, json.loads((out / "BonusCalc_loop_trace.json").read_text()), out

# unit checks (fast)
check("diff_hint marks the first differing column",
      "line 1, column 9" in loop.diff_hint("SALARY= 999999.99", "SALARY=  999999.99") and "^" in loop.diff_hint("a b", "a  b"))
check("diff_hint reports line-count mismatch", "3 output lines but your program printed 2" in loop.diff_hint("a\nb\nc", "a\nb"))
check("detect_hardcoding flags a dev input in the source", loop.detect_hardcoding(cheat_java(dev), dev) != [] and loop.detect_hardcoding(GOOD, dev) == [])

# A: attempt 1 has the extra-space bug, attempt 2 fixes it after seeing the diff
final, calls, temps, trace, out = scenario("recover", [fenced(BUGGY), fenced(GOOD)])
h = trace["attempts"]
check("A: ends in success after exactly 2 attempts", final["status"] == "success" and trace["attempts_used"] == 2)
check("A: attempt 1 compiled but passed 0 dev cases", h[0]["compile_ok"] and h[0]["dev_passed"] == 0 and h[0]["dev_total"] == len(dev))
check("A: attempt 2 passed every dev case", h[1]["dev_all_passed"])
check("A: holdout scored once and fully passed", trace["holdout"]["passed"] == trace["holdout"]["total"] == len(hold))
check("A: repair prompt shows real COBOL output and the first difference",
      "Real COBOL output" in calls[1][1]["content"] and "first difference is on output line 1" in calls[1][1]["content"])
check("A: repair prompt includes the previous code", '"SALARY= "' in calls[1][1]["content"])
check("A: temperature rises on retry (0.1 then 0.25)", temps == [0.1, 0.25])
check("A: attempt files written with matching class names",
      "public class BonusCalc_loop_a2" in (out / "BonusCalc_loop_a2.java").read_text())
check("A: trace has token totals", trace["tokens_total"] == 300)

# holdout isolation: nothing exclusive to the holdout set may reach the model
dev_in = {c["input"] for c in dev}; dev_lines = {" ".join(l.split()) for c in dev for l in c["expected_stdout"].splitlines()}
excl_in = [c["input"] for c in hold if c["input"] not in dev_in]
excl_lines = [" ".join(l.split()) for c in hold for l in c["expected_stdout"].splitlines() if " ".join(l.split()) not in dev_lines]
blob = " ".join(" ".join(m["content"].split()) for call in calls for m in call)
leaked = [x for x in excl_in + excl_lines if x in blob]
check("A: no holdout-only input or output ever sent to the model (%d probes)" % len(excl_in + excl_lines), excl_in and not leaked, str(leaked))

# B: compile error is fed back, then fixed
final, calls, temps, trace, _ = scenario("compile", [fenced(BROKEN), fenced(GOOD)])
check("B: compile failure recovered", final["status"] == "success" and trace["attempts"][0]["compile_ok"] is False)
check("B: repair prompt carries the javac error", "did not compile" in calls[1][1]["content"] and "error" in calls[1][1]["content"].lower())

# C: model memorizes dev answers -> passes dev, caught by holdout
final, calls, temps, trace, _ = scenario("cheat", [fenced(BUGGY), fenced(cheat_java(dev))])
check("C: lookup-table 'solution' passes dev", trace["attempts"][1]["dev_all_passed"])
check("C: flagged as suspected hard-coding", trace["attempts"][1]["suspected_hardcoding"] != [])
check("C: holdout catches it -> dev_passed_holdout_failed", final["status"] == "dev_passed_holdout_failed" and trace["holdout"]["passed"] < trace["holdout"]["total"])

# D: never fixes it -> stops at the attempt limit, holdout never run
final, calls, temps, trace, _ = scenario("exhaust", [fenced(BUGGY)], max_attempts=3)
check("D: gives up after exactly max_attempts", final["status"] == "exhausted" and len(trace["attempts"]) == 3 and len(calls) == 3)
check("D: holdout not scored when dev never passed", trace["holdout"] is None)

# G/H: a SANDBOX failure must never be reported as a test result
INFRA_MSG = "SANDBOX_ERROR: sandbox exceeded 5s overall"
def infra_report():
    return validate.ValidationReport(java_file="x", compile_ok=False, compile_error=INFRA_MSG, infra_error=INFRA_MSG)
def host_check_with(fail_if, times):
    n = {"left": times}
    def chk(p, g):
        if fail_if(g) and n["left"] > 0:
            n["left"] -= 1; return infra_report()
        return host_check(p, g)
    return chk

final, calls, temps, trace, _ = scenario("infra_transient", [fenced(GOOD)], check=host_check_with(lambda g: g == tmp / "dev.json", 1))
check("G: one transient sandbox failure is retried and the run succeeds",
      final["status"] == "success" and trace["attempts"][0]["validation_tries"] == 2 and len(calls) == 1)

final, calls, temps, trace, _ = scenario("infra_holdout", [fenced(GOOD)], check=host_check_with(lambda g: g == tmp / "hold.json", 99))
check("H1: persistent sandbox failure on holdout -> infra_error, NOT dev_passed_holdout_failed",
      final["status"] == "infra_error" and "infra_error" in trace["holdout"] and "passed" not in trace["holdout"])
check("H1: dev result is still recorded as passed", trace["attempts"][0]["dev_all_passed"])

final, calls, temps, trace, _ = scenario("infra_dev", [fenced(BUGGY), fenced(GOOD)], check=host_check_with(lambda g: g == tmp / "dev.json", 99))
check("H2: persistent sandbox failure on dev -> infra_error and no repair attempt wasted",
      final["status"] == "infra_error" and len(calls) == 1 and trace["attempts_used"] == 1 and trace["holdout"] is None)

# S: start from a real earlier failing attempt; the only LLM call is the repair
seed_file = tmp / "earlier_failing_attempt.java"; seed_file.write_text(BUGGY)
final, calls, temps, trace, out = scenario("seeded", [fenced(GOOD)], start_java=seed_file)
check("S: seeded attempt 1 makes no LLM call; the one call is the repair", len(calls) == 1 and trace["attempts"][0]["kind"] == "seeded")
check("S: seeded attempt is validated for real (fails dev), then repaired to success",
      trace["attempts"][0]["dev_passed"] == 0 and final["status"] == "success" and trace["attempts_used"] == 2)
check("S: repair prompt carries real feedback computed from the seeded code", "first difference is on output line 1" in calls[0][1]["content"])
check("S: trace records where attempt 1 came from", trace["seeded_from"] == str(seed_file) and trace["attempts"][0]["seeded_from"] == str(seed_file))
check("S: seeded code was normalized to the attempt-1 class name", "public class BonusCalc_loop_a1" in (out / "BonusCalc_loop_a1.java").read_text())

# R: robustness
import contextlib, io
n = {"i": 0}
def dying_llm(messages, temperature):
    n["i"] += 1
    if n["i"] == 2: raise SystemExit("Groq API error 413: too big")
    return {"text": fenced(BUGGY), "usage": {"prompt_tokens": 10, "completion_tokens": 20}, "latency": 0.1, "finish_reason": "stop"}
dcrash = loop.Deps(cobol_text, "BonusCalc", tmp / "crash", tmp / "dev.json", tmp / "hold.json", 4, dying_llm, host_check)
raised = None
with contextlib.redirect_stdout(io.StringIO()):
    try: loop.run_loop(dcrash, "fake-model")
    except SystemExit as e: raised = str(e)
trace_file = tmp / "crash" / "BonusCalc_loop_trace.json"
tr = json.loads(trace_file.read_text()) if trace_file.exists() else {"outcome": "NO TRACE FILE WRITTEN", "error": "", "attempts": []}
check("R1: an LLM failure still propagates its message", raised is not None and "413" in raised)
check("R1: partial trace saved with outcome llm_error and the error text", tr["outcome"] == "llm_error" and "413" in tr["error"])
check("R1: completed attempts survive in the trace", len(tr["attempts"]) == 1 and tr["attempts"][0]["compile_ok"] and tr["attempts"][0]["dev_passed"] == 0)

final, calls, temps, trace, out = scenario("firstfail", [fenced(BUGGY), fenced(GOOD)])
ff = trace["attempts"][0].get("first_failure", {})
check("R2: trace records the first failing case with expected and actual", ff.get("expected") and ff.get("actual") and ff["expected"] != ff["actual"] and ff.get("input"))
check("R2: a passing attempt has no first_failure", "first_failure" not in trace["attempts"][1])
check("R2: every validation is timed", all(isinstance(a["validation_s"], float) for a in trace["attempts"]) and isinstance(trace["holdout"]["validation_s"], float))
check("R3: repair prompt shows the previous code under the NEW class name",
      "class BonusCalc_loop_a2" in calls[1][1]["content"] and "BonusCalc_loop_a1" not in calls[1][1]["content"])

rep = validate.ValidationReport(java_file="x", compile_ok=True, compile_error="", case_results=[
    validate.CaseResult(case_id="c1", compiled=True, ran=False, matched=False, error="Error: Could not find or load main class Foo")])
fb = loop.build_feedback(rep, {"c1": "1 2"})
check("R4: feedback explains 'could not find main class'", "Hint: the file must declare a class" in fb and "Foo" in fb)

weird = GOOD.replace("BonusCalc_v2_fixed", "Whatever").replace("public class Whatever", "final class Whatever")
final, calls, temps, trace, out = scenario("weirdclass", [fenced(weird)])
check("R5: a non-public, wrongly named class is fixed deterministically and passes",
      final["status"] == "success" and any("renamed class Whatever" in x for x in trace["attempts"][0]["normalizations"]))

# E: the graph structure is what the README will claim
app = loop.make_graph(loop.Deps(cobol_text, "X", tmp, tmp / "dev.json", tmp / "hold.json", 1, None, None))
mermaid = app.get_graph().draw_mermaid()
check("E: graph has generate/validate_dev/repair/holdout_check/give_up", all(n in mermaid for n in ("generate", "validate_dev", "repair", "holdout_check", "give_up")))

# F: CLI wiring end to end: Groq-shaped responses, env key, exit code, --graph
import contextlib, io, os
from unittest import mock
import generate
def groq_shaped(messages, model, key, max_retries=5, max_tokens=4096, temperature=0.1):
    assert key == "gsk_TEST" and max_tokens >= 4096
    return {"choices": [{"finish_reason": "stop", "message": {"content": fenced(GOOD)}}],
            "usage": {"prompt_tokens": 10, "completion_tokens": 20}}
os.environ["GROQ_API_KEY"] = "gsk_TEST"
argv = ["loop.py", str(COBOL), "--dev", str(tmp / "dev.json"), "--holdout", str(tmp / "hold.json"),
        "--out-dir", str(tmp / "cli"), "--local", "--max-attempts", "2"]
buf = io.StringIO(); code = None
with mock.patch.object(sys, "argv", argv), mock.patch.object(generate, "call_groq", groq_shaped), contextlib.redirect_stdout(buf):
    try: loop.main()
    except SystemExit as e: code = e.code
check("F: CLI run succeeds with exit code 0", code == 0, f"code={code} tail={buf.getvalue()[-300:]!r}")
check("F: CLI prints outcome and trace path", "Outcome: success after 1 attempt(s)" in buf.getvalue() and "Trace:" in buf.getvalue())
tr = json.loads((tmp / "cli" / "BonusCalc_loop_trace.json").read_text())
check("F: trace records token usage from the Groq response shape", tr["tokens_total"] == 30 and tr["model"])
buf = io.StringIO(); code = None
with mock.patch.object(sys, "argv", argv), mock.patch.object(generate, "call_groq", groq_shaped), \
     mock.patch.object(validate, "validate", lambda *a, **k: infra_report()), contextlib.redirect_stdout(buf):
    try: loop.main()
    except SystemExit as e: code = e.code
check("F: CLI exits 2 with a NO VERDICT message on a sandbox failure", code == 2 and "NO VERDICT" in buf.getvalue())
buf = io.StringIO(); code = None
with mock.patch.object(sys, "argv", argv + ["--start-from", str(seed_file), "--out-dir", str(tmp / "cli_seed")]), \
     mock.patch.object(generate, "call_groq", groq_shaped), contextlib.redirect_stdout(buf):
    try: loop.main()
    except SystemExit as e: code = e.code
trs = json.loads((tmp / "cli_seed" / "BonusCalc_loop_trace.json").read_text())
check("F: CLI --start-from seeds attempt 1, repairs, exits 0",
      code == 0 and "seeded from" in buf.getvalue() and trs["attempts"][0]["kind"] == "seeded" and trs["attempts_used"] == 2,
      f"code={code} attempts={[(a['kind'], a.get('dev_passed'), a.get('dev_total'), a.get('compile_ok')) for a in trs['attempts']]} tail={buf.getvalue()[-300:]!r}")
buf = io.StringIO()
with mock.patch.object(sys, "argv", ["loop.py", "--graph", "--dev", str(tmp / "dev.json")]), contextlib.redirect_stdout(buf):
    loop.main()
check("F: --graph prints Mermaid with the loop edge", "repair" in buf.getvalue() and "validate_dev" in buf.getvalue())

print("\nALL PASSED" if all(results) else "\nSOMETHING FAILED: " + "; ".join(FAILED))
sys.exit(0 if all(results) else 1)
