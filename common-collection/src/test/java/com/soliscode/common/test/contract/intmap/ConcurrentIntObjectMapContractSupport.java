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
