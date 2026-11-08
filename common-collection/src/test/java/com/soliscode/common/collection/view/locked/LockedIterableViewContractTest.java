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

package com.soliscode.common.collection.view.locked;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.common.collection.view.Views;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.iterable.ForEachMethodContract;
import com.soliscode.test.contract.iterable.SpliteratorMethodContract;
import com.soliscode.test.contract.support.WithIntegerElement;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;

/// Runs soliscode-test's iterator, `forEach` and spliterator contracts (`SpliteratorMethodContract` extends
/// `IteratorMethodContract`) on [Views#lockedIterable(Iterable)] over an [ArrayList]. Not the whole
/// `IterableContract`: its `ObjectContract` expects two views of equal elements to be equal, and the view keeps
/// `Object`'s identity `equals`, as `Iterable` specifies none.
@DisplayName("Iterable contracts on LockedIterableView")
public class LockedIterableViewContractTest extends AbstractTest
        implements SpliteratorMethodContract<Iterable<Integer>, Integer>,
        ForEachMethodContract<Iterable<Integer>, Integer>, WithIntegerElement {

    @Override
    public CollectionProvider<Iterable<Integer>, Integer> provider() {
        return CollectionProviders.from(
                () -> Views.lockedIterable(new ArrayList<>()),
                LockedIterableViewContractTest::copy,
                elements -> Views.lockedIterable(new ArrayList<>(elements)),
                elementProvider());
    }

    private static Iterable<Integer> copy(final Iterable<Integer> view) {
        final List<Integer> elements = new ArrayList<>();
        view.forEach(elements::add);
        return Views.lockedIterable(elements);
    }
}
