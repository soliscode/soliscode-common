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
package com.soliscode.common.collection.view.mapping;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Spliterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests a [MappedCollectionView] with no inverse mapping (#33): it iterates, answers its queries on the mapped
/// elements, removes through the underlying iterator and refuses `add`; its spliterator is `ORDERED` only when the
/// underlying collection's is; and a mapped iterator's `remove` reaches the underlying collection.
@DisplayName("MappedCollectionView with no inverse mapping")
public class MappedCollectionViewTest {

    /// The view of the integers as strings, with no inverse mapping.
    private static Collection<String> strings(final Collection<Integer> integers) {
        return Views.mappedCollection(integers, String::valueOf);
    }

    @Test
    @DisplayName("iterates, and answers contains, containsAll, toArray and toString on the mapped elements")
    public void queriesSeeMappedElements() {
        final Collection<String> view = strings(new ArrayList<>(List.of(3, 1, 2)));
        assertThat(new ArrayList<>(view)).containsExactly("3", "1", "2");
        assertThat(view.contains("1")).isTrue();
        assertThat(view.contains(1)).isFalse();
        assertThat(view.containsAll(List.of("2", "3"))).isTrue();
        assertThat(view.containsAll(List.of(2, 3))).isFalse();
        assertThat(view.toArray(new String[0])).containsExactly("3", "1", "2");
        assertThat(view).hasToString("[3, 1, 2]");
    }

    @Test
    @DisplayName("removes through the underlying collection with remove, removeAll, retainAll and the iterator")
    public void removesWithoutUnmapper() {
        final List<Integer> integers = new ArrayList<>(List.of(1, 2, 3, 4, 5, 2));
        final Collection<String> view = strings(integers);
        assertThat(view.remove("2")).isTrue();
        assertThat(integers).containsExactly(1, 3, 4, 5, 2);
        assertThat(view.remove(4)).isFalse();
        assertThat(view.removeAll(List.of("2", "5"))).isTrue();
        assertThat(integers).containsExactly(1, 3, 4);
        assertThat(view.retainAll(List.of("1", "4"))).isTrue();
        assertThat(integers).containsExactly(1, 4);
        final Iterator<String> i = view.iterator();
        i.next();
        i.remove();
        assertThat(integers).containsExactly(4);
    }

    @Test
    @DisplayName("refuses add and addAll, and leaves the underlying collection unchanged")
    public void refusesAdd() {
        final List<Integer> integers = new ArrayList<>(List.of(1));
        final Collection<String> view = strings(integers);
        assertThatThrownBy(() -> view.add("2")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> view.addAll(List.of("2"))).isInstanceOf(UnsupportedOperationException.class);
        assertThat(integers).containsExactly(1);
    }

    @Test
    @DisplayName("its spliterator is ORDERED over a list, not over a HashSet, and never DISTINCT")
    public void spliteratorOrderedOnlyOverOrdered() {
        final Spliterator<String> list = strings(new ArrayList<>(List.of(3, 1, 2))).spliterator();
        assertThat(list.characteristics()).isEqualTo(Spliterator.ORDERED | Spliterator.SIZED | Spliterator.SUBSIZED);
        final List<String> elements = new ArrayList<>();
        list.forEachRemaining(elements::add);
        assertThat(elements).containsExactly("3", "1", "2");
        assertThat(strings(new HashSet<>(List.of(3, 1, 2))).spliterator().hasCharacteristics(Spliterator.ORDERED))
                .isFalse();
        final Spliterator<String> linked = strings(new LinkedHashSet<>(List.of(3, 1, 2))).spliterator();
        assertThat(linked.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(linked.hasCharacteristics(Spliterator.DISTINCT)).isFalse();
    }

    @Test
    @DisplayName("a mapped iterator's remove removes the element from the underlying collection")
    public void mappedIteratorRemoves() {
        final List<Integer> integers = new ArrayList<>(List.of(1, 2, 3));
        final Iterator<String> i = Views.mappedIterator(integers.iterator(), String::valueOf);
        assertThat(i.next()).isEqualTo("1");
        assertThat(i.next()).isEqualTo("2");
        i.remove();
        assertThat(integers).containsExactly(1, 3);
        assertThatThrownBy(i::remove).isInstanceOf(IllegalStateException.class);
    }
}
