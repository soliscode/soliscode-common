/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.reversed;

import java.util.List;
import java.util.ListIterator;


/// A list iterator that traverses an underlying list in reverse order.
///
/// @param <E> the class of the elements in the list.
public class ReverseListIteratorView<E> implements ListIterator<E> {

    private final List<E> list;
    private final ListIterator<E> original;

    /// Constructs a reverse iterator over the specified list, starting at its last element.
    ///
    /// @param listArg the list to iterate over in reverse.
    public ReverseListIteratorView(final List<E> listArg) {
        this.list = listArg;
        this.original = listArg.listIterator(listArg.size());
    }

    /// Constructs a reverse iterator over the specified list, starting at the specified position in the reversed
    /// order.
    ///
    /// @param listArg the list to iterate over in reverse.
    /// @param pos the index, in the reversed order, of the first element to be returned by [#next()].
    /// @throws IndexOutOfBoundsException if `pos` is less than 0 or greater than the size of the list.
    public ReverseListIteratorView(final List<E> listArg, final int pos) {
        if (pos < 0 || pos > listArg.size()) {
            throw new IndexOutOfBoundsException();
        }
        this.list = listArg;
        this.original = listArg.listIterator(listArg.size() - pos);
    }

    @Override
    public boolean hasNext() {
        return original.hasPrevious();
    }

    @Override
    public E next() {
        return original.previous();
    }

    @Override
    public boolean hasPrevious() {
        return original.hasNext();
    }

    @Override
    public E previous() {
        return original.next();
    }

    @Override
    public int nextIndex() {
        return list.size() - original.nextIndex();
    }

    @Override
    public int previousIndex() {
        return nextIndex() - 1;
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
        original.previous();
    }
}
