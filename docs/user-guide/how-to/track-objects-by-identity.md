# How to track objects by identity

**Goal:** remember which objects you have seen (in a graph walk, a cycle check, a cache of the caller's objects), telling apart objects that are `equals` but distinct.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.4, before the library was on Central), with `common-collection` on the class path

## Steps

1. Make an `IdentitySet`, empty or from a collection, or with `SetOps.ofIdentity` from any iterable.

   ```java
   import com.soliscode.common.collection.CollectionOps;
   import com.soliscode.common.collection.set.IdentitySet;
   import java.util.ArrayList;
   import java.util.List;

   IdentitySet<List<Integer>> seen = new IdentitySet<>();
   ```

2. Add each object as you meet it. `add` returns `false` only when that very object is already there, so the test and the record are one call.

   ```java
   List<Integer> a = new ArrayList<>(List.of(1, 2));
   List<Integer> b = new ArrayList<>(List.of(1, 2));   // equal to a, but another object
   boolean firstA = seen.add(a);
   boolean againA = seen.add(a);
   boolean firstB = seen.add(b);
   ```

3. To ask once whether a collection of another kind holds a given object, use `CollectionOps.containsByIdentity`.

   ```java
   List<List<Integer>> pending = List.of(a);
   boolean bPending = CollectionOps.containsByIdentity(pending, b);
   ```

   > **Note:** an `IdentitySet` departs from `Set`'s contract, as `IdentityHashMap` does from `Map`'s. Don't pass it to code that relies on `equals`: a `HashSet`'s `equals`, or `removeAll` with an ordinary set, compare by `equals`.

## Check that it worked

```java
System.out.println(firstA + " " + againA + " " + firstB);   // true false true
System.out.println(seen.size() + " " + bPending);           // 2 false
```

`a.equals(b)` is `true`, yet both are in the set, and `b` is not found in `pending`.

## See also

- [API reference](../reference/api.md)
- [Identity sets](../concepts/identity-sets.md)
