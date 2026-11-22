# API reference

The complete API reference is the Javadoc, generated from the source code. It is not published: build it from a clone, as [Building the reference locally](#building-the-reference-locally) says, with `mvn -B site`, into `target/site/en/apidocs/`.

## Packages

### `common-core`

| Package | Purpose |
|---|---|
| `com.soliscode.common.core` | The root package. It holds no classes |
| `com.soliscode.common.core.util` | `Preconditions` (argument checks), `Predicates` (stock predicates) and `Initializer` (a value computed once, on first use, safe to share between threads) |
| `com.soliscode.common.core.builder` | `Builder` and `Buildable`, the interfaces of the builder pattern; `NestedBuilder` and `NestedAdder`, for a builder inside a builder; `IncompleteBuilderException` and `InvalidBuilderException` |
| `com.soliscode.common.core.mutable` | `MutableBoolean` and `MutableInteger`, holders whose value can be changed, and their interface `Mutable` |
| `com.soliscode.common.core.proxy` | `ObjectProxy`, a base class for a proxy that passes `equals`, `hashCode` and `toString` to the object it stands for |

### `common-collection`

| Package | Purpose |
|---|---|
| `com.soliscode.common.collection` | Static operations on iterables (`IterableOps`), iterators (`IteratorOps`) and collections (`CollectionOps`), comparators (`Compare`), and the marker interface `Sorted` |
| `com.soliscode.common.collection.list` | `SortedList`, a list kept in order, and `SortedArrayList`, its implementation; `ListCursor` and `MappedListCursor`, which walk a sorted list range by range; `ListOps`, binary searches for a list's neighbours |
| `com.soliscode.common.collection.series` | `Series`, a `NavigableMap` that can also be read by position, with `ParallelArraySeries` and `SegmentedArraySeries`; `ConcurrentSeries`, safe to share between threads, with `CopyOnWriteSeries` and `ReadWriteLockedSeries` |
| `com.soliscode.common.collection.map` | `IntObjectMap` and `ConcurrentIntObjectMap`, maps keyed by primitive `int`s, with `ConcurrentIntObjectArrayMap`; `TypedMap`, `TypedHashMap` and `TypedTreeMap`, maps whose keys carry their value's type; the interfaces `BidirectionalMap` and `MultiMap` |
| `com.soliscode.common.collection.set` | `IdentitySet`, a set that compares by `==`, and `SetOps` |
| `com.soliscode.common.collection.array` | `ArrayOps`, operations `java.util.Arrays` lacks, and `SegmentedArray`, an array stored in segments |
| `com.soliscode.common.collection.view` | `Views`, the factory methods and builders for every view below |
| `com.soliscode.common.collection.view.filter` | Views that show only the elements a predicate accepts |
| `com.soliscode.common.collection.view.mapping` | Views that show each element through a function |
| `com.soliscode.common.collection.view.reversed` | Views of a list in reverse order |
| `com.soliscode.common.collection.view.nulls` | Views that refuse `null` and hide the nulls of what they view |
| `com.soliscode.common.collection.view.unmodifiable` | Read-only views of an iterable and a sorted list |
| `com.soliscode.common.collection.view.sync` | Synchronized views of an iterable and a sorted list |
| `com.soliscode.common.collection.view.locked` | A view of an iterable guarded by a read-write lock |
| `com.soliscode.common.collection.view.adapter` | Adapters: a collection as a `Set`, an iterable as a `Collection` |
| `com.soliscode.common.collection.proxy` | Proxies that pass every call to a wrapped iterable, collection, list or list iterator, as base classes for wrappers |

## Stability and versioning

- Every public class and member in the Javadoc is **public API**, except in a package named `internal`, such as `com.soliscode.example.internal`. An `internal` package is for the use of the package tree that holds it, and may change in any release. The SolisCode build fails a SolisCode library's code that uses one from outside that tree; your own code should not use one either. These libraries have no `internal` package today.
- Before 1.0.0, versions are `0.1.N`, and **any release may change the public API**. [RELEASES.md](../../../RELEASES.md) lists each change, and [Upgrading](../upgrading.md) says what you must do.
- A deprecated class or member is marked `@Deprecated(since = "<version>", forRemoval = <true or false>)`. Its Javadoc names what to use instead. `forRemoval = true` means a later release removes it. Nothing is deprecated today.
- Every package is `@NullMarked` ([JSpecify](https://jspecify.dev/)): a type with no annotation is never `null`, and what may be `null` is marked `@Nullable`. A nullness checker, or Kotlin, reads the API that way.

## Building the reference locally

From the root of a clone:

```sh
mvn -B site
```

The Javadoc is in `target/site/en/apidocs/`. Open `target/site/en/apidocs/index.html`. The root's copy holds both modules' packages together.

Today the build then stops with `BUILD FAILURE` in `common-core`, whose own site cannot be made (#51 fixes it). The root's Javadoc is written before that, and is complete.

## See also

- [Concepts](../concepts/README.md): how the parts fit together
- [Documentation standards](../../developer-guide/contributing/documentation.md): how to write the comments
