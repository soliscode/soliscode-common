/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.mapping;

import java.util.AbstractList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/// A view of an underlying list whose elements are the results of applying a mapping function to the elements of the
/// underlying list.
///
/// @param <E> the class of the elements in the underlying list.
/// @param <R> the class of the elements in this view.
public class MappedListView<E, R> extends AbstractList<R> {

    private final List<E> list;
    private final Function<? super E, ? extends R> mapper;

    /// Constructs a mapped view of the specified list.
    ///
    /// @param listArg the list whose elements will be mapped.
    /// @param mapperArg the function applied to each element.
    public MappedListView(final List<E> listArg, final Function<? super E, ? extends R> mapperArg) {
        this.list = listArg;
        this.mapper = mapperArg;
    }

    @Override
    public int size() {
        return list.size();
    }

    @Override
    public boolean addAll(final Collection<? extends R> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public R get(final int index) {
        return mapper.apply(list.get(index));
    }
}
