/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import com.soliscode.common.collection.map.ConcurrentIntObjectMap;

/// The contract of [ConcurrentIntObjectMap] (int-object-map.md section 5): [IntObjectMapContract], and contracts for
/// the atomic writes raced, `computeIfAbsent` raced, and weakly consistent iteration and reads during writes.
///
/// @param <M> the type of map
public interface ConcurrentIntObjectMapContract<M extends ConcurrentIntObjectMap<String>>
        extends IntObjectMapContract<M>, AtomicWritesContract<M>,
        ConcurrentComputeIfAbsentContract<M>, WeakConsistencyContract<M> {
}
