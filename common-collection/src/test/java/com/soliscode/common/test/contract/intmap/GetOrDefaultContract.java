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

/// Contract for [getOrDefault(int, Object)][IntObjectMap#getOrDefault(int, Object)] and the boxed
/// [getOrDefault(Object, Object)][IntObjectMap#getOrDefault(Object, Object)]: the value if the key is present, else
/// the default.
///
/// @param <M> the type of map
public interface GetOrDefaultContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `getOrDefault` returns the value of a present key and the default for an absent one.
    @Test
    @DisplayName("getOrDefault returns the value, or the default if the key is absent")
    default void getOrDefaultReturnsValueOrDefault() {
        final M map = mapOf(1);
        assertThat(map.getOrDefault(key(0), "d")).isEqualTo(value(key(0)));
        assertThat(map.getOrDefault((Object) key(0), "d")).isEqualTo(value(key(0)));
        assertThat(map.getOrDefault(key(1), "d")).isEqualTo("d");
        assertThat(map.getOrDefault((Object) key(1), "d")).isEqualTo("d");
        assertThat(map.getOrDefault(key(1), null)).isNull();
        assertThat(map.getOrDefault((Object) "v0", "d")).isEqualTo("d");
    }

    /// Tests that the boxed `getOrDefault` refuses a `null` key, naming it.
    @Test
    @DisplayName("getOrDefault(null, d) throws NullPointerException naming key")
    default void getOrDefaultRefusesNullKey() {
        final M map = mapOf(1);
        assertNullRefused("key", () -> map.getOrDefault((Object) null, "d"));
    }
}
