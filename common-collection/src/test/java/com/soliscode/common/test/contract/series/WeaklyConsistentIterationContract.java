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
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Spliterator;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for the iterators, spliterators and entries of a [ConcurrentSeries] (concurrent-series.md section 7.1):
/// they are weakly consistent, as `java.util.concurrent` defines the term, never throwing
/// [java.util.ConcurrentModificationException] and returning each point at most once, in order; and every
/// [Map.Entry] the series returns is an immutable snapshot.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface WeaklyConsistentIterationContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of keys the concurrent iteration check writes.
    int ITERATION_KEYS = 200;

    /// Tests that iterators and spliterators of the entry set, the key set and the values, made before the series
    /// changes, go on without an exception after puts and removes, and return each key at most once, in order.
    @Test
    @DisplayName("the iterators and spliterators go on after the series changes")
    default void weaklyConsistentIteratorsGoOnAfterWritesInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Comparator<? super K> order = order(series);
        final Iterator<Map.Entry<K, V>> entries = series.entrySet().iterator();
        final Iterator<V> values = series.values().iterator();
        final Spliterator<K> keys = series.keySet().spliterator();
        final Spliterator<Map.Entry<K, V>> entrySplit = series.entrySet().spliterator();
        final List<K> fromEntries = new ArrayList<>();
        final List<K> fromKeys = new ArrayList<>();
        final List<K> fromEntrySplit = new ArrayList<>();
        fromEntries.add(entries.next().getKey());
        values.next();
        keys.tryAdvance(fromKeys::add);
        entrySplit.tryAdvance(e -> fromEntrySplit.add(e.getKey()));
        for (final K gap : layout.gaps()) {
            series.put(gap, other);
        }
        series.remove(layout.keyAt(layout.size() / 2));
        final AtomicInteger valueCount = new AtomicInteger(1);
        assertThatCode(() -> {
            entries.forEachRemaining(e -> fromEntries.add(e.getKey()));
            keys.forEachRemaining(fromKeys::add);
            entrySplit.forEachRemaining(e -> fromEntrySplit.add(e.getKey()));
            values.forEachRemaining(v -> valueCount.incrementAndGet());
        }).as("the iterators and spliterators after the series changed").doesNotThrowAnyException();
        assertStrictlyOrdered(order, fromEntries, "the entry set's iterator");
        assertStrictlyOrdered(order, fromKeys, "the key set's spliterator");
        assertStrictlyOrdered(order, fromEntrySplit, "the entry set's spliterator");
        assertThat(valueCount.get()).as("the values iterated").isLessThanOrEqualTo(2 * layout.size() + 1);
    }

    /// Tests that every entry the series returns is an immutable snapshot: `setValue` throws
    /// [UnsupportedOperationException], and the entry keeps its value after the point changes.
    @Test
    @DisplayName("every entry the series returns is an immutable snapshot")
    default void weaklyConsistentEntriesAreSnapshotsInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final List<Map.Entry<K, V>> entries = new ArrayList<>();
        entries.add(series.entrySet().iterator().next());
        entries.add(series.descendingMap().entrySet().iterator().next());
        entries.add(series.entryAt(0));
        entries.add(series.firstEntry());
        entries.add(series.floorEntry(layout.keyAt(1)));
        entries.add(series.offsetEntry(layout.keyAt(0), 1));
        for (final Map.Entry<K, V> e : entries) {
            assertThat(e).isNotNull();
            assertThatThrownBy(() -> e.setValue(other)).as("setValue of %s", e)
                    .isInstanceOf(UnsupportedOperationException.class);
        }
        final Map.Entry<K, V> before = series.entryAt(0);
        series.put(layout.keyAt(0), other);
        assertThat(before.getValue()).as("an entry after its point changed").isEqualTo(layout.valueAt(0));
        final Map.Entry<K, V> polled = series.pollFirstEntry();
        assertThat(polled).isNotNull();
        assertThatThrownBy(() -> polled.setValue(other)).as("setValue of a polled entry")
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(series.valueAt(0)).isEqualTo(layout.valueAt(1));
    }

    /// Tests that readers iterating the entry set, the key set and the values, and their streams, while writers put
    /// and remove keys, never get an exception: the keys are strictly increasing, each a key of the run, and each
    /// entry's value is one written at its key.
    @ConcurrencyTest
    @DisplayName("the iterators and streams never fail while writers change the series")
    default void weaklyConsistentIterationUnderWritesInConcurrentSeries() {
        final List<K> keys = runKeys(ITERATION_KEYS);
        final List<V> values = runValues(RUN_CALLS * 2);
        final Map<K, Set<V>> written = writtenAt(keys);
        final AtomicInteger next = new AtomicInteger();
        final S series = provider().emptyInstance();
        final Comparator<? super K> order = order(series);
        final AtomicLong reads = new AtomicLong();
        final var coordinator = contention();
        coordinator.add(2, RUN_CALLS, s -> {
            final K key = keys.get(randomIndex(ITERATION_KEYS));
            if (randomIndex(2) == 0) {
                final V value = values.get(next.getAndIncrement());
                written.get(key).add(value);
                s.put(key, value);
            } else {
                s.remove(key);
            }
        });
        coordinator.add(2, RUN_CALLS / 4, s -> {
            switch ((int) (reads.getAndIncrement() % 3)) {
                case 0 -> {
                    final List<K> seen = new ArrayList<>();
                    for (final Map.Entry<K, V> e : s.entrySet()) {
                        assertWritten(written, e.getKey(), e.getValue(), "an entry iterated");
                        seen.add(e.getKey());
                    }
                    assertStrictlyOrdered(order, seen, "the entry set");
                }
                case 1 -> assertStrictlyOrdered(order, s.keySet().stream().toList(), "the key set's stream");
                default -> assertThat(s.values().stream().count()).isLessThanOrEqualTo(ITERATION_KEYS);
            }
        });
        coordinator.execute(series);
    }
}
