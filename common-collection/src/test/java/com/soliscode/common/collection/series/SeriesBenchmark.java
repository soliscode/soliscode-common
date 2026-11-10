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
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/// Measures building, the as-of lookup, the end points and reading by index (#19, series.md section 11). It runs only
/// with `-Dseries.benchmark=true`, so that the gates' test runs skip it, and writes its results to
/// `target/series-benchmark.txt`. Run it with `-Djacoco.skip=true`. Each implementation is behind a [Subject], so
/// that the same harness measured the old `ArraySeries` on `main` (with an adapter for its API in place of
/// [SeriesSubject]), and measures the new classes here.
///
/// The implementations share call sites, so the JIT compiles each more slowly once it has seen another: run each in
/// a JVM of its own, naming it with `-Dseries.benchmark.only=<name>` (the name in the results' first column, with
/// its spaces as hyphens in the file name).
@DisplayName("Series benchmark")
@EnabledIfSystemProperty(named = "series.benchmark", matches = "true")
public class SeriesBenchmark {

    private static final int LARGE = 1_000_000;
    private static final int RANDOM_BUILD = 100_000;
    private static final int SMALL = 1_000;
    private static final int READS = 1_000_000;
    private static final int RUNS = 5;
    private static final LocalDate BASE = LocalDate.of(1900, 1, 1);
    private static final long SEED = 19L;

    /// One implementation under measurement.
    interface Subject {
        /// Starts again with an empty series.
        void reset();

        void put(LocalDate key, Double value);

        Double asOf(LocalDate key);

        Double first();

        Double last();

        /// The value at an index, or `null` if the implementation cannot read by index.
        Double at(int index);
    }

    private static List<Subject> subjects() {
        return List.of(new SeriesSubject("ParallelArraySeries", ParallelArraySeries::new),
                new SeriesSubject("SegmentedArraySeries", SegmentedArraySeries::new), new TreeMapSubject());
    }

    private static final class SeriesSubject implements Subject {
        private final String name;
        private final Supplier<Series<LocalDate, Double>> factory;
        private Series<LocalDate, Double> series;

        SeriesSubject(final String nameArg, final Supplier<Series<LocalDate, Double>> factoryArg) {
            this.name = nameArg;
            this.factory = factoryArg;
            this.series = factoryArg.get();
        }

        @Override
        public void reset() {
            series = factory.get();
        }

        @Override
        public void put(final LocalDate key, final Double value) {
            series.put(key, value);
        }

        @Override
        public Double asOf(final LocalDate key) {
            return series.valueAsOf(key);
        }

        @Override
        public Double first() {
            return series.firstEntry().getValue();
        }

        @Override
        public Double last() {
            return series.lastEntry().getValue();
        }

        @Override
        public Double at(final int index) {
            return series.valueAt(index);
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static final class TreeMapSubject implements Subject {
        private TreeMap<LocalDate, Double> map = new TreeMap<>();

        @Override
        public void reset() {
            map = new TreeMap<>();
        }

        @Override
        public void put(final LocalDate key, final Double value) {
            map.put(key, value);
        }

        @Override
        public Double asOf(final LocalDate key) {
            return map.floorEntry(key).getValue();
        }

        @Override
        public Double first() {
            return map.firstEntry().getValue();
        }

        @Override
        public Double last() {
            return map.lastEntry().getValue();
        }

        @Override
        public Double at(final int index) {
            return null;
        }

        @Override
        public String toString() {
            return "TreeMap";
        }
    }

    /// The keys every other day from [#BASE], so that a lookup between them is an as-of lookup.
    private static LocalDate[] keys(final int n) {
        final LocalDate[] keys = new LocalDate[n];
        for (int i = 0; i < n; i++) {
            keys[i] = BASE.plusDays(2L * i);
        }
        return keys;
    }

    private static LocalDate[] shuffled(final LocalDate[] keys) {
        final LocalDate[] copy = keys.clone();
        final Random random = new Random(SEED);
        for (int i = copy.length - 1; i > 0; i--) {
            final int j = random.nextInt(i + 1);
            final LocalDate t = copy[i];
            copy[i] = copy[j];
            copy[j] = t;
        }
        return copy;
    }

    private static void build(final Subject s, final LocalDate[] keys) {
        s.reset();
        for (int i = 0; i < keys.length; i++) {
            s.put(keys[i], (double) i);
        }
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

    @Test
    @DisplayName("Measures each implementation and writes the results")
    void measure() throws IOException {
        final LocalDate[] large = keys(LARGE);
        final LocalDate[] randomBuild = shuffled(keys(RANDOM_BUILD));
        final LocalDate[] small = keys(SMALL);
        final Random random = new Random(SEED);
        final LocalDate[] queries = new LocalDate[READS];
        final int[] indexes = new int[READS];
        for (int i = 0; i < READS; i++) {
            queries[i] = BASE.plusDays(random.nextInt(2 * LARGE));
            indexes[i] = random.nextInt(LARGE);
        }

        final List<String> lines = new ArrayList<>();
        lines.add(String.format("%-24s %12s %12s %12s %12s %12s %12s", "implementation (ms)", "build 1M",
                "random 100k", "as-of 1M", "ends 1k", "ends 1M", "index 1M"));
        final String only = System.getProperty("series.benchmark.only", "");
        for (final Subject s : subjects()) {
            if (!only.isEmpty() && !only.equals(s.toString())) {
                continue;
            }
            final double buildOrdered = median(() -> {
                build(s, large);
                return 0.0;
            });
            final double buildRandom = median(() -> {
                build(s, randomBuild);
                return 0.0;
            });
            build(s, small);
            final double endsSmall = median(() -> ends(s));
            build(s, large);
            final double endsLarge = median(() -> ends(s));
            final double asOf = median(() -> {
                double sum = 0;
                for (final LocalDate q : queries) {
                    sum += s.asOf(q);
                }
                return sum;
            });
            final double index = s.at(0) == null ? Double.NaN : median(() -> {
                double sum = 0;
                for (final int i : indexes) {
                    sum += s.at(i);
                }
                return sum;
            });
            lines.add(String.format("%-24s %12.1f %12.1f %12.1f %12.1f %12.1f %12.1f", s, buildOrdered,
                    buildRandom, asOf, endsSmall, endsLarge, index));
        }
        lines.add("Java " + Runtime.version() + ", " + Runtime.getRuntime().availableProcessors() + " processors, "
                + "median of " + RUNS + " runs after a warm-up; ends: " + READS + " reads of first and last");
        final String file = only.isEmpty() ? "series-benchmark.txt" : "series-benchmark-" + only.replace(' ', '-')
                + ".txt";
        Files.write(Path.of("target", file), lines, StandardCharsets.UTF_8);
    }

    private static double ends(final Subject s) {
        double sum = 0;
        for (int i = 0; i < READS / 2; i++) {
            sum += s.first() + s.last();
        }
        return sum;
    }
}
