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
        return new TypedSortedMapView<>(internalMap().headMap(fromKey));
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
