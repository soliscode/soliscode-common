# Concurrent series

The design of `ConcurrentSeries`, a `Series` that is safe to share between threads, and of its two implementations, `CopyOnWriteSeries` and `ReadWriteLockedSeries`, in `com.soliscode.common.collection.series`. Built (#20); section 11 says what is built.

[series.md](series.md) is the design of `Series` and its single-threaded classes, which this builds on; [architecture.md](architecture.md) section 5 lists the types made for use from several threads. The user's decisions of 2026-11-10, recorded on #20: both implementations are built, a copy-on-write one and a read-write-locked one; the tests run soliscode-test 0.1.2's `ConcurrentNavigableMapContract` and `ThreadSafeConcurrentMapContract`.

## 1. What it is for

A series is often built by one thread while others read it: a curve or rate path updated as market data arrives and read by pricing threads. `ParallelArraySeries` and `SegmentedArraySeries` are not thread safe (series.md section 8), and locking around each call, as the views in `view/locked` and `view/sync` do, gives no atomic check-then-act (`putIfAbsent`, `compute`) and no safe iteration while a writer runs: their iterators fail fast.

A concurrent series gives what `ConcurrentSkipListMap` gives a `NavigableMap`: atomic compound operations, iterators that never throw `ConcurrentModificationException`, and the memory-consistency guarantee of `java.util.concurrent`. It adds what `Series` adds: the as-of lookup, and reading by position, with a safe way to read by position while others write (section 5).

## 2. The interface: `ConcurrentSeries<K, V> extends Series<K, V>, ConcurrentNavigableMap<K, V>`

```java
public interface ConcurrentSeries<K, V> extends Series<K, V>, ConcurrentNavigableMap<K, V> {
    Series<K, V> snapshot();                                    // section 5

    @Override ConcurrentSeries<K, V> subMap(K fromKey, boolean fromInclusive, K toKey, boolean toInclusive);
    @Override ConcurrentSeries<K, V> subMap(K fromKey, K toKey);
    @Override ConcurrentSeries<K, V> headMap(K toKey, boolean inclusive);
    @Override ConcurrentSeries<K, V> headMap(K toKey);
    @Override ConcurrentSeries<K, V> tailMap(K fromKey, boolean inclusive);
    @Override ConcurrentSeries<K, V> tailMap(K fromKey);
    @Override ConcurrentSeries<K, V> descendingMap();
    @Override ConcurrentSeries<K, V> subSeries(int fromIndex, int toIndex);
    @Override default ConcurrentSeries<K, V> reversed() { return descendingMap(); }
    @Override NavigableSet<K> keySet();
}
```

The covariant returns are needed: `Series` declares its views as `Series` and `ConcurrentNavigableMap` as `ConcurrentNavigableMap`, and the compiler accepts the two only with a return type that is both. `navigableKeySet` and `descendingKeySet` are `NavigableSet` in both already. Everything a series does by its own design (series.md sections 2 to 7: the JDK's names and their exceptions, `valueAsOf`, the positional operations, the index-range views, one point per key, `putFirst` and `putLast` refused) a concurrent series does too, except where this document says otherwise.

**Atomic compound operations.** `putIfAbsent`, `remove(key, value)`, `replace(key, value)`, `replace(key, oldValue, newValue)`, `computeIfAbsent`, `computeIfPresent`, `compute` and `merge` are atomic, as `ConcurrentMap` documents: no other write to the series comes between the read and the write. So are these, which `ConcurrentSkipListMap` does not make atomic: `putAll` (every point of the map is added in one write, or, if one is refused, none), `replaceAll` (every value replaced in one write, or, if the function throws or returns `null`, none), `clear` of the series or of a view, `pollFirstEntry`, `pollLastEntry`, `removeAt` and `setValueAt` (each against one state of the series, section 5). Each method's Javadoc states its atomicity.

`putAll` copies its argument's entries into an array before it takes the lock, refusing a null key or value (`NullPointerException` naming `map`) before anything is added; it then adds them under the lock, through `AbstractSeries.putAll` on the fork or the inner series, so that a `putAll` into an empty series keeps the bulk path of series.md section 4 (one sort, then appends) and does not pay a `put` per entry. So it holds no lock of this series while it reads the argument, and two series that `putAll` each other cannot deadlock. A point refused under the lock (a key outside a view's range, a key that cannot be compared) undoes the points already added by that call: `CopyOnWriteSeries` drops its fork (section 3.1); `ReadWriteLockedSeries` records, for each point it adds, whether the key was absent or the value it replaced, and on a failure removes or restores them in reverse order, under the same lock, so that no reader sees the partial write. `replaceAll` computes every new value into an array under the lock, calling the function once per point, and writes them only once all are computed.

Two writes in a row are two writes: `clear` followed by `putAll`, to rebuild a curve, lets a reader between them see an empty series. To replace a series' contents in one step, build a new series and publish it (an `AtomicReference`, a `volatile` field); no method of this task replaces the contents in place.

**The functions.** A function given to `computeIfAbsent`, `computeIfPresent`, `compute`, `merge` or `replaceAll` is called while the series holds its write lock, at most once per key for the first four (as `ConcurrentHashMap` does, and unlike `ConcurrentSkipListMap`, which may call them more than once). (The series' comparator is called under the write lock in writes, and in reads under `ReadWriteLockedSeries`' read lock, or under no lock in `CopyOnWriteSeries`.) A function should be short, and must not write to the same series or its views: a write from inside it, on the thread that called the operation, throws `IllegalStateException` (`"write from inside an operation of this series"`), as `ConcurrentHashMap` throws for a recursive update, and nothing is changed. The check is that the calling thread holds the series' lock: `ReentrantLock.isHeldByCurrentThread()` in `CopyOnWriteSeries`; in `ReadWriteLockedSeries`, `isWriteLockedByCurrentThread()` or `getReadHoldCount() > 0`, since a write lock asked for under a read lock would wait for ever. A function may read the series; what it reads is the series as it was before the call, since no point of the call is written until the function returns. A function that throws leaves the series unchanged, and the exception propagates. A function that returns `null` removes the point, as `Map` documents (for `replaceAll`, a `null` is refused with `NullPointerException` naming `value`, as series.md section 8 has it, and nothing is replaced).

**No caller code runs under a read lock** of `ReadWriteLockedSeries` but the comparator and, in `containsValue`, the stored values' `equals`: `forEach` runs its action from the iterator of section 4, holding no lock while it runs; `equals`, `hashCode` and `toString` take a snapshot under the lock and compute on it outside the lock. A write from inside `equals` or a comparator is refused as above, not deadlocked.

**Nulls.** A null key or value is refused with `NullPointerException` naming the argument, as series.md section 8 has it, which is also what `ConcurrentMap` requires. `containsValue(null)` returns `false`, as a series does; `ConcurrentSkipListMap` throws, and the JDK permits either.

**Entries are snapshots.** Every `Map.Entry` a concurrent series returns, its entry sets' iterators included, is an `AbstractMap.SimpleImmutableEntry` made at the time it was read: `setValue` throws `UnsupportedOperationException`, as `ConcurrentSkipListMap` documents for its own. A plain series' iterator entries write through (series.md section 2); a concurrent one's cannot, since the point may have changed or gone by the time `setValue` is called. `replace(key, oldValue, newValue)` is the atomic form. `Series.setValueAt`'s Javadoc says today that "iterators and their entries stay valid"; it is reworded to say so of a series that is not a `ConcurrentSeries`, and `ConcurrentSeries.setValueAt` says what an iterator sees (section 4). The change is to documentation; `RELEASES.md` records it with the new types.

**Equality.** `equals`, `hashCode` and `toString` are `AbstractMap`'s, computed on one state of the series (a snapshot), so that two calls in a row on an unchanged series agree, and a series being written to still compares as some state it had.

**Not `Serializable`, not `Cloneable`,** as the plain series (series.md section 8).

## 3. Implementations

Two public `final` classes. Each has the constructors of series.md section 4.3, with their rules and costs: `()`, `(Comparator)` (a null one refused), `(Map)`, `(SortedMap)` and `(Comparator, Map)`.

### 3.1 `CopyOnWriteSeries`: immutable states, published

The series is a `volatile` reference to its current **state**, an immutable series. A reader reads the reference once and answers from that state, without a lock. A writer takes the series' `ReentrantLock`, makes a new state from the current one, and publishes it with one write of the reference.

- **The state** is a package-private `SnapshotSeries`, an `AbstractSeries` root on a package-private `FrozenStorage`: a key array, a value array and a size, read as `ParallelArrayStorage` reads them (series.md section 5.1), in `final` fields, whose every mutating method throws `UnsupportedOperationException`. So nothing changes a published state, whoever holds it, and the `final` fields' semantics make a state safe to read on a thread that received it without safe publication (a snapshot passed through a plain field): it sees the arrays as they were when the state was made, and cannot write them.
- **A write** forks the current state: a new root on a package-private, mutable `CopyOnWriteStorage` that shares the state's arrays and size, `O(1)`. The operation then runs on the fork through `AbstractSeries`' own code (through the view's bounds, for a view, section 4), so that every rule and exception of a series holds for a concurrent one without being written twice. The fork **copies on its first change that is not an append**: `insert`, `remove`, `removeRange` and `setValue` first copy the two arrays, `O(n)`; `clear` takes new empty arrays. If the operation changed nothing (a `remove` of a key that is absent, a `putIfAbsent` of a key present), nothing is published; otherwise a new `SnapshotSeries` on a `FrozenStorage` of the fork's arrays and size (`O(1)`) is published, and the fork is not used again. If the operation throws, nothing is published, the slots it appended in place (below) are set to `null` so that they keep nothing alive, and the fork is dropped.
- **Appending in place.** `append` on a fork that still shares its arrays writes the next slot, `keys[size]` and `values[size]`, when the arrays have room, and does not copy. This is safe because no published state reads that slot: every state on those arrays has a size at most the current state's, and reads only below it, and the only state ever forked is the current one, under the lock, so the arrays are written only past every published size. A slot written by an operation that then failed is not published, and the next fork writes over it. The new state is published by the `volatile` write after the slot is written, so a reader that sees the new state sees the slot (section 6). When the arrays are full, the fork copies them into arrays half again as long (`ArrayList`'s policy), and appends there.
- **Snapshots** are the state itself: `snapshot()` is `O(1)`, and for a view, the view's bounds on the current state (section 4).
- **A view** holds its bounds and direction as an `AbstractSeries` view on one empty `SnapshotSeries` that the series keeps for the purpose, never on a state, so that a view held for a long time keeps no old state's arrays alive. Each call rebases it on the current state (section 3.3), one small object per call.

Costs, with `n` the number of points:

| Operation | Cost |
|-----------|------|
| Every read (`get`, `valueAsOf`, navigation, the positional reads, `size` of the series) | As `ParallelArraySeries` (series.md section 4.2), plus one `volatile` read; no lock, no retry, never blocked by a writer. A view adds one object for its bounds per call, and `O(log n)` to find them |
| `put` of a key after the last (appending), through the series or a view | `O(1)` amortised, plus the lock |
| Any other change: inserting, removing, replacing a value (`put` of a key present, `setValueAt`, `replace`, `compute`), `poll`, an iterator's `remove` | `O(n)`: the arrays are copied once per operation |
| `putAll`, `replaceAll` | One copy at most, `O(n)`, then the series' own cost per point |
| `removeIf`, `removeAll`, `retainAll` of a key set, the entry set or the values | `O(n)` per point removed: each is a `remove(key, value)` of its own (section 3.3) |
| `clear` of the series | `O(1)`; of a view, `O(n)` |
| `snapshot()`, creating an iterator | `O(1)` (a view: `O(log n)`) |
| A step of an iterator | `O(1)` |

Under contention, writers wait for each other on the lock, and readers wait for nothing. Every change but an append makes `O(n)` garbage. So it suits a series read far more often than it is changed: a curve or term structure built once and read (replaced in full by publishing a new series, section 2), and a time series that grows at the end, appended to by one thread and read by many. It does not suit a series changed often in its middle, or one whose last value is updated repeatedly: each such change copies the arrays.

### 3.2 `ReadWriteLockedSeries`: a lock over a segmented series

A `SegmentedArraySeries` (series.md section 5.2, segment length 512), private to the object, behind a `ReentrantReadWriteLock` (non-fair). Every read takes the read lock and calls the inner series; every write takes the write lock and calls it, so that a compound operation is the inner series' own (`AbstractSeries`' `putIfAbsent` and the rest, which are `Map`'s defaults) and is atomic because it runs under the one write lock. A view is the inner series' view (series.md section 7) behind the same lock.

Iterators do not hold the lock between steps: an iterator keeps the next entry it found, so that `next()` returns it whenever `hasNext()` was true, and finds the one after with the view's `higherEntry(key)` under the read lock (`firstEntry()` for the first), so each step is `O(log n)` and never throws `ConcurrentModificationException`; it returns each point present when it was found. `snapshot()` copies the series' points under the read lock into a `SnapshotSeries`, `O(n)`, and for a view gives the view's bounds on the copy.

`putAll` and `replaceAll` are as section 2 says: the argument copied before the lock, the points added under it and undone on a failure; the new values computed before any is written. Into an empty, unbounded, ascending series, `putAll` passes the copy to `AbstractSeries.putAll`, whose bulk path sorts, and so compares every key, before it appends any, and its undo is `clear`; otherwise it calls `put` per entry, noting before each whether the key was absent or which value it replaced.

| Operation | Cost |
|-----------|------|
| Every read | As `SegmentedArraySeries` (series.md section 4.2), plus taking and releasing the read lock: two atomic updates of the lock's shared count, which every reader of the series contends on |
| Every write | As `SegmentedArraySeries`: appending `O(1)` amortised, inserting or removing `O(S + m)`, replacing a value `O(log n)`; plus the write lock, which waits for every reader to leave |
| A step of an iterator | `O(log n)`, under the read lock |
| `snapshot()` | `O(n)`, under the read lock |
| `equals`, `hashCode`, `toString` | `O(n)`: a snapshot under the read lock, then computed outside it |

It suits a series changed often anywhere, insertions and removals in its middle included, by several threads, where `CopyOnWriteSeries` would copy on every change. Its readers pay for the lock, and wait while a writer holds it.

### 3.3 What the two share, and what `AbstractSeries` gains

A package-private `AbstractConcurrentSeries<K, V>` holds what does not depend on the strategy: the key sets (`NavigableSet` views whose methods call the series' navigation methods, and whose sub-sets are the key sets of the series' views), the entry set and the values, the iterators' `remove` (which calls the view's `remove(key)` with the last key returned, as `ConcurrentSkipListMap`'s do), the spliterators, `equals`, `hashCode` and `toString` on a snapshot, and the two-argument and one-argument view methods in terms of the four-argument ones.

**Removing through the entry set and the values** never removes a point whose value changed after it was tested: the entry set's `remove(entry)` is `remove(key, value)`, as `ConcurrentSkipListMap`'s is; its `removeIf`, `removeAll` and `retainAll`, and the values' `remove`, `removeIf`, `removeAll` and `retainAll`, test each point the iterator returns and remove it with `remove(key, value)` (the values' `remove(v)` stops at the first that succeeds). `ConcurrentSkipListMap` does this for `removeIf`; doing it for the others too costs nothing. The key sets remove by key.

**Spliterators** are weakly consistent, as `ConcurrentNavigableMap` documents for its views' spliterators, and never read the size and the points from two different states:
- `CopyOnWriteSeries`: the spliterator of the key set, entry set or values of one state (the current one when the spliterator is made, through the view's bounds), `SIZED` and `SUBSIZED` from that state, `ORDERED`, `NONNULL` and `IMMUTABLE`, and `DISTINCT` and `SORTED` (with the view's comparator) for the key set, `DISTINCT` for the entry set.
- `ReadWriteLockedSeries`: over the iterator of section 3.2, of unknown size, `CONCURRENT`, `ORDERED`, `NONNULL`, and `DISTINCT` and `SORTED` (with the view's comparator, which `getComparator` returns) for the key set, `DISTINCT` for the entry set; not `SIZED`, as `ConcurrentSkipListMap`'s are not.

`AbstractSeries` gains two package-private members, used only by the concurrent classes: a constructor that takes a storage already holding points in order (a fork or a frozen state), which the `protected` constructor refuses; and `on(AbstractSeries<K, V> otherRoot)`, which gives a view with the same bounds and direction on another root of the same comparator (the root itself for the series). The public and protected API of `AbstractSeries` is unchanged; series.md section 4 names the two.

### 3.4 Choosing

| Use | Choose |
|-----|--------|
| Read by many threads, rebuilt in full or appended at the end | `CopyOnWriteSeries` |
| Changed often in the middle, or by several writers | `ReadWriteLockedSeries` |
| Several threads, keys only, no positions or as-of lookups needed | `ConcurrentSkipListMap` |
| One thread, or confined by the caller | `ParallelArraySeries` or `SegmentedArraySeries` |

## 4. Iterators and views

**Iterators are weakly consistent**, as `java.util.concurrent`'s package documentation defines the term: they may proceed concurrently with other operations, never throw `ConcurrentModificationException`, and return each point at most once. `CopyOnWriteSeries`' iterators are stronger: each iterates the state that was current when it was made, and sees no later change (as `CopyOnWriteArrayList`'s do). `ReadWriteLockedSeries`' iterators see each point that is present when they reach its key, and none that was removed before; a point added behind them is not seen. The iterators of both support `remove` (section 3.3); it removes the key last returned if it is still present, whatever has happened since.

**Views** (`subMap`, `headMap`, `tailMap`, `descendingMap`, `reversed`, `subSeries`, and the key sets) are `ConcurrentSeries` (and `NavigableSet`s for the key sets) backed by the series, as for a plain series (series.md section 7), and each of their operations is as atomic as the series' own. A key-range view's bounds are keys, so a view sees every later write within them: each read of a `CopyOnWriteSeries` view reads the current state and finds the view's range in it; each read of a `ReadWriteLockedSeries` view runs under the read lock. An index-range view (`subSeries`) takes its key bounds from one state of the series when it is made, by series.md section 7's rules, and is a key-range view from then on: what it holds later depends on writes after it was made, as a plain series' does.

## 5. Reading by position while others write

An index means nothing once another thread inserts or removes before it. So:
- **Each positional method is atomic**: `entryAt`, `keyAt`, `valueAt`, `indexOfKey`, the index searches, `offsetIndex`, `offsetEntry`, `setValueAt`, `removeAt` and `subSeries` each read or write one state of the series, so `entryAt(i)` is the point at index `i` at some moment, and `offsetEntry(key, offset)` the point `offset` places on from `key` at one moment, never a mix of two.
- **Successive calls are not atomic together.** `s.keyAt(s.floorIndex(k))` may read a different point from the one `floorIndex` found, or throw `IndexOutOfBoundsException` if points were removed between the calls. Each method's Javadoc says so.
- **To read by position safely, use a snapshot or a single call.** `snapshot()` returns an immutable `Series` of the points at one moment (the view's points, for a view): it can be read by position, searched and iterated as long as needed, and changes nothing and is changed by nothing. Every mutating method of a snapshot that would change it throws `UnsupportedOperationException`; one that would change nothing may return normally, as `Collection` permits. Or use a method that returns the key with the position's point (`entryAt`, `offsetEntry`, `floorEntry`, `higherEntry`), and a key-based write (`replace(key, oldValue, newValue)`, `remove(key, value)`) in place of `setValueAt` and `removeAt` with an index from an earlier call.
- **A series that is only appended to keeps its indexes**: a point's index never changes while every write is an append. A reader of such a series may read `keyAt(i)` for any `i` below a size it has seen.

## 6. Memory consistency

As `java.util.concurrent`'s package documentation states it for its collections, each class's Javadoc says: actions in a thread before placing an object into a concurrent series as a key or value happen-before actions after the access or removal of that object from the series in another thread. More generally, a write to the series happens-before every read, on any thread, that sees its effect, through the series, a view, an iterator or a snapshot made afterwards.

The edges: in `CopyOnWriteSeries`, the `volatile` write that publishes a state and the `volatile` read that takes it, and every field of a state written before it is published; in `ReadWriteLockedSeries`, the release of the write lock and the next acquisition of either lock, as `ReentrantReadWriteLock` documents. A snapshot is immutable once made, and safe to read on another thread however it was passed: its storage's fields are `final` (section 3.1), and so are those of a snapshot of a view and of `ReadWriteLockedSeries`' copies, which are made the same way.

## 7. Tests

**Contracts.** soliscode-test moves to 0.1.2 (dependency-management.md), whose `ConcurrentNavigableMapContract` (with `ConcurrentMapContract`, and through it `NavigableMapContract` and the rest) checks the interface single-threaded, and whose `ThreadSafeConcurrentMapContract` runs each atomic operation and the views' `removeIf` from several threads at once and checks the result. A `ConcurrentSeriesContract<S extends ConcurrentSeries<K, V>, K, V>`, in the test code beside `SeriesContract` (series.md section 13), extends `SeriesContract`, `ConcurrentNavigableMapContract` and `ThreadSafeConcurrentMapContract`, and adds `SnapshotContract` (a snapshot holds the points it was taken with, is unchanged by later writes, and refuses writes). It overrides one test of `SeriesContract`, `SetValueAtContract.setValueAtLeavesIteratorValid`, which expects an iterator made before `setValueAt` to return the new value and its entries to write through: the override checks that the iterator goes on without an exception, returns every point once, and gives entries whose `setValue` throws `UnsupportedOperationException` (section 2). `SnapshotContract` gets no break in the manner of `SeriesContractCoverageTest` (#21), which covers the methods `Series` declares; `ConcurrentSeriesTest` shows it fails against a snapshot that is live. `SeriesContractTest` also has nested classes, apart from the map contracts (a contract on an `Iterable` has a `CollectionProvider`, a map contract a `MapProvider`, and one class cannot have both, as `LockedIterableViewContractTest` shows), that run soliscode-test's `SpliteratorMethodContract` on the key set, the entry set and the values of each class, each with a `CollectionProvider` that builds a series and returns that set (the entry set's with a provider of entries). `SeriesContractTest` runs it on each class and on the three views of series.md section 11 (`descendingMap()`, `tailMap(Integer.MIN_VALUE, true)`, `subSeries(0, size())`) of each, `PUT_FIRST` and `PUT_LAST` marked unsupported.

**The series tests of #19.** `SeriesOperationsTest` runs on both classes and on a view of each, and `SeriesDifferentialTest` on both classes, as they do on the plain classes. Two of `SeriesOperationsTest`'s tests check what a concurrent series does differently by design, the iterators' `ConcurrentModificationException` and the write-through iterator entries (section 2); they run on the plain classes only, and their concurrent counterparts are in `ConcurrentSeriesTest`.

**`ConcurrentSeriesTest`**, on both classes, single-threaded: iterators that see no `ConcurrentModificationException` after a change, and what each class's iterators see of it (section 4); snapshot entries; a write from inside a function refused with nothing changed, including from a comparator and from a stored value's `equals` during `containsValue`; a write from a `forEach` action allowed (it runs outside the lock), with no exception and no deadlock; and a function that throws or returns `null` in `replaceAll` leaving the series unchanged; `putAll` with a null refused before anything is added, and `putAll` into a view with a key outside its range, or with a key that cannot be compared, leaving the series unchanged; `putAll` reading its argument without holding the target's lock, made deterministic: the argument is a map whose `entrySet()` iteration starts another thread that writes to the target and waits for that write with a timeout, so a `putAll` that held the lock while reading would make the wait time out and the test fail (with a `@Timeout` of its own); `stream().toList()` of each set while the series changes between the spliterator's calls; the entry set's and values' removal by `remove(key, value)`; `CopyOnWriteSeries`' append in place leaving earlier snapshots unchanged, a failed operation leaving no trace, and a view holding no state; snapshots refusing writes, and `SnapshotContract` failing against a live snapshot; the constructors' rules of series.md section 4.3 (a null comparator naming `comparator`, a map with a null naming `map`, a `SortedMap`'s comparator adopted, equal keys keeping the first key and the last value, `compare(key, key)` on the first `put`), which `SeriesOperationsTest` checks for the plain classes only.

**`ConcurrentSeriesStressTest`**, with writers and readers running at once on both classes, through soliscode-test's `ContentionCoordinator` (as its thread-safety contracts use it): the threads start together, each runs a fixed number of operations, and the checks are made once all have finished. The coordinator waits at most its start and shutdown timeouts (5 seconds each) and stops its threads when a test fails or times out, and each test also has a JUnit `@Timeout` of 60 seconds, so that a deadlock fails the test and does not hang the build. No test sleeps or depends on timing (java-conventions.md, "Tests"); build-and-test.md's "No test … waits on a thread" is reworded to say these do, with time limits. The benchmark's threads are bounded the same way.
- **Atomic operations**: threads `merge` increments into a few hot keys, and the totals are exact; threads race `putIfAbsent` and `computeIfAbsent` on the same keys, and exactly one wins each, its value the one every thread sees, and the function of `computeIfAbsent` is called once per key (counted).
- **Atomic bulk writes**, each a test of its own, so that every write in it keeps its check: writers `putAll` blocks of `k` new keys and `clear` views of whole blocks, and readers check that every snapshot's size is a multiple of `k`; writers `replaceAll` every value with one counter value, and readers check that every snapshot holds one value only; threads `pollFirstEntry`, `pollLastEntry` and `removeAt` from one series until it is empty, and every point is removed by exactly one thread (counted); writers `setValueAt` every index with values tagged by the writer and round, one write per index per round, and readers check that each snapshot's value at an index is one that some write put there.
- **Iteration**: readers iterate the series and its views, ascending and descending, while writers append, insert and remove; no iteration throws, and each returns keys in strictly increasing (or decreasing) order, each a key some writer put.
- **Positional reads**: readers check, on snapshots taken while writers run, that `keyAt(i)` and `entryAt(i)` agree, that `indexOfKey(keyAt(i)) == i`, and that keys increase with the index; on a series that is only appended to, that `keyAt(i)` for an index below a size already seen never changes and never throws; and that plain `entryAt(i)` calls under insertions and removals either return a point of the series or throw `IndexOutOfBoundsException`, nothing else.

## 8. Measurements

`ConcurrentSeriesBenchmark`, a test class that runs only with `-Dseries.benchmark=true`, as `SeriesBenchmark` (series.md section 11), each target in a JVM of its own (`-Dseries.benchmark.only=<name>`), run with `-Djacoco.skip=true`, writing to `target/concurrent-series-benchmark.txt`. The targets: `CopyOnWriteSeries`, `ReadWriteLockedSeries`, `ConcurrentSkipListMap`, and a `ParallelArraySeries` behind a `ReentrantLock` taken for every call (the lock-around-every-call use of section 1). `LocalDate` keys and `Double` values, the median of five runs after a warm-up:

| Measurement | Size |
|-------------|------|
| As-of lookup (`floorEntry`, or `valueAsOf`), 1M random dates, one thread | 100k points |
| As-of lookup by 4 reader threads, 1M each, with no writer, and with one writer appending as fast as it can | 100k points |
| Build in key order by `put`, one thread | 100k points |
| Random `put` of keys present and absent (replace and insert), one thread, and by 4 writer threads at once | 10k points |
| Writer throughput while 4 readers run as-of lookups | 100k points |

There are no targets: the results are recorded on #20, with what they show about which use each class suits. A result that contradicts section 3's costs is reported to the user.

## 9. What else changes with it

- `architecture.md` section 5 lists the two classes among the types made for use from several threads; section 4 names them with the series.
- `series.md` section 8 points here, and section 4 names `AbstractSeries`' two package-private members (section 3.3).
- soliscode-test 0.1.2: `pom.xml`, `dependency-management.md`, `build-and-test.md`, `CLAUDE.md` and architecture.md's diagram give it.
- `build-and-test.md` and `CLAUDE.md`: the test counts, and the stress tests' threads (section 7).
- The constitution, sections 6 and 9: the classes that run contracts.
- `series.md` section 13's description of `SetValueAtContract`, which the concurrent contract overrides in part.
- `Series`' Javadoc (its list of implementations, and `setValueAt`'s, section 2), the series `package-info.java` ("the series are mutable and not thread-safe"), and `user-guide.md`'s table of collections.
- `RELEASES.md`, `## Unreleased`, records the new types and the reworded `setValueAt` Javadoc.

## 10. Not done here

A concurrent series of primitives (series.md section 5.2's primitive specialisations), a `ConcurrentSeries` view over an existing plain series (whose owner could still write it without the lock), and lock-free writes (a CAS loop on the state reference in place of the lock: under contention it would copy the arrays once per retry). No task is filed for them; one is filed if the user asks.

## 11. State

Built (#20): every section. Section 8's measurements are recorded on #20.
