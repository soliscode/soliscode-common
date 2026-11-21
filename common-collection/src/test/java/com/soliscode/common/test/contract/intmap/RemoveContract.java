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

/// Contract for [remove(int)][IntObjectMap#remove(int)] and the boxed [remove(Object)][IntObjectMap#remove(Object)]:
/// the value removed, `null` for an absent key, and a `null` key refused naming it.
///
/// @param <M> the type of map
public interface RemoveContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `remove` returns the value it removed, and that the key is then absent.
    @Test
    @DisplayName("remove(int) and remove(Object) return the value and remove the key")
    default void removeRemovesKey() {
        final M map = mapOf(3);
        assertThat(map.remove(key(0))).isEqualTo(value(key(0)));
        assertThat(map.remove((Object) key(1))).isEqualTo(value(key(1)));
        assertThat(map.get(key(0))).isNull();
        assertThat(map.get(key(1))).isNull();
        assertThat(map.size()).isOne();
        assertThat(map.get(key(2))).isEqualTo(value(key(2)));
    }

    /// Tests that `remove` returns `null` for an absent key, one the map cannot hold, and one of another type.
    @Test
    @DisplayName("remove returns null for an absent key, one the map cannot hold, and one that is not an Integer")
    default void removeOfAbsentKeyIsNull() {
        final M map = mapOf(1);
        assertThat(map.remove(key(1))).isNull();
        assertThat(map.remove((Object) key(1))).isNull();
        unstorableKey().ifPresent(k -> assertThat(map.remove(k)).isNull());
        assertThat(map.remove((Object) "v0")).isNull();
        assertThat(map).isEqualTo(expectedOf(1));
    }

    /// Tests that the boxed `remove` refuses a `null` key, naming it.
    @Test
    @DisplayName("remove(null) throws NullPointerException naming key")
    default void removeRefusesNullKey() {
        final M map = mapOf(1);
        assertNullRefused("key", () -> map.remove((Object) null));
    }
}
