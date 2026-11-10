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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for the views of a [ConcurrentSeries] (concurrent-series.md section 7.1): the six key-range views,
/// `descendingMap` and `reversed` see every later write within their bounds, and `subSeries` takes its key bounds
/// from the series when it is made; every view is weakly consistent, and as atomic as the series.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentViewContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of keys the concurrent view checks write.
    int VIEW_KEYS = 200;

    /// The number of keys the concurrent `merge` through a view contends on.
    int VIEW_HOT_KEYS = 4;

    /// A key-range view, with a gap inside its bounds, a point inside them, and a gap outside them or `null`.
    ///
    /// @param <K> the type of keys
    /// @param <V> the type of values
    /// @param name the view, for the failure message
    /// @param view makes the view of a series
    /// @param insideGap a gap key inside the view's bounds
    /// @param insidePoint a point inside the view's bounds
    /// @param outsideGap a gap key outside the view's bounds, or `null` if it has none
    record KeyRangeCase<K, V>(String name, Function<ConcurrentSeries<K, V>, ConcurrentSeries<K, V>> view,
                              K insideGap, K insidePoint, @Nullable K outsideGap) {
    }

    /// Returns a case for each key-range view method, on the default layout: `n` points `k0`..`k(n-1)` and the gaps
    /// `g0`..`gn`, `gi` just before `ki`.
    ///
    /// @param layout the layout
    /// @return the cases
    default List<KeyRangeCase<K, V>> keyRangeCases(final SeriesLayout<K, V> layout) {
        final int n = layout.size();
        final int mid = n / 2;
        final K low = layout.keyAt(1);
        final K high = layout.keyAt(n - 2);
        final K midKey = layout.keyAt(mid);
        final List<K> gaps = layout.gaps();
        return List.of(
                new KeyRangeCase<>("subMap(k1, true, k(n-2), true)", s -> s.subMap(low, true, high, true),
                        gaps.get(2), layout.keyAt(3), gaps.getLast()),
                new KeyRangeCase<>("subMap(k1, k(n-2))", s -> s.subMap(low, high), gaps.get(2), layout.keyAt(3),
                        gaps.getLast()),
                new KeyRangeCase<>("headMap(kmid, true)", s -> s.headMap(midKey, true), gaps.get(1), layout.keyAt(1),
                        gaps.getLast()),
                new KeyRangeCase<>("headMap(kmid)", s -> s.headMap(midKey), gaps.get(1), layout.keyAt(1),
                        gaps.getLast()),
                new KeyRangeCase<>("tailMap(kmid, true)", s -> s.tailMap(midKey, true), gaps.getLast(),
                        layout.keyAt(n - 2), gaps.get(0)),
                new KeyRangeCase<>("tailMap(kmid)", s -> s.tailMap(midKey), gaps.getLast(), layout.keyAt(n - 2),
                        gaps.get(0)),
                new KeyRangeCase<>("descendingMap()", ConcurrentSeries::descendingMap, gaps.get(0),
                        layout.keyAt(3), null),
                new KeyRangeCase<>("reversed()", ConcurrentSeries::reversed, gaps.get(0), layout.keyAt(3), null));
    }

    /// Tests that each key-range view, `descendingMap` and `reversed` see a later `put` within their bounds and a
    /// later `remove`, and that a `put` outside a view's bounds does not show in it.
    @Test
    @DisplayName("the key-range views, descendingMap and reversed see later writes within their bounds")
    default void viewKeyRangeSeesLaterWritesInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final V other = otherValue(layout);
        for (final KeyRangeCase<K, V> c : keyRangeCases(layout)) {
            final S series = createSeries(layout);
            final ConcurrentSeries<K, V> view = c.view().apply(series);
            series.put(c.insideGap(), other);
            assertThat(view.get(c.insideGap())).as("%s after a put within it", c.name()).isEqualTo(other);
            series.remove(c.insidePoint());
            assertThat(view.containsKey(c.insidePoint())).as("%s after a remove within it", c.name()).isFalse();
            final K outside = c.outsideGap();
            if (outside != null) {
                series.put(outside, other);
                assertThat(view.containsKey(outside)).as("%s after a put outside it", c.name()).isFalse();
            }
        }
    }

    /// Tests that `subSeries(from, to)` takes its key bounds from the series when it is made: a key later put before
    /// the point at `from` is not in it, and one put between its bounds is.
    @Test
    @DisplayName("subSeries(int, int) takes its key bounds when it is made")
    default void subSeriesBoundsFixedAtCreationInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final V other = otherValue(layout);
        final S series = createSeries(layout);
        final ConcurrentSeries<K, V> view = series.subSeries(2, 6);
        final K before = layout.gaps().get(2);
        final K between = layout.gaps().get(4);
        series.put(before, other);
        series.put(between, other);
        assertThat(view.containsKey(before)).as("a key put before the view's first point").isFalse();
        assertThat(view.containsKey(between)).as("a key put between the view's bounds").isTrue();
        assertThat(view.firstKey()).isEqualTo(layout.keyAt(2));
        assertThat(view).hasSize(5);
    }

    /// Tests that readers iterating views, ascending and descending, while writers put and remove keys through the
    /// series, never get an exception, and get keys in strictly increasing order in the view's order.
    @ConcurrencyTest
    @DisplayName("the views iterate in order while writers change the series")
    default void viewIterationOrderedUnderWritesInConcurrentSeries() {
        final List<K> keys = runKeys(VIEW_KEYS);
        final List<V> values = runValues(1);
        final K midKey = keys.get(VIEW_KEYS / 2);
        final S series = provider().emptyInstance();
        final Comparator<? super K> order = order(series);
        final AtomicLong reads = new AtomicLong();
        final var coordinator = contention();
        coordinator.add(2, RUN_CALLS, s -> {
            final K key = keys.get(randomIndex(VIEW_KEYS));
            if (randomIndex(2) == 0) {
                s.put(key, values.get(0));
            } else {
                s.remove(key);
            }
        });
        coordinator.add(2, RUN_CALLS / 4, s -> {
            final List<K> seen = new ArrayList<>();
            switch ((int) (reads.getAndIncrement() % 5)) {
                case 0 -> {
                    s.descendingMap().keySet().forEach(seen::add);
                    assertStrictlyOrdered(order.reversed(), seen, "descendingMap()");
                }
                case 1 -> {
                    s.reversed().keySet().forEach(seen::add);
                    assertStrictlyOrdered(order.reversed(), seen, "reversed()");
                }
                case 2 -> {
                    s.tailMap(midKey, true).keySet().forEach(seen::add);
                    assertStrictlyOrdered(order, seen, "tailMap");
                }
                case 3 -> {
                    s.headMap(midKey, false).descendingKeySet().forEach(seen::add);
                    assertStrictlyOrdered(order.reversed(), seen, "headMap's descending key set");
                }
                default -> {
                    try {
                        s.subSeries(0, s.size()).keySet().forEach(seen::add);
                        assertStrictlyOrdered(order, seen, "subSeries(0, size())");
                    } catch (final RuntimeException e) {
                        assertIndexRace(e, "toIndex");
                    }
                }
            }
        });
        coordinator.execute(series);
    }

    /// Tests that `merge` through a view and through the series, at once on the same hot keys, is as atomic as the
    /// series: each call runs its function exactly once (the keys are always present), and no key is lost.
    @ConcurrencyTest
    @DisplayName("merge through a view and through the series runs its function once per call")
    default void viewMergeRunsFunctionOnceInConcurrentSeries() {
        final List<K> keys = runKeys(VIEW_HOT_KEYS);
        final List<V> values = runValues(VIEW_HOT_KEYS + RUN_THREADS * RUN_CALLS);
        final S series = provider().emptyInstance();
        for (int i = 0; i < VIEW_HOT_KEYS; i++) {
            series.put(keys.get(i), values.get(i));
        }
        final ConcurrentSeries<K, V> view = series.tailMap(keys.get(0), true);
        final AtomicInteger next = new AtomicInteger(VIEW_HOT_KEYS);
        final var coordinator = contention();
        coordinator.add(2, RUN_CALLS, s -> mergeOnce(view, keys, values.get(next.getAndIncrement())));
        coordinator.add(2, RUN_CALLS, s -> mergeOnce(s, keys, values.get(next.getAndIncrement())));
        coordinator.execute(series);
        assertThat(series).hasSize(VIEW_HOT_KEYS);
    }

    /// Merges a value into a random hot key, and asserts that the function ran once.
    private void mergeOnce(final Map<K, V> target, final List<K> keys, final V value) {
        final AtomicInteger runs = new AtomicInteger();
        target.merge(keys.get(randomIndex(keys.size())), value, (a, b) -> {
            runs.incrementAndGet();
            return b;
        });
        assertThat(runs.get()).as("merge's function runs").isOne();
    }
}
