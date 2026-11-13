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

package com.soliscode.common.collection.array;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Objects;
import java.util.function.IntFunction;

/// Utility class for arrays. This contains methods not available in {@link java.util.Arrays}
///
/// @author evanbergstrom
/// @since 1.0.0
public final class ArrayOps {

    private ArrayOps() {
    }

    /// Returns a function that creates arrays of the given component type, of the size it is passed, as
    /// [java.util.Collection#toArray(IntFunction)] takes.
    ///
    /// @param <T> the component type of the arrays
    /// @param componentType the class of the component type
    /// @return a function that creates an array of the given size
    @SuppressWarnings("unchecked")
    public static <T> IntFunction<T[]> generator(final Class<T> componentType) {
        return size -> (T[]) Array.newInstance(componentType, size);
    }

    /// Returns a function that creates arrays with the same component type as the example array, of the size it is
    /// passed, as [java.util.Collection#toArray(IntFunction)] takes.
    ///
    /// @param <T> the component type of the arrays
    /// @param example an array whose component type the created arrays share
    /// @return a function that creates an array of the given size
    @SuppressWarnings("unchecked")
    public static <T> IntFunction<T[]> generator(final T[] example) {
        return size -> (T[]) Array.newInstance(example.getClass().getComponentType(), size);
    }

    /// Assigns the value to every element of the array.
    ///
    /// @param <T> the component type of the array
    /// @param array the array to fill
    /// @param value the value to assign
    /// @throws NullPointerException if `array` is null
    public static <T> void fill(final T[] array, final T value) {
        Objects.requireNonNull(array, "array");
        fill(array, 0, array.length, value);
    }

    /// Assigns the value to the elements of the array from index `start` to before index `end`, and to no other.
    ///
    /// It refuses a range that is not one of the array before assigning anything. Where
    /// [java.util.Arrays#fill(Object\[\], int, int, Object)] throws `IllegalArgumentException` for `start > end`, this
    /// throws `IndexOutOfBoundsException`, as [java.util.List#subList(int, int)] and
    /// [Objects#checkFromToIndex(int, int, int)] do.
    ///
    /// @param <T> the component type of the array
    /// @param array the array to fill
    /// @param start the index of the first element to fill (inclusive)
    /// @param end the index after the last element to fill (exclusive); `start == end` fills nothing
    /// @param value the value to assign
    /// @throws NullPointerException if `array` is null
    /// @throws IndexOutOfBoundsException if `start` is negative, `start` is greater than `end`, or `end` is greater
    ///         than the array's length; the message names them (`start: -1, end: 3, length: 5`)
    public static <T> void fill(final T[] array, final int start, final int end, final T value) {
        Objects.requireNonNull(array, "array");
        if (start < 0 || start > end || end > array.length) {
            throw new IndexOutOfBoundsException("start: " + start + ", end: " + end + ", length: " + array.length);
        }
        Arrays.fill(array, start, end, value);
    }

    /// Assigns the elements returned by the iterator to the array, in order, from index 0.
    ///
    /// @param <T> the component type of the array
    /// @param array the array to fill
    /// @param source the iterator that supplies the elements
    /// @return the number of elements assigned
    /// @throws ArrayIndexOutOfBoundsException if the iterator returns more elements than the array holds
    public static <T> int fill(final T[] array, final Iterator<? extends T> source) {
        return fill(array, 0, source);
    }

    /// Assigns the elements returned by the iterator to the array, in order, from index `start`.
    ///
    /// @param <T> the component type of the array
    /// @param array the array to fill
    /// @param start the index of the first element to assign
    /// @param source the iterator that supplies the elements
    /// @return the index after the last element assigned
    /// @throws ArrayIndexOutOfBoundsException if the iterator returns more elements than the array holds from `start`
    @SuppressWarnings("unchecked")
    public static <T> int fill(final T[] array, final int start, final Iterator<? extends T> source) {
        int i = start;
        while (source.hasNext()) {
            array[i] = source.next();
            i++;
        }
        return i;
    }

    /// Reverses the order of the elements of the array, in place.
    ///
    /// @param <T> the component type of the array
    /// @param a the array to reverse
    /// @return the same array, reversed
    public static <T> T[] reverse(final T[] a) {
        int limit = a.length / 2;
        for (int i = 0, j = a.length - 1; i < limit; i++, j--) {
            T t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
        return a;
    }

    /// Creates a jagged array that is "triangular". The number of elements in each array in the second dimension is
    /// the same as it's position (starting from 1) in the first dimension.
    ///
    /// For example for an array of size four, the equivalent code would be:
    /// ```java
    ///     E[4][] = new E[4][];
    ///     E[0][] = new E[1];
    ///     E[1][] = new E[2];
    ///     E[2][] = new E[3];
    ///     E[3][] = new E[4];
    /// ```
    ///
    /// The elements in the arrays will not be initialized with objects.
    ///
    /// @param <E>       The array element type
    /// @param type      The type of the array element.
    /// @param height    The height (first dimension) of the triangular array
    /// @return          A Triangular (jagged) array.
    @SuppressWarnings("unchecked")
    public static <E> E[][] triangularArray(final Class<?> type, final int height) {
        // This is technically not safe.
        E[][] levels =  (E[][]) Array.newInstance(type.arrayType(), height);
        for (int i = 0; i < height; i++) {
            levels[i] = (E[]) Array.newInstance(type, i + 1);
        }
        return levels;
    }
}
