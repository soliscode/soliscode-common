/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.series;

import java.util.Comparator;

import org.jspecify.annotations.Nullable;

/// The storage of a published state of a [CopyOnWriteSeries], and of every snapshot: two parallel arrays and a size,
/// in `final` fields, that nothing changes (concurrent-series.md section 3.1). Every mutating method throws
/// [UnsupportedOperationException].
///
/// The arrays may be shared with later states, which write only past this storage's size, and so never a slot it
/// reads. The `final` fields make a storage safe to read on a thread that received it without safe publication: it
/// sees the arrays' slots below its size as they were when it was made.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
final class FrozenStorage<K, V> implements SeriesStorage<K, V> {

    private static final @Nullable Object[] EMPTY = {};

    private final @Nullable Object[] keys;
    private final @Nullable Object[] values;
    private final int size;

    /// Makes a storage of the first `sizeArg` slots of the two arrays, which no one may write below `sizeArg` from
    /// now on.
    FrozenStorage(final @Nullable Object[] keysArg, final @Nullable Object[] valuesArg, final int sizeArg) {
        this.keys = keysArg;
        this.values = valuesArg;
        this.size = sizeArg;
    }

    /// Makes an empty storage.
    FrozenStorage() {
        this(EMPTY, EMPTY, 0);
    }

    /// A storage for a write, sharing these arrays until its first change that is not an append.
    CopyOnWriteStorage<K, V> fork() {
        return new CopyOnWriteStorage<>(keys, values, size);
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    // a key below this snapshot's size is never null, though later slots may be null or a writer's
    @SuppressWarnings("NullAway")
    public K key(final int index) {
        @SuppressWarnings("unchecked") // keys holds only K in [0, size), put there by a CopyOnWriteStorage
        final K key = (K) keys[index];
        return key;
    }

    @Override
    // a value below this snapshot's size is never null, though later slots may be null or a writer's
    @SuppressWarnings("NullAway")
    public V value(final int index) {
        @SuppressWarnings("unchecked") // values holds only V in [0, size), put there by a CopyOnWriteStorage
        final V value = (V) values[index];
        return value;
    }

    @Override
    public int search(final int fromIndex, final int toIndex, final K key, final Comparator<? super K> comparator) {
        return CopyOnWriteStorage.search(keys, fromIndex, toIndex, key, comparator);
    }

    private static UnsupportedOperationException immutable() {
        return new UnsupportedOperationException("a snapshot of a concurrent series is immutable");
    }

    @Override
    public V setValue(final int index, final V value) {
        throw immutable();
    }

    @Override
    public void insert(final int index, final K key, final V value) {
        throw immutable();
    }

    @Override
    public void append(final K key, final V value) {
        throw immutable();
    }

    @Override
    public void remove(final int index) {
        throw immutable();
    }

    @Override
    public void removeRange(final int fromIndex, final int toIndex) {
        throw immutable();
    }

    @Override
    public void clear() {
        throw immutable();
    }

    @Override
    public Cursor<K, V> cursor(final int index) {
        return new IndexCursor(index);
    }

    /// A cursor that is an index.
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
            return FrozenStorage.this.key(position);
        }

        @Override
        public V value() {
            return FrozenStorage.this.value(position);
        }
    }
}
