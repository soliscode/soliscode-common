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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [removeAt(int)][Series#removeAt(int)]: it removes the point at an index, as [List#remove(int)]
/// does, and returns it as an immutable snapshot; the points after it move down one. An index outside
/// `[0, size())` is refused with [IndexOutOfBoundsException] naming `index`, and leaves the series as it was.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface RemoveAtContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `removeAt` removes the point at each index, the first, the last and those between, and returns it.
    @Test
    @DisplayName("removeAt(int) removes the point at the index and returns it")
    default void removeAtRemovesPoint() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            for (int i = 0; i < layout.size(); i++) {
                final S series = createSeries(layout);
                assertThat(series.removeAt(i)).as("removeAt(%d) of %d", i, layout.size())
                        .isEqualTo(layout.points().get(i));
                final List<Map.Entry<K, V>> expected = new ArrayList<>(layout.points());
                expected.remove(i);
                assertThat(pointsOf(series)).as("after removeAt(%d)", i).isEqualTo(expected);
                assertThat(series.containsKey(layout.keyAt(i))).isFalse();
            }
        }
    }

    /// Tests that the point `removeAt` returns is an immutable snapshot: `setValue` throws
    /// [UnsupportedOperationException].
    @Test
    @DisplayName("removeAt(int) returns an immutable snapshot")
    default void removeAtReturnsImmutableSnapshot() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Map.Entry<K, V> removed = series.removeAt(0);
        assertThatThrownBy(() -> removed.setValue(other)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(removed).isEqualTo(layout.points().get(0));
    }

    /// Tests that `removeAt` refuses the indexes outside `[0, size())`, and any index of an empty series, and
    /// changes nothing.
    @Test
    @DisplayName("removeAt(int) throws IndexOutOfBoundsException naming index outside [0, size())")
    default void removeAtRefusesIndexOutOfRange() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            assertIndexRefused(layout.size(), series::removeAt);
            assertThat(pointsOf(series)).isEqualTo(layout.points());
        }
        final S empty = provider().emptyInstance();
        assertIndexRefused(0, empty::removeAt);
    }
}
