# Concurrent series

**In brief:** a `ConcurrentSeries` is a [series](series.md) safe to share between threads, and a `java.util.concurrent.ConcurrentNavigableMap`. `CopyOnWriteSeries` lets readers read without a lock; `ReadWriteLockedSeries` lets several threads change it anywhere.

## What it is

A `ConcurrentSeries<K, V>` does everything a `Series` does, and adds what `java.util.concurrent` promises:

- **Atomic compound operations.** `putIfAbsent`, `remove(key, value)`, both `replace`s, `computeIfAbsent`, `computeIfPresent`, `compute` and `merge` are atomic, as `ConcurrentMap` documents. So are `putAll` (every point added, or none), `replaceAll`, `clear`, `pollFirstEntry`, `pollLastEntry`, `removeAt` and `setValueAt`.
- **Functions run under the write lock**, at most once per key for the compute methods and `merge`. A function may read the series, and sees it as it was before the call; a write to the series from inside one throws `IllegalStateException` and changes nothing.
- **[Weakly consistent](../glossary.md) iterators and views.** They never throw `ConcurrentModificationException`, and return each point at most once. Every entry the series returns is an immutable snapshot: `setValue` throws `UnsupportedOperationException`, as in `ConcurrentSkipListMap`.
- **Each positional method is atomic**, but two calls are two moments. `s.keyAt(s.floorIndex(k))` may read another point than the one `floorIndex` found, if another thread changed the series between the calls. `snapshot()` returns an immutable `Series` (a [snapshot](../glossary.md)) of the points at one moment, to read by position for as long as you need.
- **Memory consistency.** What a thread did before it put a key or value into the series happens-before what another thread does after it reads that key or value from it.

Two implementations:

```mermaid
flowchart TB
    subgraph CopyOnWriteSeries
        R1[readers] --> V[volatile reference]
        V --> S1[immutable state]
        W1[writer, under a lock] --> S2[new state]
        S2 -->|published| V
    end
    subgraph ReadWriteLockedSeries
        R2[readers, read lock] --> SA[SegmentedArraySeries]
        W2[writers, write lock] --> SA
    end
```

| | `CopyOnWriteSeries` | `ReadWriteLockedSeries` |
|---|---|---|
| How | A `volatile` reference to an immutable state. A write makes a new state under a lock and publishes it | A `SegmentedArraySeries` behind a `ReentrantReadWriteLock` |
| A read | Takes no lock, and never waits | Takes the read lock, and waits while a writer holds the write lock |
| Append after the last key | `O(1)` amortised | `O(1)` amortised, under the write lock |
| Insert, remove, replace a value | `O(n)`: copies the arrays | `O(S + m)` to insert or remove, `O(log n)` to replace |
| `snapshot()` | `O(1)`: it is the current state | `O(n)`: a copy under the read lock |
| Iterators | See the state of the moment they were made | See later changes; find each next point under the read lock |
| Best for | A series read far more often than it is changed: a curve built once, or a time series appended to by one thread and read by many | A series changed often anywhere, by several threads |

For a sorted map shared between threads with no need of positions or as-of lookups, `ConcurrentSkipListMap` is the JDK's answer. For one thread, or a series the caller guards, a plain `ParallelArraySeries` or `SegmentedArraySeries` costs less.

## Why it works this way

A series is read far more than it is written in most uses: many pricing threads read a curve that changes once a day, or a tick series that one thread appends to. Copy-on-write makes every read as cheap as a plain series', with one `volatile` read and no lock, and makes an append cheap too: it writes into spare room at the end of the arrays, which no published state reads. The price is a copy of the arrays for any other change, which suits a series rarely changed in its middle.

A read-write lock suits the opposite case. Writes cost what a segmented series' do, but every reader updates the lock's shared count, so readers on many cores pay for each other's reads.

Positions are the hard part of sharing a sorted structure: an index means nothing once another thread inserts before it. Rather than lock across calls, a concurrent series makes each positional call atomic and offers `snapshot()` for longer reads. While every write is an append, a point's index never changes, so a reader of an append-only series can read by index safely.

The compute functions run under the write lock, at most once, because a series' functions in this use (a running total, a last-seen value) often have effects that must not happen twice. `ConcurrentSkipListMap` retries them instead.

## How it relates to other concepts

- **[Series](series.md):** a concurrent series is a series, with the same methods, indexes and nullness.
- **[Maps keyed by `int`](int-object-maps.md):** `ConcurrentIntObjectArrayMap` is the other structure here safe to share, lock-free, for a fixed range of `int` keys.
- **[How to share a series between threads](../how-to/share-a-series-between-threads.md):** step 5 replaces a whole series at once, by building a new one and publishing it through an `AtomicReference`; `clear` then `putAll` lets a reader see the empty series between them.

## Common misconceptions

- **"`clear()` then `putAll(newPoints)` replaces the series at once."** They are two writes: a reader can see the empty series between them. Build a new series and publish it.
- **"I can change an entry in place."** Its `setValue` throws. Use `put`, or `replace(key, oldValue, newValue)` to change it only if no other thread did first.
- **"Iterating a `ReadWriteLockedSeries` holds the read lock."** It holds no lock between steps. Each step finds the next point under the read lock, so the iteration sees later changes and never blocks a writer for long.

## See also

- How-to: [How to share a series between threads](../how-to/share-a-series-between-threads.md)
- Reference: [Error reference](../reference/errors.md#illegalstateexception-write-from-inside-an-operation-of-this-series)
