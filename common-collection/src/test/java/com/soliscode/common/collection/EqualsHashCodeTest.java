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

package com.soliscode.common.collection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.series.ParallelArraySeries;
import com.soliscode.common.collection.series.SegmentedArraySeries;
import com.soliscode.common.collection.series.Series;
import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;

/// The `Object` contract for `equals` and `hashCode`: objects that are equal have the same hash code. A
/// `List` follows the `java.util.List` contract: it equals any list with the same elements in the same order,
/// and its hash code is the one `List.hashCode` defines.
@DisplayName("equals and hashCode agree")
public class EqualsHashCodeTest {

    @Test
    @DisplayName("series equal a TreeMap with the same points and have its hash code")
    public void seriesEqualATreeMapWithTheSamePoints() {
        final Map<Integer, Double> tree = new TreeMap<>(Map.of(1, 2.0, 3, 4.0));
        final Series<Integer, Double> parallel = new ParallelArraySeries<>();
        final Series<Integer, Double> segmented = new SegmentedArraySeries<>();
        parallel.put(3, 4.0);
        parallel.put(1, 2.0);
        segmented.put(1, 2.0);
        segmented.put(3, 4.0);

        assertThat(parallel).isEqualTo(tree).isEqualTo(segmented);
        assertThat(tree.equals(parallel)).isTrue();
        assertThat(parallel.hashCode()).isEqualTo(tree.hashCode()).isEqualTo(segmented.hashCode());
    }

    @Test
    @DisplayName("equal SortedArrayLists have the same hash code")
    public void equalSortedArrayListsHaveTheSameHashCode() {
        final SortedArrayList<Integer> a = new SortedArrayList<>(List.of(3, 1, 2), Integer::compare);
        final SortedArrayList<Integer> b = new SortedArrayList<>(List.of(2, 3, 1), Integer::compare);

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode()).isEqualTo(List.of(1, 2, 3).hashCode());
    }

    @Test
    @DisplayName("a SortedArrayList equals an ArrayList with the same elements, both ways, and has its hash code")
    public void sortedArrayListEqualsAnArrayListWithTheSameElements() {
        final SortedArrayList<Integer> sorted = new SortedArrayList<>(List.of(3, 1, 2));
        final List<Integer> array = new ArrayList<>(List.of(1, 2, 3));

        assertThat(sorted.equals(array)).isTrue();
        assertThat(array.equals(sorted)).isTrue();
        assertThat(sorted.hashCode()).isEqualTo(array.hashCode());
    }

    @Test
    @DisplayName("a SortedArrayList does not equal a list with other elements or another order, either way")
    public void sortedArrayListDoesNotEqualADifferentList() {
        final SortedArrayList<Integer> sorted = new SortedArrayList<>(List.of(1, 2, 3));

        for (final List<Integer> other : List.of(List.of(3, 2, 1), List.of(1, 2), List.of(1, 2, 3, 4))) {
            assertThat(sorted.equals(other)).as("%s", other).isFalse();
            assertThat(other.equals(sorted)).as("%s", other).isFalse();
        }
        assertThat(sorted.equals(Set.of(1, 2, 3))).isFalse();
    }

    @Test
    @DisplayName("a sub-list of a SortedArrayList equals an ArrayList with its elements, both ways")
    public void sortedArrayListSubListEqualsAnArrayList() {
        final List<Integer> sub = new SortedArrayList<>(List.of(1, 2, 3, 4)).subList(1, 3);
        final List<Integer> array = new ArrayList<>(List.of(2, 3));

        assertThat(sub.equals(array)).isTrue();
        assertThat(array.equals(sub)).isTrue();
        assertThat(sub.hashCode()).isEqualTo(array.hashCode());
    }

    @Test
    @DisplayName("a reversed view equals the list of its elements in reverse order")
    public void reversedViewEqualsTheReversedList() {
        final List<Integer> view = Views.reverseList(new ArrayList<>(List.of(1, 2, 3)));

        assertThat(view.equals(List.of(3, 2, 1))).isTrue();
        assertThat(List.of(3, 2, 1).equals(view)).isTrue();
        assertThat(view.hashCode()).isEqualTo(List.of(3, 2, 1).hashCode());
    }

    @Test
    @DisplayName("a reversed view does not equal the list it reverses")
    public void reversedViewDoesNotEqualTheOriginal() {
        final List<Integer> view = Views.reverseList(new ArrayList<>(List.of(1, 2, 3)));

        assertThat(view.equals(List.of(1, 2, 3))).isFalse();
    }
}
