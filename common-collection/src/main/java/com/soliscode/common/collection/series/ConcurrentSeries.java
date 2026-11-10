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

import java.util.Map;
import java.util.NavigableSet;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

/// A [Series] that is safe to share between threads: a [ConcurrentNavigableMap] of points, one per key, that can also
/// be read by position.
///
/// It does everything a [Series] does, with the JDK's names and exceptions, except where this documentation says
/// otherwise. What it adds:
///
/// - **Atomic compound operations.** [#putIfAbsent], [#remove(Object, Object)], both `replace` methods,
///   [#computeIfAbsent], [#computeIfPresent], [#compute] and [#merge] are atomic, as
///   [java.util.concurrent.ConcurrentMap] documents. So are [#putAll] (every point added, or none),
///   [#replaceAll] (every value replaced, or none), [#clear] of the series or of a view, [#pollFirstEntry],
///   [#pollLastEntry], [#removeAt] and [#setValueAt].
///   Two calls in a row are two writes: `clear` then `putAll` lets a reader see the empty series between them; to
///   replace a series' contents at once, build a new series and publish it (an
///   [java.util.concurrent.atomic.AtomicReference], say).
/// - **Functions** given to `computeIfAbsent`, `computeIfPresent`, `compute`, `merge` and `replaceAll` run while
///   the series holds its write lock, at most once per key for the first four. They should be short and must not
///   write to the same series or its views: such a write throws [IllegalStateException] and changes nothing. A
///   function may read the series, and sees it as it was before the call. A function that throws leaves the series
///   unchanged.
/// - **Weakly consistent iterators, spliterators and views**, as `java.util.concurrent` defines the term: they never
///   throw [java.util.ConcurrentModificationException], and return each point at most once. Their entries, and
///   every [Map.Entry] the series returns, are immutable snapshots: `setValue` throws
///   [UnsupportedOperationException], as in [java.util.concurrent.ConcurrentSkipListMap]. A key-range view sees
///   every later write within its bounds; an index-range view ([#subSeries]) takes its key bounds from the series
///   when it is made.
/// - **Positional methods, each atomic.** Each of [#entryAt], [#keyAt], [#valueAt], [#indexOfKey], the index
///   searches, [#offsetIndex], [#offsetEntry], [#setValueAt], [#removeAt] and [#subSeries] reads or writes the
///   series at one moment. Successive calls do not: `s.keyAt(s.floorIndex(k))` may read another point than the one
///   `floorIndex` found, or throw [IndexOutOfBoundsException], if another thread changed the series between them.
///   To read by position while others write, read a [#snapshot()], or use one call that returns the point
///   (`entryAt`, `offsetEntry`, `floorEntry`). While every write is an append, a point's index never changes.
/// - **Memory consistency**, as `java.util.concurrent`'s collections state it: actions in a thread before placing
///   an object into a concurrent series as a key or value happen-before actions after the access or removal of that
///   object from the series in another thread. A write happens-before every read, on any thread, that sees its
///   effect, through the series, a view, an iterator or a snapshot made afterwards.
///
/// Nulls are refused as a [Series] refuses them, with [NullPointerException] naming the argument;
/// `containsValue(null)` returns `false`. `equals`, `hashCode` and `toString` are computed on one snapshot.
///
/// Two implementations: [CopyOnWriteSeries], whose readers take no lock and whose writes publish a new immutable
/// state, for a series read far more than it is changed, or appended to at the end; and [ReadWriteLockedSeries], a
/// segmented series behind a read-write lock, for a series changed often in its middle.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public interface ConcurrentSeries<K, V> extends Series<K, V>, ConcurrentNavigableMap<K, V> {

    /// Returns an immutable series of the points of this series (of this view, for a view) at one moment. It can be
    /// read by key and by position, and iterated, for as long as needed: nothing changes it, and it changes
    /// nothing. A method of the snapshot that would change it throws [UnsupportedOperationException]; one that would
    /// change nothing may return normally, as [java.util.Collection] permits. It is safe to read on any thread,
    /// however it is passed there.
    ///
    /// @return the points at one moment
    /// @complexity `O(1)` in [CopyOnWriteSeries]; `O(n)` in [ReadWriteLockedSeries], a copy
    Series<K, V> snapshot();

    /// {@inheritDoc}
    ///
    /// Atomic. The value at `index` is replaced at one moment; an `index` read by an earlier call may name another
    /// point by then. Iterators already made go on without an exception, and do not see the new value through
    /// their entries, which are snapshots.
    @Override
    V setValueAt(int index, V value);

    /// {@inheritDoc}
    ///
    /// Atomic: the point at `index` at one moment is removed and returned.
    @Override
    Map.Entry<K, V> removeAt(int index);

    /// {@inheritDoc}
    ///
    /// Atomic: every point is added in one write, or, if one is refused, none. The entries of `map` are copied
    /// before this series' lock is taken, so no lock of this series is held while `map` is read.
    ///
    /// @throws NullPointerException if `map` is null or holds a null key or value, before anything is added
    /// @throws IllegalArgumentException if this is a view and a key is outside its range; nothing is added
    /// @throws ClassCastException if a key cannot be compared; nothing is added
    @Override
    void putAll(Map<? extends K, ? extends V> map);

    /// {@inheritDoc}
    ///
    /// Atomic: every value is computed first, calling `function` once per point under the write lock, and then
    /// every value is replaced in one write. If `function` throws or returns `null`, nothing is replaced.
    ///
    /// @throws NullPointerException if `function` is null, naming `function`, or returns `null`, naming `value`
    /// @throws IllegalStateException if `function` writes to this series
    @Override
    void replaceAll(BiFunction<? super K, ? super V, ? extends V> function);

    /// {@inheritDoc}
    ///
    /// Atomic; `mappingFunction` is called at most once, under the write lock.
    ///
    /// @throws IllegalStateException if `mappingFunction` writes to this series
    @Override
    @Nullable V computeIfAbsent(K key, Function<? super K, ? extends @Nullable V> mappingFunction);

    /// {@inheritDoc}
    ///
    /// Atomic; `remappingFunction` is called at most once, under the write lock.
    ///
    /// @throws IllegalStateException if `remappingFunction` writes to this series
    @Override
    @Nullable V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends @Nullable V> remappingFunction);

    /// {@inheritDoc}
    ///
    /// Atomic; `remappingFunction` is called at most once, under the write lock.
    ///
    /// @throws IllegalStateException if `remappingFunction` writes to this series
    @Override
    @Nullable V compute(K key, BiFunction<? super K, ? super @Nullable V, ? extends @Nullable V> remappingFunction);

    /// {@inheritDoc}
    ///
    /// Atomic; `remappingFunction` is called at most once, under the write lock.
    ///
    /// @throws IllegalStateException if `remappingFunction` writes to this series
    @Override
    @Nullable V merge(K key, V value, BiFunction<? super V, ? super V, ? extends @Nullable V> remappingFunction);

    /// {@inheritDoc}
    ///
    /// Atomic: the points of this series, or of this view, are removed in one write.
    @Override
    void clear();

    /// {@inheritDoc}
    ///
    /// Atomic.
    @Override
    Map.@Nullable Entry<K, V> pollFirstEntry();

    /// {@inheritDoc}
    ///
    /// Atomic.
    @Override
    Map.@Nullable Entry<K, V> pollLastEntry();

    /// {@inheritDoc}
    ///
    /// The view is a concurrent series, weakly consistent, as atomic as this one.
    @Override
    ConcurrentSeries<K, V> subMap(K fromKey, boolean fromInclusive, K toKey, boolean toInclusive);

    /// {@inheritDoc}
    ///
    /// The view is a concurrent series, weakly consistent, as atomic as this one.
    @Override
    ConcurrentSeries<K, V> subMap(K fromKey, K toKey);

    /// {@inheritDoc}
    ///
    /// The view is a concurrent series, weakly consistent, as atomic as this one.
    @Override
    ConcurrentSeries<K, V> headMap(K toKey, boolean inclusive);

    /// {@inheritDoc}
    ///
    /// The view is a concurrent series, weakly consistent, as atomic as this one.
    @Override
    ConcurrentSeries<K, V> headMap(K toKey);

    /// {@inheritDoc}
    ///
    /// The view is a concurrent series, weakly consistent, as atomic as this one.
    @Override
    ConcurrentSeries<K, V> tailMap(K fromKey, boolean inclusive);

    /// {@inheritDoc}
    ///
    /// The view is a concurrent series, weakly consistent, as atomic as this one.
    @Override
    ConcurrentSeries<K, V> tailMap(K fromKey);

    /// {@inheritDoc}
    ///
    /// The view is a concurrent series, weakly consistent, as atomic as this one.
    @Override
    ConcurrentSeries<K, V> descendingMap();

    /// {@inheritDoc}
    ///
    /// The view's key bounds are taken from this series at one moment; from then on it is a key-range view.
    @Override
    ConcurrentSeries<K, V> subSeries(int fromIndex, int toIndex);

    /// Returns a view of this series in reverse order: [#descendingMap()].
    ///
    /// @return the descending view
    @Override
    default ConcurrentSeries<K, V> reversed() {
        return descendingMap();
    }

    /// {@inheritDoc}
    ///
    /// The set is weakly consistent; its iterator's `remove` removes the key last returned if it is still present.
    @Override
    NavigableSet<K> keySet();
}
