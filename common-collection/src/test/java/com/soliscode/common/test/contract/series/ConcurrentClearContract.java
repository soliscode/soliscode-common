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
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [ConcurrentSeries#clear()] (concurrent-series.md section 7.1): the points of the series, or of a
/// view, are removed in one write.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentClearContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// Tests that `clear` of a view removes its points and no other.
    @Test
    @DisplayName("clear() of a view removes its points only")
    default void clearOfViewRemovesItsPointsInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        series.subMap(layout.keyAt(2), true, layout.keyAt(5), true).clear();
        final List<Map.Entry<K, V>> expected = new ArrayList<>(layout.points());
        expected.subList(2, 6).clear();
        assertThat(pointsOf(series)).isEqualTo(expected);
    }

    /// Tests that while one thread `putAll`s blocks of [#BLOCK] new keys, another puts two blocks of its own and
    /// clears the series, so that each `clear` has points to remove, and another clears a view of one whole block, a
    /// reader reads the size and the size of snapshots until they are done: every size is a multiple of the block,
    /// so no reader saw part of a clear.
    @ConcurrencyTest
    @DisplayName("clear() of the series and of a view is seen whole by readers")
    default void clearSeenWholeInConcurrentSeries() {
        final int blocks = RUN_CALLS / 2;
        final List<K> keys = runKeys(BLOCK * (blocks + 2));
        final List<V> values = runValues(1);
        final AtomicInteger nextBlock = new AtomicInteger();
        final S series = provider().emptyInstance();
        final var coordinator = contention();
        final int clears = RUN_CALLS / 8;
        final Countdown writers = new Countdown((long) blocks + clears + RUN_CALLS);
        coordinator.add(1, blocks,
                writers.counting(s -> s.putAll(blockOf(keys, nextBlock.getAndIncrement(), values.get(0)))));
        coordinator.add(1, clears, writers.counting(s -> {
            s.putAll(blockOf(keys, blocks, values.get(0)));
            s.putAll(blockOf(keys, blocks + 1, values.get(0)));
            s.clear();
        }));
        coordinator.add(1, RUN_CALLS, writers.counting(s -> {
            final int b = randomIndex(Math.max(1, Math.min(blocks, nextBlock.get())));
            s.subMap(keys.get(b * BLOCK), true, keys.get(b * BLOCK + BLOCK - 1), true).clear();
        }));
        coordinator.add(1, 1, writers.until(s -> {
            assertThat(s.size() % BLOCK).as("size modulo the block").isZero();
            assertThat(s.snapshot().size() % BLOCK).as("a snapshot's size modulo the block").isZero();
        }));
        coordinator.execute(series);
    }
}
