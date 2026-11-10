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
package com.soliscode.common.collection.series;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.test.safety.ContentionCoordinator;

import static org.assertj.core.api.Assertions.assertThat;

/// Writers and readers running at once on each concurrent series (concurrent-series.md section 7), through
/// soliscode-test's [ContentionCoordinator]: the threads start together, each runs a fixed number of operations, and
/// what a thread throws (an assertion included) fails the test once all have finished. The coordinator waits at most
/// 5 seconds for the threads to start and to stop, and each test has a [Timeout] of 60 seconds, so that a deadlock
/// fails the test rather than hanging the build. No test sleeps or depends on timing.
@DisplayName("Concurrent series, writers and readers at once")
public class ConcurrentSeriesStressTest {

    private static final int ITERATIONS = 2000;
    private static final int KEYS = 1000;

    static Stream<Arguments> series() {
        return Stream.of(
                Arguments.of("CopyOnWriteSeries",
                        (Supplier<ConcurrentSeries<Integer, Integer>>) CopyOnWriteSeries::new),
                Arguments.of("ReadWriteLockedSeries",
                        (Supplier<ConcurrentSeries<Integer, Integer>>) ReadWriteLockedSeries::new));
    }

    private static int random(final int bound) {
        return ThreadLocalRandom.current().nextInt(bound);
    }

    private static ContentionCoordinator<ConcurrentSeries<Integer, Integer>> coordinator() {
        return new ContentionCoordinator<>();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("merge loses no increment of a hot key")
    void mergeIsAtomic(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        final AtomicLong calls = new AtomicLong();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, ITERATIONS, series -> {
            series.merge(random(8), 1, Integer::sum);
            calls.incrementAndGet();
        });
        c.add(0, ITERATIONS, series -> series.merge(8 + random(8), 1, Integer::sum));
        c.execute(s);
        long total = 0;
        for (final int k : s.headMap(8).values()) {
            total += k;
        }
        assertThat(total).isEqualTo(calls.get());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("putIfAbsent and computeIfAbsent have exactly one winner per key, and call the function once")
    void ifAbsentHasOneWinner(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        final AtomicInteger next = new AtomicInteger();
        final Map<Integer, AtomicInteger> winners = new ConcurrentHashMap<>();
        final Map<Integer, AtomicInteger> functionCalls = new ConcurrentHashMap<>();
        final Queue<int[]> seen = new ConcurrentLinkedQueue<>();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, ITERATIONS, series -> {
            final int key = 2 * (next.getAndIncrement() % KEYS);
            final int mine = random(1_000_000);
            final Integer had = series.putIfAbsent(key, mine);
            if (had == null) {
                winners.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
            }
            seen.add(new int[] {key, had == null ? mine : had});
        });
        c.add(0, ITERATIONS, series -> {
            final int key = 2 * (next.getAndIncrement() % KEYS) + 1;
            final int value = series.computeIfAbsent(key, k -> {
                functionCalls.computeIfAbsent(k, x -> new AtomicInteger()).incrementAndGet();
                return random(1_000_000);
            });
            seen.add(new int[] {key, value});
        });
        c.execute(s);
        assertThat(winners.values()).allSatisfy(w -> assertThat(w.get()).isOne());
        assertThat(functionCalls.values()).allSatisfy(n -> assertThat(n.get()).isOne());
        for (final int[] keyValue : seen) {
            assertThat(s.get(keyValue[0])).as("key %d", keyValue[0]).isEqualTo(keyValue[1]);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("iteration never throws and returns keys in order while writers append, insert and remove")
    void iterationUnderWrites(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, ITERATIONS, series -> series.put(random(KEYS), 0));
        c.add(0, ITERATIONS, series -> series.remove(random(KEYS)));
        c.add(0, ITERATIONS / 10, series -> assertOrdered(series.keySet().iterator(), 1));
        c.add(0, ITERATIONS / 10, series -> assertOrdered(series.descendingMap().keySet().iterator(), -1));
        c.add(0, ITERATIONS / 10, series -> assertOrdered(series.subMap(200, 800).navigableKeySet().iterator(), 1));
        c.add(0, ITERATIONS / 10, series -> assertThat(series.values().stream().count()).isNotNegative());
        c.execute(s);
    }

    private static void assertOrdered(final Iterator<Integer> keys, final int direction) {
        Integer last = null;
        while (keys.hasNext()) {
            final Integer k = keys.next();
            assertThat(k).isBetween(0, KEYS - 1);
            if (last != null) {
                assertThat(Integer.compare(k, last)).isEqualTo(direction);
            }
            last = k;
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("a snapshot taken while writers run is consistent by position")
    void snapshotsAreConsistentByPosition(final String name,
                                          final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, ITERATIONS, series -> series.put(random(KEYS), random(KEYS)));
        c.add(0, ITERATIONS, series -> series.remove(random(KEYS)));
        c.add(0, ITERATIONS / 4, series -> {
            final Series<Integer, Integer> snapshot = series.snapshot();
            final int n = snapshot.size();
            for (int probe = 0; probe < 8 && n > 1; probe++) {
                final int i = random(n - 1);
                assertThat(snapshot.entryAt(i).getKey()).isEqualTo(snapshot.keyAt(i));
                assertThat(snapshot.indexOfKey(snapshot.keyAt(i))).isEqualTo(i);
                assertThat(snapshot.keyAt(i)).isLessThan(snapshot.keyAt(i + 1));
            }
        });
        c.execute(s);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("a series only appended to keeps its indexes, and positional reads below a size seen never fail")
    void appendOnlyKeepsIndexes(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        final AtomicInteger next = new AtomicInteger();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(1, ITERATIONS * 4, series -> {
            final int k = next.getAndIncrement();
            series.put(k, k);
        });
        c.add(0, ITERATIONS, series -> {
            final int n = series.size();
            if (n > 0) {
                final int i = random(n);
                assertThat(series.keyAt(i)).isEqualTo(i);
                assertThat(series.entryAt(i).getValue()).isEqualTo(i);
            }
        });
        c.execute(s);
        assertThat(s.size()).isEqualTo(next.get());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("entryAt under insertions and removals returns a point or throws IndexOutOfBoundsException")
    void positionalReadsUnderWrites(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        for (int k = 0; k < KEYS; k += 2) {
            s.put(k, k);
        }
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, ITERATIONS, series -> series.put(random(KEYS), 0));
        c.add(0, ITERATIONS, series -> series.remove(random(KEYS)));
        c.add(0, ITERATIONS, series -> {
            try {
                final Map.Entry<Integer, Integer> e = series.entryAt(random(KEYS));
                assertThat(e.getKey()).isBetween(0, KEYS - 1);
            } catch (final IndexOutOfBoundsException e) {
                assertThat(e).hasMessageContaining("index");
            }
        });
        c.execute(s);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("putAll and a view's clear are seen whole: every snapshot holds whole blocks")
    void blockWritesAreAtomic(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final int block = 8;
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        final AtomicInteger nextBlock = new AtomicInteger();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, ITERATIONS / 4, series -> {
            final int b = nextBlock.getAndIncrement();
            final Map<Integer, Integer> points = new LinkedHashMap<>();
            for (int i = block - 1; i >= 0; i--) {
                points.put(b * block + i, b);
            }
            series.putAll(points);
        });
        c.add(0, ITERATIONS / 4, series -> {
            final int b = random(Math.max(1, nextBlock.get()));
            series.subMap(b * block, (b + 1) * block).clear();
        });
        c.add(0, ITERATIONS, series -> assertThat(series.size() % block).isZero());
        // A snapshot of the locked series is a copy, O(n): fewer of them.
        c.add(0, ITERATIONS / 20, series -> assertThat(series.snapshot().size() % block).isZero());
        c.execute(s);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("replaceAll is seen whole: every snapshot holds one value")
    void replaceAllIsAtomic(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        for (int k = 0; k < 100; k++) {
            s.put(k, 0);
        }
        final AtomicInteger counter = new AtomicInteger();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, ITERATIONS / 4, series -> {
            final int v = counter.incrementAndGet();
            series.replaceAll((k, old) -> v);
        });
        c.add(0, ITERATIONS, series -> assertThat(new HashSet<>(series.snapshot().values())).hasSize(1));
        c.execute(s);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("poll and removeAt remove each point exactly once")
    void removalsAreAtomic(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final int points = 3000;
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        for (int k = 0; k < points; k++) {
            s.put(k, k);
        }
        final Queue<Integer> removed = new ConcurrentLinkedQueue<>();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, points, series -> {
            final Map.Entry<Integer, Integer> e = series.pollFirstEntry();
            if (e != null) {
                removed.add(e.getKey());
            }
        });
        c.add(0, points, series -> {
            final Map.Entry<Integer, Integer> e = series.pollLastEntry();
            if (e != null) {
                removed.add(e.getKey());
            }
        });
        c.add(0, points, series -> {
            try {
                removed.add(series.removeAt(random(Math.max(1, series.size()))).getKey());
            } catch (final IndexOutOfBoundsException e) {
                assertThat(e).hasMessageContaining("index");
            }
        });
        c.execute(s);
        assertThat(s).isEmpty();
        final List<Integer> all = new ArrayList<>(removed);
        assertThat(all).hasSize(points).doesNotHaveDuplicates();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(60)
    @DisplayName("setValueAt loses no update, and writes the index it names")
    void setValueAtIsAtomic(final String name, final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        final int points = 64;
        final ConcurrentSeries<Integer, Integer> s = factory.get();
        for (int k = 0; k < points; k++) {
            s.put(k, k);
        }
        final AtomicInteger round = new AtomicInteger();
        final Queue<Integer> written = new ConcurrentLinkedQueue<>();
        final Queue<Integer> replaced = new ConcurrentLinkedQueue<>();
        final ContentionCoordinator<ConcurrentSeries<Integer, Integer>> c = coordinator();
        c.add(0, ITERATIONS / 20, series -> {
            final int r = round.incrementAndGet();
            for (int i = 0; i < points; i++) {
                // Each value is unique: the round above, the index in the last three digits.
                final int v = r * 1000 + i;
                written.add(v);
                replaced.add(series.setValueAt(i, v));
            }
        });
        c.add(0, ITERATIONS, series -> {
            final Series<Integer, Integer> snapshot = series.snapshot();
            final Set<Integer> wrong = new HashSet<>();
            for (int i = 0; i < points; i++) {
                if (snapshot.valueAt(i) % 1000 != i) {
                    wrong.add(i);
                }
            }
            assertThat(wrong).isEmpty();
        });
        c.execute(s);
        assertThat(s).hasSize(points);
        // Every value was replaced once, by the next write to its index, or is still there: a lost or doubled update
        // returns an old value twice, or loses one.
        final List<Integer> olds = new ArrayList<>(replaced);
        assertThat(olds).doesNotHaveDuplicates();
        final List<Integer> accounted = new ArrayList<>(olds);
        accounted.addAll(s.values());
        final List<Integer> expected = new ArrayList<>(written);
        for (int k = 0; k < points; k++) {
            expected.add(k);
        }
        assertThat(accounted).containsExactlyInAnyOrderElementsOf(expected);
    }
}
