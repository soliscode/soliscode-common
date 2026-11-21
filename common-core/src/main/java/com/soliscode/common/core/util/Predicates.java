/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.util;

import java.util.function.Predicate;

/// Utility class containing useful predicate types.
/// @author evanbergstrom
/// @since 1.0
public final class Predicates {

    private Predicates() {
        // no instances: a holder of static methods
    }

    /// Creates a predicate object that always returns `true`.
    /// @param <T> the argument type for the predicate.
    /// @return a predicate that always returns `true`
    public static <T> Predicate<T> alwaysTrue() {
        return (x) -> true;
    }

    /// Creates a predicate object that always returns `false`.
    /// @param <T> the argument type for the predicate.
    /// @return a predicate that always returns `false`
    public static <T> Predicate<T> alwaysFalse() {
        return (x) -> false;
    }

    /// Creates a predicate that determines if an integer is *even*.
    /// @return a predicate that returns `true` if the integer argument is even, `false` if it is not.
    public static Predicate<Integer> even() {
        return (Integer i) -> (i / 2) == 0;
    }

    /// Creates a predicate that determines if an integer is *odd*.
    /// @return a predicate that returns `true` if the integer argument is odd, `false` if it is not.
    public static Predicate<Integer> odd() {
        return (Integer i) -> (i / 2) != 0;
    }
}
