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

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests [ListOps]' four neighbour searches (#5): `binaryLowerIndexSearch`, `binaryFloorIndexSearch`,
/// `binaryCeilingIndexSearch` and `binaryHigherIndexSearch`, for keys that are present, absent, before the first
/// element and after the last, for duplicates, and for elements equal under the comparator but not by `equals`.
/// Each expected index is written out.
@DisplayName("ListOps neighbour searches")
public class ListOpsTest {

    private static final List<Integer> TENS = List.of(10, 20, 30);
    private static final List<Integer> DUPLICATES = List.of(10, 20, 20, 20, 30);

    private static Arguments search(final List<Integer> list, final int key, final int lower, final int floor,
                                    final int ceiling, final int higher) {
        return Arguments.of(list, key, lower, floor, ceiling, higher);
    }

    static Stream<Arguments> searches() {
        return Stream.of(
                search(TENS, 5, -1, -1, 0, 0),
                search(TENS, 10, -1, 0, 0, 1),
                search(TENS, 15, 0, 0, 1, 1),
                search(TENS, 20, 0, 1, 1, 2),
                search(TENS, 25, 1, 1, 2, 2),
                search(TENS, 30, 1, 2, 2, 3),
                search(TENS, 35, 2, 2, 3, 3),
                search(DUPLICATES, 10, -1, 0, 0, 1),
                search(DUPLICATES, 20, 0, 3, 1, 4),
                search(DUPLICATES, 30, 3, 4, 4, 5),
                search(List.of(), 10, -1, -1, 0, 0));
    }

    @ParameterizedTest(name = "{0}, key {1}")
    @MethodSource("searches")
    @DisplayName("each search returns the index of the neighbour it names")
    public void searchesReturnTheNeighbourIndex(final List<Integer> list, final int key, final int lower,
                                                final int floor, final int ceiling, final int higher) {
        final Comparator<Integer> order = Comparator.naturalOrder();
        assertThat(ListOps.binaryLowerIndexSearch(list, key, order)).as("lower").isEqualTo(lower);
        assertThat(ListOps.binaryFloorIndexSearch(list, key, order)).as("floor").isEqualTo(floor);
        assertThat(ListOps.binaryCeilingIndexSearch(list, key, order)).as("ceiling").isEqualTo(ceiling);
        assertThat(ListOps.binaryHigherIndexSearch(list, key, order)).as("higher").isEqualTo(higher);

        assertThat(ListOps.binaryLowerIndexSearch(list, key)).as("lower, natural order").isEqualTo(lower);
        assertThat(ListOps.binaryFloorIndexSearch(list, key)).as("floor, natural order").isEqualTo(floor);
        assertThat(ListOps.binaryCeilingIndexSearch(list, key)).as("ceiling, natural order").isEqualTo(ceiling);
        assertThat(ListOps.binaryHigherIndexSearch(list, key)).as("higher, natural order").isEqualTo(higher);
    }

    @Test
    @DisplayName("duplicates are found under the comparator, not by equals")
    public void duplicatesAreFoundUnderTheComparator() {
        final List<String> list = List.of("a", "B", "b", "B", "c");
        final Comparator<String> order = String.CASE_INSENSITIVE_ORDER;
        assertThat(ListOps.binaryLowerIndexSearch(list, "b", order)).isZero();
        assertThat(ListOps.binaryFloorIndexSearch(list, "b", order)).isEqualTo(3);
        assertThat(ListOps.binaryCeilingIndexSearch(list, "b", order)).isEqualTo(1);
        assertThat(ListOps.binaryHigherIndexSearch(list, "b", order)).isEqualTo(4);
    }

    @Test
    @DisplayName("a search of part of the list looks only in that part")
    public void rangeSearchLooksOnlyInTheRange() {
        final List<Integer> list = List.of(10, 20, 30, 40, 50);
        // The range [1, 4) holds 20, 30 and 40.
        assertThat(ListOps.binaryLowerIndexSearch(list, 30, 1, 4)).isEqualTo(1);
        assertThat(ListOps.binaryFloorIndexSearch(list, 30, 1, 4)).isEqualTo(2);
        assertThat(ListOps.binaryCeilingIndexSearch(list, 30, 1, 4)).isEqualTo(2);
        assertThat(ListOps.binaryHigherIndexSearch(list, 30, 1, 4)).isEqualTo(3);

        assertThat(ListOps.binaryLowerIndexSearch(list, 20, 1, 4)).as("no lower in the range").isEqualTo(-1);
        assertThat(ListOps.binaryFloorIndexSearch(list, 15, 1, 4)).as("no floor in the range").isEqualTo(-1);
        assertThat(ListOps.binaryCeilingIndexSearch(list, 45, 1, 4)).as("no ceiling in the range").isEqualTo(5);
        assertThat(ListOps.binaryHigherIndexSearch(list, 40, 1, 4)).as("no higher in the range").isEqualTo(5);
        assertThat(ListOps.binaryLowerIndexSearch(list, 55, 1, 4)).as("lower past the range").isEqualTo(3);
        assertThat(ListOps.binaryCeilingIndexSearch(list, 5, 1, 4)).as("ceiling before the range").isEqualTo(1);
    }

    @Test
    @DisplayName("a range outside the list, or a null key, is refused")
    public void invalidArgumentsAreRefused() {
        final List<Integer> list = List.of(10, 20, 30);
        final Comparator<Integer> order = Comparator.naturalOrder();
        assertThatThrownBy(() -> ListOps.binaryCeilingIndexSearch(list, 20, order, 2, 1))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> ListOps.binaryFloorIndexSearch(list, 20, order, 0, 4))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> ListOps.binaryLowerIndexSearch(list, null, order))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("e");
    }

    @Test
    @DisplayName("binarySearch over a range finds a key in it, and gives the insertion point of one that is not")
    void binarySearchOverRange() {
        final List<Integer> l = List.of(10, 20, 30, 40, 50);
        final Comparator<Integer> c = Comparator.naturalOrder();
        assertThat(ListOps.binarySearch(l, 20, c, 1, 4)).isEqualTo(1);
        assertThat(ListOps.binarySearch(l, 40, c, 1, 4)).isEqualTo(3);
        assertThat(ListOps.binarySearch(l, 35, c, 1, 4)).isEqualTo(-4);
        assertThat(ListOps.binarySearch(l, 10, c, 1, 4)).isEqualTo(-2);
        assertThat(ListOps.binarySearch(l, 50, c, 1, 4)).isEqualTo(-5);
        assertThat(ListOps.binarySearch(l, 30, c, 2, 2)).isEqualTo(-3);
    }
}
