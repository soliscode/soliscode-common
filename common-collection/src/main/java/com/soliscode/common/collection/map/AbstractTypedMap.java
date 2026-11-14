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

import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.view.Views;
import com.soliscode.common.collection.view.filter.FilteredIteratorView;
import com.soliscode.common.collection.view.mapping.MappedIteratorView;

/// Utility class for implementing the [TypedMap] interface.
///
/// @param <K> The type of the keys for the map.
/// @author EvanBergstrom
/// @since 1.0
public abstract class AbstractTypedMap<K> implements TypedMap<K> {

    /// Creates an abstract typed map; for use by subclasses.
    public AbstractTypedMap() {
    }

    /// Returns the map that holds this map's entries, to which the methods of this class delegate.
    ///
    /// @return the underlying map
    protected abstract Map<TypedKey<K, ?>, Object> internalMap();

    /// Returns the number of key-value pairs in this map.
    ///
    /// @return the number of key-value pairs in this map
    @Override
    public int size() {
        return internalMap().size();
    }

    /// Returns `true` if the map contains now key-value pairs.
    ///
    /// @return `true` if the map is empty, `false` if it contains any entries.
    @Override
    public boolean isEmpty() {
        return internalMap().isEmpty();
    }

    /// Returns `true` if this map contains a mapping for the specified key.
    ///
    /// @param key  the key whose presence in this map is to be tested
    /// @return `true` if this map contains a mapping for the specified key.
    @Override
    public boolean containsKey(final TypedKey<K, ?> key) {
        return internalMap().containsKey(key);
    }

    /// Returns `true` if this map contains the value.
    ///
    /// @param value  the value whose presence in this map is to be tested
    /// @return `true` if this map contains this value, `false` if it does not.
    @Override
    public boolean containsValue(final Object value) {
        return internalMap().containsValue(value);
    }

    /// Returns the value to which the specified key is mapped, or `null` if this map contains no mapping for
    /// the key.
    ///
    /// @param <T>  the type of the value stored with the key.
    /// @param key  the key to look up.
    /// @return the value associated with the key, or null if key not in map.
    @SuppressWarnings("unchecked")
    @Override
    public <T> @Nullable T get(final TypedKey<K, T> key) {
        Object value = internalMap().get(key);
        if (!key.getValueClass().isInstance(value)) {
            return null;
        }
        return (T) value;
    }


    /// Associates the specified value with the specified key in this map. If the map previously contained a mapping for
    /// the key, the old value is replaced by the specified value.
    ///
    /// @param <V> the type of the value that can be associated with the key.
    /// @param key the key to map.
    /// @param value the value to be mapped.
    /// @return the previous value of the key, or `null` if there was no mapping
    @Override
    public <V> @Nullable V put(final TypedKey<K, V> key, final V value) {
        Object previous = internalMap().put(key, value);
        return key.getValueClass().cast(previous);
    }

    /// Removes the mapping for this key if present. If the key is not present, this returns null.
    ///
    /// @param <V> the type of the value that can be associated with the key.
    /// @param key the key to remove.
    /// @return the value the key mapped to, or null if not present.
    @Override
    public <V> @Nullable V remove(final TypedKey<K, V> key) {
        return key.getValueClass().cast(internalMap().remove(key));
    }

    /// Copies all the mappings from the specified map to this map.
    ///
    /// @param other mappings to be stored in this map.
    @Override
    public void putAll(final TypedMap<K> other) {
        for (final Map.Entry<TypedKey<K, ?>, Object> entry : other.entrySet()) {
            internalMap().put(entry.getKey(), entry.getValue());
        }
    }

    /// Removes all the mappings from this map. The map will be empty after this call returns.
    @Override
    public void clear() {
        internalMap().clear();
    }

    /// Returns a [Set] view of the keys contained in this map. The set is backed by the map, so changes to the
    /// map are reflected in the set, and vice versa.
    ///
    /// @return a set view of the keys contained in this map.
    @Override
    public Set<TypedKey<K, ?>> keySet() {
        return internalMap().keySet();
    }

    /// Returns a [Collection] view of the values contained in this map. The collection is backed by the map,
    /// so changes to the map are reflected in the collection, and vice versa.
    ///
    /// @return a collection view of the values contained in this map.
    @Override
    public Collection<Object> values() {
        return internalMap().values();
    }

    /// Returns a [Collection] view of the values contains in this map that are assignable to the class provided as a
    /// filter.
    ///
    /// @param <V> The type of the values returned.
    /// @param classFilter The class to use as a filter for the values.
    /// @return a collection view of values that are assignable to the filter class.
    public <V> Collection<V> values(final Class<V> classFilter) {
        return Views.classFilteredCollection(internalMap().values(), classFilter);
    }

    @Override
    public Set<Map.Entry<TypedKey<K, ?>, Object>> entrySet() {
        return internalMap().entrySet();
    }

    @Override
    public <V> Set<Map.Entry<TypedKey<K, ?>, V>> entrySet(final Class<V> valueClass) {
        return new ClassFilteredEntrySet<>(entrySet(), valueClass);
    }

    /// Returns the hash code value for this map.  The hash code of a map is defined to be the sum of the hash codes
    /// of each entry in the map's `entrySet()` view.
    ///
    /// @return the hash code value for this map
    @Override
    public int hashCode() {
        return internalMap().hashCode();
    }

    /// Compares the specified object with this map for equality.  Returns `true` if the given object is also a
    /// typed map and the two maps represent the same mappings, that is, if their entry sets are equal.
    ///
    /// @param obj object to be compared for equality with this map
    /// @return `true` if the specified object is equal to this map
    @Override
    public boolean equals(final @Nullable Object obj) {
        if (this == obj) {
            return true;
        } else if (obj instanceof TypedMap<?> otherMap) {
            return entrySet().equals(otherMap.entrySet());
        } else {
            return false;
        }
    }

    @Override
    public String toString() {
        return internalMap().toString();
    }

    private static class ClassFilteredEntrySet<K,V> extends AbstractSet<Map.Entry<TypedKey<K,?>, V>> {

        private final Set<Map.Entry<TypedKey<K,?>,Object>> entrySet;
        private final Class<V> valueClass;

        ClassFilteredEntrySet(final Set<Map.Entry<TypedKey<K,?>,Object>> entrySetArg,
                                     final Class<V> valueClassArg) {
            this.entrySet = entrySetArg;
            this.valueClass = valueClassArg;
        }

        @Override
        public int size() {
            //noinspection ReplaceInefficientStreamCount
            return (int) stream().count();
        }

        @Override
        public boolean isEmpty() {
            return stream().findFirst().isEmpty();
        }

        @Override
        public boolean contains(final Object o) {
            if (isEntryWithFilteredValue(o)) {
                return entrySet.contains(o);
            }
            return false;
        }

        @Override
        @SuppressWarnings("unchecked")
        public Iterator<Map.Entry<TypedKey<K,?>, V>> iterator() {
            Iterator<Map.Entry<TypedKey<K,?>, Object>> filtered =
                    new FilteredIteratorView<>(entrySet.iterator(), this::isEntryWithFilteredValue);
            return new MappedIteratorView<>(filtered, (e) -> (Map.Entry<TypedKey<K,?>, V>)e);
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean add(final Map.Entry<TypedKey<K,?>, V> kvEntry) {
            if (isEntryWithFilteredValue(kvEntry)) {
                return entrySet.add((Map.Entry<TypedKey<K,?>, Object>)kvEntry);
            }
            return false;
        }

        @Override
        public boolean remove(final Object o) {
            if (isEntryWithFilteredValue(o)) {
                return entrySet.remove(o);
            }
            return false;
        }

        @Override
        @SuppressWarnings("unchecked")
        public Stream<Map.Entry<TypedKey<K,?>,V>> stream() {
            return entrySet.stream()
                    .filter(this::isEntryWithFilteredValue)
                    .map(e -> (Map.Entry<TypedKey<K,?>,V>)e);
        }

        private boolean isEntryWithFilteredValue(final Object o) {
            if (o instanceof Map.Entry<?,?> entry) {
                return valueClass.isAssignableFrom(entry.getValue().getClass());
            }
            return false;
        }
    }
}
