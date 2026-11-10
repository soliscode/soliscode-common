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

import com.soliscode.test.InterfaceMethod;

/// The methods [com.soliscode.common.collection.series.ConcurrentSeries] declares, each with its signature (the
/// parameter types erased, as [Class#getSimpleName()] gives them) and the contract that checks what its Javadoc
/// promises beyond `Series` and `ConcurrentNavigableMap` (concurrent-series.md section 7.1).
///
/// None of them is optional: `ConcurrentSeries`' Javadoc documents no [UnsupportedOperationException] for any.
/// `ConcurrentSeriesContractCoverageTest` checks that every method `ConcurrentSeries` declares has a constant here,
/// and the other way round, and that each constant's contract fails against a series broken in its method.
public enum ConcurrentSeriesMethods implements InterfaceMethod {
    /// [snapshot][com.soliscode.common.collection.series.ConcurrentSeries#snapshot()]
    SNAPSHOT("snapshot()", ConcurrentSnapshotContract.class),
    /// [setValueAt][com.soliscode.common.collection.series.ConcurrentSeries#setValueAt(int,Object)]
    SET_VALUE_AT("setValueAt(int, Object)", ConcurrentSetValueAtContract.class),
    /// [removeAt][com.soliscode.common.collection.series.ConcurrentSeries#removeAt(int)]
    REMOVE_AT("removeAt(int)", ConcurrentRemovalContract.class),
    /// [putAll][com.soliscode.common.collection.series.ConcurrentSeries#putAll(java.util.Map)]
    PUT_ALL("putAll(Map)", ConcurrentPutAllContract.class),
    /// `replaceAll`
    REPLACE_ALL("replaceAll(BiFunction)", ConcurrentReplaceAllContract.class),
    /// `computeIfAbsent`
    COMPUTE_IF_ABSENT("computeIfAbsent(Object, Function)", ConcurrentComputeContract.class),
    /// `computeIfPresent`
    COMPUTE_IF_PRESENT("computeIfPresent(Object, BiFunction)", ConcurrentComputeContract.class),
    /// `compute`
    COMPUTE("compute(Object, BiFunction)", ConcurrentComputeContract.class),
    /// `merge`
    MERGE("merge(Object, Object, BiFunction)", ConcurrentComputeContract.class),
    /// [clear][com.soliscode.common.collection.series.ConcurrentSeries#clear()]
    CLEAR("clear()", ConcurrentClearContract.class),
    /// [pollFirstEntry][com.soliscode.common.collection.series.ConcurrentSeries#pollFirstEntry()]
    POLL_FIRST_ENTRY("pollFirstEntry()", ConcurrentRemovalContract.class),
    /// [pollLastEntry][com.soliscode.common.collection.series.ConcurrentSeries#pollLastEntry()]
    POLL_LAST_ENTRY("pollLastEntry()", ConcurrentRemovalContract.class),
    /// [subMap][com.soliscode.common.collection.series.ConcurrentSeries#subMap(Object,boolean,Object,boolean)]
    SUB_MAP_FOUR_ARG("subMap(Object, boolean, Object, boolean)", ConcurrentViewContract.class),
    /// [subMap][com.soliscode.common.collection.series.ConcurrentSeries#subMap(Object,Object)]
    SUB_MAP("subMap(Object, Object)", ConcurrentViewContract.class),
    /// [headMap][com.soliscode.common.collection.series.ConcurrentSeries#headMap(Object,boolean)]
    HEAD_MAP_TWO_ARG("headMap(Object, boolean)", ConcurrentViewContract.class),
    /// [headMap][com.soliscode.common.collection.series.ConcurrentSeries#headMap(Object)]
    HEAD_MAP("headMap(Object)", ConcurrentViewContract.class),
    /// [tailMap][com.soliscode.common.collection.series.ConcurrentSeries#tailMap(Object,boolean)]
    TAIL_MAP_TWO_ARG("tailMap(Object, boolean)", ConcurrentViewContract.class),
    /// [tailMap][com.soliscode.common.collection.series.ConcurrentSeries#tailMap(Object)]
    TAIL_MAP("tailMap(Object)", ConcurrentViewContract.class),
    /// [descendingMap][com.soliscode.common.collection.series.ConcurrentSeries#descendingMap()]
    DESCENDING_MAP("descendingMap()", ConcurrentViewContract.class),
    /// [subSeries][com.soliscode.common.collection.series.ConcurrentSeries#subSeries(int,int)]
    SUB_SERIES("subSeries(int, int)", ConcurrentViewContract.class),
    /// [reversed][com.soliscode.common.collection.series.ConcurrentSeries#reversed()]
    REVERSED("reversed()", ConcurrentViewContract.class),
    /// [keySet][com.soliscode.common.collection.series.ConcurrentSeries#keySet()]
    KEY_SET("keySet()", ConcurrentKeySetContract.class);

    private final String signature;
    private final Class<?> contract;

    ConcurrentSeriesMethods(final String signatureArg, final Class<?> contractArg) {
        this.signature = signatureArg;
        this.contract = contractArg;
    }

    /// {@inheritDoc}
    @Override
    public String methodName() {
        return signature;
    }

    /// Returns the contract interface that checks this method.
    ///
    /// @return the contract
    public Class<?> contract() {
        return contract;
    }
}
