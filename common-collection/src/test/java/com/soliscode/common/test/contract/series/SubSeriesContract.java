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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.Series;
import com.soliscode.test.contract.map.MapMethods;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/// Contract for [subSeries(int, int)][Series#subSeries(int, int)]: a view of the points from `fromIndex`,
/// inclusive, to `toIndex`, exclusive, whose positions are its own. Its bounds are keys, fixed when it is made: from
/// `keyAt(fromIndex)` inclusive, or none if `fromIndex` is 0, or after the last key if `fromIndex` is the size; to
/// `keyAt(toIndex)` exclusive, or none if `toIndex` is the size. So `subSeries(0, 0)` holds the keys before the first
/// point, `subSeries(size(), size())` those after the last, `subSeries(i, i)` for `0 < i < size()` none, and on an
/// empty series `subSeries(0, 0)` is unbounded. The bounds hold whatever is later added to or removed from the
/// series. A negative `fromIndex`, or one greater than `toIndex`, is refused with [IndexOutOfBoundsException] naming
/// `fromIndex`, and a `toIndex` past the size naming `toIndex`, checked in that order. Every pair of indexes is
/// checked, on a series of one point and one of [#defaultSize()] points; the checks that put or remove keys run only
/// if `put` and `remove` are supported.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface SubSeriesContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Returns the keys of a layout, its gaps and its points in order, that `subSeries(from, to)` holds once every
    /// gap is put into the series. In the probe keys, gap `j` is at `2j` and point `i` at `2i + 1`: the view starts at
    /// point `from` (after the last point if `from` is the size), unless `from` is 0, and stops before point `to`,
    /// unless `to` is the size.
    private List<K> keysInBounds(final SeriesLayout<K, V> layout, final int from, final int to) {
        final int n = layout.size();
        final List<K> probes = layout.probeKeys();
        final int first;
        if (from == 0) {
            first = 0;
        } else if (from == n) {
            first = 2 * n;
        } else {
            first = 2 * from + 1;
        }
        final int end = to == n ? probes.size() : 2 * to + 1;
        return new ArrayList<>(probes.subList(first, Math.max(first, end)));
    }

    /// Tests that each `subSeries(from, to)` holds the points `[from, to)`, read by its own positions.
    @Test
    @DisplayName("subSeries(int, int) holds the points from fromIndex to toIndex, at its own positions")
    default void subSeriesHoldsPointsInRange() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            final int n = layout.size();
            for (int from = 0; from <= n; from++) {
                for (int to = from; to <= n; to++) {
                    final Series<K, V> view = series.subSeries(from, to);
                    final List<Map.Entry<K, V>> expected = layout.points().subList(from, to);
                    assertThat(pointsOf(view)).as("subSeries(%d, %d) of %d", from, to, n).isEqualTo(expected);
                    for (int j = 0; j < expected.size(); j++) {
                        assertThat(view.entryAt(j)).as("subSeries(%d, %d).entryAt(%d)", from, to, j)
                                .isEqualTo(expected.get(j));
                    }
                    assertPositions(view, new SeriesIndexes<>(expected, layout.order()),
                            keysInBounds(layout, from, to), "subSeries(" + from + ", " + to + ") of " + n);
                }
            }
        }
    }

    /// Tests that the bounds of each `subSeries(from, to)` are keys: once every gap key is put into the series, the
    /// view holds the keys inside its bounds, its ends at the ends of the series unbounded.
    @Test
    @DisplayName("subSeries(int, int) has key bounds, unbounded at the ends of the series")
    default void subSeriesBoundsAreKeys() {
        if (!supportsMethod(MapMethods.PUT)) {
            return;
        }
        for (final SeriesLayout<K, V> layout : layouts()) {
            final V other = otherValue(layout);
            final int n = layout.size();
            for (int from = 0; from <= n; from++) {
                for (int to = from; to <= n; to++) {
                    final S series = createSeries(layout);
                    final Series<K, V> view = series.subSeries(from, to);
                    layout.gaps().forEach(g -> series.put(g, other));
                    assertThat(new ArrayList<>(view.keySet()))
                            .as("subSeries(%d, %d) of %d after the gaps are put", from, to, n)
                            .isEqualTo(keysInBounds(layout, from, to));
                }
            }
        }
    }

    /// Tests that the bounds of each `subSeries(from, to)` stay where they were when the points at `from` and `to`
    /// are removed from the series: put back, the point at `from` is in the view again and the point at `to` is not.
    @Test
    @DisplayName("subSeries(int, int) keeps its bounds when the points at them are removed")
    default void subSeriesBoundsSurviveRemoval() {
        if (!supportsMethod(MapMethods.PUT) || !supportsMethod(MapMethods.REMOVE)) {
            return;
        }
        for (final SeriesLayout<K, V> layout : layouts()) {
            final int n = layout.size();
            for (int from = 0; from <= n; from++) {
                for (int to = from; to <= n; to++) {
                    final S series = createSeries(layout);
                    final Series<K, V> view = series.subSeries(from, to);
                    for (final int i : new int[] {from, to}) {
                        if (i < n) {
                            series.remove(layout.keyAt(i));
                        }
                    }
                    final List<Map.Entry<K, V>> without = new ArrayList<>(layout.points().subList(from, to));
                    if (!without.isEmpty()) {
                        without.removeFirst();
                    }
                    assertThat(pointsOf(view)).as("subSeries(%d, %d) of %d without its bounds", from, to, n)
                            .isEqualTo(without);
                    for (final int i : new int[] {from, to}) {
                        if (i < n) {
                            series.put(layout.keyAt(i), layout.valueAt(i));
                        }
                    }
                    assertThat(pointsOf(view)).as("subSeries(%d, %d) of %d with its bounds put back", from, to, n)
                            .isEqualTo(layout.points().subList(from, to));
                }
            }
        }
    }

    /// Tests that `subSeries(0, 0)` of an empty series is unbounded: it holds whatever is put into the series.
    @Test
    @DisplayName("subSeries(0, 0) of an empty series is unbounded")
    default void subSeriesOfEmptySeriesIsUnbounded() {
        final S empty = provider().emptyInstance();
        final Series<K, V> view = empty.subSeries(0, 0);
        assertThat(view).isEmpty();
        if (!supportsMethod(MapMethods.PUT)) {
            return;
        }
        final SeriesLayout<K, V> layout = layout();
        layout.points().forEach(e -> empty.put(e.getKey(), e.getValue()));
        assertThat(pointsOf(view)).isEqualTo(layout.points());
    }

    /// Tests that `subSeries` refuses a negative `fromIndex`, `fromIndex > toIndex` and a `toIndex` past the size,
    /// naming the index at fault in that order.
    @Test
    @DisplayName("subSeries(int, int) throws IndexOutOfBoundsException naming the index out of range")
    default void subSeriesRefusesIndexesOutOfRange() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final int n = layout.size();
        final int[][] cases = {{-1, 0, 0}, {Integer.MIN_VALUE, n, 0}, {2, 1, 0}, {n + 2, n + 1, 0}, {-1, n + 1, 0},
            {Integer.MIN_VALUE, Integer.MAX_VALUE, 0}, {0, n + 1, 1}, {n, Integer.MAX_VALUE, 1}};
        for (final int[] c : cases) {
            final Throwable thrown = catchThrowable(() -> series.subSeries(c[0], c[1]));
            assertThat(thrown).as("subSeries(%d, %d)", c[0], c[1]).isInstanceOf(IndexOutOfBoundsException.class);
            assertNamesArgument(thrown, c[2] == 0 ? "fromIndex" : "toIndex");
        }
        final S empty = provider().emptyInstance();
        final Throwable thrown = catchThrowable(() -> empty.subSeries(0, 1));
        assertThat(thrown).isInstanceOf(IndexOutOfBoundsException.class);
        assertNamesArgument(thrown, "toIndex");
    }
}
