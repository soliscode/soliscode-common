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
