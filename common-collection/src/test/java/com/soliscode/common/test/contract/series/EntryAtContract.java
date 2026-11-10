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

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.Series;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [entryAt(int)][Series#entryAt(int)]: the point at each index, in the series' order, as an immutable
/// snapshot, and [IndexOutOfBoundsException] naming `index` outside `[0, size())`. It is checked on a series of one
/// point and one of [#defaultSize()] points, and on an empty series.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface EntryAtContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `entryAt` returns the point at each index, from the first to the last.
    @Test
    @DisplayName("entryAt(int) returns the point at each index")
    default void entryAtReturnsEachPoint() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (int i = 0; i < layout.size(); i++) {
                assertThat(series.entryAt(i)).as("entryAt(%d) of %d", i, layout.size())
                        .isEqualTo(layout.points().get(i));
            }
        }
    }

    /// Tests that `entryAt` refuses the indexes outside `[0, size())`, on a series with points and on an empty one.
    @Test
    @DisplayName("entryAt(int) throws IndexOutOfBoundsException naming index outside [0, size())")
    default void entryAtRefusesIndexOutOfRange() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            assertIndexRefused(layout.size(), series::entryAt);
        }
        final S empty = provider().emptyInstance();
        assertIndexRefused(0, empty::entryAt);
    }

    /// Tests that the entry `entryAt` returns is an immutable snapshot: `setValue` throws
    /// [UnsupportedOperationException], and the entry keeps its value when the point's value is replaced.
    @Test
    @DisplayName("entryAt(int) returns an immutable snapshot")
    default void entryAtReturnsImmutableSnapshot() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Map.Entry<K, V> entry = series.entryAt(0);
        assertThatThrownBy(() -> entry.setValue(other)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(series.valueAt(0)).isEqualTo(layout.valueAt(0));
        series.setValueAt(0, other);
        assertThat(entry).isEqualTo(layout.points().get(0));
    }
}
