/*
 * Copyright 2024 Evan Bergstrom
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
