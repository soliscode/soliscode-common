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
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.Series;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [descendingMap()][Series#descendingMap()] and [reversed()][Series#reversed()]: each returns a
/// `Series` of the points in reverse, whose positions run in its own order. Index 0 is the series' last point, so
/// `keyAt(j)` is the series' `keyAt(size() - 1 - j)`, `indexOfKey` of a point is `size() - 1 -` its index in the
/// series, and the index searches mirror the series': the view's `floorIndex` is `size() - 1 -` the series'
/// `ceilingIndex`, and so on. It is checked on a series of one point and one of [#defaultSize()] points, and on an
/// empty series.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface DescendingSeriesContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Asserts that a view is the layout's points in reverse, at its own positions.
    private void assertReverse(final SeriesLayout<K, V> layout, final Series<K, V> view, final String name) {
        final int last = layout.size() - 1;
        final List<Map.Entry<K, V>> reversed = new ArrayList<>(layout.points());
        Collections.reverse(reversed);
        assertThat(pointsOf(view)).as(name).isEqualTo(reversed);
        for (int j = 0; j <= last; j++) {
            assertThat(view.keyAt(j)).as("%s.keyAt(%d)", name, j).isEqualTo(layout.keyAt(last - j));
            assertThat(view.entryAt(j)).as("%s.entryAt(%d)", name, j).isEqualTo(layout.points().get(last - j));
        }
        for (final K key : layout.probeKeys()) {
            final int index = layout.indexOfKey(key);
            final int expected = index >= 0 ? last - index : -(last + 1 - (-index - 1)) - 1;
            assertThat(view.indexOfKey(key)).as("%s.indexOfKey(%s)", name, key).isEqualTo(expected);
            assertThat(view.lowerIndex(key)).as("%s.lowerIndex(%s)", name, key)
                    .isEqualTo(last - layout.higherIndex(key));
            assertThat(view.floorIndex(key)).as("%s.floorIndex(%s)", name, key)
                    .isEqualTo(last - layout.ceilingIndex(key));
            assertThat(view.ceilingIndex(key)).as("%s.ceilingIndex(%s)", name, key)
                    .isEqualTo(last - layout.floorIndex(key));
            assertThat(view.higherIndex(key)).as("%s.higherIndex(%s)", name, key)
                    .isEqualTo(last - layout.lowerIndex(key));
        }
    }

    /// Tests that `descendingMap()` is a series of the points in reverse, at its own positions.
    @Test
    @DisplayName("descendingMap() returns a Series of the points in reverse, at its own positions")
    default void descendingMapReturnsReverseSeries() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            assertReverse(layout, createSeries(layout).descendingMap(), "descendingMap()");
        }
    }

    /// Tests that `reversed()` is a series of the points in reverse, at its own positions.
    @Test
    @DisplayName("reversed() returns a Series of the points in reverse, at its own positions")
    default void reversedReturnsReverseSeries() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            assertReverse(layout, createSeries(layout).reversed(), "reversed()");
        }
    }

    /// Tests that the reverse of an empty series is empty and finds no index.
    @Test
    @DisplayName("descendingMap() and reversed() of an empty series are empty")
    default void descendingMapAndReversedOfEmptySeries() {
        final SeriesLayout<K, V> layout = layout();
        final S empty = provider().emptyInstance();
        for (final Series<K, V> view : List.of(empty.descendingMap(), empty.reversed())) {
            assertThat(view).isEmpty();
            final K key = layout.gaps().get(0);
            assertThat(view.indexOfKey(key)).isEqualTo(-1);
            assertThat(view.floorIndex(key)).isEqualTo(-1);
            assertThat(view.ceilingIndex(key)).isEqualTo(0);
        }
    }
}
