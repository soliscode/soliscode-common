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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [remove(int, Object)][IntObjectMap#remove(int, Object)] and the boxed
/// [remove(Object, Object)][IntObjectMap#remove(Object, Object)]: a key is removed only while it holds a value equal
/// to the one given; an absent key or a `null` value matches nothing.
///
/// @param <M> the type of map
public interface RemoveIfEqualContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `remove(key, value)` removes a key holding an equal value, a different instance.
    @Test
    @DisplayName("remove(key, value) removes a key holding an equal value")
    default void removeIfEqualRemovesEqualValue() {
        final M map = mapOf(3);
        assertThat(map.remove(key(0), value(key(0)))).isTrue();
        assertThat(map.remove((Object) key(1), value(key(1)))).isTrue();
        assertThat(map).isEqualTo(Map.of(key(2), value(key(2))));
    }

    /// Tests that `remove(key, value)` leaves the map as it was for another value, an absent key and `null`.
    @Test
    @DisplayName("remove(key, value) is false for another value, an absent key and null")
    default void removeIfEqualKeepsOtherValue() {
        final M map = mapOf(1);
        assertThat(map.remove(key(0), otherValue(key(0)))).isFalse();
        assertThat(map.remove(key(1), value(key(1)))).isFalse();
        assertThat(map.remove(key(0), null)).isFalse();
        assertThat(map.remove((Object) key(0), null)).isFalse();
        assertThat(map.remove((Object) "v0", value(key(0)))).isFalse();
        unstorableKey().ifPresent(k -> assertThat(map.remove(k, value(k))).isFalse());
        assertThat(map).isEqualTo(expectedOf(1));
        assertNullRefused("key", () -> map.remove(null, value(key(0))));
    }
}
