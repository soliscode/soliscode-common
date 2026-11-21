/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.map;

import java.util.HashMap;
import java.util.Map;

/// A map class that safely holds and allows retrieval of objects of different types without casting. The value type
/// is stored in the class used as a key. This key allows checking of the type on insertion to guarantee that the
/// value being added is the correct type, as well allowing the map to safely cast the object to the correct type on
/// retrieval.
///
/// @author evanbergstrom
/// @since 1.0.0
/// @param <K> the type of the key.
public final class TypedHashMap<K> extends AbstractTypedMap<K> {

    private final HashMap<TypedKey<K, ?>, Object> map;

    /// Default constructor for a `TypedMap`. Creates an empty typed map with a
    /// hash map as the underlying implementation.
    public TypedHashMap() {
        this.map = new HashMap<>();
    }

    /// Copy constructor for a `TypedMap`.
    ///
    /// @param other a typed map instance to copy.
    public TypedHashMap(final TypedHashMap<K> other) {
        this.map = new HashMap<>(other.map);
    }

    @Override
    protected Map<TypedKey<K, ?>, Object> internalMap() {
        return map;
    }
}
