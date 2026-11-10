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
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.common.collection.series.Series;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [ConcurrentSeries#setValueAt(int, Object)] (concurrent-series.md section 7.1): the value at the
/// index is replaced at one moment; iterators already made go on without an exception, and do not see the new value
/// through their entries, which are snapshots.
///
/// It overrides one test of [SetValueAtContract], which expects an iterator's entries to write through.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentSetValueAtContract<S extends ConcurrentSeries<K, V>, K, V>
        extends SetValueAtContract<S, K, V>, ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of indices the concurrent `setValueAt` writers contend on.
    int SET_VALUE_AT_HOT_INDICES = 4;

    /// The number of threads that write in the concurrent `setValueAt` check.
    int SET_VALUE_AT_WRITERS = 3;

    /// Tests that `setValueAt` leaves an iterator made before it valid: it goes on without an exception and returns
    /// every point once, and its entries are snapshots, whose `setValue` throws [UnsupportedOperationException]
    /// (concurrent-series.md section 2).
    @Test
    @DisplayName("setValueAt(int, V) leaves an iterator valid, and its entries are snapshots")
    @Override
    default void setValueAtLeavesIteratorValid() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Iterator<Map.Entry<K, V>> iterator = series.entrySet().iterator();
        final Map.Entry<K, V> first = iterator.next();
        assertThat(first.getKey()).isEqualTo(layout.keyAt(0));
        series.setValueAt(1, other);
        assertThat(series.valueAt(1)).isEqualTo(other);
        int rest = 0;
        while (iterator.hasNext()) {
            assertThat(iterator.next().getKey()).isEqualTo(layout.keyAt(1 + rest));
            rest++;
        }
        assertThat(rest).isEqualTo(layout.size() - 1);
        assertThatThrownBy(() -> first.setValue(other)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(series.valueAt(0)).isEqualTo(layout.valueAt(0));
    }

    /// Tests that writers calling `setValueAt` on a few hot indices at once, each with a value unique to the call,
    /// lose and double no update, and write the index they name: readers see in every snapshot, at each index, the
    /// point's first value or one written there; and at the end the old values the calls returned have no
    /// duplicate, and with the final values they are exactly the first values and the values written.
    @ConcurrencyTest
    @DisplayName("setValueAt(int, V) loses no update, and writes the index it names")
    default void setValueAtLosesNoUpdateInConcurrentSeries() {
        final int calls = RUN_CALLS * SET_VALUE_AT_WRITERS;
        final List<K> keys = runKeys(SET_VALUE_AT_HOT_INDICES);
        final List<V> values = runValues(SET_VALUE_AT_HOT_INDICES + calls);
        final S series = provider().emptyInstance();
        final Map<K, Set<V>> written = writtenAt(keys);
        for (int i = 0; i < SET_VALUE_AT_HOT_INDICES; i++) {
            series.put(keys.get(i), values.get(i));
            written.get(keys.get(i)).add(values.get(i));
        }
        final AtomicLong counter = new AtomicLong();
        final Queue<V> returned = new ConcurrentLinkedQueue<>();
        final Queue<V> made = new ConcurrentLinkedQueue<>();
        final var coordinator = contention();
        coordinator.add(SET_VALUE_AT_WRITERS, RUN_CALLS, s -> {
            final int n = (int) counter.getAndIncrement();
            final int index = n / SET_VALUE_AT_WRITERS % SET_VALUE_AT_HOT_INDICES;
            final V value = values.get(SET_VALUE_AT_HOT_INDICES + n);
            written.get(keys.get(index)).add(value);
            made.add(value);
            returned.add(s.setValueAt(index, value));
        });
        coordinator.add(1, RUN_CALLS, s -> {
            final Series<K, V> snapshot = s.snapshot();
            for (int i = 0; i < SET_VALUE_AT_HOT_INDICES; i++) {
                assertWritten(written, snapshot.keyAt(i), snapshot.valueAt(i), "the snapshot at " + i);
                assertThat(snapshot.keyAt(i)).as("the key at %d", i).isEqualTo(keys.get(i));
            }
        });
        coordinator.execute(series);
        final List<V> olds = new ArrayList<>(returned);
        assertThat(olds).as("the old values setValueAt returned").doesNotHaveDuplicates();
        final List<V> accounted = new ArrayList<>(olds);
        accounted.addAll(series.values());
        final List<V> expected = new ArrayList<>(values.subList(0, SET_VALUE_AT_HOT_INDICES));
        expected.addAll(made);
        assertThat(accounted).as("the old values and the final ones").containsExactlyInAnyOrderElementsOf(expected);
    }
}
