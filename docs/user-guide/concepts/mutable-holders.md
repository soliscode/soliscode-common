# Mutable holders

**In brief:** `MutableInteger` and `MutableBoolean` hold an `int` or a `boolean` that can be changed. They let a lambda, or a method, change a value that its caller then reads, which a local variable, an `Integer` or a `Boolean` cannot do.

## What it is

The types are in `com.soliscode.common.core.mutable`:

- **`MutableInteger`**: `valueOf(int)`, `valueOf(String)`, `get()`, `set(int)`. It is a `Number` (`intValue`, `longValue`, `doubleValue`), `Comparable`, and `Serializable`.
- **`MutableBoolean`**: `valueOf(boolean)`, `valueOf(String)`, `get()`, `set(boolean)`. `Comparable` and `Serializable`.
- **`Mutable<T>`**, their interface: `immutable()` returns the value as the JDK's immutable type, an `Integer` or a `Boolean`.

Both are `final`, and are made with `valueOf`. Two holders are equal when they hold the same value, and the hash code is the value's, as for `Integer` and `Boolean`. Neither is safe to share between threads: for that, use `AtomicInteger` and `AtomicBoolean`.

```mermaid
flowchart LR
    M[your method] -->|passes a holder| L[a lambda or a callee]
    L -->|set| H[(MutableInteger)]
    M -->|get, after| H
```

## Why it works this way

A lambda can read a local variable but not assign it, since the variable must be effectively final. A method cannot change its caller's `int`. A holder is an object the caller keeps and the callee changes: a counter that a `forEach` increments, a flag that a visitor sets. An `int[1]` does the same job, with less to say for itself.

Because a holder's `equals` and `hashCode` follow its value, **don't use one as a key of a `HashMap`, or an element of a `HashSet`, and then change it**: the map would look for it under its old hash code, as it would any key whose `equals` changed.

## How it relates to other concepts

- **[Collection utilities](collection-utilities.md):** counting the elements an operation visits is a typical use.

## Common misconceptions

- **"`MutableInteger` is thread-safe, like `AtomicInteger`."** It is not: it has no atomic operations and no memory guarantees.

## See also

- Reference: [API reference](../reference/api.md), the package `com.soliscode.common.core.mutable`
- [Lazy initialisation](lazy-initialisation.md), for a value computed once and shared
