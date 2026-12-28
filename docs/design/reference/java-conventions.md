# Java conventions

The conventions the code follows, and the rules the gates enforce. Each section says whether the rule is **Built** (a gate enforces it and the code passes), **Partly built** (a gate enforces it but the code does not pass yet, with the task that fixes it), **Designed** (decided, with the task that builds it), or a **habit** of the code with no gate.

Related: [build-and-test.md](build-and-test.md) for how the gates run, [dependency-management.md](dependency-management.md) for versions. The Checkstyle rules are soliscode-parent's: [its build-and-test.md](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/design/reference/build-and-test.md), "Checkstyle", and `soliscode/checkstyle.xml` in soliscode-build-tools is the full list.

## Language level

- Built (#1): Java 25, from the parent (`maven.compiler.release` 25), with no `--enable-preview`: no preview feature is used.
- Records, sealed types, pattern matching, switch expressions, text blocks and unnamed variables may be used. Main code has one record, the private `UnmodifiableIterableView.UnmodifiableIterator`, and three unnamed `catch` parameters (`catch (ClassCastException _)` in `FilteredIterableView` and `FilteredMapView`).
- Built (#1): 4-space indentation, no tabs, lines at most 120 characters, files at most 2,000 lines, no trailing whitespace, a newline at the end of each file, one top-level type per file.
- Built (#1): a type's members are in Checkstyle's `DeclarationOrder`: static fields, then instance fields, each by descending visibility; then constructors, together; then methods. Braces on every `if`, `else`, `for`, `while` and `do`.

## Packages

Built (#1). Every package is under `com.soliscode.common.core` or `com.soliscode.common.collection` (renamed from `com.soliscode.quant.core` and `com.soliscode.quant.collection` by #1; the table is in [architecture.md](../system/architecture.md) section 3). Package names are lowercase. Every main package has a `package-info.java` (21 today) that says what it holds and is `@NullMarked`; a new package gets one. Test packages have none.

## Public API

- Built (#62): public API is every public and protected member of a public type in an **exported package**, the packages each module's `module-info.java` exports ([architecture.md](../system/architecture.md) section 2.1). A public type in an unexported package (the 8 under `collection.view`) is public only so the module's other packages can construct it; it is not API, and a minor or patch release may change or remove it. Its package's `package-info.java` says so, and the Javadoc site on GitHub Pages leaves it out; the Javadoc jar on Maven Central, the gate's output, keeps it. Until #62 there was no `module-info.java`, and every public type in `com.soliscode.common.*` was public API. Built (#44): the jars' module names, `com.soliscode.common.core` and `com.soliscode.common.collection` ([architecture.md](../system/architecture.md) section 1), are public API too: renaming one breaks a dependent's `requires`.
- Until the first release, `0.1.1`, public API may be broken, without asking first, by a task whose acceptance criteria call for the break (the user's decision, soliscode/soliscode-quant#23). A task does not break API outside what it is for. Once `0.1.1` is released, a change that breaks callers is the user's decision; from 1.0.0 it also moves the version to the next major, and new public API to the next minor (semantic versioning, #61, [maven-central.md](maven-central.md), decision 4).
- A change that breaks callers (a type, method or signature removed, renamed or changed, a result that changes) is recorded under `## Unreleased` in [RELEASES.md](../../../RELEASES.md) by the task that makes it. #1's renames of the coordinates and packages are recorded there.
- Built (#62): **no exported signature names a type in an unexported package**: no return, parameter, field, supertype, type bound or thrown type of a public or protected member of an exported type; javac's `-Xlint:exports`, on each module's main compile, fails the build on one. Nor does the Javadoc of an exported type link to one (`[Type]`, `{@link}`, `@see`), which no tool checks: return the `java.util` or `SortedList` interface instead, and say in words what the view does. A new package is exported, or not, by the task that adds it, in `module-info.java` and in architecture.md section 3; exporting an existing package is new API, and hiding one is a break.

## Naming

| Element | Convention |
|---------|------------|
| Types | PascalCase, no `I` prefix, no `Impl` suffix |
| Methods, parameters, locals, fields | camelCase |
| Constants | `UPPER_SNAKE_CASE` |
| Accessors | The code uses JavaBean getters (26 public `getX()` methods in main code, 2026-11-09) beside record-style names where a JDK interface or a proxy sets them (`comparator()`, `ObjectProxy.original()`). New code follows the class and package it is in; a change of accessor style across public API is the user's decision |
| Views | `<Kind><Interface>View`, in `collection.view.<kind>` (`FilteredListView`, `ReverseListView`, `SynchronizedSortedListView`); the null-refusing ones are `PreventNulls<Interface>`. `Views` makes them. A view `collection.list`'s own classes make goes in `collection.list` instead (`ReverseSortedListView`, which `AbstractSortedList.descendingList()` returns; #34), and must not use the `collection.view` package itself (`Views`; `view.reversed`'s `ReverseListView`, which uses nothing in `collection.list`, it may): the package graph has no cycle (architecture.md section 3.1) |
| Proxies | `<Interface>Proxy`, in `collection.proxy` (`ListProxy`, `ListIteratorProxy`), which uses nothing in `collection.list`; a proxy of a `collection.list` interface goes in `collection.list` (`SortedListProxy`; #34) |
| Static operations | `<Subject>Ops`, a `final` class (`ArrayOps`, `CollectionOps`, `IterableOps`, `IteratorOps`, `ListOps`, `SetOps`) |
| Exceptions | `<Subject>Exception`, unchecked. The two there are (`IncompleteBuilderException`, `InvalidBuilderException`) have no `serialVersionUID`; give a new one one |
| Test classes | `*Test`; an abstract base class of tests `Abstract*Test`; a helper that is not a test does not end in `Test` |

Built (#1): Checkstyle `TypeName`, `MethodName`, `ParameterName`, `LocalVariableName`, `MemberName`, `ConstantName`, `HiddenField`. A constructor or setter parameter that would hide a field ends in `Arg` (`this.iterable = Objects.requireNonNull(iterableArg)`), and its `@param` uses that name; an ordinary method parameter or local that would hide one takes a different word. Record components are exempt.

One misspelt public name stays until a task renames it: `view.adapter.CollectonAsSet`.

### Test method names

Built (#1, soliscode/soliscode-parent#2): Checkstyle reports every method annotated `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory` or `@TestTemplate` whose name is not plain camelCase (`^[a-z][a-zA-Z0-9]*$`) as `[TestMethodName]`, in main and test sources; `MethodName` holds in test sources too. The parent's rule puts the readable sentence in `@DisplayName`. No test method has an underscore. On 2026-11-09 (#14), 41 of the 79 test methods (those annotated as tests) have the older `test` prefix, some with a lowercase word after it (`testcontainsKey`); 40 have a `@DisplayName`. No gate checks `@DisplayName`.

## `final`

- Built (#1): parameters of methods, constructors, `catch` clauses and for-each loops are `final` (Checkstyle `FinalParameters`). Abstract and interface method parameters, lambda parameters, unnamed variables and try-with-resources variables are not.
- Built (#1): a class with only private constructors is `final` (`FinalClass`), and a utility class is `final` with `private Foo() { }` (`HideUtilityClassConstructor`). The ten classes with a private no-argument constructor are `final`: the six `*Ops` classes, `Compare`, `Views`, `Preconditions` and `Predicates`.
- Habit, not kept by the imported code: a class is `final` unless it is designed for extension, and then its Javadoc says how. Of main code's 63 public concrete classes, 16 are `final` (the ten above, `MutableBoolean`, `MutableInteger`, `TypedHashMap`, `TypedTreeMap`, and the series' storages `ParallelArrayStorage` and `SegmentedArrayStorage`, #19); the views, proxies and collections are open, the series classes among them, so that a subclass may add constructors.
- Habit: fields are `private final` unless they must change; visibility is as narrow as it can be. `LockedIterableView.lock` is `protected final`, for subclasses.

## Builders

- `core.builder.Builder<B, C>` is the interface of a builder of `C` whose modifiers return `self()` (the builder as its most derived class, `B`), so that builders can form a hierarchy. `build()` may be called more than once and does not change the builder. `validate()` checks the fields before `build()`; by default it does nothing and returns `self()` (soliscode-quant T-0002, RELEASES.md). A builder that cannot build throws `IncompleteBuilderException` or `InvalidBuilderException` (`Builder.build`'s `@implSpec`).
- `NestedBuilder` and `NestedAdder` build a part inside a builder and return to it. `Views`' builders are `Builder`s.

## Nullness

- Built (#1; from soliscode/soliscode-quant#5): JSpecify (`org.jspecify:jspecify` 1.0.1, at compile scope in both modules, so that users' tools see the annotations). Every main package is `@NullMarked`, so everything is non-null unless it is `@Nullable` (`org.jspecify.annotations.Nullable`). There is no `@NonNull`: non-null is the default.
- JSpecify's `@Nullable` is a type annotation, so it sits next to the type it qualifies: a nested type takes it after the outer name (`Map.@Nullable Entry<K, V>`), and a nullable array is `T @Nullable []`, while `@Nullable T[]` is an array of nullable elements. On a field or method it leads the declaration's type; on a parameter it follows `final`. NullAway's standard mode, which ran until #57, did not check `@Nullable` on a type argument.
- Built (#1): NullAway checks main sources at ERROR, with `AnnotatedPackages=com.soliscode,org.soliscode` (the parent's); test sources are not checked ([build-and-test.md](build-and-test.md), "Gates").
- Arguments that must not be null are checked with `Objects.requireNonNull` at the start (149 calls in main code, 2026-11-13, #9). Many omit the argument's name (`Objects.requireNonNull(iterableArg)`); a new check names it, `Objects.requireNonNull(xArg, "x")`.
- A "not found" result is `@Nullable`, as the collections' lookups are (`SortedList.lower`, `Series.valueAsOf`, `TypedMap.get`); `Optional` only as a return type, where the API around it uses one.
- A type's type parameters stand for non-null types: no `E extends @Nullable Object` on a class or interface. A private method's type parameter may be `T extends @Nullable Object` where the result it stands for may be `null` (#56, the user's decision): `CopyOnWriteSeries.write`, which runs an operation such as `put`, whose result is a `@Nullable V`.
- NullAway's JSpecify mode (soliscode-parent 0.1.19, `-XepOpt:NullAway:JSpecifyMode=true`) also checks `@Nullable` on type arguments and array contents; the ErrorProne gate runs it since this project moved to 0.1.19 (#57), and the main code passes it (#56, #60).

## Suppressions

The rule (the user's decision, soliscode/soliscode-quant#5): where the code does on purpose what an ErrorProne or NullAway check warns against, it gets a suppression instead of a workaround that hides the finding:
- one `@SuppressWarnings` per finding, naming the one check;
- on the smallest declaration that can carry it (the method, or the local variable);
- with a one-line reason, as a trailing comment or directly above;
- no disguised workaround (a cast, a helper or a narrowed type whose only purpose is to quiet the check).

One exception, the user's decision in #56, where the code states a fact the type cannot:
- `toArray(T[])`'s terminating `null`, which the contract of `Collection.toArray(T[])` puts after the last element, is written through a local `@Nullable Object[] slots` reference to the array, with a comment citing the contract (`CollectionOps.toArray`, `FilteredCollectionView.toArray`, `ReverseListView.toArray`). NullAway's model of the JDK makes such an override return `T[]`, so the type cannot say it.

A finding that points at a fault is fixed, not suppressed. No new suppression was added by #1. In main code today (`grep -rn SuppressWarnings common-*/src/main`):

| Check | Count | Where, and why |
|-------|-------|----------------|
| `ReferenceEquality` (ErrorProne) | 5 | `IteratorOps.containsByIdentity`, which compares by identity on purpose; `ReverseListView.toString` and `FilteredCollectionView.toString` (#8), which mark the collection itself as an element, as `AbstractCollection` does; `AbstractIntObjectMap.toString` (#37), which marks the map itself as a value, as `AbstractMap` does, and `FilteredMapView.show` (#65, for its `toString`), which marks it as a key or value. Each has its reason |
| `NullAway` | 9 | `FilteredIteratorView.next()` (#8, the user's decision): it returns the element `hasNext` looked ahead to, held in a `@Nullable E` field with a `boolean` saying one is held, and the element may be a `null` the filter accepts. And the four series storages' reads of `K` and `V`, 2 each (`ParallelArrayStorage.keyAtIndex` and `valueAtIndex`, `SegmentedArrayStorage.keyIn` and `valueIn`, `CopyOnWriteStorage` and `FrozenStorage`'s `key` and `value`; #60, the user's decision): a slot in use is never `null`, though the slots after it are cleared to `null`, which the `@Nullable Object[]` type cannot say: an index below the storage's size in `ParallelArrayStorage` and `CopyOnWriteStorage`, below the snapshot's own size in `FrozenStorage` (a writer may append to spare capacity an older snapshot shares), and an offset below the segment's count in `SegmentedArrayStorage`. #56 read them through `Objects.requireNonNull`, a runtime check, which put `ParallelArrayStorage`'s `ends` benchmarks over the performance gate's limit (#60's runs). Each of the eight is on the read method, where NullAway reports the return; the method's cast to `K` or `V`, suppressed for `unchecked`, is on a local. Each of the nine has its reason |
| `unchecked`, once with `rawtypes` (javac) | 39 (2026-11-19, #43) | Generic casts in the arrays, typed maps, sorted lists, series and views. 23 are left from before the rule, without a reason (#1 had 27; #19 removed 2 with the old series, #33 2 in `MappedCollectionView`). 16, added since, each have one: 6 by #19 (`ParallelArrayStorage` and `SegmentedArrayStorage` reading `K` and `V` from their `Object[]` storage, 2 each, on a local since #60; `AbstractSeries`' natural ordering and a key passed as `Object`), 5 by #20 (`CopyOnWriteStorage`'s 3 and `FrozenStorage`'s 2, reading `K` and `V` from `Object[]` storage; the 4 reads of `key` and `value` on a local since #60), 1 by #10 (`TypedTreeMap`'s natural ordering), 3 by #37 (`ConcurrentIntObjectArrayMap` reading `V` from its `Object[]` slots through a `VarHandle`) and 1 by #43 (`ReverseListView.toArray(T[])`, whose copy has the given array's runtime type, as in `ArrayList.toArray(T[])`) |
| `SlowListContainsAll` (an IntelliJ inspection name, read by no gate) | 2 | `UnmodifiableSortedListView.containsAll`, `SynchronizedSortedListView.containsAll`, without a reason |

Main code also has 4 `//noinspection` comments, IntelliJ's, in `AbstractTypedMap` and `FilteredCollectionView` (#10 removed `TypedTreeMap`'s); test code has sixteen `@SuppressWarnings("unchecked")`, each with its reason: in `InitializerTest`'s `sneakyThrow` (#13), which throws a checked exception from a supplier on purpose; in `SeriesContractSupport`'s `naturalOrder` (natural ordering as a comparator of `K`) and `withAnyKey` (a key of the wrong type, passed on purpose) (#21); in `ConcurrentSeriesTest`, a proxy of the interface it implements (#20); and ten in `BreakableConcurrentSeries` (#22): two proxies (of `ConcurrentSeries` and of `NavigableSet`), and, one per local declaration, the casts of a proxied call's arguments (the functions of `replaceAll`, `computeIfAbsent`, `compute`, `computeIfPresent` and `merge`, and `putAll`'s map), of a view method's result and of the series' comparator to the types the method declares; and in `FilteredMapViewTest`'s `toArrayFirst` (#65), an element of an entry set's `toArray()`, an `Object[]`, and `asObjects` (#65), a filtered map as a map of `Object`s, to write a key and a value of the wrong class on purpose. There are nine suppressions of `NullAway`, the user's decisions in #8 and #60 (above), and no `@SuppressWarnings("checkstyle:...")`; never add one of either without the user's decision. A new ErrorProne or NullAway suppression of a kind not in the table is the user's decision.

## Javadoc and comments

- Built (#1): every public and protected type, method, constructor and field has a doc comment, and so does each field of a `Serializable` class's serialized form; the Javadoc gate (`doclint` all, `failOnWarnings`) fails a missing one, a broken link, a missing `@param` or bad HTML. The custom block tags are `@apiNote`, `@implSpec`, `@implNote` and `@complexity` (methods only); any other fails. Main code uses all four (`@implSpec` 47 times, `@complexity` 93, 2026-11-09, #19).
- Markdown `///` comments (JEP 467). 103 of the 104 main files use them; 3 still have a classic `/** ... */` comment (`collection`'s `package-info.java`, `SequencedCollectionProxy`, `TypedNavigableMap`; 2026-11-09, #19). The user's decision (soliscode/soliscode-quant#4): a new file uses `///`; a comment added to an existing file follows that file's style.
- Checkstyle cannot read `///` comments, so it counts an import that only a `///` comment uses as unused. Write such a reference fully qualified (`[SynchronizedIterableView][com.soliscode.common.collection.view.sync.SynchronizedIterableView]`).
- Habit: a public class's comment has a summary sentence, a description and, where they apply, a usage example (a ```` ```java ```` block), its thread safety, and `@implSpec` or `@implNote` for what a subclass or caller must know. `@param` and `@throws` name each argument's constraint and each exception's cause.
- Inline comments say why, not what. Built (#1): `TODO` is allowed (2 in main code, 2026-11-12, #8); `FIXME:`, `HACK:` and `XXX:` fail Checkstyle; empty blocks need a comment.
- Built (#46): every Java file, main and test, starts with the copyright header, before the `package` line and before a `package-info.java`'s doc comment, and Checkstyle's `CopyrightHeader` (parent 0.1.13) fails a file without it. It is exactly this, the licence `LICENSE.txt` at the root, and the year the project's, never changed:

  ```java
  /*
   * Copyright 2025 Evan Bergstrom
   * SPDX-License-Identifier: Apache-2.0
   */
  ```

  Until #46, 223 of the 252 files carried the 15-line Apache 2.0 header, with a 2024 or 2026 year, which #46 replaced. Put the header on new files.

## Imports

Built (#1): Checkstyle `ImportOrder`, in the groups `java`, `javax`, `jakarta`, `net`, `org`, `com`, others, each separated by a blank line and sorted, then every static import in one sorted block. No wildcard imports, static ones included (`AvoidStarImport`), and no unused or redundant imports. Static imports are for tests (JUnit and AssertJ assertions) and for `Math` functions. A class named only in a `///` comment is written fully qualified there, not imported ("Javadoc and comments").

## Tests

- JUnit 6 (Jupiter), with AssertJ where it reads better (37 of the 48 test files use it, 2026-11-09). Parameterised tests (`@ParameterizedTest`, with `@MethodSource`, `@ValueSource` or `@EnumSource`) in `ListCursorTest`, `MappedListCursorTest`, `SegmentedArrayStorageTest`, `FilteredListIteratorViewTest` and others.
- Built (#1): Surefire runs only `**/*Test.java`, and JUnit runs no abstract class (the parent's configuration; build-and-test.md, "Tests").
- A collection is tested with soliscode-test's contracts: implement the contract interfaces for it, with a provider, rather than writing the same tests again. `SeriesContractTest` runs `SeriesContract` on each series class and on three views of each (#19, #21). Where this project defines an interface, its contract is written in soliscode-test's manner, one interface per method or group with default `@Test` methods, in a test package of its own that uses only the JDK, JUnit, AssertJ, JSpecify, soliscode-test and the library's public main types, with a coverage test that each contract fails against a broken implementation: `SeriesContract` in `com.soliscode.common.test.contract.series` (series.md section 13). `MutableIntegerTest` does so, with `IntegerContract`. `CollectionOpsPreventNullsTest` runs `CollectionContract`, but against soliscode-test's `CollectionTestUtils.preventNulls`, not a class of this project (constitution, section 6). `LockedIterableViewContractTest` runs `SpliteratorMethodContract` (with `IteratorMethodContract`) and `ForEachMethodContract` on `Views.lockedIterable` (#2).
- Built (#1): no `Thread.sleep` in tests (Checkstyle); there is none. Tests do not depend on timing. The thread-safety tests are tagged `concurrency`, through soliscode-test's `@ConcurrencyTest`, but the build selects no tags, so no test is left out by its tag: the full verify runs them all (build-and-test.md, "Tests"; corrected by #49, where this said no test was tagged).
- Every test passes in both modules (#1): build-and-test.md, "Tests".

## Errors and validation

- Habit: unchecked exceptions for programming errors. A refused argument throws `IllegalArgumentException` (or `NullPointerException` for a null) with a message that names the argument and the value. `Preconditions`' checks take the argument's name after its value and give both (`Preconditions.notNegative(n, "n")` says `n must be 0 or more: -1`; #59); its forms without a name are removed before 1.0.0 (#63). A check `Preconditions` has no method for uses an explicit message.
- An exception caught and rethrown keeps its cause. No exception is swallowed: a `catch` that returns a result (`FilteredIterableView.applyFilter` returns `false` on a `ClassCastException`) says so in the method's comment. An empty `catch` is allowed only if its variable is named `expected`, `ignore` or `ignored` (Checkstyle, Built, #1).
- No `System.out` or `System.err` in main or test code (Checkstyle, Built, #1).
