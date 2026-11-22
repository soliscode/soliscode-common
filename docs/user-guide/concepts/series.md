# Series

**In brief:** a `Series` is a sorted map of points, one value per key, that you can also read by position and ask for the value ["as of"](../glossary.md) a key. It is a `java.util.NavigableMap`, so everything you know about `TreeMap` holds, and it adds what a map lacks.

## What it is

A series holds points, a key and a value, in key order, one point per key. It is built mostly by appending in key order (a price each tick, a rate each date), and read in three ways:

- **By key.** `get(key)` is an exact match, as on any map. `valueAsOf(key)` is the value of the point at the greatest key at or before `key`: the rate in force on a date, the last price before a time. It returns `null` before the first key.
- **By position.** `keyAt(i)`, `valueAt(i)`, `entryAt(i)`, `setValueAt` and `removeAt` read and write the point at index `i`, from 0 to `size() - 1`. `indexOfKey(key)` gives a key's index, or `-(insertion point) - 1`, as `Collections.binarySearch` does. `floorIndex`, `lowerIndex`, `ceilingIndex` and `higherIndex` give the index of a key's neighbour, `-1` or `size()` when there is none, so that each is a valid end of `subSeries(fromIndex, toIndex)`, the view by position. `offsetEntry(key, n)` is the point `n` places on from `key`.
- **At the ends.** `firstEntry` and `lastEntry` take constant time.

```mermaid
flowchart LR
    K["key 2026-05-15"] --> F[floor search]
    F --> P["point 2026-04-01 = 3.25"]
    P --> VA["valueAsOf gives 3.25"]
    K --> G[exact search]
    G --> N["get gives null"]
    I["index 0"] --> A["keyAt gives 2026-01-01"]
```

Every view of a series is a series too: `subMap`, `headMap`, `tailMap`, `descendingMap` and `subSeries` return a `Series`, with its own indexes, in its own order (on a `descendingMap()`, index 0 is the last point). A key-range view follows every change to the series, as `TreeMap`'s views do; adding through it a key outside its range throws `IllegalArgumentException`.

A series holds no `null` key or value. Every method that would store one refuses it with `NullPointerException` naming the argument, so a `null` result always means "no such point".

There are two implementations, which differ only in how they store the points:

| | `ParallelArraySeries` | `SegmentedArraySeries` |
|---|---|---|
| Storage | Two parallel arrays, of keys and of values | Arrays of at most 512 points each (or a length you give) |
| Read by key, as of a key, neighbours | `O(log n)` | `O(log n)` |
| Append after the last key | `O(1)` amortised | `O(1)` amortised |
| Insert before the last key, remove | `O(n)`: moves the points after it | `O(S + m)`: moves the points of one segment |
| Read by position | `O(1)` | `O(log m)`; `O(1)` at the ends |
| Best for | A series built in key order and read many times | A series also inserted into, or removed from, in the middle |

Both are mutable and not safe to share between threads, as `TreeMap` is not. A series to share is a [concurrent series](concurrent-series.md).

## Why it works this way

The JDK covers each way of reading separately. A `TreeMap` has key navigation and range views but no positions, and costs a node, about 40 bytes, per point. An `ArrayList` searched with `Collections.binarySearch` has positions, but you keep the keys and values in step yourself. A series gives all three on one object, in compact arrays, with the JDK's names wherever the JDK has the operation.

`get` stays an exact match because a series is a `Map`: code that takes a `Map` or a `NavigableMap` must see the behaviour those interfaces document. The as-of lookup has its own name, `valueAsOf`, so that neither is mistaken for the other. Positional methods end in `At` so that they never clash with a map's methods: `get(150)` on a `Series<Integer, String>` is the key 150, never an index.

The index searches return `-1` and `size()` rather than throwing, so that "the 20 points before a date" is one line: `s.subSeries(Math.max(0, i - 20), i)` with `i = s.ceilingIndex(date)`.

## How it relates to other concepts

- **[Concurrent series](concurrent-series.md):** a `ConcurrentSeries` is a `Series` safe to share between threads, and a `ConcurrentNavigableMap`.
- **[Sorted lists](sorted-lists.md):** a series is the map form of a sorted array, with the same convention for neighbour indexes.
- **[Maps keyed by `int`](int-object-maps.md):** for a fixed range of `int` keys, read by key only, an `IntObjectMap` needs no search at all.

## Common misconceptions

- **"`get(date)` gives the value in force on that date."** It gives the value set on exactly that date, or `null`. Use `valueAsOf(date)`.
- **"`put` of a key already present adds a second point."** It replaces the value, as on any map, and returns the old one.
- **"`subSeries(10, 20)` on a series of `Integer` keys is the keys 10 to 20."** It is the points at indexes 10 to 19. The key range is `subMap(10, 20)`.

## See also

- How-to: [How to look up a value as of a key](../how-to/look-up-a-value-as-of-a-key.md)
- How-to: [How to read a series by position](../how-to/read-a-series-by-position.md)
- Reference: [API reference](../reference/api.md), the package `com.soliscode.common.collection.series`
