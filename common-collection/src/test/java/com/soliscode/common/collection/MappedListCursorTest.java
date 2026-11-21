/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.common.collection.list.MappedListCursor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Tests for MappedListCursor")
public class MappedListCursorTest {

    /// An ascending list with runs of equal values.
    private static final List<Integer> ASCENDING = List.of(1, 1, 2, 2, 2, 4, 5, 5, 7, 9, 9);

    /// Moves over [#ASCENDING]: forward, back, jumps, repeats, empty ranges, and ranges before the first element and
    /// after the last.
    private static final int[][] ASCENDING_MOVES = {
        {1, 2}, {2, 5}, {5, 10}, {9, 10}, {10, 12}, {0, 1}, {-3, 0}, {3, 6}, {3, 6}, {7, 7}, {1, 9}, {2, 2},
        {0, 20}, {9, 9}, {4, 5}, {1, 1}, {12, 15}, {-5, -2}, {5, 7}, {2, 4}
    };

    /// The same values, in descending order.
    private static final List<Integer> DESCENDING = List.of(9, 9, 7, 5, 5, 4, 2, 2, 2, 1, 1);

    /// Moves over [#DESCENDING] in the reverse order: `{from, to}` is the range `from >= v > to`.
    private static final int[][] DESCENDING_MOVES = {
        {10, 9}, {9, 5}, {5, 1}, {1, 0}, {0, -3}, {20, 10}, {7, 4}, {7, 4}, {2, 2}, {9, 0}, {4, 2}, {12, 11}
    };


    private List<Integer> integerList = List.of(0, 2, 4, 6, 8, 10);

    static Stream<Arguments> simpleRateTestCaseProvider() {
        return Stream.of(
            //           from  to  expected
            Arguments.of(0.0,    11.0, List.of(0, 2, 4, 6, 8, 10)),
            Arguments.of(0.0,     1.0, List.of(0)),
            Arguments.of(0.0,     2.0, List.of(0)),
            Arguments.of(0.0,     3.0, List.of(0, 2)),
            Arguments.of(1.0,     9.0, List.of(2, 4, 6, 8)),
            Arguments.of(0.0,    10.0, List.of(0, 2, 4, 6, 8)),
            Arguments.of(-2.0,   -1.0, List.of()),
            Arguments.of(11.0,   13.0, List.of())
        );
    }

    @ParameterizedTest(name = "subList({0},{1}) = {3}")
    @MethodSource("simpleRateTestCaseProvider")
    public void testSubListFromStartForIntegers(final double fromIndex, final double toIndex,
            final List<Integer> expected) {
        MappedListCursor<Integer, Double> cursor = MappedListCursor.fromStart(integerList, (Integer i) -> (double) i);
        List<Integer> subList = cursor.subList(fromIndex, toIndex);
        assertThat(subList).containsExactlyElementsOf(expected);
    }

    @ParameterizedTest(name = "subList({0},{1}) = {3}")
    @MethodSource("simpleRateTestCaseProvider")
    public void testSubListFromEndForIntegers(final double fromIndex, final double toIndex,
            final List<Integer> expected) {
        MappedListCursor<Integer, Double> cursor = MappedListCursor.fromEnd(integerList, (Integer i) -> (double) i);
        List<Integer> subList = cursor.subList(fromIndex, toIndex);
        assertThat(subList).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("Test waling forward on the list")
    public void testWalkingForwardAndBackwardOnList() {
        MappedListCursor<Integer, Double> cursor = MappedListCursor.fromStart(integerList, (Integer i) -> (double) i);
        List<Integer> s1 = cursor.subList(0.0, 4.0);
        assertThat(s1).containsExactlyElementsOf(List.of(0, 2));
        List<Integer> s2 = cursor.subList(4.0, 8.0);
        assertThat(s2).containsExactlyElementsOf(List.of(4, 6));
        List<Integer> s3 = cursor.subList(8.0, 12.0);
        assertThat(s3).containsExactlyElementsOf(List.of(8, 10));
        List<Integer> s4 = cursor.subList(4.0, 8.0);
        assertThat(s4).containsExactlyElementsOf(List.of(4, 6));
        List<Integer> s5 = cursor.subList(0.0, 4.0);
        assertThat(s5).containsExactlyElementsOf(List.of(0, 2));
    }

    @ParameterizedTest(name = "from {0}")
    @EnumSource(Start.class)
    @DisplayName("Every move over an ascending list gives the sub-list a scan from the start gives")
    public void movesOverAscendingListMatchScan(final Start start) {
        assertMovesMatchScan(start, ASCENDING, Comparator.naturalOrder(), ASCENDING_MOVES);
    }

    @ParameterizedTest(name = "from {0}")
    @EnumSource(Start.class)
    @DisplayName("Every move over a descending list, with a reversed comparator, gives the sub-list a scan gives")
    public void movesOverDescendingListMatchScan(final Start start) {
        assertMovesMatchScan(start, DESCENDING, Comparator.reverseOrder(), DESCENDING_MOVES);
    }

    @ParameterizedTest(name = "from {0}")
    @EnumSource(Start.class)
    @DisplayName("Every move over an empty list gives the empty list")
    public void movesOverEmptyListGiveEmptyList(final Start start) {
        assertMovesMatchScan(start, List.of(), Comparator.naturalOrder(), ASCENDING_MOVES);
    }

    @Test
    @DisplayName("An empty range at the first element after a longer one gives the empty list")
    public void emptyRangeAtFirstElementAfterLongerRange() {
        MappedListCursor<Integer, Double> cursor = MappedListCursor.fromStart(integerList, (Integer i) -> (double) i);
        assertThat(cursor.subList(0.0, 4.0)).containsExactly(0, 2);
        assertThat(cursor.subList(0.0, 0.0)).isEmpty();
    }

    @Test
    @DisplayName("Each search starts where the cursor last was, walking forward and back")
    public void searchStartsFromLastPosition() {
        final int size = 100;
        final List<Integer> list = IntStream.range(0, size).boxed().toList();
        final int[] calls = {0};
        final Function<Integer, Integer> mapper = i -> {
            calls[0]++;
            return i;
        };
        final MappedListCursor<Integer, Integer> cursor = MappedListCursor.fromStart(list, mapper);
        final IntStream forward = IntStream.rangeClosed(0, size + 1);
        final IntStream back = IntStream.iterate(size + 1, i -> i >= -1, i -> i - 1);
        int fromIndex = 0;
        int toIndex = 0;
        for (final int from : IntStream.concat(forward, back).toArray()) {
            final int newFrom = Math.clamp(from, 0, size);
            final int newTo = Math.clamp(from + 1, 0, size);
            calls[0] = 0;
            assertThat(cursor.subList(from, from + 1)).containsExactlyElementsOf(list.subList(newFrom, newTo));
            assertThat(calls[0]).as("mapper calls for subList(%d, %d)", from, from + 1)
                    .isLessThanOrEqualTo(Math.abs(newFrom - fromIndex) + 2 + Math.abs(newTo - toIndex) + 2);
            calls[0] = 0;
            assertThat(cursor.subList(from, from + 1)).containsExactlyElementsOf(list.subList(newFrom, newTo));
            assertThat(calls[0]).as("mapper calls for subList(%d, %d) again", from, from + 1).isLessThanOrEqualTo(4);
            fromIndex = newFrom;
            toIndex = newTo;
        }
    }

    @Test
    @DisplayName("A null range value is refused with an exception naming it")
    public void nullRangeValueIsRefused() {
        final MappedListCursor<Integer, Double> cursor =
                MappedListCursor.fromStart(integerList, (Integer i) -> (double) i);
        assertThatThrownBy(() -> cursor.subList(null, 1.0))
                .isInstanceOf(NullPointerException.class).hasMessage("fromMappedValue");
        assertThatThrownBy(() -> cursor.subList(1.0, null))
                .isInstanceOf(NullPointerException.class).hasMessage("toMappedValue");
        final MappedListCursor<Integer, Double> empty =
                MappedListCursor.fromStart(List.<Integer>of(), (Integer i) -> (double) i);
        assertThatThrownBy(() -> empty.subList(null, 1.0))
                .isInstanceOf(NullPointerException.class).hasMessage("fromMappedValue");
        assertThatThrownBy(() -> empty.subList(1.0, null))
                .isInstanceOf(NullPointerException.class).hasMessage("toMappedValue");
    }

    @Test
    @DisplayName("A range the list refuses is refused every time and leaves the cursor where it was")
    public void refusedRangeLeavesCursorUnchanged() {
        final MappedListCursor<Integer, Integer> cursor = MappedListCursor.fromStart(List.of(0, 2, 4, 6), i -> i);
        assertThat(cursor.subList(0, 4)).containsExactly(0, 2);
        assertThatThrownBy(() -> cursor.subList(6, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cursor.subList(6, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThat(cursor.subList(0, 4)).containsExactly(0, 2);
    }

    /// Runs `moves` on one cursor over `list`, made as `start` says, and checks that each gives what a new cursor
    /// gives, and the elements `v` of the list with `from <= v < to` by `comparator`.
    private static void assertMovesMatchScan(final Start start, final List<Integer> list,
            final Comparator<Integer> comparator, final int[][] moves) {
        final Function<Integer, Integer> mapper = Function.identity();
        final MappedListCursor<Integer, Integer> cursor = start.cursor(list, mapper, comparator);
        for (final int[] move : moves) {
            final int from = move[0];
            final int to = move[1];
            final List<Integer> expected = list.stream()
                    .filter(v -> comparator.compare(from, v) <= 0 && comparator.compare(v, to) < 0)
                    .toList();
            assertThat(cursor.subList(from, to)).as("subList(%d, %d)", from, to)
                    .containsExactlyElementsOf(expected)
                    .containsExactlyElementsOf(MappedListCursor.fromStart(list, mapper, comparator).subList(from, to));
        }
    }

    /// Where a cursor's searches start.
    enum Start {
        FROM_START, FROM_END, BEFORE_START, AFTER_END;

        MappedListCursor<Integer, Integer> cursor(final List<Integer> list, final Function<Integer, Integer> mapper,
                final Comparator<Integer> comparator) {
            return switch (this) {
                case FROM_START -> MappedListCursor.fromStart(list, mapper, comparator);
                case FROM_END -> MappedListCursor.fromEnd(list, mapper, comparator);
                case BEFORE_START -> new MappedListCursor<>(list, -5, mapper, comparator);
                case AFTER_END -> new MappedListCursor<>(list, list.size() + 5, mapper, comparator);
            };
        }
    }
}
