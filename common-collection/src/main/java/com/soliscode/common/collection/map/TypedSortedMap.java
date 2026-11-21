/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.map;

import java.util.Comparator;

/// A [TypedSequencedMap] whose keys are kept sorted, in the manner of [java.util.SortedMap].
///
/// @param <K> the type of the keys wrapped by the typed keys
public interface TypedSortedMap<K> extends TypedSequencedMap<K> {

    /// Returns the comparator that orders the typed keys in this map. A [TypedTreeMap] made without a comparator
    /// has one too, which orders the keys in their natural order.
    ///
    /// @return the comparator for the typed keys
    Comparator<? super TypedKey<K,?>> comparator();

    /// Returns a view of the portion of this map whose keys range from `fromKey`, inclusive, to `toKey`, exclusive.
    ///
    /// @param fromKey the low endpoint (inclusive) of the keys in the returned map
    /// @param toKey   the high endpoint (exclusive) of the keys in the returned map
    /// @return a view of the portion of this map in the range
    TypedSortedMap<K> subMap(TypedKey<K,?> fromKey, TypedKey<K,?> toKey);

    /// Returns a view of the portion of this map whose keys are strictly less than `toKey`.
    ///
    /// @param toKey the high endpoint (exclusive) of the keys in the returned map
    /// @return a view of the portion of this map below `toKey`
    TypedSortedMap<K> headMap(TypedKey<K,?> toKey);

    /// Returns a view of the portion of this map whose keys are greater than or equal to `fromKey`.
    ///
    /// @param fromKey the low endpoint (inclusive) of the keys in the returned map
    /// @return a view of the portion of this map from `fromKey`
    TypedSortedMap<K> tailMap(TypedKey<K,?> fromKey);

    /// Returns the first (lowest) key in this map.
    ///
    /// @return the first key in this map
    /// @throws java.util.NoSuchElementException if this map is empty
    TypedKey<K,?> firstKey();

    /// Returns the last (highest) key in this map.
    ///
    /// @return the last key in this map
    /// @throws java.util.NoSuchElementException if this map is empty
    TypedKey<K,?> lastKey();
}
