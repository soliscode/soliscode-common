/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjConsumer;
import com.soliscode.common.collection.map.IntObjectMap;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [forEach(IntObjConsumer)][IntObjectMap#forEach(IntObjConsumer)] and the boxed
/// [forEach(BiConsumer)][IntObjectMap#forEach(BiConsumer)]: each entry once, an implicitly typed lambda reaching the
/// call that compiles (not ambiguous), and a `null` action refused.
///
/// @param <M> the type of map
public interface ForEachContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `forEach` performs the action once on each entry, by both forms.
    @Test
    @DisplayName("forEach performs the action once on each entry")
    default void forEachVisitsEachEntryOnce() {
        final M map = mapOf(5);
        final Map<Integer, String> seen = new HashMap<>();
        map.forEach((final int k, final String v) -> assertThat(seen.put(k, v)).as("%d seen twice", k).isNull());
        assertThat(seen).isEqualTo(expectedOf(5));
        final Map<Integer, String> boxed = new HashMap<>();
        map.forEach((final Integer k, final String v) -> assertThat(boxed.put(k, v)).isNull());
        assertThat(boxed).isEqualTo(expectedOf(5));
        final Map<Integer, String> implicit = new HashMap<>();
        map.forEach((k, v) -> {
            final int key = k;
            implicit.put(key, v);
        });
        assertThat(implicit).isEqualTo(expectedOf(5));
    }

    /// Tests that both forms refuse a `null` action, naming it.
    @Test
    @DisplayName("forEach(null) throws NullPointerException naming action")
    default void forEachRefusesNullAction() {
        final M map = mapOf(1);
        assertNullRefused("action", () -> map.forEach((IntObjConsumer<String>) null));
        assertNullRefused("action", () -> map.forEach((BiConsumer<Integer, String>) null));
    }
}
