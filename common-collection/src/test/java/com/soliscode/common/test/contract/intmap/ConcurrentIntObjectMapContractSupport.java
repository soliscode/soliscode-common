/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import com.soliscode.common.collection.map.ConcurrentIntObjectMap;
import com.soliscode.test.safety.ContentionCoordinator;

/// Support for the [ConcurrentIntObjectMap] contracts: the size of a concurrent run.
///
/// A concurrent check runs [#RUN_THREADS] threads on a [ContentionCoordinator], each a fixed number of calls, so that
/// it is bounded in threads; the coordinator's start and shutdown limits and the `@ConcurrencyTest` annotation's
/// `@Timeout` bound it in time. A check that races calls on one key gives each key of [#keys()] [#RUN_THREADS] calls,
/// one from each thread's turn in order, so that the calls on a key come close together.
///
/// @param <M> the type of map
public interface ConcurrentIntObjectMapContractSupport<M extends ConcurrentIntObjectMap<String>>
        extends IntObjectMapContractSupport<M> {

    /// The number of threads a concurrent check runs.
    int RUN_THREADS = 4;

    /// A coordinator for a concurrent check.
    ///
    /// @return the coordinator
    default ContentionCoordinator<M> contention() {
        return new ContentionCoordinator<>();
    }
}
