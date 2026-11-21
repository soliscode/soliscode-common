/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.unmodifiable;

import java.util.Iterator;
import java.util.Objects;

import com.soliscode.common.collection.proxy.IterableProxy;

/// A view of an [Iterable] object that does not allow any modifications.The only modifying method for an iterable is
/// `remove` method on the [Iterator]. This view returns a view on the iterator that prevents the `remove` method
/// from modifying the iterable, instead throwing an [UnsupportedOperationException].
///
/// To create an unmodifiable iew of an iterator, use the `unmodifiableIterable` method in the
/// [CollectionOps][com.soliscode.common.collection.CollectionOps] utility class:
/// ```java
/// Iterable<Integer> view = CollectionOps.unmodifiableIterable(iterator);
///```
/// @param <E> the element type
/// @author evanbergstrom
/// @see UnmodifiableIterator
/// @since 1.0
public class UnmodifiableIterableView<E> extends IterableProxy<E> implements Iterable<E> {

    /// Creates an instance of `UnmodifiableIterable` tat provides a view on the specified iterable that does not
    /// allow modification.
    ///
    /// @param iterable The iterable to create the view on.
    public UnmodifiableIterableView(final Iterable<E> iterable) {
        super (Objects.requireNonNull(iterable));
    }

    /// Returns an unmodifiable view of an iterator on the iterable.
    /// @return an unmodifiable view of the iterator.
    /// @see Iterable#iterator
    @Override
    public Iterator<E> iterator() {
        return new UnmodifiableIterator<>(iterable.iterator());
    }

    private record UnmodifiableIterator<E>(Iterator<? extends E> iterator) implements Iterator<E> {

        @Override
        public boolean hasNext() {
            return iterator.hasNext();
        }

        @Override
        public E next() {
            return iterator.next();
        }

        @Override
        public void remove() {
            throw new UnsupportedOperationException();
        }
    }
}
