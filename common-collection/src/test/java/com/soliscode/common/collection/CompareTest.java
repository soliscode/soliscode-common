/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Tests for Compare class")
public class CompareTest {

    @Test
    public void testNaturalOrder() {
        final List<Integer> list = new ArrayList<>(List.of(3, 2, 5, 1, 6, 4));
        Collections.sort(list, Compare.naturalOrder());
        assertThat(list).containsExactlyElementsOf(List.of(1, 2, 3, 4, 5, 6));
    }

    @Test
    public void testReverseOrder() {
        final List<Integer> list = new ArrayList<>(List.of(3, 2, 5, 1, 6, 4));
        Collections.sort(list, Compare.reverseOrder());
        assertThat(list).containsExactlyElementsOf(List.of(6, 5, 4, 3, 2, 1));
    }

    @Test
    public void testNaturalDateOrder() {
        final LocalDate d1 = LocalDate.of(2020, 1, 3);
        final LocalDate d2 = LocalDate.of(2020, 2, 1);
        final LocalDate d3 = LocalDate.of(2020, 3, 4);
        final LocalDate d4 = LocalDate.of(2020, 4, 7);

        final List<LocalDate> list = new ArrayList<>(List.of(d2, d3, d4, d1));
        Collections.sort(list, Compare.naturalDateOrder());
        assertThat(list).containsExactlyElementsOf(List.of(d1, d2, d3, d4));
    }

    @Test
    public void testReverseDateOrder() {
        final LocalDate d1 = LocalDate.of(2020, 1, 3);
        final LocalDate d2 = LocalDate.of(2020, 2, 1);
        final LocalDate d3 = LocalDate.of(2020, 3, 4);
        final LocalDate d4 = LocalDate.of(2020, 4, 7);

        final List<LocalDate> list = new ArrayList<>(List.of(d2, d3, d4, d1));
        Collections.sort(list, Compare.reverseDateOrder());
        assertThat(list).containsExactlyElementsOf(List.of(d4, d3, d2, d1));
    }

    @Test
    public void testNaturalOrderBy() {
        final List<String> list = new ArrayList<>(List.of("xxx", "xx", "x", "xxxx"));
        Collections.sort(list, Compare.naturalOrderBy(String::length));
        assertThat(list).containsExactlyElementsOf(List.of("x", "xx", "xxx", "xxxx"));
    }

    @Test
    public void testReverseOrderBy() {
        final List<String> list = new ArrayList<>(List.of("xxx", "xx", "x", "xxxx"));
        Collections.sort(list, Compare.reverseOrderBy(String::length));
        assertThat(list).containsExactlyElementsOf(List.of("xxxx", "xxx", "xx", "x"));
    }

}
