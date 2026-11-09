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

package com.soliscode.common.collection.list;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests that [SortedArrayList]'s insertions keep it sorted (#14): `add(E)`, `add(int, E)` with the right index and
/// with a wrong one, and `set(int, E)`, for an element that belongs at the start, in the middle or at the end, or is
/// equal to one already there. The parameterised cases and the `set` test start from `[10, 20, 30, 40, 50]`, with
/// each expected list written out; the random test compares with a copy sorted by the JDK.
@DisplayName("SortedArrayList insertions")
public class SortedArrayListTest {

    private static SortedArrayList<Integer> tens() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : new int[] {10, 20, 30, 40, 50}) {
            list.add(i);
        }
        return list;
    }

    private static Arguments op(final String name, final Consumer<SortedArrayList<Integer>> change,
                                final List<Integer> expected) {
        return Arguments.of(name, change, expected);
    }

    static Stream<Arguments> insertions() {
        return Stream.of(
                op("add(5) belongs at the start", l -> l.add(5), List.of(5, 10, 20, 30, 40, 50)),
                op("add(25) belongs in the middle", l -> l.add(25), List.of(10, 20, 25, 30, 40, 50)),
                op("add(55) belongs at the end", l -> l.add(55), List.of(10, 20, 30, 40, 50, 55)),
                op("add(30) is equal to an element", l -> l.add(30), List.of(10, 20, 30, 30, 40, 50)),

                op("add(4, 5), a wrong index, belongs at the start", l -> l.add(4, 5),
                        List.of(5, 10, 20, 30, 40, 50)),
                op("add(0, 25), a wrong index, belongs in the middle", l -> l.add(0, 25),
                        List.of(10, 20, 25, 30, 40, 50)),
                op("add(0, 55), a wrong index, belongs at the end", l -> l.add(0, 55),
                        List.of(10, 20, 30, 40, 50, 55)),
                op("add(0, 30), a wrong index, is equal to an element", l -> l.add(0, 30),
                        List.of(10, 20, 30, 30, 40, 50)),

                op("add(0, 5), the right index, at the start", l -> l.add(0, 5), List.of(5, 10, 20, 30, 40, 50)),
                op("add(2, 25), the right index, in the middle", l -> l.add(2, 25),
                        List.of(10, 20, 25, 30, 40, 50)),
                op("add(5, 55), the right index, at the end", l -> l.add(5, 55), List.of(10, 20, 30, 40, 50, 55)),
                op("add(2, 30), the right index, equal to an element", l -> l.add(2, 30),
                        List.of(10, 20, 30, 30, 40, 50)),

                op("set(4, 5) moves to the start", l -> l.set(4, 5), List.of(5, 10, 20, 30, 40)),
                op("set(0, 35) moves to the middle", l -> l.set(0, 35), List.of(20, 30, 35, 40, 50)),
                op("set(0, 55) moves to the end", l -> l.set(0, 55), List.of(20, 30, 40, 50, 55)),
                op("set(0, 30) is equal to an element", l -> l.set(0, 30), List.of(20, 30, 30, 40, 50)),
                op("set(2, 25) stays in place", l -> l.set(2, 25), List.of(10, 20, 25, 40, 50)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("insertions")
    @DisplayName("an insertion keeps the list sorted")
    public void insertionKeepsTheListSorted(final String name, final Consumer<SortedArrayList<Integer>> change,
                                            final List<Integer> expected) {
        final SortedArrayList<Integer> list = tens();
        change.accept(list);
        assertThat(list).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("set returns the element it replaced, whether or not the new one moves")
    public void setReturnsTheReplacedElement() {
        final SortedArrayList<Integer> list = tens();
        assertThat(list.set(2, 25)).isEqualTo(30);
        assertThat(list.set(0, 45)).isEqualTo(10);
        assertThat(list).containsExactly(20, 25, 40, 45, 50);
    }

    @Test
    @DisplayName("add to an empty list, with any index, gives the one element")
    public void addToAnEmptyList() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        list.add(0, 7);
        assertThat(list).containsExactly(7);
    }

    @Test
    @DisplayName("elements added in random order, with add(E) and with wrong indexes, end up sorted")
    public void randomInsertionsEndUpSorted() {
        final Random random = new Random(14);
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        final List<Integer> added = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            final int value = random.nextInt(200);
            if (i % 2 == 0) {
                list.add(value);
            } else {
                list.add(random.nextInt(list.size() + 1), value);
            }
            added.add(value);
        }
        added.sort(null);
        assertThat(list).containsExactlyElementsOf(added);
    }
}
