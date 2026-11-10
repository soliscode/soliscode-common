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
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;

import org.jspecify.annotations.Nullable;

/// A [Series] stored in segments of at most `S` points ([SegmentedArrayStorage]): for a series that is also
/// inserted into or removed from inside, not only at the end. Inserting moves the points of one segment, not every
/// point after the index; reading by index searches the table of segments.
///
/// | Operation | Cost, for `n` points in `m` segments, `m` at most `4n/S + 1` |
/// |-----------|------|
/// | [#get], [#containsKey], [#valueAsOf], the navigation methods, [#indexOfKey] and the index searches | `O(log n)` |
/// | [#put] of a key after the last | `O(1)` amortised |
/// | [#put] of a key present | `O(log n)` |
/// | [#put] of a new key before the last, [#remove] | `O(S + m)` |
/// | [#firstEntry], [#lastEntry] | `O(1)` |
/// | [#entryAt], [#keyAt], [#valueAt], [#setValueAt] | `O(log m)`; `O(1)` for the first and last points |
/// | A step of an iterator | `O(1)` amortised |
///
/// A view's operations cost the same, plus `O(log n)` to find its bounds when it has key bounds. The segment length
/// is [SegmentedArrayStorage#DEFAULT_SEGMENT_LENGTH] unless a constructor is given one.
///
/// **Mutable, and not thread-safe**: see [AbstractSeries].
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public class SegmentedArraySeries<K, V> extends AbstractSeries<K, V> {

    private SegmentedArraySeries(final SegmentedArrayStorage<K, V> points,
                                 final @Nullable Comparator<? super K> comparator) {
        super(points, comparator);
    }

    /// Makes an empty series in the keys' natural order. It costs `O(1)`.
    public SegmentedArraySeries() {
        this(new SegmentedArrayStorage<>(), null);
    }

    /// Makes an empty series in the order of `comparator`. It costs `O(1)`.
    ///
    /// @param comparator the order of the keys
    /// @throws NullPointerException if `comparator` is null
    public SegmentedArraySeries(final Comparator<? super K> comparator) {
        this(new SegmentedArrayStorage<>(), Objects.requireNonNull(comparator, "comparator"));
    }

    /// Makes a series of the points of `map`, in the keys' natural order, as [java.util.TreeMap#TreeMap(Map)]
    /// does whatever `map` is. It sorts the points once, in `O(n log n)`.
    ///
    /// @param map the points
    /// @throws NullPointerException if `map` is null or holds a null key or value
    /// @throws ClassCastException if the keys are not mutually comparable
    public SegmentedArraySeries(final Map<? extends K, ? extends V> map) {
        this();
        putAll(map);
    }

    /// Makes a series of the points of `map`, in its order, as [java.util.TreeMap#TreeMap(SortedMap)] does: a copy
    /// of another series, among others. It costs `O(n)`.
    ///
    /// @param map the points
    /// @throws NullPointerException if `map` is null or holds a null key or value
    public SegmentedArraySeries(final SortedMap<K, ? extends V> map) {
        this(new SegmentedArrayStorage<>(), Objects.requireNonNull(map, "map").comparator());
        putAll(map);
    }

    /// Makes a series of the points of `map`, in the order of `comparator`. It sorts the points once, in
    /// `O(n log n)`.
    ///
    /// @param comparator the order of the keys
    /// @param map the points
    /// @throws NullPointerException if `comparator` or `map` is null, or `map` holds a null key or value
    public SegmentedArraySeries(final Comparator<? super K> comparator, final Map<? extends K, ? extends V> map) {
        this(comparator);
        putAll(map);
    }

    /// Makes an empty series in the keys' natural order, with segments of `segmentLength` points. It costs `O(1)`.
    ///
    /// @param segmentLength the most points a segment holds
    /// @throws IllegalArgumentException if `segmentLength` is less than
    ///         [SegmentedArrayStorage#MIN_SEGMENT_LENGTH]
    public SegmentedArraySeries(final int segmentLength) {
        this(new SegmentedArrayStorage<>(segmentLength), null);
    }

    /// Makes an empty series in the order of `comparator`, with segments of `segmentLength` points. It costs
    /// `O(1)`.
    ///
    /// @param segmentLength the most points a segment holds
    /// @param comparator the order of the keys
    /// @throws IllegalArgumentException if `segmentLength` is less than
    ///         [SegmentedArrayStorage#MIN_SEGMENT_LENGTH]
    /// @throws NullPointerException if `comparator` is null
    public SegmentedArraySeries(final int segmentLength, final Comparator<? super K> comparator) {
        this(new SegmentedArrayStorage<>(segmentLength), Objects.requireNonNull(comparator, "comparator"));
    }

    /// Makes a series of the points of `map`, in the keys' natural order, with segments of `segmentLength` points.
    /// It sorts the points once, in `O(n log n)`.
    ///
    /// @param segmentLength the most points a segment holds
    /// @param map the points
    /// @throws IllegalArgumentException if `segmentLength` is less than
    ///         [SegmentedArrayStorage#MIN_SEGMENT_LENGTH]
    /// @throws NullPointerException if `map` is null or holds a null key or value
    public SegmentedArraySeries(final int segmentLength, final Map<? extends K, ? extends V> map) {
        this(segmentLength);
        putAll(map);
    }

    /// Makes a series of the points of `map`, in its order, with segments of `segmentLength` points. It costs
    /// `O(n)`.
    ///
    /// @param segmentLength the most points a segment holds
    /// @param map the points
    /// @throws IllegalArgumentException if `segmentLength` is less than
    ///         [SegmentedArrayStorage#MIN_SEGMENT_LENGTH]
    /// @throws NullPointerException if `map` is null or holds a null key or value
    public SegmentedArraySeries(final int segmentLength, final SortedMap<K, ? extends V> map) {
        this(new SegmentedArrayStorage<>(segmentLength), Objects.requireNonNull(map, "map").comparator());
        putAll(map);
    }

    /// Makes a series of the points of `map`, in the order of `comparator`, with segments of `segmentLength`
    /// points. It sorts the points once, in `O(n log n)`.
    ///
    /// @param segmentLength the most points a segment holds
    /// @param comparator the order of the keys
    /// @param map the points
    /// @throws IllegalArgumentException if `segmentLength` is less than
    ///         [SegmentedArrayStorage#MIN_SEGMENT_LENGTH]
    /// @throws NullPointerException if `comparator` or `map` is null, or `map` holds a null key or value
    public SegmentedArraySeries(final int segmentLength, final Comparator<? super K> comparator,
                                final Map<? extends K, ? extends V> map) {
        this(segmentLength, comparator);
        putAll(map);
    }
}
