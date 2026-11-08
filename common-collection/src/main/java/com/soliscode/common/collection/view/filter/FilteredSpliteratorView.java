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

import java.util.Comparator;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.soliscode.common.core.mutable.MutableBoolean;
import com.soliscode.common.core.util.Preconditions;

/// Returns a filtered view of the specified spliterator. The spliterator will skip any elements that do not satisfy the
/// filter. Any exceptions thrown by the filter will be relayed to the caller of the view method.
///
/// A filtered spliterator will normally be created from a filtered collection view by calling the
/// [iterator][FilteredCollectionView#spliterator] method.
/// should be used:
/// ```java
///     Collection<T> filtered = CollectionOps.filteredCollection(underlying, filter);
///     Spliterator<E> i = filtered.spliterator();
/// ```
/// If an already existing spliterator needs to be filtered, it can be created directly:
/// ```java
///     Spliterator<E> filtered = CollectionOps.filteredSpliterator(underlying);
/// ```
///
/// @param <E> the class of the elements being iterated over.
/// @author evanbergstrom
/// @since 1.0
public class FilteredSpliteratorView<E> implements Spliterator<E> {
    private final Spliterator<E> iterator;
    private final Predicate<? super E> filter;

    /// Constructs a filtered view of the specified spliterator using the provided predicate.
    ///
    /// @param iteratorArg the spliterator that will be filtered
    /// @param filterArg the filter that the elements must satisfy.
    /// @throws NullPointerException if the specified iterator or filter is null
    public FilteredSpliteratorView(final Spliterator<E> iteratorArg,
                                   final Predicate<? super E> filterArg) {
        Preconditions.notNull(iteratorArg, filterArg);
        this.iterator = iteratorArg;
        this.filter = filterArg;
    }

    /// If a remaining element that satisfies the filter exists: performs the given action on it, returning `true`; else
    /// returns `false`.  If this Spliterator is [#ORDERED] the action is performed on the next siltered element in
    /// encounter order.  Exceptions thrown by the action are relayed to the caller.
    ///
    /// Subsequent behavior of a spliterator is unspecified if the action throws an exception.
    ///
    /// @param action The action whose operation is performed at-most once
    /// @return `false` if no remaining elements that satisfy the filter existed upon entry to this method, else `true`.
    /// @throws NullPointerException if the specified action is null
    @Override
    public boolean tryAdvance(final Consumer<? super E> action) {
        final MutableBoolean found = MutableBoolean.valueOf(false);
        while (!found.get()) {
            boolean done = iterator.tryAdvance((e) -> {
                if (filter.test(e)) {
                    action.accept(e);
                    found.set(true);
                }
            });
            if (done) {
                return false;
            }
        }
        return found.get();
    }

    @Override
    public void forEachRemaining(final Consumer<? super E> action) {
        iterator.forEachRemaining((e) -> {
            if (filter.test(e)) {
                action.accept(e);
            }
        });
    }

    @Override
    public Spliterator<E> trySplit() {
        return iterator.trySplit();
    }

    @Override
    public long estimateSize() {
        return iterator.estimateSize();
    }

    @Override
    public int characteristics() {
        return iterator.characteristics();
    }

    @Override
    public boolean hasCharacteristics(final int characteristics) {
        return iterator.hasCharacteristics(characteristics);
    }

    @Override
    public Comparator<? super E> getComparator() {
        return iterator.getComparator();
    }
}
