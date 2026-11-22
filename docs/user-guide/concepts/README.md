# Concepts

These pages explain how SolisCode Common works and why it is designed the way it is. Read them to build a mental model. You don't need them to follow the tutorial.

## Overview

```mermaid
flowchart LR
    U([Your code]) --> C[common-collection]
    U --> K[common-core]
    C --> K
    C --> D[(sorted lists, series, maps, sets)]
    C --> V[views over any java.util collection]
    K --> B[checks, lazy values, builders, holders]
```

`common-collection` adds collections the JDK lacks, each implementing the `java.util` interface it resembles, so that it works wherever that interface is taken: a sorted list is a `List`, a series a `NavigableMap`, a map keyed by `int` a `Map<Integer, V>`. Beside them are views, which present any collection filtered, mapped, reversed, read-only or locked, without copying it, and static operations on iterables, lists, sets and arrays. `common-core`, which `common-collection` builds on, holds small pieces for writing sturdy classes: argument checks, a value computed once, the builder pattern and mutable holders. Every package is `@NullMarked`: nothing is `null` unless marked `@Nullable`, and the collections that hold no `null` refuse one with an exception naming the argument.

## Topics

### `common-collection`

- [Sorted lists](sorted-lists.md): a `List` kept in order, with neighbours and range views
- [Series](series.md): a sorted map read by key, as of a key, and by position
- [Concurrent series](concurrent-series.md): series safe to share between threads, and how to choose one
- [Maps keyed by `int`](int-object-maps.md): no boxing, and a lock-free map over a fixed range of keys
- [Typed maps](typed-maps.md): values of different types in one map, without casts
- [Bidirectional maps](bidirectional-maps.md): an interface for a map read from value to key
- [Multimaps](multimaps.md): an interface for a map of keys to collections of values
- [Identity sets](identity-sets.md): a set that compares by `==`
- [Views](views.md): a collection seen filtered, mapped, reversed, read-only or locked, without a copy
- [Collection utilities](collection-utilities.md): operations on iterables, lists, sets, arrays and comparators

### `common-core`

- [Preconditions](preconditions.md): argument checks in one line, and stock predicates
- [Lazy initialisation](lazy-initialisation.md): a value computed once, on first use, safely shared
- [Builders](builders.md): the builder pattern's interfaces, and nested builders
- [Mutable holders](mutable-holders.md): an `int` or a `boolean` a callee can change

## See also

- [How-to guides](../how-to/README.md)
- [Glossary](../glossary.md)
