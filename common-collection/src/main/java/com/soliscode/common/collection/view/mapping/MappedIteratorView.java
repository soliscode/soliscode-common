/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.mapping;

import java.util.Iterator;
import java.util.function.Function;

/// An iterator that returns the results of applying a mapping function to the elements of an underlying iterator.
///
/// @param <E> the class of the elements of the underlying iterator.
/// @param <R> the class of the elements returned by this iterator.
public class MappedIteratorView<E, R> implements Iterator<R> {

    private final Iterator<E> iterator;
    private final Function<? super E, ? extends R> mapper;

    /// Constructs a mapped view of the specified iterator.
    ///
    /// @param iteratorArg the iterator whose elements will be mapped.
    /// @param mapperArg the function applied to each element.
    public MappedIteratorView(final Iterator<E> iteratorArg, final Function<? super E, ? extends R> mapperArg) {
        this.iterator = iteratorArg;
        this.mapper = mapperArg;
    }

    @Override
    public boolean hasNext() {
        return iterator.hasNext();
    }

    @Override
    public R next() {
        return mapper.apply(iterator.next());
    }

    /// Removes from the underlying collection the last element the underlying iterator returned, through that
    /// iterator's `remove` (#33).
    ///
    /// @throws UnsupportedOperationException if the underlying iterator does not support `remove`
    /// @throws IllegalStateException if `next` has not been called, or `remove` has already been called after the
    ///         last call to `next`
    @Override
    public void remove() {
        iterator.remove();
    }
}
