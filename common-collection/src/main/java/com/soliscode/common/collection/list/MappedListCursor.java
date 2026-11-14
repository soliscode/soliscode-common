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

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import com.soliscode.common.collection.Compare;
import com.soliscode.common.core.util.Preconditions;

/// Finds sublist based upon value ranges in an ordered list. This class is optimized for finding sequential sub-ranges
/// while walking a list. It will begin the search for the sub-range starting in the location of the most recently
/// returned sub-range. Walking the entire list by sub-ranges will be performed in linear time. It is used where the
/// ordering of the elements is based upon a subset the fields in the element (often one field) and the sublist
/// ranges are defined based upon that field subset.
///
/// @param <E>  the type of elements in the list
/// @param <T>  the type the elements are mapped to.
/// @author evanbergstrom
/// @since 1.0.0
public class MappedListCursor<E, T> {

    private final List<E> list;
    private final Function<E, T> mapper;
    private final Comparator<T> compare;
    private int fromIndex;
    private int toIndex;
    private List<E> subList;

    /// Creates a list cursor on a list with a starting index of 0 (zero).
    /// @param mapperArg  The mapping function to use.
    /// @param listArg    The underlying list.
    /// @param compareArg The comparator that defines the order of the mapped values.
    public MappedListCursor(final List<E> listArg, final Function<E, T> mapperArg, final Comparator<T> compareArg) {
        this(listArg, 0, mapperArg, compareArg);
        Preconditions.notNull(listArg, mapperArg);
    }

    /// Creates a list cursor on a list with a starting index.
    /// @param listArg       The underlying list.
    /// @param startIndex The starting index for the searches, clamped to the list (`0` to `size()`).
    /// @param mapperArg     the mapping function to use.
    /// @param compareArg The comparator that defines the order of the mapped values.
    public MappedListCursor(final List<E> listArg, final int startIndex, final Function<E, T> mapperArg,
            final Comparator<T> compareArg) {
        Preconditions.notNull(listArg, mapperArg, compareArg);
        this.list = listArg;
        this.mapper = mapperArg;
        this.compare = compareArg;
        this.fromIndex = startIndex;
        this.toIndex = startIndex;
        this.subList = Collections.emptyList();
    }

    /// Create a new instance of `ListCursor` with the starting index for searches set to the beginning of the list.
    ///
    /// @param <E>    the type of elements in this list
    /// @param <T>    the type of the object to map to.
    /// @param list   the underlying list.
    /// @param mapper the mapping function to use.
    /// @return an instance of `ListCursor` with searches starting at the first index.
    public static <E, T extends Comparable<T>> MappedListCursor<E, T> fromStart(final List<E> list,
            final Function<E, T> mapper) {
        return new MappedListCursor<>(list, 0, mapper, Compare.naturalOrder());
    }

    /// Create a new instance of `ListCursor` with the starting index for searches set to the start of the list. This
    /// version of the method allows the specification of a comparator object to use when creating a
    /// `MappedListCursor` on a type that does not implement the `Comparable` interface.
    ///
    /// @param <E>        the type of elements in this list
    /// @param <T>        the type of the object to map to.
    /// @param list       the underlying list.
    /// @param mapper     the mapping function to use.
    /// @param comparator the comparator to use for the object ordering.
    /// @return an instance of `ListCursor` with searches starting at the first index.
    public static <E, T> MappedListCursor<E, T> fromStart(final List<E> list,
            final Function<E, T> mapper, final Comparator<T> comparator) {
        return new MappedListCursor<>(list, 0, mapper, comparator);
    }

    /// Create a new instance of `ListCursor` with the starting index for searches set to the end of the list.
    ///
    /// @param <E>    the type of elements in this list
    /// @param <T>    the type of the object to map to.
    /// @param list   the underlying list.
    /// @param mapper the mapping function to use.
    /// @return an instance of `ListCursor` with searches starting at the last index.
    public static <E, T extends Comparable<T>> MappedListCursor<E, T> fromEnd(final List<E> list,
            final Function<E, T> mapper) {
        return new MappedListCursor<>(list, list.size() - 1, mapper, Compare.naturalOrder());
    }

    /// Create a new instance of `ListCursor` with the starting index for searches set to the end of the list. This
    /// version of the method allows the specification of a comparator object to use when creating a
    /// `MappedListCursor` on a type that does not implement the `Comparable` interface.
    ///
    /// @param <E>        the type of elements in this list
    /// @param <T>        the type of the object to map to.
    /// @param list       the underlying list.
    /// @param mapper     the mapping function to use.
    /// @param comparator the comparator to use for the object ordering.
    /// @return an instance of `ListCursor` with searches starting at the last index.
    public static <E, T> MappedListCursor<E, T> fromEnd(final List<E> list,
            final Function<E, T> mapper, final Comparator<T> comparator) {
        return new MappedListCursor<>(list, list.size() - 1, mapper, comparator);
    }

     /// Gets a sublist from the underlying list based upon the start and end values. The elements will be mapped
     /// to the value type using the provided mapping function. This function assumes the elements are in the order of
     /// the cursor's comparator over the mapped value. It will begin the search for each end where that end of the
     /// previous sublist was, so it will work best when called successively on adjacent ranges: a move of `d`
     /// elements costs at most `d + 2` mappings and comparisons for that end.
     /// If it is called on the same values consecutively it will return the same sublist, at a cost of at most two
     /// mappings and comparisons per end, to establish that it is the same range.
     ///
     /// @param fromMappedValue The minimum value for the first element (inclusive).
     /// @param toMappedValue The maximum value for the last element (exclusive).
     /// @return The sublist of elements between the from and to values.
     /// @throws NullPointerException if `fromMappedValue` or `toMappedValue` is `null`
     public List<E> subList(final T fromMappedValue, final T toMappedValue) {
        Objects.requireNonNull(fromMappedValue, "fromMappedValue");
        Objects.requireNonNull(toMappedValue, "toMappedValue");
        final int newFromIndex = findIndex(fromIndex, fromMappedValue);
        final int newToIndex = findIndex(toIndex, toMappedValue);

        if (fromIndex != newFromIndex || toIndex != newToIndex) {
            subList = list.subList(newFromIndex, newToIndex);
            fromIndex = newFromIndex;
            toIndex = newToIndex;
        }
        return subList;
    }

    /// Finds the first index whose element's mapped value is not before `value`, or `size()` if there is none,
    /// starting at `oldIndex` (clamped to the list) and walking back or forward from there.
    private int findIndex(final int oldIndex, final T value) {
        final int size = list.size();
        int index = Math.clamp(oldIndex, 0, size);
        while (index > 0 && compare.compare(mapper.apply(list.get(index - 1)), value) >= 0) {
            index--;
        }
        while (index < size && compare.compare(mapper.apply(list.get(index)), value) < 0) {
            index++;
        }
        return index;
    }
}
