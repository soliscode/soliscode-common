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
package com.soliscode.common.collection.view.mapping;

import java.util.ArrayList;
import java.util.Collection;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.view.Views;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.DoesNotPermitIncompatibleTypes;
import com.soliscode.test.contract.collection.CollectionContract;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.ObjectProvider;
import com.soliscode.test.provider.Providers;

/// Runs soliscode-test's `CollectionContract` on a [MappedCollectionView] (#33), made by `Views.mappedCollection`
/// with an inverse mapping, over a list of [Boxed] strings: the view's elements are the strings, the list's the
/// boxes, so a method that skipped the mapping would see a `Boxed` where the contract expects a `String`. Both
/// functions map `null` to `null`. The inverse mapping takes a `String`, so the view refuses an element of another
/// class with the `ClassCastException` it throws. Its `equals` is identity, as `AbstractCollection`'s is.
@DisplayName("MappedCollectionView keeps the Collection contract")
public class MappedCollectionViewContractTest extends AbstractTest
        implements CollectionContract<Collection<String>, String>, DoesNotPermitIncompatibleTypes {

    /// A string in a box, a class the view's elements are not.
    ///
    /// @param s the string
    private record Boxed(@Nullable String s) {
    }

    private static @Nullable String unbox(final @Nullable Boxed b) {
        return b == null ? null : b.s();
    }

    private static @Nullable Boxed box(final @Nullable String s) {
        return s == null ? null : new Boxed(s);
    }

    /// A mapped view of a list holding the boxes of the given strings.
    private static Collection<String> mapped(final ArrayList<String> elements) {
        final ArrayList<Boxed> boxes = new ArrayList<>(elements.size());
        for (final String s : elements) {
            boxes.add(box(s));
        }
        return Views.mappedCollection(boxes, MappedCollectionViewContractTest::unbox,
                MappedCollectionViewContractTest::box);
    }

    @Override
    public boolean equalsComparesValues() {
        return false;
    }

    @Override
    public ObjectProvider<String> elementProvider() {
        return Providers.stringProvider();
    }

    @Override
    public CollectionProvider<Collection<String>, String> provider() {
        return CollectionProviders.wrap(CollectionProviders.provideArrayList(Providers.stringProvider()),
                MappedCollectionViewContractTest::mapped);
    }
}
