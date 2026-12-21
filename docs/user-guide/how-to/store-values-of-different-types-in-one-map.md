# How to store values of different types in one map

**Goal:** one map of settings or attributes whose values have different types, each read back with its own type and no cast.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.4, before the library was on Central), with `common-collection` on the class path
- The names of the values, and the class of each

## Steps

1. Declare a typed key for each value, once, as a constant: the key's name and its value's class. For a generic class, use `ofGenericType`.

   ```java
   import com.soliscode.common.collection.map.TypedHashMap;
   import com.soliscode.common.collection.map.TypedKey;
   import com.soliscode.common.collection.map.TypedTreeMap;
   import java.time.Duration;
   import java.util.List;

   TypedKey<String, Duration> timeout = TypedKey.of("timeout", Duration.class);
   TypedKey<String, Integer> retries = TypedKey.of("retries", Integer.class);
   TypedKey<String, List<String>> hosts = TypedKey.ofGenericType("hosts", List.class);
   ```

2. Make a `TypedHashMap`, or a `TypedTreeMap` to keep the keys in order, and put each value with its key. The compiler refuses a value of the wrong type.

   ```java
   TypedHashMap<String> settings = new TypedHashMap<>();
   settings.put(timeout, Duration.ofSeconds(30));
   settings.put(retries, 3);
   settings.put(hosts, List.of("a.example", "b.example"));
   ```

3. Read each value with its key. `get` returns the key's value type, or `null` when the key is absent; `getOrDefault` gives a default instead.

   ```java
   Duration t = settings.get(timeout);
   int r = settings.getOrDefault(retries, 1);
   List<String> h = settings.get(hosts);
   ```

4. To work on the values of one class, use `entrySet(Class)`, or, on a `TypedHashMap` or `TypedTreeMap`, `values(Class)`. To keep the keys in order, copy the map into a `TypedTreeMap`.

   ```java
   TypedTreeMap<String> sorted = new TypedTreeMap<>();
   sorted.putAll(settings);
   ```

   > **Note:** the key's value class is part of the key: `TypedKey.of("retries", Long.class)` is another key, and does not find the `Integer`.

## Check that it worked

```java
System.out.println(t.toSeconds() + " " + r + " " + h.size());   // 30 3 2
System.out.println(settings.values(Integer.class));             // [3]
System.out.println(sorted.keySet());                            // [[hosts,List], [retries,Integer], [timeout,Duration]]
```

## Troubleshooting

| Symptom | Fix |
|---|---|
| `get` returns `null` though `containsKey` says the key is there | A value of another class was stored under the key, by a raw or unchecked key. Don't use raw `TypedKey`s ([Error reference](../reference/errors.md#classcastexception-from-a-typed-map)) |
| `ClassCastException` on `put` into a `new TypedTreeMap<>()` | The keys' type `K` is not `Comparable`: pass a comparator to the constructor |

## See also

- [Error reference](../reference/errors.md#classcastexception-from-a-typed-map)
- [Typed maps](../concepts/typed-maps.md)
