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

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.ConcurrentIntObjectMap;
import com.soliscode.common.collection.map.IntObjectCursor;
import com.soliscode.test.annotations.ConcurrencyTest;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;

/// Contract for weakly consistent iteration and safe reads during writes: a cursor, `forEach` and the views'
/// iterators never throw while the map changes and see each key at most once; readers during writes see only values
/// put for the key; and `size` is exact once writers on different keys finish.
///
/// @param <M> the type of map
public interface WeakConsistencyContract<M extends ConcurrentIntObjectMap<String>>
        extends ConcurrentIntObjectMapContractSupport<M> {

    /// Tests that a cursor, `forEach` and the views' iterators go on while the map is written, and see each key at
    /// most once.
    @Test
    @DisplayName("Iteration while the map is written never throws and sees each key at most once")
    default void iterationDuringWritesNeverThrows() {
        final int half = keys().length / 2;
        final M map = mapOf(half);
        final Set<Integer> seen = new HashSet<>();
        final IntObjectCursor<String> cursor = map.cursor();
        int i = half;
        while (cursor.advance()) {
            assertThat(seen.add(cursor.key())).as("%d seen twice", cursor.key()).isTrue();
            write(map, i++);
        }
        seen.clear();
        final int[] j = {half};
        map.forEach((k, v) -> {
            assertThat(seen.add(k)).as("%d seen twice by forEach", k).isTrue();
            write(map, j[0]++);
        });
        seen.clear();
        for (final Iterator<Integer> it = map.keySet().iterator(); it.hasNext();) {
            assertThat(seen.add(it.next())).isTrue();
            write(map, j[0]++);
        }
    }

    /// Puts one key past the half of [#keys()] and removes one before it, wrapping around.
    private void write(final M map, final int n) {
        final int[] keys = keys();
        final int half = keys.length / 2;
        map.put(keys[half + n % (keys.length - half)], value(keys[half + n % (keys.length - half)]));
        map.remove(keys[n % half]);
    }

    /// Tests that readers during writes to the same keys see only `null` or a value put for the key.
    @ConcurrencyTest
    @DisplayName("Readers during writes see only values put for the key")
    default void readersSeeOnlyValuesPut() {
        final int[] keys = keys();
        final AtomicLong writes = new AtomicLong();
        final var coordinator = contention();
        coordinator.add(1, keys.length * 4, m -> {
            final int n = (int) writes.getAndIncrement();
            final int key = keys[n % keys.length];
            switch (n % 3) {
                case 0 -> m.put(key, value(key));
                case 1 -> m.put(key, otherValue(key));
                default -> m.remove(key);
            }
        });
        coordinator.add(RUN_THREADS - 1, keys.length * 4, m -> {
            final int key = keys[ThreadLocalRandom.current().nextInt(keys.length)];
            final String v = m.get(key);
            assertThat(v == null || v.equals(value(key)) || v.equals(otherValue(key)))
                    .as("the value read for %d: %s", key, v).isTrue();
        });
        coordinator.execute(emptyMap());
    }

    /// Tests that writers on different keys all land, and that `size` is exact once they finish.
    @ConcurrencyTest
    @DisplayName("Writers on different keys all land, and size is exact after")
    default void writersOnDifferentKeysAllLand() {
        final int[] keys = keys();
        final AtomicLong next = new AtomicLong();
        final var putting = contention();
        putting.add(RUN_THREADS, keys.length / RUN_THREADS, m -> {
            final int key = keys[(int) next.getAndIncrement()];
            m.put(key, value(key));
        });
        final M map = emptyMap();
        putting.execute(map);
        final int count = keys.length / RUN_THREADS * RUN_THREADS;
        assertThat(map.size()).isEqualTo(count);
        assertThat(map).isEqualTo(expectedOf(count));
        final AtomicLong gone = new AtomicLong();
        final var removing = contention();
        removing.add(RUN_THREADS, count / RUN_THREADS, m -> m.remove(keys[(int) gone.getAndIncrement()]));
        removing.execute(map);
        assertThat(map.size()).isZero();
        assertThat(map).isEmpty();
    }
}
