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

/// Returns a filtered view of the specified iterator. The iterartor will skip any elements that do not satisfy the
/// filter. Any exceptions thrown by the filter will be relayed to the caller of the view method.
///
/// A filtered iterator will normally be created from a filtered collection view by calling the
/// [iterator][FilteredCollectionView#iterator] method.
/// should be used:
/// ```java
///     Collection<T> filtered = CollectionOps.filteredCollection(underlying, filter);
///     Iterator<E> i = filtered.iterator();
/// ```
/// If an already existing iterator needs to be filtered, it can be created directly:
/// ```java
///     Iterator<E> filtered = CollectionOps.filteredIterator(underlying);
/// ```
///
/// @param <E> the class of the elements being iterated over.
/// @author evanbergstrom
/// @since 1.0
/// @see FilteredIterableView
public class FilteredIteratorView<E> implements Iterator<E> {
    private final Iterator<E> iterator;
    private final Predicate<? super E> filter;
    private @Nullable E lookAhead = null;

    /// Constructs a filtered view of the specified iterator using the provided predicate.
    ///
    /// @param iteratorArg the iterator that will be filtered
    /// @param filterArg the filter that the elements must satisfy.
    /// @throws NullPointerException if the specified iterator or filter is null
    public FilteredIteratorView(final Iterator<E> iteratorArg, final Predicate<? super E> filterArg) {
        this.iterator = Objects.requireNonNull(iteratorArg);
        this.filter = Objects.requireNonNull(filterArg);
    }

    /// Returns `true` if the iteration has more elements that satisfy the filter. The iterator will skip any elements
    /// that do not satisfy the filter.
    ///
    /// @return `true` if the iteration has more elements that satisfy the filter.
    /// @see Iterator#hasNext
    @Override
    public boolean hasNext() {
        if (lookAhead != null) {
            return true;
        } else if (!iterator.hasNext()) {
            return false;
        } else {
            while (iterator.hasNext()) {
                lookAhead = iterator.next();
                if (filter.test(lookAhead)) {
                    return true;
                }
            }
            lookAhead = null;
            return false;
        }
    }

    /// Returns the next element in the iteration that satisfies the filter.
    ///
    /// @return the next element in the iteration that satisfies the filter
    /// @throws NoSuchElementException if the iteration has no more elements
    @Override
    public E next() {
        if (lookAhead != null) {
            E next = lookAhead;
            lookAhead = null;
            return next;
        } else {
            while (iterator.hasNext()) {
                E next = next();
                if (filter.test(next)) {
                    return next;
                }
            }
            throw new NoSuchElementException();
        }
    }

    /// Removes from the underlying collection the last element returned by this iterator (optional operation).
    /// This method can be called only once per call to [#next].
    ///
    /// Since this iterator must perform a look-ahead in order to determine if there are any remaining elements that
    /// satisfy the filter, it will throw an [IllegalStateException] if this method is called after `hasNext` is called
    /// but before `next` is called.
    ///
    /// The behavior of an iterator is unspecified if this method is called after a call to the
    /// [forEachRemaining][#forEachRemaining] method.
    ///
    /// @throws UnsupportedOperationException if the `remove` operation is not supported by this iterator
    /// @throws IllegalStateException if the `next` method has not yet been called, or the `remove` method has already
    ///         been called after the last call to the `next` method
    @Override
    public void remove() {
        if (lookAhead != null) {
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
}
