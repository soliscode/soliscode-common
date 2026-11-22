# Typed maps

**In brief:** a typed map holds values of different types under one map, and returns each with its own type, without a cast. Its keys are `TypedKey`s, each of which carries the class of its value. `TypedHashMap` stores them in a hash table, and `TypedTreeMap` keeps them sorted.

## What it is

A `TypedKey<K, V>`, a [typed key](../glossary.md), is a key, such as a `String` name, paired with a value class: `TypedKey.of("timeout", Duration.class)` is a `TypedKey<String, Duration>`. A `TypedMap<K>` maps such keys to values, and its methods take the value type from the key:

- `put(TypedKey<K, V> key, V value)` takes only a `V`;
- `get(TypedKey<K, V> key)` returns a `V`, or `null`;
- `entrySet(Class<V>)`, and `values(Class<V>)` on `TypedHashMap` and `TypedTreeMap`, are views of the mappings and values of one class.

So one map can hold a `Duration`, an `Integer` and a `List<String>`, each read back with its own type:

```mermaid
flowchart LR
    K1["TypedKey of timeout and Duration"] --> M[(TypedHashMap of String keys)]
    K2["TypedKey of retries and Integer"] --> M
    M --> G1["get timeout gives a Duration"]
    M --> G2["get retries gives an Integer"]
```

A typed key's identity is its key and its value class together: `TypedKey.of("a", Integer.class)` and `TypedKey.of("a", String.class)` are two keys of the map, and a lookup finds a value only with a key of the same value class. For a generic value type, whose class literal has no type argument (`List.class`), `TypedKey.ofGenericType("names", List.class)` makes a `TypedKey<String, List<String>>`.

There are two implementations, and a family of interfaces that follows the JDK's:

| Interface | Like | Implementation |
|---|---|---|
| `TypedMap<K>` | `Map` | `TypedHashMap<K>`: no order |
| `TypedSequencedMap<K>` | `SequencedMap` | |
| `TypedSortedMap<K>` | `SortedMap` | |
| `TypedNavigableMap<K>` | `NavigableMap` | `TypedTreeMap<K>`: keys in order, by `K`'s natural order or a comparator, then by value class name |

`TypedMap` is not a `java.util.Map`: its methods' types differ (`get` takes a `TypedKey<K, V>`, not an `Object`). Two typed maps are equal when they hold the same mappings, whatever their classes.

## Why it works this way

A `Map<String, Object>` of settings or attributes holds anything, and every read is a cast that the compiler cannot check. A typed key moves that knowledge into the key, where it is written once: the compiler then checks every `put` and needs no cast on `get`.

The check is the compiler's alone: the map does not test a value's class when it stores it. That costs nothing at run time, and is enough for code that uses typed keys as they are meant. Code that goes round the compiler (a raw `TypedKey`, an unchecked cast) can store a value of the wrong class; `get` then returns `null` for it, and the next `put` or `remove` of that key throws `ClassCastException` ([Error reference](../reference/errors.md#classcastexception-from-a-typed-map)).

## How it relates to other concepts

- **[Views](views.md):** `values(Class)` and `entrySet(Class)` are class-filtered views, built on `Views.classFilteredCollection`.
- **[Builders](builders.md):** a typed map is a common store behind a builder with many optional fields.

## Common misconceptions

- **"`TypedKey.of("a", Object.class)` finds any value stored under `"a"`."** It finds only a value stored with that very key, value class `Object`.
- **"A `TypedMap` can be passed where a `Map` is wanted."** It is not a `Map`.

## See also

- How-to: [How to store values of different types in one map](../how-to/store-values-of-different-types-in-one-map.md)
- Reference: [API reference](../reference/api.md), the package `com.soliscode.common.collection.map`
