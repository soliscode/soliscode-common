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

/// Contract for both `replace`s, [replace(int, Object)][IntObjectMap#replace(int, Object)],
/// [replace(int, Object, Object)][IntObjectMap#replace(int, Object, Object)] and their boxed forms: a present key's
/// value replaced, an absent key left absent, the three-argument form only while the key holds an equal value, and
/// every `null` refused naming it.
///
/// @param <M> the type of map
public interface ReplaceContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `replace(key, value)` replaces a present key's value and returns the old one.
    @Test
    @DisplayName("replace(key, value) replaces a present value and returns the old one")
    default void replaceReplacesPresentValue() {
        final M map = mapOf(2);
        assertThat(map.replace(key(0), otherValue(key(0)))).isEqualTo(value(key(0)));
        assertThat(map.replace(Integer.valueOf(key(1)), otherValue(key(1)))).isEqualTo(value(key(1)));
        assertThat(map.get(key(0))).isEqualTo(otherValue(key(0)));
        assertThat(map.get(key(1))).isEqualTo(otherValue(key(1)));
    }

    /// Tests that `replace(key, value)` leaves an absent key absent.
    @Test
    @DisplayName("replace(key, value) leaves an absent key absent")
    default void replaceLeavesAbsentKeyAbsent() {
        final M map = mapOf(1);
        assertThat(map.replace(key(1), value(key(1)))).isNull();
        assertThat(map.replace(Integer.valueOf(key(2)), value(key(2)))).isNull();
        unstorableKey().ifPresent(k -> assertThat(map.replace(k, value(k))).isNull());
        assertThat(map).isEqualTo(expectedOf(1));
    }

    /// Tests that `replace(key, old, new)` replaces only while the key holds a value equal to `old`.
    @Test
    @DisplayName("replace(key, old, new) replaces only an equal value")
    default void replaceIfEqualReplacesEqualValue() {
        final M map = mapOf(2);
        assertThat(map.replace(key(0), otherValue(key(0)), value(key(0)))).isFalse();
        assertThat(map.replace(key(2), value(key(2)), otherValue(key(2)))).isFalse();
        assertThat(map).isEqualTo(expectedOf(2));
        assertThat(map.replace(key(0), value(key(0)), otherValue(key(0)))).isTrue();
        assertThat(map.replace(Integer.valueOf(key(1)), value(key(1)), otherValue(key(1)))).isTrue();
        assertThat(map.get(key(0))).isEqualTo(otherValue(key(0)));
        assertThat(map.get(key(1))).isEqualTo(otherValue(key(1)));
    }

    /// Tests that both `replace`s refuse each `null`, naming it, the key present or not.
    @Test
    @DisplayName("replace refuses a null value, old value, new value or key")
    default void replaceRefusesNulls() {
        final M map = mapOf(1);
        assertNullRefused("value", () -> map.replace(key(0), null));
        assertNullRefused("value", () -> map.replace(key(1), null));
        assertNullRefused("oldValue", () -> map.replace(key(0), null, value(key(0))));
        assertNullRefused("newValue", () -> map.replace(key(0), value(key(0)), null));
        assertNullRefused("newValue", () -> map.replace(key(1), value(key(1)), null));
        assertNullRefused("key", () -> map.replace((Integer) null, value(0)));
        assertNullRefused("key", () -> map.replace((Integer) null, value(0), value(0)));
        assertThat(map).isEqualTo(expectedOf(1));
    }
}
