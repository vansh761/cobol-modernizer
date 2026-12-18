# COBOL → Java Modernization Agent

**Result:** on 8 COBOL programs x 3 runs, an LLM migration to Java passed on the first attempt in 38% of runs and in 79% after a self-correction loop, scored against the output of the real compiled COBOL program. Counting only the dev tests would have reported 96%: a held-out set the model never sees caught four repairs that fit the dev examples and were wrong. One program (LoanEmi) fails in all three runs on a legacy unsigned-field quirk. Eight small programs I wrote, three runs each, one model; details and limitations below.

An AI-driven code modernization pipeline: ingests legacy COBOL, migrates it
to modern Java, and proves the migration preserves business logic by
diffing behavior against the *actual running* legacy program - not just
checking that the new code compiles.

## Milestone 1 — Core loop, no LLM (done)

Before spending any API calls on generation, this milestone proves the
**validation mechanics** work end to end:

1. `samples/cobol/BonusCalc.cbl` - a real tiered employee-bonus calculator,
   compiled and run with **GnuCOBOL** to produce genuine golden output
   (`samples/cobol/golden_outputs.json`). This is not hand-computed
   "expected" data - it's the actual stdout of the actual compiled COBOL
   binary.
2. `samples/java/BonusCalc_v1_buggy.java` - a hand-written Java migration
   containing one deliberately realistic bug: the two branches of the
   senior-tier salary check got swapped. It **compiles perfectly** and
   passes 3 of 5 cases - this is the exact bug class that AST/syntax
   validation can never catch, and the reason behavioral diffing against
   real legacy output is the project's core differentiator.
3. `scripts/validate.py` - compiles the candidate Java, runs it against
   every golden case, and diffs stdout byte-for-byte. Run against the
   buggy version, it correctly fails 2/5 cases with a clear expected-vs-
   actual report. Run against `BonusCalc_v2_fixed.java` (branches
   corrected), it passes 5/5.
4. `sandbox/Dockerfile.java` + `sandbox/run_java_sandbox.sh` - the real
   locked-down execution path (`--network=none`, memory/CPU caps,
   read-only filesystem, non-root user) for when LLM-generated code is
   being executed for real, not just hand-written proof code.

### Run it yourself

```bash
# Compile & run the real COBOL to see the golden output get generated:
cd samples/cobol
cobc -x BonusCalc.cbl
echo "500000.00 12" | ./BonusCalc

# Validate the buggy migration - watch it fail on exactly the cases
# that exercise the swapped branch:
python3 scripts/validate.py samples/java/BonusCalc_v1_buggy.java \
    --golden samples/cobol/golden_outputs.json

# Validate the fixed migration - full pass:
python3 scripts/validate.py samples/java/BonusCalc_v2_fixed.java \
    --golden samples/cobol/golden_outputs.json

# Same, via the real Docker sandbox (needs Docker + built image):
docker build -f sandbox/Dockerfile.java -t cobol-modernizer-java-sandbox .
python3 scripts/validate.py samples/java/BonusCalc_v2_fixed.java \
    --golden samples/cobol/golden_outputs.json --docker
```

### What this proves

The whole point of this project is that **a successful compile is not
proof of correctness.** `BonusCalc_v1_buggy.java` is clean, readable,
idiomatic Java that any code reviewer would probably approve on sight -
and it silently pays the wrong bonus to every senior employee under the
salary threshold. Only running it against the real legacy program's
actual output catches that. Milestone 1 proves that check works, by hand,
before a single dollar is spent on an LLM call.

## The self-correction loop (M4)

```mermaid
flowchart TD
    S([start]) --> G[generate]
    G --> V["validate_dev<br/>(Docker sandbox)"]
    V -- all dev cases pass --> H["holdout_check<br/>(never shown to the model)"]
    V -- "fail, attempts left" --> R["repair<br/>(compile errors, or real-vs-actual output diff)"]
    R --> V
    V -- "fail, out of attempts" --> X[give_up]
    H --> E([end])
    X --> E
```

- **Feedback comes only from the dev set**: javac errors, or the real COBOL output beside the model's output with the first differing character marked.
- **The holdout set is scored once**, only after dev passes, and nothing exclusive to it is ever sent to the model. A model that memorizes dev answers passes dev and then fails holdout; the outcome `dev_passed_holdout_failed` records exactly that.
- Every attempt is logged to `samples/java/generated/<Program>_loop_trace.json` (tokens, latency, failing cases, suspected hard-coding).

```bash
sudo apt-get install -y python3-venv
python3 -m venv .venv && . .venv/bin/activate && pip install -r requirements.txt
python3 scripts/loop.py samples/cobol/BonusCalc.cbl
```

Flags: `--start-from FILE` begins from an existing attempt (for example a previously failing one) so recovery can be demonstrated on a real failure; `--warm` reuses one sandbox container for the whole run; `--local` validates with host javac (development only).

**Sandbox modes and the isolation trade-off.** Default (cold): every validation runs in a fresh container (no network, read-only root, non-root user, dropped capabilities, memory/CPU/PID caps). `--warm`: one container per loop run, reused through `docker exec`, with the same flags and *no host directories mounted* (job files stream in over stdin). The cost is that consecutive jobs within one run share a container, so after every job all stray processes are killed and the job directory is wiped; a new run always gets a new container. Warm mode exists because on a slow disk creating and removing a container cost about 20 s each while `docker exec` cost about 0.1 s.

**An incident worth knowing about.** An early run reported a held-out score of 0/11 and "caught overfitting". The generated code actually passed 11/11: the sandbox had timed out and the validator counted that as failed tests. The loop now separates sandbox failures from test failures. They are retried once and otherwise reported as `infra_error` (no verdict), never as a failure of the code.

## Benchmark (M5)

Eight COBOL programs, each chosen to exercise a different legacy-language trap. The expected output for every test case is produced by the real compiled program (GnuCOBOL); an LLM only proposes the *inputs*.

| Program | Level | What it tests |
|---|---|---|
| FizzBuzz | easy | `PERFORM VARYING`, `EVALUATE`, `DIVIDE ... REMAINDER`, edited pictures |
| GradeBook | easy | rounding at grade boundaries, leading zeros on `DISPLAY`, pass/fail rules |
| BonusCalc | medium | nested `IF`, `ROUNDED`, numeric-edited output, a silent-overflow quirk (quarantined) |
| DayOfYear | medium | `REDEFINES` + `OCCURS` tables, leap-year rule, date validation |
| StringTools | medium | intrinsic functions, `INSPECT`, reference modification, fixed-length fields |
| InvoiceTotal | hard | floating currency editing (`$$$,$$$,$$9.99`), rounded percentages, bulk-discount threshold |
| PackedCalc | hard | `COMP-3` packed decimal, `ON SIZE ERROR`, floating-minus editing |
| LoanEmi | hard | compound interest where intermediate field precision changes the answer |

```bash
python3 scripts/benchmark.py                    # all programs; resumable, results saved after every run
python3 scripts/benchmark.py --only LoanEmi     # one program
python3 scripts/benchmark.py --repeat 3         # the LLM is not deterministic; repeat for a rate
python3 scripts/benchmark.py --report-only      # rebuild benchmark/RESULTS.md from results.json
```

How to read the numbers: a run is a **first-try success** only if attempt 1 passes both the dev set and the held-out set. A run that errored (rate limit, sandbox failure) is retried next time and is never counted as a failure of the model. Everything that did not pass is listed in `RESULTS.md` with the first failing case (expected vs actual). Hints in `benchmark/manifest.json` keep generated inputs inside each program's field capacities, so a failure means the Java did not match the legacy output and not that the legacy program was fed garbage. Test inputs are never allowed to leak expected outputs to the model.

### Results

8 programs x 3 runs, model `openai/gpt-oss-120b`. Expected outputs come from the real compiled GnuCOBOL program; the held-out half of the cases is never shown to the model. Full table and failure details: `benchmark/RESULTS.md`.

| | Runs passing |
|---|---|
| First attempt (dev + held-out) | 9 / 24 (38%) |
| After self-correction (dev + held-out) | 19 / 24 (79%) |
| Dev tests only, ignoring held-out | 23 / 24 (96%) |

By difficulty, the final pass rate was easy 5/6, medium 9/9, hard 5/9; the first-attempt pass rate was easy 5/6, medium 3/9, hard 1/9. Repair turned 10 first-attempt failures into passes. Four repairs passed every dev test and still failed held-out, so reporting dev results alone would have overstated success by 17 percentage points (96% vs 79%, two views of the same 24 runs).

**What failed**

- **LoanEmi (0/3):** the same held-out case fails in all three runs (`100000 0 12`). The result field is unsigned (`PIC 9(9)V99`), so COBOL prints `INTEREST= 0.04` where the Java prints `-0.04`. The truncated monthly payment leaves the total 0.04 short of the principal, so the Java is arguably the mathematically correct one: this benchmark scores bug-for-bug equivalence with the legacy program. No dev case has a 0% rate (the lowest is 3.33), so the repair loop never sees the failure. That is a coverage gap in test generation, not something the model was shown and missed.
- **GradeBook (1 of 3 runs):** edit-picture leading zero (`0.33` printed as `.33`). It did not recur in the other runs.
- **PackedCalc (1 of 3 runs exhausted):** truncation vs rounding on a `MOVE` to a 2-decimal field. The other two runs repaired it.
- **DayOfYear and StringTools:** attempt 1 failed dev in all three runs of each (5/12 and 1/11 dev cases passed), and repair fixed both every time. This weakness is stable, not random.

**Limitations**

- Eight small programs I wrote, three runs each, one model. Runs are not independent (same prompts, same cached test cases), so treat the percentages as indicative, not as confidence intervals.
- Wall-clock times include free-tier rate-limit waits and are not a speed measure. One pass over the eight programs takes roughly ten minutes.
- Token counts cover the migration loop only, not test-input generation.
- Held-out failures record the case id but not the model's actual output. To see it, rerun `scripts/validate.py` on the final attempt in `benchmark/<Program>/run<N>/`.
- Small programs say little about full mainframe systems.


## Known limitations and future work

- **Test generation misses boundary inputs.** The LLM proposes inputs, and nothing asks it for edge values such as a 0% rate. LoanEmi fails 3 of 3 runs on exactly such a case (`100000 0 12`), which appears only in the held-out set, so the repair loop never sees it. Planned: ask the generator for boundary values explicitly and report that as a separate "v2" benchmark row, so the v1 numbers stay as they are.
- **Held-out failures do not record the model's actual output**, only the case id. `loop.py` should store it at held-out time.
- **Legacy defects are a human decision.** The benchmark scores bug-for-bug equivalence (LoanEmi's unsigned sign loss, BonusCalc's silent overflow, which is quarantined in `golden_quirks.json`). A real migration would choose per quirk whether to replicate or fix it.
- **Scope of supported COBOL.** Single-file programs that read stdin and print to stdout. Copybooks, file I/O, CICS, DB2 and JCL are not handled.
- **This is a command-line pipeline, not a hosted service.** There is no web interface or API for uploading COBOL.
- **Small, non-independent sample.** Eight programs, three runs, one model.

## Setup

```bash
# Debian/Ubuntu
sudo apt-get install gnucobol4 default-jdk-headless

# Verify
cobc --version
javac --version
```

No paid APIs, no cloud services - everything in this milestone runs
entirely local and free.

## Roadmap

- [x] **M1** — Core loop, no LLM: AST/compile validation + Docker sandbox + golden-output diffing, proven by hand
- [x] **M2** — LLM generation, single pass (Groq free tier). Attempt 1 compiled but failed 0/5: the model changed a string literal (`"SALARY="` → `"SALARY= "`) and justified it with a false claim about COBOL's DISPLAY. Business logic was correct; only behavioral diffing against real COBOL output caught it.
- [x] **M3** — Automated test generation grounded in real COBOL: an LLM proposes inputs (never sees outputs), the compiled legacy program produces the expected outputs, cases are split into dev / held-out sets, and legacy quirks (e.g. silent PIC overflow) are quarantined for a human decision
- [x] **M4** — Self-correction loop (LangGraph) with a held-out set. Real run: a failing LLM attempt (0/12 dev cases) was repaired in one iteration to 12/12 dev and 11/11 held-out (trace: `samples/java/generated/seeded/`). Benchmark numbers over eight programs are in M5.
- [x] **M5** — Benchmark over 8 COBOL programs x 3 runs: 38% first-attempt pass, 79% after self-correction, 96% if only dev tests were counted (see Benchmark > Results).
- [x] **M6** — Polish + final README (summary, results, limitations, future work)
