# How to share a series between threads

**Goal:** a series that one or more threads write while others read it, with no lock in your own code.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.3, before the library was on Central), with `common-collection` on the class path
- An idea of how the series is written: mostly appended at the end, or changed anywhere

## Steps

1. Choose the implementation by how the series is written:
   - read far more often than changed, or only appended to at the end: `CopyOnWriteSeries`, whose readers take no lock;
   - changed often anywhere, or by several writers: `ReadWriteLockedSeries`.

   Declare it as a `ConcurrentSeries`, so that the other can replace it.

   ```java
   import com.soliscode.common.collection.series.ConcurrentSeries;
   import com.soliscode.common.collection.series.CopyOnWriteSeries;
   import com.soliscode.common.collection.series.ReadWriteLockedSeries;
   import com.soliscode.common.collection.series.Series;
   import java.time.LocalDate;

   ConcurrentSeries<LocalDate, Double> fixings = new CopyOnWriteSeries<>();
   ConcurrentSeries<LocalDate, Double> positions = new ReadWriteLockedSeries<>();
   ```

2. Write from any thread. Use the atomic methods for a write that depends on what is there: `merge`, `compute`, `putIfAbsent`, `replace(key, oldValue, newValue)`.

   ```java
   fixings.put(LocalDate.of(2026, 11, 9), 0.0312);
   fixings.put(LocalDate.of(2026, 11, 10), 0.0315);
   positions.merge(LocalDate.of(2026, 11, 10), 100.0, Double::sum);
   positions.merge(LocalDate.of(2026, 11, 10), -40.0, Double::sum);
   ```

   > **Note:** a function given to `compute` or `merge` runs under the series' write lock. Keep it short, and don't write to the same series from it: that throws `IllegalStateException`.

3. Read from any thread, with the methods you would use on a plain series.

   ```java
   Double rate = fixings.valueAsOf(LocalDate.of(2026, 11, 12));
   ```

4. To read by position, or to read several things that must agree, take a `snapshot()` and read that. Two calls on the live series may see two states, if another thread writes between them.

   ```java
   Series<LocalDate, Double> frozen = fixings.snapshot();
   LocalDate lastKey = frozen.keyAt(frozen.size() - 1);
   Double lastValue = frozen.valueAt(frozen.size() - 1);
   ```

5. To replace the whole series at once, build a new one and publish it, rather than `clear` and `putAll`, which a reader can see between.

   ```java
   java.util.concurrent.atomic.AtomicReference<ConcurrentSeries<LocalDate, Double>> curve =
           new java.util.concurrent.atomic.AtomicReference<>(fixings);
   ConcurrentSeries<LocalDate, Double> rebuilt = new CopyOnWriteSeries<>(fixings);
   rebuilt.put(LocalDate.of(2026, 11, 11), 0.0318);
   curve.set(rebuilt);
   ```

## Check that it worked

```java
System.out.println(rate + " " + positions);              // 0.0315 {2026-11-10=60.0}
System.out.println(lastKey + " = " + lastValue);         // 2026-11-10 = 0.0315
System.out.println(curve.get().size() + " " + fixings.size());   // 3 2
```

A snapshot does not change when the series does: write to `fixings` after step 4, and `frozen` still holds the two points it had.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `UnsupportedOperationException` from an entry's `setValue` | Entries are immutable snapshots. Write through the series: `put` or `replace` |
| `UnsupportedOperationException: a snapshot of a concurrent series is immutable` | Write to the series, not to its snapshot |
| A `CopyOnWriteSeries` makes a lot of garbage | It copies its arrays on every change but an append. Use a `ReadWriteLockedSeries` |

## See also

- [Error reference](../reference/errors.md#illegalstateexception-write-from-inside-an-operation-of-this-series)
- [Concurrent series](../concepts/concurrent-series.md)
