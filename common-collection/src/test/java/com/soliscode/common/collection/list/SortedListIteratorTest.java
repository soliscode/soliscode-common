/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.list;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests that a sorted list's list iterators refuse `set` and `add` (#55), as `ListIterator` allows for an operation
/// the iterator does not support: `listIterator(int)` used to pass them to the list's `set(int, E)` and
/// `add(int, E)`, which move the element to keep the order and leave the iterator's position wrong. The same holds
/// for `listIterator()`, on the list and on every view, and with or without an element that would stay in place.
@DisplayName("SortedList list iterators")
public class SortedListIteratorTest {

    // Boxed, so that tailList(E) and subList(E, E) are called, not subList(int, int).
    private static final Integer TEN = 10;
    private static final Integer TWENTY = 20;

    /// Marks the iterator made by `listIterator()` rather than `listIterator(int)`.
    private static final int NO_INDEX = -1;

    private static SortedArrayList<Integer> fifty() {
        return new SortedArrayList<>(List.of(10, 20, 30, 40, 50));
    }

    /// The list and its views, each with the start positions of its list iterators: `listIterator()`, and
    /// `listIterator(int)` at the start, inside and at the end.
    static Stream<Arguments> iterators() {
        final Stream<Arguments> views = Stream.of(
                view("the list", l -> l),
                view("subList(1, 4)", l -> l.subList(1, 4)),
                view("tailList(20)", l -> l.tailList(TWENTY)),
                view("tailList(10).subList(1, 3)", l -> l.tailList(TEN).subList(1, 3)),
                view("descendingList()", SortedList::descendingList),
                view("subList(1, 4).descendingList()", l -> l.subList(1, 4).descendingList()),
                view("tailList(20).descendingList()", l -> l.tailList(TWENTY).descendingList()),
                view("reversed()", SortedArrayList::reversed),
                view("tailList(20).reversed()", l -> l.tailList(TWENTY).reversed()));
        return views.flatMap(v -> Stream.of(NO_INDEX, 0, 1, Integer.MAX_VALUE)
                .map(start -> Arguments.of(v.get()[0], v.get()[1], start)));
    }

    private static Arguments view(final String name,
                                  final Function<SortedArrayList<Integer>, List<Integer>> view) {
        return Arguments.of(name, view);
    }

    /// The iterator at `start`: `listIterator()` for [#NO_INDEX], and `listIterator(size())` for
    /// `Integer.MAX_VALUE`.
    private static ListIterator<Integer> iterator(final List<Integer> view, final int start) {
        if (start == NO_INDEX) {
            return view.listIterator();
        }
        return view.listIterator(Math.min(start, view.size()));
    }

    @ParameterizedTest(name = "{0}, listIterator({2})")
    @MethodSource("iterators")
    @DisplayName("set is refused after next and after previous, whether or not the element would stay in place")
    public void setIsRefused(final String name, final Function<SortedArrayList<Integer>, List<Integer>> make,
                             final int start) {
        final SortedArrayList<Integer> list = fifty();
        final List<Integer> view = make.apply(list);
        final List<Integer> before = List.copyOf(view);
        final ListIterator<Integer> it = iterator(view, start);
        int calls = 0;
        if (it.hasNext()) {
            final Integer e = it.next();
            assertSetRefused(it, e, list, view, before);
            calls++;
        }
        if (it.hasPrevious()) {
            final Integer e = it.previous();
            assertSetRefused(it, e, list, view, before);
            calls++;
        }
        assertThat(calls).isPositive();
    }

    private static void assertSetRefused(final ListIterator<Integer> it, final Integer last,
                                         final SortedArrayList<Integer> list, final List<Integer> view,
                                         final List<Integer> before) {
        final int nextIndex = it.nextIndex();
        // The element itself, which stays in place, and two that cannot stay wherever they are set.
        for (final Integer e : List.of(last, 0, 1000)) {
            assertThatThrownBy(() -> it.set(e)).isInstanceOf(UnsupportedOperationException.class);
            assertThat(list).containsExactly(10, 20, 30, 40, 50);
            assertThat(view).isEqualTo(before);
            assertThat(it.nextIndex()).isEqualTo(nextIndex);
        }
    }

    @ParameterizedTest(name = "{0}, listIterator({2})")
    @MethodSource("iterators")
    @DisplayName("add is refused, whether or not the element belongs at the iterator's position")
    public void addIsRefused(final String name, final Function<SortedArrayList<Integer>, List<Integer>> make,
                             final int start) {
        final SortedArrayList<Integer> list = fifty();
        final List<Integer> view = make.apply(list);
        final List<Integer> before = List.copyOf(view);
        final ListIterator<Integer> it = iterator(view, start);
        final int nextIndex = it.nextIndex();
        // An element equal to a neighbour, which belongs at the position, and two that belong elsewhere.
        final Integer neighbour = nextIndex < view.size() ? view.get(nextIndex) : view.get(nextIndex - 1);
        for (final Integer e : List.of(neighbour, 0, 1000)) {
            assertThatThrownBy(() -> it.add(e)).isInstanceOf(UnsupportedOperationException.class);
            assertThat(list).containsExactly(10, 20, 30, 40, 50);
            assertThat(view).isEqualTo(before);
            assertThat(it.nextIndex()).isEqualTo(nextIndex);
        }
        if (nextIndex < view.size()) {
            assertThat(it.next()).isEqualTo(before.get(nextIndex));
        }
    }

    @ParameterizedTest(name = "{0}, listIterator({2})")
    @MethodSource("iterators")
    @DisplayName("remove removes the last element returned")
    public void removeRemovesTheLastElement(final String name,
                                            final Function<SortedArrayList<Integer>, List<Integer>> make,
                                            final int start) {
        final SortedArrayList<Integer> list = fifty();
        final List<Integer> view = make.apply(list);
        final List<Integer> expected = new ArrayList<>(view);
        final ListIterator<Integer> it = iterator(view, start);
        final int index;
        if (it.hasNext()) {
            index = it.nextIndex();
            it.next();
        } else {
            index = it.previousIndex();
            it.previous();
        }
        it.remove();
        expected.remove(index);
        assertThat(view).isEqualTo(expected);
        assertThat(list).hasSize(4);
    }

    @ParameterizedTest(name = "{0}, listIterator({2})")
    @MethodSource("iterators")
    @DisplayName("set on a new iterator is refused as unsupported, not as illegal in the iterator's state")
    public void setOnANewIteratorIsUnsupported(final String name,
                                               final Function<SortedArrayList<Integer>, List<Integer>> make,
                                               final int start) {
        final SortedArrayList<Integer> list = fifty();
        final ListIterator<Integer> it = iterator(make.apply(list), start);
        assertThatThrownBy(() -> it.set(30)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(list).containsExactly(10, 20, 30, 40, 50);
    }

    @ParameterizedTest(name = "{0}, listIterator({2})")
    @MethodSource("iterators")
    @DisplayName("set and add after the list changed other than through the iterator are refused as unsupported")
    public void setAndAddAfterAChangeAreUnsupported(final String name,
                                                    final Function<SortedArrayList<Integer>, List<Integer>> make,
                                                    final int start) {
        final SortedArrayList<Integer> list = fifty();
        final ListIterator<Integer> it = iterator(make.apply(list), start);
        if (it.hasNext()) {
            it.next();
        } else {
            it.previous();
        }
        list.add(60);
        assertThatThrownBy(() -> it.set(30)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> it.add(30)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(list).containsExactly(10, 20, 30, 40, 50, 60);
    }

    @Test
    @DisplayName("Collections.reverse on descendingList() is refused, with the list unchanged")
    public void collectionsReverseOnDescendingListIsRefused() {
        // Above Collections.reverse's threshold, so that it sets through list iterators.
        final List<Integer> elements = IntStream.range(0, 30).boxed().toList();
        final SortedArrayList<Integer> list = new SortedArrayList<>(elements);
        assertThatThrownBy(() -> Collections.reverse(list.descendingList()))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(list).isEqualTo(elements);
    }

    @Test
    @DisplayName("replaceAll is refused")
    public void replaceAllIsRefused() {
        final SortedArrayList<Integer> list = fifty();
        assertThatThrownBy(() -> list.replaceAll(x -> x)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(list).containsExactly(10, 20, 30, 40, 50);
    }
}
