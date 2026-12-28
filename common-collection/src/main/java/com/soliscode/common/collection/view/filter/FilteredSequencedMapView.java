/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.SequencedMap;
import java.util.SequencedSet;
import java.util.Spliterator;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

/// A view of an underlying sequenced map that contains only the entries whose key satisfies a key filter and whose
/// value satisfies a value filter, in the underlying map's order.
///
/// `firstEntry`, `lastEntry`, `pollFirstEntry` and `pollLastEntry` are [SequencedMap]'s, over the entry set and the
/// reversed view's: they skip the hidden entries, and return snapshots whose `setValue` throws
/// `UnsupportedOperationException`. `putFirst` and `putLast`, like `put`, refuse a mapping the filters refuse, and
/// replace a hidden mapping of the key, returning `null`.
///
/// @param <K> the class of the keys in the map.
/// @param <V> the class of the values in the map.
public class FilteredSequencedMapView<K,V> extends FilteredMapView<K,V> implements SequencedMap<K,V> {

    private final SequencedMap<K, V> sequenced;
    /// The sequenced key set, one for the view.
    private final SequencedSet<K> sequencedKeySet = new SequencedKeySet();

    /// Constructs a filtered view of the specified sequenced map using the provided key and value filters.
    ///
    /// @param sequencedArg the sequenced map that will be filtered.
    /// @param keyFilter the filter that the keys must satisfy.
    /// @param valueFilter the filter that the values must satisfy.
    /// @throws NullPointerException if the map or either filter is null.
    public FilteredSequencedMapView(final SequencedMap<K, V> sequencedArg,
                                    final Predicate<? super K> keyFilter,
                                    final Predicate<? super V> valueFilter) {
        super(sequencedArg, keyFilter, valueFilter);
        this.sequenced = sequencedArg;
    }

    @Override
    public SequencedMap<K, V> reversed() {
        return new FilteredSequencedMapView<>(sequenced.reversed(), getKeyFilter(), getValueFilter());
    }

    /// Puts the mapping first in the underlying map, if the key and value satisfy the filters.
    ///
    /// @param key the key.
    /// @param value the value.
    /// @return the value the view showed for the key, or `null` if it showed none.
    /// @throws IllegalArgumentException if the key or the value does not satisfy its filter; the map is unchanged.
    /// @throws ClassCastException if the key or the value is of a class its filter cannot take; the map is
    ///         unchanged.
    @Override
    public @Nullable V putFirst(final K key, final V value) {
        return putChecked(key, value, sequenced::putFirst);
    }

    /// Puts the mapping last in the underlying map, if the key and value satisfy the filters.
    ///
    /// @param key the key.
    /// @param value the value.
    /// @return the value the view showed for the key, or `null` if it showed none.
    /// @throws IllegalArgumentException if the key or the value does not satisfy its filter; the map is unchanged.
    /// @throws ClassCastException if the key or the value is of a class its filter cannot take; the map is
    ///         unchanged.
    @Override
    public @Nullable V putLast(final K key, final V value) {
        return putChecked(key, value, sequenced::putLast);
    }

    /// Returns the key set as a sequenced set, one for the view, so that it is equal to itself without a query of
    /// the map; its `reversed()` is the reversed view's.
    ///
    /// @return the sequenced key set.
    @Override
    public SequencedSet<K> sequencedKeySet() {
        return sequencedKeySet;
    }

    /// The sequenced key set: the view's key set, with [SequencedSet]'s methods over it and the reversed view.
    private final class SequencedKeySet extends AbstractSet<K> implements SequencedSet<K> {
        @Override
        public Iterator<K> iterator() {
            return keySet().iterator();
        }

        @Override
        public Spliterator<K> spliterator() {
            return keySet().spliterator();
        }

        @Override
        public Stream<K> stream() {
            return keySet().stream();
        }

        @Override
        public int size() {
            return keySet().size();
        }

        @Override
        public boolean isEmpty() {
            return keySet().isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            return keySet().contains(o);
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            return keySet().remove(o);
        }

        @Override
        public void clear() {
            keySet().clear();
        }

        @Override
        public SequencedSet<K> reversed() {
            return FilteredSequencedMapView.this.reversed().sequencedKeySet();
        }
    }
}
