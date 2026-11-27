# Effective Modern Java: a version-calibrated agent skill

An [agent skill](https://code.claude.com/docs/en/skills) that makes AI coding agents (Claude Code, Cursor, Copilot, Junie, and others) write, refactor and review **plain Java** the way a senior engineer would today. It applies **Effective Java's principles, mapped item by item onto Java 17, 21 and 25 LTS**, and **calibrates to the Java release your project actually builds with**.

It is not a Java tutorial, because the model already knows the language. It targets the three mistakes agents actually make:

1. **Code that doesn't compile on your JDK.** Agents write record patterns in a Java 17 build, `_` on Java 21, or `StructuredTaskScope` without `--enable-preview`. The skill reads `pom.xml`/`build.gradle(.kts)` first, gates every feature by release, and proves the result with `javac --release N`.
2. **Pre-2017 idioms** where a modern one is clearly better: getter/setter POJOs, `instanceof`-cast ladders, `Collectors.toList()`, `Date`, `e.printStackTrace()`, platform thread pools for blocking I/O.
3. **Effective Java advice that modern Java has refined or superseded.** For example, tagged classes become sealed types, hand-written `equals`/`hashCode` becomes records, `readObject` hardening becomes record deserialization, and `newFixedThreadPool` for I/O becomes virtual threads.

## What's inside

```
SKILL.md                      # baseline detection, release gates, opinionated defaults, workflows, self-check
references/
├── modern-java.md            # Java 17 → 25 feature guide: JEPs, final-in release, BAD/GOOD code, pitfalls,
│                             #   preview-only features, removed/withdrawn APIs, safe upgrade order
└── effective-java.md         # all 90 Effective Java (3rd ed.) items: Applies / Refined / Superseded + modern note,
                              #   plus worked before/after examples for the items modern Java changes most
evals/                        # 5 benchmark cases (claude plugin eval format) with graders
```

The agent loads `SKILL.md` when it writes or reviews Java. It pulls a reference only when it uses a newer feature, upgrades code, or needs the reasoning behind a rule.

## How it differs from other Java skills

- **Calibrated to your version, not to a single version.** It works on 17, 21 and 25 codebases and tells the agent exactly what is off-limits on each.
- **Effective Java as a cross-reference.** Each of the 90 items has a modern status, so reviews can cite `EJ 11` and readers can look up the reasoning.
- **Verification built in.** It runs the project build, or `javac --release N -Xlint:all` when there is no build.
- **Release facts checked at the source** (OpenJDK project and JEP pages, local `javap`) as of November 2026. JDK 26 and 27 finalized no language features. Structured concurrency, primitive patterns and lazy constants are still preview. String templates were withdrawn.

## Install

Personal (all projects):

```bash
git clone https://github.com/adityamparikh/effective-modern-java ~/.claude/skills/effective-modern-java
```

Per project:

```bash
git clone https://github.com/adityamparikh/effective-modern-java .claude/skills/effective-modern-java
```

Other agents that read `SKILL.md`-format skills can use the same directory.

## Evals

`evals/` holds five realistic cases, each a small Maven or Gradle project:

| Case | What it checks |
|---|---|
| `java17-shipping-calculator` | Does the agent notice a Java 17 baseline and still make the compiler enforce exhaustiveness? |
| `modernize-legacy-inventory` | Java 8 → 25 modernization that keeps callers compiling (checked against a legacy caller) and calls out behavior changes |
| `review-payment-processor` | Does a review catch the real bugs (equals/hashCode, `==` on strings, swallowed interrupts, check-then-act races, leaks, `double` money)? |
| `java21-price-aggregator` | Virtual-thread fan-out on 21 whose 2 s deadline holds even when a supplier ignores interrupts, without preview APIs |
| `java21-money-value-type` | A `Money` type with scale-insensitive equality, currency safety and cent-exact splitting |

Headline from the author's blind-graded runs: objective assertions tie at 97.8% with and without the skill, because the base model already passes almost every check. On blind holistic quality, the skill won **4 of 5** cases (mean 8.6 vs 8.0). See [`docs/benchmark.md`](docs/benchmark.md) for details and for what the first iteration got wrong.

Run them with Claude Code (these are real, billed model runs):

```bash
claude plugin eval . --scaffold --allow-tools Write,Edit,Bash
```


## Sources consulted

The guidance is original, written for this skill, and condensed into decision rules. No prose or code is reproduced from these sources. They are cited so you can read the full reasoning:

- Joshua Bloch, *Effective Java*, 3rd edition (Addison-Wesley, 2018). Item numbers are cited as `EJ n`.
- Irina Mariasova, "[Java Best Practices](https://blog.jetbrains.com/idea/2024/02/java-best-practices/)", The JetBrains Blog, 2024.
- Muaath Bin Ali, "Best Practices for Writing Clean Code in Java", JAVAPRO, November 2025.
- "[Java New Features by Version: Java 8 to Java 27](https://howtodoinjava.com/java/new-features/)", HowToDoInJava (accessed November 2026).
- OpenJDK JEPs and release pages for JDK 17–28 (`openjdk.org/jeps`, `openjdk.org/projects/jdk/N`).

This project is not affiliated with or endorsed by Joshua Bloch or the publishers of *Effective Java*. The name describes what the skill does: applying that book's principles to modern Java.

Where these sources disagree with current practice, the skill says so. For example, it replaces `e.printStackTrace()` with logging plus rethrow or recovery, and puts constants next to the code that uses them instead of in a global `Constants` class. It also qualifies the common claim that scoped values are shared with child threads: only `StructuredTaskScope` forks inherit them, and those are still preview.

## License

[Apache-2.0](./LICENSE). © Aditya Parikh.
