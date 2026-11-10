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
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for `equals`, `hashCode` and `toString` of a [ConcurrentSeries] (concurrent-series.md section 7.1): each
/// is computed on one snapshot, so that a series being written to still compares, hashes and prints as some state it
/// had.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentEqualityContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of points of the concurrent equality check.
    int EQUALITY_POINTS = 32;

    /// Tests that while one writer flips the series between two states with `replaceAll`, until the readers are done,
    /// every value `x` and then every value `y`, readers always see `hashCode()` and `toString()` of one of the two
    /// states, each recorded from the series itself before the run, so that a view in another order prints as it does.
    /// `equals` is checked against both states, which takes two calls: a flip between them can make both false on a
    /// correct series, so the check counts only where the writer's version shows no flip began or ended around the
    /// calls.
    @ConcurrencyTest
    @DisplayName("equals, hashCode and toString are computed on one state")
    default void equalityOnOneStateInConcurrentSeries() {
        final List<K> keys = runKeys(EQUALITY_POINTS);
        final List<V> values = runValues(2);
        final V x = values.get(0);
        final V y = values.get(1);
        final S series = provider().emptyInstance();
        for (final K key : keys) {
            series.put(key, y);
        }
        final Map<K, V> stateB = copyOf(series);
        final int hashB = series.hashCode();
        final String stringB = series.toString();
        series.replaceAll((k, v) -> x);
        final Map<K, V> stateA = copyOf(series);
        final int hashA = series.hashCode();
        final String stringA = series.toString();
        final AtomicLong flips = new AtomicLong();
        final AtomicLong version = new AtomicLong();
        final var coordinator = contention();
        final Countdown readers = new Countdown((long) (RUN_THREADS - 1) * (RUN_CALLS / 2));
        coordinator.add(1, 1, readers.until(s -> {
            final V value = flips.getAndIncrement() % 2 == 0 ? y : x;
            version.incrementAndGet();
            s.replaceAll((k, v) -> value);
            version.incrementAndGet();
        }));
        coordinator.add(RUN_THREADS - 1, RUN_CALLS / 2, readers.counting(s -> {
            assertThat(s.hashCode()).as("hashCode").isIn(hashA, hashB);
            assertThat(s.toString()).as("toString").isIn(stringA, stringB);
            final long before = version.get();
            final boolean equal = s.equals(stateA) || s.equals(stateB);
            if (before % 2 == 0 && version.get() == before) {
                assertThat(equal).as("equals one of the states").isTrue();
            }
        }));
        coordinator.execute(series);
    }

    /// Returns a copy of a series, in its order.
    private Map<K, V> copyOf(final S series) {
        final Map<K, V> copy = new TreeMap<>(order(series));
        copy.putAll(series);
        return copy;
    }
}
