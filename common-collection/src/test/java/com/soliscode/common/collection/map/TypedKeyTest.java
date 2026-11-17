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

/// A typed key equals another with the same key and the same value class, and nothing else.
@DisplayName("TypedKey equality")
public class TypedKeyTest {

    @Test
    @DisplayName("A typed key equals itself and one with the same key and value class, with the same hash code")
    public void equalsSameKeyAndValueClass() {
        final TypedKey<String, Integer> key = TypedKey.of("a", Integer.class);

        assertThat(key.equals(key)).isTrue();
        assertThat(key).isEqualTo(TypedKey.of("a", Integer.class));
        assertThat(key.hashCode()).isEqualTo(TypedKey.of("a", Integer.class).hashCode());
    }

    @Test
    @DisplayName("A typed key differs from one with another key or value class, from null and from its key")
    public void differsFromOtherKeysAndObjects() {
        final TypedKey<String, Integer> key = TypedKey.of("a", Integer.class);

        assertThat(key).isNotEqualTo(TypedKey.of("b", Integer.class));
        assertThat(key).isNotEqualTo(TypedKey.of("a", Long.class));
        assertThat(key.equals(null)).isFalse();
        assertThat(key.equals((Object) "a")).isFalse();
    }
}
