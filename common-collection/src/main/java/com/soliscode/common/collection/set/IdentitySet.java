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

package com.soliscode.common.collection.set;

import java.util.AbstractSet;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Iterator;

/// A mutable set that compares its elements by identity (`==`) rather than by `equals`, backed by an
/// [IdentityHashMap].
///
/// @param <E> the type of the elements
public class IdentitySet<E> extends AbstractSet<E> {

    private final IdentityHashMap<E, ?> elements;

    /// Creates an empty set.
    public IdentitySet() {
        this.elements = new IdentityHashMap<>();
    }

    /// Creates a set containing the elements of the collection, compared by identity.
    ///
    /// @param c the elements to add
    /// @throws NullPointerException if the collection is null
    public IdentitySet(final Collection<? extends E> c) {
        this.elements = new IdentityHashMap<>();
        c.forEach((e) -> elements.put(e, null));
    }

    /// {@inheritDoc}
    @Override
    public int size() {
        return elements.size();
    }

    /// {@inheritDoc}
    @Override
    public Iterator<E> iterator() {
        return elements.keySet().iterator();
    }

    @Override
    public boolean contains(final Object o) {
        return elements.containsKey(o);
    }

    @Override
    public boolean add(final E e) {
        elements.put(e, null);
        return true;
    }

    @Override
    public boolean remove(final Object o) {
        return elements.remove(o) == null;
    }
}
