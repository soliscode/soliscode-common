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

import com.soliscode.common.core.util.Preconditions;

/// Base class for nested builder objects that are part of a parent builder and allow the inline construction
/// of sub-objects of the objects built be the parent.
///
/// @author evanbergstrom
/// @since 1.0.0
/// @param <P> The type of the parent builder.
/// @param <B> The type of the builder.
/// @param <C> The type of the object built by the nested builder.
public abstract class NestedBuilder<P, B extends NestedBuilder<P, B, C>, C> {

    private final NestedAdder<P, C> adder;

    /// Constructor for a `NestedAdder` object.
    /// @param adderArg The nested adder object used to pass built objects to the parent.
    /// @throws NullPointerException if the `adder` argument is null.
    protected NestedBuilder(final NestedAdder<P, C> adderArg) {
        Preconditions.notNull(adderArg);
        this.adder = adderArg;
    }

    /// Gets the adder object.
    /// @return the adder object.
    public NestedAdder<P, C> getAdder() {
        return adder;
    }

    /// Called when the nested builder ifs complete and the object is ready to be built. This method will
    /// build the nested object, pass it to the parent builder, and return the parent builder so the caller
    /// can continue to build the parent object or another nested object.
    /// @return An instance of the parent builder.
    public P done() {
        C newObject = build();
        adder.add(newObject);
        return adder.getParent();
    }

    /// gets an instance of the nested builder.
    /// @return an instance of the builder.
    public abstract B self();

    /// Builds the nested object.
    /// @return an instance of the nested object.
    public abstract C build();
}
