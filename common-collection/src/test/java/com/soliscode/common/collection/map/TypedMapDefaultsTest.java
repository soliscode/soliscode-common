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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/// `TypedMap`'s default `remove(key, value)`, `replace(key, oldValue, newValue)` and `compute`, which
/// `TypedHashMap` inherits: each tells a key mapped to `null` from a key that is absent, as `Map`'s defaults do.
@DisplayName("TypedMap default methods")
public class TypedMapDefaultsTest {

    private static final TypedKey<String, Integer> A = TypedKey.of("a", Integer.class);
    private static final TypedKey<String, Integer> NULL = TypedKey.of("null", Integer.class);
    private static final TypedKey<String, Integer> ABSENT = TypedKey.of("absent", Integer.class);

    private static TypedMap<String> map() {
        final TypedMap<String> map = new TypedHashMap<>();
        map.put(A, 1);
        map.put(NULL, null);
        return map;
    }

    @Test
    @DisplayName("remove(key, value) removes a key mapped to the value, null included, and nothing else")
    public void removeKeyAndValue() {
        final TypedMap<String> map = map();

        assertThat(map.remove(A, 2)).isFalse();
        assertThat(map.remove(ABSENT, null)).isFalse();
        assertThat(map.containsKey(A)).isTrue();
        assertThat(map.remove(A, 1)).isTrue();
        assertThat(map.containsKey(A)).isFalse();
        assertThat(map.remove(NULL, null)).isTrue();
        assertThat(map.containsKey(NULL)).isFalse();
    }

    @Test
    @DisplayName("replace(key, old, new) replaces the value of a key mapped to old, null included, and nothing else")
    public void replaceKeyOldAndNewValue() {
        final TypedMap<String> map = map();

        assertThat(map.replace(A, 2, 3)).isFalse();
        assertThat(map.replace(ABSENT, null, 3)).isFalse();
        assertThat(map.containsKey(ABSENT)).isFalse();
        assertThat(map.replace(A, 1, 3)).isTrue();
        assertThat(map.get(A)).isEqualTo(3);
        assertThat(map.replace(NULL, null, 4)).isTrue();
        assertThat(map.get(NULL)).isEqualTo(4);
    }

    @Test
    @DisplayName("compute puts the value computed, and removes the key, mapped to null or not, when it computes null")
    public void computeKey() {
        final TypedMap<String> map = map();

        assertThat(map.compute(A, (k, v) -> v + 1)).isEqualTo(2);
        assertThat(map.get(A)).isEqualTo(2);
        assertThat(map.compute(A, (k, v) -> null)).isNull();
        assertThat(map.containsKey(A)).isFalse();
        assertThat(map.compute(NULL, (k, v) -> null)).isNull();
        assertThat(map.containsKey(NULL)).isFalse();
        assertThat(map.compute(ABSENT, (k, v) -> null)).isNull();
        assertThat(map.containsKey(ABSENT)).isFalse();
    }
}
