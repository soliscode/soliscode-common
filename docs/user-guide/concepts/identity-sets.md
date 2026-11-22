# Identity sets

**In brief:** an `IdentitySet` is a set that compares its elements by [identity](../glossary.md) (`==`), not by `equals`. It is the set form of `java.util.IdentityHashMap`, and breaks `Set`'s contract in the same way, on purpose.

## What it is

`com.soliscode.common.collection.set.IdentitySet<E>` is a mutable `Set<E>` backed by an `IdentityHashMap`. `contains`, `add` and `remove` compare by `==`:

- two objects that are `equals` but distinct are two elements, and both can be in the set;
- a copy of an element is not in the set, though it is equal to one;
- `add` returns `false` only for the very object already there, and `remove` returns `true` only for it.

```mermaid
flowchart LR
    A["new String of x"] -->|add, true| S[(IdentitySet)]
    B["another new String of x"] -->|add, true| S
    S --> N[size 2]
    C["the literal x"] -->|contains| F[false]
```

It permits `null`, is not safe to share between threads, and its iterator is fail-fast. `SetOps.ofIdentity(iterable)` makes one from any iterable, and `CollectionOps`' `containsByIdentity`, `containsAllByIdentity` and `removeAllByIdentity` compare by identity on any collection.

## Why it works this way

Some code must know whether it has seen *this* object, not one equal to it: a graph walk that must not visit a node twice, a cache of the objects a caller handed in, a check for cycles in a structure whose `equals` compares contents (and would recurse, or call two distinct nodes one). `equals` gives the wrong answer there, and may be slow or throw.

The JDK has `IdentityHashMap` but no identity set; `Collections.newSetFromMap(new IdentityHashMap<>())` makes one, with less to say for itself. `IdentitySet` says plainly in its Javadoc where it departs from `Set`, so that you can decide whether to pass it to code that expects a `Set`.

## How it relates to other concepts

- **[Collection utilities](collection-utilities.md):** the `...ByIdentity` operations of `CollectionOps` and `IteratorOps` compare by identity over any collection.

## Common misconceptions

- **"It is a `Set`, so I can pass it anywhere a `Set` goes."** Code that relies on `equals` (a `HashSet`'s `equals(identitySet)`, `removeAll` with an ordinary set) answers by `equals`, not by identity. `removeAll` and `retainAll` ask the argument's `contains`; `equals` may not be symmetric with a set that compares by `equals`.
- **"Its `hashCode` is by identity."** It is `AbstractSet`'s: the sum of the elements' `hashCode`.

## See also

- How-to: [How to track objects by identity](../how-to/track-objects-by-identity.md)
- Reference: [API reference](../reference/api.md), the package `com.soliscode.common.collection.set`
