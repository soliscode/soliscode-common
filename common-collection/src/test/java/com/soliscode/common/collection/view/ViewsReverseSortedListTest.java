/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view;

import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.common.collection.list.ListOps;
import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.list.SortedList;
import com.soliscode.common.collection.list.SortedListProxy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests `Views.reverseSortedList`, which builds its view through `ListOps.reverseSortedList` since #62, on each
/// `SortedList` of the libraries and on a user's own whose `descendingList()` is written with it.
@DisplayName("Views.reverseSortedList")
public class ViewsReverseSortedListTest {

    /// A user's own sorted list whose `descendingList()` is written with `Views.reverseSortedList`, which must not
    /// call `descendingList()` back (Codex's design review of #62).
    private static final class OwnSortedList extends SortedListProxy<Integer> {

        /// Constructs a list over a new `SortedArrayList` of the elements.
        ///
        /// @param elements the elements
        OwnSortedList(final List<Integer> elements) {
            super(new SortedArrayList<>(elements));
        }

        @Override
        public SortedList<Integer> descendingList() {
            return Views.reverseSortedList(this);
        }
    }

    /// The elements of each list, in ascending order.
    private static final List<Integer> ELEMENTS = List.of(1, 3, 5, 7);

    /// Each sorted list of the libraries, and a user's own, holding `ELEMENTS` (the mapped one, ten times each).
    ///
    /// @return the lists, by name
    static Stream<Arguments> sortedLists() {
        return Stream.of(
                list("SortedArrayList", () -> new SortedArrayList<>(ELEMENTS)),
                list("SortedListProxy", () -> new SortedListProxy<>(new SortedArrayList<>(ELEMENTS))),
                list("a reverse view", () -> ListOps.reverseSortedList(
                        new SortedArrayList<>(ELEMENTS, Comparator.<Integer>reverseOrder()))),
                list("a sub-list", () -> new SortedArrayList<>(List.of(0, 1, 3, 5, 7, 9)).subList(1, 5)),
                list("Views.mappedSortedList", () -> Views.mappedSortedList(
                        new SortedArrayList<>(ELEMENTS), (final Integer e) -> e * 10)),
                list("Views.unmodifiableSortedList",
                        () -> Views.unmodifiableSortedList(new SortedArrayList<>(ELEMENTS))),
                list("Views.synchronizedSortedList",
                        () -> Views.synchronizedSortedList(new SortedArrayList<>(ELEMENTS))),
                list("a user's own, whose descendingList() calls reverseSortedList",
                        () -> new OwnSortedList(ELEMENTS)));
    }

    /// The modifiable ones among `sortedLists()`.
    ///
    /// @return the lists, by name
    static Stream<Arguments> modifiableSortedLists() {
        return Stream.of(
                list("SortedArrayList", () -> new SortedArrayList<>(ELEMENTS)),
                list("SortedListProxy", () -> new SortedListProxy<>(new SortedArrayList<>(ELEMENTS))),
                list("a reverse view", () -> ListOps.reverseSortedList(
                        new SortedArrayList<>(ELEMENTS, Comparator.<Integer>reverseOrder()))),
                list("a sub-list", () -> new SortedArrayList<>(List.of(0, 1, 3, 5, 7, 9)).subList(1, 5)),
                list("Views.synchronizedSortedList",
                        () -> Views.synchronizedSortedList(new SortedArrayList<>(ELEMENTS))),
                list("a user's own, whose descendingList() calls reverseSortedList",
                        () -> new OwnSortedList(ELEMENTS)));
    }

    private static Arguments list(final String name, final Supplier<SortedList<Integer>> supplier) {
        return Arguments.of(Named.of(name, supplier));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("sortedLists")
    @DisplayName("holds the list's elements in reverse order, and reverses back to them")
    public void reversesTheElements(final Supplier<SortedList<Integer>> supplier) {
        final SortedList<Integer> list = supplier.get();

        final SortedList<Integer> reversed = Views.reverseSortedList(list);

        assertThat(reversed).containsExactlyElementsOf(list.reversed());
        assertThat(reversed.getFirst()).isEqualTo(list.getLast());
        assertThat(Views.reverseSortedList(reversed)).containsExactlyElementsOf(list);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("sortedLists")
    @DisplayName("gives the same elements as the list's own descendingList()")
    public void matchesDescendingList(final Supplier<SortedList<Integer>> supplier) {
        final SortedList<Integer> list = supplier.get();

        assertThat(Views.reverseSortedList(list)).containsExactlyElementsOf(list.descendingList());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("modifiableSortedLists")
    @DisplayName("is backed by the list: an element added through the view is in the list, in order")
    public void writesReachTheList(final Supplier<SortedList<Integer>> supplier) {
        final SortedList<Integer> list = supplier.get();
        final SortedList<Integer> reversed = Views.reverseSortedList(list);

        reversed.add(4);

        assertThat(list).containsExactly(1, 3, 4, 5, 7);
        assertThat(list.contains(4)).isTrue();
        assertThat(reversed).containsExactly(7, 5, 4, 3, 1);
    }

    @Test
    @DisplayName("builds the view ListOps.reverseSortedList builds")
    public void buildsListOpsView() {
        final SortedList<Integer> list = new SortedArrayList<>(ELEMENTS);

        assertThat(Views.reverseSortedList(list)).hasSameClassAs(ListOps.reverseSortedList(list))
                .containsExactlyElementsOf(ListOps.reverseSortedList(list));
    }

    @Test
    @DisplayName("refuses a null list by name")
    public void refusesNullList() {
        assertThatThrownBy(() -> Views.reverseSortedList(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("list must not be null");
        assertThatThrownBy(() -> ListOps.reverseSortedList(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("list must not be null");
    }
}
