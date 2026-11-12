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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.Spliterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests [FilteredIteratorView], [FilteredIterableView.forEach] and [FilteredCollectionView]'s `addAll` and
/// `toArray(T[])` (#8).
@DisplayName("FilteredIteratorView")
public class FilteredIteratorViewTest {

    @Test
    @DisplayName("next steps over refused elements when hasNext has not been called")
    public void nextWithoutHasNext() {
        final Iterator<Integer> i = new FilteredIteratorView<>(List.of(-1, 10, -2, -3, 20).iterator(), e -> e > 0);
        assertThat(i.next()).isEqualTo(10);
        assertThat(i.next()).isEqualTo(20);
        assertThatThrownBy(i::next).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("a null the filter accepts is returned like any other element")
    public void acceptedNullsAreReturned() {
        final Iterator<Integer> i = new FilteredIteratorView<>(Arrays.asList(null, -1, null, 10).iterator(),
                e -> e == null || e > 0);
        assertThat(i.hasNext()).isTrue();
        assertThat(i.next()).isNull();
        assertThat(i.hasNext()).isTrue();
        assertThat(i.next()).isNull();
        assertThat(i.next()).isEqualTo(10);
        assertThat(i.hasNext()).isFalse();
    }

    @Test
    @DisplayName("remove after next removes the element next returned")
    public void removeAfterNext() {
        final List<Integer> underlying = new ArrayList<>(List.of(-1, 10, -2, 20));
        final Iterator<Integer> i = new FilteredIteratorView<>(underlying.iterator(), e -> e > 0);
        assertThat(i.next()).isEqualTo(10);
        i.remove();
        assertThat(underlying).containsExactly(-1, -2, 20);
    }

    @Test
    @DisplayName("remove after a hasNext that found nothing refuses, and removes no hidden element")
    public void removeAfterFruitlessLookAhead() {
        final List<Integer> underlying = new ArrayList<>(List.of(10, -1));
        final Iterator<Integer> i = new FilteredIteratorView<>(underlying.iterator(), e -> e > 0);
        assertThat(i.next()).isEqualTo(10);
        assertThat(i.hasNext()).isFalse();
        assertThatThrownBy(i::remove).isInstanceOf(IllegalStateException.class);
        assertThat(underlying).containsExactly(10, -1);
    }

    @Test
    @DisplayName("addAll on a filtered collection refuses the whole collection if one element fails the filter")
    public void addAllRefusesAsAWhole() {
        final Set<Integer> underlying = new LinkedHashSet<>(List.of(-1, 10));
        final Set<Integer> view = new FilteredSetView<>(underlying, e -> e > 0);
        assertThatThrownBy(() -> view.addAll(List.of(20, -2))).isInstanceOf(IllegalArgumentException.class);
        assertThat(underlying).containsExactly(-1, 10);
        assertThat(view.addAll(List.of(20, 30))).isTrue();
        assertThat(underlying).containsExactly(-1, 10, 20, 30);
        assertThat(view.toArray(new Integer[3])).containsExactly(10, 20, 30);
    }

    @Test
    @DisplayName("a filtered collection whose first element is an accepted null is not empty")
    public void isEmptyWithLeadingNull() {
        final FilteredCollectionView<Integer> view =
                new FilteredCollectionView<>(Arrays.asList(null, -1), e -> e == null || e > 0);
        assertThat(view.isEmpty()).isFalse();
        assertThat(new FilteredCollectionView<>(Arrays.asList(-1, -2), e -> e == null || e > 0).isEmpty()).isTrue();
    }

    @Test
    @DisplayName("a filtered spliterator skips refused elements, stops at the end, splits filtered, is not sized")
    public void spliteratorFilters() {
        final List<Integer> source = new ArrayList<>();
        for (int i = -50; i < 50; i++) {
            source.add(i);
        }
        final Spliterator<Integer> s = new FilteredSpliteratorView<>(source.spliterator(), e -> e % 10 == 0);
        assertThat(s.hasCharacteristics(Spliterator.SIZED)).isFalse();
        assertThat(s.hasCharacteristics(Spliterator.ORDERED)).isTrue();
        final Spliterator<Integer> prefix = s.trySplit();
        assertThat(prefix).isNotNull();
        final List<Integer> seen = new ArrayList<>();
        while (prefix.tryAdvance(seen::add)) {
            // Each call returns one accepted element.
        }
        while (s.tryAdvance(seen::add)) {
            // Each call returns one accepted element.
        }
        assertThat(seen).containsExactly(-50, -40, -30, -20, -10, 0, 10, 20, 30, 40);
        assertThat(s.tryAdvance(seen::add)).isFalse();
    }

    @Test
    @DisplayName("forEach runs the action on each element the filter accepts")
    public void forEachRunsTheAction() {
        final List<Integer> seen = new ArrayList<>();
        new FilteredIterableView<>(List.of(-1, 10, -2, 20), e -> e > 0).forEach(seen::add);
        assertThat(seen).containsExactly(10, 20);
    }
}
