/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.list;

import java.util.Comparator;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.view.reversed.ReverseListView;

/// A view of an underlying sorted list in reverse order. Package-private since #62:
/// [ListOps#reverseSortedList(SortedList)] and [AbstractSortedList#descendingList()] build it.
///
/// @param <E> the class of the elements in the list.
class ReverseSortedListView<E> extends ReverseListView<E> implements SortedList<E> {

    final SortedList<E> sorted;

    /// Constructs a reverse-ordered view of the specified sorted list.
    ///
    /// @param sortedArg the sorted list to view in reverse.
    ReverseSortedListView(final SortedList<E> sortedArg) {
        super(sortedArg);
        this.sorted = sortedArg;
    }


    @Override
    public Comparator<? super E> comparator() {
        return sorted.comparator().reversed();
    }

    /// {@inheritDoc}
    ///
    /// The wrapped list's search, its result mapped into this view: a found index through [#reverseIndex], and an
    /// insertion point `p` in the wrapped list to `size() - p`, the index in this view of the first element after
    /// the value in this view's order.
    @Override
    public int search(final E e) {
        final int i = sorted.search(e);
        if (i >= 0) {
            return reverseIndex(i);
        }
        final int insertion = -i - 1;
        return -(sorted.size() - insertion) - 1;
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E lower(final E e) {
        return sorted.higher(e);
    }

    /// {@inheritDoc}
    ///
    /// The element before `e` in this view's order is the wrapped list's higher element; its index is mapped
    /// through [#reverseIndex], so the wrapped list's `size()` (none) becomes `-1`.
    @Override
    public int lowerIndex(final E e) {
        return reverseIndex(sorted.higherIndex(e));
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E floor(final E e) {
        return sorted.ceiling(e);
    }

    /// {@inheritDoc}
    ///
    /// The wrapped list's ceiling index, mapped through [#reverseIndex]: its `size()` (none) becomes `-1`.
    @Override
    public int floorIndex(final E e) {
        return reverseIndex(sorted.ceilingIndex(e));
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E ceiling(final E e) {
        return sorted.floor(e);
    }

    /// {@inheritDoc}
    ///
    /// The wrapped list's floor index, mapped through [#reverseIndex]: its `-1` (none) becomes `size()`.
    @Override
    public int ceilingIndex(final E e) {
        return reverseIndex(sorted.floorIndex(e));
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E higher(final E e) {
        return sorted.lower(e);
    }

    /// {@inheritDoc}
    ///
    /// The wrapped list's lower index, mapped through [#reverseIndex]: its `-1` (none) becomes `size()`.
    @Override
    public int higherIndex(final E e) {
        return reverseIndex(sorted.lowerIndex(e));
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> descendingList() {
        return sorted;
    }

    /// {@inheritDoc}
    ///
    /// The view's indexes `[fromIndex, toIndex)` are the wrapped list's `[size() - toIndex, size() - fromIndex)`,
    /// so the result is a reversed view of that range of the wrapped list.
    @Override
    public SortedList<E> subList(final int fromIndex, final int toIndex) {
        final int size = sorted.size();
        Objects.checkFromToIndex(fromIndex, toIndex, size);
        return new ReverseSortedListView<>(sorted.subList(size - toIndex, size - fromIndex));
    }

    /// {@inheritDoc}
    ///
    /// The result is a reversed view of the wrapped list's own element view with the bounds swapped,
    /// `subList(to, toInclusive, from, fromInclusive)`, so it refuses an element outside its bounds as that view does.
    @Override
    public SortedList<E> subList(final E from, final boolean fromInclusive, final E to, final boolean toInclusive) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (comparator().compare(from, to) > 0) {
            throw new IllegalArgumentException("from is after to in this list's order");
        }
        return new ReverseSortedListView<>(sorted.subList(to, toInclusive, from, fromInclusive));
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> subList(final E from, final E to) {
        return subList(from, true, to, false);
    }

    /// {@inheritDoc}
    ///
    /// The elements before `to` in this view's order are those after it in the wrapped list's: the result is a
    /// reversed view of the wrapped list's `tailList(to, inclusive)`.
    @Override
    public SortedList<E> headList(final E to, final boolean inclusive) {
        Objects.requireNonNull(to, "to");
        return new ReverseSortedListView<>(sorted.tailList(to, inclusive));
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> headList(final E to) {
        return headList(to, false);
    }

    /// {@inheritDoc}
    ///
    /// The elements after `from` in this view's order are those before it in the wrapped list's: the result is a
    /// reversed view of the wrapped list's `headList(from, inclusive)`.
    @Override
    public SortedList<E> tailList(final E from, final boolean inclusive) {
        Objects.requireNonNull(from, "from");
        return new ReverseSortedListView<>(sorted.headList(from, inclusive));
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> tailList(final E from) {
        return tailList(from, true);
    }
}
