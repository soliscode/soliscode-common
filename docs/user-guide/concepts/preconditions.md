# Preconditions

**In brief:** `Preconditions` checks a method's arguments in one line each, and throws the exception the JDK uses for each kind of fault: `NullPointerException` for a `null`, `IllegalArgumentException` for a value out of range. `Predicates` holds stock predicates.

## What it is

`com.soliscode.common.core.util.Preconditions` has a static method for each check. Each returns nothing, and throws if the check fails:

| Method | Throws | When |
|---|---|---|
| `notNull(Object...)` | `NullPointerException` | Any argument is `null`. With several, the message is the position of the first `null`, such as `[1]` |
| `notNegative(int)`, `notNegative(double)` | `IllegalArgumentException` | The value is below 0 |
| `isValid(double...)` | `IllegalArgumentException` | Any value is `NaN` or infinite |
| `notEmpty(Collection)` | `NullPointerException`, `IllegalArgumentException` | The collection is `null`, or empty |
| `nonEmptyDateRange(LocalDate, LocalDate)` | `IllegalArgumentException` | The end is not after the start |
| `lessThan`, `lessThanOrEqual`, `greaterThan`, `greaterThanOrEqual` (`double, double`) | `IllegalArgumentException` | The first is not less than (or not greater than, …) the second |

The messages give the value that failed, not the name of the argument: `value: -1 cannot be negative`. The [error reference](../reference/errors.md#illegalargumentexception-from-preconditions) lists them.

`com.soliscode.common.core.util.Predicates` has `alwaysTrue()` and `alwaysFalse()`, for a default filter, and `even()` and `odd()`, which test an `Integer`'s parity. They are right from 0.1.7; in 0.1.6 and earlier they test `i / 2`, not the remainder, and give wrong answers ([troubleshooting](../troubleshooting.md#predicateseven-and-odd-give-the-wrong-answers-in-016-and-earlier)).

```mermaid
flowchart LR
    C[caller] --> M["your method(n, list)"]
    M --> P1["notNegative(n)"]
    M --> P2["notEmpty(list)"]
    P1 -->|fails| E[IllegalArgumentException]
    P2 -->|passes| W[the method's work]
```

## Why it works this way

A method that checks its arguments first fails where the fault is, with a message that says what was wrong, rather than later, somewhere else, with a wrong answer or a `NullPointerException` from deep inside. The checks are one line each so that writing them costs less than leaving them out.

The SolisCode libraries refuse an invalid argument with an exception that names it. `Preconditions` does not name the argument yet; where the name matters, give the check its own message: `Objects.requireNonNull(key, "key")`, or `if (n < 0) throw new IllegalArgumentException("n: " + n + " is negative")`. The libraries' own collections do that.

## How it relates to other concepts

- **[Builders](builders.md):** a builder's `validate()` and `build()` are where its fields are checked, often with these methods.
- **[Error reference](../reference/errors.md):** the messages the checks throw.

## Common misconceptions

- **"`notNull(x)` says which argument was `null`."** With one argument, its exception has no message. Use `Objects.requireNonNull(x, "x")`.

## See also

- How-to: [How to check a method's arguments](../how-to/check-method-arguments.md)
- Reference: [Error reference](../reference/errors.md#illegalargumentexception-from-preconditions)
