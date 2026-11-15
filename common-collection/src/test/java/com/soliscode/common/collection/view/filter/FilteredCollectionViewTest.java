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
package com.soliscode.common.collection.view.filter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.TreeSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests the characteristics and order of [FilteredCollectionView]'s spliterator (#33): `ORDERED` when the
/// underlying collection's spliterator is, no other characteristic of it, and `SIZED` when first used; and that the
/// subclasses still report what they did.
@DisplayName("FilteredCollectionView's spliterator")
public class FilteredCollectionViewTest {

    /// The elements, in an order that is neither sorted nor reverse sorted; the views hide the negative ones.
    private static final List<Integer> ELEMENTS = List.of(30, -1, 10, -2, 20);

    /// A filtered collection view of the collection, holding the positive elements.
    private static Collection<Integer> positive(final Collection<Integer> collection) {
        return new FilteredCollectionView<>(collection, e -> e > 0);
    }

    /// The elements the spliterator gives, through `forEachRemaining`.
    private static List<Integer> remaining(final Spliterator<Integer> s) {
        final List<Integer> elements = new ArrayList<>();
        s.forEachRemaining(elements::add);
        return elements;
    }

    /// A list whose spliterator reports no characteristic but `SIZED` and `SUBSIZED`, as `Collection`'s
    /// default does.
    private static final class UnorderedList extends ArrayList<Integer> {
        private static final long serialVersionUID = 1L;

        UnorderedList(final Collection<Integer> elements) {
            super(elements);
        }

        @Override
        public Spliterator<Integer> spliterator() {
            return Spliterators.spliterator(this, 0);
        }
    }

    @Test
    @DisplayName("over an unmodifiable view of a list it is ORDERED, and gives the elements in the list's order")
    public void orderedOverUnmodifiableList() {
        final Spliterator<Integer> s = positive(Collections.unmodifiableCollection(new ArrayList<>(ELEMENTS)))
                .spliterator();
        assertThat(s.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(remaining(s)).containsExactly(30, 10, 20);
    }

    @Test
    @DisplayName("over an ArrayDeque it is exactly ORDERED, SIZED and SUBSIZED, and gives the deque's order")
    public void exactlyOrderedAndSizedOverArrayDeque() {
        final Spliterator<Integer> s = positive(new ArrayDeque<>(ELEMENTS)).spliterator();
        assertThat(s.characteristics()).isEqualTo(Spliterator.ORDERED | Spliterator.SIZED | Spliterator.SUBSIZED);
        assertThat(remaining(s)).containsExactly(30, 10, 20);
    }

    @Test
    @DisplayName("over an ArrayDeque a split's prefix and then the rest give the elements in the deque's order")
    public void splitKeepsOrder() {
        final Spliterator<Integer> rest = positive(new ArrayDeque<>(ELEMENTS)).spliterator();
        final Spliterator<Integer> prefix = rest.trySplit();
        assertThat(prefix).isNotNull();
        assertThat(prefix.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        final List<Integer> elements = new ArrayList<>(remaining(prefix));
        elements.addAll(remaining(rest));
        assertThat(elements).containsExactly(30, 10, 20);
    }

    @Test
    @DisplayName("over a HashSet given as a collection it is not ORDERED")
    public void notOrderedOverHashSet() {
        final Spliterator<Integer> s = positive(new HashSet<>(ELEMENTS)).spliterator();
        assertThat(s.hasCharacteristics(Spliterator.ORDERED)).isFalse();
        assertThat(remaining(s)).containsExactlyInAnyOrder(30, 10, 20);
    }

    @Test
    @DisplayName("over a sorted collection that is not a Set it is ORDERED, not SORTED or DISTINCT")
    public void orderedNotSortedOrDistinctOverSortedCollection() {
        final Collection<Integer> sorted = Collections.unmodifiableCollection(new TreeSet<>(ELEMENTS));
        assertThat(sorted.spliterator().hasCharacteristics(Spliterator.SORTED | Spliterator.DISTINCT)).isTrue();
        final Spliterator<Integer> s = positive(sorted).spliterator();
        assertThat(s.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(s.hasCharacteristics(Spliterator.SORTED)).isFalse();
        assertThat(s.hasCharacteristics(Spliterator.DISTINCT)).isFalse();
        assertThatThrownBy(s::getComparator).isInstanceOf(IllegalStateException.class);
        assertThat(remaining(s)).containsExactly(10, 20, 30);
    }

    @Test
    @DisplayName("its size is read when it is first used, not when it is made")
    public void sizeIsLateBinding() {
        final ArrayDeque<Integer> deque = new ArrayDeque<>(ELEMENTS);
        final Spliterator<Integer> s = positive(deque).spliterator();
        deque.add(40);
        deque.add(-3);
        assertThat(s.getExactSizeIfKnown()).isEqualTo(4);
        assertThat(remaining(s)).containsExactly(30, 10, 20, 40);
    }

    @Test
    @DisplayName("a filtered list and a filtered sequenced collection are ORDERED over an unordered spliterator")
    public void listAndSequencedViewsStillOrdered() {
        final Spliterator<Integer> list = new FilteredListView<>(new UnorderedList(ELEMENTS), e -> e > 0)
                .spliterator();
        assertThat(list.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(remaining(list)).containsExactly(30, 10, 20);
        final Spliterator<Integer> sequenced =
                new FilteredSequencedCollectionView<>(new UnorderedList(ELEMENTS), e -> e > 0).spliterator();
        assertThat(sequenced.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        assertThat(remaining(sequenced)).containsExactly(30, 10, 20);
    }

    @Test
    @DisplayName("a filtered set is DISTINCT, and ORDERED only over an ordered set")
    public void setViewStillDistinct() {
        final Spliterator<Integer> hashed = new FilteredSetView<>(new HashSet<>(ELEMENTS), e -> e > 0).spliterator();
        assertThat(hashed.hasCharacteristics(Spliterator.DISTINCT)).isTrue();
        assertThat(hashed.hasCharacteristics(Spliterator.ORDERED)).isFalse();
        final Spliterator<Integer> linked =
                new FilteredSetView<>(new LinkedHashSet<>(ELEMENTS), e -> e > 0).spliterator();
        assertThat(linked.hasCharacteristics(Spliterator.DISTINCT | Spliterator.ORDERED)).isTrue();
    }
}
