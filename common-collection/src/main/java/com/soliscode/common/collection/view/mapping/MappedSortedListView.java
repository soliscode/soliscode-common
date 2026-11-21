/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.mapping;

import java.util.Comparator;
import java.util.function.Function;


import com.soliscode.common.collection.list.AbstractSortedList;
import com.soliscode.common.collection.list.SortedList;

/// A view of an underlying sorted list whose elements are the results of applying a mapping function to the elements
/// of the underlying list. The view has no comparator: [#comparator()] throws an
/// [UnsupportedOperationException].
///
/// @param <E> the class of the elements in the underlying sorted list.
/// @param <R> the class of the elements in this view.
public class MappedSortedListView<E, R> extends AbstractSortedList<R> {

    private final SortedList<E> list;
    private final Function<? super E, ? extends R> mapper;

    /// Constructs a mapped view of the specified sorted list.
    ///
    /// @param listArg the sorted list whose elements will be mapped.
    /// @param mapperArg the function applied to each element.
    public MappedSortedListView(final SortedList<E> listArg, final Function<? super E, ? extends R> mapperArg) {
        this.list = listArg;
        this.mapper = mapperArg;
    }

    @Override
    public R get(final int index) {
        return mapper.apply(list.get(index));
    }

    @Override
    public int size() {
        return list.size();
    }

    @Override
    public Comparator<? super R> comparator() {
        throw new UnsupportedOperationException();
    }
}
