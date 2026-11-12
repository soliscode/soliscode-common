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
