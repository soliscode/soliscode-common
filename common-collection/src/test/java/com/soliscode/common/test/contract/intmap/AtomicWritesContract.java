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

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.map.ConcurrentIntObjectMap;
import com.soliscode.common.collection.map.IntObjectCursor;
import com.soliscode.test.annotations.ConcurrencyTest;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;

/// Contract for the atomicity of [putIfAbsent][ConcurrentIntObjectMap#putIfAbsent(int, Object)],
/// [remove(key, value)][ConcurrentIntObjectMap#remove(int, Object)] and
/// [replace(key, old, new)][ConcurrentIntObjectMap#replace(int, Object, Object)]: threads racing each on the same key
/// have exactly one success per key; and of `put`, `remove(key)` and `clear` raced on a few keys, after which the
/// size is the number of keys the map holds, and the keys `put` reports adding less those `remove` reports removing.
///
/// @param <M> the type of map
public interface AtomicWritesContract<M extends ConcurrentIntObjectMap<String>>
        extends ConcurrentIntObjectMapContractSupport<M> {

    /// The number of keys the same-key races write.
    int HOT_KEYS = 8;

    /// The calls each thread of a same-key race makes.
    int HOT_CALLS = 2_000;

    /// The number of entries a cursor walks.
    private static int walked(final ConcurrentIntObjectMap<String> map) {
        int n = 0;
        final IntObjectCursor<String> cursor = map.cursor();
        while (cursor.advance()) {
            n++;
        }
        return n;
    }

    /// Puts or removes a random one of a few keys, and adds to `net` what the call reports it changed.
    private static void putOrRemove(final ConcurrentIntObjectMap<String> map, final int[] keys, final AtomicLong net) {
        final ThreadLocalRandom random = ThreadLocalRandom.current();
        final int key = keys[random.nextInt(keys.length)];
        if (random.nextBoolean()) {
            if (map.put(key, value(key)) == null) {
                net.incrementAndGet();
            }
        } else if (map.remove(key) != null) {
            net.decrementAndGet();
        }
    }

    /// Tests that threads racing `put` and `remove(key)` on a few keys leave the size equal to the keys the map
    /// holds, and to the keys `put` reported adding less those `remove` reported removing: each change is reported,
    /// and counted, by exactly one call.
    @ConcurrencyTest
    @DisplayName("put and remove raced on a few keys keep size and their results exact")
    default void sameKeyWritesKeepSizeExact() {
        final int[] keys = Arrays.copyOf(keys(), HOT_KEYS);
        final AtomicLong net = new AtomicLong();
        final var coordinator = contention();
        coordinator.add(RUN_THREADS, HOT_CALLS, m -> putOrRemove(m, keys, net));
        final M map = emptyMap();
        coordinator.execute(map);
        final int held = walked(map);
        assertThat(map.size()).as("the size").isEqualTo(held);
        assertThat(net.get()).as("the keys put reported less those remove reported").isEqualTo(held);
    }

    /// Tests that `clear` raced with writers on a few keys leaves the size equal to the keys the map holds.
    @ConcurrencyTest
    @DisplayName("clear raced with writers leaves size equal to the keys the map holds")
    default void clearDuringWritesKeepsSizeExact() {
        final int[] keys = Arrays.copyOf(keys(), HOT_KEYS);
        final AtomicLong net = new AtomicLong();
        final var coordinator = contention();
        coordinator.add(RUN_THREADS - 1, HOT_CALLS, m -> putOrRemove(m, keys, net));
        coordinator.add(1, HOT_CALLS / 10, ConcurrentIntObjectMap::clear);
        final M map = emptyMap();
        coordinator.execute(map);
        assertThat(map.size()).as("the size").isEqualTo(walked(map));
        map.clear();
        assertThat(map.size()).isZero();
        assertThat(walked(map)).isZero();
    }

    /// Tests that threads racing `putIfAbsent` on the same fresh keys have one winner per key, and that every loser
    /// gets the winner's value.
    @ConcurrencyTest
    @DisplayName("putIfAbsent raced on fresh keys has one winner per key")
    default void putIfAbsentRacedHasOneWinner() {
        final int[] keys = keys();
        final AtomicLong counter = new AtomicLong();
        final Map<Integer, AtomicInteger> winners = new ConcurrentHashMap<>();
        final Map<Integer, Set<String>> got = new ConcurrentHashMap<>();
        final var coordinator = contention();
        coordinator.add(RUN_THREADS, keys.length, m -> {
            final int n = (int) counter.getAndIncrement();
            final int key = keys[n / RUN_THREADS];
            final String mine = "t" + n;
            final String previous = m.putIfAbsent(key, mine);
            if (previous == null) {
                winners.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
            }
            got.computeIfAbsent(key, k -> ConcurrentHashMap.newKeySet()).add(previous == null ? mine : previous);
        });
        final M map = emptyMap();
        coordinator.execute(map);
        assertThat(winners).as("the keys with a winner").hasSize(keys.length);
        winners.forEach((k, c) -> assertThat(c.get()).as("the winners of %d", k).isOne());
        got.forEach((k, values) -> assertThat(values).as("the values got for %d", k).containsExactly(map.get(k)));
    }

    /// Tests that threads racing `remove(key, value)`, and then `replace(key, old, new)`, on the same keys have one
    /// success per key.
    @ConcurrencyTest
    @DisplayName("remove(key, value) and replace(key, old, new) raced have one success per key")
    default void conditionalWritesRacedHaveOneSuccess() {
        final int[] keys = keys();
        final M map = mapOf(keys.length);
        final AtomicLong counter = new AtomicLong();
        final Map<Integer, AtomicInteger> replaced = new ConcurrentHashMap<>();
        final var replacing = contention();
        replacing.add(RUN_THREADS, keys.length, m -> {
            final int n = (int) counter.getAndIncrement();
            final int key = keys[n / RUN_THREADS];
            if (m.replace(key, value(key), "t" + n)) {
                replaced.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
            }
        });
        replacing.execute(map);
        assertThat(replaced).hasSize(keys.length);
        replaced.forEach((k, c) -> assertThat(c.get()).as("the replacements of %d", k).isOne());
        final Map<Integer, AtomicInteger> removed = new ConcurrentHashMap<>();
        final AtomicLong next = new AtomicLong();
        final var removing = contention();
        removing.add(RUN_THREADS, keys.length, m -> {
            final int key = keys[(int) next.getAndIncrement() / RUN_THREADS];
            final String current = m.get(key);
            if (current != null && m.remove(key, current)) {
                removed.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
            }
        });
        removing.execute(map);
        assertThat(removed).hasSize(keys.length);
        removed.forEach((k, c) -> assertThat(c.get()).as("the removals of %d", k).isOne());
        assertThat(map).isEmpty();
    }
}
