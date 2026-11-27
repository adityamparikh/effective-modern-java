# Effective Java (3rd ed.), item by item, for Java 17 / 21 / 25

The 3rd edition (2018) targets Java 9. Most of its advice still holds; a handful of items are now better served by language features that didn't exist yet. This file gives each of the 90 items a **status** and a short, original note on what that means in modern code. It is a map for applying the principles, not a substitute for the book — read the book for the full reasoning.

**Status legend**

- **Applies** — follow as written; modern Java doesn't change the advice.
- **Refined** — the principle stands, but a newer feature is now the preferred way to honor it.
- **Superseded** — the problem the item solves is now solved by the language/JDK; follow the modern route.

In reviews, cite an item as `EJ <n>` only where the reasoning is non-obvious and worth looking up. Tagging every finding is noise.

## Contents

1. [Creating and destroying objects (1–9)](#ch2)
2. [Methods common to all objects (10–14)](#ch3)
3. [Classes and interfaces (15–25)](#ch4)
4. [Generics (26–33)](#ch5)
5. [Enums and annotations (34–41)](#ch6)
6. [Lambdas and streams (42–48)](#ch7)
7. [Methods (49–56)](#ch8)
8. [General programming (57–68)](#ch9)
9. [Exceptions (69–77)](#ch10)
10. [Concurrency (78–84)](#ch11)
11. [Serialization (85–90)](#ch12)
12. [The items modern Java changes most — worked examples](#worked)

---

<a id="ch2"></a>
## Creating and destroying objects

| # | Item (short title) | Status | Modern note |
|---|---|---|---|
| 1 | Static factory methods instead of constructors | Applies | Name them `of`, `from`, `valueOf`, `parse`, `getInstance`, `newInstance`. Records may add static factories alongside the canonical constructor (e.g. `Money.of("12.50", EUR)`). Factories on a **sealed interface** can return the right permitted subtype. |
| 2 | Builder for many constructor parameters | Refined | Records cover the "all fields required" case with no builder. Use a builder (hand-written or a nested `Builder` class) when there are several *optional* parameters; or a record with "wither" methods. Don't add a builder to a 3-field record. |
| 3 | Singleton via private constructor or enum | Refined | A single-element `enum` is still the most robust standalone singleton. In DI-managed code, prefer letting the container own the single instance (EJ 5) over a static singleton — static singletons are hard to substitute in tests. |
| 4 | Noninstantiability with a private constructor | Applies | Utility classes: `final` + private constructor that throws `AssertionError`. Ask first whether the statics belong on an interface (static interface methods) or on the type they operate on. |
| 5 | Dependency injection over hardwiring resources | Applies | Constructor injection into `final` fields. Pass a `Supplier<T>` when the dependency must be created lazily or repeatedly. Inject `Clock` instead of calling `Instant.now()` directly. |
| 6 | Avoid unnecessary objects | Applies | Precompile `Pattern`s used in hot paths (`String.matches` recompiles every call); avoid accidental autoboxing in loops (`Long sum` → `long sum`). Don't pool cheap objects — and never pool virtual threads. |
| 7 | Eliminate obsolete object references | Applies | Relevant to hand-rolled stacks/caches/listener lists. Prefer bounded caches (e.g. Caffeine) over `HashMap` caches; `WeakHashMap` only when key lifetime is truly the right eviction policy. Remove listeners you register. |
| 8 | Avoid finalizers and cleaners | Applies | Finalization is **deprecated for removal** (JEP 421, Java 18). Never override `finalize()`. Implement `AutoCloseable`; use `java.lang.ref.Cleaner` only as a safety net for native resources. |
| 9 | try-with-resources over try-finally | Applies | Java 9+ allows effectively-final variables in the resource list (`try (in) {…}`). `ExecutorService` is `AutoCloseable` since 19 — `close()` waits for submitted tasks. Suppressed exceptions are preserved automatically. |

<a id="ch3"></a>
## Methods common to all objects

| # | Item | Status | Modern note |
|---|---|---|---|
| 10 | Obey the `equals` contract | Refined | For value types, a **record** generates a correct `equals` over all components. Hand-write only for classes with identity-relevant subsets of fields. Use `instanceof` patterns in hand-written `equals`: `return o instanceof Point p && x == p.x && y == p.y;`. Records holding arrays compare arrays by reference — override or use `List`. |
| 11 | Override `hashCode` with `equals` | Refined | Records do it for you. Hand-written: `Objects.hash(a, b, c)` is fine except in hot paths. Never let mutable fields participate if instances live in hash-based collections. |
| 12 | Always override `toString` | Refined | Records generate a useful `toString`. **Override it** when a component is sensitive (passwords, tokens, PII) — the generated one prints everything. |
| 13 | Override `clone` judiciously | Applies | Don't implement `Cloneable`. Use copy constructors/static factories, `List.copyOf`, or — for immutable types — just share the instance. |
| 14 | Consider implementing `Comparable` | Refined | Build comparators with `Comparator.comparing(Person::lastName).thenComparing(Person::firstName)`; never `a - b` subtraction comparators (overflow). A record can `implements Comparable<…>` with a static `Comparator` constant. |

<a id="ch4"></a>
## Classes and interfaces

| # | Item | Status | Modern note |
|---|---|---|---|
| 15 | Minimize accessibility | Applies | Package-private by default. For libraries, JPMS `module-info.java` `exports` gives a hard boundary beyond `public`. Sealed hierarchies let a public interface have only known implementations. |
| 16 | Accessor methods, not public fields (in public classes) | Refined | Records are the sanctioned exception: their accessors (`point.x()`) are generated, and you can still override one to add a defensive copy. Don't name record accessors `getX()`. |
| 17 | Minimize mutability | Refined | Records + `List.copyOf`/`Map.copyOf` in the compact constructor give deep-enough immutability for most value types. Remember `List.of`/`copyOf` reject `null` elements. "Wither" methods return modified copies. |
| 18 | Composition over inheritance | Applies | Especially across package boundaries. Interfaces with default methods + delegation give most of the reuse without fragile-base-class problems. |
| 19 | Design and document for inheritance, or prohibit it | Refined | Prohibit with `final`, or allow only known subclasses with `sealed … permits`. Records are implicitly `final`. Don't call overridable methods from constructors. |
| 20 | Interfaces over abstract classes | Applies | Default methods give skeletal implementations in the interface itself; a sealed interface + records is the modern sum type. |
| 21 | Design interfaces for posterity | Applies | Adding a default method can still break implementers (e.g. synchronized wrappers). Sealed interfaces make adding a *variant* a compile error everywhere it matters — a feature. |
| 22 | Interfaces only to define types | Applies | No constant interfaces. Put constants on the class/enum they belong to. |
| 23 | Class hierarchies over tagged classes | **Superseded** | Use a **sealed interface with record implementations** and an exhaustive pattern `switch` (21+). See worked example A. |
| 24 | Static member classes over nonstatic | Refined | Nested records, enums and interfaces are implicitly static. Inner (non-static) classes capture the outer instance — a memory-leak source. Local records/enums/interfaces (16+) are handy for one-method intermediate tuples. |
| 25 | One top-level class per source file | Applies | Unchanged. (Compact source files in 25 are for scripts/learning, not application code.) |

<a id="ch5"></a>
## Generics

| # | Item | Status | Modern note |
|---|---|---|---|
| 26 | Don't use raw types | Applies | Raw types still compile with only a warning — treat that warning as an error. `List<?>` when you don't care about the element type. |
| 27 | Eliminate unchecked warnings | Applies | `@SuppressWarnings("unchecked")` on the narrowest declaration (a local variable, not the method/class) with a comment saying why it's safe. Consider `-Xlint:all -Werror` in the build. |
| 28 | Lists over arrays | Applies | Arrays are covariant and reified; generics are invariant and erased — mixing them breaks. Return `List.of(...)`/`List.copyOf(...)`, not arrays, from APIs. |
| 29 | Favor generic types | Applies | Records can be generic: `record Pair<A, B>(A first, B second)`. Record patterns infer type arguments (`case Pair(var a, var b)`). |
| 30 | Favor generic methods | Applies | Rely on inference; explicit type witnesses (`Collections.<String>emptyList()`) are rarely needed now. |
| 31 | Bounded wildcards for API flexibility (PECS) | Applies | Producer `extends`, consumer `super`: `void pushAll(Iterable<? extends E> src)`, `void popAll(Collection<? super E> dst)`. Never use wildcards in return types. |
| 32 | Combine generics and varargs judiciously | Applies | Annotate safe generic varargs methods with `@SafeVarargs` (allowed on `private` instance methods since 9). Prefer `List<T>` parameters when callers already have collections. |
| 33 | Typesafe heterogeneous containers | Applies | `Map<Class<?>, Object>` with `type.cast(...)` remains the pattern; niche in application code. |

<a id="ch6"></a>
## Enums and annotations

| # | Item | Status | Modern note |
|---|---|---|---|
| 34 | Enums instead of int constants | Refined | Enum `switch` expressions (14+) are exhaustive without `default`, so adding a constant breaks compilation where handled — prefer that to constant-specific method bodies when behavior lives outside the enum. |
| 35 | Instance fields instead of ordinals | Applies | Never store or compute with `ordinal()`; persist enums by `name()` or an explicit code field. |
| 36 | `EnumSet` instead of bit fields | Applies | `EnumSet.of(BOLD, ITALIC)`; for an unmodifiable result use `Collections.unmodifiableSet(enumSet)`. It is a read-only view backed by the `EnumSet`, so it keeps the bit-vector performance, though `instanceof EnumSet` is false. `Set.copyOf` makes a general-purpose copy. |
| 37 | `EnumMap` instead of ordinal indexing | Applies | `Collectors.groupingBy(f, () -> new EnumMap<>(Kind.class), toList())`. |
| 38 | Extensible enums via interfaces | Applies | When the set must be open; if the set is closed, prefer a sealed interface. |
| 39 | Annotations over naming patterns | Applies | Unchanged (JUnit's `@Test` is the canonical example). |
| 40 | Consistently use `@Override` | Applies | Also on record accessor overrides and interface default overrides. |
| 41 | Marker interfaces to define types | Applies | A sealed marker interface additionally closes the set. |

<a id="ch7"></a>
## Lambdas and streams

| # | Item | Status | Modern note |
|---|---|---|---|
| 42 | Lambdas over anonymous classes | Applies | Unnamed `_` (22+) for unused lambda parameters: `(_, v) -> v`. |
| 43 | Method references over lambdas (when clearer) | Applies | Choose by readability: `String::isBlank` yes; `this::foo` vs `x -> foo(x)` — whichever reads better. |
| 44 | Standard functional interfaces | Applies | `Function`, `BiFunction`, `Supplier`, `Predicate`, `UnaryOperator`, primitive specializations. Define your own only for a meaningful name/contract; annotate it `@FunctionalInterface`. |
| 45 | Use streams judiciously | Refined | `Stream.toList()` (16) replaces `collect(Collectors.toList())`; `mapMulti` (16) and **gatherers** (24: `windowFixed`, `windowSliding`, `fold`, `scan`, `mapConcurrent`) cover cases that used to force a loop. Still: loops for checked exceptions, early exits, multiple accumulators. |
| 46 | Side-effect-free functions in streams | Applies | `forEach` is for terminal output, not computation. Use `toMap(k, v, merge)` — without a merge function duplicates throw `IllegalStateException`. `Collectors.teeing` (12) for two aggregates in one pass. |
| 47 | Collection over Stream as a return type | Applies | Return `List`/`Set`; a stream can't be iterated twice. |
| 48 | Caution with parallel streams | Applies | For blocking I/O concurrency use virtual threads (or `Gatherers.mapConcurrent` on 24+), not `parallel()` — parallel streams share the common ForkJoinPool. |

<a id="ch8"></a>
## Methods

| # | Item | Status | Modern note |
|---|---|---|---|
| 49 | Check parameters for validity | Refined | `Objects.requireNonNull(x, "x")`, `Objects.checkIndex(i, n)`, `checkFromToIndex`. In records, validate in the compact constructor. On 25, flexible constructor bodies let you validate **before** `super(...)` (the prologue may assign only fields without an initializer). JSpecify `@NullMarked` documents non-null by default. |
| 50 | Defensive copies when needed | Refined | `List.copyOf` (cheap: it returns its argument unchanged when that is already a `List.of`/`List.copyOf` result; `Collections.unmodifiableList` views are copied). Copy *before* validating (TOCTOU). `java.time` types are immutable — no copying needed, unlike `Date`. |
| 51 | Design method signatures carefully | Refined | ≤ 4 parameters; long lists of same-typed parameters → a parameter record. Prefer interface types for parameters; two-element enums over `boolean`. |
| 52 | Use overloading judiciously | Applies | Don't overload with the same arity on related types (`remove(int)` vs `remove(Object)` trap; lambda vs method-ref ambiguities with `submit(Callable)`/`submit(Runnable)`). |
| 53 | Use varargs judiciously | Applies | One required + varargs pattern for "at least one": `min(int first, int... rest)`. |
| 54 | Return empty collections, not null | Applies | `List.of()` (shared immutable instance). |
| 55 | Return optionals judiciously | Refined | `Optional` as a return type only; not fields, params, map values, or collection elements. Don't wrap collections in `Optional`. `OptionalInt` etc. for primitives. Use `orElseThrow()` (10+), `or(...)`, `stream()`, `ifPresentOrElse` — never bare `get()`. `orElse(expensive())` evaluates eagerly; use `orElseGet`. |
| 56 | Doc comments for all exposed API | Refined | Markdown doc comments (`///`, 23+) are an option on 23+ baselines. Use `{@snippet}` (18+) for code examples instead of `<pre>`. Document thread-safety and `@throws`. |

<a id="ch9"></a>
## General programming

| # | Item | Status | Modern note |
|---|---|---|---|
| 57 | Minimize local variable scope | Applies | Pattern variables (`instanceof Foo f`, `case Bar b`) have the narrowest possible scope by construction. |
| 58 | for-each over traditional for | Applies | `_` (22+) for an unused loop variable: `for (var _ : items) count++;`. |
| 59 | Know and use the libraries | Refined | Newer additions worth reaching for: `String.isBlank/strip/lines/repeat/formatted`, `Files.readString/writeString`, `HttpClient` (11), `List/Set/Map.of`, `Map.entry`, `Math.clamp` (21), `StringBuilder.repeat` (21), `HexFormat` (17), `RandomGenerator` (17), `SequencedCollection` (21), `Stream.gather` (24). |
| 60 | Avoid float/double for exact answers | Applies | `BigDecimal` from `String` (or `valueOf`), explicit `RoundingMode`, `compareTo` for equality (`2.0` vs `2.00` aren't `equals`). Or `long` cents. |
| 61 | Primitives over boxed primitives | Applies | `==` on `Integer` compares references (works by accident for −128..127). Unboxing a `null` throws NPE. Pattern matching on primitives is still preview in 25. |
| 62 | Avoid strings where other types fit | Refined | Records make small value types cheap: `record OrderId(String value) { OrderId { requireNonNull(value); } }`. |
| 63 | Beware string concatenation performance | Refined | Single-expression `+` compiles to efficient `invokedynamic` concatenation (9+, JEP 280) — fine. In loops, still use `StringBuilder` or `String.join`/`Collectors.joining`. |
| 64 | Refer to objects by interfaces | Refined | Use `SequencedCollection`/`SequencedMap`/`SequencedSet` (21) when encounter order is part of the contract — `List`, `Deque`, `LinkedHashSet` and `SortedSet` implement `SequencedCollection`; `LinkedHashMap` and `SortedMap` implement `SequencedMap`. |
| 65 | Interfaces over reflection | Applies | Prefer `ServiceLoader`, method handles, or plain interfaces. Reflection breaks under strong encapsulation (JDK internals closed since 17) and native images. |
| 66 | Native methods judiciously | Refined | JNI is superseded for new code by the Foreign Function & Memory API (final in 22, JEP 454); JNI use now emits warnings by default from 24 (JEP 472) unless enabled. |
| 67 | Optimize judiciously | Applies | Measure with JMH/JFR before optimizing. |
| 68 | Generally accepted naming conventions | Applies | Record components are named like fields (`amount`, not `getAmount`). Type parameters: `T`, `E`, `K`, `V`, `R`. |

<a id="ch10"></a>
## Exceptions

| # | Item | Status | Modern note |
|---|---|---|---|
| 69 | Exceptions only for exceptional conditions | Applies | Don't use exceptions for loop control or expected "not found" — return `Optional` or a sealed result type. |
| 70 | Checked for recoverable, runtime for programming errors | Applies | Many modern codebases lean unchecked; whatever you pick, document it. A sealed `Result` type (`Success`/`Failure` records) is an alternative to checked exceptions for expected business failures. |
| 71 | Avoid unnecessary checked exceptions | Applies | Checked exceptions don't compose with lambdas/streams; that's a reason to avoid them in functional-style APIs. |
| 72 | Favor standard exceptions | Applies | `IllegalArgumentException`, `IllegalStateException`, `NullPointerException`, `IndexOutOfBoundsException`, `UnsupportedOperationException`, `NoSuchElementException`, `ConcurrentModificationException`, `UncheckedIOException`. |
| 73 | Throw exceptions appropriate to the abstraction | Applies | Translate and **chain the cause**: `throw new RepositoryException("Load failed for " + id, e)`. |
| 74 | Document all exceptions thrown | Applies | `@throws` for unchecked ones callers can reasonably handle, too. |
| 75 | Failure-capture information in detail messages | Applies | Include the offending values (but no secrets/PII). Helpful NPE messages (JEP 358; on by default since 15) already name the null expression. |
| 76 | Strive for failure atomicity | Applies | Immutable objects get this for free. Validate before mutating. |
| 77 | Don't ignore exceptions | Applies | Name an intentionally ignored exception `ignored` (or `_` in 22+) and comment why; restore the interrupt flag on `InterruptedException`. Never `e.printStackTrace()` as handling. |

<a id="ch11"></a>
## Concurrency

| # | Item | Status | Modern note |
|---|---|---|---|
| 78 | Synchronize access to shared mutable data | Applies | `volatile` for single-writer flags; atomics/`LongAdder` for counters; immutability first. |
| 79 | Avoid excessive synchronization | Refined | Don't call alien methods (callbacks/listeners) while holding a lock. On 21–23, blocking inside `synchronized` pins virtual threads — use `ReentrantLock`; fixed in 24 (JEP 491). |
| 80 | Executors, tasks and streams over threads | Refined | For blocking I/O-bound work on 21+: `Executors.newVirtualThreadPerTaskExecutor()` — a new virtual thread per task, no pooling. Platform pools (`newFixedThreadPool`) for CPU-bound work. `StructuredTaskScope` is preview through 27 (final targeted for 28). See worked example D. |
| 81 | Concurrency utilities over `wait`/`notify` | Applies | `CountDownLatch`, `Semaphore`, `CompletableFuture`, `BlockingQueue`, `Phaser`. |
| 82 | Document thread safety | Applies | State the level: immutable, unconditionally thread-safe, conditionally thread-safe, not thread-safe. |
| 83 | Lazy initialization judiciously | Refined | Holder-class idiom for static fields; double-checked locking with `volatile` for instance fields. `StableValue` (25) / `LazyConstant` (26+) are still preview. Statuses for all features are in `modern-java.md`. |
| 84 | Don't depend on the thread scheduler | Applies | No `Thread.yield`/priorities for correctness. |

<a id="ch12"></a>
## Serialization

| # | Item | Status | Modern note |
|---|---|---|---|
| 85 | Prefer alternatives to Java serialization | Applies | JSON (Jackson), protobuf, Avro. If you must deserialize untrusted data, configure a deserialization filter (`ObjectInputFilter`, JEP 290/415). |
| 86 | Implement `Serializable` with great caution | Applies | A serializable class's private fields become public API forever; records reduce the risk because the serialized form is exactly the components. |
| 87 | Consider a custom serialized form | Applies | Rarely needed now: prefer an explicit DTO record serialized as JSON. |
| 88 | Write `readObject` defensively | Refined | **Records** deserialize through their canonical constructor, so compact-constructor validation runs — far safer than classes. |
| 89 | Enums over `readResolve` for instance control | Applies | Enum singletons are serialization-safe without any code. |
| 90 | Serialization proxies | Refined | A private nested **record** makes a natural serialization proxy. Usually: just make the type a record. |

---

<a id="worked"></a>
## The items modern Java changes most — worked examples

### A. EJ 23 — tagged class → sealed interface + records (21+)

```java
// BAD: tag field + switch on tag; illegal states (a CIRCLE with a width) are representable
class Shape {
    enum Kind { CIRCLE, RECTANGLE }
    final Kind kind;
    double radius;          // only for CIRCLE
    double width, height;   // only for RECTANGLE
    Shape(Kind kind) { this.kind = kind; }
    double area() {
        switch (kind) {
            case CIRCLE: return Math.PI * radius * radius;
            case RECTANGLE: return width * height;
            default: throw new AssertionError(kind);
        }
    }
}
```

```java
// GOOD: each variant carries exactly its data; the switch is exhaustive with no default,
// so adding `record Triangle(...)` turns every unhandled switch into a compile error.
sealed interface Shape permits Circle, Rectangle {}
record Circle(double radius) implements Shape {
    Circle { if (radius <= 0) throw new IllegalArgumentException("radius must be > 0: " + radius); }
}
record Rectangle(double width, double height) implements Shape {}

static double area(Shape shape) {
    return switch (shape) {
        case Circle(var r)            -> Math.PI * r * r;
        case Rectangle(var w, var h)  -> w * h;
    };
}
```

On **Java 17** (sealed types, no pattern `switch`), get the same compile-time guarantee by putting `double area()` on the sealed interface, so each record must implement it, or by using a visitor when the behavior must live outside the types. An `instanceof` chain ending in `throw new AssertionError(shape)` compiles but is **not** checked: a new variant reaches the `throw` at runtime.

### B. EJ 10/11/12/16/17 — hand-written value class → record

```java
// BAD (and buggy): equals without hashCode breaks HashSet/HashMap; mutable list leaks
public final class Order {
    private final String id;
    private final List<LineItem> items;
    public Order(String id, List<LineItem> items) { this.id = id; this.items = items; }
    public List<LineItem> getItems() { return items; }           // caller can mutate
    @Override public boolean equals(Object o) {
        return o instanceof Order other && id.equals(other.id) && items.equals(other.items);
    }
    // no hashCode!
}
```

```java
// GOOD
public record Order(OrderId id, List<LineItem> items) {
    public Order {
        Objects.requireNonNull(id, "id");
        items = List.copyOf(items);                 // defensive, unmodifiable, rejects null elements
        if (items.isEmpty()) throw new IllegalArgumentException("order " + id + " has no items");
    }
    public Money total() {
        return items.stream().map(LineItem::subtotal).reduce(Money::plus).orElseThrow();  // non-empty, same currency
    }
}
```

This is the shape for **new** types, or when the user has asked for an API change. Turning an existing public class into a record renames its getters (`getItems()` → `items()`) and removes setters, which breaks callers. In a refactor, offer that as a contract change with a migration path (see SKILL.md, Step 3).

Don't use a record when the type needs identity semantics, mutable state, hidden internal representation, or inheritance, e.g. JPA entities.

### C. EJ 49 — validation before `super(...)` (25)

```java
abstract class Account {
    private final String id;
    protected Account(String id) { this.id = Objects.requireNonNull(id, "id"); }
}

// Before 25: validation squeezed into a static helper called inside super(...)
final class SavingsAccount extends Account {
    private final BigDecimal rate;
    SavingsAccount(String id, BigDecimal rate) {
        super(requireValidId(id));          // must be the first statement
        this.rate = rate;
    }
    private static String requireValidId(String id) {
        if (id == null || !id.startsWith("SAV-")) throw new IllegalArgumentException("not a savings id: " + id);
        return id;
    }
}

// 25+ (JEP 513, flexible constructor bodies): plain statements before super(...)
final class SavingsAccount extends Account {
    private final BigDecimal rate;
    SavingsAccount(String id, BigDecimal rate) {
        if (id == null || !id.startsWith("SAV-")) throw new IllegalArgumentException("not a savings id: " + id);
        if (rate.signum() < 0) throw new IllegalArgumentException("negative rate: " + rate);
        this.rate = rate;                   // allowed: field has no initializer
        super(id);
    }
}
```java
// BAD: fixed pool sized by guesswork, never shut down, blocking get() without timeout, one failure fails all
ExecutorService pool = Executors.newFixedThreadPool(50);
List<Future<Price>> futures = suppliers.stream().map(s -> pool.submit(() -> s.quote(sku))).toList();
for (Future<Price> f : futures) prices.add(f.get());
```

```java
// GOOD: one cheap virtual thread per blocking task, one shared deadline, stragglers cancelled
final class QuoteService implements AutoCloseable {
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();  // long-lived
    private final List<Supplier> suppliers;

    QuoteService(List<Supplier> suppliers) { this.suppliers = List.copyOf(suppliers); }

    List<Price> quotes(String sku, Duration timeout) throws InterruptedException {
        List<Callable<Price>> calls = suppliers.stream()
                .<Callable<Price>>map(s -> () -> s.quote(sku))
                .toList();
        // invokeAll waits until all finish or the deadline passes, then cancels (interrupts) the rest
        List<Future<Price>> futures = executor.invokeAll(calls, timeout.toMillis(), TimeUnit.MILLISECONDS);
        return futures.stream()
                .filter(f -> f.state() == Future.State.SUCCESS)    // Future.state(): Java 19+
                .map(Future::resultNow)
                .toList();
    }

    @Override public void close() {                             // at application shutdown
        executor.shutdownNow();                                 // interrupt stragglers
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                System.getLogger(QuoteService.class.getName())
                      .log(System.Logger.Level.WARNING, "supplier calls still running at shutdown");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();                 // AutoCloseable.close() shouldn't throw it
        }
    }
}
```

Why not `try (var executor = Executors.newVirtualThreadPerTaskExecutor()) { … }` per call? `ExecutorService.close()` waits until submitted tasks finish. If a supplier's client ignores interruption, the caller can be stuck until that call ends, so the timeout no longer bounds latency. The details vary by JDK: on 25, `close()` also waits for tasks that `invokeAll` already cancelled, while 21 returns early for those. A long-lived executor sidesteps both. A per-call executor is fine when every task honors interrupts.

The deadline bounds the **caller's** latency, not resource use. Cancelled calls that ignore interrupts keep running and can pile up if a downstream hangs. Give every client its own timeouts (`HttpClient` request timeout, socket read timeout, JDBC `setQueryTimeout`) so the background work ends too.

Also avoid looping `f.get(2, SECONDS)` over the futures one at a time. Each wait starts when the previous one ends, so N slow suppliers cost up to 2s × N, and the first timeout aborts the whole loop. Declaring `throws InterruptedException` (or catching it, calling `Thread.currentThread().interrupt()`, and translating) keeps interruption visible to the caller.

Protect a rate-limited downstream with a `Semaphore`, not by shrinking a pool. On 24+, `stream.gather(Gatherers.mapConcurrent(10, s -> s.quote(sku)))` is a compact bounded alternative, but it has no per-element timeout and propagates the first failure, so wrap each call if you need skip-on-failure semantics.

### E. EJ 77 — ignored/printed exceptions → handled

```java
// BAD
try { config = Files.readString(path); } catch (IOException e) { e.printStackTrace(); }

// GOOD: decide — recover with a logged fallback, or translate and rethrow with the cause
try {
    config = Files.readString(path);
} catch (NoSuchFileException e) {
    log.warn("No config at {}, using defaults", path);
    config = DEFAULT_CONFIG;
} catch (IOException e) {
    throw new UncheckedIOException("Cannot read config " + path, e);
}
```

### F. EJ 55 / 54 — null returns → empty / Optional

```java
// BAD
public List<Order> ordersFor(Customer c) { return c.hasOrders() ? c.orders() : null; }
public Customer find(String email) { return byEmail.get(email); }     // null = not found

// GOOD
public List<Order> ordersFor(Customer c) { return List.copyOf(c.orders()); }       // empty if none
public Optional<Customer> find(Email email) { return Optional.ofNullable(byEmail.get(email)); }
```

### G. EJ 60 — money in `double` → `BigDecimal`

```java
// BAD: 0.1 + 0.2 != 0.3; new BigDecimal(0.1) is 0.1000000000000000055511151231257827…
double total = price * qty * (1 - 0.15);

// GOOD
private static final BigDecimal LOYALTY_DISCOUNT = new BigDecimal("0.15");
BigDecimal total = price.multiply(BigDecimal.valueOf(qty))
        .multiply(BigDecimal.ONE.subtract(LOYALTY_DISCOUNT))
        .setScale(2, RoundingMode.HALF_EVEN);
```
