/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.set;

import java.util.HashSet;
import java.util.Set;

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
        final Set<E> s = new IdentitySet<>();
        c.forEach(s::add);
        return s;
    }
}
