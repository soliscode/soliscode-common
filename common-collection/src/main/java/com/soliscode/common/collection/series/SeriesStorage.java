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

import java.util.Comparator;

/// The points of a series, in key order, by position: the storage strategy an [AbstractSeries] is built on.
///
/// A storage knows nothing of the series' comparator beyond the one [#search] is given, nor of views or of
/// modification counts: the series holds those. **It checks nothing the series has checked**: indexes, nulls and the
/// order of keys. The series calls it only with indexes in range, keys in order and no nulls, so a storage is not for
/// direct use by callers.
///
/// **Reads change nothing.** [#size], [#key], [#value], [#search] and [#cursor] write no field of the storage, so
/// that several threads may read a storage that no thread is changing. A position worth remembering between reads
/// is a [Cursor]'s, owned by the one reader that made it.
///
/// [#key(int)] and [#value(int)] at index 0 and at `size() - 1` are constant time in every storage: a series' first
/// and last points and its check for appending rely on it.
///
/// A storage is mutable and not thread-safe.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
/// @see ParallelArrayStorage
/// @see SegmentedArrayStorage
public interface SeriesStorage<K, V> {

    /// Returns the number of points.
    ///
    /// @return the number of points
    /// @complexity `O(1)`
    int size();

    /// Returns the key at `index`.
    ///
    /// @param index an index in `[0, size())`
    /// @return the key at `index`
    /// @complexity `O(1)` in [ParallelArrayStorage]; `O(log m)` in [SegmentedArrayStorage], for `m` segments, and
    ///             `O(1)` for the first and last indexes
    K key(int index);

    /// Returns the value at `index`.
    ///
    /// @param index an index in `[0, size())`
    /// @return the value at `index`
    /// @complexity as [#key(int)]
    V value(int index);

    /// Replaces the value at `index`.
    ///
    /// @param index an index in `[0, size())`
    /// @param value the new value
    /// @return the value it replaced
    /// @complexity as [#key(int)]
    V setValue(int index, V value);

    /// Searches the keys from `fromIndex`, inclusive, to `toIndex`, exclusive, for `key`, with `comparator`, as
    /// [java.util.Arrays#binarySearch(Object[], int, int, Object, Comparator)] does.
    ///
    /// @param fromIndex the first index searched, in `[0, size()]`
    /// @param toIndex the index after the last searched, in `[fromIndex, size()]`
    /// @param key the key to search for
    /// @param comparator the order the keys are in
    /// @return the index of `key` if it is in the range; otherwise `-(insertion point) - 1`, where the insertion
    ///         point is an index in `[fromIndex, toIndex]`
    /// @complexity `O(log n)`
    int search(int fromIndex, int toIndex, K key, Comparator<? super K> comparator);

    /// Inserts a point at `index`, moving the points from `index` on up by one.
    ///
    /// @param index an index in `[0, size()]`
    /// @param key the key, which belongs at `index`
    /// @param value the value
    /// @complexity `O(n)` in [ParallelArrayStorage], `O(1)` amortised at the end; `O(S + m)` in
    ///             [SegmentedArrayStorage], for segment length `S`
    void insert(int index, K key, V value);

    /// Adds a point after the last: `insert(size(), key, value)`, at least as fast.
    ///
    /// @param key the key, greater than every key in the storage
    /// @param value the value
    /// @complexity `O(1)` amortised
    void append(K key, V value);

    /// Removes the point at `index`, moving the points after it down by one.
    ///
    /// @param index an index in `[0, size())`
    /// @complexity as [#insert]
    void remove(int index);

    /// Removes the points from `fromIndex`, inclusive, to `toIndex`, exclusive.
    ///
    /// @param fromIndex the first index removed, in `[0, size()]`
    /// @param toIndex the index after the last removed, in `[fromIndex, size()]`
    /// @complexity `O(n)`
    void removeRange(int fromIndex, int toIndex);

    /// Removes every point.
    ///
    /// @complexity `O(1)`, apart from releasing the storage's arrays
    void clear();

    /// Returns a cursor at `index`, for one reader to move through the points.
    ///
    /// @param index an index in `[0, size()]`; on an empty storage, 0, and the cursor is not read
    /// @return a cursor at `index`
    /// @complexity as [#key(int)]
    Cursor<K, V> cursor(int index);

    /// One reader's position in a storage. Moving a cursor changes nothing but the cursor.
    ///
    /// **A cursor is invalid after any structural change to its storage** (a point inserted, appended or removed),
    /// and every method of an invalid cursor is undefined, [#moveTo] included: its reader takes a new one. Replacing a
    /// value is not a structural change.
    ///
    /// @param <K> the type of the keys
    /// @param <V> the type of the values
    interface Cursor<K, V> {

        /// Returns the cursor's index.
        ///
        /// @return the index, in `[0, size()]`
        /// @complexity `O(1)`
        int index();

        /// Moves the cursor to `index`.
        ///
        /// @param index an index in `[0, size()]`
        /// @complexity `O(1)` (amortised) to an index next to the current one; otherwise as
        ///             [SeriesStorage#key(int)]
        void moveTo(int index);

        /// Returns the key at the cursor's index.
        ///
        /// @return the key; defined only while the index is in `[0, size())`
        /// @complexity `O(1)`
        K key();

        /// Returns the value at the cursor's index.
        ///
        /// @return the value; defined only while the index is in `[0, size())`
        /// @complexity `O(1)`
        V value();
    }
}
