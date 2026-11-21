/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.list;

import java.util.Comparator;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.proxy.ListProxy;

/// This class proxies an original sorted List and passes all of the method calls through to the original object.
/// It is used to provide default a implementations when creating a wrapper class for SortedList objects, to avoid
/// code duplication. Classes that extend this class only need to implement methods where the behavior differs
/// from the wrapped object.
///
/// @param <E> The type of the element in the sorted list.
/// @author evanbergstrom
/// @since 1.0
public class SortedListProxy<E> extends ListProxy<E> implements SortedList<E> {

    private final SortedList<E> sorted;

    /// Creates a proxy List that passes all methods called through to the original list.
    /// @param original the original list being proxied.
    public SortedListProxy(final SortedList<E> original) {
        super(original);
        this.sorted = original;
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> origin() {
        return sorted;
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public Comparator<? super E> comparator() {
        return sorted.comparator();
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public int search(final E e) {
        return sorted.search(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public @Nullable E lower(final E e) {
        return sorted.lower(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public int lowerIndex(final E e) {
        return sorted.lowerIndex(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public @Nullable E floor(final E e) {
        return sorted.floor(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public int floorIndex(final E e) {
        return sorted.floorIndex(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public @Nullable E ceiling(final E e) {
        return sorted.ceiling(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public int ceilingIndex(final E e) {
        return sorted.ceilingIndex(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public @Nullable E higher(final E e) {
        return sorted.higher(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public int higherIndex(final E e) {
        return sorted.higherIndex(e);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> descendingList() {
        return sorted.descendingList();
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> subList(final int fromIndex, final int toIndex) {
        return sorted.subList(fromIndex, toIndex);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> subList(final E from, final boolean fromInclusive, final E to, final boolean toInclusive) {
        return sorted.subList(from, fromInclusive, to, toInclusive);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> subList(final E from, final E to) {
        return sorted.subList(from, to);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> headList(final E to, final boolean inclusive) {
        return sorted.headList(to, inclusive);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> headList(final E to) {
        return sorted.headList(to);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> tailList(final E from, final boolean inclusive) {
        return sorted.tailList(from, inclusive);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public SortedList<E> tailList(final E from) {
        return sorted.tailList(from);
    }
}
