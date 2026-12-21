# How to make a sorted list read-only or synchronized

**Goal:** hand a `SortedList` to code that must not change it, or share one between threads, keeping every `SortedList` method on the view.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.5, before the library was on Central), with `common-collection` on the class path: in earlier releases the views' `descendingList()` escaped them
- A `SortedList`, such as a `SortedArrayList`

## Steps

1. For a read-only view, wrap the list with `Views.unmodifiableSortedList`. Every change through it, or through its sub-lists, descending list and iterators, throws `UnsupportedOperationException`. It still shows the list's changes.

   ```java
   import com.soliscode.common.collection.list.SortedArrayList;
   import com.soliscode.common.collection.list.SortedList;
   import com.soliscode.common.collection.view.Views;
   import java.util.List;

   SortedList<Integer> prices = new SortedArrayList<>(List.of(101, 98, 105));
   SortedList<Integer> readOnly = Views.unmodifiableSortedList(prices);
   ```

2. For a view to share between threads, wrap it with `Views.synchronizedSortedList`. Each call holds the view's lock; its sub-lists and descending list hold the same lock. Then use only the view, never the list itself.

   ```java
   SortedList<Integer> shared = Views.synchronizedSortedList(new SortedArrayList<>());
   shared.add(5);
   shared.add(3);
   ```

3. Hold the view's lock around anything that takes more than one call: an iteration, a stream, or a check followed by an action.

   ```java
   int total = 0;
   synchronized (shared) {
       for (int p : shared) {
           total += p;
       }
   }
   ```

   > **Note:** to lock on an object of your own, pass it: `Views.synchronizedSortedList(list, mutex)`, and hold that object's lock instead.

## Check that it worked

```java
try {
    readOnly.add(110);
} catch (UnsupportedOperationException e) {
    System.out.println("refused");          // refused
}
prices.add(99);
System.out.println(readOnly + " " + readOnly.floor(100));   // [98, 99, 101, 105] 99
System.out.println(shared + " " + total);                   // [3, 5] 8
```

## See also

- [API reference](../reference/api.md)
- [Views](../concepts/views.md)
