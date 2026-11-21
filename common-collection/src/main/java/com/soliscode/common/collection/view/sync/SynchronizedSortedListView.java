/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.sync;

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

/// A wrapper class for sorted list objects that synchronizes all of the operations on the wrapped instance.
/// @param <E> the element type
/// @author evanbergstrom
/// @since 1.0
public class SynchronizedSortedListView<E> implements SortedList<E>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /// The underlying sorted list that this view synchronizes.
    private final SortedList<E> sorted;
    /// The object that the operations are synchronized on.
    private final Object mutex;

    /// Creates a synchronization wrapper class for a sorted list. The operations will be synchronized on the list
    /// object being wrapped.
    /// @param sortedArg the sorted list to wrap.
    public SynchronizedSortedListView(final SortedList<E> sortedArg) {
        this.sorted = sortedArg;
        this.mutex= this;
    }

    /// Creates a synchronization wrapper class for a sorted list. The operations will be synchronized on the `mutex`
    /// parameter.
    /// @param sortedArg the sorted list to wrap.
    /// @param mutexArg the object to use to synchronize thhe operations.
    public SynchronizedSortedListView(final SortedList<E> sortedArg, final Object mutexArg) {
        this.sorted = sortedArg;
        this.mutex = mutexArg;
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int size() {
        synchronized (mutex) {
            return sorted.size();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean isEmpty() {
        synchronized (mutex) {
            return sorted.isEmpty();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean contains(final Object o) {
        synchronized (mutex) {
            return sorted.contains(o);
        }
    }

    @Override
    public Iterator<E> iterator() {
        return sorted.iterator(); // Must be manually synchronized by the user
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public void forEach(final Consumer<? super E> action) {
        synchronized (mutex) {
            sorted.forEach(action);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public Object [] toArray() {
        synchronized (mutex) {
            return sorted.toArray();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public <T> T [] toArray(final T [] a) {
        synchronized (mutex) {
            return sorted.toArray(a);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public <T> T [] toArray(final IntFunction<T[]> generator) {
        return SortedList.super.toArray(generator);
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean add(final E e) {
        synchronized (mutex) {
            return sorted.add(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean remove(final Object o) {
        synchronized (mutex) {
            return sorted.remove(o);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @SuppressWarnings("SlowListContainsAll")
    @Override
    public boolean containsAll(final Collection<?> c) {
        synchronized (mutex) {
            return sorted.containsAll(c);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean addAll(final Collection<? extends E> c) {
        synchronized (mutex) {
            return sorted.addAll(c);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean addAll(final int index, final Collection<? extends E> c) {
        synchronized (mutex) {
            return sorted.addAll(index, c);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean removeAll(final Collection<?> c) {
        synchronized (mutex) {
            return sorted.removeAll(c);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean removeIf(final Predicate<? super E> filter) {
        synchronized (mutex) {
            return sorted.removeIf(filter);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean retainAll(final Collection<?> c) {
        synchronized (mutex) {
            return sorted.retainAll(c);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public void replaceAll(final UnaryOperator<E> operator) {
        synchronized (mutex) {
            sorted.replaceAll(operator);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public void sort(final Comparator<? super E> c) {
        synchronized (mutex) {
            sorted.sort(c);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public void clear() {
        synchronized (mutex) {
            sorted.clear();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public E get(final int index) {
        synchronized (mutex) {
            return sorted.get(index);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public E set(final int index, final E element) {
        synchronized (mutex) {
            return sorted.set(index, element);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public void add(final int index, final E element) {
        synchronized (mutex) {
            sorted.add(index, element);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public E remove(final int index) {
        synchronized (mutex) {
            return sorted.remove(index);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int indexOf(final Object o) {
        synchronized (mutex) {
            return sorted.indexOf(o);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int lastIndexOf(final Object o) {
        synchronized (mutex) {
            return sorted.lastIndexOf(o);
        }
    }

    /// {@inheritDoc}
    /// @apiNote The returned list must be manually synchronized by the user.
    @Override
    public ListIterator<E> listIterator() {
        return sorted.listIterator(); // Must be manually synchronized by the user
    }

    /// {@inheritDoc}
    /// @apiNote The returned list must be manually synchronized by the user.
    @Override
    public ListIterator<E> listIterator(final int index) {
        return sorted.listIterator(index); // Must be manually synchronized by the user
    }

    /// {@inheritDoc}
    /// @implNote The returned list is synchronized on the same mutex as this list.
    @Override
    public SortedList<E> subList(final int fromIndex, final int toIndex) {
        synchronized (mutex) {
            return new SynchronizedSortedListView<>(sorted.subList(fromIndex, toIndex), mutex);
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned iterator must be manually synchronized by the user.
    @Override
    public Spliterator<E> spliterator() {
        return sorted.spliterator(); // Must be manually synchronized by the user
    }

    /// {@inheritDoc}
    /// @implNote The returned stream must be manually synchronized by the user.
    @Override
    public Stream<E> stream() {
        return sorted.stream(); // Must be manually synchronized by the user
    }

    /// {@inheritDoc}
    /// @implNote The returned stream must be manually synchronized by the user.
    @Override
    public Stream<E> parallelStream() {
        return sorted.parallelStream(); // Must be manually synchronized by the user
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public void addFirst(final E e) {
        synchronized (mutex) {
            sorted.addFirst(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public void addLast(final E e) {
        synchronized (mutex) {
            sorted.addLast(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public E getFirst() {
        synchronized (mutex) {
            return sorted.getFirst();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public E getLast() {
        synchronized (mutex) {
            return sorted.getLast();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public E removeFirst() {
        synchronized (mutex) {
            return sorted.removeFirst();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public E removeLast() {
        synchronized (mutex) {
            return sorted.removeLast();
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned list is [#descendingList()]: it is synchronized on the same mutex as this list.
    @Override
    public List<E> reversed() {
        return descendingList();
    }

    /// {@inheritDoc}
    ///
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public Comparator<? super E> comparator() {
        synchronized (mutex) {
            return sorted.comparator();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int search(final E e) {
        synchronized (mutex) {
            return sorted.search(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public @Nullable E lower(final E e) {
        synchronized (mutex) {
            return sorted.lower(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int lowerIndex(final E e) {
        synchronized (mutex) {
            return sorted.lowerIndex(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public @Nullable E floor(final E e) {
        synchronized (mutex) {
            return sorted.floor(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int floorIndex(final E e) {
        synchronized (mutex) {
            return sorted.floorIndex(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public @Nullable E ceiling(final E e) {
        synchronized (mutex) {
            return sorted.ceiling(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int ceilingIndex(final E e) {
        synchronized (mutex) {
            return sorted.ceilingIndex(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public @Nullable E higher(final E e) {
        synchronized (mutex) {
            return sorted.higher(e);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int higherIndex(final E e) {
        synchronized (mutex) {
            return sorted.higherIndex(e);
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned list is synchronized on the same mutex as this list, as `subList`'s is.
    @Override
    public SortedList<E> descendingList() {
        synchronized (mutex) {
            return new SynchronizedSortedListView<>(sorted.descendingList(), mutex);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public boolean equals(final @Nullable Object o) {
        if (this == o) {
            return true;
        }
        synchronized (mutex) {
            return sorted.equals(o);
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public int hashCode() {
        synchronized (mutex) {
            return sorted.hashCode();
        }
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public String toString() {
        synchronized (mutex) {
            return sorted.toString();
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned list is synchronized on the same mutex as this list, and its bounds are found
    /// under that mutex.
    @Override
    public SortedList<E> subList(final E from, final boolean fromInclusive, final E to, final boolean toInclusive) {
        synchronized (mutex) {
            return new SynchronizedSortedListView<>(sorted.subList(from, fromInclusive, to, toInclusive), mutex);
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned list is synchronized on the same mutex as this list, and its bounds are found
    /// under that mutex.
    @Override
    public SortedList<E> subList(final E from, final E to) {
        synchronized (mutex) {
            return new SynchronizedSortedListView<>(sorted.subList(from, to), mutex);
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned list is synchronized on the same mutex as this list, and its bounds are found
    /// under that mutex.
    @Override
    public SortedList<E> headList(final E to, final boolean inclusive) {
        synchronized (mutex) {
            return new SynchronizedSortedListView<>(sorted.headList(to, inclusive), mutex);
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned list is synchronized on the same mutex as this list, and its bounds are found
    /// under that mutex.
    @Override
    public SortedList<E> headList(final E to) {
        synchronized (mutex) {
            return new SynchronizedSortedListView<>(sorted.headList(to), mutex);
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned list is synchronized on the same mutex as this list, and its bounds are found
    /// under that mutex.
    @Override
    public SortedList<E> tailList(final E from, final boolean inclusive) {
        synchronized (mutex) {
            return new SynchronizedSortedListView<>(sorted.tailList(from, inclusive), mutex);
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned list is synchronized on the same mutex as this list, and its bounds are found
    /// under that mutex.
    @Override
    public SortedList<E> tailList(final E from) {
        synchronized (mutex) {
            return new SynchronizedSortedListView<>(sorted.tailList(from), mutex);
        }
    }
}
