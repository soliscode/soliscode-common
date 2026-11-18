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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for the methods over the whole map, [putAll][IntObjectMap#putAll(Map)],
/// [replaceAll][IntObjectMap#replaceAll(java.util.function.BiFunction)],
/// [containsValue][IntObjectMap#containsValue(Object)], [isEmpty][IntObjectMap#isEmpty()], `size` and `clear`:
/// each entry put or replaced, a `null` refused before anything is stored, and `null` matching no value.
///
/// @param <M> the type of map
public interface BulkContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `putAll` puts each entry, and that `size`, `isEmpty` and `clear` agree with it.
    @Test
    @DisplayName("putAll puts each entry; size, isEmpty and clear agree")
    default void putAllPutsEachEntry() {
        final M map = emptyMap();
        assertThat(map.isEmpty()).isTrue();
        map.putAll(expectedOf(4));
        assertThat(map).isEqualTo(expectedOf(4));
        assertThat(map.size()).isEqualTo(4);
        assertThat(map.isEmpty()).isFalse();
        map.clear();
        assertThat(map.size()).isZero();
        assertThat(map.isEmpty()).isTrue();
        assertThat(map.get(key(0))).isNull();
    }

    /// Tests that `putAll` refuses a `null` value or key, and a key the map cannot hold, before it puts anything: the
    /// `null` value comes last, after entries a map that put as it went would have put.
    @Test
    @DisplayName("putAll refuses a null value or key, or an unstorable key, before it puts anything")
    default void putAllRefusesBeforePutting() {
        final M map = emptyMap();
        final Map<Integer, String> withNullValue = new LinkedHashMap<>(expectedOf(3));
        withNullValue.put(key(3), null);
        assertNullRefused("value", () -> map.putAll(withNullValue));
        final Map<Integer, String> withNullKey = new HashMap<>(expectedOf(3));
        withNullKey.put(null, value(0));
        assertNullRefused("key", () -> map.putAll(withNullKey));
        unstorableKey().ifPresent(k -> {
            final Map<Integer, String> withUnstorable = new HashMap<>(expectedOf(3));
            withUnstorable.put(k, value(k));
            assertThatThrownBy(() -> map.putAll(withUnstorable)).isInstanceOf(IllegalArgumentException.class);
        });
        assertThat(map).isEmpty();
        assertNullRefused("map", () -> map.putAll(null));
    }

    /// Tests that `replaceAll` replaces each value, and refuses a `null` result with nothing stored for it.
    @Test
    @DisplayName("replaceAll replaces each value, and refuses a null result")
    default void replaceAllReplacesEachValue() {
        final M map = mapOf(3);
        map.replaceAll((k, v) -> otherValue(k));
        for (int i = 0; i < 3; i++) {
            assertThat(map.get(key(i))).isEqualTo(otherValue(key(i)));
        }
        final M one = mapOf(1);
        assertNullRefused("value", () -> one.replaceAll((k, v) -> null));
        assertThat(one).isEqualTo(expectedOf(1));
    }

    /// Tests that `containsValue` finds an equal value and that `null` matches nothing.
    @Test
    @DisplayName("containsValue finds an equal value, and null matches nothing")
    default void containsValueFindsEqualValue() {
        final M map = mapOf(2);
        assertThat(map.containsValue(value(key(1)))).isTrue();
        assertThat(map.containsValue(otherValue(key(1)))).isFalse();
        assertThat(map.containsValue(null)).isFalse();
    }
}
