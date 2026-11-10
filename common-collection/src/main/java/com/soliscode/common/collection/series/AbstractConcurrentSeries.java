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

import java.util.AbstractCollection;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.Spliterator;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

/// What the two concurrent series share, whatever their strategy (concurrent-series.md section 3.3): the key sets,
/// the entry set and the values, their iterators' `remove` and their spliterators, `equals`, `hashCode` and
/// `toString` on a snapshot, the shorter forms of the view methods, and the work of `putAll` and `replaceAll` that
/// does not need the lock.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
abstract class AbstractConcurrentSeries<K, V> implements ConcurrentSeries<K, V> {

    /// The message of the [IllegalStateException] for a write from inside an operation of the series.
    static final String WRITE_INSIDE = "write from inside an operation of this series";

    /// Makes the series.
    AbstractConcurrentSeries() {
        super();
    }

    // ----- What each strategy gives -----

    /// An iterator of the points, in this series' order, weakly consistent, without `remove`. Its entries may be of
    /// any kind; they are read for their key and value only.
    abstract Iterator<Map.Entry<K, V>> pointIterator();

    /// An iterator of the keys, as [#pointIterator()].
    abstract Iterator<K> keyPointIterator();

    /// A spliterator of the keys, entries or values, through `extract`, with the given characteristics
    /// ([Spliterator#DISTINCT] and [Spliterator#SORTED] for the keys, [Spliterator#DISTINCT] for the entries).
    abstract <T> Spliterator<T> spliterator(Function<Map.Entry<K, V>, T> extract, int characteristics,
                                            @Nullable Comparator<? super T> order);

    // ----- The shorter forms -----

    @Override
    public ConcurrentSeries<K, V> subMap(final K fromKey, final K toKey) {
        return subMap(fromKey, true, toKey, false);
    }

    @Override
    public ConcurrentSeries<K, V> headMap(final K toKey) {
        return headMap(toKey, false);
    }

    @Override
    public ConcurrentSeries<K, V> tailMap(final K fromKey) {
        return tailMap(fromKey, true);
    }

    @Override
    public K firstKey() {
        final Map.Entry<K, V> e = firstEntry();
        if (e == null) {
            throw new NoSuchElementException();
        }
        return e.getKey();
    }

    @Override
    public K lastKey() {
        final Map.Entry<K, V> e = lastEntry();
        if (e == null) {
            throw new NoSuchElementException();
        }
        return e.getKey();
    }

    @Override
    public boolean isEmpty() {
        return size() == 0;
    }

    @Override
    public boolean containsKey(final Object key) {
        return get(key) != null;
    }

    /// {@inheritDoc}
    ///
    /// The action runs while no lock of this series is held, so it may write to the series.
    @Override
    public void forEach(final BiConsumer<? super K, ? super V> action) {
        Objects.requireNonNull(action, "action");
        for (final Iterator<Map.Entry<K, V>> it = pointIterator(); it.hasNext();) {
            final Map.Entry<K, V> e = it.next();
            action.accept(e.getKey(), e.getValue());
        }
    }

    // ----- Equality, on one snapshot -----

    @Override
    public boolean equals(final @Nullable Object o) {
        return o == this || snapshot().equals(o);
    }

    @Override
    public int hashCode() {
        return snapshot().hashCode();
    }

    @Override
    public String toString() {
        return snapshot().toString();
    }

    // ----- The work of the bulk writes that needs no lock -----

    /// Copies `map`'s points into a series in this series' root order, refusing a null key or value
    /// (`NullPointerException` naming `map`) and a key that cannot be compared, before any lock is taken. The copy
    /// is a [SortedMap] in the series' order, so that [AbstractSeries#putAll] into an empty series appends it
    /// without searching.
    static <K, V> SortedMap<K, V> copyOf(final Map<? extends K, ? extends V> map,
                                         final @Nullable Comparator<? super K> rootComparator) {
        Objects.requireNonNull(map, "map");
        final ParallelArraySeries<K, V> copy = rootComparator == null
                ? new ParallelArraySeries<>() : new ParallelArraySeries<>(rootComparator);
        copy.putAll(map);
        return copy;
    }

    /// Replaces every value of `series` with `function`'s, in one pass after all are computed, so that nothing is
    /// replaced if `function` throws or returns `null`.
    static <K, V> void replaceAllIn(final AbstractSeries<K, V> series,
                                    final BiFunction<? super K, ? super V, ? extends V> function) {
        Objects.requireNonNull(function, "function");
        final List<V> newValues = new ArrayList<>(series.size());
        for (final Map.Entry<K, V> e : series.entrySet()) {
            newValues.add(Objects.requireNonNull(function.apply(e.getKey(), e.getValue()), "value"));
        }
        for (int i = 0; i < newValues.size(); i++) {
            series.setValueAt(i, newValues.get(i));
        }
    }

    static <K, V> Map.Entry<K, V> immutable(final Map.Entry<K, V> e) {
        return new AbstractMap.SimpleImmutableEntry<>(e.getKey(), e.getValue());
    }

    // ----- Key sets, entries, values -----

    @Override
    public NavigableSet<K> keySet() {
        return new KeySet<>(this);
    }

    @Override
    public NavigableSet<K> navigableKeySet() {
        return new KeySet<>(this);
    }

    @Override
    public NavigableSet<K> descendingKeySet() {
        return descendingMap().navigableKeySet();
    }

    @Override
    public Set<Map.Entry<K, V>> entrySet() {
        return new EntrySet();
    }

    @Override
    public Collection<V> values() {
        return new Values();
    }

    /// An iterator over [#pointIterator()] whose `remove` removes the key last returned from this series.
    private final class RemovingIterator<T> implements Iterator<T> {
        private final Iterator<Map.Entry<K, V>> points;
        private final Function<Map.Entry<K, V>, T> extract;
        private @Nullable K last;

        RemovingIterator(final Function<Map.Entry<K, V>, T> extractArg) {
            this.points = pointIterator();
            this.extract = extractArg;
        }

        @Override
        public boolean hasNext() {
            return points.hasNext();
        }

        @Override
        public T next() {
            final Map.Entry<K, V> e = points.next();
            last = e.getKey();
            return extract.apply(e);
        }

        @Override
        public void remove() {
            final K key = last;
            if (key == null) {
                throw new IllegalStateException();
            }
            last = null;
            AbstractConcurrentSeries.this.remove(key);
        }
    }

    /// A key iterator over [#keyPointIterator()] whose `remove` removes the key last returned.
    private final class KeyIterator implements Iterator<K> {
        private final Iterator<K> keys = keyPointIterator();
        private @Nullable K last;

        @Override
        public boolean hasNext() {
            return keys.hasNext();
        }

        @Override
        public K next() {
            final K k = keys.next();
            last = k;
            return k;
        }

        @Override
        public void remove() {
            final K key = last;
            if (key == null) {
                throw new IllegalStateException();
            }
            last = null;
            AbstractConcurrentSeries.this.remove(key);
        }
    }

    /// Removes each point that `test` accepts with `remove(key, value)`, so that a point whose value changed after
    /// it was tested is not removed.
    private boolean removePoints(final Predicate<Map.Entry<K, V>> test) {
        boolean removed = false;
        for (final Iterator<Map.Entry<K, V>> it = pointIterator(); it.hasNext();) {
            final Map.Entry<K, V> e = immutable(it.next());
            if (test.test(e) && remove(e.getKey(), e.getValue())) {
                removed = true;
            }
        }
        return removed;
    }

    private final class EntrySet extends AbstractSet<Map.Entry<K, V>> {
        @Override
        public Iterator<Map.Entry<K, V>> iterator() {
            return new RemovingIterator<>(AbstractConcurrentSeries::immutable);
        }

        @Override
        public Spliterator<Map.Entry<K, V>> spliterator() {
            return AbstractConcurrentSeries.this.spliterator(AbstractConcurrentSeries::immutable,
                    Spliterator.DISTINCT, null);
        }

        @Override
        public int size() {
            return AbstractConcurrentSeries.this.size();
        }

        @Override
        public boolean isEmpty() {
            return AbstractConcurrentSeries.this.isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            if (!(o instanceof Map.Entry<?, ?> e) || e.getKey() == null) {
                return false;
            }
            final V v = get(e.getKey());
            return v != null && v.equals(e.getValue());
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            return o instanceof Map.Entry<?, ?> e && e.getKey() != null && e.getValue() != null
                    && AbstractConcurrentSeries.this.remove(e.getKey(), e.getValue());
        }

        @Override
        public boolean removeIf(final Predicate<? super Map.Entry<K, V>> filter) {
            Objects.requireNonNull(filter, "filter");
            return removePoints(filter::test);
        }

        @Override
        public boolean removeAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removePoints(c::contains);
        }

        @Override
        public boolean retainAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removePoints(e -> !c.contains(e));
        }

        @Override
        public void clear() {
            AbstractConcurrentSeries.this.clear();
        }
    }

    private final class Values extends AbstractCollection<V> {
        @Override
        public Iterator<V> iterator() {
            return new RemovingIterator<>(Map.Entry::getValue);
        }

        @Override
        public Spliterator<V> spliterator() {
            return AbstractConcurrentSeries.this.spliterator(Map.Entry::getValue, 0, null);
        }

        @Override
        public int size() {
            return AbstractConcurrentSeries.this.size();
        }

        @Override
        public boolean isEmpty() {
            return AbstractConcurrentSeries.this.isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            return o != null && containsValue(o);
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            if (o == null) {
                return false;
            }
            for (final Iterator<Map.Entry<K, V>> it = pointIterator(); it.hasNext();) {
                final Map.Entry<K, V> e = it.next();
                if (o.equals(e.getValue()) && AbstractConcurrentSeries.this.remove(e.getKey(), e.getValue())) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean removeIf(final Predicate<? super V> filter) {
            Objects.requireNonNull(filter, "filter");
            return removePoints(e -> filter.test(e.getValue()));
        }

        @Override
        public boolean removeAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removePoints(e -> c.contains(e.getValue()));
        }

        @Override
        public boolean retainAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removePoints(e -> !c.contains(e.getValue()));
        }

        @Override
        public void clear() {
            AbstractConcurrentSeries.this.clear();
        }
    }

    /// The key set of a concurrent series or view: its methods call the series' navigation methods, and its
    /// sub-sets are the key sets of the series' views.
    private static final class KeySet<K, V> extends AbstractSet<K> implements NavigableSet<K> {
        private final AbstractConcurrentSeries<K, V> series;

        KeySet(final AbstractConcurrentSeries<K, V> seriesArg) {
            this.series = seriesArg;
        }

        @Override
        public Iterator<K> iterator() {
            return series.new KeyIterator();
        }

        @Override
        public Spliterator<K> spliterator() {
            return series.spliterator(Map.Entry::getKey, Spliterator.DISTINCT | Spliterator.SORTED,
                    series.comparator());
        }

        @Override
        public Iterator<K> descendingIterator() {
            return descendingSet().iterator();
        }

        @Override
        public int size() {
            return series.size();
        }

        @Override
        public boolean isEmpty() {
            return series.isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            return o != null && series.containsKey(o);
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            return o != null && series.remove(o) != null;
        }

        @Override
        public void clear() {
            series.clear();
        }

        @Override
        public @Nullable Comparator<? super K> comparator() {
            return series.comparator();
        }

        @Override
        public K first() {
            return series.firstKey();
        }

        @Override
        public K last() {
            return series.lastKey();
        }

        @Override
        public @Nullable K lower(final K e) {
            return series.lowerKey(e);
        }

        @Override
        public @Nullable K floor(final K e) {
            return series.floorKey(e);
        }

        @Override
        public @Nullable K ceiling(final K e) {
            return series.ceilingKey(e);
        }

        @Override
        public @Nullable K higher(final K e) {
            return series.higherKey(e);
        }

        @Override
        public @Nullable K pollFirst() {
            final Map.Entry<K, V> e = series.pollFirstEntry();
            return e == null ? null : e.getKey();
        }

        @Override
        public @Nullable K pollLast() {
            final Map.Entry<K, V> e = series.pollLastEntry();
            return e == null ? null : e.getKey();
        }

        @Override
        public NavigableSet<K> descendingSet() {
            return series.descendingMap().navigableKeySet();
        }

        @Override
        public NavigableSet<K> subSet(final K fromElement, final boolean fromInclusive, final K toElement,
                                      final boolean toInclusive) {
            return series.subMap(fromElement, fromInclusive, toElement, toInclusive).navigableKeySet();
        }

        @Override
        public NavigableSet<K> headSet(final K toElement, final boolean inclusive) {
            return series.headMap(toElement, inclusive).navigableKeySet();
        }

        @Override
        public NavigableSet<K> tailSet(final K fromElement, final boolean inclusive) {
            return series.tailMap(fromElement, inclusive).navigableKeySet();
        }

        @Override
        public SortedSet<K> subSet(final K fromElement, final K toElement) {
            return subSet(fromElement, true, toElement, false);
        }

        @Override
        public SortedSet<K> headSet(final K toElement) {
            return headSet(toElement, false);
        }

        @Override
        public SortedSet<K> tailSet(final K fromElement) {
            return tailSet(fromElement, true);
        }
    }

    /// A spliterator that reports `order` as its comparator, and so does each one it splits off: the JDK's
    /// iterator spliterators report `null` (natural order) for a sorted source.
    static final class OrderedSpliterator<T> implements Spliterator<T> {
        private final Spliterator<T> source;
        private final @Nullable Comparator<? super T> order;

        OrderedSpliterator(final Spliterator<T> sourceArg, final @Nullable Comparator<? super T> orderArg) {
            this.source = sourceArg;
            this.order = orderArg;
        }

        @Override
        public boolean tryAdvance(final Consumer<? super T> action) {
            return source.tryAdvance(action);
        }

        @Override
        public void forEachRemaining(final Consumer<? super T> action) {
            source.forEachRemaining(action);
        }

        @Override
        public @Nullable Spliterator<T> trySplit() {
            final Spliterator<T> split = source.trySplit();
            return split == null ? null : new OrderedSpliterator<>(split, order);
        }

        @Override
        public long estimateSize() {
            return source.estimateSize();
        }

        @Override
        public long getExactSizeIfKnown() {
            return source.getExactSizeIfKnown();
        }

        @Override
        public int characteristics() {
            return source.characteristics();
        }

        @Override
        public @Nullable Comparator<? super T> getComparator() {
            if (!hasCharacteristics(Spliterator.SORTED)) {
                throw new IllegalStateException();
            }
            return order;
        }
    }
}
