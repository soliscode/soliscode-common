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

import java.util.Iterator;
import java.util.Objects;
import java.util.function.Consumer;

import com.soliscode.common.collection.view.filter.FilteredIteratorView;

/// A view of an underlying iterator that skips `null` elements: [#hasNext()], [#next()] and
/// [#forEachRemaining(Consumer)] see only the elements that are not `null`.
///
/// To find out whether there is another element, `hasNext` takes elements from the underlying iterator up to the
/// next one that is not `null`. So [#remove()] throws [IllegalStateException] once `hasNext` has been called after
/// `next`, as [FilteredIteratorView#remove()] does: the underlying iterator has moved past the element to remove.
///
/// @param <E> the class of the elements returned by the iterator.
public class PreventNullsIterator<E> implements Iterator<E> {

    /// The underlying iterator, filtered to the elements that are not `null`.
    private final Iterator<E> iterator;

    /// Constructs a view of the specified iterator that skips `null` elements.
    ///
    /// @param iteratorArg the iterator to view.
    /// @throws NullPointerException if the iterator is null.
    public PreventNullsIterator(final Iterator<E> iteratorArg) {
        this.iterator = new FilteredIteratorView<>(Objects.requireNonNull(iteratorArg, "iterator"),
                Objects::nonNull);
    }

    @Override
    public boolean hasNext() {
        return iterator.hasNext();
    }

    @Override
    public E next() {
        return iterator.next();
    }

    /// Removes the element `next` last returned from the underlying collection.
    ///
    /// @throws IllegalStateException if `next` has not been called, `remove` has been called since the last `next`,
    ///         or `hasNext` has been called since the last `next`.
    /// @throws UnsupportedOperationException if the underlying iterator does not support `remove`.
    @Override
    public void remove() {
        iterator.remove();
    }

    @Override
    public void forEachRemaining(final Consumer<? super E> action) {
        iterator.forEachRemaining(action);
    }
}
