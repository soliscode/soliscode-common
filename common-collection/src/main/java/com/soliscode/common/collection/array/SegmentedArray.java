package com.soliscode.common.collection.array;

import java.util.Objects;

/// A mutable array of elements stored in fixed-length segments, indexed as one array.
///
/// It is unfinished: the segments are never allocated, so [#get] and [#set] fail on any index.
///
/// @param <E> the type of the elements
public class SegmentedArray<E> {

    private static final int DEFAULT_SEGMENT_TABLE_CAPACITY = 64;

    private Object[][] segmentTable;
    private int segmentLength;
    private int length;

    /// Creates an array with room for 64 segments of the given length; its length is 64 times the segment length.
    ///
    /// @param segmentLengthArg the number of elements in each segment
    /// @param lengthArg the requested length; the current implementation does not use it
    public SegmentedArray(final int segmentLengthArg, final int lengthArg) {
        this.segmentTable= new Object[DEFAULT_SEGMENT_TABLE_CAPACITY][];
        this.segmentLength = segmentLengthArg;
        this.length = DEFAULT_SEGMENT_TABLE_CAPACITY * segmentLengthArg;
    }

    /// Returns the element at the index.
    ///
    /// @param index the index of the element
    /// @return the element at the index
    /// @throws IndexOutOfBoundsException if the index is negative or not less than [#length()]
    @SuppressWarnings("unchecked")
    public E get(final int index) {
        Objects.checkIndex(index, length);
        return (E) segmentTable[index / segmentLength][index % segmentLength];
    }

    /// Replaces the element at the index.
    ///
    /// @param index the index of the element
    /// @param element the element to store
    /// @return the element previously at the index
    /// @throws IndexOutOfBoundsException if the index is negative or not less than [#length()]
    public E set(final int index, final E element) {
        Objects.checkIndex(index, length);
        E oldValue = get(index);
        segmentTable[index / segmentLength][index % segmentLength] = element;
        return oldValue;
    }

    /// Returns the number of elements in this array.
    ///
    /// @return the length of this array
    public int length() {
        return length;
    }

    /// Returns the number of elements in each segment.
    ///
    /// @return the segment length
    public int segmentLength() {
        return segmentLength;
    }
}
