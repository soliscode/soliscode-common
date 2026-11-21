/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [putIfAbsent(int, Object)][IntObjectMap#putIfAbsent(int, Object)] and the boxed
/// [putIfAbsent(Integer, Object)][IntObjectMap#putIfAbsent(Integer, Object)]: a present key keeps its value and
/// returns it, an absent one takes the new value and returns `null`, and a `null` value is refused, the key present
/// or not.
///
/// @param <M> the type of map
public interface PutIfAbsentContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `putIfAbsent` keeps a present key's value and returns it, and puts an absent key's.
    @Test
    @DisplayName("putIfAbsent keeps a present value and puts an absent one")
    default void putIfAbsentPutsOnlyWhenAbsent() {
        final M map = mapOf(1);
        assertThat(map.putIfAbsent(key(0), otherValue(key(0)))).isEqualTo(value(key(0)));
        assertThat(map.putIfAbsent(Integer.valueOf(key(0)), otherValue(key(0)))).isEqualTo(value(key(0)));
        assertThat(map.putIfAbsent(key(1), value(key(1)))).isNull();
        assertThat(map.putIfAbsent(Integer.valueOf(key(2)), value(key(2)))).isNull();
        assertThat(map).isEqualTo(expectedOf(3));
    }

    /// Tests that `putIfAbsent` refuses a `null` value whether the key is present or not, and a `null` key.
    @Test
    @DisplayName("putIfAbsent refuses a null value, present key or not, and a null key")
    default void putIfAbsentRefusesNulls() {
        final M map = mapOf(1);
        assertNullRefused("value", () -> map.putIfAbsent(key(0), null));
        assertNullRefused("value", () -> map.putIfAbsent(key(1), null));
        assertNullRefused("key", () -> map.putIfAbsent((Integer) null, value(0)));
        assertThat(map).isEqualTo(expectedOf(1));
    }

    /// Tests that `putIfAbsent` refuses a key the map cannot hold.
    @Test
    @DisplayName("putIfAbsent refuses a key the map cannot hold")
    default void putIfAbsentRefusesUnstorableKey() {
        final M map = emptyMap();
        unstorableKey().ifPresent(k -> assertThatThrownBy(() -> map.putIfAbsent(k, value(k)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageStartingWith("key: " + k));
        assertThat(map).isEmpty();
    }
}
