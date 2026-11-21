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

import java.time.LocalDate;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import com.soliscode.performance.AllocationBound;
import com.soliscode.performance.Factor;
import com.soliscode.performance.Tolerance;

/// The benchmark of building, the as-of lookup, the end points and reading by index (#19, series.md section 11), on
/// [ParallelArraySeries], [SegmentedArraySeries] and [TreeMap], measured by the performance gate (#45;
/// build-and-test.md, "Performance").
///
/// Each measurement of each implementation is a method of its own, so that JMH runs it in a fork of its own and no
/// call site sees two classes: measured in one JVM, the implementation measured second ran up to 4 times slower.
/// Each implementation's state holds its concrete type, and JMH builds only the states a method uses. The reads walk
/// [#BLOCK] of a million random queries from a cursor, so that they land anywhere in the 1M-point structure, as #19's
/// did, and are not cache-resident. The factors are section 11's targets that compare two measurements; the
/// allocation bounds are on the series' reads that allocated under 0.01 B/op in #45's first measurement (the
/// segmented series' ends allocated 0.04, and have none).
///
/// Each case runs in 3 forks of 3 measurement iterations (#45): with one fork, a run sees one JVM, and the
/// memory-heavy cases scored about 30% slower in some JVMs than in others (asOfTreeMap 343 and 443 ns), which
/// read as a regression.
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Fork(3)
@Warmup(iterations = 2, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 3, time = 500, timeUnit = TimeUnit.MILLISECONDS)
public class SeriesBenchmark {

    /// The reads each invocation of a read case makes.
    static final int BLOCK = 1024;

    private static final int LARGE = 1_000_000;
    private static final int RANDOM_BUILD = 100_000;
    private static final int SMALL = 1_000;
    private static final int READS = 1_000_000;
    private static final LocalDate BASE = LocalDate.of(1900, 1, 1);
    private static final long SEED = 19L;

    /// The keys, the shuffled keys and the queries, shared and read only.
    @State(Scope.Benchmark)
    public static class Keys {
        LocalDate[] large;
        LocalDate[] randomBuild;
        LocalDate[] small;
        LocalDate[] queries;
        int[] indexes;

        /// Makes the keys every other day from [#BASE], the first [#RANDOM_BUILD] of them shuffled, and the queries:
        /// any day of the large series' span, and any of its indexes.
        @Setup(Level.Trial)
        public void setUp() {
            large = keys(LARGE);
            small = keys(SMALL);
            randomBuild = keys(RANDOM_BUILD);
            final Random random = new Random(SEED);
            for (int i = randomBuild.length - 1; i > 0; i--) {
                final int j = random.nextInt(i + 1);
                final LocalDate t = randomBuild[i];
                randomBuild[i] = randomBuild[j];
                randomBuild[j] = t;
            }
            queries = new LocalDate[READS];
            indexes = new int[READS];
            for (int i = 0; i < READS; i++) {
                queries[i] = BASE.plusDays(random.nextInt(2 * LARGE));
                indexes[i] = random.nextInt(LARGE);
            }
        }

        private static LocalDate[] keys(final int n) {
            final LocalDate[] keys = new LocalDate[n];
            for (int i = 0; i < n; i++) {
                keys[i] = BASE.plusDays(2L * i);
            }
            return keys;
        }
    }

    /// A thread's position in the queries.
    @State(Scope.Thread)
    public static class Cursor {
        int next;

        /// The start of the next block, moving the cursor past it; back to the start where a whole block no longer
        /// fits.
        int block() {
            if (next + BLOCK > READS) {
                next = 0;
            }
            final int start = next;
            next = start + BLOCK;
            return start;
        }
    }

    /// A [ParallelArraySeries] of the 1M keys and one of the 1k keys.
    @State(Scope.Benchmark)
    public static class Parallel {
        ParallelArraySeries<LocalDate, Double> large;
        ParallelArraySeries<LocalDate, Double> small;

        /// Builds both.
        ///
        /// @param keys the keys
        @Setup(Level.Trial)
        public void setUp(final Keys keys) {
            large = new ParallelArraySeries<>();
            fill(large, keys.large);
            small = new ParallelArraySeries<>();
            fill(small, keys.small);
        }
    }

    /// A [SegmentedArraySeries] of the 1M keys and one of the 1k keys.
    @State(Scope.Benchmark)
    public static class Segmented {
        SegmentedArraySeries<LocalDate, Double> large;
        SegmentedArraySeries<LocalDate, Double> small;

        /// Builds both.
        ///
        /// @param keys the keys
        @Setup(Level.Trial)
        public void setUp(final Keys keys) {
            large = new SegmentedArraySeries<>();
            fill(large, keys.large);
            small = new SegmentedArraySeries<>();
            fill(small, keys.small);
        }
    }

    /// A [TreeMap] of the 1M keys.
    @State(Scope.Benchmark)
    public static class Tree {
        TreeMap<LocalDate, Double> large;

        /// Builds it.
        ///
        /// @param keys the keys
        @Setup(Level.Trial)
        public void setUp(final Keys keys) {
            large = new TreeMap<>();
            for (int i = 0; i < keys.large.length; i++) {
                large.put(keys.large[i], (double) i);
            }
        }
    }

    private static void fill(final Series<LocalDate, Double> series, final LocalDate[] keys) {
        for (int i = 0; i < keys.length; i++) {
            series.put(keys[i], (double) i);
        }
    }

    /// Builds a [ParallelArraySeries] of the 1M keys in order.
    ///
    /// Its tolerance is 15%, by the user's decision on #45: it scored 9.8% at 10 samples, too near 10%.
    ///
    /// @param keys the keys
    /// @return the series
    @Benchmark
    @Warmup(iterations = 2, time = 1)
    @Measurement(iterations = 3, time = 1)
    @Factor(reference = "buildOrderedTreeMap", max = 1.0)
    @Tolerance(time = 0.15)
    public ParallelArraySeries<LocalDate, Double> buildOrderedParallel(final Keys keys) {
        final ParallelArraySeries<LocalDate, Double> series = new ParallelArraySeries<>();
        final LocalDate[] k = keys.large;
        for (int i = 0; i < k.length; i++) {
            series.put(k[i], (double) i);
        }
        return series;
    }

    /// Builds a [SegmentedArraySeries] of the 1M keys in order.
    ///
    /// @param keys the keys
    /// @return the series
    @Benchmark
    @Warmup(iterations = 2, time = 1)
    @Measurement(iterations = 3, time = 1)
    @Factor(reference = "buildOrderedTreeMap", max = 1.0)
    public SegmentedArraySeries<LocalDate, Double> buildOrderedSegmented(final Keys keys) {
        final SegmentedArraySeries<LocalDate, Double> series = new SegmentedArraySeries<>();
        final LocalDate[] k = keys.large;
        for (int i = 0; i < k.length; i++) {
            series.put(k[i], (double) i);
        }
        return series;
    }

    /// Builds a [TreeMap] of the 1M keys in order: the reference of the series' build.
    ///
    /// @param keys the keys
    /// @return the map
    @Benchmark
    @Warmup(iterations = 2, time = 1)
    @Measurement(iterations = 3, time = 1)
    public TreeMap<LocalDate, Double> buildOrderedTreeMap(final Keys keys) {
        final TreeMap<LocalDate, Double> map = new TreeMap<>();
        final LocalDate[] k = keys.large;
        for (int i = 0; i < k.length; i++) {
            map.put(k[i], (double) i);
        }
        return map;
    }

    /// Builds a [ParallelArraySeries] of the 100k shuffled keys: recorded, with no factor, since its insertion is
    /// `O(n)` by design.
    ///
    /// @param keys the keys
    /// @return the series
    @Benchmark
    @Warmup(iterations = 2, time = 1)
    @Measurement(iterations = 3, time = 1)
    public ParallelArraySeries<LocalDate, Double> buildRandomParallel(final Keys keys) {
        final ParallelArraySeries<LocalDate, Double> series = new ParallelArraySeries<>();
        final LocalDate[] k = keys.randomBuild;
        for (int i = 0; i < k.length; i++) {
            series.put(k[i], (double) i);
        }
        return series;
    }

    /// Builds a [SegmentedArraySeries] of the 100k shuffled keys.
    ///
    /// @param keys the keys
    /// @return the series
    @Benchmark
    @Warmup(iterations = 2, time = 1)
    @Measurement(iterations = 3, time = 1)
    @Factor(reference = "buildRandomTreeMap", max = 3.0)
    public SegmentedArraySeries<LocalDate, Double> buildRandomSegmented(final Keys keys) {
        final SegmentedArraySeries<LocalDate, Double> series = new SegmentedArraySeries<>();
        final LocalDate[] k = keys.randomBuild;
        for (int i = 0; i < k.length; i++) {
            series.put(k[i], (double) i);
        }
        return series;
    }

    /// Builds a [TreeMap] of the 100k shuffled keys: the reference of the series' build.
    ///
    /// @param keys the keys
    /// @return the map
    @Benchmark
    @Warmup(iterations = 2, time = 1)
    @Measurement(iterations = 3, time = 1)
    public TreeMap<LocalDate, Double> buildRandomTreeMap(final Keys keys) {
        final TreeMap<LocalDate, Double> map = new TreeMap<>();
        final LocalDate[] k = keys.randomBuild;
        for (int i = 0; i < k.length; i++) {
            map.put(k[i], (double) i);
        }
        return map;
    }

    /// An as-of lookup on the 1M-point [ParallelArraySeries].
    ///
    /// @param keys the queries
    /// @param cursor the position in them
    /// @param state the series
    /// @param blackhole takes each value
    @Benchmark
    @OperationsPerInvocation(BLOCK)
    @Factor(reference = "asOfTreeMap", max = 1.0)
    @AllocationBound(bytesPerOp = 0.5)
    public void asOfParallel(final Keys keys, final Cursor cursor, final Parallel state, final Blackhole blackhole) {
        final ParallelArraySeries<LocalDate, Double> series = state.large;
        final LocalDate[] q = keys.queries;
        final int start = cursor.block();
        for (int i = start; i < start + BLOCK; i++) {
            blackhole.consume(series.valueAsOf(q[i]));
        }
    }

    /// An as-of lookup on the 1M-point [SegmentedArraySeries].
    ///
    /// @param keys the queries
    /// @param cursor the position in them
    /// @param state the series
    /// @param blackhole takes each value
    @Benchmark
    @OperationsPerInvocation(BLOCK)
    @Factor(reference = "asOfTreeMap", max = 1.0)
    @AllocationBound(bytesPerOp = 0.5)
    public void asOfSegmented(final Keys keys, final Cursor cursor, final Segmented state, final Blackhole blackhole) {
        final SegmentedArraySeries<LocalDate, Double> series = state.large;
        final LocalDate[] q = keys.queries;
        final int start = cursor.block();
        for (int i = start; i < start + BLOCK; i++) {
            blackhole.consume(series.valueAsOf(q[i]));
        }
    }

    /// `floorEntry(key).getValue()` on the 1M-point [TreeMap]: the reference of the series' as-of lookup.
    ///
    /// Its tolerance is the ceiling, 25%, by the user's decision on #45: it scored 343 and 443 ns in different
    /// JVMs, and 20.4% at 3 forks. A slow JVM here only loosens the two series' factors.
    ///
    /// @param keys the queries
    /// @param cursor the position in them
    /// @param state the map
    /// @param blackhole takes each value
    @Benchmark
    @Tolerance(time = 0.25)
    @OperationsPerInvocation(BLOCK)
    public void asOfTreeMap(final Keys keys, final Cursor cursor, final Tree state, final Blackhole blackhole) {
        final TreeMap<LocalDate, Double> map = state.large;
        final LocalDate[] q = keys.queries;
        final int start = cursor.block();
        for (int i = start; i < start + BLOCK; i++) {
            blackhole.consume(map.floorEntry(q[i]).getValue());
        }
    }

    /// The first and last values of the 1k-point [ParallelArraySeries]: the reference of the 1M-point one.
    ///
    /// @param state the series
    /// @param blackhole takes each value
    @Benchmark
    @AllocationBound(bytesPerOp = 0.5)
    public void endsSmallParallel(final Parallel state, final Blackhole blackhole) {
        blackhole.consume(state.small.firstEntry().getValue());
        blackhole.consume(state.small.lastEntry().getValue());
    }

    /// The first and last values of the 1M-point [ParallelArraySeries], constant per read.
    ///
    /// @param state the series
    /// @param blackhole takes each value
    @Benchmark
    @Factor(reference = "endsSmallParallel", max = 1.5)
    @AllocationBound(bytesPerOp = 0.5)
    public void endsLargeParallel(final Parallel state, final Blackhole blackhole) {
        blackhole.consume(state.large.firstEntry().getValue());
        blackhole.consume(state.large.lastEntry().getValue());
    }

    /// The first and last values of the 1k-point [SegmentedArraySeries]: the reference of the 1M-point one.
    ///
    /// @param state the series
    /// @param blackhole takes each value
    @Benchmark
    public void endsSmallSegmented(final Segmented state, final Blackhole blackhole) {
        blackhole.consume(state.small.firstEntry().getValue());
        blackhole.consume(state.small.lastEntry().getValue());
    }

    /// The first and last values of the 1M-point [SegmentedArraySeries], constant per read.
    ///
    /// @param state the series
    /// @param blackhole takes each value
    @Benchmark
    @Factor(reference = "endsSmallSegmented", max = 1.5)
    public void endsLargeSegmented(final Segmented state, final Blackhole blackhole) {
        blackhole.consume(state.large.firstEntry().getValue());
        blackhole.consume(state.large.lastEntry().getValue());
    }

    /// The value at a random index of the 1M-point [ParallelArraySeries].
    ///
    /// @param keys the indexes
    /// @param cursor the position in them
    /// @param state the series
    /// @param blackhole takes each value
    @Benchmark
    @OperationsPerInvocation(BLOCK)
    @AllocationBound(bytesPerOp = 0.5)
    public void indexParallel(final Keys keys, final Cursor cursor, final Parallel state, final Blackhole blackhole) {
        final ParallelArraySeries<LocalDate, Double> series = state.large;
        final int[] x = keys.indexes;
        final int start = cursor.block();
        for (int i = start; i < start + BLOCK; i++) {
            blackhole.consume(series.valueAt(x[i]));
        }
    }

    /// The value at a random index of the 1M-point [SegmentedArraySeries]. No factor (the user's decision on #45):
    /// series.md section 11's target, within 2 times [#indexParallel], was missed on #19, and stays recorded there.
    ///
    /// @param keys the indexes
    /// @param cursor the position in them
    /// @param state the series
    /// @param blackhole takes each value
    @Benchmark
    @OperationsPerInvocation(BLOCK)
    @AllocationBound(bytesPerOp = 0.5)
    public void indexSegmented(final Keys keys, final Cursor cursor, final Segmented state,
                               final Blackhole blackhole) {
        final SegmentedArraySeries<LocalDate, Double> series = state.large;
        final int[] x = keys.indexes;
        final int start = cursor.block();
        for (int i = start; i < start + BLOCK; i++) {
            blackhole.consume(series.valueAt(x[i]));
        }
    }
}
