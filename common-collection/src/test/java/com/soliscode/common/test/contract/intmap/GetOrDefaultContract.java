/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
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
