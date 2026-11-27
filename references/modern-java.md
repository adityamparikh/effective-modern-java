# Modern Java, 17 → 25: what to use, from which release, and how

Status verified against the OpenJDK project pages (`openjdk.org/projects/jdk/N/`) and JEP pages, November 2026. **Latest LTS: Java 25** (GA 2025-09-16). JDK 26 (2026-03) and 27 (2026-09) are non-LTS and finalized **no new language features**. 27 changed runtime defaults instead: G1 everywhere (JEP 523) and compact object headers on (JEP 534). next planned LTS is Java 29 (Sept 2027, per Oracle's roadmap, subject to change).

Rule of thumb: use a feature only if it's **final** in the project's `--release`. Preview features need `--enable-preview` at compile *and* run time, and their APIs change between releases (structured concurrency changed shape in 21, 25, 27) — not for production baselines.

## Contents

- [Release gate table](#gates)
- [Java 17 baseline features](#j17)
- [Java 9–16 APIs already in a 17 baseline](#j9)
- [Java 18–21](#j21)
- [Java 22–25](#j25)
- [Still preview / not yet final](#preview)
- [Removed, deprecated, withdrawn — don't generate these](#avoid)
- [Upgrading code: a safe order of operations](#upgrade)

<a id="gates"></a>
## Release gate table

| Feature | JEP | Final in | Typical use |
|---|---|---|---|
| `var` local variables | 286 | 10 | Obvious-type locals |
| Switch expressions (`->`, `yield`) | 361 | 14 | Multi-way value selection |
| Text blocks | 378 | 15 | Multi-line SQL/JSON/HTML literals |
| Pattern matching for `instanceof` | 394 | 16 | Test-and-bind instead of cast |
| Records | 395 | 16 | Immutable data carriers |
| `Stream.toList()` | — | 16 | Unmodifiable stream result |
| Sealed classes/interfaces | 409 | 17 | Closed hierarchies |
| UTF-8 by default | 400 | 18 | Default charset everywhere |
| `{@snippet}` in Javadoc | 413 | 18 | Code samples in docs |
| Record patterns | 440 | 21 | Deconstruct records in `instanceof`/`switch` |
| Pattern matching for `switch` | 441 | 21 | Type switches, `when` guards, `case null` |
| Sequenced collections | 431 | 21 | `getFirst/getLast/reversed` |
| Virtual threads | 444 | 21 | Blocking I/O concurrency |
| Unnamed variables & patterns `_` | 456 | 22 | Required-but-unused bindings |
| Foreign Function & Memory API | 454 | 22 | Native interop without JNI |
| Markdown doc comments `///` | 467 | 23 | Javadoc in Markdown |
| Stream gatherers | 485 | 24 | Custom/windowed intermediate ops |
| `synchronized` no longer pins virtual threads | 491 | 24 | (runtime fix) |
| Class-File API | 484 | 24 | Bytecode tools (not app code) |
| Scoped values | 506 | 25 | Immutable per-call context (ThreadLocal replacement) |
| Flexible constructor bodies | 513 | 25 | Validate before `super(...)` |
| Module import declarations | 511 | 25 | `import module java.base;` |
| Compact source files & instance `main` | 512 | 25 | Scripts, teaching, tools |
| Key Derivation Function API | 510 | 25 | HKDF etc. |
| HTTP/3 in `HttpClient` | 517 | 26 | Opt-in `Version.HTTP_3` |

<a id="j17"></a>
## Java 17 baseline features

### Records (16) — the default for data

```java
public record Range(int lo, int hi) {
    public Range {                                   // compact canonical constructor
        if (lo > hi) throw new IllegalArgumentException("lo > hi: %d > %d".formatted(lo, hi));
    }
    public static Range of(int lo, int hi) { return new Range(lo, hi); }
    public int length() { return hi - lo; }
    public Range withHi(int newHi) { return new Range(lo, newHi); }   // "wither"
}
```

Pitfalls:
- Records are **shallowly** immutable: copy collection components (`tags = List.copyOf(tags);`) and arrays (or better, don't use arrays).
- The generated `toString` prints every component — override it for secrets.
- Accessors are `range.lo()`, not `getLo()`. Some older frameworks need configuration for this (Jackson ≥ 2.12 handles records natively).
- Records can't extend classes, can't declare instance fields beyond components, and are implicitly `final`. Not suitable for JPA entities.
- Local records (declared inside a method) are great for intermediate tuples in a stream pipeline.

### Sealed types (17)

```java
public sealed interface PaymentResult permits Approved, Declined, Pending {}
public record Approved(String authCode) implements PaymentResult {}
public record Declined(String reason) implements PaymentResult {}
public record Pending(Instant retryAt) implements PaymentResult {}
```

Permitted subclasses must be `final`, `sealed`, or `non-sealed` (records are implicitly `final`). If they're in the same file, `permits` can be omitted. A sealed result type is a clean alternative to checked exceptions for expected business outcomes.

On **17** pattern `switch` is preview, so don't use it. To keep the compile-time guarantee, put the behavior on the interface as an abstract method each record implements (or use a visitor). An `instanceof` chain works but is **not** compiler-checked:

```java
String describe(PaymentResult r) {
    if (r instanceof Approved a) return "approved " + a.authCode();
    if (r instanceof Declined d) return "declined: " + d.reason();
    if (r instanceof Pending p)  return "retry at " + p.retryAt();
    throw new AssertionError("unknown result: " + r);   // NOT compiler-checked: a new subtype lands here at runtime
}
```

Prefer the abstract-method form whenever adding a variant must force every behavior to be updated.

### Switch expressions (14)

```java
// BAD (old statement switch: fall-through risk, mutable temp)
String label;
switch (status) {
    case NEW: label = "New"; break;
    case PAID: label = "Paid"; break;
    default: label = "Other";
}

// GOOD
String label = switch (status) {
    case NEW -> "New";
    case PAID, SHIPPED -> "In progress";
    case CANCELLED -> "Cancelled";
};   // exhaustive over the enum: no default, so a new constant is a compile error
```

Use `yield` to return from a block arm. Don't add `default` to an enum or sealed switch just to be safe — it disables the exhaustiveness check that is the main benefit.

### `instanceof` patterns (16)

```java
if (obj instanceof String s && !s.isBlank()) { use(s); }

// in a hand-written class (a record would generate this, but compare amounts with equals):
@Override public boolean equals(Object o) {
    return o instanceof Point p && x == p.x && y == p.y;
}
```

### Text blocks (15)

```java
String query = """
        SELECT id, name
        FROM customer
        WHERE status = ?
        """;
String json = """
        {"id": %d, "name": "%s"}
        """.formatted(id, name);   // never build JSON by formatting untrusted input — use a JSON library
```

Indentation is stripped relative to the closing `"""`; `\` at a line end joins lines; `\s` keeps a trailing space. Use parameterized queries — text blocks don't make string-built SQL safe.

### `var` (10)

Good: `var customers = new HashMap<CustomerId, Customer>();`, `for (var entry : map.entrySet())`, try-with-resources variables.
Avoid: `var x = compute();` where the type isn't evident; `var` with diamond (`var list = new ArrayList<>();` infers `ArrayList<Object>`).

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
            .map(s -> executor.submit(() -> s.quote(sku)))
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

`FileReader`, `Files.readString`, `new String(bytes)` all default to UTF-8 on every OS. Still pass `StandardCharsets.UTF_8` explicitly in APIs that accept a charset — it documents intent and survives older baselines.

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
        .map(w -> w.stream().mapToDouble(Double::doubleValue).average().orElseThrow())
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

`import module java.base;` imports every exported package of a module. Useful in scripts, prototypes and teaching; in application code, explicit imports remain clearer and avoid ambiguous simple names (e.g. `List` in `java.util` vs `java.awt` when importing `java.desktop`).

```java
// Hello.java — run with `java Hello.java`
void main() {
    IO.println("Hello, " + System.getProperty("user.name"));
}
```

Compact source files implicitly import `java.base`. `IO` (in `java.lang`) has `println`, `print`, `readln`. Great for build scripts and tooling; don't structure application code this way.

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

<a id="upgrade"></a>
## Upgrading code: a safe order of operations

**Which target.** Move LTS to LTS. A team on 17 can go straight to 25: one round of testing instead of two, and everything from 18–25 at once. Run CI on the newest non-LTS JDK as well, so removals and new warnings show up early. **Libraries** that other teams consume keep a lower minimum (often 17) and test on newer JDKs. Where a newer API really matters, ship a multi-release JAR (`META-INF/versions/N/`) or branch on `Runtime.version().feature()`, rather than raising everyone's baseline.

When asked to modernize code to a newer baseline, apply mechanical, behavior-preserving changes first, then semantic ones — with tests passing between steps:

1. Raise `--release` / toolchain; fix compile errors and new warnings (`-Xlint:all`). Remove uses of removed APIs (table above).
2. Mechanical idioms (no behavior change): diamond/`var` where obvious, enhanced `for`, try-with-resources, `instanceof` patterns, switch expressions, text blocks, `Stream.toList()` **only where the result isn't mutated afterwards** (it's unmodifiable — `Collectors.toList()` results often are mutated).
3. Internal type modernization: new private/internal records, enums for type codes, sealed hierarchies for closed sets. Converting a **public** value class to a record is a contract change (getter names change, setters vanish), so it belongs in step 4. Before converting any class, check that no setters are used, it has no inheritance, all-fields `equals` matches the intended semantics, and the frameworks in use support records.
4. Contract changes, called out explicitly and only when the user wants API changes (otherwise offer them, with `@Deprecated` bridges): public class → record, `null` → empty collection/`Optional`, `double` money → `BigDecimal`, `Date` → `java.time`, checked → unchecked exceptions.
5. Concurrency: thread pools for blocking I/O → virtual threads (21+); review `synchronized` + blocking when the code *runs* on 21–23 (the runtime JDK decides pinning, not `--release`); `ThreadLocal` context → `ScopedValue` (25).

OpenRewrite's `org.openrewrite.java.migrate.UpgradeToJava21` / `UpgradeToJava25` recipes automate much of steps 1–2 for large codebases.
