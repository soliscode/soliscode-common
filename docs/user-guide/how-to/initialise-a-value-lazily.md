# How to compute a value once, on first use

**Goal:** a value that is costly to make (a parsed table, a connection, a cache) made only when first needed, once, and shared by every thread after.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.3, before the library was on Central), with `common-core` on the class path
- A supplier that makes the value and never returns `null`

## Steps

1. Hold an `Initializer` in a `final` field, made with the supplier. Making it does not call the supplier.

   ```java
   import com.soliscode.common.core.util.Initializer;
   import java.util.Map;

   class Holidays {
       static int loads = 0;
       private final Initializer<Map<String, String>> table = new Initializer<>(() -> {
           loads++;
           return Map.of("2026-12-25", "Christmas Day");
       });

       String name(final String date) {
           return table.get().getOrDefault(date, "");
       }
   }
   ```

2. Call `get()` wherever you need the value. The first call makes it; every later call, on any thread, returns the same object without a lock.

   ```java
   Holidays holidays = new Holidays();
   String first = holidays.name("2026-12-25");
   String second = holidays.name("2026-12-26");
   ```

3. Let a failure propagate. What the supplier throws reaches the caller unchanged, and nothing is kept, so the next `get()` tries again.

   > **Note:** a supplier that returns `null` is refused with `NullPointerException("the supplier returned null")`. For a value that may be absent, make the type an `Optional`.

## Check that it worked

The supplier ran once, for two calls:

```java
System.out.println(first + "|" + second + "| loads: " + Holidays.loads);   // Christmas Day|| loads: 1
```

## See also

- [Error reference](../reference/errors.md#nullpointerexception-the-supplier-returned-null)
- [Lazy initialisation](../concepts/lazy-initialisation.md)
