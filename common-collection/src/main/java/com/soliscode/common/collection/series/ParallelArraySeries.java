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

/// A [Series] stored in two parallel arrays, of keys and of values ([ParallelArrayStorage]): for a series built in
/// key order and read many times. Reading by index and at the ends is constant time; inserting a key before the
/// last moves the points after it.
///
/// | Operation | Cost, for `n` points |
/// |-----------|------|
/// | [#get], [#containsKey], [#valueAsOf], the navigation methods, [#indexOfKey] and the index searches | `O(log n)` |
/// | [#put] of a key after the last | `O(1)` amortised |
/// | [#put] of a key present | `O(log n)` |
/// | [#put] of a new key before the last, [#remove] | `O(n)` |
/// | [#firstEntry], [#lastEntry], [#entryAt], [#keyAt], [#valueAt], [#setValueAt], a step of an iterator | `O(1)` |
///
/// A view's operations cost the same, plus `O(log n)` to find its bounds when it has key bounds.
///
/// ```java
/// ParallelArraySeries<LocalDate, Double> rates = new ParallelArraySeries<>();
/// rates.put(LocalDate.of(2026, 1, 1), 0.031);
/// rates.put(LocalDate.of(2026, 7, 1), 0.034);
/// rates.valueAsOf(LocalDate.of(2026, 3, 15));   // 0.031
/// rates.get(LocalDate.of(2026, 3, 15));         // null: no point on that date
/// ```
///
/// **Mutable, and not thread-safe**: see [AbstractSeries].
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public class ParallelArraySeries<K, V> extends AbstractSeries<K, V> {

    private final ParallelArrayStorage<K, V> points;

    private ParallelArraySeries(final ParallelArrayStorage<K, V> pointsArg,
                                final @Nullable Comparator<? super K> comparator) {
        super(pointsArg, comparator);
        this.points = pointsArg;
    }

    /// Makes an empty series in the keys' natural order. It costs `O(1)`.
    public ParallelArraySeries() {
        this(new ParallelArrayStorage<>(), null);
    }

    /// Makes an empty series in the order of `comparator`. It costs `O(1)`.
    ///
    /// @param comparator the order of the keys
    /// @throws NullPointerException if `comparator` is null
    public ParallelArraySeries(final Comparator<? super K> comparator) {
        this(new ParallelArrayStorage<>(), Objects.requireNonNull(comparator, "comparator"));
    }

    /// Makes a series of the points of `map`, in the keys' natural order, as [java.util.TreeMap#TreeMap(Map)]
    /// does whatever `map` is. It sorts the points once, in `O(n log n)`.
    ///
    /// @param map the points
    /// @throws NullPointerException if `map` is null or holds a null key or value
    /// @throws ClassCastException if the keys are not mutually comparable
    public ParallelArraySeries(final Map<? extends K, ? extends V> map) {
        this();
        putAll(map);
    }

    /// Makes a series of the points of `map`, in its order, as [java.util.TreeMap#TreeMap(SortedMap)] does: a copy
    /// of another series, among others. It costs `O(n)`.
    ///
    /// @param map the points
    /// @throws NullPointerException if `map` is null or holds a null key or value
    public ParallelArraySeries(final SortedMap<K, ? extends V> map) {
        this(new ParallelArrayStorage<>(), Objects.requireNonNull(map, "map").comparator());
        putAll(map);
    }

    /// Makes a series of the points of `map`, in the order of `comparator`. It sorts the points once, in
    /// `O(n log n)`.
    ///
    /// @param comparator the order of the keys
    /// @param map the points
    /// @throws NullPointerException if `comparator` or `map` is null, or `map` holds a null key or value
    public ParallelArraySeries(final Comparator<? super K> comparator, final Map<? extends K, ? extends V> map) {
        this(comparator);
        putAll(map);
    }

    /// Makes the arrays large enough for `capacity` points, as [java.util.ArrayList#ensureCapacity(int)] does.
    ///
    /// @param capacity the number of points the series should hold without growing
    /// @complexity `O(n)` if the arrays grow; `O(1)` otherwise
    public void ensureCapacity(final int capacity) {
        points.ensureCapacity(capacity);
    }

    /// Shrinks the arrays to the number of points, as [java.util.ArrayList#trimToSize()] does.
    ///
    /// @complexity `O(n)`
    public void trimToSize() {
        points.trimToSize();
    }
}
