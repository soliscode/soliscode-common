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

package com.soliscode.common.test.contract.series;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/// The points a contract puts into a series, and the keys between them: `n` points, in the series' order, and
/// `n + 1` gap keys, which are not in the series. `gaps().get(0)` is before every point, `gaps().get(i)` for
/// `0 < i < n` is between `points().get(i - 1)` and `points().get(i)`, and `gaps().get(n)` is after every point.
///
/// The expected results of the index searches are [SeriesIndexes]'s, on the layout's points.
///
/// @param points the points, in the series' order
/// @param gaps the keys before, between and after the points
/// @param order the series' order: its comparator, or natural ordering
/// @param <K> the type of keys
/// @param <V> the type of values
public record SeriesLayout<K, V>(List<Map.Entry<K, V>> points, List<K> gaps, Comparator<? super K> order) {

    /// Makes a layout, copying the lists.
    ///
    /// @param points the points, in the series' order
    /// @param gaps the keys before, between and after the points: one more than the points
    /// @param order the series' order
    public SeriesLayout {
        points = List.copyOf(points);
        gaps = List.copyOf(gaps);
        if (gaps.size() != points.size() + 1) {
            throw new IllegalArgumentException("gaps: " + gaps.size() + " for " + points.size() + " points");
        }
    }

    /// Returns the number of points.
    ///
    /// @return the number of points
    public int size() {
        return points.size();
    }

    /// Returns the key of the point at `index`.
    ///
    /// @param index the index of the point
    /// @return its key
    public K keyAt(final int index) {
        return points.get(index).getKey();
    }

    /// Returns the value of the point at `index`.
    ///
    /// @param index the index of the point
    /// @return its value
    public V valueAt(final int index) {
        return points.get(index).getValue();
    }

    /// Returns the points as a map in the series' order, for a provider to make the series from.
    ///
    /// @return the points
    public Map<K, V> asMap() {
        final Map<K, V> map = new LinkedHashMap<>();
        points.forEach(e -> map.put(e.getKey(), e.getValue()));
        return map;
    }

    /// Returns every key a contract looks up: each gap and each point's key, in the series' order.
    ///
    /// @return the keys
    public List<K> probeKeys() {
        final List<K> keys = new ArrayList<>();
        for (int i = 0; i < size(); i++) {
            keys.add(gaps.get(i));
            keys.add(keyAt(i));
        }
        keys.add(gaps.get(size()));
        return keys;
    }

    /// Returns an immutable entry, as `Series` returns its snapshots, for comparison.
    ///
    /// @param key the key
    /// @param value the value
    /// @param <K> the type of keys
    /// @param <V> the type of values
    /// @return the entry
    public static <K, V> Map.Entry<K, V> entry(final K key, final V value) {
        return new AbstractMap.SimpleImmutableEntry<>(key, value);
    }

    /// Returns the expected index results for the layout's points.
    ///
    /// @return the index results
    public SeriesIndexes<K, V> indexes() {
        return new SeriesIndexes<>(points, order);
    }

    /// The index of the point whose key is `key`, or `-(insertion point) - 1`: [SeriesIndexes#indexOfKey(Object)].
    ///
    /// @param key the key
    /// @return the expected index
    public int indexOfKey(final K key) {
        return indexes().indexOfKey(key);
    }

    /// The index of the last point whose key is strictly less than `key`: [SeriesIndexes#lowerIndex(Object)].
    ///
    /// @param key the key
    /// @return the expected index
    public int lowerIndex(final K key) {
        return indexes().lowerIndex(key);
    }

    /// The index of the last point whose key is at most `key`: [SeriesIndexes#floorIndex(Object)].
    ///
    /// @param key the key
    /// @return the expected index
    public int floorIndex(final K key) {
        return indexes().floorIndex(key);
    }

    /// The index of the first point whose key is at least `key`: [SeriesIndexes#ceilingIndex(Object)].
    ///
    /// @param key the key
    /// @return the expected index
    public int ceilingIndex(final K key) {
        return indexes().ceilingIndex(key);
    }

    /// The index of the first point whose key is strictly greater than `key`: [SeriesIndexes#higherIndex(Object)].
    ///
    /// @param key the key
    /// @return the expected index
    public int higherIndex(final K key) {
        return indexes().higherIndex(key);
    }

    /// The index `offset` points on from `key`: [SeriesIndexes#offsetIndex(Object, int)].
    ///
    /// @param key the key
    /// @param offset the offset
    /// @return the expected index
    public int offsetIndex(final K key, final int offset) {
        return indexes().offsetIndex(key, offset);
    }
}
