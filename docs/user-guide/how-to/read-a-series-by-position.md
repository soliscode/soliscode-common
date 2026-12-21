# How to read a series by position

**Goal:** read the points of a series as you would a list, by index: the last 3 points before a date, the neighbours either side of a key, or every point from a key's position on.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.3, before the library was on Central), with `common-collection` on the class path
- A series, such as one from [How to look up a value as of a key](look-up-a-value-as-of-a-key.md)

## Steps

1. Read a point by index with `keyAt`, `valueAt` or `entryAt`, from 0 to `size() - 1`.

   ```java
   import com.soliscode.common.collection.series.ParallelArraySeries;
   import com.soliscode.common.collection.series.Series;
   import java.util.Map;

   Series<Integer, String> s = new ParallelArraySeries<>();
   for (int day = 1; day <= 10; day++) {
       s.put(day * 10, "v" + day);
   }
   String first = s.valueAt(0);
   Integer lastKey = s.keyAt(s.size() - 1);
   ```

2. Find the index of a key, or of its neighbour. `floorIndex` and `lowerIndex` give `-1` when there is no such point, `ceilingIndex` and `higherIndex` give `size()`, so the results are always valid ends of a range.

   ```java
   int i = s.ceilingIndex(55);     // the first point at or after 55
   int f = s.floorIndex(55);       // the last point at or before 55
   int k = s.indexOfKey(55);       // -(insertion point) - 1, since 55 is absent
   ```

3. Take a range by index with `subSeries(fromIndex, toIndex)`: a view, itself a `Series`. The 3 points before 55:

   ```java
   Series<Integer, String> before = s.subSeries(Math.max(0, i - 3), i);
   ```

4. Step from a key with `offsetEntry`: `1` is the next point on, `-1` the one before. It returns `null` past either end.

   ```java
   Map.Entry<Integer, String> next = s.offsetEntry(50, 1);
   Map.Entry<Integer, String> none = s.offsetEntry(100, 1);
   ```

   > **Note:** on a series with `Integer` keys, `subSeries(10, 20)` is by index. For the keys 10 to 20, use `subMap(10, 20)`. On a series shared between threads, read by position from a `snapshot()` ([How to share a series between threads](share-a-series-between-threads.md)).

## Check that it worked

```java
System.out.println(first + " " + lastKey);                 // v1 100
System.out.println(i + " " + f + " " + k);                 // 5 4 -6
System.out.println(before);                                // {30=v3, 40=v4, 50=v5}
System.out.println(next + " " + none);                     // 60=v6 null
```

## Troubleshooting

| Symptom | Fix |
|---|---|
| `IndexOutOfBoundsException: index: 10, size: 10` | Indexes run to `size() - 1`. Check the index, or use an index search, which never gives one outside `[-1, size()]` |

## See also

- [Error reference](../reference/errors.md#indexoutofboundsexception)
- [Series](../concepts/series.md)
