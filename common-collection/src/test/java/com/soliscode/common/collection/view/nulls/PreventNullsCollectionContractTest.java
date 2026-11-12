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

import java.util.Collection;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.DoesNotPermitNulls;
import com.soliscode.test.contract.collection.CollectionContract;
import com.soliscode.test.contract.support.WithIntegerElement;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.Providers;

/// Runs soliscode-test's `CollectionContract` on a [PreventNullsCollection] (#8) over a list that holds a `null`
/// before each of the view's elements and one at the end, which the view hides. Its `equals` is identity, as
/// `Collections.unmodifiableCollection`'s is, so the contracts do not compare instances by value.
@DisplayName("PreventNullsCollection keeps the Collection contract")
public class PreventNullsCollectionContractTest extends AbstractTest
        implements CollectionContract<Collection<Integer>, Integer>, WithIntegerElement, DoesNotPermitNulls {

    @Override
    public boolean equalsComparesValues() {
        return false;
    }

    @Override
    public CollectionProvider<Collection<Integer>, Integer> provider() {
        return CollectionProviders.wrap(CollectionProviders.provideArrayList(Providers.integerProvider()),
                l -> new PreventNullsCollection<>(PreventNullsListContractTest.withNulls(l)));
    }
}
