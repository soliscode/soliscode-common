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

import java.io.Serial;
import java.io.Serializable;
import java.util.Iterator;
import java.util.Objects;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.Predicate;

/// Returns a filtered view of the specified iterable. Query operations on the returned iterable "read through"
/// to the specified iterable, filtering out any elements that do not satisfy the filter. Any exceptions thrown by the
/// filter will be relayed to the caller of the view method.
///
/// When creating a filtered iterable, the [Views][com.soliscode.common.collection.view.Views] utility class
/// should be used:
/// ```java
///     Iterable<E> filtered = Views.filteredIterable(underlying, filter);
/// ```
/// If the goal is to perform an operation on the filtered iterable rather than pass it along to another method, it
/// may be more efficient to use a filtered stream:
/// ```java
///    Streams.stream(underlying).filter(filter).forEach(...);
/// ```
///
/// @param <E> the class of the elements in the iterable being filtered.
/// @author evanbergstrom
/// @since 1.0
public class FilteredIterableView<E> implements Iterable<E>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /// The filter that the elements of this view satisfy.
    protected final Predicate<? super E> filter;

    /// The underlying iterable that this view filters.
    private final Iterable<E> iterable;

    /// Constructs a filtered view of the specified iterable using the provided predicate.
    ///
    /// @param iterableArg the iterable that will be filtered
    /// @param filterArg the filter that the collection elements must satisfy.
    /// @throws NullPointerException if the specified collection or filter is null
    public FilteredIterableView(final Iterable<E> iterableArg, final Predicate<? super E> filterArg) {
        this.iterable = Objects.requireNonNull(iterableArg);
        this.filter = Objects.requireNonNull(filterArg);
    }

    /// Returns an iterator over the elements of the underlying iterator that satisfy the filter, skipping any
    /// elements that do not satisfy the filter.
    ///
    /// @return an Iterator.
    /// @see FilteredIteratorView
    @Override
    public Iterator<E> iterator() {
        return new FilteredIteratorView<>(iterable.iterator(), filter);
    }

    /// Performs the given action for each element of the filtered `Iterable` until all elements have been processed
    /// or the action throws an exception.  Actions are performed in the order of iteration, if that order is specified.
    /// Exceptions thrown by the action are relayed to the caller.
    ///
    /// @implSpec
    /// The default implementation behaves as if:
    /// ```java
    /// for (E o : this) {
    ///     if (filter.asccept(o))  action.accept(t);
    /// }
    /// ```
    /// @param action The action to be performed for each element
    /// @throws NullPointerException if the specified action is null
    /// @see Iterable#forEach
    @Override
    public void forEach(final Consumer<? super E> action) {
        Objects.requireNonNull(action, "action");
        iterable.forEach(e -> {
            if (filter.test(e)) {
                action.accept(e);
            }
        });
    }

    /// Creates a [Spliterator] over the elements described by this filtered iterable.
    ///
    /// @implNote
    /// The spliterator for the underlying iterable is used by the returned spliterator. The underlying spliterator will
    /// split the collection without regard to the filter, so it may not split the filtered iterable efficiently.
    ///
    /// @return a `Spliterator` over the elements described by this filtered `Iterable`.
    /// @see Iterable#spliterator
    @Override
    public Spliterator<E> spliterator() {
        return new FilteredSpliteratorView<>(iterable.spliterator(), filter);
    }

    /// Tests the specified object against the filter, treating an object of the wrong class as not satisfying it.
    ///
    /// @param o the object to test.
    /// @return `true` if the object satisfies the filter, `false` if it does not or if the filter cannot accept
    ///         its class.
    @SuppressWarnings("unchecked")
    protected boolean applyFilter(final Object o) {
        try {
            return filter.test((E) o);
        } catch (ClassCastException _) {
            return false;
        }
    }

    /// Returns the filter used for this filtered iterable.
    /// @return the filter.
    public Predicate<? super E> getFilter() {
        return filter;
    }
}
