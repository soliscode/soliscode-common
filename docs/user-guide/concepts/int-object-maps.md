# Maps keyed by `int`

**In brief:** an `IntObjectMap<V>` is a `Map<Integer, V>` whose methods also take the key as a primitive `int`, so they never box it. `ConcurrentIntObjectArrayMap` holds a fixed range of keys in an array, one slot per key: lock-free, safe to share between threads, and allocation-free once it is made.

## What it is

Three interfaces and one implementation, in `com.soliscode.common.collection.map`:

- **`IntObjectMap<V>`** is a `Map<Integer, V>` with primitive forms of its methods: `get(int)`, `put(int, V)`, `remove(int)`, `containsKey(int)`, `getOrDefault`, `putIfAbsent`, `remove(int, Object)`, both `replace`s, `computeIfAbsent(int, IntFunction)`, `forEach(IntObjConsumer)` and `cursor()`. Java chooses an overload that needs no boxing first, so a call with an `int` key reaches them, and a call with an `Integer` reaches `Map`'s. It holds no `null` value, so a `null` from `get` means the key is absent.
- **`ConcurrentIntObjectMap<V>`** is also a `ConcurrentMap<Integer, V>`: atomic `putIfAbsent`, `remove(key, value)` and `replace`s, weakly consistent iteration, and `java.util.concurrent`'s memory-consistency guarantee.
- **`IntObjectCursor<V>`** walks a map without boxing: `advance()`, then `key()` and `value()`.
- **`ConcurrentIntObjectArrayMap<V>`** is the implementation: one slot per key from `minKey` to `maxKey`, fixed when it is made.

```mermaid
flowchart LR
    K["get 1002"] --> T["1002 minus minKey 1000 is slot 2, inside the range"]
    T --> L[one acquire load]
    L --> V[value or null]
    P["put 70000"] --> O[outside the range]
    O --> E[IllegalArgumentException]
```

In a `ConcurrentIntObjectArrayMap`:
- `get`, `containsKey` and `getOrDefault` are a range test and one load: no lock, no allocation, and they never wait.
- `put`, `remove(key)` and `putIfAbsent` are one atomic operation each. `remove(key, value)`, the `replace`s and the compute methods are [lock-free](../glossary.md): they retry only when another writer changed the same key first.
- No primitive method allocates once the map is made, but for what your functions allocate. The boxed methods, the cursor, the views and `equals`, `hashCode` and `toString` allocate.
- A key outside the range is never in the map. Reading it answers as for an absent key; storing it throws `IllegalArgumentException`, before any function is called.
- Memory is one reference per key of the range, whatever the size: about 256 KB for 65,536 keys.

## Why it works this way

A `ConcurrentHashMap<Integer, V>` boxes every `int` key it is given, and `Integer.valueOf` caches only -128 to 127, so a hot path that looks a session up by its id allocates on each call. Primitive hash maps that do not box (Agrona's, fastutil's) are not safe to share; the one that is (JCTools') allocates when it grows.

When the keys are a small known range (session ids from 1 to 65,535, slots in a table), an array indexed by `key - minKey` needs no hashing, no resizing and no removed-key markers: a removal sets a slot to `null`. That makes each operation on one key an atomic access on its slot, or a lock-free retry of one, so no lock is needed and nothing is allocated. What spans many keys is not atomic as a whole: `putAll`, `clear` and `replaceAll` apply key by key, and iteration, `size`, `equals` and `toString` may see another thread's writes part-way, as in `ConcurrentHashMap`.

The interfaces are kept apart from the array so that other storage (a single-threaded hash map, a `long`-keyed form) can implement them later, with their own rules.

## How it relates to other concepts

- **[Series](series.md):** a series also maps keys in order, but searches for them, takes any comparable key, and reads by position.
- **[Concurrent series](concurrent-series.md):** the other structure here safe to share between threads.

## Common misconceptions

- **"`forEach((k, v) -> ...)` boxes the key."** It chooses `forEach(IntObjConsumer)`, whose `k` is an `int`.
- **"`map.put(1, 2)` works on an `IntObjectMap<Integer>`."** It does not compile: both overloads need boxing, and Java cannot choose. Pass the value as an `Integer` variable.
- **"A compute function runs once."** With one writer it does. Under contention on the same key, a function may run more than once, and only the result stored is returned, as `ConcurrentHashMap`'s retry loops do; it should have no side effects.

## See also

- How-to: [How to map `int` keys to objects without boxing](../how-to/map-int-keys-without-boxing.md)
- Reference: [Error reference](../reference/errors.md#illegalargumentexception-key-is-outside-the-range)
