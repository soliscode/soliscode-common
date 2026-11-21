/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [containsKey(int)][IntObjectMap#containsKey(int)] and the boxed
/// [containsKey(Object)][IntObjectMap#containsKey(Object)]: `true` exactly for the keys put, and a `null` key refused.
///
/// @param <M> the type of map
public interface ContainsKeyContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `containsKey` is `true` for the keys put and `false` for the others.
    @Test
    @DisplayName("containsKey is true for the keys put and false for the others")
    default void containsKeyFindsKeysPut() {
        final M map = mapOf(2);
        for (int i = 0; i < 4; i++) {
            final int k = key(i);
            assertThat(map.containsKey(k)).as("containsKey(%d)", k).isEqualTo(i < 2);
            assertThat(map.containsKey((Object) k)).as("containsKey(Integer %d)", k).isEqualTo(i < 2);
        }
        unstorableKey().ifPresent(k -> assertThat(map.containsKey(k)).isFalse());
        assertThat(map.containsKey((Object) "v0")).isFalse();
    }

    /// Tests that the boxed `containsKey` refuses a `null` key, naming it.
    @Test
    @DisplayName("containsKey(null) throws NullPointerException naming key")
    default void containsKeyRefusesNullKey() {
        final M map = mapOf(1);
        assertNullRefused("key", () -> map.containsKey((Object) null));
    }
}
