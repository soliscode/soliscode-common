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
package com.soliscode.common.collection.view.filter;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.DoesNotPermitDuplicates;
import com.soliscode.test.contract.DoesNotPermitIncompatibleTypes;
import com.soliscode.test.contract.set.SetContract;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.ObjectProvider;
import com.soliscode.test.provider.Providers;

/// Runs soliscode-test's `SetContract` on a [FilteredSetView] (#8), now that `Views.filteredSet` returns it as a
/// `Set`. The underlying set also holds three hidden elements, which start with `hidden-`, a prefix
/// `StringProvider` (decimal numbers and `""`) never makes. The filter takes a `String`, so the view refuses an
/// element of another class with the `ClassCastException` the filter throws.
@DisplayName("FilteredSetView keeps the Set contract")
public class FilteredSetViewContractTest extends AbstractTest implements SetContract<Set<String>, String>,
        DoesNotPermitDuplicates, DoesNotPermitIncompatibleTypes {

    /// The prefix of the elements the view hides.
    private static final String HIDDEN = "hidden-";

    /// Accepts `null` and every string but the hidden ones.
    private static final Predicate<String> VISIBLE = s -> s == null || !s.startsWith(HIDDEN);

    /// A filtered view of the set, with three hidden elements added to it.
    private static Set<String> filtered(final HashSet<String> elements) {
        for (int n = 0; n < 3; n++) {
            elements.add(HIDDEN + n);
        }
        return new FilteredSetView<>(elements, VISIBLE);
    }

    @Override
    public ObjectProvider<String> elementProvider() {
        return Providers.stringProvider();
    }

    @Override
    public CollectionProvider<Set<String>, String> provider() {
        return CollectionProviders.wrap(CollectionProviders.provideHashSet(Providers.stringProvider()),
                FilteredSetViewContractTest::filtered);
    }
}
