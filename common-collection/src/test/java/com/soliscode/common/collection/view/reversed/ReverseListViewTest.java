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
