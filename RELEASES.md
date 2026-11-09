# SolisCode Common releases

## The version scheme

- `main` is `0.1-SNAPSHOT`.
- A release is `0.1.N`: one past the highest `v0.1.*` tag, starting at `0.1.1`. It is tagged `v0.1.N`.
- A release is installed into the local Maven repository (`~/.m2`) as `com.soliscode:<module>:0.1.N`, with the modules `common-core` and `common-collection`, and the root POM `com.soliscode:soliscode-common:0.1.N` they inherit from.
- Releases are local. Nothing is deployed to a remote repository, and tags are pushed only when the user asks.
- A release is made only when the user runs `/release`, or a task's acceptance list asks for one, never on a merge (the `release` skill).
- Until 0.1.1, public API may be broken where a task calls for it, and each break is recorded under `## Unreleased`.

Built (#1): the POM's version is `${revision}`, `0.1-SNAPSHOT` unless a release sets it, and the flatten plugin installs each POM with the version resolved. `scripts/release/release.sh` makes and records a release; it needs a green full verify recorded by `scripts/verify.sh` for the tree it releases ([build-and-test.md](docs/design/reference/build-and-test.md), "Releases").

## Entry format

Each release gets an entry, newest first, written by `release.sh`:

```markdown
## 0.1.N — YYYY-MM-DD

Commit `<hash>`. Full verify: Tests run: <n>, Failures: 0, Errors: 0.

Install coordinates: `com.soliscode:<module>:0.1.N`, for `common-core` and `common-collection`.

### Changes
- **<What a user of the libraries sees, in one sentence> (T-####).** <Detail: the types and methods, the old and new behaviour.>
```

As a task merges, it adds what a user of the libraries will see differently under `## Unreleased`, below. That covers new or changed public API, a changed result, a removed or deprecated type, and a new dependency. At a release, the `release` skill writes the release's changes to a file, as bullets without a heading, starting from those under `## Unreleased`, and `release.sh --changes <file>` puts the release's entry, made from that file, in place of the contents of `## Unreleased`, and leaves an empty `## Unreleased` above it for the next tasks.

The entries below that name a soliscode-quant task (`soliscode-quant T-0002`) come from soliscode-quant's `## Unreleased`, as of its commit `4b76c3a`, where these libraries were `quant-core` and `quant-collection`. They are written with the new names.

## Unreleased

- **The reversed view of a sorted list (`descendingList()`, `Views.reverseSortedList`) gives indexes and ranges in its own order (T-0025).** On `[10, 20, 30]` reversed (`[30, 20, 10]`): `lowerIndex`, `floorIndex`, `ceilingIndex` and `higherIndex` gave indexes into the forward list (`lowerIndex(20)` gave 2, not 0, and `lowerIndex(30)` gave 3, not -1); they now give indexes into the view, with -1 or `size()` where there is no such element, and agree with `lower`, `floor`, `ceiling` and `higher`. `search` gave the wrong insertion point for an absent value (`search(25)` gave -1, not -2); it now gives the view's. `subList(int, int)` returned a forward sub-list one place off (`subList(0, 2)` on `[40, 30, 20, 10]` gave `[20, 30]`, not `[40, 30]`); it now returns a reversed view of those indexes. `subList(E, E)` and `subList(E, boolean, E, boolean)` threw `IllegalArgumentException` for most ranges in the view's order and gave an empty list or threw `IndexOutOfBoundsException` for the rest, and `headList` and `tailList` gave wrong ranges or threw; they now return the range their bounds name in the view's order, present, absent or past either end, and `subList` throws `IllegalArgumentException` only when `from` comes after `to` in that order. A sub-list's `subList(int, int)` threw `ArrayIndexOutOfBoundsException` for an empty range at the sub-list's end and checked its end against the parent's indexes (`subList(1, 4).subList(3, 3)` threw); it now checks the range against the sub-list, throwing `IndexOutOfBoundsException` as `List.subList` documents, so the range views of a reversed view over a sub-list work too.
- **`SortedArrayList`'s `indexOf`, `lastIndexOf`, range views by element and sub-list removals give the right answers (T-0015).** On `[10, 20, 30, 40, 50]`: `indexOf(e)` threw `IndexOutOfBoundsException` for the first element and gave a later index than the first for a duplicate (`indexOf(20)` on `[10, 20, 20, 20, 30]` gave 2); it and `lastIndexOf` now give the first and last index of an element the list's comparator ranks equal to the argument, the match `contains` and `remove(Object)` use, or `-1`. `ArraySeries` and `DateSeries` inherit them: on a series, `indexOf(point)` and `lastIndexOf(point)` find the point with that key, whatever its value, and `indexOf(point)` no longer throws for the first point. `subList(E, boolean, E, boolean)` and `subList(E, E)` threw `IllegalArgumentException` whenever `to` was after `from`, and started at index 0 or below; they now return the range their bounds name, present, absent or past either end, an empty one for equal bounds not both inclusive, and throw `IllegalArgumentException` only when `from` is greater than `to`. A sub-list's `remove(int)` removed the list's element at `index - fromIndex` (`subList(1, 4).remove(1)` removed 10, not 30), threw `IndexOutOfBoundsException` when that was negative, and after removing index 0 moved the sub-list's start instead of its end; it now removes that index of the sub-list. A sub-list's `remove(Object)` looked the element up in the whole list, so it missed one inside the sub-list when an equal one came before it, and its size did not shrink after `remove(Object)` or `clear()`; both now act only within the sub-list, finding the element as the list's own `remove(Object)` does, and shrink it.
- **`ListOps`' neighbour searches return the right index, and `SortedArrayList` finds its first element (T-0005).** `binaryLowerIndexSearch`, `binaryFloorIndexSearch`, `binaryCeilingIndexSearch` and `binaryHigherIndexSearch` were wrong for most keys: on `[10, 20, 30]` an absent 15 gave lower 1, floor 1, ceiling 2 and higher 2 (0, 0, 1 and 1 are right), and a key at index 0 gave floor -1 and higher 0. They now give the index the Javadoc names for every key, treat elements equal under the comparator (not by `equals`) as duplicates, and refuse a `null` key with `NullPointerException("e")` and a range outside the list with `IndexOutOfBoundsException`. `SortedArrayList`'s `lower`, `floor`, `ceiling` and `higher` (and their `…Index` forms) use them, and so do `ArraySeries`' and `DateSeries`' `lowerKey`, `floorKey`, `ceilingKey` and `higherKey` (and their `…Point` and `…KeyIndex` forms), whose results change with them. `SortedArrayList.contains` and `remove(Object)` missed the element at index 0 (`contains` said `false`, `remove` left it); they now find it. `SortedArrayList.headList` and `tailList` took their bounds from the old results and would have broken with the fix; they now take the ceiling and higher indexes, so both forms of each give the right range for a key that is present, absent, before the first element or after the last. Before, `tailList(e, false)` returned the whole list for every key, and `tailList(e)` did too but threw `IndexOutOfBoundsException` for the first element; `headList(e)` was wrong for a key in the list (`headList(30)` on `[10, 20, 30, 40, 50]` gave `[10]`, and `headList(10)` threw); and `headList(e, true)` was wrong for the first element and for an absent key, and threw for a key after the last.
- **`SortedArrayList` stays sorted when an element does not go at the end (T-0014).** `add(E)`, `add(int, E)` with an index where the element does not belong, and `set(int, E)` that moves an element put it one place past where it belongs, so the list stopped being sorted (`add(25)` on `[10, 20, 30, 40, 50]` gave `[10, 20, 30, 25, 40, 50]`), and an element that belonged at the end, given a wrong index, threw `IndexOutOfBoundsException`. They now insert it where it belongs. `ArraySeries` and `DateSeries` store their points in a `SortedArrayList`, so a series built with its keys out of order is now in key order. The Javadoc no longer says `add` runs in logarithmic time: it finds the position in logarithmic time but moves the elements after it, as `ArrayList` does.
- **`common-core` no longer depends on Apache Commons Lang (T-0013).** Users no longer get `org.apache.commons:commons-lang3` through `common-core` or `common-collection`; a project that uses Commons Lang itself declares it. JSpecify is the libraries' only outside dependency.
- **`Initializer` is built on the JDK, and its failures change (T-0013).** It still computes its value at most once and publishes it safely to every thread. Changed:
  - what the supplier throws propagates unchanged: it is no longer wrapped in a `RuntimeException`, so an `Error` stays an `Error` and `getCause()` no longer gives the original. Nothing is kept, and the next `get()` calls the supplier again, as before;
  - a `null` supplier is refused with `NullPointerException("supplier")`, and a `null` result with `NullPointerException` (it was kept and returned), after which the next `get()` tries again;
  - a supplier that calls `get()` on its own initializer gets `IllegalStateException`;
  - threads that call `get()` while the value is computed block on a lock, instead of polling every millisecond.

## 0.1.2 — 2026-11-08

Commit `b951153`. Full verify: Tests run: 216, Failures: 0, Errors: 0.

Install coordinates: `com.soliscode:<module>:0.1.2`, for `common-core` and `common-collection`.

### Changes
- **`LockedIterableView`'s iterator works, and its spliterator stays locked when split (T-0002).** The iterator's `next()` and `forEachRemaining()` threw `IllegalMonitorStateException` on every call, from unlocking a read lock they had not taken; they now hold the read lock during the call. The spliterator's `trySplit()` returned the underlying spliterator's split-off part unlocked; it now holds the read lock and returns a locked spliterator (or `null`). A `null` iterable or lock is refused with a `NullPointerException` naming it.
- **New: `Views.lockedIterable(Iterable)` and `Views.lockedIterable(Iterable, ReadWriteLock)` (T-0002).** They return a `LockedIterableView` of the iterable, with a new `ReentrantReadWriteLock` or the lock given.

## 0.1.1 — 2026-11-08

Commit `daaaed5`. Full verify: Tests run: 181, Failures: 0, Errors: 0.

Install coordinates: `com.soliscode:<module>:0.1.1`, for `common-core` and `common-collection`.

### Changes
- **The libraries are renamed, and moved out of soliscode-quant (T-0001).** `com.soliscode:quant-core` is now `com.soliscode:common-core`, and `com.soliscode:quant-collection` is now `com.soliscode:common-collection`, under the root `com.soliscode:soliscode-common` (parent `com.soliscode:soliscode-parent`). The packages `com.soliscode.quant.core.*` are now `com.soliscode.common.core.*`, and `com.soliscode.quant.collection.*` are now `com.soliscode.common.collection.*`; the class names are unchanged. A caller changes its dependencies and imports, and nothing else. The code is that of soliscode-quant at commit `4b76c3a`; its history stays in soliscode-quant (soliscode/soliscode-quant#6).
- **The tests use `com.soliscode:soliscode-test:0.1.1` (T-0001)**, in place of `quant-test`, at test scope only. Neither library depends on it.
- **The libraries came from `org.soliscode` (soliscode-quant's import, commits `ef0ded7` and `7e499bf`).** The packages moved from `org.soliscode.*`. The builder, mutable, proxy and util packages moved from the collection module to `common-core`. `SegmentedList` was removed, because it was unfinished.
- **`Builder.validate()` no longer throws by default (soliscode-quant T-0002).** The default `com.soliscode.common.core.builder.Builder.validate()` now performs no checks and returns `self()`, where it threw `UnsupportedOperationException`. A builder that can check its fields before building should override it.
- **The libraries need Java 25 (soliscode-quant T-0003).** The class files are Java 25's (`maven.compiler.release` 25, was 23), built without `--enable-preview`.
- **`ReverseListView.equals` follows the `List` contract (soliscode-quant T-0004).** A reversed view (`Views.reverseList`, and `ReverseSortedListView`) used to compare equal to the list it reverses, while its hash code was that of the reversed order. It now equals a list with its own elements in its own order, the reverse of the original.
- **Utility and holder classes are `final` (soliscode-quant T-0004).** `SetOps`, `MutableBoolean` and `MutableInteger` are now `final`; they had only private constructors, so no caller could extend them.
- **Constructor and setter parameters are renamed to `<name>Arg` (soliscode-quant T-0004)**, where they had a field's name. Java callers are unaffected; the names show in the Javadoc.
- **JSpecify nullness replaces the JetBrains annotations (soliscode-quant T-0005).** `org.jetbrains:annotations` is no longer a dependency; `org.jspecify:jspecify` 1.0.1 is, at compile scope. Every package is `@NullMarked`, so Kotlin and nullness checkers read unannotated types as non-null. What may be null is `@Nullable`: the not-found results of `SortedList` (`lower`, `floor`, `ceiling`, `higher`), `Series`, `TypedMap` and its navigable and sequenced forms, `BidirectionalMap`'s key lookups, and `IterableOps`, `IteratorOps` and `CollectionOps` (`getFirst`, `getLast`, `findFirst`, `findLast`, `removeFirst`, `pollFirst`).
- **Collection fixes (soliscode-quant T-0005).** The default `Series.get` (used by subseries views and `SeriesProxy`) returns null, as documented, when no point is at or before the key, where it threw `NullPointerException`. `PreventNullsList.listIterator` returned null; it now returns an iterator that refuses null, and `replaceAll` works. `PreventNullsList` equals any list with the same elements, as `List.equals` requires, and `PreventNullsCollection` equals only itself, as `Collections.unmodifiableCollection` does. `TypedNavigableMap.descendingMap` returned null; it returns the map in descending order. `CollectonAsSet.removeAll` removed the argument as one element; it removes each of its elements. Two `SortedArrayList` constructors use the default capacity their Javadoc gives.
- **Removed (soliscode-quant T-0005).** The protected no-argument constructor of `AbstractSeries.Point`, which left the key and value null, and `SegmentedArray.arrayCopy`, which always threw. Neither had callers.
- **A new version of Apache Commons Lang (soliscode-quant T-0003).** `common-core` depends on Commons Lang 3.21.0 (was 3.13.0).
