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

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import com.soliscode.common.test.contract.intmap.ConcurrentIntObjectMapContract;
import com.soliscode.common.test.contract.intmap.IntObjectMapContract;

/// Runs [ConcurrentIntObjectMapContract] on [ConcurrentIntObjectArrayMap] over four ranges: soliscode-market's
/// order-entry ids, a range around zero, and the ranges at each end of `int` (int-object-map.md section 5). It also
/// runs the contracts on two maps that implement only the interfaces' abstract methods, so that the interfaces'
/// defaults, which `ConcurrentIntObjectArrayMap` overrides, are checked too: [IntObjectMapContract] on a
/// [MinimalIntObjectMap], and [ConcurrentIntObjectMapContract] on a [MinimalConcurrentIntObjectMap].
@DisplayName("IntObjectMap contracts on ConcurrentIntObjectArrayMap")
public class IntObjectMapContractTest {

    /// The most keys a contract writes.
    private static final int KEYS = 512;
    /// Keys from 0, for the minimal maps.
    private static final int[] MINIMAL_KEYS = IntStream.range(0, KEYS).toArray();

    /// Makes the test.
    public IntObjectMapContractTest() {
        super();
    }

    /// The contract on a map of the keys from `minKey` to `maxKey`, writing [#KEYS] of them spread over the range,
    /// both ends among them.
    abstract static class Base implements ConcurrentIntObjectMapContract<ConcurrentIntObjectArrayMap<String>> {
        private final int minKey;
        private final int maxKey;
        private final int[] keys;

        Base(final int minKeyArg, final int maxKeyArg) {
            this.minKey = minKeyArg;
            this.maxKey = maxKeyArg;
            final long span = (long) maxKeyArg - minKeyArg;
            this.keys = IntStream.range(0, KEYS).map(i -> (int) (minKeyArg + span * i / (KEYS - 1))).toArray();
        }

        @Override
        public ConcurrentIntObjectArrayMap<String> emptyMap() {
            return new ConcurrentIntObjectArrayMap<>(minKey, maxKey);
        }

        @Override
        public int[] keys() {
            return keys.clone();
        }

        @Override
        public OptionalInt unstorableKey() {
            return maxKey < Integer.MAX_VALUE ? OptionalInt.of(maxKey + 1) : OptionalInt.of(minKey - 1);
        }
    }

    @Nested
    @DisplayName("order-entry ids, 1 to 65,535")
    class OrderEntry extends Base {
        OrderEntry() {
            super(1, 0xFFFF);
        }
    }

    @Nested
    @DisplayName("around zero, -1,000 to 1,000")
    class AroundZero extends Base {
        AroundZero() {
            super(-1_000, 1_000);
        }
    }

    @Nested
    @DisplayName("at the top of int")
    class Top extends Base {
        Top() {
            super(Integer.MAX_VALUE - 4_095, Integer.MAX_VALUE);
        }
    }

    @Nested
    @DisplayName("at the bottom of int")
    class Bottom extends Base {
        Bottom() {
            super(Integer.MIN_VALUE, Integer.MIN_VALUE + 4_095);
        }
    }

    /// An [IntObjectMap] on a [LinkedHashMap] with only `IntObjectMap`'s abstract methods, so that every other method
    /// is the interface's default. Not safe to share between threads.
    static final class MinimalIntObjectMap extends AbstractIntObjectMap<String> {
        private final Map<Integer, String> map = new LinkedHashMap<>();

        @Override
        public @Nullable String get(final int key) {
            return map.get(key);
        }

        @Override
        public @Nullable String put(final int key, final String value) {
            return map.put(key, Objects.requireNonNull(value, "value"));
        }

        @Override
        public @Nullable String remove(final int key) {
            return map.remove(key);
        }

        @Override
        public IntObjectCursor<String> cursor() {
            final Iterator<Map.Entry<Integer, String>> it = map.entrySet().iterator();
            return new IntObjectCursor<>() {
                private Map.@Nullable Entry<Integer, String> current;

                @Override
                public boolean advance() {
                    current = it.hasNext() ? it.next() : null;
                    return current != null;
                }

                @Override
                public int key() {
                    return entry().getKey();
                }

                @Override
                public String value() {
                    return entry().getValue();
                }

                private Map.Entry<Integer, String> entry() {
                    final Map.Entry<Integer, String> e = current;
                    if (e == null) {
                        throw new IllegalStateException("not on an entry");
                    }
                    return e;
                }
            };
        }

        @Override
        public int size() {
            return map.size();
        }

        @Override
        public void clear() {
            map.clear();
        }
    }

    /// A [ConcurrentIntObjectMap] with only the interfaces' abstract methods, on a [ConcurrentIntObjectArrayMap], so
    /// that every other method is `ConcurrentIntObjectMap`'s or `IntObjectMap`'s default.
    static final class MinimalConcurrentIntObjectMap extends AbstractIntObjectMap<String>
            implements ConcurrentIntObjectMap<String> {
        private final ConcurrentIntObjectArrayMap<String> slots;

        MinimalConcurrentIntObjectMap(final int minKey, final int maxKey) {
            this.slots = new ConcurrentIntObjectArrayMap<>(minKey, maxKey);
        }

        @Override
        public @Nullable String get(final int key) {
            return slots.get(key);
        }

        @Override
        public @Nullable String put(final int key, final String value) {
            return slots.put(key, value);
        }

        @Override
        public @Nullable String remove(final int key) {
            return slots.remove(key);
        }

        @Override
        public @Nullable String putIfAbsent(final int key, final String value) {
            return slots.putIfAbsent(key, value);
        }

        @Override
        public boolean remove(final int key, final @Nullable Object value) {
            return slots.remove(key, value);
        }

        @Override
        public @Nullable String replace(final int key, final String value) {
            return slots.replace(key, value);
        }

        @Override
        public boolean replace(final int key, final String oldValue, final String newValue) {
            return slots.replace(key, oldValue, newValue);
        }

        @Override
        public IntObjectCursor<String> cursor() {
            return slots.cursor();
        }

        @Override
        public int size() {
            return slots.size();
        }

        @Override
        public void clear() {
            slots.clear();
        }
    }

    @Nested
    @DisplayName("a minimal IntObjectMap, on the defaults")
    class Minimal implements IntObjectMapContract<MinimalIntObjectMap> {
        @Override
        public MinimalIntObjectMap emptyMap() {
            return new MinimalIntObjectMap();
        }

        @Override
        public int[] keys() {
            return MINIMAL_KEYS.clone();
        }

        @Override
        public OptionalInt unstorableKey() {
            return OptionalInt.empty();
        }
    }

    @Nested
    @DisplayName("a minimal ConcurrentIntObjectMap, on the defaults")
    class MinimalConcurrent implements ConcurrentIntObjectMapContract<MinimalConcurrentIntObjectMap> {
        @Override
        public MinimalConcurrentIntObjectMap emptyMap() {
            return new MinimalConcurrentIntObjectMap(0, KEYS - 1);
        }

        @Override
        public int[] keys() {
            return MINIMAL_KEYS.clone();
        }

        @Override
        public OptionalInt unstorableKey() {
            return OptionalInt.empty();
        }
    }
}
