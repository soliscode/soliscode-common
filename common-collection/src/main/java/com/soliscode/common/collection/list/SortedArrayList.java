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

package com.soliscode.common.collection.list;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.RandomAccess;

import com.soliscode.common.core.util.Preconditions;

/// An implementation of the `List` interface that supports a sorted list. Implements all optional list
/// operations. This implementation does not support null values. For any operation that adds or modified an
/// element at an index, the index will be used as an initial location to search for the location.
/// #API Spec
/// This class does not require the element type to be an instance of [Comparable] in order to support using
/// a non-comparable element type with an explicitly provided comparator.
/// #Implementation Note
/// The `size`, `isEmpty`, `get`, `iterator`, `get`, `clear` and
/// `listIterator` operations run in constant time.  The `contains`, `indexOf`, `lastIndexOf`
/// run in logarithmic time. The `add` and `remove` operations run in _amortized logarithmic time_,
/// The `addAll`, and `removeAll` operations run in O(n log(n)) time. This collection uses an ArrayList
/// as the underlying storage implementation. The capacity and growth characteristics will be the same as for that
/// class.
///
/// @param <E> The type of the element in the list.
///
/// @author evanbergstrom
/// @since 1.0.0
public class SortedArrayList<E> extends AbstractSortedList<E> implements RandomAccess {

    /// Default initial capacity.
    private static final int DEFAULT_CAPACITY = 10;

    private final List<E> elements;

    /// Constructs an empty sorted list with an initial capacity of {@value DEFAULT_CAPACITY} using the natural
    /// ordering of the elements.
    ///
    /// @throws ClassCastException if the elements are not mutually comparable.
    public SortedArrayList() {
        super();
        this.elements = new ArrayList<>(DEFAULT_CAPACITY);
    }

    /// Constructs an empty sorted list with an initial capacity of {@value DEFAULT_CAPACITY} using the ordering of the
    /// elements determined by the provided comparator..
    ///
    /// @param comparator the comparator that will be used to order this list.
    /// @throws ClassCastException if the elements are not mutually comparable.
    public SortedArrayList(final Comparator<? super E> comparator) {
        super(comparator);
        this.elements = new ArrayList<>(DEFAULT_CAPACITY);
    }

    /// Constructs an empty sorted list the specified initial capacity using the natural
    /// ordering of the elements.
    /// #Implementation Note
    /// This implementation must suppress the unchecked cast warning because the element type is not
    /// required to implement the [Comparable] interface in order to support the use of elements with a
    /// provided [Comparator].
    ///
    /// @param initialCapacity the initial capacity of the list
    /// @throws IllegalArgumentException if the specified initial capacity
    ///         is negative
    public SortedArrayList(final int initialCapacity) {
        super();
        Preconditions.notNegative(initialCapacity);
        this.elements = new ArrayList<>(initialCapacity);
    }

    /// Constructs a copy of the specified sorted list, with the same elements and the same comparator.
    ///
    /// @param c the sorted list to copy
    /// @throws NullPointerException if the specified list is null
    public SortedArrayList(final SortedArrayList<E> c) {
        super(c.comparator());
        this.elements = new ArrayList<>(c.elements);
    }

    /// Constructs a new sorted list containing the elements of the specified collection using the natural
    /// ordering of the elements.
    ///
    /// @param c the collection whose elements are to be placed into this list
    /// @throws NullPointerException if the specified collection is null
    /// @throws ClassCastException if the collection is not a [SortedList] and the element type does not
    ///         support the [Comparable] interface.
    public SortedArrayList(final Collection<? extends E> c) {
        super();
        this.elements = new ArrayList<>(c);
        this.elements.sort(comparator());
    }

    /// Constructs a new sorted list containing the elements of the specified collection using the natural
    /// ordering of the elements.
    ///
    /// @param c the collection whose elements are to be placed into this list
    /// @param comparator comparator the comparator that will be used to order this list.
    /// @throws NullPointerException if the specified collection is null
    /// @throws ClassCastException if the collection is not a [SortedList] and the element type does not
    ///         support the [Comparable] interface.
    public SortedArrayList(final Collection<? extends E> c, final Comparator<? super E> comparator) {
        super(comparator);
        this.elements = new ArrayList<>(c);
        this.elements.sort(comparator);
    }

    // Methods for Object Interface

    /// {@inheritDoc}
    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SortedArrayList)) {
            return false;
        }
        return super.equals(obj);
    }

    /// {@inheritDoc}
    @Override
    public int hashCode() {
        return super.hashCode();
    }

    // Methods for Collection Interface

    /// {@inheritDoc}
    @Override
    public int size() {
        return elements.size();
    }

    /// {@inheritDoc}
    @Override
    public void clear() {
        elements.clear();
    }

    // Methods for List interface

    /// {@inheritDoc}
    @Override
    public E get(final int index) {
        return elements.get(index);
    }

    /// Replaces the element at the specified position in this list with the specified element if the new value of
    /// the element would not violate the sorting order. If it violates the order then the existing element at
    /// the index is removed and the new element is added at the correct position.
    /// @complexity _constant time_ if the element position does not change, _logarithmic time_ otherwise.
    /// @param index index of the element to replace
    /// @param element element to be stored at the specified position
    /// @return the element previously at the specified position
    /// @throws IndexOutOfBoundsException if the index is out of range (`index < 0 || index >= size()`)
    @Override
    public E set(final int index, final E element) {
        if (isCorrectLocation(index, element)) {
            return elements.set(index, element);
        } else {
            E previous = remove(index);
            add(element);
            return previous;
        }
    }

    /// Adds the specified element to the list in a position that maintains thew sorted ordering.
    /// #Complexity
    /// If the index argument is the correct location for the element that would maintain the ordering,
    /// then this method will run in _constant time_, otherwise it will run in _logarithmic time_.
    ///
    /// @param element element to be appended to this list.
    /// @throws NullPointerException if the specified element is null.
    @Override
    public void add(final int index, final E element) {
        if (isCorrectLocation(index, element)) {
            elements.add(index, element);
        } else {
            int correctIndex = Math.abs(Collections.binarySearch(elements, element, comparator()));
            elements.add(correctIndex, element);
        }
    }

    /// {@inheritDoc}
    @Override
    public E remove(final int index) {
        return elements.remove(index);
    }
}
