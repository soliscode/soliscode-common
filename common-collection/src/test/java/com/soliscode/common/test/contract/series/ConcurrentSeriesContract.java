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
package com.soliscode.common.test.contract.series;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.InterfaceMethod;
import com.soliscode.test.contract.concurrentmap.ThreadSafeConcurrentMapContract;
import com.soliscode.test.contract.concurrentnavigablemap.ConcurrentNavigableMapContract;

/// **Contract for the [ConcurrentSeries] interface** (concurrent-series.md sections 7 and 7.1).
///
/// It extends [SeriesContract], soliscode-test's [ConcurrentNavigableMapContract] (single-threaded) and
/// [ThreadSafeConcurrentMapContract] (each atomic operation of `ConcurrentMap`, and the views' `removeIf`, run from
/// several threads at once), and adds a contract for what `ConcurrentSeries` promises beyond them: one per method it
/// declares, or per group ([ConcurrentSeriesMethods] maps each method to its contract), and one for each promise it
/// makes of every method ([WeaklyConsistentIterationContract], [ConcurrentPositionalReadContract],
/// [ConcurrentEqualityContract]).
///
/// [ConcurrentSetValueAtContract] overrides one test of [SetValueAtContract], which expects an iterator's entries to
/// write through: a concurrent series' entries are snapshots.
///
/// The concurrent tests are `@ConcurrencyTest`s: each runs a bounded number of threads on soliscode-test's
/// `ContentionCoordinator`, five times, each time within a time limit.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentSeriesContract<S extends ConcurrentSeries<K, V>, K, V> extends SeriesContract<S, K, V>,
        ConcurrentNavigableMapContract<S, K, V>,
        ThreadSafeConcurrentMapContract<S, K, V>,
        ConcurrentComputeContract<S, K, V>,
        ConcurrentPutAllContract<S, K, V>,
        ConcurrentReplaceAllContract<S, K, V>,
        ConcurrentClearContract<S, K, V>,
        ConcurrentRemovalContract<S, K, V>,
        ConcurrentSetValueAtContract<S, K, V>,
        ConcurrentSnapshotContract<S, K, V>,
        ConcurrentViewContract<S, K, V>,
        ConcurrentKeySetContract<S, K, V>,
        WeaklyConsistentIterationContract<S, K, V>,
        ConcurrentPositionalReadContract<S, K, V>,
        ConcurrentEqualityContract<S, K, V> {

    @Override
    boolean supportsMethod(InterfaceMethod method);

    @Override
    void doesNotSupportMethod(InterfaceMethod method);
}
