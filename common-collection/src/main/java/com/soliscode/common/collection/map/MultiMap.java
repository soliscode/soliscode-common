/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.map;

import java.io.Serializable;
import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;
import java.util.Set;


/// An object that maps keys to collections of values.
///
/// @param <K> the type of keys maintained by this map
/// @param <V> the type of mapped values
/// @author evanbergstrom
/// @since 1.0
public interface MultiMap<K, V> {

    /// Returns the number of key to value collection mappings in this map.  If the map contains more than
    /// `Integer.MAX_VALUE` keys, returns `Integer.MAX_VALUE`.
    ///
    /// @return the number of key-value mappings in this map
    /// @complexity _constant time_
    int size();

    /// Returns `true` if this map contains no key to value collection mappings.
    ///
    /// @return `true` if this map contains no key to value collection mappings.
    /// @complexity _constant time_
    boolean isEmpty();

    /// Checks if this map contains a mapping for the specified key.
    ///
    /// @param key the key whose presence in this map is to be tested
    /// @return `true` if this map contains a mapping for the specified key, `false` otherwise
    /// @throws ClassCastException if the specified key's type is incompatible with this map
    /// @throws NullPointerException if the specified key is `null` and this map does not allow `null` keys
    boolean containsKey(Object key);

    /// Returns `true` if this map contains one or more keys mapped to the specified value.
    ///
    /// @param value the value whose presence in this map is to be tested
    /// @return `true` if this map maps one or more keys to the specified value, `false` otherwise
    /// @throws ClassCastException if the specified value's type is incompatible with this map.
    /// @throws NullPointerException if the specified value is `null` and this map does not permit `null` values.
    boolean containsValue(Object value);

    /// Returns `true` if this map maps the specified key to the specified value.
    ///
    /// @param key   the key
    /// @param value the value
    /// @return `true` if `value` is among the values the key is mapped to
    boolean containsMapping(Object key, Object value);

    /// Returns all of the values to which the specified key is mapped, or an empty collection if this map contains no
    /// mapping for the key.
    /// @param key the key whose associated value is to be returned
    /// @return the values to which the specified key is mapped, or an empty collection if this map contains no mapping
    /// for the key
    /// @throws ClassCastException if the key is of an inappropriate type for this map.
    /// @throws NullPointerException if the specified key is null and this map does not permit null keys.
    Collection<V> get(Object key);

    /// Adds the specified value to the values the specified key is mapped to.
    ///
    /// @param key   the key
    /// @param value the value to add for the key
    void put(K key, V value);

    /// Adds the specified values to the values the specified key is mapped to.
    ///
    /// @param key   the key
    /// @param value the values to add for the key
    void putAll(K key, Collection<V> value);

    /// Removes all the values for the specified key.
    ///
    /// @param key the key whose values are to be removed
    /// @return the values the key was mapped to
    Collection<V> remove(Object key);

    /// Removes the mapping of the specified key to the specified value.
    ///
    /// @param key   the key
    /// @param value the value to remove for the key
    /// @return the values the key is mapped to
    Collection<V> removeMapping(Object key, Object value);

    /// Adds all the mappings of the specified multimap to this map.
    ///
    /// @param m the mappings to add
    void putAll(MultiMap<? extends K, ? extends V> m);

    /// Removes all the mappings from this map.
    void clear();

    /// Returns a set view of the keys contained in this map.
    ///
    /// @return a set view of the keys
    Set<K> keySet();

    /// Returns a collection view of the values contained in this map, for every key.
    ///
    /// @return a collection view of the values
    Collection<V> values();

    /// Returns a set view of the key to value collection mappings contained in this map.
    ///
    /// @return a set view of the mappings
    Set<MultiMap.Entry<K,V>> entrySet();

    /// A mapping of a key to its collection of values.
    ///
    /// @param <K> the type of the key
    /// @param <V> the type of the values
    interface Entry<K,V> {

        /// Returns the key of this entry.
        ///
        /// @return the key
        K getKey();

        /// Returns the values of this entry.
        ///
        /// @return the values the key is mapped to
        Collection<V> getValues();

        /// Compares the specified object with this entry for equality.
        ///
        /// @param o the object to compare with this entry
        /// @return `true` if the object is equal to this entry
        @Override
        boolean equals(Object o);

        /// Returns the hash code for this entry.
        ///
        /// @return the hash code for this entry
        @Override
        int hashCode();

        /// Returns a comparator of `MultiMap.Entry` that compares by key in natural order. The comparator is
        /// serializable.
        ///
        /// @param <K> the type of the keys, which are [Comparable]
        /// @param <V> the type of the values
        /// @return a comparator that compares entries by key
        static <K extends Comparable<? super K>, V> Comparator<MultiMap.Entry<K, V>> comparingByKey() {
            return (Comparator<MultiMap.Entry<K, V>> & Serializable)
                    (c1, c2) -> c1.getKey().compareTo(c2.getKey());
        }

        /// Returns a comparator of `MultiMap.Entry` that compares by key with the specified comparator. The
        /// comparator is serializable if `cmp` is.
        ///
        /// @param <K> the type of the keys
        /// @param <V> the type of the values
        /// @param cmp the comparator for the keys
        /// @return a comparator that compares entries by key with `cmp`
        /// @throws NullPointerException if `cmp` is `null`
        static <K, V> Comparator<MultiMap.Entry<K, V>> comparingByKey(final Comparator<? super K> cmp) {
            Objects.requireNonNull(cmp, "cmp");
            return (Comparator<MultiMap.Entry<K, V>> & Serializable)
                    (c1, c2) -> cmp.compare(c1.getKey(), c2.getKey());
        }
    }

    /// Compares the specified object with this map for equality.
    ///
    /// @param o the object to compare with this map
    /// @return `true` if the object is equal to this map
    @Override
    boolean equals(Object o);

    /// Returns the hash code for this map.
    ///
    /// @return the hash code for this map
    @Override
    int hashCode();
}
