/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.unmodifiable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.list.SortedList;

/// A view of a [SortedList] object that does not allow any modifications.
///
/// The lists it returns (its sub-lists, element views, descending list and reversed list) and its iterators are
/// unmodifiable too: each method that would change the list throws `UnsupportedOperationException`. The view and the
/// lists it returns equal, hash and print as the wrapped list does, as [List#equals] and [List#hashCode] specify.
///
/// To create an unmodifiable view of a SortedList, use the `unmodifiableSortedList` method in the
/// [Views][com.soliscode.common.collection.view.Views] utility class:
/// ```java
/// SortedList<Integer> view = Views.unmodifiableSortedList(sortedList);
///```
/// @param <E> the element type.
/// @author evanbergstrom
/// @since 1.0
public class UnmodifiableSortedListView<E> implements SortedList<E>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /// The underlying sorted list that this view presents.
    final SortedList<E> sorted;

    /// Creates an instance of `UnmodifiableSortedListView` that provides a view on the specified sorted list that does
    /// not allow modification.
    ///
    /// @param sortedArg The sorted list to create the view on.
    public UnmodifiableSortedListView(final SortedList<E> sortedArg) {
        this.sorted = sortedArg;
    }

    @Override
    public int size() {
        return sorted.size();
    }

    @Override
    public boolean isEmpty() {
        return sorted.isEmpty();
    }

    @Override
    public boolean contains(final Object o) {
        return sorted.contains(o);
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {

            private final Iterator<E> iterator = sorted.iterator();

            @Override
            public boolean hasNext() {
                return iterator.hasNext();
            }

            @Override
            public E next() {
                return iterator.next();
            }

            @Override
            public void remove() {
                throw new UnsupportedOperationException();
            }

            @Override
            public void forEachRemaining(final Consumer<? super E> action) {
                iterator.forEachRemaining(action);
            }
        };
    }

    @Override
    public void forEach(final Consumer<? super E> action) {
        sorted.forEach(action);
    }

    @Override
    public Object [] toArray() {
        return sorted.toArray();
    }

    @Override
    public <T> T [] toArray(final T [] a) {
        return sorted.toArray(a);
    }

    @Override
    public <T> T[] toArray(final IntFunction<T[]> generator) {
        return sorted.toArray(generator);
    }

    @Override
    public boolean add(final E e) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean remove(final Object o) {
        throw new UnsupportedOperationException();
    }

    @SuppressWarnings("SlowListContainsAll")
    @Override
    public boolean containsAll(final Collection<?> c) {
        return sorted.containsAll(c);
    }

    @Override
    public boolean addAll(final Collection<? extends E> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean addAll(final int index, final Collection<? extends E> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean removeAll(final Collection<?> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean removeIf(final Predicate<? super E> filter) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean retainAll(final Collection<?> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void replaceAll(final UnaryOperator<E> operator) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void sort(final Comparator<? super E> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void clear() {
        throw new UnsupportedOperationException();
    }

    @Override
    public E get(final int index) {
        return sorted.get(index);
    }

    @Override
    public E set(final int index, final E element) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void add(final int index, final E element) {
        throw new UnsupportedOperationException();
    }

    @Override
    public E remove(final int index) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int indexOf(final Object o) {
        return sorted.indexOf(o);
    }

    @Override
    public int lastIndexOf(final Object o) {
        return sorted.lastIndexOf(o);
    }

    @Override
    public ListIterator<E> listIterator() {
        return new UnmodifiableListIterator<>(sorted.listIterator());
    }

    @Override
    public ListIterator<E> listIterator(final int index) {
        return new UnmodifiableListIterator<>(sorted.listIterator(index));
    }

    private static class UnmodifiableListIterator<E> implements ListIterator<E> {
        private final ListIterator<E> iterator;

        UnmodifiableListIterator(final ListIterator<E> iteratorArg) {
            this.iterator = iteratorArg;
        }

        @Override
        public boolean hasNext() {
            return iterator.hasNext();
        }

        @Override
        public E next() {
            return iterator.next();
        }

        @Override
        public boolean hasPrevious() {
            return iterator.hasPrevious();
        }

        @Override
        public E previous() {
            return iterator.previous();
        }

        @Override
        public int nextIndex() {
            return iterator.nextIndex();
        }

        @Override
        public int previousIndex() {
            return iterator.previousIndex();
        }

        @Override
        public void remove() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void forEachRemaining(final Consumer<? super E> action) {
            ListIterator.super.forEachRemaining(action);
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

    @Override
    public Comparator<? super E> comparator() {
        return sorted.comparator();
    }

    @Override
    public int search(final E e) {
        return sorted.search(e);
    }

    @Override
    public @Nullable E lower(final E e) {
        return sorted.lower(e);
    }

    @Override
    public int lowerIndex(final E e) {
        return sorted.lowerIndex(e);
    }

    @Override
    public @Nullable E floor(final E e) {
        return sorted.floor(e);
    }

    @Override
    public int floorIndex(final E e) {
        return sorted.floorIndex(e);
    }

    @Override
    public @Nullable E ceiling(final E e) {
        return sorted.ceiling(e);
    }

    @Override
    public int ceilingIndex(final E e) {
        return sorted.ceilingIndex(e);
    }

    @Override
    public @Nullable E higher(final E e) {
        return sorted.higher(e);
    }

    @Override
    public int higherIndex(final E e) {
        return sorted.higherIndex(e);
    }

    /// {@inheritDoc}
    /// @implNote The returned list is unmodifiable, as `subList`'s is.
    @Override
    public SortedList<E> descendingList() {
        return new UnmodifiableSortedListView<>(sorted.descendingList());
    }

    /// {@inheritDoc}
    /// @implNote The returned list is unmodifiable.
    @Override
    public SortedList<E> subList(final int fromIndex, final int toIndex) {
        return new UnmodifiableSortedListView<>(sorted.subList(fromIndex, toIndex));
    }

    @Override
    public Spliterator<E> spliterator() {
        return SortedList.super.spliterator();
    }

    @Override
    public Stream<E> stream() {
        return SortedList.super.stream();
    }

    @Override
    public Stream<E> parallelStream() {
        return SortedList.super.parallelStream();
    }

    @Override
    public void addFirst(final E e) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void addLast(final E e) {
        throw new UnsupportedOperationException();
    }

    @Override
    public E getFirst() {
        return sorted.getFirst();
    }

    @Override
    public E getLast() {
        return sorted.getLast();
    }

    @Override
    public E removeFirst() {
        throw new UnsupportedOperationException();
    }

    @Override
    public E removeLast() {
        throw new UnsupportedOperationException();
    }

    /// {@inheritDoc}
    /// @implNote The returned list is [#descendingList()]: it is unmodifiable.
    @Override
    public List<E> reversed() {
        return descendingList();
    }

    @Override
    public SortedList<E> subList(final E from, final boolean fromInclusive, final E to, final boolean toInclusive) {
        return new UnmodifiableSortedListView<>(sorted.subList(from, fromInclusive, to, toInclusive));
    }

    @Override
    public SortedList<E> subList(final E from, final E to) {
        return new UnmodifiableSortedListView<>(sorted.subList(from, to));
    }

    @Override
    public SortedList<E> headList(final E to, final boolean inclusive) {
        return new UnmodifiableSortedListView<>(sorted.headList(to, inclusive));
    }

    @Override
    public SortedList<E> headList(final E to) {
        return new UnmodifiableSortedListView<>(sorted.headList(to));
    }

    @Override
    public SortedList<E> tailList(final E from, final boolean inclusive) {
        return new UnmodifiableSortedListView<>(sorted.tailList(from, inclusive));
    }

    @Override
    public SortedList<E> tailList(final E from) {
        return new UnmodifiableSortedListView<>(sorted.tailList(from));
    }

    /// {@inheritDoc}
    /// @implSpec This method returns the wrapped list's `equals`.
    @Override
    public boolean equals(final @Nullable Object o) {
        return this == o || sorted.equals(o);
    }

    /// {@inheritDoc}
    /// @implSpec This method returns the wrapped list's `hashCode`.
    @Override
    public int hashCode() {
        return sorted.hashCode();
    }

    /// {@inheritDoc}
    /// @implSpec This method returns the wrapped list's `toString`.
    @Override
    public String toString() {
        return sorted.toString();
    }
}
