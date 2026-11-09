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

import java.util.AbstractList;
import java.util.Collections;
import java.util.Comparator;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.proxy.ListIteratorProxy;
import com.soliscode.common.collection.view.Views;

/// This class provides a skeletal implementation of the [SortedList] interface to minimize the effort required
/// to implement this interface.
///
/// #Implementation Spec
/// The implementation of several methods in this class assume that the use of a binary search
/// (via [Collections#binarySearch]) is the most efficient way of locating an element in the list. If the
/// structure of the underlying element store provides a more efficient way of locating an element, then these
/// methods will need to be overridden. These methods include:
/// [#contains(Object)],
/// [#remove(Object)],
/// [#indexOf(Object)].
///
/// @param <E> The type of the element in the list.
/// @author evanbergstrom
/// @since 1.0
public abstract class AbstractSortedList<E> extends AbstractList<E> implements SortedList<E> {

    private final Comparator<? super E> comparator;

    /// Creates a list sorted by the natural ordering of its elements, which must implement [Comparable].
    protected AbstractSortedList() {
        this.comparator = (o1, o2) -> {
            @SuppressWarnings("unchecked")
            Comparable<E> c1 = (Comparable<E>)o1;
            return c1.compareTo(o2);
        };
    }

    /// Creates a list sorted by the given comparator.
    ///
    /// @param comparatorArg the comparator that orders the elements
    protected AbstractSortedList(final Comparator<? super E> comparatorArg) {
        this.comparator = comparatorArg;
    }

    // Methods for Collection Interface

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// The default implementation uses [Collections#binarySearch(List, Object, Comparator)] to locate
    /// the element. It returns `false` if the list is empty, so it will not throw [NullPointerException]
    /// if the argument is `null` in that case.
    ///
    /// @param o element whose presence in this list is to be tested
    /// @return `true` if this list contains the specified element
    /// @throws ClassCastException {@inheritDoc}
    /// @throws NullPointerException {@inheritDoc}
    @Override
    public boolean contains(final Object o) {
        if (isEmpty()) {
            return false;
        } else {
            @SuppressWarnings("unchecked")
            E e = (E) o;
            return Collections.binarySearch(this, e, comparator()) >= 0;
        }
    }

    /// Adds the specified element to the list in a position that maintains the sorted ordering.
    ///
    /// #Complexity
    /// If this method is being called on elements in an order consistent with the comparator for this collection,
    /// no search is made; otherwise the position is found by binary search, in *logarithmic time*. What inserting at
    /// that position costs depends on the subclass's storage (for [SortedArrayList], linear time except at the end).
    ///
    /// @param element The element to be added to this list
    /// @return `true` (as specified by [java.util.Collection#add])
    /// @throws NullPointerException if the specified element is `null`.
    @Override
    public boolean add(final E element) {
        return super.add(element);
    }


    /// Removes the first occurrence of the specified element from this list, if it is present. If this list does not
    /// contain the element, it is unchanged. Returns `true` if this list contained the specified element (or
    /// equivalently, if this list changed as a result of the call). The element is found by binary search, in
    /// *logarithmic time*; what removing it costs depends on the subclass's storage (for [SortedArrayList], linear
    /// time, as the elements after it move).
    ///
    /// @param o element to be removed from this list, if present
    /// @return `true` if this list contained the specified element
    /// @throws NullPointerException if the argument is `null`
    @Override
    public boolean remove(final Object o) {
        if (isEmpty()) {
            return false;
        }

        Optional<E> e = asElementType(o);
        if (e.isEmpty()) {
            return false;
        }

        int index = search(e.get());
        if (index >= 0) {
            remove(index);
            return true;
        }

        return false;
    }

    // Methods for List interface

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// An element matches the object when this list's comparator ranks them equal, as for [#contains(Object)]
    /// and [#remove(Object)]; for a comparator consistent with `equals`, that is the `List` contract. The first
    /// match is found by binary search ([#ceilingIndex]), in *logarithmic time*.
    ///
    /// @param o element to search for
    /// @return the index of the first element the comparator ranks equal to the object, or `-1` if there is none
    /// @throws NullPointerException if the argument is `null` and this list is not empty
    @Override
    public int indexOf(final Object o) {
        if (isEmpty()) {
            return -1;
        }
        final Optional<E> e = asElementType(o);
        if (e.isEmpty()) {
            return -1;
        }
        final int i = ceilingIndex(e.get());
        return i < size() && comparator().compare(get(i), e.get()) == 0 ? i : -1;
    }

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// An element matches the object when this list's comparator ranks them equal, as for [#indexOf(Object)].
    /// The last match is found by binary search ([#higherIndex]), in *logarithmic time*.
    ///
    /// @param o element to search for
    /// @return the index of the last element the comparator ranks equal to the object, or `-1` if there is none
    /// @throws NullPointerException if the argument is `null` and this list is not empty
    @Override
    public int lastIndexOf(final Object o) {
        if (isEmpty()) {
            return -1;
        }
        final Optional<E> e = asElementType(o);
        if (e.isEmpty()) {
            return -1;
        }
        final int i = higherIndex(e.get()) - 1;
        return i >= 0 && comparator().compare(get(i), e.get()) == 0 ? i : -1;
    }

    /// {@inheritDoc}
    @Override
    public ListIterator<E> listIterator() {
        return new SortedListIterator(super.listIterator(0));
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> subList(final int fromIndex, final int toIndex) {
        return new SubList(this, fromIndex, toIndex);
    }

    /// The ListIterator implementation for SortedList allows element removal, but does not allow setting or adding
    /// elements as it would not preserve the sorting order.
    private class SortedListIterator extends ListIteratorProxy<E> {

        SortedListIterator(final ListIterator<E> iterator) {
            super(iterator);
        }

        @Override
        public void set(final E e) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void add(final E e) {
            throw new UnsupportedOperationException();
        }
    }

    private class SubList extends AbstractSortedList<E> {

        private final SortedList<E> parent;
        private int fromIndex;
        private int toIndex;

        SubList(final SortedList<E> parentArg, final int fromIndexArg, final int toIndexArg) {
            super(AbstractSortedList.this.comparator);
            Objects.checkFromToIndex(fromIndexArg, toIndexArg, parentArg.size());
            this.parent = parentArg;
            this.fromIndex = fromIndexArg;
            this.toIndex = toIndexArg;
        }

        @Override
        public int size() {
            return toIndex - fromIndex;
        }

        @Override
        public boolean add(final E e) {
            return parent.add(e);
        }

        @Override
        public void clear() {
            ListIterator<E> it = parent.listIterator(fromIndex);
            for (int i = 0, n = toIndex - fromIndex; i < n; i++) {
                it.next();
                it.remove();
            }
            toIndex = fromIndex;
        }

        @Override
        public E get(final int index) {
            checkIndex(index);
            return parent.get(fromIndex + index);
        }

        @Override
        public E set(final int index, final E element) {
            checkIndex(index);
            return parent.set(fromIndex + index, element);
        }

        @Override
        public void add(final int index, final E element) {
            checkIndex(index);
            parent.add(fromIndex + index, element);
        }

        @Override
        public E remove(final int index) {
            checkIndex(index);
            final E removed = parent.remove(fromIndex + index);
            toIndex = toIndex - 1;
            return removed;
        }

        @Override
        public SortedList<E> subList(final int fIndex, final int tIndex) {
            int newFromIndex = this.fromIndex + fIndex;
            int newToIndex = this.fromIndex + tIndex;
            if (fromIndex < 0 || toIndex < 0 || newFromIndex >= this.toIndex || tIndex > this.toIndex) {
                throw new ArrayIndexOutOfBoundsException();
            }
            return new SubList(parent, newFromIndex, newToIndex);
        }

        @Override
        public Comparator<? super E> comparator() {
            return parent.comparator();
        }

        private void checkIndex(final int index) {
            Objects.checkIndex(index, size());
        }
     }

    // Methods from the SortedList interface

    @Override
    public Comparator<? super E> comparator() {
        return comparator;
    }

    /// {@inheritDoc}
    @Override
    public int search(final E e) {
        return Collections.binarySearch(this, e, comparator());
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E lower(final E e) {
        final int i = lowerIndex(e);
        if (i >= 0) {
            return get(i);
        }
        return null;
    }

    /// {@inheritDoc}
    @Override
    public int lowerIndex(final E e) {
        return ListOps.binaryLowerIndexSearch(this, e, comparator);
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E floor(final E e) {
        final int i = floorIndex(e);
        if (i >= 0) {
            return get(i);
        }
        return null;
    }

    /// {@inheritDoc}
    @Override
    public int floorIndex(final E e) {
        return ListOps.binaryFloorIndexSearch(this, e, comparator);
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E ceiling(final E e) {
        final int i = ceilingIndex(e);
        if (i < size()) {
            return get(i);
        }
        return null;
    }

    /// {@inheritDoc}
    @Override
    public int ceilingIndex(final E e) {
        return ListOps.binaryCeilingIndexSearch(this, e, comparator);
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E higher(final E e) {
        final int i = higherIndex(e);
        if (i < size()) {
            return get(i);
        }
        return null;
    }

    /// {@inheritDoc}
    @Override
    public int higherIndex(final E e) {
        return ListOps.binaryHigherIndexSearch(this, e, comparator);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> descendingList() {
        return Views.reverseSortedList(this);
    }

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// The bounds are found by binary search: the start at [#ceilingIndex] of `from` if it is inclusive and
    /// [#higherIndex] if not, the end at [#higherIndex] of `to` if it is inclusive and [#ceilingIndex] if not.
    @Override
    public SortedList<E> subList(final E from, final boolean fromInclusive, final E to, final boolean toInclusive) {
        if (comparator().compare(from, to) > 0) {
            throw new IllegalArgumentException("from is greater than to");
        }
        final int fromIndex = fromInclusive ? ceilingIndex(from) : higherIndex(from);
        final int toIndex = toInclusive ? higherIndex(to) : ceilingIndex(to);
        // Bounds the comparator ranks equal, both exclusive, give toIndex below fromIndex: the range is empty.
        return new SubList(this, fromIndex, Math.max(fromIndex, toIndex));
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> subList(final E from, final E to) {
        return subList(from, true, to, false);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> headList(final E to, final boolean inclusive) {
        final int toIndex = inclusive ? higherIndex(to) : ceilingIndex(to);
        return new SubList(this, 0, toIndex);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> headList(final E to) {
        return headList(to, false);
    }


    /// {@inheritDoc}
    @Override
    public SortedList<E> tailList(final E from, final boolean inclusive) {
        final int fromIndex = inclusive ? ceilingIndex(from) : higherIndex(from);
        return new SubList(this, fromIndex, size());
    }


    /// {@inheritDoc}
    @Override
    public SortedList<E> tailList(final E from) {
        return tailList(from, true);
    }

    // Implementation Methods

    /// Returns the object as the element type of this list, if its class is assignable from the class of the first
    /// element of this list.
    ///
    /// @param o the object to convert
    /// @return the object as an element, or an empty optional if it is not of a compatible class
    @SuppressWarnings("unchecked")
    protected Optional<E> asElementType(final Object o) {
        if (o.getClass().isAssignableFrom(get(0).getClass())) {
            return Optional.of((E) o);
        } else {
            return Optional.empty();
        }
    }

    /// Tests whether inserting the element at the given index would keep this list in sorted order.
    ///
    /// @param index the index at which the element would be inserted
    /// @param element the element to insert
    /// @return `true` if inserting the element at the index keeps the list sorted
    protected boolean isCorrectLocation(final int index, final E element) {
        Comparator<? super E> order = comparator();
        if (index == 0 && (isEmpty() || order.compare(get(0), element) >= 0)) {
            return true;
        }
        if (index == size() && (isEmpty() || order.compare(get(size() - 1), element) <= 0)) {
            return true;
        }
        return index > 0 && index < size() && order.compare(get(index - 1), element) < 0
                && order.compare(get(index), element) >= 0;
    }

    /// Returns the index of an element equal to the object under this list's ordering, found by binary search.
    /// If several elements are equal to it, which one's index is returned is not specified.
    ///
    /// @param o the object to search for
    /// @return the index of an element equal to the object, or `-1` if there is none
    protected int anyIndexOf(final Object o) {
        if (isEmpty()) {
            return -1;
        }
        final Optional<E> e = asElementType(o);
        if (e.isPresent()) {
            int i = search(e.get());
            return Math.max(i, -1);
        }
        return -1;
    }
}
