# Preconditions

**In brief:** `Preconditions` checks a method's arguments in one line each, and throws the exception the JDK uses for each kind of fault: `NullPointerException` for a `null`, `IllegalArgumentException` for a value out of range. `Predicates` holds stock predicates.

## What it is

`com.soliscode.common.core.util.Preconditions` has a static method for each check. Each takes the argument's value and then its name, as `Objects.requireNonNull(value, message)` does, and throws if the check fails, with a message that names the argument and gives the value refused. A check of one value returns it, so a constructor can check and assign in one line: `this.list = Preconditions.notNull(listArg, "list");`.

| Method (from 0.1.8) | Throws | When | Message |
|---|---|---|---|
| `notNull(value, name)` | `NullPointerException` | The value is `null` | `list must not be null` |
| `notNegative(int value, name)`, `notNegative(double value, name)` | `IllegalArgumentException` | The value is below 0, or NaN | `initialCapacity must be 0 or more: -1` |
| `isValid(double value, name)` | `IllegalArgumentException` | The value is NaN or infinite | `rate must be finite: NaN` |
| `notEmpty(collection, name)` | `NullPointerException`, `IllegalArgumentException` | The collection is `null`, or empty | `dates must not be null`, `dates must not be empty` |
| `nonEmptyDateRange(start, startName, end, endName)` | `NullPointerException`, `IllegalArgumentException` | A date is `null`, or the end is not after the start | `end (2026-01-01) must be after start (2026-01-02)` |
| `lessThan`, `lessThanOrEqual`, `greaterThan`, `greaterThanOrEqual` `(x, xName, y, yName)` | `IllegalArgumentException` | The comparison does not hold, or either value is NaN | `low (2.0) must be less than high (1.0)` |
| The same four, `(x, xName, bound)`, for a constant bound | `IllegalArgumentException` | The comparison does not hold, or `x` is NaN | `weight must be greater than 0.0: -1.0` |

The forms without a name, from before 0.1.8 (`notNull(Object...)`, `notNegative(int)`, `isValid(double...)`, `notEmpty(Collection)`, `nonEmptyDateRange(LocalDate, LocalDate)` and the comparisons of two `double`s), are deprecated. They still work as they did: their messages give the value but not the name (`value: -1 cannot be negative`), and their `notNegative(double)` and comparisons let NaN pass. The [error reference](../reference/errors.md#illegalargumentexception-from-preconditions) lists the messages.

`com.soliscode.common.core.util.Predicates` has `alwaysTrue()` and `alwaysFalse()`, for a default filter, and `even()` and `odd()`, which test an `Integer`'s parity. They are right from 0.1.7; in 0.1.6 and earlier they test `i / 2`, not the remainder, and give wrong answers ([troubleshooting](../troubleshooting.md#predicateseven-and-odd-give-the-wrong-answers-in-016-and-earlier)).

```mermaid
flowchart LR
    C[caller] --> M["your method(n, list)"]
    M --> P1["notNegative(n, #quot;n#quot;)"]
    M --> P2["notEmpty(list, #quot;list#quot;)"]
    P1 -->|fails| E[IllegalArgumentException]
    P2 -->|passes| W[the method's work]
```

## Why it works this way

A method that checks its arguments first fails where the fault is, with a message that says what was wrong, rather than later, somewhere else, with a wrong answer or a `NullPointerException` from deep inside. The checks are one line each so that writing them costs less than leaving them out.

The SolisCode libraries refuse an invalid argument with an exception that names it, so that the message says which argument was wrong without a look at the code. The name comes after the value so that a check reads like `Objects.requireNonNull(value, message)`. The libraries' own classes check their arguments this way.

## How it relates to other concepts

- **[Builders](builders.md):** a builder's `validate()` and `build()` are where its fields are checked, often with these methods.
- **[Error reference](../reference/errors.md):** the messages the checks throw.

## Common misconceptions

- **"The deprecated `notNull(x)` says which argument was `null`."** With one argument, its exception has no message, and with several only the position, such as `[1]`. Use `notNull(x, "x")`, once for each argument.
- **"`notNull(a, b)` checks both."** If `b`'s type is `String`, or `b` is the `null` literal, it calls the named form from 0.1.8: it checks `a` and takes `b` as its name. Check each argument with its own call.

## See also

- How-to: [How to check a method's arguments](../how-to/check-method-arguments.md)
- Reference: [Error reference](../reference/errors.md#illegalargumentexception-from-preconditions)
