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

package com.soliscode.common.core.util;

import java.util.function.Supplier;

import org.apache.commons.lang3.concurrent.AtomicSafeInitializer;

/// Creates an instance of a lazy initializer that gets the object instance from a supplier function.
///
/// @author evanbergstrom
/// @since 1.0.0
/// @param <T> The type of the object instance to create.
public class Initializer<T> {
    private final AtomicSafeInitializer<T> initializer;

    /// Creates an initializer using a supplier function.
    /// @param supplier The function to use to produce the object instance.
    public Initializer(final Supplier<T> supplier) {
        this.initializer = new AtomicSafeInitializer<>() {
            @Override
            protected T initialize() {
                return supplier.get();
            }
        };
    }

    /// Get the object instance.
    /// @return the instance of the object.
    public T get() {
        try {
            return initializer.get();
        } catch (final Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
