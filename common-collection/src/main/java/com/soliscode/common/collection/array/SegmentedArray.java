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

import org.jspecify.annotations.Nullable;

/// A mutable array of elements stored in fixed-length segments, indexed as one array.
///
/// Its length is fixed when it is made. An element never set reads as `null`, as in a new Java array, and setting
/// `null` clears an element. A segment's storage is allocated on the first write of a non-null element in it, at
/// `min(segmentLength, length - segmentStart)` elements: a segment that is not the last costs its full segment length
/// on that write, and the last only the elements left. So a large array written sparsely costs only its table of
/// segments and the segments written.
///
/// ```java
/// SegmentedArray<String> a = new SegmentedArray<>(1024, 1_000_000);
/// a.set(999_999, "last");   // allocates the last segment only
/// a.get(0);                 // null
/// ```
///
/// It is not safe to share between threads without outside synchronisation.
///
/// @param <E> the type of the elements
public class SegmentedArray<E> {

    // Rows are null until allocated; elements are null until set.
    private final @Nullable Object[] @Nullable [] segmentTable;
    private final int segmentLength;
    private final int length;

    /// Creates an array of the given length, stored in segments of the given length, with every element `null`.
    ///
    /// @param segmentLengthArg the number of elements in each segment but the last; at least 1
    /// @param lengthArg the number of elements in the array; not negative
    /// @throws IllegalArgumentException if `segmentLengthArg` is less than 1 or `lengthArg` is negative
    public SegmentedArray(final int segmentLengthArg, final int lengthArg) {
        if (segmentLengthArg < 1) {
            throw new IllegalArgumentException("segmentLength: " + segmentLengthArg + " must be positive");
        }
        if (lengthArg < 0) {
            throw new IllegalArgumentException("length: " + lengthArg + " cannot be negative");
        }
        this.segmentLength = segmentLengthArg;
        this.length = lengthArg;
        // The number of segments, rounded up, without the overflow of (length + segmentLength - 1).
        this.segmentTable = new Object[lengthArg / segmentLengthArg + (lengthArg % segmentLengthArg == 0 ? 0 : 1)][];
    }

    /// Returns the element at the index.
    ///
    /// @param index the index of the element
    /// @return the element at the index, or `null` if none is set there
    /// @throws IndexOutOfBoundsException if the index is negative or not less than [#length()]; the message names
    ///         the index and the length (`index: -1, length: 5`)
    @SuppressWarnings("unchecked")
    public @Nullable E get(final int index) {
        checkIndex(index);
        @Nullable Object @Nullable [] segment = segmentTable[index / segmentLength];
        return segment == null ? null : (E) segment[index % segmentLength];
    }

    /// Replaces the element at the index. Setting `null` clears it.
    ///
    /// @param index the index of the element
    /// @param element the element to store, or `null` to clear the element
    /// @return the element previously at the index, or `null` if none was set there
    /// @throws IndexOutOfBoundsException if the index is negative or not less than [#length()]; the message names
    ///         the index and the length (`index: -1, length: 5`)
    public @Nullable E set(final int index, final @Nullable E element) {
        checkIndex(index); // here, not only through get, which a subclass may override
        @Nullable E oldValue = get(index);
        int s = index / segmentLength;
        @Nullable Object @Nullable [] segment = segmentTable[s];
        if (segment == null) {
            if (element == null) {
                return oldValue;
            }
            int segmentStart = s * segmentLength;
            segment = new Object[Math.min(segmentLength, length - segmentStart)];
            segmentTable[s] = segment;
        }
        segment[index % segmentLength] = element;
        return oldValue;
    }

    /// Returns the number of elements in this array, the length it was made with.
    ///
    /// @return the length of this array
    public int length() {
        return length;
    }

    /// Returns the number of elements in each segment but the last.
    ///
    /// @return the segment length
    public int segmentLength() {
        return segmentLength;
    }

    /// Returns the length of the segment's storage, 0 if it is not allocated yet; for the tests of this package.
    int segmentCapacity(final int segment) {
        @Nullable Object @Nullable [] storage = segmentTable[segment];
        return storage == null ? 0 : storage.length;
    }

    private void checkIndex(final int index) {
        if (index < 0 || index >= length) {
            throw new IndexOutOfBoundsException("index: " + index + ", length: " + length);
        }
    }
}
