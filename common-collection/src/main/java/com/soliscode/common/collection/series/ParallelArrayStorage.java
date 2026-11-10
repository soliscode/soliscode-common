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

import java.util.Arrays;
import java.util.Comparator;

import org.jspecify.annotations.Nullable;

/// A [SeriesStorage] of two parallel arrays, of keys and of values, as [java.util.ArrayList] stores its elements:
/// reading by index is constant time, appending is constant time amortised, and inserting or removing before the end
/// moves the points after it.
///
/// | Operation | Cost |
/// |-----------|------|
/// | [#key], [#value], [#setValue], a [Cursor]'s moves | `O(1)` |
/// | [#search] | `O(log n)` |
/// | [#append] | `O(1)` amortised: the arrays grow by half again when full |
/// | [#insert], [#remove] | `O(n)`: the arrays after the index are shifted |
///
/// A point costs two references, 8 bytes with compressed references, beyond its key and value objects.
///
/// It is mutable and not thread-safe, and checks nothing: it is for an [AbstractSeries] to use (see
/// [SeriesStorage]).
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public final class ParallelArrayStorage<K, V> implements SeriesStorage<K, V> {

    private static final int DEFAULT_CAPACITY = 10;
    private static final @Nullable Object[] EMPTY = {};

    private @Nullable Object[] keys = EMPTY;
    private @Nullable Object[] values = EMPTY;
    private int size;

    /// Makes an empty storage. It costs `O(1)`: the arrays are allocated on the first point.
    public ParallelArrayStorage() {
        // The arrays are allocated on the first append or insert.
    }

    @Override
    public int size() {
        return size;
    }

    @SuppressWarnings("unchecked") // keys holds only K in [0, size), put there by insert and append
    private K keyAtIndex(final int index) {
        return (K) keys[index];
    }

    @SuppressWarnings("unchecked") // values holds only V in [0, size), put there by insert, append and setValue
    private V valueAtIndex(final int index) {
        return (V) values[index];
    }

    @Override
    public K key(final int index) {
        return keyAtIndex(index);
    }

    @Override
    public V value(final int index) {
        return valueAtIndex(index);
    }

    @Override
    public V setValue(final int index, final V value) {
        final V old = valueAtIndex(index);
        values[index] = value;
        return old;
    }

    @Override
    public int search(final int fromIndex, final int toIndex, final K key, final Comparator<? super K> comparator) {
        int low = fromIndex;
        int high = toIndex - 1;
        while (low <= high) {
            final int mid = (low + high) >>> 1;
            final int c = comparator.compare(keyAtIndex(mid), key);
            if (c < 0) {
                low = mid + 1;
            } else if (c > 0) {
                high = mid - 1;
            } else {
                return mid;
            }
        }
        return -(low + 1);
    }

    @Override
    public void insert(final int index, final K key, final V value) {
        if (size == keys.length) {
            grow(size + 1);
        }
        System.arraycopy(keys, index, keys, index + 1, size - index);
        System.arraycopy(values, index, values, index + 1, size - index);
        keys[index] = key;
        values[index] = value;
        size++;
    }

    @Override
    public void append(final K key, final V value) {
        if (size == keys.length) {
            grow(size + 1);
        }
        keys[size] = key;
        values[size] = value;
        size++;
    }

    @Override
    public void remove(final int index) {
        removeRange(index, index + 1);
    }

    @Override
    public void removeRange(final int fromIndex, final int toIndex) {
        System.arraycopy(keys, toIndex, keys, fromIndex, size - toIndex);
        System.arraycopy(values, toIndex, values, fromIndex, size - toIndex);
        final int newSize = size - (toIndex - fromIndex);
        Arrays.fill(keys, newSize, size, null);
        Arrays.fill(values, newSize, size, null);
        size = newSize;
    }

    @Override
    public void clear() {
        keys = EMPTY;
        values = EMPTY;
        size = 0;
    }

    /// Makes the arrays large enough for `capacity` points, as [java.util.ArrayList#ensureCapacity(int)] does.
    ///
    /// @param capacity the number of points the arrays should hold without growing
    /// @complexity `O(n)` if the arrays grow; `O(1)` otherwise
    public void ensureCapacity(final int capacity) {
        if (capacity > keys.length) {
            grow(capacity);
        }
    }

    /// Shrinks the arrays to the number of points, as [java.util.ArrayList#trimToSize()] does.
    ///
    /// @complexity `O(n)`
    public void trimToSize() {
        if (size < keys.length) {
            keys = size == 0 ? EMPTY : Arrays.copyOf(keys, size);
            values = size == 0 ? EMPTY : Arrays.copyOf(values, size);
        }
    }

    private void grow(final int minCapacity) {
        final int capacity = Math.max(Math.max(minCapacity, DEFAULT_CAPACITY), keys.length + (keys.length >> 1));
        keys = Arrays.copyOf(keys, capacity);
        values = Arrays.copyOf(values, capacity);
    }

    @Override
    public Cursor<K, V> cursor(final int index) {
        return new IndexCursor(index);
    }

    /// A cursor that is an index, and reads the storage's arrays as they are on each call.
    private final class IndexCursor implements Cursor<K, V> {
        private int position;

        IndexCursor(final int indexArg) {
            this.position = indexArg;
        }

        @Override
        public int index() {
            return position;
        }

        @Override
        public void moveTo(final int index) {
            position = index;
        }

        @Override
        public K key() {
            return keyAtIndex(position);
        }

        @Override
        public V value() {
            return valueAtIndex(position);
        }
    }
}
