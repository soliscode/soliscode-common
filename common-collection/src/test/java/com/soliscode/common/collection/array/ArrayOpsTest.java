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

package com.soliscode.common.collection.array;

import java.util.Arrays;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// `ArrayOps.fill` (#9): the range overload fills `[start, end)` and nothing else, and both overloads refuse what
/// is not an array or a range of one, naming the arguments, before assigning anything.
@DisplayName("ArrayOps.fill")
public class ArrayOpsTest {

    private static final String[] ORIGINAL = {"a", "b", "c", "d", "e"};

    static Stream<Arguments> ranges() {
        return Stream.of(
                Arguments.of(1, 4, new String[] {"a", "x", "x", "x", "e"}),
                Arguments.of(0, 2, new String[] {"x", "x", "c", "d", "e"}),
                Arguments.of(3, 5, new String[] {"a", "b", "c", "x", "x"}),
                Arguments.of(2, 2, new String[] {"a", "b", "c", "d", "e"}),
                Arguments.of(0, 5, new String[] {"x", "x", "x", "x", "x"}));
    }

    @ParameterizedTest(name = "[{0}, {1})")
    @MethodSource("ranges")
    @DisplayName("fill(array, start, end, value) fills only [start, end)")
    void fillsOnlyTheRange(final int start, final int end, final String[] expected) {
        final String[] array = ORIGINAL.clone();
        ArrayOps.fill(array, start, end, "x");
        assertThat(array).containsExactly(expected);
    }

    @Test
    @DisplayName("fill(array, value) fills the whole array")
    void fillsTheWholeArray() {
        final String[] array = ORIGINAL.clone();
        ArrayOps.fill(array, "x");
        assertThat(array).containsExactly("x", "x", "x", "x", "x");
    }

    @ParameterizedTest(name = "[{0}, {1})")
    @MethodSource("badRanges")
    @DisplayName("fill(array, start, end, value) refuses a range that is not one of the array, changing nothing")
    void badRangeRefused(final int start, final int end) {
        final String[] array = ORIGINAL.clone();
        assertThatThrownBy(() -> ArrayOps.fill(array, start, end, "x"))
                .isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessage("start: " + start + ", end: " + end + ", length: 5");
        assertThat(array).containsExactly(ORIGINAL);
    }

    static Stream<Arguments> badRanges() {
        return Stream.of(Arguments.of(-1, 3), Arguments.of(3, 2), Arguments.of(2, 6), Arguments.of(6, 6));
    }

    @Test
    @DisplayName("both overloads refuse a null array, naming it")
    void nullArrayRefused() {
        assertThatThrownBy(() -> ArrayOps.fill((String[]) null, "x")).isInstanceOf(NullPointerException.class)
                .hasMessage("array");
        assertThatThrownBy(() -> ArrayOps.fill((String[]) null, 0, 0, "x")).isInstanceOf(NullPointerException.class)
                .hasMessage("array");
    }

    @Test
    @DisplayName("the range overload agrees with Arrays.fill on a valid range")
    void agreesWithArraysFill() {
        final String[] ours = ORIGINAL.clone();
        final String[] theirs = ORIGINAL.clone();
        ArrayOps.fill(ours, 1, 3, "x");
        Arrays.fill(theirs, 1, 3, "x");
        assertThat(ours).containsExactly(theirs);
    }
}
