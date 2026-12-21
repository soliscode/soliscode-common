# How to walk a sorted list range by range

**Goal:** split a sorted list into consecutive ranges of values (the trades of each hour, the readings of each day) in one pass over the list, not one search per range.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.4, before the library was on Central), with `common-collection` on the class path
- A `List` sorted by the value you split on

## Steps

1. If the elements are themselves the values to split on, make a `ListCursor` at the start of the list.

   ```java
   import com.soliscode.common.collection.list.ListCursor;
   import com.soliscode.common.collection.list.MappedListCursor;
   import java.util.Comparator;
   import java.util.List;

   List<Integer> minutes = List.of(3, 15, 59, 61, 70, 125, 130);
   ListCursor<Integer> cursor = ListCursor.fromStart(minutes);
   ```

2. Ask it for each range in turn, from its lower value (inclusive) to its upper value (exclusive). Each search starts where the last ended, so the whole walk takes linear time.

   ```java
   for (int hour = 0; hour < 3; hour++) {
       List<Integer> inHour = cursor.subList(hour * 60, (hour + 1) * 60);
       System.out.println("hour " + hour + ": " + inHour);
   }
   ```

3. If the list holds objects ordered by one of their fields, make a `MappedListCursor`, with a function to that field and its comparator.

   ```java
   record Reading(int minute, double value) { }

   List<Reading> readings = List.of(new Reading(5, 1.0), new Reading(65, 2.0), new Reading(70, 3.0));
   MappedListCursor<Reading, Integer> byMinute =
           new MappedListCursor<>(readings, Reading::minute, Comparator.naturalOrder());
   List<Reading> secondHour = byMinute.subList(60, 120);
   ```

   > **Note:** a `null` bound is refused with `NullPointerException` naming it. The ranges are fastest walked in order; walking back is allowed, and costs what the move costs.

## Check that it worked

Each value falls in exactly one range:

```java
System.out.println(secondHour.size());   // 2
```

The loop of step 2 prints:

```text
hour 0: [3, 15, 59]
hour 1: [61, 70]
hour 2: [125, 130]
```

## See also

- [API reference](../reference/api.md)
- [Sorted lists](../concepts/sorted-lists.md)
