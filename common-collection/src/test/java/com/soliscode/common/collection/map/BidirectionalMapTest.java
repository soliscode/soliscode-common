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

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/// `BidirectionalMap.computeKeyIfAbsent` computes a key from a value, so its function goes from value to key (#10).
/// `BidirectionalMap` has no implementation here, so the tests check the signature, and run the default
/// `computeKey` on a minimal map of the tests' own.
@DisplayName("BidirectionalMap")
public class BidirectionalMapTest {

    /// The shape of `computeKeyIfAbsent` on a `BidirectionalMap<String, Integer>`: compiles only if the method takes
    /// a function from `Integer` to `String`.
    @FunctionalInterface
    private interface ComputeKeyIfAbsent {
        String apply(BidirectionalMap<String, Integer> map, Integer value,
                     Function<? super Integer, ? extends String> mappingFunction);
    }

    @Test
    @DisplayName("computeKeyIfAbsent takes a function from value to key")
    public void computeKeyIfAbsentTakesFunctionFromValueToKey() throws NoSuchMethodException {
        final Type parameter = BidirectionalMap.class
                .getMethod("computeKeyIfAbsent", Object.class, Function.class)
                .getGenericParameterTypes()[1];

        assertThat(parameter).isInstanceOf(ParameterizedType.class);
        final Type[] arguments = ((ParameterizedType) parameter).getActualTypeArguments();
        assertThat(typeVariableName(((WildcardType) arguments[0]).getLowerBounds()[0])).isEqualTo("V");
        assertThat(typeVariableName(((WildcardType) arguments[1]).getUpperBounds()[0])).isEqualTo("K");
    }

    @Test
    @DisplayName("computeKeyIfAbsent binds to a function from value to key")
    public void computeKeyIfAbsentBindsToFunctionFromValueToKey() {
        final ComputeKeyIfAbsent method = BidirectionalMap::computeKeyIfAbsent;

        assertThat(method).isNotNull();
    }

    private static String typeVariableName(final Type type) {
        assertThat(type).isInstanceOf(TypeVariable.class);
        return ((TypeVariable<?>) type).getName();
    }

    /// A minimal bidirectional map on a [HashMap], for the default methods: a value has at most one key.
    private static final class HashBidirectionalMap<K, V> extends HashMap<K, V> implements BidirectionalMap<K, V> {
        @Override
        public V put(final K key, final V value) {
            removeValue(value);
            return super.put(key, value);
        }

        @Override
        public K getKey(final Object value) {
            return getKeyOrDefault(value, null);
        }

        @Override
        public void removeValue(final Object value) {
            entrySet().removeIf(e -> Objects.equals(e.getValue(), value));
        }

        @Override
        public Set<V> valueSet() {
            return Set.copyOf(values());
        }

        @Override
        public K getKeyOrDefault(final Object value, final K defaultKey) {
            for (final Map.Entry<K, V> e : entrySet()) {
                if (Objects.equals(e.getValue(), value)) {
                    return e.getKey();
                }
            }
            return defaultKey;
        }

        @Override
        public boolean replaceKey(final V value, final K oldKey, final K newKey) {
            throw new UnsupportedOperationException();
        }

        @Override
        public K computeKeyIfAbsent(final V value, final Function<? super V, ? extends K> mappingFunction) {
            throw new UnsupportedOperationException();
        }

        @Override
        public K computeKeyIfPresent(final V value,
                                     final BiFunction<? super V, ? super K, ? extends K> remappingFunction) {
            throw new UnsupportedOperationException();
        }
    }

    @Test
    @DisplayName("computeKey maps the value to the key computed, and removes its mapping when it computes null")
    public void computeKeyMapsOrRemovesTheValue() {
        final BidirectionalMap<String, Integer> map = new HashBidirectionalMap<>();
        map.put("one", 1);

        assertThat(map.computeKey(1, (v, k) -> k + "!")).isEqualTo("one!");
        assertThat(map).containsExactly(Map.entry("one!", 1));
        assertThat(map.computeKey(2, (v, k) -> k == null ? "two" : "unexpected")).isEqualTo("two");
        assertThat(map.computeKey(1, (v, k) -> null)).isNull();
        assertThat(map).containsOnlyKeys("two");
        assertThat(map.computeKey(3, (v, k) -> null)).isNull();
        assertThat(map).containsOnlyKeys("two");
        map.put(null, 4);
        assertThat(map.computeKey(4, (v, k) -> null)).isNull();
        assertThat(map).containsOnlyKeys("two");
    }
}
