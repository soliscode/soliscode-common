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
