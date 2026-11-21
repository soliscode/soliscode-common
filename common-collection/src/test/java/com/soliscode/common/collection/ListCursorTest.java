/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.common.collection.list.ListCursor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Tests for List Cursor")
public class ListCursorTest {

    /// An ascending list with runs of equal values.
    private static final List<Integer> ASCENDING = List.of(1, 1, 2, 2, 2, 4, 5, 5, 7, 9, 9);

    /// Moves over [#ASCENDING]: forward, back, jumps, repeats, empty ranges, and ranges before the first element and
    /// after the last.
    private static final int[][] MOVES = {
        {1, 2}, {2, 5}, {5, 10}, {9, 10}, {10, 12}, {0, 1}, {-3, 0}, {3, 6}, {3, 6}, {7, 7}, {1, 9}, {2, 2},
        {0, 20}, {9, 9}, {4, 5}, {1, 1}, {12, 15}, {-5, -2}, {5, 7}, {2, 4}
    };


    private List<Integer> integerList = List.of(0, 2, 4, 6, 8, 10);

    static Stream<Arguments> simpleRateTestCaseProvider() {
        return Stream.of(
            //           from  to  expected
            Arguments.of(0,    11, List.of(0, 2, 4, 6, 8, 10)),
            Arguments.of(0,     1, List.of(0)),
            Arguments.of(0,     2, List.of(0)),
            Arguments.of(0,     3, List.of(0, 2)),
            Arguments.of(1,     9, List.of(2, 4, 6, 8)),
            Arguments.of(0,    10, List.of(0, 2, 4, 6, 8)),
            Arguments.of(-2,   -1, List.of()),
            Arguments.of(11,   13, List.of())
        );
    }

    @ParameterizedTest(name = "subList({0},{1}) = {3}")
    @MethodSource("simpleRateTestCaseProvider")
    public void testSubListFromStartForIntegers(final int fromIndex, final int toIndex, final List<Integer> expected) {
        ListCursor<Integer> cursor = ListCursor.fromStart(integerList);
        List<Integer> subList = cursor.subList(fromIndex, toIndex);
        assertThat(subList).containsExactlyElementsOf(expected);
    }

    @ParameterizedTest(name = "subList({0},{1}) = {3}")
    @MethodSource("simpleRateTestCaseProvider")
    public void testSubListFromEndForIntegers(final int fromIndex, final int toIndex, final List<Integer> expected) {
        ListCursor<Integer> cursor = ListCursor.fromEnd(integerList);
        List<Integer> subList = cursor.subList(fromIndex, toIndex);
        assertThat(subList).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("Test waling forward on the list")
    public void testWalkingForwardAndBackwardOnList() {
        ListCursor<Integer> cursor = ListCursor.fromStart(integerList);
        List<Integer> s1 = cursor.subList(0, 4);
        assertThat(s1).containsExactlyElementsOf(List.of(0, 2));
        List<Integer> s2 = cursor.subList(4, 8);
        assertThat(s2).containsExactlyElementsOf(List.of(4, 6));
        List<Integer> s3 = cursor.subList(8, 12);
        assertThat(s3).containsExactlyElementsOf(List.of(8, 10));
        List<Integer> s4 = cursor.subList(4, 8);
        assertThat(s4).containsExactlyElementsOf(List.of(4, 6));
        List<Integer> s5 = cursor.subList(0, 4);
        assertThat(s5).containsExactlyElementsOf(List.of(0, 2));
    }

    @ParameterizedTest(name = "from {0}")
    @EnumSource(Start.class)
    @DisplayName("Every move over an ascending list gives the sub-list a scan from the start gives")
    public void movesOverAscendingListMatchScan(final Start start) {
        assertMovesMatchScan(start, ASCENDING);
    }

    @ParameterizedTest(name = "from {0}")
    @EnumSource(Start.class)
    @DisplayName("Every move over an empty list gives the empty list")
    public void movesOverEmptyListGiveEmptyList(final Start start) {
        assertMovesMatchScan(start, List.of());
    }

    @Test
    @DisplayName("An empty range at the first element after a longer one gives the empty list")
    public void emptyRangeAtFirstElementAfterLongerRange() {
        ListCursor<Integer> cursor = ListCursor.fromStart(integerList);
        assertThat(cursor.subList(0, 4)).containsExactly(0, 2);
        assertThat(cursor.subList(0, 0)).isEmpty();
    }

    @Test
    @DisplayName("Each search starts where the cursor last was, walking forward and back")
    public void searchStartsFromLastPosition() {
        final int size = 100;
        final int[] calls = {0};
        final List<Counted> list = IntStream.range(0, size).mapToObj(i -> new Counted(i, calls)).toList();
        final ListCursor<Counted> cursor = ListCursor.fromStart(list);
        final IntStream forward = IntStream.rangeClosed(0, size + 1);
        final IntStream back = IntStream.iterate(size + 1, i -> i >= -1, i -> i - 1);
        int fromIndex = 0;
        int toIndex = 0;
        for (final int from : IntStream.concat(forward, back).toArray()) {
            final int newFrom = Math.clamp(from, 0, size);
            final int newTo = Math.clamp(from + 1, 0, size);
            final Counted fromElement = new Counted(from, calls);
            final Counted toElement = new Counted(from + 1, calls);
            calls[0] = 0;
            assertThat(cursor.subList(fromElement, toElement)).containsExactlyElementsOf(list.subList(newFrom, newTo));
            assertThat(calls[0]).as("comparisons for subList(%d, %d)", from, from + 1)
                    .isLessThanOrEqualTo(Math.abs(newFrom - fromIndex) + 2 + Math.abs(newTo - toIndex) + 2);
            calls[0] = 0;
            assertThat(cursor.subList(fromElement, toElement)).containsExactlyElementsOf(list.subList(newFrom, newTo));
            assertThat(calls[0]).as("comparisons for subList(%d, %d) again", from, from + 1).isLessThanOrEqualTo(4);
            fromIndex = newFrom;
            toIndex = newTo;
        }
    }

    @Test
    @DisplayName("A range the list refuses is refused every time and leaves the cursor where it was")
    public void refusedRangeLeavesCursorUnchanged() {
        final ListCursor<Integer> cursor = ListCursor.fromStart(List.of(0, 2, 4, 6));
        assertThat(cursor.subList(0, 4)).containsExactly(0, 2);
        assertThatThrownBy(() -> cursor.subList(6, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cursor.subList(6, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThat(cursor.subList(0, 4)).containsExactly(0, 2);
    }

    @Test
    @DisplayName("A null range element is refused with an exception naming it")
    public void nullRangeElementIsRefused() {
        final ListCursor<Integer> cursor = ListCursor.fromStart(integerList);
        assertThatThrownBy(() -> cursor.subList(null, 1))
                .isInstanceOf(NullPointerException.class).hasMessage("fromElement");
        assertThatThrownBy(() -> cursor.subList(1, null))
                .isInstanceOf(NullPointerException.class).hasMessage("toElement");
        final ListCursor<Integer> empty = ListCursor.fromStart(List.<Integer>of());
        assertThatThrownBy(() -> empty.subList(null, 1))
                .isInstanceOf(NullPointerException.class).hasMessage("fromElement");
        assertThatThrownBy(() -> empty.subList(1, null))
                .isInstanceOf(NullPointerException.class).hasMessage("toElement");
    }

    /// Runs [#MOVES] on one cursor over `list`, made as `start` says, and checks that each gives what a new cursor
    /// gives, and the elements `v` of the list with `from <= v < to`.
    private static void assertMovesMatchScan(final Start start, final List<Integer> list) {
        final ListCursor<Integer> cursor = start.cursor(list);
        for (final int[] move : MOVES) {
            final int from = move[0];
            final int to = move[1];
            final List<Integer> expected = list.stream().filter(v -> from <= v && v < to).toList();
            assertThat(cursor.subList(from, to)).as("subList(%d, %d)", from, to)
                    .containsExactlyElementsOf(expected)
                    .containsExactlyElementsOf(ListCursor.fromStart(list).subList(from, to));
        }
    }

    /// Where a cursor's searches start.
    enum Start {
        FROM_START, FROM_END, BEFORE_START, AFTER_END;

        ListCursor<Integer> cursor(final List<Integer> list) {
            return switch (this) {
                case FROM_START -> ListCursor.fromStart(list);
                case FROM_END -> ListCursor.fromEnd(list);
                case BEFORE_START -> new ListCursor<>(list, -5);
                case AFTER_END -> new ListCursor<>(list, list.size() + 5);
            };
        }
    }

    /// An element that counts the comparisons it is asked to make, in a counter its list shares.
    private record Counted(int value, int[] calls) implements Comparable<Counted> {

        @Override
        public int compareTo(final Counted other) {
            calls[0]++;
            return Integer.compare(value, other.value);
        }
    }
}
