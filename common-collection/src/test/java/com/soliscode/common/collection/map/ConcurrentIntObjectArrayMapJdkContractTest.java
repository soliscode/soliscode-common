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

import java.util.AbstractMap;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.concurrentmap.ThreadSafeConcurrentMapContract;
import com.soliscode.test.contract.iterable.SpliteratorMethodContract;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.IntegerProvider;
import com.soliscode.test.provider.MapProvider;
import com.soliscode.test.provider.MapProviders;
import com.soliscode.test.provider.ObjectProvider;
import com.soliscode.test.provider.StringProvider;

/// Runs soliscode-test's contracts for the JDK's interfaces on [ConcurrentIntObjectArrayMap] through its boxed
/// methods: `ThreadSafeConcurrentMapContract` (with `ConcurrentMapContract`, `MapContract` and the view contracts in
/// it) on the map, and `SpliteratorMethodContract` on its key set, values and entry set (int-object-map.md section 5).
/// The keys are bounded to the map's range, `-KEY_BOUND` to `KEY_BOUND`.
@DisplayName("JDK contracts on ConcurrentIntObjectArrayMap")
public class ConcurrentIntObjectArrayMapJdkContractTest {

    /// The greatest key the providers make, and the negation of the least.
    static final int KEY_BOUND = 1 << 16;

    /// Makes the test.
    public ConcurrentIntObjectArrayMapJdkContractTest() {
        super();
    }

    /// Integers from `-KEY_BOUND` to `KEY_BOUND`, which the maps here can hold.
    static final class BoundedIntegers extends IntegerProvider {
        @Override
        public long maxIntegerValue() {
            return KEY_BOUND;
        }

        @Override
        public long minIntegerValue() {
            return -KEY_BOUND;
        }
    }

    private <V> ConcurrentIntObjectArrayMap<V> empty() {
        return new ConcurrentIntObjectArrayMap<>(-KEY_BOUND, KEY_BOUND);
    }

    private <V> ConcurrentIntObjectArrayMap<V> copy(final Map<Integer, V> map) {
        final ConcurrentIntObjectArrayMap<V> m = empty();
        m.putAll(map);
        return m;
    }

    @Nested
    @DisplayName("ConcurrentIntObjectArrayMap")
    class WholeMap extends AbstractTest
            implements ThreadSafeConcurrentMapContract<ConcurrentIntObjectArrayMap<String>, Integer, String> {
        @Override
        public MapProvider<Integer, String, ConcurrentIntObjectArrayMap<String>> provider() {
            return MapProviders.from(() -> empty(), m -> copy(m), m -> copy(m), new BoundedIntegers(),
                    new StringProvider());
        }
    }

    /// A key set, values or entry set of a map holding the elements given, each made into an entry by `point`.
    private <C extends Collection<E>, E> CollectionProvider<C, E> viewsOf(
            final Function<ConcurrentIntObjectArrayMap<Integer>, C> view,
            final Function<E, Map.Entry<Integer, Integer>> point, final ObjectProvider<E> elements) {
        final Function<Collection<E>, C> build = es -> {
            final ConcurrentIntObjectArrayMap<Integer> m = empty();
            int i = -KEY_BOUND;
            for (final E e : es) {
                final Map.Entry<Integer, Integer> p = point.apply(e);
                m.put(p.getKey() == null ? i : p.getKey(), p.getValue());
                i++;
            }
            return view.apply(m);
        };
        return CollectionProviders.from(() -> view.apply(empty()), build::apply, build, elements);
    }

    /// Entries whose key and value are the same bounded integer, so that each is a distinct entry.
    static final class EntryProvider implements ObjectProvider<Map.Entry<Integer, Integer>> {
        private final BoundedIntegers integers = new BoundedIntegers();

        @Override
        public Map.Entry<Integer, Integer> defaultInstance() {
            final Integer i = integers.defaultInstance();
            return new AbstractMap.SimpleImmutableEntry<>(i, i);
        }

        @Override
        public Map.Entry<Integer, Integer> createInstance(final long seed) {
            final Integer i = integers.createInstance(seed);
            return new AbstractMap.SimpleImmutableEntry<>(i, i);
        }

        @Override
        public Map.Entry<Integer, Integer> copyInstance(final Map.Entry<Integer, Integer> e) {
            return new AbstractMap.SimpleImmutableEntry<>(e.getKey(), e.getValue());
        }
    }

    @Nested
    @DisplayName("ConcurrentIntObjectArrayMap.keySet() spliterator")
    class Keys extends AbstractTest implements SpliteratorMethodContract<Set<Integer>, Integer> {
        @Override
        public CollectionProvider<Set<Integer>, Integer> provider() {
            return viewsOf(ConcurrentIntObjectArrayMap::keySet, k -> new AbstractMap.SimpleImmutableEntry<>(k, k),
                    new BoundedIntegers());
        }

        @Override
        public ObjectProvider<Integer> elementProvider() {
            return new BoundedIntegers();
        }
    }

    @Nested
    @DisplayName("ConcurrentIntObjectArrayMap.values() spliterator")
    class Values extends AbstractTest implements SpliteratorMethodContract<Collection<Integer>, Integer> {
        @Override
        public CollectionProvider<Collection<Integer>, Integer> provider() {
            return viewsOf(ConcurrentIntObjectArrayMap::values, v -> new AbstractMap.SimpleImmutableEntry<>(null, v),
                    new BoundedIntegers());
        }

        @Override
        public ObjectProvider<Integer> elementProvider() {
            return new BoundedIntegers();
        }
    }

    @Nested
    @DisplayName("ConcurrentIntObjectArrayMap.entrySet() spliterator")
    class Entries extends AbstractTest
            implements SpliteratorMethodContract<Set<Map.Entry<Integer, Integer>>,
                    Map.Entry<Integer, Integer>> {
        @Override
        public CollectionProvider<Set<Map.Entry<Integer, Integer>>, Map.Entry<Integer, Integer>>
                provider() {
            return viewsOf(ConcurrentIntObjectArrayMap::entrySet, e -> e, new EntryProvider());
        }

        @Override
        public ObjectProvider<Map.Entry<Integer, Integer>> elementProvider() {
            return new EntryProvider();
        }
    }
}
