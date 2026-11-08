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

package com.soliscode.common.collection.list;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

import com.soliscode.common.core.util.Preconditions;

/// Utility class for operations on lists.
///
/// @author evanbergstrom
/// @since 1.0.0
public final class ListOps {

    private ListOps() {
    }

    /// Generates a list containing a specified number of objects created using the provided supplier.
    ///
    /// @param <E> the type of element for the list.
    /// @param size the size of the resulting list.
    /// @param supplier the supplier to use to create the elements.
    /// @return the newly created list.
    public static <E> List<E> generate(final int size, final Supplier<E> supplier) {
        List<E> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(supplier.get());
        }
        return list;
    }

    /// Searches the list for the key by binary search, in the manner of [java.util.Collections#binarySearch].
    /// The list must be sorted by the natural ordering of its elements.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param key the key to search for
    /// @return the index of the key, if it is in the list; otherwise `-(insertion point) - 1`, where the insertion
    ///         point is the index at which the key would be inserted
    /// @throws NullPointerException if the key is null
    public static <E extends Comparable<? super E>> int binarySearch(final List<E> list, final E key) {
        return binarySearch(list, key, Comparator.naturalOrder());
    }

    /// Searches the list for the key by binary search, in the manner of [java.util.Collections#binarySearch].
    /// The list must be sorted by the comparator.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param key the key to search for
    /// @param c the comparator by which the list is sorted
    /// @return the index of the key, if it is in the list; otherwise `-(insertion point) - 1`, where the insertion
    ///         point is the index at which the key would be inserted
    /// @throws NullPointerException if the key is null
    public static <E> int binarySearch(final List<E> list, final E key, final Comparator<? super E> c) {
        return binarySearch(list, key, c, 0, list.size());
    }

    /// Searches part of the list for the key by binary search, in the manner of
    /// [java.util.Collections#binarySearch]. The list must be sorted by the natural ordering of its elements.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param key the key to search for
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the key, if it is in the list; otherwise `-(insertion point) - 1`, where the insertion
    ///         point is the index at which the key would be inserted
    /// @throws NullPointerException if the key is null
    public static <E extends Comparable<? super E>> int binarySearch(final List<E> list, final E key,
                                                                     final int fromIndex, final int toIndex) {
        return binarySearch(list, key, Comparator.naturalOrder(), fromIndex, toIndex);
    }

    /// Searches part of the list for the key by binary search, in the manner of
    /// [java.util.Collections#binarySearch]. The list must be sorted by the comparator.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param key the key to search for
    /// @param c the comparator by which the list is sorted
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the key, if it is in the list; otherwise `-(insertion point) - 1`, where the insertion
    ///         point is the index at which the key would be inserted
    /// @throws NullPointerException if the key is null
    public static <E> int binarySearch(final List<E> list, final E key, final Comparator<? super E> c,
            final int fromIndex, final int toIndex) {
        Preconditions.notNull(key);
        int low = fromIndex;
        int high = toIndex - 1;

        while (low <= high) {
            int mid = (low + high) >>> 1;
            int cmp = c.compare(list.get(mid), key);

            if (cmp < 0) {
                low = mid + 1;
            } else if (cmp > 0) {
                high = mid - 1;
            } else {
                return mid;
            }
        }
        return -(low + 1);
    }

    /// Returns the index of the greatest element strictly less than the value, found by binary search.
    /// The list must be sorted by the natural ordering of its elements.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @return the index of the greatest element strictly less than `e`, or `-1` if there is no such element
    public static <E extends Comparable<? super E>>
        int binaryLowerIndexSearch(final List<E> list, final E e) {
            return binaryLowerIndexSearch(list, e, Comparator.naturalOrder());
    }
    /// Returns the index of the greatest element strictly less than the value, found by binary search.
    /// The list must be sorted by the comparator.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param c the comparator by which the list is sorted
    /// @return the index of the greatest element strictly less than `e`, or `-1` if there is no such element
    public static <E> int binaryLowerIndexSearch(final List<E> list, final E e, final Comparator<? super E> c) {
        return binaryLowerIndexSearch(list, e, c, 0, list.size());
    }

    /// Returns the index of the greatest element strictly less than the value, found by binary search.
    /// The list must be sorted by the natural ordering of its elements.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the greatest element strictly less than `e`, or `-1` if there is no such element
    public static <E extends Comparable<? super E>>
        int binaryLowerIndexSearch(final List<E> list, final E e, final int fromIndex, final int toIndex) {
            return binaryLowerIndexSearch(list, e, Comparator.naturalOrder(), fromIndex, toIndex);
    }

    /// Returns the index of the greatest element strictly less than the value, found by binary search.
    /// The list must be sorted by the comparator.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param c the comparator by which the list is sorted
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the greatest element strictly less than `e`, or `-1` if there is no such element
    public static <E> int binaryLowerIndexSearch(final List<E> list, final E e, final Comparator<? super E> c,
                                          final int fromIndex, final int toIndex) {
        int i = binarySearch(list, e, c, fromIndex, toIndex);
        if (i > 0) {
            // insure we find the first instance of the value in the list.
            while (i - 1 >= 0 && list.get(i - 1).equals(e)) {
                i = i - 1;
            }
        } else {
            i = -i;
        }
        return i - 1;
    }

    /// Returns the index of the least element strictly greater than the value, found by binary search.
    /// The list must be sorted by the natural ordering of its elements.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @return the index of the least element strictly greater than `e`, or the size of the list if there is no such
    ///         element
    public static <E extends Comparable<? super E>>
    int binaryHigherIndexSearch(final List<E> list, final E e) {
        return binaryHigherIndexSearch(list, e, Comparator.naturalOrder());
    }
    /// Returns the index of the least element strictly greater than the value, found by binary search.
    /// The list must be sorted by the comparator.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param c the comparator by which the list is sorted
    /// @return the index of the least element strictly greater than `e`, or the size of the list if there is no such
    ///         element
    public static <E> int binaryHigherIndexSearch(final List<E> list, final E e, final Comparator<? super E> c) {
        return binaryHigherIndexSearch(list, e, c, 0, list.size());
    }

    /// Returns the index of the least element strictly greater than the value, found by binary search.
    /// The list must be sorted by the natural ordering of its elements.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the least element strictly greater than `e`, or the size of the list if there is no such
    ///         element
    public static <E extends Comparable<? super E>>
    int binaryHigherIndexSearch(final List<E> list, final E e, final int fromIndex, final int toIndex) {
        return binaryHigherIndexSearch(list, e, Comparator.naturalOrder(), fromIndex, toIndex);
    }

    /// Returns the index of the least element strictly greater than the value, found by binary search.
    /// The list must be sorted by the comparator.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param c the comparator by which the list is sorted
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the least element strictly greater than `e`, or the size of the list if there is no such
    ///         element
    public static <E> int binaryHigherIndexSearch(final List<E> list, final E e, final Comparator<? super E> c,
                                                  final int fromIndex, final int toIndex) {
        int i = binarySearch(list, e, c, fromIndex, toIndex);
        if (i > 0) {
            // insure we find the last instance of the value in the list.
            while (i + 1 < list.size() && list.get(i + 1).equals(e)) {
                i = i + 1;
            }
            return i + 1;
        } else {
            return -i;
        }
    }

    /// Returns the index of the greatest element less than or equal to the value, found by binary search.
    /// The list must be sorted by the natural ordering of its elements.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @return the index of the greatest element less than or equal to `e`, or `-1` if there is no such element
    public static <E extends Comparable<? super E>>
    int binaryFloorIndexSearch(final List<E> list, final E e) {
        return binaryFloorIndexSearch(list, e, Comparator.naturalOrder());
    }
    /// Returns the index of the greatest element less than or equal to the value, found by binary search.
    /// The list must be sorted by the comparator.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param c the comparator by which the list is sorted
    /// @return the index of the greatest element less than or equal to `e`, or `-1` if there is no such element
    public static <E> int binaryFloorIndexSearch(final List<E> list, final E e, final Comparator<? super E> c) {
        return binaryFloorIndexSearch(list, e, c, 0, list.size());
    }

    /// Returns the index of the greatest element less than or equal to the value, found by binary search.
    /// The list must be sorted by the natural ordering of its elements.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the greatest element less than or equal to `e`, or `-1` if there is no such element
    public static <E extends Comparable<? super E>>
    int binaryFloorIndexSearch(final List<E> list, final E e, final int fromIndex, final int toIndex) {
        return binaryFloorIndexSearch(list, e, Comparator.naturalOrder(), fromIndex, toIndex);
    }

    /// Returns the index of the greatest element less than or equal to the value, found by binary search.
    /// The list must be sorted by the comparator.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param c the comparator by which the list is sorted
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the greatest element less than or equal to `e`, or `-1` if there is no such element
    public static <E> int binaryFloorIndexSearch(final List<E> list, final E e, final Comparator<? super E> c,
                                                 final int fromIndex, final int toIndex) {
        int i = binarySearch(list, e, c, fromIndex, toIndex);
        if (i > 0) {
            // insure we find the first instance of the value in the list.
            while (i - 1 >= 0 && list.get(i - 1).equals(e)) {
                i = i - 1;
            }
        } else {
            i = -i - 1;
        }
        return i;
    }

    /// Returns the index of the least element greater than or equal to the value, found by binary search.
    /// The list must be sorted by the natural ordering of its elements.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @return the index of the least element greater than or equal to `e`, or the size of the list if there is no such
    ///         element
    public static <E extends Comparable<? super E>>
    int binaryCeilingIndexSearch(final List<E> list, final E e) {
        return binaryCeilingIndexSearch(list, e, Comparator.naturalOrder());
    }
    /// Returns the index of the least element greater than or equal to the value, found by binary search.
    /// The list must be sorted by the comparator.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param c the comparator by which the list is sorted
    /// @return the index of the least element greater than or equal to `e`, or the size of the list if there is no such
    ///         element
    public static <E> int binaryCeilingIndexSearch(final List<E> list, final E e, final Comparator<? super E> c) {
        return binaryCeilingIndexSearch(list, e, c, 0, list.size());
    }

    /// Returns the index of the least element greater than or equal to the value, found by binary search.
    /// The list must be sorted by the natural ordering of its elements.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the least element greater than or equal to `e`, or the size of the list if there is no such
    ///         element
    public static <E extends Comparable<? super E>>
    int binaryCeilingIndexSearch(final List<E> list, final E e, final int fromIndex, final int toIndex) {
        return binaryCeilingIndexSearch(list, e, Comparator.naturalOrder(), fromIndex, toIndex);
    }

    /// Returns the index of the least element greater than or equal to the value, found by binary search.
    /// The list must be sorted by the comparator.
    /// Only the range from `fromIndex` (inclusive) to `toIndex` (exclusive) is searched.
    ///
    /// @param <E> the type of the elements
    /// @param list the sorted list to search
    /// @param e the value to search for
    /// @param c the comparator by which the list is sorted
    /// @param fromIndex the index of the first element (inclusive) to search
    /// @param toIndex the index of the last element (exclusive) to search
    /// @return the index of the least element greater than or equal to `e`, or the size of the list if there is no such
    ///         element
    public static <E> int binaryCeilingIndexSearch(final List<E> list, final E e, final Comparator<? super E> c,
                                                   final int fromIndex, final int toIndex) {
        int i = binarySearch(list, e, c, fromIndex, toIndex);
        if (i > 0) {
            // insure we find the last instance of the value in the list.
            while (i + 1 < list.size() && list.get(i + 1).equals(e)) {
                i = i + 1;
            }
        } else {
            i = -i;
        }
        return i;
    }

    /// Adjusts the index based upon if it is included in the range. Most operations that take a range as a pair of
    /// indices include the starting (or `from`) index and exclude the ending (or `to`) index. This operation takes
    /// either the starting or ending index and adjusts it based upon it's inclusion so that it can be used with
    /// other operations that use the standard range semantics.
    /// @param index the index to adjust.
    /// @param inclusive 'true' if the index is included in the range, false if it is not.
    /// @throws IllegalArgumentException if the index is less than zero.
    /// @return The index adjusted for the inclusion specification.
    public static int adjustIndexInclusion(final int index, final boolean inclusive) {
        if (index < 0) {
            throw new IllegalArgumentException();
        }
        return index + (inclusive ? 0 : 1);
    }
}
