/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.view.Views;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.map.MapContract;
import com.soliscode.test.provider.MapProvider;
import com.soliscode.test.provider.MapProviders;
import com.soliscode.test.provider.ObjectProvider;
import com.soliscode.test.provider.Providers;

/// Runs soliscode-test's `MapContract` on a [FilteredMapView], through `Views.filteredMap` (#65). The underlying map
/// also holds six hidden entries: three whose key fails the key filter (`hidden-0` to `hidden-2`) and three whose
/// key passes it but whose value fails the value filter (`x0` to `x2`, mapped to `hidden-0` to `hidden-2`).
/// The keys are `StringProvider`'s, decimal numbers and `""`, and the values [Values]', the same with a `v` before
/// them, so the contract never makes one of the hidden keys or values; a value differs from its key, so that an
/// entry's hash code, the key's and the value's exclusive or, is not 0.
@DisplayName("FilteredMapView keeps the Map contract")
public class FilteredMapViewContractTest extends AbstractTest implements MapContract<Map<String, String>, String,
        String> {

    /// The prefix of the keys and values the view hides.
    static final String HIDDEN = "hidden-";

    /// Accepts `null` and every string but the hidden ones.
    static final Predicate<String> VISIBLE = s -> s == null || !s.startsWith(HIDDEN);

    /// Adds the six hidden entries to the map, and returns it.
    static <M extends Map<String, String>> M hide(final M map) {
        for (int n = 0; n < 3; n++) {
            map.put(HIDDEN + n, "v" + n);
            map.put("x" + n, HIDDEN + n);
        }
        return map;
    }

    /// `StringProvider`'s strings with a `v` before each.
    static final class Values implements ObjectProvider<String> {
        private final ObjectProvider<String> strings = Providers.stringProvider();

        @Override
        public String defaultInstance() {
            return "v" + strings.defaultInstance();
        }

        @Override
        public String createInstance(final long seed) {
            return "v" + strings.createInstance(seed);
        }

        @Override
        public String copyInstance(final String other) {
            return new String(other.toCharArray());
        }
    }

    @Override
    public MapProvider<String, String, Map<String, String>> provider() {
        return MapProviders.wrap(
                MapProviders.provideHashMap(Providers.stringProvider(), new Values()),
                (final HashMap<String, String> m) -> Views.filteredMap(hide(m), VISIBLE, VISIBLE));
    }
}
