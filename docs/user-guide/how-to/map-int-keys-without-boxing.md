# How to map `int` keys to objects without boxing

**Goal:** look objects up by an `int` id (a session, a slot, an instrument) on a hot path, from several threads, without boxing the key and without allocating.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.4, before the library was on Central), with `common-collection` on the class path
- Keys in a range you know when you make the map, such as 1 to 65,535

## Steps

1. Make a `ConcurrentIntObjectArrayMap` over the range of keys, both ends included. It costs one reference per key of the range, made at once.

   ```java
   import com.soliscode.common.collection.map.ConcurrentIntObjectArrayMap;
   import com.soliscode.common.collection.map.ConcurrentIntObjectMap;
   import com.soliscode.common.collection.map.IntObjectCursor;

   record Session(int id, String user) { }

   ConcurrentIntObjectMap<Session> sessions = new ConcurrentIntObjectArrayMap<>(1, 0xFFFF);
   ```

2. Write and read with an `int` key. Java chooses the primitive methods for an `int`, so nothing is boxed.

   ```java
   int id = 42;
   sessions.put(id, new Session(id, "alice"));
   sessions.putIfAbsent(7, new Session(7, "bob"));
   Session s = sessions.get(id);      // one load: no lock, no allocation
   Session gone = sessions.get(8);    // null: absent
   ```

3. Walk the map without boxing with its cursor, or with `forEach`, whose key is an `int`.

   ```java
   IntObjectCursor<Session> c = sessions.cursor();
   StringBuilder users = new StringBuilder();
   while (c.advance()) {
       users.append(c.key()).append('=').append(c.value().user()).append(' ');
   }
   sessions.forEach((int k, Session v) -> users.append(k).append(' '));
   ```

   > **Note:** a key outside the range is never in the map. `get` answers `null` for it; `put` and every other method that may store it throw `IllegalArgumentException`. When the values are `Integer`s, write the value as an `Integer` variable, or `put(1, 2)` is ambiguous.

## Check that it worked

```java
System.out.println(s.user() + " " + gone + " " + sessions.size());   // alice null 2
System.out.println(users.toString().trim());                         // 7=bob 42=alice 7 42
```

The cursor and `forEach` walk the keys in order.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `IllegalArgumentException: key: 70000 is outside the range 1 to 65535` | Make the map over a range that holds every key you store |
| `NullPointerException: value` | The map holds no `null`. To clear a key, `remove(key)` |

## See also

- [Error reference](../reference/errors.md#illegalargumentexception-key-is-outside-the-range)
- [Maps keyed by `int`](../concepts/int-object-maps.md)
