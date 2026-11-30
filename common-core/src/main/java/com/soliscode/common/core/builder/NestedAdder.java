/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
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
        this.parent = Preconditions.notNull(parentArg, "parent");
        this.adder = Preconditions.notNull(adderArg, "adder");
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
