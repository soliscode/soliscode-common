/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.LinkedHashMap;
import java.util.SequencedMap;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.view.Views;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.sequencedmap.SequencedMapContract;
import com.soliscode.test.provider.MapProvider;
import com.soliscode.test.provider.MapProviders;
import com.soliscode.test.provider.Providers;

/// Runs soliscode-test's `SequencedMapContract` on a [FilteredSequencedMapView], through
/// `Views.filteredSequencedMap` (#65). The underlying `LinkedHashMap` holds the six hidden entries of
/// [FilteredMapViewContractTest], put before the contract's entries, so that the view's first entry is not the map's.
@DisplayName("FilteredSequencedMapView keeps the SequencedMap contract")
public class FilteredSequencedMapViewContractTest extends AbstractTest
        implements SequencedMapContract<SequencedMap<String, String>, String, String> {

    /// The map's entries after the six hidden ones, in the map's order.
    private static SequencedMap<String, String> hiddenFirst(final LinkedHashMap<String, String> entries) {
        final LinkedHashMap<String, String> map = FilteredMapViewContractTest.hide(new LinkedHashMap<>());
        map.putAll(entries);
        return map;
    }

    @Override
    public MapProvider<String, String, SequencedMap<String, String>> provider() {
        return MapProviders.wrap(
                MapProviders.provideLinkedHashMap(Providers.stringProvider(),
                        new FilteredMapViewContractTest.Values()),
                (final LinkedHashMap<String, String> m) -> Views.filteredSequencedMap(hiddenFirst(m),
                        FilteredMapViewContractTest.VISIBLE, FilteredMapViewContractTest.VISIBLE));
    }
}
