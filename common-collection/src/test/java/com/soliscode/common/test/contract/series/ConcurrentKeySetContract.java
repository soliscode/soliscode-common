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
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [ConcurrentSeries#keySet()] (concurrent-series.md section 7.1): the set is weakly consistent, and
/// its iterator's `remove` removes the key last returned if it is still present.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentKeySetContract<S extends ConcurrentSeries<K, V>, K, V>
        extends ConcurrentSeriesContractSupport<S, K, V> {

    /// The number of keys the concurrent key-set check writes.
    int KEY_SET_KEYS = 200;

    /// Tests that the key set's iterator goes on without [java.util.ConcurrentModificationException] after the
    /// series changes, returning each key at most once, in order.
    @Test
    @DisplayName("keySet()'s iterator goes on after the series changes")
    default void keySetIteratorWeaklyConsistentInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V other = otherValue(layout);
        final Iterator<K> iterator = series.keySet().iterator();
        final List<K> seen = new ArrayList<>();
        seen.add(iterator.next());
        for (final K gap : layout.gaps()) {
            series.put(gap, other);
        }
        series.remove(layout.keyAt(layout.size() - 1));
        assertThatCode(() -> iterator.forEachRemaining(seen::add)).as("the iterator after the series changed")
                .doesNotThrowAnyException();
        assertStrictlyOrdered(order(series), seen, "the key set's iterator");
        assertThat(seen).hasSizeGreaterThanOrEqualTo(layout.size() - 1);
    }

    /// Tests the iterator's `remove`: it removes the key last returned, does nothing if another write removed that
    /// key first, and throws [IllegalStateException] before `next` and when called twice.
    @Test
    @DisplayName("keySet()'s iterator removes the key last returned if it is still present")
    default void keySetIteratorRemoveLastReturnedInConcurrentSeries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final Iterator<K> iterator = series.keySet().iterator();
        assertThatThrownBy(iterator::remove).as("remove before next").isInstanceOf(IllegalStateException.class);
        final K first = iterator.next();
        iterator.remove();
        assertThat(series.containsKey(first)).isFalse();
        assertThatThrownBy(iterator::remove).as("remove twice").isInstanceOf(IllegalStateException.class);
        final K second = iterator.next();
        series.remove(second);
        iterator.remove();
        assertThat(series).hasSize(layout.size() - 2);
        assertThat(iterator.next()).isEqualTo(layout.keyAt(2));
    }

    /// Tests that readers iterating `keySet()`, `navigableKeySet()` and `descendingKeySet()`, removing some keys
    /// through the iterator, while writers put and remove keys, never get an exception, and get keys in strictly
    /// increasing order in the set's order.
    @ConcurrencyTest
    @DisplayName("keySet() iterates, and removes through its iterator, while writers change the series")
    default void keySetIterationUnderWritesInConcurrentSeries() {
        final List<K> keys = runKeys(KEY_SET_KEYS);
        final List<V> values = runValues(1);
        final S series = provider().emptyInstance();
        final Comparator<? super K> order = order(series);
        final AtomicLong reads = new AtomicLong();
        final var coordinator = contention();
        coordinator.add(2, RUN_CALLS, s -> s.put(keys.get(randomIndex(KEY_SET_KEYS)), values.get(0)));
        coordinator.add(2, RUN_CALLS / 4, s -> {
            final long read = reads.getAndIncrement();
            final boolean descending = read % 3 == 2;
            final Iterator<K> iterator = switch ((int) (read % 3)) {
                case 0 -> s.keySet().iterator();
                case 1 -> s.navigableKeySet().iterator();
                default -> s.descendingKeySet().iterator();
            };
            final List<K> seen = new ArrayList<>();
            while (iterator.hasNext()) {
                seen.add(iterator.next());
                if (seen.size() % 7 == 0) {
                    iterator.remove();
                }
            }
            assertStrictlyOrdered(descending ? order.reversed() : order, seen, "a key set's iterator");
        });
        coordinator.execute(series);
    }
}
