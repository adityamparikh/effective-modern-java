# Benchmark: with skill vs. without skill

Runs by the author on 2026-11-27, Claude Opus 5.5 in Claude Code, one run per configuration per case. Each run got the same prompt and project. The only difference was whether the agent was told to read this skill first. The case definitions are in [`../evals/`](../evals).

## How it was graded

- **Programmatic checks:** every run's `src/main` compiled with `javac --release N -Xlint:rawtypes,unchecked` at the case's baseline. The project's tests ran with Maven or Gradle. For the inventory case, a legacy caller written against the original API was compiled against the result.
- **Objective assertions** (`evals/*/graders/`): graded by an independent agent that saw the two runs only as "run-A" and "run-B", randomly assigned. Where an assertion needed proof, the grader ran its own probes: adding a fourth sealed subtype to confirm the build breaks, measuring the 2 s deadline against an uninterruptible supplier, and checking `Money` equality and split sums.
- **Holistic score (1–10):** the same blind grader judged senior-engineer quality: correctness, API design, tests, and communication.

## Results (iteration 2, the published version)

| Case | Assertions with / without | Holistic with / without |
|---|---|---|
| `java17-shipping-calculator` | 7/7 · 7/7 | **9** · 8 |
| `java21-money-value-type` | 8/8 · 8/8 | **9** · 8 |
| `java21-price-aggregator` | 8/8 · 8/8 | 8 · **9** |
| `modernize-legacy-inventory` | 8/9 · 8/9 | **8** · 7 |
| `review-payment-processor` | 11/11 · 11/11 | **9** · 8 |
| **Total** | 97.8% · 97.8% | **8.6** · 8.0 (4 of 5 wins) |

Cost: about 11% more tokens and about 12% more wall time with the skill, from reading SKILL.md and references.

## What this means

- **A frontier model without the skill already passes almost every objective check.** It respects a Java 17 baseline, uses virtual threads on 21, and catches the classic review bugs. The skill's measurable effect is on quality, not on pass/fail.
- **Where the skill helped:**
  - stronger domain types (`Weight` and `StoreId` records, a scale-normalized `Money`);
  - migration paths through `@Deprecated` bridges instead of hard breaks;
  - characterization tests written before refactoring;
  - reviews tiered by severity, with a minimum set to fix before merge;
  - summaries that separate "breaks callers' compilation" from "runtime behavior changes".
- **Where it lost:** on the aggregator case, the run without the skill offered an unchecked API that was friendlier for a web layer, and it flagged client socket timeouts. Both points are now in the skill.

## What the first iteration taught us

Iteration 1 tied on assertions (97% vs 94%) and **lost** 2 of 4 holistic comparisons. Two failures traced back to the skill itself:

1. The "values are records, money is `BigDecimal`" defaults were applied to a refactor. The agent changed public return types and broke callers' compilation, although the user had asked to keep public behavior the same. The refactoring rules now say to keep public signatures and offer contract changes as a follow-up.
2. The skill's own virtual-thread example used a per-call `try (var executor = …)` with sequential `get(timeout)`. `ExecutorService.close()` waits for every task, so the timeout did not bound latency. The skill now teaches a long-lived executor with `invokeAll(tasks, timeout, unit)`.

An independent review also found eight factual errors, all now fixed. Among them:

- `ScopedValue` was described as being inherited by executor tasks; it isn't.
- An example did not compile.
- Flexible constructor bodies were missing their rule that only fields without an initializer can be assigned.
- `List.copyOf` was said to avoid copying unmodifiable views; it doesn't.
