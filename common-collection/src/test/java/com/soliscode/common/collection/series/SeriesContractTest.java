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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import com.soliscode.common.test.contract.series.SeriesContract;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.sequencedmap.SequencedMapMethods;
import com.soliscode.test.provider.IntegerProvider;
import com.soliscode.test.provider.MapProvider;
import com.soliscode.test.provider.MapProviders;
import com.soliscode.test.provider.StringProvider;

/// `SeriesContract` (series.md section 13), which extends soliscode-test's `NavigableMapContract` and with it
/// `SortedMapContract`, `SequencedMapContract` and `MapContract`, on each series class and on three views of each: a
/// `descendingMap()`, a `tailMap` that every key the contracts put falls in, and a `subSeries(0, size())`, which is
/// unbounded. `putFirst` and `putLast` are unsupported, as on `TreeMap` (soliscode-test's own `TreeMapTest` marks them
/// so). The segmented series uses the least segment length, 4, so that the contracts' maps span several segments.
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
}
