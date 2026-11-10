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

/// Contract for [offsetIndex(Object, int)][Series#offsetIndex(Object, int)]: the index `offset` points on from a
/// key's position. On a key in the series that is its index plus `offset`; on a key not in it, a positive `offset`
/// counts from the ceiling (offset 1 is [Series#ceilingIndex(Object)]) and a negative one from the floor (offset
/// -1 is [Series#floorIndex(Object)]), and an offset of 0 gives `-1`. Any index outside `[0, size())` is `-1`. It
/// is checked on every point's key and every key before, between and after the points, on a series of one point
/// and one of [#defaultSize()] points, for every offset from
/// `-(size() + 1)` to `size() + 1`, and at the extreme offsets. A key that cannot be compared is refused with
/// [ClassCastException], and a null key with [NullPointerException] naming `key`.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface OffsetIndexContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `offsetIndex` gives the expected index for each key and offset.
    @Test
    @DisplayName("offsetIndex(K, int) returns the index offset points on from the key, or -1")
    default void offsetIndexReturnsExpectedIndex() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (final K key : layout.probeKeys()) {
                for (int offset = -layout.size() - 1; offset <= layout.size() + 1; offset++) {
                    assertThat(series.offsetIndex(key, offset)).as("offsetIndex(%s, %d)", key, offset)
                            .isEqualTo(layout.offsetIndex(key, offset));
                }
                for (final int offset : new int[] {Integer.MIN_VALUE, Integer.MAX_VALUE}) {
                    assertThat(series.offsetIndex(key, offset)).as("offsetIndex(%s, %d)", key, offset).isEqualTo(-1);
                }
            }
        }
    }

    /// Tests that `offsetIndex` on an empty series returns `-1` for any key and offset.
    @Test
    @DisplayName("offsetIndex(K, int) on an empty series returns -1")
    default void offsetIndexOnEmptySeries() {
        final SeriesLayout<K, V> layout = layout();
        final S empty = provider().emptyInstance();
        for (final K key : layout.probeKeys()) {
            for (final int offset : new int[] {-1, 0, 1}) {
                assertThat(empty.offsetIndex(key, offset)).as("offsetIndex(%s, %d)", key, offset).isEqualTo(-1);
            }
        }
    }

    /// Tests that `offsetIndex` refuses a null key, naming `key`, on a series with points and on an empty one.
    @Test
    @DisplayName("offsetIndex(K, int) throws NullPointerException naming a null key")
    default void offsetIndexRefusesNullKey() {
        final K key = null;
        final S series = createSeries(layout());
        assertNullRefused("offsetIndex(null)", "key", () -> series.offsetIndex(key, 1));
        final S empty = provider().emptyInstance();
        assertNullRefused("offsetIndex(null) on an empty series", "key", () -> empty.offsetIndex(key, 1));
    }

    /// Tests that `offsetIndex` refuses a key that cannot be compared with the series' keys.
    @Test
    @DisplayName("offsetIndex(K, int) throws ClassCastException for a key that cannot be compared")
    default void offsetIndexRefusesIncomparableKey() {
        final S series = createSeries(layout());
        assertThatThrownBy(() -> withAnyKey(series).offsetIndex(new Object(), 1))
                .isInstanceOf(ClassCastException.class);
    }
}
