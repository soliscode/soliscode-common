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

package com.soliscode.common.collection.view.reversed;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.list.ListContract;
import com.soliscode.test.contract.support.WithIntegerElement;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.Providers;

/// Runs soliscode-test's `ListContract` on a [ReverseListView] (#43) over an `ArrayList` that holds the view's
/// elements in the reverse order.
@DisplayName("ReverseListView keeps the List contract")
public class ReverseListViewContractTest extends AbstractTest
        implements ListContract<List<Integer>, Integer>, WithIntegerElement {

    /// A reverse view of a copy of the list in the reverse order, so that the view holds the list's elements in the
    /// list's order.
    static <C extends List<Integer>> List<Integer> reversedCopy(final C elements) {
        return new ReverseListView<>(new ArrayList<>(elements.reversed()));
    }

    @Override
    public CollectionProvider<List<Integer>, Integer> provider() {
        return CollectionProviders.wrap(CollectionProviders.provideArrayList(Providers.integerProvider()),
                ReverseListViewContractTest::reversedCopy);
    }
}
