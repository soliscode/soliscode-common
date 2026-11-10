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

/// Contract for [valueAsOf(Object)][Series#valueAsOf(Object)]: the value of the point at the greatest key less than
/// or equal to the given key, or `null` if the series is empty or the key is before its first key. It is checked on
/// every point's key and every key before, between and after the points. A key that cannot be compared with the
/// keys is refused with [ClassCastException], and a null key with [NullPointerException] naming `key`.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ValueAsOfContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `valueAsOf` gives the value at the floor of each key, and `null` before the first point.
    @Test
    @DisplayName("valueAsOf(K) returns the value at the greatest key at or before the key, or null")
    default void valueAsOfReturnsValueAtFloor() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (final K key : layout.probeKeys()) {
                final int floor = layout.floorIndex(key);
                final V expected = floor < 0 ? null : layout.valueAt(floor);
                assertThat(series.valueAsOf(key)).as("valueAsOf(%s)", key).isEqualTo(expected);
            }
        }
    }

    /// Tests that `valueAsOf` on an empty series returns `null` for any key.
    @Test
    @DisplayName("valueAsOf(K) on an empty series returns null")
    default void valueAsOfOnEmptySeries() {
        final SeriesLayout<K, V> layout = layout();
        final S empty = provider().emptyInstance();
        for (final K key : layout.probeKeys()) {
            assertThat(empty.valueAsOf(key)).as("valueAsOf(%s)", key).isNull();
        }
    }

    /// Tests that `valueAsOf` refuses a null key, naming `key`, on a series with points and on an empty one.
    @Test
    @DisplayName("valueAsOf(K) throws NullPointerException naming a null key")
    default void valueAsOfRefusesNullKey() {
        final K key = null;
        final S series = createSeries(layout());
        assertNullRefused("valueAsOf(null)", "key", () -> series.valueAsOf(key));
        final S empty = provider().emptyInstance();
        assertNullRefused("valueAsOf(null) on an empty series", "key", () -> empty.valueAsOf(key));
    }

    /// Tests that `valueAsOf` refuses a key that cannot be compared with the series' keys.
    @Test
    @DisplayName("valueAsOf(K) throws ClassCastException for a key that cannot be compared")
    default void valueAsOfRefusesIncomparableKey() {
        final S series = createSeries(layout());
        assertThatThrownBy(() -> withAnyKey(series).valueAsOf(new Object())).isInstanceOf(ClassCastException.class);
    }
}
