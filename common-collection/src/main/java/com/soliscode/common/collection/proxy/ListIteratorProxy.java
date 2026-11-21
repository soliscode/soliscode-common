/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.proxy;

import java.util.ListIterator;


/// This class proxies an original [ListIterator] and passes all of the method calls through to it. Classes that
/// extend it only need to implement the methods where the behavior differs from the original iterator.
///
/// @param <E> the type of the elements
public class ListIteratorProxy<E> implements ListIterator<E> {

    /// The original list iterator being proxied.
    protected final ListIterator<E> original;

    /// Creates a proxy that passes all methods called through to the original list iterator.
    ///
    /// @param originalArg the original list iterator being proxied
    public ListIteratorProxy(final ListIterator<E> originalArg) {
        this.original = originalArg;
    }

    @Override
    public boolean hasNext() {
        return original.hasNext();
    }

    @Override
    public E next() {
        return original.next();
    }

    @Override
    public boolean hasPrevious() {
        return original.hasPrevious();
    }

    @Override
    public E previous() {
        return original.previous();
    }

    @Override
    public int nextIndex() {
        return original.nextIndex();
    }

    @Override
    public int previousIndex() {
        return original.previousIndex();
    }

    @Override
    public void remove() {
        original.remove();
    }

    @Override
    public void set(final E e) {
        original.set(e);
    }

    @Override
    public void add(final E e) {
        original.add(e);
    }
}
