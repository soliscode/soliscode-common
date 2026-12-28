/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.SequencedSet;
import java.util.Set;
import java.util.Spliterator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests [FilteredMapView]'s key set, entries, `put`, `null` values and `toString` (#65): the key set holds only the
/// keys of the visible entries, an entry refuses a value the value filter refuses on every path that hands one out,
/// and `put` returns only a value the view showed.
@DisplayName("FilteredMapView")
public class FilteredMapViewTest {

    /// `a=1`, `x=-1` (hidden by its value), `b=2`, `skip=3` (hidden by its key), in that order.
    private static <M extends Map<String, Integer>> M fill(final M map) {
        map.put("a", 1);
        map.put("x", -1);
        map.put("b", 2);
        map.put("skip", 3);
        return map;
    }

    /// The view of the entries whose key is not `skip` and whose value is positive.
    private static Map<String, Integer> visible(final Map<String, Integer> map) {
        return Views.filteredMap(map, k -> !"skip".equals(k), v -> v > 0);
    }

    @Test
    @DisplayName("keySet holds only the keys of the visible entries, and its size is the view's")
    public void keySetHoldsVisibleKeys() {
        final Map<String, Integer> map = fill(new LinkedHashMap<>());
        final Set<String> keys = visible(map).keySet();

        assertThat(keys).containsExactly("a", "b");
        assertThat(keys).hasSize(2);
        assertThat(keys.contains("x")).isFalse();
        assertThat(keys.contains("skip")).isFalse();
        assertThat(keys.contains(7)).isFalse();
        assertThat(keys).isEqualTo(Set.of("a", "b"));
        assertThat(keys.stream().toList()).containsExactly("a", "b");
    }

    @Test
    @DisplayName("keySet's remove removes only a visible key, and its add is unsupported")
    public void keySetRemovesVisibleKeysOnly() {
        final Map<String, Integer> map = fill(new LinkedHashMap<>());
        final Set<String> keys = visible(map).keySet();

        assertThat(keys.remove("x")).isFalse();
        assertThat(keys.remove("skip")).isFalse();
        assertThat(keys.remove("a")).isTrue();
        assertThat(map).containsOnlyKeys("x", "b", "skip");
        assertThatThrownBy(() -> keys.add("c")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> keys.addAll(List.of("c"))).isInstanceOf(UnsupportedOperationException.class);
        keys.clear();
        assertThat(map).containsOnlyKeys("x", "skip");
    }

    @Test
    @DisplayName("over an access-ordered LinkedHashMap the key set iterates, counts and clears without error")
    public void keySetOverAccessOrderedMap() {
        final LinkedHashMap<String, Integer> map = fill(new LinkedHashMap<>(16, 0.75f, true));
        final SequencedMap<String, Integer> view =
                Views.filteredSequencedMap(map, k -> !"skip".equals(k), v -> v > 0);

        assertThat(new ArrayList<>(view.keySet())).containsExactly("a", "b");
        assertThat(view.keySet()).hasSize(2);
        assertThat(view.sequencedKeySet().reversed()).containsExactly("b", "a");
        view.keySet().clear();
        assertThat(map).containsOnlyKeys("x", "skip");
    }

    @Test
    @DisplayName("keyFilteredMap's key queries over an access-ordered map read no value, and keep the order")
    public void keyFilteredMapKeyQueriesAreNotAccesses() {
        final LinkedHashMap<String, Integer> map = fill(new LinkedHashMap<>(16, 0.75f, true));
        final Set<String> keys = Views.keyFilteredMap(map, k -> !"skip".equals(k)).keySet();

        assertThat(keys.containsAll(keys)).isTrue();
        assertThat(keys.contains("a")).isTrue();
        assertThat(keys.remove("skip")).isFalse();
        assertThat(map.sequencedKeySet()).containsExactly("a", "x", "b", "skip");
    }

    @Test
    @DisplayName("with a value filter over an access-ordered map, a key query during an iteration is an access")
    public void valueFilteredKeyQueriesAreAccesses() {
        final LinkedHashMap<String, Integer> map = fill(new LinkedHashMap<>(16, 0.75f, true));
        final Set<String> keys = visible(map).keySet();

        assertThat(keys.contains("a")).isTrue();
        assertThat(map.sequencedKeySet().getLast()).isEqualTo("a");
        assertThatThrownBy(() -> keys.containsAll(keys)).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("an entry's setValue refuses a filtered-out value, and writes an accepted one, on every path")
    public void entrySetValueIsFiltered() {
        final List<Consumer<Map<String, Integer>>> paths = List.of(
                m -> m.entrySet().iterator().next().setValue(-5),
                m -> m.entrySet().forEach(e -> e.setValue(-5)),
                m -> m.entrySet().stream().findFirst().orElseThrow().setValue(-5),
                m -> toArrayFirst(m).setValue(-5),
                m -> m.entrySet().removeIf(e -> e.setValue(-5) == null),
                m -> m.replaceAll((k, v) -> -5),
                m -> ((SequencedMap<String, Integer>) m).sequencedEntrySet().iterator().next().setValue(-5),
                m -> ((SequencedMap<String, Integer>) m).reversed().entrySet().iterator().next().setValue(-5));
        for (final Consumer<Map<String, Integer>> path : paths) {
            final LinkedHashMap<String, Integer> map = fill(new LinkedHashMap<>());
            final SequencedMap<String, Integer> view =
                    Views.filteredSequencedMap(map, k -> !"skip".equals(k), v -> v > 0);
            assertThatIllegalArgumentException().isThrownBy(() -> path.accept(view));
            assertThat(map).containsExactly(Map.entry("a", 1), Map.entry("x", -1), Map.entry("b", 2),
                    Map.entry("skip", 3));
        }
        final LinkedHashMap<String, Integer> map = fill(new LinkedHashMap<>());
        final Map.Entry<String, Integer> first = visible(map).entrySet().iterator().next();
        assertThat(first.setValue(5)).isEqualTo(1);
        assertThat(map).containsEntry("a", 5);
        assertThat(first).isEqualTo(Map.entry("a", 5)).hasSameHashCodeAs(Map.entry("a", 5));
        assertThat(first).hasToString("a=5");
    }

    @SuppressWarnings("unchecked") // toArray() returns Object[], whose elements are the entry set's entries
    private static Map.Entry<String, Integer> toArrayFirst(final Map<String, Integer> map) {
        return (Map.Entry<String, Integer>) map.entrySet().toArray()[0];
    }

    @Test
    @DisplayName("the key and entry sets' streams read no further than a short-circuiting operation needs")
    public void streamsAreLazy() {
        final List<String> tested = new ArrayList<>();
        final Map<String, Integer> view = Views.filteredMap(fill(new LinkedHashMap<>()),
                k -> tested.add(k) && !"skip".equals(k), v -> v > 0);

        assertThat(view.entrySet().stream().findFirst()).contains(Map.entry("a", 1));
        assertThat(tested).containsExactly("a");
        tested.clear();
        assertThat(view.keySet().stream().anyMatch("a"::equals)).isTrue();
        assertThat(tested).containsExactly("a");
        assertThat(view.keySet().stream().toList()).containsExactly("a", "b");
    }

    @Test
    @DisplayName("entrySet's add is unsupported, and its remove removes only a visible entry")
    public void entrySetAddAndRemove() {
        final Map<String, Integer> map = fill(new LinkedHashMap<>());
        final Set<Map.Entry<String, Integer>> entries = visible(map).entrySet();

        assertThatThrownBy(() -> entries.add(Map.entry("c", 3))).isInstanceOf(UnsupportedOperationException.class);
        assertThat(entries.remove(Map.entry("x", -1))).isFalse();
        assertThat(entries.remove(Map.entry("a", 1))).isTrue();
        assertThat(map).containsOnlyKeys("x", "b", "skip");
        assertThat(entries).containsExactly(Map.entry("b", 2));
    }

    @Test
    @DisplayName("put returns the old value only if the view showed it, and replaces a hidden mapping")
    public void putReturnsOnlyAVisibleOldValue() {
        final Map<String, Integer> map = fill(new LinkedHashMap<>());
        final Map<String, Integer> view = visible(map);

        assertThat(view.put("a", 4)).isEqualTo(1);
        assertThat(view.put("x", 5)).isNull();
        assertThat(map).containsEntry("x", 5);
        assertThat(view.put("c", 6)).isNull();
        assertThatIllegalArgumentException().isThrownBy(() -> view.put("b", -2)).withMessageContaining("value");
        assertThatIllegalArgumentException().isThrownBy(() -> view.put("skip", 2)).withMessageContaining("key");
        assertThat(map).containsEntry("b", 2).containsEntry("skip", 3);
    }

    @Test
    @DisplayName("put, putFirst and putLast test the old value before they write, so a filter that throws on it "
            + "leaves the map unchanged")
    public void putTestsTheOldValueBeforeWriting() {
        final LinkedHashMap<String, String> map = new LinkedHashMap<>();
        map.put("k", "bad");
        map.put("j", "2");
        final SequencedMap<String, String> view =
                Views.filteredSequencedMap(map, k -> true, v -> Integer.parseInt(v) > 0);

        assertThatThrownBy(() -> view.put("k", "1")).isInstanceOf(NumberFormatException.class);
        assertThatThrownBy(() -> view.putFirst("k", "1")).isInstanceOf(NumberFormatException.class);
        assertThatThrownBy(() -> view.putLast("k", "1")).isInstanceOf(NumberFormatException.class);
        assertThat(map).containsExactly(Map.entry("k", "bad"), Map.entry("j", "2"));
    }

    @Test
    @DisplayName("put returns the old value its write replaced, even if the map changed after the view read it")
    public void putReturnsTheValueItsWriteReplaced() {
        // A map in which another write of 7 comes between the view's read of the old value and its own write.
        final Map<String, Integer> map = new HashMap<>() {
            @Override
            public Integer put(final String key, final Integer value) {
                super.put(key, 7);
                return super.put(key, value);
            }
        };
        map.put("a", 1);
        final Map<String, Integer> view = Views.filteredMap(map, k -> true, v -> v > 0);

        assertThat(view.put("a", 2)).isEqualTo(7);
        assertThat(view.put("b", 3)).isEqualTo(7);
        assertThat(map).containsEntry("a", 2).containsEntry("b", 3);
    }

    @Test
    @DisplayName("entrySet's removeIf goes to the map's own, so over a ConcurrentHashMap it keeps an entry whose "
            + "value changed after the test")
    public void entrySetRemoveIfIsTheMapsOwn() {
        final ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>(Map.of("a", 1, "b", -1));
        final Set<Map.Entry<String, Integer>> entries = Views.filteredMap(map, k -> true, v -> v > 0).entrySet();

        assertThat(entries.removeIf(e -> {
            map.put("a", 10);
            return "a".equals(e.getKey());
        })).isFalse();
        assertThat(map).containsEntry("a", 10).containsEntry("b", -1);
        assertThatIllegalArgumentException().isThrownBy(() -> entries.removeIf(e -> e.setValue(-5) == null));
        assertThat(entries.removeIf(e -> "a".equals(e.getKey()))).isTrue();
        assertThat(map).containsOnlyKeys("b");
        assertThatThrownBy(() -> entries.removeIf(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("over an access-ordered map with a value filter, the key set and sequenced key set equal themselves")
    public void keySetsEqualThemselves() {
        final LinkedHashMap<String, Integer> map = fill(new LinkedHashMap<>(16, 0.75f, true));
        final SequencedMap<String, Integer> view =
                Views.filteredSequencedMap(map, k -> !"skip".equals(k), v -> v > 0);
        final Set<String> keys = view.keySet();
        final SequencedSet<String> sequenced = view.sequencedKeySet();

        assertThat(keys.equals(view.keySet())).isTrue();
        assertThat(sequenced.equals(view.sequencedKeySet())).isTrue();
        assertThat(sequenced).containsExactly("a", "b");
        assertThat(sequenced.reversed()).containsExactly("b", "a");
        assertThat(sequenced.getFirst()).isEqualTo("a");
        assertThat(sequenced.getLast()).isEqualTo("b");
        assertThat(sequenced).hasSize(2);
        assertThat(sequenced.contains("x")).isFalse();
        assertThat(sequenced.stream().toList()).containsExactly("a", "b");
        assertThat(sequenced.spliterator().hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(sequenced.remove("a")).isTrue();
        assertThat(sequenced.isEmpty()).isFalse();
        sequenced.clear();
        assertThat(map).containsOnlyKeys("x", "skip");
    }

    @Test
    @DisplayName("a put or setValue of a class a filter cannot take throws the filter's ClassCastException")
    public void wrongClassWritesThrowClassCastException() {
        final LinkedHashMap<String, Integer> map = fill(new LinkedHashMap<>());
        final SequencedMap<Object, Object> view = asObjects(Views.filteredSequencedMap(map,
                (final String k) -> !k.isEmpty(), (final Integer v) -> v > 0));

        assertThatThrownBy(() -> view.put(1, 1)).isInstanceOf(ClassCastException.class);
        assertThatThrownBy(() -> view.put("c", "1")).isInstanceOf(ClassCastException.class);
        assertThatThrownBy(() -> view.putFirst(1, 1)).isInstanceOf(ClassCastException.class);
        assertThatThrownBy(() -> view.putLast("c", "1")).isInstanceOf(ClassCastException.class);
        final Map.Entry<Object, Object> entry = view.entrySet().iterator().next();
        assertThatThrownBy(() -> entry.setValue("1")).isInstanceOf(ClassCastException.class);
        assertThat(map).containsExactly(Map.entry("a", 1), Map.entry("x", -1), Map.entry("b", 2),
                Map.entry("skip", 3));
    }

    @SuppressWarnings("unchecked") // lets the test write a key and a value of the wrong class, on purpose
    private static SequencedMap<Object, Object> asObjects(final SequencedMap<?, ?> map) {
        return (SequencedMap<Object, Object>) map;
    }

    @Test
    @DisplayName("a null value the value filter accepts is in the view: get, containsKey, containsValue, remove")
    public void acceptedNullValueIsVisible() {
        final Map<String, Integer> map = new HashMap<>();
        map.put("n", null);
        map.put("a", 1);
        final Map<String, Integer> view = Views.filteredMap(map, k -> true, v -> v == null || v > 0);

        assertThat(view.get("n")).isNull();
        assertThat(view.containsKey("n")).isTrue();
        assertThat(view.containsKey("m")).isFalse();
        assertThat(view.containsValue(null)).isTrue();
        assertThat(view.containsValue(7)).isFalse();
        assertThat(view.values().contains(null)).isTrue();
        assertThat(view.keySet()).containsExactlyInAnyOrder("n", "a");
        assertThat(view).hasSize(2);
        view.remove("n");
        assertThat(map).containsOnlyKeys("a");

        final Map<String, Integer> refusing = Views.filteredMap(new HashMap<>(Map.of("a", 1)), k -> true, v -> v > 1);
        assertThat(refusing.containsValue(null)).isFalse();
        assertThat(refusing.containsKey("a")).isFalse();
    }

    @Test
    @DisplayName("toString lists the visible entries in the map's order, as AbstractMap's does")
    public void toStringListsVisibleEntries() {
        assertThat(visible(fill(new LinkedHashMap<>()))).hasToString("{a=1, b=2}");
        assertThat(visible(new LinkedHashMap<>())).hasToString("{}");
        final Map<Object, Object> self = new LinkedHashMap<>();
        final Map<Object, Object> view = Views.filteredMap(self, k -> true, v -> true);
        self.put("me", view);
        assertThat(view).hasToString("{me=(this Map)}");
    }
}
