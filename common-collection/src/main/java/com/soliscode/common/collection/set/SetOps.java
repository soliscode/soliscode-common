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

package com.soliscode.common.collection.set;

import java.util.HashSet;
import java.util.Set;

import com.soliscode.common.collection.IterableOps;

/// Utility class for operations on sets.
///
/// @author evanbergstrom
/// @since 1.0.0
public final class SetOps {

    private SetOps() {
    }

    /// Returns a new [HashSet] containing the elements of the iterable.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterable
    /// @return a new set of the elements
    public static <E> Set<E> of(final Iterable<E> i) {
        Set<E> s = new HashSet<>();
        i.forEach(s::add);
        return s;
    }

    /// Returns a new [IdentitySet] containing the elements of the iterable.
    ///
    /// @param <E> the type of the elements
    /// @param c the iterable
    /// @return a new set of the elements, compared by identity
    public static <E> Set<E> ofIdentity(final Iterable<? extends E> c) {
        return new IdentitySet<>(IterableOps.asCollection(c));
    }
}
