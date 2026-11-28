/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.reversed;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.array.ArrayOps;
import com.soliscode.common.collection.proxy.ListProxy;

/// A view of an underlying list in reverse order. Changes to the view are written through to the underlying list.
///
/// @param <E> the class of the elements in the list.
public class ReverseListView<E> extends ListProxy<E> {

    /// Constructs a reverse-ordered view of the specified list.
    ///
    /// @param original the list to view in reverse.
    public ReverseListView(final List<E> original) {
        super(original);
    }

    /// Compares this view with an object for equality, as `List.equals` defines it: the object is a list with
    /// the same elements in the same order as this view, that is, in the reverse order of the original list.
    ///
    /// @param o the object to compare with this view.
    /// @return `true` if the object is a list equal to this view.
    @Override
    public boolean equals(final Object o) {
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
        return !mine.hasNext() && !theirs.hasNext();
    }

    /// Gets the hash code of this view, as `List.hashCode` defines it, over the elements in this view's order.
    ///
    /// @return the hash code.
    @Override
    public int hashCode() {
        int hashCode = 1;
        for (final E e : this) {
            hashCode = 31 * hashCode + (e == null ? 0 : e.hashCode());
        }
        return hashCode;
    }

    @Override
    @SuppressWarnings("ReferenceEquality") // marks the list itself as an element, as AbstractCollection does
    public String toString() {
        Iterator<E> it = iterator();
        if (! it.hasNext()) {
            return "[]";
        }

        StringBuilder sb = new StringBuilder();
        sb.append('[');
        for (;;) {
            E e = it.next();
            sb.append(e == this ? "(this Collection)" : e);
            if (! it.hasNext()) {
                return sb.append(']').toString();
            }
            sb.append(',').append(' ');
        }
    }

    @Override
    public Iterator<E> iterator() {
        return new ReverseListIteratorView<>(origin());
    }

    @Override
    public void forEach(final Consumer<? super E> action) {
        for (final E e : this) {
            action.accept(e);
        }
    }

    @Override
    public Object [] toArray() {
        return ArrayOps.reverse(origin().toArray());
    }

    @Override
    @SuppressWarnings("unchecked") // As ArrayList.toArray(T[]): the copy has a's runtime type, so it is a T[].
    public <T> T [] toArray(final T [] a) {
        // One snapshot of the list, exactly sized, so that a list another thread changes is reversed whole.
        final Object[] elements = ArrayOps.reverse(origin().toArray());
        if (a.length < elements.length) {
            return (T[]) Arrays.copyOf(elements, elements.length, a.getClass());
        }
        System.arraycopy(elements, 0, a, 0, elements.length);
        if (a.length > elements.length) {
            // Collection.toArray(T[])'s contract puts null after the last element, so this T[] holds one.
            final @Nullable Object[] slots = a;
            slots[elements.length] = null;
        }
        return a;
    }

    @Override
    public <T> T[] toArray(final IntFunction<T[]> generator) {
        return ArrayOps.reverse(origin().toArray(generator));
    }

    @Override
    public boolean add(final E e) {
        origin().addFirst(e);
        return true;
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean addAll(final Collection<? extends E> c) {
        if (c.isEmpty()) {
            return false;
        } else {
            origin().addAll(0, Arrays.asList(ArrayOps.reverse((E[]) c.toArray())));
            return true;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean addAll(final int index, final Collection<? extends E> c) {
        int size = origin().size();
        checkAddIndex(index, size);
        if (c.isEmpty()) {
            return false;
        } else {
            origin().addAll(size - index, Arrays.asList(ArrayOps.reverse((E[]) c.toArray())));
            return true;
        }
    }

    @Override
    public void sort(final @Nullable Comparator<? super E> c) {
        // A null comparator is the elements' natural ordering, as List.sort specifies.
        origin().sort(c == null ? Collections.reverseOrder() : c.reversed());
    }

    @Override
    public E get(final int index) {
        int size = origin().size();
        Objects.checkIndex(index, size);
        return origin().get(reverseIndex(index));
    }

    @Override
    public E set(final int index, final E element) {
        int size = origin().size();
        Objects.checkIndex(index, size);
        return origin().set(reverseIndex(index), element);
    }

    @Override
    public void add(final int index, final E element) {
        int size = origin().size();
        checkAddIndex(index, size);
        origin().add(size - index, element);
    }

    @Override
    public E remove(final int index) {
        int size = origin().size();
        Objects.checkIndex(index, size);
        return origin().remove(reverseIndex(index));
    }

    @Override
    public int indexOf(final Object o) {
        int i = origin().lastIndexOf(o);
        if (i >= 0) {
            return reverseIndex(i);
        }
        return -1;
    }

    @Override
    public int lastIndexOf(final Object o) {
        int i = origin().indexOf(o);
        if (i >= 0) {
            return reverseIndex(i);
        }
        return -1;
    }

    @Override
    public ListIterator<E> listIterator() {
        return new ReverseListIteratorView<>(origin());
    }

    @Override
    public ListIterator<E> listIterator(final int index) {
        return new ReverseListIteratorView<>(origin(), index);
    }

    @Override
    public List<E> subList(final int fromIndex, final int toIndex) {
        int size = origin().size();
        Objects.checkFromToIndex(fromIndex, toIndex, size);
        return new ReverseListView<>(origin().subList(size - toIndex, size - fromIndex));
    }

    @Override
    public Spliterator<E> spliterator() {
        return Spliterators.spliterator(this, Spliterator.ORDERED);
    }

    @Override
    public Stream<E> stream() {
        return StreamSupport.stream(spliterator(), false);
    }

    @Override
    public Stream<E> parallelStream() {
        return StreamSupport.stream(spliterator(), true);
    }

    @Override
    public void addFirst(final E e) {
        origin().addLast(e);
    }

    @Override
    public void addLast(final E e) {
        origin().addFirst(e);
    }

    @Override
    public E getFirst() {
        return origin().getLast();
    }

    @Override
    public E getLast() {
        return origin().getFirst();
    }

    @Override
    public E removeFirst() {
        return origin().removeLast();
    }

    @Override
    public E removeLast() {
        return origin().removeFirst();
    }

    @Override
    public List<E> reversed() {
        return origin();
    }

    static void checkAddIndex(final int index, final int size) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        }
    }

    /// Converts an index in this view to the index of the same element in the underlying list.
    ///
    /// @param i an index in this view.
    /// @return the corresponding index in the underlying list.
    protected int reverseIndex(final int i) {
        return size() - i - 1;
    }
}
