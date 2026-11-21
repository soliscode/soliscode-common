/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.proxy;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.ListIterator;
import java.util.function.UnaryOperator;


/// This class proxies an original List and passes all of the method calls through to the original object.
/// It is used to provide default a implementations when creating a wrapper class for List objects, to avoid
/// code duplication. Classes that extend this class only need to implement methods where the behavior differs
/// from the wrapped object.
///
/// @param <E> The type of the element in the list.
/// @author evanbergstrom
/// @since 1.0
public class ListProxy<E> extends SequencedCollectionProxy<E> implements List<E> {

    private final List<E> list;

    /// Creates a proxy List that passes all methods called through to the original list.
    /// @param original the original list being proxied.
    public ListProxy(final List<E> original) {
        super(original);
        this.list = original;
    }

    @Override
    public List<E> origin() {
        return list;
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public boolean addAll(final int index, final Collection<? extends E> c) {
        return list.addAll(index, c);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public void replaceAll(final UnaryOperator<E> operator) {
        list.replaceAll(operator);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public void sort(final Comparator<? super E> c) {
        list.sort(c);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public E get(final int index) {
        return list.get(index);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public E set(final int index, final E element) {
        return list.set(index, element);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public void add(final int index, final E element) {
        list.add(index, element);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public E remove(final int index) {
        return list.remove(index);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public int indexOf(final Object o) {
        return list.indexOf(o);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public int lastIndexOf(final Object o) {
        return list.lastIndexOf(o);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public ListIterator<E> listIterator() {
        return list.listIterator();
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public ListIterator<E> listIterator(final int index) {
        return list.listIterator(index);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public List<E> subList(final int fromIndex, final int toIndex) {
        return list.subList(fromIndex, toIndex);
    }

    /// {@inheritDoc}
    /// Call the operation on the original list.
    @Override
    public List<E> reversed() {
        return list.reversed();
    }
}
