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

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;

import org.jspecify.annotations.Nullable;

/// A [Map] whose keys are primitive `int`s, with methods that take the key as an `int` and so do not box it.
///
/// ```java
/// IntObjectMap<Session> sessions = new ConcurrentIntObjectArrayMap<>(1, 0xFFFF);
/// sessions.put(id, session);              // put(int, V): no boxing
/// Session s = sessions.get(id);           // get(int): no boxing
/// sessions.forEach((k, v) -> log(k, v));  // forEach(IntObjConsumer): k is an int
/// ```
///
/// - **The primitive methods** ([#get(int)], [#put(int, Object)], [#remove(int)], [#containsKey(int)],
///   [#getOrDefault(int, Object)], [#putIfAbsent(int, Object)], [#remove(int, Object)], both `replace`s,
///   [#computeIfAbsent(int, IntFunction)], [#forEach(IntObjConsumer)] and [#cursor()]) take an `int` key. Java chooses
///   an overload without boxing before one with it, so a call with an `int` key reaches them; a call with an
///   `Integer` reaches the boxed ones. When `V` is itself a boxed number (`IntObjectMap<Integer>`), every call of a
///   method that takes a key and a value (`put`, `putIfAbsent`, `remove(k, v)`, both `replace`s, `getOrDefault`)
///   with an `int` key and an `int` value is ambiguous, since both overloads then need boxing: pass the value as an
///   `Integer` variable.
/// - **The boxed methods**, `Map`'s, are defaults on the primitive ones. A `null` key is refused with
///   [NullPointerException] naming `key`; a key that is not an `Integer` is absent.
/// - **No null values.** Every method that would store a value refuses a `null` one with [NullPointerException]
///   naming the argument, so a `null` from [#get(int)] means the key is absent. `remove(key, null)` and
///   `containsValue(null)` return `false`.
/// - **The views** [#keySet()], [#values()] and [#entrySet()] are new at each call, read through to the map, and
///   support removal but not addition. Their entries are immutable snapshots: `setValue` throws
///   [UnsupportedOperationException]. A removal through a view removes only what it tested: the entry set's and the
///   values' removals remove a key only while it still holds a value equal to the one they tested, with
///   [#remove(int, Object)], as `ConcurrentHashMap`'s views do.
/// - **Allocation.** The primitive methods allocate nothing of their own; an implementation says whether it keeps to
///   that. The boxed methods may allocate (`Integer.valueOf` caches only -128 to 127), and so do [#cursor()], the
///   views, their iterators and entries, and `equals`, `hashCode` and `toString`.
///
/// A map that cannot hold every key (as [ConcurrentIntObjectArrayMap], over a fixed range) refuses one it cannot hold
/// with [IllegalArgumentException] in every method that may store it, before calling any function: it overrides
/// `computeIfAbsent`, `compute` and `merge`, whose defaults call the function first.
///
/// The defaults have `Map`'s semantics and are not atomic. [ConcurrentIntObjectMap] is the form that is safe to share
/// between threads; an implementation that is not says so.
///
/// @param <V> the type of values
public interface IntObjectMap<V> extends Map<Integer, V> {

    /// The value of a key.
    ///
    /// @param key the key
    /// @return the value, or `null` if the key is absent
    @Nullable V get(int key);

    /// Puts a value for a key.
    ///
    /// @param key the key
    /// @param value the value, not `null`
    /// @return the value it replaced, or `null` if the key was absent
    /// @throws NullPointerException if `value` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Nullable V put(int key, V value);

    /// Removes a key.
    ///
    /// @param key the key
    /// @return the value it held, or `null` if the key was absent
    @Nullable V remove(int key);

    /// A new cursor over the map's entries.
    ///
    /// @return the cursor
    IntObjectCursor<V> cursor();

    /// Whether the map holds a key.
    ///
    /// @implSpec Returns `get(key) != null`.
    /// @param key the key
    /// @return `true` if the key is present
    default boolean containsKey(final int key) {
        return get(key) != null;
    }

    /// The value of a key, or a default if the key is absent.
    ///
    /// @param key the key
    /// @param defaultValue the value to return if the key is absent
    /// @return the value, or `defaultValue`
    default @Nullable V getOrDefault(final int key, final @Nullable V defaultValue) {
        final V value = get(key);
        return value != null ? value : defaultValue;
    }

    /// Puts a value for a key if the key is absent.
    ///
    /// @implSpec `get`, then `put` if absent; not atomic.
    /// @param key the key
    /// @param value the value, not `null`
    /// @return the value already there, or `null` if this call put `value`
    /// @throws NullPointerException if `value` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    default @Nullable V putIfAbsent(final int key, final V value) {
        Objects.requireNonNull(value, "value");
        final V current = get(key);
        if (current == null) {
            put(key, value);
        }
        return current;
    }

    /// Removes a key if it holds a value.
    ///
    /// @implSpec `get`, then `remove` if equal; not atomic.
    /// @param key the key
    /// @param value the value it must hold; `null` matches nothing
    /// @return `true` if the key was removed
    default boolean remove(final int key, final @Nullable Object value) {
        if (value == null) {
            return false;
        }
        final V current = get(key);
        if (current == null || !current.equals(value)) {
            return false;
        }
        remove(key);
        return true;
    }

    /// Replaces the value of a key if the key is present.
    ///
    /// @implSpec `get`, then `put` if present; not atomic.
    /// @param key the key
    /// @param value the new value, not `null`
    /// @return the value it replaced, or `null` if the key was absent
    /// @throws NullPointerException if `value` is `null`
    default @Nullable V replace(final int key, final V value) {
        Objects.requireNonNull(value, "value");
        return get(key) != null ? put(key, value) : null;
    }

    /// Replaces the value of a key if it holds a value.
    ///
    /// @implSpec `get`, then `put` if equal; not atomic.
    /// @param key the key
    /// @param oldValue the value it must hold, not `null`
    /// @param newValue the new value, not `null`
    /// @return `true` if the value was replaced
    /// @throws NullPointerException if `oldValue` or `newValue` is `null`
    default boolean replace(final int key, final V oldValue, final V newValue) {
        Objects.requireNonNull(oldValue, "oldValue");
        Objects.requireNonNull(newValue, "newValue");
        final V current = get(key);
        if (current == null || !current.equals(oldValue)) {
            return false;
        }
        put(key, newValue);
        return true;
    }

    /// The value of a key, computing and putting one if the key is absent. A function that returns `null` puts
    /// nothing.
    ///
    /// @implSpec `get`, then the function and `put` if absent; not atomic.
    /// @param key the key
    /// @param mappingFunction the function of the key that makes its value
    /// @return the value, or `null` if the key was absent and the function returned `null`
    /// @throws NullPointerException if `mappingFunction` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    default @Nullable V computeIfAbsent(final int key, final IntFunction<? extends @Nullable V> mappingFunction) {
        Objects.requireNonNull(mappingFunction, "mappingFunction");
        final V current = get(key);
        if (current != null) {
            return current;
        }
        final V value = mappingFunction.apply(key);
        if (value != null) {
            put(key, value);
        }
        return value;
    }

    /// Performs an action on each entry, with the key as an `int`.
    ///
    /// @implSpec Walks [#cursor()].
    /// @param action the action
    /// @throws NullPointerException if `action` is `null`
    default void forEach(final IntObjConsumer<? super V> action) {
        Objects.requireNonNull(action, "action");
        final IntObjectCursor<V> cursor = cursor();
        while (cursor.advance()) {
            action.accept(cursor.key(), cursor.value());
        }
    }

    /// The value of a key.
    ///
    /// @param key the key, an `Integer`
    /// @return the value, or `null` if the key is absent or not an `Integer`
    /// @throws NullPointerException if `key` is `null`
    @Override
    default @Nullable V get(final @Nullable Object key) {
        return Objects.requireNonNull(key, "key") instanceof Integer k ? get(k.intValue()) : null;
    }

    /// Whether the map holds a key.
    ///
    /// @param key the key, an `Integer`
    /// @return `true` if the key is present
    /// @throws NullPointerException if `key` is `null`
    @Override
    default boolean containsKey(final @Nullable Object key) {
        return Objects.requireNonNull(key, "key") instanceof Integer k && containsKey(k.intValue());
    }

    /// Puts a value for a key.
    ///
    /// @param key the key, not `null`
    /// @param value the value, not `null`
    /// @return the value it replaced, or `null` if the key was absent
    /// @throws NullPointerException if `key` or `value` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    default @Nullable V put(final Integer key, final V value) {
        return put(Objects.requireNonNull(key, "key").intValue(), value);
    }

    /// Removes a key.
    ///
    /// @param key the key, an `Integer`
    /// @return the value it held, or `null` if the key was absent or not an `Integer`
    /// @throws NullPointerException if `key` is `null`
    @Override
    default @Nullable V remove(final @Nullable Object key) {
        return Objects.requireNonNull(key, "key") instanceof Integer k ? remove(k.intValue()) : null;
    }

    /// The value of a key, or a default if the key is absent.
    ///
    /// @param key the key, an `Integer`
    /// @param defaultValue the value to return if the key is absent
    /// @return the value, or `defaultValue`
    /// @throws NullPointerException if `key` is `null`
    @Override
    default @Nullable V getOrDefault(final @Nullable Object key, final @Nullable V defaultValue) {
        return Objects.requireNonNull(key, "key") instanceof Integer k
                ? getOrDefault(k.intValue(), defaultValue) : defaultValue;
    }

    /// Puts a value for a key if the key is absent.
    ///
    /// @param key the key, not `null`
    /// @param value the value, not `null`
    /// @return the value already there, or `null` if this call put `value`
    /// @throws NullPointerException if `key` or `value` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    default @Nullable V putIfAbsent(final Integer key, final V value) {
        return putIfAbsent(Objects.requireNonNull(key, "key").intValue(), value);
    }

    /// Removes a key if it holds a value.
    ///
    /// @param key the key, an `Integer`
    /// @param value the value it must hold; `null` matches nothing
    /// @return `true` if the key was removed
    /// @throws NullPointerException if `key` is `null`
    @Override
    default boolean remove(final @Nullable Object key, final @Nullable Object value) {
        return Objects.requireNonNull(key, "key") instanceof Integer k && remove(k.intValue(), value);
    }

    /// Replaces the value of a key if the key is present.
    ///
    /// @param key the key, not `null`
    /// @param value the new value, not `null`
    /// @return the value it replaced, or `null` if the key was absent
    /// @throws NullPointerException if `key` or `value` is `null`
    @Override
    default @Nullable V replace(final Integer key, final V value) {
        return replace(Objects.requireNonNull(key, "key").intValue(), value);
    }

    /// Replaces the value of a key if it holds a value.
    ///
    /// @param key the key, not `null`
    /// @param oldValue the value it must hold, not `null`
    /// @param newValue the new value, not `null`
    /// @return `true` if the value was replaced
    /// @throws NullPointerException if `key`, `oldValue` or `newValue` is `null`
    @Override
    default boolean replace(final Integer key, final V oldValue, final V newValue) {
        return replace(Objects.requireNonNull(key, "key").intValue(), oldValue, newValue);
    }

    /// The value of a key, computing and putting one if the key is absent.
    ///
    /// @param key the key, not `null`
    /// @param mappingFunction the function of the key that makes its value
    /// @return the value, or `null` if the key was absent and the function returned `null`
    /// @throws NullPointerException if `key` or `mappingFunction` is `null`
    /// @throws IllegalArgumentException if the map cannot hold the key
    @Override
    default @Nullable V computeIfAbsent(final Integer key,
            final Function<? super Integer, ? extends @Nullable V> mappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(mappingFunction, "mappingFunction");
        return computeIfAbsent(key.intValue(), k -> mappingFunction.apply(key));
    }

    /// Replaces a present key's value with the function's result, or removes the key if the result is `null`.
    ///
    /// @implSpec `Map`'s default, after the checks; not atomic.
    /// @param key the key, not `null`
    /// @param remappingFunction the function of the key and its value
    /// @return the new value, or `null` if the key is absent or was removed
    /// @throws NullPointerException if `key` or `remappingFunction` is `null`
    @Override
    default @Nullable V computeIfPresent(final Integer key,
            final BiFunction<? super Integer, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        return Map.super.computeIfPresent(key, remappingFunction);
    }

    /// Computes a key's value from its current value or its absence; a `null` result removes the key, or leaves it
    /// absent.
    ///
    /// @implSpec `Map`'s default, after the checks; not atomic.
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
        return Map.super.compute(key, remappingFunction);
    }

    /// Puts a value for an absent key, or merges it with the present value by the function, removing the key if the
    /// result is `null`.
    ///
    /// @implSpec `Map`'s default, after the checks; not atomic.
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
        return Map.super.merge(key, value, remappingFunction);
    }

    /// Replaces each value with the function's result for its entry.
    ///
    /// @implSpec Walks [#cursor()] and puts each result; not atomic. A `null` result is refused before it is stored.
    /// @param function the function of a key and its value
    /// @throws NullPointerException if `function` is `null`, or returns `null`
    @Override
    default void replaceAll(final BiFunction<? super Integer, ? super V, ? extends V> function) {
        Objects.requireNonNull(function, "function");
        final IntObjectCursor<V> cursor = cursor();
        while (cursor.advance()) {
            final int key = cursor.key();
            put(key, Objects.requireNonNull(function.apply(key, cursor.value()), "value"));
        }
    }

    /// Puts every entry of a map. Every key and value is checked for `null` before any is put.
    ///
    /// @param map the entries to put
    /// @throws NullPointerException if `map`, or one of its keys or values, is `null`
    /// @throws IllegalArgumentException if the map cannot hold one of the keys
    @Override
    default void putAll(final Map<? extends Integer, ? extends V> map) {
        Objects.requireNonNull(map, "map");
        for (final Map.Entry<? extends Integer, ? extends V> e : map.entrySet()) {
            Objects.requireNonNull(e.getKey(), "key");
            Objects.requireNonNull(e.getValue(), "value");
        }
        for (final Map.Entry<? extends Integer, ? extends V> e : map.entrySet()) {
            put(e.getKey().intValue(), e.getValue());
        }
    }

    /// Whether some key holds a value.
    ///
    /// @implSpec Walks [#cursor()].
    /// @param value the value; `null` matches nothing
    /// @return `true` if some key holds a value equal to `value`
    @Override
    default boolean containsValue(final @Nullable Object value) {
        if (value == null) {
            return false;
        }
        final IntObjectCursor<V> cursor = cursor();
        while (cursor.advance()) {
            if (value.equals(cursor.value())) {
                return true;
            }
        }
        return false;
    }

    /// Whether the map is empty.
    ///
    /// @implSpec Returns `size() == 0`.
    /// @return `true` if it holds no key
    @Override
    default boolean isEmpty() {
        return size() == 0;
    }

    /// Performs an action on each entry, boxing each key.
    ///
    /// @implSpec Walks [#cursor()].
    /// @param action the action
    /// @throws NullPointerException if `action` is `null`
    @Override
    default void forEach(final BiConsumer<? super Integer, ? super V> action) {
        Objects.requireNonNull(action, "action");
        final IntObjectCursor<V> cursor = cursor();
        while (cursor.advance()) {
            action.accept(cursor.key(), cursor.value());
        }
    }

    /// A view of the keys, new at each call. Removing a key removes its entry; adding is not supported.
    ///
    /// @return the view
    @Override
    default Set<Integer> keySet() {
        return new IntObjectMapViews.KeySet<>(this);
    }

    /// A view of the values, new at each call. A removal removes a key only while it still holds a value equal to the
    /// one tested; adding is not supported.
    ///
    /// @return the view
    @Override
    default Collection<V> values() {
        return new IntObjectMapViews.Values<>(this);
    }

    /// A view of the entries, new at each call, each an immutable snapshot. A removal removes a key only while it
    /// still holds a value equal to the one tested; adding is not supported.
    ///
    /// @return the view
    @Override
    default Set<Map.Entry<Integer, V>> entrySet() {
        return new IntObjectMapViews.EntrySet<>(this);
    }
}
