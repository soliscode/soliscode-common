# Error reference

The libraries refuse an invalid argument with an exception, never with a wrong answer. Most messages name the argument that was refused, so the message alone tells you what to fix. This page lists each message you can see, as the libraries print it.

## Error index

| Exception | Message (shortened) |
|---|---|
| [`NullPointerException`](#nullpointerexception-naming-an-argument) | `key`, `value`, `element`, `c`, `from`, … |
| [`NullPointerException`](#nullpointerexception-c-contains-a-null-element) | `c contains a null element` |
| [`NullPointerException`](#nullpointerexception-the-supplier-returned-null) | `the supplier returned null` |
| [`NullPointerException`](#nullpointerexception-from-preconditionsnotnull) | `list must not be null`; in 0.1.7 and earlier `[1]`, or no message |
| [`IllegalArgumentException`](#illegalargumentexception-element-out-of-range) | `element out of range: 30`, `key out of range` |
| [`IllegalArgumentException`](#illegalargumentexception-from-is-greater-than-to) | `fromKey > toKey`, `from is greater than to` |
| [`IllegalArgumentException`](#illegalargumentexception-key-is-outside-the-range) | `key: 10 is outside the range 0 to 9` |
| [`IllegalArgumentException`](#illegalargumentexception-does-not-satisfy-the-filter) | `element -1 does not satisfy the filter` |
| [`IllegalArgumentException`](#illegalargumentexception-from-a-constructor) | `minKey: 5 is greater than maxKey: 1`, `segmentLength: 0 must be positive` |
| [`IllegalArgumentException`](#illegalargumentexception-from-preconditions) | `initialCapacity must be 0 or more: -1`, `dates must not be empty`, …; in 0.1.7 and earlier `value: -1 cannot be negative`, … |
| [`IndexOutOfBoundsException`](#indexoutofboundsexception) | `index: 5, size: 2`, `toIndex: 5, size: 2`, … |
| [`ConcurrentModificationException`](#concurrentmodificationexception) | no message |
| [`IllegalStateException`](#illegalstateexception-write-from-inside-an-operation-of-this-series) | `write from inside an operation of this series` |
| [`IllegalStateException`](#illegalstateexception-the-supplier-called-get-on-its-own-initializer) | `the supplier called get() on its own initializer` |
| [`UnsupportedOperationException`](#unsupportedoperationexception) | `a snapshot of a concurrent series is immutable`, or no message |
| [`ClassCastException`](#classcastexception-from-a-typed-map) | `Cannot cast java.lang.String to java.lang.Integer` |

---

### NullPointerException naming an argument

**Message**

```text
key
```

The message is the name of the argument that was `null`: `key`, `value`, `oldValue`, `newValue`, `element`, `e`, `c`, `from`, `to`, `fromKey`, `toKey`, `fromElement`, `toElement`, `comparator`, `cmp`, `filter`, `mappingFunction`, `remappingFunction`, `function`, `action`, `supplier`, `array`, `lock`, and the like.

**Cause:** a `null` was passed where the libraries never take one. A series, a map keyed by `int`, a sorted list and the null-preventing views hold no `null`, so each method that would store one refuses it, whether or not the key is present. A factory or constructor refuses a `null` comparator, function or lock in the same way.

**Fix:**
1. Find the argument the message names in the call at the top of the stack trace.
2. Pass a value that is not `null`. To record "no value" for a key, remove the key instead: a `null` from `get` already means that the key is absent.

**See also:** [Series](../concepts/series.md), [Sorted lists](../concepts/sorted-lists.md)

---

### NullPointerException: c contains a null element

**Message**

```text
c contains a null element
```

**Cause:** `addAll` on a `SortedArrayList` (or its constructor from a collection) was given a collection that holds a `null`. Nothing was added: the list is checked before it changes.

**Fix:**
1. Remove the nulls first, for example with `c.stream().filter(Objects::nonNull).toList()`.

**See also:** [Sorted lists](../concepts/sorted-lists.md)

---

### NullPointerException: the supplier returned null

**Message**

```text
the supplier returned null
```

**Cause:** the supplier of an `Initializer` returned `null`. An initializer keeps only a value that is not `null`; the next `get()` calls the supplier again.

**Fix:**
1. Make the supplier return a value, or throw an exception that says why it cannot. To hold "maybe nothing", make the initializer's type an `Optional`.

**See also:** [Lazy initialisation](../concepts/lazy-initialisation.md)

---

### NullPointerException from Preconditions.notNull

**Message**

```text
list must not be null
```

In 0.1.7 and earlier, from `notNull(Object...)`, removed in 1.0.0: `[1]`, or no message.

**Cause:** an argument checked with `Preconditions.notNull(value, name)`, or with `notEmpty(collection, name)` or `nonEmptyDateRange`, was `null`; the message names it. From 1.0.0 the libraries' own constructors and methods check this way: `TypedKey`, `ListCursor`, `MappedListCursor`, `ListOps.binarySearch`, `MappedCollectionView`, `FilteredSpliteratorView`, `NestedAdder` and `NestedBuilder`. In 0.1.7 and earlier, `notNull(a, b, c)` gave the position of the first `null` among its arguments, from 0, and with one argument no message.

**Fix:**
1. Pass a value for the argument the message names. If your own code called the removed `notNull(Object...)`, call `notNull(arg, "name")` once for each argument instead ([Upgrading](../upgrading.md#preconditions-names-the-argument)).

**See also:** [Preconditions](../concepts/preconditions.md)

---

### IllegalArgumentException: element out of range

**Message**

```text
element out of range: 30
```

`addAll` says `c contains an element out of range: 99`, and a series' view says `key out of range`.

**Cause:** an element or key was added through a range view (a sorted list's `subList`, `headList` or `tailList`, or a series' `subMap`, `headMap` or `tailMap`) that lies outside the view's range, or set through a sorted list's view (from 0.1.7). `list.headList(30).add(30)` is refused because `headList(30)` holds the elements below 30. Nothing was added or replaced.

**Fix:**
1. Add the element to the list or series itself, or to a view whose range holds it.

**See also:** [Sorted lists](../concepts/sorted-lists.md), [Series](../concepts/series.md)

---

### IllegalArgumentException: from is greater than to

**Message**

```text
fromKey > toKey
```

A sorted list says `from is greater than to`, and its descending list `from is after to in this list's order`.

**Cause:** a range view's lower bound comes after its upper bound, in the order of the list or series. On a descending view the order is reversed: on `[10, 20, 30, 40, 50]`, `descendingList().subList(40, true, 20, false)` is `[40, 30]`, and `descendingList().subList(20, true, 40, false)` is refused.

**Fix:**
1. Swap the bounds, or check which order the list or series you call it on is in.
2. On a list of `Integer`s, `subList(40, 20)` is the index form, `subList(int, int)`, which throws `IndexOutOfBoundsException` instead: Java chooses it for `int` arguments. Use the four-argument form, `subList(from, true, to, false)`, for a range of values ([Troubleshooting](../troubleshooting.md#sublist-on-a-list-of-integers-takes-indexes)).

**See also:** [Sorted lists](../concepts/sorted-lists.md)

---

### IllegalArgumentException: key is outside the range

**Message**

```text
key: 10 is outside the range 0 to 9
```

**Cause:** a `ConcurrentIntObjectArrayMap` holds only the keys from its `minKey` to its `maxKey`, fixed when it is made, and a method that would store a key outside them refuses it, before calling any function. Reading such a key (`get`, `containsKey`, `remove`) is not an error: it answers as for an absent key.

**Fix:**
1. Make the map with a range that holds every key you store, or check the key before you store it.

**See also:** [Maps keyed by `int`](../concepts/int-object-maps.md)

---

### IllegalArgumentException: does not satisfy the filter

**Message**

```text
element -1 does not satisfy the filter
```

**Cause:** an element was added or set through a filtered view (`Views.filteredList`, `filteredSet`, `filteredCollection` and the others) that its filter refuses. A view would hide such an element at once, so it refuses it. `addAll` refuses the whole call, adding nothing, if any element fails. A filtered map (`Views.filteredMap`, `keyFilteredMap`, `valueFilteredMap`, `filteredSequencedMap`) refuses a `put`, `putFirst` or `putLast`, or an entry's `setValue`, the same way: `key skip does not satisfy the key filter`, `value -1 does not satisfy the value filter`.

**Fix:**
1. Add the element, or put the mapping, in the underlying collection or map, if you mean to store it hidden, or only add what the filter accepts.

**See also:** [Views](../concepts/views.md)

---

### IllegalArgumentException from a constructor

**Message**

```text
minKey: 5 is greater than maxKey: 1
```

Others: `segmentLength: 0 must be positive` and `length: -1 cannot be negative` (`SegmentedArray`).

**Cause:** a constructor was given a size or range that cannot be made. The message names the argument and its value.

**Fix:**
1. Pass the argument the message names in the range it gives.

**See also:** [API reference](api.md)

---

### IllegalArgumentException from Preconditions

**Message**

```text
initialCapacity must be 0 or more: -1
```

The others, one for each check:

| Check | Message |
|---|---|
| `notNegative(int, String)`, `notNegative(double, String)` | `initialCapacity must be 0 or more: -1`, `price must be 0 or more: NaN` |
| `isValid(double, String)` | `rate must be finite: NaN` |
| `notEmpty(Collection, String)` | `dates must not be empty` |
| `nonEmptyDateRange(LocalDate, String, LocalDate, String)` | `end (2026-01-01) must be after start (2026-01-02)` |
| `lessThan`, `greaterThan`, `lessThanOrEqual`, `greaterThanOrEqual` `(double, String, double, String)` | `low (2.0) must be less than high (1.0)` |
| The same four, `(double, String, double)` | `weight must be greater than 0.0: -1.0` |

And in 0.1.7 and earlier, from the forms that did not name the argument, removed in 1.0.0:

| Check | Message |
|---|---|
| `notNegative(int)` | `value: -1 cannot be negative` |
| `notNegative(double)` | `value: -1.5 cannot be negative.` |
| `isValid(double...)` | `Invalid parameter value: NaN` |
| `notEmpty(Collection)` | `Collection cannot be empty` |
| `nonEmptyDateRange(LocalDate, LocalDate)` | `[2026-01-02,2026-01-01] is not a valid date range` |
| `lessThan`, `greaterThan`, `lessThanOrEqual`, `greaterThanOrEqual` `(double, double)` | `the first argument [2.0] is not less than the second argument [1.0]` |

**Cause:** a check made with `Preconditions` failed: the message names the argument and gives the value refused. From 1.0.0, `new SortedArrayList<>(-1)` gives `initialCapacity must be 0 or more: -1`.

**Fix:**
1. Pass a value for the argument the message names that meets the check. With 0.1.7 or earlier, whose messages do not name it, the stack trace's second line is the method whose argument failed the check.

**See also:** [Preconditions](../concepts/preconditions.md)

---

### IndexOutOfBoundsException

**Message**

```text
index: 5, size: 2
```

Others: `toIndex: 5, size: 2` and `fromIndex: 2 > toIndex: 1` from a series' `subSeries`, `index: 5, length: 5` from `SegmentedArray`, `start: -1, end: 3, length: 5` from `ArrayOps.fill`, and the JDK's `Range [1, 9) out of bounds for length 5` from a sorted list's `subList(int, int)`.

**Cause:** an index, or a range of indexes, lies outside the list, series or array. Indexes run from 0 to `size() - 1`; a range's end may be `size()`.

**Fix:**
1. Check the index against `size()` first, or use a method that answers for an absent position, such as a series' `floorIndex`, which gives `-1` when there is no such point.
2. On a series shared between threads, read by position from a `snapshot()`: another thread may change the size between two calls.

**See also:** [Series](../concepts/series.md), [Concurrent series](../concepts/concurrent-series.md)

---

### ConcurrentModificationException

**Message:** none.

**Cause:** a `SortedArrayList` changed while something made from it was in use: an iterator of the list or of one of its views, or a view by index, `subList(int, int)`, used after an element was added to or removed from the list other than through it. A view by value (`subList(from, to)`, `headList`, `tailList`) does not throw for a change, but its iterators do. A series' iterators throw it in the same way; a `ConcurrentSeries`'s, which are weakly consistent, never do.

**Fix:**
1. To remove elements while iterating, use the iterator's `remove`, or `removeIf`, not the list's `remove`.
2. Make a view by index again after changing the list, or use a view by value, which follows the list.

**See also:** [Sorted lists](../concepts/sorted-lists.md), [Troubleshooting](../troubleshooting.md#a-sub-list-throws-concurrentmodificationexception-after-the-list-changed)

---

### IllegalStateException: write from inside an operation of this series

**Message**

```text
write from inside an operation of this series
```

**Cause:** a function given to `compute`, `computeIfAbsent`, `computeIfPresent`, `merge` or `replaceAll` of a `CopyOnWriteSeries` or `ReadWriteLockedSeries` wrote to the same series. The function runs under the series' write lock, and the series refuses the write rather than corrupt itself or deadlock. Nothing changed.

**Fix:**
1. Return the new value from the function, and make any other write after the call.

**See also:** [Concurrent series](../concepts/concurrent-series.md)

---

### IllegalStateException: the supplier called get() on its own initializer

**Message**

```text
the supplier called get() on its own initializer
```

**Cause:** the supplier of an `Initializer` called `get()` on the same initializer, which would wait for itself for ever.

**Fix:**
1. Break the cycle: the value cannot depend on itself.

**See also:** [Lazy initialisation](../concepts/lazy-initialisation.md)

---

### UnsupportedOperationException

**Message**

```text
a snapshot of a concurrent series is immutable
```

Most others have no message (`null`).

**Cause:** a change was made to something that does not support it:
- a `snapshot()` of a concurrent series, which is immutable;
- an entry of a concurrent series, or of a map keyed by `int`: each is an immutable snapshot, so `setValue` throws (as in `ConcurrentSkipListMap`); use `put` or `replace` on the map;
- a read-only view (`Views.unmodifiableSortedList`, `unmodifiableIterable`), or a view that cannot change what it views: a mapped view made without an inverse function refuses `add`, and a map's `keySet()`, `values()` and `entrySet()` refuse `add`, as `java.util`'s do;
- `set` or `add` through a sorted list's list iterator (`listIterator()` or `listIterator(int)`, on the list, a view or `descendingList()`), which would have to move the element (from 0.1.7 for `listIterator(int)` and `descendingList()`). This includes the JDK algorithms that set through a list iterator, such as `Collections.reverse` or `shuffle` on a large `descendingList()`. Use the list's `set(int, E)` or `add(E)` instead.

**Fix:**
1. Make the change on the collection itself, not on the view, snapshot, entry or iterator.

**See also:** [Views](../concepts/views.md), [Concurrent series](../concepts/concurrent-series.md), [Sorted lists](../concepts/sorted-lists.md)

---

### ClassCastException from a typed map

**Message**

```text
Cannot cast java.lang.String to java.lang.Integer
```

**Cause:** a typed map's type safety is the compiler's: `put(TypedKey<K, V>, V)` takes only a `V`, and the map does not check the value's class when it stores it. Code that goes round the compiler, with a raw `TypedKey` or an unchecked cast, can store a value of another class under a key. Then `get` returns `null` for that key, as if it were absent, though `containsKey` says it is there, and the next `put` or `remove` of the key throws this exception when it returns the old value, cast to the key's class.

**Fix:**
1. Don't use raw `TypedKey`s: let each key's type say its value class, as `TypedKey.of("name", String.class)` does.

**See also:** [Typed maps](../concepts/typed-maps.md)

---

## See also

- [Troubleshooting and FAQ](../troubleshooting.md)
- [API reference](api.md)
