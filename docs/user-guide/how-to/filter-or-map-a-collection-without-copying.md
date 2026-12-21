# How to filter or map a collection without copying it

**Goal:** hand out part of a collection, or its elements transformed, as a live view that always shows the collection's current elements, without a copy.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.4, before the library was on Central), with `common-collection` on the class path
- The collection to view: a `List`, a `Set`, a `Collection`, a `Map` or an `Iterable`

## Steps

1. Filter it with the `Views.filtered...` method for its type. The result has the same type, and shows only the elements the predicate accepts.

   ```java
   import com.soliscode.common.collection.view.Views;
   import java.util.ArrayList;
   import java.util.Collection;
   import java.util.HashMap;
   import java.util.List;
   import java.util.Map;

   List<Integer> orders = new ArrayList<>(List.of(120, -15, 300, -40, 75));
   List<Integer> buys = Views.filteredList(orders, q -> q > 0);
   ```

2. Map it with `Views.mappedList` or `mappedCollection`: each element is shown through the function. Give `mappedCollection` an inverse function too if the view must take new elements.

   ```java
   List<String> labels = Views.mappedList(orders, q -> (q > 0 ? "BUY " : "SELL ") + Math.abs(q));
   Collection<Integer> inLots = Views.mappedCollection(new ArrayList<>(List.of(100, 200)),
           (Integer q) -> q / 100, (Integer lots) -> lots * 100);
   inLots.add(3);   // stores 300 in the collection it views
   ```

3. Chain views with `Views.builder`, which wraps one view in the next: filter, then map, then make it read-only.

   ```java
   List<String> openBuys = Views.builder(orders)
           .filter(q -> q > 0)
           .map(q -> "BUY " + q)
           .unmodifiable()
           .build();
   ```

4. For a map, filter by key, by value, or by entry. The key set, values and entry set show only the entries that pass.

   ```java
   Map<String, Integer> limits = new HashMap<>(Map.of("ABC", 10, "XYZ", 0, "QRS", 5));
   Map<String, Integer> active = Views.valueFilteredMap(limits, v -> v > 0);
   ```

   > **Note:** a filtered view refuses, with `IllegalArgumentException`, an element its filter refuses, and `addAll` adds nothing if any element fails. A filtered list's `get(i)` and `size()` take linear time: for a view read many times and rarely changed, a copy may be faster.

## Check that it worked

Change the collection, and the views show it at once:

```java
orders.add(50);
System.out.println(buys);                  // [120, 300, 75, 50]
System.out.println(labels.get(1));         // SELL 15
System.out.println(inLots);                // [1, 2, 3]
System.out.println(openBuys);              // [BUY 120, BUY 300, BUY 75, BUY 50]
System.out.println(active.keySet().containsAll(List.of("ABC", "QRS")) + " " + active.size());   // true 2
```

## Troubleshooting

| Symptom | Fix |
|---|---|
| `IllegalArgumentException: element -1 does not satisfy the filter` | Add only what the filter accepts, or add to the collection itself |
| `UnsupportedOperationException` from `add` on a mapped view | Use `mappedCollection` with an inverse function, or add to the collection itself |

## See also

- [Error reference](../reference/errors.md#illegalargumentexception-does-not-satisfy-the-filter)
- [Views](../concepts/views.md)
