/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.util;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;


@DisplayName("Tests for Preconditions")
public class PreconditionsTest {

    @Test
    public void testNotNull() {
        final String aString = "a string";
        final String aNullString = null;

        final Integer aInteger = 0;
        final Integer aNullInteger = null;

        assertThatNoException().isThrownBy(() -> {
            Preconditions.notNull(aString);
        });

        assertThatNullPointerException().isThrownBy(() -> {
            Preconditions.notNull(aNullString);
        });

        assertThatNoException().isThrownBy(() -> {
            Preconditions.notNull(aString, aInteger);
        });

        assertThatNullPointerException().isThrownBy(() -> {
            Preconditions.notNull(aString, aNullInteger);
        });
    }

    @Test
    public void testNotNegativeDouble() {
        assertThatNoException().isThrownBy(() -> {
            Preconditions.notNegative(0.0);
        });

        assertThatNoException().isThrownBy(() -> {
            Preconditions.notNegative(1.0);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.notNegative(-1.0);
        });
    }

    @Test
    public void testNotNegativeInteger() {
        assertThatNoException().isThrownBy(() -> {
            Preconditions.notNegative(0);
        });

        assertThatNoException().isThrownBy(() -> {
            Preconditions.notNegative(1);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.notNegative(-1);
        });
    }

    @Test
    public void testIsValidDouble() {
        assertThatNoException().isThrownBy(() -> {
            Preconditions.isValid(0.0);
            Preconditions.isValid(Double.MAX_VALUE);
            Preconditions.isValid(Double.MIN_VALUE);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.isValid(Double.NaN);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.isValid(Double.POSITIVE_INFINITY);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.isValid(Double.NEGATIVE_INFINITY);
        });
    }

    @Test
    public void testNotEmpty() {
        assertThatNoException().isThrownBy(() -> {
            Preconditions.notEmpty(List.of("An Element"));
        });

        assertThatNoException().isThrownBy(() -> {
            Preconditions.notEmpty(Set.of("An Element"));
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.notEmpty(Collections.emptyList());
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.notEmpty(Collections.emptySet());
        });
    }

    @Test
    public void testNotEmptyDateRange() {
        final LocalDate date = LocalDate.of(2020, 1, 1);

        assertThatNoException().isThrownBy(() -> {
            Preconditions.nonEmptyDateRange(date, date.plusDays(1));
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.nonEmptyDateRange(date, date);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.nonEmptyDateRange(date, date.minusDays(1));
        });
    }

    @Test
    public void testLessThan() {

        assertThatNoException().isThrownBy(() -> {
            Preconditions.lessThan(0.0, 1.0);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.lessThan(0.0, 0.0);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.lessThan(1.0, 0.0);
        });
    }

    @Test
    public void testLessThanOrEqual() {

        assertThatNoException().isThrownBy(() -> {
            Preconditions.lessThanOrEqual(0.0, 1.0);
        });

        assertThatNoException().isThrownBy(() -> {
            Preconditions.lessThanOrEqual(0.0, 0.0);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.lessThanOrEqual(1.0, 0.0);
        });
    }

    @Test
    public void testGreaterThan() {

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.greaterThan(0.0, 1.0);
        });

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.greaterThan(0.0, 0.0);
        });

        assertThatNoException().isThrownBy(() -> {
            Preconditions.greaterThan(1.0, 0.0);
        });
    }

    @Test
    public void testGreaterThanOrEqual() {

        assertThatIllegalArgumentException().isThrownBy(() -> {
            Preconditions.greaterThanOrEqual(0.0, 1.0);
        });

        assertThatNoException().isThrownBy(() -> {
            Preconditions.greaterThanOrEqual(0.0, 0.0);
        });

        assertThatNoException().isThrownBy(() -> {
            Preconditions.greaterThanOrEqual(1.0, 0.0);
        });
    }

}
