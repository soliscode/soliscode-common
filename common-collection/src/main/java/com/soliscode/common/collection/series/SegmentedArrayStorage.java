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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/// A [SeriesStorage] of segments: the points in arrays of at most `S` points each, the segment length, with a
/// table of where each segment starts. Inserting or removing moves the points of one segment and updates the table,
/// rather than moving every point after the index, at the cost of a search of the table to read by index.
///
/// | Operation | Cost, for `n` points in `m` segments |
/// |-----------|------|
/// | [#key], [#value], [#setValue] | `O(log m)`; `O(1)` for the first and last indexes |
/// | A [Cursor]'s move to an adjacent index | `O(1)` |
/// | [#search] | `O(log n)` |
/// | [#append] | `O(1)` amortised: a new segment when the last is full |
/// | [#insert], [#remove] | `O(S + m)`: the points of one segment shifted, and the table updated |
///
/// A full segment is split in half to insert into it. A segment left with fewer than `⌈S/4⌉` points by a removal
/// is merged with a neighbour when the two fit in one segment, and otherwise takes points from that neighbour until
/// it holds `⌈S/4⌉`; an empty segment is dropped. So every segment but the first and last holds at least `S/4`
/// points, and `m` is at most `4n/S + 1`.
///
/// It is mutable and not thread-safe, and checks nothing: it is for an [AbstractSeries] to use (see
/// [SeriesStorage]).
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public final class SegmentedArrayStorage<K, V> implements SeriesStorage<K, V> {

    /// The segment length used when none is given.
    public static final int DEFAULT_SEGMENT_LENGTH = 512;

    /// The least segment length allowed.
    public static final int MIN_SEGMENT_LENGTH = 4;

    private final int segmentLength;
    private final int minFill;
    private @Nullable Object[][] keySegments = new Object[0][];
    private @Nullable Object[][] valueSegments = new Object[0][];
    private int[] counts = new int[0];
    private int[] starts = new int[0];
    private int segments;
    private int size;

    /// Makes an empty storage with segments of [#DEFAULT_SEGMENT_LENGTH] points. It costs `O(1)`.
    public SegmentedArrayStorage() {
        this(DEFAULT_SEGMENT_LENGTH);
    }

    /// Makes an empty storage with segments of `segmentLength` points. It costs `O(1)`.
    ///
    /// @param segmentLengthArg the most points a segment holds, at least [#MIN_SEGMENT_LENGTH]
    /// @throws IllegalArgumentException if `segmentLength` is less than [#MIN_SEGMENT_LENGTH]
    public SegmentedArrayStorage(final int segmentLengthArg) {
        if (segmentLengthArg < MIN_SEGMENT_LENGTH) {
            throw new IllegalArgumentException(
                    "segmentLength: " + segmentLengthArg + " is less than " + MIN_SEGMENT_LENGTH);
        }
        this.segmentLength = segmentLengthArg;
        this.minFill = (segmentLengthArg + 3) / 4;
    }

    /// Returns the most points a segment holds.
    ///
    /// @return the segment length
    /// @complexity `O(1)`
    public int segmentLength() {
        return segmentLength;
    }

    /// Returns the number of segments in use.
    ///
    /// @return the number of segments
    /// @complexity `O(1)`
    public int segmentCount() {
        return segments;
    }

    /// Returns the number of points in a segment.
    ///
    /// @param segment a segment, in `[0, segmentCount())`
    /// @return the number of points it holds
    /// @throws IndexOutOfBoundsException if `segment` is not in `[0, segmentCount())`
    /// @complexity `O(1)`
    public int segmentSize(final int segment) {
        return counts[Objects.checkIndex(segment, segments)];
    }

    @Override
    public int size() {
        return size;
    }

    @SuppressWarnings("unchecked") // the key segments hold only K at their counted places, put there by this class
    private K keyIn(final int segment, final int offset) {
        return (K) keySegments[segment][offset];
    }

    @SuppressWarnings("unchecked") // the value segments hold only V at their counted places, put there by this class
    private V valueIn(final int segment, final int offset) {
        return (V) valueSegments[segment][offset];
    }

    /// The segment that holds `index`, in `[0, size)`.
    private int locate(final int index) {
        final int last = segments - 1;
        if (index >= starts[last]) {
            return last;
        }
        if (index < counts[0]) {
            return 0;
        }
        // Appending leaves every segment but the last full, and then the segment is index / S.
        final int guess = index / segmentLength;
        if (guess < last && starts[guess] <= index && index < starts[guess] + counts[guess]) {
            return guess;
        }
        int low = 1;
        int high = last - 1;
        while (low < high) {
            final int mid = (low + high + 1) >>> 1;
            if (starts[mid] <= index) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    @Override
    public K key(final int index) {
        final int s = locate(index);
        return keyIn(s, index - starts[s]);
    }

    @Override
    public V value(final int index) {
        final int s = locate(index);
        return valueIn(s, index - starts[s]);
    }

    @Override
    public V setValue(final int index, final V value) {
        final int s = locate(index);
        final int offset = index - starts[s];
        final V old = valueIn(s, offset);
        valueSegments[s][offset] = value;
        return old;
    }

    @Override
    public int search(final int fromIndex, final int toIndex, final K key, final Comparator<? super K> comparator) {
        if (fromIndex >= toIndex) {
            return -(fromIndex + 1);
        }
        // The last segment in the range whose first key in the range is at or before the key.
        int low = locate(fromIndex);
        int high = locate(toIndex - 1);
        int found = -1;
        while (low <= high) {
            final int mid = (low + high) >>> 1;
            final int first = Math.max(starts[mid], fromIndex) - starts[mid];
            if (comparator.compare(keyIn(mid, first), key) <= 0) {
                found = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        if (found < 0) {
            return -(fromIndex + 1);
        }
        final int base = starts[found];
        int lo = Math.max(base, fromIndex) - base;
        int hi = Math.min(base + counts[found], toIndex) - base - 1;
        while (lo <= hi) {
            final int mid = (lo + hi) >>> 1;
            final int c = comparator.compare(keyIn(found, mid), key);
            if (c < 0) {
                lo = mid + 1;
            } else if (c > 0) {
                hi = mid - 1;
            } else {
                return base + mid;
            }
        }
        return -(base + lo + 1);
    }

    @Override
    public void insert(final int index, final K key, final V value) {
        if (index == size) {
            append(key, value);
            return;
        }
        int s = locate(index);
        int offset = index - starts[s];
        if (counts[s] == segmentLength) {
            split(s);
            if (offset > counts[s]) {
                offset -= counts[s];
                s++;
            }
        }
        final int count = counts[s];
        System.arraycopy(keySegments[s], offset, keySegments[s], offset + 1, count - offset);
        System.arraycopy(valueSegments[s], offset, valueSegments[s], offset + 1, count - offset);
        keySegments[s][offset] = key;
        valueSegments[s][offset] = value;
        counts[s] = count + 1;
        size++;
        updateStarts(s + 1);
    }

    @Override
    public void append(final K key, final V value) {
        if (segments == 0 || counts[segments - 1] == segmentLength) {
            addSegment(segments);
            starts[segments - 1] = size;
        }
        final int s = segments - 1;
        keySegments[s][counts[s]] = key;
        valueSegments[s][counts[s]] = value;
        counts[s]++;
        size++;
    }

    @Override
    public void remove(final int index) {
        final int s = locate(index);
        final int offset = index - starts[s];
        final int count = counts[s];
        System.arraycopy(keySegments[s], offset + 1, keySegments[s], offset, count - offset - 1);
        System.arraycopy(valueSegments[s], offset + 1, valueSegments[s], offset, count - offset - 1);
        keySegments[s][count - 1] = null;
        valueSegments[s][count - 1] = null;
        counts[s] = count - 1;
        size--;
        rebalance(s);
    }

    @Override
    public void removeRange(final int fromIndex, final int toIndex) {
        if (fromIndex == toIndex) {
            return;
        }
        if (fromIndex == 0 && toIndex == size) {
            clear();
            return;
        }
        final int kept = size - (toIndex - fromIndex);
        final List<K> keptKeys = new ArrayList<>(kept);
        final List<V> keptValues = new ArrayList<>(kept);
        final Cursor<K, V> c = cursor(0);
        for (int i = 0; i < size; i++) {
            c.moveTo(i);
            if (i < fromIndex || i >= toIndex) {
                keptKeys.add(c.key());
                keptValues.add(c.value());
            }
        }
        clear();
        for (int i = 0; i < kept; i++) {
            append(keptKeys.get(i), keptValues.get(i));
        }
    }

    @Override
    public void clear() {
        keySegments = new Object[0][];
        valueSegments = new Object[0][];
        counts = new int[0];
        starts = new int[0];
        segments = 0;
        size = 0;
    }

    /// Makes an empty segment at `at`, moving the segments from `at` on up by one. Its start is not set.
    private void addSegment(final int at) {
        if (segments == counts.length) {
            final int capacity = Math.max(4, segments + (segments >> 1));
            keySegments = Arrays.copyOf(keySegments, capacity);
            valueSegments = Arrays.copyOf(valueSegments, capacity);
            counts = Arrays.copyOf(counts, capacity);
            starts = Arrays.copyOf(starts, capacity);
        }
        System.arraycopy(keySegments, at, keySegments, at + 1, segments - at);
        System.arraycopy(valueSegments, at, valueSegments, at + 1, segments - at);
        System.arraycopy(counts, at, counts, at + 1, segments - at);
        System.arraycopy(starts, at, starts, at + 1, segments - at);
        keySegments[at] = new Object[segmentLength];
        valueSegments[at] = new Object[segmentLength];
        counts[at] = 0;
        segments++;
    }

    /// Removes the segment at `at`, moving the segments after it down by one. The starts are not updated.
    private void dropSegment(final int at) {
        System.arraycopy(keySegments, at + 1, keySegments, at, segments - at - 1);
        System.arraycopy(valueSegments, at + 1, valueSegments, at, segments - at - 1);
        System.arraycopy(counts, at + 1, counts, at, segments - at - 1);
        System.arraycopy(starts, at + 1, starts, at, segments - at - 1);
        segments--;
        keySegments[segments] = null;
        valueSegments[segments] = null;
        counts[segments] = 0;
    }

    /// Splits the full segment `s` into two halves, the second at `s + 1`.
    private void split(final int s) {
        addSegment(s + 1);
        final int half = counts[s] / 2;
        final int moved = counts[s] - half;
        System.arraycopy(keySegments[s], half, keySegments[s + 1], 0, moved);
        System.arraycopy(valueSegments[s], half, valueSegments[s + 1], 0, moved);
        Arrays.fill(keySegments[s], half, counts[s], null);
        Arrays.fill(valueSegments[s], half, counts[s], null);
        counts[s] = half;
        counts[s + 1] = moved;
        starts[s + 1] = starts[s] + half;
    }

    /// Restores the fill of segment `s` after a removal from it, and updates the starts after it.
    private void rebalance(final int s) {
        if (counts[s] == 0) {
            dropSegment(s);
            updateStarts(s);
            return;
        }
        if (counts[s] >= minFill || segments == 1) {
            updateStarts(s + 1);
            return;
        }
        final int neighbour = s > 0 ? s - 1 : s + 1;
        final int left = Math.min(s, neighbour);
        final int right = Math.max(s, neighbour);
        if (counts[left] + counts[right] <= segmentLength) {
            System.arraycopy(keySegments[right], 0, keySegments[left], counts[left], counts[right]);
            System.arraycopy(valueSegments[right], 0, valueSegments[left], counts[left], counts[right]);
            counts[left] += counts[right];
            dropSegment(right);
        } else if (neighbour < s) {
            borrowFromLeft(s, minFill - counts[s]);
        } else {
            borrowFromRight(s, minFill - counts[s]);
        }
        updateStarts(left + 1);
    }

    /// Moves the last `need` points of segment `s - 1` to the front of segment `s`.
    private void borrowFromLeft(final int s, final int need) {
        final int from = s - 1;
        System.arraycopy(keySegments[s], 0, keySegments[s], need, counts[s]);
        System.arraycopy(valueSegments[s], 0, valueSegments[s], need, counts[s]);
        System.arraycopy(keySegments[from], counts[from] - need, keySegments[s], 0, need);
        System.arraycopy(valueSegments[from], counts[from] - need, valueSegments[s], 0, need);
        Arrays.fill(keySegments[from], counts[from] - need, counts[from], null);
        Arrays.fill(valueSegments[from], counts[from] - need, counts[from], null);
        counts[from] -= need;
        counts[s] += need;
    }

    /// Moves the first `need` points of segment `s + 1` to the end of segment `s`.
    private void borrowFromRight(final int s, final int need) {
        final int from = s + 1;
        System.arraycopy(keySegments[from], 0, keySegments[s], counts[s], need);
        System.arraycopy(valueSegments[from], 0, valueSegments[s], counts[s], need);
        System.arraycopy(keySegments[from], need, keySegments[from], 0, counts[from] - need);
        System.arraycopy(valueSegments[from], need, valueSegments[from], 0, counts[from] - need);
        Arrays.fill(keySegments[from], counts[from] - need, counts[from], null);
        Arrays.fill(valueSegments[from], counts[from] - need, counts[from], null);
        counts[from] -= need;
        counts[s] += need;
    }

    /// Recomputes the starts of the segments from `from` on.
    private void updateStarts(final int from) {
        int s = from;
        if (s == 0 && segments > 0) {
            starts[0] = 0;
            s = 1;
        }
        for (; s < segments; s++) {
            starts[s] = starts[s - 1] + counts[s - 1];
        }
    }

    @Override
    public Cursor<K, V> cursor(final int index) {
        return new SegmentCursor(index);
    }

    /// A cursor that holds a segment and an offset in it, and steps between neighbouring segments.
    private final class SegmentCursor implements Cursor<K, V> {
        private int position;
        private int segment;
        private int offset;

        SegmentCursor(final int indexArg) {
            reposition(indexArg);
        }

        private void reposition(final int index) {
            position = index;
            if (segments == 0) {
                segment = 0;
                offset = 0;
            } else if (index == size) {
                segment = segments - 1;
                offset = counts[segment];
            } else {
                segment = locate(index);
                offset = index - starts[segment];
            }
        }

        @Override
        public int index() {
            return position;
        }

        @Override
        public void moveTo(final int index) {
            if (index == position + 1) {
                offset++;
                if (offset == counts[segment] && segment < segments - 1) {
                    segment++;
                    offset = 0;
                }
                position = index;
            } else if (index == position - 1) {
                if (offset > 0) {
                    offset--;
                } else {
                    segment--;
                    offset = counts[segment] - 1;
                }
                position = index;
            } else if (index != position) {
                reposition(index);
            }
        }

        @Override
        public K key() {
            return keyIn(segment, offset);
        }

        @Override
        public V value() {
            return valueIn(segment, offset);
        }
    }
}
