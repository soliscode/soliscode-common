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
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/// `TypedTreeMap` keeps apart keys that differ only in their value class, its no-argument constructor orders keys
/// naturally, and its `tailMap`s return the tail (#10). Each test failed before the fix.
@DisplayName("TypedTreeMap")
public class TypedTreeMapTest {

    private static final TypedKey<String, Integer> A_INTEGER = TypedKey.of("a", Integer.class);
    private static final TypedKey<String, String> A_STRING = TypedKey.of("a", String.class);

    private static Stream<TypedTreeMap<String>> emptyMaps() {
        return Stream.of(new TypedTreeMap<>(), new TypedTreeMap<>(Comparator.naturalOrder()));
    }

    private static TypedTreeMap<String> mapOfAToE() {
        final TypedTreeMap<String> map = new TypedTreeMap<>(Comparator.naturalOrder());
        for (final String key : List.of("a", "b", "c", "d", "e")) {
            map.put(TypedKey.of(key, String.class), key);
        }
        return map;
    }

    private static TypedKey<String, String> key(final String key) {
        return TypedKey.of(key, String.class);
    }

    private static List<String> keys(final TypedMap<String> map) {
        return map.keySet().stream().map(TypedKey::getKey).toList();
    }

    @ParameterizedTest
    @MethodSource("emptyMaps")
    @DisplayName("Keys that differ only in their value class hold a value each")
    public void keysDifferingOnlyInValueClassHoldValueEach(final TypedTreeMap<String> map) {
        map.put(A_INTEGER, 1);
        map.put(A_STRING, "one");

        assertThat(map.size()).isEqualTo(2);
        assertThat(map.get(A_INTEGER)).isEqualTo(1);
        assertThat(map.get(A_STRING)).isEqualTo("one");
        assertThat(map.containsKey(A_INTEGER)).isTrue();
        assertThat(map.containsKey(A_STRING)).isTrue();

        assertThat(map.remove(A_INTEGER)).isEqualTo(1);
        assertThat(map.containsKey(A_INTEGER)).isFalse();
        assertThat(map.get(A_STRING)).isEqualTo("one");
    }

    @ParameterizedTest
    @MethodSource("emptyMaps")
    @DisplayName("A key whose value class is a supertype of the stored key's does not find it")
    public void keyWithSupertypeValueClassDoesNotFindValue(final TypedTreeMap<String> map) {
        map.put(A_STRING, "one");

        final TypedKey<String, Object> aObject = TypedKey.of("a", Object.class);
        assertThat(map.get(aObject)).isNull();
        assertThat(map.containsKey(aObject)).isFalse();
    }

    @Test
    @DisplayName("The no-argument map orders its keys naturally")
    public void noArgumentMapOrdersKeysNaturally() {
        final TypedTreeMap<String> map = new TypedTreeMap<>();
        map.put(key("b"), "b");
        map.put(key("a"), "a");
        map.put(key("c"), "c");

        assertThat(keys(map)).containsExactly("a", "b", "c");
        assertThat(map.comparator()).isNotNull();
    }

    @Test
    @DisplayName("The no-argument map refuses a key that is not Comparable")
    public void noArgumentMapRefusesNonComparableKey() {
        final TypedTreeMap<Object> map = new TypedTreeMap<>();

        assertThatExceptionOfType(ClassCastException.class)
                .isThrownBy(() -> map.put(TypedKey.of(new Object(), String.class), "x"));
    }

    @Test
    @DisplayName("The comparator constructor refuses null")
    public void comparatorConstructorRefusesNull() {
        assertThatNullPointerException()
                .isThrownBy(() -> new TypedTreeMap<String>((Comparator<String>) null))
                .withMessage("comparator");
    }

    @Test
    @DisplayName("The copy has the original's ordering")
    public void copyHasOriginalsOrdering() {
        final TypedTreeMap<String> map = new TypedTreeMap<>(Comparator.<String>reverseOrder());
        map.put(key("a"), "a");
        map.put(key("b"), "b");

        final TypedTreeMap<String> copy = new TypedTreeMap<>(map);
        copy.put(A_INTEGER, 1);

        assertThat(keys(copy)).containsExactly("b", "a", "a");
        assertThat(copy.get(A_INTEGER)).isEqualTo(1);
    }

    @Test
    @DisplayName("tailMap(key) returns the keys from the key")
    public void tailMapReturnsKeysFromKey() {
        assertThat(keys(mapOfAToE().tailMap(key("c")))).containsExactly("c", "d", "e");
    }

    @Test
    @DisplayName("tailMap(key, inclusive) returns the keys from, or after, the key")
    public void tailMapInclusiveReturnsKeysFromOrAfterKey() {
        final TypedTreeMap<String> map = mapOfAToE();

        assertThat(keys(map.tailMap(key("c"), true))).containsExactly("c", "d", "e");
        assertThat(keys(map.tailMap(key("c"), false))).containsExactly("d", "e");
    }

    @Test
    @DisplayName("A view's tailMap returns the view's keys from the key")
    public void viewsTailMapReturnsViewsKeysFromKey() {
        final TypedTreeMap<String> map = mapOfAToE();

        assertThat(keys(map.headMap(key("d"), true).tailMap(key("b"), false))).containsExactly("c", "d");
        assertThat(keys(map.descendingMap().tailMap(key("c"), true))).containsExactly("c", "b", "a");
        assertThat(keys(map.headMap(key("d"), true).tailMap(key("b")))).containsExactly("b", "c", "d");
    }
}
