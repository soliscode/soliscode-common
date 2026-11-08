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
