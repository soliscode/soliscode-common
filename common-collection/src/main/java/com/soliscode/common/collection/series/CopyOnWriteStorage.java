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

/// The storage of a write to a [CopyOnWriteSeries]: a fork of the current state's [FrozenStorage], private to the
/// writer, which holds the series' lock (concurrent-series.md section 3.1).
///
/// It starts sharing the state's arrays. While it shares them, an append writes the next slot in place when the
/// arrays have room: no published state reads that slot, since every state on the arrays has a size at most this
/// storage's starting size. Any other change first copies the arrays. [#freeze()] makes the state to publish, and
/// the storage is not used after it.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
final class CopyOnWriteStorage<K, V> implements SeriesStorage<K, V> {

    private static final int DEFAULT_CAPACITY = 10;
    private static final @Nullable Object[] EMPTY = {};

    private @Nullable Object[] keys;
    private @Nullable Object[] values;
    private int size;
    /// The size of the state this was forked from: no published state reads a slot at or past it.
    private final int forkedSize;
    /// Whether the arrays are still the state's.
    private boolean shared;
    /// Whether any point was changed.
    private boolean changed;

    /// Makes a fork of a state's arrays and size.
    CopyOnWriteStorage(final @Nullable Object[] keysArg, final @Nullable Object[] valuesArg, final int sizeArg) {
        this.keys = keysArg;
        this.values = valuesArg;
        this.size = sizeArg;
        this.forkedSize = sizeArg;
        this.shared = true;
    }

    /// Makes an empty storage of its own arrays.
    CopyOnWriteStorage() {
        this.keys = EMPTY;
        this.values = EMPTY;
        this.forkedSize = 0;
        this.shared = false;
    }

    /// Whether any point was added, removed or given a value.
    boolean changed() {
        return changed;
    }

    /// The state to publish: these arrays and size, which nothing writes below the size from now on.
    FrozenStorage<K, V> freeze() {
        return new FrozenStorage<>(keys, values, size);
    }

    /// Drops what a failed write appended in place, so that the shared arrays keep nothing alive past the state's
    /// size.
    void discard() {
        if (shared) {
            Arrays.fill(keys, forkedSize, size, null);
            Arrays.fill(values, forkedSize, size, null);
        }
        size = forkedSize;
    }

    /// Binary search of `keys` in `[fromIndex, toIndex)`, with [java.util.Collections#binarySearch]'s convention.
    @SuppressWarnings("unchecked") // keys holds only K in the range searched
    static <K> int search(final @Nullable Object[] keys, final int fromIndex, final int toIndex, final K key,
                          final Comparator<? super K> comparator) {
        int low = fromIndex;
        int high = toIndex - 1;
        while (low <= high) {
            final int mid = (low + high) >>> 1;
            final int c = comparator.compare((K) keys[mid], key);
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
    public int size() {
        return size;
    }

    @Override
    @SuppressWarnings("unchecked") // keys holds only K in [0, size)
    public K key(final int index) {
        return (K) keys[index];
    }

    @Override
    @SuppressWarnings("unchecked") // values holds only V in [0, size)
    public V value(final int index) {
        return (V) values[index];
    }

    @Override
    public int search(final int fromIndex, final int toIndex, final K key, final Comparator<? super K> comparator) {
        return search(keys, fromIndex, toIndex, key, comparator);
    }

    /// Makes the arrays this storage's own, with room for `minCapacity` points.
    private void own(final int minCapacity) {
        if (shared) {
            final int capacity = Math.max(minCapacity, keys.length);
            final @Nullable Object[] newKeys = Arrays.copyOf(keys, capacity);
            final @Nullable Object[] newValues = Arrays.copyOf(values, capacity);
            // What this write appended in place is now in the copy; the state's arrays keep nothing of it.
            Arrays.fill(keys, forkedSize, size, null);
            Arrays.fill(values, forkedSize, size, null);
            keys = newKeys;
            values = newValues;
            shared = false;
        } else if (minCapacity > keys.length) {
            final int capacity = Math.max(Math.max(minCapacity, DEFAULT_CAPACITY), keys.length + (keys.length >> 1));
            keys = Arrays.copyOf(keys, capacity);
            values = Arrays.copyOf(values, capacity);
        }
    }

    @Override
    public V setValue(final int index, final V value) {
        own(size);
        final V old = value(index);
        values[index] = value;
        changed = true;
        return old;
    }

    @Override
    public void insert(final int index, final K key, final V value) {
        own(size == keys.length ? grown() : size);
        System.arraycopy(keys, index, keys, index + 1, size - index);
        System.arraycopy(values, index, values, index + 1, size - index);
        keys[index] = key;
        values[index] = value;
        size++;
        changed = true;
    }

    @Override
    public void append(final K key, final V value) {
        if (size == keys.length) {
            own(grown());
        }
        // While the arrays are shared, this slot is at or past forkedSize, which no published state reads.
        keys[size] = key;
        values[size] = value;
        size++;
        changed = true;
    }

    /// The capacity for one more point when the arrays are full: half again as long, as [java.util.ArrayList] grows.
    private int grown() {
        return Math.max(DEFAULT_CAPACITY, size + (size >> 1) + 1);
    }

    @Override
    public void remove(final int index) {
        removeRange(index, index + 1);
    }

    @Override
    public void removeRange(final int fromIndex, final int toIndex) {
        own(size);
        System.arraycopy(keys, toIndex, keys, fromIndex, size - toIndex);
        System.arraycopy(values, toIndex, values, fromIndex, size - toIndex);
        final int newSize = size - (toIndex - fromIndex);
        Arrays.fill(keys, newSize, size, null);
        Arrays.fill(values, newSize, size, null);
        size = newSize;
        changed = true;
    }

    @Override
    public void clear() {
        if (shared) {
            Arrays.fill(keys, forkedSize, size, null);
            Arrays.fill(values, forkedSize, size, null);
        }
        keys = EMPTY;
        values = EMPTY;
        size = 0;
        shared = false;
        changed = true;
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
            return CopyOnWriteStorage.this.key(position);
        }

        @Override
        public V value() {
            return CopyOnWriteStorage.this.value(position);
        }
    }
}
