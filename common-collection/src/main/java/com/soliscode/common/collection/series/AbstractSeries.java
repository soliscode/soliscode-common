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
import java.util.Collections;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.function.BiFunction;

import org.jspecify.annotations.Nullable;

/// The skeleton of a [Series], built on a [SeriesStorage]: a subclass gives it a storage and a comparator, and has
/// its own constructors; it implements nothing else.
///
/// The skeleton holds the order, the modification count, and the bounds and direction of views; the storage holds
/// the points. Every key lookup is a [SeriesStorage#search]. A `put` of a key after the series' last key appends
/// without searching; any other `put` searches, then replaces the value of the key present or inserts the point.
///
/// Every view ([#subMap], [#headMap], [#tailMap], [#descendingMap], [#subSeries]) is an `AbstractSeries` on the same
/// storage, with key bounds and a direction, backed by the series it came from, as [java.util.TreeMap]'s views are.
/// A view finds its bounds in the storage, two searches, each time it is read. A view of a view has the
/// intersection of their bounds; a bound outside a view's range, or a `put` of a key outside it, throws
/// [IllegalArgumentException].
///
/// The iterators of the series, its views and their key sets, values and entry sets are fail-fast: after a
/// structural change (a point added or removed) not made through the iterator, they throw
/// [ConcurrentModificationException]. Replacing a value is not a structural change. An entry from [#entrySet()]'s
/// iterator writes [Map.Entry#setValue] through to the series until the next structural change, the iterator's own
/// `remove` included, after which it throws [ConcurrentModificationException]. The entries every other method returns
/// are immutable snapshots.
///
/// Null keys and values are refused with a [NullPointerException] naming the argument.
///
/// **Mutable, and not thread-safe.** A series changed by one thread while another reads it must be guarded by the
/// caller, as a [java.util.TreeMap] must. Several threads may read a series that no thread changes, once it has been
/// safely published to them: reads write nothing.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public abstract class AbstractSeries<K, V> extends AbstractMap<K, V> implements Series<K, V> {

    private final SeriesStorage<K, V> storage;
    private final @Nullable Comparator<? super K> comparator;
    private final Comparator<? super K> order;
    private final AbstractSeries<K, V> root;
    private int modCount;

    private final boolean fromStart;
    private final @Nullable K low;
    private final boolean lowInclusive;
    private final boolean toEnd;
    private final @Nullable K high;
    private final boolean highInclusive;
    private final boolean descending;
    /// Whether this is a view, not the series a constructor made.
    private final boolean view;

    /// Makes an empty series on `storageArg`, in the order of `comparatorArg`, or in the keys' natural order if it
    /// is `null`. It costs `O(1)`.
    ///
    /// @param storageArg the storage of the points, which must be empty
    /// @param comparatorArg the order of the keys, or `null` for their natural order
    /// @throws NullPointerException if `storageArg` is null
    /// @throws IllegalArgumentException if `storageArg` is not empty
    protected AbstractSeries(final SeriesStorage<K, V> storageArg,
                             final @Nullable Comparator<? super K> comparatorArg) {
        this(requireEmpty(storageArg), comparatorArg, true);
    }

    /// Makes a series on `storageArg`, which may already hold points, in the order of `comparatorArg`: for the
    /// concurrent series' states and forks, which share points with the state they were made from
    /// (concurrent-series.md section 3.3).
    ///
    /// @param storageArg the storage of the points, in the order of `comparatorArg`
    /// @param comparatorArg the order of the keys, or `null` for their natural order
    /// @param inOrder `true`: a marker that the caller vouches for the storage's order
    AbstractSeries(final SeriesStorage<K, V> storageArg, final @Nullable Comparator<? super K> comparatorArg,
                   final boolean inOrder) {
        Objects.requireNonNull(storageArg, "storageArg");
        if (!inOrder) {
            throw new IllegalArgumentException("inOrder: must be true");
        }
        this.storage = storageArg;
        this.comparator = comparatorArg;
        this.order = comparatorArg == null ? naturalOrder() : comparatorArg;
        this.root = this;
        this.view = false;
        this.fromStart = true;
        this.low = null;
        this.lowInclusive = false;
        this.toEnd = true;
        this.high = null;
        this.highInclusive = false;
        this.descending = false;
    }

    /// Makes a view of `rootArg`, with bounds in its ascending order.
    private AbstractSeries(final AbstractSeries<K, V> rootArg, final Bounds<K> bounds, final boolean descendingArg) {
        this.storage = rootArg.storage;
        this.comparator = rootArg.comparator;
        this.order = rootArg.order;
        this.root = rootArg;
        this.view = true;
        this.fromStart = bounds.fromStart;
        this.low = bounds.low;
        this.lowInclusive = bounds.lowInclusive;
        this.toEnd = bounds.toEnd;
        this.high = bounds.high;
        this.highInclusive = bounds.highInclusive;
        this.descending = descendingArg;
    }

    private static <K, V> SeriesStorage<K, V> requireEmpty(final SeriesStorage<K, V> storageArg) {
        Objects.requireNonNull(storageArg, "storageArg");
        if (storageArg.size() != 0) {
            throw new IllegalArgumentException("storageArg: has " + storageArg.size() + " points, must be empty");
        }
        return storageArg;
    }

    /// Returns this series' bounds and direction on `otherRoot`: `otherRoot` itself if this is a root, and otherwise
    /// a view of `otherRoot` with this view's bounds and direction. `otherRoot` must be a root in the same order.
    /// The concurrent series use it to read and write a view on the current state (concurrent-series.md section
    /// 3.3).
    ///
    /// @param otherRoot the root to make the view on
    /// @return the view on `otherRoot`
    AbstractSeries<K, V> on(final AbstractSeries<K, V> otherRoot) {
        if (!view) {
            return otherRoot;
        }
        return new View<>(otherRoot, new Bounds<>(fromStart, low, lowInclusive, toEnd, high, highInclusive),
                descending);
    }

    /// Whether this is a root, not a view.
    ///
    /// @return `true` for a series made by a constructor, `false` for a view
    boolean isRoot() {
        return !view;
    }

    /// A view's bounds, in the series' ascending order.
    private record Bounds<K>(boolean fromStart, @Nullable K low, boolean lowInclusive,
                             boolean toEnd, @Nullable K high, boolean highInclusive) {
    }

    /// A view of a series; it adds nothing to the skeleton.
    private static final class View<K, V> extends AbstractSeries<K, V> {
        View(final AbstractSeries<K, V> rootArg, final Bounds<K> bounds, final boolean descendingArg) {
            super(rootArg, bounds, descendingArg);
        }
    }

    @SuppressWarnings("unchecked") // natural ordering: a key that is not Comparable fails with ClassCastException
    private static <K> Comparator<? super K> naturalOrder() {
        return (a, b) -> ((Comparable<Object>) a).compareTo(b);
    }

    @SuppressWarnings("unchecked") // a key of the wrong type fails with ClassCastException when it is compared
    private K asKey(final Object key) {
        return (K) key;
    }

    // ----- The bounds -----

    private K lowBound() {
        return Objects.requireNonNull(low);
    }

    private K highBound() {
        return Objects.requireNonNull(high);
    }

    private boolean tooLow(final K key) {
        if (fromStart) {
            return false;
        }
        final int c = order.compare(key, lowBound());
        return c < 0 || (c == 0 && !lowInclusive);
    }

    private boolean tooHigh(final K key) {
        if (toEnd) {
            return false;
        }
        final int c = order.compare(key, highBound());
        return c > 0 || (c == 0 && !highInclusive);
    }

    private boolean inRange(final K key) {
        return !tooLow(key) && !tooHigh(key);
    }

    private boolean inClosedRange(final K key) {
        return (fromStart || order.compare(key, lowBound()) >= 0) && (toEnd || order.compare(key, highBound()) <= 0);
    }

    /// The first index of this view in the storage.
    private int absFrom() {
        if (fromStart) {
            return 0;
        }
        final int r = storage.search(0, storage.size(), lowBound(), order);
        if (r >= 0) {
            return lowInclusive ? r : r + 1;
        }
        return -r - 1;
    }

    /// The index after this view's last in the storage, at least `from`.
    private int absTo(final int from) {
        if (toEnd) {
            return storage.size();
        }
        final int r = storage.search(0, storage.size(), highBound(), order);
        final int to;
        if (r >= 0) {
            to = highInclusive ? r + 1 : r;
        } else {
            to = -r - 1;
        }
        return Math.max(from, to);
    }

    private int toAbs(final int index, final int from, final int to) {
        return descending ? to - 1 - index : from + index;
    }

    private int toView(final int abs, final int from, final int to) {
        return descending ? to - 1 - abs : abs - from;
    }

    private int viewCompare(final K a, final K b) {
        return descending ? order.compare(b, a) : order.compare(a, b);
    }

    // ----- Navigation -----

    /// A neighbour of a key, in the view's order.
    private enum Relation {
        LOWER, FLOOR, CEILING, HIGHER;

        Relation reverse() {
            return switch (this) {
                case LOWER -> HIGHER;
                case FLOOR -> CEILING;
                case CEILING -> FLOOR;
                case HIGHER -> LOWER;
            };
        }
    }

    /// The storage index of `key`'s neighbour, which may be `from - 1` or `to` when there is none.
    private int absNeighbour(final K key, final Relation relation, final int from, final int to) {
        final Relation ascending = descending ? relation.reverse() : relation;
        final int r = storage.search(from, to, key, order);
        return switch (ascending) {
            case LOWER -> r >= 0 ? r - 1 : -r - 2;
            case FLOOR -> r >= 0 ? r : -r - 2;
            case CEILING -> r >= 0 ? r : -r - 1;
            case HIGHER -> r >= 0 ? r + 1 : -r - 1;
        };
    }

    private Map.@Nullable Entry<K, V> neighbourEntry(final K key, final Relation relation) {
        Objects.requireNonNull(key, "key");
        final int from = absFrom();
        final int to = absTo(from);
        final int abs = absNeighbour(key, relation, from, to);
        return abs >= from && abs < to ? snapshot(abs) : null;
    }

    private @Nullable K neighbourKey(final K key, final Relation relation) {
        Objects.requireNonNull(key, "key");
        final int from = absFrom();
        final int to = absTo(from);
        final int abs = absNeighbour(key, relation, from, to);
        return abs >= from && abs < to ? storage.key(abs) : null;
    }

    private int neighbourIndex(final K key, final Relation relation) {
        Objects.requireNonNull(key, "key");
        final int from = absFrom();
        final int to = absTo(from);
        return toView(absNeighbour(key, relation, from, to), from, to);
    }

    private Map.Entry<K, V> snapshot(final int abs) {
        return new AbstractMap.SimpleImmutableEntry<>(storage.key(abs), storage.value(abs));
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public Map.@Nullable Entry<K, V> lowerEntry(final K key) {
        return neighbourEntry(key, Relation.LOWER);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public @Nullable K lowerKey(final K key) {
        return neighbourKey(key, Relation.LOWER);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public Map.@Nullable Entry<K, V> floorEntry(final K key) {
        return neighbourEntry(key, Relation.FLOOR);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public @Nullable K floorKey(final K key) {
        return neighbourKey(key, Relation.FLOOR);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public Map.@Nullable Entry<K, V> ceilingEntry(final K key) {
        return neighbourEntry(key, Relation.CEILING);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public @Nullable K ceilingKey(final K key) {
        return neighbourKey(key, Relation.CEILING);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public Map.@Nullable Entry<K, V> higherEntry(final K key) {
        return neighbourEntry(key, Relation.HIGHER);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public @Nullable K higherKey(final K key) {
        return neighbourKey(key, Relation.HIGHER);
    }

    @Override
    public int lowerIndex(final K key) {
        return neighbourIndex(key, Relation.LOWER);
    }

    @Override
    public int floorIndex(final K key) {
        return neighbourIndex(key, Relation.FLOOR);
    }

    @Override
    public int ceilingIndex(final K key) {
        return neighbourIndex(key, Relation.CEILING);
    }

    @Override
    public int higherIndex(final K key) {
        return neighbourIndex(key, Relation.HIGHER);
    }

    @Override
    public @Nullable V valueAsOf(final K key) {
        Objects.requireNonNull(key, "key");
        final int from = absFrom();
        final int to = absTo(from);
        final int abs = absNeighbour(key, Relation.FLOOR, from, to);
        return abs >= from && abs < to ? storage.value(abs) : null;
    }

    @Override
    public int indexOfKey(final K key) {
        Objects.requireNonNull(key, "key");
        final int from = absFrom();
        final int to = absTo(from);
        final int r = storage.search(from, to, key, order);
        if (r >= 0) {
            return toView(r, from, to);
        }
        final int insertion = -r - 1;
        return -(descending ? to - insertion : insertion - from) - 1;
    }

    @Override
    public int offsetIndex(final K key, final int offset) {
        final int r = indexOfKey(key);
        final long index;
        if (r >= 0) {
            index = (long) r + offset;
        } else if (offset > 0) {
            index = (long) (-r - 1) + offset - 1;
        } else if (offset < 0) {
            index = (long) (-r - 1) + offset;
        } else {
            return -1;
        }
        return index >= 0 && index < size() ? (int) index : -1;
    }

    @Override
    public Map.@Nullable Entry<K, V> offsetEntry(final K key, final int offset) {
        final int index = offsetIndex(key, offset);
        return index < 0 ? null : entryAt(index);
    }

    // ----- Reading by position -----

    private int absAt(final int index) {
        final int from = absFrom();
        final int to = absTo(from);
        if (index < 0 || index >= to - from) {
            throw new IndexOutOfBoundsException("index: " + index + ", size: " + (to - from));
        }
        return toAbs(index, from, to);
    }

    @Override
    public Map.Entry<K, V> entryAt(final int index) {
        return snapshot(absAt(index));
    }

    @Override
    public K keyAt(final int index) {
        return storage.key(absAt(index));
    }

    @Override
    public V valueAt(final int index) {
        return storage.value(absAt(index));
    }

    @Override
    public V setValueAt(final int index, final V value) {
        Objects.requireNonNull(value, "value");
        return storage.setValue(absAt(index), value);
    }

    @Override
    public Map.Entry<K, V> removeAt(final int index) {
        final int abs = absAt(index);
        final Map.Entry<K, V> entry = snapshot(abs);
        storage.remove(abs);
        root.modCount++;
        return entry;
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)` for the series; `O(log n)` for a view with key bounds
    @Override
    public int size() {
        final int from = absFrom();
        return absTo(from) - from;
    }

    /// {@inheritDoc}
    ///
    /// @complexity as [#size()]
    @Override
    public boolean isEmpty() {
        return size() == 0;
    }

    private Map.@Nullable Entry<K, V> endEntry(final boolean first, final boolean remove) {
        final int from = absFrom();
        final int to = absTo(from);
        if (from == to) {
            return null;
        }
        final int abs = toAbs(first ? 0 : to - from - 1, from, to);
        final Map.Entry<K, V> entry = snapshot(abs);
        if (remove) {
            storage.remove(abs);
            root.modCount++;
        }
        return entry;
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)` for the series; `O(log n)` for a view with key bounds
    @Override
    public Map.@Nullable Entry<K, V> firstEntry() {
        return endEntry(true, false);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)` for the series; `O(log n)` for a view with key bounds
    @Override
    public Map.@Nullable Entry<K, V> lastEntry() {
        return endEntry(false, false);
    }

    /// {@inheritDoc}
    ///
    /// @complexity as [Series#removeAt(int)] at the first point
    @Override
    public Map.@Nullable Entry<K, V> pollFirstEntry() {
        return endEntry(true, true);
    }

    /// {@inheritDoc}
    ///
    /// @complexity as [Series#removeAt(int)] at the last point
    @Override
    public Map.@Nullable Entry<K, V> pollLastEntry() {
        return endEntry(false, true);
    }

    /// {@inheritDoc}
    ///
    /// @complexity as [#firstEntry()]
    @Override
    public K firstKey() {
        final Map.Entry<K, V> entry = firstEntry();
        if (entry == null) {
            throw new NoSuchElementException();
        }
        return entry.getKey();
    }

    /// {@inheritDoc}
    ///
    /// @complexity as [#lastEntry()]
    @Override
    public K lastKey() {
        final Map.Entry<K, V> entry = lastEntry();
        if (entry == null) {
            throw new NoSuchElementException();
        }
        return entry.getKey();
    }

    // ----- Map -----

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public @Nullable V get(final Object key) {
        Objects.requireNonNull(key, "key");
        final int from = absFrom();
        final int to = absTo(from);
        final int r = storage.search(from, to, asKey(key), order);
        return r >= 0 ? storage.value(r) : null;
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`
    @Override
    public boolean containsKey(final Object key) {
        return get(key) != null;
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(n)`
    @Override
    public boolean containsValue(final @Nullable Object value) {
        if (value == null) {
            return false;
        }
        for (final V v : values()) {
            if (v.equals(value)) {
                return true;
            }
        }
        return false;
    }

    /// {@inheritDoc}
    ///
    /// @throws IllegalArgumentException if this is a view and `key` is outside its range
    /// @complexity `O(1)` amortised for a key after the last; `O(log n)` for a key present; otherwise as
    ///             [SeriesStorage#insert]
    @Override
    public @Nullable V put(final K key, final V value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        if (!inRange(key)) {
            throw new IllegalArgumentException("key out of range");
        }
        final int n = storage.size();
        if (n == 0) {
            order.compare(key, key);
            storage.append(key, value);
            root.modCount++;
            return null;
        }
        final int c = order.compare(key, storage.key(n - 1));
        if (c > 0) {
            storage.append(key, value);
            root.modCount++;
            return null;
        }
        if (c == 0) {
            return storage.setValue(n - 1, value);
        }
        final int r = storage.search(0, n, key, order);
        if (r >= 0) {
            return storage.setValue(r, value);
        }
        storage.insert(-r - 1, key, value);
        root.modCount++;
        return null;
    }

    /// {@inheritDoc}
    ///
    /// A null `key` or `value` is refused, naming it, whether or not `key` is present; otherwise as [Map]'s default.
    @Override
    public @Nullable V putIfAbsent(final K key, final V value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        return Series.super.putIfAbsent(key, value);
    }

    /// {@inheritDoc}
    ///
    /// A null `key` or `value` is refused, naming it, whether or not `key` is present; otherwise as [Map]'s default.
    @Override
    public @Nullable V replace(final K key, final V value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        return Series.super.replace(key, value);
    }

    /// {@inheritDoc}
    ///
    /// A null `key`, `oldValue` or `newValue` is refused, naming it, whether or not `key` is present; otherwise as
    /// [Map]'s default.
    @Override
    public boolean replace(final K key, final V oldValue, final V newValue) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(oldValue, "oldValue");
        Objects.requireNonNull(newValue, "newValue");
        return Series.super.replace(key, oldValue, newValue);
    }

    /// {@inheritDoc}
    ///
    /// A null `key` or `value` is refused, naming it: a series holds no null value for `value` to match. Otherwise
    /// as [Map]'s default.
    @Override
    public boolean remove(final Object key, final Object value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        return Series.super.remove(key, value);
    }

    /// {@inheritDoc}
    ///
    /// A null `key` or `value` is refused, naming it; a function that returns `null` removes the point, as [Map]
    /// documents. Otherwise as [Map]'s default.
    @Override
    public @Nullable V merge(final K key, final V value,
                             final BiFunction<? super V, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        return Series.super.merge(key, value, remappingFunction);
    }

    /// {@inheritDoc}
    ///
    /// A map that holds a null key or value is refused before anything is added. Into an empty series, or an
    /// ascending view of one without bounds, the points are added in one pass: in `O(n)` from a [SortedMap] in this
    /// series' order, and otherwise sorted once, in `O(n log n)`. Two keys of `map` that this series' order finds
    /// equal keep the first key and the last value.
    ///
    /// @throws IllegalArgumentException if this is a view and a key is outside its range
    /// @complexity `O(n log n)` into an empty series; otherwise a [#put] for each point
    @Override
    public void putAll(final Map<? extends K, ? extends V> map) {
        Objects.requireNonNull(map, "map");
        for (final Map.Entry<? extends K, ? extends V> e : map.entrySet()) {
            Objects.requireNonNull(e.getKey(), "map");
            Objects.requireNonNull(e.getValue(), "map");
        }
        if (fromStart && toEnd && !descending && storage.size() == 0) {
            load(map);
        } else {
            for (final Map.Entry<? extends K, ? extends V> e : map.entrySet()) {
                put(e.getKey(), e.getValue());
            }
        }
    }

    /// Adds every point of `map`, whose keys and values are not null, to this empty series.
    private void load(final Map<? extends K, ? extends V> map) {
        if (map.isEmpty()) {
            return;
        }
        if (map instanceof SortedMap<?, ?> sorted && Objects.equals(sorted.comparator(), comparator)) {
            for (final Map.Entry<? extends K, ? extends V> e : map.entrySet()) {
                storage.append(e.getKey(), e.getValue());
            }
        } else {
            final List<Map.Entry<K, V>> entries = new ArrayList<>(map.size());
            for (final Map.Entry<? extends K, ? extends V> e : map.entrySet()) {
                entries.add(new AbstractMap.SimpleImmutableEntry<>(e.getKey(), e.getValue()));
            }
            final K first = entries.getFirst().getKey();
            order.compare(first, first);
            entries.sort((a, b) -> order.compare(a.getKey(), b.getKey()));
            for (final Map.Entry<K, V> e : entries) {
                final int n = storage.size();
                if (n > 0 && order.compare(storage.key(n - 1), e.getKey()) == 0) {
                    storage.setValue(n - 1, e.getValue());
                } else {
                    storage.append(e.getKey(), e.getValue());
                }
            }
        }
        root.modCount++;
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(log n)`, and [SeriesStorage#remove]'s cost
    @Override
    public @Nullable V remove(final Object key) {
        Objects.requireNonNull(key, "key");
        final int from = absFrom();
        final int to = absTo(from);
        final int r = storage.search(from, to, asKey(key), order);
        if (r < 0) {
            return null;
        }
        final V old = storage.value(r);
        storage.remove(r);
        root.modCount++;
        return old;
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)` for the series; `O(n)` for a view
    @Override
    public void clear() {
        final int from = absFrom();
        final int to = absTo(from);
        if (from == to) {
            return;
        }
        if (from == 0 && to == storage.size()) {
            storage.clear();
        } else {
            storage.removeRange(from, to);
        }
        root.modCount++;
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`
    @Override
    public @Nullable Comparator<? super K> comparator() {
        return descending ? Collections.reverseOrder(comparator) : comparator;
    }

    // ----- Views -----

    private void checkInRange(final K key, final boolean inclusive, final String name) {
        order.compare(key, key); // refuses a key that cannot be compared, as TreeMap does, bounded or not
        if (!(inclusive ? inRange(key) : inClosedRange(key))) {
            throw new IllegalArgumentException(name + " out of range");
        }
    }

    /// A view with the bounds given in this view's order, the missing ones this view's own.
    private Series<K, V> view(final @Nullable K fromKey, final boolean fromInclusive, final @Nullable K toKey,
                              final boolean toInclusive) {
        final @Nullable K ascLow = descending ? toKey : fromKey;
        final boolean ascLowInclusive = descending ? toInclusive : fromInclusive;
        final @Nullable K ascHigh = descending ? fromKey : toKey;
        final boolean ascHighInclusive = descending ? fromInclusive : toInclusive;
        final Bounds<K> bounds = new Bounds<>(
                ascLow == null && fromStart, ascLow == null ? low : ascLow,
                ascLow == null ? lowInclusive : ascLowInclusive,
                ascHigh == null && toEnd, ascHigh == null ? high : ascHigh,
                ascHigh == null ? highInclusive : ascHighInclusive);
        return new View<>(root, bounds, descending);
    }

    @Override
    public Series<K, V> subMap(final K fromKey, final boolean fromInclusive, final K toKey,
                               final boolean toInclusive) {
        Objects.requireNonNull(fromKey, "fromKey");
        Objects.requireNonNull(toKey, "toKey");
        if (viewCompare(fromKey, toKey) > 0) {
            throw new IllegalArgumentException("fromKey > toKey");
        }
        checkInRange(fromKey, fromInclusive, "fromKey");
        checkInRange(toKey, toInclusive, "toKey");
        return view(fromKey, fromInclusive, toKey, toInclusive);
    }

    @Override
    public Series<K, V> subMap(final K fromKey, final K toKey) {
        return subMap(fromKey, true, toKey, false);
    }

    @Override
    public Series<K, V> headMap(final K toKey, final boolean inclusive) {
        Objects.requireNonNull(toKey, "toKey");
        checkInRange(toKey, inclusive, "toKey");
        return view(null, false, toKey, inclusive);
    }

    @Override
    public Series<K, V> headMap(final K toKey) {
        return headMap(toKey, false);
    }

    @Override
    public Series<K, V> tailMap(final K fromKey, final boolean inclusive) {
        Objects.requireNonNull(fromKey, "fromKey");
        checkInRange(fromKey, inclusive, "fromKey");
        return view(fromKey, inclusive, null, false);
    }

    @Override
    public Series<K, V> tailMap(final K fromKey) {
        return tailMap(fromKey, true);
    }

    @Override
    public Series<K, V> descendingMap() {
        return new View<>(root, new Bounds<>(fromStart, low, lowInclusive, toEnd, high, highInclusive), !descending);
    }

    @Override
    public Series<K, V> subSeries(final int fromIndex, final int toIndex) {
        final int from = absFrom();
        final int to = absTo(from);
        final int n = to - from;
        // In Objects.checkFromToIndex's order, naming the index at fault.
        if (fromIndex < 0) {
            throw new IndexOutOfBoundsException("fromIndex: " + fromIndex);
        }
        if (fromIndex > toIndex) {
            throw new IndexOutOfBoundsException("fromIndex: " + fromIndex + " > toIndex: " + toIndex);
        }
        if (toIndex > n) {
            throw new IndexOutOfBoundsException("toIndex: " + toIndex + ", size: " + n);
        }
        @Nullable K fromKey = null;
        boolean fromInclusive = true;
        if (fromIndex == n && n > 0) {
            fromKey = storage.key(toAbs(n - 1, from, to));
            fromInclusive = false;
        } else if (fromIndex > 0) {
            fromKey = storage.key(toAbs(fromIndex, from, to));
        }
        final @Nullable K toKey = toIndex == n ? null : storage.key(toAbs(toIndex, from, to));
        return view(fromKey, fromInclusive, toKey, false);
    }

    // ----- Key sets, values, entries and their iterators -----

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`
    @Override
    public Set<Map.Entry<K, V>> entrySet() {
        return new EntrySet();
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`
    @Override
    public NavigableSet<K> keySet() {
        return new KeySet<>(this);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`
    @Override
    public NavigableSet<K> navigableKeySet() {
        return new KeySet<>(this);
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`
    @Override
    public NavigableSet<K> descendingKeySet() {
        return descendingMap().navigableKeySet();
    }

    /// {@inheritDoc}
    ///
    /// @complexity `O(1)`
    @Override
    public Collection<V> values() {
        return new Values();
    }

    /// An iterator over the points of this view, in its order, reading through a cursor of its own.
    private abstract class PointIterator<T> implements Iterator<T> {
        private final int from;
        private int to;
        private int next;
        private int last = -1;
        private int expectedModCount = root.modCount;
        private SeriesStorage.@Nullable Cursor<K, V> cursor;

        PointIterator() {
            this.from = absFrom();
            this.to = absTo(from);
        }

        @Override
        public boolean hasNext() {
            return next < to - from;
        }

        /// Moves the cursor to the next point and returns it.
        final SeriesStorage.Cursor<K, V> advance() {
            if (root.modCount != expectedModCount) {
                throw new ConcurrentModificationException();
            }
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            final int abs = toAbs(next, from, to);
            SeriesStorage.Cursor<K, V> c = cursor;
            if (c == null) {
                c = storage.cursor(abs);
                cursor = c;
            } else {
                c.moveTo(abs);
            }
            last = next;
            next++;
            return c;
        }

        @Override
        public void remove() {
            if (last < 0) {
                throw new IllegalStateException();
            }
            if (root.modCount != expectedModCount) {
                throw new ConcurrentModificationException();
            }
            storage.remove(toAbs(last, from, to));
            root.modCount++;
            expectedModCount = root.modCount;
            to--;
            next = last;
            last = -1;
            cursor = null;
        }
    }

    private final class KeyIterator extends PointIterator<K> {
        @Override
        public K next() {
            return advance().key();
        }
    }

    private final class ValueIterator extends PointIterator<V> {
        @Override
        public V next() {
            return advance().value();
        }
    }

    private final class EntryIterator extends PointIterator<Map.Entry<K, V>> {
        @Override
        public Map.Entry<K, V> next() {
            final SeriesStorage.Cursor<K, V> c = advance();
            return new IteratorEntry(c.key(), c.value(), c.index());
        }
    }

    /// An entry that writes `setValue` through to the series until its next structural change.
    private final class IteratorEntry implements Map.Entry<K, V> {
        private final K key;
        private V value;
        private final int abs;
        private final int modCountWhenMade = root.modCount;

        IteratorEntry(final K keyArg, final V valueArg, final int absArg) {
            this.key = keyArg;
            this.value = valueArg;
            this.abs = absArg;
        }

        @Override
        public K getKey() {
            return key;
        }

        @Override
        public V getValue() {
            return value;
        }

        @Override
        public V setValue(final V valueArg) {
            Objects.requireNonNull(valueArg, "value");
            if (root.modCount != modCountWhenMade) {
                throw new ConcurrentModificationException();
            }
            final V old = storage.setValue(abs, valueArg);
            this.value = valueArg;
            return old;
        }

        @Override
        public boolean equals(final @Nullable Object o) {
            return o instanceof Map.Entry<?, ?> e && key.equals(e.getKey()) && value.equals(e.getValue());
        }

        @Override
        public int hashCode() {
            return key.hashCode() ^ value.hashCode();
        }

        @Override
        public String toString() {
            return key + "=" + value;
        }
    }

    private final class EntrySet extends AbstractSet<Map.Entry<K, V>> {
        @Override
        public Iterator<Map.Entry<K, V>> iterator() {
            return new EntryIterator();
        }

        @Override
        public int size() {
            return AbstractSeries.this.size();
        }

        @Override
        public boolean isEmpty() {
            return AbstractSeries.this.isEmpty();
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
            if (contains(o)) {
                AbstractSeries.this.remove(((Map.Entry<?, ?>) Objects.requireNonNull(o)).getKey());
                return true;
            }
            return false;
        }

        @Override
        public void clear() {
            AbstractSeries.this.clear();
        }
    }

    private final class Values extends AbstractCollection<V> {
        @Override
        public Iterator<V> iterator() {
            return new ValueIterator();
        }

        @Override
        public int size() {
            return AbstractSeries.this.size();
        }

        @Override
        public boolean isEmpty() {
            return AbstractSeries.this.isEmpty();
        }

        @Override
        public void clear() {
            AbstractSeries.this.clear();
        }
    }

    /// The keys of a series or view, as a [NavigableSet] backed by it.
    private static final class KeySet<K, V> extends AbstractSet<K> implements NavigableSet<K> {
        private final AbstractSeries<K, V> series;

        KeySet(final AbstractSeries<K, V> seriesArg) {
            this.series = seriesArg;
        }

        @Override
        public Iterator<K> iterator() {
            return series.new KeyIterator();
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
}
