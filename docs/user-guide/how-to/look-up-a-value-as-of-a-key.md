# How to look up a value as of a key

**Goal:** record a value that holds from the key it is set at until the next one (a rate, a price, a setting), and find the value in force at any key in between.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.3, before the library was on Central), with `common-collection` on the class path
- Keys that are `Comparable`, such as `LocalDate` or `Instant`, or a `Comparator` for them

## Steps

1. Make a series. For one built in key order and then read, a `ParallelArraySeries`.

   ```java
   import com.soliscode.common.collection.series.ParallelArraySeries;
   import com.soliscode.common.collection.series.Series;
   import java.time.LocalDate;
   import java.util.Map;

   Series<LocalDate, Double> rate = new ParallelArraySeries<>();
   ```

2. Put a point at each key where the value changes. A key after the last is appended in constant time; a key already present has its value replaced.

   ```java
   rate.put(LocalDate.of(2026, 1, 1), 3.10);
   rate.put(LocalDate.of(2026, 4, 1), 3.25);
   rate.put(LocalDate.of(2026, 7, 1), 3.40);
   ```

3. Ask for the value as of a key with `valueAsOf`. It returns `null` before the first key, so check for it if a key may come that early.

   ```java
   Double onMay15 = rate.valueAsOf(LocalDate.of(2026, 5, 15));
   Double tooEarly = rate.valueAsOf(LocalDate.of(2025, 12, 31));
   ```

   > **Note:** `get(key)` is an exact match, as on any `Map`: `rate.get(LocalDate.of(2026, 5, 15))` is `null`. If you need the key the value was set at too, use `floorEntry(key)`.

4. To know since when the value has held, ask for the point itself.

   ```java
   Map.Entry<LocalDate, Double> inForce = rate.floorEntry(LocalDate.of(2026, 5, 15));
   ```

## Check that it worked

```java
System.out.println(onMay15 + " " + tooEarly);                       // 3.25 null
System.out.println(inForce.getKey() + " = " + inForce.getValue());  // 2026-04-01 = 3.25
```

## Troubleshooting

| Symptom | Fix |
|---|---|
| `NullPointerException: value` from `put` | A series holds no `null` value. To end a value, put the value that follows, or `remove` the key |
| The answer is the value before the one you expected | Check the key's time zone or time of day: `valueAsOf` takes the point at or before the key, by the keys' order |

## See also

- [Error reference](../reference/errors.md#nullpointerexception-naming-an-argument)
- [Series](../concepts/series.md)
