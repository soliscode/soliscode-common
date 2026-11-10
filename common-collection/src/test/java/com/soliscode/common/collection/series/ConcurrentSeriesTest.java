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
package com.soliscode.common.collection.series;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Spliterator;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.common.test.contract.series.SnapshotContract;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.provider.IntegerProvider;
import com.soliscode.test.provider.MapProvider;
import com.soliscode.test.provider.MapProviders;
import com.soliscode.test.provider.StringProvider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// What a concurrent series does differently from a plain one, on one thread (concurrent-series.md section 7): the
/// iterators' weak consistency, snapshot entries, writes refused from inside an operation, the failure atomicity of
/// `putAll` and `replaceAll`, `putAll` reading its argument without the lock, spliterators while the series changes,
/// removal by `remove(key, value)`, the copy-on-write states, and the constructors' rules.
@DisplayName("Concurrent series, one thread")
public class ConcurrentSeriesTest {

    /// Makes a concurrent series in the order of a comparator, or natural order for `null`.
    @FunctionalInterface
    interface Factory {
        <K, V> ConcurrentSeries<K, V> make(Comparator<? super K> comparator);
    }

    static Stream<Arguments> series() {
        return Stream.of(
                Arguments.of("CopyOnWriteSeries", new Factory() {
                    @Override
                    public <K, V> ConcurrentSeries<K, V> make(final Comparator<? super K> comparator) {
                        return comparator == null ? new CopyOnWriteSeries<>() : new CopyOnWriteSeries<>(comparator);
                    }
                }),
                Arguments.of("ReadWriteLockedSeries", new Factory() {
                    @Override
                    public <K, V> ConcurrentSeries<K, V> make(final Comparator<? super K> comparator) {
                        return comparator == null
                                ? new ReadWriteLockedSeries<>() : new ReadWriteLockedSeries<>(comparator);
                    }
                }));
    }

    private static ConcurrentSeries<Integer, String> fill(final Factory factory, final int... keys) {
        final ConcurrentSeries<Integer, String> s = factory.make(null);
        for (final int k : keys) {
            s.put(k, "v" + k);
        }
        return s;
    }

    private static List<Integer> keys(final Map<Integer, ?> map) {
        return new ArrayList<>(map.keySet());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("iterators never throw ConcurrentModificationException, and remove the key last returned")
    void iteratorsAreWeaklyConsistent(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> s = fill(factory, 10, 20, 30, 40);
        final Iterator<Integer> up = s.keySet().iterator();
        final Iterator<Integer> down = s.descendingKeySet().iterator();
        assertThat(up.next()).isEqualTo(10);
        assertThat(down.next()).isEqualTo(40);
        s.remove(20);
        s.put(35, "v35");
        s.put(5, "v5");
        final List<Integer> restUp = new ArrayList<>();
        up.forEachRemaining(restUp::add);
        final List<Integer> restDown = new ArrayList<>();
        down.forEachRemaining(restDown::add);
        if (s instanceof CopyOnWriteSeries) {
            // The state when the iterator was made.
            assertThat(restUp).containsExactly(20, 30, 40);
            assertThat(restDown).containsExactly(30, 20, 10);
        } else {
            // Each point present when it was found: each iterator found its next point (20, 30) before the writes;
            // after it, 35 is ahead of the ascending one and behind the descending one, and 5 the other way round.
            assertThat(restUp).containsExactly(20, 30, 35, 40);
            assertThat(restDown).containsExactly(30, 10, 5);
        }
        final Iterator<Map.Entry<Integer, String>> it = s.entrySet().iterator();
        assertThatThrownBy(it::remove).isInstanceOf(IllegalStateException.class);
        final Map.Entry<Integer, String> first = it.next();
        s.remove(first.getKey());
        it.remove();
        it.next();
        it.remove();
        assertThatThrownBy(it::remove).isInstanceOf(IllegalStateException.class);
        assertThat(keys(s)).containsExactly(30, 35, 40);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("every entry is an immutable snapshot")
    void entriesAreSnapshots(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> s = fill(factory, 10, 20);
        final List<Map.Entry<Integer, String>> entries = new ArrayList<>();
        entries.add(s.entrySet().iterator().next());
        entries.add(s.descendingMap().entrySet().iterator().next());
        entries.add(s.entryAt(0));
        entries.add(s.firstEntry());
        entries.add(s.floorEntry(15));
        entries.add(s.offsetEntry(10, 1));
        for (final Map.Entry<Integer, String> e : entries) {
            assertThatThrownBy(() -> e.setValue("x")).isInstanceOf(UnsupportedOperationException.class);
        }
        final Map.Entry<Integer, String> before = s.entryAt(0);
        s.put(10, "new");
        assertThat(before.getValue()).isEqualTo("v10");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("a write from inside a function is refused, and changes nothing")
    void writeFromFunctionRefused(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> s = fill(factory, 10, 20);
        assertThatThrownBy(() -> s.compute(30, (k, v) -> s.put(40, "x")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("from inside");
        assertThatThrownBy(() -> s.computeIfAbsent(30, k -> s.remove(10)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> s.merge(10, "m", (a, b) -> s.tailMap(0).put(50, "y")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> s.replaceAll((k, v) -> {
            s.clear();
            return v;
        })).isInstanceOf(IllegalStateException.class);
        assertThat(s).containsExactly(Map.entry(10, "v10"), Map.entry(20, "v20"));
        // A function may read the series, and sees it as it was before the call.
        assertThat(s.compute(30, (k, v) -> "size " + s.size())).isEqualTo("size 2");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("a write from a comparator called under the lock is refused")
    void writeFromComparatorRefused(final String name, final Factory factory) {
        final AtomicReference<ConcurrentSeries<Integer, String>> self = new AtomicReference<>();
        final AtomicBoolean writeNow = new AtomicBoolean();
        final Comparator<Integer> writing = (a, b) -> {
            if (writeNow.getAndSet(false)) {
                self.get().put(99, "x");
            }
            return Integer.compare(a, b);
        };
        final ConcurrentSeries<Integer, String> s = factory.make(writing);
        self.set(s);
        s.put(1, "a");
        writeNow.set(true);
        assertThatThrownBy(() -> s.put(2, "b")).isInstanceOf(IllegalStateException.class);
        assertThat(keys(s)).containsExactly(1);
    }

    @Test
    @Timeout(10)
    @DisplayName("ReadWriteLockedSeries refuses a write from a stored value's equals under the read lock")
    void writeFromEqualsRefused() {
        final ReadWriteLockedSeries<Integer, Object> s = new ReadWriteLockedSeries<>();
        final Object writer = new Object() {
            @Override
            public boolean equals(final Object o) {
                s.put(2, "x");
                return false;
            }

            @Override
            public int hashCode() {
                return 1;
            }
        };
        s.put(1, writer);
        assertThatThrownBy(() -> s.containsValue("anything")).isInstanceOf(IllegalStateException.class);
        assertThat(s).hasSize(1);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(10)
    @DisplayName("forEach runs its action outside the lock, so the action may write")
    void forEachMayWrite(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> s = fill(factory, 10, 20, 30);
        s.forEach((k, v) -> s.put(k + 1, v + "+"));
        assertThat(s).containsEntry(11, "v10+").containsEntry(31, "v30+");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("replaceAll replaces nothing if its function throws or returns null")
    void replaceAllIsFailureAtomic(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> s = fill(factory, 10, 20, 30);
        assertThatThrownBy(() -> s.replaceAll((k, v) -> {
            if (k == 30) {
                throw new IllegalArgumentException("boom");
            }
            return "x";
        })).isInstanceOf(IllegalArgumentException.class).hasMessage("boom");
        assertThatThrownBy(() -> s.replaceAll((k, v) -> k == 20 ? null : "x"))
                .isInstanceOf(NullPointerException.class).hasMessage("value");
        assertThat(s.values()).containsExactly("v10", "v20", "v30");
        s.descendingMap().headMap(15).replaceAll((k, v) -> v + k);
        assertThat(s.values()).containsExactly("v10", "v2020", "v3030");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("putAll adds every point or none")
    void putAllIsAllOrNothing(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> s = fill(factory, 10, 20);
        final Map<Integer, String> withNull = new LinkedHashMap<>();
        withNull.put(1, "a");
        withNull.put(2, null);
        assertThatThrownBy(() -> s.putAll(withNull)).isInstanceOf(NullPointerException.class).hasMessage("map");
        final ConcurrentSeries<Integer, String> head = s.headMap(25, true);
        assertThatThrownBy(() -> head.putAll(Map.of(15, "a", 20, "b", 22, "c", 30, "d")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("key out of range");
        assertThat(s).containsExactly(Map.entry(10, "v10"), Map.entry(20, "v20"));
        final ConcurrentSeries<Object, String> any = factory.make(null);
        final Map<Object, String> mixed = new LinkedHashMap<>();
        mixed.put(1, "a");
        mixed.put("two", "b");
        assertThatThrownBy(() -> any.putAll(mixed)).isInstanceOf(ClassCastException.class);
        assertThat(any).isEmpty();
        // An empty series takes the bulk path: out of order, sorted once.
        final ConcurrentSeries<Integer, String> empty = factory.make(null);
        empty.putAll(Map.of(3, "c", 1, "a", 2, "b"));
        assertThat(keys(empty)).containsExactly(1, 2, 3);
        head.putAll(Map.of(15, "a", 25, "b"));
        assertThat(keys(s)).containsExactly(10, 15, 20, 25);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @Timeout(20)
    @DisplayName("putAll reads its argument holding no lock of the series")
    void putAllReadsArgumentOutsideTheLock(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> target = fill(factory, 1);
        final AtomicBoolean written = new AtomicBoolean();
        final Map<Integer, String> argument = new AbstractMap<>() {
            @Override
            public Set<Map.Entry<Integer, String>> entrySet() {
                final CountDownLatch done = new CountDownLatch(1);
                final Thread other = new Thread(() -> {
                    target.put(100, "other");
                    done.countDown();
                });
                other.setDaemon(true);
                other.start();
                try {
                    written.set(done.await(5, TimeUnit.SECONDS));
                } catch (final InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return Map.of(2, "b").entrySet();
            }
        };
        target.putAll(argument);
        assertThat(written).as("the other thread's write finished while putAll read its argument").isTrue();
        assertThat(keys(target)).containsExactly(1, 2, 100);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("spliterators and streams never fail while the series changes")
    void spliteratorsWhileChanging(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> s = fill(factory, 10, 20, 30);
        final Spliterator<Integer> keys = s.keySet().spliterator();
        assertThat(keys.hasCharacteristics(Spliterator.SORTED | Spliterator.DISTINCT | Spliterator.NONNULL)).isTrue();
        assertThat(keys.getComparator()).isNull();
        assertThat(s.descendingKeySet().spliterator().getComparator()).isEqualTo(Comparator.reverseOrder());
        s.put(40, "v40");
        s.remove(10);
        final List<Integer> seen = new ArrayList<>();
        keys.forEachRemaining(seen::add);
        assertThat(seen).isSorted().doesNotHaveDuplicates();
        final List<Integer> streamed = s.keySet().stream().peek(k -> {
            if (k < 1000) {
                s.put(k + 1000, "x");
            }
        }).toList();
        assertThat(streamed).isSorted().contains(20, 30, 40);
        assertThat(s.values().stream().toList()).isNotEmpty();
        assertThat(s.entrySet().parallelStream().map(Map.Entry::getKey).toList()).isSorted();
        if (s instanceof CopyOnWriteSeries) {
            assertThat(seen).containsExactly(10, 20, 30);
            assertThat(keys.hasCharacteristics(Spliterator.SIZED | Spliterator.IMMUTABLE)).isTrue();
        } else {
            // The first point was found when the spliterator was made; 40 is found after the write.
            assertThat(seen).containsExactly(10, 20, 30, 40);
            assertThat(keys.hasCharacteristics(Spliterator.CONCURRENT)).isTrue();
            assertThat(keys.hasCharacteristics(Spliterator.SIZED)).isFalse();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("removing through the entry set and the values removes a point only with the value tested")
    void removalByKeyAndValue(final String name, final Factory factory) {
        final ConcurrentSeries<Integer, String> s = fill(factory, 10, 20, 30, 40);
        assertThat(s.entrySet().remove(Map.entry(10, "stale"))).isFalse();
        assertThat(s.entrySet().remove(Map.entry(10, "v10"))).isTrue();
        assertThat(s.values().remove("v20")).isTrue();
        assertThat(s.values().remove("absent")).isFalse();
        assertThat(s.values().removeIf("v30"::equals)).isTrue();
        assertThat(s.entrySet().removeIf(e -> e.getKey() == 40)).isTrue();
        assertThat(s).isEmpty();
        final ConcurrentSeries<Integer, String> t = fill(factory, 1, 2, 3);
        assertThat(t.entrySet().retainAll(List.of(Map.entry(2, "v2")))).isTrue();
        assertThat(keys(t)).containsExactly(2);
        assertThat(t.values().removeAll(List.of("v2"))).isTrue();
        assertThat(t).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("series")
    @DisplayName("the constructors' rules are those of the plain series")
    void constructors(final String name, final Factory factory) {
        final TreeMap<Integer, String> reversed = new TreeMap<>(Comparator.reverseOrder());
        reversed.putAll(Map.of(1, "a", 2, "b", 3, "c"));
        final Map<Integer, String> asMap = reversed;
        final Comparator<Integer> byLastDigit = Comparator.comparing(i -> i % 10);
        final Map<Integer, String> equalKeys = new LinkedHashMap<>();
        equalKeys.put(11, "a");
        equalKeys.put(21, "b");
        final Map<Integer, String> withNull = new HashMap<>();
        withNull.put(null, "x");
        final boolean cow = name.startsWith("CopyOnWrite");
        final Function<Map<Integer, String>, ConcurrentSeries<Integer, String>> fromMap =
                m -> cow ? new CopyOnWriteSeries<>(m) : new ReadWriteLockedSeries<>(m);
        final Function<TreeMap<Integer, String>, ConcurrentSeries<Integer, String>> fromSorted =
                m -> cow ? new CopyOnWriteSeries<>(m) : new ReadWriteLockedSeries<>(m);
        assertThat(keys(fromMap.apply(asMap))).containsExactly(1, 2, 3);
        assertThat(keys(fromSorted.apply(reversed))).containsExactly(3, 2, 1);
        assertThat(fromSorted.apply(reversed).comparator()).isEqualTo(Comparator.reverseOrder());
        final ConcurrentSeries<Integer, String> digits = cow
                ? new CopyOnWriteSeries<>(byLastDigit, equalKeys) : new ReadWriteLockedSeries<>(byLastDigit, equalKeys);
        assertThat(digits).hasSize(1);
        assertThat(digits.firstEntry()).isEqualTo(Map.entry(11, "b"));
        assertThat(digits.comparator()).isSameAs(byLastDigit);
        assertThat(factory.<Integer, String>make(null).comparator()).isNull();
        assertThatThrownBy(() -> new CopyOnWriteSeries<Integer, String>((Comparator<Integer>) null))
                .isInstanceOf(NullPointerException.class).hasMessage("comparator");
        assertThatThrownBy(() -> new ReadWriteLockedSeries<Integer, String>((Comparator<Integer>) null))
                .isInstanceOf(NullPointerException.class).hasMessage("comparator");
        assertThatThrownBy(() -> fromMap.apply(withNull)).isInstanceOf(NullPointerException.class).hasMessage("map");
        final ConcurrentSeries<Object, String> any = factory.make(null);
        assertThatThrownBy(() -> any.put(new Object(), "x")).isInstanceOf(ClassCastException.class);
        assertThat(any).isEmpty();
    }

    @Test
    @DisplayName("CopyOnWriteSeries appends in place without changing an earlier snapshot, and a failed write "
            + "leaves no trace")
    void copyOnWriteStates() {
        final CopyOnWriteSeries<Integer, String> s = new CopyOnWriteSeries<>();
        s.put(10, "a");
        final Series<Integer, String> one = s.snapshot();
        s.put(20, "b");
        final Series<Integer, String> two = s.snapshot();
        s.put(30, "c");
        assertThat(keys(one)).containsExactly(10);
        assertThat(keys(two)).containsExactly(10, 20);
        // A put of a key present copies: the snapshots keep their values.
        s.put(20, "B");
        assertThat(two.get(20)).isEqualTo("b");
        final Series<Integer, String> three = s.snapshot();
        // 40 is appended in place, then 50 is refused: nothing is published, and 40 is gone.
        assertThatThrownBy(() -> s.headMap(45).putAll(Map.of(40, "d", 50, "e")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(keys(s)).containsExactly(10, 20, 30);
        s.put(41, "f");
        assertThat(keys(three)).containsExactly(10, 20, 30);
        assertThat(keys(s)).containsExactly(10, 20, 30, 41);
        assertThat(s.snapshot()).isSameAs(s.snapshot());
    }

    @Test
    @DisplayName("a CopyOnWriteSeries view keeps its bounds on an empty state, never on an old one")
    void copyOnWriteViewsHoldNoState() throws ReflectiveOperationException {
        final CopyOnWriteSeries<Integer, String> s = new CopyOnWriteSeries<>();
        for (int i = 0; i < 100; i++) {
            s.put(i, "v" + i);
        }
        final ConcurrentSeries<Integer, String> view = s.tailMap(50).descendingMap().subSeries(1, 10);
        final Field template = CopyOnWriteSeries.class.getDeclaredField("template");
        template.setAccessible(true);
        final Object held = template.get(view);
        assertThat(held).isInstanceOf(AbstractSeries.class);
        final AbstractSeries<?, ?> bounds = (AbstractSeries<?, ?>) held;
        assertThat(bounds.isRoot()).isFalse();
        assertThat(bounds.size()).as("the points the view's template holds").isZero();
        assertThat(view.firstKey()).isEqualTo(98);
        s.clear();
        assertThat(view).isEmpty();
    }

    /// The snapshot contract run on a series whose snapshot is the live series, which it must fail.
    static final class LiveSnapshotRunner extends AbstractTest
            implements SnapshotContract<ConcurrentSeries<Integer, String>, Integer, String> {
        @Override
        public MapProvider<Integer, String, ConcurrentSeries<Integer, String>> provider() {
            return MapProviders.<Integer, String, ConcurrentSeries<Integer, String>>from(
                    () -> live(new CopyOnWriteSeries<>()), m -> live(new CopyOnWriteSeries<>(m)),
                    m -> live(new CopyOnWriteSeries<>(m)), new IntegerProvider(), new StringProvider());
        }

        @SuppressWarnings("unchecked") // a proxy of the interface it implements
        private static ConcurrentSeries<Integer, String> live(final ConcurrentSeries<Integer, String> series) {
            return (ConcurrentSeries<Integer, String>) Proxy.newProxyInstance(
                    ConcurrentSeriesTest.class.getClassLoader(), new Class<?>[] {ConcurrentSeries.class},
                    (proxy, method, args) -> {
                        if (method.getName().equals("snapshot")) {
                            return series;
                        }
                        try {
                            return method.invoke(series, args);
                        } catch (final InvocationTargetException e) {
                            throw e.getCause();
                        }
                    });
        }
    }

    @Test
    @DisplayName("the snapshot contract fails against a snapshot that is the live series")
    void snapshotContractFailsOnLiveSnapshot() throws ReflectiveOperationException {
        final LiveSnapshotRunner runner = new LiveSnapshotRunner();
        for (final String test : List.of("snapshotIsUnchangedByLaterWrites", "snapshotRefusesWrites")) {
            final Method method = SnapshotContract.class.getMethod(test);
            assertThatThrownBy(() -> {
                try {
                    method.invoke(runner);
                } catch (final InvocationTargetException e) {
                    throw e.getCause();
                }
            }).as(test).isInstanceOf(AssertionError.class);
        }
        SnapshotContract.class.getMethod("snapshotHoldsThePoints").invoke(runner);
    }
}
