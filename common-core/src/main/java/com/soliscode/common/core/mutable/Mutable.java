/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.mutable;


/// Interface for mutable primitive data objects.
/// @param <T> the corresponding immutable data type.
/// @author evanbergstrom
/// @since 1.0
public interface Mutable<T> {

    /// Returns an immutable data object with the same value as this mutable data object.
    /// @return an immutable representation of this data object.
    T immutable();
}
