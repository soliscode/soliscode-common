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

package com.soliscode.common.collection.view.mapping;

import java.util.AbstractCollection;
import java.util.Collection;
import java.util.Iterator;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.core.util.Preconditions;

/// A view of an underlying collection whose elements are the results of applying a mapping function to the elements
/// of the underlying collection. Its queries (`contains`, `containsAll`, `toArray`, `toString`) run over the mapped
/// elements, as [Collection] specifies, so `contains` and `remove` take time linear in the size of the collection.
///
/// Elements are removed (`remove`, `removeAll`, `retainAll`, `removeIf`, and the iterator's `remove`) through the
/// underlying collection's iterator, with or without an inverse mapping function, and those methods do what the
/// underlying iterator's `remove` does: they throw `UnsupportedOperationException` if it does, even when the
/// underlying collection's own `remove` works, as a `CopyOnWriteArrayList`'s does. `clear` clears the underlying
/// collection. Only `add` and `addAll` need the inverse mapping function, which they apply to each element before
/// adding it to the underlying collection; without one they throw `UnsupportedOperationException`.
///
/// @param <E> the class of the elements in the underlying collection.
/// @param <R> the class of the elements in this view.
public class MappedCollectionView<E, R> extends AbstractCollection<R> {

    private final Collection<E> collection;
    private final Function<? super E, ? extends R> mapper;
    private final @Nullable Function<? super R, ? extends E> unmapper;

    /// Constructs a mapped view of the specified collection with no inverse mapping function. The view does not
    /// support `add` or `addAll`.
    ///
    /// @param collectionArg the collection whose elements will be mapped.
    /// @param mapperArg the function applied to each element.
    /// @throws NullPointerException if the collection or the mapping function is null.
    public MappedCollectionView(final Collection<E> collectionArg,
                                final Function<? super E, ? extends R> mapperArg) {
        this.collection = Objects.requireNonNull(collectionArg);
        this.mapper = Objects.requireNonNull(mapperArg);
        this.unmapper = null;
    }

    /// Constructs a mapped view of the specified collection with an inverse mapping function, which `add` and
    /// `addAll` apply to each element before adding it to the underlying collection.
    ///
    /// @param collectionArg the collection whose elements will be mapped.
    /// @param mapperArg the function applied to each element.
    /// @param unmapperArg the inverse of the mapping function.
    /// @throws NullPointerException if any argument is null.
    public MappedCollectionView(final Collection<E> collectionArg,
                                final Function<? super E, ? extends R> mapperArg,
                                final Function<? super R, ? extends E> unmapperArg) {
        Preconditions.notNull(collectionArg, mapperArg, unmapperArg);
        this.collection = Objects.requireNonNull(collectionArg);
        this.mapper = Objects.requireNonNull(mapperArg);
        this.unmapper = unmapperArg;
    }

    @Override
    public int size() {
        return collection.size();
    }

    @Override
    public boolean isEmpty() {
        return collection.isEmpty();
    }

    /// Returns an iterator over the mapped elements, in the underlying collection's iteration order. Its `remove`
    /// removes the last element returned from the underlying collection, through the underlying iterator.
    ///
    /// @return an iterator over the mapped elements
    @Override
    public Iterator<R> iterator() {
        return new MappedIteratorView<>(collection.iterator(), mapper);
    }

    /// Adds the inverse mapping of the specified element to the underlying collection.
    ///
    /// @param e the element to add to this view
    /// @return `true` if the underlying collection changed
    /// @throws UnsupportedOperationException if this view has no inverse mapping function, or the underlying
    ///         collection does not support `add`
    @Override
    public boolean add(final R e) {
        if (unmapper != null) {
            return collection.add(unmapper.apply(e));
        } else {
            throw new UnsupportedOperationException();
        }
    }

    @Override
    public void clear() {
        collection.clear();
    }

    /// Returns a spliterator over the mapped elements, `ORDERED` when the underlying collection's spliterator is
    /// (#33), and `SIZED` by [#size()] when it is first used. It is never `DISTINCT` or `SORTED`: distinct elements
    /// may map to equal ones, and the mapped elements need not be in any comparator's order.
    ///
    /// @return a spliterator over the mapped elements
    @Override
    public Spliterator<R> spliterator() {
        final int ordered = collection.spliterator().characteristics() & Spliterator.ORDERED;
        return Spliterators.spliterator(this, ordered);
    }
}
