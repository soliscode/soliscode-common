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
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/// Contract for [ConcurrentSeries]' `computeIfAbsent`, `computeIfPresent`, `compute` and `merge` (concurrent-series.md
/// section 7.1): beyond `ConcurrentMap`, whose contracts soliscode-test checks, each runs its function at most once,
/// under the write lock; a function that writes to the series throws [IllegalStateException] and changes nothing; a
/// function may read the series, and sees it as it was before the call; and a function that throws leaves the series
/// unchanged.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentComputeContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of keys the concurrent `compute` check contends on.
    int COMPUTE_HOT_KEYS = 4;

    /// Tests that a function of each of the four that writes to the series, or to a view of it, makes the call throw
    /// [IllegalStateException], and changes nothing.
    @Test
    @DisplayName("compute, computeIfPresent, computeIfAbsent and merge refuse a write from their function")
    default void computeFunctionWriteRefusedInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final K present = layout.keyAt(0);
        final K gap = layout.gaps().getLast();
        final K last = layout.keyAt(layout.size() - 1);
        assertWriteRefused(series, layout, "compute", s -> s.compute(present, (k, v) -> s.put(gap, other)));
        assertWriteRefused(series, layout, "computeIfPresent", s -> s.computeIfPresent(present, (k, v) -> {
            s.remove(last);
            return other;
        }));
        assertWriteRefused(series, layout, "computeIfAbsent", s -> s.computeIfAbsent(gap, k -> {
            s.tailMap(present, true).remove(last);
            return other;
        }));
        assertWriteRefused(series, layout, "merge", s -> s.merge(present, other, (a, b) -> {
            s.headMap(last, true).put(layout.gaps().get(1), other);
            return b;
        }));
    }

    /// Asserts that a call whose function writes to the series throws [IllegalStateException], and leaves the
    /// series as the layout made it.
    private void assertWriteRefused(final S series, final SeriesLayout<K, V> layout, final String description,
                                    final Consumer<S> call) {
        final Throwable thrown = catchThrowable(() -> call.accept(series));
        assertThat(thrown).as("%s with a function that writes", description)
                .isInstanceOf(IllegalStateException.class);
        assertThat(pointsOf(series)).as("the series after %s", description).isEqualTo(layout.points());
    }

    /// Tests that a function of each of the four may read the series, without an exception or a deadlock, and sees
    /// it as it was before the call.
    @Test
    @DisplayName("compute, computeIfPresent, computeIfAbsent and merge let their function read the series as it was")
    default void computeFunctionReadsSeriesAsBeforeInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final K present = layout.keyAt(0);
        final V presentValue = layout.valueAt(0);
        final K gap = layout.gaps().getLast();
        final int n = layout.size();
        final Queue<Object> seen = new ConcurrentLinkedQueue<>();
        series.compute(gap, (k, v) -> {
            seen.add(series.size());
            seen.add(series.containsKey(gap));
            return other;
        });
        assertThat(seen).as("compute's function").containsExactly(n, false);
        series.remove(gap);
        seen.clear();
        series.computeIfAbsent(gap, k -> {
            seen.add(series.size());
            return null;
        });
        assertThat(seen).as("computeIfAbsent's function").containsExactly(n);
        seen.clear();
        series.computeIfPresent(present, (k, v) -> {
            seen.add(series.get(present));
            return v;
        });
        assertThat(seen).as("computeIfPresent's function").containsExactly(presentValue);
        seen.clear();
        series.merge(present, other, (a, b) -> {
            seen.add(series.get(present));
            return a;
        });
        assertThat(seen).as("merge's function").containsExactly(presentValue);
        assertThat(pointsOf(series)).isEqualTo(layout.points());
    }

    /// Tests that a function of each of the four that throws leaves the series unchanged, and that its exception
    /// reaches the caller.
    @Test
    @DisplayName("compute, computeIfPresent, computeIfAbsent and merge change nothing if their function throws")
    default void computeFunctionThrowsLeavesSeriesInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final K present = layout.keyAt(0);
        final K gap = layout.gaps().getLast();
        final RuntimeException boom = new IllegalArgumentException("thrown by the function");
        assertThat(catchThrowable(() -> series.compute(present, (k, v) -> {
            throw boom;
        }))).as("compute").isSameAs(boom);
        assertThat(catchThrowable(() -> series.computeIfPresent(present, (k, v) -> {
            throw boom;
        }))).as("computeIfPresent").isSameAs(boom);
        assertThat(catchThrowable(() -> series.computeIfAbsent(gap, k -> {
            throw boom;
        }))).as("computeIfAbsent").isSameAs(boom);
        assertThat(catchThrowable(() -> series.merge(present, other, (a, b) -> {
            throw boom;
        }))).as("merge").isSameAs(boom);
        assertThat(pointsOf(series)).isEqualTo(layout.points());
    }

    /// Tests that each call runs its function once where its Javadoc says it is called, and not at all where it is
    /// not: `computeIfAbsent`'s not on a present key, `computeIfPresent`'s not on an absent one, `merge`'s not on an
    /// absent one.
    @Test
    @DisplayName("compute, computeIfPresent, computeIfAbsent and merge call their function at most once")
    default void computeFunctionRunsOnceInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final K present = layout.keyAt(0);
        final K gaps0 = layout.gaps().get(0);
        final K gaps1 = layout.gaps().get(1);
        final K gaps2 = layout.gaps().get(2);
        final AtomicInteger calls = new AtomicInteger();
        assertThat(series.computeIfAbsent(present, k -> counted(calls, other))).isEqualTo(layout.valueAt(0));
        assertThat(calls.getAndSet(0)).as("computeIfAbsent on a present key").isZero();
        assertThat(series.computeIfAbsent(gaps0, k -> counted(calls, other))).isEqualTo(other);
        assertThat(calls.getAndSet(0)).as("computeIfAbsent on an absent key").isOne();
        assertThat(series.computeIfPresent(gaps1, (k, v) -> counted(calls, other))).isNull();
        assertThat(calls.getAndSet(0)).as("computeIfPresent on an absent key").isZero();
        series.computeIfPresent(present, (k, v) -> counted(calls, v));
        assertThat(calls.getAndSet(0)).as("computeIfPresent on a present key").isOne();
        series.compute(present, (k, v) -> counted(calls, other));
        assertThat(calls.getAndSet(0)).as("compute on a present key").isOne();
        series.compute(gaps1, (k, v) -> counted(calls, other));
        assertThat(calls.getAndSet(0)).as("compute on an absent key").isOne();
        series.merge(gaps2, other, (a, b) -> counted(calls, b));
        assertThat(calls.getAndSet(0)).as("merge on an absent key").isZero();
        series.merge(present, other, (a, b) -> counted(calls, b));
        assertThat(calls.getAndSet(0)).as("merge on a present key").isOne();
    }

    /// Counts a call of a function, and returns its result.
    private static <T> T counted(final AtomicInteger calls, final T result) {
        calls.incrementAndGet();
        return result;
    }

    /// Tests that threads racing `computeIfAbsent` on the same fresh keys call the function exactly once per key,
    /// and that every thread gets the value that call made: `ConcurrentMap` lets the function be called more than
    /// once, `ConcurrentSeries` promises at most once.
    @ConcurrencyTest
    @DisplayName("computeIfAbsent raced on fresh keys calls its function once per key")
    default void computeIfAbsentRacedCallsFunctionOnceInConcurrentSeries() {
        final List<K> keys = runKeys(RUN_CALLS);
        final List<V> values = runValues(RUN_CALLS * RUN_THREADS);
        final S series = provider().emptyInstance();
        final AtomicLong counter = new AtomicLong();
        final Map<K, AtomicInteger> calls = new ConcurrentHashMap<>();
        final Queue<Map.Entry<K, V>> got = new ConcurrentLinkedQueue<>();
        final var coordinator = contention();
        coordinator.add(RUN_THREADS, RUN_CALLS, s -> {
            final int n = (int) counter.getAndIncrement();
            final K key = keys.get(n / RUN_THREADS);
            final V value = s.computeIfAbsent(key, k -> {
                calls.computeIfAbsent(k, x -> new AtomicInteger()).incrementAndGet();
                return values.get(n);
            });
            got.add(SeriesLayout.entry(key, value));
        });
        coordinator.execute(series);
        assertThat(calls).as("the keys whose function ran").hasSize(keys.size());
        calls.forEach((k, c) -> assertThat(c.get()).as("the calls of the function for %s", k).isOne());
        for (final Map.Entry<K, V> e : got) {
            assertThat(series.get(e.getKey())).as("the value %s got", e.getKey()).isEqualTo(e.getValue());
        }
    }

    /// Tests that `compute`, `computeIfPresent` and `merge`, called at once on a few hot keys while another thread
    /// removes and puts them back, each run their function at most once per call: a series that retried would run
    /// one more than once.
    @ConcurrencyTest
    @DisplayName("compute, computeIfPresent and merge on hot keys run their function at most once per call")
    default void computeOnHotKeysRunsFunctionOnceInConcurrentSeries() {
        final List<K> keys = runKeys(COMPUTE_HOT_KEYS);
        final List<V> values = runValues(RUN_CALLS * RUN_THREADS + COMPUTE_HOT_KEYS);
        final S series = provider().emptyInstance();
        for (int i = 0; i < COMPUTE_HOT_KEYS; i++) {
            series.put(keys.get(i), values.get(i));
        }
        final AtomicLong next = new AtomicLong(COMPUTE_HOT_KEYS);
        final var coordinator = contention();
        coordinator.add(1, RUN_CALLS, s -> {
            final AtomicInteger runs = new AtomicInteger();
            final V value = values.get((int) next.getAndIncrement());
            s.compute(keys.get(randomIndex(COMPUTE_HOT_KEYS)), (k, v) -> counted(runs, value));
            assertThat(runs.get()).as("compute's function runs").isOne();
        });
        coordinator.add(1, RUN_CALLS, s -> {
            final AtomicInteger runs = new AtomicInteger();
            final V value = values.get((int) next.getAndIncrement());
            s.computeIfPresent(keys.get(randomIndex(COMPUTE_HOT_KEYS)), (k, v) -> counted(runs, value));
            assertThat(runs.get()).as("computeIfPresent's function runs").isLessThanOrEqualTo(1);
        });
        coordinator.add(1, RUN_CALLS, s -> {
            final AtomicInteger runs = new AtomicInteger();
            final V value = values.get((int) next.getAndIncrement());
            s.merge(keys.get(randomIndex(COMPUTE_HOT_KEYS)), value, (a, b) -> counted(runs, b));
            assertThat(runs.get()).as("merge's function runs").isLessThanOrEqualTo(1);
        });
        coordinator.add(1, RUN_CALLS, s -> {
            final K key = keys.get(randomIndex(COMPUTE_HOT_KEYS));
            if (s.remove(key) == null) {
                s.putIfAbsent(key, values.get((int) next.getAndIncrement()));
            }
        });
        coordinator.execute(series);
    }
}
