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
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.SortedMap;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

/// A [ConcurrentSeries] that is a [SegmentedArraySeries] behind a [ReentrantReadWriteLock]: every read runs under
/// the read lock, every write under the write lock. For a series changed often anywhere, its middle included, by
/// several threads, where a [CopyOnWriteSeries] would copy its arrays on every change.
///
/// **Safe to share between threads.** Readers share the read lock and wait while a writer holds the write lock;
/// writers wait for every reader to leave. A compound operation is the segmented series' own, made atomic by running
/// under the one write lock (concurrent-series.md section 3.2).
///
/// | Operation | Cost, for `n` points in segments of `S` (512), `m` segments |
/// |-----------|------|
/// | Every read | As [SegmentedArraySeries], plus taking and releasing the read lock |
/// | [#put] of a key after the last | `O(1)` amortised, plus the write lock |
/// | Inserting, removing | `O(S + m)`, plus the write lock |
/// | Replacing a value | `O(log n)`, plus the write lock |
/// | A step of an iterator | `O(log n)`, under the read lock |
/// | [#snapshot()], [#equals], [#hashCode], [#toString] | `O(n)`: a copy under the read lock |
///
/// Taking the read lock updates the lock's shared count, which every reader of the series contends on, so many
/// readers on many cores pay for each other's reads, as they do not with a [CopyOnWriteSeries].
///
/// Its iterators hold no lock between steps: each keeps the next point it found, and finds the one after it by key
/// under the read lock, so it returns each point present when it was found and never throws
/// [java.util.ConcurrentModificationException]. No caller code runs under the read lock but the comparator and the
/// stored values' `equals` in [#containsValue]; [#forEach]'s action runs under no lock. A write from inside a
/// function, a comparator or an `equals` called under a lock of this series throws [IllegalStateException]: under
/// the read lock it would wait for ever. Atomicity, consistency and memory effects are as [ConcurrentSeries] states
/// them: a write happens-before every read that sees it, through the lock.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public final class ReadWriteLockedSeries<K, V> extends AbstractConcurrentSeries<K, V> {

    /// What the series and its views share.
    private static final class Core<K, V> {
        private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        private final SegmentedArraySeries<K, V> root;

        Core(final SegmentedArraySeries<K, V> rootArg) {
            this.root = rootArg;
        }
    }

    private final Core<K, V> core;
    /// The segmented series, or a view of it.
    private final AbstractSeries<K, V> inner;

    private ReadWriteLockedSeries(final Core<K, V> coreArg, final AbstractSeries<K, V> innerArg) {
        super();
        this.core = coreArg;
        this.inner = innerArg;
    }

    private ReadWriteLockedSeries(final SegmentedArraySeries<K, V> root) {
        this(new Core<>(root), root);
    }

    /// Makes an empty series in the keys' natural order. It costs `O(1)`.
    public ReadWriteLockedSeries() {
        this(new SegmentedArraySeries<>());
    }

    /// Makes an empty series in the order of `comparator`. It costs `O(1)`.
    ///
    /// @param comparator the order of the keys
    /// @throws NullPointerException if `comparator` is null
    public ReadWriteLockedSeries(final Comparator<? super K> comparator) {
        this(new SegmentedArraySeries<>(Objects.requireNonNull(comparator, "comparator")));
    }

    /// Makes a series of the points of `map`, in the keys' natural order, as [java.util.TreeMap#TreeMap(Map)]
    /// does whatever `map` is. It sorts the points once, in `O(n log n)`.
    ///
    /// @param map the points
    /// @throws NullPointerException if `map` is null or holds a null key or value
    /// @throws ClassCastException if the keys are not mutually comparable
    public ReadWriteLockedSeries(final Map<? extends K, ? extends V> map) {
        this();
        putAll(map);
    }

    /// Makes a series of the points of `map`, in its order, as [java.util.TreeMap#TreeMap(SortedMap)] does: a copy
    /// of another series, among others. It costs `O(n)`.
    ///
    /// @param map the points
    /// @throws NullPointerException if `map` is null or holds a null key or value
    public ReadWriteLockedSeries(final SortedMap<K, ? extends V> map) {
        this(emptyLike(Objects.requireNonNull(map, "map")));
        putAll(map);
    }

    /// Makes a series of the points of `map`, in the order of `comparator`. It sorts the points once, in
    /// `O(n log n)`.
    ///
    /// @param comparator the order of the keys
    /// @param map the points
    /// @throws NullPointerException if `comparator` or `map` is null, or `map` holds a null key or value
    public ReadWriteLockedSeries(final Comparator<? super K> comparator, final Map<? extends K, ? extends V> map) {
        this(comparator);
        putAll(map);
    }

    private static <K, V> SegmentedArraySeries<K, V> emptyLike(final SortedMap<K, ?> map) {
        final Comparator<? super K> c = map.comparator();
        return c == null ? new SegmentedArraySeries<>() : new SegmentedArraySeries<>(c);
    }

    // ----- The lock -----

    private <T> T read(final Supplier<T> operation) {
        final Lock lock = core.lock.readLock();
        lock.lock();
        try {
            return operation.get();
        } finally {
            lock.unlock();
        }
    }

    private <T> T write(final Supplier<T> operation) {
        final ReentrantReadWriteLock lock = core.lock;
        if (lock.isWriteLockedByCurrentThread() || lock.getReadHoldCount() > 0) {
            throw new IllegalStateException(WRITE_INSIDE);
        }
        lock.writeLock().lock();
        try {
            return operation.get();
        } finally {
            lock.writeLock().unlock();
        }
    }

    private ReadWriteLockedSeries<K, V> viewOf(final Series<K, V> view) {
        return new ReadWriteLockedSeries<>(core, (AbstractSeries<K, V>) view);
    }

    // ----- Reads -----

    @Override
    public Series<K, V> snapshot() {
        return read(() -> {
            final CopyOnWriteStorage<K, V> copy = new CopyOnWriteStorage<>();
            for (final Map.Entry<K, V> e : core.root.entrySet()) {
                copy.append(e.getKey(), e.getValue());
            }
            final SnapshotSeries<K, V> frozen = new SnapshotSeries<>(copy.freeze(), core.root.comparator());
            return inner.on(frozen);
        });
    }

    @Override
    public @Nullable V valueAsOf(final K key) {
        return read(() -> inner.valueAsOf(key));
    }

    @Override
    public Map.Entry<K, V> entryAt(final int index) {
        return read(() -> inner.entryAt(index));
    }

    @Override
    public K keyAt(final int index) {
        return read(() -> inner.keyAt(index));
    }

    @Override
    public V valueAt(final int index) {
        return read(() -> inner.valueAt(index));
    }

    @Override
    public int indexOfKey(final K key) {
        return read(() -> inner.indexOfKey(key));
    }

    @Override
    public int lowerIndex(final K key) {
        return read(() -> inner.lowerIndex(key));
    }

    @Override
    public int floorIndex(final K key) {
        return read(() -> inner.floorIndex(key));
    }

    @Override
    public int ceilingIndex(final K key) {
        return read(() -> inner.ceilingIndex(key));
    }

    @Override
    public int higherIndex(final K key) {
        return read(() -> inner.higherIndex(key));
    }

    @Override
    public int offsetIndex(final K key, final int offset) {
        return read(() -> inner.offsetIndex(key, offset));
    }

    @Override
    public Map.@Nullable Entry<K, V> offsetEntry(final K key, final int offset) {
        return read(() -> inner.offsetEntry(key, offset));
    }

    @Override
    public Map.@Nullable Entry<K, V> lowerEntry(final K key) {
        return read(() -> inner.lowerEntry(key));
    }

    @Override
    public @Nullable K lowerKey(final K key) {
        return read(() -> inner.lowerKey(key));
    }

    @Override
    public Map.@Nullable Entry<K, V> floorEntry(final K key) {
        return read(() -> inner.floorEntry(key));
    }

    @Override
    public @Nullable K floorKey(final K key) {
        return read(() -> inner.floorKey(key));
    }

    @Override
    public Map.@Nullable Entry<K, V> ceilingEntry(final K key) {
        return read(() -> inner.ceilingEntry(key));
    }

    @Override
    public @Nullable K ceilingKey(final K key) {
        return read(() -> inner.ceilingKey(key));
    }

    @Override
    public Map.@Nullable Entry<K, V> higherEntry(final K key) {
        return read(() -> inner.higherEntry(key));
    }

    @Override
    public @Nullable K higherKey(final K key) {
        return read(() -> inner.higherKey(key));
    }

    @Override
    public Map.@Nullable Entry<K, V> firstEntry() {
        return read(inner::firstEntry);
    }

    @Override
    public Map.@Nullable Entry<K, V> lastEntry() {
        return read(inner::lastEntry);
    }

    @Override
    public int size() {
        return read(inner::size);
    }

    @Override
    public @Nullable V get(final Object key) {
        return read(() -> inner.get(key));
    }

    @Override
    public boolean containsValue(final @Nullable Object value) {
        return read(() -> inner.containsValue(value));
    }

    @Override
    public @Nullable Comparator<? super K> comparator() {
        return inner.comparator();
    }

    // ----- Writes -----

    @Override
    public @Nullable V put(final K key, final V value) {
        return write(() -> inner.put(key, value));
    }

    @Override
    public @Nullable V remove(final Object key) {
        return write(() -> inner.remove(key));
    }

    @Override
    public V setValueAt(final int index, final V value) {
        return write(() -> inner.setValueAt(index, value));
    }

    @Override
    public Map.Entry<K, V> removeAt(final int index) {
        return write(() -> inner.removeAt(index));
    }

    @Override
    public void putAll(final Map<? extends K, ? extends V> map) {
        final SortedMap<K, V> copy = copyOf(map, core.root.comparator());
        write(() -> {
            if (inner.isRoot() && inner.isEmpty()) {
                // The bulk path compares every key before it appends any; undone by clear.
                boolean done = false;
                try {
                    inner.putAll(copy);
                    done = true;
                } finally {
                    if (!done) {
                        inner.clear();
                    }
                }
            } else {
                putEach(copy);
            }
            return copy;
        });
    }

    /// Puts each point of `copy`, and on a failure removes or restores those put, in reverse, under the lock.
    private void putEach(final SortedMap<K, V> copy) {
        final List<K> keys = new ArrayList<>(copy.size());
        final List<@Nullable V> replaced = new ArrayList<>(copy.size());
        boolean done = false;
        try {
            for (final Map.Entry<K, V> e : copy.entrySet()) {
                final V old = inner.put(e.getKey(), e.getValue());
                keys.add(e.getKey());
                replaced.add(old);
            }
            done = true;
        } finally {
            if (!done) {
                for (int i = keys.size() - 1; i >= 0; i--) {
                    final V old = replaced.get(i);
                    if (old == null) {
                        core.root.remove(keys.get(i));
                    } else {
                        core.root.put(keys.get(i), old);
                    }
                }
            }
        }
    }

    @Override
    public void replaceAll(final BiFunction<? super K, ? super V, ? extends V> function) {
        Objects.requireNonNull(function, "function");
        write(() -> {
            replaceAllIn(inner, function);
            return function;
        });
    }

    @Override
    public void clear() {
        write(() -> {
            inner.clear();
            return inner;
        });
    }

    @Override
    public Map.@Nullable Entry<K, V> pollFirstEntry() {
        return write(inner::pollFirstEntry);
    }

    @Override
    public Map.@Nullable Entry<K, V> pollLastEntry() {
        return write(inner::pollLastEntry);
    }

    @Override
    public @Nullable V putIfAbsent(final K key, final V value) {
        return write(() -> inner.putIfAbsent(key, value));
    }

    @Override
    public boolean remove(final Object key, final Object value) {
        return write(() -> inner.remove(key, value));
    }

    @Override
    public boolean replace(final K key, final V oldValue, final V newValue) {
        return write(() -> inner.replace(key, oldValue, newValue));
    }

    @Override
    public @Nullable V replace(final K key, final V value) {
        return write(() -> inner.replace(key, value));
    }

    @Override
    public @Nullable V computeIfAbsent(final K key, final Function<? super K, ? extends @Nullable V> mappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(mappingFunction, "mappingFunction");
        return write(() -> inner.computeIfAbsent(key, mappingFunction));
    }

    @Override
    public @Nullable V computeIfPresent(
            final K key, final BiFunction<? super K, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return write(() -> inner.computeIfPresent(key, remappingFunction));
    }

    @Override
    public @Nullable V compute(final K key,
                               final BiFunction<? super K, ? super @Nullable V, ? extends @Nullable V>
                                       remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return write(() -> inner.compute(key, remappingFunction));
    }

    @Override
    public @Nullable V merge(final K key, final V value,
                             final BiFunction<? super V, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return write(() -> inner.merge(key, value, remappingFunction));
    }

    // ----- Views -----

    @Override
    public ConcurrentSeries<K, V> subMap(final K fromKey, final boolean fromInclusive, final K toKey,
                                         final boolean toInclusive) {
        return viewOf(read(() -> inner.subMap(fromKey, fromInclusive, toKey, toInclusive)));
    }

    @Override
    public ConcurrentSeries<K, V> headMap(final K toKey, final boolean inclusive) {
        return viewOf(read(() -> inner.headMap(toKey, inclusive)));
    }

    @Override
    public ConcurrentSeries<K, V> tailMap(final K fromKey, final boolean inclusive) {
        return viewOf(read(() -> inner.tailMap(fromKey, inclusive)));
    }

    @Override
    public ConcurrentSeries<K, V> descendingMap() {
        return viewOf(read(inner::descendingMap));
    }

    @Override
    public ConcurrentSeries<K, V> subSeries(final int fromIndex, final int toIndex) {
        return viewOf(read(() -> inner.subSeries(fromIndex, toIndex)));
    }

    // ----- Iteration: by key, a step at a time -----

    /// Finds each point after the last by key, under the read lock, holding no lock between steps.
    private final class SeekIterator implements Iterator<Map.Entry<K, V>> {
        private Map.@Nullable Entry<K, V> next = read(inner::firstEntry);

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public Map.Entry<K, V> next() {
            final Map.Entry<K, V> e = next;
            if (e == null) {
                throw new NoSuchElementException();
            }
            next = read(() -> inner.higherEntry(e.getKey()));
            return e;
        }
    }

    @Override
    Iterator<Map.Entry<K, V>> pointIterator() {
        return new SeekIterator();
    }

    @Override
    Iterator<K> keyPointIterator() {
        final Iterator<Map.Entry<K, V>> points = new SeekIterator();
        return new Iterator<>() {
            @Override
            public boolean hasNext() {
                return points.hasNext();
            }

            @Override
            public K next() {
                return points.next().getKey();
            }
        };
    }

    @Override
    <T> Spliterator<T> spliterator(final Function<Map.Entry<K, V>, T> extract, final int characteristics,
                                   final @Nullable Comparator<? super T> order) {
        final Iterator<Map.Entry<K, V>> points = new SeekIterator();
        final Iterator<T> it = new Iterator<>() {
            @Override
            public boolean hasNext() {
                return points.hasNext();
            }

            @Override
            public T next() {
                return extract.apply(points.next());
            }
        };
        final Spliterator<T> s = Spliterators.spliteratorUnknownSize(it,
                characteristics | Spliterator.ORDERED | Spliterator.NONNULL | Spliterator.CONCURRENT);
        return new OrderedSpliterator<>(s, order);
    }
}
