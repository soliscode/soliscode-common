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
