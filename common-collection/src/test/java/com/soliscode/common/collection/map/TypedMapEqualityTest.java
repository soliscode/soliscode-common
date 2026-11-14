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

package com.soliscode.common.collection.map;

import java.util.Comparator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/// A typed map equals any typed map with the same mappings, and `putAll` takes any typed map (#10).
@DisplayName("TypedMap equals and putAll")
public class TypedMapEqualityTest {

    private static final TypedKey<String, Integer> A = TypedKey.of("a", Integer.class);
    private static final TypedKey<String, String> B = TypedKey.of("b", String.class);
    private static final TypedKey<String, Integer> C = TypedKey.of("c", Integer.class);

    private static <M extends TypedMap<String>> M fill(final M map) {
        map.put(A, 1);
        map.put(B, "two");
        return map;
    }

    @Test
    @DisplayName("A hash map and a tree map with the same mappings are equal, with equal hash codes")
    public void hashMapAndTreeMapWithSameMappingsAreEqual() {
        final TypedHashMap<String> hashMap = fill(new TypedHashMap<>());
        final TypedTreeMap<String> treeMap = fill(new TypedTreeMap<>());

        assertThat(hashMap).isEqualTo(treeMap);
        assertThat(treeMap).isEqualTo(hashMap);
        assertThat(hashMap.hashCode()).isEqualTo(treeMap.hashCode());
    }

    @Test
    @DisplayName("A tree map equals its copy")
    public void treeMapEqualsItsCopy() {
        final TypedTreeMap<String> map = fill(new TypedTreeMap<>(Comparator.naturalOrder()));

        assertThat(new TypedTreeMap<>(map)).isEqualTo(map);
        assertThat(map).isEqualTo(new TypedTreeMap<>(map));
    }

    @Test
    @DisplayName("A sub-map view equals a map with the same mappings")
    public void subMapViewEqualsMapWithSameMappings() {
        final TypedTreeMap<String> map = fill(new TypedTreeMap<>());
        map.put(C, 3);

        final TypedNavigableMap<String> head = map.headMap(C, false);
        final TypedHashMap<String> expected = fill(new TypedHashMap<>());

        assertThat(head).isEqualTo(expected);
        assertThat(expected).isEqualTo(head);
        assertThat(head.hashCode()).isEqualTo(expected.hashCode());
    }

    @Test
    @DisplayName("A different value, or a different value class for a key, makes maps unequal")
    public void differentValueOrValueClassMakesMapsUnequal() {
        final TypedTreeMap<String> map = fill(new TypedTreeMap<>());

        final TypedHashMap<String> otherValue = fill(new TypedHashMap<>());
        otherValue.put(A, 99);
        assertThat(map).isNotEqualTo(otherValue);
        assertThat(otherValue).isNotEqualTo(map);

        final TypedHashMap<String> otherClass = new TypedHashMap<>();
        otherClass.put(TypedKey.of("a", Long.class), 1L);
        otherClass.put(B, "two");
        assertThat(map).isNotEqualTo(otherClass);
        assertThat(otherClass).isNotEqualTo(map);
    }

    @Test
    @DisplayName("Typed maps with keys of different types are unequal, without throwing")
    public void mapsWithDifferentKeyTypesAreUnequal() {
        final TypedTreeMap<String> treeMap = new TypedTreeMap<>();
        treeMap.put(A, 1);
        final TypedHashMap<Integer> hashMap = new TypedHashMap<>();
        hashMap.put(TypedKey.of(1, Integer.class), 1);

        assertThat(treeMap.equals(hashMap)).isFalse();
        assertThat(hashMap.equals(treeMap)).isFalse();
    }

    @Test
    @DisplayName("A typed map is not equal to an object that is not a typed map")
    public void typedMapIsNotEqualToOtherObject() {
        assertThat(fill(new TypedTreeMap<>())).isNotEqualTo("map");
    }

    @Test
    @DisplayName("putAll copies a tree map into a hash map, and a hash map into a tree map")
    public void putAllCopiesBetweenHashAndTreeMaps() {
        final TypedHashMap<String> hashMap = new TypedHashMap<>();
        hashMap.putAll(fill(new TypedTreeMap<>()));
        assertThat(hashMap.get(A)).isEqualTo(1);
        assertThat(hashMap.get(B)).isEqualTo("two");

        final TypedTreeMap<String> treeMap = new TypedTreeMap<>();
        treeMap.putAll(fill(new TypedHashMap<>()));
        assertThat(treeMap.get(A)).isEqualTo(1);
        assertThat(treeMap.get(B)).isEqualTo("two");
    }

    @Test
    @DisplayName("putAll into a sub-map view refuses a key outside its range")
    public void putAllIntoSubMapViewRefusesKeyOutsideRange() {
        final TypedTreeMap<String> map = new TypedTreeMap<>();
        final TypedNavigableMap<String> head = map.headMap(C, false);
        final TypedHashMap<String> other = new TypedHashMap<>();
        other.put(C, 3);

        assertThatIllegalArgumentException().isThrownBy(() -> head.putAll(other));
        assertThat(map.isEmpty()).isTrue();
    }
}
