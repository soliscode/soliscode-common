/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.mutable;

import org.junit.jupiter.api.DisplayName;

import com.soliscode.test.AbstractTest;
import com.soliscode.test.contract.numeric.IntegerContract;
import com.soliscode.test.provider.IntegerNumberProvider;

@DisplayName("Tests of MutableInteger class")
public class MutableIntegerTest extends AbstractTest implements IntegerContract<MutableInteger> {

    @Override
    public IntegerNumberProvider<MutableInteger> provider() {

        return new IntegerNumberProvider<>() {

            @Override
            public MutableInteger createValue(final long value) {
                if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException("value (" + value + ") is not a valid Integer value");
                }
                return MutableInteger.valueOf((int) value);
            }

            @Override
            public MutableInteger copyInstance(final MutableInteger other) {
                return MutableInteger.valueOf(other.intValue());
            }

            @Override
            public long maxIntegerValue() {
                return Integer.MAX_VALUE;
            }

            @Override
            public long minIntegerValue() {
                return Integer.MIN_VALUE;
            }
        };
    }
}
