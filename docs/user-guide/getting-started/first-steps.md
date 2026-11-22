# First steps

In this tutorial you keep a list of trade prices sorted as they arrive, ask it for the prices near a value, and record a rate that changes over time, so that you can ask what it was on any date. It takes about **15 minutes**.

**You learn how to:**
- keep a list sorted as you add to it, with `SortedArrayList`
- find the elements near a value, and a range of them, without searching yourself
- look up the value of a series "as of" a date, with `ParallelArraySeries`

**Before you begin:** [install SolisCode Common](installation.md), and have a Maven project on Java 25 with the `common-collection` dependency added.

Make a class with a `main` method, and put the code of each step in it, after the code of the step before:

```java
import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.list.SortedList;
import com.soliscode.common.collection.series.ParallelArraySeries;
import com.soliscode.common.collection.series.Series;
import java.time.LocalDate;
```

## Step 1: Keep prices sorted as they arrive

A `SortedArrayList` is a `List` that puts each element where it belongs. Add the prices in any order:

```java
SortedList<Integer> prices = new SortedArrayList<>();
prices.add(105);
prices.add(98);
prices.add(110);
prices.add(101);
System.out.println(prices);
```

Run it. You should see:

```text
[98, 101, 105, 110]
```

## Step 2: Ask for the prices near a value

A sorted list answers questions about order directly. `floor` is the greatest element at or below a value, `ceiling` the least at or above it, and `tailList` the elements from a value on:

```java
System.out.println(prices.floor(104));
System.out.println(prices.ceiling(104));
System.out.println(prices.tailList(101));
```

You should see:

```text
101
105
[101, 105, 110]
```

> **What just happened?** `floor` and `ceiling` found their answers by binary search, and `tailList` returned a view of the list, not a copy: what you add or remove through the view changes `prices` too. For the full story, see [Sorted lists](../concepts/sorted-lists.md).

## Step 3: Record a rate that changes over time

A rate is set on some dates and holds until the next one. A `Series` holds one value per key, in key order, and `valueAsOf` gives the value at the latest key at or before the one you ask for:

```java
Series<LocalDate, Double> rate = new ParallelArraySeries<>();
rate.put(LocalDate.of(2026, 1, 1), 3.10);
rate.put(LocalDate.of(2026, 4, 1), 3.25);
rate.put(LocalDate.of(2026, 7, 1), 3.40);

System.out.println(rate.valueAsOf(LocalDate.of(2026, 5, 15)));
System.out.println(rate.get(LocalDate.of(2026, 5, 15)));
System.out.println(rate.keyAt(0) + " to " + rate.lastKey());
```

You should see:

```text
3.25
null
2026-01-01 to 2026-07-01
```

`get` found nothing, because no rate was set on 15 May: a series is a `NavigableMap`, and `get` is an exact match, as it is on any map. `valueAsOf` is the question "what was the rate then?". `keyAt(0)` reads the series by position, as you would a list.

## Summary

You have kept a list sorted as it grew, asked it for neighbours and a range, and recorded a rate to look up as of any date. On the way you learned to:
- keep a list sorted as you add to it, with `SortedArrayList`
- find the elements near a value, and a range of them, without searching yourself
- look up the value of a series "as of" a date, with `ParallelArraySeries`

The complete code for this tutorial:

```java
import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.list.SortedList;
import com.soliscode.common.collection.series.ParallelArraySeries;
import com.soliscode.common.collection.series.Series;
import java.time.LocalDate;

public class FirstSteps {
    public static void main(String[] args) {
        SortedList<Integer> prices = new SortedArrayList<>();
        prices.add(105);
        prices.add(98);
        prices.add(110);
        prices.add(101);
        System.out.println(prices);

        System.out.println(prices.floor(104));
        System.out.println(prices.ceiling(104));
        System.out.println(prices.tailList(101));

        Series<LocalDate, Double> rate = new ParallelArraySeries<>();
        rate.put(LocalDate.of(2026, 1, 1), 3.10);
        rate.put(LocalDate.of(2026, 4, 1), 3.25);
        rate.put(LocalDate.of(2026, 7, 1), 3.40);

        System.out.println(rate.valueAsOf(LocalDate.of(2026, 5, 15)));
        System.out.println(rate.get(LocalDate.of(2026, 5, 15)));
        System.out.println(rate.keyAt(0) + " to " + rate.lastKey());
    }
}
```

## See also

- [Next steps](next-steps.md)
- [API reference](../reference/api.md)
