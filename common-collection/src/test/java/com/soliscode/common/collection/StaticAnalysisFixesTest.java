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

package com.soliscode.common.collection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.map.TypedKey;
import com.soliscode.common.collection.map.TypedNavigableMap;
import com.soliscode.common.collection.map.TypedTreeMap;
import com.soliscode.common.collection.series.AbstractListSeries;
import com.soliscode.common.collection.series.Series;
import com.soliscode.common.collection.view.Views;
import com.soliscode.common.collection.view.adapter.CollectonAsSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/// The behaviour that changed when ErrorProne and NullAway first checked this module (#5). Each test failed before
/// the change.
@DisplayName("Fixes from the first ErrorProne and NullAway checks (#5)")
public class StaticAnalysisFixesTest {

    /// `Series.get`'s Javadoc says it returns `null` when the series has no point at or before the key; it threw
    /// `NullPointerException`. The series here reports that no point is at or before any key, so that the test does
    /// not depend on the floor search, which gives wrong indexes until #12 is fixed. The key is boxed so that
    /// `get(K)` is called, not `List.get(int)`.
    @Test
    @DisplayName("Series.get returns null when no point is at or before the key")
    public void seriesGetReturnsNullWithoutAFloorPoint() {
        final Series<Integer, Double> series = new AbstractListSeries<Integer, Double>(new SortedArrayList<>()) {
            @Override
            public int floorKeyIndex(final Integer key) {
                return -1;
            }
        };

        assertThat(series.get(Integer.valueOf(3))).isNull();
    }

    /// `PreventNullsList.listIterator()` returned `null`, which `java.util.List` does not allow.
    @Test
    @DisplayName("PreventNullsList's list iterator visits every element")
    public void preventNullsListIteratorVisitsEveryElement() {
        final List<Integer> list = Views.preventNullsList(new ArrayList<>(List.of(1, 2, 3)));

        final ListIterator<Integer> i = list.listIterator(1);
        assertThat(i.next()).isEqualTo(2);
        assertThat(i.next()).isEqualTo(3);
        assertThat(i.hasNext()).isFalse();
        assertThat(i.previous()).isEqualTo(3);
    }

    /// The list iterator refuses `null`, as the list does.
    @Test
    @DisplayName("PreventNullsList's list iterator refuses null")
    public void preventNullsListIteratorRefusesNull() {
        final List<Integer> list = Views.preventNullsList(new ArrayList<>(List.of(1, 2, 3)));

        final ListIterator<Integer> i = list.listIterator();
        i.next();
        assertThatNullPointerException().isThrownBy(() -> i.set(null));
        assertThatNullPointerException().isThrownBy(() -> i.add(null));
        assertThat(list).containsExactly(1, 2, 3);
    }

    /// `replaceAll` runs through the list iterator, so it threw `NullPointerException` while that was `null`.
    @Test
    @DisplayName("PreventNullsList.replaceAll replaces every element")
    public void preventNullsListReplaceAll() {
        final List<Integer> backing = new ArrayList<>(List.of(1, 2, 3));
        final List<Integer> list = Views.preventNullsList(backing);

        list.replaceAll(e -> e * 10);

        assertThat(backing).containsExactly(10, 20, 30);
    }

    /// `TypedNavigableMap.descendingMap()` returned `null`, which `java.util.NavigableMap` does not allow.
    @Test
    @DisplayName("TypedTreeMap.descendingMap orders the keys in reverse")
    public void typedTreeMapDescendingMap() {
        final TypedTreeMap<String> map = new TypedTreeMap<>(String::compareTo);
        final TypedKey<String, Integer> a = TypedKey.of("a", Integer.class);
        final TypedKey<String, Integer> b = TypedKey.of("b", Integer.class);
        final TypedKey<String, Integer> c = TypedKey.of("c", Integer.class);
        map.put(b, 2);
        map.put(a, 1);
        map.put(c, 3);

        final TypedNavigableMap<String> descending = map.descendingMap();

        assertThat(descending.firstKey()).isEqualTo(c);
        assertThat(descending.lastKey()).isEqualTo(a);
        assertThat(descending.get(b)).isEqualTo(2);
    }

    /// `CollectonAsSet.removeAll` removed the argument collection as one element, instead of each of its elements.
    @Test
    @DisplayName("CollectonAsSet.removeAll removes each element of the argument")
    public void collectionAsSetRemoveAll() {
        final List<Integer> backing = new ArrayList<>(List.of(1, 2, 3, 4));
        final Set<Integer> set = new CollectonAsSet<>(backing);

        assertThat(set.removeAll(List.of(2, 4))).isTrue();

        assertThat(backing).containsExactly(1, 3);
    }

    /// `PreventNullsList` compared only with another view, so it never equalled a list with the same elements, which
    /// `java.util.List.equals` requires; it now has a list's `equals` and `hashCode`.
    @Test
    @DisplayName("PreventNullsList equals a list with the same elements, both ways")
    public void preventNullsListHasListEquality() {
        final List<Integer> list = Views.preventNullsList(new ArrayList<>(List.of(1, 2, 3)));

        assertThat(list).isEqualTo(List.of(1, 2, 3));
        assertThat(List.of(1, 2, 3)).isEqualTo(list);
        assertThat(list.hashCode()).isEqualTo(List.of(1, 2, 3).hashCode());
        assertThat(list).isNotEqualTo(List.of(1, 2));
    }

    /// A collection view equals only itself, as `Collections.unmodifiableCollection` does: the collection it views
    /// may have a list's or a set's equality, which a plain collection cannot keep symmetric.
    @Test
    @DisplayName("PreventNullsCollection equals only itself")
    public void preventNullsCollectionHasIdentityEquality() {
        final List<Integer> backing = new ArrayList<>(List.of(1, 2, 3));
        final Collection<Integer> view = Views.preventNullsCollection(backing);

        assertThat(view).isEqualTo(view);
        assertThat(view.equals(Views.preventNullsCollection(backing))).isFalse();
        assertThat(view.equals(backing)).isFalse();
    }
}
