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

import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static org.assertj.core.api.Assertions.assertThat;

/// Contract for what a removal through a view removes (int-object-map.md section 2.1): the entry set's and the
/// values' removals remove a key only while it still holds the value they tested, and the key set's remove by key.
/// Each test changes the value between the test and the removal, from inside the predicate or between `next` and
/// `remove`, as another thread could.
///
/// @param <M> the type of map
public interface ViewRemovalContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that `removeIf` on the entry set and the values keeps a key whose value changed after it was tested,
    /// and that the key set's removes it.
    @Test
    @DisplayName("removeIf on the entries and values keeps a key whose value changed; on the keys removes it")
    default void removeIfKeepsChangedValue() {
        final M entries = mapOf(1);
        assertThat(entries.entrySet().removeIf(e -> changed(entries, e.getKey()))).isFalse();
        assertThat(entries.get(key(0))).isEqualTo(otherValue(key(0)));
        final M values = mapOf(1);
        assertThat(values.values().removeIf(v -> changed(values, key(0)))).isFalse();
        assertThat(values.get(key(0))).isEqualTo(otherValue(key(0)));
        final M keys = mapOf(1);
        assertThat(keys.keySet().removeIf(k -> changed(keys, k))).isTrue();
        assertThat(keys.get(key(0))).isNull();
    }

    /// Tests that the entry set's and the values' iterators' `remove` keeps a key whose value changed after `next`,
    /// and that the key set's iterator removes it.
    @Test
    @DisplayName("An entry or value iterator's remove keeps a key whose value changed; a key iterator's removes it")
    default void iteratorRemoveKeepsChangedValue() {
        final M entries = mapOf(1);
        removeAfterChange(entries, entries.entrySet().iterator());
        assertThat(entries.get(key(0))).isEqualTo(otherValue(key(0)));
        final M values = mapOf(1);
        removeAfterChange(values, values.values().iterator());
        assertThat(values.get(key(0))).isEqualTo(otherValue(key(0)));
        final M keys = mapOf(1);
        removeAfterChange(keys, keys.keySet().iterator());
        assertThat(keys.get(key(0))).isNull();
    }

    /// Tests that `removeAll` and `retainAll` on the entry set and the values remove the entries they match.
    @Test
    @DisplayName("removeAll and retainAll on the entries and values remove what they match")
    default void bulkRemovalsRemoveMatches() {
        final M map = mapOf(4);
        final Map<Integer, String> two = Map.of(key(0), IntObjectMapContractSupport.value(key(0)),
                key(1), IntObjectMapContractSupport.value(key(1)));
        assertThat(map.entrySet().removeAll(two.entrySet())).isTrue();
        assertThat(map.values().removeAll(List.of(IntObjectMapContractSupport.value(key(2))))).isTrue();
        assertThat(map).hasSize(1);
        assertThat(map.values().retainAll(List.of())).isTrue();
        assertThat(map).isEmpty();
        final M kept = mapOf(2);
        assertThat(kept.entrySet().retainAll(two.entrySet())).isFalse();
        assertThat(kept).hasSize(2);
    }

    /// Puts another value for a key, as another thread could, and answers `true`.
    private static boolean changed(final IntObjectMap<String> map, final int key) {
        map.put(key, otherValue(key));
        return true;
    }

    /// Takes the first element, changes its key's value, and removes the element.
    private void removeAfterChange(final IntObjectMap<String> map, final Iterator<?> it) {
        it.next();
        changed(map, key(0));
        it.remove();
    }
}
