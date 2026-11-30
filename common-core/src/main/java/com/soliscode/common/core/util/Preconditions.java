/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.util;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Objects;

import org.jspecify.annotations.Nullable;


/// Checks of method arguments, each in one line, that refuse an invalid argument with an exception whose message
/// names it and gives the value refused.
///
/// A `null` is refused with a `NullPointerException`, any other invalid value with an `IllegalArgumentException`.
/// Each check takes the argument's name after its value, as `Objects.requireNonNull(Object, String)` does, and those
/// that check one value return it:
///
/// ```java
/// Pricer(final List<Double> pricesArg, final double weightArg) {
///     this.prices = Preconditions.notEmpty(pricesArg, "prices");
///     this.weight = Preconditions.isValid(weightArg, "weight");
///     Preconditions.greaterThan(weightArg, "weight", 0.0);
/// }
/// ```
///
/// `new Pricer(List.of(1.0), -1.0)` throws `IllegalArgumentException` with the message
/// `weight must be greater than 0.0: -1.0`.
///
/// The forms without a name, kept from before 0.1.8, are deprecated: their messages do not name the argument.
///
/// @author evanbergstrom
/// @since 1.0.0
public final class Preconditions {

    private Preconditions() {
    }

    /// Checks that an argument is not `null`.
    ///
    /// @param <T> the type of the argument
    /// @param value the argument's value
    /// @param name the argument's name, for the message
    /// @return `value`
    /// @throws NullPointerException if `value` is `null`, with the message `<name> must not be null`
    /// @since 0.1.8
    public static <T> T notNull(final @Nullable T value, final String name) {
        if (value == null) {
            throw new NullPointerException(name + " must not be null");
        }
        return value;
    }

    /// Checks that object references are not `null`.
    ///
    /// @param objects the object references to check
    /// @throws NullPointerException if any of them is `null`: with one reference, with no message; with several,
    ///     with the position of the first `null`, such as `[1]`
    /// @deprecated The message does not name the argument. Use [#notNull(Object, String)], once for each argument.
    @Deprecated(since = "0.1.8")
    public static void notNull(final Object... objects) {
        if (objects.length == 1) {
            Objects.requireNonNull(objects[0]);
        } else {
            for (int i = 0; i < objects.length; i++) {
                Object obj = objects[i];
                Objects.requireNonNull(obj, "[" + i + "]");
            }
        }
    }

    /// Checks that an `int` argument is not negative.
    ///
    /// @param value the argument's value
    /// @param name the argument's name, for the message
    /// @return `value`
    /// @throws IllegalArgumentException if `value` is below 0, with the message `<name> must be 0 or more: <value>`
    /// @since 0.1.8
    public static int notNegative(final int value, final String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be 0 or more: " + value);
        }
        return value;
    }

    /// Checks that a `double` argument is not negative and not NaN. Both `0.0` and `-0.0` pass.
    ///
    /// @param value the argument's value
    /// @param name the argument's name, for the message
    /// @return `value`
    /// @throws IllegalArgumentException if `value` is below 0 or NaN, with the message
    ///     `<name> must be 0 or more: <value>`
    /// @since 0.1.8
    public static double notNegative(final double value, final String name) {
        if (!(value >= 0)) {
            throw new IllegalArgumentException(name + " must be 0 or more: " + value);
        }
        return value;
    }

    /// Checks that a `double` value is not negative. NaN passes.
    ///
    /// @param value the value to check
    /// @throws IllegalArgumentException if `value` is below 0, with the message `value: <value> cannot be negative.`
    /// @deprecated The message does not name the argument, and NaN passes. Use [#notNegative(double, String)].
    @Deprecated(since = "0.1.8")
    public static void notNegative(final double value) {
        if (value < 0) {
            throw new IllegalArgumentException("value: " + value + " cannot be negative.");
        }
    }

    /// Checks that an `int` value is not negative.
    ///
    /// @param value the value to check
    /// @throws IllegalArgumentException if `value` is below 0, with the message `value: <value> cannot be negative`
    /// @deprecated The message does not name the argument. Use [#notNegative(int, String)].
    @Deprecated(since = "0.1.8")
    public static void notNegative(final int value) {
        if (value < 0) {
            throw new IllegalArgumentException("value: " + value + " cannot be negative");
        }
    }

    /// Checks that a `double` argument is finite: not NaN and not infinite.
    ///
    /// @param value the argument's value
    /// @param name the argument's name, for the message
    /// @return `value`
    /// @throws IllegalArgumentException if `value` is NaN or infinite, with the message
    ///     `<name> must be finite: <value>`
    /// @since 0.1.8
    public static double isValid(final double value, final String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite: " + value);
        }
        return value;
    }

    /// Checks that `double` values are finite: not NaN and not infinite.
    ///
    /// @param values the values to check
    /// @throws IllegalArgumentException if any value is NaN or infinite, with the message
    ///     `Invalid parameter value: <value>`
    /// @deprecated The message does not name the argument. Use [#isValid(double, String)], once for each argument.
    @Deprecated(since = "0.1.8")
    public static void isValid(final double... values) {
        for (final double value: values) {
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new IllegalArgumentException("Invalid parameter value: " + value);
            }
        }
    }

    /// Checks that a collection argument is not `null` and not empty.
    ///
    /// @param <C> the type of the collection
    /// @param collection the argument's value
    /// @param name the argument's name, for the message
    /// @return `collection`
    /// @throws NullPointerException if `collection` is `null`, with the message `<name> must not be null`
    /// @throws IllegalArgumentException if `collection` is empty, with the message `<name> must not be empty`; its
    ///     `toString` is not called
    /// @since 0.1.8
    public static <C extends Collection<?>> C notEmpty(final @Nullable C collection, final String name) {
        if (collection == null) {
            throw new NullPointerException(name + " must not be null");
        }
        if (collection.isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty");
        }
        return collection;
    }

    /// Checks that a collection is not empty.
    ///
    /// @param collection the collection to check
    /// @throws IllegalArgumentException if `collection` is empty, with the message `Collection cannot be empty`
    /// @throws NullPointerException if `collection` is `null`, with no message
    /// @deprecated The messages do not name the argument. Use [#notEmpty(Collection, String)].
    @Deprecated(since = "0.1.8")
    public static void notEmpty(final Collection<?> collection) {
        Objects.requireNonNull(collection);
        if (collection.isEmpty()) {
            throw new IllegalArgumentException("Collection cannot be empty");
        }
    }

    /// Checks that two date arguments make a non-empty range: the end is after the start.
    ///
    /// @param start the start date's value
    /// @param startName the start date's name, for the message
    /// @param end the end date's value
    /// @param endName the end date's name, for the message
    /// @throws NullPointerException if `start` or `end` is `null`, with the message `<name> must not be null`
    /// @throws IllegalArgumentException if `end` is not after `start`, with the message
    ///     `<endName> (<end>) must be after <startName> (<start>)`
    /// @since 0.1.8
    public static void nonEmptyDateRange(final @Nullable LocalDate start, final String startName,
            final @Nullable LocalDate end, final String endName) {
        final LocalDate from = notNull(start, startName);
        final LocalDate to = notNull(end, endName);
        if (!to.isAfter(from)) {
            throw new IllegalArgumentException(endName + " (" + to + ") must be after " + startName
                    + " (" + from + ")");
        }
    }

    /// Checks that two dates make a non-empty range: the end date is after the start date.
    ///
    /// @param startDate the start date of the range
    /// @param endDate the end date of the range
    /// @throws NullPointerException if either date is `null`, with the JVM's message
    /// @throws IllegalArgumentException if `endDate` is not after `startDate`, with the message
    ///     `[<startDate>,<endDate>] is not a valid date range`
    /// @deprecated The messages do not name the arguments. Use
    ///     [#nonEmptyDateRange(LocalDate, String, LocalDate, String)].
    @Deprecated(since = "0.1.8")
    public static void nonEmptyDateRange(final LocalDate startDate, final LocalDate endDate) {
        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException("[" + startDate + "," + endDate + "] is not a valid date range");
        }
    }

    /// Checks that one argument is less than another. NaN on either side fails.
    ///
    /// @param x the first argument's value
    /// @param xName the first argument's name, for the message
    /// @param y the second argument's value
    /// @param yName the second argument's name, for the message
    /// @throws IllegalArgumentException unless `x < y`, with the message
    ///     `<xName> (<x>) must be less than <yName> (<y>)`
    /// @since 0.1.8
    public static void lessThan(final double x, final String xName, final double y, final String yName) {
        if (!(x < y)) {
            throw comparisonFailed(x, xName, "less than", y, yName);
        }
    }

    /// Checks that an argument is less than a bound. NaN fails.
    ///
    /// @param x the argument's value
    /// @param xName the argument's name, for the message
    /// @param bound the bound
    /// @throws IllegalArgumentException unless `x < bound`, with the message `<xName> must be less than <bound>: <x>`
    /// @since 0.1.8
    public static void lessThan(final double x, final String xName, final double bound) {
        if (!(x < bound)) {
            throw boundFailed(x, xName, "less than", bound);
        }
    }

    /// Checks that the first argument is less than the second. NaN on either side passes.
    ///
    /// @param x the first argument
    /// @param y the second argument
    /// @throws IllegalArgumentException if `x >= y`
    /// @deprecated The message does not name the arguments, and NaN passes. Use
    ///     [#lessThan(double, String, double, String)] or [#lessThan(double, String, double)].
    @Deprecated(since = "0.1.8")
    public static void lessThan(final double x, final double y) {
        if (x >= y) {
            throw new IllegalArgumentException("the first argument [" + x
                    + "] is not less than the second argument [" + y + "]");
        }
    }

    /// Checks that one argument is greater than another. NaN on either side fails.
    ///
    /// @param x the first argument's value
    /// @param xName the first argument's name, for the message
    /// @param y the second argument's value
    /// @param yName the second argument's name, for the message
    /// @throws IllegalArgumentException unless `x > y`, with the message
    ///     `<xName> (<x>) must be greater than <yName> (<y>)`
    /// @since 0.1.8
    public static void greaterThan(final double x, final String xName, final double y, final String yName) {
        if (!(x > y)) {
            throw comparisonFailed(x, xName, "greater than", y, yName);
        }
    }

    /// Checks that an argument is greater than a bound. NaN fails.
    ///
    /// @param x the argument's value
    /// @param xName the argument's name, for the message
    /// @param bound the bound
    /// @throws IllegalArgumentException unless `x > bound`, with the message
    ///     `<xName> must be greater than <bound>: <x>`
    /// @since 0.1.8
    public static void greaterThan(final double x, final String xName, final double bound) {
        if (!(x > bound)) {
            throw boundFailed(x, xName, "greater than", bound);
        }
    }

    /// Checks that the first argument is greater than the second. NaN on either side passes.
    ///
    /// @param x the first argument
    /// @param y the second argument
    /// @throws IllegalArgumentException if `x <= y`
    /// @deprecated The message does not name the arguments, and NaN passes. Use
    ///     [#greaterThan(double, String, double, String)] or [#greaterThan(double, String, double)].
    @Deprecated(since = "0.1.8")
    public static void greaterThan(final double x, final double y) {
        if (x <= y) {
            throw new IllegalArgumentException("the first argument [" + x
                + "] is not greater than the second argument [" + y + "]");
        }
    }

    /// Checks that one argument is less than or equal to another. NaN on either side fails.
    ///
    /// @param x the first argument's value
    /// @param xName the first argument's name, for the message
    /// @param y the second argument's value
    /// @param yName the second argument's name, for the message
    /// @throws IllegalArgumentException unless `x <= y`, with the message
    ///     `<xName> (<x>) must be less than or equal to <yName> (<y>)`
    /// @since 0.1.8
    public static void lessThanOrEqual(final double x, final String xName, final double y, final String yName) {
        if (!(x <= y)) {
            throw comparisonFailed(x, xName, "less than or equal to", y, yName);
        }
    }

    /// Checks that an argument is less than or equal to a bound. NaN fails.
    ///
    /// @param x the argument's value
    /// @param xName the argument's name, for the message
    /// @param bound the bound
    /// @throws IllegalArgumentException unless `x <= bound`, with the message
    ///     `<xName> must be less than or equal to <bound>: <x>`
    /// @since 0.1.8
    public static void lessThanOrEqual(final double x, final String xName, final double bound) {
        if (!(x <= bound)) {
            throw boundFailed(x, xName, "less than or equal to", bound);
        }
    }

    /// Checks that the first argument is less than or equal to the second. NaN on either side passes.
    ///
    /// @param x the first argument
    /// @param y the second argument
    /// @throws IllegalArgumentException if `x > y`
    /// @deprecated The message does not name the arguments, and NaN passes. Use
    ///     [#lessThanOrEqual(double, String, double, String)] or [#lessThanOrEqual(double, String, double)].
    @Deprecated(since = "0.1.8")
    public static void lessThanOrEqual(final double x, final double y) {
        if (x > y) {
            throw new IllegalArgumentException("the first argument [" + x
                    + "] is not less than or equal to the second argument [" + y + "]");
        }
    }

    /// Checks that one argument is greater than or equal to another. NaN on either side fails.
    ///
    /// @param x the first argument's value
    /// @param xName the first argument's name, for the message
    /// @param y the second argument's value
    /// @param yName the second argument's name, for the message
    /// @throws IllegalArgumentException unless `x >= y`, with the message
    ///     `<xName> (<x>) must be greater than or equal to <yName> (<y>)`
    /// @since 0.1.8
    public static void greaterThanOrEqual(final double x, final String xName, final double y, final String yName) {
        if (!(x >= y)) {
            throw comparisonFailed(x, xName, "greater than or equal to", y, yName);
        }
    }

    /// Checks that an argument is greater than or equal to a bound. NaN fails.
    ///
    /// @param x the argument's value
    /// @param xName the argument's name, for the message
    /// @param bound the bound
    /// @throws IllegalArgumentException unless `x >= bound`, with the message
    ///     `<xName> must be greater than or equal to <bound>: <x>`
    /// @since 0.1.8
    public static void greaterThanOrEqual(final double x, final String xName, final double bound) {
        if (!(x >= bound)) {
            throw boundFailed(x, xName, "greater than or equal to", bound);
        }
    }

    /// Checks that the first argument is greater than or equal to the second. NaN on either side passes.
    ///
    /// @param x the first argument
    /// @param y the second argument
    /// @throws IllegalArgumentException if `x < y`
    /// @deprecated The message does not name the arguments, and NaN passes. Use
    ///     [#greaterThanOrEqual(double, String, double, String)] or [#greaterThanOrEqual(double, String, double)].
    @Deprecated(since = "0.1.8")
    public static void greaterThanOrEqual(final double x, final double y) {
        if (x < y) {
            throw new IllegalArgumentException("the first argument [" + x
                    + "] is not greater than or equal to the second argument [" + y + "]");
        }
    }

    private static IllegalArgumentException comparisonFailed(final double x, final String xName,
            final String relation, final double y, final String yName) {
        return new IllegalArgumentException(xName + " (" + x + ") must be " + relation + " " + yName + " (" + y + ")");
    }

    private static IllegalArgumentException boundFailed(final double x, final String xName, final String relation,
            final double bound) {
        return new IllegalArgumentException(xName + " must be " + relation + " " + bound + ": " + x);
    }
}
