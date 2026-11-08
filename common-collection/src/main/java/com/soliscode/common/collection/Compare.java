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

package com.soliscode.common.collection;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.function.Function;

/// Utility class for working with comparators.
///
/// @author evanbergstrom
/// @since 1.0.0
public final class Compare {

    private static final Comparator<LocalDate> NATURAL_DATE_ORDER = Comparator.naturalOrder();
    private static final Comparator<LocalDate> REVERSE_DATE_ORDER = Comparator.reverseOrder();

    private Compare() {
    }

    /// Create a comparator for objects that implements the natural ordering for the objects. This
    /// method is useful when a default comparator is needed for a method when the method is called on a
    /// comparable type.
    ///
    /// @param <T> The type of the comparable object.
    /// @return A comparator that implements the natural ordering.
    /// @throws ClassCastException if the objects do not implement the {@link Comparable} interface.
    /// @throws NullPointerException if any of the elements are null.
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static <T> Comparator<T> naturalOrder() {
        return (o1, o2) -> {
            if (o1 instanceof Comparable c1) {
                return c1.compareTo(o2);
            } else {
                throw new ClassCastException();
            }
        };
    }

    /// Create a comparator for comparable objects that implements the natural ordering for the objects. Null values
    /// will be handled and will be ordered before non-null values. This method is useful when a default comparator
    /// is needed for a method when the method is called on a comparable type.
    ///
    /// @param <T> The type of the comparable object.
    /// @return A comparator that implements the natural ordering.
    /// @throws ClassCastException if the objects do not implement the {@link Comparable} interface.
    public static <T extends Comparable<? super T>> Comparator<T> naturalOrderNullsFirst() {
        return Comparator.nullsFirst(Compare.naturalOrder());
    }

    /// Create a comparator for comparable objects that implements the natural ordering for the objects. Null values
    /// will be handled and will be ordered after non-null values. This method is useful when a default comparator
    /// is needed for a method when the method is called on a comparable type.
    ///
    /// @param <T> The type of the comparable object.
    /// @return A comparator that implements the natural ordering.
    /// @throws ClassCastException if the objects do not implement the {@link Comparable} interface.
    public static <T extends Comparable<? super T>> Comparator<T> naturalOrderNullsLast() {
        return Comparator.nullsLast(Compare.naturalOrder());
    }

    /// Create a comparator for comparable objects that implements the reverse ordering for the objects. This
    /// method is useful when a default comparator is needed for a method when the method is called on a
    /// comparable type.
    ///
    /// @param <T> The type of the comparable object.
    /// @return A comparator that implements the reverse ordering.
    /// @throws ClassCastException if the objects do not implement the {@link Comparable} interface.
    /// @throws NullPointerException if any of the elements are null.
    public static <T extends Comparable<? super T>> Comparator<T> reverseOrder() {
        return Comparator.reverseOrder();
    }

    /// Create a comparator for comparable objects that implements the reverse ordering for the objects. Null values
    /// will be handled and will be ordered before non-null values. This method is useful when a default comparator
    /// is needed for a method when the method is called on a comparable type.
    ///
    /// @param <T> The type of the comparable object.
    /// @return A comparator that implements the reverse ordering.
    /// @throws ClassCastException if the objects do not implement the [Comparable] interface.
    public static <T extends Comparable<? super T>> Comparator<T> reverseOrderNullsFirst() {
        return Comparator.nullsFirst(Compare.reverseOrder());
    }


    /// Create a comparator for comparable objects that implements the reverse ordering for the objects. Null values
    /// will be handled and will be ordered after non-null values. This method is useful when a default comparator
    /// is needed for a method when the method is called on a comparable type.
    ///
    /// @param <T> The type of the comparable object.
    /// @return A comparator that implements the reverse ordering.
    /// @throws ClassCastException if the objects do not implement the {@link Comparable} interface.
    public static <T extends Comparable<? super T>> Comparator<T> reverseOrderNullsLast() {
        return Comparator.nullsLast(Compare.reverseOrder());
    }


    /// The `LocalDate` class does not implement the `Comparable` interface. This method returns a comparator that
    /// implements the natural ordering (*i.e.* earliest to latest) on dates.
    ///
    /// @return a comparator for dates in the natural order.
    public static Comparator<LocalDate> naturalDateOrder() {
        return NATURAL_DATE_ORDER;
    }


    /// The [LocalDate] class does not implement the [Comparable] interface. This method returns a comparator that
    /// implements the reverse ordering (*i.e. latest to earliest*) on dates.
    ///
    /// @return a comparator for dates in the reverse order.
    public static Comparator<LocalDate> reverseDateOrder() {
        return REVERSE_DATE_ORDER;
    }

    /// Create a comparator for comparable objects that implements the natural ordering for the objects based upon
    /// a mapping of that object to a comparable type.
    ///
    /// @param <T> The type of the object to compare.
    /// @param <U> The type that the object will be mapped to for comparison.
    /// @param mapper The function used to map the object for comparison.
    /// @return A comparator that implements the natural ordering.
    public static <T, U extends Comparable<U>> Comparator<T> naturalOrderBy(final Function<T, U> mapper) {
        return (o1, o2) -> {
            final U m1 = mapper.apply(o1);
            final U m2 = mapper.apply(o2);
            return m1.compareTo(m2);
        };
    }

    /// Create a comparator for comparable objects that implements the reverse ordering for the objects based upon
    /// a mapping of that object to a comparable type.
    ///
    /// @param <T> The type of the object to compare.
    /// @param <U> The type that the object will be mapped to for comparison.
    /// @param mapper The function used to map the object for comparison.
    /// @return A comparator that implements the reverse ordering.
    public static <T, U extends Comparable<U>> Comparator<T> reverseOrderBy(final Function<T, U> mapper) {
        return (o1, o2) -> {
            final U m1 = mapper.apply(o1);
            final U m2 = mapper.apply(o2);
            return m2.compareTo(m1);
        };
    }
}
