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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests a typed map's class-filtered views (#33): `values(Class)` iterates and removes, and `entrySet(Class)`
/// removes only the mappings whose values are of the class, now that a mapped iterator supports `remove`.
@DisplayName("TypedMap values(Class) and entrySet(Class)")
public class TypedMapClassViewsTest {

    private static final TypedKey<String, Integer> A = TypedKey.of("a", Integer.class);
    private static final TypedKey<String, String> B = TypedKey.of("b", String.class);
    private static final TypedKey<String, Integer> C = TypedKey.of("c", Integer.class);
    private static final TypedKey<String, String> D = TypedKey.of("d", String.class);

    private static TypedTreeMap<String> fill() {
        final TypedTreeMap<String> map = new TypedTreeMap<>();
        map.put(A, 1);
        map.put(B, "two");
        map.put(C, 3);
        map.put(D, "four");
        return map;
    }

    @Test
    @DisplayName("values(Class) iterates the values of the class, in key order")
    public void valuesOfClassIterate() {
        final Collection<String> strings = fill().values(String.class);
        assertThat(new ArrayList<>(strings)).containsExactly("two", "four");
        assertThat(strings.contains("two")).isTrue();
        assertThat(strings.contains(1)).isFalse();
    }

    @Test
    @DisplayName("values(Class) removes mappings of the class through remove and its iterator")
    public void valuesOfClassRemove() {
        final TypedTreeMap<String> map = fill();
        final Collection<Integer> integers = map.values(Integer.class);
        assertThat(integers.remove(3)).isTrue();
        assertThat(map.containsKey(C)).isFalse();
        final Iterator<Integer> i = integers.iterator();
        assertThat(i.next()).isEqualTo(1);
        i.remove();
        assertThat(map.containsKey(A)).isFalse();
        assertThat(map.size()).isEqualTo(2);
    }

    @Test
    @DisplayName("entrySet(Class).clear() removes only the mappings whose values are of the class")
    public void entrySetOfClassClear() {
        final TypedTreeMap<String> map = fill();
        map.entrySet(String.class).clear();
        assertThat(map.size()).isEqualTo(2);
        assertThat(map.containsKey(A)).isTrue();
        assertThat(map.containsKey(C)).isTrue();
        assertThat(map.containsKey(B)).isFalse();
        assertThat(map.containsKey(D)).isFalse();
    }
}
