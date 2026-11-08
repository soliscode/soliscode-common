package com.soliscode.common.collection;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.common.collection.list.MappedListCursor;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Tests for MappedListCursor")
public class MappedListCursorTest {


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
}
