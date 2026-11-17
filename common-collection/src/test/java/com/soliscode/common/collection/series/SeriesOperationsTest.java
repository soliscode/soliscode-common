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
import java.time.Period;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// The operations `Series` adds to `NavigableMap`, and the behaviour soliscode-test's contracts at 0.1.1 do not
/// check (series.md section 11): the as-of lookup, the positional operations and index searches on an empty series,
/// before the first point, between points, on a point and past the last; building out of order; replacing a value;
/// the iterators' removal and fail-fast checks; write-through and snapshot entries; the views; the nulls refused.
/// Most tests run on each series class, the concurrent ones included, and on a key-range view of one.
@DisplayName("Series operations")
public class SeriesOperationsTest {

    static Stream<Arguments> series() {
        return Stream.concat(plainSeries(), Stream.of(
                Arguments.of("CopyOnWriteSeries", (Supplier<Series<Integer, String>>) CopyOnWriteSeries::new),
                Arguments.of("ReadWriteLockedSeries", (Supplier<Series<Integer, String>>) ReadWriteLockedSeries::new),
                Arguments.of("CopyOnWriteSeries.tailMap(MIN_VALUE, true)",
                        (Supplier<Series<Integer, String>>) () ->
                                new CopyOnWriteSeries<Integer, String>().tailMap(Integer.MIN_VALUE, true)),
                Arguments.of("ReadWriteLockedSeries.headMap(MAX_VALUE, true)",
                        (Supplier<Series<Integer, String>>) () ->
                                new ReadWriteLockedSeries<Integer, String>().headMap(Integer.MAX_VALUE, true))));
    }

    /// The single-threaded series, whose iterators fail fast and whose iterator entries write through; the concurrent
    /// series' counterparts of those two tests are in `ConcurrentSeriesTest`.
    static Stream<Arguments> plainSeries() {
        return Stream.of(
                Arguments.of("ParallelArraySeries", (Supplier<Series<Integer, String>>) ParallelArraySeries::new),
                Arguments.of("SegmentedArraySeries(4)",
                        (Supplier<Series<Integer, String>>) () -> new SegmentedArraySeries<>(4)),
                Arguments.of("SegmentedArraySeries", (Supplier<Series<Integer, String>>) SegmentedArraySeries::new),
                Arguments.of("ParallelArraySeries.tailMap(MIN_VALUE, true)",
                        (Supplier<Series<Integer, String>>) () ->
                                new ParallelArraySeries<Integer, String>().tailMap(Integer.MIN_VALUE, true)),
                Arguments.of("SegmentedArraySeries(4).headMap(MAX_VALUE, true)",
                        (Supplier<Series<Integer, String>>) () ->
                                new SegmentedArraySeries<Integer, String>(4).headMap(Integer.MAX_VALUE, true)));
    }

    private static Series<Integer, String> fill(final Supplier<Series<Integer, String>> factory, final int... keys) {
        final Series<Integer, String> s = factory.get();
        for (final int k : keys) {
            s.put(k, "v" + k);
        }
        return s;
    }

    private static List<Integer> keys(final Map<Integer, ?> map) {
        return new ArrayList<>(map.keySet());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("valueAsOf gives the value at the greatest key at or before the key, or null before the first")
    void valueAsOf(final String name, final Supplier<Series<Integer, String>> factory) {
        assertThat(factory.get().valueAsOf(10)).isNull();
        final Series<Integer, String> s = fill(factory, 10, 20, 30);
        assertThat(s.valueAsOf(5)).isNull();
        assertThat(s.valueAsOf(10)).isEqualTo("v10");
        assertThat(s.valueAsOf(15)).isEqualTo("v10");
        assertThat(s.valueAsOf(20)).isEqualTo("v20");
        assertThat(s.valueAsOf(30)).isEqualTo("v30");
        assertThat(s.valueAsOf(35)).isEqualTo("v30");
        assertThat(s.get(15)).isNull();
        assertThat(s.get(20)).isEqualTo("v20");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("the index searches follow SortedList's convention and indexOfKey binarySearch's")
    void indexSearches(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> empty = factory.get();
        assertThat(new int[] {empty.lowerIndex(5), empty.floorIndex(5), empty.ceilingIndex(5),
            empty.higherIndex(5), empty.indexOfKey(5)}).containsExactly(-1, -1, 0, 0, -1);

        final Series<Integer, String> s = fill(factory, 10, 20, 30);
        final int[][] expected = {
            // key, lower, floor, ceiling, higher, indexOfKey
            {5, -1, -1, 0, 0, -1},
            {10, -1, 0, 0, 1, 0},
            {15, 0, 0, 1, 1, -2},
            {20, 0, 1, 1, 2, 1},
            {30, 1, 2, 2, 3, 2},
            {35, 2, 2, 3, 3, -4},
        };
        for (final int[] row : expected) {
            final int k = row[0];
            assertThat(new int[] {s.lowerIndex(k), s.floorIndex(k), s.ceilingIndex(k), s.higherIndex(k),
                s.indexOfKey(k)}).as("key %d", k).containsExactly(row[1], row[2], row[3], row[4], row[5]);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("entryAt, keyAt and valueAt read by position and refuse an index outside the series")
    void readByPosition(final String name, final Supplier<Series<Integer, String>> factory) {
        assertThatThrownBy(() -> factory.get().entryAt(0)).isInstanceOf(IndexOutOfBoundsException.class);
        final Series<Integer, String> s = fill(factory, 30, 10, 20);
        assertThat(s.entryAt(0)).isEqualTo(Map.entry(10, "v10"));
        assertThat(s.keyAt(1)).isEqualTo(20);
        assertThat(s.valueAt(2)).isEqualTo("v30");
        assertThatThrownBy(() -> s.keyAt(-1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> s.valueAt(3)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> s.entryAt(0).setValue("x")).isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("setValueAt and removeAt change the point at a position")
    void writeByPosition(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20, 30);
        assertThat(s.setValueAt(1, "x")).isEqualTo("v20");
        assertThat(s.get(20)).isEqualTo("x");
        assertThatThrownBy(() -> s.setValueAt(1, null)).isInstanceOf(NullPointerException.class)
                .hasMessage("value");
        assertThat(s.removeAt(0)).isEqualTo(Map.entry(10, "v10"));
        assertThat(keys(s)).containsExactly(20, 30);
        assertThatThrownBy(() -> s.removeAt(2)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("offsetIndex counts from a key present, from the ceiling or the floor of one absent, and off the ends")
    void offsets(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20, 30);
        assertThat(new int[] {s.offsetIndex(20, 0), s.offsetIndex(20, 1), s.offsetIndex(20, -1),
            s.offsetIndex(20, 2), s.offsetIndex(20, -2)}).containsExactly(1, 2, 0, -1, -1);
        assertThat(new int[] {s.offsetIndex(15, 1), s.offsetIndex(15, -1), s.offsetIndex(15, 0),
            s.offsetIndex(15, 2), s.offsetIndex(15, -2)}).containsExactly(1, 0, -1, 2, -1);
        assertThat(new int[] {s.offsetIndex(5, 1), s.offsetIndex(5, -1), s.offsetIndex(35, -1),
            s.offsetIndex(35, 1)}).containsExactly(0, -1, 2, -1);
        assertThat(s.offsetIndex(10, Integer.MAX_VALUE)).isEqualTo(-1);
        assertThat(s.offsetIndex(30, Integer.MIN_VALUE)).isEqualTo(-1);
        assertThat(s.offsetEntry(15, 1)).isEqualTo(Map.entry(20, "v20"));
        assertThat(s.offsetEntry(35, 1)).isNull();
        assertThat(factory.get().offsetIndex(10, 1)).isEqualTo(-1);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("points put out of order are kept in key order, as TreeMap keeps them")
    void outOfOrderBuilding(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = factory.get();
        final TreeMap<Integer, String> tree = new TreeMap<>();
        final Random random = new Random(19);
        for (int i = 0; i < 500; i++) {
            final int k = random.nextInt(1000);
            assertThat(s.put(k, "v" + i)).isEqualTo(tree.put(k, "v" + i));
        }
        assertThat(s).isEqualTo(tree);
        assertThat(keys(s)).isEqualTo(keys(tree));
        assertThat(s.firstKey()).isEqualTo(tree.firstKey());
        assertThat(s.lastKey()).isEqualTo(tree.lastKey());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("put of a key present replaces its value, keeps one point, and returns the old value (#17)")
    void replacingAValue(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20, 30);
        assertThat(s.put(20, "a")).isEqualTo("v20");
        assertThat(s.put(30, "b")).isEqualTo("v30");
        assertThat(s.put(10, "c")).isEqualTo("v10");
        assertThat(s).hasSize(3).containsEntry(10, "c").containsEntry(20, "a").containsEntry(30, "b");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("plainSeries")
    @DisplayName("iterators remove through themselves, both ways, and fail fast after another change")
    void iterators(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        for (final Iterator<Integer> it = s.keySet().iterator(); it.hasNext();) {
            if (it.next() % 2 == 0) {
                it.remove();
            }
        }
        assertThat(keys(s)).containsExactly(1, 3, 5, 7, 9);
        for (final Iterator<Map.Entry<Integer, String>> it = s.descendingMap().entrySet().iterator();
             it.hasNext();) {
            if (it.next().getKey() > 4) {
                it.remove();
            }
        }
        assertThat(keys(s)).containsExactly(1, 3);
        final Iterator<Integer> it = s.keySet().iterator();
        assertThatThrownBy(it::remove).isInstanceOf(IllegalStateException.class);
        it.next();
        s.put(100, "v100");
        assertThatThrownBy(it::next).isInstanceOf(ConcurrentModificationException.class);
        final Iterator<Integer> down = s.descendingKeySet().iterator();
        down.next();
        s.remove(1);
        assertThatThrownBy(down::next).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(down::remove).isInstanceOf(ConcurrentModificationException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("plainSeries")
    @DisplayName("an iterator's entry writes through until a structural change, its own removal included")
    void iteratorEntries(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20, 30);
        final Iterator<Map.Entry<Integer, String>> it = s.entrySet().iterator();
        final Map.Entry<Integer, String> first = it.next();
        assertThat(first.setValue("a")).isEqualTo("v10");
        assertThat(s.get(10)).isEqualTo("a");
        s.setValueAt(1, "b");
        assertThat(it.next().getValue()).isEqualTo("b");
        assertThat(first.setValue("c")).isEqualTo("a");
        it.remove();
        assertThatThrownBy(() -> first.setValue("d")).isInstanceOf(ConcurrentModificationException.class);
        assertThat(s).containsExactly(Map.entry(10, "c"), Map.entry(30, "v30"));
        assertThatThrownBy(() -> s.entrySet().iterator().next().setValue(null))
                .isInstanceOf(NullPointerException.class).hasMessage("value");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("index-range views take key bounds, and an end at an end of the series is unbounded")
    void indexRangeViews(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20, 30, 40);
        final Series<Integer, String> middle = s.subSeries(1, 3);
        assertThat(keys(middle)).containsExactly(20, 30);
        assertThat(middle.entryAt(0).getKey()).isEqualTo(20);
        assertThat(middle.indexOfKey(30)).isEqualTo(1);
        final Series<Integer, String> before = s.subSeries(0, 0);
        final Series<Integer, String> after = s.subSeries(4, 4);
        final Series<Integer, String> at = s.subSeries(2, 2);
        final Series<Integer, String> all = s.subSeries(0, 4);
        assertThat(before).isEmpty();
        assertThat(after).isEmpty();
        assertThat(at).isEmpty();
        s.put(5, "v5");
        s.put(50, "v50");
        s.put(25, "v25");
        assertThat(keys(before)).containsExactly(5);
        assertThat(keys(after)).containsExactly(50);
        assertThat(at).isEmpty();
        assertThat(keys(middle)).containsExactly(20, 25, 30);
        assertThat(keys(all)).containsExactly(5, 10, 20, 25, 30, 40, 50);
        assertThatThrownBy(() -> at.put(30, "x")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> s.subSeries(2, 1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> s.subSeries(0, 8)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThat(keys(s.subSeries(1, 3).subSeries(1, 2))).containsExactly(20);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("key-range views and views of views keep their bounds and refuse keys outside them")
    void keyRangeViews(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20, 30, 40, 50);
        final Series<Integer, String> mid = s.subMap(20, true, 40, true);
        assertThat(keys(mid)).containsExactly(20, 30, 40);
        assertThat(keys(mid.subMap(25, true, 40, true))).containsExactly(30, 40);
        assertThatThrownBy(() -> mid.subMap(25, 45)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("toKey out of range");
        assertThat(keys(s.headMap(30))).containsExactly(10, 20);
        assertThat(keys(s.tailMap(30, false))).containsExactly(40, 50);
        assertThatThrownBy(() -> s.headMap(20).tailMap(25)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("fromKey out of range");
        assertThatThrownBy(() -> s.subMap(30, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> mid.put(50, "x")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("key out of range");
        assertThat(mid.get(50)).isNull();
        assertThat(mid.remove(10)).isNull();
        assertThat(mid.containsKey(50)).isFalse();
        mid.put(35, "v35");
        assertThat(s.get(35)).isEqualTo("v35");
        assertThat(mid.valueAsOf(60)).isEqualTo("v40");
        assertThat(mid.valueAsOf(15)).isNull();
        assertThat(mid.ceilingIndex(45)).isEqualTo(mid.size());
        mid.clear();
        assertThat(keys(s)).containsExactly(10, 50);
        assertThat(mid).isEmpty();
        assertThat(s.navigableKeySet().subSet(10, true, 50, false)).containsExactly(10);
        assertThat(s.navigableKeySet().descendingSet()).containsExactly(50, 10);
        assertThat(s.descendingKeySet().headSet(10)).containsExactly(50);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("a descending view reads by position from the last point, in the reversed order")
    void descendingViews(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20, 30);
        final Series<Integer, String> d = s.descendingMap();
        assertThat(d.entryAt(0)).isEqualTo(Map.entry(30, "v30"));
        assertThat(d.firstKey()).isEqualTo(30);
        assertThat(d.floorKey(25)).isEqualTo(30);
        assertThat(d.valueAsOf(25)).isEqualTo("v30");
        assertThat(d.valueAsOf(35)).isNull();
        assertThat(new int[] {d.lowerIndex(20), d.floorIndex(20), d.ceilingIndex(20), d.higherIndex(20),
            d.indexOfKey(25), d.indexOfKey(5)}).containsExactly(0, 1, 1, 2, -2, -4);
        assertThat(d.comparator()).isNotNull();
        assertThat(d.comparator().compare(1, 2)).isPositive();
        assertThat(keys(d.subSeries(1, 3))).containsExactly(20, 10);
        assertThat(keys(d.headMap(20))).containsExactly(30);
        assertThat(keys(d.descendingMap())).containsExactly(10, 20, 30);
        assertThat(d.reversed().firstKey()).isEqualTo(10);
        assertThat(d.pollFirstEntry()).isEqualTo(Map.entry(30, "v30"));
        assertThat(keys(s)).containsExactly(10, 20);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("nulls are refused, each naming its argument")
    void nullsRefused(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20);
        assertThatThrownBy(() -> s.put(null, "x")).isInstanceOf(NullPointerException.class).hasMessage("key");
        assertThatThrownBy(() -> s.put(30, null)).isInstanceOf(NullPointerException.class).hasMessage("value");
        assertThatThrownBy(() -> s.get(null)).isInstanceOf(NullPointerException.class).hasMessage("key");
        assertThatThrownBy(() -> s.containsKey(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> s.floorEntry(null)).isInstanceOf(NullPointerException.class).hasMessage("key");
        assertThatThrownBy(() -> s.valueAsOf(null)).isInstanceOf(NullPointerException.class).hasMessage("key");
        assertThatThrownBy(() -> s.indexOfKey(null)).isInstanceOf(NullPointerException.class).hasMessage("key");
        assertThatThrownBy(() -> s.subMap(null, 20)).isInstanceOf(NullPointerException.class)
                .hasMessage("fromKey");
        final Map<Integer, String> withNull = new HashMap<>();
        withNull.put(15, "v15");
        withNull.put(16, null);
        assertThatThrownBy(() -> s.putAll(withNull)).isInstanceOf(NullPointerException.class).hasMessage("map");
        assertThat(keys(s)).containsExactly(10, 20);
        assertThat(s.containsValue(null)).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("a series equals a TreeMap with the same points, and so do its views")
    void equalsTreeMap(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 10, 20, 30);
        final TreeMap<Integer, String> tree = new TreeMap<>(s);
        assertThat(s).isEqualTo(tree);
        assertThat(s.hashCode()).isEqualTo(tree.hashCode());
        assertThat(s.toString()).isEqualTo(tree.toString());
        assertThat(s.headMap(30)).isEqualTo(tree.headMap(30));
        assertThat(s.descendingMap()).isEqualTo(tree.descendingMap());
    }

    @Test
    @DisplayName("putAll into an empty view puts each point where it belongs in the series")
    void putAllIntoAnEmptyView() {
        final ParallelArraySeries<Integer, String> s = new ParallelArraySeries<>();
        final TreeMap<Integer, String> reversed = new TreeMap<>(Comparator.reverseOrder());
        reversed.put(1, "a");
        reversed.put(2, "b");
        s.descendingMap().putAll(reversed);
        assertThat(keys(s)).containsExactly(1, 2);
        final SegmentedArraySeries<Integer, String> t = new SegmentedArraySeries<>(4);
        t.put(10, "x");
        t.tailMap(20).putAll(Map.of(30, "c", 25, "d"));
        assertThat(keys(t)).containsExactly(10, 25, 30);
        final ParallelArraySeries<Integer, String> empty = new ParallelArraySeries<>();
        assertThatThrownBy(() -> empty.headMap(5).putAll(Map.of(10, "x")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("key out of range");
        assertThat(empty).isEmpty();
    }

    @Test
    @DisplayName("the constructors take their order as TreeMap's do")
    void constructorOrders() {
        final TreeMap<Integer, String> reversed = new TreeMap<>(Comparator.reverseOrder());
        reversed.putAll(Map.of(1, "a", 2, "b", 3, "c"));
        final Map<Integer, String> asMap = reversed;
        assertThat(keys(new ParallelArraySeries<>(asMap))).containsExactly(1, 2, 3);
        assertThat(keys(new ParallelArraySeries<>(reversed))).containsExactly(3, 2, 1);
        assertThat(new ParallelArraySeries<>(reversed).comparator()).isEqualTo(Comparator.reverseOrder());
        assertThat(keys(new SegmentedArraySeries<>(4, asMap))).containsExactly(1, 2, 3);
        assertThat(keys(new SegmentedArraySeries<>(reversed))).containsExactly(3, 2, 1);
        final Comparator<Integer> byLastDigit = Comparator.comparing(i -> i % 10);
        final ParallelArraySeries<Integer, String> digits = new ParallelArraySeries<>(byLastDigit,
                Map.of(11, "a", 22, "b", 3, "c"));
        assertThat(keys(digits)).containsExactly(11, 22, 3);
        assertThat(digits.comparator()).isSameAs(byLastDigit);
        assertThat(digits.get(1)).isEqualTo("a");
        assertThat(new ParallelArraySeries<Integer, String>().comparator()).isNull();
        assertThatThrownBy(() -> new ParallelArraySeries<Integer, String>((Comparator<Integer>) null))
                .isInstanceOf(NullPointerException.class).hasMessage("comparator");
        assertThatThrownBy(() -> new SegmentedArraySeries<Integer, String>(3))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("segmentLength");
        final Map<Integer, String> withNull = new HashMap<>();
        withNull.put(null, "x");
        assertThatThrownBy(() -> new SegmentedArraySeries<>(withNull)).isInstanceOf(NullPointerException.class)
                .hasMessage("map");
    }

    @Test
    @DisplayName("keys a comparator finds equal keep the first key and the last value")
    void equalKeysFromAMap() {
        final Comparator<Integer> byLastDigit = Comparator.comparing(i -> i % 10);
        final Map<Integer, String> map = new java.util.LinkedHashMap<>();
        map.put(11, "a");
        map.put(21, "b");
        final ParallelArraySeries<Integer, String> s = new ParallelArraySeries<>(byLastDigit, map);
        assertThat(s).hasSize(1);
        assertThat(s.firstEntry()).isEqualTo(Map.entry(11, "b"));
    }

    @Test
    @DisplayName("a key that cannot be compared is refused on the first put and by the views")
    void firstPutCompares() {
        final ParallelArraySeries<Object, String> s = new ParallelArraySeries<>();
        assertThatThrownBy(() -> s.put(new Object(), "x")).isInstanceOf(ClassCastException.class);
        assertThat(s).isEmpty();
        assertThatThrownBy(() -> s.headMap(new Object(), false)).isInstanceOf(ClassCastException.class);
        assertThatThrownBy(() -> s.tailMap(new Object())).isInstanceOf(ClassCastException.class);
    }

    @Test
    @DisplayName("the skeleton refuses a storage that is null or not empty")
    void storageMustBeEmpty() {
        final ParallelArrayStorage<Integer, String> full = new ParallelArrayStorage<>();
        full.append(1, "a");
        assertThatThrownBy(() -> new AbstractSeries<Integer, String>(full, null) { })
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("storageArg");
        assertThatThrownBy(() -> new AbstractSeries<Integer, String>(null, null) { })
                .isInstanceOf(NullPointerException.class).hasMessage("storageArg");
    }

    @Test
    @DisplayName("ParallelArraySeries' capacity can be set and trimmed without changing its points")
    void capacity() {
        final ParallelArraySeries<Integer, String> s = new ParallelArraySeries<>();
        s.ensureCapacity(100);
        s.put(1, "a");
        s.put(2, "b");
        final Iterator<Integer> it = s.keySet().iterator();
        assertThat(it.next()).isEqualTo(1);
        s.trimToSize();
        s.setValueAt(1, "c");
        assertThat(it.next()).isEqualTo(2);
        assertThat(s).containsExactly(Map.entry(1, "a"), Map.entry(2, "c"));
    }

    @Test
    @DisplayName("a LocalDate series' subMap(from, from.plus(period)) is the period's sub-series, as"
            + " DateSeries.subSeries was to be (#9)")
    void dateSubSeriesByPeriod() {
        final ParallelArraySeries<LocalDate, String> s = new ParallelArraySeries<>();
        final LocalDate from = LocalDate.of(2026, 3, 1);
        final List<LocalDate> dates = List.of(LocalDate.of(2026, 2, 28), from, LocalDate.of(2026, 3, 15),
                LocalDate.of(2026, 3, 31), LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 2));
        for (final LocalDate d : dates) {
            s.put(d, d.toString());
        }
        final Series<LocalDate, String> march = s.subMap(from, from.plus(Period.ofMonths(1)));
        assertThat(march.navigableKeySet()).containsExactly(from, LocalDate.of(2026, 3, 15),
                LocalDate.of(2026, 3, 31));
        assertThat(march.valueAt(0)).isEqualTo("2026-03-01");
        march.put(LocalDate.of(2026, 3, 20), "added");
        assertThat(s.get(LocalDate.of(2026, 3, 20))).isEqualTo("added");
        assertThatThrownBy(() -> march.put(LocalDate.of(2026, 4, 1), "x"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("key out of range");
        assertThat(s.get(LocalDate.of(2026, 4, 1))).isEqualTo("2026-04-01");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("plainSeries")
    @DisplayName("the entry set contains an entry only if the series maps its key to its value")
    void entrySetContains(final String name, final Supplier<Series<Integer, String>> factory) {
        final Series<Integer, String> s = fill(factory, 1);
        final Set<?> entries = s.entrySet();
        assertThat(entries.contains(Map.entry(1, "v1"))).isTrue();
        assertThat(entries.contains(Map.entry(1, "other"))).isFalse();
        assertThat(entries.contains(Map.entry(2, "other"))).isFalse();
        assertThat(entries.contains(new AbstractMap.SimpleEntry<Integer, String>(null, "other"))).isFalse();
        assertThat(entries.contains("not an entry")).isFalse();
    }
}
