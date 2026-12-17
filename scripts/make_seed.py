#!/usr/bin/env python3
"""
Build a seed file from the REAL legacy program: you choose the input lines (and say why each
matters); the expected outputs are whatever the compiled COBOL actually prints. Nothing about
a seed's expected output is ever typed by hand.

  python3 scripts/make_seed.py benchmark/FizzBuzz/FizzBuzz.cbl --out benchmark/FizzBuzz/seed.json \\
      --case "5::basic" --case "15::FizzBuzz case"
"""
import argparse
import json
import subprocess
import sys
import tempfile
from pathlib import Path


def main():
    ap = argparse.ArgumentParser(description="Create seed cases from real COBOL output")
    ap.add_argument("cobol_file", type=Path)
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--case", action="append", required=True, metavar="INPUT::WHY",
                    help="an input line, optionally followed by '::' and why it is interesting")
    args = ap.parse_args()
    with tempfile.TemporaryDirectory() as tmp:
        exe = Path(tmp) / "prog"
        r = subprocess.run(["cobc", "-x", "-o", str(exe), str(args.cobol_file)], capture_output=True, text=True)
        if r.returncode != 0:
            sys.exit(f"cobc failed:\n{r.stderr}")
        cases = []
        for i, spec in enumerate(args.case, 1):
            line, _, why = spec.partition("::")
            line = " ".join(line.split())   # gen_cases normalizes whitespace, so seeds must be stored that way
            p = subprocess.run([str(exe)], input=line + "\n", capture_output=True, text=True, timeout=5)
            if p.returncode != 0 or not p.stdout.strip():
                sys.exit(f"The legacy program failed on {line!r}; a seed must be a working case.")
            cases.append({"id": f"seed_{i:02d}", "input": line, "expected_stdout": p.stdout.strip(),
                          "why_this_matters": why.strip() or "hand-chosen seed input"})
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps({
        "_comment": "Inputs hand-chosen; expected outputs captured by running the compiled COBOL program.",
        "source_program": args.cobol_file.name, "cases": cases}, indent=2) + "\n")
    print(f"wrote {len(cases)} seed cases to {args.out}")


if __name__ == "__main__":
    main()
