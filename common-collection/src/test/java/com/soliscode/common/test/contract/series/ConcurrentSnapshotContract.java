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

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.common.collection.series.Series;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [ConcurrentSeries#snapshot()] under contention (concurrent-series.md section 7.1): [SnapshotContract]'s
/// tests, and a snapshot taken while writers run is one state of the series, consistent by position.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentSnapshotContract<S extends ConcurrentSeries<K, V>, K, V>
        extends SnapshotContract<S, K, V>, ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of keys the concurrent snapshot check writes.
    int SNAPSHOT_KEYS = 200;

    /// Tests that snapshots taken while writers put and remove keys are consistent by position: `entryAt(i)`'s key
    /// is `keyAt(i)`, `indexOfKey(keyAt(i))` is `i`, the keys increase strictly in the series' order, and every
    /// value is one written at its key.
    @ConcurrencyTest
    @DisplayName("snapshot() taken while writers run is consistent by position")
    default void snapshotConsistentByPositionInConcurrentSeries() {
        final List<K> keys = runKeys(SNAPSHOT_KEYS);
        final List<V> values = runValues(RUN_CALLS * 2);
        final Map<K, Set<V>> written = writtenAt(keys);
        final AtomicInteger next = new AtomicInteger();
        final S series = provider().emptyInstance();
        final var coordinator = contention();
        coordinator.add(2, RUN_CALLS, s -> {
            final K key = keys.get(randomIndex(SNAPSHOT_KEYS));
            if (randomIndex(2) == 0) {
                final V value = values.get(next.getAndIncrement());
                written.get(key).add(value);
                s.put(key, value);
            } else {
                s.remove(key);
            }
        });
        coordinator.add(2, RUN_CALLS / 4, s -> {
            final Series<K, V> snapshot = s.snapshot();
            final int n = snapshot.size();
            for (int i = 0; i < n; i++) {
                final K key = snapshot.keyAt(i);
                final Map.Entry<K, V> entry = snapshot.entryAt(i);
                assertThat(entry.getKey()).as("entryAt(%d)'s key", i).isEqualTo(key);
                assertThat(snapshot.indexOfKey(key)).as("indexOfKey(keyAt(%d))", i).isEqualTo(i);
                assertWritten(written, key, entry.getValue(), "the snapshot at " + i);
                if (i > 0) {
                    assertThat(order(s).compare(snapshot.keyAt(i - 1), key)).as("the keys at %d and %d", i - 1, i)
                            .isNegative();
                }
            }
        });
        coordinator.execute(series);
    }
}
