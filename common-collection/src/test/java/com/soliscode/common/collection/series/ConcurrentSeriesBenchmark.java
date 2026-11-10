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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/// Measures the concurrent series against [ConcurrentSkipListMap] and a [ParallelArraySeries] behind a lock taken for
/// every call, for reads and writes, with and without contention (#20, concurrent-series.md section 8). It runs only
/// with `-Dseries.benchmark=true`, so that the gates' test runs skip it, and writes its results to
/// `target/concurrent-series-benchmark.txt`. Run it with `-Djacoco.skip=true`, each implementation in a JVM of its own
/// (`-Dseries.benchmark.only=<name>`), as [SeriesBenchmark] is run.
///
/// The threads start together on a latch and are joined with a time limit, so that a deadlock fails the run.
@DisplayName("Concurrent series benchmark")
@EnabledIfSystemProperty(named = "series.benchmark", matches = "true")
public class ConcurrentSeriesBenchmark {

    private static final int POINTS = 100_000;
    private static final int SMALL = 10_000;
    private static final int READS = 1_000_000;
    private static final int RANDOM_PUTS = 50_000;
    private static final int CONTENDED_PUTS = 2_000;
    private static final int READERS = 4;
    private static final int RUNS = 5;
    private static final int LIMIT_SECONDS = 120;
    private static final LocalDate BASE = LocalDate.of(1900, 1, 1);
    private static final long SEED = 20L;

    /// One implementation under measurement, as a map; `asOf` is its as-of lookup.
    private record Subject(String name, Supplier<Map<LocalDate, Double>> factory, AsOf asOf) {
        @Override
        public String toString() {
            return name;
        }
    }

    @FunctionalInterface
    private interface AsOf {
        Double read(Map<LocalDate, Double> map, LocalDate key);
    }

    private static List<Subject> subjects() {
        return List.of(
                new Subject("CopyOnWriteSeries", CopyOnWriteSeries::new,
                        (m, k) -> ((Series<LocalDate, Double>) m).valueAsOf(k)),
                new Subject("ReadWriteLockedSeries", ReadWriteLockedSeries::new,
                        (m, k) -> ((Series<LocalDate, Double>) m).valueAsOf(k)),
                new Subject("ConcurrentSkipListMap", ConcurrentSkipListMap::new,
                        (m, k) -> ((ConcurrentSkipListMap<LocalDate, Double>) m).floorEntry(k).getValue()),
                new Subject("LockedParallelArraySeries", LockedSeries::new,
                        (m, k) -> ((LockedSeries) m).valueAsOf(k)));
    }

    /// A [ParallelArraySeries] behind a [ReentrantLock] taken for every call: the lock-around-every-call use.
    private static final class LockedSeries extends java.util.AbstractMap<LocalDate, Double> {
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
        public java.util.Set<Map.Entry<LocalDate, Double>> entrySet() {
            throw new UnsupportedOperationException();
        }
    }

    private static LocalDate[] keys(final int n) {
        final LocalDate[] keys = new LocalDate[n];
        for (int i = 0; i < n; i++) {
            keys[i] = BASE.plusDays(2L * i);
        }
        return keys;
    }

    private static Map<LocalDate, Double> built(final Subject s, final int n) {
        final Map<LocalDate, Double> m = s.factory().get();
        final LocalDate[] keys = keys(n);
        for (int i = 0; i < n; i++) {
            m.put(keys[i], (double) i);
        }
        return m;
    }

    /// The median, in milliseconds, of [#RUNS] runs after one warm-up.
    private static double median(final Supplier<Double> run) {
        run.get();
        final double[] times = new double[RUNS];
        double sink = 0;
        for (int r = 0; r < RUNS; r++) {
            final long start = System.nanoTime();
            sink += run.get();
            times[r] = (System.nanoTime() - start) / 1e6;
        }
        Arrays.sort(times);
        if (Double.isNaN(sink)) {
            throw new AssertionError("unreachable: keeps the results live");
        }
        return times[RUNS / 2];
    }

    private static LocalDate[] queries(final long seed, final int n, final int range) {
        final Random random = new Random(seed);
        final LocalDate[] q = new LocalDate[n];
        for (int i = 0; i < n; i++) {
            q[i] = BASE.plusDays(random.nextInt(2 * range));
        }
        return q;
    }

    private static double lookups(final Subject s, final Map<LocalDate, Double> m, final LocalDate[] queries) {
        double sum = 0;
        for (final LocalDate q : queries) {
            final Double v = s.asOf().read(m, q);
            sum += v == null ? 0 : v;
        }
        return sum;
    }

    /// Runs `readers` threads of lookups and, if `writer` is not null, a writer until they finish, all starting
    /// together; returns the readers' wall time in milliseconds.
    private static double contended(final Subject s, final Map<LocalDate, Double> m, final int readers,
                                    final Runnable writer) throws InterruptedException {
        final CountDownLatch start = new CountDownLatch(1);
        final AtomicBoolean done = new AtomicBoolean();
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        final List<Thread> threads = new ArrayList<>();
        for (int r = 0; r < readers; r++) {
            final LocalDate[] q = queries(SEED + r, READS, POINTS);
            threads.add(new Thread(() -> {
                try {
                    start.await();
                    lookups(s, m, q);
                } catch (final InterruptedException | RuntimeException e) {
                    failure.compareAndSet(null, e);
                }
            }));
        }
        Thread w = null;
        if (writer != null) {
            w = new Thread(() -> {
                try {
                    start.await();
                    while (!done.get()) {
                        writer.run();
                    }
                } catch (final InterruptedException | RuntimeException e) {
                    failure.compareAndSet(null, e);
                }
            });
            w.setDaemon(true);
            w.start();
        }
        for (final Thread t : threads) {
            t.setDaemon(true);
            t.start();
        }
        final long begin = System.nanoTime();
        start.countDown();
        final double ms;
        try {
            for (final Thread t : threads) {
                t.join(TimeUnit.SECONDS.toMillis(LIMIT_SECONDS));
                if (t.isAlive()) {
                    throw new AssertionError(s + ": a reader did not finish in " + LIMIT_SECONDS + " s");
                }
            }
            ms = (System.nanoTime() - begin) / 1e6;
        } finally {
            done.set(true);
        }
        if (w != null) {
            w.join(TimeUnit.SECONDS.toMillis(LIMIT_SECONDS));
        }
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        return ms;
    }

    /// The writer's time for `puts` random puts (half replacing, half inserting) while `readers` threads look up
    /// until it finishes.
    private static double writerUnderReads(final Subject s, final Map<LocalDate, Double> m, final int puts)
            throws InterruptedException {
        final CountDownLatch start = new CountDownLatch(1);
        final AtomicBoolean done = new AtomicBoolean();
        final List<Thread> readers = new ArrayList<>();
        for (int r = 0; r < READERS; r++) {
            final LocalDate[] q = queries(SEED + r, 10_000, POINTS);
            final Thread t = new Thread(() -> {
                try {
                    start.await();
                    while (!done.get()) {
                        lookups(s, m, q);
                    }
                } catch (final InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            t.setDaemon(true);
            t.start();
            readers.add(t);
        }
        final LocalDate[] keys = queries(SEED - 1, puts, POINTS);
        start.countDown();
        final long begin = System.nanoTime();
        final double ms;
        try {
            for (int i = 0; i < puts; i++) {
                m.put(keys[i], (double) i);
            }
            ms = (System.nanoTime() - begin) / 1e6;
        } finally {
            done.set(true);
        }
        for (final Thread t : readers) {
            t.join(TimeUnit.SECONDS.toMillis(LIMIT_SECONDS));
            if (t.isAlive()) {
                throw new AssertionError(s + ": a reader did not stop in " + LIMIT_SECONDS + " s");
            }
        }
        return ms;
    }

    /// 4 writers, `puts` random puts each, at once; their wall time.
    private static double writers(final Subject s, final Map<LocalDate, Double> m, final int puts)
            throws InterruptedException {
        final CountDownLatch start = new CountDownLatch(1);
        final List<Thread> threads = new ArrayList<>();
        for (int w = 0; w < READERS; w++) {
            final LocalDate[] keys = queries(SEED + 100 + w, puts, SMALL);
            final Thread t = new Thread(() -> {
                try {
                    start.await();
                    for (int i = 0; i < keys.length; i++) {
                        m.put(keys[i], (double) i);
                    }
                } catch (final InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            t.setDaemon(true);
            t.start();
            threads.add(t);
        }
        final long begin = System.nanoTime();
        start.countDown();
        for (final Thread t : threads) {
            t.join(TimeUnit.SECONDS.toMillis(LIMIT_SECONDS));
            if (t.isAlive()) {
                throw new AssertionError(s + ": a writer did not finish in " + LIMIT_SECONDS + " s");
            }
        }
        return (System.nanoTime() - begin) / 1e6;
    }

    @Test
    @DisplayName("Measures each implementation and writes the results")
    void measure() throws IOException, InterruptedException {
        final List<String> lines = new ArrayList<>();
        lines.add(String.format("%-26s %10s %10s %10s %10s %10s %10s %10s", "implementation (ms)", "asof 1T",
                "asof 4R", "asof 4R+W", "build 100k", "put 1T", "put 4W", "W under 4R"));
        final String only = System.getProperty("series.benchmark.only", "");
        final LocalDate[] oneThread = queries(SEED, READS, POINTS);
        final LocalDate[] smallPuts = queries(SEED + 7, RANDOM_PUTS, SMALL);
        for (final Subject s : subjects()) {
            if (!only.isEmpty() && !only.equals(s.name())) {
                continue;
            }
            final Map<LocalDate, Double> m = built(s, POINTS);
            final double asOf1 = median(() -> lookups(s, m, oneThread));
            final double asOf4 = median(() -> {
                try {
                    return contended(s, m, READERS, null);
                } catch (final InterruptedException e) {
                    throw new IllegalStateException(e);
                }
            });
            final LocalDate[] next = {BASE.plusDays(2L * POINTS)};
            final Map<LocalDate, Double> appended = built(s, POINTS);
            final double asOf4w = median(() -> {
                try {
                    return contended(s, appended, READERS, () -> {
                        appended.put(next[0], 1.0);
                        next[0] = next[0].plusDays(2);
                    });
                } catch (final InterruptedException e) {
                    throw new IllegalStateException(e);
                }
            });
            final double build = median(() -> {
                built(s, POINTS);
                return 0.0;
            });
            final double put1 = median(() -> {
                final Map<LocalDate, Double> small = built(s, SMALL);
                for (int i = 0; i < smallPuts.length; i++) {
                    small.put(smallPuts[i], (double) i);
                }
                return 0.0;
            });
            final double put4 = median(() -> {
                try {
                    return writers(s, built(s, SMALL), RANDOM_PUTS / READERS);
                } catch (final InterruptedException e) {
                    throw new IllegalStateException(e);
                }
            });
            final double writer = median(() -> {
                try {
                    return writerUnderReads(s, built(s, POINTS), CONTENDED_PUTS);
                } catch (final InterruptedException e) {
                    throw new IllegalStateException(e);
                }
            });
            lines.add(String.format("%-26s %10.1f %10.1f %10.1f %10.1f %10.1f %10.1f %10.1f", s, asOf1, asOf4,
                    asOf4w, build, put1, put4, writer));
        }
        lines.add("Java " + Runtime.version() + ", " + Runtime.getRuntime().availableProcessors() + " processors, "
                + "median of " + RUNS + " runs after a warm-up. asof: " + READS + " lookups per thread on " + POINTS
                + " points; asof 4R+W: one writer appending meanwhile; build: put in key order; put 1T: "
                + RANDOM_PUTS + " random puts (replace and insert) on " + SMALL + " points; put 4W: the same split "
                + "over 4 writers at once; W under 4R: " + CONTENDED_PUTS + " random puts on " + POINTS
                + " points while 4 readers look up");
        final String file = only.isEmpty() ? "concurrent-series-benchmark.txt"
                : "concurrent-series-benchmark-" + only + ".txt";
        Files.write(Path.of("target", file), lines, StandardCharsets.UTF_8);
    }
}
