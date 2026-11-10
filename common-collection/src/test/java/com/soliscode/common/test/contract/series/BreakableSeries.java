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

package com.soliscode.common.test.contract.series;

import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.series.ParallelArraySeries;
import com.soliscode.common.collection.series.Series;
import com.soliscode.test.breakable.Break;

/// A [ParallelArraySeries] that can be broken, one way at a time, so that `SeriesContractCoverageTest` can show
/// that each contract fails when the method it checks is wrong. Each break is a `public static final` [Break]
/// field; with no break, it is a correct series.
///
/// Mutable, and not safe to share between threads, as [ParallelArraySeries] is.
///
/// @param <K> the type of keys
/// @param <V> the type of values
public class BreakableSeries<K, V> extends ParallelArraySeries<K, V> {

    /// `valueAsOf` returns the value at the ceiling, not the floor.
    public static final Break VALUE_AS_OF_RETURNS_CEILING = new Break("valueAsOf returns the value at the ceiling");
    /// `entryAt` returns the next point, but at the last index.
    public static final Break ENTRY_AT_OFF_BY_ONE = new Break("entryAt returns the next point");
    /// `keyAt` returns the next key, but at the last index.
    public static final Break KEY_AT_OFF_BY_ONE = new Break("keyAt returns the next key");
    /// `valueAt` returns the next value, but at the last index.
    public static final Break VALUE_AT_OFF_BY_ONE = new Break("valueAt returns the next value");
    /// `setValueAt` returns the old value and writes nothing.
    public static final Break SET_VALUE_AT_DOES_NOT_WRITE = new Break("setValueAt writes nothing");
    /// `removeAt` returns the point and removes nothing.
    public static final Break REMOVE_AT_DOES_NOT_REMOVE = new Break("removeAt removes nothing");
    /// `indexOfKey` returns the insertion point itself for a key not in the series.
    public static final Break INDEX_OF_KEY_UNENCODED = new Break("indexOfKey returns the bare insertion point");
    /// `lowerIndex` returns the floor's index.
    public static final Break LOWER_INDEX_RETURNS_FLOOR = new Break("lowerIndex returns floorIndex");
    /// `floorIndex` returns the lower point's index.
    public static final Break FLOOR_INDEX_RETURNS_LOWER = new Break("floorIndex returns lowerIndex");
    /// `ceilingIndex` returns the higher point's index.
    public static final Break CEILING_INDEX_RETURNS_HIGHER = new Break("ceilingIndex returns higherIndex");
    /// `higherIndex` returns the ceiling's index.
    public static final Break HIGHER_INDEX_RETURNS_CEILING = new Break("higherIndex returns ceilingIndex");
    /// `offsetIndex` with an offset of 0 on a key not in the series returns the ceiling's index, not `-1`.
    public static final Break OFFSET_INDEX_ZERO_RETURNS_CEILING = new Break("offsetIndex(k, 0) returns the ceiling");
    /// `offsetEntry` ignores the offset and returns the ceiling.
    public static final Break OFFSET_ENTRY_IGNORES_OFFSET = new Break("offsetEntry returns the ceiling");
    /// `subSeries` includes the point at `toIndex`.
    public static final Break SUB_SERIES_TO_INCLUSIVE = new Break("subSeries includes toIndex");
    /// The four-argument `subMap` always includes its lower bound.
    public static final Break SUB_MAP_FROM_ALWAYS_INCLUSIVE = new Break("subMap includes fromKey always");
    /// The two-argument `subMap` includes its upper bound.
    public static final Break SUB_MAP_TWO_ARG_TO_INCLUSIVE = new Break("subMap(from, to) includes toKey");
    /// The two-argument `headMap` inverts `inclusive`.
    public static final Break HEAD_MAP_INVERTS_INCLUSIVE = new Break("headMap inverts inclusive");
    /// The one-argument `headMap` includes its bound.
    public static final Break HEAD_MAP_ONE_ARG_INCLUSIVE = new Break("headMap(to) includes toKey");
    /// The two-argument `tailMap` inverts `inclusive`.
    public static final Break TAIL_MAP_INVERTS_INCLUSIVE = new Break("tailMap inverts inclusive");
    /// The one-argument `tailMap` excludes its bound.
    public static final Break TAIL_MAP_ONE_ARG_EXCLUSIVE = new Break("tailMap(from) excludes fromKey");
    /// `descendingMap` returns an ascending view.
    public static final Break DESCENDING_MAP_ASCENDING = new Break("descendingMap is ascending");
    /// `reversed` returns an ascending view.
    public static final Break REVERSED_ASCENDING = new Break("reversed is ascending");
    /// `putIfAbsent` with a null value on a key the series holds returns the value, as `Map`'s default does.
    public static final Break PUT_IF_ABSENT_ACCEPTS_NULL_VALUE = new Break("putIfAbsent(present, null) answers");
    /// `get` with a null key throws a `NullPointerException` that names nothing.
    public static final Break GET_NULL_KEY_UNNAMED = new Break("get(null) names no argument");

    private final Set<Break> breaks;

    /// Makes an empty series with the given breaks.
    ///
    /// @param breaksArg the breaks
    public BreakableSeries(final Set<Break> breaksArg) {
        super();
        this.breaks = Set.copyOf(breaksArg);
    }

    /// Makes a series of the points of `map`, with the given breaks.
    ///
    /// @param breaksArg the breaks
    /// @param map the points
    public BreakableSeries(final Set<Break> breaksArg, final Map<? extends K, ? extends V> map) {
        this(breaksArg);
        putAll(map);
    }

    private boolean has(final Break b) {
        return breaks.contains(b);
    }

    private int nextIndex(final int index) {
        return index >= 0 && index < size() - 1 ? index + 1 : index;
    }

    /// {@inheritDoc}
    @Override
    public @Nullable V valueAsOf(final K key) {
        if (has(VALUE_AS_OF_RETURNS_CEILING)) {
            final Map.Entry<K, V> e = ceilingEntry(key);
            return e == null ? null : e.getValue();
        }
        return super.valueAsOf(key);
    }

    /// {@inheritDoc}
    @Override
    public Map.Entry<K, V> entryAt(final int index) {
        return super.entryAt(has(ENTRY_AT_OFF_BY_ONE) ? nextIndex(index) : index);
    }

    /// {@inheritDoc}
    @Override
    public K keyAt(final int index) {
        return super.keyAt(has(KEY_AT_OFF_BY_ONE) ? nextIndex(index) : index);
    }

    /// {@inheritDoc}
    @Override
    public V valueAt(final int index) {
        return super.valueAt(has(VALUE_AT_OFF_BY_ONE) ? nextIndex(index) : index);
    }

    /// {@inheritDoc}
    @Override
    public V setValueAt(final int index, final V value) {
        return has(SET_VALUE_AT_DOES_NOT_WRITE) ? super.valueAt(index) : super.setValueAt(index, value);
    }

    /// {@inheritDoc}
    @Override
    public Map.Entry<K, V> removeAt(final int index) {
        return has(REMOVE_AT_DOES_NOT_REMOVE) ? super.entryAt(index) : super.removeAt(index);
    }

    /// {@inheritDoc}
    @Override
    public int indexOfKey(final K key) {
        final int r = super.indexOfKey(key);
        return has(INDEX_OF_KEY_UNENCODED) && r < 0 ? -r - 1 : r;
    }

    /// {@inheritDoc}
    @Override
    public int lowerIndex(final K key) {
        return has(LOWER_INDEX_RETURNS_FLOOR) ? super.floorIndex(key) : super.lowerIndex(key);
    }

    /// {@inheritDoc}
    @Override
    public int floorIndex(final K key) {
        return has(FLOOR_INDEX_RETURNS_LOWER) ? super.lowerIndex(key) : super.floorIndex(key);
    }

    /// {@inheritDoc}
    @Override
    public int ceilingIndex(final K key) {
        return has(CEILING_INDEX_RETURNS_HIGHER) ? super.higherIndex(key) : super.ceilingIndex(key);
    }

    /// {@inheritDoc}
    @Override
    public int higherIndex(final K key) {
        return has(HIGHER_INDEX_RETURNS_CEILING) ? super.ceilingIndex(key) : super.higherIndex(key);
    }

    /// {@inheritDoc}
    @Override
    public int offsetIndex(final K key, final int offset) {
        if (has(OFFSET_INDEX_ZERO_RETURNS_CEILING) && offset == 0 && super.indexOfKey(key) < 0) {
            final int ceiling = super.ceilingIndex(key);
            return ceiling < size() ? ceiling : -1;
        }
        return super.offsetIndex(key, offset);
    }

    /// {@inheritDoc}
    @Override
    public Map.@Nullable Entry<K, V> offsetEntry(final K key, final int offset) {
        return has(OFFSET_ENTRY_IGNORES_OFFSET) ? ceilingEntry(key) : super.offsetEntry(key, offset);
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> subSeries(final int fromIndex, final int toIndex) {
        if (has(SUB_SERIES_TO_INCLUSIVE) && toIndex < size()) {
            return super.subSeries(fromIndex, toIndex + 1);
        }
        return super.subSeries(fromIndex, toIndex);
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> subMap(final K fromKey, final boolean fromInclusive, final K toKey,
                               final boolean toInclusive) {
        return super.subMap(fromKey, fromInclusive || has(SUB_MAP_FROM_ALWAYS_INCLUSIVE), toKey, toInclusive);
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> subMap(final K fromKey, final K toKey) {
        return has(SUB_MAP_TWO_ARG_TO_INCLUSIVE) ? super.subMap(fromKey, true, toKey, true)
                : super.subMap(fromKey, toKey);
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> headMap(final K toKey, final boolean inclusive) {
        return super.headMap(toKey, has(HEAD_MAP_INVERTS_INCLUSIVE) != inclusive);
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> headMap(final K toKey) {
        return has(HEAD_MAP_ONE_ARG_INCLUSIVE) ? super.headMap(toKey, true) : super.headMap(toKey);
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> tailMap(final K fromKey, final boolean inclusive) {
        return super.tailMap(fromKey, has(TAIL_MAP_INVERTS_INCLUSIVE) != inclusive);
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> tailMap(final K fromKey) {
        return has(TAIL_MAP_ONE_ARG_EXCLUSIVE) ? super.tailMap(fromKey, false) : super.tailMap(fromKey);
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> descendingMap() {
        return has(DESCENDING_MAP_ASCENDING) ? super.subSeries(0, size()) : super.descendingMap();
    }

    /// {@inheritDoc}
    @Override
    public Series<K, V> reversed() {
        return has(REVERSED_ASCENDING) ? super.subSeries(0, size()) : super.reversed();
    }

    /// {@inheritDoc}
    @Override
    public @Nullable V putIfAbsent(final K key, final V value) {
        if (has(PUT_IF_ABSENT_ACCEPTS_NULL_VALUE) && value == null && key != null && containsKey(key)) {
            return get(key);
        }
        return super.putIfAbsent(key, value);
    }

    /// {@inheritDoc}
    @Override
    public @Nullable V get(final Object key) {
        if (has(GET_NULL_KEY_UNNAMED) && key == null) {
            throw new NullPointerException();
        }
        return super.get(key);
    }
}
