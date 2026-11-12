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

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

/// Returns a filtered view of the specified iterator. The iterator will skip any elements that do not satisfy the
/// filter. Any exceptions thrown by the filter will be relayed to the caller of the view method.
///
/// A filtered iterator will normally be created from a filtered collection view by calling the
/// [iterator][FilteredCollectionView#iterator] method:
/// ```java
///     Collection<E> filtered = Views.filteredCollection(underlying, filter);
///     Iterator<E> i = filtered.iterator();
/// ```
/// If an already existing iterator needs to be filtered, it can be created directly:
/// ```java
///     Iterator<E> filtered = Views.filteredIterator(underlying, filter);
/// ```
///
/// @param <E> the class of the elements being iterated over.
/// @author evanbergstrom
/// @since 1.0
/// @see FilteredIterableView
public class FilteredIteratorView<E> implements Iterator<E> {
    private final Iterator<E> iterator;
    private final Predicate<? super E> filter;
    /// The element `hasNext` found and `next` will return, if `hasLookAhead`.
    private @Nullable E lookAhead = null;
    /// Whether `hasNext` has taken the element `next` will return from the underlying iterator.
    private boolean hasLookAhead = false;
    /// Whether the underlying iterator has moved past the element `next` last returned, so that `remove` can no
    /// longer reach it.
    private boolean movedPastLast = false;

    /// Constructs a filtered view of the specified iterator using the provided predicate.
    ///
    /// @param iteratorArg the iterator that will be filtered
    /// @param filterArg the filter that the elements must satisfy.
    /// @throws NullPointerException if the specified iterator or filter is null
    public FilteredIteratorView(final Iterator<E> iteratorArg, final Predicate<? super E> filterArg) {
        this.iterator = Objects.requireNonNull(iteratorArg, "iterator");
        this.filter = Objects.requireNonNull(filterArg, "filter");
    }

    /// Returns `true` if the iteration has more elements that satisfy the filter. To find out, it takes elements
    /// from the underlying iterator up to the next one that satisfies the filter, which `next` then returns.
    ///
    /// @return `true` if the iteration has more elements that satisfy the filter
    @Override
    public boolean hasNext() {
        if (hasLookAhead) {
            return true;
        }
        while (iterator.hasNext()) {
            final E e = iterator.next();
            movedPastLast = true;
            if (filter.test(e)) {
                lookAhead = e;
                hasLookAhead = true;
                return true;
            }
        }
        return false;
    }

    /// Returns the next element in the iteration that satisfies the filter.
    ///
    /// @return the next element in the iteration that satisfies the filter
    /// @throws NoSuchElementException if the iteration has no more elements that satisfy the filter
    @Override
    @SuppressWarnings("NullAway") // holds an element when hasLookAhead is set; it may be a null the filter accepts
    public E next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        final E next = lookAhead;
        lookAhead = null;
        hasLookAhead = false;
        movedPastLast = false;
        return next;
    }

    /// Removes from the underlying collection the last element returned by this iterator (optional operation).
    /// This method can be called only once per call to [#next].
    ///
    /// Since this iterator must perform a look-ahead in order to determine if there are any remaining elements that
    /// satisfy the filter, it will throw an [IllegalStateException] if this method is called after `hasNext` has
    /// looked past the element `next` returned, whether or not it found another. This reads [Iterator#remove()]
    /// loosely: it allows `hasNext` between `next` and `remove`, but the underlying iterator can no longer reach the
    /// element, and removing the one it last returned would remove an element the filter hides. Apache Commons
    /// Collections' `FilterIterator` does the same. A filtered list's iterator has no such limit.
    ///
    /// The behavior of an iterator is unspecified if this method is called after a call to the
    /// [forEachRemaining][#forEachRemaining] method.
    ///
    /// @throws UnsupportedOperationException if the `remove` operation is not supported by this iterator
    /// @throws IllegalStateException if the `next` method has not yet been called, the `remove` method has already
    ///         been called after the last call to the `next` method, or `hasNext` has been called since then
    @Override
    public void remove() {
        if (movedPastLast) {
            throw new IllegalStateException();
        }
        iterator.remove();
    }

    /// Performs the given action for each remaining element that satisfies the filter until all elements have been
    /// processed or the action throws an exception.
    ///
    /// @param action The action to be performed for each element that satisfies the filter.
    /// @throws NullPointerException if the specified action is null
    @Override
    public void forEachRemaining(final Consumer<? super E> action) {
        Objects.requireNonNull(action, "action");
        if (hasLookAhead) {
            final E e = lookAhead;
            lookAhead = null;
            hasLookAhead = false;
            action.accept(e);
        }
        iterator.forEachRemaining(e -> {
            movedPastLast = true;
            if (filter.test(e)) {
                action.accept(e);
            }
        });
    }
}
