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
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.common.collection.series.Series;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [ConcurrentSeries#snapshot()]: it holds the points of the series at the moment it is taken, by key
/// and by position; later writes to the series do not change it; and it refuses a write that would change it with
/// [UnsupportedOperationException], leaving itself and the series as they were (concurrent-series.md section 5).
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface SnapshotContract<S extends ConcurrentSeries<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that a snapshot holds the series' points, in order and by position.
    @Test
    @DisplayName("snapshot() holds the points of the series")
    default void snapshotHoldsThePoints() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            final Series<K, V> snapshot = series.snapshot();
            assertThat(pointsOf(snapshot)).isEqualTo(pointsOf(series));
            for (int i = 0; i < snapshot.size(); i++) {
                assertThat(snapshot.entryAt(i)).isEqualTo(series.entryAt(i));
            }
            assertThat(snapshot).isEqualTo(series);
        }
        assertThat(provider().emptyInstance().snapshot()).isEmpty();
    }

    /// Tests that writes to the series after a snapshot, appends, inserts, replacements and removals, do not show in
    /// it, nor in an iterator made from it.
    @Test
    @DisplayName("snapshot() is not changed by later writes to the series")
    default void snapshotIsUnchangedByLaterWrites() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final Series<K, V> snapshot = series.snapshot();
        final List<Map.Entry<K, V>> before = pointsOf(snapshot);
        final Iterator<Map.Entry<K, V>> iterator = snapshot.entrySet().iterator();
        final V other = otherValue(layout);
        for (final K gap : layout.gaps()) {
            series.put(gap, other);
        }
        series.setValueAt(0, other);
        series.pollLastEntry();
        assertThat(pointsOf(snapshot)).isEqualTo(before);
        final List<Map.Entry<K, V>> iterated = new ArrayList<>();
        iterator.forEachRemaining(e -> iterated.add(SeriesLayout.entry(e.getKey(), e.getValue())));
        assertThat(iterated).isEqualTo(before);
        series.clear();
        assertThat(pointsOf(snapshot)).isEqualTo(before);
    }

    /// Tests that a snapshot refuses the writes that would change it, and that neither it nor the series changes.
    @Test
    @DisplayName("snapshot() refuses writes with UnsupportedOperationException")
    default void snapshotRefusesWrites() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final Series<K, V> snapshot = series.snapshot();
        final V other = otherValue(layout);
        final K gap = layout.gaps().getLast();
        final K present = layout.keyAt(0);
        assertThatThrownBy(() -> snapshot.put(gap, other)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.put(present, other)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.remove(present)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.setValueAt(0, other)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.removeAt(0)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(snapshot::pollFirstEntry).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(snapshot::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> {
            final Iterator<K> it = snapshot.keySet().iterator();
            it.next();
            it.remove();
        }).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.entrySet().iterator().next().setValue(other))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(pointsOf(snapshot)).isEqualTo(layout.points());
        assertThat(pointsOf(series)).isEqualTo(layout.points());
    }
}
