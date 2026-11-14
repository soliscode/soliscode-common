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

package com.soliscode.common.collection.map;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/// `BidirectionalMap.computeKeyIfAbsent` computes a key from a value, so its function goes from value to key (#10).
/// `BidirectionalMap` has no implementation here, so the tests check the signature.
@DisplayName("BidirectionalMap")
public class BidirectionalMapTest {

    /// The shape of `computeKeyIfAbsent` on a `BidirectionalMap<String, Integer>`: compiles only if the method takes
    /// a function from `Integer` to `String`.
    @FunctionalInterface
    private interface ComputeKeyIfAbsent {
        String apply(BidirectionalMap<String, Integer> map, Integer value,
                     Function<? super Integer, ? extends String> mappingFunction);
    }

    @Test
    @DisplayName("computeKeyIfAbsent takes a function from value to key")
    public void computeKeyIfAbsentTakesFunctionFromValueToKey() throws NoSuchMethodException {
        final Type parameter = BidirectionalMap.class
                .getMethod("computeKeyIfAbsent", Object.class, Function.class)
                .getGenericParameterTypes()[1];

        assertThat(parameter).isInstanceOf(ParameterizedType.class);
        final Type[] arguments = ((ParameterizedType) parameter).getActualTypeArguments();
        assertThat(typeVariableName(((WildcardType) arguments[0]).getLowerBounds()[0])).isEqualTo("V");
        assertThat(typeVariableName(((WildcardType) arguments[1]).getUpperBounds()[0])).isEqualTo("K");
    }

    @Test
    @DisplayName("computeKeyIfAbsent binds to a function from value to key")
    public void computeKeyIfAbsentBindsToFunctionFromValueToKey() {
        final ComputeKeyIfAbsent method = BidirectionalMap::computeKeyIfAbsent;

        assertThat(method).isNotNull();
    }

    private static String typeVariableName(final Type type) {
        assertThat(type).isInstanceOf(TypeVariable.class);
        return ((TypeVariable<?>) type).getName();
    }
}
