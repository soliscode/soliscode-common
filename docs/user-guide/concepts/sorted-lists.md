# Sorted lists

**In brief:** a `SortedList` is a `List` that keeps its elements in order, by their natural order or a comparator, and adds what an order makes possible: the neighbours of a value, its insertion point, and views of a range of values. `SortedArrayList` is the implementation, on an array.

## What it is

A `SortedList<E>` is a `java.util.List<E>`, so it has indexes, `get(int)`, iteration in order, and every other `List` method. What it adds comes from its order:

- **[Neighbours](../glossary.md).** `lower`, `floor`, `ceiling` and `higher` return the element less than, at or below, at or above, and greater than a value, or `null` if there is none, as `NavigableSet`'s do. `lowerIndex`, `floorIndex`, `ceilingIndex` and `higherIndex` return its index instead: `-1` when there is no lower or floor element, `size()` when there is no ceiling or higher one, so that each result is a valid end of `subList(int, int)`.
- **Search.** `search(e)` is a binary search, with `Collections.binarySearch`'s answer: the index of an equal element, or `-(insertion point) - 1`, where the [insertion point](../glossary.md) is the index the value would go at.
- **Range views.** `subList(from, to)`, `subList(from, fromInclusive, to, toInclusive)`, `headList` and `tailList` take values, not indexes, as `TreeSet`'s `subSet`, `headSet` and `tailSet` do. `descendingList()` is the list in reverse order, itself a `SortedList`.

`SortedArrayList` stores its elements in an array, as `ArrayList` does. Reading by index, iterating and `size` take constant time; `contains`, `indexOf` and the neighbour searches take logarithmic time; `add` and `remove` find their place in logarithmic time, then move the elements after it, as `ArrayList` does, so they take linear time, and appending an element that belongs at the end takes amortised constant time.

```mermaid
flowchart LR
    A[add 25] --> S[binary search for its place]
    S --> I[insert at index 2]
    I --> L["[10, 20, 25, 30]"]
    L --> F["floor 27 is 25"]
    L --> V["tailList 20 is a view of 20, 25, 30"]
```

Every method that stores an element puts it where it belongs. An index given to `add(int, E)` or `set(int, E)` is only where the search starts: the element still goes to its place. A `SortedArrayList` holds no `null`, whatever its comparator: `add(null)` throws `NullPointerException("element")`, and `addAll` of a collection that holds one throws `NullPointerException("c contains a null element")` and adds nothing ([Error reference](../reference/errors.md#nullpointerexception-c-contains-a-null-element)).

For the same reason, a sorted list's list iterators, from `listIterator()` and `listIterator(int)`, on the list, its views and `descendingList()`, support `remove` but not `set` or `add`, which throw `UnsupportedOperationException` ([Error reference](../reference/errors.md#unsupportedoperationexception)). An element stored at the iterator's position would have to move to keep the order, and the iterator would then be in the wrong place. Before 0.1.7, `listIterator(int)`, and `descendingList()`'s and `reversed()`'s iterators, took them and moved the element. Replace an element with the list's `set(int, E)`, which moves it where it belongs, and add one with `add(E)`.

## Why it works this way

The JDK keeps values in order in a `TreeSet` or a `TreeMap`, but they have no indexes, hold no duplicates, and cost a node per element. A sorted array gives the order with a list's indexes, duplicates, compact storage and fast reads, and pays for it on inserts in the middle. It suits data built mostly in order and read many times: prices, timestamps, ranked results.

The range views take values because that is what a sorted list is asked: "the trades between 10:00 and 11:00", not "the trades at indexes 40 to 95". A view is held to its range: adding through `headList(30)` an element of 30 or more throws `IllegalArgumentException`, as `TreeSet.headSet` does, so that a view never holds an element outside it.

A view by value keeps its range of values, not its indexes. What you change through it changes the list, and what you change in the list, through the view or not, shows in it: `tailList(20)` holds every element from 20 on, as the list stands now. Adding or setting through it an element outside its range throws `IllegalArgumentException`. A view by index, `subList(int, int)`, is fail-fast, as `ArrayList`'s is: once an element is added to or removed from the list other than through it, it throws `ConcurrentModificationException`, as do the list's iterators and the views' after such a change. `descendingList()` follows every change, since it is the whole list reversed.

## How it relates to other concepts

- **[Series](series.md):** a series is the map form of a sorted array: one value per key, read by key or by position, with the same convention for neighbour indexes.
- **[Views](views.md):** `Views.reverseSortedList`, `mappedSortedList`, `synchronizedSortedList` and `unmodifiableSortedList` wrap a sorted list and return one.
- **[Collection utilities](collection-utilities.md):** `ListOps`' binary searches find the same neighbours in any sorted `List`, and `ListCursor` walks one range after another.

## Common misconceptions

- **"`subList(10, 30)` gives the elements from 10 to 30."** On a `SortedList<Integer>`, `int` arguments choose `List.subList(int, int)`, by index. Use `subList(10, true, 30, false)` for values ([Troubleshooting](../troubleshooting.md#sublist-on-a-list-of-integers-takes-indexes)).
- **"`add(index, e)` puts `e` at `index`."** It puts `e` where it belongs. The index is a hint for the search.
- **"A sorted list is a set."** It holds duplicates. `remove(Object)` removes one of them, and `indexOf` and `lastIndexOf` give the first and the last.
- **"It is safe to share between threads."** It is not. See [How to make a sorted list read-only or synchronized](../how-to/make-a-sorted-list-read-only-or-synchronized.md).

## See also

- How-to: [How to keep a list sorted as you add to it](../how-to/keep-a-list-sorted.md)
- How-to: [How to walk a sorted list range by range](../how-to/walk-a-sorted-list-range-by-range.md)
- Reference: [API reference](../reference/api.md), the package `com.soliscode.common.collection.list`
