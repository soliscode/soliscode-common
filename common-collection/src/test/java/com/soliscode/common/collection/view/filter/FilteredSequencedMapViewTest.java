/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SequencedMap;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// A filtered sequenced map's `putFirst` and `putLast` put only a mapping its filters accept, and return the old
/// value only if the view showed it; its `firstEntry`, `lastEntry`, `pollFirstEntry` and `pollLastEntry` skip the
/// hidden entries at either end and return snapshots (#65).
@DisplayName("FilteredSequencedMapView putFirst, putLast and its end entries")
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

    @Test
    @DisplayName("putLast puts an accepted mapping last, returning the old value only if it was in the view")
    public void putLastReturnsTheOldValueOnlyIfVisible() {
        final LinkedHashMap<String, Integer> map = new LinkedHashMap<>(Map.of("a", 1));
        map.put("b", -2);
        map.put("d", 0);
        final FilteredSequencedMapView<String, Integer> view =
                new FilteredSequencedMapView<>(map, k -> !k.isEmpty(), v -> v > 0);

        assertThat(view.putLast("c", 3)).isNull();
        assertThat(map.lastEntry()).isEqualTo(Map.entry("c", 3));
        assertThat(view.putLast("a", 4)).isEqualTo(1);
        assertThat(map.lastEntry()).isEqualTo(Map.entry("a", 4));
        assertThat(view.putLast("b", 5)).isNull();
        assertThat(map.lastEntry()).isEqualTo(Map.entry("b", 5));
        assertThat(map.firstEntry()).isEqualTo(Map.entry("d", 0));
    }

    @Test
    @DisplayName("putLast refuses a mapping its filters do not accept, and leaves the map unchanged")
    public void putLastRefusesARejectedMapping() {
        final LinkedHashMap<String, Integer> map = new LinkedHashMap<>(Map.of("a", 1));
        final FilteredSequencedMapView<String, Integer> view =
                new FilteredSequencedMapView<>(map, k -> !k.isEmpty(), v -> v > 0);

        assertThatIllegalArgumentException().isThrownBy(() -> view.putLast("a", -1));
        assertThatIllegalArgumentException().isThrownBy(() -> view.putLast("", 1));
        assertThat(map).containsExactly(Map.entry("a", 1));
    }

    /// `h1=1` (hidden by its key), `x=-1` (hidden by its value), `a=1`, `b=2`, `y=-2`, `h2=2`: hidden entries at
    /// both ends.
    private static LinkedHashMap<String, Integer> hiddenAtBothEnds() {
        final LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        map.put("h1", 1);
        map.put("x", -1);
        map.put("a", 1);
        map.put("b", 2);
        map.put("y", -2);
        map.put("h2", 2);
        return map;
    }

    private static SequencedMap<String, Integer> view(final SequencedMap<String, Integer> map) {
        return new FilteredSequencedMapView<>(map, k -> !k.startsWith("h"), v -> v > 0);
    }

    /// Asserts that the entry the method returns is the expected visible end entry, and a snapshot: its `setValue`
    /// throws, and it keeps its value after the map changes.
    private static void assertSnapshot(final Function<SequencedMap<String, Integer>, Map.Entry<String, Integer>> end,
                                       final String key, final int value) {
        final LinkedHashMap<String, Integer> map = hiddenAtBothEnds();
        final Map.Entry<String, Integer> entry = end.apply(view(map));

        assertThat(entry).isEqualTo(Map.entry(key, value));
        assertThatThrownBy(() -> entry.setValue(7)).isInstanceOf(UnsupportedOperationException.class);
        map.put(key, 9);
        assertThat(entry.getValue()).isEqualTo(value);
    }

    @Test
    @DisplayName("firstEntry and lastEntry skip the hidden entries at either end and return snapshots")
    public void endEntriesAreSnapshots() {
        assertSnapshot(SequencedMap::firstEntry, "a", 1);
        assertSnapshot(SequencedMap::lastEntry, "b", 2);
        assertSnapshot(m -> m.reversed().firstEntry(), "b", 2);
    }

    @Test
    @DisplayName("pollFirstEntry and pollLastEntry remove only the visible end entry and return snapshots")
    public void pollsRemoveTheVisibleEndEntry() {
        assertSnapshot(SequencedMap::pollFirstEntry, "a", 1);
        assertSnapshot(SequencedMap::pollLastEntry, "b", 2);

        final LinkedHashMap<String, Integer> map = hiddenAtBothEnds();
        final SequencedMap<String, Integer> view = view(map);
        view.pollFirstEntry();
        assertThat(map).containsOnlyKeys("h1", "x", "b", "y", "h2");
        view.pollLastEntry();
        assertThat(map).containsOnlyKeys("h1", "x", "y", "h2");
        assertThat(view.pollFirstEntry()).isNull();
        assertThat(view.firstEntry()).isNull();
        assertThat(view.lastEntry()).isNull();
    }
}
