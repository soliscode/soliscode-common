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

package com.soliscode.common.test.contract.intmap;

import java.util.AbstractMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Spliterator;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for the views, [keySet()][IntObjectMap#keySet()], [values()][IntObjectMap#values()] and
/// [entrySet()][IntObjectMap#entrySet()]: they read through to the map, remove through it, refuse to add, hold
/// immutable entries, and have spliterators that are `NONNULL` and not `SIZED`.
///
/// @param <M> the type of map
public interface ViewsContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that the views hold the map's keys, values and entries, and follow a later write.
    @Test
    @DisplayName("The views hold the map's keys, values and entries, and read through")
    default void viewsReadThrough() {
        final M map = mapOf(3);
        final var keys = map.keySet();
        final var values = map.values();
        final var entries = map.entrySet();
        assertThat(keys).containsExactlyInAnyOrderElementsOf(expectedOf(3).keySet());
        assertThat(values).containsExactlyInAnyOrderElementsOf(expectedOf(3).values());
        assertThat(entries).containsExactlyInAnyOrderElementsOf(expectedOf(3).entrySet());
        map.put(key(3), value(key(3)));
        assertThat(keys).hasSize(4).contains(key(3));
        assertThat(values).contains(value(key(3)));
        assertThat(entries).contains(new AbstractMap.SimpleImmutableEntry<>(key(3), value(key(3))));
    }

    /// Tests that removing through each view and each view's iterator removes from the map, and that an iterator
    /// refuses a `remove` with no element returned.
    @Test
    @DisplayName("Removing through a view or its iterator removes from the map")
    default void viewsRemoveThrough() {
        final M map = mapOf(6);
        assertThat(map.keySet().remove(key(0))).isTrue();
        assertThat(map.values().remove(value(key(1)))).isTrue();
        assertThat(map.entrySet().remove(new AbstractMap.SimpleImmutableEntry<>(key(2), value(key(2))))).isTrue();
        assertThat(map.keySet().remove(key(0))).isFalse();
        assertThat(map.values().remove(value(key(1)))).isFalse();
        assertThat(map.values().remove(null)).isFalse();
        assertThat(map.entrySet().remove(new AbstractMap.SimpleImmutableEntry<>(key(2), value(key(2))))).isFalse();
        assertThat(map).hasSize(3);
        final List<Supplier<Iterator<?>>> iterators = List.of(() -> map.keySet().iterator(),
                () -> map.values().iterator(), () -> map.entrySet().iterator());
        for (final Supplier<Iterator<?>> s : iterators) {
            final Iterator<?> it = s.get();
            assertThatThrownBy(it::remove).isInstanceOf(IllegalStateException.class);
            it.next();
            it.remove();
            assertThatThrownBy(it::remove).isInstanceOf(IllegalStateException.class);
        }
        assertThat(map).isEmpty();
    }

    /// Tests that no view adds, and that an entry's `setValue` throws [UnsupportedOperationException].
    @Test
    @DisplayName("The views refuse add, and entries refuse setValue")
    default void viewsRefuseAdd() {
        final M map = mapOf(1);
        assertThatThrownBy(() -> map.keySet().add(key(1))).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> map.values().add(value(key(1)))).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> map.entrySet().add(new AbstractMap.SimpleImmutableEntry<>(key(1), value(key(1)))))
                .isInstanceOf(UnsupportedOperationException.class);
        final Map.Entry<Integer, String> entry = map.entrySet().iterator().next();
        assertThatThrownBy(() -> entry.setValue(value(key(1)))).isInstanceOf(UnsupportedOperationException.class);
        assertThat(map).isEqualTo(expectedOf(1));
    }

    /// Tests that the views' spliterators are `NONNULL`, the key and entry sets' `DISTINCT`, and none `SIZED`.
    @Test
    @DisplayName("The views' spliterators are NONNULL and not SIZED")
    default void viewSpliteratorsAreNotSized() {
        final M map = mapOf(3);
        final Spliterator<?>[] all = {map.keySet().spliterator(), map.values().spliterator(),
            map.entrySet().spliterator()};
        for (final Spliterator<?> s : all) {
            assertThat(s.hasCharacteristics(Spliterator.NONNULL)).as("NONNULL").isTrue();
            assertThat(s.hasCharacteristics(Spliterator.SIZED)).as("SIZED").isFalse();
            assertThat(s.hasCharacteristics(Spliterator.SUBSIZED)).as("SUBSIZED").isFalse();
        }
        assertThat(all[0].hasCharacteristics(Spliterator.DISTINCT)).isTrue();
        assertThat(all[2].hasCharacteristics(Spliterator.DISTINCT)).isTrue();
        assertThat(map.values().stream().toList()).containsExactlyInAnyOrderElementsOf(expectedOf(3).values());
    }
}
