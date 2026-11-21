/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import com.soliscode.common.collection.map.IntObjectMap;

/// The contract of [IntObjectMap] (int-object-map.md section 5): one contract per primitive method or group, each
/// with its boxed forms. `IntObjectMapContractCoverageTest` shows that every method `IntObjectMap` declares has one,
/// and that each fails against a map broken in what it checks.
///
/// @param <M> the type of map
public interface IntObjectMapContract<M extends IntObjectMap<String>>
        extends GetContract<M>, PutContract<M>, RemoveContract<M>, ContainsKeyContract<M>, GetOrDefaultContract<M>,
        PutIfAbsentContract<M>, RemoveIfEqualContract<M>, ReplaceContract<M>, ComputeIfAbsentContract<M>,
        ForEachContract<M>, CursorContract<M>, ViewsContract<M>, ViewRemovalContract<M>, BulkContract<M>,
        EqualityContract<M>, ComputeContract<M> {
}
