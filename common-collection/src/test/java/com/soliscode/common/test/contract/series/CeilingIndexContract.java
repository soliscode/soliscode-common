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

/// Contract for [ceilingIndex(Object)][Series#ceilingIndex(Object)]: the index of the point with the least key greater
/// than or equal to the given key, the point [ceilingKey][java.util.NavigableMap#ceilingKey(Object)] returns, or
/// `size()` if there is none. It is checked against [SeriesLayout#ceilingIndex(Object)] on every point's key and every
/// key before, between and after the points, on a series of one point and one of [#defaultSize()] points, and on an
/// empty series. A null key is refused with [NullPointerException] naming `key`, and a key that cannot be compared with
/// the keys with [ClassCastException].
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface CeilingIndexContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `ceilingIndex` gives the expected index for each point's key and each key before, between and after
    /// the points.
    @Test
    @DisplayName("ceilingIndex(K) returns the index of the least key at or after it, or size()")
    default void ceilingIndexReturnsExpectedIndex() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (final K key : layout.probeKeys()) {
                assertThat(series.ceilingIndex(key)).as("ceilingIndex(%s) of %d", key, layout.size())
                        .isEqualTo(layout.ceilingIndex(key));
            }
        }
    }

    /// Tests that `ceilingIndex` on an empty series gives 0 for any key.
    @Test
    @DisplayName("ceilingIndex(K) on an empty series returns 0")
    default void ceilingIndexOnEmptySeriesReturnsZero() {
        final S empty = provider().emptyInstance();
        for (final K key : layout().probeKeys()) {
            assertThat(empty.ceilingIndex(key)).as("ceilingIndex(%s)", key).isEqualTo(0);
        }
    }

    /// Tests that `ceilingIndex` refuses a null key, naming `key`, on a series with points and on an empty one.
    @Test
    @DisplayName("ceilingIndex(K) throws NullPointerException naming a null key")
    default void ceilingIndexRefusesNullKey() {
        final K key = null;
        final S series = createSeries(layout());
        assertNullRefused("ceilingIndex(null)", "key", () -> series.ceilingIndex(key));
        final S empty = provider().emptyInstance();
        assertNullRefused("ceilingIndex(null) on an empty series", "key", () -> empty.ceilingIndex(key));
    }

    /// Tests that `ceilingIndex` refuses a key that cannot be compared with the series' keys.
    @Test
    @DisplayName("ceilingIndex(K) throws ClassCastException for a key that cannot be compared")
    default void ceilingIndexRefusesIncomparableKey() {
        final S series = createSeries(layout());
        assertThatThrownBy(() -> withAnyKey(series).ceilingIndex(new Object())).isInstanceOf(ClassCastException.class);
    }
}
