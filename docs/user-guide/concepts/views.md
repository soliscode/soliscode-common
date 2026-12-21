# Views

**In brief:** a [view](../glossary.md) presents a collection differently (filtered, mapped, reversed, without nulls, read-only, synchronized or locked) without copying it. It reads through to the collection it views, so it always shows that collection's current elements, and what you change through it changes that collection. `Views` makes them.

## What it is

`com.soliscode.common.collection.view.Views` has a static factory for each view. The view classes are in the packages under it, which the module does not export and which are not public API: hold a view by its interface (`List`, `Set`, `SortedList`, `Map`), never by its class.

| View | Factory | What it shows | What you can change through it |
|---|---|---|---|
| Filtered | `filteredIterable`, `filteredCollection`, `filteredList`, `filteredSet`, `filteredSequencedCollection`, `filteredMap`, `keyFilteredMap`, `valueFilteredMap`, `filteredSequencedMap` (since 1.0.0), `filteredIterator`, `filteredSpliterator` | The elements a predicate accepts. A list's indexes count those elements only | Everything, but an element the filter refuses, which throws `IllegalArgumentException` |
| Mapped | `mappedCollection`, `mappedList`, `mappedSortedList`, `mappedIterator` | Each element through a function | `mappedCollection` and `mappedIterator`: removal, and `mappedCollection` with an inverse function also adds. `mappedList` and `mappedSortedList`: nothing |
| Reversed | `reverseList`, `reverseSortedList` | The list in reverse order | Everything the list supports |
| Without nulls | `preventNullsCollection`, `preventNullsList` | The elements but the nulls | Everything, but a `null`, which throws `NullPointerException` |
| Unmodifiable | `unmodifiableIterable`, `unmodifiableSortedList` | Every element | Nothing: each change throws `UnsupportedOperationException` |
| Synchronized | `synchronizedSortedList`, `synchronizedIterable` (since 1.0.0) | Every element; each call of the sorted list's holds a lock, and of the iterable's, `forEach` (iterate or stream either while holding the lock yourself) | Everything, under the lock |
| Locked | `lockedIterable` | Every element; each read holds a read lock, the iterator's `remove` the write lock | The iterator's `remove` |
| Adapted | `asSet`, `asCollection` (since 1.0.0) | A collection as a `Set`, an iterable as a `Collection` | What the underlying collection supports |

`Views.builder(...)` chains them, for an `Iterable`, a `Collection`, a `List` or a `SortedList`: `Views.builder(trades).filter(Trade::isOpen).map(Trade::id).unmodifiable().build()`. Each step wraps the view of the step before.

```mermaid
flowchart LR
    C[(the list)] --> F[filtered view]
    F --> M[mapped view]
    M --> U[unmodifiable view]
    U --> Y([your code])
    Y -. reads through .-> C
```

The views keep the `java.util` contract of the interface they implement: a filtered list equals any list with the same elements in the same order, a filtered set any set, and their spliterators report `ORDERED` when the collection they view is ordered. Where a view departs from its interface's contract, its Javadoc says so.

The proxies in `com.soliscode.common.collection.proxy` (`IterableProxy`, `CollectionProxy`, `SequencedCollectionProxy`, `ListProxy`, `ListIteratorProxy`, and `SortedListProxy` in `collection.list`) pass every call to the object they wrap. Some of the views are built on them (the reversed list, the unmodifiable iterable), and so can a wrapper of your own, which then overrides only the methods that differ.

## Why it works this way

A copy costs memory and time, and goes stale the moment the original changes. A view costs neither, and is never stale: a filtered list of open trades shows a trade the moment it is opened in the underlying list. Views also let you hand out less than you hold: an unmodifiable view to a caller that must not change the list, a filtered one to a caller that may see only part of it.

The price is that a view does its work on every read. A filtered list finds its `i`-th element by counting the accepted ones, so `get(i)` and `size()` take linear time; a null-preventing list counts its nulls in the same way. For a collection read many times and rarely changed, a copy (`List.copyOf(view)`) may be faster.

A filtered view refuses an element its filter refuses, rather than storing it hidden, because a view that accepted an element and then did not show it would break the collection contract (`add` returning `true`, `contains` returning `false`). `addAll` refuses the whole call, adding nothing, if any element fails.

## How it relates to other concepts

- **[Sorted lists](sorted-lists.md):** `descendingList()` is a reversed view, and the sorted-list views return a `SortedList`.
- **[Concurrent series](concurrent-series.md):** for a structure shared between threads, a concurrent collection is usually better than a synchronized view, which makes every reader wait for every other.
- **[Collection utilities](collection-utilities.md):** `CollectionOps` and `IteratorOps` do the same jobs (find, remove, retain) once, without a view.

## Common misconceptions

- **"Iterating a synchronized view is safe."** Each call holds the lock, but an iteration is many calls. Hold the view's lock around the whole iteration: `synchronized (view) { for (E e : view) ... }`, as with `Collections.synchronizedList`.
- **"A mapped collection can take new elements."** Only one made with an inverse function, `mappedCollection(c, mapper, unmapper)`, can: the view needs it to know what to store.
- **"A view is a snapshot."** It is the collection itself, seen differently. To keep the elements as they are now, copy them.

## See also

- How-to: [How to filter or map a collection without copying it](../how-to/filter-or-map-a-collection-without-copying.md)
- How-to: [How to make a sorted list read-only or synchronized](../how-to/make-a-sorted-list-read-only-or-synchronized.md)
- Reference: [Error reference](../reference/errors.md#illegalargumentexception-does-not-satisfy-the-filter)
