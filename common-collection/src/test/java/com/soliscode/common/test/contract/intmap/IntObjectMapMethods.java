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
import com.soliscode.common.collection.map.IntObjectMap;
import com.soliscode.test.InterfaceMethod;

/// The methods [IntObjectMap] and [ConcurrentIntObjectMap] declare, each with its signature (the parameter types
/// erased, as [Class#getSimpleName()] gives them), the interface that declares it, and the contract that checks it.
/// `IntObjectMapContractCoverageTest` checks that every method each interface declares has a constant here, and the
/// other way round.
public enum IntObjectMapMethods implements InterfaceMethod {
    /// `get(int)`, declared by `IntObjectMap`
    GET_INT("get(int)", IntObjectMap.class, GetContract.class),
    /// `put(int, Object)`, declared by `IntObjectMap`
    PUT_INT("put(int, Object)", IntObjectMap.class, PutContract.class),
    /// `remove(int)`, declared by `IntObjectMap`
    REMOVE_INT("remove(int)", IntObjectMap.class, RemoveContract.class),
    /// `cursor()`, declared by `IntObjectMap`
    CURSOR("cursor()", IntObjectMap.class, CursorContract.class),
    /// `containsKey(int)`, declared by `IntObjectMap`
    CONTAINS_KEY_INT("containsKey(int)", IntObjectMap.class, ContainsKeyContract.class),
    /// `getOrDefault(int, Object)`, declared by `IntObjectMap`
    GET_OR_DEFAULT_INT("getOrDefault(int, Object)", IntObjectMap.class, GetOrDefaultContract.class),
    /// `putIfAbsent(int, Object)`, declared by `IntObjectMap`
    PUT_IF_ABSENT_INT("putIfAbsent(int, Object)", IntObjectMap.class, PutIfAbsentContract.class),
    /// `remove(int, Object)`, declared by `IntObjectMap`
    REMOVE_IF_EQUAL_INT("remove(int, Object)", IntObjectMap.class, RemoveIfEqualContract.class),
    /// `replace(int, Object)`, declared by `IntObjectMap`
    REPLACE_INT("replace(int, Object)", IntObjectMap.class, ReplaceContract.class),
    /// `replace(int, Object, Object)`, declared by `IntObjectMap`
    REPLACE_IF_EQUAL_INT("replace(int, Object, Object)", IntObjectMap.class, ReplaceContract.class),
    /// `computeIfAbsent(int, IntFunction)`, declared by `IntObjectMap`
    COMPUTE_IF_ABSENT_INT("computeIfAbsent(int, IntFunction)", IntObjectMap.class, ComputeIfAbsentContract.class),
    /// `forEach(IntObjConsumer)`, declared by `IntObjectMap`
    FOR_EACH_INT("forEach(IntObjConsumer)", IntObjectMap.class, ForEachContract.class),
    /// `get(Object)`, declared by `IntObjectMap`
    GET("get(Object)", IntObjectMap.class, GetContract.class),
    /// `containsKey(Object)`, declared by `IntObjectMap`
    CONTAINS_KEY("containsKey(Object)", IntObjectMap.class, ContainsKeyContract.class),
    /// `put(Integer, Object)`, declared by `IntObjectMap`
    PUT("put(Integer, Object)", IntObjectMap.class, PutContract.class),
    /// `remove(Object)`, declared by `IntObjectMap`
    REMOVE("remove(Object)", IntObjectMap.class, RemoveContract.class),
    /// `getOrDefault(Object, Object)`, declared by `IntObjectMap`
    GET_OR_DEFAULT("getOrDefault(Object, Object)", IntObjectMap.class, GetOrDefaultContract.class),
    /// `putIfAbsent(Integer, Object)`, declared by `IntObjectMap`
    PUT_IF_ABSENT("putIfAbsent(Integer, Object)", IntObjectMap.class, PutIfAbsentContract.class),
    /// `remove(Object, Object)`, declared by `IntObjectMap`
    REMOVE_IF_EQUAL("remove(Object, Object)", IntObjectMap.class, RemoveIfEqualContract.class),
    /// `replace(Integer, Object)`, declared by `IntObjectMap`
    REPLACE("replace(Integer, Object)", IntObjectMap.class, ReplaceContract.class),
    /// `replace(Integer, Object, Object)`, declared by `IntObjectMap`
    REPLACE_IF_EQUAL("replace(Integer, Object, Object)", IntObjectMap.class, ReplaceContract.class),
    /// `computeIfAbsent(Integer, Function)`, declared by `IntObjectMap`
    COMPUTE_IF_ABSENT("computeIfAbsent(Integer, Function)", IntObjectMap.class, ComputeIfAbsentContract.class),
    /// `replaceAll(BiFunction)`, declared by `IntObjectMap`
    REPLACE_ALL("replaceAll(BiFunction)", IntObjectMap.class, BulkContract.class),
    /// `putAll(Map)`, declared by `IntObjectMap`
    PUT_ALL("putAll(Map)", IntObjectMap.class, BulkContract.class),
    /// `containsValue(Object)`, declared by `IntObjectMap`
    CONTAINS_VALUE("containsValue(Object)", IntObjectMap.class, BulkContract.class),
    /// `isEmpty()`, declared by `IntObjectMap`
    IS_EMPTY("isEmpty()", IntObjectMap.class, BulkContract.class),
    /// `computeIfPresent(Integer, BiFunction)`, declared by `IntObjectMap`
    INT_COMPUTE_IF_PRESENT("computeIfPresent(Integer, BiFunction)", IntObjectMap.class, ComputeContract.class),
    /// `compute(Integer, BiFunction)`, declared by `IntObjectMap`
    INT_COMPUTE("compute(Integer, BiFunction)", IntObjectMap.class, ComputeContract.class),
    /// `merge(Integer, Object, BiFunction)`, declared by `IntObjectMap`
    INT_MERGE("merge(Integer, Object, BiFunction)", IntObjectMap.class, ComputeContract.class),
    /// `forEach(BiConsumer)`, declared by `IntObjectMap`
    FOR_EACH("forEach(BiConsumer)", IntObjectMap.class, ForEachContract.class),
    /// `keySet()`, declared by `IntObjectMap`
    KEY_SET("keySet()", IntObjectMap.class, ViewsContract.class),
    /// `values()`, declared by `IntObjectMap`
    VALUES("values()", IntObjectMap.class, ViewsContract.class),
    /// `entrySet()`, declared by `IntObjectMap`
    ENTRY_SET("entrySet()", IntObjectMap.class, ViewsContract.class),
    /// `putIfAbsent(int, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_PUT_IF_ABSENT_INT("putIfAbsent(int, Object)", ConcurrentIntObjectMap.class, AtomicWritesContract.class),
    /// `remove(int, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_REMOVE_IF_EQUAL_INT("remove(int, Object)", ConcurrentIntObjectMap.class, AtomicWritesContract.class),
    /// `replace(int, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_REPLACE_INT("replace(int, Object)", ConcurrentIntObjectMap.class, ReplaceContract.class),
    /// `replace(int, Object, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_REPLACE_IF_EQUAL_INT("replace(int, Object, Object)", ConcurrentIntObjectMap.class,
            AtomicWritesContract.class),
    /// `computeIfAbsent(int, IntFunction)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_COMPUTE_IF_ABSENT_INT("computeIfAbsent(int, IntFunction)", ConcurrentIntObjectMap.class,
            ConcurrentComputeIfAbsentContract.class),
    /// `putIfAbsent(Integer, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_PUT_IF_ABSENT("putIfAbsent(Integer, Object)", ConcurrentIntObjectMap.class, PutIfAbsentContract.class),
    /// `remove(Object, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_REMOVE_IF_EQUAL("remove(Object, Object)", ConcurrentIntObjectMap.class, RemoveIfEqualContract.class),
    /// `replace(Integer, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_REPLACE("replace(Integer, Object)", ConcurrentIntObjectMap.class, ReplaceContract.class),
    /// `replace(Integer, Object, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_REPLACE_IF_EQUAL("replace(Integer, Object, Object)", ConcurrentIntObjectMap.class,
            ReplaceContract.class),
    /// `getOrDefault(Object, Object)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_GET_OR_DEFAULT("getOrDefault(Object, Object)", ConcurrentIntObjectMap.class, GetOrDefaultContract.class),
    /// `forEach(BiConsumer)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_FOR_EACH("forEach(BiConsumer)", ConcurrentIntObjectMap.class, ForEachContract.class),
    /// `computeIfAbsent(Integer, Function)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_COMPUTE_IF_ABSENT("computeIfAbsent(Integer, Function)", ConcurrentIntObjectMap.class,
            ComputeIfAbsentContract.class),
    /// `computeIfPresent(Integer, BiFunction)`, declared by `ConcurrentIntObjectMap`
    COMPUTE_IF_PRESENT("computeIfPresent(Integer, BiFunction)", ConcurrentIntObjectMap.class, ComputeContract.class),
    /// `compute(Integer, BiFunction)`, declared by `ConcurrentIntObjectMap`
    COMPUTE("compute(Integer, BiFunction)", ConcurrentIntObjectMap.class, ComputeContract.class),
    /// `merge(Integer, Object, BiFunction)`, declared by `ConcurrentIntObjectMap`
    MERGE("merge(Integer, Object, BiFunction)", ConcurrentIntObjectMap.class, ComputeContract.class),
    /// `replaceAll(BiFunction)`, declared by `ConcurrentIntObjectMap`
    CONCURRENT_REPLACE_ALL("replaceAll(BiFunction)", ConcurrentIntObjectMap.class, BulkContract.class);

    private final String signature;
    private final Class<?> owner;
    private final Class<?> contract;

    IntObjectMapMethods(final String signatureArg, final Class<?> ownerArg, final Class<?> contractArg) {
        this.signature = signatureArg;
        this.owner = ownerArg;
        this.contract = contractArg;
    }

    @Override
    public String methodName() {
        return signature;
    }

    /// The interface that declares the method.
    ///
    /// @return the interface
    public Class<?> owner() {
        return owner;
    }

    /// The contract that checks the method.
    ///
    /// @return the contract
    public Class<?> contract() {
        return contract;
    }
}
