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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.core.util.Preconditions;

/// A view of an underlying collection whose elements are the results of applying a mapping function to the elements
/// of the underlying collection. Write operations are supported only when an inverse mapping function is given.
///
/// @param <E> the class of the elements in the underlying collection.
/// @param <R> the class of the elements in this view.
public class MappedCollectionView<E, R> implements Collection<R> {

    private final Collection<E> collection;
    private final Function<? super E, ? extends R> mapper;
    private final @Nullable Function<? super R, ? extends E> unmapper;

    /// Constructs a mapped view of the specified collection with no inverse mapping function.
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

    /// Constructs a mapped view of the specified collection with an inverse mapping function, which is applied to
    /// elements added to or removed from the view.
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

    @Override
    public boolean contains(final Object o) {
        return collection.contains(o);
    }

    @Override
    public Iterator<R> iterator() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'iterator'");
    }

    @Override
    public Object [] toArray() {
        final List<R> mapped = new ArrayList<>(collection.size());
        for (final E e : collection) {
            mapped.add(mapper.apply(e));
        }
        return mapped.toArray();
    }

    @Override
    public <T> T [] toArray(final T [] a) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'toArray'");
    }

    @Override
    public boolean add(final R e) {
        if (unmapper != null) {
            return collection.add(unmapper.apply(e));
        } else {
            throw new UnsupportedOperationException();
        }
    }

    @Override
    public boolean remove(final Object o) {
        if (unmapper != null) {
            @SuppressWarnings("unchecked")
            R r = (R) o;
            return collection.remove(unmapper.apply(r));
        } else {
            throw new UnsupportedOperationException();
        }
    }

    @Override
    public boolean containsAll(final Collection<?> c) {
        for (final Object o : c) {
            if (!collection.contains(o)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean addAll(final Collection<? extends R> c) {
        if (unmapper != null) {
            boolean changed = false;
            for (final R o : c) {
                changed |= collection.add(unmapper.apply(o));
            }
            return changed;
        } else {
            throw new UnsupportedOperationException();
        }
    }

    @Override
    public boolean removeAll(final Collection<?> c) {
        if (unmapper != null) {
            boolean changed = false;
            for (final Object o : c) {
                @SuppressWarnings("unchecked")
                R r = (R) o;
                changed |= collection.remove(unmapper.apply(r));
            }
            return changed;
        } else {
            throw new UnsupportedOperationException();
        }
    }

    @Override
    public boolean retainAll(final Collection<?> c) {
        if (unmapper != null) {
            boolean changed = false;
            Iterator<E> i = collection.iterator();
            while (i.hasNext()) {
                R r = mapper.apply(i.next());
                if (!c.contains(r)) {
                    i.remove();
                    changed = true;
                }
            }
            return changed;
        } else {
            throw new UnsupportedOperationException();
        }
    }

    @Override
    public void clear() {
        collection.clear();
    }
}
