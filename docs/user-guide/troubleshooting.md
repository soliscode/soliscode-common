# Troubleshooting and FAQ

## Before you start

1. Check which version you use: the `<version>` of `com.soliscode:common-collection` (or `common-core`) in your POM, or `mvn -B dependency:tree -Dincludes=com.soliscode`.
2. Check that Maven resolves it: the same `dependency:tree` lists `common-collection` and `common-core`.
3. Search the [existing issues](https://github.com/soliscode/soliscode-common/issues?q=is%3Aissue).

## Installation

### Maven cannot find `com.soliscode:common-collection:1.0.0`

**Cause:** Maven downloads SolisCode Common from Maven Central, and could not: the build ran offline (`-o`), your Maven settings send every download to a mirror that does not have Central's artifacts, or the version is before 1.0.0. Releases 0.1.1 to 0.1.7 were never deployed.
**Fix:** build once with the network, through a mirror that has Central, and use 1.0.0 or later, as [Installation](getting-started/installation.md) says.

### Maven cannot find `com.soliscode:soliscode-parent` or `com.soliscode:soliscode-common`

**Cause:** each module's POM names the root POM, `com.soliscode:soliscode-common`, which names the SolisCode parent, `com.soliscode:soliscode-parent` 1.1.0. Maven downloads both from Maven Central with the modules, and cannot when the build runs offline (`-o`), or when your Maven settings send every download to a mirror that does not have Central's artifacts.
**Fix:** build once with the network, through a mirror that has Central.

### Your build on the SolisCode parent fails the enforcer's upper-bound rule on `org.jspecify:jspecify`

**Cause:** your project manages JSpecify at a version older than 1.0.1, the one SolisCode Common asks for. The parent's enforcer (Rule 5) refuses a dependency managed below what another one asks for.
**Fix:** remove your own `<dependencyManagement>` entry for JSpecify, or raise it to 1.0.1 or later. The [parent's enforcer page](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/enforcer.md#a-dependency-older-than-another-one-needs) explains its message.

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

[Open an issue](https://github.com/soliscode/soliscode-common/issues/new). Include the version you use, your Java version and operating system, the code that fails, and the whole error output. For a security problem, don't open an issue: report it privately ([Security response](../developer-guide/maintainers/security.md)).

## See also

- [Error reference](reference/errors.md)
- [Installation](getting-started/installation.md)
