#!/usr/bin/env python3
"""
M4: self-correcting COBOL -> Java migration loop (LangGraph).

    START -> generate -> validate_dev --pass--> holdout_check -> END
                              |  fail, attempts left
                              +-----------> repair -> validate_dev (loop)
                              |  fail, out of attempts
                              +-----------> give_up -> END

Rules that keep the result honest:
  * Feedback to the model comes ONLY from the DEV set: compile errors, or the
    real COBOL output next to the model's output with the first differing
    character marked.
  * The HOLDOUT set is run exactly once, after dev passes, and is never shown
    to the model. A model that special-cases dev inputs passes dev and then
    fails holdout, and the outcome says so.
  * Every attempt is written to a trace file (tokens, latency, failing cases,
    suspected hard-coding) for the benchmark in M5.
  * All generated code runs only inside the Docker sandbox (default).

Usage:
  python3 scripts/loop.py samples/cobol/BonusCalc.cbl
  python3 scripts/loop.py samples/cobol/BonusCalc.cbl --max-attempts 5
  python3 scripts/loop.py --graph        # print the state machine as a Mermaid diagram
"""

import argparse
import json
import os
import re
import sys
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Callable, TypedDict

sys.path.insert(0, str(Path(__file__).parent))
import generate  # noqa: E402
import validate  # noqa: E402

try:
    from langgraph.graph import END, START, StateGraph
except ImportError:
    sys.exit("LangGraph is not installed. In your project folder run:\n"
             "  sudo apt-get install -y python3-venv\n"
             "  python3 -m venv .venv && . .venv/bin/activate\n"
             "  pip install -r requirements.txt")

INFRA_RETRIES = 1   # re-run validation once if the SANDBOX (not the code) failed

REPAIR_PROMPT = """You previously migrated a COBOL program to Java, but the Java does not yet behave like the real COBOL program.

COBOL program:

{cobol_source}

Your previous Java (shown with the class name `{class_name}`, which your new file must also use):

{prev_code}

Test results. "Real COBOL output" is what the actual COBOL program printed for that input:

{feedback}

Fix the Java. Output ONE complete corrected Java file declaring `public class {class_name}`, nothing else. Keep everything that already works. Do not special-case individual test inputs: the program must be correct for ALL inputs, exactly as the COBOL source defines."""


class LoopState(TypedDict, total=False):
    attempt: int
    java_code: str
    java_path: str
    feedback: str
    history: list
    status: str
    holdout_result: dict


@dataclass
class Deps:
    cobol_source: str
    base: str
    out_dir: Path
    golden_dev: Path
    golden_holdout: Path
    max_attempts: int
    llm: Callable    # (messages, temperature) -> {"text", "usage", "latency", "finish_reason"}
    check: Callable  # (java_path, golden_path) -> validate.ValidationReport
    start_java: Path = None  # if set, attempt 1 is this existing file (no LLM call)


# ---------------------------------------------------------------- feedback

def diff_hint(expected: str, actual: str) -> str:
    """Point at the first differing character, so a one-space bug is obvious."""
    exp, act = expected.splitlines(), actual.splitlines()
    if len(exp) != len(act):
        return f"expected {len(exp)} output lines but your program printed {len(act)}"
    for n, (e, a) in enumerate(zip(exp, act), 1):
        if e != a:
            col = next((i for i, (x, y) in enumerate(zip(e, a)) if x != y), min(len(e), len(a)))
            return (f"first difference is on output line {n}, column {col + 1}:\n"
                    f"      expected |{e}|\n"
                    f"      actual   |{a}|\n"
                    f"      {' ' * (col + 10)}^")
    return "outputs differ only in surrounding whitespace"


def first_diff_pair(expected: str, actual: str):
    exp, act = expected.splitlines(), actual.splitlines()
    for e, a in zip(exp, act):
        if e != a:
            return e, a
    return (exp[0] if exp else ""), (act[0] if act else "")


def build_feedback(report, case_inputs: dict, max_cases: int = 4) -> str:
    if not report.compile_ok:
        return "The Java file did not compile. javac said:\n" + report.compile_error.strip()[:3000]
    failed = [c for c in report.case_results if not c.matched]
    lines = [f"The Java compiled, but {len(failed)} of {len(report.case_results)} test cases "
             "produced different output than the real COBOL program."]
    for c in failed[:max_cases]:
        lines.append(f"\nInput: {case_inputs.get(c.case_id, '?')}")
        if not c.ran:
            lines.append(f"  Your program did not finish normally: {c.error}")
            if "Could not find or load main class" in c.error:
                lines.append("  Hint: the file must declare a class with exactly the name in this error, containing main().")
            continue
        lines.append("  Real COBOL output:")
        lines += [f"    |{l}|" for l in c.expected_stdout.splitlines()]
        lines.append("  Your output:")
        lines += [f"    |{l}|" for l in c.actual_stdout.splitlines()]
        lines.append("  " + diff_hint(c.expected_stdout, c.actual_stdout))
    if len(failed) > max_cases:
        lines.append(f"\n(+{len(failed) - max_cases} more failing cases not shown)")
    return "\n".join(lines)


def detect_hardcoding(code: str, dev_cases: list) -> list:
    """Informational flag, not a verdict: dev inputs or full expected-output
    lines appearing literally in the source. Holdout is the real arbiter."""
    flat = " ".join(code.split())
    hits = []
    for c in dev_cases:
        inp = " ".join(c["input"].split())
        out_lines = [" ".join(l.split()) for l in c["expected_stdout"].splitlines()]
        if inp in flat or any(len(l) >= 12 and l in flat for l in out_lines):
            hits.append(c["id"])
    return hits


# ---------------------------------------------------------------- the graph

def make_graph(d: Deps):
    dev_cases = json.loads(d.golden_dev.read_text())["cases"]
    case_inputs = {c["id"]: c["input"] for c in dev_cases}

    def checked(path, golden):
        """Run validation; if the sandbox itself failed (timeout, container died),
        retry. Returns (report, number_of_tries). A report with infra_error set
        carries NO verdict about the code."""
        tries = 0
        while True:
            tries += 1
            report = d.check(path, golden)
            if not report.infra_error or tries > INFRA_RETRIES:
                return report, tries
            print(f"  [sandbox problem, retrying] {report.infra_error[:110]}", flush=True)

    def write_attempt(attempt: int, text: str):
        class_name = f"{d.base}_loop_a{attempt}"
        code, notes = generate.normalize_java(generate.extract_java(text), class_name)
        d.out_dir.mkdir(parents=True, exist_ok=True)
        path = d.out_dir / f"{class_name}.java"
        path.write_text(code)
        return class_name, code, notes, path

    def entry_from(resp, attempt, kind, path, notes):
        u = resp.get("usage") or {}
        return {"attempt": attempt, "kind": kind, "file": str(path),
                "latency_s": round(resp.get("latency", 0), 2),
                "prompt_tokens": u.get("prompt_tokens"), "completion_tokens": u.get("completion_tokens"),
                "finish_reason": resp.get("finish_reason"), "normalizations": notes}

    def generate_node(state):
        class_name = f"{d.base}_loop_a1"
        if d.start_java:   # start from a previously generated attempt instead of calling the LLM
            _, code, notes, path = write_attempt(1, d.start_java.read_text())
            print(f"  attempt 1 seeded from {d.start_java} (no LLM call)", flush=True)
            return {"attempt": 1, "java_code": code, "java_path": str(path),
                    "history": [{"attempt": 1, "kind": "seeded", "file": str(path),
                                 "seeded_from": str(d.start_java), "latency_s": 0,
                                 "prompt_tokens": 0, "completion_tokens": 0,
                                 "finish_reason": None, "normalizations": notes}]}
        messages = [
            {"role": "system", "content": generate.SYSTEM_PROMPT.replace("{class_name}", class_name)},
            {"role": "user", "content": generate.USER_PROMPT.format(
                class_name=class_name, cobol_source=d.cobol_source)}]
        resp = d.llm(messages, 0.1)
        _, code, notes, path = write_attempt(1, resp["text"])
        return {"attempt": 1, "java_code": code, "java_path": str(path),
                "history": [entry_from(resp, 1, "generate", path, notes)]}

    def repair_node(state):
        attempt = state["attempt"] + 1
        class_name = f"{d.base}_loop_a{attempt}"
        prev_class = f"{d.base}_loop_a{state['attempt']}"
        messages = [
            {"role": "system", "content": generate.SYSTEM_PROMPT.replace("{class_name}", class_name)},
            {"role": "user", "content": REPAIR_PROMPT.format(
                cobol_source=d.cobol_source, class_name=class_name,
                prev_code=re.sub(rf"\b{re.escape(prev_class)}\b", class_name, state["java_code"]),
                feedback=state["feedback"])}]
        temperature = min(0.1 + 0.15 * (attempt - 1), 0.5)  # nudge off a repeated wrong answer
        resp = d.llm(messages, temperature)
        _, code, notes, path = write_attempt(attempt, resp["text"])
        entry = entry_from(resp, attempt, "repair", path, notes)
        entry["temperature"] = round(temperature, 2)
        return {"attempt": attempt, "java_code": code, "java_path": str(path),
                "history": state["history"] + [entry]}

    def validate_node(state):
        t_val = time.time()
        report, tries = checked(Path(state["java_path"]), d.golden_dev)
        history = [dict(e) for e in state["history"]]
        e = history[-1]
        e["validation_tries"] = tries
        e["validation_s"] = round(time.time() - t_val, 1)
        if report.infra_error:
            e["infra_error"] = report.infra_error[:300]
            print(f"  attempt {e['attempt']} ({e['kind']}): NO VERDICT, sandbox failed: "
                  f"{report.infra_error[:110]}", flush=True)
            return {"feedback": "", "history": history, "status": "infra_error"}
        e.update(compile_ok=report.compile_ok, dev_passed=report.pass_count,
                 dev_total=len(report.case_results), dev_all_passed=report.all_passed,
                 failing_cases=[c.case_id for c in report.case_results if not c.matched],
                 suspected_hardcoding=detect_hardcoding(state["java_code"], dev_cases))
        if not report.compile_ok:
            e["compile_error"] = report.compile_error.strip()[:500]
        feedback = "" if report.all_passed else build_feedback(report, case_inputs)
        e["feedback_chars"] = len(feedback)
        failed_ran = [c for c in report.case_results if report.compile_ok and not c.matched and c.ran]
        if failed_ran:
            c0 = failed_ran[0]
            e["first_failure"] = {"case_id": c0.case_id, "input": case_inputs.get(c0.case_id),
                                  "expected": c0.expected_stdout[:300], "actual": c0.actual_stdout[:300]}
        status = "compile FAILED" if not report.compile_ok else f"dev {e['dev_passed']}/{e['dev_total']}"
        flag = "  [!] dev inputs/outputs appear literally in the code" if e["suspected_hardcoding"] else ""
        print(f"  attempt {e['attempt']} ({e['kind']}): {status}{flag}  [validated in {e['validation_s']}s]", flush=True)
        if "first_failure" in e:
            ff = e["first_failure"]
            pe, pa = first_diff_pair(ff["expected"], ff["actual"])
            print(f"      e.g. input {ff['input']!r}: expected |{pe}| got |{pa}|", flush=True)
        return {"feedback": feedback, "history": history}

    def route_after_validate(state):
        if state.get("status") == "infra_error":
            return "stop"          # no verdict: don't burn a repair attempt on a sandbox problem
        if state["history"][-1]["dev_all_passed"]:
            return "holdout_check"
        if state["attempt"] >= d.max_attempts:
            return "give_up"
        return "repair"

    def holdout_node(state):
        t_val = time.time()
        report, tries = checked(Path(state["java_path"]), d.golden_holdout)
        val_s = round(time.time() - t_val, 1)
        if report.infra_error:
            print(f"  holdout: NO VERDICT, sandbox failed: {report.infra_error[:110]}", flush=True)
            return {"holdout_result": {"infra_error": report.infra_error[:300], "validation_tries": tries},
                    "status": "infra_error"}
        result = {"passed": report.pass_count, "total": len(report.case_results),
                  "compile_ok": report.compile_ok, "validation_tries": tries, "validation_s": val_s,
                  "failing_cases": [c.case_id for c in report.case_results if not c.matched]}
        print(f"  holdout (never shown to the model): {result['passed']}/{result['total']}  [validated in {val_s}s]", flush=True)
        return {"holdout_result": result,
                "status": "success" if report.all_passed else "dev_passed_holdout_failed"}

    def give_up_node(state):
        return {"status": "exhausted"}

    g = StateGraph(LoopState)
    g.add_node("generate", generate_node)
    g.add_node("validate_dev", validate_node)
    g.add_node("repair", repair_node)
    g.add_node("holdout_check", holdout_node)
    g.add_node("give_up", give_up_node)
    g.add_edge(START, "generate")
    g.add_edge("generate", "validate_dev")
    g.add_edge("repair", "validate_dev")
    g.add_conditional_edges("validate_dev", route_after_validate,
                            {"holdout_check": "holdout_check", "repair": "repair", "give_up": "give_up", "stop": END})
    g.add_edge("holdout_check", END)
    g.add_edge("give_up", END)
    return g.compile()


def run_loop(d: Deps, model: str = "") -> dict:
    app = make_graph(d)
    t0 = time.time()
    last, error = {"attempt": 0, "history": []}, None
    try:
        for st in app.stream({"attempt": 0, "history": []}, {"recursion_limit": 60}, stream_mode="values"):
            last = st
    except BaseException as e:   # LLM client exits (SystemExit), Ctrl-C, or a bug: keep what we have
        error = e
    final = dict(last)
    if error is not None:
        final["status"] = ("llm_error" if isinstance(error, SystemExit)
                           else "interrupted" if isinstance(error, KeyboardInterrupt) else "crashed")
    hist = final.get("history", [])
    trace = {
        "source": d.base, "model": model, "max_attempts": d.max_attempts,
        "dev_set": str(d.golden_dev), "holdout_set": str(d.golden_holdout),
        "seeded_from": str(d.start_java) if d.start_java else None,
        "outcome": final["status"], "attempts_used": final.get("attempt", 0),
        "error": str(error)[:500] if error is not None else None,
        "holdout": final.get("holdout_result"),
        "tokens_total": sum((e.get("prompt_tokens") or 0) + (e.get("completion_tokens") or 0) for e in hist),
        "wall_time_s": round(time.time() - t0, 1), "attempts": hist,
    }
    d.out_dir.mkdir(parents=True, exist_ok=True)
    path = d.out_dir / f"{d.base}_loop_trace.json"
    path.write_text(json.dumps(trace, indent=2) + "\n")
    final["trace_path"] = str(path)
    if error is not None:
        print(f"\nRun aborted ({final['status']}). Partial trace saved: {path}", flush=True)
        raise error
    return final


# ---------------------------------------------------------------- CLI

def groq_llm(model: str, key: str):
    def llm(messages, temperature):
        t0 = time.time()
        resp = generate.call_groq(messages, model, key, max_tokens=generate.fit_max_tokens(messages), temperature=temperature)
        choice = resp["choices"][0]
        return {"text": choice["message"]["content"] or "", "usage": resp.get("usage", {}),
                "finish_reason": choice.get("finish_reason"), "latency": time.time() - t0}
    return llm


def main():
    ap = argparse.ArgumentParser(description="Self-correcting COBOL -> Java migration loop")
    ap.add_argument("cobol_file", type=Path, nargs="?")
    ap.add_argument("--dev", type=Path, default=Path("samples/cobol/golden_dev.json"))
    ap.add_argument("--holdout", type=Path, default=Path("samples/cobol/golden_holdout.json"))
    ap.add_argument("--out-dir", type=Path, default=Path("samples/java/generated"))
    ap.add_argument("--max-attempts", type=int, default=4)
    ap.add_argument("--start-from", type=Path, help="start from an existing Java attempt (e.g. a previous failing "
                    "one) instead of generating attempt 1; the loop then repairs it with real feedback")
    ap.add_argument("--warm", action="store_true", help="reuse ONE sandbox container for the whole run "
                    "(much faster on slow disks; see scripts/sandbox.py for the isolation trade-off)")
    ap.add_argument("--local", action="store_true", help="validate with host javac instead of Docker (dev only)")
    ap.add_argument("--graph", action="store_true", help="print the state machine as Mermaid and exit")
    args = ap.parse_args()

    if args.graph:
        dummy = Deps("", "X", Path("."), args.dev, args.holdout, 1, None, None)
        if not args.dev.exists():
            sys.exit(f"{args.dev} not found; run gen_cases.py first.")
        print(make_graph(dummy).get_graph().draw_mermaid())
        return
    if not args.cobol_file:
        ap.error("cobol_file is required")

    key = generate.get_api_key()
    model = os.environ.get("GROQ_MODEL", generate.DEFAULT_MODEL)
    d = Deps(cobol_source=args.cobol_file.read_text(), base=args.cobol_file.stem, out_dir=args.out_dir,
             golden_dev=args.dev, golden_holdout=args.holdout, max_attempts=args.max_attempts,
             llm=groq_llm(model, key), start_java=args.start_from,
             check=lambda p, g: validate.validate(p, g, use_docker=not args.local))
    mode = "host javac" if args.local else ("Docker sandbox, warm" if args.warm else "Docker sandbox")
    print(f"Migrating {args.cobol_file.name} with {model} (max {args.max_attempts} attempts, {mode})")
    ws = None
    if args.warm and not args.local:
        import sandbox
        ws = sandbox.WarmSandbox()
        validate.set_warm_sandbox(ws)
    try:
        final = run_loop(d, model)
    finally:
        if ws is not None:
            validate.set_warm_sandbox(None)
            ws.close()
    hr = final.get("holdout_result")
    print(f"\nOutcome: {final['status']} after {final['attempt']} attempt(s)"
          + (f"; held-out {hr['passed']}/{hr['total']}" if hr and "passed" in hr else ""))
    if final["status"] == "infra_error":
        print("NO VERDICT: the sandbox failed, so this says nothing about the generated code.\n"
              "Check Docker and free memory (free -h), then rerun.")
    print(f"Trace: {final['trace_path']}")
    sys.exit(0 if final["status"] == "success" else (2 if final["status"] == "infra_error" else 1))


if __name__ == "__main__":
    main()
