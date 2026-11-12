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

package com.soliscode.common.collection.view.nulls;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import com.soliscode.common.collection.view.filter.FilteredCollectionView;

/// A view of an underlying collection that refuses `null` elements, and hides any the underlying collection holds.
///
/// Adding a `null` through the view, or asking whether it contains one, throws [NullPointerException]. A `null` put
/// into the underlying collection another way is not an element of the view: `size`, `isEmpty`, `toArray`, the
/// iterator and the bulk operations skip it, and `clear` and `retainAll` leave it there (#8). So `size` and `isEmpty`
/// take time linear in the size of the underlying collection, where the collection's own may be constant.
///
/// Like [java.util.Collections#unmodifiableCollection(Collection)], it does not pass `equals` and `hashCode` to the
/// collection it views, whose equality may be a list's or a set's: a view equals only itself.
///
/// @param <E> the class of the elements in the collection.
public class PreventNullsCollection<E> implements Collection<E> {

    /// The underlying collection.
    private final Collection<E> collection;

    /// The underlying collection without its nulls.
    private final Collection<E> nonNull;

    /// Constructs a view of the specified collection that refuses `null` elements.
    ///
    /// @param collectionArg the collection to view.
    /// @throws NullPointerException if the collection is null.
    public PreventNullsCollection(final Collection<E> collectionArg) {
        this.collection = Objects.requireNonNull(collectionArg, "collection");
        this.nonNull = new FilteredCollectionView<>(collectionArg, Objects::nonNull);
    }

    @Override
    public int size() {
        return nonNull.size();
    }

    @Override
    public boolean isEmpty() {
        return nonNull.isEmpty();
    }

    @Override
    public boolean contains(final Object o) {
        Objects.requireNonNull(o, "o");
        return collection.contains(o);
    }

    @Override
    public Iterator<E> iterator() {
        return new PreventNullsIterator<>(collection.iterator());
    }

    @Override
    public Object [] toArray() {
        return nonNull.toArray();
    }

    @Override
    public <T> T [] toArray(final T [] a) {
        return nonNull.toArray(a);
    }

    @Override
    public boolean add(final E e) {
        Objects.requireNonNull(e, "e");
        return collection.add(e);
    }

    @Override
    public boolean remove(final Object o) {
        Objects.requireNonNull(o, "o");
        return collection.remove(o);
    }

    @Override
    public boolean containsAll(final Collection<?> c) {
        for (final Object o : Objects.requireNonNull(c, "c")) {
            Objects.requireNonNull(o, "an element of c");
        }
        return nonNull.containsAll(c);
    }

    @Override
    public boolean addAll(final Collection<? extends E> c) {
        return collection.addAll(nonNullCopy(c));
    }

    @Override
    public boolean removeAll(final Collection<?> c) {
        return nonNull.removeAll(c);
    }

    @Override
    public boolean removeIf(final Predicate<? super E> filter) {
        return nonNull.removeIf(filter);
    }

    @Override
    public boolean retainAll(final Collection<?> c) {
        return nonNull.retainAll(c);
    }

    @Override
    public void clear() {
        nonNull.clear();
    }

    @Override
    public String toString() {
        return nonNull.toString();
    }

    /// Copies the elements of a collection, refusing it if one is `null`.
    ///
    /// @param <E> the class of the elements.
    /// @param c the elements to add.
    /// @return a copy of the elements.
    /// @throws NullPointerException if the collection or one of its elements is null.
    static <E> List<E> nonNullCopy(final Collection<? extends E> c) {
        final List<E> elements = new ArrayList<>(Objects.requireNonNull(c, "c"));
        for (final E e : elements) {
            Objects.requireNonNull(e, "an element of c");
        }
        return elements;
    }
}
