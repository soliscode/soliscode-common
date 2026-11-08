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
import java.util.SequencedCollection;
import java.util.SequencedMap;
import java.util.SequencedSet;

import org.jspecify.annotations.Nullable;

/// Utility class for implementing the [TypedSequencedMap] interface.
///
/// @param <K> The type fo the key for the map
/// @author evanbergstrom
/// @since 1.0
public abstract class AbstractTypedSequencedMap<K> extends AbstractTypedMap<K> implements TypedSequencedMap<K> {

    /// Creates an abstract typed sequenced map; for use by subclasses.
    public AbstractTypedSequencedMap() {
    }

    @Override
    protected abstract SequencedMap<TypedKey<K, ?>, Object> internalMap();

    @Override
    public Map.@Nullable Entry<TypedKey<K,?>, Object> firstEntry() {
        return internalMap().firstEntry();
    }

    @Override
    public Map.@Nullable Entry<TypedKey<K,?>, Object> lastEntry(){
        return internalMap().lastEntry();
    }

    @Override
    public Map.@Nullable Entry<TypedKey<K,?>, Object> pollFirstEntry() {
        return internalMap().pollFirstEntry();
    }

    @Override
    public Map.@Nullable Entry<TypedKey<K,?>, Object> pollLastEntry() {
        return internalMap().pollLastEntry();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <V> @Nullable V putFirst(final TypedKey<K, V> k, final V v) {
        return (V) internalMap().putFirst(k, v);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <V> @Nullable V putLast(final TypedKey<K,V> k, final V v) {
        return (V) internalMap().putLast(k, v);
    }

    @Override
    public SequencedSet<TypedKey<K,?>> sequencedKeySet() {
        return internalMap().sequencedKeySet();
    }

    @Override
    public SequencedCollection<Object> sequencedValues() {
        return internalMap().sequencedValues();
    }

    @Override
    public SequencedSet<Map.Entry<TypedKey<K,?>, Object>> sequencedEntrySet() {
        return internalMap().sequencedEntrySet();
    }

    @Override
    public TypedSequencedMap<K> reversed() {
        return new TypedSequencedMapView<>(internalMap().reversed());
    }

    private static class TypedSequencedMapView<K> extends AbstractTypedSequencedMap<K> {

        private final SequencedMap<TypedKey<K, ?>, Object> map;

        TypedSequencedMapView(final SequencedMap<TypedKey<K, ?>, Object> mapArg) {
            this.map = mapArg;
        }

        @Override
        protected SequencedMap<TypedKey<K, ?>, Object> internalMap() {
            return map;
        }

        @Override
        public TypedSequencedMap<K> reversed() {
            return new TypedSequencedMapView<>(map.reversed());
        }
    }
}
