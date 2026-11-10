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

import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.SortedMap;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.Series;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for the key-range views, as `Series` declares them: the four-argument
/// [subMap][Series#subMap(Object, boolean, Object, boolean)], [subMap(Object, Object)][Series#subMap(Object, Object)],
/// [headMap(Object, boolean)][Series#headMap(Object, boolean)], [headMap(Object)][Series#headMap(Object)],
/// [tailMap(Object, boolean)][Series#tailMap(Object, boolean)] and [tailMap(Object)][Series#tailMap(Object)].
/// Each returns a `Series` holding the points a [java.util.TreeMap] view with the same bounds holds, whose positions
/// are its own: `keyAt(j)` is the view's `j`th key and `indexOfKey` an index in the view. Bounds on points and on
/// gaps are checked, inclusive and exclusive, on a series of one point and one of [#defaultSize()] points; the bounds
/// the JDK refuses are [soliscode-test's contracts][com.soliscode.test.contract.navigablemap.NavigableMapContract].
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface KeyRangeSeriesContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Asserts that a view holds the reference view's points, and reads by its own positions: `keyAt`, and the
    /// index searches, `valueAsOf` and `offsetIndex` on every probe key within the view's range.
    ///
    /// @param layout the layout the series holds
    /// @param view the series' view
    /// @param expected the reference view
    /// @param description what the view is
    private void assertSameView(final SeriesLayout<K, V> layout, final Series<K, V> view,
                                final SortedMap<K, V> expected, final String description) {
        final List<Map.Entry<K, V>> points = pointsOf(expected);
        assertThat(pointsOf(view)).as(description).isEqualTo(points);
        for (int j = 0; j < points.size(); j++) {
            assertThat(view.keyAt(j)).as("%s.keyAt(%d)", description, j).isEqualTo(points.get(j).getKey());
        }
        final List<K> inRange = layout.probeKeys().stream().filter(k -> inRange(expected, k)).toList();
        assertPositions(view, new SeriesIndexes<>(points, layout.order()), inRange, description);
    }

    /// Whether a key is within a reference view's range: a key the view may be asked about without
    /// [IllegalArgumentException].
    private static <K, V> boolean inRange(final SortedMap<K, V> view, final K key) {
        try {
            view.headMap(key);
            view.tailMap(key);
            return true;
        } catch (final IllegalArgumentException e) {
            return false;
        }
    }

    /// Checks one view for every bound among the probe keys, inclusive and exclusive.
    private void checkOneBound(final String name, final Function<S, Function<K, Function<Boolean, Series<K, V>>>> made,
                               final Function<NavigableMap<K, V>, Function<K, Function<Boolean, SortedMap<K, V>>>>
                                       reference) {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            final NavigableMap<K, V> tree = sortedReference(series, layout.asMap());
            for (final K key : layout.probeKeys()) {
                for (final boolean inclusive : new boolean[] {false, true}) {
                    assertSameView(layout, made.apply(series).apply(key).apply(inclusive),
                            reference.apply(tree).apply(key).apply(inclusive),
                            name + "(" + key + ", " + inclusive + ")");
                }
            }
        }
    }

    /// Tests that `headMap(K, boolean)` and `headMap(K)` return a series of the points before the bound.
    @Test
    @DisplayName("headMap returns a Series of the points before the bound, at its own positions")
    default void headMapReturnsSeriesView() {
        checkOneBound("headMap", s -> k -> inclusive -> s.headMap(k, inclusive),
                t -> k -> inclusive -> t.headMap(k, inclusive));
        checkOneBound("headMap", s -> k -> inclusive -> s.headMap(k), t -> k -> inclusive -> t.headMap(k));
    }

    /// Tests that `tailMap(K, boolean)` and `tailMap(K)` return a series of the points from the bound.
    @Test
    @DisplayName("tailMap returns a Series of the points from the bound, at its own positions")
    default void tailMapReturnsSeriesView() {
        checkOneBound("tailMap", s -> k -> inclusive -> s.tailMap(k, inclusive),
                t -> k -> inclusive -> t.tailMap(k, inclusive));
        checkOneBound("tailMap", s -> k -> inclusive -> s.tailMap(k), t -> k -> inclusive -> t.tailMap(k));
    }

    /// Tests that `subMap(K, boolean, K, boolean)` and `subMap(K, K)` return a series of the points between the
    /// bounds, for every pair of probe keys in order.
    @Test
    @DisplayName("subMap returns a Series of the points between the bounds, at its own positions")
    default void subMapReturnsSeriesView() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            final NavigableMap<K, V> tree = sortedReference(series, layout.asMap());
            final List<K> probes = layout.probeKeys();
            for (int a = 0; a < probes.size(); a++) {
                for (int b = a; b < probes.size(); b++) {
                    final K from = probes.get(a);
                    final K to = probes.get(b);
                    for (final boolean fromInclusive : new boolean[] {false, true}) {
                        for (final boolean toInclusive : new boolean[] {false, true}) {
                            assertSameView(layout, series.subMap(from, fromInclusive, to, toInclusive),
                                    tree.subMap(from, fromInclusive, to, toInclusive),
                                    "subMap(" + from + ", " + fromInclusive + ", " + to + ", " + toInclusive + ")");
                        }
                    }
                    assertSameView(layout, series.subMap(from, to), tree.subMap(from, to),
                            "subMap(" + from + ", " + to + ")");
                }
            }
        }
    }
}
