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
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.set.IdentitySet;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests [CollectionOps]' identity check, which leaves an [IdentitySet] unchanged, `retainAll`, which says whether
/// the collection changed, and `useFastContains`, which copies a large JDK list to a hash set and leaves a small
/// one, and any collection whose `contains` may not be `equals` (#7); and `removeAllByIdentity` on an [IdentitySet],
/// which removes by identity (#35).
class CollectionOpsTest {

    @Test
    @DisplayName("containsByIdentity on an IdentitySet answers without removing the element")
    void containsByIdentityLeavesAnIdentitySetUnchanged() {
        StringBuilder a = new StringBuilder("a");
        StringBuilder b = new StringBuilder("b");
        IdentitySet<StringBuilder> set = new IdentitySet<>(List.of(a, b));

        assertThat(CollectionOps.containsByIdentity(set, a)).isTrue();
        assertThat(set).hasSize(2).contains(a, b);
        assertThat(CollectionOps.containsByIdentity(set, new StringBuilder("a"))).isFalse();
        assertThat(set).hasSize(2).contains(a, b);
    }

    @Test
    @DisplayName("retainAll on a collection returns true when it removed elements, and false when it did not")
    void retainAllReturnsWhetherTheCollectionChanged() {
        List<Integer> list = new ArrayList<>(List.of(1, 2, 3, 4));
        assertThat(CollectionOps.retainAll(list, List.of(2, 4))).isTrue();
        assertThat(list).containsExactly(2, 4);
        assertThat(CollectionOps.retainAll(list, List.of(2, 4, 6))).isFalse();
        assertThat(list).containsExactly(2, 4);
    }

    @Test
    @DisplayName("retainAll with more than 3 elements to keep, which it looks up in a copy, returns whether it changed")
    void retainAllWithACopiedArgumentReturnsWhetherItChanged() {
        List<Integer> list = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        assertThat(CollectionOps.retainAll(list, new ArrayList<>(List.of(2, 4, 6, 8)))).isTrue();
        assertThat(list).containsExactly(2, 4, 6);
        assertThat(CollectionOps.retainAll(list, new ArrayList<>(List.of(2, 4, 6, 8)))).isFalse();
        assertThat(list).containsExactly(2, 4, 6);
    }

    @Test
    @DisplayName("retainAll and removeAll look up elements by the argument's own contains, a sorted list's comparator")
    void retainAllAndRemoveAllUseTheArgumentsOwnContains() {
        SortedArrayList<String> upper = new SortedArrayList<>(List.of("A", "B", "C", "D"),
                String.CASE_INSENSITIVE_ORDER);
        List<String> lower = new ArrayList<>(List.of("a", "b", "c", "d"));
        assertThat(CollectionOps.retainAll(lower, upper)).isFalse();
        assertThat(lower).containsExactly("a", "b", "c", "d");
        assertThat(CollectionOps.removeAll(lower, upper)).isTrue();
        assertThat(lower).isEmpty();
    }

    @Test
    @DisplayName("removeAll with a sorted list of 3 elements looks them up by its comparator, not in a copy")
    void removeAllWithASmallSortedListUsesItsComparator() {
        SortedArrayList<String> upper = new SortedArrayList<>(List.of("A", "B", "C"), String.CASE_INSENSITIVE_ORDER);
        assertThat(CollectionOps.useFastContains(upper)).isSameAs(upper);
        List<String> lower = new ArrayList<>(List.of("a", "b", "z"));
        assertThat(CollectionOps.removeAll(lower, upper)).isTrue();
        assertThat(lower).containsExactly("z");
    }

    @Test
    @DisplayName("removeAll on a set gives the set's own removeAll answer, duplicates in the argument included")
    void removeAllOnASetGivesTheSetsOwnAnswer() {
        TreeSet<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        set.addAll(List.of("A", "B"));
        assertThat(CollectionOps.removeAll(set, List.of("a", "a", "a", "a"))).isFalse();
        assertThat(set).containsExactly("A", "B");
    }

    @Test
    @DisplayName("retainAll on an iterable that is not a collection returns whether it removed elements")
    void retainAllOnAPlainIterableReturnsWhetherItChanged() {
        List<Integer> list = new ArrayList<>(List.of(1, 2, 3, 4));
        Iterable<Integer> plain = list::iterator;
        assertThat(CollectionOps.retainAll(plain, List.of(1, 3))).isTrue();
        assertThat(list).containsExactly(1, 3);
        assertThat(CollectionOps.retainAll(plain, List.of(1, 3))).isFalse();
        assertThat(list).containsExactly(1, 3);
    }

    @Test
    @DisplayName("useFastContains copies a JDK list of more than 3 elements to a hash set with the same elements")
    void useFastContainsCopiesALargeCollection() {
        List<List<Integer>> large = List.of(List.of(1, 2, 3, 4, 5, 6, 7, 8), new ArrayList<>(List.of(1, 2, 3, 4)),
                new LinkedList<>(List.of(1, 2, 3, 4)), Arrays.asList(1, 2, 3, 4),
                List.of(1, 2, 3, 4).stream().toList());
        for (final List<Integer> l : large) {
            Collection<Integer> fast = CollectionOps.useFastContains(l);
            assertThat(fast).isInstanceOf(HashSet.class).containsExactlyInAnyOrderElementsOf(l);
        }
    }

    @Test
    @DisplayName("useFastContains returns a small collection, an empty one and a set as they are")
    void useFastContainsLeavesSmallCollectionsAndSets() {
        List<Integer> small = List.of(1, 2, 3);
        assertThat(CollectionOps.useFastContains(small)).isSameAs(small);
        List<Integer> empty = List.of();
        assertThat(CollectionOps.useFastContains(empty)).isSameAs(empty);
        Set<Integer> set = new TreeSet<>(List.of(1, 2, 3, 4, 5, 6, 7, 8));
        assertThat(CollectionOps.useFastContains(set)).isSameAs(set);
    }

    @Test
    @DisplayName("useFastContains returns a large collection whose contains may not be equals as it is")
    void useFastContainsLeavesCollectionsWithTheirOwnContains() {
        SortedArrayList<String> sorted = new SortedArrayList<>(List.of("A", "B", "C", "D"),
                String.CASE_INSENSITIVE_ORDER);
        assertThat(CollectionOps.useFastContains(sorted)).isSameAs(sorted);
        Map<String, String> identity = new IdentityHashMap<>();
        for (final String k : List.of("w", "x", "y", "z")) {
            identity.put(k, k);
        }
        Collection<String> values = identity.values();
        assertThat(CollectionOps.useFastContains(values)).isSameAs(values);
    }

    @Test
    @DisplayName("toArray of an iterable fills the array if it is large enough, else a new one, as Collection's does")
    void toArrayOfIterable() {
        final List<String> l = List.of("a", "b");
        final Iterable<String> plain = l::iterator;
        final String[] small = new String[1];
        assertThat(CollectionOps.toArray(plain, small)).isNotSameAs(small).containsExactly("a", "b");
        final String[] exact = new String[2];
        assertThat(CollectionOps.toArray(plain, exact)).isSameAs(exact).containsExactly("a", "b");
        final String[] large = {"x", "x", "x", "x"};
        assertThat(CollectionOps.toArray(plain, large)).isSameAs(large).containsExactly("a", "b", null, "x");
        assertThat(CollectionOps.toArray(l, new String[0])).containsExactly("a", "b");
    }

    @Test
    @DisplayName("removeAllByIdentity on an IdentitySet removes by identity, whether the set is larger or not")
    void removeAllByIdentityOnAnIdentitySetComparesByIdentity() {
        final String a = new String("a");
        final IdentitySet<String> larger = new IdentitySet<>(List.of(a, "b"));
        assertThat(CollectionOps.removeAllByIdentity(larger, List.of(new String("a")))).isFalse();
        assertThat(larger).hasSize(2);
        assertThat(CollectionOps.removeAllByIdentity(larger, List.of(a))).isTrue();
        assertThat(larger).containsExactly("b");

        final String c = new String("c");
        final IdentitySet<String> smaller = new IdentitySet<>(List.of(c));
        assertThat(CollectionOps.removeAllByIdentity(smaller, List.of(new String("c"), "d"))).isFalse();
        assertThat(smaller).hasSize(1);
        assertThat(CollectionOps.removeAllByIdentity(smaller, List.of(c, "d"))).isTrue();
        assertThat(smaller).isEmpty();
    }
}
