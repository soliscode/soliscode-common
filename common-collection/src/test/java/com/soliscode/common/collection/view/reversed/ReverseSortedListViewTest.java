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

package com.soliscode.common.collection.view.reversed;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.list.SortedList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests [ReverseSortedListView], as `SortedList.descendingList` returns it (#25): the neighbour indexes and
/// `search` give indexes into the reversed view, and the range views by index and by element give the elements
/// the view's (descending) order puts in them.
@DisplayName("ReverseSortedListView")
public class ReverseSortedListViewTest {

    /// A reversed view of a sorted list of the elements.
    private static SortedList<Integer> reversed(final int... elements) {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : elements) {
            list.add(i);
        }
        return list.descendingList();
    }

    @Test
    @DisplayName("the neighbour indexes are indexes into the view, with -1 or the size where there is none")
    public void neighbourIndexes() {
        final SortedList<Integer> view = reversed(10, 20, 30);
        assertThat(view).containsExactly(30, 20, 10);
        assertThat(List.of(view.lowerIndex(30), view.lowerIndex(20), view.lowerIndex(10))).containsExactly(-1, 0, 1);
        assertThat(List.of(view.floorIndex(30), view.floorIndex(20), view.floorIndex(10))).containsExactly(0, 1, 2);
        assertThat(List.of(view.ceilingIndex(30), view.ceilingIndex(20), view.ceilingIndex(10)))
                .containsExactly(0, 1, 2);
        assertThat(List.of(view.higherIndex(30), view.higherIndex(20), view.higherIndex(10)))
                .containsExactly(1, 2, 3);
        assertThat(List.of(view.lowerIndex(25), view.floorIndex(25), view.ceilingIndex(25), view.higherIndex(25)))
                .as("absent, between").containsExactly(0, 0, 1, 1);
        assertThat(List.of(view.lowerIndex(35), view.floorIndex(35), view.ceilingIndex(35), view.higherIndex(35)))
                .as("before the first").containsExactly(-1, -1, 0, 0);
        assertThat(List.of(view.lowerIndex(5), view.floorIndex(5), view.ceilingIndex(5), view.higherIndex(5)))
                .as("after the last").containsExactly(2, 2, 3, 3);
    }

    @Test
    @DisplayName("the neighbour indexes of duplicates bound their run in the view")
    public void neighbourIndexesOfDuplicates() {
        final SortedList<Integer> view = reversed(10, 20, 20, 20, 30);
        assertThat(List.of(view.lowerIndex(20), view.floorIndex(20), view.ceilingIndex(20), view.higherIndex(20)))
                .containsExactly(0, 3, 1, 4);
    }

    @Test
    @DisplayName("the neighbour indexes agree with the neighbour elements")
    public void neighbourIndexesMatchElements() {
        final SortedList<Integer> view = reversed(10, 20, 30);
        for (final int e : new int[] {5, 10, 15, 20, 25, 30, 35}) {
            assertThat(atOrNull(view, view.lowerIndex(e))).as("lower(%d)", e).isEqualTo(view.lower(e));
            assertThat(atOrNull(view, view.floorIndex(e))).as("floor(%d)", e).isEqualTo(view.floor(e));
            assertThat(atOrNull(view, view.ceilingIndex(e))).as("ceiling(%d)", e).isEqualTo(view.ceiling(e));
            assertThat(atOrNull(view, view.higherIndex(e))).as("higher(%d)", e).isEqualTo(view.higher(e));
        }
    }

    @Test
    @DisplayName("search gives the view's index, or the view's insertion point")
    public void search() {
        final SortedList<Integer> view = reversed(10, 20, 30);
        assertThat(view.search(30)).isZero();
        assertThat(view.search(20)).isEqualTo(1);
        assertThat(view.search(10)).isEqualTo(2);
        assertThat(view.search(35)).as("insertion point 0").isEqualTo(-1);
        assertThat(view.search(25)).as("insertion point 1").isEqualTo(-2);
        assertThat(view.search(5)).as("insertion point 3").isEqualTo(-4);
    }

    @Test
    @DisplayName("subList(int, int) holds the view's elements at those indexes, and is backed by the list")
    public void subListByIndex() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : new int[] {10, 20, 30, 40}) {
            list.add(i);
        }
        final SortedList<Integer> view = list.descendingList();
        assertThat(view.subList(0, 2)).containsExactly(40, 30);
        assertThat(view.subList(1, 4)).containsExactly(30, 20, 10);
        assertThat(view.subList(2, 2)).isEmpty();
        final SortedList<Integer> sub = view.subList(1, 3);
        assertThat(sub.remove(0)).isEqualTo(30);
        assertThat(list).containsExactly(10, 20, 40);
        assertThatThrownBy(() -> view.subList(2, 1)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    @DisplayName("subList(E, E) runs from its first bound to before its second, in the view's order")
    public void subListByElement() {
        final SortedList<Integer> view = reversed(10, 20, 30, 40, 50);
        assertThat(view.subList(Integer.valueOf(40), Integer.valueOf(20))).containsExactly(40, 30);
        assertThat(view.subList(Integer.valueOf(45), Integer.valueOf(15))).containsExactly(40, 30, 20);
        assertThat(view.subList(Integer.valueOf(55), Integer.valueOf(5))).containsExactly(50, 40, 30, 20, 10);
        assertThat(view.subList(Integer.valueOf(50), Integer.valueOf(10))).containsExactly(50, 40, 30, 20);
        assertThat(view.subList(Integer.valueOf(60), Integer.valueOf(55))).isEmpty();
        assertThat(view.subList(Integer.valueOf(10), Integer.valueOf(5))).containsExactly(10);
        assertThat(view.subList(Integer.valueOf(30), Integer.valueOf(30))).isEmpty();
    }

    @Test
    @DisplayName("subList(E, boolean, E, boolean) includes or leaves out each bound as asked")
    public void subListByElementInclusive() {
        final SortedList<Integer> view = reversed(10, 20, 30, 40, 50);
        assertThat(view.subList(40, true, 20, true)).containsExactly(40, 30, 20);
        assertThat(view.subList(40, false, 20, true)).containsExactly(30, 20);
        assertThat(view.subList(40, true, 20, false)).containsExactly(40, 30);
        assertThat(view.subList(40, false, 20, false)).containsExactly(30);
        assertThat(view.subList(50, false, 10, false)).containsExactly(40, 30, 20);
        assertThat(view.subList(45, true, 15, true)).containsExactly(40, 30, 20);
        assertThat(view.subList(30, true, 30, true)).containsExactly(30);
        assertThat(view.subList(30, false, 30, true)).isEmpty();
        assertThat(view.subList(30, false, 30, false)).isEmpty();
        assertThat(reversed(10, 20, 20, 20, 30).subList(20, true, 20, true)).containsExactly(20, 20, 20);
    }

    @Test
    @DisplayName("subList by element throws IllegalArgumentException only when from is after to in the view's order")
    public void subListFromAfterTo() {
        final SortedList<Integer> view = reversed(10, 20, 30, 40, 50);
        assertThatThrownBy(() -> view.subList(Integer.valueOf(20), Integer.valueOf(40)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> view.subList(20, true, 40, true)).isInstanceOf(IllegalArgumentException.class);
        assertThat(reversed().subList(Integer.valueOf(2), Integer.valueOf(1))).isEmpty();
    }

    @Test
    @DisplayName("headList ends at a present, an absent, a before-the-first and a past-the-end bound")
    public void headListBounds() {
        final SortedList<Integer> view = reversed(10, 20, 30, 40, 50);
        assertThat(view.headList(30)).containsExactly(50, 40);
        assertThat(view.headList(30, true)).containsExactly(50, 40, 30);
        assertThat(view.headList(35)).containsExactly(50, 40);
        assertThat(view.headList(35, true)).containsExactly(50, 40);
        assertThat(view.headList(55)).isEmpty();
        assertThat(view.headList(50, true)).containsExactly(50);
        assertThat(view.headList(5)).containsExactly(50, 40, 30, 20, 10);
        assertThat(view.headList(10, true)).containsExactly(50, 40, 30, 20, 10);
        assertThat(reversed(10, 20, 20, 20, 30).headList(20)).containsExactly(30);
    }

    @Test
    @DisplayName("tailList starts at a present, an absent, a before-the-first and a past-the-end bound")
    public void tailListBounds() {
        final SortedList<Integer> view = reversed(10, 20, 30, 40, 50);
        assertThat(view.tailList(30)).containsExactly(30, 20, 10);
        assertThat(view.tailList(30, false)).containsExactly(20, 10);
        assertThat(view.tailList(35)).containsExactly(30, 20, 10);
        assertThat(view.tailList(35, false)).containsExactly(30, 20, 10);
        assertThat(view.tailList(55)).containsExactly(50, 40, 30, 20, 10);
        assertThat(view.tailList(50, false)).containsExactly(40, 30, 20, 10);
        assertThat(view.tailList(10, false)).isEmpty();
        assertThat(view.tailList(5)).isEmpty();
        assertThat(reversed(10, 20, 20, 20, 30).tailList(20, false)).containsExactly(10);
    }

    @Test
    @DisplayName("the range views work on a reversed view of a sub-list, and on a sub-list of a reversed view")
    public void rangeViewsOverSubLists() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : new int[] {10, 20, 30, 40, 50}) {
            list.add(i);
        }
        final SortedList<Integer> view = list.subList(1, 4).descendingList();
        assertThat(view).containsExactly(40, 30, 20);
        assertThat(view.headList(40)).isEmpty();
        assertThat(view.headList(45)).isEmpty();
        assertThat(view.headList(30, true)).containsExactly(40, 30);
        assertThat(view.tailList(30, false)).containsExactly(20);
        assertThat(view.tailList(15)).isEmpty();
        assertThat(view.subList(0, 0)).isEmpty();
        assertThat(view.subList(3, 3)).isEmpty();
        assertThat(view.subList(Integer.valueOf(45), Integer.valueOf(25))).containsExactly(40, 30);
        final SortedList<Integer> sub = list.descendingList().subList(0, 2);
        assertThat(sub).containsExactly(50, 40);
        assertThat(sub.headList(50)).isEmpty();
        assertThat(sub.headList(40, true)).containsExactly(50, 40);
        assertThatThrownBy(() -> view.subList(0, 4)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    private static Integer atOrNull(final SortedList<Integer> view, final int index) {
        return index >= 0 && index < view.size() ? view.get(index) : null;
    }
}
