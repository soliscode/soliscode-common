/*
 * Copyright 2026 Evan Bergstrom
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

import org.jspecify.annotations.Nullable;

/// A skeleton of an [IntObjectMap]: `Map`'s `equals`, `hashCode` and `toString`, which an interface cannot give as
/// defaults, as [java.util.AbstractMap] gives them for a `Map`.
///
/// A subclass implements [IntObjectMap]'s abstract methods ([#get(int)], [#put(int, Object)], [#remove(int)],
/// [#cursor()], [#size()] and [#clear()]); everything else has a default. Each of the three methods here walks the
/// cursor once and allocates; in a map written by other threads, it is computed while the map may change.
///
/// @param <V> the type of values
public abstract class AbstractIntObjectMap<V> implements IntObjectMap<V> {

    /// Makes the skeleton.
    protected AbstractIntObjectMap() {
        super();
    }

    /// Compares this map with an object for equality, as [Map#equals(Object)] defines it: the object is a `Map` with
    /// the same entries. An [IntObjectMap] is read with [IntObjectMap#get(int)], any other map with `get(Integer)`.
    ///
    /// @param o the object
    /// @return `true` if the object is a map with the same entries
    @Override
    public boolean equals(final @Nullable Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof Map<?, ?> other) || other.size() != size()) {
            return false;
        }
        final IntObjectCursor<V> cursor = cursor();
        while (cursor.advance()) {
            if (!cursor.value().equals(valueIn(other, cursor.key()))) {
                return false;
            }
        }
        return true;
    }

    /// The value of a key in another map, or `null` if the map cannot hold an `Integer` key.
    private static @Nullable Object valueIn(final Map<?, ?> other, final int key) {
        if (other instanceof IntObjectMap<?> m) {
            return m.get(key);
        }
        try {
            return other.get(key);
        } catch (final ClassCastException _) {
            return null;
        }
    }

    /// The hash code, as [Map#hashCode()] defines it: the sum over the entries of `key ^ value.hashCode()`, which
    /// is [Map.Entry#hashCode()] with `Integer.hashCode(key)` equal to `key`.
    ///
    /// @return the hash code
    @Override
    public int hashCode() {
        int hash = 0;
        final IntObjectCursor<V> cursor = cursor();
        while (cursor.advance()) {
            hash += cursor.key() ^ cursor.value().hashCode();
        }
        return hash;
    }

    /// The entries in [java.util.AbstractMap]'s form, `{1=a, 2=b}`, with a value that is the map itself shown as
    /// `(this Map)`.
    ///
    /// @return the string
    @Override
    @SuppressWarnings("ReferenceEquality") // marks the map itself as a value, as AbstractMap.toString does
    public String toString() {
        final StringBuilder sb = new StringBuilder("{");
        final IntObjectCursor<V> cursor = cursor();
        boolean first = true;
        while (cursor.advance()) {
            if (!first) {
                sb.append(", ");
            }
            first = false;
            final V value = cursor.value();
            sb.append(cursor.key()).append('=').append(value == this ? "(this Map)" : value);
        }
        return sb.append('}').toString();
    }
}
