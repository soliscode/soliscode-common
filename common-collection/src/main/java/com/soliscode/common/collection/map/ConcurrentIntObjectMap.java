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

package com.soliscode.common.collection.map;

import java.util.Objects;
import java.util.concurrent.ConcurrentMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;

import org.jspecify.annotations.Nullable;

/// An [IntObjectMap] that is safe to share between threads: a [ConcurrentMap] of `Integer` keys whose methods also
/// take the key as an `int`, without boxing it.
///
/// What it promises, for the primitive methods as well as the boxed ones:
///
/// - **Atomic.** `putIfAbsent`, `remove(key, value)` and both `replace`s are atomic: no write to the same key comes
///   between the read and the write. The primitive forms are abstract, so that the atomicity is the
///   implementation's; the boxed forms unbox the key and call them.
/// - **The functions** given to `computeIfAbsent` (both forms), `computeIfPresent`, `compute`, `merge` and
///   `replaceAll` are applied by `ConcurrentMap`'s retry loops on those atomic methods. So a function may be called
///   more than once while other threads write the same key, and only the result stored is returned, as
///   [java.util.concurrent.ConcurrentSkipListMap] documents; with one writer it is called once. Those loops commit
///   with `replace(key, oldValue, newValue)`, which compares by `equals`, so a result can replace a value equal to,
///   but not the same as, the one the function was given; an implementation that must not overrides them, as
///   [ConcurrentIntObjectArrayMap] does, to compare by reference. A function should
///   have no side effects and should not write to the same map: such a write is neither refused nor deadlocked, but
///   the retry loop may overwrite it or call the function again.
/// - **Memory consistency**, as `java.util.concurrent` states it: actions in a thread before it puts a value
///   *happen-before* actions after a read of that value from the map in another thread.
/// - **Weakly consistent iteration.** [#cursor()], `forEach` and the views' iterators and spliterators never throw
///   [java.util.ConcurrentModificationException], may or may not see writes made after they started, and see each
///   key at most once.
/// - **Not atomic:** `size`, `clear`, `putAll`, `replaceAll` as a whole, `forEach`, `equals`, `hashCode` and
///   `toString`, as in [java.util.concurrent.ConcurrentHashMap]. `size` is exact when no write is in progress.
///
/// @param <V> the type of values
public interface ConcurrentIntObjectMap<V> extends IntObjectMap<V>, ConcurrentMap<Integer, V> {

    /// Puts a value for a key if the key is absent, atomically.
    ///
    /// @param key the key
    /// @param value the value, not `null`
    /// @return the value already there, or `null` if this call put `value`
    /// @throws NullPointerException if `value` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    @Nullable V putIfAbsent(int key, V value);

    /// Removes a key if it holds a value, atomically.
    ///
    /// @param key the key
    /// @param value the value it must hold; `null` matches nothing
    /// @return `true` if the key was removed
    @Override
    boolean remove(int key, @Nullable Object value);

    /// Replaces the value of a key if the key is present, atomically.
    ///
    /// @param key the key
    /// @param value the new value, not `null`
    /// @return the value it replaced, or `null` if the key was absent
    /// @throws NullPointerException if `value` is `null`
    @Override
    @Nullable V replace(int key, V value);

    /// Replaces the value of a key if it holds a value, atomically.
    ///
    /// @param key the key
    /// @param oldValue the value it must hold, not `null`
    /// @param newValue the new value, not `null`
    /// @return `true` if the value was replaced
    /// @throws NullPointerException if `oldValue` or `newValue` is `null`
    @Override
    boolean replace(int key, V oldValue, V newValue);

    /// The value of a key, computing one and putting it with [#putIfAbsent(int, Object)] if the key is absent. A
    /// function that returns `null` puts nothing. While other threads write the key, the function may be called and
    /// its result not stored; the value returned is the one the map holds.
    ///
    /// @param key the key
    /// @param mappingFunction the function of the key that makes its value
    /// @return the value, or `null` if the key was absent and the function returned `null`
    /// @throws NullPointerException if `mappingFunction` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    default @Nullable V computeIfAbsent(final int key, final IntFunction<? extends @Nullable V> mappingFunction) {
        Objects.requireNonNull(mappingFunction, "mappingFunction");
        final V current = get(key);
        if (current != null) {
            return current;
        }
        final V value = mappingFunction.apply(key);
        if (value == null) {
            return null;
        }
        final V winner = putIfAbsent(key, value);
        return winner != null ? winner : value;
    }

    /// Puts a value for a key if the key is absent, atomically.
    ///
    /// @param key the key, not `null`
    /// @param value the value, not `null`
    /// @return the value already there, or `null` if this call put `value`
    /// @throws NullPointerException if `key` or `value` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    default @Nullable V putIfAbsent(final Integer key, final V value) {
        return IntObjectMap.super.putIfAbsent(key, value);
    }

    /// Removes a key if it holds a value, atomically.
    ///
    /// @param key the key, an `Integer`
    /// @param value the value it must hold; `null` matches nothing
    /// @return `true` if the key was removed
    /// @throws NullPointerException if `key` is `null`
    @Override
    default boolean remove(final @Nullable Object key, final @Nullable Object value) {
        return IntObjectMap.super.remove(key, value);
    }

    /// Replaces the value of a key if the key is present, atomically.
    ///
    /// @param key the key, not `null`
    /// @param value the new value, not `null`
    /// @return the value it replaced, or `null` if the key was absent
    /// @throws NullPointerException if `key` or `value` is `null`
    @Override
    default @Nullable V replace(final Integer key, final V value) {
        return IntObjectMap.super.replace(key, value);
    }

    /// Replaces the value of a key if it holds a value, atomically.
    ///
    /// @param key the key, not `null`
    /// @param oldValue the value it must hold, not `null`
    /// @param newValue the new value, not `null`
    /// @return `true` if the value was replaced
    /// @throws NullPointerException if `key`, `oldValue` or `newValue` is `null`
    @Override
    default boolean replace(final Integer key, final V oldValue, final V newValue) {
        return IntObjectMap.super.replace(key, oldValue, newValue);
    }

    /// The value of a key, or a default if the key is absent.
    ///
    /// @param key the key, an `Integer`
    /// @param defaultValue the value to return if the key is absent
    /// @return the value, or `defaultValue`
    /// @throws NullPointerException if `key` is `null`
    @Override
    default @Nullable V getOrDefault(final @Nullable Object key, final @Nullable V defaultValue) {
        return IntObjectMap.super.getOrDefault(key, defaultValue);
    }

    /// Performs an action on each entry, boxing each key; weakly consistent.
    ///
    /// @param action the action
    /// @throws NullPointerException if `action` is `null`
    @Override
    default void forEach(final BiConsumer<? super Integer, ? super V> action) {
        IntObjectMap.super.forEach(action);
    }

    /// The value of a key, computing and putting one if the key is absent, as
    /// [#computeIfAbsent(int, IntFunction)].
    ///
    /// @param key the key, not `null`
    /// @param mappingFunction the function of the key that makes its value
    /// @return the value, or `null` if the key was absent and the function returned `null`
    /// @throws NullPointerException if `key` or `mappingFunction` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    default @Nullable V computeIfAbsent(final Integer key,
            final Function<? super Integer, ? extends @Nullable V> mappingFunction) {
        return IntObjectMap.super.computeIfAbsent(key, mappingFunction);
    }

    /// Replaces the value of a present key with the function's result, or removes the key if the result is `null`,
    /// by `ConcurrentMap`'s retry loop: the function may be called more than once.
    ///
    /// @param key the key, not `null`
    /// @param remappingFunction the function of the key and its value
    /// @return the new value, or `null` if the key is absent or was removed
    /// @throws NullPointerException if `key` or `remappingFunction` is `null`
    @Override
    default @Nullable V computeIfPresent(final Integer key,
            final BiFunction<? super Integer, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return ConcurrentMap.super.computeIfPresent(key, remappingFunction);
    }

    /// Computes a key's value from its current value or its absence, by `ConcurrentMap`'s retry loop: the function
    /// may be called more than once. A `null` result removes the key, or leaves it absent.
    ///
    /// @param key the key, not `null`
    /// @param remappingFunction the function of the key and its value, or `null` if absent
    /// @return the new value, or `null` if there is none
    /// @throws NullPointerException if `key` or `remappingFunction` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    default @Nullable V compute(final Integer key,
            final BiFunction<? super Integer, ? super @Nullable V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return ConcurrentMap.super.compute(key, remappingFunction);
    }

    /// Puts a value for an absent key, or merges it with the present value by the function, removing the key if the
    /// result is `null`, by `ConcurrentMap`'s retry loop: the function may be called more than once.
    ///
    /// @param key the key, not `null`
    /// @param value the value to put or merge, not `null`
    /// @param remappingFunction the function of the present value and `value`
    /// @return the new value, or `null` if the key was removed
    /// @throws NullPointerException if `key`, `value` or `remappingFunction` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    default @Nullable V merge(final Integer key, final V value,
            final BiFunction<? super V, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return ConcurrentMap.super.merge(key, value, remappingFunction);
    }

    /// Replaces each value with the function's result for its entry, each with
    /// [#replace(int, Object, Object)] and retried while other threads change it; not atomic as a whole.
    ///
    /// @param function the function of a key and its value
    /// @throws NullPointerException if `function` is `null`, or returns `null`
    @Override
    default void replaceAll(final BiFunction<? super Integer, ? super V, ? extends V> function) {
        Objects.requireNonNull(function, "function");
        final IntObjectCursor<V> cursor = cursor();
        while (cursor.advance()) {
            final int key = cursor.key();
            V value = cursor.value();
            while (value != null
                    && !replace(key, value, Objects.requireNonNull(function.apply(key, value), "value"))) {
                value = get(key);
            }
        }
    }
}
