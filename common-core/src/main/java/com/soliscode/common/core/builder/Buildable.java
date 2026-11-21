/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.builder;


/// Common interface for all objects that supply builders from an instance of the class.
///
/// @param <B>  The builder class.
/// @param <C>  The buildable class.
/// @author evanbergstrom
/// @since 1.0.0
public interface Buildable<B extends Builder<B, C>, C extends Buildable<B, C>> {

    /// Creates a builder initialized with the field values of this object.
    ///
    /// @return An instance of a builder.
    B builder();
}
