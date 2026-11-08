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
