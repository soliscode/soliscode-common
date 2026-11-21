/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.builder;


/// Exception thrown by a builder when it cannot construct an object. If this is thrown, one or more
/// fields have invalid values.
///
/// @author evanbergstrom
/// @since 1.0.0
public class InvalidBuilderException extends RuntimeException {

    /// Default constructor. This will have no message about the invalid field values.
    public InvalidBuilderException() {
        super();
    }

    /// Fields constructor. This will have a message about the invalid fields.
    ///
    /// @param message the message to include with the exception.
    public InvalidBuilderException(final String message) {
        super(message);
    }
}
