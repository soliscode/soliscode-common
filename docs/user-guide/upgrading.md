# Upgrading

For the full list of changes in each release, see [RELEASES.md](../../RELEASES.md). This page covers only what you must do. A change in behaviour that needs nothing of you (a fault fixed, a method that now answers where it threw) is in `RELEASES.md` alone.

## Moving to a new release

1. Change the `<version>` of `com.soliscode:common-collection` (or `common-core`) in your POM. Maven downloads the new release from Maven Central ([Installation](getting-started/installation.md)).
2. If the section below for a release names a version of the SolisCode parent that it needs, and your project builds on the parent, move yours to it.
3. Read the section below for each release between yours and the new one, and make the changes it lists.
4. Build, and fix each use of a deprecated class or member that the compiler reports.

## Upgrading to 1.0.0 from 0.1.7

**Summary:** 1.0.0 is the first release on Maven Central. The coordinates are unchanged, `com.soliscode:common-core` and `com.soliscode:common-collection`. Each jar is an explicit module that exports only its public API, so code that names a view's class, or reflects on one, changes ([below](#only-the-exported-packages-are-api)). `Preconditions` has a form of each check that takes the argument's name (#59), and the forms without one are removed (#63), so a call to one no longer compiles, but for a two-argument `notNull(a, b)` whose `b` is a `String` or the `null` literal, which compiles and checks only `a` ([below](#preconditions-names-the-argument)).

### Where the libraries come from

- **From Maven Central.** Set the `<version>` to `1.0.0`. Drop whatever installed 0.1.7 into your local Maven repository, such as a build from its tag: Maven downloads 1.0.0. Releases 0.1.1 to 0.1.7 were never deployed, so a 0.1.N version still resolves only where you installed it.
- **The SolisCode parent.** 1.0.0 is built on `com.soliscode:soliscode-parent` 1.1.0, which Maven also downloads from Central. Your project need do nothing about it, whatever parent it builds on: the libraries bring only JSpecify 1.0.1, which the parent manages at that version in each of its releases from 0.1.2 to 1.1.0 ([Installation](getting-started/installation.md#if-your-project-builds-on-the-soliscode-parent)).
- **Versioning.** From 1.0.0, versions follow semantic versioning ([Version support](#version-support)).

### Only the exported packages are API

Each jar is now an explicit module, under the name it had (`com.soliscode.common.core`, `com.soliscode.common.collection`), exporting only its public API.
- **If your code names a view's class**, such as `FilteredListView`, `PreventNullsList` or `UnmodifiableSortedListView`, from the packages under `com.soliscode.common.collection.view`: hold the view by its interface (`List`, `Set`, `SortedList`), and make it with `Views`. Three views that had no factory have one: `new IterableAsCollection<>(it)` becomes `Views.asCollection(it)`, `new FilteredSequencedMapView<>(map, k, v)` becomes `Views.filteredSequencedMap(map, k, v)`, and `new SynchronizedIterableView<>(it[, mutex])` becomes `Views.synchronizedIterable(it[, mutex])`. On the module path those packages no longer compile; on the class path they still do, but are no longer API.
- **`Views.unmodifiableSortedList` returns `SortedList`**: assign its result to a `SortedList`, and recompile, since the method's signature changed.
- **`ReverseSortedListView` is no longer public**: replace `new ReverseSortedListView<>(list)` with `Views.reverseSortedList(list)` or `ListOps.reverseSortedList(list)`, which build the same view, and refuse a `null` list by name.
- **If you reflect on a view's class** (`view.getClass().getMethod(...)`, as some expression languages and serializers do), look the method up through the interface instead (`SortedList.class.getMethod(...)`). On the module path, and for the reverse view of a sorted list on the class path too, a method found through the view's class cannot be invoked.
- **On the module path**, `requires com.soliscode.common.collection;` works as before, and reads `common-core` and, where it is resolved, JSpecify.
- **Javadoc links:** the site documents the two modules, so a page's address has the module's name after the version (`latest/com.soliscode.common.collection/com/soliscode/...`).

### `Preconditions` names the argument

The forms without a name are removed, so a call to one no longer compiles. Replace each with the named form, which takes the argument's value and then its name:

| Removed | Use instead |
|---|---|
| `notNull(Object...)` | `notNull(value, name)`, once for each argument |
| `notNegative(int)`, `notNegative(double)` | `notNegative(value, name)` |
| `isValid(double...)` | `isValid(value, name)`, once for each argument |
| `notEmpty(Collection)` | `notEmpty(collection, name)` |
| `nonEmptyDateRange(LocalDate, LocalDate)` | `nonEmptyDateRange(start, startName, end, endName)` |
| `lessThan`, `lessThanOrEqual`, `greaterThan`, `greaterThanOrEqual` `(double, double)` | The same method, `(x, xName, y, yName)`, or `(x, xName, bound)` for a constant bound |

- Check each argument with its own call. `notNull(a, b, c)` and `isValid(x, y)` become one call for each argument.
- If you passed an array to `notNull(Object...)` or `isValid(double...)`, they checked each element, and a call to them with one array no longer compiles. `notNull(values, "values")` checks only the array, not its elements, so check the elements with a loop: `for (int i = 0; i < values.length; i++) { Preconditions.notNull(values[i], "values[" + i + "]"); }`, and the same with `isValid` for a `double[]`.
- The named `notNegative(double, String)` and the named comparisons refuse NaN, which the removed forms let pass. Check that no caller relies on a NaN passing.
- A two-argument `notNull(a, b)` whose `b` is a `String`, or the `null` literal, still compiles, as the named form: it checks `a` and no longer checks `b`, so `notNull(a, null)`, which threw, now returns. Make it two calls, `notNull(a, "a")` and `notNull(b, "b")`. Search for `notNull(` to find these, as the compiler does not.
- The messages change: they name the argument and give the value (`n must be 0 or more: -1`, was `value: -1 cannot be negative`). Code that matched a message needs the new one ([error reference](reference/errors.md#illegalargumentexception-from-preconditions)).

```diff
- Preconditions.notNull(marketArg, calendarArg);
- Preconditions.lessThanOrEqual(partial, remaining);
+ this.market = Preconditions.notNull(marketArg, "market");
+ this.calendar = Preconditions.notNull(calendarArg, "calendar");
+ Preconditions.lessThanOrEqual(partial, "partial", remaining, "remaining");
```

## Upgrading to 0.1.7 from 0.1.6

**Summary:** a `SortedArrayList`'s iterators and views by index are fail-fast, its views by value follow the list, and `set` through a view refuses an element outside it (#53). A sorted list's list iterators refuse `set` and `add` (#55).

### Breaking changes

#### A `SortedArrayList`'s iterators throw `ConcurrentModificationException` after the list changes other than through them

**What changed:** an iterator of the list, or of a view, used after an element was added to or removed from the list other than through it, throws `ConcurrentModificationException`, as `ArrayList`'s does. It used to go on, skipping or repeating elements. As on an `ArrayList`, this is best effort: a loop that removes the second-to-last element can end without an exception, so don't rely on it to find such a loop.
**Why:** the list counts its changes, so that its views can follow it.
**What you do:** remove through the iterator, or with `removeIf`.

```diff
- for (Integer price : prices) { if (price < 0) prices.remove(price); }
+ prices.removeIf(price -> price < 0);
```

#### A view by index throws `ConcurrentModificationException` after the list changes other than through it

**What changed:** `subList(int, int)`, and a view made from it, throws once the list has changed other than through it. It used to show the elements now at its old indexes. Views by value now follow the list instead.
**What you do:** make the view again after the change, or take a view by value.

```diff
- SortedList<Integer> top = scores.subList(0, 3);
- scores.add(95);  // top no longer what it was
+ scores.add(95);
+ SortedList<Integer> top = scores.subList(0, 3);
```

#### `set` through a view refuses an element outside it

**What changed:** `set` through a view of a sorted list throws `IllegalArgumentException` for an element outside the view's range, as `add` through it does. It used to put the element in the list, outside the view.
**What you do:** set it on the list itself, or remove it from the view and add the new element to the list.

```diff
- view.set(i, outside);
+ list.remove(view.get(i));
+ list.add(outside);
```

#### A view read by several threads needs an exclusive lock

**What changed:** reading a view of a `SortedArrayList` after the list changed brings the view up to date, which is a write. Threads that share a view under a read lock, which was enough when a view kept fixed indexes, can now race, and an iterator can throw `ConcurrentModificationException`.
**What you do:** read a shared view under an exclusive lock, such as the write lock of a `ReentrantReadWriteLock`, or wrap the list with `Views.synchronizedSortedList`, whose views share its lock: keep the wrapper, change the list only through it, and iterate a view while holding the wrapper's lock, as [Make a sorted list read-only or synchronized](how-to/make-a-sorted-list-read-only-or-synchronized.md) shows.

#### `ListCursor.subList` and `MappedListCursor.subList` return a new sub-list on each call

**What changed:** called twice for the same range, they used to return the same object; they now return an equal one.
**What you do:** compare the results with `equals`, not `==`.

#### A sorted list's list iterators refuse `set` and `add`

**What changed:** `set` and `add` through `listIterator(int)` of a sorted list or any of its views, and through `descendingList()`'s or `reversed()`'s `listIterator()`, throw `UnsupportedOperationException`. They used to move the element to where it belongs, which left the iterator in the wrong place. `listIterator()` of the list and its views already refused them; `remove` still works.
**Why:** an iterator cannot store an element at its position and keep the list sorted, unless the element happens to fit there, and allowing only those lets an algorithm that sets every element fail part-way with elements lost.
**What you do:** replace or add through the list, not the iterator. `set(int, E)` and `add(E)` put the element where it belongs.

```diff
- ListIterator<Integer> it = prices.listIterator(i);
- it.next();
- it.set(price);
+ prices.set(i, price);
```

The JDK algorithms that set through a list iterator now throw on `descendingList()`, and on `reversed()` or `descendingList()` of a view, with the list unchanged: `Collections.reverse`, `shuffle`, `fill` and `replaceAll(list, old, new)` on large lists, and `Collections.copy` into one; and `Collections.copy` into `SortedArrayList.reversed()` from a source that is not `RandomAccess`. So do `replaceAll` and `sort` on a `Views.filteredList` over one of these lists. They used to move elements and could leave the list with one lost and another duplicated. A sorted list has one order, so reversing or shuffling it in place is not possible; copy it into an `ArrayList` first.

## Upgrading to 0.1.5 from 0.1.4

**Summary:** nothing breaks on the class path. Each jar now has a stable module name, `com.soliscode.common.core` and `com.soliscode.common.collection`, where `jar --describe-module` derived `common.core` and `common.collection` from the file names.

### What you do

If your code is a module that `requires common.core` or `requires common.collection`, change it to the new names:

```diff
- requires common.collection;
+ requires com.soliscode.common.collection;
```

On the class path there is nothing to do.

## Upgrading to 0.1.4 from 0.1.3

**Summary:** two classes move package, three interfaces change a signature, and a typed tree map keeps apart keys it used to merge.

### Breaking changes

#### `ReverseSortedListView` and `SortedListProxy` move to `com.soliscode.common.collection.list`

**What changed:** they were in `com.soliscode.common.collection.view.reversed` and `com.soliscode.common.collection.proxy`.
**Why:** in their old packages each made a package cycle with `collection.list`, which the SolisCode build refuses.
**What you do:** change the imports. Code that reaches them through `Views.reverseSortedList` or `SortedList.descendingList()` needs nothing.

```diff
- import com.soliscode.common.collection.view.reversed.ReverseSortedListView;
- import com.soliscode.common.collection.proxy.SortedListProxy;
+ import com.soliscode.common.collection.list.ReverseSortedListView;
+ import com.soliscode.common.collection.list.SortedListProxy;
```

#### `BidirectionalMap.computeKeyIfAbsent` takes a function from value to key

**What changed:** it took a `Function<? super K, ? extends V>`; it takes a `Function<? super V, ? extends K>`.
**Why:** it computes a key for a value, so its function maps a value to a key, as `Map.computeIfAbsent` maps a key to a value.
**What you do:** in an implementation of `BidirectionalMap`, change the parameter's type; at a call, change the lambda to take a value and return a key.

```diff
- map.computeKeyIfAbsent(value, (K key) -> ...);
+ map.computeKeyIfAbsent(value, (V v) -> keyFor(v));
```

#### `MultiMap.Entry.comparingByKey()` compares `MultiMap.Entry`s, and `comparingByValue()` is removed

**What changed:** `comparingByKey()` returned a `Comparator<Map.Entry<K, V>>`, which cannot sort `MultiMap.Entry`s; it returns a `Comparator<MultiMap.Entry<K, V>>`. `comparingByKey(Comparator)` is new. `comparingByValue()` is gone: an entry has a collection of values, with no natural order.
**Why:** the old comparators could not be used on the entries they belonged to.
**What you do:** sort `MultiMap.Entry`s with `comparingByKey()`, and replace a `comparingByValue()` with a comparator of your own on `getValues()`.

```diff
- entries.sort(MultiMap.Entry.comparingByValue());
+ entries.sort(Comparator.comparingInt(e -> e.getValues().size()));
```

#### `TypedMap.putAll` takes any `TypedMap`

**What changed:** it took a `TypedHashMap<K>`; it takes a `TypedMap<K>`.
**Why:** so that a `TypedTreeMap`, or a view, can be copied.
**What you do:** recompile: calls still compile, but the method's descriptor changed. An implementation of `TypedMap` that does not extend `AbstractTypedMap` changes its signature.

```diff
- public void putAll(TypedHashMap<K> other)
+ public void putAll(TypedMap<K> other)
```

#### A `TypedTreeMap` keeps apart keys that differ only in their value class

**What changed:** `TypedKey.of("a", Integer.class)` and `TypedKey.of("a", String.class)` were one key of a `TypedTreeMap`; they are two, as in a `TypedHashMap`. A lookup now finds a value only with a typed key of the same value class: a `TypedKey.of("a", Object.class)` no longer finds a `String` stored under `TypedKey.of("a", String.class)`.
**Why:** the tree ordered typed keys by their key alone, so the second `put` replaced the first's value and then threw `ClassCastException`.
**What you do:** look a value up with a key of its own value class.

```diff
- Object v = map.get(TypedKey.of("a", Object.class));
+ String v = map.get(TypedKey.of("a", String.class));
```

#### A mapped collection with an inverse mapping removes through the iterator

**What changed:** `Views.mappedCollection(c, mapper, unmapper)`'s `remove` and `removeAll` go through the underlying collection's iterator. Over a collection whose iterator refuses `remove` though its own `remove` works, such as a `CopyOnWriteArrayList`, they now throw `UnsupportedOperationException`, where they worked.
**Why:** the view now works without an inverse mapping too, and removes the elements whose mapping matches, which only the iterator can find.
**What you do:** over such a collection, remove from the collection itself. For `remove`, the first element whose mapping matches; for `removeAll`, every such element, with `removeIf`.

```diff
- view.remove(mapped);
+ cowList.stream().filter(e -> mapper.apply(e).equals(mapped)).findFirst().ifPresent(cowList::remove);
```

## Upgrading to 0.1.3 from 0.1.2

**Summary:** `Series` is redesigned as a `NavigableMap`, and its classes are replaced; a few views return the type their names promise; `SegmentedArray` and `ArrayOps.fill` work as documented; a sorted sub-list refuses an element outside its range; `Initializer` no longer wraps what its supplier throws; and `common-core` no longer brings Apache Commons Lang.

### Breaking changes

#### `Series` is a `NavigableMap`, and the series classes are replaced

**What changed:** `Series<K, V>` is a `java.util.NavigableMap<K, V>`, one point per key, with points as `Map.Entry`. `ArraySeries`, `DateSeries`, `AbstractListSeries`, `Series.Point` and `proxy.SeriesProxy` are removed; the implementations are `ParallelArraySeries` and `SegmentedArraySeries`.
**Why:** so that a series is a map in every respect, with the JDK's names and behaviour, and adds only what a map lacks: the as-of lookup and the positional reads.
**What you do:** for each use, make the change in this table. [RELEASES.md](../../RELEASES.md), under 0.1.3, has the full list.

| Before | After |
|---|---|
| `new ArraySeries<K, V>()`, `new DateSeries<T>()` | `new ParallelArraySeries<K, V>()`, `new ParallelArraySeries<LocalDate, T>()` |
| `add(key, value)` | `put(key, value)`, which replaces the value of a key already present |
| `get(key)`, the value as of the key | `valueAsOf(key)`; `get(key)` is now `Map.get`, an exact match |
| `get(index).getKey()`, `get(index).getValue()`, `getKey(i)`, `getValue(i)` | `keyAt(index)`, `valueAt(index)` |
| `headSeries(k)` (the keys from `k`), `tailSeries(k)` (the keys before `k`) | `tailMap(k)`, `headMap(k)` |
| `subSeries(fromKey, toKey)` | `subMap(fromKey, toKey)` |
| `keys()`, `keyComparator()` | `navigableKeySet()`, `comparator()` (`null` for natural ordering) |
| `values()`, a `List` | `values()`, a `Collection`: copy it, `new ArrayList<>(series.values())`, where a `List` is needed |
| `lowerPoint`, `floorPoint`, `ceilingPoint`, `higherPoint` | `lowerEntry`, `floorEntry`, `ceilingEntry`, `higherEntry` |
| `lowerKeyIndex`, `floorKeyIndex`, `ceilingKeyIndex`, `higherKeyIndex` | `lowerIndex`, `floorIndex`, `ceilingIndex`, `higherIndex` |
| `removeKey(key)`, `removeKeys(keys)`, `retainKeys(keys)` | `remove(key)`, `keySet().removeAll(keys)`, `keySet().retainAll(keys)` |

```diff
- Double rate = series.get(date);
+ Double rate = series.valueAsOf(date);
```

> **Note:** on a series with `Integer` keys, an old `subSeries(fromKey, toKey)` still compiles, as the new `subSeries(fromIndex, toIndex)`, by position. Change it to `subMap(fromKey, toKey)`.

#### `Views.filteredList`, `filteredSet` and `filteredSequencedCollection` return the type their names promise

**What changed:** they returned `Collection<E>`; they return `List<E>`, `Set<E>` and `SequencedCollection<E>`.
**Why:** a filtered list should be usable as a list.
**What you do:** recompile. Source that assigns the result to a `Collection` still compiles.

```diff
- Collection<Trade> open = Views.filteredList(trades, Trade::isOpen);
+ List<Trade> open = Views.filteredList(trades, Trade::isOpen);
```

#### A filtered view's `addAll` refuses the whole call if any element fails the filter

**What changed:** it added the elements that satisfy the filter and dropped the others; it throws `IllegalArgumentException` and adds nothing.
**Why:** dropping elements silently hid a mistake.
**What you do:** filter the collection before you add it, if it may hold elements the view refuses.

```diff
- view.addAll(candidates);
+ view.addAll(candidates.stream().filter(filter).toList());
```

#### `SegmentedArray.get` and `set` are `@Nullable`

**What changed:** the class works now, at the length asked for; an element never set reads `null`, so `get` returns `@Nullable E`, and `set` takes and returns `@Nullable E`. The constructor refuses a segment length below 1 and a negative length.
**Why:** before, its segments were never allocated, and `get` and `set` threw on any index.
**What you do:** handle the `null` where a nullness checker (NullAway, Kotlin) reports it.

```diff
- String s = array.get(i);
+ String s = Objects.requireNonNullElse(array.get(i), "");
```

#### `ArrayOps.fill(array, start, end, value)` fills only `[start, end)`

**What changed:** it ignored `start` and filled from 0. It now refuses a range that is not one of the array with `IndexOutOfBoundsException`.
**Why:** it did not do what it said.
**What you do:** if you relied on it filling from 0, pass 0.

```diff
- ArrayOps.fill(array, start, end, value);   // filled [0, end)
+ ArrayOps.fill(array, 0, end, value);
```

#### `SortedArrayList` refuses `null`, whatever its comparator

**What changed:** `add`, `set` and `addAll` refuse a `null` element with `NullPointerException`, and so do the constructors from a collection. A list ordered by a comparator that orders `null` (`Compare.naturalOrderNullsFirst()`, `Comparator.nullsLast(...)`) used to store it.
**Why:** a `null` in the list made later insertions throw from inside the comparator, or was refused only by accident.
**What you do:** keep the nulls out of the list, or hold an `Optional` or a marker value in their place.

```diff
- list.add(maybeNull);
+ if (maybeNull != null) list.add(maybeNull);
```

#### A sorted sub-list refuses an element outside its range

**What changed:** adding through a sub-list or element view of a `SortedArrayList` an element outside the view's range throws `IllegalArgumentException`; before, the element went to its place in the list, outside the view.
**Why:** a view held to its bounds is what `SortedList` documents, and what `TreeSet.subSet` does.
**What you do:** add such an element to the list itself.

```diff
- list.headList(30).add(30);
+ list.add(30);
```

#### `Initializer` no longer wraps what its supplier throws

**What changed:** what the supplier throws propagates unchanged, no longer wrapped in a `RuntimeException`. A `null` supplier, or a `null` result, is refused with `NullPointerException`.
**Why:** an `Error` should stay an `Error`, and the cause should not be hidden.
**What you do:** catch the supplier's own exception, not a `RuntimeException` around it. A `Supplier` throws no checked exception, so a supplier that wraps one (in an `UncheckedIOException`, say) now hands you that wrapper itself.

```diff
- catch (RuntimeException e) { handle(e.getCause().getCause()); }
+ catch (UncheckedIOException e) { handle(e.getCause()); }   // as the supplier throws it
```

#### `common-core` no longer depends on Apache Commons Lang

**What changed:** `org.apache.commons:commons-lang3` no longer comes with `common-core` or `common-collection`.
**Why:** the libraries need nothing from it.
**What you do:** if your code uses Commons Lang, declare it yourself.

```diff
+ <dependency>
+   <groupId>org.apache.commons</groupId>
+   <artifactId>commons-lang3</artifactId>
+   <version>3.21.0</version>
+ </dependency>
```

## Upgrading to 0.1.2 from 0.1.1

**Summary:** nothing breaks. `LockedIterableView`'s iterator works, and `Views.lockedIterable` is new.

## Upgrading to 0.1.1 from soliscode-quant

**Summary:** the libraries are renamed, and moved out of soliscode-quant.

### Breaking changes

#### New coordinates and packages

**What changed:** `com.soliscode:quant-core` is `com.soliscode:common-core`, and `com.soliscode:quant-collection` is `com.soliscode:common-collection`. The packages `com.soliscode.quant.core.*` are `com.soliscode.common.core.*`, and `com.soliscode.quant.collection.*` are `com.soliscode.common.collection.*`. The class names are unchanged.
**Why:** so that soliscode-quant and other projects can use them (soliscode/soliscode-quant#6).
**What you do:** change the dependencies and the imports, and nothing else.

```diff
- import com.soliscode.quant.collection.list.SortedArrayList;
+ import com.soliscode.common.collection.list.SortedArrayList;
```

#### Java 25, and JSpecify in place of the JetBrains annotations

**What changed:** the class files are Java 25's. `org.jetbrains:annotations` is no longer a dependency; `org.jspecify:jspecify` 1.0.1 is, and every package is `@NullMarked`.
**Why:** the SolisCode libraries build on Java 25, and JSpecify is the nullness standard their checkers read.
**What you do:** build and run on Java 25. If your code uses the JetBrains annotations, declare them yourself.

```diff
- <maven.compiler.release>23</maven.compiler.release>
+ <maven.compiler.release>25</maven.compiler.release>
```

## Deprecations

Nothing is deprecated in 1.0.0. The forms of `Preconditions`' checks without a name, deprecated on the way to 1.0.0 (#59) but never in a release, are removed in it ([above](#preconditions-names-the-argument)).

## Version support

From 1.0.0, versions follow [semantic versioning](https://semver.org/), `MAJOR.MINOR.PATCH`: a release that breaks the public API moves to the next major version (2.0.0), one that adds to it without breaking it to the next minor version (1.1.0), and one with fixes alone to the next patch (1.0.1). Before 1.0.0, versions were `0.1.N`, and any release could change the public API. Only the newest release gets fixes: a fault is fixed in the next release, not in an older one.

## See also

- [API reference](reference/api.md#stability-and-versioning)
- [Installation](getting-started/installation.md)
