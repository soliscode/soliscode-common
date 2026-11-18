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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [get(int)][IntObjectMap#get(int)] and the boxed [get(Object)][IntObjectMap#get(Object)]: the value
/// put, `null` for an absent key, a key the map cannot hold or a key that is not an `Integer`, and a `null` key
/// refused naming it.
///
/// @param <M> the type of map
public interface GetContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `get` returns the value put for each key, by `int` and by `Integer`.
    @Test
    @DisplayName("get(int) and get(Object) return the value put for each key")
    default void getReturnsValuePut() {
        final M map = mapOf(4);
        for (int i = 0; i < 4; i++) {
            final int k = key(i);
            assertThat(map.get(k)).as("get(%d)", k).isEqualTo(value(k));
            assertThat(map.get(Integer.valueOf(k))).as("get(Integer %d)", k).isEqualTo(value(k));
        }
    }

    /// Tests that `get` returns `null` for an absent key, a key the map cannot hold, and a key of another type.
    @Test
    @DisplayName("get returns null for an absent key, one the map cannot hold, and one that is not an Integer")
    default void getReturnsNullWhenAbsent() {
        final M map = mapOf(3);
        assertThat(map.get(key(3))).isNull();
        assertThat(map.get((Object) key(3))).isNull();
        unstorableKey().ifPresent(k -> assertThat(map.get(k)).as("get(%d), outside the map", k).isNull());
        assertThat(map.get((Object) "v1")).isNull();
    }

    /// Tests that the boxed `get` refuses a `null` key, naming it.
    @Test
    @DisplayName("get(null) throws NullPointerException naming key")
    default void getRefusesNullKey() {
        final M map = mapOf(1);
        assertNullRefused("key", () -> map.get((Object) null));
    }
}
