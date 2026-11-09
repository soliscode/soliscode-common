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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests [Series]' key-range views (#18): both forms of `subSeries`, `headSeries` and `tailSeries`, for bounds that
/// are present, absent between keys, before the first key and after the last, against [TreeMap]'s range views on the
/// same keys. `headSeries` is the points from a key on, as `tailMap` is, and `tailSeries` the points before a key, as
/// `headMap` is. A view holds only the series' own points: none is made up for an absent `fromKey`.
@DisplayName("Series key-range views")
public class SeriesKeyRangeViewTest {

    /// Bounds below, at, between and above the keys 10, 20 and 30. They are `Integer`s: on a series with `Integer`
    /// keys, `subSeries` called with two `int`s is the index form, `subSeries(int, int)`.
    private static final Integer[] BOUNDS = {5, 10, 15, 20, 25, 30, 35};

    private static final boolean[] FLAGS = {true, false};

    /// The key sets the range views are compared with `TreeMap`'s on: empty, one point, and three.
    private static final int[][] KEY_SETS = {{}, {20}, {10, 20, 30}};

    private static ArraySeries<Integer, String> series(final int... keys) {
        final ArraySeries<Integer, String> series = new ArraySeries<>();
        for (final int k : keys) {
            series.add(k, "v" + k);
        }
        return series;
    }

    private static NavigableMap<Integer, String> map(final int... keys) {
        final NavigableMap<Integer, String> map = new TreeMap<>();
        for (final int k : keys) {
            map.put(k, "v" + k);
        }
        return map;
    }

    /// Returns the key boxed, so that `subSeries` is the key form.
    ///
    /// @param key the key
    /// @return the key as an `Integer`
    private static Integer k(final int key) {
        return key;
    }

    private static ArraySeries<Integer, String> tens() {
        return series(10, 20, 30);
    }

    /// A series in descending key order. [ArraySeries] has no comparator constructor, so this is a subclass of
    /// [AbstractListSeries]; its points compare by its comparator, so a natural-order [SortedArrayList] keeps them
    /// in its order.
    private static final class DescendingSeries extends AbstractListSeries<Integer, String> {
        DescendingSeries(final int... keys) {
            super(new SortedArrayList<>(), Comparator.reverseOrder());
            for (final int k : keys) {
                add(k, "v" + k);
            }
        }
    }

    private static <K> List<K> keys(final Series<K, ?> series) {
        final List<K> keys = new ArrayList<>();
        for (final Series.Point<K, ?> p : series) {
            keys.add(p.getKey());
        }
        return keys;
    }

    @Test
    @DisplayName("subSeries(K, boolean, K, boolean) holds the keys subMap holds, for every pair of bounds and flags")
    public void subSeriesWithFlagsMatchesSubMap() {
        for (final int[] keySet : KEY_SETS) {
            final ArraySeries<Integer, String> series = series(keySet);
            final NavigableMap<Integer, String> map = map(keySet);
            for (final Integer from : BOUNDS) {
                for (final Integer to : BOUNDS) {
                    if (to < from) {
                        continue;
                    }
                    for (final boolean fromInclusive : FLAGS) {
                        for (final boolean toInclusive : FLAGS) {
                            assertThat(keys(series.subSeries(from, fromInclusive, to, toInclusive)))
                                    .as("%s.subSeries(%d, %b, %d, %b)", series, from, fromInclusive, to, toInclusive)
                                    .containsExactlyElementsOf(
                                            map.subMap(from, fromInclusive, to, toInclusive).keySet());
                        }
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("subSeries(K, K) holds the keys from fromKey inclusive to toKey exclusive")
    public void subSeriesMatchesSubMap() {
        for (final int[] keySet : KEY_SETS) {
            final ArraySeries<Integer, String> series = series(keySet);
            final NavigableMap<Integer, String> map = map(keySet);
            for (final Integer from : BOUNDS) {
                for (final Integer to : BOUNDS) {
                    if (to >= from) {
                        assertThat(keys(series.subSeries(from, to)))
                                .as("%s.subSeries(%d, %d)", series, from, to)
                                .containsExactlyElementsOf(map.subMap(from, true, to, false).keySet());
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("headSeries holds the keys from fromKey on, as tailMap does, in both forms")
    public void headSeriesMatchesTailMap() {
        for (final int[] keySet : KEY_SETS) {
            final ArraySeries<Integer, String> series = series(keySet);
            final NavigableMap<Integer, String> map = map(keySet);
            for (final Integer from : BOUNDS) {
                assertThat(keys(series.headSeries(from)))
                        .as("%s.headSeries(%d)", series, from)
                        .containsExactlyElementsOf(map.tailMap(from, true).keySet());
                for (final boolean inclusive : FLAGS) {
                    assertThat(keys(series.headSeries(from, inclusive)))
                            .as("%s.headSeries(%d, %b)", series, from, inclusive)
                            .containsExactlyElementsOf(map.tailMap(from, inclusive).keySet());
                }
            }
        }
    }

    @Test
    @DisplayName("tailSeries holds the keys before toKey, as headMap does, in both forms")
    public void tailSeriesMatchesHeadMap() {
        for (final int[] keySet : KEY_SETS) {
            final ArraySeries<Integer, String> series = series(keySet);
            final NavigableMap<Integer, String> map = map(keySet);
            for (final Integer to : BOUNDS) {
                assertThat(keys(series.tailSeries(to)))
                        .as("%s.tailSeries(%d)", series, to)
                        .containsExactlyElementsOf(map.headMap(to, false).keySet());
                for (final boolean inclusive : FLAGS) {
                    assertThat(keys(series.tailSeries(to, inclusive)))
                            .as("%s.tailSeries(%d, %b)", series, to, inclusive)
                            .containsExactlyElementsOf(map.headMap(to, inclusive).keySet());
                }
            }
        }
    }

    @Test
    @DisplayName("Equal keys give the key's point only when both ends are inclusive")
    public void equalKeys() {
        final ArraySeries<Integer, String> series = tens();
        assertThat(keys(series.subSeries(k(20), true, k(20), true))).containsExactly(20);
        assertThat(keys(series.subSeries(k(20), true, k(20), false))).isEmpty();
        assertThat(keys(series.subSeries(k(20), false, k(20), true))).isEmpty();
        assertThat(keys(series.subSeries(k(20), false, k(20), false))).isEmpty();
        assertThat(keys(series.subSeries(k(20), k(20)))).isEmpty();
        assertThat(keys(series.subSeries(k(15), true, k(15), true))).as("absent").isEmpty();
    }

    @Test
    @DisplayName("A view whose fromKey is absent starts with the series' next point, not a point for fromKey")
    public void absentFromKeyAddsNoPoint() {
        final ArraySeries<Integer, String> series = tens();
        final Series<Integer, String> view = series.headSeries(15);
        assertThat(view).hasSize(2);
        assertThat(view.getKey(0)).isEqualTo(20);
        assertThat(view.get(Integer.valueOf(15))).as("no point at or before 15 in the view").isNull();
        assertThat(keys(series.subSeries(k(15), k(30)))).containsExactly(20);
        assertThat(series).hasSize(3);
    }

    @Test
    @DisplayName("The issue's cases: a DateSeries, and string keys")
    public void issueCases() {
        final LocalDate jan10 = LocalDate.of(2026, 1, 10);
        final LocalDate jan20 = LocalDate.of(2026, 1, 20);
        final LocalDate jan30 = LocalDate.of(2026, 1, 30);
        final DateSeries<Double> dates = new DateSeries<>();
        dates.add(jan10, 1.0);
        dates.add(jan20, 2.0);
        dates.add(jan30, 3.0);
        assertThat(keys(dates.subSeries(jan10, jan30))).containsExactly(jan10, jan20);
        assertThat(keys(dates.tailSeries(jan30))).containsExactly(jan10, jan20);
        assertThat(keys(dates.headSeries(jan20))).containsExactly(jan20, jan30);
        assertThat(keys(dates.subSeries(jan10, LocalDate.of(2026, 1, 25)))).containsExactly(jan10, jan20);

        final ArraySeries<String, Integer> letters = new ArraySeries<>();
        letters.add("a", 1);
        letters.add("b", 2);
        letters.add("c", 3);
        assertThat(keys(letters.headSeries("bb"))).containsExactly("c");
    }

    @Test
    @DisplayName("subSeries refuses a toKey before the fromKey")
    public void toKeyBeforeFromKeyIsRefused() {
        final ArraySeries<Integer, String> series = tens();
        assertThatThrownBy(() -> series.subSeries(k(20), k(10))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("toKey 10 is less than fromKey 20");
        assertThatThrownBy(() -> series.subSeries(k(25), false, k(15), false))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("toKey 15 is less than fromKey 25");
    }

    @Test
    @DisplayName("The key-range views refuse a null key, naming it")
    public void nullKeysAreRefused() {
        final ArraySeries<Integer, String> series = tens();
        assertThatThrownBy(() -> series.subSeries(null, 20)).isInstanceOf(NullPointerException.class)
                .hasMessage("fromKey");
        assertThatThrownBy(() -> series.subSeries(10, null)).isInstanceOf(NullPointerException.class)
                .hasMessage("toKey");
        assertThatThrownBy(() -> series.headSeries(null)).isInstanceOf(NullPointerException.class)
                .hasMessage("fromKey");
        assertThatThrownBy(() -> series.tailSeries(null, true)).isInstanceOf(NullPointerException.class)
                .hasMessage("toKey");
    }

    @Test
    @DisplayName("A key-range view is backed by the series, and has key-range views of its own")
    public void viewIsBackedBySeries() {
        final ArraySeries<Integer, String> series = tens();
        final Series<Integer, String> view = series.headSeries(15);
        assertThat(keys(view.tailSeries(30))).containsExactly(20);
        assertThat(view.removeKey(20)).isEqualTo("v20");
        assertThat(keys(series)).containsExactly(10, 30);
        assertThat(keys(view)).containsExactly(30);
    }

    @Test
    @DisplayName("A view keeps the series' key order, for its own key searches and key-range views")
    public void viewKeepsTheSeriesKeyOrder() {
        final DescendingSeries series = new DescendingSeries(10, 20, 30, 40);
        assertThat(keys(series)).containsExactly(40, 30, 20, 10);
        final Series<Integer, String> view = series.subSeries(0, 3);
        assertThat(view.keyComparator()).isSameAs(series.keyComparator());
        assertThat(view.indexOfKey(20)).isEqualTo(2);
        assertThat(view.get(Integer.valueOf(25))).as("the floor of 25, in descending order, is 30").isEqualTo("v30");
        assertThat(keys(view.subSeries(k(30), k(20)))).containsExactly(30);
        assertThat(keys(series.subSeries(k(40), false, k(10), false))).containsExactly(30, 20);
    }
}
