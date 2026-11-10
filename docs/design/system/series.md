# Series

The design of `com.soliscode.common.collection.series`: a sorted map of points, by key, that can also be read by position, kept in compact storage that the implementation chooses. Built (#19); section 13 says what is built.

[architecture.md](architecture.md) section 4 places the package among the collections. The user's decisions of 2026-11-09, recorded on #19: `Series` extends `NavigableMap`; the as-of lookup is `valueAsOf`; the current classes are removed and replaced, a break of the released API (0.1.1 and 0.1.2 are released, and soliscode-quant uses 0.1.2); the new implementations take new names, so that every use of a removed class fails to compile.

## 1. What a series is for

A series holds points (a key and a value) in key order, with one point per key, and is built mostly by appending in key order. It is read in three ways: by key (exact, or "as of" a key: the point at the greatest key at or before it), by position (the 20 points before a date, the neighbours either side of a key, iterating on from where a key search landed), and at the ends (the first and last points, in constant time).

The JDK covers each of these separately. `TreeMap` has key navigation and range views but no positions, and costs about 40 bytes and one node per point. An `ArrayList` searched with `Collections.binarySearch` has positions, but the caller keeps keys and values in step. A series gives all three ways on one object, with the JDK's names where the JDK has the operation.

## 2. The interface: `Series<K, V> extends NavigableMap<K, V>`

`Series<K, V>` extends `NavigableMap<K, V>`, and so `SortedMap<K, V>` and `SequencedMap<K, V>`. A point is a `Map.Entry<K, V>`. **A method with a JDK method's name behaves as the JDK documents that method**, including its exceptions. Where the JDK leaves a choice to the implementation, the implementations here choose what `TreeMap` does, so that a caller can swap one for the other:

| JDK method | What a series does |
|------------|--------------------|
| `get(Object)`, `containsKey`, `remove(Object)` | Exact match on the key, as `Map` documents. The as-of lookup is `valueAsOf` (section 3) |
| `put(K, V)` | Adds the point, or replaces the value of the point with that key and returns the old value (section 6) |
| `comparator()` | The comparator given at construction, or `null` for natural ordering, as `SortedMap` documents |
| `firstEntry`, `lastEntry`, `lowerEntry`, `floorEntry`, `ceilingEntry`, `higherEntry`, `pollFirstEntry`, `pollLastEntry` | An immutable snapshot (`AbstractMap.SimpleImmutableEntry`): `setValue` throws `UnsupportedOperationException`, as on `TreeMap` |
| `entrySet()`, `keySet()`, `navigableKeySet()`, `descendingKeySet()`, `values()` | Views backed by the series, in key order (descending for the descending ones). Their iterators support `remove`, and are fail-fast: they throw `ConcurrentModificationException` after a structural change not made through them, as `TreeMap`'s do. The key sets are `NavigableSet`s whose sub-sets are the key sets of the series' views |
| Entries from `entrySet()`'s iterator | Write through: `setValue` replaces the value in the series. Each entry records the series' modification count when the iterator returns it, and after any structural change since, the iterator's own `remove` included, `setValue` throws `ConcurrentModificationException` (the JDK leaves this undefined; `TreeMap` writes to a detached node). `equals` and `hashCode` are `Map.Entry`'s |
| `headMap`, `tailMap`, `subMap`, `descendingMap`, `reversed()` | Views (section 7), declared to return `Series<K, V>` (covariant returns of the `NavigableMap` and `SortedMap` methods) |
| `putFirst`, `putLast` | Throw `UnsupportedOperationException`, as `SortedMap` documents and `TreeMap` does. Appending in key order is `put`, which is constant time at the end (section 5) |
| `equals`, `hashCode`, `toString` | As `AbstractMap` defines them, so that a series equals any `Map` with the same entries |

The interface declares no storage: `Series` is implemented by `AbstractSeries` (section 4) on a `SeriesStorage`.

What soliscode-test checks: `NavigableMapContract`, which extends `SortedMapContract`, `SequencedMapContract` and `MapContract`, runs on each series class and on views (section 11), with `PUT_FIRST` and `PUT_LAST` marked unsupported, as soliscode-test's own `TreeMapTest` marks them.

## 3. The as-of lookup: `valueAsOf`

```java
@Nullable V valueAsOf(K key)
```

Returns the value of the point at the greatest key less than or equal to `key`, or `null` if there is none: the series is empty, or `key` is before the first key. It is `floorEntry(key).getValue()` without the entry. Values are never null (section 8), so `null` means "no point at or before the key", unambiguously. A null `key` throws `NullPointerException` naming `key`.

Before the first key, `valueAsOf` returns `null` rather than throwing. `floorEntry` and `floorKey` do the same, and a caller that wants an exception can write `Objects.requireNonNull(s.valueAsOf(d), ...)`. The old `ArraySeries.get(Object)` threw `IllegalArgumentException` there (#11), so this is a change for callers that relied on the exception (section 10).

`floorEntry(key)` and `floorKey(key)` give the point and the key. No `entryAsOf` is added: `floorEntry` is the JDK's name for it.

## 4. The skeleton: `AbstractSeries` on a `SeriesStorage`

`AbstractSeries<K, V>` (public, abstract) implements all of `Series` against a `SeriesStorage<K, V>` (section 5) and a comparator. A series class is a subclass that gives it a storage and has its own constructors; it overrides nothing else, unless a storage allows a faster path. Its constructor is `protected AbstractSeries(SeriesStorage<K, V> storageArg, @Nullable Comparator<? super K> comparatorArg)`. The storage must be empty: a non-empty one is refused with `IllegalArgumentException` naming `storageArg`, since the skeleton cannot trust its order, and a null one with `NullPointerException` naming `storageArg`. A subclass's constructors fill it through the skeleton (`put`, or the bulk path below).

What the skeleton builds from the storage:
- **Search.** `indexOfKey` calls the storage's `search`, which returns `Collections.binarySearch`'s convention. Every key lookup (`get`, `containsKey`, `put`, `remove`, the navigation methods, `valueAsOf`, the index searches) is built on it. With `r` the result and `p = -r - 1` the insertion point when `r < 0`: `floorIndex(k)` is `r`, or `p - 1`; `lowerIndex(k)` is `r - 1`, or `p - 1`; `ceilingIndex(k)` is `r`, or `p`; `higherIndex(k)` is `r + 1`, or `p`. So `lowerIndex` and `floorIndex` are `-1` when there is no such point, and `ceilingIndex` and `higherIndex` are `size()`: the convention of `SortedList`'s methods of the same names, so that `i` is always a valid end of `subSeries(…, i)` and `subSeries(i, …)`.
- **Insertion.** `put` checks the series' last key first (the storage's, compared in the series' order, whether `put` is called on the series or on a view): a key greater than it is appended (`storage.append`), without a search. Otherwise it searches, and replaces the value (`storage.setValue`) of a key present, or inserts (`storage.insert`) at the insertion point. A `put` into an empty series calls `compare(key, key)` first, as `TreeMap` does, so that a key that cannot be compared is refused (`ClassCastException`) on the first `put` and not on the second.
- **Removal.** `remove(key)`, `removeAt`, `pollFirstEntry`, `pollLastEntry` and the iterators' `remove` call `storage.remove(index)`; `clear` of the series calls `storage.clear()`, and of a view `storage.removeRange`.
- **Reading by position.** `entryAt`, `keyAt` and `valueAt` call `storage.key` and `storage.value`. `firstEntry` and `lastEntry` read the first and last index of the series or view. The iterators, of the series and of its views, in either direction, read through a `SeriesStorage.Cursor` (section 5) that each iterator owns, so that reading never changes the storage.
- **Bulk building.** `putAll(Map)` into an empty series, or an ascending view of one without bounds (whose order is the storage's), adds the points in one pass: from a `SortedMap` whose comparator equals the series' it appends each entry, without searching; from any other map it copies the entries, sorts them by key once with a stable sort, and appends them. Any other `putAll`, a bounded or descending view's included, calls `put` per entry. The constructors from a `Map` (section 4.3) are built on it, so that a caller building out of order pays one sort, not one insertion each.
- **Modification count.** A structural change (a point added or removed) increments a count kept on the series, which its views and iterators share, so that iterators fail fast. A value replaced is not structural, as in `TreeMap`.

### 4.1 The positional operations

The operations beyond `NavigableMap`'s. Where `List` has the operation, the name is `List`'s with `At` added to keep it apart from `Map`'s (`get(int)` would clash with `get(Object)`: on a `Series<Integer, String>`, `get(150)` would be read as an index, the fault the old design had).

| Method | Returns | Unusual cases |
|--------|---------|---------------|
| `Map.Entry<K, V> entryAt(int index)` | An immutable snapshot of the point at `index` | `IndexOutOfBoundsException` outside `[0, size())`, as `List.get` |
| `K keyAt(int index)`, `V valueAt(int index)` | The key, the value at `index` | The same |
| `V setValueAt(int index, V value)` | Replaces the value at `index`, returns the old one (`List.set`) | The same; a null `value` throws `NullPointerException` naming `value` |
| `Map.Entry<K, V> removeAt(int index)` | Removes the point at `index`, returns it (`List.remove(int)`) | The same |
| `int indexOfKey(K key)` | The index of `key`, or `-(insertion point) - 1`: `Collections.binarySearch`'s convention, so that the insertion point is never lost | A null `key` throws `NullPointerException` naming `key` |
| `int lowerIndex(K key)`, `floorIndex` | The index of the point `lowerKey`, `floorKey` would return, or `-1` | The same |
| `int ceilingIndex(K key)`, `higherIndex` | The index of the point `ceilingKey`, `higherKey` would return, or `size()` | The same |
| `int offsetIndex(K key, int offset)` | The index `offset` points on from `key`'s position, or `-1` if that is outside `[0, size())`. If `key` is present, its index plus `offset`. If not, a positive `offset` counts from the ceiling (`offset` 1 is the ceiling), a negative one from the floor (`offset` -1 is the floor), and `offset` 0 gives `-1` | The same |
| `Map.@Nullable Entry<K, V> offsetEntry(K key, int offset)` | `entryAt(offsetIndex(key, offset))`, or `null` where that is `-1` | The same |
| `Series<K, V> subSeries(int fromIndex, int toIndex)` | A view of the points from `fromIndex`, inclusive, to `toIndex`, exclusive (`List.subList`), see section 7 | `IndexOutOfBoundsException` if `fromIndex < 0`, `toIndex > size()` or `fromIndex > toIndex`, as `List.subList` |

The examples of section 1: the 20 points before a date `d` are `s.subSeries(Math.max(0, i - 20), i)` with `i = s.ceilingIndex(d)`; the neighbours either side of `d`, for interpolation, are `s.floorEntry(d)` and `s.higherEntry(d)`, or by position `floorIndex(d)` and `higherIndex(d)`; iterating on from a key search is `s.subSeries(i, s.size()).entrySet()` or `s.tailMap(d, true)`.

### 4.2 Complexity

`n` is the number of points; `S` the segment length of the segmented storage, and `m` its number of segments, at most `4n/S + 1` (section 5.2). Each method's Javadoc states its complexity with `@complexity`; constructors cannot carry the tag (the parent declares it for methods only), so a constructor states its cost in its description.

| Operation | `ParallelArraySeries` | `SegmentedArraySeries` | `TreeMap`, for comparison |
|-----------|------------------------------|-------------------------------------|---------------------------|
| `get`, `containsKey`, `valueAsOf`, navigation, `indexOfKey` and the index searches | `O(log n)` | `O(log n)` | `O(log n)` |
| `put` of a key after the last (appending) | `O(1)` amortised | `O(1)` amortised | `O(log n)` |
| `put` of a key present (replacing) | `O(log n)` | `O(log n)` | `O(log n)` |
| `put` of a new key before the last (inserting), `remove` | `O(n)` (arrays shifted) | `O(S + m)` | `O(log n)` |
| `firstEntry`, `lastEntry` | `O(1)` | `O(1)` | `O(log n)` |
| `entryAt`, `keyAt`, `valueAt`, `setValueAt` | `O(1)` | `O(log m)`; `O(1)` for the first and last points | none |
| Constructor from a `Map` | `O(n log n)`; `O(n)` from a `SortedMap` with the same comparator | the same | the same |
| A step of an iterator, either direction | `O(1)` | `O(1)` amortised (its cursor stays in a segment until it leaves it) | `O(1)` amortised |
| A view: creating it | `O(1)` for a key-range view, `O(1)` for an index-range view (two `keyAt`) | `O(1)`, `O(log m)` | `O(1)` |
| A view: `size()` and finding its bounds before a positional read | `O(log n)` (two searches) | `O(log n)` | `size()` `O(k)` |

A view's operations cost what the series' do, plus `O(log n)` to find its bounds when it has key bounds.

### 4.3 Constructors

Each series class (`ParallelArraySeries<K, V>` and `SegmentedArraySeries<K, V>`, public, not `final`: a subclass may add constructors) has these. `SegmentedArraySeries` also has each with a leading `int segmentLength`, refused with `IllegalArgumentException` naming `segmentLength` below 4; without it the length is 512.

| Constructor | Comparator | Cost |
|-------------|------------|------|
| `()` | natural ordering | `O(1)` |
| `(Comparator<? super K> comparator)` | `comparator`; a null one is refused (`NullPointerException` naming `comparator`), since `()` is natural ordering | `O(1)` |
| `(Map<? extends K, ? extends V> map)` | natural ordering, whatever `map` is, as `TreeMap(Map)` | `O(n log n)` |
| `(SortedMap<K, ? extends V> map)` | `map.comparator()`, as `TreeMap(SortedMap)`; this also takes another series | `O(n)`: the map is already in that order |
| `(Comparator<? super K> comparator, Map<? extends K, ? extends V> map)` | `comparator` | `O(n log n)` |

There is no constructor taking the class itself, so that `ParallelArraySeries::new` resolves to one constructor for each of `MapProviders.from`'s `Function<M, M>` and `Function<Map<K, V>, M>` (the `SortedMap` one for a series, the `Map` one otherwise; the contract test passes lambdas if the compiler finds them ambiguous). A map with a null key or value is refused (`NullPointerException` naming `map`) before anything is added. Two keys of `map` that the series' comparator finds equal keep the first key and the last value, as `TreeMap(Map)` does through `put`.

`ensureCapacity(int)` and `trimToSize()` are public on `ParallelArraySeries`, as on `ArrayList`; `SegmentedArraySeries` grows by segments and has neither.

## 5. The storage strategy: `SeriesStorage<K, V>`

`SeriesStorage<K, V>` (public interface) is the points in key order, by position. It knows nothing of comparators beyond the one `search` is given, of views or of modification counts: the skeleton holds those. It is mutable and not thread-safe, and checks nothing the skeleton has checked (indexes, nulls, order): the skeleton calls it only with valid arguments, keys in order, and no nulls. Its Javadoc says so, and that a storage is not for direct use by callers.

```java
public interface SeriesStorage<K, V> {
    int size();
    K key(int index);
    V value(int index);
    V setValue(int index, V value);                       // returns the old value
    int search(int fromIndex, int toIndex, K key, Comparator<? super K> comparator);  // binarySearch's convention
    void insert(int index, K key, V value);
    void append(K key, V value);                          // insert(size(), key, value), at least as fast
    void remove(int index);
    void removeRange(int fromIndex, int toIndex);
    void clear();
    Cursor<K, V> cursor(int index);                       // a cursor at index, in [0, size()]

    interface Cursor<K, V> {                              // one reader's position; changes nothing but itself
        int index();
        void moveTo(int index);                           // index in [0, size()]; O(1) to an adjacent index
        K key();                                          // the key and value at index(), in [0, size())
        V value();
    }
}
```

`search` is the storage's because a storage can search faster than `key(i)` would let the skeleton: the parallel arrays with `Arrays.binarySearch` on the key array, the segmented storage over the segments' first keys and then within one segment. Natural ordering is passed as `Comparator.naturalOrder()`. Growth is the storage's own business. `key(0)` and `key(size() - 1)` are `O(1)` in each storage, which `firstEntry`, `lastEntry` and `put`'s check of the last key rely on.

**Reads change nothing.** `size`, `key`, `value`, `search` and `cursor` write no field of the storage, so several threads may read a series that no thread is changing, as they may a `TreeMap` or an `ArrayList` (section 8). A position worth remembering between reads is a `Cursor`'s, owned by the one reader that made it: an iterator keeps one, and `moveTo` an index next to its own is `O(1)` (amortised, in the segmented storage), in either direction. The cursor's range: `cursor` and `moveTo` take an index in `[0, size()]`, and `key()` and `value()` are defined only while `index()` is in `[0, size())`; `cursor(0)` on an empty storage is valid but is not read. `moveTo` an index that is not adjacent is allowed and costs `O(log m)`. The iterators check `hasNext` before moving, in either direction, so that no cursor moves outside its range. **A cursor is invalid after any structural change to the storage**, and every method of an invalid cursor is undefined, `moveTo` included: the iterator that owns one discards it after its own `remove` and takes a new one, `storage.cursor(i)` (`O(log m)`), and fails fast after any other change. `ParallelArrayStorage`'s cursor is an index, and reads the storage's current arrays on each call, so that `trimToSize` or `ensureCapacity` during an iteration (which change no point) does not leave it reading old arrays.

Once a series has been safely published to the threads that read it (as a `TreeMap` must be), its own reads write nothing either: its views, key sets, value collections and entry sets hold only their bounds and direction, and cache nothing that changes; `AbstractMap`'s lazily made `keySet` and `values` may be written more than once under a race, each time with an equivalent view that holds no state, which does no harm.

Two strategies are built, each a public `final` class in the package.

### 5.1 `ParallelArrayStorage`: parallel arrays

Two `Object[]` arrays, of keys and values, and a size. `key(i)` and `value(i)` read the arrays; `append` writes at `size`, growing both arrays by half again when they are full (`ArrayList`'s policy); `insert` and `remove` shift both arrays' tails with `System.arraycopy`; `search` is `Arrays.binarySearch(keys, fromIndex, toIndex, key, comparator)`. It also has `ensureCapacity` and `trimToSize`. The cost per point is two references, 8 bytes with compressed references, against about 40 for a `TreeMap` entry and 28 for the old `ArraySeries`' `Point` plus its list slot, before the key and value objects themselves.

It suits a series built in key order and read many times, which is soliscode-quant's use: rate paths, notional paths and term structures.

### 5.2 `SegmentedArrayStorage`: segmented arrays

The points in segments of at most `S` points each (`S` is fixed at construction, 512 by default, and at least 4), each segment a pair of key and value arrays of length `S` and a count, and an `int[]` of each segment's starting position.
- **Reading.** `key(i)` finds the segment by a binary search of the starting positions, `O(log m)`; the first and last segments are read without a search, and so is segment `i / S` when it holds `i`, as it does in a series built by appending, whose segments are full. Its cursor holds a segment and an offset in it, and `moveTo` an index next to its own steps within the segment, or into the next or previous one, in `O(1)`. Nothing is cached in the storage.
- **Inserting.** `insert` shifts within one segment (`O(S)`); a full segment is split into two halves. The starting positions after it are then updated (`O(m)`).
- **Removing.** `remove` shifts within the segment and updates the positions after it. A segment left with fewer than `⌈S/4⌉` points is merged with a neighbour when the two fit in one segment; when they do not, it takes points from that neighbour until it holds `⌈S/4⌉`, as a B-tree node does (the neighbour then holds more than `S/2`). An empty segment is dropped. So every segment but the first and last holds at least `S/4` points, and `m` is at most `4n/S + 1`.
- **Appending.** `append` writes to the last segment, or starts a new one when it is full, so that appending leaves every segment but the last full.
- **Searching.** `search` searches the segments' first keys, then within one segment.

It suits a series that is also inserted into or removed from inside, not only at the end: inserting is `O(S + m)` instead of `O(n)`, so a series of a million points built in random order moves about `256 + 2,000` slots per insertion rather than `500,000`. Reading by index costs a search of the segment table that the parallel arrays do not.

**`SegmentedArray` and `SegmentedList`.** The segmented storage does not build on `collection.array.SegmentedArray`: that class is a fixed-length array cut into segments, with no insertion and with its own faults (#9), and the storage needs segments that fill unevenly. `SegmentedArray` is left as it is, for #9. `SegmentedList` was removed before the import (RELEASES.md); #3 decides whether to write one, and the segmented storage neither needs nor provides it.

**Primitive specialisations** (such as `long` epoch-day keys and `double` values) **are not part of this task.** A storage of `long[]` keys would be denser and would search without loading a key object at each probe, so it could make the as-of lookup faster as well as smaller. But `SeriesStorage` passes keys as `K` and compares them with a `Comparator<? super K>`, so such a storage needs a codec between `K` and `long` that this interface does not have, and a series of primitives needs its own interface (`double valueAsOf(long)` and the like) to avoid boxing on every call. Both are a design of their own. No task is filed for it; one is filed if the user asks.

## 6. One point per key

A series holds at most one point per key, by its comparator (keys `a` and `b` are the same key when `compare(a, b) == 0`, as in `TreeMap`). `put` of a key already present replaces that point's value, keeps the key object already stored, and returns the old value, as `Map.put` documents; it does not change the size. `putIfAbsent`, `merge`, `compute` and the rest are `Map`'s defaults, built on `get` and `put`.

## 7. Views

Every view is a `Series<K, V>`, backed by the series it came from: a change through the view shows in the series and the other way round, as for `TreeMap`'s views. Each is an `AbstractSeries` on the same storage, sharing the series' modification count, with bounds and a direction:
- **Key-range views** (`subMap`, `headMap`, `tailMap` in all their forms) are half-open by default, as the JDK's: `subMap(from, to)` is `[from, to)`, `headMap(to)` is the keys `< to`, `tailMap(from)` is the keys `>= from`; the forms with booleans say which ends are inclusive. `subMap` with `from` after `to` (in the series' or view's direction) throws `IllegalArgumentException`, as `SortedMap` documents. Their bounds are keys, not positions, so a point added to the series inside the bounds shows in the view, and the view's size and positions are recomputed (two searches) when it is read.
- **Index-range views** (`subSeries(fromIndex, toIndex)`) take their bounds from positions when they are made, and are then key-range views: the keys from `keyAt(fromIndex)`, inclusive, to `keyAt(toIndex)`, exclusive. An end at the end of the series is unbounded: `fromIndex == 0` has no lower bound and `toIndex == size()` no upper one, so that `subSeries(0, size())` is a view of the whole series, whatever is later added. These end rules come first, so for `fromIndex == toIndex`: `subSeries(0, 0)` is the keys before the first point (`< keyAt(0)`), `subSeries(size(), size())` the keys after the last (`> lastKey()`), `subSeries(i, i)` for `0 < i < size()` the empty range `[keyAt(i), keyAt(i))`, and on an empty series `subSeries(0, 0)` is unbounded. So the view is defined whatever is later added or removed, unlike `List.subList`, which is undefined after a change to the list not made through it.
- **Descending views** (`descendingMap`, `reversed()`) see the points in reverse: index 0 is the last point, `firstEntry` is the series' last, `floorEntry` is the series' `ceilingEntry`, and `comparator()` is the reverse of the series' (`Collections.reverseOrder(comparator)`, which for natural ordering is `Collections.reverseOrder()`). `descendingMap().descendingMap()` is a view in the original order, not the series itself, as for `TreeMap`.
- **Positional operations** on a view are relative to the view: `entryAt(0)` is the view's first point, `indexOfKey` is an index in the view, and `subSeries` of a view is a view of its positions.
- **A view of a view** is a view of the series whose bounds are the intersection, in the direction of the view it was made from. A bound outside the view's range throws `IllegalArgumentException` (`"fromKey out of range"`, `"toKey out of range"`), as `TreeMap`'s views do; so does `put` of a key outside the range. `get`, `containsKey` and `remove` of a key outside the range return `null` or `false`, as `TreeMap`'s views do.
- **Writes through a view**: `put` and `remove` within the range, `clear` (which removes the range from the storage), the iterators' `remove`. `pollFirstEntry` and `pollLastEntry` remove the view's first and last.

## 8. Nulls, mutability and thread safety

- **Nulls refused.** A null key or value is refused, with `NullPointerException` from `Objects.requireNonNull(arg, "<name>")`, naming the argument: `put(null, v)`, `put(k, null)`, `setValueAt(i, null)`, an entry's `setValue(null)`, and a key in any lookup (`get(null)`, `containsKey(null)`, `floorEntry(null)`, `valueAsOf(null)`, the index searches). `TreeMap` with natural ordering throws `NullPointerException` for a null key in the same places, so `Map`'s "optional" null restriction is chosen here as `TreeMap` chooses it. A `Map` passed to `putAll` or a constructor that holds a null key or value is refused before anything is added. `containsValue(null)` returns `false`, as a map without nulls may.
- **Mutable, not thread-safe.** `ParallelArraySeries` and `SegmentedArraySeries`, their views and their storages are mutable and do not synchronize: a series changed by one thread while another reads it must be guarded by the caller, as a `TreeMap` must. Several threads may read a series that no thread changes, without locking: reads write nothing (section 5), and each iterator's cursor is its own. Each class's Javadoc says so. A series safe to share between threads is `ConcurrentSeries`, designed in #20.
- **Not `Serializable`, not `Cloneable`.** The constructors from a `SortedMap` copy. `TreeMap` is both; a series is not, until a task needs it.

## 9. What happens to the current classes

The user's decisions (2026-11-09): removed and replaced, a break of the released API (0.1.1, 0.1.2), recorded under `## Unreleased` in `RELEASES.md` with what a caller changes; and the implementations take new names, so that a caller's use of a removed class fails to compile rather than changing meaning.

| Current | Becomes |
|---------|---------|
| `Series<K, V>` (a `SortedList<Series.Point<K, V>>`) | `Series<K, V>`, a `NavigableMap<K, V>` (section 2): same name, new interface. A caller of the old `Series.get(K)` as-of lookup through the interface still compiles and gets an exact match; soliscode-quant has no such call (section 10) |
| `Series.Point<K, V>` | Removed: a point is a `Map.Entry<K, V>` |
| `AbstractSeries<K, V>` (a `SortedList` of `Point`s) | `AbstractSeries<K, V>`, the skeleton on a storage (section 4): same name, new class. Nothing outside the package extends it |
| `AbstractListSeries<K, V>` | Removed |
| `ArraySeries<K, V>` (on a `SortedArrayList` of `Point`s) | Removed. `ParallelArraySeries<K, V>` replaces it |
| `DateSeries<T>` | Removed: a `ParallelArraySeries<LocalDate, T>`. Its one method, `subSeries(LocalDate, Period)`, was broken (#9); it is `subMap(from, from.plus(period))` |
| `proxy.SeriesProxy` | Removed: no main code used it, and a series is wrapped like any `NavigableMap` |
| — | New: `SeriesStorage`, `ParallelArrayStorage`, `SegmentedArrayStorage`, `ParallelArraySeries`, `SegmentedArraySeries` |

The bug tasks on the removed classes: #4 (`SeriesTest`'s unannotated methods) and #11 (`ArraySeries.get` throws) are closed by this task, as their classes and tests are gone; #17 (`add` keeps two points for one key) is closed by this task, as `put` replaces (section 6), shown by a test; #9 keeps its `SegmentedArray` and `ArrayOps.fill` parts and drops the `DateSeries` one; #16 keeps its `SortedArrayList.equals` part and drops `ArraySeries.equals`, which is now `AbstractMap`'s. Each gets a note saying so when this task merges.

`Views` and `collection.view` make no series view, and `SortedList` and `SortedArrayList` stay as they are: they are used outside series, and #14, #15 and #16 fixed or fix them.

## 10. What soliscode-quant changes

soliscode-quant (at `ef1b462`) uses common-collection 0.1.2, and so the old classes, until it moves to a release with this change. Its `quant-analytics` uses the series in nine main classes and two tests. With every removed type gone, each line below fails to compile until changed, except where marked, and so do the `import` lines of the removed types (`CashflowCalculations:5`, `CashflowPresentValueCalculations:10`, `CashflowOASCalculations:14`, `CurveBootstrapCalculations:13` for `Series.Point`, those of `DiscreteFactorPath`, `DiscreteRatePath` and the three term-structure classes, `DiscretePathTest:24`); the Javadoc `{@link DateSeries}` at `AbstractTermStructure:127` fails the Javadoc gate:

| Where | Today | After |
|-------|-------|-------|
| `TermStructure:40`, `AbstractTermStructure:21`, `:30`, `:52`, `:67`, `:129`, `YieldTermStructure:45` | `DateSeries<T>` | `ParallelArraySeries<LocalDate, T>`, or `Series<LocalDate, T>` where only the interface is needed |
| `AbstractTermStructure:74`, `:83` | `new DateSeries<>()`, `new DateSeries<>(other.terms)` | `new ParallelArraySeries<>()`, `new ParallelArraySeries<>(other.terms)` |
| `CashflowCalculations:118`, `:121`, `CashflowPresentValueCalculations:290`, `CashflowOASCalculations:137`, `:204`, `:382`, `:445`, `:461`, `:474`, `:531`, `:539`, `DiscreteFactorPath:18`, `:25`, `DiscreteRatePath:21`, `:33`, `:93`, `DiscretePathTest:38` | `ArraySeries<LocalDate, …>`, `new ArraySeries<>()` | `ParallelArraySeries<LocalDate, …>`, `new ParallelArraySeries<>()` |
| `CashflowCalculations:123`, `:127`, `DiscreteRatePath:110`, `AbstractTermStructure:120`, `DiscretePathTest:41` | `series.add(date, value)` | `series.put(date, value)`. A date added twice now replaces its value instead of keeping two points (#17) |
| `CashflowPresentValueCalculations:297`, `:336`, `:363`, `CashflowOASCalculations:587`, `:633`, `DiscreteRatePath:49`, `:68`, `DiscreteFactorPath:35` | `series.get(date)`, the as-of lookup | `series.valueAsOf(date)`. These compile only once the type above is changed, and then `get(date)` would compile as an exact match: each must become `valueAsOf`. Before the first date it returns `null` where `ArraySeries.get` threw `IllegalArgumentException`; the results are `Double`, so `double x = series.valueAsOf(d)` throws `NullPointerException` there |
| `CashflowPresentValueCalculations:314`, `:317`, `:338`, `:342` | `series.get(i).getKey()`, `series.get(i).getValue()` | `series.keyAt(i)`, `series.valueAt(i)` |
| `CashflowPresentValueCalculations:296`, `DiscreteRatePath:60`, `DiscreteFactorPath:45` | `series.size()` | Unchanged |
| `CurveBootstrapCalculations:149`, `CurveBootstrapCalcTest:153`, `:166` | `for (Series.Point<LocalDate, YieldTerm> p : terms)`, `p.getKey()`, `p.getValue()` | `for (Map.Entry<LocalDate, YieldTerm> p : terms.entrySet())`; `getKey()` and `getValue()` unchanged |

Making that change is a task of soliscode-quant, filed when the user asks.

## 11. Tests and measurements

**Contracts.** `SeriesContractTest`'s nested classes, one for each series class, implement soliscode-test's `NavigableMapContract<S, Integer, String>` (which extends `SortedMapContract`, `SequencedMapContract` and `MapContract`), with a provider from `MapProviders.from(new, copy, from-map, IntegerProvider, StringProvider)`, `PUT_FIRST` and `PUT_LAST` marked unsupported. The segmented one uses the smallest segment length (4), so that the contracts' maps (10 points by default) span several segments. Contract tests run on views too, through `MapProviders.wrap`: a `descendingMap()` and a `tailMap(Integer.MIN_VALUE, true)` of each class (a key-range view that every key the contracts put falls in), since the views hold most of the skeleton's logic.

**What the contracts at soliscode-test 0.1.1 do not check**, and the series' own tests do (`SeriesOperationsTest`, parameterised over both classes, and over a view):
- `valueAsOf`, the positional operations and the index searches, each on an empty series, a key before the first point, between points, on a point, and past the last; `offsetIndex` in both directions and off both ends;
- building out of order, by `put` and by the constructors; replacing a key's value (#17); a non-natural comparator, and the constructors' comparator rules;
- the iterators' `remove` and their `ConcurrentModificationException`, ascending and descending; `setValue` on a snapshot entry (`UnsupportedOperationException`) and on an iterator's entry (written through; refused after a structural change, the iterator's own `remove` included);
- the views: bounds, directions, index-range views and their unbounded ends (`subSeries(0, 0)`, `subSeries(size(), size())`, `subSeries(i, i)`), `putAll` into an empty view, views of views, the refusals (`out of range`, `from` after `to`), `put` outside the range, the key sets' sub-sets, the descending `comparator()`;
- `equals` and `hashCode` against a `TreeMap` with the same entries;
- the nulls refused, each naming its argument; the empty storage required; `compare(key, key)` on the first `put`.

`SeriesDifferentialTest` runs a few thousand random operations (`put`, `remove`, `pollFirstEntry`, views' `clear`, iterator `remove` ascending and descending, the navigation methods) with a fixed seed on each class and on a `TreeMap`, and compares the results and contents after each. `SegmentedArrayStorageTest` checks splitting, merging, dropping and the start positions directly, against a `ParallelArrayStorage` given the same random operations.

**The tests replaced.** `SeriesTest` (12 tests) and `SeriesKeyRangeViewTest` (11, #18) test the removed classes and are removed; the series parts of `EqualsHashCodeTest` and `StaticAnalysisFixesTest` are removed or moved to the new tests. `CLAUDE.md`'s test count is updated.

**Measurements** (`SeriesBenchmark`, a test class that runs only with `-Dseries.benchmark=true`, so that a gate's test run skips it, and writes its results to `target/series-benchmark.txt`; run with `-Djacoco.skip=true`). Each implementation is put behind a small adapter in the benchmark (build, as-of lookup, first and last, read by index), so that the same harness runs on either API. Each is measured in a JVM of its own (`-Dseries.benchmark.only=<name>`): the implementations share call sites, and measured in one JVM, the one measured second ran up to 4 times slower, its code compiled for more than one class. On `LocalDate` keys and `Double` values, the median of five runs after a warm-up:
- **On `main`**, in a temporary worktree in the scratchpad with the harness copied in: the old `ArraySeries` and `TreeMap`. It runs `mvn -B -pl common-collection -am test -Dtest=SeriesBenchmark -Dsurefire.failIfNoSpecifiedTests=false -Dseries.benchmark=true -Dseries.benchmark.only=<name> -Djacoco.skip=true`, which installs nothing into the local Maven repository, and never while another build runs. The worktree is removed afterwards (`git worktree remove`).
- **On the branch**: `ParallelArraySeries`, `SegmentedArraySeries` and `TreeMap`.

Each target against `TreeMap` compares within one run. The old `ArraySeries` is compared across the two runs, on the same machine, one after the other; `TreeMap`'s times in the two runs show whether they are comparable, and if they differ by more than 10% both are run again.

| Measurement | Size | Target |
|-------------|------|--------|
| Build in key order (`put`, or the old `add`) | 1M points | `ParallelArraySeries` and `SegmentedArraySeries` no slower than `TreeMap` |
| Build in random order, by `put` | 100k points | `SegmentedArraySeries` within 3 times `TreeMap`; `ParallelArraySeries` is recorded but has no target, as its insertion is `O(n)` by design |
| As-of lookup, 1M random dates | 1M points | `ParallelArraySeries` and `SegmentedArraySeries` no slower than `TreeMap.floorEntry`, and faster than the old `ArraySeries` |
| First and last point, 1M reads | 1k and 1M points | Constant per read: no slower at 1M points than at 1k, beyond noise |
| Reading by index, 1M random indexes | 1M points | `ParallelArraySeries` faster than the old `ArraySeries`; `SegmentedArraySeries` within 2 times `ParallelArraySeries` |

`TreeMap` has no read by index; that row compares the series with each other and with the old `ArraySeries`. The results and the targets are recorded on #19. A target missed is reported to the user with the numbers, not lowered.

## 12. What else changes with it

The documents that describe the removed classes are brought up to date when the code is built: `architecture.md` (section 3's package table and the `collection.proxy` row, section 3.1's graph, which loses `proxy → series` and gives `series` its new edges, section 4's collections, section 6's nullness examples), `java-conventions.md` (`SeriesProxy` in the naming table, `Series.@Nullable Point` and `Series.get` in "Nullness"), `build-and-test.md` (the tests named there), `common-collection/src/site/markdown/user-guide.md`, the `series` `package-info.java`, and `CLAUDE.md`'s test count. The new `series` package is designed to import nothing from `common-collection`'s other packages, and from `common-core` at most `core.util`; section 3.1's graph records what the code imports once it is built.

## 13. State

Built (#19): sections 2 to 9, 11 and 12. Section 11's measurements and how they compare with the targets are recorded on #19; every target is met but one, `SegmentedArraySeries`' read by index (2.9 times `ParallelArraySeries`', against a target of 2). Section 10 is soliscode-quant's, not done.
