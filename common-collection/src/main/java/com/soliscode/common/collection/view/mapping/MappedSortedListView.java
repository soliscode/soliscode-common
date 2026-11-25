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
/// Its views by index (`subList(int, int)`) are views of the underlying list's, mapped, so they are fail-fast as
/// the underlying list's are. What needs its comparator throws [UnsupportedOperationException] too: `search`,
/// `subList(R, R)` and `subList(R, boolean, R, boolean)`, adding through a view, and, on a view that is not empty,
/// `contains`, `indexOf` and `lastIndexOf`. `headList`, `tailList` and the neighbour searches (`lower`, `floor`,
/// `ceiling`, `higher` and their indexes) use the natural order of the mapped elements, so they are right only when
/// the mapping keeps the order: an element later in the underlying list maps to one no smaller.
///
/// The view cannot see the underlying list's changes, so it does not count them ([#countsStructuralChanges()]):
/// its views by element find their indexes on every call, and a view by index made from one of them fails fast when
/// those indexes move. A change that leaves them where they were, such as one element removed from the range and
/// another added to it, is not detected.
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

    /// {@inheritDoc}
    ///
    /// The result maps the underlying list's own `subList(fromIndex, toIndex)`, so it fails fast as that does.
    @Override
    public SortedList<R> subList(final int fromIndex, final int toIndex) {
        return new MappedSortedListView<>(list.subList(fromIndex, toIndex), mapper);
    }

    /// {@inheritDoc}
    ///
    /// @return `false`: the view cannot see the underlying list's changes
    @Override
    protected boolean countsStructuralChanges() {
        return false;
    }
}
