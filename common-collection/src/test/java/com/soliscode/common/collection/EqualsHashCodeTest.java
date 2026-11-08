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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.series.ArraySeries;
import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;

/// The `Object` contract for `equals` and `hashCode`: objects that are equal have the same hash code. A
/// `List` follows the `java.util.List` contract: it equals any list with the same elements in the same order,
/// and its hash code is the one `List.hashCode` defines.
@DisplayName("equals and hashCode agree")
public class EqualsHashCodeTest {

    @Test
    @DisplayName("equal ArraySeries have the same hash code")
    public void equalArraySeriesHaveTheSameHashCode() {
        final ArraySeries<Integer, Double> a = new ArraySeries<>();
        final ArraySeries<Integer, Double> b = new ArraySeries<>();
        a.add(1, 2.0);
        a.add(3, 4.0);
        b.add(1, 2.0);
        b.add(3, 4.0);

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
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
