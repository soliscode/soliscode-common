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

package com.soliscode.common.collection.view.filter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import org.jspecify.annotations.Nullable;

/// Provides a filtered view of a specified list. Query operations on the returned collection "read through"
/// to the underlying list, automatically filtering out any elements that do not satisfy the provided filter.
/// Write operations also propagate to the underlying list. However, attempting to add or modify elements
/// that do not meet the filter criteria will result in an `IllegalArgumentException`. Any exceptions thrown by the
/// filter itself are passed directly to the caller.
///
/// To create a filtered list, the [com.soliscode.common.collection.view.Views#filteredList] utility method should be
/// used, as shown in the following example:
/// ```java
/// List<T> filtered = Views.filteredList(underlying, filter);
/// ```
/// If the goal is to apply operations directly on the filtered list, consider using a filtered stream for
/// better performance:
/// ```java
/// underlying.stream().filter(filter).forEach(...);
/// ```
/// Note that certain operations, such as `get`, `set`, `add(index)`, or `remove(index)`, that are typically
/// constant-time on the underlying list may require linear time on the filtered view due to the need to apply the
/// filter across all elements. If the filtered list is required to support `null` elements, both the underlying list
/// must permit `null` values, and the provided filter must also allow `null` values.
///
/// An index is a position among the elements that satisfy the filter; an index out of range throws an
/// [IndexOutOfBoundsException] that gives the index and the view's size. A write through the view reaches only the
/// elements that satisfy the filter: `sort`, `replaceAll`, `clear`, `removeIf` and the rest leave the other elements
/// of the underlying list where they are. The view is equal to any list with the same elements in the same order, and
/// its hash code is the one [List#hashCode()] defines.
///
/// The returned filtered list will be serializable if both the underlying list and the filter are serializable.
///
/// @param <E> the type of elements in the list being filtered
/// @author evanbergstrom
/// @since 1.0
public class FilteredListView<E> extends FilteredSequencedCollectionView<E> implements List<E> {

    /// The underlying list that this view filters.
    private final List<E> list;

    /// Constructs a filtered view of the specified list using the provided predicate. This is a _constant time_
    /// operation.
    ///
    /// @param listArg the list that will be filtered.
    /// @param filter the filter that the list elements must satisfy.
    /// @throws NullPointerException if the specified list or filter is null.
    public FilteredListView(final List<E> listArg, final Predicate<? super E> filter) {
        super(listArg, filter);
        this.list = listArg;
    }

    /// Inserts all elements from the specified collection into this list at the specified position. If any of them
    /// does not satisfy the filter, it throws an [IllegalArgumentException] and inserts none of them. The elements go
    /// into the underlying list just before the element now at that index in the view, after any elements the filter
    /// hides before that one; at index `size()`, they go at the end of the underlying list.
    ///
    /// This method shifts the element currently at the specified position (if any) and any subsequent elements
    /// to the right. The newly inserted elements will maintain the order in which they are returned by the specified
    /// collection's iterator.
    ///
    /// The behavior of this operation is undefined if the specified collection is modified while the operation
    /// is in progress. For example, if the specified collection is this list and it is non-empty, concurrent
    /// modifications may lead to unpredictable results.
    ///
    /// @param index the index at which the first element from the specified collection will be inserted.
    /// @param c the collection containing elements to be added to this list.
    /// @return `true` if this list was modified as a result of the call.
    /// @throws UnsupportedOperationException if the `addAll` operation is not supported by this list.
    /// @throws ClassCastException if the class of an element in the specified collection prevents it from being added
    ///         to this list
    /// @throws NullPointerException if the specified collection is `null` or contains one or more `null` elements and
    ///         either this list or its filter does not permit `null` elements, or if the specified collection itself
    ///         is `null`.
    /// @throws IllegalArgumentException if an element in the specified collection does not satisfy the filter, or if
    ///         any property of an element prevents it from being added to the underlying list.
    /// @throws IndexOutOfBoundsException if the index is out of range.
    /// @complexity _linear time_ based upon the number of elements in the list and the specified collection.
    @Override
    public boolean addAll(final int index, final Collection<? extends E> c) {
        final List<E> elements = acceptedCopy(c);
        return list.addAll(position(index, true), elements);
    }

    /// Replaces each element of this list that satisfies the filter with the result of applying the specified operator.
    /// If any result produced by the operator does not satisfy the filter, an `IllegalArgumentException` is thrown.
    /// Any errors or runtime exceptions thrown by the operator will be relayed to the caller.
    ///
    /// Only elements that pass the filter will be modified. The operator is applied to every element first, and if a
    /// result does not pass the filter, the operation fails with an `IllegalArgumentException` and the list is
    /// unchanged.
    ///
    /// @param operator the [UnaryOperator] to apply to each element that satisfies the filter
    /// @throws UnsupportedOperationException if the underlying list does not support `set` (through its list iterator,
    ///         if it is not [RandomAccess])
    /// @throws NullPointerException if the specified operator is `null`, or if the result of applying the operator
    ///         is `null` and the list does not allow `null` elements
    /// @throws IllegalArgumentException if the result of applying the operator to any element does not satisfy the
    ///        filter
    /// @complexity _linear time_ based upon the number of elements in the underlying list.
    @Override
    public void replaceAll(final UnaryOperator<E> operator) {
        Objects.requireNonNull(operator, "operator");
        final Visible<E> visible = visible();
        final List<E> results = new ArrayList<>(visible.elements().size());
        for (final E e : visible.elements()) {
            final E result = operator.apply(e);
            requireAccepted(result);
            results.add(result);
        }
        writeAt(visible.positions(), results);
    }

    /// Sorts the elements of this list that satisfy the filter, according to the order the comparator gives, among
    /// their own positions in the underlying list. The elements the filter hides stay where they are.
    ///
    /// @param c the comparator used to compare the elements, or `null` for their natural ordering.
    /// @throws ClassCastException if the list contains elements that are not mutually comparable.
    /// @throws UnsupportedOperationException if the underlying list does not support `set` (through its list iterator,
    ///         if it is not [RandomAccess]).
    /// @complexity _n log n_ in the number of elements in the view, and linear in the size of the underlying list.
    @Override
    public void sort(final @Nullable Comparator<? super E> c) {
        final Visible<E> visible = visible();
        final List<E> sorted = new ArrayList<>(visible.elements());
        sorted.sort(c);
        writeAt(visible.positions(), sorted);
    }

    /// Returns the element at the specified position in the filtered list. This will not be a _constant time_ operation
    /// due to the need to search the underlying list to find the correct index mapping.
    ///
    /// @param index index of the element to return.
    /// @return the element at the specified position in the filtered list.
    /// @throws IndexOutOfBoundsException if the index is out of range.
    /// @complexity _linear time_ based upon the index and the size of the underlying collection.
    @Override
    public E get(final int index) {
        return list.get(position(index, false));
    }

    /// Replaces the element at the specified position in the filtered list with the specified element. If the element
    /// does not satisfy the filter, an `IllegalArgumentException` will be thrown. This will not be a
    /// _constant time_ operation due to the need to search the underlying list to find the correct index mapping.
    ///
    /// @param index index of the element in the filtered list to replace.
    /// @param element element to be stored at the specified position.
    /// @return the element previously at the specified position.
    /// @throws UnsupportedOperationException if the `set` operation is not supported by the underlying list
    /// @throws ClassCastException if the class of the specified element prevents it from being added to the underlying
    ///         list.
    /// @throws NullPointerException if the specified element is null and the underlying list or the filter does not
    ///         permit null elements.
    /// @throws IllegalArgumentException if the specified element does not satisfy the filter or some other property of
    ///         the element prevents it from being added to the underlying list.
    /// @throws IndexOutOfBoundsException if the index is out of range.
    /// @complexity _linear time_ based upon the index and the size of the underlying collection.
    @Override
    public E set(final int index, final E element) {
        final int position = position(index, false);
        requireAccepted(element);
        return list.set(position, element);
    }

    /// Inserts the specified element at the specified position in the filtered list. If the element does not satisfy
    /// the filter, an `IllegalArgumentException` will be thrown. Shifts the element currently at that position and any
    /// subsequent elements to the right (adds one to their indices). The element goes into the underlying list just
    /// before the element now at that index in the view, after any elements the filter hides before that one; at index
    /// `size()`, it goes at the end of the underlying list. This will not be a _constant time_ operation due to the
    /// need to search the underlying list to find the correct index mapping.
    ///
    /// @param index index at which the specified element is to be inserted in the filtered list.
    /// @param element element to be inserted.
    /// @throws UnsupportedOperationException if the `add` operation is not supported by the underlying list.
    /// @throws ClassCastException if the class of the specified element prevents it from being added to the underlying
    ///         list.
    /// @throws NullPointerException if the specified element is null and the underlying list or the filter does not
    ///         permit null elements.
    /// @throws IllegalArgumentException if the specified element does not satisfy the filter or some property of the
    ///         element prevents it from being added to the underlying list.
    /// @throws IndexOutOfBoundsException if the index is out of range.
    /// @complexity _linear time_ based upon the index and the size of the underlying collection.
    @Override
    public void add(final int index, final E element) {
        final int position = position(index, true);
        requireAccepted(element);
        list.add(position, element);
    }

    /// Removes the element at the specified position in the filtered list. Shifts any subsequent elements to the left
    /// (subtracts one from their indices).  Returns the element that was removed from the list. This will not be a
    /// _constant time_ operation due to the need to search the underlying list to find the correct index mapping.
    ///
    /// @param index the index of the element to be removed.
    /// @return the element previously at the specified position.
    /// @throws UnsupportedOperationException if the `remove` operation is not supported by this list.
    /// @throws IndexOutOfBoundsException if the index is out of range.
    /// @complexity _linear time_ based upon the index and the size of the underlying collection.
    @Override
    public E remove(final int index) {
        return list.remove(position(index, false));
    }

    /// Returns the index of the first occurrence of the specified element in this filtered list, or -1 if this list
    /// does not contain the element.
    ///
    /// @param o element to search for.
    /// @return the index of the first occurrence of the specified element in this filtered list, or -1 if this list
    ///         does not contain the element
    /// @throws ClassCastException if the type of the specified element is incompatible with the underlying list.
    /// @throws NullPointerException if the specified element is null and the underlying list or the filter does not
    ///         permit null elements.
    /// @complexity _linear time_ based upon the size of the underlying collection.
    @Override
    public int indexOf(final @Nullable Object o) {
        int i = 0;
        for (final E e : list) {
            if (filter.test(e)) {
                if (Objects.equals(o, e)) {
                    return i;
                }
                i++;
            }
        }
        return -1;
    }

    /// Returns the index of the last occurrence of the specified element in this filtered list, or -1 if this list
    /// does not contain the element.
    ///
    /// @param o element to search for.
    /// @return the index of the last occurrence of the specified element in this filtered list, or -1 if this list
    ///         does not contain the element
    /// @throws ClassCastException if the type of the specified element is incompatible with the underlying list.
    /// @throws NullPointerException if the specified element is null and the underlying list or the filter does not
    ///         permit null elements.
    /// @complexity _linear time_ based upon the size of the underlying collection.
    @Override
    public int lastIndexOf(final @Nullable Object o) {
        int i = 0;
        int found = -1;
        for (final E e : list) {
            if (filter.test(e)) {
                if (Objects.equals(o, e)) {
                    found = i;
                }
                i++;
            }
        }
        return found;
    }

    /// Returns a list iterator over the elements in this list that satisfy the filter.
    ///
    /// @return a list iterator over the elements in this list that satisfy the filter.
    /// @complexity _constant time_
    @Override
    public ListIterator<E> listIterator() {
        return new FilteredListIteratorView<>(list.listIterator(), filter, 0);
    }

    /// Returns a list iterator over the elements in this list that satisfy the filter (in proper sequence), starting at
    /// the specified position in the list. The specified index indicates the first element that would be
    /// returned by an initial call to [next][ListIterator#next()].
    ///
    /// @param index index of the first element to be returned from the list iterator.
    /// @return a list iterator over the elements in the filtered list (in proper sequence), starting at the specified
    ///         position in the list
    /// @throws IndexOutOfBoundsException if the index is out of range
    /// @complexity _linear time_ in the index and the size of the underlying list.
    @Override
    public ListIterator<E> listIterator(final int index) {
        return new FilteredListIteratorView<>(list.listIterator(position(index, true)), filter, index);
    }

    /// Returns an iterator over the elements in this list that satisfy the filter: the list iterator, so `hasNext`
    /// may be called between `next` and `remove`.
    ///
    /// @return an iterator over the elements in this list that satisfy the filter.
    /// @complexity _constant time_
    @Override
    public Iterator<E> iterator() {
        return listIterator();
    }

    /// Returns a spliterator over the elements in this list that satisfy the filter. It is `SIZED` and `ORDERED`,
    /// and late-binding, as [List#spliterator()] specifies; its size is counted when it is first used.
    ///
    /// @return a spliterator over the elements in this list that satisfy the filter.
    @Override
    public Spliterator<E> spliterator() {
        return Spliterators.spliterator(this, Spliterator.ORDERED);
    }

    /// Returns a view of the portion of this filtered list between the specified `fromIndex`, inclusive, and `toIndex`,
    /// exclusive. The returned list is backed by this list, so non-structural changes in the returned list are
    /// reflected in this list, and vice-versa. The returned list supports all of the optional list operations supported
    /// by the underlying list.
    ///
    /// The semantics of the list returned by this method become undefined if the backing list (i.e., this list) is
    /// _structurally modified_ in any way other than via the returned list.
    ///
    /// @param fromIndex low endpoint (inclusive) of the subList
    /// @param toIndex high endpoint (exclusive) of the subList
    /// @return a view of the specified range within this list
    /// @throws IndexOutOfBoundsException for an illegal endpoint index value (`fromIndex < 0`, `toIndex > size()` or
    ///         `fromIndex > toIndex`)
    /// @complexity _linear time_ based upon the size of the underlying collection.
    @Override
    public List<E> subList(final int fromIndex, final int toIndex) {
        if (fromIndex > toIndex) {
            throw new IndexOutOfBoundsException("fromIndex: " + fromIndex + " > toIndex: " + toIndex);
        }
        return new FilteredListView<>(list.subList(position(fromIndex, true), position(toIndex, true)), filter);
    }

    /// {@inheritDoc}
    /// @return a reverse-ordered view of this list.
    /// @complexity _constant time_
    @Override
    public List<E> reversed() {
        return new FilteredListView<>(list.reversed(), filter);
    }

    /// Compares the specified object with this list for equality, as [List#equals(Object)] defines it: `true` if it
    /// is a list with the same elements, those that satisfy the filter, in the same order.
    ///
    /// @param o the object to compare with this list.
    /// @return `true` if the object is equal to this list.
    @Override
    public boolean equals(final @Nullable Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof List<?> other)) {
            return false;
        }
        final Iterator<E> mine = iterator();
        final Iterator<?> theirs = other.iterator();
        while (mine.hasNext() && theirs.hasNext()) {
            if (!Objects.equals(mine.next(), theirs.next())) {
                return false;
            }
        }
        return !(mine.hasNext() || theirs.hasNext());
    }

    /// Returns the hash code of this list, as [List#hashCode()] defines it over the elements that satisfy the filter.
    ///
    /// @return the hash code of this list.
    @Override
    public int hashCode() {
        int hash = 1;
        for (final E e : this) {
            hash = 31 * hash + Objects.hashCode(e);
        }
        return hash;
    }

    /// Finds the position in the underlying list of the element at an index in this view, in one walk.
    ///
    /// @param index the index in this view.
    /// @param allowEnd whether `index` may be `size()`, which gives the size of the underlying list.
    /// @return the position in the underlying list.
    /// @throws IndexOutOfBoundsException if the index is negative, or not less than the size (or greater than it,
    ///         when `allowEnd` is set).
    private int position(final int index, final boolean allowEnd) {
        int count = 0;
        int position = 0;
        for (final E e : list) {
            if (filter.test(e)) {
                if (count == index) {
                    return position;
                }
                count++;
            }
            position++;
        }
        if (allowEnd && index == count) {
            return position;
        }
        throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + count);
    }

    /// The elements of the underlying list that satisfy the filter, with their positions, from one walk.
    private Visible<E> visible() {
        final List<Integer> positions = new ArrayList<>();
        final List<E> elements = new ArrayList<>();
        int position = 0;
        for (final E e : list) {
            if (filter.test(e)) {
                positions.add(position);
                elements.add(e);
            }
            position++;
        }
        return new Visible<>(positions, elements);
    }

    /// Writes the values at the positions in the underlying list, in order: with `set(int, E)` on a list with random
    /// access (so a list whose iterator cannot `set`, as `CopyOnWriteArrayList`'s cannot, still takes it), and
    /// through the list iterator's `set` otherwise, so a linked list is walked once.
    private void writeAt(final List<Integer> positions, final List<E> values) {
        if (list instanceof RandomAccess) {
            for (int k = 0; k < positions.size(); k++) {
                list.set(positions.get(k), values.get(k));
            }
            return;
        }
        final ListIterator<E> i = list.listIterator();
        for (int k = 0; k < positions.size(); k++) {
            final int target = positions.get(k);
            while (i.nextIndex() <= target) {
                i.next();
            }
            i.set(values.get(k));
        }
    }

    /// The elements of the underlying list that satisfy the filter, and their positions in it.
    ///
    /// @param positions the positions, ascending.
    /// @param elements the elements at those positions.
    /// @param <E> the class of the elements.
    private record Visible<E>(List<Integer> positions, List<E> elements) { }
}
