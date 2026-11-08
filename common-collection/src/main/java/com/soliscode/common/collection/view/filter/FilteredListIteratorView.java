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
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

/// A list iterator over the elements of an underlying list iterator that satisfy a filter, skipping any elements
/// that do not satisfy it.
///
/// @param <E> the class of the elements returned by the iterator.
public class FilteredListIteratorView<E> implements ListIterator<E> {

    private final ListIterator<E> iterator;
    private final Predicate<? super E> filter;
    private @Nullable E lookAhead = null;
    private int lookAheadIndex = -1;
    private @Nullable E lookBehind = null;
    private int lookBehindIndex = -1;

    /// Constructs a filtered view of the specified list iterator using the provided predicate.
    ///
    /// @param iteratorArg the list iterator that will be filtered.
    /// @param filterArg the filter that the elements must satisfy.
    public FilteredListIteratorView(final ListIterator<E> iteratorArg, final Predicate<? super E> filterArg) {
        this.iterator = iteratorArg;
        this.filter = filterArg;

        // If the list has any filtered elements, the iterator should start on the first filtered element.
        if (hasNext()) {
            next();
        }
    }


    @Override
    public boolean hasNext() {
        if (lookAhead != null) {
            return true;
        } else if (lookBehind != null) {
            iterator.next();
            lookBehind = null;
        }
        while(iterator.hasNext()) {
            lookAheadIndex = iterator.nextIndex();
            lookAhead = iterator.next();
            if (filter.test(lookAhead)) {
                return true;
            }
        }
        lookAhead = null;
        // lookAheadIndex will be equal to the list size
        return false;
    }

    @Override
    public E next() {
        if (lookAhead != null) {
            E next = lookAhead;
            lookAhead = null;
            return next;
        } else if (lookBehind != null) {
            iterator.next();
            lookBehind = null;
        }
        while (iterator.hasNext()) {
            E next = next();
            if (filter.test(next)) {
                return next;
            }
        }
        throw new NoSuchElementException();
    }

    @Override
    public boolean hasPrevious() {
        if (lookAhead != null) {
            return true;
        } else if (lookBehind != null) {
            iterator.next();
            lookBehind = null;
        }
        while(iterator.hasPrevious()) {
            lookBehindIndex = iterator.previousIndex();
            lookBehind = iterator.previous();
            if (filter.test(lookBehind)) {
                return true;
            }
        }
        lookBehind = null;
        // lookBehindIndex will be equal to -1
        return false;
    }

    @Override
    public E previous() {
        if (lookBehind != null) {
            E prev = lookBehind;
            lookBehind = null;
            return prev;
        } else if (lookAhead != null) {
            iterator.previous();
            lookAhead = null;
        }
        while (iterator.hasPrevious()) {
            E prev = previous();
            if (filter.test(prev)) {
                return prev;
            }
        }
        throw new NoSuchElementException();
    }

    @Override
    public int nextIndex() {
        if (lookAhead != null) {
            return lookAheadIndex;
        } else if (lookBehind != null) {
            iterator.next();
            lookBehind = null;
        }
        while(iterator.hasNext()) {
            lookAheadIndex = iterator.nextIndex();
            lookAhead = iterator.next();
            if (filter.test(lookAhead)) {
                return lookAheadIndex;
            }
        }
        lookAhead = null;
        return lookAheadIndex;
    }

    @Override
    public int previousIndex() {
        if (lookBehind != null) {
            return lookBehindIndex;
        } else if (lookAhead != null) {
            iterator.previous();
            lookAhead = null;
        }
        while(iterator.hasPrevious()) {
            lookBehindIndex = iterator.previousIndex();
            lookBehind = iterator.previous();
            if (filter.test(lookBehind)) {
                return lookBehindIndex;
            }
        }
        lookBehind = null;
        return lookBehindIndex;
    }

    @Override
    public void remove() {
        resetToCurrent();
        iterator.remove();
    }

    @Override
    public void forEachRemaining(final Consumer<? super E> action) {
        if (lookBehind != null) {
            action.accept(lookBehind);
            lookBehind = null;
        }
        if (lookAhead != null) {
            action.accept(lookAhead);
            lookAhead = null;
        }
        iterator.forEachRemaining(e -> {
            if (filter.test(e)) {
                action.accept(e);
            }
        });
    }

    @Override
    public void set(final E e) {
        resetToCurrent();
        iterator.set(e);
    }

    @Override
    public void add(final E e) {
        resetToCurrent();
        iterator.set(e);
    }

    private void resetToCurrent() {
        if (lookAhead != null) {
            lookAhead = null;
            previous();
        } else if (lookBehind != null) {
            lookBehind = null;
            next();
        }
    }
}
