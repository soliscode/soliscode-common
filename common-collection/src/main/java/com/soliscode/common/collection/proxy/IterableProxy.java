/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.proxy;

import java.util.Iterator;
import java.util.Spliterator;
import java.util.function.Consumer;


import com.soliscode.common.core.proxy.ObjectProxy;

/// This class proxies an original Iterable and passes all of the method calls through to the original object.
/// It is used to provide default a implementations when creating a wrapper class for Iterable objects, to avoid
/// code duplication. Classes that extend this class only need to implement methods where the behavior differs
/// from the wrapped object.
///
/// @param <E> The type of the element in the list.
/// @author evanbergstrom
/// @since 1.0
public class IterableProxy<E> extends ObjectProxy implements Iterable<E> {

    /// The original iterable being proxied.
    protected Iterable<E> iterable;

    /// Creates a proxy Iterable that passes all methods called through to the original iterable.
    /// @param original the original iterable being proxied.
    public IterableProxy(final Iterable<E> original) {
        super(original);
        this.iterable = original;
    }

    /// Returns the original iterable being proxied.
    /// @return the original iterable being proxied.
    public Iterable<E> origin() {
        return this.iterable;
    }

    /// {@inheritDoc}
    /// The iterator will iterate over the elements of the original iterable being proxied.
    /// @return an Iterator.
    @Override
    public Iterator<E> iterator() {
        return iterable.iterator();
    }

    /// {@inheritDoc}
    /// The action will be called on the elements of the original iterable being proxied.
    @Override
    public void forEach(final Consumer<? super E> action) {
        iterable.forEach(action);
    }

    /// {@inheritDoc}
    /// The spliterator will iterate over the elements of the original iterable being proxied.
    /// @return an Iterator.
    @Override
    public Spliterator<E> spliterator() {
        return iterable.spliterator();
    }
}
