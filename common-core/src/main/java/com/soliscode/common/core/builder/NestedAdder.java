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

import java.util.function.Consumer;

import com.soliscode.common.core.util.Preconditions;


/// Support for nested builders to pass built objects to the parent builder.
///
/// @author evanbergstrom
/// @since 1.0.0
/// @param <P> The parent builder type.
/// @param <C> The type of the built object to pass to the parent.
public class NestedAdder<P, C> {

    private final P parent;
    private final Consumer<C> adder;

    /// Fields constructor for {@code NestedAdder} objects.
    /// @param parentArg The parent builder.
    /// @param adderArg The consumer that is passed to the nested builder.
    public NestedAdder(final P parentArg, final Consumer<C> adderArg) {
        Preconditions.notNull(parentArg, adderArg);
        this.parent = parentArg;
        this.adder = adderArg;
    }

    /// Adds a new object to the parent builder via the consumer.
    /// @param newObject the newly built object.
    public void add(final C newObject) {
        adder.accept(newObject);
    }

    /// Gets the parent builder.
    /// @return the parent builder.
    public P getParent() {
        return parent;
    }
}
