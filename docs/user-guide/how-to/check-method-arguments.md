# How to check a method's arguments

**Goal:** refuse an invalid argument at the start of a method, with the exception the JDK uses for it, in one line per check.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central, with `common-core` on the class path. The named forms below are new in 1.0.0, which removes the forms without a name; before it, `Preconditions`' messages do not name the argument.

## Steps

1. At the start of the method, check each argument with the `Preconditions` method for its kind of fault, giving its value and then its name. A check of one value returns it.

   ```java
   import com.soliscode.common.core.util.Preconditions;
   import java.time.LocalDate;
   import java.util.List;

   class Pricer {
       static double average(final List<Double> prices, final double weight) {
           Preconditions.notEmpty(prices, "prices");
           Preconditions.isValid(weight, "weight");
           Preconditions.greaterThan(weight, "weight", 0.0);
           return prices.stream().mapToDouble(Double::doubleValue).average().orElseThrow() * weight;
       }

       static long days(final LocalDate start, final LocalDate end) {
           Preconditions.nonEmptyDateRange(start, "start", end, "end");
           return java.time.temporal.ChronoUnit.DAYS.between(start, end);
       }
   }
   ```

2. Check each argument with its own call. There is no named form that checks several at once, and `notNull(a, b)` with a `String` `b` takes `b` as `a`'s name.

   ```java
   class Orders {
       private final String symbol;
       private final int quantity;

       Orders(final String symbolArg, final int quantityArg) {
           this.symbol = Preconditions.notNull(symbolArg, "symbol");
           this.quantity = quantityArg;
           Preconditions.greaterThan(quantityArg, "quantity", 0);
       }
   }
   ```

## Check that it worked

A valid call returns, and an invalid one throws before the method does any work, with a message that names the argument:

```java
System.out.println(Pricer.average(List.of(1.0, 3.0), 2.0));   // 4.0
System.out.println(Pricer.days(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 2)));   // 32
try {
    Pricer.days(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 1));
} catch (IllegalArgumentException e) {
    System.out.println(e.getMessage());   // end (2026-01-01) must be after start (2026-01-02)
}
try {
    Pricer.average(List.of(1.0), -1.0);
} catch (IllegalArgumentException e) {
    System.out.println(e.getMessage());   // weight must be greater than 0.0: -1.0
}
try {
    new Orders("ABC", 0);
} catch (IllegalArgumentException e) {
    System.out.println(e.getMessage());   // quantity must be greater than 0.0: 0.0
}
```

## See also

- [Error reference](../reference/errors.md#illegalargumentexception-from-preconditions)
- [Preconditions](../concepts/preconditions.md)
