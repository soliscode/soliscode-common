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

import com.soliscode.common.collection.series.Series;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [setValueAt(int, Object)][Series#setValueAt(int, Object)]: it replaces the value of the point at
/// an index and returns the old one, as [List#set(int, Object)] does, and changes no key and not the size. It is not
/// a structural change: an iterator made before it goes on, and the entries that iterator returned still write
/// through. A null value is refused with [NullPointerException] naming `value`, and an index outside `[0, size())`
/// with [IndexOutOfBoundsException] naming `index`; either leaves the series as it was.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface SetValueAtContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `setValueAt` replaces the value at each index and returns the old one, leaving the other points.
    @Test
    @DisplayName("setValueAt(int, V) replaces the value at the index and returns the old one")
    default void setValueAtReplacesValue() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final V other = otherValue(layout);
            for (int i = 0; i < layout.size(); i++) {
                final S series = createSeries(layout);
                assertThat(series.setValueAt(i, other)).as("setValueAt(%d) of %d", i, layout.size())
                        .isEqualTo(layout.valueAt(i));
                final List<Map.Entry<K, V>> expected = new ArrayList<>(layout.points());
                expected.set(i, SeriesLayout.entry(layout.keyAt(i), other));
                assertThat(pointsOf(series)).as("after setValueAt(%d)", i).isEqualTo(expected);
                assertThat(series.valueAt(i)).isEqualTo(other);
                assertThat(series.get(layout.keyAt(i))).isEqualTo(other);
            }
        }
    }

    /// Tests that `setValueAt` is not a structural change: an iterator over the entries made before it goes on
    /// without [java.util.ConcurrentModificationException] and sees the new value at an index it has not reached,
    /// and an entry it returned before still takes `setValue`, writing through.
    @Test
    @DisplayName("setValueAt(int, V) leaves an iterator and its entries valid")
    default void setValueAtLeavesIteratorValid() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Iterator<Map.Entry<K, V>> iterator = series.entrySet().iterator();
        final Map.Entry<K, V> first = iterator.next();
        assertThat(first.getKey()).isEqualTo(layout.keyAt(0));
        series.setValueAt(1, other);
        final Map.Entry<K, V> second = iterator.next();
        assertThat(second.getKey()).isEqualTo(layout.keyAt(1));
        assertThat(second.getValue()).isEqualTo(other);
        assertThat(first.setValue(other)).isEqualTo(layout.valueAt(0));
        assertThat(series.valueAt(0)).isEqualTo(other);
        int rest = 0;
        while (iterator.hasNext()) {
            iterator.next();
            rest++;
        }
        assertThat(rest).isEqualTo(layout.size() - 2);
    }

    /// Tests that `setValueAt` refuses the indexes outside `[0, size())`, and any index of an empty series, and
    /// changes nothing.
    @Test
    @DisplayName("setValueAt(int, V) throws IndexOutOfBoundsException naming index outside [0, size())")
    default void setValueAtRefusesIndexOutOfRange() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            final V other = otherValue(layout);
            assertIndexRefused(layout.size(), i -> series.setValueAt(i, other));
            assertThat(pointsOf(series)).isEqualTo(layout.points());
        }
        final S empty = provider().emptyInstance();
        final V other = otherValue(layout());
        assertIndexRefused(0, i -> empty.setValueAt(i, other));
        assertThat(empty).isEmpty();
    }

    /// Tests that `setValueAt` refuses a null value, naming `value`, and leaves the point as it was.
    @Test
    @DisplayName("setValueAt(int, V) throws NullPointerException naming a null value")
    default void setValueAtRefusesNullValue() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V value = null;
        assertNullRefused("setValueAt(0, null)", "value", () -> series.setValueAt(0, value));
        assertThat(pointsOf(series)).isEqualTo(layout.points());
    }
}
