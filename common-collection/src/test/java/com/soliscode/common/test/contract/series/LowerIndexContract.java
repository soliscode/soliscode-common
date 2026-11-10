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

/// Contract for [lowerIndex(Object)][Series#lowerIndex(Object)]: the index of the point with the greatest key strictly
/// less than the given key, the point [lowerKey][java.util.NavigableMap#lowerKey(Object)] returns, or `-1` if there is
/// none. It is checked against [SeriesLayout#lowerIndex(Object)] on every point's key and every key before, between and
/// after the points, on a series of one point and one of [#defaultSize()] points, and on an empty series. A null key is
/// refused with [NullPointerException] naming `key`, and a key that cannot be compared with the keys with
/// [ClassCastException].
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface LowerIndexContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `lowerIndex` gives the expected index for each point's key and each key before, between and after the
    /// points.
    @Test
    @DisplayName("lowerIndex(K) returns the index of the greatest lesser key, or -1")
    default void lowerIndexReturnsExpectedIndex() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (final K key : layout.probeKeys()) {
                assertThat(series.lowerIndex(key)).as("lowerIndex(%s) of %d", key, layout.size())
                        .isEqualTo(layout.lowerIndex(key));
            }
        }
    }

    /// Tests that `lowerIndex` on an empty series gives -1 for any key.
    @Test
    @DisplayName("lowerIndex(K) on an empty series returns -1")
    default void lowerIndexOnEmptySeriesReturnsMinusOne() {
        final S empty = provider().emptyInstance();
        for (final K key : layout().probeKeys()) {
            assertThat(empty.lowerIndex(key)).as("lowerIndex(%s)", key).isEqualTo(-1);
        }
    }

    /// Tests that `lowerIndex` refuses a null key, naming `key`, on a series with points and on an empty one.
    @Test
    @DisplayName("lowerIndex(K) throws NullPointerException naming a null key")
    default void lowerIndexRefusesNullKey() {
        final K key = null;
        final S series = createSeries(layout());
        assertNullRefused("lowerIndex(null)", "key", () -> series.lowerIndex(key));
        final S empty = provider().emptyInstance();
        assertNullRefused("lowerIndex(null) on an empty series", "key", () -> empty.lowerIndex(key));
    }

    /// Tests that `lowerIndex` refuses a key that cannot be compared with the series' keys.
    @Test
    @DisplayName("lowerIndex(K) throws ClassCastException for a key that cannot be compared")
    default void lowerIndexRefusesIncomparableKey() {
        final S series = createSeries(layout());
        assertThatThrownBy(() -> withAnyKey(series).lowerIndex(new Object())).isInstanceOf(ClassCastException.class);
    }
}
