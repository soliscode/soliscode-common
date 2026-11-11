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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests insertions through a sub-list of [SortedArrayList] (#27): `add(E)`, `add(int, E)` and both `addAll`s grow
/// the sub-list by what they add, refuse a `null` before changing anything, and refuse an element outside the
/// sub-list's range (between its neighbours in the list it was made from, and inside the bounds of a view made by
/// element) with `IllegalArgumentException`; a sub-list of a sub-list passes its changes through the outer one.
@DisplayName("SortedArrayList sub-list insertions")
public class SortedArrayListSubListTest {

    private static String outOfRange(final int element) {
        return "element out of range: " + element;
    }

    private static String cOutOfRange(final int element) {
        return "c contains an element out of range: " + element;
    }

    /// An element ordered by its key alone, so that two equal elements can be told apart by their tag.
    private record Item(int key, String tag) {
    }

    private static SortedArrayList<Integer> fifty() {
        return of(10, 20, 30, 40, 50);
    }

    private static SortedArrayList<Integer> of(final int... elements) {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : elements) {
            list.add(i);
        }
        return list;
    }

    @Test
    @DisplayName("addAll on a sub-list refuses a null collection, or one holding null, and changes nothing")
    public void addAllRefusesNull() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(0, 3);
        final List<Integer> withNull = Arrays.asList(15, null);
        assertThatThrownBy(() -> sub.addAll(withNull))
                .isInstanceOf(NullPointerException.class).hasMessage("c contains a null element");
        assertThatThrownBy(() -> sub.addAll(1, withNull))
                .isInstanceOf(NullPointerException.class).hasMessage("c contains a null element");
        assertThatThrownBy(() -> sub.addAll(null)).isInstanceOf(NullPointerException.class).hasMessage("c");
        assertThatThrownBy(() -> sub.addAll(1, null)).isInstanceOf(NullPointerException.class).hasMessage("c");
        assertThatThrownBy(() -> sub.add(null)).isInstanceOf(NullPointerException.class).hasMessage("element");
        assertThatThrownBy(() -> sub.add(1, null)).isInstanceOf(NullPointerException.class).hasMessage("element");
        assertThat(list).containsExactly(10, 20, 30, 40, 50);
        assertThat(sub).containsExactly(10, 20, 30);
    }

    @Test
    @DisplayName("add(E) on a sub-list grows it by the element")
    public void addGrows() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(0, 3);
        assertThat(sub.add(15)).isTrue();
        assertThat(list).containsExactly(10, 15, 20, 30, 40, 50);
        assertThat(sub).containsExactly(10, 15, 20, 30);
        assertThat(sub.add(35)).isTrue();
        assertThat(list).containsExactly(10, 15, 20, 30, 35, 40, 50);
        assertThat(sub).containsExactly(10, 15, 20, 30, 35);
        assertThat(sub.add(5)).isTrue();
        assertThat(sub).containsExactly(5, 10, 15, 20, 30, 35);
    }

    @Test
    @DisplayName("add(int, E) on a sub-list grows it, takes size() as the index, and treats the index as a hint")
    public void addAtIndexGrows() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(1, 3);
        sub.add(2, 35);
        assertThat(sub).containsExactly(20, 30, 35);
        sub.add(0, 25);
        assertThat(sub).containsExactly(20, 25, 30, 35);
        assertThat(list).containsExactly(10, 20, 25, 30, 35, 40, 50);
        assertThatThrownBy(() -> sub.add(5, 31)).isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessage("index: 5, size: 4");
        assertThatThrownBy(() -> sub.add(-1, 31)).isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessage("index: -1, size: 4");
        assertThat(sub).containsExactly(20, 25, 30, 35);
    }

    @Test
    @DisplayName("addAll on a sub-list grows it by every element added")
    public void addAllGrows() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(0, 3);
        assertThat(sub.addAll(List.of(25, 15, 35))).isTrue();
        assertThat(list).containsExactly(10, 15, 20, 25, 30, 35, 40, 50);
        assertThat(sub).containsExactly(10, 15, 20, 25, 30, 35);
        assertThat(sub.addAll(0, List.of(12, 22))).isTrue();
        assertThat(sub).containsExactly(10, 12, 15, 20, 22, 25, 30, 35);
        assertThat(sub.addAll(List.of())).isFalse();
        assertThat(sub).hasSize(8);
        assertThatThrownBy(() -> sub.addAll(9, List.of(31))).isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessage("index: 9, size: 8");
        assertThatThrownBy(() -> sub.addAll(9, null)).as("the index is checked first")
                .isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    @DisplayName("an index sub-list refuses an element outside its neighbours, and takes one equal to either")
    public void indexSubListRange() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(1, 3);
        assertThatThrownBy(() -> sub.add(5)).isInstanceOf(IllegalArgumentException.class).hasMessage(outOfRange(5));
        assertThatThrownBy(() -> sub.add(45)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(outOfRange(45));
        assertThatThrownBy(() -> sub.add(0, 45)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(outOfRange(45));
        assertThatThrownBy(() -> sub.addAll(List.of(25, 45))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(cOutOfRange(45));
        assertThatThrownBy(() -> sub.addAll(0, List.of(5, 25))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(cOutOfRange(5));
        assertThat(list).containsExactly(10, 20, 30, 40, 50);
        assertThat(sub).containsExactly(20, 30);
        assertThat(sub.add(10)).isTrue();
        assertThat(sub.add(40)).isTrue();
        assertThat(sub).containsExactly(10, 20, 30, 40);
        assertThat(list).containsExactly(10, 10, 20, 30, 40, 40, 50);
    }

    @Test
    @DisplayName("an element equal to a sub-list's lower neighbour goes inside the sub-list, not before the neighbour")
    public void equalToLowerNeighbourGoesInside() {
        final SortedArrayList<Item> list = new SortedArrayList<>(Comparator.comparingInt(Item::key));
        list.add(new Item(10, "a"));
        list.add(new Item(20, "b"));
        list.add(new Item(30, "c"));
        final SortedList<Item> sub = list.subList(1, 3);
        final Item added = new Item(10, "new");
        sub.add(added);
        assertThat(sub).containsExactly(added, new Item(20, "b"), new Item(30, "c"));
        assertThat(list).containsExactly(new Item(10, "a"), added, new Item(20, "b"), new Item(30, "c"));
    }

    @Test
    @DisplayName("SortedArrayList.add(int, E) inserts at the index when the element equals the one before it")
    public void addAtIndexAfterEqualElement() {
        final SortedArrayList<Item> list = new SortedArrayList<>(Comparator.comparingInt(Item::key));
        list.add(new Item(10, "a"));
        list.add(new Item(10, "b"));
        list.add(new Item(20, "c"));
        final Item added = new Item(10, "new");
        list.add(2, added);
        assertThat(list).containsExactly(new Item(10, "a"), new Item(10, "b"), added, new Item(20, "c"));
    }

    @Test
    @DisplayName("SortedArrayList.set(int, E) replaces in place when the element equals the one before the index")
    public void setAfterEqualElement() {
        final SortedArrayList<Item> list = new SortedArrayList<>(Comparator.comparingInt(Item::key));
        list.add(new Item(10, "a"));
        list.add(new Item(20, "b"));
        list.add(new Item(30, "c"));
        final Item replacement = new Item(10, "new");
        assertThat(list.set(1, replacement)).isEqualTo(new Item(20, "b"));
        assertThat(list).containsExactly(new Item(10, "a"), replacement, new Item(30, "c"));
    }

    @Test
    @DisplayName("the reversed view's subList(E, ...), headList and tailList refuse an element outside their bounds")
    public void reversedElementViewBounds() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> head = list.descendingList().headList(30);
        assertThat(head).containsExactly(50, 40);
        assertThatThrownBy(() -> head.add(30)).isInstanceOf(IllegalArgumentException.class);
        assertThat(head.add(35)).isTrue();
        assertThat(head.add(60)).isTrue();
        assertThat(head).containsExactly(60, 50, 40, 35);
        assertThat(list.descendingList().headList(30, true).add(30)).isTrue();

        final SortedList<Integer> tail = fifty().descendingList().tailList(30);
        assertThat(tail).containsExactly(30, 20, 10);
        assertThatThrownBy(() -> tail.add(31)).isInstanceOf(IllegalArgumentException.class);
        assertThat(tail.add(30)).isTrue();
        assertThat(tail.add(1)).isTrue();
        assertThat(tail).containsExactly(30, 30, 20, 10, 1);
        assertThatThrownBy(() -> fifty().descendingList().tailList(30, false).add(30))
                .isInstanceOf(IllegalArgumentException.class);

        final SortedList<Integer> range = fifty().descendingList().subList(Integer.valueOf(45), Integer.valueOf(15));
        assertThat(range).containsExactly(40, 30, 20);
        assertThatThrownBy(() -> range.add(15)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> range.add(46)).isInstanceOf(IllegalArgumentException.class);
        assertThat(range.add(45)).isTrue();
        assertThat(range.add(16)).isTrue();
        assertThat(range).containsExactly(45, 40, 30, 20, 16);
        final SortedList<Integer> closed = fifty().descendingList().subList(40, false, 20, true);
        assertThat(closed).containsExactly(30, 20);
        assertThatThrownBy(() -> closed.add(40)).isInstanceOf(IllegalArgumentException.class);
        assertThat(closed.add(20)).isTrue();
    }

    @Test
    @DisplayName("subList(E, E) and subList(E, boolean, E, boolean) refuse an element outside their bounds")
    public void elementBoundsSubList() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(Integer.valueOf(15), Integer.valueOf(45));
        assertThat(sub).containsExactly(20, 30, 40);
        assertThatThrownBy(() -> sub.add(12)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(outOfRange(12));
        assertThatThrownBy(() -> sub.add(45)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(outOfRange(45));
        assertThatThrownBy(() -> sub.addAll(List.of(25, 12))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(cOutOfRange(12));
        assertThat(sub.add(15)).isTrue();
        assertThat(sub.add(44)).isTrue();
        assertThat(sub).containsExactly(15, 20, 30, 40, 44);
        assertThat(list).containsExactly(10, 15, 20, 30, 40, 44, 50);

        final SortedList<Integer> open = fifty().subList(20, false, 40, true);
        assertThat(open).containsExactly(30, 40);
        assertThatThrownBy(() -> open.add(20)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> open.add(41)).isInstanceOf(IllegalArgumentException.class);
        assertThat(open.add(21)).isTrue();
        assertThat(open.add(40)).isTrue();
        assertThat(open).containsExactly(21, 30, 40, 40);
    }

    @Test
    @DisplayName("headList and tailList refuse an element outside their bound, inclusive or exclusive")
    public void headAndTailListBounds() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> head = list.headList(30);
        assertThatThrownBy(() -> head.add(30)).isInstanceOf(IllegalArgumentException.class);
        assertThat(head.add(5)).isTrue();
        assertThat(head.add(29)).isTrue();
        assertThat(head).containsExactly(5, 10, 20, 29);
        final SortedList<Integer> headInclusive = list.headList(30, true);
        assertThat(headInclusive.add(30)).isTrue();
        assertThatThrownBy(() -> headInclusive.add(31)).isInstanceOf(IllegalArgumentException.class);

        final SortedList<Integer> tail = list.tailList(40);
        assertThatThrownBy(() -> tail.add(39)).isInstanceOf(IllegalArgumentException.class);
        assertThat(tail.add(40)).isTrue();
        assertThat(tail.add(60)).isTrue();
        assertThat(tail).containsExactly(40, 40, 50, 60);
        final SortedList<Integer> tailExclusive = list.tailList(40, false);
        assertThatThrownBy(() -> tailExclusive.add(40)).isInstanceOf(IllegalArgumentException.class);
        assertThat(tailExclusive.add(41)).isTrue();
    }

    @Test
    @DisplayName("an element view refuses a null bound, which would otherwise leave it unbounded")
    public void nullBoundRefused() {
        final SortedArrayList<Integer> list = fifty();
        assertThatThrownBy(() -> list.headList(null, true)).isInstanceOf(NullPointerException.class).hasMessage("to");
        assertThatThrownBy(() -> list.tailList(null, true)).isInstanceOf(NullPointerException.class)
                .hasMessage("from");
        assertThatThrownBy(() -> list.subList(null, true, 30, true)).isInstanceOf(NullPointerException.class)
                .hasMessage("from");
        assertThatThrownBy(() -> list.subList(10, true, null, true)).isInstanceOf(NullPointerException.class)
                .hasMessage("to");
        final SortedList<Integer> reversed = list.descendingList();
        assertThatThrownBy(() -> reversed.headList(null)).isInstanceOf(NullPointerException.class).hasMessage("to");
        assertThatThrownBy(() -> reversed.tailList(null)).isInstanceOf(NullPointerException.class)
                .hasMessage("from");
        assertThatThrownBy(() -> reversed.subList(null, true, 30, true)).isInstanceOf(NullPointerException.class)
                .hasMessage("from");
    }

    @Test
    @DisplayName("a sub-list of a sub-list grows both, and is held to the outer one's range")
    public void nestedSubList() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> outer = list.subList(1, 4);
        final SortedList<Integer> inner = outer.subList(0, 2);
        assertThat(inner).containsExactly(20, 30);
        assertThat(inner.add(25)).isTrue();
        assertThat(inner).containsExactly(20, 25, 30);
        assertThat(outer).containsExactly(20, 25, 30, 40);
        assertThat(list).containsExactly(10, 20, 25, 30, 40, 50);
        inner.add(0, 15);
        assertThat(inner.addAll(List.of(22, 28))).isTrue();
        assertThat(inner).containsExactly(15, 20, 22, 25, 28, 30);
        assertThat(outer).containsExactly(15, 20, 22, 25, 28, 30, 40);
        assertThatThrownBy(() -> inner.add(45)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> inner.addAll(Arrays.asList(null, 21))).isInstanceOf(NullPointerException.class);
        assertThat(outer).containsExactly(15, 20, 22, 25, 28, 30, 40);
        assertThat(inner.remove(0)).isEqualTo(15);
        assertThat(outer).containsExactly(20, 22, 25, 28, 30, 40);
        assertThatThrownBy(() -> outer.subList(0, 6).add(5)).as("the outer sub-list's lower neighbour")
                .isInstanceOf(IllegalArgumentException.class).hasMessage(outOfRange(5));
        inner.clear();
        assertThat(inner).isEmpty();
        assertThat(outer).containsExactly(40);
        assertThat(list).containsExactly(10, 40, 50);

        final SortedList<Integer> bounded = fifty().subList(Integer.valueOf(15), Integer.valueOf(45));
        final SortedList<Integer> nested = bounded.subList(0, 3);
        assertThatThrownBy(() -> nested.add(12)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> nested.add(45)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> nested.addAll(List.of(25, 12))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(cOutOfRange(12));
        assertThat(bounded).containsExactly(20, 30, 40);
        assertThat(nested.add(44)).isTrue();
        assertThat(nested).containsExactly(20, 30, 40, 44);
        assertThat(bounded).containsExactly(20, 30, 40, 44);
    }
}
