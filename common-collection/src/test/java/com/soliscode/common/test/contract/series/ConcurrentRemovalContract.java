/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.series;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [ConcurrentSeries]' `pollFirstEntry`, `pollLastEntry` and `removeAt` (concurrent-series.md section
/// 7.1): each removes a point at one moment, so that threads removing at once remove every point exactly once.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentRemovalContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// Tests that threads polling the first and last points and removing by index, all on the same kind of removal
    /// at about the same time (the kind and the end chosen from a shared counter), remove every point exactly once,
    /// with the value it had. `removeAt` may throw [IndexOutOfBoundsException] naming `index` when another thread
    /// removed the point it saw last.
    @ConcurrencyTest
    @DisplayName("pollFirstEntry, pollLastEntry and removeAt remove each point exactly once")
    default void removalTakesEachPointOnceInConcurrentSeries() {
        final int points = RUN_CALLS * 2;
        final List<K> keys = runKeys(points);
        final List<V> values = runValues(points);
        final S series = provider().emptyInstance();
        for (int i = 0; i < points; i++) {
            series.put(keys.get(i), values.get(i));
        }
        final AtomicLong counter = new AtomicLong();
        final Queue<Map.Entry<K, V>> removed = new ConcurrentLinkedQueue<>();
        final var coordinator = contention();
        coordinator.add(RUN_THREADS, RUN_CALLS, s -> {
            final long group = counter.getAndIncrement() / RUN_THREADS;
            final Map.@Nullable Entry<K, V> e = switch ((int) (group % 3)) {
                case 0 -> s.pollFirstEntry();
                case 1 -> s.pollLastEntry();
                default -> removeAtEnd(s, group / 3 % 2 == 0);
            };
            if (e != null) {
                removed.add(SeriesLayout.entry(e.getKey(), e.getValue()));
            }
        });
        coordinator.execute(series);
        for (Map.Entry<K, V> e = series.pollFirstEntry(); e != null; e = series.pollFirstEntry()) {
            removed.add(SeriesLayout.entry(e.getKey(), e.getValue()));
        }
        final List<Map.Entry<K, V>> expected = new ArrayList<>();
        for (int i = 0; i < points; i++) {
            expected.add(SeriesLayout.entry(keys.get(i), values.get(i)));
        }
        assertThat(new ArrayList<>(removed)).as("the points removed").doesNotHaveDuplicates()
                .containsExactlyInAnyOrderElementsOf(expected);
    }

    /// Removes the first or the last point by index, or returns `null` if the series is empty or the index is gone.
    private Map.@Nullable Entry<K, V> removeAtEnd(final S series, final boolean first) {
        final int size = series.size();
        if (size == 0) {
            return null;
        }
        try {
            return series.removeAt(first ? 0 : size - 1);
        } catch (final RuntimeException e) {
            assertIndexRace(e, "index");
            return null;
        }
    }
}
