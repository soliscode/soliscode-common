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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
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
    ///
    /// #Implementation Spec
    /// The sub-list passes every change to this list. An insertion through it goes to the hinted index if that keeps
    /// this list sorted ([#isCorrectLocation]), and otherwise to the first index in its range that does, through this
    /// list's `add(int, E)`, which must then insert at that index; [SortedArrayList] does. A sub-list made from a
    /// sub-list passes its changes through that sub-list, so each one grows and shrinks with them, and an element
    /// must be in the range of each.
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

    /// A view of `[fromIndex, toIndex)` of a parent list, which may itself be a sub-list. It takes an element only if
    /// it fits between the parent's elements just outside the view, lies inside the bounds the view was made with,
    /// if any, and is taken by the parent ([#admits]).
    private class SubList extends AbstractSortedList<E> {

        private final AbstractSortedList<E> parent;
        private final int fromIndex;
        private int toIndex;
        private final @Nullable E lower;
        private final boolean lowerInclusive;
        private final @Nullable E upper;
        private final boolean upperInclusive;

        SubList(final AbstractSortedList<E> parentArg, final int fromIndexArg, final int toIndexArg) {
            this(parentArg, fromIndexArg, toIndexArg, null, false, null, false);
        }

        SubList(final AbstractSortedList<E> parentArg, final int fromIndexArg, final int toIndexArg,
                final @Nullable E lowerArg, final boolean lowerInclusiveArg,
                final @Nullable E upperArg, final boolean upperInclusiveArg) {
            super(AbstractSortedList.this.comparator);
            Objects.checkFromToIndex(fromIndexArg, toIndexArg, parentArg.size());
            this.parent = parentArg;
            this.fromIndex = fromIndexArg;
            this.toIndex = toIndexArg;
            this.lower = lowerArg;
            this.lowerInclusive = lowerInclusiveArg;
            this.upper = upperArg;
            this.upperInclusive = upperInclusiveArg;
        }

        @Override
        public int size() {
            return toIndex - fromIndex;
        }

        @Override
        public boolean add(final E e) {
            add(size(), e);
            return true;
        }

        @Override
        public void add(final int index, final E element) {
            checkPositionIndex(index);
            Objects.requireNonNull(element, "element");
            if (!admits(element)) {
                throw new IllegalArgumentException("element out of range: " + element);
            }
            insert(index, element);
        }

        @Override
        public boolean addAll(final Collection<? extends E> c) {
            final List<E> copy = checkedCopy(c);
            for (final E e : copy) {
                insert(size(), e);
            }
            return !copy.isEmpty();
        }

        @Override
        public boolean addAll(final int index, final Collection<? extends E> c) {
            checkPositionIndex(index);
            final List<E> copy = checkedCopy(c);
            int i = index;
            for (final E e : copy) {
                insert(i++, e);
            }
            return !copy.isEmpty();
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
        public E remove(final int index) {
            checkIndex(index);
            final E removed = parent.remove(fromIndex + index);
            toIndex = toIndex - 1;
            return removed;
        }

        @Override
        public SortedList<E> subList(final int fIndex, final int tIndex) {
            Objects.checkFromToIndex(fIndex, tIndex, size());
            return new SubList(this, fIndex, tIndex);
        }

        @Override
        public Comparator<? super E> comparator() {
            return parent.comparator();
        }

        /// In range: between the parent's elements just outside this view (an element equal to one of them is in
        /// range), inside this view's bounds, and in the parent's range.
        @Override
        boolean admits(final E e) {
            final Comparator<? super E> order = parent.comparator();
            if (fromIndex > 0 && order.compare(parent.get(fromIndex - 1), e) > 0) {
                return false;
            }
            if (toIndex < parent.size() && order.compare(e, parent.get(toIndex)) > 0) {
                return false;
            }
            if (lower != null) {
                final int c = order.compare(e, lower);
                if (c < 0 || (c == 0 && !lowerInclusive)) {
                    return false;
                }
            }
            if (upper != null) {
                final int c = order.compare(e, upper);
                if (c > 0 || (c == 0 && !upperInclusive)) {
                    return false;
                }
            }
            return parent.admits(e);
        }

        /// Inserts an element already checked to be in range: at the index if that keeps the parent sorted, and
        /// otherwise at the first index in this view's range that does.
        private void insert(final int index, final E element) {
            int at = fromIndex + index;
            if (!parent.isCorrectLocation(at, element)) {
                at = Math.max(fromIndex, parent.ceilingIndex(element));
            }
            parent.add(at, element);
            toIndex = toIndex + 1;
        }

        /// Copies the collection, refusing it before anything changes if it is null, holds a null, or holds an
        /// element out of range.
        private List<E> checkedCopy(final Collection<? extends E> c) {
            final List<E> copy = nonNullCopy(c);
            for (final E e : copy) {
                if (!admits(e)) {
                    throw new IllegalArgumentException("c contains an element out of range: " + e);
                }
            }
            return copy;
        }

        private void checkIndex(final int index) {
            Objects.checkIndex(index, size());
        }

        private void checkPositionIndex(final int index) {
            if (index < 0 || index > size()) {
                throw new IndexOutOfBoundsException("index: " + index + ", size: " + size());
            }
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
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (comparator().compare(from, to) > 0) {
            throw new IllegalArgumentException("from is greater than to");
        }
        final int fromIndex = fromInclusive ? ceilingIndex(from) : higherIndex(from);
        final int toIndex = toInclusive ? higherIndex(to) : ceilingIndex(to);
        // Bounds the comparator ranks equal, both exclusive, give toIndex below fromIndex: the range is empty.
        return new SubList(this, fromIndex, Math.max(fromIndex, toIndex), from, fromInclusive, to, toInclusive);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> subList(final E from, final E to) {
        return subList(from, true, to, false);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> headList(final E to, final boolean inclusive) {
        Objects.requireNonNull(to, "to");
        final int toIndex = inclusive ? higherIndex(to) : ceilingIndex(to);
        return new SubList(this, 0, toIndex, null, false, to, inclusive);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> headList(final E to) {
        return headList(to, false);
    }


    /// {@inheritDoc}
    @Override
    public SortedList<E> tailList(final E from, final boolean inclusive) {
        Objects.requireNonNull(from, "from");
        final int fromIndex = inclusive ? ceilingIndex(from) : higherIndex(from);
        return new SubList(this, fromIndex, size(), from, inclusive, null, false);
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

    /// Tests whether inserting the element at the given index would keep this list in sorted order: the element
    /// before the index, if any, is no greater than it, and the one at the index, if any, no smaller. An index next
    /// to an equal element is a correct location.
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
        return index > 0 && index < size() && order.compare(get(index - 1), element) <= 0
                && order.compare(get(index), element) >= 0;
    }

    /// Tests whether an element is in this list's range, for a sub-list's insertions. A list that is not a sub-list
    /// takes any element.
    ///
    /// @param e the element
    /// @return `true` if the element may be inserted
    boolean admits(final E e) {
        return true;
    }

    /// Copies the collection, refusing it if it is null (with the message `c`) or holds a null element.
    ///
    /// @param <T> the element type
    /// @param c the collection
    /// @return a copy of the collection
    static <T> List<T> nonNullCopy(final Collection<? extends T> c) {
        final List<T> copy = new ArrayList<>(Objects.requireNonNull(c, "c"));
        for (final T e : copy) {
            if (e == null) {
                throw new NullPointerException("c contains a null element");
            }
        }
        return copy;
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
