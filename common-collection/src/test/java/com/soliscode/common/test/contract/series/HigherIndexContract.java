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

/// Contract for [higherIndex(Object)][Series#higherIndex(Object)]: the index of the point with the least key strictly
/// greater than the given key, the point [higherKey][java.util.NavigableMap#higherKey(Object)] returns, or `size()` if
/// there is none. It is checked against [SeriesLayout#higherIndex(Object)] on every point's key and every key before,
/// between and after the points, on a series of one point and one of [#defaultSize()] points, and on an empty series. A
/// null key is refused with [NullPointerException] naming `key`, and a key that cannot be compared with the keys with
/// [ClassCastException].
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface HigherIndexContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `higherIndex` gives the expected index for each point's key and each key before, between and after
    /// the points.
    @Test
    @DisplayName("higherIndex(K) returns the index of the least greater key, or size()")
    default void higherIndexReturnsExpectedIndex() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (final K key : layout.probeKeys()) {
                assertThat(series.higherIndex(key)).as("higherIndex(%s) of %d", key, layout.size())
                        .isEqualTo(layout.higherIndex(key));
            }
        }
    }

    /// Tests that `higherIndex` on an empty series gives 0 for any key.
    @Test
    @DisplayName("higherIndex(K) on an empty series returns 0")
    default void higherIndexOnEmptySeriesReturnsZero() {
        final S empty = provider().emptyInstance();
        for (final K key : layout().probeKeys()) {
            assertThat(empty.higherIndex(key)).as("higherIndex(%s)", key).isEqualTo(0);
        }
    }

    /// Tests that `higherIndex` refuses a null key, naming `key`, on a series with points and on an empty one.
    @Test
    @DisplayName("higherIndex(K) throws NullPointerException naming a null key")
    default void higherIndexRefusesNullKey() {
        final K key = null;
        final S series = createSeries(layout());
        assertNullRefused("higherIndex(null)", "key", () -> series.higherIndex(key));
        final S empty = provider().emptyInstance();
        assertNullRefused("higherIndex(null) on an empty series", "key", () -> empty.higherIndex(key));
    }

    /// Tests that `higherIndex` refuses a key that cannot be compared with the series' keys.
    @Test
    @DisplayName("higherIndex(K) throws ClassCastException for a key that cannot be compared")
    default void higherIndexRefusesIncomparableKey() {
        final S series = createSeries(layout());
        assertThatThrownBy(() -> withAnyKey(series).higherIndex(new Object())).isInstanceOf(ClassCastException.class);
    }
}
