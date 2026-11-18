# Int-keyed object maps

The design of `IntObjectMap<V>`, a `Map<Integer, V>` whose keys are primitive `int`s, of `ConcurrentIntObjectMap<V>`, its form that is safe to share between threads, and of `ConcurrentIntObjectArrayMap<V>`, a lock-free, allocation-free implementation over a fixed range of keys, in `com.soliscode.common.collection.map`. Built (#37); section 10 says what is built.

The user's decisions of 2026-11-18, recorded on #37: the map is an array indexed by key over one contiguous range fixed at construction, not a resizing hash map; the interfaces are `IntObjectMap` and `ConcurrentIntObjectMap`, with the `Map` and `ConcurrentMap` methods as defaults on the primitive ones, and the `keySet`, `values` and `entrySet` views kept; writes are compare-and-swap; the benchmark is #42 (blocked on soliscode/soliscode-parent#20, for JMH), against a bare `AtomicReferenceArray`, without Agrona.

## 1. What it is for

soliscode-market's order-entry acceptor keeps its sessions in a `ConcurrentHashMap<Integer, Session>`, written on the FIX library's thread and read on three others: the outbound event poller, on every execution report, the RFQ poller and the session journal publisher. Each `get` by an `int` session id boxes it, and the process is meant to allocate nothing once it is running. Agrona's `Int2ObjectHashMap` does not box, but is not safe to share between threads; fastutil's primitive maps are not either, and JCTools' `NonBlockingHashMapLong`, which is, allocates when it resizes.

The keys are two small fixed ranges (soliscode/soliscode-market#441 has the detail): order-entry session ids, 1 to 65,535, from an allocator that only moves forward and wraps, so that the live ids are a scattered subset and every reconnect leaves a removed key behind; and dealer ids, `0x10000000 + n`, n in the tens, where the same key is removed and put back. For a hash table that churn is the worst case (removed-key markers pile up until a rebuild, which allocates). An array indexed by `key - minKey` has none of it: a remove sets a slot to `null`. 65,536 slots are about 256 KB with compressed references, made once, at construction.

So the map is a fixed-range array, and the interfaces above it leave room for other storage (a single-threaded hash map, a `long`-keyed form) with other thread-safety and allocation rules. No other implementation is part of #37.

## 2. The types

```
Map<Integer, V>
 └─ IntObjectMap<V>                 primitive methods; Map's boxed methods as defaults on them
     └─ ConcurrentIntObjectMap<V>   + ConcurrentMap<Integer, V>; atomicity, weak consistency, memory consistency
         └─ AbstractIntObjectMap<V> (skeleton: equals, hashCode, toString)
             └─ ConcurrentIntObjectArrayMap<V>   one contiguous key range, fixed at construction
```

`AbstractIntObjectMap` implements `IntObjectMap`, not `ConcurrentIntObjectMap`; `ConcurrentIntObjectArrayMap` extends it and implements `ConcurrentIntObjectMap`. Two more interfaces go with them: `IntObjConsumer<V> extends BiConsumer<Integer, V>`, whose one abstract method is `void accept(int key, V value)`, with `accept(Integer, V)` a default that unboxes and calls it; and the cursor of section 2.3. `IntObjConsumer` extends `BiConsumer` so that `map.forEach((k, v) -> ...)` compiles: with two unrelated functional interfaces of two arguments, an implicitly typed lambda would make `forEach(IntObjConsumer)` and `forEach(BiConsumer)` ambiguous; as a subtype, `forEach(IntObjConsumer)` is the more specific, the lambda's `k` is an `int`, and an explicitly typed `(Integer k, V v) -> ...` still reaches the boxed one (fastutil does the same). All six types are public, in `collection.map`, and use nothing else in this project, so the package graph gains no edge (architecture.md section 3.1).

Names (the user's decision): `IntObjectMap` names both the key and the value type, as Eclipse Collections and HPPC do, where `IntMap` would not say whether the values are `int`s, and `Int2ObjectMap` is fastutil's. The class is named for its storage, as the JDK's are (`ConcurrentHashMap`, `ConcurrentSkipListMap`, `AtomicReferenceArray`). `IntObjConsumer` is Agrona's name, which soliscode-market knows; the JDK's `ObjIntConsumer` takes `(value, key)`, the wrong way round for a map.

### 2.1 `IntObjectMap<V> extends Map<Integer, V>`

**No null values.** An `IntObjectMap` holds no `null` value, so a `null` from `get` means "absent". Every method that would store a value refuses a `null` one with `NullPointerException` naming the argument: `put`, `putIfAbsent`, `replace(key, value)`, `replace(key, oldValue, newValue)` (both `oldValue` and `newValue`, as `ConcurrentHashMap.replace` does), `merge`'s `value`, `putAll`'s entries (before any is put), and a `null` from `replaceAll`'s function (before it is stored). `remove(key, null)` returns `false`, and so does `containsValue(null)`. A function or action given to a method is refused with `NullPointerException` if `null`. The null checks come first, before the key's range test (section 3.2), so that a call refused for two reasons always throws `NullPointerException`. Every `int` is a valid key to look up; an implementation may refuse to store some (section 3.2).

**The primitive methods.** None boxes its key:

| Method | Abstract or default |
|--------|---------------------|
| `@Nullable V get(int key)` | abstract |
| `@Nullable V put(int key, V value)` | abstract |
| `@Nullable V remove(int key)` | abstract |
| `IntObjectCursor<V> cursor()` | abstract |
| `int size()`, `void clear()` | abstract (`Map`'s) |
| `boolean containsKey(int key)` | `get(key) != null` |
| `@Nullable V getOrDefault(int key, @Nullable V defaultValue)` | on `get` |
| `@Nullable V putIfAbsent(int key, V value)` | on `get` and `put` |
| `boolean remove(int key, Object value)` | on `get` and `remove` |
| `@Nullable V replace(int key, V value)` | on `get` and `put` |
| `boolean replace(int key, V oldValue, V newValue)` | on `get` and `put` |
| `@Nullable V computeIfAbsent(int key, IntFunction<? extends @Nullable V> mappingFunction)` | on `get` and `put` |
| `void forEach(IntObjConsumer<? super V> action)` | on `cursor()` |

The defaults are `Map`'s own defaults, written on the primitive methods, with `Map`'s semantics; they are not atomic. `computeIfAbsent`'s function returning `null` stores nothing and returns `null`, as `Map` documents.

Java chooses an overload without boxing before one with it, so `map.get(id)` and `map.put(id, s)` with an `int` `id` call the primitive methods; a caller holding an `Integer` calls the boxed ones. One limit, which the interface's Javadoc states: when `V` is itself a boxed number (`IntObjectMap<Integer>`), every call of a method that takes a key and a value (`put`, `putIfAbsent`, `remove(k, v)`, both `replace`s, `getOrDefault`) with an `int` key and an `int` value is ambiguous, since both overloads then need boxing; pass the value as an `Integer` variable.

**The boxed methods** are defaults on the primitive ones. A `null` key is refused with `NullPointerException` naming `key` in every method that takes one, as `ConcurrentHashMap` refuses it; a key that is not an `Integer` is absent (`get(Object)` returns `null`, `containsKey(Object)` and `remove(Object, Object)` return `false`). `get(Object)`, `containsKey(Object)`, `remove(Object)`, `put(Integer, V)`, `getOrDefault`, `putIfAbsent`, `remove(Object, Object)`, `replace` (both), `computeIfAbsent(Integer, Function)` unbox the key and call the primitive method; `computeIfPresent`, `compute` and `merge` check their arguments, naming them, and then run `Map`'s defaults, which reach `get(int)`, `put(int, V)` and `remove(int)`; `replaceAll` walks the cursor and puts each result; `putAll` puts each entry; `containsValue` walks the cursor; `isEmpty` is `size() == 0`; `forEach(BiConsumer)` walks the cursor, boxing each key.

**The views.** `keySet()`, `values()` and `entrySet()` are defaults that return a new view of the map at each call (three package-private classes, on `AbstractSet` and `AbstractCollection`). Their iterators walk `cursor()`; their `size` is the map's; `contains` and `remove` on the key set call `containsKey` and `remove`, and the entry set's call `get` and `remove(int, Object)`.

A removal through a view removes only what it tested, so that in a concurrent map it cannot remove a value another thread put after the test unless that value is equal to the one tested: it removes with `remove(key, value)`, which compares by `equals`, as `ConcurrentHashMap`'s and `ConcurrentSkipListMap`'s views do (their `removeEntryIf`). A replacement equal to the value tested, but another object, can be removed; a value whose `equals` reads only part of it (an id) should not be removed through a view while others write the key. concurrent-series.md section 3.3 has the same rule for its entry set and values, and soliscode-test's `ThreadSafeViewRemoveIfContract` checks it. Codex's code review of #37 raised the equal replacement; comparing by reference would need a removal by reference in the interface, and the JDK's maps do not, so the views keep `remove(key, value)`'s meaning:
- the entry set's and the values' iterators' `remove` removes the last key with `remove(key, value)`, the value returned with that key; the key set's iterator's `remove` removes its last key with `remove(key)`, since the element it returned is the key, as `ConcurrentHashMap`'s, `ConcurrentSkipListMap`'s and the concurrent series' key sets do; each throws `IllegalStateException` if no element has been returned since the last `remove`, as `Iterator` documents;
- the entry set's `removeIf`, `removeAll` and `retainAll`, and the values' `remove`, `removeIf`, `removeAll` and `retainAll`, walk the cursor, test each pair, and remove the ones that match with `remove(key, value)`;
- the key set's removals (its `remove`, `removeIf`, `removeAll`, `retainAll`) remove by key, which is what they test.

The bulk removals (`removeIf`, `removeAll` and `retainAll` of each view) walk the cursor to the end, keeping what matched, before they remove anything, so that a map whose cursor cannot go on after a write (a single-threaded one that fails fast) is not written while a cursor walks; the test still comes before the removal, so the rule above holds. An iterator's `remove` does remove while its cursor walks: an implementation whose cursor cannot go on after its current entry is removed overrides the views whose iterators' `remove` it supports (`IntObjectCursor`'s Javadoc says so). Found in the build (#37): the first version removed during the walk, and a single-threaded map on a `LinkedHashMap` threw `ConcurrentModificationException`.

**Spliterators.** Each view's spliterator walks the cursor and reports `NONNULL`, with `DISTINCT` for the key set and the entry set, and the cursor's own characteristics, read when the spliterator is made and masked to `ORDERED` and `CONCURRENT`, so that no cursor can make a view claim `SIZED` (`IntObjectCursor.characteristics()`, section 2.3): `ConcurrentIntObjectArrayMap`'s cursor reports `ORDERED` (it walks in key order) and `CONCURRENT`, so its views report both; a later single-threaded map's cursor would report neither. No view reports `SIZED` or `SUBSIZED`: a size read before the walk may not match what it finds while others write, and `AbstractCollection`'s default spliterator, which takes `SIZED` from `size()`, would make `stream().toList()` throw. This is what `ConcurrentSkipListMap`'s views report, less its key set's `SORTED`, and the concurrent series' (concurrent-series.md section 3.3). A single-threaded `IntObjectMap` loses only a pre-sized buffer by it.

No view supports `add`, as `Map` documents. An entry is an `AbstractMap.SimpleImmutableEntry`, made when it is read: `setValue` throws `UnsupportedOperationException`, as the concurrent series' entries do (concurrent-series.md section 2), since in a concurrent map the point may have changed before `setValue` is called; `replace(key, oldValue, newValue)` is the atomic form.

**What allocates.** The primitive methods allocate nothing of their own (an implementation says whether it keeps to that; `ConcurrentIntObjectArrayMap` does, section 4). Every boxed method may allocate: `Integer.valueOf` caches only -128 to 127. So do `cursor()`, the views and their iterators and entries, and `equals`, `hashCode` and `toString`. Each such method's Javadoc says so.

### 2.2 `ConcurrentIntObjectMap<V> extends IntObjectMap<V>, ConcurrentMap<Integer, V>`

What `ConcurrentMap` promises, for the primitive methods as well as the boxed ones:
- **Atomic.** `putIfAbsent`, `remove(key, value)`, `replace(key, value)` and `replace(key, oldValue, newValue)`, primitive and boxed, are atomic: no write to the same key comes between the read and the write. The four primitive forms are abstract again here, so that the atomicity is the implementation's, not a non-atomic default's. The four boxed forms are defaults again (`ConcurrentMap` declares them abstract, so `IntObjectMap`'s defaults would not be inherited without being restated): each unboxes and calls its primitive form, and is as atomic as it.
- **The functions.** `computeIfAbsent` (both forms), `computeIfPresent`, `compute`, `merge` and `replaceAll` are atomic in `ConcurrentMap`'s sense: the defaults are `ConcurrentMap`'s retry loops, written on the primitive atomic methods. So a function may be called more than once while other threads write the same key, and only the result that is stored is returned, as `ConcurrentSkipListMap` documents and unlike `ConcurrentHashMap`, which calls it at most once under a lock. With one writer it is called once. A function should have no side effects and should not write to the same map: with no lock, such a write is neither refused nor deadlocked, but the retry loop may overwrite it or call the function again. `Map` and `ConcurrentMap` both have defaults of these methods, and of `getOrDefault(Object, V)` and `forEach(BiConsumer)`, so this interface must restate each of the seven (a skeleton of the hierarchy compiled with `javac` in the design review); `getOrDefault` and `forEach` delegate to the primitive forms.
- **Memory consistency**, as `java.util.concurrent` states it: actions in a thread before it puts a value happen-before actions after a read of that value from the map in another thread.
- **Weakly consistent iteration.** `cursor()`, `forEach` and the views' iterators never throw `ConcurrentModificationException`, may or may not see writes made after they started, and see each key at most once.
- **Not atomic:** `size`, `clear`, `putAll`, `replaceAll` as a whole, `forEach`, `equals`, `hashCode` and `toString`, as in `ConcurrentHashMap`. `size` is exact when no write is in progress.

### 2.3 The cursor: `IntObjectCursor<V>`

```java
public interface IntObjectCursor<V> {
    boolean advance();      // moves to the next entry; false when there is none
    int key();              // the current entry's key
    V value();              // its value, as read when the cursor moved to it
    default int characteristics() { return 0; }  // Spliterator characteristics of the walk: ORDERED, CONCURRENT
}
```

`key()` and `value()` before the first `advance()`, or after one that returned `false`, throw `IllegalStateException`. `characteristics()` says how the cursor walks, as `Spliterator` characteristics, for the views' spliterators: `ORDERED` if it walks in an order the map defines, `CONCURRENT` if the map may be written by other threads while it walks; `ConcurrentIntObjectArrayMap`'s reports both. A cursor reads; it does not remove. It is the way to walk an `IntObjectMap` from outside without boxing; the views are built on it. A cursor is not safe to share between threads, though the map it walks may be.

### 2.4 `AbstractIntObjectMap<V> implements IntObjectMap<V>`

An interface cannot have a default `equals`, `hashCode` or `toString`, so this skeleton has them, as `AbstractMap` has for `Map`:
- `equals(Object)`: `Map`'s definition. The other object is a `Map` of the same size and every entry of this map is in it: looked up with `get(int)` if it is an `IntObjectMap`, else with `get(Integer)`.
- `hashCode()`: the sum over the entries of `key ^ value.hashCode()`, `Map.Entry`'s definition (`Integer.hashCode(key)` is `key`).
- `toString()`: `AbstractMap`'s form, `{1=a, 2=b}`, with a value that is the map itself shown as `(this Map)`, as `AbstractMap` does.

Each walks the cursor once; in a concurrent map they are computed while it may change, as `ConcurrentHashMap`'s are.

## 3. `ConcurrentIntObjectArrayMap<V>`

A public `final` class, mutable and safe to share between threads, not `Serializable` and not `Cloneable`.

### 3.1 Construction

`ConcurrentIntObjectArrayMap(int minKey, int maxKey)`: the map holds keys from `minKey` to `maxKey`, both included. `minKey > maxKey` is refused with `IllegalArgumentException` naming both, and so is a range of more than `Integer.MAX_VALUE - 8` keys, naming the range: that is the JDK's soft limit on an array's length (`ArraysSupport.SOFT_MAX_ARRAY_LENGTH`), the largest the JDK's own collections ask for. The count is computed in `long`, `(long) maxKey - minKey + 1`, since in `int` the range `Integer.MIN_VALUE..Integer.MAX_VALUE` overflows to 0. The constructor makes the slot array, all `null`; it is never allocated again. The array, `minKey` and the span `maxKey - minKey` are `final` fields, so that a map passed to another thread through a race (a plain field) is still seen with its storage. `minKey()` and `maxKey()` return the bounds; `MAX_KEYS` is the limit.

soliscode-market makes two: `new ConcurrentIntObjectArrayMap<>(1, 0xFFFF)` for order entry, and one from `0x10000000` for dealers, with as many slots as dealers it allows.

### 3.2 Keys outside the range

A key outside `minKey..maxKey` is never in the map. `get`, `getOrDefault`, `containsKey`, `remove` (both forms) and `replace` (both forms) answer for it as for an absent key (`null`, the default, `false`), because that answer is right. Every method that may store it refuses it with `IllegalArgumentException` naming `key`, its value and the range, after the null checks of section 2.1 and before calling any function or changing anything: `put`, `putIfAbsent`, `computeIfAbsent` (both forms), `compute` and `merge` (which the class overrides, so that the range is tested before the function runs), and `putAll`, which tests every key of its argument before it puts any (an argument that changes between the test and the puts, a concurrent map being written, can still be refused partway, with the entries before it put). `compute` and `computeIfAbsent` refuse an out-of-range key even when their function would have returned `null`, since the range test comes before the function. Storing it is impossible, and a silent drop would be a wrong answer. `computeIfPresent` and `replaceAll` find nothing out of range to act on. soliscode-market wants that refusal at dealer registration, at logon, off the hot path.

The test is one unsigned comparison: `index = key - minKey` (wrapping), and the key is in range when `Integer.compareUnsigned(index, maxKey - minKey) <= 0`. That holds for every `int` `minKey` and `maxKey`.

### 3.3 The storage and the operations

One `Object[] slots`, read and written through `MethodHandles.arrayElementVarHandle(Object[].class)`, and an `AtomicInteger size`, made with the map. The slot of key `k` is `slots[k - minKey]`. Each operation reads or writes that one slot:

| Operation | How |
|-----------|-----|
| `get`, `containsKey`, `getOrDefault` | the range test, then `getAcquire` of the slot |
| `put` | `getAndSet` of the slot (a volatile write that returns the old value) |
| `remove(key)` | `getAcquire`; if `null`, `null`; else `getAndSet(null)`, so that removing an absent key writes nothing to the line readers hold |
| `putIfAbsent` | `compareAndExchange(null, value)`: the witness is the value already there, or `null` if this call stored it |
| `remove(key, value)` | `false` if `value` is `null`; read; if absent, or not `equals` to `value`, `false`; else `compareAndSet(read, null)`, and on failure read again |
| `replace(key, value)` | read; if `null`, `null`; else `compareAndSet(read, value)`, and on failure read again |
| `replace(key, oldValue, newValue)` | read; if absent, or not `equals` to `oldValue`, `false`; else `compareAndSet(read, newValue)`, and on failure read again |
| `computeIfAbsent(int, IntFunction)` | `get`; if present, return it; else call the function, and if it gives a value, `putIfAbsent` it and return the winner |
| `compute`, `computeIfPresent`, `merge`, `replaceAll` | read the slot, call the function on what was read, and store the result with a compare-and-set (or compare-and-exchange from `null`) against that very reference; on failure read again and call the function again |

`equals` is called on the stored value, which is the caller's object, outside any lock; there is no lock. The remapping methods compare by reference, not `equals`, as `ConcurrentSkipListMap`'s do: `ConcurrentMap`'s default loops commit with `replace(key, oldValue, newValue)`, so a function's result could replace a value equal to, but not the same object as, the one it was given, put by another thread while it ran, and no order of the two calls gives that result (found by Codex's code review of #37; `ConcurrentIntObjectMap`'s Javadoc says the defaults do this). A `compareAndSet` fails only because another writer changed the slot in between, so a retry follows another thread's success.

**`size`** is changed by `incrementAndGet` or `decrementAndGet` when an operation's atomic result shows the slot went from `null` to a value or back. It is read with a volatile read, and `size()` returns it clamped at zero, `Math.max(0, n)`, as `ConcurrentHashMap` clamps its sum: a `put` and a `remove` of one key on two threads can apply their decrement before the increment, and a negative size would break `toArray` and `isEmpty`. Between a slot's change and the counter's another thread may see them disagree by the writes in flight; with no write in flight, it is exact. With one writer the counter is never contended. `isEmpty` is `size() == 0`.

**`clear`** reads each slot, and sets each one that holds a value to `null` with `getAndSet`, adjusting `size` for each value it removes. It is not atomic: a reader may see some keys gone and others not.

**Iteration.** `forEach(IntObjConsumer)` walks the slots in key order with `getAcquire` and calls the action for each value; it allocates nothing. `cursor()` returns a new cursor that does the same, one `advance()` at a time, keeping the key and value it read. Both take time proportional to the range, not to the size: 65,536 slots for order entry, a periodic walk for the journal publisher, which may allocate. Each entry seen is a value that was in its slot at the moment it was read, so no entry is torn; an entry put behind the walk is not seen, and one removed ahead of it is not.

**Not padded.** The slots are not spread over cache lines: soliscode-market writes at logon rates, so the writer seldom invalidates the readers' lines.

### 3.4 Progress

- `get`, `containsKey` and `getOrDefault` are wait-free: a range test and one load, with no retry.
- `put`, `remove(key)` and `putIfAbsent` are one atomic operation with no retry, so wait-free on hardware with an atomic swap and compare-and-exchange (x86, ARMv8.1's LSE); where the JVM builds them from a load-linked/store-conditional loop, lock-free.
- `computeIfAbsent(int, IntFunction)` is a `get`, the function, and one `putIfAbsent`, with no retry: wait-free but for its function.
- `remove(key, value)` and both `replace` are lock-free: a retry happens only after another writer's success on the same key. So are the boxed `compute`, `computeIfPresent`, `merge` and `replaceAll`, which the class overrides with loops of its own (section 3.3).
- `size`, `clear` and iteration are wait-free in the number of slots, `clear` being one atomic operation per slot.

No operation takes a lock, blocks, or waits for another thread.

### 3.5 Memory model

Every write is a volatile access (`getAndSet`, `compareAndSet`, `compareAndExchange`), and every read of a slot an acquire. A read that sees a value written by a write synchronises with it, so what the writer did before the write happens-before what the reader does after the read (`VarHandle`'s access modes, whose acquire read of a value written by a release or volatile write orders as JLS 17.4.4 orders volatile accesses; `ConcurrentHashMap`'s table reads, `tabAt`, rely on the same pairing). That is the guarantee of section 2.2, and it is what soliscode-market needs: a `Session` fully built on the library thread is fully seen on the poller that reads it. Each single-key operation is linearizable at its atomic access. Acquire on the read side, not volatile, is enough for that pairing, and is cheaper than a volatile read on hardware where the two differ; #42's baseline uses `AtomicReferenceArray.getAcquire` so that the comparison is like for like.

### 3.6 What allocates

Nothing after construction, in the primitive methods `get`, `containsKey`, `getOrDefault`, `put`, `remove` (both), `putIfAbsent`, `replace` (both), `computeIfAbsent(int, IntFunction)` (but for what its function allocates), `forEach(IntObjConsumer)` (but for its action), `size`, `isEmpty` and `clear`. A refused argument allocates its exception. The boxed methods, `cursor()`, the views and `equals`, `hashCode` and `toString` allocate, as section 2.1 says. The class Javadoc has the list.

## 4. Thread-safety in the Javadoc

The class's comment says, in this order: that it is safe to share between threads and takes no lock; the progress of section 3.4; the memory-consistency guarantee; what allocates (section 3.6); what is not atomic; and that a function given to a compute method may be called more than once when several threads write the key. `ConcurrentIntObjectMap`'s comment states section 2.2's promises; each method states its atomicity, and the `@complexity` of the iterating ones is the range, not the size.

## 5. Tests

- **The interfaces' contracts.** As java-conventions.md ("Tests") asks of an interface this project defines: `IntObjectMapContract` and `ConcurrentIntObjectMapContract`, one interface per primitive method or group with default `@Test` methods, in `com.soliscode.common.test.contract.intmap`, using only the JDK, JUnit, AssertJ, JSpecify, soliscode-test and the library's public main types; with a coverage test that each fails against a broken implementation (a `BreakableIntObjectMap`, as `BreakableConcurrentSeries` is for the series, series.md section 13), and a dependency test as `SeriesContractDependencyTest`. They cover each primitive method's result, the null-value refusal, `containsKey`'s agreement with `get`, the cursor's states, `forEach`, the boxed defaults' delegation and refusals, the views' `remove` and refused `add`, the immutable entries, and `equals` and `hashCode` against a `HashMap`.
- **`ConcurrentMap`'s contracts.** soliscode-test's `ThreadSafeConcurrentMapContract` (which brings `ConcurrentMapContract`, `MapContract`, the view contracts and `ThreadSafeViewRemoveIfContract` in it) on `ConcurrentIntObjectArrayMap` through its boxed methods, with an `IntegerProvider` bounded to the map's range, a range larger than the number of distinct keys the contracts ask for, as `SeriesContractTest` runs them on the series; and `SpliteratorMethodContract` on its key set, values and entry set, as on the concurrent series' views.
- **The class's own tests:** the range rules of section 3.2 at both ends, at `Integer.MIN_VALUE` and `Integer.MAX_VALUE` and with a range of one key; the constructor's refusals; `size` through every write; `clear`.
- **No allocation.** On a warmed map, each primitive method of section 3.6 is run N = 10,000 and 10N times (boxing the 90,000 extra keys would allocate about 1.4 MB, far over the bound), and the thread's allocated bytes (`com.sun.management.ThreadMXBean.getThreadAllocatedBytes`) must differ between the two runs by less than 1 KB (a fixed cost of measuring, independent of the count). The keys are outside -128..127, so that boxing one would allocate. A negative control in the same harness, boxing each key into an `Object[]` that keeps it, must show the bytes growing with the count, so that the harness is shown able to see an allocation. Escape analysis can remove a box that does not escape, so the test shows that nothing is allocated as compiled, not that the source never boxes; the source is also read for it in review.
- **Contention**, through soliscode-test's `ContentionCoordinator`, bounded by a JUnit `@Timeout`, as the concurrent series' are: readers during writes to the same keys see only values that were put, never a torn or foreign one; a value object with plain fields set before `put` is seen with those fields by every reader that sees it; writers on different keys all land, and `size` is exact afterwards; `put` and `remove(key)` raced on a few keys leave `size` equal to the keys held and to what their results reported, and `clear` raced with them leaves `size` equal to the keys held; writers racing `putIfAbsent` on one key have exactly one winner, and every one gets the winner's value; `remove(key, value)` and `replace(key, old, new)` races have one success; racing `computeIfAbsent` stores one value and returns it to all; a cursor, `forEach` and the key set's iterator, while the map is written between their steps (one thread), never throw and see each key at most once.
- **Why not jcstress.** The guarantees rest on single accesses to single slots with the JDK's documented `VarHandle` semantics; there is no multi-step protocol (no resize, no helping) whose interleavings a stress harness would find and a contention test would not. jcstress would also need a module of its own and the parent (#37's discussion). So the contention tests are the concurrency tests #37 asks for. The test that a value's plain fields are seen with it can fail only on weakly ordered hardware (ARM), not on x86, where every load is an acquire: on x86 the guarantee rests on the code using the documented access modes, which review checks.

## 6. The benchmark

#42, blocked by #37 and by soliscode/soliscode-parent#20: a JMH benchmark of `get` on the class, through the interface, and on a bare `AtomicReferenceArray.getAcquire`, single-threaded and with readers during writes, with `ConcurrentHashMap<Integer, V>` as a reference row; `get` must be within 1.2x of the bare array. Its results go in a section of this document.

## 7. Alternatives not taken

- **A lock-free resizing hash map** (`NonBlockingHashMapLong`'s design for `int`): what #37 was filed as. It allocates when it resizes, and under soliscode-market's churn removed-key markers force resizes; it is much harder to get right and to test. Not needed for keys in fixed small ranges (section 1).
- **A copy-on-write table** behind a `volatile` reference: lock-free, but every write copies and allocates.
- **Several ranges in one map:** one range per map (the user's decision); a caller with two ranges holds two maps.
- **fastutil's `Int2ObjectMap` as the interface:** it would make fastutil a compile-scope dependency of every user, and fastutil has no concurrent primitive map.
- **Plain release stores for one writer:** `putIfAbsent` and `remove(key, value)` would not be atomic, and a second writer (soliscode-market's `registerTakenOverSession`) would break it. At logon rates the atomic operations cost nothing.

## 8. What soliscode-market changes (soliscode/soliscode-market#441)

Not this task's: the acceptor holds two `ConcurrentIntObjectArrayMap<Session>`, calls `get(int)` on the hot path, and `idToSessionMap()` can still be handed out as a `Map<Integer, Session>`. The allocator's loop when all 65,535 ids are in use is soliscode-market's to fix.

## 9. Documents this changes

`architecture.md`: the `collection.map` row of section 3, the implementations of section 4, and section 5's list of types made for use from several threads, with its "No other main code ... uses `volatile`" sentence, which `VarHandle` access makes untrue. `RELEASES.md` `## Unreleased`: the six new types. When the code is built: `architecture.md` section 3's list of test packages (adding `com.soliscode.common.test.contract.intmap`), `constitution.md` sections 6 and 9, which say which collections are run against a contract, and `CLAUDE.md`'s test counts.

## 10. What is built

Built (#37), as sections 2 to 4 say, in `common-collection`'s `collection.map`: `IntObjectMap`, `ConcurrentIntObjectMap`, `AbstractIntObjectMap`, `IntObjConsumer`, `IntObjectCursor`, `ConcurrentIntObjectArrayMap`, and the package-private views, `IntObjectMapViews`. The tests of section 5, 703 of them on 2026-11-18:
- `com.soliscode.common.test.contract.intmap`: the contracts, 16 for `IntObjectMap` (`GetContract`, `PutContract`, `RemoveContract`, `ContainsKeyContract`, `GetOrDefaultContract`, `PutIfAbsentContract`, `RemoveIfEqualContract`, `ReplaceContract`, `ComputeIfAbsentContract`, `ComputeContract`, `ForEachContract`, `CursorContract`, `ViewsContract`, `ViewRemovalContract`, `BulkContract`, `EqualityContract`, in `IntObjectMapContract`) and 3 more for `ConcurrentIntObjectMap` (`AtomicWritesContract`, `ConcurrentComputeIfAbsentContract`, `WeakConsistencyContract`, in `ConcurrentIntObjectMapContract`); `IntObjectMapMethods`, a constant per method the two interfaces declare; `BreakableIntObjectMap`, with a break for each contract; `IntObjectMapContractCoverageTest` (5) and `IntObjectMapContractDependencyTest` (3), the latter `SeriesContractDependencyTest`'s check for this package.
- `collection.map`: `IntObjectMapContractTest` runs `ConcurrentIntObjectMapContract`'s 83 tests on four ranges (soliscode-market's 1 to 65,535, -1,000 to 1,000, and 4,096 keys at each end of `int`), and, so that the interfaces' defaults the class overrides are checked too, `IntObjectMapContract`'s 47 on a single-threaded map on a `LinkedHashMap` and the 83 on a `ConcurrentIntObjectMap` with only the abstract methods, 462 in all; `ConcurrentIntObjectArrayMapJdkContractTest` runs `ThreadSafeConcurrentMapContract`'s 158 on the map and `SpliteratorMethodContract`'s 20 on each of its views, 218; `ConcurrentIntObjectArrayMapTest` has the class's own 15 (its `@ConcurrencyTest` repeated 5 times): the range rules, the null checks before the range, `size`, the remapping methods' comparison by reference, the cursor's order and characteristics, `toString`, the allocation check and its negative control, and the publication of a value's plain fields.

The benchmark (section 6) is #42's.
