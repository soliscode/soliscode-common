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
import java.util.Iterator;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

/// Random operations, with a fixed seed, on each series class and on a `TreeMap`, comparing the results and the
/// contents after each (series.md section 11). The small segment lengths make the segmented storage split, merge,
/// borrow and drop segments many times, through `put`, `remove`, the polls, a view's `clear` and the iterators'
/// `remove` in both directions.
@DisplayName("Series against TreeMap, by random operations")
public class SeriesDifferentialTest {

    private static final int OPERATIONS = 4000;
    private static final int KEYS = 400;

    static Stream<Arguments> series() {
        return Stream.of(
                Arguments.of("ParallelArraySeries", (Supplier<Series<Integer, Integer>>) ParallelArraySeries::new),
                Arguments.of("SegmentedArraySeries(4)",
                        (Supplier<Series<Integer, Integer>>) () -> new SegmentedArraySeries<>(4)),
                Arguments.of("SegmentedArraySeries(8)",
                        (Supplier<Series<Integer, Integer>>) () -> new SegmentedArraySeries<>(8)),
                Arguments.of("CopyOnWriteSeries", (Supplier<Series<Integer, Integer>>) CopyOnWriteSeries::new),
                Arguments.of("ReadWriteLockedSeries",
                        (Supplier<Series<Integer, Integer>>) ReadWriteLockedSeries::new));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("gives the same results and contents as a TreeMap")
    void matchesTreeMap(final String name, final Supplier<Series<Integer, Integer>> factory) {
        final Series<Integer, Integer> s = factory.get();
        final TreeMap<Integer, Integer> tree = new TreeMap<>();
        final Random random = new Random(19);
        for (int op = 0; op < OPERATIONS; op++) {
            final int k = random.nextInt(KEYS);
            final int choice = random.nextInt(100);
            if (choice < 45) {
                assertThat(s.put(k, op)).isEqualTo(tree.put(k, op));
            } else if (choice < 65) {
                assertThat(s.remove(k)).isEqualTo(tree.remove(k));
            } else if (choice < 68) {
                assertThat(s.pollFirstEntry()).isEqualTo(tree.pollFirstEntry());
            } else if (choice < 71) {
                assertThat(s.pollLastEntry()).isEqualTo(tree.pollLastEntry());
            } else if (choice < 73) {
                final int to = Math.min(KEYS, k + random.nextInt(20));
                s.subMap(k, to).clear();
                tree.subMap(k, to).clear();
            } else if (choice < 76) {
                removeByIterator(s, tree, random, false);
            } else if (choice < 79) {
                removeByIterator(s, tree, random, true);
            } else {
                assertThat(s.lowerKey(k)).isEqualTo(tree.lowerKey(k));
                assertThat(s.floorKey(k)).isEqualTo(tree.floorKey(k));
                assertThat(s.ceilingKey(k)).isEqualTo(tree.ceilingKey(k));
                assertThat(s.higherKey(k)).isEqualTo(tree.higherKey(k));
                final Map.Entry<Integer, Integer> floor = tree.floorEntry(k);
                assertThat(s.valueAsOf(k)).isEqualTo(floor == null ? null : floor.getValue());
                assertThat(s.ceilingIndex(k)).isEqualTo(tree.headMap(k, false).size());
                assertThat(s.higherIndex(k)).isEqualTo(tree.headMap(k, true).size());
            }
            assertThat(s.size()).isEqualTo(tree.size());
            assertThat(new ArrayList<>(s.entrySet())).isEqualTo(new ArrayList<>(tree.entrySet()));
        }
        assertThat(new ArrayList<>(s.descendingMap().entrySet()))
                .isEqualTo(new ArrayList<>(tree.descendingMap().entrySet()));
    }

    /// Removes a random one in five of the points through an iterator, ascending or descending, from both maps.
    private static void removeByIterator(final Series<Integer, Integer> s, final TreeMap<Integer, Integer> tree,
                                         final Random random, final boolean descending) {
        final long seed = random.nextLong();
        removeOneInFive(descending ? s.descendingMap() : s, seed);
        removeOneInFive(descending ? tree.descendingMap() : tree, seed);
    }

    private static void removeOneInFive(final NavigableMap<Integer, Integer> map, final long seed) {
        final Random random = new Random(seed);
        for (final Iterator<Integer> it = map.keySet().iterator(); it.hasNext();) {
            it.next();
            if (random.nextInt(5) == 0) {
                it.remove();
            }
        }
    }
}
