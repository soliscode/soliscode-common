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

package com.soliscode.common.collection.view.filter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests the faults #8 fixed in [FilteredListView], one by one, on a view of the non-negative integers of a list
/// whose negative integers it hides.
@DisplayName("FilteredListView")
public class FilteredListViewTest {

    /// Accepts the non-negative integers.
    private static final Predicate<Integer> NON_NEGATIVE = e -> e >= 0;

    /// A mutable list of the elements.
    private static List<Integer> listOf(final Integer... elements) {
        return new ArrayList<>(Arrays.asList(elements));
    }

    @Test
    @DisplayName("get returns the element at the index in the view, without recursing")
    public void getReturnsElementAtFilteredIndex() {
        final List<Integer> view = new FilteredListView<>(listOf(-1, 10, -2, -3, 20, 30, -4), NON_NEGATIVE);
        assertThat(List.of(view.get(0), view.get(1), view.get(2))).containsExactly(10, 20, 30);
        assertThatThrownBy(() -> view.get(3)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> view.get(-1)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    @DisplayName("set, add and remove at an index reach the element at that index in the view; add at the size appends")
    public void indexedWritesReachFilteredIndex() {
        final List<Integer> underlying = listOf(-1, 10, -2, 20, -3);
        final List<Integer> view = new FilteredListView<>(underlying, NON_NEGATIVE);
        assertThat(view.set(1, 21)).isEqualTo(20);
        view.add(1, 15);
        view.add(3, 25);
        assertThat(underlying).containsExactly(-1, 10, -2, 15, 21, -3, 25);
        assertThat(view.remove(0)).isEqualTo(10);
        assertThat(underlying).containsExactly(-1, -2, 15, 21, -3, 25);
    }

    @Test
    @DisplayName("set, add and addAll refuse an element the filter refuses, and change nothing")
    public void writesRefuseFilteredOutElements() {
        final List<Integer> underlying = listOf(-1, 10, 20);
        final List<Integer> view = new FilteredListView<>(underlying, NON_NEGATIVE);
        assertThatThrownBy(() -> view.set(0, -5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> view.add(0, -5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> view.addAll(List.of(30, -5))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> view.addAll(1, List.of(30, -5))).isInstanceOf(IllegalArgumentException.class);
        assertThat(underlying).containsExactly(-1, 10, 20);
    }

    @Test
    @DisplayName("replaceAll tests each result against the filter, and a refused result changes nothing")
    public void replaceAllTestsResults() {
        final List<Integer> underlying = listOf(-1, 10, -2, 20);
        final List<Integer> view = new FilteredListView<>(underlying, NON_NEGATIVE);
        assertThatThrownBy(() -> view.replaceAll(e -> e == 20 ? -20 : e + 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(underlying).containsExactly(-1, 10, -2, 20);
        view.replaceAll(e -> e * 10);
        assertThat(underlying).as("the hidden elements are left alone").containsExactly(-1, 100, -2, 200);
    }

    @Test
    @DisplayName("sort sorts the view's elements and leaves the hidden ones where they are")
    public void sortLeavesHiddenElementsInPlace() {
        final List<Integer> underlying = listOf(50, -1, 30, -2, 10, 40);
        final List<Integer> view = new FilteredListView<>(underlying, NON_NEGATIVE);
        view.sort(null);
        assertThat(underlying).containsExactly(10, -1, 30, -2, 40, 50);
        view.sort(Comparator.reverseOrder());
        assertThat(underlying).containsExactly(50, -1, 40, -2, 30, 10);
    }

    @Test
    @DisplayName("indexOf and lastIndexOf give indexes in the view, and find a null")
    public void indexOfGivesFilteredIndexes() {
        final List<Integer> view = new FilteredListView<>(listOf(-1, 10, null, -2, 10, null),
                e -> e == null || e >= 0);
        assertThat(view.indexOf(10)).isEqualTo(0);
        assertThat(view.lastIndexOf(10)).isEqualTo(2);
        assertThat(view.indexOf(null)).isEqualTo(1);
        assertThat(view.lastIndexOf(null)).isEqualTo(3);
        assertThat(view.indexOf(-1)).isEqualTo(-1);
    }

    @Test
    @DisplayName("a view equals a list of its elements, with the List hash code")
    public void equalsAndHashCodeFollowList() {
        final List<Integer> view = new FilteredListView<>(listOf(-1, 10, 20), NON_NEGATIVE);
        assertThat(view).isEqualTo(List.of(10, 20));
        assertThat(List.of(10, 20)).isEqualTo(view);
        assertThat(view.hashCode()).isEqualTo(List.of(10, 20).hashCode());
        assertThat(view).hasToString("[10, 20]");
    }

    @Test
    @DisplayName("subList and listIterator(int) take indexes in the view")
    public void subListAndListIteratorTakeFilteredIndexes() {
        final List<Integer> underlying = listOf(-1, 10, -2, 20, -3, 30, -4);
        final List<Integer> view = new FilteredListView<>(underlying, NON_NEGATIVE);
        assertThat(view.subList(1, 3)).containsExactly(20, 30);
        assertThat(view.subList(0, 0)).isEmpty();
        final ListIterator<Integer> i = view.listIterator(2);
        assertThat(i.nextIndex()).isEqualTo(2);
        assertThat(i.next()).isEqualTo(30);
        assertThatThrownBy(() -> view.listIterator(4)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> view.subList(2, 4)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    @DisplayName("clear, removeIf, removeAll, retainAll and a sub-list's clear leave the hidden elements alone")
    public void bulkRemovalsLeaveHiddenElements() {
        final List<Integer> underlying = listOf(-1, 10, -2, 20, 30, -3, 40);
        final List<Integer> view = new FilteredListView<>(underlying, NON_NEGATIVE);
        view.subList(1, 3).clear();
        assertThat(underlying).containsExactly(-1, 10, -2, -3, 40);
        assertThat(view.removeAll(List.of(10, -1))).isTrue();
        assertThat(underlying).containsExactly(-1, -2, -3, 40);
        underlying.addAll(List.of(50, 60));
        assertThat(view.retainAll(List.of(50))).isTrue();
        assertThat(underlying).containsExactly(-1, -2, -3, 50);
        underlying.add(70);
        assertThat(view.removeIf(e -> e == 70 || e == -1)).isTrue();
        assertThat(underlying).containsExactly(-1, -2, -3, 50);
        view.clear();
        assertThat(underlying).containsExactly(-1, -2, -3);
    }

    @Test
    @DisplayName("toArray(T[]) fills the array with the elements, and refuses a null collection argument up front")
    public void toArrayAndNullArguments() {
        final List<Integer> view = new FilteredListView<>(listOf(-1, 10, 20), NON_NEGATIVE);
        assertThat(view.toArray(new Integer[2])).containsExactly(10, 20);
        assertThat(view.toArray(new Integer[3])).containsExactly(10, 20, null);
        assertThat(view.toArray(new Integer[0])).containsExactly(10, 20);
        final List<Integer> empty = new FilteredListView<>(listOf(-1), NON_NEGATIVE);
        assertThatThrownBy(() -> empty.removeAll(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> empty.retainAll(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> empty.replaceAll(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("the iterator removes the element next returned after hasNext looked past the hidden ones")
    public void iteratorRemoveAfterHasNext() {
        final List<Integer> underlying = listOf(10, -1);
        final Iterator<Integer> i = new FilteredListView<>(underlying, NON_NEGATIVE).iterator();
        assertThat(i.next()).isEqualTo(10);
        assertThat(i.hasNext()).isFalse();
        i.remove();
        assertThat(underlying).containsExactly(-1);
    }

    @Test
    @DisplayName("sort and replaceAll work on a list whose iterator cannot set, as CopyOnWriteArrayList's cannot")
    public void sortAndReplaceAllOnCopyOnWriteList() {
        final List<Integer> underlying = new CopyOnWriteArrayList<>(List.of(30, -1, 20, 10));
        final List<Integer> view = new FilteredListView<>(underlying, NON_NEGATIVE);
        view.sort(null);
        assertThat(underlying).containsExactly(10, -1, 20, 30);
        view.replaceAll(e -> e + 1);
        assertThat(underlying).containsExactly(11, -1, 21, 31);
        final List<Integer> linked = new LinkedList<>(List.of(30, -1, 20, 10));
        new FilteredListView<>(linked, NON_NEGATIVE).sort(null);
        assertThat(linked).containsExactly(10, -1, 20, 30);
    }

    @Test
    @DisplayName("toString lists the elements as AbstractCollection does, empty strings included")
    public void toStringKeepsEmptyStrings() {
        final List<String> view = new FilteredListView<>(new ArrayList<>(List.of("", "hidden", "a", "")),
                s -> !s.equals("hidden"));
        assertThat(view).hasToString(List.of("", "a", "").toString());
    }

    @Test
    @DisplayName("forEach refuses a null action, even on an empty view")
    public void forEachRefusesNullAction() {
        final List<Integer> empty = new FilteredListView<>(listOf(-1), NON_NEGATIVE);
        assertThatThrownBy(() -> empty.forEach(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("the list iterator starts on the first element, without consuming it")
    public void listIteratorStartsOnFirstElement() {
        final List<Integer> view = new FilteredListView<>(listOf(-1, 10, 20), NON_NEGATIVE);
        final ListIterator<Integer> i = view.listIterator();
        assertThat(i.hasPrevious()).isFalse();
        assertThat(i.nextIndex()).isZero();
        assertThat(i.next()).isEqualTo(10);
        assertThat(i.next()).isEqualTo(20);
        assertThat(i.hasNext()).isFalse();
    }
}
