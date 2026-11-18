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

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [compute][IntObjectMap#compute(Integer, java.util.function.BiFunction)],
/// [computeIfPresent][IntObjectMap#computeIfPresent(Integer, java.util.function.BiFunction)] and
/// [merge][IntObjectMap#merge(Integer, Object, java.util.function.BiFunction)]: `Map`'s results, a `null`
/// result removing the key, every `null` argument refused naming it, and a key the map cannot hold refused before the
/// function is called.
///
/// @param <M> the type of map
public interface ComputeContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `compute` computes from a present value or from absence, and removes on `null`.
    @Test
    @DisplayName("compute computes from the value or its absence, and removes on null")
    default void computeComputesNewValue() {
        final M map = mapOf(1);
        assertThat(map.compute(key(0), (k, v) -> v + "!")).isEqualTo(value(key(0)) + "!");
        assertThat(map.compute(key(1), (k, v) -> v == null ? value(k) : "x")).isEqualTo(value(key(1)));
        assertThat(map.compute(key(0), (k, v) -> null)).isNull();
        assertThat(map.compute(key(2), (k, v) -> null)).isNull();
        assertThat(map).isEqualTo(Map.of(key(1), value(key(1))));
    }

    /// Tests that `computeIfPresent` changes only a present key, and removes on `null`.
    @Test
    @DisplayName("computeIfPresent changes only a present key, and removes on null")
    default void computeIfPresentChangesPresentKey() {
        final M map = mapOf(2);
        final AtomicInteger calls = new AtomicInteger();
        assertThat(map.computeIfPresent(key(2), (k, v) -> {
            calls.incrementAndGet();
            return "x";
        })).isNull();
        assertThat(calls).hasValue(0);
        assertThat(map.computeIfPresent(key(0), (k, v) -> otherValue(k))).isEqualTo(otherValue(key(0)));
        assertThat(map.computeIfPresent(key(1), (k, v) -> null)).isNull();
        assertThat(map).isEqualTo(Map.of(key(0), otherValue(key(0))));
    }

    /// Tests that `merge` puts an absent key's value, merges a present one, and removes on `null`.
    @Test
    @DisplayName("merge puts, merges, and removes on null")
    default void mergeMergesValue() {
        final M map = mapOf(2);
        assertThat(map.merge(key(2), value(key(2)), (a, b) -> "x")).isEqualTo(value(key(2)));
        assertThat(map.merge(key(0), "!", (a, b) -> a + b)).isEqualTo(value(key(0)) + "!");
        assertThat(map.merge(key(1), "!", (a, b) -> null)).isNull();
        assertThat(map).hasSize(2).containsEntry(key(2), value(key(2)));
    }

    /// Tests that the three refuse each `null` argument, naming it, and a key the map cannot hold before the
    /// function is called.
    @Test
    @DisplayName("compute, computeIfPresent and merge refuse nulls, and an unstorable key before the function")
    default void computeRefusesBadArguments() {
        final M map = mapOf(1);
        assertNullRefused("key", () -> map.compute(null, (k, v) -> v));
        assertNullRefused("remappingFunction", () -> map.compute(key(0), null));
        assertNullRefused("key", () -> map.computeIfPresent(null, (k, v) -> v));
        assertNullRefused("remappingFunction", () -> map.computeIfPresent(key(0), null));
        assertNullRefused("key", () -> map.merge(null, "x", (a, b) -> a));
        assertNullRefused("value", () -> map.merge(key(0), null, (a, b) -> a));
        assertNullRefused("remappingFunction", () -> map.merge(key(0), "x", null));
        final AtomicInteger calls = new AtomicInteger();
        unstorableKey().ifPresent(k -> {
            assertThatThrownBy(() -> map.compute(k, (x, v) -> {
                calls.incrementAndGet();
                return null;
            })).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> map.merge(k, "x", (a, b) -> {
                calls.incrementAndGet();
                return a;
            })).isInstanceOf(IllegalArgumentException.class);
        });
        assertThat(calls).hasValue(0);
        assertThat(map).isEqualTo(expectedOf(1));
    }
}
