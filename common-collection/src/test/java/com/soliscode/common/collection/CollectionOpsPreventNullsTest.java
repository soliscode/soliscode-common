/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection;

import java.util.List;


import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.DoesNotPermitNulls;
import com.soliscode.test.contract.collection.CollectionContract;
import com.soliscode.test.contract.support.WithIntegerElement;
import com.soliscode.test.provider.CollectionProvider;
import com.soliscode.test.provider.CollectionProviders;
import com.soliscode.test.provider.Providers;
import com.soliscode.test.util.CollectionTestUtils;

public class CollectionOpsPreventNullsTest extends AbstractTest
        implements CollectionContract<List<Integer>, Integer>, WithIntegerElement, DoesNotPermitNulls {

    @Override
    public CollectionProvider<List<Integer>, Integer> provider() {
        return CollectionProviders.wrap(CollectionProviders.provideArrayList(Providers.integerProvider()),
                CollectionTestUtils::preventNulls);
    }
}
