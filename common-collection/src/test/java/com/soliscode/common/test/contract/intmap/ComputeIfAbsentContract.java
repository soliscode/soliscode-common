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

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.IntFunction;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [computeIfAbsent(int, IntFunction)][IntObjectMap#computeIfAbsent(int, IntFunction)] and the boxed
/// [computeIfAbsent(Integer, Function)][IntObjectMap#computeIfAbsent(Integer, Function)]: a present key's value
/// returned without calling the function, an absent key's computed and put, a `null` result putting nothing, and a
/// key the map cannot hold refused before the function is called.
///
/// @param <M> the type of map
public interface ComputeIfAbsentContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `computeIfAbsent` returns a present value without calling the function.
    @Test
    @DisplayName("computeIfAbsent returns a present value without calling the function")
    default void computeIfAbsentKeepsPresentValue() {
        final M map = mapOf(1);
        final AtomicInteger calls = new AtomicInteger();
        final IntFunction<String> f = k -> {
            calls.incrementAndGet();
            return otherValue(k);
        };
        final Function<Integer, String> g = k -> f.apply(k);
        assertThat(map.computeIfAbsent(key(0), f)).isEqualTo(value(key(0)));
        assertThat(map.computeIfAbsent(Integer.valueOf(key(0)), g)).isEqualTo(value(key(0)));
        assertThat(calls).hasValue(0);
        assertThat(map).isEqualTo(expectedOf(1));
    }

    /// Tests that `computeIfAbsent` puts and returns the function's value for an absent key, and nothing for `null`.
    @Test
    @DisplayName("computeIfAbsent puts the function's value, and nothing for null")
    default void computeIfAbsentPutsComputedValue() {
        final M map = emptyMap();
        assertThat(map.computeIfAbsent(key(0), IntObjectMapContractSupport::value)).isEqualTo(value(key(0)));
        assertThat(map.computeIfAbsent(Integer.valueOf(key(1)), k -> value(k))).isEqualTo(value(key(1)));
        assertThat(map.computeIfAbsent(key(2), k -> null)).isNull();
        assertThat(map.computeIfAbsent(Integer.valueOf(key(3)), k -> null)).isNull();
        assertThat(map).isEqualTo(expectedOf(2));
    }

    /// Tests that `computeIfAbsent` refuses a `null` function or key, and a key the map cannot hold before calling the
    /// function.
    @Test
    @DisplayName("computeIfAbsent refuses a null function or key, and an unstorable key before the function")
    default void computeIfAbsentRefusesBadArguments() {
        final M map = emptyMap();
        assertNullRefused("mappingFunction", () -> map.computeIfAbsent(key(0), (IntFunction<String>) null));
        assertNullRefused("mappingFunction",
                () -> map.computeIfAbsent(Integer.valueOf(key(0)), (Function<Integer, String>) null));
        assertNullRefused("key", () -> map.computeIfAbsent((Integer) null, k -> value(0)));
        final AtomicInteger calls = new AtomicInteger();
        unstorableKey().ifPresent(k -> assertThatThrownBy(() -> map.computeIfAbsent(k, x -> {
            calls.incrementAndGet();
            return value(x);
        })).isInstanceOf(IllegalArgumentException.class).hasMessageStartingWith("key: " + k));
        assertThat(calls).hasValue(0);
        assertThat(map).isEmpty();
    }
}
