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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.regex.Pattern;

import com.soliscode.common.collection.series.Series;
import com.soliscode.test.contract.support.OrderedMapContractSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/// Support for the [Series] contracts: the layout of points and gaps every contract tests on, and the checks they
/// share.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface SeriesContractSupport<S extends Series<K, V>, K, V> extends OrderedMapContractSupport<S, K, V> {

    /// Returns the order of a series: its comparator, or natural ordering if it has none.
    ///
    /// @param series the series
    /// @return its order
    default Comparator<? super K> order(final S series) {
        final Comparator<? super K> comparator = series.comparator();
        return comparator != null ? comparator : naturalOrder();
    }

    /// Returns natural ordering, for a series without a comparator, whose keys are therefore [Comparable].
    ///
    /// @return natural ordering, as a comparator of `K`
    @SuppressWarnings("unchecked") // a series with no comparator orders its keys naturally, as SortedMap documents
    private static <K> Comparator<? super K> naturalOrder() {
        return (Comparator<? super K>) (Comparator<?>) Comparator.naturalOrder();
    }

    /// Returns a layout of [#defaultSize()] points and the gaps around them: [#layout(int)] of `defaultSize()`.
    ///
    /// @return the layout
    default SeriesLayout<K, V> layout() {
        return layout(defaultSize());
    }

    /// Returns the layouts a check that reads by key or position runs on: one point, where the first point is the
    /// last, and [#defaultSize()] points.
    ///
    /// @return the layouts
    default List<SeriesLayout<K, V>> layouts() {
        return List.of(layout(1), layout(defaultSize()));
    }

    /// Returns a layout of `n` points and the gaps around them, in the order of the series the provider makes:
    /// `2n + 1` unique keys, sorted, with the points at the odd positions and the gaps at the even ones, and a unique
    /// value for each point. It fails the test if two of the keys compare as equal: a provider whose keys collide
    /// under the series' order cannot test a series.
    ///
    /// @param n the number of points, at least 1
    /// @return the layout
    default SeriesLayout<K, V> layout(final int n) {
        final Comparator<? super K> order = order(provider().emptyInstance());
        final List<K> keys = new ArrayList<>(keyProvider().createUniqueInstances(2 * n + 1));
        keys.sort(order);
        for (int i = 1; i < keys.size(); i++) {
            assertThat(order.compare(keys.get(i - 1), keys.get(i)))
                    .as("the provider's keys %s and %s are distinct in the series' order", keys.get(i - 1), keys.get(i))
                    .isNegative();
        }
        final List<V> values = valueProvider().createUniqueInstances(n);
        final List<Map.Entry<K, V>> points = new ArrayList<>();
        final List<K> gaps = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            if (i % 2 == 0) {
                gaps.add(keys.get(i));
            } else {
                points.add(SeriesLayout.entry(keys.get(i), values.get(i / 2)));
            }
        }
        return new SeriesLayout<>(points, gaps, order);
    }

    /// Returns a series holding the layout's points, from the provider.
    ///
    /// @param layout the layout
    /// @return the series
    default S createSeries(final SeriesLayout<K, V> layout) {
        return provider().createInstance(layout.asMap());
    }

    /// Returns the points of a series in its order, as immutable entries.
    ///
    /// @param series the series
    /// @return its points
    default List<Map.Entry<K, V>> pointsOf(final Map<K, V> series) {
        final List<Map.Entry<K, V>> points = new ArrayList<>();
        series.forEach((k, v) -> points.add(SeriesLayout.entry(k, v)));
        return points;
    }

    /// Asserts that a series or view reads by its own positions: for each probe key, `indexOfKey`, the four index
    /// searches, `valueAsOf` and `offsetIndex` (for every offset from `-(m + 1)` to `m + 1`, `m` the view's size)
    /// give what `expected` gives. The mismatches are collected and reported together.
    ///
    /// @param view the series or view
    /// @param expected the index results for the points it should hold, in its order
    /// @param probes the keys to look up, each comparable with the view's keys and within its range
    /// @param description what the view is, for the failure message
    default void assertPositions(final Series<K, V> view, final SeriesIndexes<K, V> expected, final List<K> probes,
                                 final String description) {
        final List<String> mismatches = new ArrayList<>();
        final int m = expected.points().size();
        for (final K key : probes) {
            check(mismatches, description, "indexOfKey", key, view.indexOfKey(key), expected.indexOfKey(key));
            check(mismatches, description, "lowerIndex", key, view.lowerIndex(key), expected.lowerIndex(key));
            check(mismatches, description, "floorIndex", key, view.floorIndex(key), expected.floorIndex(key));
            check(mismatches, description, "ceilingIndex", key, view.ceilingIndex(key), expected.ceilingIndex(key));
            check(mismatches, description, "higherIndex", key, view.higherIndex(key), expected.higherIndex(key));
            check(mismatches, description, "valueAsOf", key, view.valueAsOf(key), expected.valueAsOf(key));
            for (int offset = -m - 1; offset <= m + 1; offset++) {
                check(mismatches, description, "offsetIndex(" + offset + ")", key, view.offsetIndex(key, offset),
                        expected.offsetIndex(key, offset));
            }
        }
        assertThat(mismatches).as("the positions of %s", description).isEmpty();
    }

    /// Adds a line to `mismatches` if a result is not the expected one.
    private static void check(final List<String> mismatches, final String description, final String method,
                              final Object key, final Object actual, final Object expected) {
        if (!Objects.equals(actual, expected)) {
            mismatches.add(description + "." + method + "(" + key + ") = " + actual + ", expected " + expected);
        }
    }

    /// Asserts that a call refuses the indexes outside `[0, size)`, `-1`, `size` and the extremes, with an
    /// [IndexOutOfBoundsException] naming `index`.
    ///
    /// @param size the size of the series
    /// @param call the call, given the index
    default void assertIndexRefused(final int size, final IntConsumer call) {
        for (final int index : new int[] {-1, size, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            final Throwable thrown = catchThrowable(() -> call.accept(index));
            assertThat(thrown).as("index %d of %d", index, size).isInstanceOf(IndexOutOfBoundsException.class);
            assertNamesArgument(thrown, "index");
        }
    }

    /// Returns a series as one whose keys are any object, so that a contract can pass a key of the wrong type and
    /// check that it is refused with [ClassCastException].
    ///
    /// @param series the series
    /// @return the same series
    @SuppressWarnings("unchecked") // passes keys of the wrong type on purpose, to check that they are refused
    default Series<Object, V> withAnyKey(final S series) {
        return (Series<Object, V>) (Series<?, V>) series;
    }

    /// Returns a value not among the layout's, to write over a point's.
    ///
    /// @param layout the layout
    /// @return a value no point has
    default V otherValue(final SeriesLayout<K, V> layout) {
        final List<V> values = new ArrayList<>();
        layout.points().forEach(e -> values.add(e.getValue()));
        return valueProvider().createInstanceNotIn(values);
    }

    /// Asserts that a call throws [NullPointerException] naming an argument.
    ///
    /// @param description the call, for the failure message
    /// @param argument the argument's name
    /// @param call the call
    default void assertNullRefused(final String description, final String argument, final Runnable call) {
        final Throwable thrown = catchThrowable(call::run);
        assertThat(thrown).as(description).isInstanceOf(NullPointerException.class);
        assertNamesArgument(thrown, argument);
    }

    /// Asserts that an exception's message names an argument: it holds the name as a word, so that `"key"` and
    /// `"key is null"` name `key`, and `"fromKey"` does not.
    ///
    /// @param thrown the exception
    /// @param argument the argument's name
    default void assertNamesArgument(final Throwable thrown, final String argument) {
        assertThat(thrown.getMessage())
                .as("the message of %s names %s", thrown, argument)
                .isNotNull()
                .containsPattern("\\b" + Pattern.quote(argument) + "\\b");
    }
}
