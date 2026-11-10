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
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for the positional methods of a [ConcurrentSeries] under contention (concurrent-series.md section 7.1):
/// each reads the series at one moment, so that it returns a point the series held, or throws
/// [IndexOutOfBoundsException] if the index is no longer in range; while every write is an append, a point's index
/// never changes; and a reader that sees a point sees its value.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentPositionalReadContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of keys the concurrent positional check writes in the middle of the series.
    int POSITIONAL_KEYS = 200;

    /// Tests that on a series only appended to, by one writer in the series' order, readers reading at an index
    /// below a size they saw never get an exception, and always get the key and value appended at that index.
    @ConcurrencyTest
    @DisplayName("positional reads on a series only appended to never fail, and keep their indexes")
    default void positionalReadsWhileAppendingInConcurrentSeries() {
        final int points = RUN_CALLS * 4;
        final List<K> keys = runKeys(points);
        final List<V> values = runValues(points);
        final AtomicInteger next = new AtomicInteger();
        final S series = provider().emptyInstance();
        final var coordinator = contention();
        coordinator.add(1, points, s -> {
            final int i = next.getAndIncrement();
            s.put(keys.get(i), values.get(i));
        });
        coordinator.add(RUN_THREADS - 1, RUN_CALLS, s -> {
            final int n = s.size();
            if (n > 0) {
                final int i = randomIndex(n);
                assertThat(s.keyAt(i)).as("keyAt(%d)", i).isEqualTo(keys.get(i));
                assertThat(s.valueAt(i)).as("valueAt(%d)", i).isEqualTo(values.get(i));
                assertThat(s.entryAt(i)).as("entryAt(%d)", i).isEqualTo(SeriesLayout.entry(keys.get(i), values.get(i)));
            }
        });
        coordinator.execute(series);
        assertThat(series).hasSize(points);
    }

    /// Tests that under puts and removes in the middle of the series, made until the readers are done, `entryAt`
    /// returns a point of the series (a key of the run, with a value written at that key) or throws
    /// [IndexOutOfBoundsException] naming `index`; `floorEntry` and `offsetEntry` return such a point or `null`; and
    /// `subSeries`, with indexes from an earlier `size()`, returns a view or throws [IndexOutOfBoundsException] naming
    /// `fromIndex` or `toIndex`. Nothing else is thrown.
    @ConcurrencyTest
    @DisplayName("positional reads under writes in the middle return a point, or refuse the index")
    default void positionalReadsUnderMiddleWritesInConcurrentSeries() {
        final List<K> keys = runKeys(POSITIONAL_KEYS);
        final List<V> values = runValues(POSITIONAL_KEYS + RUN_CALLS * 8);
        final Map<K, Set<V>> written = writtenAt(keys);
        final S series = provider().emptyInstance();
        for (int i = 0; i < POSITIONAL_KEYS; i++) {
            written.get(keys.get(i)).add(values.get(i));
            if (i % 2 == 0) {
                series.put(keys.get(i), values.get(i));
            }
        }
        final AtomicInteger next = new AtomicInteger(POSITIONAL_KEYS);
        final AtomicLong reads = new AtomicLong();
        final var coordinator = contention();
        final Countdown readers = new Countdown(2L * RUN_CALLS);
        coordinator.add(2, 1, readers.until(s -> {
            final int k = randomIndex(POSITIONAL_KEYS);
            final K key = keys.get(k);
            if (randomIndex(2) == 0) {
                // A new value while they last, then the key's first value, which is recorded already.
                final int v = next.getAndIncrement();
                final V value = values.get(v < values.size() ? v : k);
                written.get(key).add(value);
                s.put(key, value);
            } else {
                s.remove(key);
            }
        }));
        coordinator.add(2, RUN_CALLS, readers.counting(s -> {
            final K probe = keys.get(randomIndex(POSITIONAL_KEYS));
            switch ((int) (reads.getAndIncrement() % 4)) {
                case 0 -> {
                    try {
                        final Map.Entry<K, V> e = s.entryAt(randomIndex(POSITIONAL_KEYS / 2));
                        assertWritten(written, e.getKey(), e.getValue(), "entryAt");
                    } catch (final RuntimeException e) {
                        assertIndexRace(e, "index");
                    }
                }
                case 1 -> {
                    final Map.Entry<K, V> e = s.floorEntry(probe);
                    if (e != null) {
                        assertWritten(written, e.getKey(), e.getValue(), "floorEntry");
                    }
                }
                case 2 -> {
                    final Map.Entry<K, V> e = s.offsetEntry(probe, 1);
                    if (e != null) {
                        assertWritten(written, e.getKey(), e.getValue(), "offsetEntry");
                    }
                }
                default -> {
                    final int n = s.size();
                    final int from = n == 0 ? 0 : randomIndex(n);
                    try {
                        assertThat(s.subSeries(from, n).size()).isNotNegative();
                    } catch (final RuntimeException e) {
                        assertIndexRace(e, "fromIndex", "toIndex");
                    }
                }
            }
        }));
        coordinator.execute(series);
    }
}
