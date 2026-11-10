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

import java.util.Iterator;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.InterfaceMethod;
import com.soliscode.test.contract.concurrentmap.ThreadSafeConcurrentMapContract;
import com.soliscode.test.contract.concurrentnavigablemap.ConcurrentNavigableMapContract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// The contracts of a [ConcurrentSeries] (concurrent-series.md section 7): [SeriesContract], soliscode-test's
/// [ConcurrentNavigableMapContract] (single-threaded) and [ThreadSafeConcurrentMapContract] (each atomic operation,
/// and the views' `removeIf`, run from several threads at once), and [SnapshotContract].
///
/// It overrides one test of [SetValueAtContract], which expects an iterator's entries to write through: a concurrent
/// series' entries are snapshots.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentSeriesContract<S extends ConcurrentSeries<K, V>, K, V> extends SeriesContract<S, K, V>,
        ConcurrentNavigableMapContract<S, K, V>,
        ThreadSafeConcurrentMapContract<S, K, V>,
        SnapshotContract<S, K, V> {

    @Override
    boolean supportsMethod(InterfaceMethod method);

    @Override
    void doesNotSupportMethod(InterfaceMethod method);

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
}
