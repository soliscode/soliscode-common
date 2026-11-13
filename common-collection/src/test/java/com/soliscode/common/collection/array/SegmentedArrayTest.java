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

import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// `SegmentedArray` (#9): it stores and returns values at the length asked for, allocates a segment on its first
/// write of a non-null element, shortens the last segment to the elements left, and refuses bad arguments naming them.
@DisplayName("SegmentedArray")
public class SegmentedArrayTest {

    static Stream<Arguments> shapes() {
        return Stream.of(
                Arguments.of(4, 12),
                Arguments.of(4, 10),
                Arguments.of(8, 3),
                Arguments.of(1, 5),
                Arguments.of(4, 0));
    }

    @ParameterizedTest(name = "segment length {0}, length {1}")
    @MethodSource("shapes")
    @DisplayName("every index can be set and read back, and the lengths are those asked for")
    void setAndGetEveryIndex(final int segmentLength, final int length) {
        final SegmentedArray<String> a = new SegmentedArray<>(segmentLength, length);
        assertThat(a.length()).isEqualTo(length);
        assertThat(a.segmentLength()).isEqualTo(segmentLength);
        for (int i = 0; i < length; i++) {
            assertThat(a.set(i, "e" + i)).isNull();
        }
        for (int i = 0; i < length; i++) {
            assertThat(a.get(i)).isEqualTo("e" + i);
        }
        for (int i = 0; i < length; i++) {
            assertThat(a.set(i, "f" + i)).isEqualTo("e" + i);
            assertThat(a.get(i)).isEqualTo("f" + i);
        }
    }

    @Test
    @DisplayName("an element never set reads null, in a segment never written and in one a neighbour's write made")
    void unsetElementsAreNull() {
        final SegmentedArray<String> a = new SegmentedArray<>(4, 10);
        assertThat(a.get(9)).isNull();
        a.set(1, "b");
        assertThat(a.get(0)).isNull();
        assertThat(a.get(2)).isNull();
        assertThat(a.get(5)).isNull();
    }

    @Test
    @DisplayName("setting null clears an element and returns the one before")
    void setNullClears() {
        final SegmentedArray<String> a = new SegmentedArray<>(4, 10);
        assertThat(a.set(6, "a")).isNull();
        assertThat(a.set(6, null)).isEqualTo("a");
        assertThat(a.get(6)).isNull();
        assertThat(a.set(6, null)).isNull();
    }

    @Test
    @DisplayName("a segment is allocated on its first non-null write, alone, and the last only as long as the elements"
            + " left")
    void allocation() {
        final SegmentedArray<String> a = new SegmentedArray<>(4, 10);
        assertThat(capacities(a)).containsExactly(0, 0, 0);
        a.set(5, null);
        assertThat(capacities(a)).containsExactly(0, 0, 0);
        a.set(5, "f");
        assertThat(capacities(a)).containsExactly(0, 4, 0);
        a.set(9, "j");
        assertThat(capacities(a)).containsExactly(0, 4, 2);
        a.set(0, "a");
        assertThat(capacities(a)).containsExactly(4, 4, 2);
    }

    @Test
    @DisplayName("a segment length past the array's length allocates only the elements there are")
    void hugeSegmentLength() {
        final SegmentedArray<String> a = new SegmentedArray<>(Integer.MAX_VALUE, 1);
        a.set(0, "x");
        assertThat(a.get(0)).isEqualTo("x");
        assertThat(a.segmentCapacity(0)).isEqualTo(1);
    }

    @Test
    @DisplayName("a length of Integer.MAX_VALUE does not overflow the segment count, and its last segment works")
    void maximumLength() {
        final int segmentLength = 1 << 16;
        final SegmentedArray<String> a = new SegmentedArray<>(segmentLength, Integer.MAX_VALUE);
        assertThat(a.length()).isEqualTo(Integer.MAX_VALUE);
        final int lastSegment = Integer.MAX_VALUE / segmentLength;
        final int lastStart = lastSegment * segmentLength;
        a.set(lastStart, "first");
        a.set(Integer.MAX_VALUE - 1, "last");
        assertThat(a.get(lastStart)).isEqualTo("first");
        assertThat(a.get(Integer.MAX_VALUE - 1)).isEqualTo("last");
        assertThat(a.segmentCapacity(lastSegment)).isEqualTo(segmentLength - 1);
        assertThat(a.segmentCapacity(lastSegment - 1)).isZero();
    }

    @ParameterizedTest(name = "length {0}, index {1}")
    @MethodSource("badIndexes")
    @DisplayName("get and set refuse an index outside the array, naming it")
    void badIndexRefused(final int length, final int index) {
        final SegmentedArray<String> a = new SegmentedArray<>(4, length);
        final String message = "index: " + index + ", length: " + length;
        assertThatThrownBy(() -> a.get(index)).isInstanceOf(IndexOutOfBoundsException.class).hasMessage(message);
        assertThatThrownBy(() -> a.set(index, "x")).isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessage(message);
    }

    static Stream<Arguments> badIndexes() {
        return Stream.of(Arguments.of(10, -1), Arguments.of(10, 10), Arguments.of(0, 0), Arguments.of(0, -1));
    }

    @Test
    @DisplayName("set checks the index itself, even where a subclass overrides get")
    void setChecksIndexWithoutGet() {
        final SegmentedArray<String> a = new SegmentedArray<>(4, 10) {
            @Override
            public @Nullable String get(final int index) {
                return null;
            }
        };
        assertThatThrownBy(() -> a.set(10, null)).isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessage("index: 10, length: 10");
        assertThatThrownBy(() -> a.set(-1, "x")).isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessage("index: -1, length: 10");
    }

    @Test
    @DisplayName("the constructor refuses a segment length below 1 and a negative length, naming them")
    void badConstructorArgumentsRefused() {
        assertThatThrownBy(() -> new SegmentedArray<String>(0, 10)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("segmentLength: 0 must be positive");
        assertThatThrownBy(() -> new SegmentedArray<String>(-1, 10)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("segmentLength: -1 must be positive");
        assertThatThrownBy(() -> new SegmentedArray<String>(4, -1)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("length: -1 cannot be negative");
    }

    private static int[] capacities(final SegmentedArray<?> a) {
        final int segments = a.length() / a.segmentLength() + (a.length() % a.segmentLength() == 0 ? 0 : 1);
        final int[] result = new int[segments];
        for (int s = 0; s < segments; s++) {
            result[s] = a.segmentCapacity(s);
        }
        return result;
    }
}
