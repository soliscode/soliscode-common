/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.map;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;


/// A [Map] that can also be looked up from value to key.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public interface BidirectionalMap<K,V> extends Map<K,V> {

    /// Returns the key that is mapped to the specified value, or `null` if no key is mapped to it.
    ///
    /// @param value the value whose key is to be returned
    /// @return the key mapped to the value, or `null` if there is none
    @Nullable K getKey(Object value);

    /// Removes the mapping whose value is the specified value, if present.
    ///
    /// @param value the value whose mapping is to be removed
    void removeValue(Object value);

    /// Returns a set view of the values contained in this map.
    ///
    /// @return a set view of the values
    Set<V> valueSet();

    /// Returns the key that is mapped to the specified value, or `defaultKey` if no key is mapped to it.
    ///
    /// @param value      the value whose key is to be returned
    /// @param defaultKey the key to return if no key is mapped to the value
    /// @return the key mapped to the value, or `defaultKey` if there is none
    @Nullable K getKeyOrDefault(Object value, K defaultKey);

    /// Replaces the key for the specified value only if the value is mapped from `oldKey`.
    ///
    /// @param value  the value whose key is to be replaced
    /// @param oldKey the key the value must be mapped from
    /// @param newKey the key to map to the value
    /// @return `true` if the key was replaced
    boolean replaceKey(V value, K oldKey, K newKey);

    /// If the specified value has no key, computes one from the value with the mapping function and enters the
    /// mapping. If the function returns `null`, no mapping is entered, as with [Map#computeIfAbsent].
    ///
    /// @param value           the value whose key is to be computed
    /// @param mappingFunction the function that computes the key from the value
    /// @return the current (existing or computed) key for the value, or `null` if there is none
    /// @throws NullPointerException if `mappingFunction` is `null`
    @Nullable K computeKeyIfAbsent(V value, Function<? super V, ? extends K> mappingFunction);

    /// If the specified value has a key, computes a new key from the value and its current key.
    ///
    /// @param value             the value whose key is to be computed
    /// @param remappingFunction the function that computes the new key
    /// @return the new key for the value, or `null` if there is none
    @Nullable K computeKeyIfPresent(V value, BiFunction<? super V, ? super K, ? extends K> remappingFunction);

    /// Computes a new key for the specified value from the value and its current key (or `null`). A `null` result
    /// removes the value's mapping, if there is one; otherwise the new key is mapped to the value.
    ///
    /// @param value             the value whose key is to be computed
    /// @param remappingFunction the function that computes the new key
    /// @return the new key for the value, or `null` if there is none
    /// @throws NullPointerException if `remappingFunction` is `null`
    default @Nullable K computeKey(final V value,
                         final BiFunction<? super V, ? super K, ? extends K> remappingFunction) {
        Objects.requireNonNull(remappingFunction);
        K oldKey = getKey(value);

        K newKey = remappingFunction.apply(value, oldKey);
        if (newKey == null) {
            if (oldKey != null || containsValue(value)) {
                removeValue(value);
                return null;
            } else {
                return null;
            }
        } else {
            put(newKey, value);
            return newKey;
        }
    }

    /// Maps `key` to the specified value if the value has no key; otherwise computes a new key from the value's
    /// current key and `key`. A `null` result removes the value's mapping.
    ///
    /// @param value             the value whose key is to be merged
    /// @param key               the key to use if the value has none, and to merge with its current key otherwise
    /// @param remappingFunction the function that merges the current key with `key`
    /// @return the new key for the value, or `null` if the mapping was removed
    /// @throws NullPointerException if `value` or `remappingFunction` is `null`
    default @Nullable K mergeKey(final V value, final K key,
                       final BiFunction<? super K, ? super K, ? extends K> remappingFunction) {
        Objects.requireNonNull(remappingFunction);
        Objects.requireNonNull(value);
        K oldKey = getKey(value);
        K newKey = (oldKey == null) ? key :
                remappingFunction.apply(oldKey, key);
        if (newKey == null) {
            removeValue(value);
        } else {
            put(newKey, value);
        }
        return newKey;
    }
}
