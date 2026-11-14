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
import java.util.Objects;
import java.util.TreeMap;

/// A map class that safely holds and allows retrieval of objects of different types without casting. The value type
/// is stored in the class used as a key. This key allows checking of the type on insertion to guarantee that the
/// value being added is the correct type, as well allowing the map to safely cast the object to the correct type on
/// retrieval.
///
/// The typed keys are ordered by their keys (in their natural order, or by the comparator given to the
/// constructor), then, for equal keys, by the names of their value classes. So two typed keys that differ only in
/// their value class are two keys of the map, as they are of a [TypedHashMap], and a lookup finds a value only with
/// a typed key of the same value class. The map is consistent with [TypedKey#equals] if the order of the keys is
/// consistent with `K`'s `equals`, but for two distinct value classes of the same name from different class
/// loaders, which it holds as one key.
///
/// @param <K> the type of the key.
/// @author evanbergstrom
/// @since 1.0.0
public final class TypedTreeMap<K> extends AbstractTypedNavigableMap<K> {

    private final TreeMap<TypedKey<K, ?>, Object> map;

    /// Default constructor for a `TypedTreeMap` Creates an empty typed map with a
    /// tree map as the underlying implementation, whose keys are in their natural order. A key that is not
    /// [Comparable] is refused by `put` with a [ClassCastException].
    public TypedTreeMap() {
        this.map = new TreeMap<>(typedKeyOrder(naturalOrder()));
    }

    /// Creates an empty typed map, backed by a tree map, whose entries are ordered by applying the comparator to
    /// the keys of the typed keys.
    ///
    /// @param comparator the comparator for the keys
    /// @throws NullPointerException if `comparator` is `null`
    public TypedTreeMap(final Comparator<? super K> comparator) {
        this.map = new TreeMap<>(typedKeyOrder(Objects.requireNonNull(comparator, "comparator")));
    }

    /// Copy constructor for a `TypedTreeMap`. The copy holds the same mappings, ordered as the original's are, with
    /// the same comparator.
    ///
    /// @param other a typed map instance to copy.
    /// @throws NullPointerException if the other map is `null`.
    public TypedTreeMap(final TypedTreeMap<K> other) {
        this.map = new TreeMap<>(other.map);
    }

    @Override
    protected NavigableMap<TypedKey<K, ?>, Object> internalMap() {
        return map;
    }

    private static <K> Comparator<TypedKey<K, ?>> typedKeyOrder(final Comparator<? super K> keyComparator) {
        final Comparator<TypedKey<K, ?>> byKey = TypedKey.compareByKey(keyComparator);
        return byKey.thenComparing(typedKey -> typedKey.getValueClass().getName());
    }

    @SuppressWarnings("unchecked") // natural ordering: a K that is not Comparable throws ClassCastException, as TreeMap
    private static <K> Comparator<K> naturalOrder() {
        return (k1, k2) -> ((Comparable<? super K>) k1).compareTo(k2);
    }
}
