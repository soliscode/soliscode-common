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
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

/// A [ConcurrentSeries] whose readers take no lock: the series is a `volatile` reference to an immutable state, and
/// a write makes a new state under a lock and publishes it. For a series read far more often than it is changed: a
/// curve or term structure built once and read by many threads, or a time series appended to at the end by one
/// thread and read by many.
///
/// **Safe to share between threads.** A reader reads the current state once and answers from it, never waiting for
/// a writer. Writers take the series' [ReentrantLock] in turn. Appending a key after the last writes into spare room
/// in the arrays, which no published state reads; every other change copies the arrays once (concurrent-series.md
/// section 3.1).
///
/// | Operation | Cost, for `n` points |
/// |-----------|------|
/// | Every read ([#get], [#valueAsOf], navigation, by position, [#size]) | As [ParallelArraySeries]; no lock |
/// | [#put] of a key after the last, through the series or a view | `O(1)` amortised, plus the lock |
/// | Inserting, removing, replacing a value, `poll`, an iterator's `remove` | `O(n)`: one copy of the arrays |
/// | [#putAll], [#replaceAll] | One copy at most, then the series' cost per point |
/// | `removeIf`, `removeAll`, `retainAll` of its sets and values | `O(n)` per point removed |
/// | [#clear] | `O(1)`; of a view, `O(n)` |
/// | [#snapshot()], creating an iterator, a step of an iterator | `O(1)` |
///
/// A read adds one `volatile` read, and a view `O(log n)` to find its bounds.
///
/// Under contention, writers wait for each other and readers wait for nothing. Every change but an append makes
/// `O(n)` garbage, so a series changed often in its middle, or whose last value is updated repeatedly, is better in
/// a [ReadWriteLockedSeries].
///
/// Its iterators and spliterators iterate the state that was current when they were made, and see no later change.
/// [#snapshot()] is that state, and costs nothing. Atomicity, consistency and memory effects are as
/// [ConcurrentSeries] states them: a write happens-before every read that sees it.
///
/// ```java
/// CopyOnWriteSeries<LocalDate, Double> fixings = new CopyOnWriteSeries<>();
/// fixings.put(LocalDate.of(2026, 11, 9), 0.0312);      // the market-data thread appends
/// Double rate = fixings.valueAsOf(LocalDate.of(2026, 11, 10));   // pricing threads read, without a lock
/// Series<LocalDate, Double> frozen = fixings.snapshot();          // read by position at leisure
/// ```
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public final class CopyOnWriteSeries<K, V> extends AbstractConcurrentSeries<K, V> {

    /// What the series and its views share.
    private static final class Core<K, V> {
        private final ReentrantLock lock = new ReentrantLock();
        private final @Nullable Comparator<? super K> comparator;
        /// An empty state that views keep their bounds on, so that a view keeps no old state alive.
        private final SnapshotSeries<K, V> empty;
        private volatile SnapshotSeries<K, V> state;

        Core(final @Nullable Comparator<? super K> comparatorArg) {
            this.comparator = comparatorArg;
            this.empty = new SnapshotSeries<>(new FrozenStorage<>(), comparatorArg);
            this.state = empty;
        }
    }

    private final Core<K, V> core;
    /// The bounds and direction of this view, on `core.empty`; `null` for the series itself.
    private final @Nullable AbstractSeries<K, V> template;

    private CopyOnWriteSeries(final Core<K, V> coreArg, final @Nullable AbstractSeries<K, V> templateArg) {
        super();
        this.core = coreArg;
        this.template = templateArg;
    }

    /// Makes an empty series in the keys' natural order. It costs `O(1)`.
    public CopyOnWriteSeries() {
        this(new Core<>(null), null);
    }

    /// Makes an empty series in the order of `comparator`. It costs `O(1)`.
    ///
    /// @param comparator the order of the keys
    /// @throws NullPointerException if `comparator` is null
    public CopyOnWriteSeries(final Comparator<? super K> comparator) {
        this(new Core<>(Objects.requireNonNull(comparator, "comparator")), null);
    }

    /// Makes a series of the points of `map`, in the keys' natural order, as [java.util.TreeMap#TreeMap(Map)]
    /// does whatever `map` is. It sorts the points once, in `O(n log n)`.
    ///
    /// @param map the points
    /// @throws NullPointerException if `map` is null or holds a null key or value
    /// @throws ClassCastException if the keys are not mutually comparable
    public CopyOnWriteSeries(final Map<? extends K, ? extends V> map) {
        this();
        putAll(map);
    }

    /// Makes a series of the points of `map`, in its order, as [java.util.TreeMap#TreeMap(SortedMap)] does: a copy
    /// of another series, among others. It costs `O(n)`.
    ///
    /// @param map the points
    /// @throws NullPointerException if `map` is null or holds a null key or value
    public CopyOnWriteSeries(final SortedMap<K, ? extends V> map) {
        this(new Core<>(Objects.requireNonNull(map, "map").comparator()), null);
        putAll(map);
    }

    /// Makes a series of the points of `map`, in the order of `comparator`. It sorts the points once, in
    /// `O(n log n)`.
    ///
    /// @param comparator the order of the keys
    /// @param map the points
    /// @throws NullPointerException if `comparator` or `map` is null, or `map` holds a null key or value
    public CopyOnWriteSeries(final Comparator<? super K> comparator, final Map<? extends K, ? extends V> map) {
        this(comparator);
        putAll(map);
    }

    // ----- Reading: one state -----

    /// This series or view on the current state.
    private AbstractSeries<K, V> view() {
        final SnapshotSeries<K, V> state = core.state;
        final AbstractSeries<K, V> t = template;
        return t == null ? state : t.on(state);
    }

    /// A view of `series` (a view of this one's current state) as a view of this series.
    private CopyOnWriteSeries<K, V> viewOf(final Series<K, V> series) {
        return new CopyOnWriteSeries<>(core, ((AbstractSeries<K, V>) series).on(core.empty));
    }

    // ----- Writing: a fork of the current state, published -----

    /// Runs `operation` on this series or view on a fork of the current state, under the lock, and publishes the
    /// fork if `operation` changed it. If `operation` throws, nothing is published.
    private <T> T write(final Function<AbstractSeries<K, V>, T> operation) {
        final ReentrantLock lock = core.lock;
        if (lock.isHeldByCurrentThread()) {
            throw new IllegalStateException(WRITE_INSIDE);
        }
        lock.lock();
        try {
            final CopyOnWriteStorage<K, V> fork = ((FrozenStorage<K, V>) core.state.points()).fork();
            final SnapshotSeries<K, V> forked = new SnapshotSeries<>(fork, core.comparator);
            final AbstractSeries<K, V> t = template;
            boolean done = false;
            try {
                final T result = operation.apply(t == null ? forked : t.on(forked));
                done = true;
                if (fork.changed()) {
                    core.state = new SnapshotSeries<>(fork.freeze(), core.comparator);
                }
                return result;
            } finally {
                if (!done) {
                    fork.discard();
                }
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Series<K, V> snapshot() {
        return view();
    }

    @Override
    public @Nullable V valueAsOf(final K key) {
        return view().valueAsOf(key);
    }

    @Override
    public Map.Entry<K, V> entryAt(final int index) {
        return view().entryAt(index);
    }

    @Override
    public K keyAt(final int index) {
        return view().keyAt(index);
    }

    @Override
    public V valueAt(final int index) {
        return view().valueAt(index);
    }

    @Override
    public int indexOfKey(final K key) {
        return view().indexOfKey(key);
    }

    @Override
    public int lowerIndex(final K key) {
        return view().lowerIndex(key);
    }

    @Override
    public int floorIndex(final K key) {
        return view().floorIndex(key);
    }

    @Override
    public int ceilingIndex(final K key) {
        return view().ceilingIndex(key);
    }

    @Override
    public int higherIndex(final K key) {
        return view().higherIndex(key);
    }

    @Override
    public int offsetIndex(final K key, final int offset) {
        return view().offsetIndex(key, offset);
    }

    @Override
    public Map.@Nullable Entry<K, V> offsetEntry(final K key, final int offset) {
        return view().offsetEntry(key, offset);
    }

    @Override
    public Map.@Nullable Entry<K, V> lowerEntry(final K key) {
        return view().lowerEntry(key);
    }

    @Override
    public @Nullable K lowerKey(final K key) {
        return view().lowerKey(key);
    }

    @Override
    public Map.@Nullable Entry<K, V> floorEntry(final K key) {
        return view().floorEntry(key);
    }

    @Override
    public @Nullable K floorKey(final K key) {
        return view().floorKey(key);
    }

    @Override
    public Map.@Nullable Entry<K, V> ceilingEntry(final K key) {
        return view().ceilingEntry(key);
    }

    @Override
    public @Nullable K ceilingKey(final K key) {
        return view().ceilingKey(key);
    }

    @Override
    public Map.@Nullable Entry<K, V> higherEntry(final K key) {
        return view().higherEntry(key);
    }

    @Override
    public @Nullable K higherKey(final K key) {
        return view().higherKey(key);
    }

    @Override
    public Map.@Nullable Entry<K, V> firstEntry() {
        return view().firstEntry();
    }

    @Override
    public Map.@Nullable Entry<K, V> lastEntry() {
        return view().lastEntry();
    }

    @Override
    public int size() {
        return view().size();
    }

    @Override
    public @Nullable V get(final Object key) {
        return view().get(key);
    }

    @Override
    public boolean containsValue(final @Nullable Object value) {
        return view().containsValue(value);
    }

    @Override
    public @Nullable Comparator<? super K> comparator() {
        return view().comparator();
    }

    // ----- Writes -----

    @Override
    public @Nullable V put(final K key, final V value) {
        return write(s -> s.put(key, value));
    }

    @Override
    public @Nullable V remove(final Object key) {
        return write(s -> s.remove(key));
    }

    @Override
    public V setValueAt(final int index, final V value) {
        return write(s -> s.setValueAt(index, value));
    }

    @Override
    public Map.Entry<K, V> removeAt(final int index) {
        return write(s -> s.removeAt(index));
    }

    @Override
    public void putAll(final Map<? extends K, ? extends V> map) {
        final SortedMap<K, V> copy = copyOf(map, core.comparator);
        write(s -> {
            s.putAll(copy);
            return copy;
        });
    }

    @Override
    public void replaceAll(final BiFunction<? super K, ? super V, ? extends V> function) {
        Objects.requireNonNull(function, "function");
        write(s -> {
            replaceAllIn(s, function);
            return function;
        });
    }

    @Override
    public void clear() {
        write(s -> {
            s.clear();
            return s;
        });
    }

    @Override
    public Map.@Nullable Entry<K, V> pollFirstEntry() {
        return write(AbstractSeries::pollFirstEntry);
    }

    @Override
    public Map.@Nullable Entry<K, V> pollLastEntry() {
        return write(AbstractSeries::pollLastEntry);
    }

    @Override
    public @Nullable V putIfAbsent(final K key, final V value) {
        return write(s -> s.putIfAbsent(key, value));
    }

    @Override
    public boolean remove(final Object key, final Object value) {
        return write(s -> s.remove(key, value));
    }

    @Override
    public boolean replace(final K key, final V oldValue, final V newValue) {
        return write(s -> s.replace(key, oldValue, newValue));
    }

    @Override
    public @Nullable V replace(final K key, final V value) {
        return write(s -> s.replace(key, value));
    }

    @Override
    public @Nullable V computeIfAbsent(final K key, final Function<? super K, ? extends @Nullable V> mappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(mappingFunction, "mappingFunction");
        return write(s -> s.computeIfAbsent(key, mappingFunction));
    }

    @Override
    public @Nullable V computeIfPresent(
            final K key, final BiFunction<? super K, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return write(s -> s.computeIfPresent(key, remappingFunction));
    }

    @Override
    public @Nullable V compute(final K key,
                               final BiFunction<? super K, ? super @Nullable V, ? extends @Nullable V>
                                       remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return write(s -> s.compute(key, remappingFunction));
    }

    @Override
    public @Nullable V merge(final K key, final V value,
                             final BiFunction<? super V, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return write(s -> s.merge(key, value, remappingFunction));
    }

    // ----- Views -----

    @Override
    public ConcurrentSeries<K, V> subMap(final K fromKey, final boolean fromInclusive, final K toKey,
                                         final boolean toInclusive) {
        return viewOf(view().subMap(fromKey, fromInclusive, toKey, toInclusive));
    }

    @Override
    public ConcurrentSeries<K, V> headMap(final K toKey, final boolean inclusive) {
        return viewOf(view().headMap(toKey, inclusive));
    }

    @Override
    public ConcurrentSeries<K, V> tailMap(final K fromKey, final boolean inclusive) {
        return viewOf(view().tailMap(fromKey, inclusive));
    }

    @Override
    public ConcurrentSeries<K, V> descendingMap() {
        return viewOf(view().descendingMap());
    }

    @Override
    public ConcurrentSeries<K, V> subSeries(final int fromIndex, final int toIndex) {
        return viewOf(view().subSeries(fromIndex, toIndex));
    }

    // ----- Iteration: one state -----

    @Override
    Iterator<Map.Entry<K, V>> pointIterator() {
        return view().entrySet().iterator();
    }

    @Override
    Iterator<K> keyPointIterator() {
        return view().navigableKeySet().iterator();
    }

    @Override
    <T> Spliterator<T> spliterator(final Function<Map.Entry<K, V>, T> extract, final int characteristics,
                                   final @Nullable Comparator<? super T> order) {
        final AbstractSeries<K, V> v = view();
        final Iterator<Map.Entry<K, V>> points = v.entrySet().iterator();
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
        final Spliterator<T> s = Spliterators.spliterator(it, v.size(),
                characteristics | Spliterator.ORDERED | Spliterator.NONNULL | Spliterator.IMMUTABLE);
        return new OrderedSpliterator<>(s, order);
    }
}
