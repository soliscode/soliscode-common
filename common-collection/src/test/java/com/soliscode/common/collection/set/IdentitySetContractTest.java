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
package com.soliscode.common.collection.set;

import java.util.Set;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.DoesNotPermitDuplicates;
import com.soliscode.test.contract.set.SetContract;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.ObjectProvider;
import com.soliscode.test.provider.Providers;
import com.soliscode.test.provider.StringProvider;

/// Runs soliscode-test's `SetContract` on an [IdentitySet] (#35). The set compares by identity where `Set` says
/// `equals`, so the contract runs on elements whose `equals` is identity: interned strings, of which equal ones are
/// the same instance, with a copy that is the instance itself. Over them the set keeps the whole contract, as its
/// Javadoc says. It permits `null` and elements of any class.
@DisplayName("IdentitySet keeps the Set contract over elements whose equals is identity")
public class IdentitySetContractTest extends AbstractTest implements SetContract<Set<String>, String>,
        DoesNotPermitDuplicates {

    /// Interned strings: `StringProvider`'s, interned, and each copy the instance itself.
    private static final class InternedStringProvider implements ObjectProvider<String> {

        private final StringProvider strings = Providers.stringProvider();

        @Override
        public String defaultInstance() {
            return strings.defaultInstance().intern();
        }

        @Override
        public String createInstance(final long seed) {
            return strings.createInstance(seed).intern();
        }

        @Override
        public String copyInstance(final String s) {
            return s;
        }
    }

    /// The elements' provider.
    private static final ObjectProvider<String> ELEMENTS = new InternedStringProvider();

    @Override
    public ObjectProvider<String> elementProvider() {
        return ELEMENTS;
    }

    @Override
    public CollectionProvider<Set<String>, String> provider() {
        return CollectionProviders.wrap(CollectionProviders.provideHashSet(ELEMENTS), IdentitySet::new);
    }
}
