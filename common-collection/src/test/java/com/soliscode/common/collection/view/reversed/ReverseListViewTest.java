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

package com.soliscode.common.collection.view.reversed;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/// A reverse view's `equals` and `toString` are `List`'s and `AbstractCollection`'s, over the elements in the
/// view's order.
@DisplayName("ReverseListView equality and string form")
public class ReverseListViewTest {

    @Test
    @DisplayName("A reverse view equals itself and any list of its elements in its order, and no other object")
    public void equalsListsInItsOrder() {
        final ReverseListView<String> view = new ReverseListView<>(new ArrayList<>(List.of("a", "b", "c")));

        assertThat(view.equals(view)).isTrue();
        assertThat(view).isEqualTo(List.of("c", "b", "a"));
        assertThat(view).isNotEqualTo(List.of("a", "b", "c"));
        assertThat(view).isNotEqualTo(List.of("c", "b"));
        assertThat(view).isNotEqualTo(List.of("c", "b", "a", "z"));
        assertThat(view.equals((Object) "cba")).isFalse();
    }

    @Test
    @DisplayName("toArray into a larger array reverses only the elements, and leaves the null after them and the rest")
    public void toArrayIntoLargerArray() {
        final ReverseListView<Integer> view = new ReverseListView<>(new ArrayList<>(List.of(10, 20, 30)));
        final Integer[] larger = {-1, -1, -1, -1, -1};

        assertThat(view.toArray(larger)).isSameAs(larger).containsExactly(30, 20, 10, null, -1);
        assertThat(view.toArray(new Integer[0])).containsExactly(30, 20, 10);
        assertThat(view.toArray(new Integer[3])).containsExactly(30, 20, 10);
    }

    @Test
    @DisplayName("toArray into an array reverses one snapshot of the list, though the list grows as it is copied")
    public void toArrayReversesOneSnapshot() {
        final List<Integer> growing = new ArrayList<>(List.of(10, 20, 30)) {
            @Override
            public Object[] toArray() {
                final Object[] snapshot = super.toArray();
                add(40);
                return snapshot;
            }

            @Override
            public <T> T[] toArray(final T[] a) {
                final T[] snapshot = super.toArray(a);
                add(40);
                return snapshot;
            }
        };
        final ReverseListView<Integer> view = new ReverseListView<>(growing);

        final Integer[] larger = {-1, -1, -1, -1, -1};

        assertThat(view.toArray(larger)).isSameAs(larger).containsExactly(30, 20, 10, null, -1);
    }

    @Test
    @DisplayName("A reverse view's list iterator gives each position's indices in the view's order")
    public void listIteratorIndicesInItsOrder() {
        final ReverseListView<Integer> view = new ReverseListView<>(new ArrayList<>(List.of(10, 20, 30)));

        for (int start = 0; start <= view.size(); start++) {
            final ListIterator<Integer> it = view.listIterator(start);
            for (int position = start; ; position++) {
                assertThat(it.nextIndex()).as("nextIndex at %d", position).isEqualTo(position);
                assertThat(it.previousIndex()).as("previousIndex at %d", position).isEqualTo(position - 1);
                if (!it.hasNext()) {
                    break;
                }
                it.next();
            }
        }
        final ListIterator<Integer> it = view.listIterator();
        assertThat(it.previousIndex()).isEqualTo(-1);
        assertThat(it.next()).isEqualTo(30);
        assertThat(it.previousIndex()).isZero();
        assertThat(it.previous()).isEqualTo(30);
        assertThat(it.previousIndex()).isEqualTo(-1);
    }

    @Test
    @DisplayName("A reverse view's string lists its elements in its order, and names itself where it is an element")
    public void toStringInItsOrder() {
        final List<Object> list = new ArrayList<>();
        final ReverseListView<Object> view = new ReverseListView<>(list);
        assertThat(view.toString()).isEqualTo("[]");
        list.add("a");
        list.add("b");
        assertThat(view.toString()).isEqualTo("[b, a]");
        list.add(view);
        assertThat(view.toString()).isEqualTo("[(this Collection), b, a]");
    }
}
