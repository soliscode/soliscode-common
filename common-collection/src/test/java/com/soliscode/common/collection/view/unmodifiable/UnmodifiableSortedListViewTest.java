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

package com.soliscode.common.collection.view.unmodifiable;

import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.list.SortedList;
import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// An [UnmodifiableSortedListView] and the views and iterators it returns refuse every change, leaving the wrapped
/// list as it was.
@DisplayName("UnmodifiableSortedListView's views are unmodifiable")
public class UnmodifiableSortedListViewTest {

    @Test
    @DisplayName("The list and each of its views refuse every change, and the wrapped list is unchanged")
    public void viewsRefuseChanges() {
        final SortedList<Integer> wrapped = list();
        final SortedList<Integer> view = Views.unmodifiableSortedList(wrapped);

        for (final Map.Entry<String, List<Integer>> v : views(view).entrySet()) {
            for (final Map.Entry<String, Consumer<List<Integer>>> change : changes().entrySet()) {
                assertThatThrownBy(() -> change.getValue().accept(v.getValue()))
                        .as("%s on %s", change.getKey(), v.getKey())
                        .isInstanceOf(UnsupportedOperationException.class);
            }
        }
        assertThat(wrapped).containsExactly(10, 20, 30);
    }

    @Test
    @DisplayName("The iterators of the list and of each of its views refuse every change")
    public void iteratorsRefuseChanges() {
        final SortedList<Integer> wrapped = list();
        final SortedList<Integer> view = Views.unmodifiableSortedList(wrapped);

        for (final Map.Entry<String, List<Integer>> v : views(view).entrySet()) {
            final Iterator<Integer> iterator = v.getValue().iterator();
            iterator.next();
            assertThatThrownBy(iterator::remove).as("iterator().remove on %s", v.getKey())
                    .isInstanceOf(UnsupportedOperationException.class);
            for (final ListIterator<Integer> it : List.of(v.getValue().listIterator(), v.getValue().listIterator(1))) {
                it.next();
                assertThatThrownBy(it::remove).as("listIterator remove on %s", v.getKey())
                        .isInstanceOf(UnsupportedOperationException.class);
                assertThatThrownBy(() -> it.set(20)).as("listIterator set on %s", v.getKey())
                        .isInstanceOf(UnsupportedOperationException.class);
                assertThatThrownBy(() -> it.add(25)).as("listIterator add on %s", v.getKey())
                        .isInstanceOf(UnsupportedOperationException.class);
            }
        }
        assertThat(wrapped).containsExactly(10, 20, 30);
    }

    @Test
    @DisplayName("The descending and reversed lists are unmodifiable sorted lists in descending order")
    public void descendingAndReversedAreUnmodifiable() {
        final SortedList<Integer> view = Views.unmodifiableSortedList(list());

        assertThat(view.descendingList()).isInstanceOf(UnmodifiableSortedListView.class).containsExactly(30, 20, 10);
        assertThat(view.reversed()).isInstanceOf(UnmodifiableSortedListView.class).containsExactly(30, 20, 10);
        assertThat(view.descendingList().descendingList()).isInstanceOf(UnmodifiableSortedListView.class)
                .containsExactly(10, 20, 30);
    }

    @Test
    @DisplayName("toArray on the descending and reversed lists into a larger array leaves the slots after the elements")
    public void descendingToArrayIntoLargerArray() {
        final SortedList<Integer> view = Views.unmodifiableSortedList(list());

        for (final List<Integer> descending : List.of(view.descendingList(), view.reversed())) {
            final Integer[] larger = {-1, -1, -1, -1, -1};
            assertThat(descending.toArray(larger)).isSameAs(larger).containsExactly(30, 20, 10, null, -1);
        }
    }

    @Test
    @DisplayName("The list iterators of the descending and reversed lists give indices in descending order")
    public void descendingListIteratorIndices() {
        final SortedList<Integer> view = Views.unmodifiableSortedList(list());

        for (final List<Integer> descending : List.of(view.descendingList(), view.reversed())) {
            final ListIterator<Integer> it = descending.listIterator();
            assertThat(it.previousIndex()).isEqualTo(-1);
            assertThat(it.nextIndex()).isZero();
            assertThat(it.next()).isEqualTo(30);
            assertThat(it.previousIndex()).isZero();
            assertThat(it.nextIndex()).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("A change to the wrapped list shows in the descending list")
    public void descendingListReadsThrough() {
        final SortedList<Integer> wrapped = list();
        final SortedList<Integer> descending = Views.unmodifiableSortedList(wrapped).descendingList();

        wrapped.add(25);

        assertThat(descending).containsExactly(30, 25, 20, 10);
    }

    @Test
    @DisplayName("The list and its views equal, hash and print as lists of their elements in their order")
    public void viewsAreListsOfTheirElements() {
        final SortedList<Integer> view = Views.unmodifiableSortedList(list());

        assertListOf(view, List.of(10, 20, 30));
        assertListOf(view.descendingList(), List.of(30, 20, 10));
        assertListOf(view.reversed(), List.of(30, 20, 10));
        assertListOf(view.subList(0, 2), List.of(10, 20));
        assertListOf(view.headList(30), List.of(10, 20));
        assertThat(view.equals(view)).isTrue();
        assertThat(view).isNotEqualTo(List.of(30, 20, 10));
        assertThat(view.equals(Views.unmodifiableSortedList(list()))).isTrue();
    }

    /// Asserts that `list` equals `expected`, and has its hash code and string form.
    private static void assertListOf(final List<Integer> list, final List<Integer> expected) {
        assertThat(list.equals(expected)).isTrue();
        assertThat(expected.equals(list)).isTrue();
        assertThat(list.hashCode()).isEqualTo(expected.hashCode());
        assertThat(list.toString()).isEqualTo(expected.toString());
    }

    /// A sorted list of 10, 20 and 30.
    private static SortedList<Integer> list() {
        return new SortedArrayList<>(List.of(10, 20, 30));
    }

    /// The list and each view of it that holds 10, 20 and 30, each named.
    private static Map<String, List<Integer>> views(final SortedList<Integer> view) {
        final Map<String, List<Integer>> views = new LinkedHashMap<>();
        views.put("the list", view);
        views.put("descendingList", view.descendingList());
        views.put("descendingList().descendingList()", view.descendingList().descendingList());
        views.put("reversed", view.reversed());
        views.put("descendingList().reversed()", view.descendingList().reversed());
        views.put("subList(int, int)", view.subList(0, 3));
        views.put("subList(E, E)", view.subList(Integer.valueOf(10), Integer.valueOf(31)));
        views.put("subList(E, boolean, E, boolean)", view.subList(10, true, 30, true));
        views.put("headList(E)", view.headList(31));
        views.put("headList(E, boolean)", view.headList(30, true));
        views.put("tailList(E)", view.tailList(10));
        views.put("tailList(E, boolean)", view.tailList(10, true));
        views.put("descendingList().subList(int, int)", view.descendingList().subList(0, 3));
        return views;
    }

    /// Each change a list may make, named; each would change a list of 10, 20 and 30.
    private static Map<String, Consumer<List<Integer>>> changes() {
        final Map<String, Consumer<List<Integer>>> changes = new LinkedHashMap<>();
        changes.put("add", l -> l.add(25));
        changes.put("add(int, E)", l -> l.add(1, 15));
        changes.put("addAll", l -> l.addAll(List.of(25)));
        changes.put("addAll(int, Collection)", l -> l.addAll(1, List.of(15)));
        changes.put("addFirst", l -> l.addFirst(5));
        changes.put("addLast", l -> l.addLast(35));
        changes.put("remove(Object)", l -> l.remove((Object) 20));
        changes.put("remove(int)", l -> l.remove(0));
        changes.put("removeFirst", List::removeFirst);
        changes.put("removeLast", List::removeLast);
        changes.put("removeAll", l -> l.removeAll(List.of(20)));
        changes.put("retainAll", l -> l.retainAll(List.of(20)));
        changes.put("removeIf", l -> l.removeIf(e -> e == 20));
        changes.put("replaceAll", l -> l.replaceAll(e -> e + 1));
        changes.put("sort", l -> l.sort(Comparator.reverseOrder()));
        changes.put("set", l -> l.set(0, 5));
        changes.put("clear", List::clear);
        return changes;
    }
}
