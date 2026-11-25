# Troubleshooting and FAQ

## Before you start

1. Check which version you use: the `<version>` of `com.soliscode:common-collection` (or `common-core`) in your POM, or `mvn -B dependency:tree -Dincludes=com.soliscode`.
2. Check that the version is installed: `ls ~/.m2/repository/com/soliscode/common-collection/`.
3. Search the [existing issues](https://gitlab.com/soliscode/soliscode-common/-/issues?state=all).

## Installation

### Maven cannot find `com.soliscode:common-collection:0.1.5`

**Cause:** before 1.0.0, no SolisCode release is in a remote repository, so Maven finds it only in your local repository, where you install it yourself.
**Fix:** install it as [Installation](getting-started/installation.md) says, and use the version you installed.

### Maven cannot find `com.soliscode:soliscode-parent` or `com.soliscode:soliscode-common`

**Cause:** the build of SolisCode Common needs the SolisCode parent it names, installed first. Your own build needs the root POM, `com.soliscode:soliscode-common`, which the modules inherit from: the install of SolisCode Common puts it there with the modules.
**Fix:** install the parent at 0.1.9 as step 1 of [Installation](getting-started/installation.md#1-the-soliscode-parent) says, then build SolisCode Common again, from its root.

### The build fails while you install it

**Cause:** the install runs every test and gate. On a JDK older than 25, or Maven older than 3.9, the build stops at once.
**Fix:** check `java -version` and `mvn -version`. For any other failure, the [parent's troubleshooting page](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.17/docs/guide/06-troubleshooting.md) explains each gate's message.

## Runtime

### `subList` on a list of `Integer`s takes indexes

**Cause:** a `SortedList` has `subList(int, int)`, by index, as every `List` does, and `subList(E, E)`, by value. On a `SortedList<Integer>`, a call with `int` arguments, such as `subList(10, 30)`, is the index form: Java chooses a method that needs no boxing first. So it returns the elements at indexes 10 to 29, or throws `IndexOutOfBoundsException`. With two `Integer` variables, the value form is chosen.
**Fix:** for a range of values, use the four-argument form, `subList(10, true, 30, false)`, `headList` and `tailList`, or pass `Integer` variables. A series of `Integer` keys has the same trap: `subSeries(int, int)` is by index, `subMap(from, to)` by key.

### A sub-list throws `ConcurrentModificationException` after the list changed

**Cause:** a view of a `SortedArrayList` by index, `subList(int, int)`, is fail-fast, as `ArrayList`'s is: once the list changes other than through the view (an element added or removed), the view throws `ConcurrentModificationException`. So does an iterator, of the list or of any view, used after such a change. Up to 0.1.6 a view by index went on silently, showing the elements now at its old indexes, and the views by value did the same (#53).
**Fix:** make a new view after changing the list, or use a view by value, `subList(from, to)`, `headList` or `tailList`, which follows every change, as `TreeSet.subSet` does. To remove elements while iterating, use the iterator's `remove` or `removeIf`.

### `get` returns `null` on a series where a value was set earlier

**Cause:** a series is a `NavigableMap`, and `get` is an exact match on the key. A key between two points has no value of its own.
**Fix:** use `valueAsOf(key)`, the value of the latest point at or before the key. See [How to look up a value as of a key](how-to/look-up-a-value-as-of-a-key.md).

### `Predicates.even()` and `odd()` give the wrong answers, in 0.1.6 and earlier

**Cause:** a fault, #52, fixed in 0.1.7: up to 0.1.6 they test `i / 2`, not the remainder, so `even()` is `true` only for -1, 0 and 1, and `odd()` for every other value. `even().test(4)` is `false`.
**Fix:** move to 0.1.7 or later. On 0.1.6 or earlier, write the predicate yourself: `i -> i % 2 == 0`.

### A call on an `IntObjectMap<Integer>` does not compile: "reference to put is ambiguous"

**Cause:** an `IntObjectMap` has `put(int, V)` and `Map`'s `put(Integer, V)`. When `V` is `Integer` too, `put(1, 2)` needs boxing either way, and Java cannot choose. The same holds for `putIfAbsent`, `remove(key, value)`, both `replace`s and `getOrDefault`.
**Fix:** pass the value as an `Integer` variable: `Integer two = 2; map.put(1, two);`.

### A concurrent series' entry throws `UnsupportedOperationException` from `setValue`

**Cause:** every entry a `ConcurrentSeries` returns is an immutable snapshot, as in `ConcurrentSkipListMap`: changing it in place could not be atomic.
**Fix:** write through the series: `series.put(entry.getKey(), newValue)`, or `replace(key, oldValue, newValue)` to change it only if no other thread did first.

### A filtered view refuses `add` with `IllegalArgumentException`

**Cause:** the element fails the view's filter, and the view would hide it. See the [error reference](reference/errors.md#illegalargumentexception-does-not-satisfy-the-filter).
**Fix:** add only what the filter accepts, or add to the underlying collection.

## Performance

### A `CopyOnWriteSeries` makes a lot of garbage

**Cause:** every change but an append after the last key copies its arrays, so a series updated in its middle, or whose last value is replaced again and again, copies itself on each write.
**Fix:** use a `ReadWriteLockedSeries` for a series written often anywhere but its end. See [Concurrent series](concepts/concurrent-series.md).

### `size()` or `get(int)` of a null-preventing list is slow

**Cause:** `Views.preventNullsList` hides the nulls of the list it views, so it counts them on every read: `size`, `get` and the indexed writes take linear time.
**Fix:** if the list you view holds no nulls, refuse them where they are added instead, and drop the view.

## Frequently asked questions

### Is a `SortedArrayList` safe to share between threads?

No. Like `ArrayList`, it is mutable and not thread-safe. Wrap it with `Views.synchronizedSortedList`, and hold the view's lock while you iterate it, as `Collections.synchronizedList` asks. Unlike `ArrayList`'s, its views need an exclusive lock even when threads only read them: reading a view after the list changed brings the view up to date, which is a write. For a sorted map read by many threads, a `CopyOnWriteSeries` or a `ReadWriteLockedSeries` takes no lock to read, or a shared lock.

### Which series should I use?

A `ParallelArraySeries` for one built in key order and read many times; a `SegmentedArraySeries` for one also inserted into in the middle; a `CopyOnWriteSeries` to share one read far more often than it is changed; a `ReadWriteLockedSeries` to share one changed often. [Series](concepts/series.md) and [Concurrent series](concepts/concurrent-series.md) explain why.

### Why does a typed map's `get` need no cast?

The key carries the value's class: `TypedKey<String, Integer>` finds an `Integer`, so `get` returns one. See [Typed maps](concepts/typed-maps.md).

### Is there an implementation of `MultiMap` or `BidirectionalMap`?

Not in these libraries: they are interfaces, for you to implement or for other SolisCode libraries. See [Multimaps](concepts/multimaps.md) and [Bidirectional maps](concepts/bidirectional-maps.md).

## Still stuck?

[Open an issue](https://gitlab.com/soliscode/soliscode-common/-/issues/new). Include the version you use, your Java version and operating system, the code that fails, and the whole error output. For a security problem, make the issue confidential ([Security response](../developer-guide/maintainers/security.md)).

## See also

- [Error reference](reference/errors.md)
- [Installation](getting-started/installation.md)
