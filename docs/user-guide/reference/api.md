# API reference

The complete API reference is the Javadoc, generated from the source code. The newest release's is at:

### [SolisCode Common API reference](https://soliscode.github.io/soliscode-common/latest/)

The Javadoc of each of the newest three releases, from 1.0.0, the first published to this site, is at `https://soliscode.github.io/soliscode-common/<version>/`, such as `https://soliscode.github.io/soliscode-common/1.0.0/` for 1.0.0. An older release leaves the site when a newer one is published, so link to `https://soliscode.github.io/soliscode-common/latest/` rather than to a version. `https://soliscode.github.io/soliscode-common/` lists the versions the site holds. The Javadoc of `main`, the next release, is not published: build it from a clone, as [Building the reference locally](#building-the-reference-locally) says.

## Packages

### `common-core`

| Package | Purpose |
|---|---|
| `com.soliscode.common.core` | The root package. It holds no classes |
| [`com.soliscode.common.core.util`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/core/util/package-summary.html) | `Preconditions` (argument checks, whose messages name the argument), `Predicates` (stock predicates) and `Initializer` (a value computed once, on first use, safe to share between threads) |
| [`com.soliscode.common.core.builder`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/core/builder/package-summary.html) | `Builder` and `Buildable`, the interfaces of the builder pattern; `NestedBuilder` and `NestedAdder`, for a builder inside a builder; `IncompleteBuilderException` and `InvalidBuilderException` |
| [`com.soliscode.common.core.mutable`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/core/mutable/package-summary.html) | `MutableBoolean` and `MutableInteger`, holders whose value can be changed, and their interface `Mutable` |
| [`com.soliscode.common.core.proxy`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/core/proxy/package-summary.html) | `ObjectProxy`, a base class for a proxy that passes `equals`, `hashCode` and `toString` to the object it stands for |

### `common-collection`

| Package | Purpose |
|---|---|
| [`com.soliscode.common.collection`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/package-summary.html) | Static operations on iterables (`IterableOps`), iterators (`IteratorOps`) and collections (`CollectionOps`), comparators (`Compare`), and the marker interface `Sorted` |
| [`com.soliscode.common.collection.list`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/list/package-summary.html) | `SortedList`, a list kept in order, and `SortedArrayList`, its implementation; `ListCursor` and `MappedListCursor`, which walk a sorted list range by range; `ListOps`, binary searches for a list's neighbours |
| [`com.soliscode.common.collection.series`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/series/package-summary.html) | `Series`, a `NavigableMap` that can also be read by position, with `ParallelArraySeries` and `SegmentedArraySeries`; `ConcurrentSeries`, safe to share between threads, with `CopyOnWriteSeries` and `ReadWriteLockedSeries` |
| [`com.soliscode.common.collection.map`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/map/package-summary.html) | `IntObjectMap` and `ConcurrentIntObjectMap`, maps keyed by primitive `int`s, with `ConcurrentIntObjectArrayMap`; `TypedMap`, `TypedHashMap` and `TypedTreeMap`, maps whose keys carry their value's type; the interfaces `BidirectionalMap` and `MultiMap` |
| [`com.soliscode.common.collection.set`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/set/package-summary.html) | `IdentitySet`, a set that compares by `==`, and `SetOps` |
| [`com.soliscode.common.collection.array`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/array/package-summary.html) | `ArrayOps`, operations `java.util.Arrays` lacks, and `SegmentedArray`, an array stored in segments |
| [`com.soliscode.common.collection.view`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/package-summary.html) | `Views`, the factory methods and builders for every view below |
| [`com.soliscode.common.collection.view.filter`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/filter/package-summary.html) | Views that show only the elements a predicate accepts |
| [`com.soliscode.common.collection.view.mapping`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/mapping/package-summary.html) | Views that show each element through a function |
| [`com.soliscode.common.collection.view.reversed`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/reversed/package-summary.html) | Views of a list in reverse order |
| [`com.soliscode.common.collection.view.nulls`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/nulls/package-summary.html) | Views that refuse `null` and hide the nulls of what they view |
| [`com.soliscode.common.collection.view.unmodifiable`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/unmodifiable/package-summary.html) | Read-only views of an iterable and a sorted list |
| [`com.soliscode.common.collection.view.sync`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/sync/package-summary.html) | Synchronized views of an iterable and a sorted list |
| [`com.soliscode.common.collection.view.locked`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/locked/package-summary.html) | A view of an iterable guarded by a read-write lock |
| [`com.soliscode.common.collection.view.adapter`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/view/adapter/package-summary.html) | Adapters: a collection as a `Set`, an iterable as a `Collection` |
| [`com.soliscode.common.collection.proxy`](https://soliscode.github.io/soliscode-common/latest/com/soliscode/common/collection/proxy/package-summary.html) | Proxies that pass every call to a wrapped iterable, collection, list or list iterator, as base classes for wrappers |

## Stability and versioning

- Every public class and member in the Javadoc is **public API**, except in a package named `internal`, such as `com.soliscode.example.internal`. An `internal` package is for the use of the package tree that holds it, and may change in any release. The SolisCode build fails a SolisCode library's code that uses one from outside that tree; your own code should not use one either. These libraries have no `internal` package today.
- From 1.0.0, versions follow semantic versioning: **only a new major version breaks the public API**, a new minor version adds to it, and a patch fixes faults alone ([Upgrading](../upgrading.md#version-support)). Before 1.0.0, versions were `0.1.N`, and any release could change it. [RELEASES.md](../../../RELEASES.md) lists each change, and [Upgrading](../upgrading.md) says what you must do.
- A deprecated class or member is marked `@Deprecated(since = "<version>", forRemoval = <true or false>)`. Its Javadoc names what to use instead. `forRemoval = true` means a later release removes it. Today the forms of `Preconditions`' checks that take no argument name are deprecated, not for removal (#59); [Upgrading](../upgrading.md) lists them.
- Every package is `@NullMarked` ([JSpecify](https://jspecify.dev/)): a type with no annotation is never `null`, and what may be `null` is marked `@Nullable`. A nullness checker, or Kotlin, reads the API that way.

## Building the reference locally

From the root of a clone:

```sh
mvn -B site
```

The Javadoc is in `target/site/en/apidocs/`. Open `target/site/en/apidocs/index.html`. The root's copy holds both modules' packages together.

## See also

- [Concepts](../concepts/README.md): how the parts fit together
- [Documentation standards](../../developer-guide/contributing/documentation.md): how to write the comments
