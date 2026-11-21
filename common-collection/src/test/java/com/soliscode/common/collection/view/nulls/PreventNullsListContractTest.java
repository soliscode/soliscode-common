/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.nulls;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.DoesNotPermitNulls;
import com.soliscode.test.contract.list.ListContract;
import com.soliscode.test.contract.support.WithIntegerElement;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.Providers;

/// Runs soliscode-test's `ListContract` on a [PreventNullsList] (#8) over a list that holds a `null` before each of
/// the view's elements and one at the end, which the view hides.
@DisplayName("PreventNullsList keeps the List contract")
public class PreventNullsListContractTest extends AbstractTest
        implements ListContract<List<Integer>, Integer>, WithIntegerElement, DoesNotPermitNulls {

    /// A view of a copy of the list, with a `null` before each element and at the end.
    static <C extends List<Integer>> List<Integer> withNulls(final C elements) {
        final List<Integer> underlying = new ArrayList<>();
        for (final Integer e : elements) {
            underlying.add(null);
            underlying.add(e);
        }
        underlying.add(null);
        return underlying;
    }

    @Override
    public CollectionProvider<List<Integer>, Integer> provider() {
        return CollectionProviders.wrap(CollectionProviders.provideArrayList(Providers.integerProvider()),
                l -> new PreventNullsList<>(withNulls(l)));
    }
}
