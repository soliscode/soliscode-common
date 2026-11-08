package com.soliscode.common.collection;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.common.collection.list.ListCursor;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Tests for List Cursor")
public class ListCursorTest {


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
}
