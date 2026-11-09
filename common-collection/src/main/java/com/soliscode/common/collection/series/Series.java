/*
 * Copyright 2024 Evan Bergstrom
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

import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.list.SortedList;

/// A collection of ordered keys with associated values. The list will be maintained in sorted order based on the
/// keys as new points are added. When retrieving values by the key, the series will return the value
/// for the point with the key requested if it exists, or the value from the point with the greatest key less than the
/// key requested. The series will not return values for points with keys less than the point with the least key in the
/// series.
///
/// @implSpec
/// The default method implementations provided by this interface will be efficient if the time complexity of the
/// [List::get(int)] method is _constant time_. If it is not, then more efficient implementations of these methods
/// should be provided by the implementing class.
///
/// @param <K> The type of the key
/// @param <V> The type of the values
/// @author evanbergstrom
/// @since 1.0.0
public interface Series<K, V>
        extends SortedList<Series.Point<K,V>> {

    /// Returns the value at the point for the specified key in the series.
    ///
    /// If this series permits null values, then a return value of `null` does not _necessarily_ indicate that the
    /// series contains no point for the key; it's also possible that the point for the key contains a `null` value.
    /// The [containsKey][#containsKey] operation may be used to distinguish these two cases.
    ///
    /// If the series does not contain a point with the specified key, it will return the value for the point with the
    /// greatest key less than the specified key. If the specified key is less than the point with the least key in the
    /// series, or the series does not contain any points, it will return `null`.
    ///
    /// @param key the key whose associated value is to be returned
    /// @return the value a the point for the specified key, or `null` if this series contains no point for the key
    /// @throws ClassCastException if the key is of an inappropriate type for this series
    /// @throws NullPointerException if the specified key is null and this series does not permit points with null keys.
    default @Nullable V get(final K key) {
        final Series.Point<K, V> point = floorPoint(key);
        return point == null ? null : point.getValue();
    }

    /// Returns the key for the point at the specified position in this series.
    ///
    /// @param index index of the point to return to return the key for.
    /// @return the key for the point at the specified position in this series
    /// @throws IndexOutOfBoundsException if the index is out of range (`index < 0 || index >= size()`)
    default K getKey(final int index) {
        return get(index).getKey();
    }

    /// Returns the value for the point at the specified position in this series.
    ///
    /// @param index index of the point to return the value for.
    /// @return the value for the point at the specified position in this series
    /// @throws IndexOutOfBoundsException if the index is out of range (`index < 0 || index >= size()`)
    default V getValue(final int index) {
        return get(index).getValue();
    }

    /// Returns the index of the point in this series with the specified key, or -1 if this series does not contain any
    /// point with the key.
    ///
    /// @param key the key to search for
    /// @return the index of the point in this series with the specified key, or -1 if this series does not contain any
    ///         point with the key.
    /// @throws NullPointerException if the specified key is `null`.
    int indexOfKey(final K key);

    /// Adds a point to the series with the specified key and value. The point will be inserted into the series at a
    /// position that maintains the sorted order of the points based upon their keys. If a point already exists with the
    /// specified key, it will be replaced with a point with the new value.
    /// @param key The key for the new point to be added into the series.
    /// @param value The value for the new point to be added into the series.
    /// @return `true` if the previous value was replaced, or `false` otherwise.
    /// @throws ClassCastException if the either of the key or the value is of an inappropriate type for this series.
    /// @throws NullPointerException if the value of the `key` parameter is `null`.
    boolean  add(final K key, final V value);

    /// Removes the point from the series with the specified key, If this series does not contain a point with the key,
    /// it is unchanged.  Returns the value for the point with the corresponding key if it exists. Returns `null` if no
    /// point exists with the corresponding key.
    ///
    /// @param key the key to be removed from this list, if present
    /// @return the value corresponding to the key if it exists, `null` if it does not.
    /// @throws NullPointerException if the specified key is null and this series does not permit null elements
    default @Nullable V removeKey(final K key) {
        int i = indexOfKey(key);
        if (i >= 0) {
            V v = get(key);
            remove(i);
            return v;
        }
        return null;
    }

    /// Removes from this series all of points for the keys that are contained in the specified collection.
    ///
    /// @param keys collection containing keys for the points to be removed from this series.
    /// @return `true` if this series changed as a result of the call
    /// @throws NullPointerException if any of the keys in the specified collection are `null`.
    default boolean removeKeys(final Collection<K> keys) {
        Objects.requireNonNull(keys);
        if (keys.isEmpty()) {
            return false;
        }
        boolean modified = false;
        Iterator<Point<K,V>> it = iterator();
        while (it.hasNext()) {
            if (keys.contains(it.next().getKey())) {
                it.remove();
                modified = true;
            }
        }
        return modified;
    }

    /**
     * Retains only the points in this series that have keys that are contained in the specified collection.
     *
     * @param keys collection containing keys for the points to be retained in this series.
     * @return {@code true} if this list changed as a result of the call
     * @throws NullPointerException if this collection contains a null key and the specified series does not
     *         permit null keys or if the specified collection is null
     */
    default boolean retainKeys(final Collection<K> keys) {
        Objects.requireNonNull(keys);
        if (keys.isEmpty()) {
            clear();
            return true;
        }
        boolean modified = false;
        Iterator<Point<K,V>> it = iterator();
        while (it.hasNext()) {
            if (!keys.contains(it.next().getKey())) {
                it.remove();
                modified = true;
            }
        }
        return modified;
    }

    /// Returns `true` if this series contains the specified key.
    ///
    /// @param key the key whose presence in this series is to be tested
    /// @return `true` if this series contains the specified key
    /// @throws NullPointerException if the specified key is null and this series does not permit null keys.
    default boolean containsKey(final K key) {
        return indexOfKey(key) >= 0;
    }

    /// Returns the value for the point with the greatest key strictly less than the given key, or
    /// 'null' if there is no such point.
    ///
    /// @param key the key
    /// @return value for the point with the greatest key less than 'key' or 'null' if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    default Series.@Nullable Point<K, V> lowerPoint(final K key) {
        int i = lowerKeyIndex(key);
        if (i < 0) {
            return null;
        }
        return get(i);
    }

    /// Returns the greatest key strictly less than the given key, or 'null' if there is no such key.
    ///
    /// @param key the key
    /// @return the greatest key less than 'key' or 'null' if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    default @Nullable K lowerKey(final K key) {
        int i = lowerKeyIndex(key);
        if (i < 0) {
            return null;
        }
        return get(i).getKey();
     }

    /// Returns the index associated with the greatest key strictly less than the given key, or
    /// -1 if there is no such key.
    ///
    /// @param key the key
    /// @return index of the greatest key less than 'key' or -1 if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    int lowerKeyIndex(K key);

    /// Returns the value associated with the least key strictly greater than the given key, or
    /// 'null' if there is no such key.
    ///
    /// @param key the key
    /// @return value with the least key greater than 'key' or 'null' if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    default Series.@Nullable Point<K,V> higherPoint(final K key) {
        int i = higherKeyIndex(key);
        if (i < 0) {
            return null;
        }
        return get(i);
    }

    /// Returns the least key strictly greater than the given key, or 'null' if there is no such key.
    ///
    /// @param key the key
    /// @return the least key greater than 'key' or 'null' if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    default @Nullable K higherKey(final K key) {
        int i = higherKeyIndex(key);
        if (i < 0) {
            return null;
        }
        return get(i).getKey();
    }

    /// Returns the index associated with the least key strictly greater than the given key, or
    /// -1 if there is no such key.
    ///
    /// @param key the key
    /// @return index of the least key greater than 'key' or -1 if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    int higherKeyIndex(final K key);

    /// Returns the value associated with the greatest key that is less than or equal the given key, or
    /// 'null' if there is no such key.
    ///
    /// @param key the key
    /// @return value with the greatest key less than or equal to 'key' or 'null' if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    default Series.@Nullable Point<K,V> floorPoint(final K key) {
        int i = floorKeyIndex(key);
        if (i < 0) {
            return null;
        }
        return get(i);
    }

    /// Returns the greatest key less than or equal to the given key, or 'null' if there is no such key.
    ///
    /// @param key the key
    /// @return the greatest key less than or equal to 'key' or 'null' if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    default @Nullable K floorKey(final K key) {
        int i = floorKeyIndex(key);
        if (i < 0) {
            return null;
        }
        return get(i).getKey();
    }

    /// Returns the index associated with the greatest key less than or equal to the given key, or
    /// -1 if there is no such key.
    ///
    /// @param key the key
    /// @return index of the greatest key less than or equal to 'key' or -1 if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    int floorKeyIndex(final K key);

    /// Returns the value associated with the least key that is greater than or equal the given key, or
    /// 'null' if there is no such key.
    ///
    /// @param key the key
    /// @return value with the least key greater than or equal to 'key' or 'null' if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    default Series.@Nullable Point<K,V> ceilingPoint(final K key) {
        int i = ceilingKeyIndex(key);
        if (i < 0) {
            return null;
        }
        return get(i);
    }

    /// Returns the least key greater than or equal to the given key, or 'null' if there is no such key.
    ///
    /// @param key the key
    /// @return the least key greater than or equal to 'key' or 'null' if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    default @Nullable K ceilingKey(final K key) {
        int i = ceilingKeyIndex(key);
        if (i < 0) {
            return null;
        }
        return get(i).getKey();
    }

    /// Returns the index associated with the least key greater than or equal to the given key, or
    /// -1 if there is no such key.
    ///
    /// @param key the key
    /// @return index of the least key greater than or equal to 'key' or -1 if there is no such key
    /// @throws ClassCastException if the specified key cannot be compared with the keys currently in the map
    /// @throws NullPointerException if the specified key is null.
    int ceilingKeyIndex(K key);

    /// Returns a view of the portion of this series consisting of points with points between the specified `fromIndex`,
    /// inclusive, and `toIndex`, exclusive.  (If `fromIndex` and `toIndex` are equal, the returned series is empty).
    /// The returned series is a view backed by this series, so changes in the returned series view are reflected in
    /// this series, and vice-versa. The returned series supports all of the optional list operations supported
    /// by this series.
    ///
    /// @param fromIndex the index of the first point to be included in the subSeries
    /// @param toIndex the index of the point to be excluded from the subSeries.
    /// @return a view of the specified range within this series
    /// @throws IllegalArgumentException if either the fromIndex or toIndex is not in the valid range for the series.
    Series<K, V> subSeries(int fromIndex, int toIndex);

    /// Returns a view of the portion of this series consisting of points with keys between the specified `fromKey`,
    /// inclusive, and `toKey`, exclusive.  (If `fromKey` and `toKey` are equal, the returned series is empty).
    /// The returned series is a view backed by this series, so changes in the returned series view are reflected in
    /// this series, and vice-versa. The returned series supports all of the optional list operations supported
    /// by this series. The view holds only this series' own points: if `fromKey` is not in this series, the view
    /// starts with the first point after it.
    ///
    /// The subSeries will return the value of the point with the greatest key _in the subSeries_ when the [Series#get]
    /// method is called. It will not honor any of points with greater or lesser keys in this series: for a key before
    /// the view's first point it returns `null`. Because of this, the subSeries should only be used to find values
    /// for keys from its first point up to toKey (exclusive).
    ///
    /// @param fromKey least key (inclusive) to be included in the subSeries
    /// @param toKey greatest key (exclusive) to be included in the subSeries.
    /// @return a view of the specified range within this series
    /// @throws NullPointerException if either of the keys is `null`.
    /// @throws IllegalArgumentException if the toKey is less than the fromKey.
    default Series<K, V> subSeries(final K fromKey, final K toKey) {
        return subSeries(fromKey, true, toKey, false);
    }

    /// Returns a view of the portion of this series consisting of points with keys between the specified `fromKey`and
    /// `toKey`. If the fromKey and toKey are included in the series is specified by the `fromInclusive` and
    /// `toInclusive` parameters. (If `fromKey` and `toKey` are equal, the returned series holds the point for that key
    /// if both are inclusive and this series has one, and is empty otherwise, as [java.util.NavigableMap#subMap] is).
    /// The returned series is a view backed by this series, so changes in the returned series view are reflected in
    /// this series, and vice-versa. The returned series supports all of the optional list operations supported
    /// by this series. The view holds only this series' own points: if `fromKey` is not in this series, the view
    /// starts with the first point after it.
    ///
    /// The subSeries will return the value of the point with the greatest key _in the subSeries_ when the [Series#get]
    /// method is called. It will not honor any of points with greater or lesser keys in this series: for a key before
    /// the view's first point it returns `null`. Because of this, the subSeries should only be used to find values
    /// for keys from its first point up to toKey (inclusive or exclusive, as `toInclusive` says).
    ///
    /// @param fromKey least key to be included in the subSeries
    /// @param fromInclusive `true` is the subSeries includes the point for `fromKey`, false if it does not.
    /// @param toKey greatest key to be included in the subSeries.
    /// @param toInclusive `true` is the subSeries includes the point for `toKey`, false if it does not.
    /// @return a view of the specified range within this series
    /// @throws NullPointerException if either of the keys is `null`.
    /// @throws IllegalArgumentException if the toKey is less than the fromKey.
    default Series<K, V> subSeries(final K fromKey, final boolean fromInclusive,
                                            final K toKey, final boolean toInclusive) {
        Objects.requireNonNull(fromKey, "fromKey");
        Objects.requireNonNull(toKey, "toKey");
        if (keyComparator().compare(fromKey, toKey) > 0) {
            throw new IllegalArgumentException("toKey " + toKey + " is less than fromKey " + fromKey);
        }
        final int fromIndex = startIndex(fromKey, fromInclusive);
        final int toIndex = endIndex(toKey, toInclusive);
        // Equal keys, both exclusive and present, give an end one before the start: an empty view.
        return subSeries(fromIndex, Math.max(fromIndex, toIndex));
    }

    /// Returns a view of the portion of this series consisting of points with keys greater than `fromKey` inclusively.
    /// The returned series is a view backed by this series, so changes in the returned series view are reflected in
    /// this series, and vice-versa. The returned series supports all of the optional list operations supported
    /// by this series. The view holds only this series' own points: if `fromKey` is not in this series, the view
    /// starts with the first point after it, and its [Series#get] returns `null` for a key before that point.
    ///
    /// @param fromKey least key (inclusive) to be included in the subSeries
    /// @return a view of the specified range within this series
    /// @throws NullPointerException if the fromKey is `null`.
    default Series<K, V> headSeries(final K fromKey) {
        return headSeries(fromKey, true);
    }

    /// Returns a view of the portion of this series consisting of points with keys greater than `fromKey`. If the
    /// fromKey is included in the series is specified by the `inclusive` parameter.
    /// The returned series is a view backed by this series, so changes in the returned series view are reflected in
    /// this series, and vice-versa. The returned series supports all of the optional list operations supported
    /// by this series. The view holds only this series' own points: if `fromKey` is not in this series, the view
    /// starts with the first point after it, and its [Series#get] returns `null` for a key before that point.
    ///
    /// @param fromKey least key to be included in the subSeries
    /// @param inclusive `true` is the subSeries includes the point for `fromKey`, false if it does not.
    /// @return a view of the specified range within this series
    /// @throws NullPointerException if the fromKey is `null`.
    default Series<K, V> headSeries(final K fromKey, final boolean inclusive) {
        Objects.requireNonNull(fromKey, "fromKey");
        return subSeries(startIndex(fromKey, inclusive), size());
    }

    /// Returns a view of the portion of this series consisting of points with keys less than than `toKey` exclusively.
    /// The returned series is a view backed by this series, so changes in the returned series view are reflected in
    /// this series, and vice-versa. The returned series supports all of the optional list operations supported
    /// by this series.
    ///
    /// The subSeries will return the value of the point with the greatest key _in the subSeries_ when the [Series#get]
    /// method is called. It will not honor any of points with greater keys in this series. Because of this, the
    /// subSeries should only be used to find values for points with points less than  the toKey (exclusive).
    ///
    /// @param toKey greatest key (exclusive) to be included in the subSeries
    /// @return a view of the specified range within this series
    /// @throws NullPointerException if the toKey is `null`.
    default Series<K, V> tailSeries(final K toKey) {
        return tailSeries(toKey, false);
    }

    /// Returns a view of the portion of this series consisting of points with keys less than than `toKey`. If the
    /// `toKey` is included in the series is specified by the `inclusive` parameter.
    /// The returned series is a view backed by this series, so changes in the returned series view are reflected in
    /// this series, and vice-versa. The returned series supports all of the optional list operations supported
    /// by this series.
    ///
    /// The subSeries will return the value of the point with the greatest key _in the subSeries_ when the [Series#get]
    /// method is called. It will not honor any of points with greater keys in this series. Because of this, the
    /// subSeries should only be used to find values for points with points less than (or equal to, depending on the
    /// `inclusive` parameter) the toKey.
    ///
    /// @param toKey greatest key to be included in the subSeries
    /// @param inclusive `true` is the subSeries includes the point for `toKey`, false if it does not.
    /// @return a view of the specified range within this series
    /// @throws NullPointerException if the toKey is `null`.
    default Series<K, V> tailSeries(final K toKey, final boolean inclusive) {
        Objects.requireNonNull(toKey, "toKey");
        return subSeries(0, endIndex(toKey, inclusive));
    }

    /// Returns the index of the first point a key-range view starting at `fromKey` holds, or `size()` if it holds
    /// none: the ceiling of `fromKey` if it is inclusive, its higher key if not.
    ///
    /// @param fromKey the view's lower bound
    /// @param inclusive `true` if the view includes a point for `fromKey`
    /// @return the index of the view's first point in this series
    private int startIndex(final K fromKey, final boolean inclusive) {
        return orSize(inclusive ? ceilingKeyIndex(fromKey) : higherKeyIndex(fromKey));
    }

    /// Returns the index after the last point a key-range view ending at `toKey` holds: the higher key of `toKey` if
    /// it is inclusive, its ceiling if not, or `size()` if there is no such key.
    ///
    /// @param toKey the view's upper bound
    /// @param inclusive `true` if the view includes a point for `toKey`
    /// @return the index after the view's last point in this series
    private int endIndex(final K toKey, final boolean inclusive) {
        return orSize(inclusive ? higherKeyIndex(toKey) : ceilingKeyIndex(toKey));
    }

    /// Returns the index, or `size()` for a search that found no key: the searches give -1 by their Javadoc, and
    /// `size()` as built today (#26).
    ///
    /// @param index the result of a key-index search
    /// @return the index, or `size()` if the search found none
    private int orSize(final int index) {
        return index < 0 ? size() : index;
    }

    /// Returns a [List] view of the keys contained in this series. The list is backed by the series, so changes to the
    /// series are reflected in the list, and vice-versa.  If the series is modified while an iteration over the list is
    /// in progress (except through the iterators own `remove` operation), the results of the iteration are undefined.
    /// The list supports point removal, which removes the corresponding point from the series, via the
    /// `Iterator.remove`, `List.remove`, `removeAll`, `retainAll`, and `clear` operations.  It does not support the
    /// `add` or `addAll` operations.
    ///
    /// @return a list view of the keys contained in this map
    SortedList<K> keys();

    /// Returns a [List] view of the values contained in this series. The list is backed by the series, so changes to
    /// the series are reflected in the list, and vice-versa.  If the series is modified while an iteration over the
    /// list is in progress (except through the iterators own `remove` operation), the results of the iteration are
    /// undefined. The list supports point removal, which removes the corresponding point from the series, via the
    /// `Iterator.remove`, `List.remove`, `removeAll`, `retainAll`, and `clear` operations.  It does not support the
    /// `add` or `addAll` operations.
    ///
    /// @return a list view of the values contained in this map
    List<V> values();


    ///.Returns the comparator used to maintain the points in sorted order based upon their keys.
    /// @return the comparator used to compare the keys.
    Comparator<? super K> keyComparator();

    /// A single point in a series. Each point is defined by its key in the series and it's value.
    ///
    /// @param <K> the type for the key.
    /// @param <V> the type for the value.
    interface Point<K, V> extends Comparable<Point<K, V>> {

        /// Returns the key for this point.
        /// @return the key for this point
        K getKey();

        /// Returns the value for this point.
        /// @return the value for this point
        V getValue();
    }
}
