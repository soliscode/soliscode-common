/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.Map;
import java.util.SequencedMap;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.IterableOps;

/// A view of an underlying sequenced map that contains only the entries whose key satisfies a key filter and whose
/// value satisfies a value filter.
///
/// @param <K> the class of the keys in the map.
/// @param <V> the class of the values in the map.
public class FilteredSequencedMapView<K,V> extends FilteredMapView<K,V> implements SequencedMap<K,V> {

    private final SequencedMap<K, V> sequenced;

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

    @Override
    public Map.@Nullable Entry<K, V> firstEntry() {
        return IterableOps.findFirst(entrySet(), this::applyEntryFilter);
    }

    @Override
    public Map.@Nullable Entry<K, V> lastEntry() {
        return IterableOps.findFirst(reversed().entrySet(), this::applyEntryFilter);
    }

    @Override
    public Map.@Nullable Entry<K, V> pollFirstEntry() {
        return IterableOps.pollFirst(entrySet(), this::applyEntryFilter);
    }

    @Override
    public Map.@Nullable Entry<K,V> pollLastEntry() {
        return IterableOps.pollFirst(reversed().entrySet(), this::applyEntryFilter);
    }

    // This could replace a value without returning it if the value does not satisfy the filter.
    @Override
    public @Nullable V putFirst(final K key, final V value) {
        if (applyFilter(key, value)) {
            V old = sequenced.putFirst(key, value);
            if (old != null && applyValueFilter(old)) {
                return old;
            }
            return null;
        }
        throw new IllegalArgumentException();
    }
}
