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
import java.util.Objects;
import java.util.Set;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

/// Returns a filtered view of the specified set. Query operations on the returned collection "read through"
/// to the specified set, filtering out any elements that do not satisfy the filter. write operation will write
/// through to the underlying set. Any attempts to write an element that does not satisfy the filter will result
/// in an [IllegalArgumentException] being thrown. Any exceptions thrown by the filter will be relayed to the caller of
/// the view method.
///
/// When creating a filtered set, the [Views][com.soliscode.common.collection.view.Views] utility class
/// should be used:
/// ```java
///     Set<T> filtered = Views.filteredSet(underlying, filter);
/// ```
/// If the goal is to perform an operation on the filtered set rather than pass it along to another method, it
/// may be more efficient to use a filtered stream:
/// ```java
///    underlying.stream.filter(filter).forEach(...);
/// ```
/// There are some methods (_i.e._ `size`, `isEmpty`, `clear`) that might be _constant time_ operations on the
/// underlying set, that will take _linear time_ in the filtered collection because of the need to apply the
/// filter to the elements.
///
/// If the filtered set should support null elements, the underlying set will need to support null
/// elements _and_ the filter will need to accept null values. The returned collection will be serializable if the
/// specified collection and filter are both serializable.
///
/// The view is equal to any set with the same elements, and its hash code is the one [Set#hashCode()] defines (#8).
///
/// @param <E> the class of the elements in the set being filtered.
/// @author evanbergstrom
/// @since 1.0
public class FilteredSetView<E> extends FilteredCollectionView<E> implements Set<E>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /// Constructs a filtered view of the specified set using the provided predicate.
    ///
    /// @param set the set that will be filtered
    /// @param filter the filter that the set elements must satisfy.
    /// @throws NullPointerException if the specified set or filter is null
    public FilteredSetView(final Set<E> set, final Predicate<? super E> filter) {
        super(set, filter);
    }

    /// Returns a spliterator over the elements that satisfy the filter, `DISTINCT`, `ORDERED` when the underlying
    /// set's spliterator is (#30), and `SIZED` by [#size()] when it is first used. It is never `SORTED`, even over a
    /// sorted set: it walks this view's iterator, in the set's order, but does not know the set's comparator.
    ///
    /// @return a spliterator over the elements that satisfy the filter
    @Override
    public Spliterator<E> spliterator() {
        final int ordered = collection().spliterator().characteristics() & Spliterator.ORDERED;
        return Spliterators.spliterator(this, Spliterator.DISTINCT | ordered);
    }

    /// Compares the specified object with this set for equality, as [Set#equals(Object)] defines it: `true` if it is
    /// a set of the same size, all of whose elements this set contains. As `AbstractSet.equals` does, it gives `false`
    /// where asking whether this set contains an element of the other throws `ClassCastException` or
    /// `NullPointerException`.
    ///
    /// @param o the object to compare with this set.
    /// @return `true` if the object is equal to this set.
    @Override
    public boolean equals(final @Nullable Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof Set<?> other) || other.size() != size()) {
            return false;
        }
        try {
            return containsAll(other);
        } catch (final ClassCastException | NullPointerException ignored) {
            return false;
        }
    }

    /// Returns the hash code of this set, as [Set#hashCode()] defines it: the sum of its elements' hash codes, `null`
    /// counting as 0.
    ///
    /// @return the hash code of this set.
    @Override
    public int hashCode() {
        int hash = 0;
        for (final E e : this) {
            hash += Objects.hashCode(e);
        }
        return hash;
    }
}
