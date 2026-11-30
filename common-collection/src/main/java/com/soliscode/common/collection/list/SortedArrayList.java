/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.list;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;

import com.soliscode.common.core.util.Preconditions;

/// An implementation of the `List` interface that supports a sorted list. Implements all optional list
/// operations. This implementation does not support null values: every method that stores an element refuses `null`
/// with a [NullPointerException] naming the argument, whatever the comparator, including one that orders `null`
/// (such as `Comparator.nullsFirst`). For any operation that adds or modified an
/// element at an index, the index will be used as an initial location to search for the location.
/// #API Spec
/// This class does not require the element type to be an instance of [Comparable] in order to support using
/// a non-comparable element type with an explicitly provided comparator.
/// #Implementation Note
/// The `size`, `isEmpty`, `get`, `iterator`, `get`, `clear` and
/// `listIterator` operations run in constant time.  The `contains`, `indexOf`, `lastIndexOf`
/// run in logarithmic time. The `add` and `remove` operations find the element's position in logarithmic time,
/// then move the elements after it, as [ArrayList] does, so they run in linear time; adding an element that belongs
/// at the end runs in amortized constant time.
/// The `addAll`, and `removeAll` operations run in O(n log(n)) time. This collection uses an ArrayList
/// as the underlying storage implementation. The capacity and growth characteristics will be the same as for that
/// class.
///
/// As with `ArrayList`, the list's iterators and its views by index (`subList(int, int)`) are _fail-fast_: after a
/// structural change to the list made other than through them, they throw
/// [java.util.ConcurrentModificationException], on a best-effort basis, so that a program must not depend on it for
/// its correctness. Its views by element (`subList(E, E)`, `headList`, `tailList`) follow every change, and their
/// iterators are fail-fast in the same way ([SortedList#subList(Object, boolean, Object, boolean)]).
///
/// The list is not safe to share between threads without synchronization, as `ArrayList` is not. Unlike
/// `ArrayList`'s, its views need it even when the threads only read them: reading a view after the list changed
/// brings the view up to date, a write. [com.soliscode.common.collection.view.Views#synchronizedSortedList] gives a
/// list, and views of it, that share one lock.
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
        Preconditions.notNegative(initialCapacity, "initialCapacity");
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
    /// @throws NullPointerException if the specified collection is null (with the message `c`), or contains a null
    ///         element
    /// @throws ClassCastException if the collection is not a [SortedList] and the element type does not
    ///         support the [Comparable] interface.
    public SortedArrayList(final Collection<? extends E> c) {
        super();
        this.elements = nonNullCopy(c);
        this.elements.sort(comparator());
    }

    /// Constructs a new sorted list containing the elements of the specified collection using the natural
    /// ordering of the elements.
    ///
    /// @param c the collection whose elements are to be placed into this list
    /// @param comparator comparator the comparator that will be used to order this list.
    /// @throws NullPointerException if the specified collection is null (with the message `c`), or contains a null
    ///         element
    /// @throws ClassCastException if the collection is not a [SortedList] and the element type does not
    ///         support the [Comparable] interface.
    public SortedArrayList(final Collection<? extends E> c, final Comparator<? super E> comparator) {
        super(comparator);
        this.elements = nonNullCopy(c);
        this.elements.sort(comparator);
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
        modCount++;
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
    /// the index is removed and the new element is added at the correct position, as near the index as the order
    /// allows, on the near side of any elements equal to it. A replacement in place is not a
    /// structural change: the list's index views and iterators carry on, as `ArrayList`'s do, and its element views
    /// find their indexes again if the comparator does not rank the new element equal to the old one.
    /// @complexity _constant time_ if the new element is no smaller than the one before the index and no greater than
    ///     the one after it; otherwise _linear time_: the old element is removed, and the new one's position is
    ///     found by binary search, with the elements after each moved.
    /// @param index index of the element to replace
    /// @param element element to be stored at the specified position
    /// @return the element previously at the specified position
    /// @throws NullPointerException if the specified element is null (with the message `element`); the list is
    ///         unchanged
    /// @throws IndexOutOfBoundsException if the index is out of range (`index < 0 || index >= size()`)
    @Override
    public E set(final int index, final E element) {
        Objects.requireNonNull(element, "element");
        Objects.checkIndex(index, elements.size());
        if (fitsAt(index, element)) {
            // Compared first, so that a comparator that throws leaves the list unchanged.
            final boolean ranksDifferently = comparator().compare(elements.get(index), element) != 0;
            final E previous = elements.set(index, element);
            if (ranksDifferently) {
                elementReplaced();
            }
            return previous;
        }
        // Every comparison is made before the list changes, so that a comparator that throws leaves it unchanged.
        // The element goes as near its old index as the order allows, on the near side of any elements equal to it,
        // so that a view through which it is set, which admits it, still holds it.
        final E previous = elements.get(index);
        final int to;
        if (comparator().compare(previous, element) < 0) {
            // Moving right: before the first element not below it, which is after the old index.
            to = ListOps.binaryCeilingIndexSearch(elements, element, comparator()) - 1;
        } else {
            // Moving left: after the last element not above it, which is before the old index.
            to = ListOps.binaryHigherIndexSearch(elements, element, comparator());
        }
        elements.remove(index);
        elements.add(to, element);
        modCount++;
        return previous;
    }

    /// Adds the specified element to the list in a position that maintains the sorted ordering. The index is a hint
    /// ([SortedList], "API Spec"): the element is inserted at the index if the element before it is no greater and
    /// the one at it is no smaller (or the index is an end the element belongs at), so an index next to an equal
    /// element is taken, and otherwise at the position a binary search finds for it. An element equal to one already
    /// in the list goes next to it.
    /// #Complexity
    /// If the index is the correct location for the element, no search is made; otherwise the search takes
    /// _logarithmic time_. Either way the elements after the position are moved, as [ArrayList#add(int, Object)]
    /// does, so adding runs in _amortized constant time_ only at the end of the list, and in _linear time_ elsewhere.
    ///
    /// @param index the position suggested for the element
    /// @param element element to be added to this list.
    /// @throws NullPointerException if the specified element is null (with the message `element`), on an empty list
    ///         as on any other; the list is unchanged.
    @Override
    public void add(final int index, final E element) {
        Objects.requireNonNull(element, "element");
        if (isCorrectLocation(index, element)) {
            elements.add(index, element);
        } else {
            // binarySearch returns the index of an equal element, or -(insertion point) - 1 when there is none.
            final int found = Collections.binarySearch(elements, element, comparator());
            elements.add(found >= 0 ? found : -(found + 1), element);
        }
        modCount++;
    }

    /// Adds every element of the collection to the list, each in a position that maintains the sorted ordering.
    /// The collection is copied first, so adding a list to itself adds each of its elements once.
    ///
    /// @param c the collection whose elements are to be added to this list
    /// @return `true` if this list changed as a result of the call
    /// @throws NullPointerException if the collection is null (with the message `c`), or contains a null element;
    ///         the list is then unchanged
    @Override
    public boolean addAll(final Collection<? extends E> c) {
        return super.addAll(nonNullCopy(c));
    }

    /// Adds every element of the collection to the list, each in a position that maintains the sorted ordering,
    /// with the index as a hint for the first ([#add(int, Object)]). The collection is copied first, so adding a
    /// list to itself adds each of its elements once.
    ///
    /// @param index the position suggested for the first element
    /// @param c the collection whose elements are to be added to this list
    /// @return `true` if this list changed as a result of the call
    /// @throws NullPointerException if the collection is null (with the message `c`), or contains a null element;
    ///         the list is then unchanged
    /// @throws IndexOutOfBoundsException if the index is out of range (`index < 0 || index > size()`)
    @Override
    public boolean addAll(final int index, final Collection<? extends E> c) {
        return super.addAll(index, nonNullCopy(c));
    }

    /// {@inheritDoc}
    @Override
    public E remove(final int index) {
        final E removed = elements.remove(index);
        modCount++;
        return removed;
    }
}
