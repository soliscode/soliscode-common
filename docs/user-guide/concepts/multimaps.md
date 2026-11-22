# Multimaps

**In brief:** a `MultiMap<K, V>` maps each key to a collection of values. It is an interface only: these libraries have no implementation of it.

## What it is

`com.soliscode.common.collection.map.MultiMap<K, V>` is not a `java.util.Map`: its `get(key)` returns a `Collection<V>`, empty when the key is absent, and its writes add to or remove from that collection:

| Method | What it does |
|---|---|
| `put(key, value)`, `putAll(key, values)` | Adds the value or values to the key's collection |
| `get(key)` | The key's values, or an empty collection |
| `containsKey(key)`, `containsValue(value)`, `containsMapping(key, value)` | Whether the key, the value, or the pair is present |
| `remove(key)` | Removes the key and all its values, and returns them |
| `removeMapping(key, value)` | Removes one value from the key's collection |
| `keySet()`, `values()`, `entrySet()` | Views of the keys, of every value, and of the entries |
| `size()` | The number of keys, not of values |

An entry is a `MultiMap.Entry<K, V>`, a key and its collection of values (`getKey()`, `getValues()`). `MultiMap.Entry.comparingByKey()` and `comparingByKey(Comparator)` sort entries by key; there is no `comparingByValue()`, since a collection of values has no natural order.

```mermaid
flowchart LR
    A[desk A] --> C1["trades 1, 4, 7"]
    B[desk B] --> C2["trade 2"]
```

## Why it works this way

A `Map<K, List<V>>` does the job, but every write must make the list if it is missing and every read must handle a missing list. A multimap does both: `put` makes the collection, and `get` never returns `null`. The interface leaves the collection's kind to the implementation: a list keeps duplicates and order, a set does not.

## How it relates to other concepts

- **[Bidirectional maps](bidirectional-maps.md):** the other map interface here with no implementation in these libraries.

## See also

- Reference: [API reference](../reference/api.md), the package `com.soliscode.common.collection.map`
- [Upgrading to 0.1.4](../upgrading.md#upgrading-to-014-from-013), where the entry's comparators changed
