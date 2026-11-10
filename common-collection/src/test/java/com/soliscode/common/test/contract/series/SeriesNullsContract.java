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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.Series;
import com.soliscode.test.InterfaceMethod;
import com.soliscode.test.contract.map.MapMethods;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for `Series`' promise that keys and values are never `null`, on the methods it inherits from [Map] and
/// [java.util.NavigableMap] (each method `Series` declares checks its own arguments in its own contract): a null key
/// or value is refused with a [NullPointerException] that names the argument.
/// - A null key (`key`): `put`, `get`, `containsKey`, `remove(Object)`, `getOrDefault`, the eight navigation
///   methods, `putIfAbsent`, both `replace`s, `remove(Object, Object)`, `computeIfAbsent`, `computeIfPresent`,
///   `compute` and `merge`.
/// - A null value: `put`, `putIfAbsent`, `replace(K, V)`, `merge` and `remove(Object, Object)` (`value`), and
///   `replace(K, V, V)` (`oldValue`, `newValue`); `replaceAll` with a function that returns null (`value`).
/// - A map holding a null key or value in `putAll` (`map`), and a null bound in the key-range views (`fromKey`,
///   `toKey`).
/// - Allowed, as queries that store nothing: `getOrDefault(key, null)` and `containsValue(null)`.
///
/// Each write is tried on a key the series holds and on one it does not, and a refused write leaves the series as it
/// was, but for `replaceAll`, which [Map] lets change the entries before the one it refuses. The writes are checked
/// only if they are supported. A function that returns null is not a null value, as [Map] documents for the
/// `compute` methods and `merge`; soliscode-test's map contracts check those.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface SeriesNullsContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// A call on a series with a null argument.
    ///
    /// @param name the call, as the failure message shows it
    /// @param argument the name of the null argument
    /// @param method the method, if it is optional, or `null` if it is always supported
    /// @param action the call, given the series and a key: one the series holds, or one it does not
    /// @param <S> the type of series
    /// @param <K> the type of keys
    record NullCall<S, K>(String name, String argument, @Nullable InterfaceMethod method,
                          Call<S, K> action) { }

    /// A call on a series, given a key.
    ///
    /// @param <S> the type of series
    /// @param <K> the type of keys
    @FunctionalInterface
    interface Call<S, K> {
        /// Makes the call.
        ///
        /// @param series the series
        /// @param key a key, held by the series or not
        void accept(S series, K key);
    }

    /// Returns the calls that pass a null key or value to a method that takes a key.
    ///
    /// @param layout the layout, for the values passed with a null key
    /// @return the calls
    private List<NullCall<S, K>> nullCalls(final SeriesLayout<K, V> layout) {
        final K nk = null;
        final V nv = null;
        final V v = layout.valueAt(0);
        return List.of(
                new NullCall<>("put(null, v)", "key", MapMethods.PUT, (s, k) -> s.put(nk, v)),
                new NullCall<>("put(k, null)", "value", MapMethods.PUT, (s, k) -> s.put(k, nv)),
                new NullCall<>("get(null)", "key", null, (s, k) -> s.get(nk)),
                new NullCall<>("containsKey(null)", "key", null, (s, k) -> s.containsKey(nk)),
                new NullCall<>("remove(null)", "key", MapMethods.REMOVE, (s, k) -> s.remove(nk)),
                new NullCall<>("getOrDefault(null, v)", "key", null, (s, k) -> s.getOrDefault(nk, v)),
                new NullCall<>("lowerEntry(null)", "key", null, (s, k) -> s.lowerEntry(nk)),
                new NullCall<>("floorEntry(null)", "key", null, (s, k) -> s.floorEntry(nk)),
                new NullCall<>("ceilingEntry(null)", "key", null, (s, k) -> s.ceilingEntry(nk)),
                new NullCall<>("higherEntry(null)", "key", null, (s, k) -> s.higherEntry(nk)),
                new NullCall<>("lowerKey(null)", "key", null, (s, k) -> s.lowerKey(nk)),
                new NullCall<>("floorKey(null)", "key", null, (s, k) -> s.floorKey(nk)),
                new NullCall<>("ceilingKey(null)", "key", null, (s, k) -> s.ceilingKey(nk)),
                new NullCall<>("higherKey(null)", "key", null, (s, k) -> s.higherKey(nk)),
                new NullCall<>("putIfAbsent(null, v)", "key", MapMethods.PUT_IF_ABSENT, (s, k) -> s.putIfAbsent(nk, v)),
                new NullCall<>("putIfAbsent(k, null)", "value", MapMethods.PUT_IF_ABSENT,
                        (s, k) -> s.putIfAbsent(k, nv)),
                new NullCall<>("replace(null, v)", "key", MapMethods.REPLACE_TWO_ARG, (s, k) -> s.replace(nk, v)),
                new NullCall<>("replace(k, null)", "value", MapMethods.REPLACE_TWO_ARG, (s, k) -> s.replace(k, nv)),
                new NullCall<>("replace(null, v, v)", "key", MapMethods.REPLACE_THREE_ARG,
                        (s, k) -> s.replace(nk, v, v)),
                new NullCall<>("replace(k, null, v)", "oldValue", MapMethods.REPLACE_THREE_ARG,
                        (s, k) -> s.replace(k, nv, v)),
                new NullCall<>("replace(k, v, null)", "newValue", MapMethods.REPLACE_THREE_ARG,
                        (s, k) -> s.replace(k, s.getOrDefault(k, v), nv)),
                new NullCall<>("remove(null, v)", "key", MapMethods.REMOVE_TWO_ARG, (s, k) -> s.remove(nk, v)),
                new NullCall<>("remove(k, null)", "value", MapMethods.REMOVE_TWO_ARG, (s, k) -> s.remove(k, nv)),
                new NullCall<>("computeIfAbsent(null, f)", "key", MapMethods.COMPUTE_IF_ABSENT,
                        (s, k) -> s.computeIfAbsent(nk, x -> v)),
                new NullCall<>("computeIfPresent(null, f)", "key", MapMethods.COMPUTE_IF_PRESENT,
                        (s, k) -> s.computeIfPresent(nk, (x, y) -> v)),
                new NullCall<>("compute(null, f)", "key", MapMethods.COMPUTE, (s, k) -> s.compute(nk, (x, y) -> v)),
                new NullCall<>("merge(null, v, f)", "key", MapMethods.MERGE, (s, k) -> s.merge(nk, v, (x, y) -> v)),
                new NullCall<>("merge(k, null, f)", "value", MapMethods.MERGE, (s, k) -> s.merge(k, nv, (x, y) -> v)));
    }

    /// Tests that each method that takes a key refuses a null key or value, naming it, on a key the series holds and
    /// on one it does not, and leaves the series as it was.
    @Test
    @DisplayName("Map and NavigableMap methods throw NullPointerException naming a null key or value")
    default void seriesNullsRefusedByKeyedMethods() {
        final SeriesLayout<K, V> layout = layout();
        final List<String> failures = new ArrayList<>();
        for (final NullCall<S, K> c : nullCalls(layout)) {
            if (c.method() != null && !supportsMethod(c.method())) {
                continue;
            }
            for (final K key : List.of(layout.keyAt(0), layout.gaps().get(0))) {
                final S series = createSeries(layout);
                final String description = c.name() + " with k = " + key;
                failIfNot(failures, () -> {
                    assertNullRefused(description, c.argument(), () -> c.action().accept(series, key));
                    assertThat(pointsOf(series)).as("the series after %s", description).isEqualTo(layout.points());
                });
            }
            final S empty = provider().emptyInstance();
            final K key = layout.gaps().get(0);
            failIfNot(failures, () -> {
                assertNullRefused(c.name() + " on an empty series", c.argument(),
                        () -> c.action().accept(empty, key));
                assertThat(empty).as("the empty series after %s", c.name()).isEmpty();
            });
        }
        assertThat(failures).as("the calls that did not refuse their null").isEmpty();
    }

    /// Runs a check, and adds its failure to `failures` instead of throwing it, so that every call is tried.
    private static void failIfNot(final List<String> failures, final Runnable check) {
        try {
            check.run();
        } catch (final AssertionError e) {
            failures.add(e.getMessage());
        }
    }

    /// Tests that `replaceAll` refuses a function that returns null, naming `value`.
    @Test
    @DisplayName("replaceAll(BiFunction) throws NullPointerException naming a null value the function returns")
    default void seriesNullsRefusedByReplaceAll() {
        if (!supportsMethod(MapMethods.REPLACE_ALL)) {
            return;
        }
        final S series = createSeries(layout());
        assertNullRefused("replaceAll((k, v) -> null)", "value", () -> series.replaceAll((k, v) -> null));
    }

    /// Tests that `putAll` refuses a map holding a null key or a null value, naming `map`, before it adds anything.
    @Test
    @DisplayName("putAll(Map) throws NullPointerException naming a map that holds a null key or value")
    default void seriesNullsRefusedByPutAll() {
        if (!supportsMethod(MapMethods.PUT_ALL)) {
            return;
        }
        final SeriesLayout<K, V> layout = layout();
        final Map<K, V> nullKey = new HashMap<>();
        nullKey.put(layout.gaps().get(0), layout.valueAt(0));
        nullKey.put(null, layout.valueAt(0));
        final Map<K, V> nullValue = new HashMap<>();
        nullValue.put(layout.gaps().get(0), layout.valueAt(0));
        nullValue.put(layout.gaps().get(1), null);
        for (final Map<K, V> map : List.of(nullKey, nullValue)) {
            final S series = createSeries(layout);
            assertNullRefused("putAll(" + map + ")", "map", () -> series.putAll(map));
            assertThat(pointsOf(series)).as("the series after putAll(%s)", map).isEqualTo(layout.points());
        }
    }

    /// Tests that the key-range views refuse a null bound, naming it.
    @Test
    @DisplayName("Key-range views throw NullPointerException naming a null bound")
    default void seriesNullsRefusedByViews() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final K k = layout.keyAt(0);
        final K nul = null;
        final List<Map.Entry<String, Consumer<S>>> calls = List.of(
                Map.entry("fromKey", s -> s.subMap(nul, true, k, true)),
                Map.entry("toKey", s -> s.subMap(k, true, nul, true)),
                Map.entry("fromKey", s -> s.subMap(nul, k)),
                Map.entry("toKey", s -> s.subMap(k, nul)),
                Map.entry("toKey", s -> s.headMap(nul, true)),
                Map.entry("toKey", s -> s.headMap(nul)),
                Map.entry("fromKey", s -> s.tailMap(nul, true)),
                Map.entry("fromKey", s -> s.tailMap(nul)));
        for (int i = 0; i < calls.size(); i++) {
            final Consumer<S> call = calls.get(i).getValue();
            assertNullRefused("view " + i + " with a null " + calls.get(i).getKey(), calls.get(i).getKey(),
                    () -> call.accept(series));
        }
    }

    /// Tests that the queries that store nothing answer a null: `getOrDefault(key, null)` returns `null` for a key the
    /// series does not hold and the value for one it holds, and `containsValue(null)` returns `false`.
    @Test
    @DisplayName("getOrDefault(K, null) and containsValue(null) answer, as queries")
    default void seriesNullsAnsweredByQueries() {
        final SeriesLayout<K, V> layout = layout();
        final S series = createSeries(layout);
        final V nv = null;
        assertThat(series.getOrDefault(layout.gaps().get(0), nv)).isNull();
        assertThat(series.getOrDefault(layout.keyAt(0), nv)).isEqualTo(layout.valueAt(0));
        assertThat(series.containsValue(nv)).isFalse();
    }
}
