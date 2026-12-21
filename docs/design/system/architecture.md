# Architecture

The modules, the packages, what each holds, what each may depend on, and how the parts fit. Read [constitution.md](constitution.md) first for the goals and the rules.

## 1. Overview

Built (#1). Two Maven modules, each a jar, under the root `com.soliscode:soliscode-common` (packaging `pom`), whose parent is `com.soliscode:soliscode-parent:1.1.0` (0.1.19 until #61, 0.1.17 until #57, 0.1.14 until #54, 0.1.13 until #47, 0.1.12 until #46, 0.1.10 until #45, 0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32); each module's parent is the root. There is no `module-info.java`: the jars are on the class path, with every package open to their users. Built (#44): each jar has a stable module name, `Automatic-Module-Name` in its manifest, `com.soliscode.common.core` for `common-core` and `com.soliscode.common.collection` for `common-collection`, so that a dependent's `module-info.java` can `requires` it. On a module path each is an automatic module, which exports and opens every package and reads every other module. An automatic module declares no `requires`, so a modular dependent that wants JSpecify's annotations in its module graph adds `requires static org.jspecify` itself; javac's `requires-automatic` lint warns on a `requires` of an automatic module (and `requires-transitive-automatic`, on by default, on `requires transitive`). The names come from each module's `automatic.module.name` property, through the root POM's configuration of `maven-jar-plugin`, and `scripts/verify.sh` refuses to record a build whose jars lack them (build-and-test.md, "The record of a green build").

The libraries start no threads and hold no global state: no main class has a static field that is not `final`, and no `static final` collection or counter. A caller builds values and collections and calls methods on them.

## 2. Modules and their dependencies

Built (#1). The graph as the POMs declare it:

```mermaid
graph LR
  core[common-core]
  coll[common-collection]
  test[soliscode-test 0.1.6]
  coll --> core
  core -. test scope .-> test
  coll -. test scope .-> test
```

| Module | Depends on (compile) | Test scope | Outside libraries (compile) |
|--------|----------------------|------------|-----------------------------|
| `common-core` | nothing in this project | soliscode-test, JUnit (`junit-jupiter`, `-api`), AssertJ | JSpecify (Apache Commons Lang 3 until #13) |
| `common-collection` | `common-core` | soliscode-test, JUnit (`junit-jupiter`, `-api`, `-params`), AssertJ, JMH (`jmh-core`, #42), `soliscode-performance-api` (through the parent's `performance` profile, #45) | JSpecify |

Since #45, soliscode-test 0.1.6 also brings `soliscode-performance-api` (JMH excluded) and HdrHistogram 2.2.2 to both modules' test class paths.

The rules:
- `common-core` depends on no other module.
- A main source set never depends on soliscode-test; only test scope may.
- Neither module depends on soliscode-quant, which depends on them (soliscode/soliscode-quant#40).

Versions are in [dependency-management.md](../reference/dependency-management.md). The root's `dependencyManagement` names `common-core` at `${revision}` and soliscode-test at `soliscode-test.version`; the parent manages the third-party versions.

Designed: a `module-info.java` in each module, exporting only its API (the user's decision, soliscode/soliscode-quant#23), built by #62 before 1.0.0 (the user's decision, 2026-12-20: after 1.0.0 it would be a break). It keeps the module names of section 1 (#44), so that a dependent's `requires` stays valid; what it exports and opens, and what it `requires`, are that task's to decide. With one, the parent's `javadoc-classpath` profile, which sets Javadoc's `legacyMode` where a module has no `module-info.java`, no longer applies there, and the module is documented as a module (build-and-test.md, "What this project adds"). Until then, every public type is public API.

## 3. Packages

Built (#1). 21 main packages, each with a `package-info.java` marked `@NullMarked`.

| Module | Package (under `com.soliscode.common`) | What |
|--------|----------------------------------------|------|
| `common-core` | `core` | The root package's documentation only |
| | `core.builder` | `Builder` and `Buildable`, `NestedBuilder` and `NestedAdder` for builders inside builders, `IncompleteBuilderException` and `InvalidBuilderException` |
| | `core.mutable` | `Mutable`, and the holders `MutableBoolean` and `MutableInteger` |
| | `core.proxy` | `ObjectProxy`, a base class that holds the object a proxy stands for and passes `equals`, `hashCode` and `toString` to it |
| | `core.util` | `Preconditions` (argument checks), `Predicates`, `Initializer` (a thread-safe lazy initializer, on the JDK) |
| `common-collection` | `collection` | `Sorted` (a marker for lists that search fast), `Compare` (comparators), `CollectionOps`, `IterableOps`, `IteratorOps` |
| | `collection.array` | `ArrayOps`, and `SegmentedArray`, a fixed-length array stored in segments allocated on first write (#9) |
| | `collection.list` | `SortedList`, `AbstractSortedList`, `SortedArrayList`; `ReverseSortedListView`, a sorted list's reversed view, and `SortedListProxy`, a `SortedList` passing every call to the one it wraps, moved here from `view.reversed` and `proxy` by #34; `ListCursor` and `MappedListCursor`, which walk an ordered list by value ranges; `ListOps` |
| | `collection.map` | `TypedMap` and its sorted, sequenced and navigable forms, their abstract bases, `TypedHashMap`, `TypedTreeMap` and `TypedKey`; the interfaces `BidirectionalMap` and `MultiMap`, which have no implementation here. Built (#37, [int-object-map.md](int-object-map.md)): `IntObjectMap` and `ConcurrentIntObjectMap`, maps keyed by primitive `int`s, `AbstractIntObjectMap`, `IntObjConsumer`, `IntObjectCursor`, and `ConcurrentIntObjectArrayMap`, over a fixed key range |
| | `collection.proxy` | Wrappers that pass every call to the object they wrap: `IterableProxy`, `CollectionProxy`, `SequencedCollectionProxy`, `ListProxy`, `ListIteratorProxy` (and `SortedListProxy` until #34) |
| | `collection.series` | Built (#19, [series.md](series.md)): `Series` (a `NavigableMap` read by position too), `AbstractSeries` (its skeleton on a `SeriesStorage`), the storages `ParallelArrayStorage` and `SegmentedArrayStorage`, and `ParallelArraySeries` and `SegmentedArraySeries` on them |
| | `collection.set` | `IdentitySet` (on an `IdentityHashMap`), `SetOps` |
| | `collection.view` | `Views`, the factory of every view, with its builders (`IterableViewBuilder`, `CollectionViewBuilder`, `ListViewBuilder`, `SortedListViewBuilder`) |
| | `collection.view.adapter` | `CollectonAsSet`, `IterableAsCollection` |
| | `collection.view.filter` | Filtered views of iterables, iterators, list iterators, spliterators, collections, sequenced collections, lists, sets, maps and sequenced maps |
| | `collection.view.locked` | `LockedIterableView`, behind a `ReadWriteLock` |
| | `collection.view.mapping` | Views that map each element through a function |
| | `collection.view.nulls` | `PreventNullsCollection`, `PreventNullsList`, `PreventNullsIterator`, which refuse null and hide the nulls of what they view (#8) |
| | `collection.view.reversed` | `ReverseListView` and `ReverseListIteratorView`, reversed views of lists and list iterators (and `ReverseSortedListView` until #34) |
| | `collection.view.sync` | `SynchronizedIterableView`, `SynchronizedSortedListView` |
| | `collection.view.unmodifiable` | `UnmodifiableIterableView`, `UnmodifiableSortedListView` |

The test sources are in `core.builder`, `core.mutable`, `core.util`, the root `collection` package, which holds most of `common-collection`'s tests, `collection.array` (#9), `collection.list` (with `ReverseSortedListViewTest` and `SortedListProxyTest`, moved with their classes by #34), `collection.map`, `collection.proxy`, `collection.series`, `collection.view` (#8), `collection.view.filter` (#8), `collection.view.locked`, `collection.view.nulls` (#8), `collection.view.reversed`, and `com.soliscode.common.test.contract.series` (#21, #22): the contracts for `Series` and `ConcurrentSeries`, written to move unchanged into a test library of their own, and so using only the JDK, JUnit, AssertJ, JSpecify, soliscode-test and `common-collection`'s public main types, as `SeriesContractDependencyTest` checks ([series.md](series.md) section 13); and `com.soliscode.common.test.contract.intmap` (#37), the contracts for `IntObjectMap` and `ConcurrentIntObjectMap`, written the same way and checked by `IntObjectMapContractDependencyTest` ([int-object-map.md](int-object-map.md) section 5). No test package has a `package-info.java`.

### 3.1 What depends on what

Built (#34). The dependencies between main packages as the compiled classes have them (`jdeps -verbose:package`), which is what the architecture gate checks (section 7): a class named only in a doc comment is not one. #34 dropped main's `set` → `collection`, `proxy` → `list`, `list` → `view`, `view.reversed` → `list` and `view.sync` → `view`, and added `list` → `view.reversed`. It also corrected one edge the graph had wrong before #34, from its imports: `view.nulls` depends on `view.filter`, not on `view`, so there was no `view` ↔ `nulls` cycle.

```mermaid
graph LR
  cbuilder[core.builder]
  cmutable[core.mutable]
  cproxy[core.proxy]
  cutil[core.util]
  root[collection]
  array[array]
  list[list]
  map[map]
  proxy[proxy]
  series[series]
  set[set]
  view[view]
  adapter[view.adapter]
  filter[view.filter]
  locked[view.locked]
  mapping[view.mapping]
  nulls[view.nulls]
  reversed[view.reversed]
  sync[view.sync]
  unmod[view.unmodifiable]
  cbuilder --> cutil
  root --> array
  root --> set
  list --> root
  list --> proxy
  list --> reversed
  list --> cutil
  map --> view
  map --> filter
  map --> mapping
  map --> cutil
  proxy --> cproxy
  view --> list
  view --> filter
  view --> mapping
  view --> nulls
  view --> reversed
  view --> sync
  view --> unmod
  view --> locked
  view --> cbuilder
  view --> cutil
  adapter --> root
  filter --> root
  filter --> array
  filter --> mapping
  filter --> cmutable
  filter --> cutil
  mapping --> list
  mapping --> cutil
  nulls --> filter
  reversed --> array
  reversed --> proxy
  sync --> list
  unmod --> list
  unmod --> proxy
```

- `common-core`'s packages depend on none of `common-collection`'s; within it only `core.builder` depends on another package (`core.util`, for `Preconditions`).
- `common-collection` uses `core.util` (`Preconditions`, `Predicates`), `core.builder` (`Views`' builders), `core.mutable` (`view.filter`) and `core.proxy` (`collection.proxy`).
- **No cycles** (Built, #34; the architecture gate refuses one). Until #34 the graph had four: `collection` ↔ `set` (`SetOps` called `IterableOps.asCollection`), `list` ↔ `proxy` (`SortedListProxy` implements `SortedList`), `list` ↔ `view` (`AbstractSortedList.descendingList()` called `Views.reverseSortedList`, and `ReverseSortedListView` in `view.reversed` implements `SortedList`) and `view` ↔ `sync` (`SynchronizedSortedListView.subList` called `Views.synchronizedSortedList`). #34 broke them:
  - `SetOps.ofIdentity` fills its `IdentitySet` itself rather than through `IterableOps.asCollection`;
  - `ReverseSortedListView` and `SortedListProxy` moved to `list` (the user's decision on #34, a break recorded in RELEASES.md), so that `proxy` and `view.reversed` depend on nothing in `list`, and `AbstractSortedList.descendingList()` makes its `ReverseSortedListView` itself. `list` then depends on `proxy` (`AbstractSortedList`'s iterator on `ListIteratorProxy`, `SortedListProxy` on `ListProxy`) and on `view.reversed` (`ReverseSortedListView` on `ReverseListView`), neither of which depends on `list`. Moving `ReverseSortedListView` alone would have left `list` → `view.reversed` → `proxy` → `list`;
  - `SynchronizedSortedListView.subList` makes its sub-list's view itself.
- Doc comments still name classes in other packages (`FilteredListView`'s example links to `com.soliscode.common.collection.view.Views#filteredList`, for instance); the gate does not see them, and they are left as they are.

Packages that are odd today:
- `series` imports no other package of either module (#19): it is built on the JDK alone.
- `core`'s `package-info.java` calls it the "Root package for all SolisCode libraries", though no other library's packages are under `com.soliscode.common.core`.

## 4. The collections

Built (#1). How the parts fit:

- **Interfaces that extend `java.util`'s.** `SortedList` is a `List` kept in a total order (natural, or a `Comparator`), with `lower`, `floor`, `ceiling` and `higher`; `Sorted` marks the lists that search in logarithmic time, so that an algorithm can take a faster path; no code checks for it today. `Series<K, V>` (Built, #19; [series.md](series.md)) is a `NavigableMap<K, V>`, one point per key, whose `get` is an exact match and whose as-of lookup is `valueAsOf(key)`, with positional reads (`entryAt`, `keyAt`, `valueAt`, `indexOfKey`, `floorIndex` and the like), views by key or index range, and storage chosen by a `SeriesStorage` strategy. `TypedMap<K>` holds values of different types, each `TypedKey` carrying its value's class, so that a value is checked on the way in and comes out without a cast. `BidirectionalMap` (a `Map` looked up from value to key too) and `MultiMap` (a key to a collection of values) are interfaces only.
- **Implementations.** `SortedArrayList` (on `AbstractSortedList`, `RandomAccess`, refusing null; since #53 its iterators and views by index are fail-fast, as `ArrayList`'s are, and its views by value find their elements again after a change, as `TreeSet.subSet`'s do; the design is on #53), `ParallelArraySeries` and `SegmentedArraySeries` (on `AbstractSeries`, with a `ParallelArrayStorage` and a `SegmentedArrayStorage`; #19), `IdentitySet`, `TypedHashMap` and `TypedTreeMap`. Each is mutable, and none is thread safe (section 5). `CopyOnWriteSeries` and `ReadWriteLockedSeries` (Built, #20) are `ConcurrentSeries`, mutable and safe to share between threads. Built (#37): `ConcurrentIntObjectArrayMap`, a `ConcurrentIntObjectMap` over a fixed range of `int` keys, mutable and safe to share between threads.
- **Views.** A view wraps a collection and reads through to it, so that a change to the wrapped collection shows in the view, and a change through the view (where it allows one) reaches the collection. `Views` makes them: static factories (`filteredList`, `mappedCollection`, `reverseList`, `preventNullsList`, `unmodifiableSortedList`, `synchronizedSortedList` and the others) and builders that stack several views on one collection. The collection and list builders also apply the JDK's own wrappers (`Collections.unmodifiableCollection`, `synchronizedCollection`, `checkedCollection`, and their `List` forms).
- **Proxies.** `collection.proxy`'s classes pass every call to the object they wrap, so that a wrapper overrides only what it changes; `IterableProxy`, and through it the collection proxies, extends `core.proxy.ObjectProxy`. `ReverseListView` (on `ListProxy`), `UnmodifiableIterableView` (on `IterableProxy`) and `AbstractSortedList`'s list iterator (on `ListIteratorProxy`) are built on them. `SortedListProxy`, on `ListProxy`, and `ReverseSortedListView`, on `ReverseListView`, are in `collection.list` (#34), so that `collection.proxy` and `view.reversed` use nothing in `collection.list`.
- **Operations.** `ArrayOps`, `CollectionOps`, `IterableOps`, `IteratorOps`, `ListOps` and `SetOps` are `final` classes of static methods; `Compare` makes comparators.

Known faults, filed in soliscode-quant and moved here (constitution, section 4.2), still open: none. Fixed: `IdentitySet`'s `add` and `remove`, which always returned `true` (#35, found by #34's review); `MappedListCursor.findIndex` and `ListCursor.findIndex`, which always searched from the start, threw on an empty list and could return the wrong end of a range (#12, from soliscode/soliscode-quant#25); the maps (#10, soliscode/soliscode-quant#17): `BidirectionalMap.computeKeyIfAbsent`'s reversed types, `MultiMap.Entry`'s comparators of `Map.Entry`, `TypedTreeMap`'s keys that collided when they differed only in their value class and its no-argument constructor that refused every key, `tailMap` that returned the head, and typed-map `equals` and `putAll` that took only a `TypedHashMap`; `SegmentedArray`, whose segments were never allocated, and `ArrayOps.fill`, which ignored `start` (#9, soliscode/soliscode-quant#16); the binary searches' indexes (#5), `IteratorOps`' contains checks that removed elements and searches that looked only at the first element (#6), and `CollectionOps`' `containsByIdentity` that removed from an `IdentitySet`, `retainAll` that answered wrongly and `useFastContains` that copied the wrong collections (#7), and the filtered and null-refusing views (#8, from soliscode/soliscode-quant#15): `FilteredListView`'s recursion and index mapping, its list iterator, `replaceAll`'s check, the `Views` factories' return types, `PreventNullsIterator`'s nulls, and the faults the list, set and collection contracts found in the filtered iterator, spliterator, `toArray`, `addAll` and equality. #19 removed `DateSeries` and `ArraySeries`, which closed #11 (`ArraySeries.get`); #9 meets its `DateSeries.subSeries` part with a test of the replacement, `subMap(from, from.plus(period))` on a `ParallelArraySeries<LocalDate, T>`.

## 5. Threading

Built. The libraries start no threads. The collections, holders and builders are not thread safe: they are mutable and do not synchronize. The types made for use from several threads are these:
- `view.sync`: `SynchronizedIterableView` and `SynchronizedSortedListView` run each method in a `synchronized` block on a mutex (the view itself, or one the caller gives; a sub-list, element view, descending list and reversed list share their parent's, #36). As with the JDK's synchronized wrappers, `iterator`, `listIterator`, `spliterator` and `stream` are not synchronized: the caller holds the mutex while it iterates. `Views.synchronizedSortedList` makes one.
- `view.locked` (Built, #2): `LockedIterableView`, made by `Views.lockedIterable`, takes a `ReadWriteLock` (a `ReentrantReadWriteLock` unless the caller gives one). It holds the read lock during `forEach`, its iterator's `next` and `forEachRemaining`, and its spliterator's `tryAdvance`, `forEachRemaining`, `trySplit`, `estimateSize` and `getExactSizeIfKnown`; a spliterator `trySplit` returns is locked the same way. It holds the write lock during its iterator's `remove`. `hasNext`, `iterator()`, `spliterator()` and the spliterator's `characteristics`, `hasCharacteristics` and `getComparator` take none. The lock is taken per call, so a traversal is not atomic, and a read lock does not upgrade: an action that calls `remove` or takes the write lock inside `forEach` or `forEachRemaining` blocks for ever. `LockedIterableViewTest` checks each call's lock and that none is held after it; `LockedIterableViewContractTest` runs soliscode-test's iterator, `forEach` and spliterator contracts on it.
- The builders' `synchronize()` apply `Collections.synchronizedCollection` and `synchronizedList`.
- `series` (Built, #20; [concurrent-series.md](concurrent-series.md)): `ConcurrentSeries<K, V>`, a `Series` and a `ConcurrentNavigableMap`, with atomic compound operations (`putIfAbsent`, `compute`, `merge` and the rest, and `putAll`, `replaceAll` and `clear`), weakly consistent iterators and views that never throw `ConcurrentModificationException`, entries that are immutable snapshots, positional methods each atomic against one state of the series, `snapshot()` for reading by position while others write, and `java.util.concurrent`'s memory-consistency guarantee. Two implementations: `CopyOnWriteSeries` publishes immutable states through a `volatile` reference, readers taking no lock and writers a `ReentrantLock`, appending in place in spare capacity and copying the arrays on any other change; `ReadWriteLockedSeries` holds a `SegmentedArraySeries` behind a `ReentrantReadWriteLock`, its iterators finding each next point by key under the read lock. A function given to a compound operation runs under the write lock, at most once, and a write to the series from inside it throws `IllegalStateException`.
- `map` (Built, #37; [int-object-map.md](int-object-map.md)): `ConcurrentIntObjectMap<V>`, an `IntObjectMap` and a `ConcurrentMap<Integer, V>`, with `java.util.concurrent`'s memory-consistency guarantee and weakly consistent iteration. `ConcurrentIntObjectArrayMap` holds one slot per key of a range fixed at construction, read with an acquire load and written with one atomic `VarHandle` operation (`getAndSet`, `compareAndExchange`, `compareAndSet`): no lock, reads wait-free, writes lock-free, and no allocation after construction in its primitive methods.
- `core.util.Initializer` (Built, #13) computes its value at most once, on the first `get()` that succeeds, by double-checked locking: a `volatile` field read without the lock, and the supplier called inside a `synchronized` block on a private lock object, so that the value is safely published and threads that call `get()` at once wait for one call of the supplier and see one value. What the supplier throws propagates unwrapped and nothing is kept, so the next `get()` tries again; a `null` result is refused with `NullPointerException`, and a supplier that calls `get()` on its own initializer with `IllegalStateException`. Until #13 it was built on Commons Lang's `AtomicSafeInitializer` and wrapped what the supplier threw, `Error`s included, in a `RuntimeException`.

No other main code synchronizes, locks, uses a concurrent collection or uses `volatile`; `ConcurrentIntObjectArrayMap` (#37) uses `VarHandle` access modes and an `AtomicInteger` instead.

## 6. Nullness

Built (#1; from soliscode/soliscode-quant#5). Every main package is `@NullMarked` (JSpecify), and `@Nullable`, as a type annotation, marks what may be null: 160 uses in 32 main files on 2026-11-09 (#19), most of them not-found results (`SortedList.lower`, `Series.valueAsOf` and `floorEntry`, `TypedMap`'s lookups, `IteratorOps.getFirst`). No type's type parameter is declared nullable (`E extends @Nullable Object`); one private method's is, `CopyOnWriteSeries.write`'s (#56). NullAway checks the main code of both modules at ERROR, since parent 0.1.19 (#57) in its JSpecify mode, which also checks `@Nullable` on type arguments and array contents (the code fixed in #56). Test code is not checked, and its packages are not marked. Main code has nine suppressions of `NullAway`: `FilteredIteratorView.next()` (#8), and the four series storages' reads of `K` and `V`, whose slots in use are never `null` (#60; java-conventions.md, "Suppressions"). `SortedArrayList`, the series and the `view.nulls` views refuse null elements; the other collections follow what they wrap.

## 7. Build

Built (#1). The parent holds the build: every third-party version, Java 25, the enforcer, the licence gate, Checkstyle, Javadoc, ErrorProne and NullAway, the coverage check and the flatten plugin. Built (#34), from soliscode-parent 0.1.9: the architecture gate (eight ArchUnit rules on each module's main classes, among them no package cycles, section 3.1), Checkstyle's limits on a method's complexity and length, and a second coverage rule, on each method's missed complexity. This project adds the root POM (the modules, `revision`, the `dependencyManagement` of section 2), `.mvn/jvm.config`, an empty `.errorprone` in each module, and each module's `jacoco.minimum.coverage`; and, built by #44, each module's `automatic.module.name` and the root's `pluginManagement` of `maven-jar-plugin` (the manifest entry) (build-and-test.md, "What this project adds"; the root's own `legacyMode` for `maven-javadoc-plugin`, from #44, was removed by #57, the parent setting it since 0.1.18). Every gate passes in both modules. [build-and-test.md](../reference/build-and-test.md) says what runs and how; from 1.0.0, releases are deployed to Maven Central by hand (#61, [maven-central.md](../reference/maven-central.md); 0.1.1 to 0.1.7 were installed locally only; [RELEASES.md](../../../RELEASES.md)).
