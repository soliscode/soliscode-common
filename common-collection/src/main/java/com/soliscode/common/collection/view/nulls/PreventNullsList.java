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

package com.soliscode.common.collection.view.nulls;

import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.function.UnaryOperator;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.view.filter.FilteredListView;

/// A view of an underlying list that refuses `null` elements, and hides any the underlying list holds.
///
/// Adding or setting a `null` through the view throws [NullPointerException]. A `null` put into the underlying list
/// another way is not an element of the view: indexes count only the other elements, and `get`, `indexOf`, the list
/// iterator, the sub-lists and the bulk operations skip it, as [FilteredListView] does with `Objects::nonNull` as its
/// filter (#8). So `size`, `get`, `set`, `add(int, E)`, `remove(int)` and the indexes take time linear in the size of
/// the underlying list, where an `ArrayList`'s own are constant: iterate rather than loop over indexes.
///
/// It is equal to any list with the same elements in the same order, as [List#equals(Object)] requires.
///
/// @param <E> the class of the elements in the list.
public class PreventNullsList<E> extends PreventNullsCollection<E> implements List<E> {

    /// The underlying list.
    final List<E> list;

    /// The underlying list without its nulls.
    private final FilteredListView<E> nonNull;

    /// Constructs a view of the specified list that refuses `null` elements.
    ///
    /// @param listArg the list to view.
    /// @throws NullPointerException if the list is null.
    public PreventNullsList(final List<E> listArg) {
        super(listArg);
        this.list = listArg;
        this.nonNull = new FilteredListView<>(listArg, Objects::nonNull);
    }

    @Override
    public boolean addAll(final int index, final Collection<? extends E> c) {
        return nonNull.addAll(index, nonNullCopy(c));
    }

    @Override
    public void replaceAll(final UnaryOperator<E> operator) {
        Objects.requireNonNull(operator, "operator");
        nonNull.replaceAll(e -> Objects.requireNonNull(operator.apply(e), "a result of operator"));
    }

    @Override
    public void sort(final @Nullable Comparator<? super E> c) {
        nonNull.sort(c);
    }

    @Override
    public E get(final int index) {
        return nonNull.get(index);
    }

    @Override
    public E set(final int index, final E element) {
        Objects.requireNonNull(element, "element");
        return nonNull.set(index, element);
    }

    @Override
    public void add(final int index, final E element) {
        Objects.requireNonNull(element, "element");
        nonNull.add(index, element);
    }

    @Override
    public E remove(final int index) {
        return nonNull.remove(index);
    }

    @Override
    public int indexOf(final Object o) {
        Objects.requireNonNull(o, "o");
        return nonNull.indexOf(o);
    }

    @Override
    public int lastIndexOf(final Object o) {
        Objects.requireNonNull(o, "o");
        return nonNull.lastIndexOf(o);
    }

    /// Returns an iterator over the elements that are not `null`: the list iterator, so `hasNext` may be called
    /// between `next` and `remove`.
    ///
    /// @return an iterator over the elements that are not `null`.
    @Override
    public Iterator<E> iterator() {
        return listIterator();
    }

    @Override
    public ListIterator<E> listIterator() {
        return new PreventNullsListIterator<>(nonNull.listIterator());
    }

    @Override
    public ListIterator<E> listIterator(final int index) {
        return new PreventNullsListIterator<>(nonNull.listIterator(index));
    }

    @Override
    public List<E> subList(final int fromIndex, final int toIndex) {
        return new PreventNullsList<>(nonNull.subList(fromIndex, toIndex));
    }

    @Override
    public void addFirst(final E e) {
        Objects.requireNonNull(e, "e");
        list.addFirst(e);
    }

    @Override
    public void addLast(final E e) {
        Objects.requireNonNull(e, "e");
        list.addLast(e);
    }

    @Override
    public E getFirst() {
        return nonNull.getFirst();
    }

    @Override
    public E getLast() {
        return nonNull.getLast();
    }

    @Override
    public E removeFirst() {
        return nonNull.removeFirst();
    }

    @Override
    public E removeLast() {
        return nonNull.removeLast();
    }

    @Override
    public List<E> reversed() {
        return new PreventNullsList<>(list.reversed());
    }

    /// A list iterator that refuses a `null` in `set` and `add`.
    ///
    /// @param <E> the class of the elements.
    private static final class PreventNullsListIterator<E> implements ListIterator<E> {
        private final ListIterator<E> iterator;

        PreventNullsListIterator(final ListIterator<E> iteratorArg) {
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
            iterator.remove();
        }

        @Override
        public void set(final E e) {
            iterator.set(Objects.requireNonNull(e, "e"));
        }

        @Override
        public void add(final E e) {
            iterator.add(Objects.requireNonNull(e, "e"));
        }
    }

    @Override
    public boolean equals(final @Nullable Object obj) {
        return obj == this || nonNull.equals(obj);
    }

    @Override
    public int hashCode() {
        return nonNull.hashCode();
    }

    @Override
    public String toString() {
        return nonNull.toString();
    }
}
