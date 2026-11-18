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

package com.soliscode.common.test.contract.intmap;

import java.util.AbstractSet;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiFunction;
import java.util.function.IntFunction;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.map.AbstractIntObjectMap;
import com.soliscode.common.collection.map.ConcurrentIntObjectArrayMap;
import com.soliscode.common.collection.map.ConcurrentIntObjectMap;
import com.soliscode.common.collection.map.IntObjConsumer;
import com.soliscode.common.collection.map.IntObjectCursor;
import com.soliscode.test.breakable.Break;

/// A [ConcurrentIntObjectMap] that can be broken, one way at a time, so that `IntObjectMapContractCoverageTest` can
/// show that each contract fails when what it checks is wrong. It holds its entries in a
/// [ConcurrentIntObjectArrayMap]; each break is a `public static final` [Break] field; with no break, it is a correct
/// map, and its views and boxed methods are the interfaces' defaults.
///
/// Safe to share between threads, as its delegate is, but for what a break makes unsafe.
public class BreakableIntObjectMap extends AbstractIntObjectMap<String> implements ConcurrentIntObjectMap<String> {

    /// `get(int)` returns `null` for every key.
    public static final Break GET_RETURNS_NULL = new Break("get returns null");
    /// `put(int, V)` returns `null` instead of the value it replaced.
    public static final Break PUT_RETURNS_NULL = new Break("put returns null");
    /// `remove(int)` returns the value and keeps the key.
    public static final Break REMOVE_KEEPS_KEY = new Break("remove keeps the key");
    /// `containsKey(int)` is always `true`.
    public static final Break CONTAINS_KEY_ALWAYS_TRUE = new Break("containsKey is always true");
    /// `getOrDefault(int, V)` returns the default whether the key is present or not.
    public static final Break GET_OR_DEFAULT_IGNORES_VALUE = new Break("getOrDefault always returns the default");
    /// `putIfAbsent(int, V)` puts whether the key is present or not.
    public static final Break PUT_IF_ABSENT_OVERWRITES = new Break("putIfAbsent overwrites");
    /// `remove(int, Object)` compares the values by identity.
    public static final Break REMOVE_IF_EQUAL_BY_IDENTITY = new Break("remove(key, value) compares by identity");
    /// `replace(int, V)` puts an absent key.
    public static final Break REPLACE_PUTS_ABSENT = new Break("replace(key, value) puts an absent key");
    /// `computeIfAbsent(int, IntFunction)` calls the function and puts its value whether the key is present or not.
    public static final Break COMPUTE_IF_ABSENT_OVERWRITES = new Break("computeIfAbsent overwrites");
    /// `forEach(IntObjConsumer)` skips the first entry.
    public static final Break FOR_EACH_SKIPS_FIRST = new Break("forEach skips the first entry");
    /// A cursor's `key` and `value` answer before the first `advance`.
    public static final Break CURSOR_READS_BEFORE_ADVANCE = new Break("a cursor reads before advance");
    /// The key set's spliterator is `AbstractSet`'s, which is `SIZED`.
    public static final Break KEY_SET_SIZED = new Break("the key set's spliterator is SIZED");
    /// The entry set's `removeIf` removes by key.
    public static final Break ENTRY_SET_REMOVE_IF_BY_KEY = new Break("entrySet().removeIf removes by key");
    /// `putAll` puts its entries in order until it meets a `null`.
    public static final Break PUT_ALL_STOPS_AT_NULL = new Break("putAll stops at a null, keeping the entries before");
    /// `hashCode` sums the values' hash codes, leaving out the keys.
    public static final Break HASH_CODE_IGNORES_KEYS = new Break("hashCode leaves out the keys");
    /// `merge` puts the value given whether the key is present or not.
    public static final Break MERGE_IGNORES_FUNCTION = new Break("merge ignores its function");
    /// `put(int, V)` reads, waits for another call, then puts, returning what it read.
    public static final Break PUT_NOT_ATOMIC = new Break("put reads, then puts");
    /// `remove(int, Object)` reads, compares, waits for another call, then removes by key.
    public static final Break REMOVE_IF_EQUAL_NOT_ATOMIC = new Break("remove(key, value) reads, then removes");
    /// `putIfAbsent(int, V)` reads, waits for another call, then puts.
    public static final Break PUT_IF_ABSENT_NOT_ATOMIC = new Break("putIfAbsent reads, then puts");
    /// `computeIfAbsent(int, IntFunction)` reads, calls the function, waits for another call, then puts and returns
    /// its own value.
    public static final Break COMPUTE_IF_ABSENT_NOT_ATOMIC = new Break("computeIfAbsent reads, then puts");
    /// A cursor throws [ConcurrentModificationException] if the map was written since it was made.
    public static final Break CURSOR_FAIL_FAST = new Break("a cursor is fail-fast");

    /// The longest one wait of a non-atomic break lasts.
    private static final long WAIT_MILLIS = 20;
    /// The most a map's waits take in all, so that a sequential contract run with such a break is not slowed much.
    private static final long BUDGET_MILLIS = 2_000;

    private final Set<Break> breaks;
    private final ConcurrentIntObjectArrayMap<String> delegate;
    private final AtomicLong writes = new AtomicLong();
    private final AtomicLong arrivals = new AtomicLong();
    private final AtomicLong waitedNanos = new AtomicLong();

    /// Makes an empty map of the keys from `minKey` to `maxKey` with the given breaks.
    ///
    /// @param breaksArg the breaks
    /// @param minKey the least key
    /// @param maxKey the greatest key
    public BreakableIntObjectMap(final Set<Break> breaksArg, final int minKey, final int maxKey) {
        this.breaks = Set.copyOf(breaksArg);
        this.delegate = new ConcurrentIntObjectArrayMap<>(minKey, maxKey);
    }

    private boolean has(final Break b) {
        return breaks.contains(b);
    }

    /// Yields until another call arrives, at most [#WAIT_MILLIS], and not at all once the map's waits have taken
    /// [#BUDGET_MILLIS].
    private void awaitAnother() {
        final long noted = arrivals.incrementAndGet();
        if (waitedNanos.get() >= TimeUnit.MILLISECONDS.toNanos(BUDGET_MILLIS)) {
            return;
        }
        final long start = System.nanoTime();
        final long limit = TimeUnit.MILLISECONDS.toNanos(WAIT_MILLIS);
        while (arrivals.get() <= noted && System.nanoTime() - start < limit) {
            Thread.yield();
        }
        waitedNanos.addAndGet(System.nanoTime() - start);
    }

    @Override
    public @Nullable String get(final int key) {
        return has(GET_RETURNS_NULL) ? null : delegate.get(key);
    }

    @Override
    public @Nullable String put(final int key, final String value) {
        writes.incrementAndGet();
        if (has(PUT_NOT_ATOMIC) && value != null) {
            final String current = delegate.get(key);
            awaitAnother();
            delegate.put(key, value);
            return current;
        }
        final String old = delegate.put(key, value);
        return has(PUT_RETURNS_NULL) ? null : old;
    }

    @Override
    public @Nullable String remove(final int key) {
        writes.incrementAndGet();
        return has(REMOVE_KEEPS_KEY) ? delegate.get(key) : delegate.remove(key);
    }

    @Override
    public boolean containsKey(final int key) {
        return has(CONTAINS_KEY_ALWAYS_TRUE) || delegate.containsKey(key);
    }

    @Override
    public @Nullable String getOrDefault(final int key, final @Nullable String defaultValue) {
        return has(GET_OR_DEFAULT_IGNORES_VALUE) ? defaultValue : delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public @Nullable String putIfAbsent(final int key, final String value) {
        if (has(PUT_IF_ABSENT_OVERWRITES)) {
            return delegate.put(key, value);
        }
        if (has(PUT_IF_ABSENT_NOT_ATOMIC) && value != null) {
            final String current = delegate.get(key);
            awaitAnother();
            if (current == null) {
                delegate.put(key, value);
            }
            return current;
        }
        return delegate.putIfAbsent(key, value);
    }

    @Override
    public boolean remove(final int key, final @Nullable Object value) {
        if (has(REMOVE_IF_EQUAL_BY_IDENTITY)) {
            final String current = delegate.get(key);
            return current != null && current == value && delegate.remove(key, value);
        }
        if (has(REMOVE_IF_EQUAL_NOT_ATOMIC) && value != null) {
            final String current = delegate.get(key);
            if (current == null || !current.equals(value)) {
                return false;
            }
            awaitAnother();
            delegate.remove(key);
            return true;
        }
        return delegate.remove(key, value);
    }

    @Override
    public @Nullable String replace(final int key, final String value) {
        return has(REPLACE_PUTS_ABSENT) && value != null ? delegate.put(key, value) : delegate.replace(key, value);
    }

    @Override
    public boolean replace(final int key, final String oldValue, final String newValue) {
        return delegate.replace(key, oldValue, newValue);
    }

    @Override
    public @Nullable String computeIfAbsent(final int key,
            final IntFunction<? extends @Nullable String> mappingFunction) {
        if (has(COMPUTE_IF_ABSENT_OVERWRITES) && mappingFunction != null) {
            final String value = mappingFunction.apply(key);
            if (value != null) {
                delegate.put(key, value);
            }
            return value;
        }
        if (has(COMPUTE_IF_ABSENT_NOT_ATOMIC) && mappingFunction != null && delegate.get(key) == null) {
            final String value = mappingFunction.apply(key);
            awaitAnother();
            if (value != null) {
                delegate.put(key, value);
            }
            return value;
        }
        return delegate.computeIfAbsent(key, mappingFunction);
    }

    @Override
    public @Nullable String compute(final Integer key,
            final BiFunction<? super Integer, ? super @Nullable String, ? extends @Nullable String> remappingFunction) {
        return delegate.compute(key, remappingFunction);
    }

    @Override
    public @Nullable String merge(final Integer key, final String value,
            final BiFunction<? super String, ? super String, ? extends @Nullable String> remappingFunction) {
        if (has(MERGE_IGNORES_FUNCTION) && key != null && value != null && remappingFunction != null) {
            delegate.put(key, value);
            return value;
        }
        return delegate.merge(key, value, remappingFunction);
    }

    @Override
    public void putAll(final Map<? extends Integer, ? extends String> map) {
        if (has(PUT_ALL_STOPS_AT_NULL) && map != null) {
            for (final Map.Entry<? extends Integer, ? extends String> e : map.entrySet()) {
                put(e.getKey(), e.getValue());
            }
            return;
        }
        delegate.putAll(map);
    }

    @Override
    public int size() {
        return delegate.size();
    }

    @Override
    public void clear() {
        writes.incrementAndGet();
        delegate.clear();
    }

    @Override
    public void forEach(final IntObjConsumer<? super String> action) {
        if (has(FOR_EACH_SKIPS_FIRST) && action != null) {
            final boolean[] first = {true};
            delegate.forEach((k, v) -> {
                if (!first[0]) {
                    action.accept(k, v);
                }
                first[0] = false;
            });
            return;
        }
        delegate.forEach(action);
    }

    @Override
    public IntObjectCursor<String> cursor() {
        final IntObjectCursor<String> inner = delegate.cursor();
        if (has(CURSOR_READS_BEFORE_ADVANCE)) {
            return new IntObjectCursor<>() {
                private boolean moved;

                @Override
                public boolean advance() {
                    moved = true;
                    return inner.advance();
                }

                @Override
                public int key() {
                    return moved ? inner.key() : 0;
                }

                @Override
                public String value() {
                    return moved ? inner.value() : "";
                }
            };
        }
        if (has(CURSOR_FAIL_FAST)) {
            final long made = writes.get();
            return new IntObjectCursor<>() {
                @Override
                public boolean advance() {
                    if (writes.get() != made) {
                        throw new ConcurrentModificationException();
                    }
                    return inner.advance();
                }

                @Override
                public int key() {
                    return inner.key();
                }

                @Override
                public String value() {
                    return inner.value();
                }
            };
        }
        return inner;
    }

    @Override
    public Set<Integer> keySet() {
        final Set<Integer> keys = ConcurrentIntObjectMap.super.keySet();
        if (!has(KEY_SET_SIZED)) {
            return keys;
        }
        return new AbstractSet<>() {
            @Override
            public Iterator<Integer> iterator() {
                return keys.iterator();
            }

            @Override
            public int size() {
                return keys.size();
            }
        };
    }

    @Override
    public Set<Map.Entry<Integer, String>> entrySet() {
        final Set<Map.Entry<Integer, String>> entries = ConcurrentIntObjectMap.super.entrySet();
        if (!has(ENTRY_SET_REMOVE_IF_BY_KEY)) {
            return entries;
        }
        return new AbstractSet<>() {
            @Override
            public Iterator<Map.Entry<Integer, String>> iterator() {
                return entries.iterator();
            }

            @Override
            public int size() {
                return entries.size();
            }

            @Override
            public boolean removeIf(final Predicate<? super Map.Entry<Integer, String>> filter) {
                boolean changed = false;
                for (final Map.Entry<Integer, String> e : List.copyOf(entries)) {
                    if (filter.test(e) && delegate.remove(e.getKey().intValue()) != null) {
                        changed = true;
                    }
                }
                return changed;
            }
        };
    }

    @Override
    public int hashCode() {
        if (!has(HASH_CODE_IGNORES_KEYS)) {
            return super.hashCode();
        }
        int hash = 0;
        for (final String v : values()) {
            hash += v.hashCode();
        }
        return hash;
    }

    @Override
    public boolean equals(final @Nullable Object o) {
        return super.equals(o);
    }
}
