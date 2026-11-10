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

/// The methods [com.soliscode.common.collection.series.Series] declares, beyond those of the JDK interfaces it
/// extends, each with its signature (the parameter types erased, as [Class#getSimpleName()] gives them) and the
/// contract that checks it.
///
/// None of them is optional: `Series`' Javadoc documents no [UnsupportedOperationException] for any, so the
/// contracts do not consult `supportsMethod` for these constants. `SeriesContractCoverageTest` checks that every
/// method `Series` declares has a constant here, and the other way round, and that each constant's contract fails
/// against a series broken in its method.
public enum SeriesMethods implements InterfaceMethod {
    /// [valueAsOf][com.soliscode.common.collection.series.Series#valueAsOf(Object)]
    VALUE_AS_OF("valueAsOf(Object)", ValueAsOfContract.class),
    /// [entryAt][com.soliscode.common.collection.series.Series#entryAt(int)]
    ENTRY_AT("entryAt(int)", EntryAtContract.class),
    /// [keyAt][com.soliscode.common.collection.series.Series#keyAt(int)]
    KEY_AT("keyAt(int)", KeyAtContract.class),
    /// [valueAt][com.soliscode.common.collection.series.Series#valueAt(int)]
    VALUE_AT("valueAt(int)", ValueAtContract.class),
    /// [setValueAt][com.soliscode.common.collection.series.Series#setValueAt(int,Object)]
    SET_VALUE_AT("setValueAt(int, Object)", SetValueAtContract.class),
    /// [removeAt][com.soliscode.common.collection.series.Series#removeAt(int)]
    REMOVE_AT("removeAt(int)", RemoveAtContract.class),
    /// [indexOfKey][com.soliscode.common.collection.series.Series#indexOfKey(Object)]
    INDEX_OF_KEY("indexOfKey(Object)", IndexOfKeyContract.class),
    /// [lowerIndex][com.soliscode.common.collection.series.Series#lowerIndex(Object)]
    LOWER_INDEX("lowerIndex(Object)", LowerIndexContract.class),
    /// [floorIndex][com.soliscode.common.collection.series.Series#floorIndex(Object)]
    FLOOR_INDEX("floorIndex(Object)", FloorIndexContract.class),
    /// [ceilingIndex][com.soliscode.common.collection.series.Series#ceilingIndex(Object)]
    CEILING_INDEX("ceilingIndex(Object)", CeilingIndexContract.class),
    /// [higherIndex][com.soliscode.common.collection.series.Series#higherIndex(Object)]
    HIGHER_INDEX("higherIndex(Object)", HigherIndexContract.class),
    /// [offsetIndex][com.soliscode.common.collection.series.Series#offsetIndex(Object,int)]
    OFFSET_INDEX("offsetIndex(Object, int)", OffsetIndexContract.class),
    /// [offsetEntry][com.soliscode.common.collection.series.Series#offsetEntry(Object,int)]
    OFFSET_ENTRY("offsetEntry(Object, int)", OffsetEntryContract.class),
    /// [subSeries][com.soliscode.common.collection.series.Series#subSeries(int,int)]
    SUB_SERIES("subSeries(int, int)", SubSeriesContract.class),
    /// [subMap][com.soliscode.common.collection.series.Series#subMap(Object,boolean,Object,boolean)]
    SUB_MAP_FOUR_ARG("subMap(Object, boolean, Object, boolean)", KeyRangeSeriesContract.class),
    /// [subMap][com.soliscode.common.collection.series.Series#subMap(Object,Object)]
    SUB_MAP("subMap(Object, Object)", KeyRangeSeriesContract.class),
    /// [headMap][com.soliscode.common.collection.series.Series#headMap(Object,boolean)]
    HEAD_MAP_TWO_ARG("headMap(Object, boolean)", KeyRangeSeriesContract.class),
    /// [headMap][com.soliscode.common.collection.series.Series#headMap(Object)]
    HEAD_MAP("headMap(Object)", KeyRangeSeriesContract.class),
    /// [tailMap][com.soliscode.common.collection.series.Series#tailMap(Object,boolean)]
    TAIL_MAP_TWO_ARG("tailMap(Object, boolean)", KeyRangeSeriesContract.class),
    /// [tailMap][com.soliscode.common.collection.series.Series#tailMap(Object)]
    TAIL_MAP("tailMap(Object)", KeyRangeSeriesContract.class),
    /// [descendingMap][com.soliscode.common.collection.series.Series#descendingMap()]
    DESCENDING_MAP("descendingMap()", DescendingSeriesContract.class),
    /// [reversed][com.soliscode.common.collection.series.Series#reversed()]
    REVERSED("reversed()", DescendingSeriesContract.class);

    private final String signature;
    private final Class<?> contract;

    SeriesMethods(final String signatureArg, final Class<?> contractArg) {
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
