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

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Map;
import java.util.Objects;
import java.util.Spliterator;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.IntFunction;

import org.jspecify.annotations.Nullable;

/// A [ConcurrentIntObjectMap] over a fixed range of keys, one slot per key, that takes no lock and allocates nothing
/// once it is made.
///
/// ```java
/// ConcurrentIntObjectArrayMap<Session> sessions = new ConcurrentIntObjectArrayMap<>(1, 0xFFFF);
/// sessions.put(id, session);       // on the writer's thread
/// Session s = sessions.get(id);    // on any thread: one load, no lock, no allocation
/// ```
///
/// The map holds the keys from [#minKey()] to [#maxKey()], both included, fixed at construction, in an array of
/// that many slots made then. A key outside the range is never in the map: the lookups and removals answer for it as
/// for an absent key, and every method that may store it refuses it with [IllegalArgumentException], before calling
/// any function or changing anything. Memory is one reference per key of the range (about 256 KB for 65,536 keys
/// with compressed references), whatever the size.
///
/// **Thread safety.** Mutable, and safe to share between threads; no method takes a lock, blocks or waits for another
/// thread.
/// - `get`, `containsKey` and `getOrDefault` are wait-free: a range test and one acquire load.
/// - `put`, `remove(key)` and `putIfAbsent` are one atomic `VarHandle` operation, with no retry.
///   `computeIfAbsent(int, IntFunction)` is a `get`, its function and one `putIfAbsent`.
/// - `remove(key, value)`, both `replace`s, and the boxed `compute`, `computeIfPresent`, `merge` and `replaceAll`
///   are lock-free: a retry follows only another writer's success on the same key. The last four store a function's
///   result only while the slot still holds the very value the function was given, compared by reference.
/// - Every write is a volatile access and every read of a slot an acquire, so actions in a thread before it puts a
///   value *happen-before* actions after a read of that value in another thread.
/// - [#size()] is exact when no write is in progress, and never negative. `clear`, `putAll`, `replaceAll`, iteration,
///   `equals`, `hashCode` and `toString` are not atomic; iteration is weakly consistent, in key order.
/// - A function given to a compute method or `merge` may be called more than once while other threads write the same
///   key; with one writer it is called once.
///
/// **Allocation.** Nothing after construction in `get`, `containsKey`, `getOrDefault`, `put`, both `remove`s,
/// `putIfAbsent`, both `replace`s, `computeIfAbsent(int, IntFunction)` (but for what its function allocates),
/// `forEach(IntObjConsumer)` (but for its action), `size`, `isEmpty` and `clear`. A refused argument allocates its
/// exception. The boxed methods, [#cursor()], the views and `equals`, `hashCode` and `toString` allocate.
///
/// Not `Serializable`, and not `Cloneable`.
///
/// @param <V> the type of values
public final class ConcurrentIntObjectArrayMap<V> extends AbstractIntObjectMap<V>
        implements ConcurrentIntObjectMap<V> {

    /// The most keys a map may hold: the JDK's soft limit on an array's length (`ArraysSupport.SOFT_MAX_ARRAY_LENGTH`).
    public static final int MAX_KEYS = Integer.MAX_VALUE - 8;

    /// Reads and writes the slots with the access modes of section 3.3 of int-object-map.md.
    private static final VarHandle SLOTS = MethodHandles.arrayElementVarHandle(Object[].class);

    private final @Nullable Object[] slots;
    private final int minKey;
    private final AtomicInteger size = new AtomicInteger();

    /// Makes an empty map of the keys from `minKey` to `maxKey`, both included.
    ///
    /// @param minKeyArg the least key the map holds
    /// @param maxKeyArg the greatest key the map holds
    /// @throws IllegalArgumentException if `minKey` is greater than `maxKey`, or the range holds more than
    ///         [#MAX_KEYS] keys
    public ConcurrentIntObjectArrayMap(final int minKeyArg, final int maxKeyArg) {
        if (minKeyArg > maxKeyArg) {
            throw new IllegalArgumentException(
                    "minKey: " + minKeyArg + " is greater than maxKey: " + maxKeyArg);
        }
        final long count = (long) maxKeyArg - minKeyArg + 1;
        if (count > MAX_KEYS) {
            throw new IllegalArgumentException("range: " + minKeyArg + " to " + maxKeyArg + " holds " + count
                    + " keys, more than " + MAX_KEYS);
        }
        this.slots = new Object[(int) count];
        this.minKey = minKeyArg;
    }

    /// The least key the map holds.
    ///
    /// @return the least key
    public int minKey() {
        return minKey;
    }

    /// The greatest key the map holds.
    ///
    /// @return the greatest key
    public int maxKey() {
        return minKey + slots.length - 1;
    }

    /// The slot of a key, or `-1` if the key is outside the range. The test is the array's own bounds test, unsigned
    /// against its length, so that the compiler can drop the `VarHandle`'s (int-object-map.md section 6).
    private int index(final int key) {
        final int i = key - minKey;
        return Integer.compareUnsigned(i, slots.length) < 0 ? i : -1;
    }

    /// The slot of a key that is to be stored, refusing a key outside the range.
    private int storeIndex(final int key) {
        final int i = index(key);
        if (i < 0) {
            throw new IllegalArgumentException("key: " + key + " is outside the range " + minKey + " to " + maxKey());
        }
        return i;
    }

    @SuppressWarnings("unchecked") // the slots hold only values of V, put by this class
    private @Nullable V slot(final int i) {
        return (V) SLOTS.getAcquire(slots, i);
    }

    @SuppressWarnings("unchecked") // the slots hold only values of V, put by this class
    private @Nullable V swap(final int i, final @Nullable V value) {
        return (V) SLOTS.getAndSet(slots, i, (Object) value);
    }

    @SuppressWarnings("unchecked") // the slots hold only values of V, put by this class
    private @Nullable V exchangeIfEmpty(final int i, final V value) {
        return (V) SLOTS.compareAndExchange(slots, i, (Object) null, (Object) value);
    }

    private boolean compareAndSet(final int i, final V expected, final @Nullable V value) {
        return SLOTS.compareAndSet(slots, i, (Object) expected, (Object) value);
    }

    /// Moves a slot from the very value a function was given (by reference, not `equals`) to its result, counting the
    /// change; `false` if another writer changed the slot first. From `null` to `null` there is nothing to write.
    private boolean transition(final int i, final @Nullable V expected, final @Nullable V value) {
        if (expected == null) {
            return value == null || putIfEmpty(i, value) == null;
        }
        if (!compareAndSet(i, expected, value)) {
            return false;
        }
        if (value == null) {
            size.decrementAndGet();
        }
        return true;
    }

    /// The value of a key: one acquire load; allocates nothing.
    ///
    /// @param key the key
    /// @return the value, or `null` if the key is absent or outside the range
    @Override
    public @Nullable V get(final int key) {
        final int i = key - minKey;
        return Integer.compareUnsigned(i, slots.length) < 0 ? slot(i) : null;
    }

    /// Puts a value for a key: one atomic swap; allocates nothing.
    ///
    /// @param key the key, in the range
    /// @param value the value, not `null`
    /// @return the value it replaced, or `null` if the key was absent
    /// @throws NullPointerException if `value` is `null`
    /// @throws IllegalArgumentException if `key` is outside the range
    @Override
    public @Nullable V put(final int key, final V value) {
        Objects.requireNonNull(value, "value");
        final V old = swap(storeIndex(key), value);
        if (old == null) {
            size.incrementAndGet();
        }
        return old;
    }

    /// Removes a key: one atomic swap if it is present, none if it is absent; allocates nothing.
    ///
    /// @param key the key
    /// @return the value it held, or `null` if the key was absent or outside the range
    @Override
    public @Nullable V remove(final int key) {
        final int i = index(key);
        if (i < 0 || slot(i) == null) {
            return null;
        }
        final V old = swap(i, null);
        if (old != null) {
            size.decrementAndGet();
        }
        return old;
    }

    /// Puts a value for a key if the key is absent, atomically: one compare-and-exchange; allocates nothing.
    ///
    /// @param key the key, in the range
    /// @param value the value, not `null`
    /// @return the value already there, or `null` if this call put `value`
    /// @throws NullPointerException if `value` is `null`
    /// @throws IllegalArgumentException if `key` is outside the range
    @Override
    public @Nullable V putIfAbsent(final int key, final V value) {
        Objects.requireNonNull(value, "value");
        final int i = storeIndex(key);
        final V current = slot(i);
        return current != null ? current : putIfEmpty(i, value);
    }

    /// Puts a value in an empty slot, counting it if it was put; the value already there otherwise.
    private @Nullable V putIfEmpty(final int i, final V value) {
        final V witness = exchangeIfEmpty(i, value);
        if (witness == null) {
            size.incrementAndGet();
        }
        return witness;
    }

    /// Removes a key if it holds a value, atomically; allocates nothing.
    ///
    /// @param key the key
    /// @param value the value it must hold; `null` matches nothing
    /// @return `true` if the key was removed
    @Override
    public boolean remove(final int key, final @Nullable Object value) {
        final int i = index(key);
        if (value == null || i < 0) {
            return false;
        }
        for (V current = slot(i); current != null && current.equals(value); current = slot(i)) {
            if (compareAndSet(i, current, null)) {
                size.decrementAndGet();
                return true;
            }
        }
        return false;
    }

    /// Replaces the value of a key if the key is present, atomically; allocates nothing.
    ///
    /// @param key the key
    /// @param value the new value, not `null`
    /// @return the value it replaced, or `null` if the key was absent or outside the range
    /// @throws NullPointerException if `value` is `null`
    @Override
    public @Nullable V replace(final int key, final V value) {
        Objects.requireNonNull(value, "value");
        final int i = index(key);
        if (i < 0) {
            return null;
        }
        for (V current = slot(i); current != null; current = slot(i)) {
            if (compareAndSet(i, current, value)) {
                return current;
            }
        }
        return null;
    }

    /// Replaces the value of a key if it holds a value, atomically; allocates nothing.
    ///
    /// @param key the key
    /// @param oldValue the value it must hold, not `null`
    /// @param newValue the new value, not `null`
    /// @return `true` if the value was replaced
    /// @throws NullPointerException if `oldValue` or `newValue` is `null`
    @Override
    public boolean replace(final int key, final V oldValue, final V newValue) {
        Objects.requireNonNull(oldValue, "oldValue");
        Objects.requireNonNull(newValue, "newValue");
        final int i = index(key);
        if (i < 0) {
            return false;
        }
        for (V current = slot(i); current != null && current.equals(oldValue); current = slot(i)) {
            if (compareAndSet(i, current, newValue)) {
                return true;
            }
        }
        return false;
    }

    /// The value of a key, computing one and putting it if the key is absent. The range is tested before the
    /// function is called. While other threads write the key, the function may be called and its result not stored.
    ///
    /// @param key the key, in the range
    /// @param mappingFunction the function of the key that makes its value
    /// @return the value, or `null` if the key was absent and the function returned `null`
    /// @throws NullPointerException if `mappingFunction` is `null`
    /// @throws IllegalArgumentException if `key` is outside the range
    @Override
    public @Nullable V computeIfAbsent(final int key, final IntFunction<? extends @Nullable V> mappingFunction) {
        Objects.requireNonNull(mappingFunction, "mappingFunction");
        final int i = storeIndex(key);
        final V current = slot(i);
        if (current != null) {
            return current;
        }
        final V value = mappingFunction.apply(key);
        if (value == null) {
            return null;
        }
        final V winner = putIfEmpty(i, value);
        return winner != null ? winner : value;
    }

    /// Computes a key's value after testing the key's range. The result is stored only while the slot still holds the
    /// very value the function was given, compared by reference, as [java.util.concurrent.ConcurrentSkipListMap]
    /// does; else the function is called again on the new value.
    ///
    /// @param key the key, not `null`, in the range
    /// @param remappingFunction the function of the key and its value, or `null` if absent
    /// @return the new value, or `null` if there is none
    /// @throws NullPointerException if `key` or `remappingFunction` is `null`
    /// @throws IllegalArgumentException if `key` is outside the range, before the function is called
    @Override
    public @Nullable V compute(final Integer key,
            final BiFunction<? super Integer, ? super @Nullable V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        final int i = storeIndex(key);
        while (true) {
            final V current = slot(i);
            final V value = remappingFunction.apply(key, current);
            if (transition(i, current, value)) {
                return value;
            }
        }
    }

    /// Recomputes a present key's value, stored only while the slot still holds the very value the function was given,
    /// compared by reference; else the function is called again on the new value.
    ///
    /// @param key the key, not `null`
    /// @param remappingFunction the function of the key and its value
    /// @return the new value, or `null` if the key is absent or was removed
    /// @throws NullPointerException if `key` or `remappingFunction` is `null`
    @Override
    public @Nullable V computeIfPresent(final Integer key,
            final BiFunction<? super Integer, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        final int i = index(key);
        if (i < 0) {
            return null;
        }
        for (V current = slot(i); current != null; current = slot(i)) {
            final V value = remappingFunction.apply(key, current);
            if (transition(i, current, value)) {
                return value;
            }
        }
        return null;
    }

    /// Puts or merges a value after testing the key's range. A merged result is stored only while the slot still
    /// holds the very value the function was given, compared by reference; else the merge is tried again.
    ///
    /// @param key the key, not `null`, in the range
    /// @param value the value to put or merge, not `null`
    /// @param remappingFunction the function of the present value and `value`
    /// @return the new value, or `null` if the key was removed
    /// @throws NullPointerException if `key`, `value` or `remappingFunction` is `null`
    /// @throws IllegalArgumentException if `key` is outside the range, before the function is called
    @Override
    public @Nullable V merge(final Integer key, final V value,
            final BiFunction<? super V, ? super V, ? extends @Nullable V> remappingFunction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(remappingFunction, "remappingFunction");
        final int i = storeIndex(key);
        while (true) {
            final V current = slot(i);
            final V merged = current == null ? value : remappingFunction.apply(current, value);
            if (transition(i, current, merged)) {
                return merged;
            }
        }
    }

    /// Replaces each value with the function's result, each stored only while its slot still holds the very value
    /// the function was given, compared by reference, else recomputed; not atomic as a whole. A `null` result is
    /// refused before it is stored.
    ///
    /// @param function the function of a key and its value
    /// @throws NullPointerException if `function` is `null`, or returns `null`
    @Override
    public void replaceAll(final BiFunction<? super Integer, ? super V, ? extends V> function) {
        Objects.requireNonNull(function, "function");
        for (int i = 0; i < slots.length; i++) {
            for (V current = slot(i); current != null; current = slot(i)) {
                final V value = Objects.requireNonNull(function.apply(minKey + i, current), "value");
                if (compareAndSet(i, current, value)) {
                    break;
                }
            }
        }
    }

    /// Puts every entry of a map. Every key and value is checked for `null`, and every key for the range, before any
    /// is put; an argument that changes while this runs can still be refused partway. Not atomic.
    ///
    /// @param map the entries to put
    /// @throws NullPointerException if `map`, or one of its keys or values, is `null`
    /// @throws IllegalArgumentException if one of the keys is outside the range
    @Override
    public void putAll(final Map<? extends Integer, ? extends V> map) {
        Objects.requireNonNull(map, "map");
        for (final Map.Entry<? extends Integer, ? extends V> e : map.entrySet()) {
            Objects.requireNonNull(e.getKey(), "key");
            Objects.requireNonNull(e.getValue(), "value");
        }
        for (final Map.Entry<? extends Integer, ? extends V> e : map.entrySet()) {
            storeIndex(e.getKey());
        }
        for (final Map.Entry<? extends Integer, ? extends V> e : map.entrySet()) {
            put(e.getKey().intValue(), e.getValue());
        }
    }

    /// The number of keys, never negative: exact when no write is in progress.
    ///
    /// @return the number of keys
    @Override
    public int size() {
        return Math.max(0, size.get());
    }

    /// Removes every key, one slot at a time; not atomic. Allocates nothing.
    ///
    /// @complexity O(range): every slot is read.
    @Override
    public void clear() {
        for (int i = 0; i < slots.length; i++) {
            if (slot(i) != null && swap(i, null) != null) {
                size.decrementAndGet();
            }
        }
    }

    /// Performs an action on each entry, in key order, weakly consistent; allocates nothing but what the action does.
    ///
    /// @param action the action
    /// @throws NullPointerException if `action` is `null`
    /// @complexity O(range): every slot is read.
    @Override
    public void forEach(final IntObjConsumer<? super V> action) {
        Objects.requireNonNull(action, "action");
        for (int i = 0; i < slots.length; i++) {
            final V value = slot(i);
            if (value != null) {
                action.accept(minKey + i, value);
            }
        }
    }

    /// A new cursor over the entries, in key order, weakly consistent. It reports [Spliterator#ORDERED] and
    /// [Spliterator#CONCURRENT].
    ///
    /// @return the cursor
    /// @complexity O(range) for a whole walk: every slot is read.
    @Override
    public IntObjectCursor<V> cursor() {
        return new SlotCursor();
    }

    /// Walks the slots in key order, keeping the key and value of the slot it is on.
    private final class SlotCursor implements IntObjectCursor<V> {
        private int index = -1;
        private @Nullable V current;

        @Override
        public boolean advance() {
            while (++index < slots.length) {
                final V value = slot(index);
                if (value != null) {
                    current = value;
                    return true;
                }
            }
            index = slots.length;
            current = null;
            return false;
        }

        @Override
        public int key() {
            value();
            return minKey + index;
        }

        @Override
        public V value() {
            final V value = current;
            if (value == null) {
                throw new IllegalStateException("the cursor is not on an entry");
            }
            return value;
        }

        @Override
        public int characteristics() {
            return Spliterator.ORDERED | Spliterator.CONCURRENT;
        }
    }
}
