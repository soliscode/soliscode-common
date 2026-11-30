/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.builder;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/// `NestedAdder` and `NestedBuilder` name the argument they refuse (#59).
@DisplayName("NestedAdder and NestedBuilder arguments")
public class NestedArgumentsTest {

    @Test
    @DisplayName("NestedAdder refuses a null parent or adder, naming it")
    public void nestedAdderRefusesNull() {
        assertThatNullPointerException()
                .isThrownBy(() -> new NestedAdder<String, String>(null, x -> { }))
                .withMessage("parent must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new NestedAdder<String, String>("parent", null))
                .withMessage("adder must not be null");
    }

    @Test
    @DisplayName("NestedBuilder refuses a null adder, naming it")
    public void nestedBuilderRefusesNull() {
        assertThatNullPointerException()
                .isThrownBy(() -> new BuilderTest.Member.Builder(null))
                .withMessage("adder must not be null");
    }
}
