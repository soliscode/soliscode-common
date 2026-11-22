# Collection utilities

**In brief:** static operations that `java.util` lacks, on iterables, iterators, collections, lists, sets, arrays and comparators: find, remove and retain by a condition or by identity, binary searches for a value's neighbours, comparators that order by a field, and a segmented array for large, sparse data.

## What it is

| Class | Package | What it does |
|---|---|---|
| `IterableOps` | `collection` | `stream(iterable, parallel)`, `empty()`, `findFirst`, `pollFirst` (find and remove), and `asCollection` and `asSet`, which return the iterable itself if it is one, or else a copy |
| `IteratorOps` | `collection` | Operations that consume an iterator: `remainingSize`, `contains`, `containsAll`, `remove`, `removeIf`, `retainIf`, `getFirst`, `getLast`, `findFirst`, `findLast`, and their `...ByIdentity` forms. Those that remove use `Iterator.remove()` |
| `CollectionOps` | `collection` | The same operations on any `Iterable`, using the collection's own method where it has one: `size`, `toArray`, `contains`, `removeIf`, `retainIf`, `getFirst`, `getLast`, `findFirst`, `findLast`, `removeFirst` |
| `Compare` | `collection` | Comparators: `naturalOrder()`, `reverseOrder()`, their `NullsFirst` and `NullsLast` forms, `naturalOrderBy(mapper)` and `reverseOrderBy(mapper)` (order by a field), `naturalDateOrder()` and `reverseDateOrder()` |
| `ListOps` | `collection.list` | `binarySearch` over a range, and `binaryLowerIndexSearch`, `binaryFloorIndexSearch`, `binaryCeilingIndexSearch` and `binaryHigherIndexSearch`: the index of a value's neighbour in any sorted `List`; `generate(size, supplier)` |
| `SetOps` | `collection.set` | `of(iterable)`, a new `HashSet`, and `ofIdentity(iterable)`, a new `IdentitySet` |
| `ArrayOps` | `collection.array` | `fill` of a range or from an iterator, `reverse` in place, `generator(Class)` for `toArray(IntFunction)`, `triangularArray` |
| `SegmentedArray` | `collection.array` | A fixed-length array stored in segments, each allocated on its first non-null write |

The `find...` operations return `null` when no element matches, marked `@Nullable`, and so do `get...` and `removeFirst` on an empty iterable, but for one exception: on an empty `SequencedCollection` (a `List`, a `Deque`, a `LinkedHashSet`), `CollectionOps.getFirst`, `getLast` and `removeFirst` use the collection's own methods, which throw `NoSuchElementException`, as `List.getFirst` does. The neighbour searches use `SortedList`'s convention: `-1` when there is no lower or floor element, `size()` (or the range's end) when there is no ceiling or higher one.

`SegmentedArray` is for an array too large, or too sparsely written, to allocate at once: `new SegmentedArray<>(1024, 1_000_000)` costs only its table of segments until you write, and then one segment of 1,024 elements for each part you write to. An element never set reads `null`.

```mermaid
flowchart LR
    I[any Iterable] --> CO[CollectionOps]
    CO -->|a Collection| M[its own method]
    CO -->|otherwise| IO[IteratorOps on its iterator]
```

## Why it works this way

`Collection` has `removeIf`, but not "find the first that matches", "remove the first that matches and give it to me", or "the last element of anything iterable". Streams answer some of these, but cannot remove, and allocate for a simple question. These operations do the job in one pass over the iterator, and `CollectionOps` uses a faster path where the type has one: a `SequencedCollection`'s `getLast`, a `Collection`'s `contains`.

The neighbour searches exist because `Collections.binarySearch` gives only an exact match or an insertion point, and turning that into "the greatest element below `x`" in the presence of duplicates is easy to get wrong. `SortedArrayList` and the series use the same searches.

## How it relates to other concepts

- **[Sorted lists](sorted-lists.md):** a `SortedList` has the neighbour searches as methods; `ListOps` brings them to any sorted `List`.
- **[Identity sets](identity-sets.md):** the `...ByIdentity` operations are an identity set's comparison, on any collection.
- **[Views](views.md):** a filtered view shows the elements a condition accepts for as long as you hold it; `removeIf` and `retainIf` change the collection once.

## Common misconceptions

- **"`IteratorOps.contains` leaves the iterator where it was."** It consumes the elements it visits, as every `IteratorOps` operation does. Use `CollectionOps` on the collection to leave it untouched.
- **"`ArrayOps.fill(array, start, end, value)` fills from 0."** It fills `[start, end)` only, since 0.1.3.

## See also

- Reference: [API reference](../reference/api.md), the packages `com.soliscode.common.collection`, `.list`, `.set` and `.array`
- [Sorted lists](sorted-lists.md)
