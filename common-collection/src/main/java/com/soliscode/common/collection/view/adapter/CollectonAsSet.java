/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.adapter;

import java.util.Collection;
import java.util.Iterator;
import java.util.Set;


/// Adapts a collection to the [Set] interface by delegating every operation to the collection. The collection is
/// expected not to contain duplicate elements; this adapter does not check that it does not.
///
/// @param <E> the class of the elements in the collection.
public class CollectonAsSet<E> implements Set<E> {

    private final Collection<E> collection;

    /// Constructs a set view of the specified collection.
    ///
    /// @param collectionArg the collection to adapt.
    public CollectonAsSet(final Collection<E> collectionArg) {
        this.collection = collectionArg;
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
    public Iterator<E> iterator() {
        return collection.iterator();
    }

    @Override
    public Object [] toArray() {
        return collection.toArray();
    }

    @Override
    public <T> T [] toArray(final T [] a) {
        return collection.toArray(a);
    }

    @Override
    public boolean add(final E e) {
        return collection.add(e);
    }

    @Override
    public boolean remove(final Object o) {
        return collection.remove(o);
    }

    @Override
    public boolean containsAll(final Collection<?> c) {
        return collection.containsAll(c);
    }

    @Override
    public boolean addAll(final Collection<? extends E> c) {
        return collection.addAll(c);
    }

    @Override
    public boolean retainAll(final Collection<?> c) {
        return collection.retainAll(c);
    }

    @Override
    public boolean removeAll(final Collection<?> c) {
        return collection.removeAll(c);
    }

    @Override
    public void clear() {
        collection.clear();
    }
}
