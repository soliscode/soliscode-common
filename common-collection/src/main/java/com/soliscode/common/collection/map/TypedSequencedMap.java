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
import java.util.SequencedSet;

import org.jspecify.annotations.Nullable;

/// A [TypedMap] whose mappings have a defined encounter order, in the manner of [java.util.SequencedMap].
///
/// @param <K> the type of the keys wrapped by the typed keys
public interface TypedSequencedMap<K> extends TypedMap<K> {

    /// Returns a reverse-ordered view of this map.
    ///
    /// @return a reverse-ordered view of this map
    TypedSequencedMap<K> reversed();

    /// Returns the first mapping in this map, or `null` if the map is empty.
    ///
    /// @return the first mapping, or `null` if the map is empty
    Map.@Nullable Entry<TypedKey<K,?>, Object> firstEntry();

    /// Returns the last mapping in this map, or `null` if the map is empty.
    ///
    /// @return the last mapping, or `null` if the map is empty
    Map.@Nullable Entry<TypedKey<K,?>, Object> lastEntry();

    /// Removes and returns the first mapping in this map, or `null` if the map is empty.
    ///
    /// @return the removed first mapping, or `null` if the map is empty
    Map.@Nullable Entry<TypedKey<K,?>, Object> pollFirstEntry();

    /// Removes and returns the last mapping in this map, or `null` if the map is empty.
    ///
    /// @return the removed last mapping, or `null` if the map is empty
    Map.@Nullable Entry<TypedKey<K,?>, Object> pollLastEntry();

    /// Inserts the mapping into this map, or replaces its value if present, and places it first in the encounter
    /// order (optional operation).
    ///
    /// @param <V> the type of the value stored for the key
    /// @param k   the key
    /// @param v   the value
    /// @return the previous value for the key, or `null` if there was none
    <V> @Nullable V putFirst(TypedKey<K,V> k, V v);

    /// Inserts the mapping into this map, or replaces its value if present, and places it last in the encounter
    /// order (optional operation).
    ///
    /// @param <V> the type of the value stored for the key
    /// @param k   the key
    /// @param v   the value
    /// @return the previous value for the key, or `null` if there was none
    <V> @Nullable V putLast(TypedKey<K,V> k, V v);

    /// Returns a sequenced set view of this map's keys.
    ///
    /// @return a sequenced set view of the keys
    SequencedSet<TypedKey<K,?>> sequencedKeySet();

    /// Returns a sequenced collection view of this map's values.
    ///
    /// @return a sequenced collection view of the values
    SequencedCollection<Object> sequencedValues();

    /// Returns a sequenced set view of this map's mappings.
    ///
    /// @return a sequenced set view of the mappings
    SequencedSet<Map.Entry<TypedKey<K,?>, Object>> sequencedEntrySet();
}
