# Benchmark results

Model: openai/gpt-oss-120b. Generated 2026-12-16. Expected outputs come from the real compiled COBOL (GnuCOBOL); the LLM never sees them for the held-out set.

| Program | Level | Cases (dev + held-out) | Attempt 1 (dev) | Outcome | Attempts | Held-out | Tokens | Time (s) |
|---|---|---|---|---|---|---|---|---|
| BonusCalc | medium | 12 + 11 | 12/12 | success | 1 | 11/11 | 3228 | 86.4 |
| DayOfYear | medium | 12 + 12 | 5/12 | success | 2 | 12/12 | 6811 | 70.2 |
| FizzBuzz | easy | 10 + 10 | 10/10 | success | 1 | 10/10 | 1529 | 21.7 |
| GradeBook | easy | 11 + 10 | 10/11 | dev_passed_holdout_failed | 2 | 8/10 | 7563 | 48.4 |
| InvoiceTotal | hard | 11 + 11 | 0/11 | success | 2 | 11/11 | 10247 | 99.6 |
| LoanEmi | hard | 10 + 10 | 0/10 | dev_passed_holdout_failed | 2 | 9/10 | 8294 | 68.4 |
| PackedCalc | hard | 12 + 11 | 0/12 | exhausted | 4 | - | 20814 | 156.4 |
| StringTools | medium | 11 + 10 | 1/11 | success | 2 | 10/10 | 5310 | 48.4 |

## Summary

- Runs with a verdict: **8** (programs: 8)
- Passed on the first attempt (dev and held-out): **2 of 8**
- Passed after one or more repairs: **3 of 8**
- Failed, out of attempts: **1**; passed dev but failed held-out: **2**
- Tokens used by the migration loop (test-input generation not included): 63796

## What went wrong

### GradeBook: dev_passed_holdout_failed after 2 attempt(s)

### PackedCalc: exhausted after 4 attempt(s)

First failing case of the last attempt (input `0.015 1`):

```
expected: 'SUM=      1.01\nDIFF=     -0.99\nPROD=      0.01\nQUOT=      0.01'
actual:   'SUM=      1.01\nDIFF=     -0.98\nPROD=      0.02\nQUOT=      0.02'
```

### LoanEmi: dev_passed_holdout_failed after 2 attempt(s)

