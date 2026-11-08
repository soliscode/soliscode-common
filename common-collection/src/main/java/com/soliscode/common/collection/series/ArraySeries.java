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

package com.soliscode.common.collection.series;

import java.util.List;
import java.util.RandomAccess;

import com.soliscode.common.collection.list.ListOps;
import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.view.Views;

/// A list of linear coordinates with associated values. The list will be maintained in sorted order based on the
/// coordinates as new points are added. When retrieving values by the coordinate, the series will return the value
/// for the point with the coordinate requested if it exists, or the value from the latest point before the
/// coordinate requested. The series will not return values before the first coordinate in the series.
///
/// @param <K>  the type for the key.
/// @param <V>  the type for the value.
/// @author evanbergstrom
/// @since 1.0.0
public class ArraySeries<K, V> extends AbstractListSeries<K, V> implements RandomAccess {

    /// Constructs an empty `ListSeries`.
    public ArraySeries() {
        super(new SortedArrayList<>());
    }

    /// Constructs a copy of the `ListSeries` provided as an arguments.
    ///
    /// @param other The series object to copy.
    /// @throws NullPointerException if the `other` argument is null.
    public ArraySeries(final ArraySeries<K, V> other) {
        super(new SortedArrayList<>(other.points), other.keyComparator());
    }

    /// {@inheritDoc}
    @Override
    public boolean equals(final Object o) {
        if (o instanceof ArraySeries<?,?> series) {
            return points.equals(series.points);
        }
        return false;
    }

    /// {@inheritDoc}
    @Override
    public int hashCode() {
        return super.hashCode();
    }

    /// Gets the value for a specific coordinate in the series.
    ///
    /// @param key the key to find the value for.
    /// @return the value at the coordinate.
    /// @throws NullPointerException if the `coordinate` argument is null.
    /// @throws ClassCastException if the key is of an inappropriate type for this series
    /// @throws IllegalArgumentException if the series is empty or if the key is before the beginning of the
    ///         series (i.e. the `key` argument is lower than the value for the first point in the
    ///         series).
    @Override
    public V get(final Object key) {
        @SuppressWarnings("unchecked")
        K k = (K) key;

        if (points.isEmpty()) {
            throw new IllegalArgumentException("Cannot find a value in an empty series.");
        } else if (keyComparator().compare(points.getFirst().getKey(), k) > 0) {
            throw new IllegalArgumentException("Cannot find a value before the start of a series.");
        } else if (points.size() == 1) {
            return points.getFirst().getValue();
        } else {
            List<K> keyList = Views.mappedList(points, Series.Point<K,V>::getKey);
            int index = ListOps.binarySearch(keyList, k, keyComparator());
            if (index < 0) {
                index = -index - 2;
            }
            return points.get(index).getValue();
        }
    }
}
