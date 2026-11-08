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
import java.util.NavigableMap;
import java.util.TreeMap;

/// A map class that safely holds and allows retrieval of objects of different types without casting. The value type
/// is stored in the class used as a key. This key allows checking of the type on insertion to guarantee that the
/// value being added is the correct type, as well allowing the map to safely cast the object to the correct type on
/// retrieval.
///
/// @param <K> the type of the key.
/// @author evanbergstrom
/// @since 1.0.0
public final class TypedTreeMap<K> extends AbstractTypedNavigableMap<K> {

    private final TreeMap<TypedKey<K, ?>, Object> map;

    /// Default constructor for a `TypedTreeMap` Creates an empty typed map with a
    /// tree map as the underlying implementation.
    public TypedTreeMap() {
        //noinspection SortedCollectionWithNonComparableKeys
        this.map = new TreeMap<>();
    }

    /// Creates an empty typed map, backed by a tree map, whose entries are ordered by applying the comparator to
    /// the keys of the typed keys.
    ///
    /// @param comparator the comparator for the keys
    public TypedTreeMap(final Comparator<? super K> comparator) {
        this.map = new TreeMap<>(TypedKey.compareByKey(comparator));
    }

    /// Copy constructor for a {@code TypedMap}.
    ///
    /// @param other a typed map instance to copy.
    /// @throws NullPointerException if the other nap is `null`.
    public TypedTreeMap(final TypedTreeMap<K> other) {
        this.map = new TreeMap<>(other.map);
    }

    @Override
    protected NavigableMap<TypedKey<K, ?>, Object> internalMap() {
        return map;
    }
}
