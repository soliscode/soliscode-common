/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.mapping;

import java.util.Iterator;
import java.util.function.Function;

/// A view of an underlying iterable whose elements are the results of applying a mapping function to the elements of
/// the underlying iterable.
///
/// @param <E> the class of the elements in the underlying iterable.
/// @param <R> the class of the elements in this view.
public class MappedIterableView<E,R> implements Iterable<R>{

    /// The function applied to each element of the underlying iterable.
    protected final Function<? super E, ? extends R> mapper;

    private final Iterable<E> iterable;

    /// Constructs a mapped view of the specified iterable using the provided mapping function.
    ///
    /// @param iterableArg the iterable whose elements will be mapped.
    /// @param mapperArg the function applied to each element.
    public MappedIterableView(final Iterable<E> iterableArg, final Function<? super E, ? extends R> mapperArg) {
        this.iterable = iterableArg;
        this.mapper = mapperArg;
    }

    @Override
    public Iterator<R> iterator() {
        return new MappedIteratorView<>(iterable.iterator(), mapper);
    }
}
