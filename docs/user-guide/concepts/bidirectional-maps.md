# Bidirectional maps

**In brief:** a `BidirectionalMap<K, V>` is a `Map` that you can also look up from value to key. It is an interface only: these libraries have no implementation of it.

## What it is

`com.soliscode.common.collection.map.BidirectionalMap<K, V>` extends `Map<K, V>` with the methods of the reverse direction, named after `Map`'s:

| `Map`'s, from key to value | `BidirectionalMap`'s, from value to key |
|---|---|
| `get(key)` | `getKey(value)` |
| `getOrDefault(key, default)` | `getKeyOrDefault(value, defaultKey)` |
| `remove(key)` | `removeValue(value)` |
| `keySet()` | `valueSet()` |
| `replace(key, oldValue, newValue)` | `replaceKey(value, oldKey, newKey)` |
| `computeIfAbsent(key, function)` | `computeKeyIfAbsent(value, function)`: the function takes a value and returns a key |
| `computeIfPresent`, `compute`, `merge` | `computeKeyIfPresent`, `computeKey`, `mergeKey` |

```mermaid
flowchart LR
    K[key] -->|get| V[value]
    V -->|getKey| K
```

A `null` from `getKey` means that no key maps to the value, and a `null` returned by a compute function enters no mapping, as with `Map`'s compute methods.

## Why it works this way

Two maps kept in step by hand (one each way) drift apart the first time one is changed and the other is not. One object that keeps both directions cannot. The interface fixes the names and the behaviour, mirrored from `Map`'s, so that code written against it does not depend on how a map keeps the two directions.

Since a value maps to one key, a bidirectional map is a one-to-one map: an implementation decides what `put` does with a value another key already has (refuse it, or move it), and says so.

## How it relates to other concepts

- **[Multimaps](multimaps.md):** the other map interface here with no implementation in these libraries; a multimap maps a key to many values, a bidirectional map a value back to its one key.

## See also

- Reference: [API reference](../reference/api.md), the package `com.soliscode.common.collection.map`
- [Upgrading to 0.1.4](../upgrading.md#upgrading-to-014-from-013), where `computeKeyIfAbsent`'s function changed
