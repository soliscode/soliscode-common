/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.map;

import java.util.Comparator;
import java.util.SortedMap;

/// Utility for implementing the [TypedSortedMap] interface.
///
/// @param <K> The type of the key for the map.
/// @author evanbergstrom
/// @since 1.0
public abstract class AbstractTypedSortedMap<K> extends AbstractTypedSequencedMap<K>
    implements TypedSortedMap<K> {

    /// Creates an abstract typed sorted map; for use by subclasses.
    public AbstractTypedSortedMap() {
    }

    @Override
    protected abstract SortedMap<TypedKey<K, ?>, Object> internalMap();

    @Override
    public Comparator<? super TypedKey<K, ?>> comparator() {
        return internalMap().comparator();
    }

    @Override
    public TypedKey<K, ?> firstKey() {
        return internalMap().firstKey();
    }

    @Override
    public TypedKey<K, ?> lastKey() {
        return internalMap().lastKey();
    }

    @Override
    public TypedSortedMap<K> subMap(final TypedKey<K, ?> fromKey, final TypedKey<K, ?> toKey) {
        return new TypedSortedMapView<>(internalMap().subMap(fromKey, toKey));
    }

    @Override
    public TypedSortedMap<K> headMap(final TypedKey<K, ?> toKey) {
        return new TypedSortedMapView<>(internalMap().headMap(toKey));
    }

    @Override
    public TypedSortedMap<K> tailMap(final TypedKey<K, ?> fromKey) {
        return new TypedSortedMapView<>(internalMap().tailMap(fromKey));
    }

    private static class TypedSortedMapView<K> extends AbstractTypedSortedMap<K> {

        private final SortedMap<TypedKey<K, ?>, Object> map;

        TypedSortedMapView(final SortedMap<TypedKey<K, ?>, Object> mapArg) {
            this.map = mapArg;
        }

        @Override
        protected SortedMap<TypedKey<K, ?>, Object> internalMap() {
            return map;
        }

        @Override
        public TypedSortedMap<K> subMap(final TypedKey<K, ?> fromKey, final TypedKey<K, ?> toKey) {
            return new TypedSortedMapView<>(map.subMap(fromKey, toKey));
        }

        @Override
        public TypedSortedMap<K> headMap(final TypedKey<K, ?> toKey) {
            return new TypedSortedMapView<>(map.headMap(toKey));
        }

        @Override
        public TypedSortedMap<K> tailMap(final TypedKey<K, ?> fromKey) {
            return new TypedSortedMapView<>(map.tailMap(fromKey));
        }
    }
}
