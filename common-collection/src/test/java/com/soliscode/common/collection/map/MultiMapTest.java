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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/// `MultiMap.Entry`'s comparators compare `MultiMap.Entry`s (#10).
@DisplayName("MultiMap.Entry comparators")
public class MultiMapTest {

    private record TestEntry(String key, List<Integer> values) implements MultiMap.Entry<String, Integer> {

        @Override
        public String getKey() {
            return key;
        }

        @Override
        public Collection<Integer> getValues() {
            return values;
        }
    }

    private static List<MultiMap.Entry<String, Integer>> entries() {
        return new ArrayList<>(List.of(
                new TestEntry("b", List.of(2)),
                new TestEntry("c", List.of(3, 4)),
                new TestEntry("a", List.of(1))));
    }

    private static List<String> keys(final List<MultiMap.Entry<String, Integer>> entries) {
        return entries.stream().map(MultiMap.Entry::getKey).toList();
    }

    @Test
    @DisplayName("comparingByKey orders entries by the natural order of their keys")
    public void comparingByKeyOrdersEntriesByNaturalOrder() {
        final List<MultiMap.Entry<String, Integer>> entries = entries();

        entries.sort(MultiMap.Entry.comparingByKey());

        assertThat(keys(entries)).containsExactly("a", "b", "c");
    }

    @Test
    @DisplayName("comparingByKey with a comparator orders entries by it")
    public void comparingByKeyWithComparatorOrdersEntriesByIt() {
        final List<MultiMap.Entry<String, Integer>> entries = entries();

        entries.sort(MultiMap.Entry.comparingByKey(Comparator.<String>reverseOrder()));

        assertThat(keys(entries)).containsExactly("c", "b", "a");
    }

    @Test
    @DisplayName("comparingByKey refuses a null comparator")
    public void comparingByKeyRefusesNullComparator() {
        assertThatNullPointerException()
                .isThrownBy(() -> MultiMap.Entry.comparingByKey(null))
                .withMessage("cmp");
    }

    @Test
    @DisplayName("The comparators are serializable")
    public void comparatorsAreSerializable() throws IOException, ClassNotFoundException {
        assertThat(roundTrip(MultiMap.Entry.<String, Integer>comparingByKey())).isInstanceOf(Comparator.class);
        assertThat(roundTrip(MultiMap.Entry.<String, Integer>comparingByKey(Comparator.naturalOrder())))
                .isInstanceOf(Comparator.class);
    }

    private static Object roundTrip(final Object object) throws IOException, ClassNotFoundException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(object);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return in.readObject();
        }
    }
}
