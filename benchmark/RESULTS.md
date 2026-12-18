# Benchmark results

Model: openai/gpt-oss-120b. Generated 2026-12-18. Expected outputs come from the real compiled COBOL (GnuCOBOL); the LLM never sees them for the held-out set.

| Program | Level | Cases (dev + held-out) | Attempt 1 (dev) | Outcome | Attempts | Held-out | Tokens | Time (s) |
|---|---|---|---|---|---|---|---|---|
| BonusCalc (run 1) | medium | 12 + 11 | 12/12 | success | 1 | 11/11 | 3228 | 86.4 |
| BonusCalc (run 2) | medium | 12 + 11 | 12/12 | success | 1 | 11/11 | 3179 | 47.3 |
| BonusCalc (run 3) | medium | 12 + 11 | 12/12 | success | 1 | 11/11 | 3186 | 14.9 |
| DayOfYear (run 1) | medium | 12 + 12 | 5/12 | success | 2 | 12/12 | 6811 | 70.2 |
| DayOfYear (run 2) | medium | 12 + 12 | 5/12 | success | 2 | 12/12 | 6237 | 23.2 |
| DayOfYear (run 3) | medium | 12 + 12 | 5/12 | success | 2 | 12/12 | 6333 | 25.1 |
| FizzBuzz (run 1) | easy | 10 + 10 | 10/10 | success | 1 | 10/10 | 1529 | 21.7 |
| FizzBuzz (run 2) | easy | 10 + 10 | 10/10 | success | 1 | 10/10 | 1635 | 9.9 |
| FizzBuzz (run 3) | easy | 10 + 10 | 10/10 | success | 1 | 10/10 | 1468 | 21.5 |
| GradeBook (run 1) | easy | 11 + 10 | 10/11 | dev_passed_holdout_failed | 2 | 8/10 | 7563 | 48.4 |
| GradeBook (run 2) | easy | 11 + 10 | 11/11 | success | 1 | 10/10 | 3087 | 28.3 |
| GradeBook (run 3) | easy | 11 + 10 | 11/11 | success | 1 | 10/10 | 2973 | 27.5 |
| InvoiceTotal (run 1) | hard | 11 + 11 | 0/11 | success | 2 | 11/11 | 10247 | 99.6 |
| InvoiceTotal (run 2) | hard | 11 + 11 | 0/11 | success | 2 | 11/11 | 8901 | 69.8 |
| InvoiceTotal (run 3) | hard | 11 + 11 | 11/11 | success | 1 | 11/11 | 3555 | 49.9 |
| LoanEmi (run 1) | hard | 10 + 10 | 0/10 | dev_passed_holdout_failed | 2 | 9/10 | 8294 | 68.4 |
| LoanEmi (run 2) | hard | 10 + 10 | 0/10 | dev_passed_holdout_failed | 2 | 9/10 | 8459 | 62.4 |
| LoanEmi (run 3) | hard | 10 + 10 | 0/10 | dev_passed_holdout_failed | 2 | 9/10 | 7911 | 52.0 |
| PackedCalc (run 1) | hard | 12 + 11 | 0/12 | exhausted | 4 | - | 20814 | 156.4 |
| PackedCalc (run 2) | hard | 12 + 11 | 0/12 | success | 3 | 11/11 | 17173 | 111.3 |
| PackedCalc (run 3) | hard | 12 + 11 | 8/12 | success | 3 | 11/11 | 14089 | 112.5 |
| StringTools (run 1) | medium | 11 + 10 | 1/11 | success | 2 | 10/10 | 5310 | 48.4 |
| StringTools (run 2) | medium | 11 + 10 | 1/11 | success | 2 | 10/10 | 5506 | 41.6 |
| StringTools (run 3) | medium | 11 + 10 | 1/11 | success | 2 | 10/10 | 6043 | 44.7 |

## Summary

- Runs with a verdict: **24** (programs: 8)
- Passed on the first attempt (dev and held-out): **9 of 24**
- Passed after one or more repairs: **10 of 24**
- Failed, out of attempts: **1**; passed dev but failed held-out: **4**
- Tokens used by the migration loop (test-input generation not included): 163531

## What went wrong

### GradeBook (run 1): dev_passed_holdout_failed after 2 attempt(s)

First failing case of the last attempt (input `1 0 0`):

```
expected: 'TOTAL=0001\nAVERAGE=  0.33\nGRADE=F\nRESULT=FAIL'
actual:   (not recorded for held-out cases; rerun validate.py on the final attempt)
```

### PackedCalc (run 1): exhausted after 4 attempt(s)

First failing case of the last attempt (input `0.015 1`):

```
expected: 'SUM=      1.01\nDIFF=     -0.99\nPROD=      0.01\nQUOT=      0.01'
actual:   'SUM=      1.01\nDIFF=     -0.98\nPROD=      0.02\nQUOT=      0.02'
```

### LoanEmi (run 1): dev_passed_holdout_failed after 2 attempt(s)

First failing case of the last attempt (input `100000 0 12`):

```
expected: 'EMI=      8,333.33\nTOTAL=     99,999.96\nINTEREST=          0.04'
actual:   (not recorded for held-out cases; rerun validate.py on the final attempt)
```

### LoanEmi (run 2): dev_passed_holdout_failed after 2 attempt(s)

First failing case of the last attempt (input `100000 0 12`):

```
expected: 'EMI=      8,333.33\nTOTAL=     99,999.96\nINTEREST=          0.04'
actual:   (not recorded for held-out cases; rerun validate.py on the final attempt)
```

### LoanEmi (run 3): dev_passed_holdout_failed after 2 attempt(s)

First failing case of the last attempt (input `100000 0 12`):

```
expected: 'EMI=      8,333.33\nTOTAL=     99,999.96\nINTEREST=          0.04'
actual:   (not recorded for held-out cases; rerun validate.py on the final attempt)
```

