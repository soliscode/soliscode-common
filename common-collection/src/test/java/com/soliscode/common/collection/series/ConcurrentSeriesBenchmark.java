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
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Threads;
import org.openjdk.jmh.annotations.Timeout;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import com.soliscode.performance.Tolerance;

/// The benchmark of the concurrent series against [ConcurrentSkipListMap] and a [ParallelArraySeries] behind a lock
/// taken for every call, for reads and writes, with and without contention (#20, concurrent-series.md section 8),
/// measured by the performance gate (#45; build-and-test.md, "Performance").
///
/// JMH forks each value of [Subject#impl], so each implementation runs in a JVM of its own, where every call is
/// monomorphic. The gate reads only a case's primary row, so the side of a contended case that is not measured runs
/// on threads of the benchmark's own ([Writer], [Readers]), started before each iteration and stopped after it; a
/// failure on one of them, or one that does not stop, fails the benchmark.
///
/// Its cases take 10 measurement iterations, where the module's default is 5: with 5, 13 of its 28 cases were too
/// noisy for the gate on #45's first full run, the contended ones above all (build-and-test.md, "Turning it on").
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Measurement(iterations = 10, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Timeout(time = 60)
public class ConcurrentSeriesBenchmark {

    /// The keys or queries each invocation of a read or put case walks.
    static final int BLOCK = 1024;

    private static final int POINTS = 100_000;
    private static final int SMALL = 10_000;
    private static final int READERS = 4;
    private static final long PAUSE_NANOS = 10_000L;
    private static final int LIMIT_SECONDS = 60;
    private static final LocalDate BASE = LocalDate.of(1900, 1, 1);
    private static final long SEED = 20L;

    /// An as-of lookup on one implementation.
    @FunctionalInterface
    interface AsOf {
        Double read(Map<LocalDate, Double> map, LocalDate key);
    }

    /// The implementation under measurement, its as-of lookup, and the seeds of the threads' keys.
    @State(Scope.Benchmark)
    public static class Subject {
        /// The implementation.
        @Param({"CopyOnWriteSeries", "ReadWriteLockedSeries", "ConcurrentSkipListMap", "LockedParallelArraySeries"})
        protected String impl;

        Supplier<Map<LocalDate, Double>> factory;
        AsOf asOf;
        LocalDate[] keys;
        final AtomicInteger seeds = new AtomicInteger();

        /// Picks the implementation, and makes the 100k keys every other day.
        @Setup(Level.Trial)
        public void setUp() {
            switch (impl) {
                case "CopyOnWriteSeries" -> {
                    factory = CopyOnWriteSeries::new;
                    asOf = (m, k) -> ((CopyOnWriteSeries<LocalDate, Double>) m).valueAsOf(k);
                }
                case "ReadWriteLockedSeries" -> {
                    factory = ReadWriteLockedSeries::new;
                    asOf = (m, k) -> ((ReadWriteLockedSeries<LocalDate, Double>) m).valueAsOf(k);
                }
                case "ConcurrentSkipListMap" -> {
                    factory = ConcurrentSkipListMap::new;
                    asOf = (m, k) -> ((ConcurrentSkipListMap<LocalDate, Double>) m).floorEntry(k).getValue();
                }
                case "LockedParallelArraySeries" -> {
                    factory = LockedSeries::new;
                    asOf = (m, k) -> ((LockedSeries) m).valueAsOf(k);
                }
                default -> throw new IllegalArgumentException("impl: unknown implementation " + impl);
            }
            keys = new LocalDate[POINTS];
            for (int i = 0; i < POINTS; i++) {
                keys[i] = BASE.plusDays(2L * i);
            }
        }

        Map<LocalDate, Double> built(final int n) {
            final Map<LocalDate, Double> m = factory.get();
            for (int i = 0; i < n; i++) {
                m.put(keys[i], (double) i);
            }
            return m;
        }

        /// Dates or keys for one thread, any day of an `n`-point series' span, with a seed of the thread's own.
        LocalDate[] draw(final int n) {
            final Random random = new Random(SEED + seeds.getAndIncrement());
            final LocalDate[] q = new LocalDate[BLOCK];
            for (int i = 0; i < BLOCK; i++) {
                q[i] = BASE.plusDays(random.nextInt(2 * n));
            }
            return q;
        }
    }

    /// A [ParallelArraySeries] behind a [ReentrantLock] taken for every call: the lock-around-every-call use.
    private static final class LockedSeries extends AbstractMap<LocalDate, Double> {
        private final ReentrantLock lock = new ReentrantLock();
        private final ParallelArraySeries<LocalDate, Double> series = new ParallelArraySeries<>();

        @Override
        public Double put(final LocalDate key, final Double value) {
            lock.lock();
            try {
                return series.put(key, value);
            } finally {
                lock.unlock();
            }
        }

        Double valueAsOf(final LocalDate key) {
            lock.lock();
            try {
                return series.valueAsOf(key);
            } finally {
                lock.unlock();
            }
        }

        @Override
        public Set<Map.Entry<LocalDate, Double>> entrySet() {
            throw new UnsupportedOperationException();
        }
    }

    /// The series of 100k points, built again before each iteration.
    @State(Scope.Benchmark)
    public static class Points {
        Map<LocalDate, Double> map;

        /// Builds it.
        ///
        /// @param subject the implementation
        @Setup(Level.Iteration)
        public void setUp(final Subject subject) {
            map = subject.built(POINTS);
        }
    }

    /// The series of 10k points, built again before each iteration.
    @State(Scope.Benchmark)
    public static class SmallPoints {
        Map<LocalDate, Double> map;

        /// Builds it.
        ///
        /// @param subject the implementation
        @Setup(Level.Iteration)
        public void setUp(final Subject subject) {
            map = subject.built(SMALL);
        }
    }

    /// A thread's dates on the 100k points.
    @State(Scope.Thread)
    public static class Queries {
        LocalDate[] dates;

        /// Draws them.
        ///
        /// @param subject the implementation, which gives the seed
        @Setup(Level.Trial)
        public void setUp(final Subject subject) {
            dates = subject.draw(POINTS);
        }
    }

    /// A thread's keys on the 10k points.
    @State(Scope.Thread)
    public static class SmallKeys {
        LocalDate[] dates;

        /// Draws them.
        ///
        /// @param subject the implementation, which gives the seed
        @Setup(Level.Trial)
        public void setUp(final Subject subject) {
            dates = subject.draw(SMALL);
        }
    }

    /// Threads of the benchmark's own, each running its loop until stopped; the first failure is kept.
    abstract static class Background {
        private final List<Thread> threads = new ArrayList<>();
        private final AtomicReference<Throwable> failure = new AtomicReference<>();
        private volatile boolean stop;

        /// Starts `count` threads, thread `t` running `loops.apply(t)` until stopped.
        void start(final String impl, final int count, final IntFunction<Runnable> loops) {
            stop = false;
            failure.set(null);
            threads.clear();
            for (int t = 0; t < count; t++) {
                final Runnable loop = loops.apply(t);
                final Thread thread = new Thread(() -> {
                    try {
                        while (!stop) {
                            loop.run();
                        }
                    } catch (final RuntimeException | Error e) {
                        failure.compareAndSet(null, e);
                    }
                }, impl + "-background-" + t);
                thread.setDaemon(true);
                threads.add(thread);
                thread.start();
            }
        }

        void stop(final String impl) throws InterruptedException {
            stop = true;
            for (final Thread thread : threads) {
                thread.join(TimeUnit.SECONDS.toMillis(LIMIT_SECONDS));
                if (thread.isAlive()) {
                    throw new AssertionError(impl + ": " + thread.getName() + " did not stop in " + LIMIT_SECONDS
                            + " s");
                }
            }
            final Throwable t = failure.get();
            if (t != null) {
                throw new AssertionError(impl + ": a background thread failed", t);
            }
        }
    }

    /// A writer appending after the last point, parked [#PAUSE_NANOS] after each append, so that it makes about
    /// 100,000 appends a second at most.
    @State(Scope.Benchmark)
    public static class Writer extends Background {
        private String impl;

        /// Starts the writer on this iteration's series.
        ///
        /// @param subject the implementation
        /// @param points the series, built before this runs
        @Setup(Level.Iteration)
        public void setUp(final Subject subject, final Points points) {
            impl = subject.impl;
            final Map<LocalDate, Double> map = points.map;
            final LocalDate[] next = {BASE.plusDays(2L * POINTS)};
            start(impl, 1, t -> () -> {
                map.put(next[0], 1.0);
                next[0] = next[0].plusDays(2);
                LockSupport.parkNanos(PAUSE_NANOS);
            });
        }

        /// Stops the writer, failing if it failed or did not stop.
        ///
        /// @throws InterruptedException if interrupted while joining it
        @TearDown(Level.Iteration)
        public void tearDown() throws InterruptedException {
            stop(impl);
        }
    }

    /// Four readers looking up without pause, each walking dates of its own, as the JUnit class's readers did.
    @State(Scope.Benchmark)
    public static class Readers extends Background {
        private String impl;
        private LocalDate[][] dates;

        /// Draws each reader's dates, once for the trial, each with a seed of its own.
        ///
        /// @param subject the implementation, which gives the seeds
        @Setup(Level.Trial)
        public void draw(final Subject subject) {
            dates = new LocalDate[READERS][];
            for (int r = 0; r < READERS; r++) {
                dates[r] = subject.draw(POINTS);
            }
        }

        /// Starts the readers on this iteration's series.
        ///
        /// @param subject the implementation
        /// @param points the series, built before this runs
        @Setup(Level.Iteration)
        public void setUp(final Subject subject, final Points points) {
            impl = subject.impl;
            final Map<LocalDate, Double> map = points.map;
            final AsOf asOf = subject.asOf;
            start(impl, READERS, r -> () -> {
                double sum = 0;
                for (final LocalDate d : dates[r]) {
                    sum += asOf.read(map, d);
                }
                if (Double.isNaN(sum)) {
                    throw new AssertionError("unreachable: keeps the reads live");
                }
            });
        }

        /// Stops the readers, failing if one failed or did not stop.
        ///
        /// @throws InterruptedException if interrupted while joining them
        @TearDown(Level.Iteration)
        public void tearDown() throws InterruptedException {
            stop(impl);
        }
    }

    private static void lookUp(final Subject subject, final Map<LocalDate, Double> map, final LocalDate[] dates,
                               final Blackhole blackhole) {
        final AsOf asOf = subject.asOf;
        for (final LocalDate d : dates) {
            blackhole.consume(asOf.read(map, d));
        }
    }

    private static void putAll(final Map<LocalDate, Double> map, final LocalDate[] keys, final Blackhole blackhole) {
        for (int i = 0; i < keys.length; i++) {
            blackhole.consume(map.put(keys[i], (double) i));
        }
    }

    /// An as-of lookup on 100k points, one thread.
    ///
    /// @param subject the implementation
    /// @param points the series
    /// @param queries the thread's dates
    /// @param blackhole takes each value
    @Benchmark
    @OperationsPerInvocation(BLOCK)
    public void asOf(final Subject subject, final Points points, final Queries queries, final Blackhole blackhole) {
        lookUp(subject, points.map, queries.dates, blackhole);
    }

    /// The same, four readers at once.
    ///
    /// Its tolerance is the ceiling, 25%, by the user's decision on #45: under contention its `ReadWriteLockedSeries`
    /// case scored 16.0% at 10 samples.
    ///
    /// @param subject the implementation
    /// @param points the series
    /// @param queries the thread's dates
    /// @param blackhole takes each value
    @Benchmark
    @Threads(READERS)
    @OperationsPerInvocation(BLOCK)
    @Tolerance(time = 0.25)
    public void asOfReaders(final Subject subject, final Points points, final Queries queries,
                            final Blackhole blackhole) {
        lookUp(subject, points.map, queries.dates, blackhole);
    }

    /// The same, four readers at once while a [Writer] appends.
    ///
    /// Its tolerance is 15%, by the user's decision on #45: its `ConcurrentSkipListMap` case scored 9.6% at 10 samples,
    /// too near 10%.
    ///
    /// @param subject the implementation
    /// @param points the series
    /// @param writer the writer, which runs meanwhile
    /// @param queries the thread's dates
    /// @param blackhole takes each value
    @Benchmark
    @Threads(READERS)
    @OperationsPerInvocation(BLOCK)
    @Tolerance(time = 0.15)
    public void asOfWithWriter(final Subject subject, final Points points, final Writer writer, final Queries queries,
                               final Blackhole blackhole) {
        lookUp(subject, points.map, queries.dates, blackhole);
    }

    /// Builds a series of 100k points by `put` in key order.
    ///
    /// @param subject the implementation
    /// @return the series
    @Benchmark
    @Fork(3)
    @Warmup(iterations = 2, time = 1)
    @Measurement(iterations = 3, time = 1)
    public Map<LocalDate, Double> build(final Subject subject) {
        return subject.built(POINTS);
    }

    /// A `put` of a random key on 10k points, one thread.
    ///
    /// @param points the series
    /// @param keys the thread's keys
    /// @param blackhole takes each old value
    @Benchmark
    @OperationsPerInvocation(BLOCK)
    public void put(final SmallPoints points, final SmallKeys keys, final Blackhole blackhole) {
        putAll(points.map, keys.dates, blackhole);
    }

    /// The same, four writers at once on one series.
    ///
    /// It runs in 3 forks, by the user's decision on #45: on `CopyOnWriteSeries` it scored 28.2% at one fork's
    /// 10 samples, over the 25% ceiling.
    ///
    /// Its tolerance is the ceiling, 25%, by the user's decision on #45: under contention its `CopyOnWriteSeries` case
    /// scored 15.7% at 10 samples.
    ///
    /// @param points the series
    /// @param keys the thread's keys
    /// @param blackhole takes each old value
    @Benchmark
    @Fork(3)
    @Threads(READERS)
    @OperationsPerInvocation(BLOCK)
    @Tolerance(time = 0.25)
    public void putWriters(final SmallPoints points, final SmallKeys keys, final Blackhole blackhole) {
        putAll(points.map, keys.dates, blackhole);
    }

    /// A `put` of a random key on 100k points while four [Readers] look up.
    ///
    /// Its tolerance is the ceiling, 25%, by the user's decision on #45: under contention its `ReadWriteLockedSeries`
    /// case scored 13.5% at 10 samples.
    ///
    /// @param points the series
    /// @param readers the readers, which run meanwhile
    /// @param keys the thread's keys
    /// @param blackhole takes each old value
    @Benchmark
    @OperationsPerInvocation(BLOCK)
    @Tolerance(time = 0.25)
    public void writerUnderReaders(final Points points, final Readers readers, final Queries keys,
                                   final Blackhole blackhole) {
        putAll(points.map, keys.dates, blackhole);
    }
}
