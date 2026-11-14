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
import java.util.List;
import java.util.Objects;

import com.soliscode.common.core.util.Preconditions;

/// Finds sublist based upon value ranges in an ordered list. This class is optimized for finding sequential sub-ranges
/// while walking a list. It will begin the search for the sub-range starting in the location of the most recently
/// returned sub-range. Walking the entire list by sub-ranges will be performed in linear time.
///
/// @param <E>  the type of elements in the list
/// @author evanbergstrom
/// @since 1.0.0
public class ListCursor<E extends Comparable<E>> {

    private final List<E> list;
    private int fromIndex;
    private int toIndex;
    private List<E> subList;

    /// Creates a list cursor on a list with a starting index of 0 (zero).
    /// @param listArg The underlying list.
    public ListCursor(final List<E> listArg) {
        this(listArg, 0);
        Preconditions.notNull(listArg);
    }

    /// Creates a list cursor on a list with a starting index.
    /// @param listArg       The underlying list.
    /// @param startIndex The starting index for the searches, clamped to the list (`0` to `size()`).
    public ListCursor(final List<E> listArg, final int startIndex) {
        Preconditions.notNull(listArg);
        this.list = listArg;
        this.fromIndex = startIndex;
        this.toIndex = startIndex;
        this.subList = Collections.emptyList();
    }


    /// Create a new instance of `ListCursor` with the starting index for searches set to the beginning of the list.
    ///
    /// @param <E>   the type of elements in this list
    /// @param list  the underlying list.
    /// @return      an instance of `ListCursor` with searches starting at the first index.
    public static <E extends Comparable<E>> ListCursor<E> fromStart(final List<E> list) {
        return new ListCursor<>(list, 0);
    }


    /// Create a new instance of `ListCursor` with the starting index for searches set to the end of the list.
    ///
    /// @param <E>   the type of elements in this list
    /// @param list  the underlying list.
    /// @return      an instance of `ListCursor` with searches starting at the last index.
    public static <E extends Comparable<E>> ListCursor<E> fromEnd(final List<E> list) {
        return new ListCursor<>(list, list.size() - 1);
    }


    /// Gets a sublist from the underlying list based upon the start and end values. This function assumes the
    /// elements are in order using their natural ordering. It will begin the search for each end where that end of
    /// the previous sublist was, so it will work best when called successively on adjacent ranges: a move of `d`
    /// elements costs at most `d + 2` comparisons for that end.
    ///
    /// If it is called on the same values consecutively it will return the same sublist, at a cost of at most two
    /// element comparisons per end, to establish that it is the same range.
    ///
    /// @param fromElement The minimum value for the first element (inclusive).
    /// @param toElement The maximum value for the last element (exclusive).
    /// @return The sublist of elements between the from and to values.
    /// @throws NullPointerException if `fromElement` or `toElement` is `null`
    public List<E> subList(final E fromElement, final E toElement) {
        Objects.requireNonNull(fromElement, "fromElement");
        Objects.requireNonNull(toElement, "toElement");
        final int newFromIndex = findIndex(fromIndex, fromElement);
        final int newToIndex = findIndex(toIndex, toElement);

        if (fromIndex != newFromIndex || toIndex != newToIndex) {
            subList = list.subList(newFromIndex, newToIndex);
            fromIndex = newFromIndex;
            toIndex = newToIndex;
        }
        return subList;
    }

    /// Finds the first index whose element is not before `element`, or `size()` if there is none, starting at
    /// `oldIndex` (clamped to the list) and walking back or forward from there.
    private int findIndex(final int oldIndex, final E element) {
        final int size = list.size();
        int index = Math.clamp(oldIndex, 0, size);
        while (index > 0 && list.get(index - 1).compareTo(element) >= 0) {
            index--;
        }
        while (index < size && list.get(index).compareTo(element) < 0) {
            index++;
        }
        return index;
    }
}
