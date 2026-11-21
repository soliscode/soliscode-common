/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.DoesNotPermitIncompatibleTypes;
import com.soliscode.test.contract.list.ListContract;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.ObjectProvider;
import com.soliscode.test.provider.Providers;

/// Runs soliscode-test's `ListContract` on a [FilteredListView] (#8). The underlying list holds a hidden element
/// before each of the view's elements and one at the end, so that every index the view uses differs from the
/// underlying list's. The hidden elements start with `hidden-`, which `StringProvider` (decimal numbers and `""`)
/// never makes, so no element a contract creates is equal to one of them. The filter takes a `String`, so the view
/// refuses an element of another class with the `ClassCastException` the filter throws.
@DisplayName("FilteredListView keeps the List contract")
public class FilteredListViewContractTest extends AbstractTest implements ListContract<List<String>, String>,
        DoesNotPermitIncompatibleTypes {

    /// The prefix of the elements the view hides.
    private static final String HIDDEN = "hidden-";

    /// Accepts `null` and every string but the hidden ones.
    private static final Predicate<String> VISIBLE = s -> s == null || !s.startsWith(HIDDEN);

    /// A filtered view of a copy of the list, with a hidden element before each element and at the end.
    private static List<String> filtered(final List<String> elements) {
        final List<String> underlying = new ArrayList<>();
        int n = 0;
        for (final String e : elements) {
            underlying.add(HIDDEN + n++);
            underlying.add(e);
        }
        underlying.add(HIDDEN + n);
        return new FilteredListView<>(underlying, VISIBLE);
    }

    @Override
    public ObjectProvider<String> elementProvider() {
        return Providers.stringProvider();
    }

    @Override
    public CollectionProvider<List<String>, String> provider() {
        return CollectionProviders.wrap(CollectionProviders.provideArrayList(Providers.stringProvider()),
                FilteredListViewContractTest::filtered);
    }
}
