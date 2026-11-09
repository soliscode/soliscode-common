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

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.soliscode.common.collection.list.AbstractSortedList;
import com.soliscode.common.collection.list.SortedList;
import com.soliscode.common.collection.view.Views;

/// This class provides a skeletal implementation of the [Series] interface to minimize the effort required to implement
/// this interface backed by a "random access" sorted data store.
///
/// The programmer should generally provide a void (no argument) and collection constructor, as per the recommendation
/// in the {@link java.util.Collection} interface specification.
///
/// @param <K> The type of the key
/// @param <V> The type of the values
/// @author evanbergstrom
/// @since 1.0
public abstract class AbstractSeries<K, V>
        extends AbstractSortedList<Series.Point<K,V>>
        implements Series<K, V> {

    private final Comparator<? super K> keyComparator;

    /// Creates a series whose points are ordered by the natural ordering of their keys, which must implement
    /// [Comparable].
    protected AbstractSeries() {
        this(naturalKeyOrder());
    }

    /// Creates a series whose points are ordered by their keys, using the given comparator.
    ///
    /// @param keyComparatorArg the comparator that orders the keys
    protected AbstractSeries(final Comparator<? super K> keyComparatorArg) {
        super(pointComparator(keyComparatorArg));
        this.keyComparator = keyComparatorArg;
    }

    private static <K> Comparator<K> naturalKeyOrder() {
        return (o1, o2) -> {
            @SuppressWarnings("unchecked")
            Comparable<K> c1 = (Comparable<K>)o1;
            return c1.compareTo(o2);
        };
    }

    private static <K> Comparator<Series.Point<K,?>> pointComparator(
            final Comparator<? super K> keyComp) {
        return (p1, p2) -> keyComp.compare(p1.getKey(), p2.getKey());
    }

    /**
     * Add a point to the series. This will add the new point in the series while maintaining the sorted order of the
     * points by their coordinate. If the point is added to the end of the series (i.e. the {@code coordinate} argument
     * is higher than the coordinate for the last point in the series) it will add the point in \( O(1) \)
     * (constant-time.) if the point is not at the end of the series, this method perform a binary search to find the
     * insertion location, so will it will run in \( O(log(N)) \) time.
     *
     * @param key the key for the new point.
     * @param value the value for the new point.
     * @return {@code true}
     * @throws NullPointerException if the {@code key} or {@code value} arguments are null.
     */
    @Override
    public boolean add(final K key, final V value) {
        return add(new Point(key, value));
    }

    @Override
    public SortedList<K> keys() {
        return Views.mappedSortedList(this, Series.Point::getKey);
    }

    @Override
    public List<V> values() {
        return Views.mappedList(this, Series.Point::getValue);
    }

    @Override
    public Comparator<? super K> keyComparator() {
        return keyComparator;
    }

    /// A single point in a series. Each point is defined by its coordinate in the series and it's value.
    public class Point implements Series.Point<K, V> {

        private K key;
        private V value;

        /// Fields constructor.
        /// @param keyArg  The key for the point.
        /// @param valueArg The value for the point.
        /// @throws NullPointerException if the `coordinate` or `value` arguments are null.
        public Point(final K keyArg, final V valueArg) {
            this.key = Objects.requireNonNull(keyArg);
            this.value = Objects.requireNonNull(valueArg);
        }

        /// Copy constructor.
        /// @param point  The point to copy the key and the value from.
        /// @throws NullPointerException if the `coordinate` or `value` arguments are null.
        public Point(final Series.Point<K,V> point) {
            this.key = point.getKey();
            this.value = point.getValue();
        }

        /// Returns a new point with the same coordinate as this one but with a new value.
        /// @param newValue The value for the new point.
        /// @return the new point.
        public Point withValue(final V newValue) {
            return new Point(key, newValue);
        }

        // ---------------------------------
        // Methods from Object interface
        // ---------------------------------

        /// Creates a hash code based upon the coordinate and value.
        /// @return the cash code for the point.
        @Override
        public int hashCode() {
            return Objects.hash(key, value);
        }

        /// Compares this point to another object for equality. It will be equal to the other object if the
        /// object is also an instance of `Series.Point` and the key and value are equal.
        ///
        /// @param obj the object to compare for equality.
        /// @return `true` if the objects are equal, `false` if they are not.
        @Override
        public boolean equals(final Object obj) {
            if (this == obj) {
                return true;
            } else if (obj instanceof Series.Point<?,?> other) {
                return Objects.equals(key, other.getKey()) && Objects.equals(value, other.getValue());
            } else {
                return false;
            }
        }

        /// Compares two objects based on their coordinate in the series for ordering purposes.
        ///
        /// @param other the other point to compare to.
        /// @return 1 of this object has  a higher coordinate than the other, 0 if the coordinate are the same, and
        ///         -1 if this object has a lower coordinate than the other.
        /// @throws NullPointerException if the `other` argument is null.
        @Override
        public int compareTo(final Series.Point<K,V> other) {
            return keyComparator().compare(key, other.getKey());
        }

        /// Gets the date for this date point.
        ///
        /// @return the date
        @Override
        public K getKey() {
            return key;
        }

        /// Gets the value for this date point.
        /// @return the value
        @Override
        public V getValue() {
            return value;
        }
    }

    /// Creates a point with the given key and value, of the point type this series stores.
    ///
    /// @param key the key of the point
    /// @param value the value of the point
    /// @return a new point
    public Series.Point<K,V> newPoint(final K key, final V value) {
        return new Point(key, value);
    }

    /// Returns the given point as the point type this series stores: the point itself if it is already of that type,
    /// otherwise a new point with the same key and value.
    ///
    /// @param p the point to convert
    /// @return a point of the type this series stores
    protected Series.Point<K,V> asPoint(final Series.Point<K,V> p) {
        if (p instanceof Point pt) {
            return pt;
        }
        return new Point(p.getKey(), p.getValue());
    }

    @Override
    public Series<K, V> subSeries(final int fromIndex, final int toIndex) {
        return new SubSeriesView<>(this, fromIndex, toIndex);
    }

    private static final class SubSeriesView<K, V> extends AbstractListSeries<K, V> {
        SubSeriesView(final Series<K, V> base, final int fromIndex, final int toIndex) {
            super(base.subList(fromIndex, toIndex), base.keyComparator());
        }
    }
}
