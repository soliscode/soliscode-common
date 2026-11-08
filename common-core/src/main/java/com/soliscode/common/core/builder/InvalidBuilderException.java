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
