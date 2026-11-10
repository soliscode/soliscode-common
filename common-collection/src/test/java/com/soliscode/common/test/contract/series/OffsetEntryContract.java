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

/// Contract for [offsetEntry(Object, int)][Series#offsetEntry(Object, int)]: the point at the index
/// [Series#offsetIndex(Object, int)] finds, as an immutable snapshot, or `null` where that index is `-1`. It is
/// checked on every point's key and every key before, between and after the points, for every offset from
/// `-(size() + 1)` to `size() + 1`. A key that cannot be compared is refused with [ClassCastException], and a null key
/// with [NullPointerException] naming `key`.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface OffsetEntryContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `offsetEntry` gives the point at the expected index for each key and offset, or `null`.
    @Test
    @DisplayName("offsetEntry(K, int) returns the point offset points on from the key, or null")
    default void offsetEntryReturnsExpectedPoint() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (final K key : layout.probeKeys()) {
                for (int offset = -layout.size() - 1; offset <= layout.size() + 1; offset++) {
                    final int index = layout.offsetIndex(key, offset);
                    final Map.Entry<K, V> expected = index < 0 ? null : layout.points().get(index);
                    assertThat(series.offsetEntry(key, offset)).as("offsetEntry(%s, %d)", key, offset)
                            .isEqualTo(expected);
                }
            }
        }
    }

    /// Tests that the point `offsetEntry` returns is an immutable snapshot.
    @Test
    @DisplayName("offsetEntry(K, int) returns an immutable snapshot")
    default void offsetEntryReturnsImmutableSnapshot() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Map.Entry<K, V> entry = series.offsetEntry(layout.keyAt(0), 1);
        assertThat(entry).isEqualTo(layout.points().get(1));
        assertThatThrownBy(() -> entry.setValue(other)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(series.valueAt(1)).isEqualTo(layout.valueAt(1));
    }

    /// Tests that `offsetEntry` on an empty series returns `null` for any key and offset.
    @Test
    @DisplayName("offsetEntry(K, int) on an empty series returns null")
    default void offsetEntryOnEmptySeries() {
        final SeriesLayout<K, V> layout = layout();
        final S empty = provider().emptyInstance();
        for (final K key : layout.probeKeys()) {
            for (final int offset : new int[] {-1, 0, 1}) {
                assertThat(empty.offsetEntry(key, offset)).as("offsetEntry(%s, %d)", key, offset).isNull();
            }
        }
    }

    /// Tests that `offsetEntry` refuses a null key, naming `key`, on a series with points and on an empty one.
    @Test
    @DisplayName("offsetEntry(K, int) throws NullPointerException naming a null key")
    default void offsetEntryRefusesNullKey() {
        final K key = null;
        final S series = createSeries(layout());
        assertNullRefused("offsetEntry(null)", "key", () -> series.offsetEntry(key, 1));
        final S empty = provider().emptyInstance();
        assertNullRefused("offsetEntry(null) on an empty series", "key", () -> empty.offsetEntry(key, 1));
    }

    /// Tests that `offsetEntry` refuses a key that cannot be compared with the series' keys.
    @Test
    @DisplayName("offsetEntry(K, int) throws ClassCastException for a key that cannot be compared")
    default void offsetEntryRefusesIncomparableKey() {
        final S series = createSeries(layout());
        assertThatThrownBy(() -> withAnyKey(series).offsetEntry(new Object(), 1))
                .isInstanceOf(ClassCastException.class);
    }
}
