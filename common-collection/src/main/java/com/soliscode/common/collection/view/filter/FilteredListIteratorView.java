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

import java.util.ListIterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

/// A list iterator over the elements of an underlying list iterator that satisfy a filter, skipping any elements
/// that do not satisfy it. Its indexes are positions among the elements that satisfy the filter.
///
/// `hasNext` and `hasPrevious` look ahead and then step the underlying iterator back, so they leave it where it
/// was, and `remove` and `set` act on the element last returned by `next` or `previous` even when one of them was
/// called in between, as [ListIterator] specifies. `set` and `add` refuse an element that does not satisfy the
/// filter with an [IllegalArgumentException], and change nothing. A change made to the list other than through
/// this iterator gives the result the underlying iterator gives for it.
///
/// @param <E> the class of the elements returned by the iterator.
public class FilteredListIteratorView<E> implements ListIterator<E> {

    /// The underlying list iterator.
    private final ListIterator<E> iterator;

    /// The filter that the elements returned must satisfy.
    private final Predicate<? super E> filter;

    /// The index, among the elements that satisfy the filter, of the element `next` would return.
    private int cursor;

    /// How the element `remove` and `set` act on was reached.
    private LastMove last = LastMove.NONE;

    /// How the element last returned was reached, if `remove` or `set` may act on it.
    private enum LastMove {
        /// Neither `next` nor `previous` has returned an element since the last `add` or `remove`.
        NONE,
        /// `next` returned it: the underlying cursor is just after it.
        NEXT,
        /// `previous` returned it: the underlying cursor is just before it.
        PREVIOUS
    }

    /// Constructs a filtered view of the specified list iterator using the provided predicate. The view starts where
    /// the underlying iterator is: its first `next` returns the first element after the underlying cursor that
    /// satisfies the filter, and its `nextIndex` is the number of elements before the cursor that satisfy it. This
    /// counts them by stepping the underlying iterator back to the start and forward again.
    ///
    /// @param iteratorArg the list iterator that will be filtered.
    /// @param filterArg the filter that the elements must satisfy.
    /// @throws NullPointerException if the iterator or the filter is null.
    public FilteredListIteratorView(final ListIterator<E> iteratorArg, final Predicate<? super E> filterArg) {
        this(iteratorArg, filterArg, countBefore(iteratorArg, filterArg));
    }

    /// Constructs a filtered view of the list iterator, whose cursor the caller knows to have `cursorArg` elements
    /// that satisfy the filter before it.
    ///
    /// @param iteratorArg the list iterator that will be filtered.
    /// @param filterArg the filter that the elements must satisfy.
    /// @param cursorArg the number of elements before the underlying cursor that satisfy the filter.
    FilteredListIteratorView(final ListIterator<E> iteratorArg, final Predicate<? super E> filterArg,
                             final int cursorArg) {
        this.iterator = Objects.requireNonNull(iteratorArg, "iterator");
        this.filter = Objects.requireNonNull(filterArg, "filter");
        this.cursor = cursorArg;
    }

    /// Counts the elements before the iterator's cursor that satisfy the filter, leaving the cursor where it was.
    private static <E> int countBefore(final ListIterator<E> iterator, final Predicate<? super E> filter) {
        Objects.requireNonNull(iterator, "iterator");
        Objects.requireNonNull(filter, "filter");
        int count = 0;
        int steps = 0;
        while (iterator.hasPrevious()) {
            steps++;
            if (filter.test(iterator.previous())) {
                count++;
            }
        }
        for (; steps > 0; steps--) {
            iterator.next();
        }
        return count;
    }

    @Override
    public boolean hasNext() {
        int steps = 0;
        boolean found = false;
        while (iterator.hasNext()) {
            steps++;
            if (filter.test(iterator.next())) {
                found = true;
                break;
            }
        }
        for (; steps > 0; steps--) {
            iterator.previous();
        }
        return found;
    }

    @Override
    public E next() {
        int steps = 0;
        while (iterator.hasNext()) {
            steps++;
            final E e = iterator.next();
            if (filter.test(e)) {
                cursor++;
                last = LastMove.NEXT;
                return e;
            }
        }
        for (; steps > 0; steps--) {
            iterator.previous();
        }
        throw new NoSuchElementException();
    }

    @Override
    public boolean hasPrevious() {
        int steps = 0;
        boolean found = false;
        while (iterator.hasPrevious()) {
            steps++;
            if (filter.test(iterator.previous())) {
                found = true;
                break;
            }
        }
        for (; steps > 0; steps--) {
            iterator.next();
        }
        return found;
    }

    @Override
    public E previous() {
        int steps = 0;
        while (iterator.hasPrevious()) {
            steps++;
            final E e = iterator.previous();
            if (filter.test(e)) {
                cursor--;
                last = LastMove.PREVIOUS;
                return e;
            }
        }
        for (; steps > 0; steps--) {
            iterator.next();
        }
        throw new NoSuchElementException();
    }

    @Override
    public int nextIndex() {
        return cursor;
    }

    @Override
    public int previousIndex() {
        return cursor - 1;
    }

    /// Removes the element last returned by `next` or `previous` from the underlying list.
    ///
    /// @throws IllegalStateException if neither `next` nor `previous` has been called, or `remove` or `add` has
    ///         been called after the last call to `next` or `previous`.
    /// @throws UnsupportedOperationException if the underlying iterator does not support `remove`.
    @Override
    public void remove() {
        if (last == LastMove.NONE) {
            throw new IllegalStateException();
        }
        reselect();
        iterator.remove();
        if (last == LastMove.NEXT) {
            cursor--;
        }
        last = LastMove.NONE;
    }

    /// Replaces the element last returned by `next` or `previous` with the specified element.
    ///
    /// @param e the element with which to replace the last element returned.
    /// @throws IllegalArgumentException if the element does not satisfy the filter.
    /// @throws IllegalStateException if neither `next` nor `previous` has been called, or `remove` or `add` has
    ///         been called after the last call to `next` or `previous`.
    /// @throws UnsupportedOperationException if the underlying iterator does not support `set`.
    @Override
    public void set(final E e) {
        if (last == LastMove.NONE) {
            throw new IllegalStateException();
        }
        requireAccepted(e);
        reselect();
        iterator.set(e);
    }

    /// Inserts the specified element into the list, immediately before the element `next` would return and after
    /// the element `previous` would return.
    ///
    /// @param e the element to insert.
    /// @throws IllegalArgumentException if the element does not satisfy the filter.
    /// @throws UnsupportedOperationException if the underlying iterator does not support `add`.
    @Override
    public void add(final E e) {
        requireAccepted(e);
        iterator.add(e);
        cursor++;
        last = LastMove.NONE;
    }

    @Override
    public void forEachRemaining(final Consumer<? super E> action) {
        Objects.requireNonNull(action, "action");
        while (hasNext()) {
            action.accept(next());
        }
    }

    /// Refuses an element that does not satisfy the filter.
    private void requireAccepted(final E e) {
        if (!filter.test(e)) {
            throw new IllegalArgumentException("element " + e + " does not satisfy the filter");
        }
    }

    /// Makes the element last returned the underlying iterator's last returned element again, by one step back and
    /// forth, since looking ahead steps the underlying iterator. It does nothing if there is no such element.
    private void reselect() {
        switch (last) {
            case NEXT -> {
                iterator.previous();
                iterator.next();
            }
            case PREVIOUS -> {
                iterator.next();
                iterator.previous();
            }
            case NONE -> {
                // remove and set refuse before they get here.
            }
        }
    }
}
