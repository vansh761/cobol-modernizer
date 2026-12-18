#!/usr/bin/env python3
"""
M5: run the whole pipeline over every program in a manifest and report honest numbers.

Per program:  gen_cases (LLM proposes inputs, REAL COBOL produces expected outputs)
              -> loop (generate, validate on dev, repair, score once on held-out)
              -> one summary row.

Properties:
  * Results are saved after EVERY run (results.json + RESULTS.md), so Ctrl-C or a crash
    loses nothing, and re-running resumes where it stopped.
  * A run that reached a verdict (success / exhausted / dev_passed_holdout_failed) is kept.
    A run that ERRORED (LLM rate limit, sandbox failure, crash) is retried next time.
    Errors are never counted as failures of the model.
  * Failures are reported, not hidden: RESULTS.md lists what went wrong for every
    program that did not pass.

Usage:
  python3 scripts/benchmark.py                       # everything in benchmark/manifest.json
  python3 scripts/benchmark.py --only FizzBuzz LoanEmi
  python3 scripts/benchmark.py --repeat 3            # repeat each program (the LLM is not deterministic)
  python3 scripts/benchmark.py --report-only         # rebuild RESULTS.md from results.json
"""

import argparse
import contextlib
import io
import json
import sys
import time
import traceback
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import gen_cases  # noqa: E402
import generate  # noqa: E402
import loop  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
VERDICTS = {"success", "exhausted", "dev_passed_holdout_failed"}


def resolve(p) -> Path:
    p = Path(p)
    return p if p.is_absolute() else ROOT / p


def call_main(module, argv: list, log_path: Path):
    """Run a script's main() in-process, send its output to a log file.
    Returns (exit_code, text). Ctrl-C is NOT swallowed."""
    old_argv, buf, code = sys.argv, io.StringIO(), 0
    sys.argv = ["x"] + [str(a) for a in argv]
    try:
        with contextlib.redirect_stdout(buf):
            try:
                module.main()
            except SystemExit as e:
                if isinstance(e.code, int):
                    code = e.code
                elif e.code is None:
                    code = 0
                else:
                    code = 1
                    buf.write(f"\n{e.code}\n")
            except Exception:
                code = 1
                buf.write("\n" + traceback.format_exc())
    finally:
        sys.argv = old_argv
    log_path.parent.mkdir(parents=True, exist_ok=True)
    log_path.write_text(buf.getvalue())
    return code, buf.getvalue()


def ensure_cases(entry: dict, out: Path, n: int, regen: bool):
    """Build golden dev/holdout sets from the real COBOL unless they already exist."""
    dev, hold = out / "golden_dev.json", out / "golden_holdout.json"
    if dev.exists() and hold.exists() and not regen:
        return True, "cached"
    argv = [resolve(entry["cobol"]), "--seed", resolve(entry["seed"]), "--n", n,
            "--out-dir", out, "--shape", entry.get("shape", "strict")]
    if entry.get("hint"):
        argv += ["--hint", entry["hint"]]
    for q in entry.get("quirks", []):
        argv += ["--quirk", q]
    if entry.get("candidates"):
        argv += ["--candidates-file", resolve(entry["candidates"])]
    code, text = call_main(gen_cases, argv, out / "gen_cases.log")
    if code != 0 or not dev.exists():
        return False, (text.strip().splitlines() or ["case generation failed"])[-1][:300]
    kept = next((l for l in text.splitlines() if l.startswith("Kept ")), "cases built")
    return True, kept


def holdout_failure(out: Path, hr):
    """Held-out failures are stored as case ids only; recover input and expected from the golden file.
    The model's actual output is not recorded at held-out time, so it stays None."""
    names = (hr or {}).get("failing_cases") or []
    if not names:
        return None
    first = names[0]
    first = first.get("id") if isinstance(first, dict) else first
    try:
        cases = json.loads((out / "golden_holdout.json").read_text())["cases"]
    except (OSError, ValueError, KeyError):
        return {"input": f"(case {first})", "expected": None, "actual": None}
    for c in cases:
        if c.get("id") == first:
            return {"input": c.get("input"), "expected": c.get("expected_stdout"), "actual": None}
    return {"input": f"(case {first}, not found in golden file)", "expected": None, "actual": None}


def summarize(entry: dict, run: int, trace_path: Path, out: Path, code: int, log_text: str) -> dict:
    row = {"program": entry["name"], "run": run, "difficulty": entry.get("difficulty", ""),
           "features": entry.get("features", [])}
    try:
        dev = json.loads((out / "golden_dev.json").read_text())["cases"]
        hold = json.loads((out / "golden_holdout.json").read_text())["cases"]
        row["cases_dev"], row["cases_holdout"] = len(dev), len(hold)
    except (OSError, ValueError, KeyError):
        row["cases_dev"] = row["cases_holdout"] = None
    if not trace_path.exists():
        row.update(outcome="no_trace", attempts_used=0, first_try_success=False, attempt1_dev=None,
                   holdout=None, tokens_total=0, wall_time_s=None, validation_s_total=None,
                   model=None, error=(log_text.strip().splitlines() or ["no output"])[-1][:300],
                   last_failure=None)
        return row
    t = json.loads(trace_path.read_text())
    atts = t.get("attempts", [])
    a1 = atts[0] if atts else None
    hr = t.get("holdout")
    row.update(
        outcome=t["outcome"], attempts_used=t.get("attempts_used", 0),
        first_try_success=(t["outcome"] == "success" and t.get("attempts_used") == 1),
        attempt1_dev=[a1.get("dev_passed"), a1.get("dev_total")] if a1 else None,
        holdout=[hr["passed"], hr["total"]] if hr and "passed" in hr else None,
        tokens_total=t.get("tokens_total", 0), wall_time_s=t.get("wall_time_s"),
        validation_s_total=round(sum(a.get("validation_s", 0) or 0 for a in atts)
                                 + ((hr or {}).get("validation_s", 0) or 0), 1),
        model=t.get("model"), error=t.get("error"),
        last_failure=((atts[-1].get("first_failure") or holdout_failure(out, hr))
                      if atts and t["outcome"] != "success" else None))
    return row


def run_one(entry: dict, run: int, out: Path, opts) -> dict:
    run_dir = out / f"run{run}"
    argv = [resolve(entry["cobol"]), "--dev", out / "golden_dev.json", "--holdout", out / "golden_holdout.json",
            "--out-dir", run_dir, "--max-attempts", opts.max_attempts]
    if opts.local:
        argv.append("--local")
    elif not opts.no_warm:
        argv.append("--warm")
    code, text = call_main(loop, argv, out / f"run{run}.log")
    trace = run_dir / f"{resolve(entry['cobol']).stem}_loop_trace.json"
    return summarize(entry, run, trace, out, code, text)


# ----------------------------------------------------------------- report

def fmt_pair(p):
    return "-" if not p or p[0] is None else f"{p[0]}/{p[1]}"


def write_report(rows: list, path: Path):
    done = [r for r in rows if r["outcome"] in VERDICTS]
    errored = [r for r in rows if r["outcome"] not in VERDICTS]
    ok = [r for r in done if r["outcome"] == "success"]
    first = [r for r in ok if r["first_try_success"]]
    repaired = [r for r in ok if not r["first_try_success"]]
    exhausted = [r for r in done if r["outcome"] == "exhausted"]
    overfit = [r for r in done if r["outcome"] == "dev_passed_holdout_failed"]
    models = sorted({r["model"] for r in rows if r.get("model")})
    L = ["# Benchmark results", "",
         f"Model: {', '.join(models) or 'n/a'}. Generated {time.strftime('%Y-%m-%d')}. "
         "Expected outputs come from the real compiled COBOL (GnuCOBOL); the LLM never sees them for the held-out set.", "",
         "| Program | Level | Cases (dev + held-out) | Attempt 1 (dev) | Outcome | Attempts | Held-out | Tokens | Time (s) |",
         "|---|---|---|---|---|---|---|---|---|"]
    for r in sorted(rows, key=lambda r: (r["program"], r["run"])):
        name = r["program"] + (f" (run {r['run']})" if any(x["program"] == r["program"] and x["run"] != r["run"] for x in rows) else "")
        cases = f"{r['cases_dev']} + {r['cases_holdout']}" if r.get("cases_dev") is not None else "-"
        L.append(f"| {name} | {r['difficulty']} | {cases} | {fmt_pair(r['attempt1_dev'])} | {r['outcome']} | "
                 f"{r['attempts_used']} | {fmt_pair(r['holdout'])} | {r['tokens_total']} | {r['wall_time_s'] if r['wall_time_s'] is not None else '-'} |")
    L += ["", "## Summary", "",
          f"- Runs with a verdict: **{len(done)}** (programs: {len({r['program'] for r in done})})"
          + (f"; runs that errored and need a rerun: {len(errored)}" if errored else ""),
          f"- Passed on the first attempt (dev and held-out): **{len(first)} of {len(done)}**",
          f"- Passed after one or more repairs: **{len(repaired)} of {len(done)}**",
          f"- Failed, out of attempts: **{len(exhausted)}**; passed dev but failed held-out: **{len(overfit)}**",
          f"- Tokens used by the migration loop (test-input generation not included): {sum(r['tokens_total'] or 0 for r in rows)}"]
    bad = [r for r in done if r["outcome"] != "success"]
    if bad:
        L += ["", "## What went wrong", ""]
        for r in bad:
            L.append(f"### {r['program']} (run {r['run']}): {r['outcome']} after {r['attempts_used']} attempt(s)")
            lf = r.get("last_failure")
            if lf:
                L += ["", f"First failing case of the last attempt (input `{lf.get('input')}`):", "", "```",
                      "expected: " + repr(lf.get("expected")), ("actual:   " + repr(lf["actual"]) if lf.get("actual") is not None
                       else "actual:   (not recorded for held-out cases; rerun validate.py on the final attempt)"), "```"]
            L.append("")
    if errored:
        L += ["", "## Runs that errored (not counted as failures)", ""]
        L += [f"- {r['program']} run {r['run']}: {r['outcome']}: {r.get('error') or ''}" for r in errored]
    path.write_text("\n".join(L) + "\n")


# ----------------------------------------------------------------- main

def main():
    ap = argparse.ArgumentParser(description="Run the migration pipeline over the benchmark programs")
    ap.add_argument("--manifest", type=Path, default=Path("benchmark/manifest.json"))
    ap.add_argument("--out-dir", type=Path, default=Path("benchmark"))
    ap.add_argument("--only", nargs="+", metavar="NAME")
    ap.add_argument("--repeat", type=int, default=1, help="runs per program (the LLM is not deterministic)")
    ap.add_argument("--max-attempts", type=int, default=4)
    ap.add_argument("--n", type=int, default=20, help="candidate test inputs to ask the LLM for, per program")
    ap.add_argument("--local", action="store_true", help="validate with host javac (development only)")
    ap.add_argument("--no-warm", action="store_true", help="use a fresh container per validation")
    ap.add_argument("--regen-cases", action="store_true")
    ap.add_argument("--force", action="store_true", help="rerun even runs that already have a verdict")
    ap.add_argument("--report-only", action="store_true")
    opts = ap.parse_args()

    out = resolve(opts.out_dir)
    results_path, report_path = out / "results.json", out / "RESULTS.md"
    rows = json.loads(results_path.read_text()) if results_path.exists() else []
    if opts.report_only:
        write_report(rows, report_path)
        print(f"wrote {report_path}")
        return

    manifest = json.loads(resolve(opts.manifest).read_text())["programs"]
    if opts.only:
        unknown = set(opts.only) - {e["name"] for e in manifest}
        if unknown:
            sys.exit(f"Not in the manifest: {', '.join(sorted(unknown))}")
        manifest = [e for e in manifest if e["name"] in opts.only]
    generate.get_api_key()   # fail early with a clear message if the key is missing

    def save():
        results_path.write_text(json.dumps(rows, indent=2) + "\n")
        write_report(rows, report_path)

    for entry in manifest:
        name, pdir = entry["name"], out / entry["name"]
        todo = [r for r in range(1, opts.repeat + 1) if opts.force or not any(
            x["program"] == name and x["run"] == r and x["outcome"] in VERDICTS for x in rows)]
        if not todo:
            print(f"{name}: already has verdicts for all {opts.repeat} run(s), skipping", flush=True)
            continue
        print(f"{name}: building test cases ...", flush=True)
        ok, msg = ensure_cases(entry, pdir, opts.n, opts.regen_cases)
        if not ok:
            for r in todo:
                rows[:] = [x for x in rows if not (x["program"] == name and x["run"] == r)]
                rows.append({"program": name, "run": r, "difficulty": entry.get("difficulty", ""),
                             "features": entry.get("features", []), "outcome": "cases_failed", "attempts_used": 0,
                             "first_try_success": False, "attempt1_dev": None, "holdout": None, "tokens_total": 0,
                             "wall_time_s": None, "validation_s_total": None, "model": None, "error": msg,
                             "cases_dev": None, "cases_holdout": None, "last_failure": None})
            save()
            print(f"  could not build cases: {msg}", flush=True)
            continue
        print(f"  {msg}", flush=True)
        for r in todo:
            t0 = time.time()
            row = run_one(entry, r, pdir, opts)
            rows[:] = [x for x in rows if not (x["program"] == name and x["run"] == r)]
            rows.append(row)
            save()
            print(f"  run {r}: {row['outcome']} after {row['attempts_used']} attempt(s)"
                  f"{'; held-out ' + fmt_pair(row['holdout']) if row['holdout'] else ''}"
                  f" [{round(time.time() - t0)}s]", flush=True)
    save()
    print(f"\nResults: {results_path}\nReport:  {report_path}")


if __name__ == "__main__":
    main()
