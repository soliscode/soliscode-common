/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests the factories `Views` gained in #62 for the three views a user could reach only by their classes, whose
/// packages the module no longer exports: `asCollection`, `filteredSequencedMap` and `synchronizedIterable`.
@DisplayName("Views' factories added with the module declaration (#62)")
public class ViewsModuleFactoriesTest {

    @Test
    @DisplayName("asCollection is a live view of the iterable, through which an element can be removed")
    public void asCollectionIsLiveView() {
        final List<String> backing = new ArrayList<>(List.of("a", "b"));
        final Iterable<String> iterable = backing::iterator;

        final Collection<String> view = Views.asCollection(iterable);
        backing.add("c");

        assertThat(view).hasSize(3).containsExactly("a", "b", "c");
        final Iterator<String> it = view.iterator();
        it.next();
        it.remove();
        assertThat(backing).containsExactly("b", "c");
    }

    @Test
    @DisplayName("filteredSequencedMap keeps the map's order, filters keys and values, and reverses")
    public void filteredSequencedMapKeepsOrder() {
        final SequencedMap<String, Integer> map = new LinkedHashMap<>();
        map.put("c", 3);
        map.put("a", -1);
        map.put("b", 2);
        map.put("skip", 4);

        final SequencedMap<String, Integer> view =
                Views.filteredSequencedMap(map, (final String k) -> !k.equals("skip"), (final Integer v) -> v > 0);

        // entrySet, not keySet: FilteredMapView's keySet applies the key filter alone (a fault of filteredMap's
        // too, outside #62).
        assertThat(view.entrySet()).containsExactly(Map.entry("c", 3), Map.entry("b", 2));
        assertThat(view.firstEntry()).isEqualTo(Map.entry("c", 3));
        assertThat(view.reversed().entrySet()).containsExactly(Map.entry("b", 2), Map.entry("c", 3));
        map.put("d", 5);
        assertThat(view.lastEntry()).isEqualTo(Map.entry("d", 5));
    }

    @Test
    @DisplayName("synchronizedIterable iterates the iterable, and forEach holds the mutex, or the view")
    public void synchronizedIterableHoldsMutex() {
        final Object mutex = new Object();
        final List<Boolean> held = new ArrayList<>();

        final Iterable<String> view = Views.synchronizedIterable(List.of("a", "b"), mutex);
        view.forEach(e -> held.add(Thread.holdsLock(mutex)));

        assertThat(view).containsExactly("a", "b");
        assertThat(held).containsExactly(true, true);
        final Iterable<String> self = Views.synchronizedIterable(List.of("x"));
        final List<Boolean> heldSelf = new ArrayList<>();
        self.forEach(e -> heldSelf.add(Thread.holdsLock(self)));
        assertThat(self).containsExactly("x");
        assertThat(heldSelf).as("the one-argument form locks on the view").containsExactly(true);
    }

    @Test
    @DisplayName("each refuses a null argument by name")
    public void refusesNullsByName() {
        assertThatThrownBy(() -> Views.asCollection(null)).hasMessage("iterable must not be null");
        assertThatThrownBy(() -> Views.synchronizedIterable(null)).hasMessage("iterable must not be null");
        assertThatThrownBy(() -> Views.synchronizedIterable(List.of(), null)).hasMessage("mutex must not be null");
        assertThatThrownBy(() -> Views.filteredSequencedMap(null, k -> true, v -> true))
                .isInstanceOf(NullPointerException.class).hasMessage("map must not be null");
        assertThatThrownBy(() -> Views.filteredSequencedMap(new LinkedHashMap<String, String>(), null, v -> true))
                .hasMessage("keyFilter must not be null");
        assertThatThrownBy(() -> Views.filteredSequencedMap(new LinkedHashMap<String, String>(), k -> true, null))
                .hasMessage("valueFilter must not be null");
    }
}
