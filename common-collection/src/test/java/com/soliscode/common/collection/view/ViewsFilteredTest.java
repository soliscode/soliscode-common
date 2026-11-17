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

package com.soliscode.common.collection.view;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedCollection;
import java.util.Set;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.view.filter.FilteredListView;
import com.soliscode.common.collection.view.filter.FilteredMapView;
import com.soliscode.common.collection.view.filter.FilteredSequencedCollectionView;
import com.soliscode.common.collection.view.filter.FilteredSetView;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests that `Views`' filtered factories return the view types their names promise, and that a filtered map's
/// equality follows `Map`'s now that its key and entry sets have `Set`'s (#8).
@DisplayName("Views' filtered factories")
public class ViewsFilteredTest {

    /// Accepts the strings that are not empty.
    private static final Predicate<String> NOT_EMPTY = s -> !s.isEmpty();

    @Test
    @DisplayName("filteredList returns a List, as FilteredListView's Javadoc example uses it")
    public void filteredListReturnsList() {
        final List<String> underlying = new ArrayList<>(List.of("a", "", "b"));
        // FilteredListView's Javadoc example.
        final List<String> filtered = Views.filteredList(underlying, NOT_EMPTY);
        assertThat(filtered).isInstanceOf(FilteredListView.class).containsExactly("a", "b");
        assertThat(Views.filteredList(filtered, NOT_EMPTY)).as("the same filter is not applied twice")
                .isSameAs(filtered);
    }

    @Test
    @DisplayName("filteredSet returns a Set built on FilteredSetView")
    public void filteredSetReturnsSet() {
        final Set<String> filtered = Views.filteredSet(new LinkedHashSet<>(List.of("a", "", "b")), NOT_EMPTY);
        assertThat(filtered).isInstanceOf(FilteredSetView.class).containsExactly("a", "b");
        assertThat(Views.filteredSet(filtered, NOT_EMPTY)).isSameAs(filtered);
    }

    @Test
    @DisplayName("a filtered map equals a map of its visible entries, with the same hash code, and so do its key sets")
    public void filteredMapEqualsByValue() {
        final Map<Integer, String> underlying = new HashMap<>(Map.of(1, "a", -1, "b", 2, "c"));
        final Map<Integer, String> filtered = Views.keyFilteredMap(underlying, k -> k > 0);
        final Map<Integer, String> expected = Map.of(1, "a", 2, "c");
        assertThat(filtered).isEqualTo(expected);
        assertThat(expected).isEqualTo(filtered);
        assertThat(filtered.hashCode()).isEqualTo(expected.hashCode());
        assertThat(filtered.keySet()).isEqualTo(Set.of(1, 2));
        assertThat(filtered.keySet().hashCode()).isEqualTo(Set.of(1, 2).hashCode());
        assertThat(filtered).isNotEqualTo(Map.of(1, "a"));
    }

    @Test
    @DisplayName("filteredSequencedCollection returns a SequencedCollection built on its view")
    public void filteredSequencedCollectionReturnsSequencedCollection() {
        final SequencedCollection<String> filtered =
                Views.filteredSequencedCollection(new ArrayDeque<>(List.of("a", "", "b")), NOT_EMPTY);
        assertThat(filtered).isInstanceOf(FilteredSequencedCollectionView.class).containsExactly("a", "b");
        assertThat(filtered.reversed()).containsExactly("b", "a");
        assertThat(Views.filteredSequencedCollection(filtered, NOT_EMPTY)).isSameAs(filtered);
    }

    @Test
    @DisplayName("filteredMap returns a filtered map with the same filters itself, and wraps any other")
    void filteredMapDoesNotFilterTwice() {
        final Predicate<String> keys = k -> !k.isEmpty();
        final Predicate<Integer> values = v -> v > 0;
        final Map<String, Integer> filtered = Views.filteredMap(new HashMap<>(Map.of("a", 1, "b", -1)), keys, values);
        assertThat(filtered).isInstanceOf(FilteredMapView.class).containsOnlyKeys("a");
        assertThat(Views.filteredMap(filtered, keys, values)).isSameAs(filtered);
        assertThat(Views.filteredMap(filtered, k -> true, values)).isNotSameAs(filtered).containsOnlyKeys("a");
        assertThat(Views.filteredMap(filtered, keys, v -> true)).isNotSameAs(filtered).containsOnlyKeys("a");
    }
}
