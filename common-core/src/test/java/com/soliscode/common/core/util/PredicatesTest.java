/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;


@DisplayName("Tests for Predicates")
public class PredicatesTest {

    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = {Integer.MIN_VALUE, -4, -2, 0, 2, 4, 100, Integer.MAX_VALUE - 1})
    @DisplayName("even() is true and odd() false for an even value")
    public void evenValue(final int value) {
        assertThat(Predicates.even().test(value)).isTrue();
        assertThat(Predicates.odd().test(value)).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = {Integer.MIN_VALUE + 1, -3, -1, 1, 3, 5, 101, Integer.MAX_VALUE})
    @DisplayName("odd() is true and even() false for an odd value")
    public void oddValue(final int value) {
        assertThat(Predicates.odd().test(value)).isTrue();
        assertThat(Predicates.even().test(value)).isFalse();
    }

    @Test
    @DisplayName("alwaysTrue() and alwaysFalse() ignore their argument")
    public void alwaysTrueAndAlwaysFalse() {
        assertThat(Predicates.<String>alwaysTrue().test("a")).isTrue();
        assertThat(Predicates.<String>alwaysFalse().test("a")).isFalse();
    }
}
