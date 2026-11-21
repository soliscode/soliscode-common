/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/// A filtered sequenced map's `putFirst` puts only a mapping its filters accept, and returns the old value only if
/// the view showed it.
@DisplayName("FilteredSequencedMapView putFirst")
public class FilteredSequencedMapViewTest {

    @Test
    @DisplayName("putFirst puts an accepted mapping first, returning the old value only if it was in the view")
    public void putFirstReturnsTheOldValueOnlyIfVisible() {
        final LinkedHashMap<String, Integer> map = new LinkedHashMap<>(Map.of("a", 1));
        map.put("b", -2);
        final FilteredSequencedMapView<String, Integer> view =
                new FilteredSequencedMapView<>(map, k -> !k.isEmpty(), v -> v > 0);

        assertThat(view.putFirst("c", 3)).isNull();
        assertThat(map.firstEntry()).isEqualTo(Map.entry("c", 3));
        assertThat(view.putFirst("a", 4)).isEqualTo(1);
        assertThat(map.firstEntry()).isEqualTo(Map.entry("a", 4));
        assertThat(view.putFirst("b", 5)).isNull();
        assertThat(map.firstEntry()).isEqualTo(Map.entry("b", 5));
    }

    @Test
    @DisplayName("putFirst refuses a mapping its filters do not accept, and leaves the map unchanged")
    public void putFirstRefusesARejectedMapping() {
        final LinkedHashMap<String, Integer> map = new LinkedHashMap<>(Map.of("a", 1));
        final FilteredSequencedMapView<String, Integer> view =
                new FilteredSequencedMapView<>(map, k -> !k.isEmpty(), v -> v > 0);

        assertThatIllegalArgumentException().isThrownBy(() -> view.putFirst("a", -1));
        assertThatIllegalArgumentException().isThrownBy(() -> view.putFirst("", 1));
        assertThat(map).containsExactly(Map.entry("a", 1));
    }
}
