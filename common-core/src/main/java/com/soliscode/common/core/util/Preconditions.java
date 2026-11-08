/*
 * Copyright 2024 Evan Bergstrom
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.soliscode.common.core.util;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Objects;


/// Utility class that provides methods to check method arguments for validity.
///
/// @author evanbergstrom
/// @since 1.0.0
public final class Preconditions {

    private Preconditions() {
    }

    /// Check a list of object references for null values.
    ///
    /// @param objects the object references to check for `null` value.
    /// @throws NullPointerException if any of the object references are `null`
    public static void notNull(final Object...objects) {
        if (objects.length == 1) {
            Objects.requireNonNull(objects[0]);
        } else {
            for (int i = 0; i < objects.length; i++) {
                Object obj = objects[i];
                Objects.requireNonNull(obj, "[" + i + "]");
            }
        }
    }

    /// Check that a double value is not negative.
    ///
    /// @param value the double value to check.
    /// @throws NullPointerException if the `value` argument is a negative value.
    public static void notNegative(final double value) {
        if (value < 0) {
            throw new IllegalArgumentException("value: " + value + " cannot be negative.");
        }
    }

    /// Check that an integer value is not negative.
    ///
    /// @param value the integer value to check.
    /// @throws NullPointerException if the `value` argument is a negative value.
    public static void notNegative(final int value) {
        if (value < 0) {
            throw new IllegalArgumentException("value: " + value + " cannot be negative");
        }
    }


    /// Check that the double value is valid (i.e. is not infinite or NaN).
    ///
    /// @param values the double values to check.
    /// @throws IllegalArgumentException if the value is infinite or Na.
    public static void isValid(final double... values) {
        for (final double value: values) {
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new IllegalArgumentException("Invalid parameter value: " + value);
            }
        }
    }

    /// Check that a collection is not empty.
    ///
    /// @param collection the collection to check.
    /// @throws IllegalArgumentException if the {@code collection} is empty.
    /// @throws NullPointerException id the {@code collection} argument is null.
    public static void notEmpty(final Collection<?> collection) {
        Objects.requireNonNull(collection);
        if (collection.isEmpty()) {
            throw new IllegalArgumentException("Collection cannot be empty");
        }
    }


    /// Checks that the dates represent a valid non-empty date range. The range is valid if the start date is before
    /// the end date.
    ///
    /// @param startDate the start date for the range.
    /// @param endDate the end date for the range.
    /// @throws NullPointerException if either of the parameters is `null`.
    public static void nonEmptyDateRange(final LocalDate startDate, final LocalDate endDate) {
        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException("[" + startDate + "," + endDate + "] is not a valid date range");
        }
    }

    /// Checks that the first argument is less than the second argument.
    /// @param x the first argument
    /// @param y the second argument
    public static void lessThan(final double x, final double y) {
        if (x >= y) {
            throw new IllegalArgumentException("the first argument [" + x
                    + "] is not less than the second argument [" + y + "]");
        }
    }

    /// Checks that the first argument is greater than the second argument.
    ///
    /// @param x the first argument
    /// @param y the second argument
    public static void greaterThan(final double x, final double y) {
        if (x <= y) {
            throw new IllegalArgumentException("the first argument [" + x
                + "] is not greater than the second argument [" + y + "]");
        }
    }


    /// Checks that the first argument is less than or equal to the second argument.
    ///
    /// @param x the first argument
    /// @param y the second argument
    public static void lessThanOrEqual(final double x, final double y) {
        if (x > y) {
            throw new IllegalArgumentException("the first argument [" + x
                    + "] is not less than or equal to the second argument [" + y + "]");
        }
    }


    /// Checks that the first argument is greater than or equal to the second argument.
    ///
    /// @param x the first argument
    /// @param y the second argument
    public static void greaterThanOrEqual(final double x, final double y) {
        if (x < y) {
            throw new IllegalArgumentException("the first argument [" + x
                    + "] is not greater than or equal to the second argument [" + y + "]");
        }
    }
}
