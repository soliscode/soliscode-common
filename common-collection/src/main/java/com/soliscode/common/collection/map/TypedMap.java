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

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

/// A map whose keys are [TypedKey]s, each of which carries the class of the value stored for it, so values of
/// different types can be stored and retrieved without casting.
///
/// @param <K> the type of the keys wrapped by the typed keys
public interface TypedMap<K> {

    /// Returns the number of key-value mappings in this map.  If the map contains more than `Integer.MAX_VALUE`
    /// elements, returns `Integer.MAX_VALUE`
    ///
    /// @return the number of key-value mappings in this map
    int size();

    /// Returns `true` if this map contains no key-value mappings.
    ///
    /// @return `true` if this map contains no key-value mappings
    boolean isEmpty();

    /// Returns `true` if this map contains a mapping for the specified key.
    ///
    /// @param key the key whose presence in this map is to be tested
    /// @return `true` if this map contains a mapping for the key
    boolean containsKey(TypedKey<K, ?> key);

    /// Returns `true` if this map maps one or more keys to the specified value.
    ///
    /// @param value the value whose presence in this map is to be tested
    /// @return `true` if this map maps one or more keys to the value
    boolean containsValue(Object value);

    /// Returns the value to which the specified key is mapped, or `null` if this map contains no mapping for it.
    ///
    /// @param <V> the type of the value stored for the key
    /// @param key the key whose value is to be returned
    /// @return the value to which the key is mapped, or `null` if there is none
    <V> @Nullable V get(TypedKey<K, V> key);

    /// Associates the specified value with the specified key, replacing any value the key was mapped to.
    ///
    /// @param <V>   the type of the value stored for the key
    /// @param key   the key with which the value is to be associated
    /// @param value the value to be associated with the key
    /// @return the previous value for the key, or `null` if there was none
    <V> @Nullable V put(TypedKey<K, V> key, V value);

    /// Removes the mapping for the specified key, if present.
    ///
    /// @param <V> the type of the value stored for the key
    /// @param key the key whose mapping is to be removed
    /// @return the value the key was mapped to, or `null` if there was none
    <V> @Nullable V remove(TypedKey<K, V> key);

    /// Copies all the mappings from the specified map to this map, one at a time, as [#put] would. A key this map
    /// cannot hold is refused, and the mappings copied before it stay, as with [Map#putAll].
    ///
    /// @param other the map whose mappings are to be stored in this map
    /// @throws IllegalArgumentException if this map is a view of a range of keys, and a key is outside it
    /// @throws ClassCastException if a key cannot be compared with this map's keys
    void putAll(TypedMap<K> other);

    /// Removes all the mappings from this map.
    void clear();

    /// Returns a set view of the keys contained in this map.
    ///
    /// @return a set view of the keys contained in this map
    Set<TypedKey<K, ?>> keySet();

    /// Returns a collection view of the values contained in this map.
    ///
    /// @return a collection view of the values contained in this map
    Collection<Object> values();

    /// Returns a set view of the mappings contained in this map.
    ///
    /// @return a set view of the mappings contained in this map
    Set<Map.Entry<TypedKey<K, ?>, Object>> entrySet();

    /// Returns a set view of the mappings contained in this map whose values are instances of the specified class.
    ///
    /// @param <V>        the type of the values in the returned mappings
    /// @param valueClass the class the values must be instances of
    /// @return a set view of the mappings whose values are instances of `valueClass`
    <V> Set<Map.Entry<TypedKey<K, ?>, V>> entrySet(Class<V> valueClass);

    /// Compares the specified object with this map for equality. Returns `true` if the object is also a typed map
    /// and the two maps hold the same mappings, that is, if their [#entrySet()]s are equal, as [Map#equals] says.
    /// Typed maps of different classes, a [TypedHashMap] and a [TypedTreeMap] for example, may be equal.
    ///
    /// @param o the object to be compared for equality with this map
    /// @return `true` if the object is equal to this map
    @Override
    boolean equals(@Nullable Object o);

    /// Returns the hash code of this map: the sum of the hash codes of the entries in its [#entrySet()], as
    /// [Map#hashCode] says, so equal typed maps have equal hash codes.
    ///
    /// @return the hash code of this map
    @Override
    int hashCode();

    /// Returns the value to which the specified key is mapped, or `defaultValue` if this map contains no mapping
    /// for the key.
    ///
    /// @param <V>          the type of the value stored for the key
    /// @param key          the key whose value is to be returned
    /// @param defaultValue the value to return if the key has no mapping
    /// @return the value to which the key is mapped, or `defaultValue` if there is none
    default <V> @Nullable V getOrDefault(final TypedKey<K, V> key, final V defaultValue) {
        final V v = get(key);
        return ((v != null) || containsKey(key)) ? v : defaultValue;
    }

    /// Associates the specified value with the specified key if the key is not mapped to a value or is mapped to
    /// `null`.
    ///
    /// @param <V>   the type of the value stored for the key
    /// @param key   the key with which the value is to be associated
    /// @param value the value to be associated with the key
    /// @return the current value for the key, or the result of [#put] if there was none
    default <V> @Nullable V putIfAbsent(final TypedKey<K, V> key, final V value) {
        V v = get(key);
        if (v == null) {
            v = put(key, value);
        }
        return v;
    }

    /// Removes the mapping for the specified key only if it is mapped to the specified value.
    ///
    /// @param <V>   the type of the value stored for the key
    /// @param key   the key whose mapping is to be removed
    /// @param value the value the key must be mapped to
    /// @return `true` if the mapping was removed
    default <V> boolean remove(final TypedKey<K, V> key, final V value) {
        final Object currentValue = get(key);
        if (!Objects.equals(currentValue, value) || (currentValue == null && !containsKey(key))) {
            return false;
        } else {
            remove(key);
            return true;
        }
    }

    /// Replaces the value for the specified key only if it is mapped to the specified old value.
    ///
    /// @param <V>      the type of the value stored for the key
    /// @param key      the key whose value is to be replaced
    /// @param oldValue the value the key must be mapped to
    /// @param newValue the value to be associated with the key
    /// @return `true` if the value was replaced
    default <V> boolean replace(final TypedKey<K, V> key, final V oldValue, final V newValue) {
        Object curValue = get(key);
        if (!Objects.equals(curValue, oldValue) || (curValue == null && !containsKey(key))) {
            return false;
        } else {
            put(key, newValue);
            return true;
        }
    }

    /// Replaces the value for the specified key only if the key is mapped to a value.
    ///
    /// @param <V>   the type of the value stored for the key
    /// @param key   the key whose value is to be replaced
    /// @param value the value to be associated with the key
    /// @return the previous value for the key, or `null` if there was no mapping
    default <V> @Nullable V replace(final TypedKey<K, V> key, final V value) {
        V currentValue = get(key);
        if ((currentValue != null) || containsKey(key)) {
            currentValue = put(key, value);
        }
        return currentValue;
    }

    /// If the specified key is not mapped to a value (or is mapped to `null`), computes a value by applying the
    /// mapping function to the key's [TypedKey#getKey()], and stores it unless it is `null`.
    ///
    /// @param <V>             the type of the value stored for the key
    /// @param key             the key whose value is to be computed
    /// @param mappingFunction the function that computes the value
    /// @return the current (existing or computed) value for the key, or `null` if there is none
    /// @throws NullPointerException if `mappingFunction` is `null`
    default <V> @Nullable V computeIfAbsent(final TypedKey<K, V> key,
                                  final Function<? super K, ? extends V> mappingFunction) {
        Objects.requireNonNull(mappingFunction);
        final V value = get(key);
        if (value == null) {
            V newValue = mappingFunction.apply(key.getKey());
            if (newValue != null) {
                put(key, newValue);
                return newValue;
            }
        }
        return value;
    }

    /// If the value for the specified key is present and not `null`, computes a new value from the key's
    /// [TypedKey#getKey()] and the current value. A `null` result removes the mapping.
    ///
    /// @param <V>               the type of the value stored for the key
    /// @param key               the key whose value is to be computed
    /// @param remappingFunction the function that computes the new value
    /// @return the new value for the key, or `null` if there is none
    /// @throws NullPointerException if `remappingFunction` is `null`
    default <V> @Nullable V computeIfPresent(final TypedKey<K, V> key,
                                   final BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        Objects.requireNonNull(remappingFunction);
        final V oldValue = get(key);
        if (oldValue != null) {
            V newValue = remappingFunction.apply(key.getKey(), oldValue);
            if (newValue != null) {
                put(key, newValue);
                return newValue;
            } else {
                remove(key);
                return null;
            }
        } else {
            return null;
        }
    }

    /// Computes a new value for the specified key from the key's [TypedKey#getKey()] and its current value (or
    /// `null`). A `null` result removes the mapping, if there is one.
    ///
    /// @param <V>               the type of the value stored for the key
    /// @param key               the key whose value is to be computed
    /// @param remappingFunction the function that computes the new value
    /// @return the new value for the key, or `null` if there is none
    /// @throws NullPointerException if `remappingFunction` is `null`
    default <V> @Nullable V compute(final TypedKey<K, V> key,
                          final BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        Objects.requireNonNull(remappingFunction);
        V oldValue = get(key);
        V newValue = remappingFunction.apply(key.getKey(), oldValue);
        if (newValue == null) {
            if (oldValue != null || containsKey(key)) {
                remove(key);
            }
            return null;
        } else {
            put(key, newValue);
            return newValue;
        }
    }
}
