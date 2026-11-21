/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.series;

import com.soliscode.common.collection.series.Series;
import com.soliscode.test.InterfaceMethod;
import com.soliscode.test.contract.navigablemap.NavigableMapContract;

/// **Contract for the [Series] interface.**
///
/// It extends soliscode-test's [NavigableMapContract], and through it the contracts of `SortedMap`, `SequencedMap`
/// and `Map`, and adds a contract for each method `Series` declares beyond them (one per method, or per group of
/// overloads: [SeriesMethods] maps each method to its contract), and [SeriesNullsContract] for the interface's
/// refusal of null keys and values.
///
/// A test class implements it with a provider of the series under test, and marks the optional methods it does
/// not support with `doesNotSupportMethod`: a series that refuses `putFirst` and `putLast`, as `SortedMap`
/// documents, marks [com.soliscode.test.methods.SequencedMapMethods#PUT_FIRST] and `PUT_LAST`.
///
/// ```java
/// class MySeriesContractTest extends AbstractTest
///         implements SeriesContract<MySeries<Integer, String>, Integer, String> {
///     MySeriesContractTest() {
///         doesNotSupportMethod(SequencedMapMethods.PUT_FIRST);
///         doesNotSupportMethod(SequencedMapMethods.PUT_LAST);
///     }
///
///     @Override
///     public MapProvider<Integer, String, MySeries<Integer, String>> provider() {
///         return MapProviders.from(MySeries::new, MySeries::new, MySeries::new, new IntegerProvider(),
///                 new StringProvider());
///     }
/// }
/// ```
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface SeriesContract<S extends Series<K, V>, K, V> extends NavigableMapContract<S, K, V>,
        ValueAsOfContract<S, K, V>,
        EntryAtContract<S, K, V>,
        KeyAtContract<S, K, V>,
        ValueAtContract<S, K, V>,
        SetValueAtContract<S, K, V>,
        RemoveAtContract<S, K, V>,
        IndexOfKeyContract<S, K, V>,
        LowerIndexContract<S, K, V>,
        FloorIndexContract<S, K, V>,
        CeilingIndexContract<S, K, V>,
        HigherIndexContract<S, K, V>,
        OffsetIndexContract<S, K, V>,
        OffsetEntryContract<S, K, V>,
        SubSeriesContract<S, K, V>,
        KeyRangeSeriesContract<S, K, V>,
        DescendingSeriesContract<S, K, V>,
        SeriesNullsContract<S, K, V> {

    @Override
    boolean supportsMethod(InterfaceMethod method);

    @Override
    void doesNotSupportMethod(InterfaceMethod method);
}
