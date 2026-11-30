/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.util;

import java.time.LocalDate;
import java.util.AbstractList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/// The named forms of `Preconditions`' checks (#59): each passes a valid value, returning it where it checks one,
/// and refuses an invalid one with the exception for its fault and a message that names the argument and gives the
/// value.
@DisplayName("Preconditions' named checks")
public class PreconditionsNamedTest {

    private static final LocalDate DAY = LocalDate.of(2026, 1, 2);

    @Test
    @DisplayName("notNull returns a value that is not null")
    public void notNullReturnsValue() {
        final String value = "a";

        assertThat(Preconditions.notNull(value, "value")).isSameAs(value);
    }

    @Test
    @DisplayName("notNull refuses null with a NullPointerException naming the argument")
    public void notNullRefusesNull() {
        assertThatNullPointerException()
                .isThrownBy(() -> Preconditions.notNull(null, "list"))
                .withMessage("list must not be null");
    }

    @Test
    @DisplayName("notNull with a String second argument checks only the first, named by the second")
    public void notNullWithStringSecondIsNamedForm() {
        final Object value = new Object();

        assertThat(Preconditions.notNull(value, "name")).isSameAs(value);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = {0, 1, Integer.MAX_VALUE})
    @DisplayName("notNegative(int) returns 0 and positive values")
    public void notNegativeIntReturnsValue(final int value) {
        assertThat(Preconditions.notNegative(value, "count")).isEqualTo(value);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    @DisplayName("notNegative(int) refuses a negative value, naming the argument and giving the value")
    public void notNegativeIntRefusesNegative(final int value) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Preconditions.notNegative(value, "initialCapacity"))
                .withMessage("initialCapacity must be 0 or more: " + value);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(doubles = {0.0, -0.0, Double.MIN_VALUE, 1.0, Double.POSITIVE_INFINITY})
    @DisplayName("notNegative(double) returns 0, -0.0 and positive values")
    public void notNegativeDoubleReturnsValue(final double value) {
        assertThat(Preconditions.notNegative(value, "price")).isEqualTo(value);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(doubles = {-0.5, -Double.MIN_VALUE, Double.NEGATIVE_INFINITY, Double.NaN})
    @DisplayName("notNegative(double) refuses a negative value and NaN, naming the argument and giving the value")
    public void notNegativeDoubleRefusesNegativeAndNaN(final double value) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Preconditions.notNegative(value, "price"))
                .withMessage("price must be 0 or more: " + value);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(doubles = {0.0, -1.0, Double.MAX_VALUE, Double.MIN_VALUE, -Double.MAX_VALUE})
    @DisplayName("isValid returns a finite value")
    public void isValidReturnsFinite(final double value) {
        assertThat(Preconditions.isValid(value, "rate")).isEqualTo(value);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    @DisplayName("isValid refuses NaN and the infinities, naming the argument and giving the value")
    public void isValidRefusesNonFinite(final double value) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Preconditions.isValid(value, "rate"))
                .withMessage("rate must be finite: " + value);
    }

    @Test
    @DisplayName("notEmpty returns a collection that is not empty")
    public void notEmptyReturnsCollection() {
        final List<String> list = List.of("a");
        final Set<String> set = Set.of("a");

        assertThat(Preconditions.notEmpty(list, "list")).isSameAs(list);
        assertThat(Preconditions.notEmpty(set, "set")).isSameAs(set);
    }

    @Test
    @DisplayName("notEmpty refuses null with a NullPointerException naming the argument")
    public void notEmptyRefusesNull() {
        assertThatNullPointerException()
                .isThrownBy(() -> Preconditions.notEmpty((List<String>) null, "dates"))
                .withMessage("dates must not be null");
    }

    @Test
    @DisplayName("notEmpty refuses an empty collection naming the argument, without calling its toString")
    public void notEmptyRefusesEmpty() {
        final List<String> throwingToString = new AbstractList<>() {
            @Override
            public String get(final int index) {
                throw new IndexOutOfBoundsException(index);
            }

            @Override
            public int size() {
                return 0;
            }

            @Override
            public String toString() {
                throw new UnsupportedOperationException("toString");
            }
        };

        assertThatIllegalArgumentException()
                .isThrownBy(() -> Preconditions.notEmpty(List.of(), "dates"))
                .withMessage("dates must not be empty");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Preconditions.notEmpty(throwingToString, "dates"))
                .withMessage("dates must not be empty");
    }

    @Test
    @DisplayName("nonEmptyDateRange passes an end after the start")
    public void nonEmptyDateRangePassesEndAfterStart() {
        assertThatNoException().isThrownBy(() -> Preconditions.nonEmptyDateRange(DAY, "start", DAY.plusDays(1), "end"));
    }

    @Test
    @DisplayName("nonEmptyDateRange refuses an end equal to or before the start, naming both and giving both")
    public void nonEmptyDateRangeRefusesEmptyRange() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Preconditions.nonEmptyDateRange(DAY, "start", DAY, "end"))
                .withMessage("end (2026-01-02) must be after start (2026-01-02)");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Preconditions.nonEmptyDateRange(DAY, "start", DAY.minusDays(1), "end"))
                .withMessage("end (2026-01-01) must be after start (2026-01-02)");
    }

    @Test
    @DisplayName("nonEmptyDateRange refuses a null start or end with a NullPointerException naming it")
    public void nonEmptyDateRangeRefusesNull() {
        assertThatNullPointerException()
                .isThrownBy(() -> Preconditions.nonEmptyDateRange(null, "start", DAY, "end"))
                .withMessage("start must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> Preconditions.nonEmptyDateRange(DAY, "start", null, "end"))
                .withMessage("end must not be null");
    }

    @Test
    @DisplayName("lessThan passes only a smaller first argument, and names both arguments when it refuses")
    public void lessThanNamed() {
        assertThatNoException().isThrownBy(() -> Preconditions.lessThan(0.0, "low", 1.0, "high"));
        refuses(() -> Preconditions.lessThan(1.0, "low", 1.0, "high"), "low (1.0) must be less than high (1.0)");
        refuses(() -> Preconditions.lessThan(2.0, "low", 1.0, "high"), "low (2.0) must be less than high (1.0)");
        refuses(() -> Preconditions.lessThan(Double.NaN, "low", 1.0, "high"),
                "low (NaN) must be less than high (1.0)");
        refuses(() -> Preconditions.lessThan(0.0, "low", Double.NaN, "high"),
                "low (0.0) must be less than high (NaN)");
    }

    @Test
    @DisplayName("lessThanOrEqual passes a smaller or equal first argument, and names both when it refuses")
    public void lessThanOrEqualNamed() {
        assertThatNoException().isThrownBy(() -> Preconditions.lessThanOrEqual(0.0, "low", 1.0, "high"));
        assertThatNoException().isThrownBy(() -> Preconditions.lessThanOrEqual(1.0, "low", 1.0, "high"));
        refuses(() -> Preconditions.lessThanOrEqual(2.0, "low", 1.0, "high"),
                "low (2.0) must be less than or equal to high (1.0)");
        refuses(() -> Preconditions.lessThanOrEqual(Double.NaN, "low", 1.0, "high"),
                "low (NaN) must be less than or equal to high (1.0)");
        refuses(() -> Preconditions.lessThanOrEqual(0.0, "low", Double.NaN, "high"),
                "low (0.0) must be less than or equal to high (NaN)");
    }

    @Test
    @DisplayName("greaterThan passes only a larger first argument, and names both arguments when it refuses")
    public void greaterThanNamed() {
        assertThatNoException().isThrownBy(() -> Preconditions.greaterThan(1.0, "high", 0.0, "low"));
        refuses(() -> Preconditions.greaterThan(1.0, "high", 1.0, "low"),
                "high (1.0) must be greater than low (1.0)");
        refuses(() -> Preconditions.greaterThan(0.0, "high", 1.0, "low"),
                "high (0.0) must be greater than low (1.0)");
        refuses(() -> Preconditions.greaterThan(Double.NaN, "high", 0.0, "low"),
                "high (NaN) must be greater than low (0.0)");
        refuses(() -> Preconditions.greaterThan(1.0, "high", Double.NaN, "low"),
                "high (1.0) must be greater than low (NaN)");
    }

    @Test
    @DisplayName("greaterThanOrEqual passes a larger or equal first argument, and names both when it refuses")
    public void greaterThanOrEqualNamed() {
        assertThatNoException().isThrownBy(() -> Preconditions.greaterThanOrEqual(1.0, "high", 0.0, "low"));
        assertThatNoException().isThrownBy(() -> Preconditions.greaterThanOrEqual(1.0, "high", 1.0, "low"));
        refuses(() -> Preconditions.greaterThanOrEqual(0.0, "high", 1.0, "low"),
                "high (0.0) must be greater than or equal to low (1.0)");
        refuses(() -> Preconditions.greaterThanOrEqual(Double.NaN, "high", 0.0, "low"),
                "high (NaN) must be greater than or equal to low (0.0)");
        refuses(() -> Preconditions.greaterThanOrEqual(1.0, "high", Double.NaN, "low"),
                "high (1.0) must be greater than or equal to low (NaN)");
    }

    @Test
    @DisplayName("each comparison with a bound passes when it holds, and names the argument and gives it when not")
    public void comparisonsWithBound() {
        assertThatNoException().isThrownBy(() -> {
            Preconditions.lessThan(0.0, "x", 1.0);
            Preconditions.lessThanOrEqual(1.0, "x", 1.0);
            Preconditions.greaterThan(1.0, "x", 0.0);
            Preconditions.greaterThanOrEqual(0.0, "x", 0.0);
        });
        refuses(() -> Preconditions.lessThan(1.0, "x", 1.0), "x must be less than 1.0: 1.0");
        refuses(() -> Preconditions.lessThanOrEqual(2.0, "x", 1.0), "x must be less than or equal to 1.0: 2.0");
        refuses(() -> Preconditions.greaterThan(-1.0, "weight", 0.0), "weight must be greater than 0.0: -1.0");
        refuses(() -> Preconditions.greaterThanOrEqual(-1.0, "x", 0.0),
                "x must be greater than or equal to 0.0: -1.0");
        refuses(() -> Preconditions.lessThan(Double.NaN, "x", 1.0), "x must be less than 1.0: NaN");
        refuses(() -> Preconditions.lessThanOrEqual(Double.NaN, "x", 1.0),
                "x must be less than or equal to 1.0: NaN");
        refuses(() -> Preconditions.greaterThan(Double.NaN, "x", 0.0), "x must be greater than 0.0: NaN");
        refuses(() -> Preconditions.greaterThanOrEqual(Double.NaN, "x", 0.0),
                "x must be greater than or equal to 0.0: NaN");
        refuses(() -> Preconditions.greaterThan(1.0, "x", Double.NaN), "x must be greater than NaN: 1.0");
        refuses(() -> Preconditions.lessThan(0.0, "x", Double.NaN), "x must be less than NaN: 0.0");
        refuses(() -> Preconditions.lessThanOrEqual(0.0, "x", Double.NaN), "x must be less than or equal to NaN: 0.0");
        refuses(() -> Preconditions.greaterThanOrEqual(1.0, "x", Double.NaN),
                "x must be greater than or equal to NaN: 1.0");
        refuses(() -> Preconditions.greaterThan(1.0, "x", 1.0), "x must be greater than 1.0: 1.0");
    }

    private static void refuses(final Runnable check, final String message) {
        assertThatIllegalArgumentException().isThrownBy(check::run).withMessage(message);
    }
}
