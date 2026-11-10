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

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.common.collection.Compare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests that [SortedArrayList] refuses a `null` element (#23): every method that stores an element throws
/// `NullPointerException` naming the argument, on an empty list and on a non-empty one, and leaves the list as it
/// was; so do the constructors that take a collection.
@DisplayName("SortedArrayList refuses null elements")
public class SortedArrayListNullTest {

    private static final String NULL_IN_C = "c contains a null element";

    private static Arguments op(final String name, final Consumer<SortedArrayList<Integer>> change,
                                final String message) {
        return Arguments.of(name, change, message);
    }

    static Stream<Arguments> nullInsertions() {
        final List<Integer> withNull = Arrays.asList(15, null, 25);
        return Stream.of(
                op("add(null)", l -> l.add(null), "element"),
                op("add(0, null)", l -> l.add(0, null), "element"),
                op("add(size(), null)", l -> l.add(l.size(), null), "element"),
                op("set(0, null)", l -> l.set(0, null), "element"),
                op("addAll(c) with a null in c", l -> l.addAll(withNull), NULL_IN_C),
                op("addAll(0, c) with a null in c", l -> l.addAll(0, withNull), NULL_IN_C),
                op("addAll(null)", l -> l.addAll(null), "c"),
                op("addAll(0, null)", l -> l.addAll(0, null), "c"));
    }

    static Stream<Arguments> nullInsertionsOnEachList() {
        return nullInsertions().flatMap(a -> Stream.of(
                Arguments.of("empty list: " + a.get()[0], List.of(), a.get()[1], a.get()[2]),
                Arguments.of("[10, 20, 30]: " + a.get()[0], List.of(10, 20, 30), a.get()[1], a.get()[2])));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullInsertionsOnEachList")
    @DisplayName("storing a null throws NullPointerException naming the argument and leaves the list unchanged")
    public void nullIsRefused(final String name, final List<Integer> start,
                              final Consumer<SortedArrayList<Integer>> change, final String message) {
        final SortedArrayList<Integer> list = new SortedArrayList<>(start);
        assertThatThrownBy(() -> change.accept(list))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(message);
        assertThat(list).containsExactlyElementsOf(start);
    }

    @Test
    @DisplayName("an empty list that refused add(null) still takes elements and finds them")
    public void emptyListStillWorksAfterRefusingNull() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        assertThatThrownBy(() -> list.add(null)).isInstanceOf(NullPointerException.class);
        list.add(5);
        list.add(3);
        assertThat(list).containsExactly(3, 5);
        assertThat(list.contains(5)).isTrue();
    }

    @Test
    @DisplayName("the constructors that take a collection refuse one containing null, naming the argument")
    public void collectionConstructorsRefuseNull() {
        final List<Integer> withNull = Arrays.asList(1, null, 3);
        assertThatThrownBy(() -> new SortedArrayList<>(withNull))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(NULL_IN_C);
        assertThatThrownBy(() -> new SortedArrayList<>(withNull, Comparator.<Integer>naturalOrder()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(NULL_IN_C);
    }

    @Test
    @DisplayName("a list whose comparator orders null still refuses it")
    public void nullIsRefusedWhateverTheComparator() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(1, 2), Compare.naturalOrderNullsFirst());
        assertThatThrownBy(() -> list.add(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("element");
        assertThat(list).containsExactly(1, 2);
    }

    @Test
    @DisplayName("addAll of the list itself adds each element once")
    public void addAllOfItself() {
        // Counts the insertions, so that a regression fails at once instead of adding forever.
        final SortedArrayList<Integer> list = new SortedArrayList<>() {
            private int adds;

            @Override
            public void add(final int index, final Integer element) {
                if (++adds > 10) {
                    throw new AssertionError("addAll(list) did not stop");
                }
                super.add(index, element);
            }
        };
        list.add(10);
        list.add(20);
        list.addAll(list);
        assertThat(list).containsExactly(10, 10, 20, 20);
    }
}
