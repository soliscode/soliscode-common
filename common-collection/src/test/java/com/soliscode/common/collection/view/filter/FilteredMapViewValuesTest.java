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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Spliterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests [FilteredMapView#values()] (#33): it iterates the visible values in the map's order, its spliterator is
/// `ORDERED` over a `LinkedHashMap`, it removes only visible entries on every removal path, and it refuses `add`,
/// as [Map#values()] specifies.
@DisplayName("FilteredMapView's values")
public class FilteredMapViewValuesTest {

    /// A map from each key to "v" and the key: the keys in an order neither sorted nor reverse sorted.
    private static <M extends Map<Integer, String>> M fill(final M map) {
        for (final Integer k : List.of(30, -1, 10, -2, 20)) {
            map.put(k, "v" + k);
        }
        return map;
    }

    /// The view of the entries with positive keys.
    private static Map<Integer, String> positive(final Map<Integer, String> map) {
        return new FilteredMapView<>(map, k -> k > 0, v -> true);
    }

    @Test
    @DisplayName("over a LinkedHashMap it iterates the visible values in order, and its spliterator is ORDERED")
    public void orderedOverLinkedHashMap() {
        final Collection<String> values = positive(fill(new LinkedHashMap<>())).values();
        assertThat(new ArrayList<>(values)).containsExactly("v30", "v10", "v20");
        assertThat(values.contains("v10")).isTrue();
        assertThat(values.contains("v-1")).isFalse();
        final Spliterator<String> s = values.spliterator();
        assertThat(s.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        final List<String> elements = new ArrayList<>();
        s.forEachRemaining(elements::add);
        assertThat(elements).containsExactly("v30", "v10", "v20");
        assertThat(values.stream().toList()).containsExactly("v30", "v10", "v20");
    }

    @Test
    @DisplayName("over a HashMap its spliterator is not ORDERED")
    public void notOrderedOverHashMap() {
        final Collection<String> values = positive(fill(new HashMap<>())).values();
        assertThat(values.spliterator().hasCharacteristics(Spliterator.ORDERED)).isFalse();
        assertThat(values).containsExactlyInAnyOrder("v30", "v10", "v20");
    }

    @Test
    @DisplayName("remove, removeAll and the iterator's remove remove visible entries only")
    public void removeRemovesVisibleEntries() {
        final Map<Integer, String> map = fill(new LinkedHashMap<>());
        final Collection<String> values = positive(map).values();
        assertThat(values.remove("v10")).isTrue();
        assertThat(values.remove("v-1")).isFalse();
        assertThat(map).containsOnlyKeys(30, -1, -2, 20);
        assertThat(values.removeAll(List.of("v20", "v-2"))).isTrue();
        assertThat(map).containsOnlyKeys(30, -1, -2);
        final Iterator<String> i = values.iterator();
        assertThat(i.next()).isEqualTo("v30");
        i.remove();
        assertThat(map).containsOnlyKeys(-1, -2);
    }

    @Test
    @DisplayName("retainAll and clear leave the hidden entries")
    public void retainAllAndClearLeaveHiddenEntries() {
        final Map<Integer, String> map = fill(new LinkedHashMap<>());
        final Collection<String> values = positive(map).values();
        assertThat(values.retainAll(List.of("v30"))).isTrue();
        assertThat(map).containsOnlyKeys(30, -1, -2);
        values.clear();
        assertThat(map).containsOnlyKeys(-1, -2);
        assertThat(values).isEmpty();
    }

    @Test
    @DisplayName("add and addAll are refused, and the map is unchanged")
    public void addIsRefused() {
        final Map<Integer, String> map = fill(new LinkedHashMap<>());
        final Collection<String> values = positive(map).values();
        assertThatThrownBy(() -> values.add("v40")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> values.addAll(List.of("v40"))).isInstanceOf(UnsupportedOperationException.class);
        assertThat(map).hasSize(5);
    }
}
