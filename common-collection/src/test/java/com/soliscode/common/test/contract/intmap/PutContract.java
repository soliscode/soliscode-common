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

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [put(int, Object)][IntObjectMap#put(int, Object)] and the boxed
/// [put(Integer, Object)][IntObjectMap#put(Integer, Object)]: the value it replaced, the size, a `null` key or value
/// refused naming it, and a key the map cannot hold refused with [IllegalArgumentException] naming `key`.
///
/// @param <M> the type of map
public interface PutContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `put` returns `null` for a new key and the old value for a present one, and counts each new key.
    @Test
    @DisplayName("put returns the value it replaced and counts new keys")
    default void putReturnsReplacedValue() {
        final M map = emptyMap();
        assertThat(map.put(key(0), value(key(0)))).isNull();
        assertThat(map.put(Integer.valueOf(key(1)), value(key(1)))).isNull();
        assertThat(map.size()).isEqualTo(2);
        assertThat(map.put(key(0), otherValue(key(0)))).isEqualTo(value(key(0)));
        assertThat(map.put(Integer.valueOf(key(1)), otherValue(key(1)))).isEqualTo(value(key(1)));
        assertThat(map.size()).isEqualTo(2);
        assertThat(map.get(key(0))).isEqualTo(otherValue(key(0)));
    }

    /// Tests that `put` refuses a `null` value and a `null` key, and leaves the map as it was.
    @Test
    @DisplayName("put refuses a null value naming value, and a null key naming key")
    default void putRefusesNulls() {
        final M map = mapOf(1);
        assertNullRefused("value", () -> map.put(key(0), null));
        assertNullRefused("value", () -> map.put(key(1), null));
        assertNullRefused("key", () -> map.put((Integer) null, value(0)));
        assertThat(map).isEqualTo(expectedOf(1));
    }

    /// Tests that `put` refuses a key the map cannot hold, naming `key`, and leaves the map as it was.
    @Test
    @DisplayName("put refuses a key the map cannot hold with IllegalArgumentException naming key")
    default void putRefusesUnstorableKey() {
        final M map = mapOf(1);
        unstorableKey().ifPresent(k -> assertThatThrownBy(() -> map.put(k, value(k)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageStartingWith("key: " + k));
        assertThat(map).isEqualTo(expectedOf(1));
    }
}
