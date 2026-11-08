/*
 * Copyright 2024 Evan Bergstrom
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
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
