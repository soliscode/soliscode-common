# Glossary

**As of**
: The value of a series as of a key is the value of its point at the greatest key at or before it: the value in force then. See [Series](concepts/series.md).

**Ceiling, floor, higher, lower**
: A value's neighbours in an order, as `NavigableSet` names them: the ceiling is the least element at or above it, the floor the greatest at or below it, the higher the least above it, and the lower the greatest below it. See [Sorted lists](concepts/sorted-lists.md).

**Concurrent series**
: A series safe to share between threads, and a `ConcurrentNavigableMap`: `CopyOnWriteSeries` or `ReadWriteLockedSeries`. See [Concurrent series](concepts/concurrent-series.md).

**Copy-on-write**
: A structure that never changes a state readers may hold: a write makes a new state and publishes it. Readers then take no lock. See [Concurrent series](concepts/concurrent-series.md).

**Cursor**
: An object that walks a structure one step at a time, and reads where it is: `IntObjectCursor` walks a map keyed by `int` without boxing, and `ListCursor` walks a sorted list range by range.

**Identity**
: Two references are identical when they are the same object (`a == b`), whatever `equals` says. See [Identity sets](concepts/identity-sets.md).

**Insertion point**
: The index where a value would go in a sorted list or series. A search that does not find the value returns `-(insertion point) - 1`, as `Collections.binarySearch` does, so the answer is negative but keeps the place.

**Lock-free**
: An operation that never waits for a lock: when threads contend, at least one of them always makes progress. `ConcurrentIntObjectArrayMap`'s writes are lock-free. See [Maps keyed by `int`](concepts/int-object-maps.md).

**Null-marked**
: A package annotated `@NullMarked` ([JSpecify](https://jspecify.dev/)): a type in it is never `null` unless marked `@Nullable`. Every package of these libraries is. See [API reference](reference/api.md#stability-and-versioning).

**Point**
: A key and its value in a series, a `Map.Entry`. A series holds one point per key. See [Series](concepts/series.md).

**Range view**
: A view of the part of a sorted list or series between two values or keys: `subList`, `headList`, `tailList`, `subMap`, `headMap`, `tailMap`. Adding through it a value outside its range is refused.

**Series**
: A sorted map of points, one per key, that can also be read by position and as of a key: a `Series`, which is a `NavigableMap`. See [Series](concepts/series.md).

**Snapshot**
: An immutable copy of a concurrent series at one moment, from `snapshot()`, or an immutable entry, whose `setValue` throws. See [Concurrent series](concepts/concurrent-series.md).

**Sorted list**
: A `List` kept in the order of its elements, a `SortedList`; `SortedArrayList` is its implementation. See [Sorted lists](concepts/sorted-lists.md).

**Typed key**
: A key that carries the class of its value, a `TypedKey`, so that a typed map can return the value with its type. See [Typed maps](concepts/typed-maps.md).

**View**
: An object that presents another collection, filtered, mapped, reversed or guarded, and reads through to it: it holds no elements of its own. See [Views](concepts/views.md).

**Weakly consistent**
: An iterator or view of a concurrent collection that never throws `ConcurrentModificationException`, returns each element at most once, and may or may not see changes made after it was made, as `java.util.concurrent` defines the term.

## See also

- [The SolisCode parent's glossary](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.19/docs/guide/09-glossary.md)
- [Concepts](concepts/README.md)
