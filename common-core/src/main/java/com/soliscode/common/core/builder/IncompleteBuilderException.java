/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.builder;

/// Exception thrown by a builder when it cannot construct an object. If this is thrown, the minimum set of fields
/// that are required to build an object have not been set into the builder.
///
/// @author evanbergstrom
/// @since 1.0.0
public class IncompleteBuilderException extends RuntimeException {

    /// Default constructor. This will have no message about the missing fields.
    public IncompleteBuilderException() {
        super();
    }

    /// Fields constructor. This will have a message about the missing fields.
    ///
    /// @param message the error message to include in the exception.
    public IncompleteBuilderException(final String message) {
        super(message);
    }
}
