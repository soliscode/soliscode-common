/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection;

import java.util.Comparator;

/// Marker interface used by `SortedList` implementations to indicate that they support fast (generally
/// logarithmic time) searches.  The primary purpose of this interface is to allow generic algorithms to alter
/// their behavior to provide good performance when applied to either sorted or unsorted lists.
///
/// @param <E> the type of the elements
/// @author evanbergstrom
/// @since 1.0.0
public interface Sorted<E> {
    /// Returns the comparator that orders the elements.
    ///
    /// @return the comparator that orders the elements
    Comparator<? super E> comparator();
}
