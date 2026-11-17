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
