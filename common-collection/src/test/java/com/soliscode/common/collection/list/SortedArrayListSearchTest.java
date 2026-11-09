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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests [AbstractSortedList]'s searches through [SortedArrayList] (#5): `contains` and `remove(Object)` for the
/// first, a middle and the last element and an absent one, the neighbour methods at the ends of the list, and
/// `headList` and `tailList`, whose bounds come from them; and (#15) `indexOf` and `lastIndexOf`, the range views
/// `subList(E, E)` and `subList(E, boolean, E, boolean)`, and removing by index from a sub-list.
@DisplayName("SortedArrayList searches")
public class SortedArrayListSearchTest {

    private static SortedArrayList<Integer> tens() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : new int[] {10, 20, 30}) {
            list.add(i);
        }
        return list;
    }

    private static SortedArrayList<Integer> of(final int... elements) {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : elements) {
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

    @Test
    @DisplayName("indexOf and lastIndexOf find the first, a middle and the last element, and not an absent one")
    public void indexOfEveryElement() {
        final SortedArrayList<Integer> list = of(10, 20, 30, 40, 50);
        assertThat(list.indexOf(10)).as("indexOf first").isZero();
        assertThat(list.indexOf(30)).as("indexOf middle").isEqualTo(2);
        assertThat(list.indexOf(50)).as("indexOf last").isEqualTo(4);
        assertThat(list.indexOf(25)).as("indexOf absent").isEqualTo(-1);
        assertThat(list.lastIndexOf(10)).as("lastIndexOf first").isZero();
        assertThat(list.lastIndexOf(30)).as("lastIndexOf middle").isEqualTo(2);
        assertThat(list.lastIndexOf(50)).as("lastIndexOf last").isEqualTo(4);
        assertThat(list.lastIndexOf(25)).as("lastIndexOf absent").isEqualTo(-1);
        assertThat(new SortedArrayList<Integer>().indexOf(10)).as("indexOf empty").isEqualTo(-1);
        assertThat(new SortedArrayList<Integer>().lastIndexOf(10)).as("lastIndexOf empty").isEqualTo(-1);
        assertThat(list.indexOf("x")).as("indexOf another type").isEqualTo(-1);
        assertThat(list.lastIndexOf("x")).as("lastIndexOf another type").isEqualTo(-1);
    }

    @Test
    @DisplayName("indexOf and lastIndexOf find the first and last of duplicates, at the ends and in the middle")
    public void indexOfDuplicates() {
        final SortedArrayList<Integer> middle = of(10, 20, 20, 20, 30);
        assertThat(middle.indexOf(20)).isEqualTo(1);
        assertThat(middle.lastIndexOf(20)).isEqualTo(3);
        final SortedArrayList<Integer> ends = of(10, 10, 10, 20, 30, 30);
        assertThat(ends.indexOf(10)).isZero();
        assertThat(ends.lastIndexOf(10)).isEqualTo(2);
        assertThat(ends.indexOf(30)).isEqualTo(4);
        assertThat(ends.lastIndexOf(30)).isEqualTo(5);
        final SortedArrayList<Integer> same = of(7, 7, 7);
        assertThat(same.indexOf(7)).isZero();
        assertThat(same.lastIndexOf(7)).isEqualTo(2);
    }

    @Test
    @DisplayName("indexOf and lastIndexOf match the elements the comparator ranks equal, as contains does")
    public void indexOfUsesTheComparator() {
        final SortedArrayList<String> list = new SortedArrayList<>(String.CASE_INSENSITIVE_ORDER);
        list.add("b");
        list.add("A");
        list.add("a");
        list.add("c");
        assertThat(list.indexOf("a")).isZero();
        assertThat(list.indexOf("A")).isZero();
        assertThat(list.lastIndexOf("A")).isEqualTo(1);
        assertThat(list.indexOf("B")).isEqualTo(2);
        assertThat(list.lastIndexOf("B")).isEqualTo(2);
        assertThat(list.contains("B")).isTrue();
        assertThat(list.indexOf("d")).isEqualTo(-1);
    }

    @Test
    @DisplayName("subList(E, E) runs from its first bound to before its second, present, absent or past the ends")
    public void subListByElement() {
        final SortedArrayList<Integer> list = of(10, 20, 30, 40, 50);
        assertThat(list.subList(Integer.valueOf(20), Integer.valueOf(40))).containsExactly(20, 30);
        assertThat(list.subList(Integer.valueOf(15), Integer.valueOf(45))).containsExactly(20, 30, 40);
        assertThat(list.subList(Integer.valueOf(5), Integer.valueOf(55))).containsExactly(10, 20, 30, 40, 50);
        assertThat(list.subList(Integer.valueOf(10), Integer.valueOf(50))).containsExactly(10, 20, 30, 40);
        assertThat(list.subList(Integer.valueOf(5), Integer.valueOf(10))).isEmpty();
        assertThat(list.subList(Integer.valueOf(55), Integer.valueOf(60))).isEmpty();
        assertThat(list.subList(Integer.valueOf(30), Integer.valueOf(30))).isEmpty();
        assertThat(list.subList(Integer.valueOf(25), Integer.valueOf(25))).isEmpty();
    }

    @Test
    @DisplayName("subList(E, boolean, E, boolean) includes or leaves out each bound as asked")
    public void subListByElementInclusive() {
        final SortedArrayList<Integer> list = of(10, 20, 30, 40, 50);
        assertThat(list.subList(20, true, 40, true)).containsExactly(20, 30, 40);
        assertThat(list.subList(20, false, 40, true)).containsExactly(30, 40);
        assertThat(list.subList(20, true, 40, false)).containsExactly(20, 30);
        assertThat(list.subList(20, false, 40, false)).containsExactly(30);
        assertThat(list.subList(10, true, 50, true)).containsExactly(10, 20, 30, 40, 50);
        assertThat(list.subList(10, false, 50, false)).containsExactly(20, 30, 40);
        assertThat(list.subList(15, false, 45, true)).containsExactly(20, 30, 40);
        assertThat(list.subList(5, false, 55, false)).containsExactly(10, 20, 30, 40, 50);
        assertThat(list.subList(30, true, 30, true)).containsExactly(30);
        assertThat(list.subList(30, true, 30, false)).isEmpty();
        assertThat(list.subList(30, false, 30, true)).isEmpty();
        assertThat(list.subList(30, false, 30, false)).isEmpty();
        assertThat(of(10, 20, 20, 20, 30).subList(20, true, 20, true)).containsExactly(20, 20, 20);
    }

    @Test
    @DisplayName("subList by element throws IllegalArgumentException only when from is after to")
    public void subListFromAfterTo() {
        final SortedArrayList<Integer> list = of(10, 20, 30, 40, 50);
        assertThatThrownBy(() -> list.subList(Integer.valueOf(40), Integer.valueOf(20)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> list.subList(40, true, 20, true)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> list.subList(26, false, 25, false)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SortedArrayList<Integer>().subList(Integer.valueOf(2), Integer.valueOf(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new SortedArrayList<Integer>().subList(Integer.valueOf(1), Integer.valueOf(2))).isEmpty();
    }

    @Test
    @DisplayName("a range view by element is backed by the list")
    public void subListByElementIsAView() {
        final SortedArrayList<Integer> list = of(10, 20, 30, 40, 50);
        final SortedList<Integer> view = list.subList(20, true, 40, true);
        assertThat(view.remove(1)).isEqualTo(30);
        assertThat(view).containsExactly(20, 40);
        assertThat(list).containsExactly(10, 20, 40, 50);
    }

    @Test
    @DisplayName("SubList.remove(int) removes that index of the sub-list, and its bounds follow")
    public void subListRemoveByIndex() {
        final SortedArrayList<Integer> list = of(10, 20, 30, 40, 50);
        final SortedList<Integer> sub = list.subList(1, 4);
        assertThat(sub.remove(1)).isEqualTo(30);
        assertThat(list).containsExactly(10, 20, 40, 50);
        assertThat(sub).containsExactly(20, 40);
        assertThat(sub.remove(0)).isEqualTo(20);
        assertThat(list).containsExactly(10, 40, 50);
        assertThat(sub).containsExactly(40);
        assertThat(sub.remove(0)).isEqualTo(40);
        assertThat(list).containsExactly(10, 50);
        assertThat(sub).isEmpty();
        assertThatThrownBy(() -> sub.remove(0)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    @DisplayName("SubList.remove(Object) and clear remove only inside the sub-list, and its bounds follow")
    public void subListRemoveByElementAndClear() {
        final SortedArrayList<Integer> list = of(20, 20, 30, 40, 50);
        final SortedList<Integer> sub = list.subList(1, 4);
        assertThat(sub.remove(Integer.valueOf(20))).isTrue();
        assertThat(list).containsExactly(20, 30, 40, 50);
        assertThat(sub).containsExactly(30, 40);
        assertThat(sub.remove(Integer.valueOf(50))).isFalse();
        assertThat(sub.remove(Integer.valueOf(20))).isFalse();
        assertThat(list).containsExactly(20, 30, 40, 50);
        sub.clear();
        assertThat(sub).isEmpty();
        assertThat(list).containsExactly(20, 50);
    }

    @Test
    @DisplayName("a sub-list's subList(int, int) takes indexes into the sub-list, empty ranges at either end included")
    public void subListOfSubList() {
        final SortedArrayList<Integer> list = of(10, 20, 30, 40, 50);
        final SortedList<Integer> sub = list.subList(1, 4);
        assertThat(sub.subList(1, 3)).containsExactly(30, 40);
        assertThat(sub.subList(0, 0)).isEmpty();
        assertThat(sub.subList(3, 3)).isEmpty();
        assertThat(sub.subList(0, 3)).containsExactly(20, 30, 40);
        assertThatThrownBy(() -> sub.subList(0, 4)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> sub.subList(2, 1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> sub.subList(-1, 1)).isInstanceOf(IndexOutOfBoundsException.class);
    }
}
