/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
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
