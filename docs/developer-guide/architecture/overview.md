# Architecture overview

SolisCode Common is designed in [`docs/design/`](../../design/). This page says where to look.

## Purpose and scope

SolisCode Common is two Java libraries that the other SolisCode libraries use. `common-core` holds small utilities: argument checks (`Preconditions`), `Predicates`, a lazy `Initializer`, builders, mutable holders and `ObjectProxy`. `common-collection` holds collections that complement `java.util`: a sorted array list, series keyed by an ordered key, maps keyed by primitive `int`s, an identity set, typed maps, and views that filter, map, reverse, synchronize, lock or refuse nulls, with static operations on arrays, iterables, iterators, collections, lists and sets. It is a library, with no application, server or command line. The code came from soliscode-quant's `quant-core` and `quant-collection`, in the split of the quant libraries, and its history before that stays in soliscode-quant. [constitution.md](../../design/system/constitution.md#4-scope) says what is in scope, and what is not.

## Where the design is

| To learn about | Read |
|---|---|
| What the library is for, its scope, its rules and what it avoids | [constitution.md](../../design/system/constitution.md) |
| The modules and packages, and how they depend on each other | [architecture.md](../../design/system/architecture.md) |
| Public API, naming, nullness, Javadoc and tests | [java-conventions.md](../../design/reference/java-conventions.md) |
| The commands, the gates, the releases and the git hooks | [build-and-test.md](../../design/reference/build-and-test.md) |
| Every dependency and its version | [dependency-management.md](../../design/reference/dependency-management.md) |
| `Series`, its storages and their contracts | [series.md](../../design/system/series.md) |
| `ConcurrentSeries`, `CopyOnWriteSeries` and `ReadWriteLockedSeries` | [concurrent-series.md](../../design/system/concurrent-series.md) |
| `IntObjectMap`, `ConcurrentIntObjectMap` and `ConcurrentIntObjectArrayMap` | [int-object-map.md](../../design/system/int-object-map.md) |
| Why something is the way it is | The design document for that part. A decision names the task that made it, and the task's issue holds the discussion |

Each part of a design document is marked **Built**, **Partly built** or **Designed**, with the task that builds it. Where a document and the code disagree, the code says what exists, and the task that finds it fixes the document ([constitution.md](../../design/system/constitution.md#1-how-to-read)).

## The main parts

```mermaid
flowchart LR
    coll[common-collection] --> core[common-core]
    core --> jspecify[JSpecify]
    coll --> jspecify
```

| Part | What it does | Design |
|---|---|---|
| `common-core` | `com.soliscode.common.core.*`: `Preconditions`, `Predicates` and `Initializer` (`core.util`), builders (`core.builder`), mutable holders (`core.mutable`), `ObjectProxy` (`core.proxy`). It depends on no other module | [architecture.md](../../design/system/architecture.md#3-packages) |
| `common-collection` | `com.soliscode.common.collection.*`: the sorted lists (`list`), the series (`series`), the typed, `int`-keyed, bidirectional and multi maps (`map`), the identity set (`set`), the proxies (`proxy`), the views and their factory `Views` (`view.*`), and the static operations | [architecture.md](../../design/system/architecture.md#3-packages) |
| The threading | Which types are safe to share between threads, and what each locks | [architecture.md](../../design/system/architecture.md#5-threading) |
| The nullness | Every package `@NullMarked`, with JSpecify | [architecture.md](../../design/system/architecture.md#6-nullness) |

Both modules use `com.soliscode:soliscode-test` at test scope only, for its `java.util` contracts.

## Rules every change keeps

The SolisCode architecture rules are a gate, checked in every build: no package cycles, no use of another package tree's `internal` package, and the rest, listed on the [parent's architecture page](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.17/docs/guide/03-gates/architecture.md#what-it-checks). The library's own rules are in [constitution.md](../../design/system/constitution.md#6-rules-every-change-keeps): among them, a module depends only on what architecture.md allows, the collections keep the `java.util` contract they implement, an invalid argument is refused with an exception that names it, and a type that is mutable, or safe to share between threads, says so.

## See also

- [Code layout](code-layout.md)
- [Contribution workflow](../contributing/workflow.md)
