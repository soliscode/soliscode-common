# How to check a method's arguments

**Goal:** refuse an invalid argument at the start of a method, with the exception the JDK uses for it, in one line per check.

## Before you start

- SolisCode Common 0.1.1 or later, with `common-core` on the class path

## Steps

1. At the start of the method, check each argument with the `Preconditions` method for its kind of fault.

   ```java
   import com.soliscode.common.core.util.Preconditions;
   import java.time.LocalDate;
   import java.util.List;

   class Pricer {
       static double average(final List<Double> prices, final double weight) {
           Preconditions.notEmpty(prices);
           Preconditions.isValid(weight);
           Preconditions.greaterThan(weight, 0.0);
           return prices.stream().mapToDouble(Double::doubleValue).average().orElseThrow() * weight;
       }

       static long days(final LocalDate start, final LocalDate end) {
           Preconditions.notNull(start, end);
           Preconditions.nonEmptyDateRange(start, end);
           return java.time.temporal.ChronoUnit.DAYS.between(start, end);
       }
   }
   ```

2. Where the message must name the argument, write the check with its own message. `Preconditions`' messages give the value, not the name.

   ```java
   class Orders {
       static void place(final String symbol, final int quantity) {
           java.util.Objects.requireNonNull(symbol, "symbol");
           if (quantity <= 0) {
               throw new IllegalArgumentException("quantity: " + quantity + " must be positive");
           }
       }
   }
   ```

   > **Note:** `Predicates.even()` and `odd()` give wrong answers until #52 is released. Write `i -> i % 2 == 0` meanwhile.

## Check that it worked

A valid call returns, and an invalid one throws before the method does any work:

```java
System.out.println(Pricer.average(List.of(1.0, 3.0), 2.0));   // 4.0
System.out.println(Pricer.days(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 2)));   // 32
try {
    Pricer.days(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 1));
} catch (IllegalArgumentException e) {
    System.out.println(e.getMessage());   // [2026-01-02,2026-01-01] is not a valid date range
}
```

## See also

- [Error reference](../reference/errors.md#illegalargumentexception-from-preconditions)
- [Preconditions](../concepts/preconditions.md)
