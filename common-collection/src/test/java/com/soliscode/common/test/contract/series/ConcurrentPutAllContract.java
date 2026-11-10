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

import java.util.AbstractMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.common.collection.series.Series;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/// Contract for [ConcurrentSeries#putAll(Map)] (concurrent-series.md section 7.1): every point is added in one
/// write, or, if one is refused, none; and the entries of the argument are read before the series' lock is taken.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentPutAllContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// Tests that a map holding a null value, after keys the series would accept, is refused with
    /// [NullPointerException] naming `map`, and that nothing is added.
    @Test
    @DisplayName("putAll(Map) with a null value adds nothing")
    default void putAllWithNullAddsNothingInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Map<K, V> map = new LinkedHashMap<>();
        map.put(layout.gaps().get(0), other);
        map.put(layout.gaps().get(1), other);
        map.put(layout.gaps().get(2), null);
        assertNullRefused("putAll with a null value", "map", () -> series.putAll(map));
        assertThat(pointsOf(series)).isEqualTo(layout.points());
    }

    /// Tests that `putAll` into a key-range view of a map with keys inside it and one outside throws
    /// [IllegalArgumentException], and that nothing is added.
    @Test
    @DisplayName("putAll(Map) into a view with a key out of its range adds nothing")
    default void putAllOutOfRangeAddsNothingInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final int mid = layout.size() / 2;
        final Series<K, V> view = series.headMap(layout.keyAt(mid), true);
        final Map<K, V> map = new LinkedHashMap<>();
        map.put(layout.gaps().get(0), other);
        map.put(layout.gaps().get(mid), other);
        map.put(layout.gaps().getLast(), other);
        assertThat(catchThrowable(() -> view.putAll(map))).isInstanceOf(IllegalArgumentException.class);
        assertThat(pointsOf(series)).isEqualTo(layout.points());
    }

    /// Tests that `putAll` of a map holding a key that cannot be compared throws [ClassCastException], and that
    /// nothing is added.
    @Test
    @DisplayName("putAll(Map) with a key that cannot be compared adds nothing")
    default void putAllIncomparableAddsNothingInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Map<Object, V> map = new LinkedHashMap<>();
        map.put(layout.gaps().get(0), other);
        map.put(new Object(), other);
        assertThat(catchThrowable(() -> withAnyKey(series).putAll(map))).isInstanceOf(ClassCastException.class);
        assertThat(pointsOf(series)).isEqualTo(layout.points());
    }

    /// Tests that `putAll` reads its argument holding no lock of the series: the argument's `entrySet()` starts a
    /// thread that writes to the series and waits for it, with a limit, so that a `putAll` that held the lock while
    /// reading would make the wait time out.
    @Test
    @Timeout(20)
    @DisplayName("putAll(Map) reads its argument holding no lock of the series")
    default void putAllReadsArgumentWithoutLockInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final K byOther = layout.gaps().get(0);
        final K byPutAll = layout.gaps().getLast();
        final AtomicBoolean written = new AtomicBoolean();
        final Map<K, V> argument = new AbstractMap<>() {
            @Override
            public Set<Map.Entry<K, V>> entrySet() {
                final CountDownLatch done = new CountDownLatch(1);
                final Thread thread = new Thread(() -> {
                    series.put(byOther, other);
                    done.countDown();
                }, "putAll-argument-writer");
                thread.setDaemon(true);
                thread.start();
                try {
                    written.set(done.await(5, TimeUnit.SECONDS));
                } catch (final InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return Map.of(byPutAll, other).entrySet();
            }
        };
        series.putAll(argument);
        assertThat(written).as("the other thread's write finished while putAll read its argument").isTrue();
        assertThat(series).containsEntry(byOther, other).containsEntry(byPutAll, other)
                .hasSize(layout.size() + 2);
    }

    /// Tests that writers `putAll` blocks of [#BLOCK] new keys while readers read the size, and the size of
    /// snapshots, until the writers are done: every size a reader sees is a multiple of the block, so no reader saw
    /// part of a block.
    @ConcurrencyTest
    @DisplayName("putAll(Map) is seen whole by readers")
    default void putAllBlocksSeenWholeInConcurrentSeries() {
        final int blocks = RUN_CALLS / 4;
        final List<K> keys = runKeys(BLOCK * blocks * 2);
        final List<V> values = runValues(1);
        final AtomicInteger nextBlock = new AtomicInteger();
        final S series = provider().emptyInstance();
        final var coordinator = contention();
        final Countdown writers = new Countdown(2L * blocks);
        coordinator.add(2, blocks,
                writers.counting(s -> s.putAll(blockOf(keys, nextBlock.getAndIncrement(), values.get(0)))));
        coordinator.add(1, 1, writers.until(s -> {
            assertThat(s.size() % BLOCK).as("size modulo the block").isZero();
        }));
        coordinator.add(1, 1, writers.until(s -> {
            assertThat(s.snapshot().size() % BLOCK).as("a snapshot's size modulo the block").isZero();
        }));
        coordinator.execute(series);
        assertThat(series).hasSize(BLOCK * 2 * blocks);
    }
}
