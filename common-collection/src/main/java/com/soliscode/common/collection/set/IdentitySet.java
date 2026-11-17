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
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/// A mutable set that compares its elements by identity (`==`) rather than by `equals`, backed by an
/// [IdentityHashMap]. It permits `null`, is not safe to share between threads, and its iterator is fail-fast.
///
/// This class is not a general-purpose [java.util.Set]: it departs from the contract of `Set`, which compares
/// elements by `equals`, as [IdentityHashMap] departs from that of [java.util.Map]. `contains`, `add` and `remove`
/// compare by identity, so the set may hold several elements that are equal to each other, and a copy of an element
/// is not in it. `removeAll` and `retainAll` ask the argument's `contains`, as `Set` says, so they compare by its
/// `equals` if it is an ordinary collection; `containsAll` asks this set's, by identity. `equals` and `hashCode`
/// are [AbstractSet]'s: `equals` asks whether the other set has the same size and whether this set contains, by
/// identity, each of the other set's elements, so it may not be symmetric with a set that compares by `equals`;
/// `hashCode` is the sum of the elements' `hashCode`. Over elements whose `equals` is identity, it keeps the whole
/// of `Set`'s contract.
///
/// @param <E> the type of the elements
public class IdentitySet<E> extends AbstractSet<E> {

    /// The elements, as keys; every value is [Boolean#TRUE], so `put` and `remove` return `null` only for an
    /// absent key.
    private final IdentityHashMap<E, Boolean> elements;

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
        c.forEach((e) -> elements.put(e, Boolean.TRUE));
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

    /// Returns whether the set contains the object, compared by identity.
    ///
    /// @param o the object to look for, which may be `null`
    /// @return `true` if an element of the set is `o` itself
    @Override
    public boolean contains(final @Nullable Object o) {
        return elements.containsKey(o);
    }

    /// Adds the element unless the set already contains it, compared by identity.
    ///
    /// @param e the element to add; the set accepts `null` at run time, as [IdentityHashMap] does, though `E` stands
    ///     for a non-null type
    /// @return `true` if the set did not already contain `e` itself
    @Override
    public boolean add(final E e) {
        return elements.put(e, Boolean.TRUE) == null;
    }

    /// Removes the object if the set contains it, compared by identity.
    ///
    /// @param o the object to remove, which may be `null`
    /// @return `true` if the set contained `o` itself
    @Override
    public boolean remove(final @Nullable Object o) {
        return elements.remove(o) != null;
    }

    /// Removes every element that the collection contains, asking its `contains`, as [java.util.Set#removeAll]
    /// says. [AbstractSet]'s would compare by this set's identity instead when the set is the larger.
    ///
    /// @param c the elements to remove
    /// @return `true` if the set changed
    /// @throws NullPointerException if the collection is null
    @Override
    public boolean removeAll(final Collection<?> c) {
        Objects.requireNonNull(c, "c");
        return removeIf(c::contains);
    }

    /// {@inheritDoc}
    @Override
    public void clear() {
        elements.clear();
    }
}
