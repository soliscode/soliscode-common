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

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.common.collection.series.Series;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/// Contract for [ConcurrentSeries#replaceAll(java.util.function.BiFunction)] (concurrent-series.md section 7.1):
/// every value is computed first, calling the function once per point under the write lock, and then every value is
/// replaced in one write; if the function throws or returns `null`, nothing is replaced; a function that writes to
/// the series throws [IllegalStateException].
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentReplaceAllContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of points of the concurrent `replaceAll` check.
    int REPLACE_ALL_POINTS = 32;

    /// Tests that a function that throws at the last point, or returns `null` at a middle one, leaves every value
    /// as it was, and that the `null` is refused with [NullPointerException] naming `value`.
    @Test
    @DisplayName("replaceAll(BiFunction) replaces nothing if its function throws or returns null")
    default void replaceAllFailureLeavesValuesInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final K last = layout.keyAt(layout.size() - 1);
        final K middle = layout.keyAt(layout.size() / 2);
        final RuntimeException boom = new IllegalArgumentException("thrown by the function");
        assertThat(catchThrowable(() -> series.replaceAll((k, v) -> {
            if (k.equals(last)) {
                throw boom;
            }
            return other;
        }))).isSameAs(boom);
        assertThat(pointsOf(series)).as("after a function that throws").isEqualTo(layout.points());
        assertNullRefused("replaceAll with a function that returns null", "value",
                () -> series.replaceAll((k, v) -> k.equals(middle) ? null : other));
        assertThat(pointsOf(series)).as("after a function that returns null").isEqualTo(layout.points());
    }

    /// Tests that the function is called once per point, and each value replaced with its result.
    @Test
    @DisplayName("replaceAll(BiFunction) calls its function once per point")
    default void replaceAllCallsFunctionOncePerPointInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Map<K, AtomicInteger> calls = new ConcurrentHashMap<>();
        series.replaceAll((k, v) -> {
            calls.computeIfAbsent(k, x -> new AtomicInteger()).incrementAndGet();
            return other;
        });
        assertThat(calls).hasSize(layout.size());
        calls.forEach((k, c) -> assertThat(c.get()).as("the calls for %s", k).isOne());
        assertThat(new HashSet<>(series.values())).containsExactly(other);
    }

    /// Tests that a function that writes to the series makes `replaceAll` throw [IllegalStateException], and
    /// changes nothing.
    @Test
    @DisplayName("replaceAll(BiFunction) refuses a write from its function")
    default void replaceAllFunctionWriteRefusedInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final K gap = layout.gaps().getLast();
        assertThat(catchThrowable(() -> series.replaceAll((k, v) -> {
            series.put(gap, v);
            return v;
        }))).isInstanceOf(IllegalStateException.class);
        assertThat(pointsOf(series)).isEqualTo(layout.points());
    }

    /// Tests that `replaceAll` on a view replaces the view's points only.
    @Test
    @DisplayName("replaceAll(BiFunction) on a view replaces its points only")
    default void replaceAllOnViewReplacesItsPointsInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final int mid = layout.size() / 2;
        final Series<K, V> view = series.headMap(layout.keyAt(mid), false);
        view.replaceAll((k, v) -> other);
        for (int i = 0; i < layout.size(); i++) {
            assertThat(series.valueAt(i)).as("the value at %d", i).isEqualTo(i < mid ? other : layout.valueAt(i));
        }
    }

    /// Tests that writers replacing every value with one value unique to the call, while readers take snapshots,
    /// are seen whole: every snapshot holds one value only.
    @ConcurrencyTest
    @DisplayName("replaceAll(BiFunction) is seen whole by readers")
    default void replaceAllSeenWholeInConcurrentSeries() {
        final List<K> keys = runKeys(REPLACE_ALL_POINTS);
        final List<V> values = runValues(RUN_CALLS + 1);
        final S series = provider().emptyInstance();
        for (final K key : keys) {
            series.put(key, values.get(0));
        }
        final AtomicInteger next = new AtomicInteger(1);
        final var coordinator = contention();
        coordinator.add(2, RUN_CALLS / 2, s -> {
            final V value = values.get(next.getAndIncrement());
            s.replaceAll((k, v) -> value);
        });
        coordinator.add(2, RUN_CALLS,
                s -> assertThat(new HashSet<>(s.snapshot().values())).as("a snapshot's values").hasSize(1));
        coordinator.execute(series);
    }
}
