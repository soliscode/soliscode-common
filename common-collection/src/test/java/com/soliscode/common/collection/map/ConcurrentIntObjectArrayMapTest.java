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

package com.soliscode.common.collection.map;

import java.lang.management.ManagementFactory;
import java.util.Objects;
import java.util.Spliterator;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.test.annotations.ConcurrencyTest;
import com.soliscode.test.safety.ContentionCoordinator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests of [ConcurrentIntObjectArrayMap]'s own rules (int-object-map.md section 3): its range, its size, what it
/// allocates, and what a reader sees of a value put on another thread. The contracts of its interfaces run in
/// `IntObjectMapContractTest` and `ConcurrentIntObjectArrayMapJdkContractTest`.
@DisplayName("ConcurrentIntObjectArrayMap")
public class ConcurrentIntObjectArrayMapTest {

    /// The calls of the shorter of the two allocation runs; the longer makes ten times as many.
    private static final int CALLS = 10_000;
    /// The most the two allocation runs may differ by, in bytes: the measuring's own cost, whatever the count.
    private static final long ALLOCATION_BOUND = 1_024;
    /// The least key of the allocation runs, outside the `Integer` cache, so that boxing a key would allocate.
    private static final int FIRST_KEY = 1_000;
    /// The number of keys of the allocation runs.
    private static final int KEY_COUNT = 64;

    /// Makes the test.
    public ConcurrentIntObjectArrayMapTest() {
        super();
    }

    /// Tests that the constructor refuses a reversed range and one of more than [ConcurrentIntObjectArrayMap#MAX_KEYS]
    /// keys, the whole of `int` among them, naming the arguments.
    @Test
    @DisplayName("The constructor refuses a reversed range and one that is too large")
    void constructorRefusesBadRanges() {
        assertThatThrownBy(() -> new ConcurrentIntObjectArrayMap<String>(2, 1))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("minKey: 2 is greater than maxKey: 1");
        assertThatThrownBy(() -> new ConcurrentIntObjectArrayMap<String>(Integer.MIN_VALUE, Integer.MAX_VALUE))
                .isInstanceOf(IllegalArgumentException.class).hasMessageStartingWith("range: ");
        assertThatThrownBy(() -> new ConcurrentIntObjectArrayMap<String>(0, ConcurrentIntObjectArrayMap.MAX_KEYS))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("more than");
    }

    /// Tests a range of one key: its bounds, the key it holds, and the keys either side refused or absent.
    @Test
    @DisplayName("A range of one key holds that key and refuses its neighbours")
    void rangeOfOneKey() {
        for (final int k : new int[] {Integer.MIN_VALUE, -1, 0, Integer.MAX_VALUE}) {
            final ConcurrentIntObjectArrayMap<String> map = new ConcurrentIntObjectArrayMap<>(k, k);
            assertThat(map.minKey()).isEqualTo(k);
            assertThat(map.maxKey()).isEqualTo(k);
            assertThat(map.put(k, "a")).isNull();
            assertThat(map.get(k)).isEqualTo("a");
            for (final int other : new int[] {k - 1, k + 1, k ^ Integer.MIN_VALUE}) {
                assertThat(map.get(other)).as("get(%d) in {%d}", other, k).isNull();
                assertThat(map.remove(other)).isNull();
                assertThatThrownBy(() -> map.put(other, "b")).isInstanceOf(IllegalArgumentException.class)
                        .hasMessage("key: " + other + " is outside the range " + k + " to " + k);
            }
            assertThat(map).hasSize(1);
        }
    }

    /// Tests the range at both ends of `int`: every key of the range is held, and the keys past it are not.
    @Test
    @DisplayName("The range holds every key at the ends of int, and none past them")
    void rangeAtEndsOfInt() {
        final ConcurrentIntObjectArrayMap<String> top = new ConcurrentIntObjectArrayMap<>(Integer.MAX_VALUE - 3,
                Integer.MAX_VALUE);
        final ConcurrentIntObjectArrayMap<String> bottom = new ConcurrentIntObjectArrayMap<>(Integer.MIN_VALUE,
                Integer.MIN_VALUE + 3);
        for (int i = 0; i < 4; i++) {
            top.put(Integer.MAX_VALUE - i, "t" + i);
            bottom.put(Integer.MIN_VALUE + i, "b" + i);
        }
        assertThat(top).hasSize(4);
        assertThat(bottom).hasSize(4);
        assertThat(top.get(Integer.MAX_VALUE - 4)).isNull();
        assertThat(top.get(Integer.MIN_VALUE)).isNull();
        assertThat(bottom.get(Integer.MIN_VALUE + 4)).isNull();
        assertThat(bottom.get(Integer.MAX_VALUE)).isNull();
        assertThatThrownBy(() -> top.put(Integer.MIN_VALUE, "x")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> bottom.put(Integer.MAX_VALUE, "x")).isInstanceOf(IllegalArgumentException.class);
    }

    /// Tests that the null checks come before the range test, so that a call refused for both reasons throws
    /// [NullPointerException].
    @Test
    @DisplayName("A null is refused before the range is tested")
    void nullRefusedBeforeRange() {
        final ConcurrentIntObjectArrayMap<String> map = new ConcurrentIntObjectArrayMap<>(0, 9);
        assertThatThrownBy(() -> map.put(10, null)).isInstanceOf(NullPointerException.class).hasMessage("value");
        assertThatThrownBy(() -> map.putIfAbsent(10, null)).isInstanceOf(NullPointerException.class)
                .hasMessage("value");
        assertThatThrownBy(() -> map.computeIfAbsent(10, (IntFunction<String>) null))
                .isInstanceOf(NullPointerException.class).hasMessage("mappingFunction");
        assertThatThrownBy(() -> map.merge(10, null, (a, b) -> a)).isInstanceOf(NullPointerException.class)
                .hasMessage("value");
    }

    /// Tests that `size` follows every kind of write, and that `clear` empties the map.
    @Test
    @DisplayName("size follows every write, and clear empties the map")
    void sizeFollowsWrites() {
        final ConcurrentIntObjectArrayMap<String> map = new ConcurrentIntObjectArrayMap<>(0, 99);
        map.put(1, "a");
        map.put(1, "b");
        map.putIfAbsent(2, "c");
        map.putIfAbsent(2, "d");
        map.computeIfAbsent(3, k -> "e");
        map.merge(4, "f", (a, b) -> a + b);
        assertThat(map.size()).isEqualTo(4);
        map.replace(1, "g");
        map.replace(2, "c", "h");
        assertThat(map.size()).isEqualTo(4);
        assertThat(map.remove(1, "x")).isFalse();
        assertThat(map.remove(1, "g")).isTrue();
        assertThat(map.remove(2)).isEqualTo("h");
        assertThat(map.remove(2)).isNull();
        assertThat(map.size()).isEqualTo(2);
        map.clear();
        assertThat(map.size()).isZero();
        assertThat(map.isEmpty()).isTrue();
        map.clear();
        assertThat(map.size()).isZero();
    }

    /// Tests that the cursor walks in key order and reports `ORDERED` and `CONCURRENT`, which the views take.
    @Test
    @DisplayName("The cursor walks in key order, ORDERED and CONCURRENT, and so do the views")
    void cursorIsOrderedAndConcurrent() {
        final ConcurrentIntObjectArrayMap<String> map = new ConcurrentIntObjectArrayMap<>(-5, 5);
        for (final int k : new int[] {3, -5, 0, 5, -1}) {
            map.put(k, "v" + k);
        }
        assertThat(map.keySet()).containsExactly(-5, -1, 0, 3, 5);
        assertThat(map.cursor().characteristics()).isEqualTo(Spliterator.ORDERED | Spliterator.CONCURRENT);
        assertThat(map.keySet().spliterator().characteristics()).isEqualTo(
                Spliterator.ORDERED | Spliterator.CONCURRENT | Spliterator.NONNULL | Spliterator.DISTINCT);
        assertThat(map.values().spliterator().characteristics()).isEqualTo(
                Spliterator.ORDERED | Spliterator.CONCURRENT | Spliterator.NONNULL);
        assertThat(map.toString()).isEqualTo("{-5=v-5, -1=v-1, 0=v0, 3=v3, 5=v5}");
    }

    /// Tests that `compute`, `computeIfPresent`, `merge` and `replaceAll` store their result only while the slot holds
    /// the very value the function was given: a value equal to it, but another object, put while the function runs,
    /// is not overwritten, and the function is called again on it (int-object-map.md section 3.3).
    @Test
    @DisplayName("The remapping methods do not overwrite an equal value put while the function runs")
    void remappingComparesByReference() {
        final String first = new String("v");
        final String second = new String("v");
        final ConcurrentIntObjectArrayMap<String> map = new ConcurrentIntObjectArrayMap<>(0, 0);
        map.put(0, first);
        assertThat(map.compute(0, (k, v) -> putSecondOnce(map, first, second, v))).isSameAs(second);
        assertThat(map.get(0)).isSameAs(second);
        map.put(0, first);
        assertThat(map.computeIfPresent(0, (k, v) -> putSecondOnce(map, first, second, v))).isSameAs(second);
        assertThat(map.get(0)).isSameAs(second);
        map.put(0, first);
        assertThat(map.merge(0, "x", (v, x) -> putSecondOnce(map, first, second, v))).isSameAs(second);
        assertThat(map.get(0)).isSameAs(second);
        map.put(0, first);
        map.replaceAll((k, v) -> putSecondOnce(map, first, second, v));
        assertThat(map.get(0)).isSameAs(second);
    }

    /// Puts `second` in place of `first`, as another thread could, the first time it is given `first`, and returns
    /// what it was given.
    private static String putSecondOnce(final ConcurrentIntObjectArrayMap<String> map, final String first,
            final String second, final @Nullable String given) {
        if (given == first) {
            map.put(0, second);
        }
        return Objects.requireNonNull(given);
    }

    /// Tests that `toString` shows a value that is the map itself as `(this Map)`.
    @Test
    @DisplayName("toString shows the map as a value of itself as (this Map)")
    void toStringOfSelf() {
        final ConcurrentIntObjectArrayMap<Object> map = new ConcurrentIntObjectArrayMap<>(0, 1);
        map.put(0, map);
        map.put(1, "a");
        assertThat(map).hasToString("{0=(this Map), 1=a}");
    }

    // ----- What allocates (section 3.6) -----

    private static long allocatedBytes() {
        return ((com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean())
                .getCurrentThreadAllocatedBytes();
    }

    /// The bytes a run of calls allocates on this thread.
    private static long allocatedBy(final IntUnaryOperator run, final int calls) {
        final long before = allocatedBytes();
        run.applyAsInt(calls);
        return allocatedBytes() - before;
    }

    /// Asserts that a run allocates no more with ten times the calls, after a warm-up.
    private static void assertAllocatesNothing(final String what, final IntUnaryOperator run) {
        for (int i = 0; i < 5; i++) {
            run.applyAsInt(CALLS * 10);
        }
        final long few = allocatedBy(run, CALLS);
        final long many = allocatedBy(run, CALLS * 10);
        assertThat(many - few).as("the bytes %s allocates for %d more calls", what, CALLS * 9)
                .isLessThan(ALLOCATION_BOUND);
    }

    /// Calls each primitive method of section 3.6 a number of times, on keys outside the `Integer` cache.
    private static int primitiveCalls(final ConcurrentIntObjectArrayMap<String> map, final String[] values,
            final IntFunction<String> function, final IntObjConsumer<String> action, final int calls) {
        int seen = 0;
        for (int i = 0; i < calls; i++) {
            final int key = FIRST_KEY + i % KEY_COUNT;
            final String a = values[i % KEY_COUNT];
            final String b = values[(i + 1) % KEY_COUNT];
            map.put(key, a);
            if (i % 1_000 == 0) {
                map.forEach(action);
                map.clear();
                map.put(key, a);
            }
            seen += bit(map.get(key) == a);
            seen += bit(map.containsKey(key));
            seen += bit(map.getOrDefault(key + KEY_COUNT, a) == a);
            seen += bit(map.putIfAbsent(key, b) == a);
            seen += bit(map.replace(key, b) == a);
            seen += bit(map.replace(key, b, a));
            seen += bit(map.remove(key, a));
            seen += bit(map.computeIfAbsent(key, function) != null);
            seen += bit(map.remove(key) != null);
            seen += bit(map.putIfAbsent(key, b) == null);
            seen += bit(map.remove(key) != null);
            seen += map.size() + bit(map.isEmpty());
        }
        return seen;
    }

    private static int bit(final boolean b) {
        return b ? 1 : 0;
    }

    /// Tests that the primitive methods allocate nothing once the map is made: ten times the calls allocate no more
    /// than [#ALLOCATION_BOUND] bytes more.
    @Test
    @DisplayName("The primitive methods allocate nothing once the map is made")
    void primitiveMethodsAllocateNothing() {
        final ConcurrentIntObjectArrayMap<String> map = new ConcurrentIntObjectArrayMap<>(FIRST_KEY,
                FIRST_KEY + 2 * KEY_COUNT);
        final String[] values = new String[KEY_COUNT];
        for (int i = 0; i < KEY_COUNT; i++) {
            values[i] = "v" + i;
        }
        final String computed = "computed";
        final IntFunction<String> function = k -> computed;
        final AtomicLong visits = new AtomicLong();
        final IntObjConsumer<String> action = (k, v) -> visits.incrementAndGet();
        assertAllocatesNothing("the primitive methods", n -> primitiveCalls(map, values, function, action, n));
        assertThat(visits.get()).isPositive();
    }

    /// Tests that the harness sees an allocation: a run that keeps a box of each key allocates more with more calls.
    @Test
    @DisplayName("The allocation check sees the boxing of keys")
    void allocationCheckSeesBoxing() {
        final Object[] sink = new Object[KEY_COUNT];
        final IntUnaryOperator boxing = n -> {
            for (int i = 0; i < n; i++) {
                sink[i % KEY_COUNT] = Integer.valueOf(FIRST_KEY + i);
            }
            return sink.length;
        };
        boxing.applyAsInt(CALLS);
        assertThat(allocatedBy(boxing, CALLS * 10) - allocatedBy(boxing, CALLS)).isGreaterThan(ALLOCATION_BOUND);
    }

    // ----- What a reader sees (section 3.5) -----

    /// A value whose fields are plain, not `final`, so that a reader that sees it without the guarantee of section
    /// 3.5 could see them unset.
    static final class Plain {
        private int key;
        private int square;

        Plain(final int keyArg) {
            this.key = keyArg;
            this.square = keyArg * keyArg;
        }

        boolean whole(final int expectedKey) {
            return key == expectedKey && square == expectedKey * expectedKey;
        }
    }

    /// Tests that a reader that sees a value put on another thread sees the fields the writer set before putting it.
    @ConcurrencyTest
    @DisplayName("A reader sees a value put on another thread with the fields set before it was put")
    void readerSeesWholeValue() {
        final int keys = 256;
        final ConcurrentIntObjectArrayMap<Plain> map = new ConcurrentIntObjectArrayMap<>(0, keys - 1);
        final AtomicLong written = new AtomicLong();
        final ContentionCoordinator<ConcurrentIntObjectArrayMap<Plain>> coordinator = new ContentionCoordinator<>();
        coordinator.add(1, keys * 40, m -> {
            final int k = (int) (written.getAndIncrement() % keys);
            if (m.remove(k) == null) {
                m.put(k, new Plain(k));
            }
        });
        coordinator.add(3, keys * 40, m -> {
            for (int k = 0; k < keys; k++) {
                final Plain p = m.get(k);
                assertThat(p == null || p.whole(k)).as("the value read for %d", k).isTrue();
            }
        });
        coordinator.execute(map);
    }
}
