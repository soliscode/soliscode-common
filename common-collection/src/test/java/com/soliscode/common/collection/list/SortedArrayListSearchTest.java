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

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests [AbstractSortedList]'s searches through [SortedArrayList] (#5): `contains` and `remove(Object)` for the
/// first, a middle and the last element and an absent one, the neighbour methods at the ends of the list, and
/// `headList` and `tailList`, whose bounds come from them.
@DisplayName("SortedArrayList searches")
public class SortedArrayListSearchTest {

    private static SortedArrayList<Integer> tens() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : new int[] {10, 20, 30}) {
            list.add(i);
        }
        return list;
    }

    @Test
    @DisplayName("contains finds the first, a middle and the last element, and not an absent one")
    public void containsFindsEveryElement() {
        final SortedArrayList<Integer> list = tens();
        assertThat(list.contains(10)).as("first").isTrue();
        assertThat(list.contains(20)).as("middle").isTrue();
        assertThat(list.contains(30)).as("last").isTrue();
        assertThat(list.contains(15)).as("absent").isFalse();
        assertThat(new SortedArrayList<Integer>().contains(10)).as("empty").isFalse();
    }

    @Test
    @DisplayName("remove(Object) removes the first element")
    public void removeTheFirstElement() {
        final SortedArrayList<Integer> list = tens();
        assertThat(list.remove(Integer.valueOf(10))).isTrue();
        assertThat(list).containsExactly(20, 30);
    }

    @Test
    @DisplayName("remove(Object) removes a middle and the last element, and leaves the list for an absent one")
    public void removeOtherElements() {
        final SortedArrayList<Integer> list = tens();
        assertThat(list.remove(Integer.valueOf(15))).isFalse();
        assertThat(list).containsExactly(10, 20, 30);
        assertThat(list.remove(Integer.valueOf(20))).isTrue();
        assertThat(list).containsExactly(10, 30);
        assertThat(list.remove(Integer.valueOf(30))).isTrue();
        assertThat(list).containsExactly(10);
    }

    @Test
    @DisplayName("the neighbour methods find the elements at the ends, and null past them")
    public void neighboursAtTheEnds() {
        final SortedArrayList<Integer> list = tens();
        assertThat(list.floor(10)).isEqualTo(10);
        assertThat(list.higher(10)).isEqualTo(20);
        assertThat(list.lower(10)).isNull();
        assertThat(list.ceiling(30)).isEqualTo(30);
        assertThat(list.lower(30)).isEqualTo(20);
        assertThat(list.higher(30)).isNull();
        assertThat(List.of(list.lowerIndex(25), list.floorIndex(25), list.ceilingIndex(25), list.higherIndex(25)))
                .containsExactly(1, 1, 2, 2);
    }

    @Test
    @DisplayName("headList ends at a present, an absent, a first and a past-the-end bound, exclusive or inclusive")
    public void headListBounds() {
        final SortedArrayList<Integer> list = tens();
        assertThat(list.headList(20)).containsExactly(10);
        assertThat(list.headList(20, true)).containsExactly(10, 20);
        assertThat(list.headList(15)).containsExactly(10);
        assertThat(list.headList(15, true)).containsExactly(10);
        assertThat(list.headList(5)).isEmpty();
        assertThat(list.headList(10, true)).containsExactly(10);
        assertThat(list.headList(35)).containsExactly(10, 20, 30);
        assertThat(list.headList(30, true)).containsExactly(10, 20, 30);
    }

    @Test
    @DisplayName("tailList starts at a present, an absent, a before-the-start and a last bound, inclusive or not")
    public void tailListBounds() {
        final SortedArrayList<Integer> list = tens();
        assertThat(list.tailList(20)).containsExactly(20, 30);
        assertThat(list.tailList(20, false)).containsExactly(30);
        assertThat(list.tailList(25)).containsExactly(30);
        assertThat(list.tailList(25, false)).containsExactly(30);
        assertThat(list.tailList(5)).containsExactly(10, 20, 30);
        assertThat(list.tailList(10, false)).containsExactly(20, 30);
        assertThat(list.tailList(30, false)).isEmpty();
        assertThat(list.tailList(35)).isEmpty();
    }
}
