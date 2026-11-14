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

import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;

import org.jspecify.annotations.Nullable;

/// Utility class to implement the [TypedNavigableMap] interface.
///
/// @param <K> The type of the keys for the map.
/// @author evanbergstrom
/// @since 1.0
public abstract class AbstractTypedNavigableMap<K> extends AbstractTypedSortedMap<K> implements TypedNavigableMap<K> {

    /// Creates an abstract typed navigable map; for use by subclasses.
    public AbstractTypedNavigableMap() {
    }

    @Override
    protected abstract NavigableMap<TypedKey<K, ?>, Object> internalMap();

    @Override
    public Map.@Nullable Entry<TypedKey<K, ?>, Object> lowerEntry(final TypedKey<K, ?> key) {
        return internalMap().lowerEntry(key);
    }

    @Override
    public @Nullable TypedKey<K, ?> lowerKey(final TypedKey<K, ?> key) {
        return internalMap().lowerKey(key);
    }

    @Override
    public Map.@Nullable Entry<TypedKey<K, ?>, ?> floorEntry(final TypedKey<K, ?> key) {
        return internalMap().floorEntry(key);
    }

    @Override
    public @Nullable TypedKey<K, ?> floorKey(final TypedKey<K, ?> key) {
        return internalMap().floorKey(key);
    }

    @Override
    public Map.@Nullable Entry<TypedKey<K, ?>, ?> ceilingEntry(final TypedKey<K, ?> key) {
        return internalMap().ceilingEntry(key);
    }

    @Override
    public @Nullable TypedKey<K, ?> ceilingKey(final TypedKey<K, ?> key) {
        return internalMap().ceilingKey(key);
    }

    @Override
    public Map.@Nullable Entry<TypedKey<K, ?>, ?> higherEntry(final TypedKey<K, ?> key) {
        return internalMap().higherEntry(key);
    }

    @Override
    public @Nullable TypedKey<K, ?> higherKey(final TypedKey<K, ?> key) {
        return internalMap().higherKey(key);
    }

    @Override
    public TypedNavigableMap<K> descendingMap() {
        return new TypedNavigableMapView<>(internalMap().descendingMap());
    }

    @Override
    public NavigableSet<TypedKey<K, ?>> navigableKeySet() {
        return internalMap().navigableKeySet();
    }

    @Override
    public NavigableSet<TypedKey<K, ?>> descendingKeySet() {
        return internalMap().descendingKeySet();
    }

    @Override
    public TypedNavigableMap<K> subMap(final TypedKey<K, ?> fromKey, final boolean fromInclusive,
                                       final TypedKey<K, ?> toKey, final boolean toInclusive) {
        return new TypedNavigableMapView<>(internalMap().subMap(fromKey, fromInclusive, toKey, toInclusive));
    }

    @Override
    public TypedNavigableMap<K> headMap(final TypedKey<K, ?> toKey, final boolean inclusive) {
        return new TypedNavigableMapView<>(internalMap().headMap(toKey, inclusive));
    }

    @Override
    public TypedNavigableMap<K> tailMap(final TypedKey<K, ?> fromKey, final boolean inclusive) {
        return new TypedNavigableMapView<>(internalMap().tailMap(fromKey, inclusive));
    }

    private static class TypedNavigableMapView<K> extends AbstractTypedNavigableMap<K> {

        private final NavigableMap<TypedKey<K, ?>, Object> map;

        TypedNavigableMapView(final NavigableMap<TypedKey<K, ?>, Object> mapArg) {
            this.map = mapArg;
        }

        @Override
        protected NavigableMap<TypedKey<K, ?>, Object> internalMap() {
            return map;
        }

        @Override
        public TypedNavigableMap<K> subMap(final TypedKey<K, ?> fromKey, final boolean fromInclusive,
                                           final TypedKey<K, ?> toKey, final boolean toInclusive) {
            return new TypedNavigableMapView<>(map.subMap(fromKey, fromInclusive, toKey, toInclusive));
        }

        @Override
        public TypedNavigableMap<K> headMap(final TypedKey<K, ?> toKey, final boolean inclusive) {
            return new TypedNavigableMapView<>(map.headMap(toKey, inclusive));
        }

        @Override
        public TypedNavigableMap<K> tailMap(final TypedKey<K, ?> fromKey, final boolean inclusive) {
            return new TypedNavigableMapView<>(map.tailMap(fromKey, inclusive));
        }

    }
}
