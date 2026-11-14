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
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Spliterator;
import java.util.TreeSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests the characteristics and order of [FilteredSetView]'s spliterator (#30): `ORDERED` when the underlying set's
/// spliterator is, always `DISTINCT`, never `SORTED`.
@DisplayName("FilteredSetView's spliterator")
public class FilteredSetViewTest {

    /// The elements, in an order that is neither sorted nor reverse sorted; the view hides the negative ones.
    private static final List<Integer> ELEMENTS = List.of(30, -1, 10, -2, 20);

    /// A filtered view of the set, holding the positive elements.
    private static Set<Integer> positive(final Set<Integer> set) {
        set.addAll(ELEMENTS);
        return new FilteredSetView<>(set, e -> e > 0);
    }

    /// The elements the spliterator gives, through `forEachRemaining`.
    private static List<Integer> remaining(final Spliterator<Integer> s) {
        final List<Integer> elements = new ArrayList<>();
        s.forEachRemaining(elements::add);
        return elements;
    }

    @Test
    @DisplayName("over a LinkedHashSet it is ORDERED and DISTINCT, and gives the elements in insertion order")
    public void orderedOverLinkedHashSet() {
        final Set<Integer> view = positive(new LinkedHashSet<>());
        final Spliterator<Integer> s = view.spliterator();
        assertThat(s.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(s.hasCharacteristics(Spliterator.DISTINCT)).isTrue();
        assertThat(s.hasCharacteristics(Spliterator.SORTED)).isFalse();
        assertThat(remaining(s)).containsExactly(30, 10, 20);
    }

    @Test
    @DisplayName("over a LinkedHashSet a split's prefix and then the rest give the elements in insertion order")
    public void splitKeepsInsertionOrder() {
        final Spliterator<Integer> rest = positive(new LinkedHashSet<>()).spliterator();
        final Spliterator<Integer> prefix = rest.trySplit();
        assertThat(prefix).isNotNull();
        assertThat(prefix.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        final List<Integer> elements = new ArrayList<>(remaining(prefix));
        elements.addAll(remaining(rest));
        assertThat(elements).containsExactly(30, 10, 20);
    }

    @Test
    @DisplayName("over a HashSet it is DISTINCT and not ORDERED")
    public void notOrderedOverHashSet() {
        final Spliterator<Integer> s = positive(new HashSet<>()).spliterator();
        assertThat(s.hasCharacteristics(Spliterator.DISTINCT)).isTrue();
        assertThat(s.hasCharacteristics(Spliterator.ORDERED)).isFalse();
        assertThat(remaining(s)).containsExactlyInAnyOrder(30, 10, 20);
    }

    @Test
    @DisplayName("over a TreeSet with a comparator it is ORDERED in the comparator's order, DISTINCT and not SORTED")
    public void orderedNotSortedOverTreeSetWithComparator() {
        final Spliterator<Integer> s = positive(new TreeSet<>(Comparator.reverseOrder())).spliterator();
        assertThat(s.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(s.hasCharacteristics(Spliterator.DISTINCT)).isTrue();
        assertThat(s.hasCharacteristics(Spliterator.SORTED)).isFalse();
        assertThatThrownBy(s::getComparator).isInstanceOf(IllegalStateException.class);
        assertThat(remaining(s)).containsExactly(30, 20, 10);
    }

    @Test
    @DisplayName("a filtered LinkedHashMap's key set and entry set are ORDERED, in insertion order")
    public void filteredMapKeyAndEntrySetsAreOrdered() {
        final Map<Integer, String> map = new LinkedHashMap<>();
        for (final Integer e : ELEMENTS) {
            map.put(e, "v" + e);
        }
        final Map<Integer, String> view = new FilteredMapView<>(map, k -> k > 0, v -> true);
        final Spliterator<Integer> keys = view.keySet().spliterator();
        assertThat(keys.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(remaining(keys)).containsExactly(30, 10, 20);
        final Spliterator<Map.Entry<Integer, String>> entries = view.entrySet().spliterator();
        assertThat(entries.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        final List<Integer> entryKeys = new ArrayList<>();
        entries.forEachRemaining(e -> entryKeys.add(e.getKey()));
        assertThat(entryKeys).containsExactly(30, 10, 20);
    }
}
