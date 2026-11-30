# Modern Java, 17 → 25: what to use, from which release, and how

Status verified against the OpenJDK project pages (`openjdk.org/projects/jdk/N/`) and JEP pages, November 2026. **Latest LTS: Java 25** (GA 2025-09-16). JDK 26 (2026-03) and 27 (2026-09) are non-LTS and finalized **no new language features**. 27 changed runtime defaults instead: G1 everywhere (JEP 523) and compact object headers on (JEP 534). The next planned LTS is Java 29 (Sept 2027, per Oracle's roadmap, subject to change).

Rule of thumb: use a feature only if it's **final** in the project's `--release`. Preview features need `--enable-preview` at compile *and* run time, and their APIs change between releases (structured concurrency changed shape in 21, 25, 27) — not for production baselines.

## Contents

- [Release gates (pointer + JEP index)](#gates)
- [Java 17 baseline: the traps](#j17)
- [Java 9–16 APIs already in a 17 baseline](#j9)
- [Java 18–21](#j21)
- [Java 22–25](#j25)
- [Still preview / not yet final](#preview)
- [Removed, deprecated, withdrawn — don't generate these](#avoid)
- [Mechanical idioms: find them, convert them without changing behavior](#idioms)
- [Upgrading code: a safe order of operations](#upgrade)

<a id="gates"></a>
## Release gates

Which release finalized each feature is in the **Release gates table in SKILL.md**, the single source of truth. JEP numbers for looking things up: `var` 286 · switch expressions 361 · text blocks 378 · `instanceof` patterns 394 · records 395 · sealed 409 · UTF-8 default 400 · `{@snippet}` 413 · record patterns 440 · pattern `switch` 441 · sequenced collections 431 · virtual threads 444 · `_` 456 · FFM 454 · Markdown doc comments 467 · gatherers 485 · no pinning on `synchronized` 491 · Class-File API 484 · scoped values 506 · flexible constructor bodies 513 · module imports 511 · compact source files 512 · KDF 510 · HTTP/3 517.

<a id="j17"></a>
## Java 17 baseline: the traps, not the tutorial

**Records (16)**
- Shallowly immutable: copy collection components in the compact constructor (`tags = List.copyOf(tags)`), and avoid array components.
- The generated `toString` prints every component, so override it when one is secret.
- Accessors are `lo()`, not `getLo()`. That breaks callers when you convert an existing class (Jackson ≥ 2.12 handles records natively).
- Records can't extend a class or add instance fields, and are implicitly `final`. Not suitable for JPA entities.
- Local records make good intermediate tuples inside a method.

**Sealed types (17)**
- Permitted subtypes must be `final`, `sealed` or `non-sealed`; `permits` can be omitted when they're in the same file.
- A sealed result type (`Approved | Declined | Pending` records) is a clean alternative to checked exceptions for expected business outcomes.
- On **17**, pattern `switch` is preview. Get the compile-time guarantee with an abstract method on the interface, or a visitor. An `instanceof` chain ending in `throw` compiles, but a new subtype reaches the `throw` at runtime.

**Switch expressions (14):** use `yield` to return from a block arm. Never add `default` to an enum or sealed switch "to be safe", because it disables the exhaustiveness check.

**Text blocks (15):** indentation is stripped relative to the closing `"""`; `\` at a line end joins lines; `\s` keeps a trailing space. They don't make string-built SQL or JSON safe: use parameters or a JSON library. Converting wrapped one-line prose has its own traps: see [idioms](#idioms).

**`var` (10):** fine when the right-hand side shows the type. `var list = new ArrayList<>()` infers `ArrayList<Object>`.

<a id="j9"></a>
## Java 9–16 APIs already in a 17 baseline

Models trained on Java 8 code still hand-roll these. On any 17+ baseline, reach for them:

| Instead of | Use | Since |
|---|---|---|
| `Collections.unmodifiableList(new ArrayList<>(Arrays.asList(…)))` | `List.of(…)`, `Set.of`, `Map.of`, `Map.entry` (null-hostile) | 9 |
| a filter-then-break loop over a sorted stream | `takeWhile` / `dropWhile` | 9 |
| `x == null ? Stream.empty() : Stream.of(x)` | `Stream.ofNullable(x)` | 9 |
| copying into a new list then wrapping | `List.copyOf`, `Collectors.toUnmodifiableList()` | 10 |
| `optional.get()` | `optional.orElseThrow()` | 10 |
| `!optional.isPresent()` | `optional.isEmpty()` | 11 |
| `s.trim().isEmpty()`, hand-written padding loops | `isBlank`, `strip` (Unicode-aware, unlike `trim`), `repeat`, `lines` | 11 |
| reading a file via a `BufferedReader` loop | `Files.readString` / `Files.writeString` | 11 |
| `HttpURLConnection` or a third-party client for simple calls | `java.net.http.HttpClient` | 11 |
| two passes to get two aggregates | `Collectors.teeing` | 12 |
| hand-rolled "25K"/"3M" formatting | `NumberFormat.getCompactNumberInstance` | 12 |
| byte-by-byte file comparison | `Files.mismatch` (`-1L` when equal) | 12 |
| `if (o instanceof T) { T t = (T) o; … }` | `if (o instanceof T t)` | 16 |
| `.collect(Collectors.toList())` | `.toList()` (unmodifiable; allows nulls, unlike `toUnmodifiableList`) | 16 |

<a id="j21"></a>
## Java 18–21

### Pattern matching for `switch` + record patterns (21)

```java
BigDecimal fee(Payment p) {
    return switch (p) {
        case Card(var amount, var network) when network == Network.AMEX -> amount.multiply(AMEX_RATE);
        case Card(var amount, _)                                     -> amount.multiply(CARD_RATE);  // `_` needs 22+
        case BankTransfer _                                          -> FLAT_TRANSFER_FEE;
        case Refund _                                                -> BigDecimal.ZERO;
    };
}
```

On **21** exactly, `_` isn't available — write `case Card(var amount, var network)` / `case BankTransfer t` and leave the binding unused.

Rules worth knowing:
- Order matters: a more specific case (`when` guard, subtype) must come before the general one, or it's a dominance compile error.
- `case null ->` handles null explicitly; without it, `switch` on `null` throws NPE (as before).
- Exhaustive over sealed types: no `default`. A class compiled against an older hierarchy throws `MatchException` at runtime if a new subtype appears.
- Nested patterns deconstruct deeply: `case Line(Point(var x1, var y1), Point p2) ->`.
- Prefer a type pattern (`case Card c`) when you need most components; deconstruct when you need one or two.

### Sequenced collections (21)

```java
// BAD                                   // GOOD (21+)
list.get(0)                              list.getFirst()
list.get(list.size() - 1)                list.getLast()
linkedHashMap.entrySet().iterator().next()   linkedHashMap.firstEntry()
Collections.reverse(copy)               list.reversed()     // a view, not a copy
```

`getFirst()` on an empty list throws `NoSuchElementException` (not `IndexOutOfBoundsException`). `reversed()` is a live view; copy it (`List.copyOf(list.reversed())`) if you need a snapshot. Declare `SequencedMap<K, V>` / `SequencedCollection<E>` in signatures when ordering is part of the contract.

### Virtual threads (21)

Use for **many concurrent blocking tasks** (HTTP calls, JDBC, file I/O). Not faster for CPU-bound work.

```java
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    List<Future<Quote>> futures = suppliers.stream()
            .map(supplier -> executor.submit(() -> supplier.quote(sku)))
            .toList();
    // collect results...
}   // close() waits for submitted tasks: fine for batch jobs, risky for latency-bound calls
```

For latency-bound fan-out (a web request calling N suppliers with a deadline), use a long-lived executor and `invokeAll(tasks, timeout, unit)`. It cancels whatever hasn't finished by the deadline, so a callee that ignores interrupts can't stall the caller. See worked example D in `effective-java.md`.


Guidance:
- One virtual thread per task; **don't pool** them and don't size "virtual thread pools".
- Limit concurrent access to a scarce resource with a `Semaphore` (or the connection pool itself).
- Avoid caching expensive objects in `ThreadLocal` — with a thread per task, nothing gets reused. Use `ScopedValue` (25) for context.
- **Pinning on 21–23:** blocking I/O inside a `synchronized` block/method pins the carrier thread. In code that will run on virtual threads, guard blocking sections with `ReentrantLock`. Fixed in 24 (JEP 491); remaining pinning cases are native frames and class initialization.
- Spring Boot 3.2+: `spring.threads.virtual.enabled=true` instead of hand-rolled executors.
- `Thread.ofVirtual().name("worker-", 0).start(task)` when you need a raw thread.

### UTF-8 by default (18)

`FileReader`, `Files.readString` and `new String(bytes)` default to UTF-8 everywhere. Still pass `StandardCharsets.UTF_8` explicitly where an API takes a charset.

<a id="j25"></a>
## Java 22–25

### Unnamed variables and patterns `_` (22)

```java
try { return Integer.parseInt(s); } catch (NumberFormatException _) { return DEFAULT; }
map.forEach((_, value) -> process(value));
for (var _ : batch) count++;
case Point(var x, _) -> x;
case Circle _, Square _ -> "curved or square";
```

Use only where the binding is genuinely irrelevant. A swallowed exception named `_` is still a swallowed exception — add a comment if the reason isn't obvious.

### Stream gatherers (24)

```java
List<List<Reading>> batches = readings.stream().gather(Gatherers.windowFixed(100)).toList();
List<Double> movingAvg = prices.stream()
        .gather(Gatherers.windowSliding(3))
        .map(window -> window.stream().mapToDouble(Double::doubleValue).average().orElseThrow())
        .toList();
List<Result> results = urls.stream()
        .gather(Gatherers.mapConcurrent(16, this::fetch))   // bounded concurrency on virtual threads, keeps order
        .toList();
```

Built-ins: `windowFixed`, `windowSliding`, `fold`, `scan`, `mapConcurrent`. Write a custom `Gatherer` only when no built-in or collector fits.

### Scoped values (25)

```java
private static final ScopedValue<RequestContext> CONTEXT = ScopedValue.newInstance();

void handle(Request req) {
    ScopedValue.where(CONTEXT, RequestContext.from(req)).run(() -> service.process(req));
}
// deep in the call stack:
RequestContext ctx = CONTEXT.get();
```

Immutable, with a lifetime bounded by `run`/`call`: the right replacement for `ThreadLocal` when passing context down a call chain on the same thread. **It is not inherited by tasks submitted to an executor** (including `newVirtualThreadPerTaskExecutor`). Only `StructuredTaskScope` forks inherit bindings, and those are preview through 27. Re-bind it inside the submitted task if the task needs it. Logging MDC, Spring Security and transaction context still use `ThreadLocal`, so don't try to replace those.

### Flexible constructor bodies (25)

Statements before `super(...)`/`this(...)` can validate, compute arguments, or assign this class's fields before the superclass constructor runs. The prologue can't read `this` (no instance method calls, no field reads), and it may assign only fields **without an initializer**: `private int n = 1;` followed by `this.n = v;` before `super()` fails with "cannot assign initialized field".

```java
public class Employee extends Person {
    private final EmployeeId id;
    public Employee(String name, EmployeeId id) {
        Objects.requireNonNull(id, "id");
        this.id = id;            // allowed: initializing own field before super
        super(name);
    }
}
```

### Module imports & compact source files (25)

`import module java.base;` and `void main() { IO.println("hi"); }` (run with `java Hello.java`; compact files implicitly import `java.base`) are for scripts, prototypes and teaching. In application code keep explicit imports: module imports can make simple names ambiguous, e.g. `List` from `java.util` vs `java.awt` with `java.desktop`.

<a id="preview"></a>
## Still preview / not yet final (as of JDK 27, Nov 2026)

| Feature | Status | Notes |
|---|---|---|
| Structured concurrency (`StructuredTaskScope`) | Preview in 25 (JEP 505), 26, 27; **final targeted for 28** (JEP 543, GA March 2027) | API shape changed across previews (`open()` + `Joiner` in 25). Don't use on an LTS baseline without `--enable-preview`. Use virtual-thread executors with timeouts instead. |
| Primitive types in patterns | Preview (25: JEP 507 → 27) | `case int i` etc. Don't use. |
| Stable values / lazy constants | Preview (25: JEP 502 "StableValue"; renamed `LazyConstant` in 26) | Use the holder-class idiom or double-checked locking for lazy init. |
| PEM encodings | Preview 25–27; final targeted 28 | |
| Vector API | Incubator | |
| Value objects (Valhalla) | Preview targeted 28 (JEP 401) | Not available on any LTS. |

<a id="avoid"></a>
## Removed, deprecated, withdrawn — don't generate these

| Don't write | Why | Instead |
|---|---|---|
| `STR."Hello \{name}"` | String templates were **withdrawn** (JEP 465), removed in 23 | `"Hello %s".formatted(name)`, `String.format`, `MessageFormat`, concatenation |
| `@Override protected void finalize()` | Deprecated for removal (JEP 421, 18) | `AutoCloseable` + try-with-resources; `Cleaner` as safety net |
| `System.setSecurityManager`, `AccessController.doPrivileged` | Security Manager permanently disabled (JEP 486, 24) | OS/container-level sandboxing |
| `Thread.stop/suspend/resume` | Throw `UnsupportedOperationException`; `suspend`/`resume` gone in 23, `stop` gone in 26 | Interruption + cooperative cancellation |
| `new Integer(5)`, `new Long(…)` | Deprecated for removal (since 9/16) | `Integer.valueOf`, autoboxing |
| `sun.misc.Unsafe` memory access | Deprecated for removal (JEP 471, 23); warns at runtime from 24 | `VarHandle`, FFM API |
| Reflection writing `final` fields | Warns from 26 (JEP 500, "prepare to make final mean final") | Constructors/factories; configure libraries that do this |
| JNI for new native bindings | Warns from 24 without `--enable-native-access` (JEP 472) | FFM API (22) |
| `Date`, `Calendar`, `SimpleDateFormat` | Mutable, not thread-safe, error-prone (not deprecated) | `java.time` — `Instant`, `LocalDate`, `ZonedDateTime`, `DateTimeFormatter` (thread-safe) |
| `Vector`, `Hashtable`, `Stack`, `StringBuffer` | Legacy synchronized collections | `ArrayList`, `HashMap`/`ConcurrentHashMap`, `ArrayDeque`, `StringBuilder` |
| `-XX:+ZGenerational` | Non-generational ZGC removed (24) | `-XX:+UseZGC` is generational |
| `javax.xml.bind.*` (JAXB), `javax.xml.ws.*` (JAX-WS), `javax.annotation.*` | Java EE modules removed from the JDK in 11; `ClassNotFoundException` at runtime | Add the Jakarta artifacts (`jakarta.xml.bind-api` plus a runtime such as `org.glassfish.jaxb:jaxb-runtime`) as dependencies |
| `new ScriptEngineManager().getEngineByName("nashorn")` | Nashorn removed in 15; returns `null` | The standalone `org.openjdk.nashorn:nashorn-core`, or GraalJS |
| `field.setAccessible(true)` on JDK internals | Strong encapsulation (JEP 403, 17): `InaccessibleObjectException` | A supported API, or a newer library version; `--add-opens` only as a stopgap |
| `strictfp` | No effect since 17 (JEP 306); javac warns | Delete it |

<a id="idioms"></a>
## Mechanical idioms: find them, convert them without changing behavior

This sweep belongs to **every** refactor, modernize or review pass, not only to a release upgrade. A codebase already on 25 that uses records and pattern `switch` can still be full of pre-17 forms, often in code the formatter wrapped. Grep for them instead of judging from a sample (`git grep -nE`, POSIX classes because `\s` and `\b` are not portable in `git grep -E`):

| Old form | `git grep -nE` pattern | Convert to |
|---|---|---|
| String literals concatenated across lines (google-java-format puts the `+` at the start of the line) | `'^[[:space:]]*\+[[:space:]]*"'` and `'"[[:space:]]*\+[[:space:]]*$'` | Text block. This includes annotation attributes such as `@Operation(description = …)`, because text blocks are compile-time constants |
| `instanceof` then a cast | `'instanceof [A-Z][[:alnum:]_.<>?]*\)'` | `instanceof T t` |
| Statement `switch` | `'^[[:space:]]*case [^>]*:[[:space:]]*$'` | `switch` expression (no `default` over enums/sealed types you own) |
| Single-letter or placeholder names (SKILL.md Step 2, **Names**) | `'[^[:alnum:]_.][a-z][[:space:]]*->'` (a one-letter lambda parameter), `'\([a-z][0-9]?,[[:space:]]*[a-z][0-9]?\)[[:space:]]*->'` (two of them), `'[[:alnum:]_>] [a-z][[:space:]]*[=:;,)]'` (a one-letter local, loop variable or parameter), then `git grep -nw` for each placeholder (`tmp`, `res`, `obj`, `val`, `data`). Skip the short names SKILL.md allows: `int i`, `catch (… e)`, `x`/`y` | A name for what the value holds, or a method reference. Pin a bound parameter's external name before renaming it (see SKILL.md Pitfalls) |
| JSON/XML packed onto one line | `'\\"[A-Za-z_]+\\"[[:space:]]*:'` (escaped JSON keys), `'"<[a-z?]'` (XML in a literal); also read existing text blocks | An indented text block, when whitespace is insignificant to the consumer (see below) |
| `Collectors.toList()` | `'Collectors\.toList\(\)'` | `toList()` when the result is never mutated |
| Manual close in `finally` | `'finally[[:space:]]*\{'`, then read the block | try-with-resources |

Only literal-only chains are text-block candidates. `"Indexed " + count + " docs"` is not, so leave it or use `formatted`.

**Wrapped one-line prose: keep the value identical.** Most concatenated literals in real code are not multi-line text at all. They are one long sentence wrapped to fit the line length. A naive text block changes the string:

```java
// BEFORE — one line of text, wrapped in source
@Tool(description = "Search the catalog by keyword. Quote phrases"
    + " such as \"red shoe\" to match them exactly.")

// BAD — the value now has a newline instead of the space after "phrases",
// and a trailing newline
@Tool(description = """
    Search the catalog by keyword. Quote phrases
    such as "red shoe" to match them exactly.
    """)

// GOOD — identical value: `\` joins lines, the space goes before it,
// the closing delimiter sits on the last content line
@Tool(description = """
    Search the catalog by keyword. Quote phrases \
    such as "red shoe" to match them exactly.""")
```

- Trailing spaces are stripped from each line *before* escapes are processed, but a space followed by `\` is not trailing, so it survives.
- The common leading indentation is stripped. A space at the start of the first line must become `\s`, and a space that began a continuation piece belongs at the end of the previous line, before its `\`.
- `\"` is no longer needed inside a text block, except for a `"` directly before the closing `"""`, which must stay escaped.
- **Genuinely multi-line text** (`"Usage:\n" + "  search <q>\n"`) becomes a plain text block. Then a closing `"""` on its own line *is* the trailing `\n` the original had.
- **Structured payloads: pretty-print them, but only where whitespace carries no data.** Once JSON or XML lives in a text block, lay it out for the reader. Indent nested JSON two spaces and keep a flat record or a scalar array on one line when it fits. Put one record per line in an array of records. Put one XML element per line. This is safe when the consumer parses the payload, because JSON ignores whitespace between tokens and XML loaders such as Solr's ignore whitespace between elements. It is not safe for a string that is sent or compared verbatim: tool or API descriptions, golden-file expectations, signatures, or XML with `xml:space="preserve"` or mixed content. Keep number tokens exactly as written (`1.1234567890123` must not become `1.12345678901`). To prove the change, parse the old and new forms and compare the values (`json.loads(..., parse_float=str)` compares numbers as text). Then run the tests that consume the payloads.
- **Prove it.** Constant expressions are folded into the class file, so compile before and after and compare the string constants, for example `javap -v` and diff the `Utf8` entries. Alternatively, assert the old and new values equal in a throwaway test. The value can reach other systems (MCP and OpenAPI descriptions, log parsers, golden-file tests) without a test in this repo noticing.

<a id="upgrade"></a>
## Upgrading code: a safe order of operations

**Which target.** Move LTS to LTS. A team on 17 can go straight to 25: one round of testing instead of two, and everything from 18–25 at once. Run CI on the newest non-LTS JDK as well, so removals and new warnings show up early. **Libraries** that other teams consume keep a lower minimum (often 17) and test on newer JDKs. Where a newer API really matters, ship a multi-release JAR (`META-INF/versions/N/`) or branch on `Runtime.version().feature()`, rather than raising everyone's baseline.

When asked to modernize code to a newer baseline, apply mechanical, behavior-preserving changes first, then semantic ones — with tests passing between steps:

1. Raise `--release` / toolchain; fix compile errors and new warnings (`-Xlint:all`). Remove uses of removed APIs (table above).
2. Mechanical idioms (no behavior change; also do this on a pass that keeps the release, see [idioms](#idioms)): diamond/`var` where obvious, enhanced `for`, try-with-resources, `instanceof` patterns, switch expressions, text blocks, `Stream.toList()` **only where the result isn't mutated afterwards** (it's unmodifiable — `Collectors.toList()` results often are mutated).
3. Internal type modernization: new private/internal records, enums for type codes, sealed hierarchies for closed sets. Converting a **public** value class to a record is a contract change (getter names change, setters vanish), so it belongs in step 4. Before converting any class, check that no setters are used, it has no inheritance, all-fields `equals` matches the intended semantics, and the frameworks in use support records.
4. Contract changes, called out explicitly and only when the user wants API changes (otherwise offer them, with `@Deprecated` bridges): public class → record, `null` → empty collection/`Optional`, `double` money → `BigDecimal`, `Date` → `java.time`, checked → unchecked exceptions.
5. Concurrency: thread pools for blocking I/O → virtual threads (21+); review `synchronized` + blocking when the code *runs* on 21–23 (the runtime JDK decides pinning, not `--release`); `ThreadLocal` context → `ScopedValue` (25).

OpenRewrite's `org.openrewrite.java.migrate.UpgradeToJava21` / `UpgradeToJava25` recipes automate much of steps 1–2 for large codebases.
