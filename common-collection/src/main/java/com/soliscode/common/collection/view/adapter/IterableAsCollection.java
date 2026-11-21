/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.adapter;

import java.util.AbstractCollection;
import java.util.Collection;
import java.util.Iterator;


import com.soliscode.common.collection.IteratorOps;

/// Adapts an iterable to the [Collection] interface, built on the iterable's iterator.
///
/// @param <E> the class of the elements in the iterable.
public class IterableAsCollection<E> extends AbstractCollection<E> {

    private final Iterable<E> iterable;

    /// Constructs a collection view of the specified iterable.
    ///
    /// @param iterableArg the iterable to adapt.
    public IterableAsCollection(final Iterable<E> iterableArg) {
        this.iterable = iterableArg;
    }

    @Override
    public Iterator<E> iterator() {
        return iterable.iterator();
    }

    @Override
    public int size() {
        return IteratorOps.remainingSize(iterable.iterator());
    }

    @Override
    public boolean add(final E e) {
        if (iterable instanceof Collection<E> collection) {
            return collection.add(e);
        }
        throw new UnsupportedOperationException();
    }
}
