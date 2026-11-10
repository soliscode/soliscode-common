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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.Series;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [floorIndex(Object)][Series#floorIndex(Object)]: the index of the point with the greatest key less than
/// or equal to the given key, the point [floorKey][java.util.NavigableMap#floorKey(Object)] returns, or `-1` if there
/// is none. It is checked against [SeriesLayout#floorIndex(Object)] on every point's key and every key before, between
/// and after the points, on a series of one point and one of [#defaultSize()] points, and on an empty series. A null
/// key is refused with [NullPointerException] naming `key`, and a key that cannot be compared with the keys with
/// [ClassCastException].
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface FloorIndexContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `floorIndex` gives the expected index for each point's key and each key before, between and after the
    /// points.
    @Test
    @DisplayName("floorIndex(K) returns the index of the greatest key at or before it, or -1")
    default void floorIndexReturnsExpectedIndex() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (final K key : layout.probeKeys()) {
                assertThat(series.floorIndex(key)).as("floorIndex(%s) of %d", key, layout.size())
                        .isEqualTo(layout.floorIndex(key));
            }
        }
    }

    /// Tests that `floorIndex` on an empty series gives -1 for any key.
    @Test
    @DisplayName("floorIndex(K) on an empty series returns -1")
    default void floorIndexOnEmptySeriesReturnsMinusOne() {
        final S empty = provider().emptyInstance();
        for (final K key : layout().probeKeys()) {
            assertThat(empty.floorIndex(key)).as("floorIndex(%s)", key).isEqualTo(-1);
        }
    }

    /// Tests that `floorIndex` refuses a null key, naming `key`, on a series with points and on an empty one.
    @Test
    @DisplayName("floorIndex(K) throws NullPointerException naming a null key")
    default void floorIndexRefusesNullKey() {
        final K key = null;
        final S series = createSeries(layout());
        assertNullRefused("floorIndex(null)", "key", () -> series.floorIndex(key));
        final S empty = provider().emptyInstance();
        assertNullRefused("floorIndex(null) on an empty series", "key", () -> empty.floorIndex(key));
    }

    /// Tests that `floorIndex` refuses a key that cannot be compared with the series' keys.
    @Test
    @DisplayName("floorIndex(K) throws ClassCastException for a key that cannot be compared")
    default void floorIndexRefusesIncomparableKey() {
        final S series = createSeries(layout());
        assertThatThrownBy(() -> withAnyKey(series).floorIndex(new Object())).isInstanceOf(ClassCastException.class);
    }
}
