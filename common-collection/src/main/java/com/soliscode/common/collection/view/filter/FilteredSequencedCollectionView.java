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

import java.util.SequencedCollection;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Predicate;

/// Returns a filtered view of the specified sequenced collection. Query operations on the returned collection
/// "read through" to the specified collection, filtering out any elements that do not satisfy the filter. write
/// operation will write through to the underlying collection. Any attempts to write an element that does not satisfy
/// the filter will result in an [IllegalArgumentException] being thrown. Any exceptions thrown by the filter will be
/// relayed to the caller of the view method.
///
/// When creating a filtered collection, the [Views][com.soliscode.common.collection.view.Views] utility class
/// should be used:
/// ```java
///     SequencedCollection<T> filtered = Views.filteredSequencedCollection(underlying, filter);
/// ```
/// If the goal is to perform an operation on the filtered collection rather than pass it along to another method, it
/// may be more efficient to use a filtered stream:
/// ```java
///    underlying.stream.filter(filter).forEach(...);
/// ```
/// If the filtered collection should support null elements, the underlying collection will need to support null
/// elements _and_ the filter will need to accept null values. The returned collection will be serializable if the
/// specified collection and filter are both serializable.
///
/// @param <E> the class of the elements in the collection being filtered.
/// @author evanbergstrom
/// @since 1.0
/// @see FilteredCollectionView
public class FilteredSequencedCollectionView<E> extends FilteredCollectionView<E> implements SequencedCollection<E> {

    /// The underlying sequenced collection that this view filters.
    private final SequencedCollection<E> sequenced;

    /// Constructs a filtered view of the specified sequenced collection using the provided predicate.
    ///
    /// @param sequencedArg the collection that will be filtered
    /// @param filter the filter that the collection elements must satisfy.
    /// @throws NullPointerException if the specified collection or filter is null
    public FilteredSequencedCollectionView(final SequencedCollection<E> sequencedArg,
                                           final Predicate<? super E> filter) {
        super(sequencedArg, filter);
        this.sequenced = sequencedArg;
    }

    /// Attempts to add the specified element to the front of this sequenced collection if it satisfies the given
    /// filter. If the operation completes successfully and the element passes the filter, it will be the first element
    /// in the encounter order of this collection.
    ///
    /// If the filter condition is not satisfied, an `IllegalArgumentException` will be thrown, and the collection
    /// will remain unchanged. If null elements are not permitted by this collection, passing a `null` element will
    /// result in a `NullPointerException`.
    ///
    /// @param e the element to be added to the front of the collection.
    /// @throws NullPointerException if the specified element is null and this collection does not permit null elements.
    /// @throws UnsupportedOperationException if the collection does not support the `addFirst` operation.
    /// @throws IllegalArgumentException if the element does not satisfy the filter condition.
    @Override
    public void addFirst(final E e) {
        requireAccepted(e);
        sequenced.addFirst(e);
    }

    /// Attempts to add the specified element to the end of this sequenced collection if it satisfies the given filter.
    /// If the operation completes successfully and the element passes the filter, it will be the last element in the
    /// encounter order of this collection.
    ///
    /// If the filter condition is not satisfied, an `IllegalArgumentException` will be thrown, and the collection
    /// will remain unchanged. If null elements are not permitted by this collection, passing a `null` element will
    /// result in a `NullPointerException`.
    ///
    /// @param e the element to be added to the end of the collection.
    /// @throws NullPointerException if the specified element is null and this collection does not permit null elements.
    /// @throws UnsupportedOperationException if the collection does not support the `addLast` operation.
    /// @throws IllegalArgumentException if the element does not satisfy the filter condition.
    @Override
    public void addLast(final E e) {
        requireAccepted(e);
        sequenced.addLast(e);
    }

    /// Returns a spliterator over the elements that satisfy the filter, `ORDERED`, and `SIZED` by [#size()] when it
    /// is first used.
    ///
    /// @return a spliterator over the elements that satisfy the filter
    @Override
    public Spliterator<E> spliterator() {
        return Spliterators.spliterator(this, Spliterator.ORDERED);
    }

    /// Returns a view of this collection with its elements in reverse encounter order. The elements in the returned
    /// view will appear in the opposite order to their original encounter order in this collection.
    /// This reverse ordering impacts all order-sensitive operations performed on the returned view, including iteration
    /// and any order-dependent collection methods.
    /// If modifications are allowed in the returned view, those changes will directly affect the underlying collection
    /// However, visibility of modifications made directly to the underlying collection, outside of the view, may vary
    /// depending on the specific collection implementation.
    ///
    /// @return a view of this collection with reverse encounter order
    @Override
    public SequencedCollection<E> reversed() {
        return new FilteredSequencedCollectionView<>(sequenced.reversed(), filter);
    }
}
