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

package com.soliscode.common.collection.series;

import java.util.Comparator;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// `SegmentedArrayStorage` against `ParallelArrayStorage` given the same random operations by position: inserting,
/// appending, removing and removing ranges, with the segments split, merged, borrowed from and dropped. After each
/// operation the two hold the same points, read by index and by cursors in both directions, and every segment but
/// the first and last holds between `S/4` and `S` points.
@DisplayName("SegmentedArrayStorage")
public class SegmentedArrayStorageTest {

    private static void assertSame(final SegmentedArrayStorage<Integer, Integer> segmented,
                                   final ParallelArrayStorage<Integer, Integer> parallel) {
        final int n = parallel.size();
        assertThat(segmented.size()).isEqualTo(n);
        int total = 0;
        final int segments = segmented.segmentCount();
        for (int s = 0; s < segments; s++) {
            final int count = segmented.segmentSize(s);
            assertThat(count).as("segment %d of %d", s, segments).isBetween(1, segmented.segmentLength());
            if (s > 0 && s < segments - 1) {
                assertThat(count).as("segment %d of %d", s, segments)
                        .isGreaterThanOrEqualTo((segmented.segmentLength() + 3) / 4);
            }
            total += count;
        }
        assertThat(total).isEqualTo(n);
        final SeriesStorage.Cursor<Integer, Integer> forward = segmented.cursor(0);
        for (int i = 0; i < n; i++) {
            forward.moveTo(i);
            assertThat(segmented.key(i)).isEqualTo(parallel.key(i));
            assertThat(segmented.value(i)).isEqualTo(parallel.value(i));
            assertThat(forward.key()).isEqualTo(parallel.key(i));
            assertThat(forward.index()).isEqualTo(i);
        }
        final SeriesStorage.Cursor<Integer, Integer> backward = segmented.cursor(n);
        for (int i = n - 1; i >= 0; i--) {
            backward.moveTo(i);
            assertThat(backward.value()).isEqualTo(parallel.value(i));
        }
    }

    @ParameterizedTest(name = "segment length {0}")
    @ValueSource(ints = {4, 5, 6, 7, 8, 16})
    @DisplayName("holds the same points as the parallel arrays after random operations")
    void matchesParallelArrays(final int segmentLength) {
        final SegmentedArrayStorage<Integer, Integer> segmented = new SegmentedArrayStorage<>(segmentLength);
        final ParallelArrayStorage<Integer, Integer> parallel = new ParallelArrayStorage<>();
        final Random random = new Random(segmentLength);
        for (int op = 0; op < 3000; op++) {
            final int n = parallel.size();
            final int choice = random.nextInt(100);
            if (choice < 40 || n == 0) {
                final int index = random.nextInt(n + 1);
                segmented.insert(index, op, -op);
                parallel.insert(index, op, -op);
            } else if (choice < 55) {
                segmented.append(op, -op);
                parallel.append(op, -op);
            } else if (choice < 93) {
                final int index = random.nextInt(n);
                segmented.remove(index);
                parallel.remove(index);
            } else if (choice < 96) {
                final int from = random.nextInt(n + 1);
                final int to = from + random.nextInt(n - from + 1);
                segmented.removeRange(from, to);
                parallel.removeRange(from, to);
            } else if (choice < 99) {
                final int index = random.nextInt(n);
                assertThat(segmented.setValue(index, op)).isEqualTo(parallel.setValue(index, op));
            } else {
                segmented.clear();
                parallel.clear();
            }
            assertSame(segmented, parallel);
        }
    }

    @Test
    @DisplayName("search finds a key, or its insertion point, within a range of indexes")
    void search() {
        final SegmentedArrayStorage<Integer, Integer> storage = new SegmentedArrayStorage<>(4);
        for (int k = 0; k < 40; k += 2) {
            storage.append(k, k);
        }
        final Comparator<Integer> order = Comparator.naturalOrder();
        for (int from = 0; from <= 20; from += 3) {
            for (int to = from; to <= 20; to += 2) {
                for (int key = -1; key <= 41; key++) {
                    final Integer[] keys = new Integer[20];
                    for (int i = 0; i < 20; i++) {
                        keys[i] = 2 * i;
                    }
                    assertThat(storage.search(from, to, key, order)).as("[%d, %d) %d", from, to, key)
                            .isEqualTo(java.util.Arrays.binarySearch(keys, from, to, key));
                }
            }
        }
    }

    @Test
    @DisplayName("refuses a segment length below 4 and a segment outside the table")
    void refusals() {
        assertThatThrownBy(() -> new SegmentedArrayStorage<Integer, Integer>(3))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("segmentLength");
        assertThat(new SegmentedArrayStorage<Integer, Integer>().segmentLength())
                .isEqualTo(SegmentedArrayStorage.DEFAULT_SEGMENT_LENGTH);
        assertThatThrownBy(() -> new SegmentedArrayStorage<Integer, Integer>().segmentSize(0))
                .isInstanceOf(IndexOutOfBoundsException.class);
    }
}
