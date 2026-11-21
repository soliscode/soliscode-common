/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectMap;

import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.otherValue;
import static com.soliscode.common.test.contract.intmap.IntObjectMapContractSupport.value;
import static org.assertj.core.api.Assertions.assertThat;

/// Contract for `equals`, `hashCode` and `toString`: as [Map] defines them, so that an [IntObjectMap] and a
/// [HashMap] with the same entries are equal both ways and have the same hash code.
///
/// @param <M> the type of map
public interface EqualityContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that a map equals a [HashMap] with the same entries, both ways, with the same hash code.
    @Test
    @DisplayName("A map equals a HashMap with the same entries, both ways, with its hash code")
    default void equalsHashMapWithSameEntries() {
        final M map = mapOf(4);
        final Map<Integer, String> expected = expectedOf(4);
        assertThat(map.equals(expected)).isTrue();
        assertThat(expected.equals(map)).isTrue();
        assertThat(map.equals(mapOf(4))).isTrue();
        assertThat(map.hashCode()).isEqualTo(expected.hashCode());
        assertThat(emptyMap().hashCode()).isZero();
    }

    /// Tests that a map differs from one with another value, another key or another size, and from what is not a map.
    @Test
    @DisplayName("A map differs from one with another value, key or size")
    default void differsFromOtherEntries() {
        final M map = mapOf(2);
        final Map<Integer, String> otherVal = new HashMap<>(expectedOf(2));
        otherVal.put(key(1), otherValue(key(1)));
        final Map<Integer, String> otherKey = new HashMap<>(expectedOf(1));
        otherKey.put(key(2), value(key(1)));
        assertThat(map.equals(otherVal)).isFalse();
        assertThat(map.equals(otherKey)).isFalse();
        assertThat(map.equals(expectedOf(3))).isFalse();
        assertThat(map.equals(Map.of("a", "b", "c", "d"))).isFalse();
        assertThat(map.equals(expectedOf(2).keySet())).isFalse();
        assertThat(map.hashCode()).isNotEqualTo(otherVal.hashCode());
    }

    /// Tests that `toString` is `AbstractMap`'s form.
    @Test
    @DisplayName("toString is AbstractMap's form")
    default void toStringIsMapForm() {
        assertThat(emptyMap()).hasToString("{}");
        assertThat(mapOf(1)).hasToString("{" + key(0) + "=" + value(key(0)) + "}");
        assertThat(mapOf(3).toString()).startsWith("{").endsWith("}").contains(key(1) + "=" + value(key(1)))
                .contains(", ");
    }
}
