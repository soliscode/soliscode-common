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

import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReferenceArray;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Group;
import org.openjdk.jmh.annotations.GroupThreads;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.infra.Blackhole;

import com.soliscode.performance.AllocationBound;
import com.soliscode.performance.Factor;

/// The benchmark of [ConcurrentIntObjectArrayMap#get(int)] (int-object-map.md section 6): on the class, through
/// [ConcurrentIntObjectMap], against a bare [AtomicReferenceArray#getAcquire(int)], the baseline, and a
/// `ConcurrentHashMap<Integer, Object>`, a reference row; each alone, and as three readers while a writer puts.
///
/// Each method walks [#KEYS] keys and gives each result to the [Blackhole], so its score is one iteration of that
/// loop; `loopOnly` and `contendedLoop` are the loop and the sink alone, which the factor subtracts. No method writes
/// a field: the writers write only the structures' slots, each followed by the same pause, so that every group is
/// written at one rate.
/// Measured by the performance gate (#45; build-and-test.md, "Performance"): `mapGet`'s factor over `arrayGetAcquire`
/// is section 6's criterion on the gross factor, and the uncontended reads but `chmGet` allocate nothing. The gate
/// reads a group's mixed row, mostly its writer's, so section 6's contended criterion is recorded, not gated.
/// It sets no forks or iterations of its own since #45: the gate gives it the module's defaults, and section 6's
/// recorded runs (3 forks, 5 and 5 iterations of 1 s) are made by giving those to JMH on the command line.
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
public class ConcurrentIntObjectArrayMapBenchmark {

    /// The keys each call walks.
    static final int KEYS = 1024;

    /// soliscode-market's order-entry range.
    private static final int MIN_KEY = 1;
    private static final int MAX_KEY = 0xFFFF;
    private static final long SEED = 42L;
    private static final int READERS = 3;
    /// The writers' pause after each write, in `Blackhole.consumeCPU` tokens, the same in every group, so that every
    /// group is written at one rate (int-object-map.md section 6).
    private static final long WRITE_PAUSE = 512L;

    private ConcurrentIntObjectArrayMap<Object> map;
    private ConcurrentIntObjectMap<Object> concurrentMap;
    private AtomicReferenceArray<Object> array;
    private ConcurrentHashMap<Integer, Object> chm;
    private int[] keys;
    private Object[] pool;

    /// Fills each structure with a value at every key of the range, the same values in each, and draws the keys.
    @Setup(Level.Trial)
    public void setUp() {
        map = new ConcurrentIntObjectArrayMap<>(MIN_KEY, MAX_KEY);
        concurrentMap = map;
        array = new AtomicReferenceArray<>(MAX_KEY + 1);
        chm = new ConcurrentHashMap<>();
        for (int key = MIN_KEY; key <= MAX_KEY; key++) {
            final Object value = new Object();
            map.put(key, value);
            array.set(key, value);
            chm.put(key, value);
        }
        final SplittableRandom random = new SplittableRandom(SEED);
        keys = new int[KEYS];
        pool = new Object[KEYS];
        for (int i = 0; i < KEYS; i++) {
            keys[i] = random.nextInt(MIN_KEY, MAX_KEY + 1);
            pool[i] = new Object();
        }
    }

    /// `get(int)` on the class.
    ///
    /// @param blackhole takes each result
    @Benchmark
    @OperationsPerInvocation(KEYS)
    @AllocationBound(bytesPerOp = 0.5)
    @Factor(reference = "arrayGetAcquire", max = 1.2)
    public void mapGet(final Blackhole blackhole) {
        readMap(blackhole);
    }

    /// `get(int)` through the interface.
    ///
    /// @param blackhole takes each result
    @Benchmark
    @OperationsPerInvocation(KEYS)
    @AllocationBound(bytesPerOp = 0.5)
    public void interfaceGet(final Blackhole blackhole) {
        readInterface(blackhole);
    }

    /// The baseline, `getAcquire` of the array, indexed by the key.
    ///
    /// @param blackhole takes each result
    @Benchmark
    @OperationsPerInvocation(KEYS)
    @AllocationBound(bytesPerOp = 0.5)
    public void arrayGetAcquire(final Blackhole blackhole) {
        readArray(blackhole);
    }

    /// The reference row, `ConcurrentHashMap.get` of the boxed key.
    ///
    /// @param blackhole takes each result
    @Benchmark
    @OperationsPerInvocation(KEYS)
    public void chmGet(final Blackhole blackhole) {
        readChm(blackhole);
    }

    /// The loop and the sink alone: each key given to the [Blackhole], with no `get`.
    ///
    /// @param blackhole takes each key
    @Benchmark
    @OperationsPerInvocation(KEYS)
    @AllocationBound(bytesPerOp = 0.5)
    public void loopOnly(final Blackhole blackhole) {
        readLoop(blackhole);
    }

    /// A reader of the class while a writer puts.
    ///
    /// @param blackhole takes each result
    @Benchmark
    @Group("contendedMap")
    @GroupThreads(READERS)
    @OperationsPerInvocation(KEYS)
    public void contendedMapRead(final Blackhole blackhole) {
        readMap(blackhole);
    }

    /// The writer of `contendedMap`.
    ///
    /// @param blackhole takes each old value
    @Benchmark
    @Group("contendedMap")
    @GroupThreads(1)
    @OperationsPerInvocation(KEYS)
    public void contendedMapWrite(final Blackhole blackhole) {
        writeMap(blackhole);
    }

    /// A reader through the interface while a writer puts.
    ///
    /// @param blackhole takes each result
    @Benchmark
    @Group("contendedInterface")
    @GroupThreads(READERS)
    @OperationsPerInvocation(KEYS)
    public void contendedInterfaceRead(final Blackhole blackhole) {
        readInterface(blackhole);
    }

    /// The writer of `contendedInterface`, on the same map.
    ///
    /// @param blackhole takes each old value
    @Benchmark
    @Group("contendedInterface")
    @GroupThreads(1)
    @OperationsPerInvocation(KEYS)
    public void contendedInterfaceWrite(final Blackhole blackhole) {
        writeMap(blackhole);
    }

    /// A reader of the array while a writer swaps.
    ///
    /// @param blackhole takes each result
    @Benchmark
    @Group("contendedArray")
    @GroupThreads(READERS)
    @OperationsPerInvocation(KEYS)
    public void contendedArrayRead(final Blackhole blackhole) {
        readArray(blackhole);
    }

    /// The writer of `contendedArray`: `getAndSet`, as the map's `put` does.
    ///
    /// @param blackhole takes each old value, as the map's `put` returns it
    @Benchmark
    @Group("contendedArray")
    @GroupThreads(1)
    @OperationsPerInvocation(KEYS)
    public void contendedArrayWrite(final Blackhole blackhole) {
        writeArray(blackhole);
    }

    /// A reader of the `ConcurrentHashMap` while a writer puts.
    ///
    /// @param blackhole takes each result
    @Benchmark
    @Group("contendedChm")
    @GroupThreads(READERS)
    @OperationsPerInvocation(KEYS)
    public void contendedChmRead(final Blackhole blackhole) {
        readChm(blackhole);
    }

    /// The writer of `contendedChm`.
    ///
    /// @param blackhole takes each old value
    @Benchmark
    @Group("contendedChm")
    @GroupThreads(1)
    @OperationsPerInvocation(KEYS)
    public void contendedChmWrite(final Blackhole blackhole) {
        final int[] k = keys;
        final Object[] p = pool;
        for (int i = 0; i < KEYS; i++) {
            blackhole.consume(chm.put(k[i], p[i]));
            Blackhole.consumeCPU(WRITE_PAUSE);
        }
    }

    /// The loop alone while a writer swaps the array's slots, the control of the contended factors.
    ///
    /// @param blackhole takes each key
    @Benchmark
    @Group("contendedLoop")
    @GroupThreads(READERS)
    @OperationsPerInvocation(KEYS)
    public void contendedLoopRead(final Blackhole blackhole) {
        readLoop(blackhole);
    }

    /// The writer of `contendedLoop`, as `contendedArrayWrite`.
    ///
    /// @param blackhole takes each old value
    @Benchmark
    @Group("contendedLoop")
    @GroupThreads(1)
    @OperationsPerInvocation(KEYS)
    public void contendedLoopWrite(final Blackhole blackhole) {
        writeArray(blackhole);
    }

    private void readLoop(final Blackhole blackhole) {
        final int[] k = keys;
        for (int i = 0; i < KEYS; i++) {
            blackhole.consume(k[i]);
        }
    }

    private void readMap(final Blackhole blackhole) {
        final int[] k = keys;
        for (int i = 0; i < KEYS; i++) {
            blackhole.consume(map.get(k[i]));
        }
    }

    private void readInterface(final Blackhole blackhole) {
        final int[] k = keys;
        for (int i = 0; i < KEYS; i++) {
            blackhole.consume(concurrentMap.get(k[i]));
        }
    }

    private void readArray(final Blackhole blackhole) {
        final int[] k = keys;
        for (int i = 0; i < KEYS; i++) {
            blackhole.consume(array.getAcquire(k[i]));
        }
    }

    private void readChm(final Blackhole blackhole) {
        final int[] k = keys;
        for (int i = 0; i < KEYS; i++) {
            blackhole.consume(chm.get(k[i]));
        }
    }

    private void writeArray(final Blackhole blackhole) {
        final int[] k = keys;
        final Object[] p = pool;
        for (int i = 0; i < KEYS; i++) {
            blackhole.consume(array.getAndSet(k[i], p[i]));
            Blackhole.consumeCPU(WRITE_PAUSE);
        }
    }

    private void writeMap(final Blackhole blackhole) {
        final int[] k = keys;
        final Object[] p = pool;
        for (int i = 0; i < KEYS; i++) {
            blackhole.consume(map.put(k[i], p[i]));
            Blackhole.consumeCPU(WRITE_PAUSE);
        }
    }
}
