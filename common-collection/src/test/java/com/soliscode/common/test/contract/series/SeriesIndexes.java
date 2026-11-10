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

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/// The index results `Series`' Javadoc promises for a list of points, in a series' or view's order, computed by its
/// simplest reading: a linear scan with the comparator, so that no expected value comes from the code under test.
///
/// @param points the points, in the order of the series or view
/// @param order that order
/// @param <K> the type of keys
/// @param <V> the type of values
public record SeriesIndexes<K, V>(List<Map.Entry<K, V>> points, Comparator<? super K> order) {

    /// Makes the index results, copying the points.
    ///
    /// @param points the points, in the order of the series or view
    /// @param order that order
    public SeriesIndexes {
        points = List.copyOf(points);
    }

    /// The value of the point at the greatest key at or before `key`, as `Series.valueAsOf` documents, or `null`.
    ///
    /// @param key the key
    /// @return the expected value
    public V valueAsOf(final K key) {
        final int floor = floorIndex(key);
        return floor < 0 ? null : points.get(floor).getValue();
    }

    /// The index of the point whose key is `key`, or `-(insertion point) - 1`, as `Series.indexOfKey` documents.
    ///
    /// @param key the key
    /// @return the expected index
    public int indexOfKey(final K key) {
        for (int i = 0; i < points.size(); i++) {
            final int c = order.compare(points.get(i).getKey(), key);
            if (c == 0) {
                return i;
            }
            if (c > 0) {
                return -i - 1;
            }
        }
        return -points.size() - 1;
    }

    /// The index of the last point whose key is strictly less than `key`, or `-1`.
    ///
    /// @param key the key
    /// @return the expected index
    public int lowerIndex(final K key) {
        int result = -1;
        for (int i = 0; i < points.size(); i++) {
            if (order.compare(points.get(i).getKey(), key) < 0) {
                result = i;
            }
        }
        return result;
    }

    /// The index of the last point whose key is less than or equal to `key`, or `-1`.
    ///
    /// @param key the key
    /// @return the expected index
    public int floorIndex(final K key) {
        int result = -1;
        for (int i = 0; i < points.size(); i++) {
            if (order.compare(points.get(i).getKey(), key) <= 0) {
                result = i;
            }
        }
        return result;
    }

    /// The index of the first point whose key is greater than or equal to `key`, or `points.size()`.
    ///
    /// @param key the key
    /// @return the expected index
    public int ceilingIndex(final K key) {
        for (int i = 0; i < points.size(); i++) {
            if (order.compare(points.get(i).getKey(), key) >= 0) {
                return i;
            }
        }
        return points.size();
    }

    /// The index of the first point whose key is strictly greater than `key`, or `points.size()`.
    ///
    /// @param key the key
    /// @return the expected index
    public int higherIndex(final K key) {
        for (int i = 0; i < points.size(); i++) {
            if (order.compare(points.get(i).getKey(), key) > 0) {
                return i;
            }
        }
        return points.size();
    }

    /// The index `offset` points on from `key`, as `Series.offsetIndex` documents: from the key's index if it is
    /// present; otherwise from the ceiling for a positive offset (offset 1 is the ceiling) and from the floor for a
    /// negative one (offset -1 is the floor); `-1` for an offset of 0 on an absent key and for any index outside
    /// `[0, points.size())`.
    ///
    /// @param key the key
    /// @param offset the offset
    /// @return the expected index
    public int offsetIndex(final K key, final int offset) {
        final int present = indexOfKey(key);
        final long index;
        if (present >= 0) {
            index = (long) present + offset;
        } else if (offset > 0) {
            index = (long) ceilingIndex(key) + offset - 1;
        } else if (offset < 0) {
            index = (long) floorIndex(key) + offset + 1;
        } else {
            return -1;
        }
        return index >= 0 && index < points.size() ? (int) index : -1;
    }
}
