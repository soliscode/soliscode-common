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
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.set.IdentitySet;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests [IteratorOps]' contains checks, which leave the elements in place, and its searches, which look past the
/// first element (#6). Each search is also run through [CollectionOps] on an iterable that is not a collection,
/// which hands it to [IteratorOps], and `findLast` on a list, which searches the reversed list with `findFirst`.
class IteratorOpsTest {

    private static final Predicate<Integer> EVEN = n -> n % 2 == 0;

    private static List<Integer> list(final Integer... elements) {
        return new ArrayList<>(List.of(elements));
    }

    /// An iterable over the list that is not a [java.util.Collection], so [CollectionOps] uses [IteratorOps].
    private static Iterable<Integer> plain(final List<Integer> list) {
        return list::iterator;
    }

    @Test
    @DisplayName("containsAll finds the elements and leaves the iterable unchanged")
    void containsAllLeavesTheIterableUnchanged() {
        List<Integer> l = list(1, 2, 3, 4);
        assertThat(IteratorOps.containsAll(l.iterator(), List.of(2, 4))).isTrue();
        assertThat(l).containsExactly(1, 2, 3, 4);
        assertThat(IteratorOps.containsAll(l.iterator(), List.of(2, 5))).isFalse();
        assertThat(l).containsExactly(1, 2, 3, 4);
        assertThat(CollectionOps.containsAll(plain(l), List.of(1, 3))).isTrue();
        assertThat(l).containsExactly(1, 2, 3, 4);
    }

    @Test
    @DisplayName("containsAllByIdentity compares by identity and leaves the iterable unchanged")
    void containsAllByIdentityLeavesTheIterableUnchanged() {
        StringBuilder a = new StringBuilder("a");
        StringBuilder b = new StringBuilder("b");
        StringBuilder c = new StringBuilder("c");
        List<StringBuilder> l = new ArrayList<>(List.of(a, b, c));
        assertThat(IteratorOps.containsAllByIdentity(l.iterator(), List.of(a, c))).isTrue();
        assertThat(l).containsExactly(a, b, c);
        assertThat(IteratorOps.containsAllByIdentity(l.iterator(), List.of(a, new StringBuilder("b")))).isFalse();
        assertThat(l).containsExactly(a, b, c);
    }

    @Test
    @DisplayName("getLast returns the last of several elements, and null when there are none")
    void getLastReturnsTheLastOfSeveralElements() {
        assertThat(IteratorOps.getLast(list(1, 2, 3).iterator())).isEqualTo(3);
        assertThat(IteratorOps.getLast(list(7).iterator())).isEqualTo(7);
        assertThat(IteratorOps.getLast(list().iterator())).isNull();
        assertThat(CollectionOps.getLast(plain(list(1, 2, 3)))).isEqualTo(3);
    }

    @Test
    @DisplayName("findFirst returns the first element that satisfies the condition, wherever it is")
    void findFirstLooksPastTheFirstElement() {
        assertThat(IteratorOps.findFirst(list(1, 3, 4, 6).iterator(), EVEN)).isEqualTo(4);
        assertThat(IteratorOps.findFirst(list(1, 3, 5).iterator(), EVEN)).isNull();
        assertThat(CollectionOps.findFirst(plain(list(1, 3, 4, 6)), EVEN)).isEqualTo(4);
    }

    @Test
    @DisplayName("findLast returns the last element that satisfies the condition, wherever it is")
    void findLastLooksAtEveryElement() {
        assertThat(IteratorOps.findLast(list(2, 3, 4, 5).iterator(), EVEN)).isEqualTo(4);
        assertThat(IteratorOps.findLast(list(1, 3, 5).iterator(), EVEN)).isNull();
        assertThat(CollectionOps.findLast(plain(list(2, 3, 4, 5)), EVEN)).isEqualTo(4);
        assertThat(CollectionOps.findLast(list(2, 3, 4, 5), EVEN)).isEqualTo(4);
    }

    @Test
    @DisplayName("removeFirst(i, condition) removes only the first element that satisfies the condition")
    void removeFirstWithConditionLooksPastTheFirstElement() {
        List<Integer> l = list(1, 3, 4, 5, 6);
        assertThat(IteratorOps.removeFirst(l.iterator(), EVEN)).isEqualTo(4);
        assertThat(l).containsExactly(1, 3, 5, 6);

        List<Integer> odd = list(1, 3, 5);
        assertThat(IteratorOps.removeFirst(odd.iterator(), EVEN)).isNull();
        assertThat(odd).containsExactly(1, 3, 5);

        List<Integer> viaOps = list(1, 3, 4, 5, 6);
        assertThat(CollectionOps.removeFirst(plain(viaOps), EVEN)).isEqualTo(4);
        assertThat(viaOps).containsExactly(1, 3, 5, 6);
    }

    /// A value with value equality, so that equal and identical elements differ.
    private record Value(int n) { }

    @Test
    @DisplayName("removeAllByIdentity removes the elements that are the collection's, and not those equal to them")
    void removeAllByIdentityComparesByIdentity() {
        final Value a = new Value(1);
        final Value b = new Value(2);
        final Value equalToA = new Value(1);
        final List<Value> l = new ArrayList<>(List.of(a, b, equalToA));
        assertThat(IteratorOps.removeAllByIdentity(l.iterator(), List.of(new Value(2)))).isFalse();
        assertThat(l).hasSize(3);
        assertThat(IteratorOps.removeAllByIdentity(l.iterator(), List.of(a))).isTrue();
        assertThat(l).hasSize(2);
        assertThat(l.get(0)).isSameAs(b);
        assertThat(l.get(1)).isSameAs(equalToA);
        assertThat(IteratorOps.removeAllByIdentity(l.iterator(), new IdentitySet<>(List.of(b)))).isTrue();
        assertThat(l).hasSize(1);
        assertThat(l.get(0)).isSameAs(equalToA);
    }
}
