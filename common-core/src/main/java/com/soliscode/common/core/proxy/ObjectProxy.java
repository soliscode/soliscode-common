/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.proxy;


/// A base class for proxies: it holds the object it stands for, and passes `equals`, `hashCode` and `toString`
/// to it. Subclasses add the methods of the interface they proxy.
public class ObjectProxy {

    private Object object;

    /// Creates a proxy for an object.
    ///
    /// @param original the object the proxy stands for.
    public ObjectProxy(final Object original) {
        this.object = original;
    }

    /// Gets the object the proxy stands for.
    ///
    /// @return the original object.
    public Object original() {
        return object;
    }

    @Override
    public boolean equals(final Object obj) {
        return object.equals(obj);
    }

    @Override
    public int hashCode() {
        return object.hashCode();
    }

    @Override
    public String toString() {
        return object.toString();
    }
}
