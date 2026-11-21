/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.map.ConcurrentIntObjectMap;
import com.soliscode.test.annotations.ConcurrencyTest;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [computeIfAbsent][ConcurrentIntObjectMap#computeIfAbsent(int, java.util.function.IntFunction)]
/// raced: the function may be called more than once, but one value is stored per key, and every caller gets it.
///
/// @param <M> the type of map
public interface ConcurrentComputeIfAbsentContract<M extends ConcurrentIntObjectMap<String>>
        extends ConcurrentIntObjectMapContractSupport<M> {

    /// Tests that threads racing `computeIfAbsent` on the same fresh keys all get the one value stored.
    @ConcurrencyTest
    @DisplayName("computeIfAbsent raced on fresh keys returns the stored value to every caller")
    default void computeIfAbsentRacedReturnsStoredValue() {
        final int[] keys = keys();
        final AtomicLong counter = new AtomicLong();
        final Queue<Map.Entry<Integer, String>> got = new ConcurrentLinkedQueue<>();
        final var coordinator = contention();
        coordinator.add(RUN_THREADS, keys.length, m -> {
            final int n = (int) counter.getAndIncrement();
            final int key = keys[n / RUN_THREADS];
            final String value = m.computeIfAbsent(key, k -> "t" + n);
            got.add(Map.entry(key, value));
        });
        final M map = emptyMap();
        coordinator.execute(map);
        assertThat(map).hasSize(keys.length);
        for (final Map.Entry<Integer, String> e : got) {
            assertThat(map.get(e.getKey().intValue())).as("the value %s got", e.getKey()).isEqualTo(e.getValue());
        }
    }
}
