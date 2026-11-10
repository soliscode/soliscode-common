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

package com.soliscode.common.collection.series;

import java.util.Map;
import java.util.NavigableMap;

import org.jspecify.annotations.Nullable;

/// A sorted map of points, one per key, that can also be read by position: the point at an index, the index of a
/// key, the indexes of a key's neighbours, and views by index range.
///
/// A series is a [NavigableMap], and every method with a JDK method's name behaves as the JDK documents it. In
/// particular, [#get(Object)] is an exact match on the key. The value "as of" a key, the value of the point at the
/// greatest key less than or equal to it, is [#valueAsOf(Object)].
///
/// Indexes run from 0, the first point in this map's order, to `size() - 1`. On a view they are the view's own, in
/// the view's order: on a [#descendingMap()], index 0 is the last point of the series.
///
/// The index searches follow [com.soliscode.common.collection.list.SortedList]'s convention: [#lowerIndex] and
/// [#floorIndex] return `-1` when there is no such point, [#ceilingIndex] and [#higherIndex] return `size()`, so that
/// each result is a valid end of [#subSeries(int, int)]. [#indexOfKey] returns the index of the key, or
/// `-(insertion point) - 1`, as [java.util.Collections#binarySearch(java.util.List, Object)] does.
///
/// Keys and values are never `null`: a series refuses a null key or value with a [NullPointerException] that names
/// the argument, in every method, those inherited from [Map] included; a query that stores nothing,
/// `containsValue(null)` or `getOrDefault(key, null)`, is answered. So a `null` result means "no such point",
/// unambiguously. An index out of range is refused with an [IndexOutOfBoundsException] that names it.
///
/// The complexities stated are those of the implementations in this package, where `n` is the number of points:
/// [ParallelArraySeries] reads by index in constant time and inserts before its last point in `O(n)`;
/// [SegmentedArraySeries] reads by index in `O(log m)`, for `m` segments, and inserts in `O(S + m)`, for segment
/// length `S`. Each class's documentation has the full table. A series safe to share between threads is a
/// [ConcurrentSeries]: [CopyOnWriteSeries] or [ReadWriteLockedSeries].
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
/// @see AbstractSeries
/// @see SeriesStorage
public interface Series<K, V> extends NavigableMap<K, V> {

    /// Returns the value of the point at the greatest key less than or equal to `key`: the value "as of" `key`.
    ///
    /// @param key the key to look up
    /// @return the value at the greatest key at or before `key`, or `null` if this series is empty or `key` is
    ///         before its first key
    /// @throws NullPointerException if `key` is null
    /// @throws ClassCastException if `key` cannot be compared with the keys in this series
    /// @complexity `O(log n)`
    @Nullable V valueAsOf(K key);

    /// Returns the point at `index`, as an immutable snapshot.
    ///
    /// @param index the index of the point
    /// @return the point at `index`
    /// @throws IndexOutOfBoundsException if `index` is not in `[0, size())`, with a message naming `index`
    /// @complexity `O(1)` for [ParallelArraySeries]; `O(log m)` for [SegmentedArraySeries], `O(1)` for the first
    ///             and last points
    Map.Entry<K, V> entryAt(int index);

    /// Returns the key of the point at `index`.
    ///
    /// @param index the index of the point
    /// @return the key at `index`
    /// @throws IndexOutOfBoundsException if `index` is not in `[0, size())`, with a message naming `index`
    /// @complexity as [#entryAt(int)]
    K keyAt(int index);

    /// Returns the value of the point at `index`.
    ///
    /// @param index the index of the point
    /// @return the value at `index`
    /// @throws IndexOutOfBoundsException if `index` is not in `[0, size())`, with a message naming `index`
    /// @complexity as [#entryAt(int)]
    V valueAt(int index);

    /// Replaces the value of the point at `index`, as [java.util.List#set(int, Object)] does. This is not a
    /// structural change: in the single-threaded series, iterators and their entries stay valid. A
    /// [ConcurrentSeries]' iterators stay valid too, and its entries are snapshots (see
    /// [ConcurrentSeries#setValueAt]).
    ///
    /// @param index the index of the point
    /// @param value the new value
    /// @return the value it replaced
    /// @throws IndexOutOfBoundsException if `index` is not in `[0, size())`, with a message naming `index`
    /// @throws NullPointerException if `value` is null
    /// @complexity as [#entryAt(int)]
    V setValueAt(int index, V value);

    /// Removes the point at `index`, as [java.util.List#remove(int)] does.
    ///
    /// @param index the index of the point
    /// @return the point removed, as an immutable snapshot
    /// @throws IndexOutOfBoundsException if `index` is not in `[0, size())`, with a message naming `index`
    /// @complexity `O(n)` for [ParallelArraySeries], `O(1)` for the last point; `O(S + m)` for
    ///             [SegmentedArraySeries]
    Map.Entry<K, V> removeAt(int index);

    /// Returns the index of `key`, or `-(insertion point) - 1` if it is not in this series, where the insertion
    /// point is the index at which it would be put: the convention of
    /// [java.util.Collections#binarySearch(java.util.List, Object)].
    ///
    /// @param key the key to search for
    /// @return the index of `key` if present; otherwise `-(insertion point) - 1`
    /// @throws NullPointerException if `key` is null
    /// @throws ClassCastException if `key` cannot be compared with the keys in this series
    /// @complexity `O(log n)`
    int indexOfKey(K key);

    /// Returns the index of the point with the greatest key strictly less than `key`: the point
    /// [#lowerKey(Object)] returns.
    ///
    /// @param key the key
    /// @return the index, or `-1` if there is no such point
    /// @throws NullPointerException if `key` is null
    /// @throws ClassCastException if `key` cannot be compared with the keys in this series
    /// @complexity `O(log n)`
    int lowerIndex(K key);

    /// Returns the index of the point with the greatest key less than or equal to `key`: the point
    /// [#floorKey(Object)] returns.
    ///
    /// @param key the key
    /// @return the index, or `-1` if there is no such point
    /// @throws NullPointerException if `key` is null
    /// @throws ClassCastException if `key` cannot be compared with the keys in this series
    /// @complexity `O(log n)`
    int floorIndex(K key);

    /// Returns the index of the point with the least key greater than or equal to `key`: the point
    /// [#ceilingKey(Object)] returns.
    ///
    /// @param key the key
    /// @return the index, or `size()` if there is no such point
    /// @throws NullPointerException if `key` is null
    /// @throws ClassCastException if `key` cannot be compared with the keys in this series
    /// @complexity `O(log n)`
    int ceilingIndex(K key);

    /// Returns the index of the point with the least key strictly greater than `key`: the point
    /// [#higherKey(Object)] returns.
    ///
    /// @param key the key
    /// @return the index, or `size()` if there is no such point
    /// @throws NullPointerException if `key` is null
    /// @throws ClassCastException if `key` cannot be compared with the keys in this series
    /// @complexity `O(log n)`
    int higherIndex(K key);

    /// Returns the index `offset` points on from `key`'s position. If `key` is present, that is its index plus
    /// `offset`. If not, a positive `offset` counts from the ceiling (`offset` 1 is the [#ceilingIndex]) and a
    /// negative one from the floor (`offset` -1 is the [#floorIndex]); an `offset` of 0 gives `-1`.
    ///
    /// @param key the key to count from
    /// @param offset the number of points to move: positive towards the end, negative towards the start
    /// @return the index, or `-1` if it is outside `[0, size())`
    /// @throws NullPointerException if `key` is null
    /// @throws ClassCastException if `key` cannot be compared with the keys in this series
    /// @complexity `O(log n)`
    int offsetIndex(K key, int offset);

    /// Returns the point `offset` points on from `key`'s position, as [#offsetIndex(Object, int)] finds it.
    ///
    /// @param key the key to count from
    /// @param offset the number of points to move: positive towards the end, negative towards the start
    /// @return the point, as an immutable snapshot, or `null` if [#offsetIndex(Object, int)] is `-1`
    /// @throws NullPointerException if `key` is null
    /// @throws ClassCastException if `key` cannot be compared with the keys in this series
    /// @complexity `O(log n)`, and [#entryAt(int)]'s
    Map.@Nullable Entry<K, V> offsetEntry(K key, int offset);

    /// Returns a view of the points from `fromIndex`, inclusive, to `toIndex`, exclusive, as
    /// [java.util.List#subList(int, int)] does.
    ///
    /// The view's bounds are keys, taken from the positions when the view is made: the keys from `keyAt(fromIndex)`,
    /// inclusive, to `keyAt(toIndex)`, exclusive. An end at an end of this series is unbounded: `fromIndex == 0` has
    /// no lower bound and `toIndex == size()` no upper one (both within this series' own bounds, if it is a view).
    /// So `subSeries(0, 0)` is the keys before the first point, `subSeries(size(), size())` the keys after the last,
    /// and `subSeries(i, i)` for `0 < i < size()` an empty range at `keyAt(i)`. The view stays defined whatever is
    /// later added to or removed from this series.
    ///
    /// @param fromIndex the index of the view's first point
    /// @param toIndex the index after the view's last point
    /// @return the view
    /// @throws IndexOutOfBoundsException if `fromIndex < 0` or `fromIndex > toIndex` (naming `fromIndex`), or
    ///         `toIndex > size()` (naming `toIndex`), checked in that order
    /// @complexity as two [#keyAt(int)]s
    Series<K, V> subSeries(int fromIndex, int toIndex);

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`; the view finds its bounds, in `O(log n)`, when it is read
    @Override
    Series<K, V> subMap(K fromKey, boolean fromInclusive, K toKey, boolean toInclusive);

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`; the view finds its bounds, in `O(log n)`, when it is read
    @Override
    Series<K, V> subMap(K fromKey, K toKey);

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`; the view finds its bounds, in `O(log n)`, when it is read
    @Override
    Series<K, V> headMap(K toKey, boolean inclusive);

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`; the view finds its bounds, in `O(log n)`, when it is read
    @Override
    Series<K, V> headMap(K toKey);

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`; the view finds its bounds, in `O(log n)`, when it is read
    @Override
    Series<K, V> tailMap(K fromKey, boolean inclusive);

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`; the view finds its bounds, in `O(log n)`, when it is read
    @Override
    Series<K, V> tailMap(K fromKey);

    /// {@inheritDoc}
    ///
    /// Its positions run in its own order: index 0 is this series' last point.
    ///
    /// @complexity `O(1)`
    @Override
    Series<K, V> descendingMap();

    /// Returns a reverse-ordered view of this series: [#descendingMap()].
    ///
    /// @return a reverse-ordered view of this series
    /// @complexity `O(1)`
    @Override
    default Series<K, V> reversed() {
        return descendingMap();
    }
}
