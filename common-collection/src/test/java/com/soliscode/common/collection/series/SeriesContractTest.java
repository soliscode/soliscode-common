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

import java.util.AbstractMap;
import java.util.Collection;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import com.soliscode.common.test.contract.series.ConcurrentSeriesContract;
import com.soliscode.common.test.contract.series.SeriesContract;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.iterable.SpliteratorMethodContract;
import com.soliscode.test.contract.sequencedmap.SequencedMapMethods;
import com.soliscode.test.contract.support.WithIntegerElement;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.IntegerProvider;
import com.soliscode.test.provider.MapProvider;
import com.soliscode.test.provider.MapProviders;
import com.soliscode.test.provider.ObjectProvider;
import com.soliscode.test.provider.StringProvider;

/// `SeriesContract` (series.md section 13), which extends soliscode-test's `NavigableMapContract` and with it
/// `SortedMapContract`, `SequencedMapContract` and `MapContract`, on each series class and on three views of each: a
/// `descendingMap()`, a `tailMap` that every key the contracts put falls in, and a `subSeries(0, size())`, which is
/// unbounded. `putFirst` and `putLast` are unsupported, as on `TreeMap` (soliscode-test's own `TreeMapTest` marks them
/// so). The segmented series uses the least segment length, 4, so that the contracts' maps span several segments.
///
/// The concurrent series, [CopyOnWriteSeries] and [ReadWriteLockedSeries], and the same three views of each, run
/// [ConcurrentSeriesContract] (concurrent-series.md section 7), which adds soliscode-test's
/// `ConcurrentNavigableMapContract` and `ThreadSafeConcurrentMapContract` and the snapshot contract. Their key sets,
/// entry sets and values run soliscode-test's `SpliteratorMethodContract`, in classes of their own: a contract on an
/// `Iterable` has a `CollectionProvider`, and a map contract a `MapProvider`.
@DisplayName("Series contracts")
public class SeriesContractTest {

    private static final int SEGMENT_LENGTH = SegmentedArrayStorage.MIN_SEGMENT_LENGTH;

    private static MapProvider<Integer, String, ParallelArraySeries<Integer, String>> parallel() {
        return MapProviders.from(ParallelArraySeries::new, ParallelArraySeries::new, ParallelArraySeries::new,
                new IntegerProvider(), new StringProvider());
    }

    private static MapProvider<Integer, String, SegmentedArraySeries<Integer, String>> segmented() {
        return MapProviders.from(() -> new SegmentedArraySeries<>(SEGMENT_LENGTH),
                m -> new SegmentedArraySeries<>(SEGMENT_LENGTH, m),
                m -> new SegmentedArraySeries<>(SEGMENT_LENGTH, m),
                new IntegerProvider(), new StringProvider());
    }

    /// The contracts' set-up, shared by every nested class.
    abstract static class Base<M extends Series<Integer, String>> extends AbstractTest
            implements SeriesContract<M, Integer, String> {
        Base() {
            super();
            doesNotSupportMethod(SequencedMapMethods.PUT_FIRST);
            doesNotSupportMethod(SequencedMapMethods.PUT_LAST);
        }
    }

    @Nested
    @DisplayName("ParallelArraySeries")
    class Parallel extends Base<ParallelArraySeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, ParallelArraySeries<Integer, String>> provider() {
            return parallel();
        }
    }

    @Nested
    @DisplayName("SegmentedArraySeries")
    class Segmented extends Base<SegmentedArraySeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, SegmentedArraySeries<Integer, String>> provider() {
            return segmented();
        }
    }

    @Nested
    @DisplayName("ParallelArraySeries.descendingMap()")
    class ParallelDescending extends Base<Series<Integer, String>> {
        @Override
        public MapProvider<Integer, String, Series<Integer, String>> provider() {
            return MapProviders.wrap(parallel(), Series::descendingMap);
        }
    }

    @Nested
    @DisplayName("SegmentedArraySeries.descendingMap()")
    class SegmentedDescending extends Base<Series<Integer, String>> {
        @Override
        public MapProvider<Integer, String, Series<Integer, String>> provider() {
            return MapProviders.wrap(segmented(), Series::descendingMap);
        }
    }

    @Nested
    @DisplayName("ParallelArraySeries.tailMap(Integer.MIN_VALUE, true)")
    class ParallelTail extends Base<Series<Integer, String>> {
        @Override
        public MapProvider<Integer, String, Series<Integer, String>> provider() {
            return MapProviders.wrap(parallel(), s -> s.tailMap(Integer.MIN_VALUE, true));
        }
    }

    @Nested
    @DisplayName("SegmentedArraySeries.tailMap(Integer.MIN_VALUE, true)")
    class SegmentedTail extends Base<Series<Integer, String>> {
        @Override
        public MapProvider<Integer, String, Series<Integer, String>> provider() {
            return MapProviders.wrap(segmented(), s -> s.tailMap(Integer.MIN_VALUE, true));
        }
    }

    @Nested
    @DisplayName("ParallelArraySeries.subSeries(0, size())")
    class ParallelSubSeries extends Base<Series<Integer, String>> {
        @Override
        public MapProvider<Integer, String, Series<Integer, String>> provider() {
            return MapProviders.wrap(parallel(), s -> s.subSeries(0, s.size()));
        }
    }

    @Nested
    @DisplayName("SegmentedArraySeries.subSeries(0, size())")
    class SegmentedSubSeries extends Base<Series<Integer, String>> {
        @Override
        public MapProvider<Integer, String, Series<Integer, String>> provider() {
            return MapProviders.wrap(segmented(), s -> s.subSeries(0, s.size()));
        }
    }

    private static MapProvider<Integer, String, CopyOnWriteSeries<Integer, String>> copyOnWrite() {
        return MapProviders.from(CopyOnWriteSeries::new, CopyOnWriteSeries::new, CopyOnWriteSeries::new,
                new IntegerProvider(), new StringProvider());
    }

    private static MapProvider<Integer, String, ReadWriteLockedSeries<Integer, String>> locked() {
        return MapProviders.from(ReadWriteLockedSeries::new, ReadWriteLockedSeries::new, ReadWriteLockedSeries::new,
                new IntegerProvider(), new StringProvider());
    }

    abstract static class ConcurrentBase<M extends ConcurrentSeries<Integer, String>> extends AbstractTest
            implements ConcurrentSeriesContract<M, Integer, String> {
        ConcurrentBase() {
            super();
            doesNotSupportMethod(SequencedMapMethods.PUT_FIRST);
            doesNotSupportMethod(SequencedMapMethods.PUT_LAST);
        }
    }

    @Nested
    @DisplayName("CopyOnWriteSeries")
    class CopyOnWrite extends ConcurrentBase<CopyOnWriteSeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, CopyOnWriteSeries<Integer, String>> provider() {
            return copyOnWrite();
        }
    }

    @Nested
    @DisplayName("ReadWriteLockedSeries")
    class Locked extends ConcurrentBase<ReadWriteLockedSeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, ReadWriteLockedSeries<Integer, String>> provider() {
            return locked();
        }
    }

    @Nested
    @DisplayName("CopyOnWriteSeries.descendingMap()")
    class CopyOnWriteDescending extends ConcurrentBase<ConcurrentSeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, ConcurrentSeries<Integer, String>> provider() {
            return MapProviders.wrap(copyOnWrite(), ConcurrentSeries::descendingMap);
        }
    }

    @Nested
    @DisplayName("ReadWriteLockedSeries.descendingMap()")
    class LockedDescending extends ConcurrentBase<ConcurrentSeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, ConcurrentSeries<Integer, String>> provider() {
            return MapProviders.wrap(locked(), ConcurrentSeries::descendingMap);
        }
    }

    @Nested
    @DisplayName("CopyOnWriteSeries.tailMap(Integer.MIN_VALUE, true)")
    class CopyOnWriteTail extends ConcurrentBase<ConcurrentSeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, ConcurrentSeries<Integer, String>> provider() {
            return MapProviders.wrap(copyOnWrite(), s -> s.tailMap(Integer.MIN_VALUE, true));
        }
    }

    @Nested
    @DisplayName("ReadWriteLockedSeries.tailMap(Integer.MIN_VALUE, true)")
    class LockedTail extends ConcurrentBase<ConcurrentSeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, ConcurrentSeries<Integer, String>> provider() {
            return MapProviders.wrap(locked(), s -> s.tailMap(Integer.MIN_VALUE, true));
        }
    }

    @Nested
    @DisplayName("CopyOnWriteSeries.subSeries(0, size())")
    class CopyOnWriteSubSeries extends ConcurrentBase<ConcurrentSeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, ConcurrentSeries<Integer, String>> provider() {
            return MapProviders.wrap(copyOnWrite(), s -> s.subSeries(0, s.size()));
        }
    }

    @Nested
    @DisplayName("ReadWriteLockedSeries.subSeries(0, size())")
    class LockedSubSeries extends ConcurrentBase<ConcurrentSeries<Integer, String>> {
        @Override
        public MapProvider<Integer, String, ConcurrentSeries<Integer, String>> provider() {
            return MapProviders.wrap(locked(), s -> s.subSeries(0, s.size()));
        }
    }

    // ----- The spliterators of the concurrent series' sets -----

    /// Points in key order made of a key set's, values' or entry set's elements.
    private static <C extends Collection<E>, E> CollectionProvider<C, E> setsOf(
            final Supplier<ConcurrentSeries<Integer, Integer>> factory,
            final Function<ConcurrentSeries<Integer, Integer>, C> set,
            final Function<E, Map.Entry<Integer, Integer>> point, final ObjectProvider<E> elements) {
        final Function<Collection<E>, C> build = es -> {
            final ConcurrentSeries<Integer, Integer> s = factory.get();
            int i = 0;
            for (final E e : es) {
                final Map.Entry<Integer, Integer> p = point.apply(e);
                s.put(p.getKey() == null ? i : p.getKey(), p.getValue());
                i++;
            }
            return set.apply(s);
        };
        return CollectionProviders.from(() -> set.apply(factory.get()), c -> build.apply(c), build, elements);
    }

    /// Entries whose key and value are the same integer, so that each is a distinct point.
    private static final class EntryProvider implements ObjectProvider<Map.Entry<Integer, Integer>> {
        private final IntegerProvider integers = new IntegerProvider();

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

    private static CollectionProvider<NavigableSet<Integer>, Integer> keySets(
            final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        return setsOf(factory, ConcurrentSeries::navigableKeySet, k -> new AbstractMap.SimpleImmutableEntry<>(k, k),
                new IntegerProvider());
    }

    private static CollectionProvider<Collection<Integer>, Integer> valuesOf(
            final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        return setsOf(factory, ConcurrentSeries::values, v -> new AbstractMap.SimpleImmutableEntry<>(null, v),
                new IntegerProvider());
    }

    private static CollectionProvider<Set<Map.Entry<Integer, Integer>>, Map.Entry<Integer, Integer>> entriesOf(
            final Supplier<ConcurrentSeries<Integer, Integer>> factory) {
        return setsOf(factory, ConcurrentSeries::entrySet, e -> e, new EntryProvider());
    }

    @Nested
    @DisplayName("CopyOnWriteSeries.navigableKeySet() spliterator")
    class CopyOnWriteKeys extends AbstractTest
            implements SpliteratorMethodContract<NavigableSet<Integer>, Integer>, WithIntegerElement {
        @Override
        public CollectionProvider<NavigableSet<Integer>, Integer> provider() {
            return keySets(CopyOnWriteSeries::new);
        }
    }

    @Nested
    @DisplayName("ReadWriteLockedSeries.navigableKeySet() spliterator")
    class LockedKeys extends AbstractTest
            implements SpliteratorMethodContract<NavigableSet<Integer>, Integer>, WithIntegerElement {
        @Override
        public CollectionProvider<NavigableSet<Integer>, Integer> provider() {
            return keySets(ReadWriteLockedSeries::new);
        }
    }

    @Nested
    @DisplayName("CopyOnWriteSeries.values() spliterator")
    class CopyOnWriteValues extends AbstractTest
            implements SpliteratorMethodContract<Collection<Integer>, Integer>, WithIntegerElement {
        @Override
        public CollectionProvider<Collection<Integer>, Integer> provider() {
            return valuesOf(CopyOnWriteSeries::new);
        }
    }

    @Nested
    @DisplayName("ReadWriteLockedSeries.values() spliterator")
    class LockedValues extends AbstractTest
            implements SpliteratorMethodContract<Collection<Integer>, Integer>, WithIntegerElement {
        @Override
        public CollectionProvider<Collection<Integer>, Integer> provider() {
            return valuesOf(ReadWriteLockedSeries::new);
        }
    }

    @Nested
    @DisplayName("CopyOnWriteSeries.entrySet() spliterator")
    class CopyOnWriteEntries extends AbstractTest
            implements SpliteratorMethodContract<Set<Map.Entry<Integer, Integer>>, Map.Entry<Integer, Integer>> {
        @Override
        public CollectionProvider<Set<Map.Entry<Integer, Integer>>, Map.Entry<Integer, Integer>> provider() {
            return entriesOf(CopyOnWriteSeries::new);
        }

        @Override
        public ObjectProvider<Map.Entry<Integer, Integer>> elementProvider() {
            return new EntryProvider();
        }
    }

    @Nested
    @DisplayName("ReadWriteLockedSeries.entrySet() spliterator")
    class LockedEntries extends AbstractTest
            implements SpliteratorMethodContract<Set<Map.Entry<Integer, Integer>>, Map.Entry<Integer, Integer>> {
        @Override
        public CollectionProvider<Set<Map.Entry<Integer, Integer>>, Map.Entry<Integer, Integer>> provider() {
            return entriesOf(ReadWriteLockedSeries::new);
        }

        @Override
        public ObjectProvider<Map.Entry<Integer, Integer>> elementProvider() {
            return new EntryProvider();
        }
    }
}
