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
package com.soliscode.common.collection.set;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests what [IdentitySet]'s `add` and `remove` return (#35), and that they compare by identity: a copy equal to an
/// element is a different element. `removeAll`, as `Set`'s says, asks the collection's `contains`.
@DisplayName("IdentitySet's add and remove")
public class IdentitySetTest {

    /// A string equal to `"a"` but not the same instance.
    private static String copyOfA() {
        return new String("a");
    }

    @Test
    @DisplayName("add returns true for an absent element and false for one already present")
    public void addReportsWhetherTheSetChanged() {
        final Set<String> set = new IdentitySet<>();
        final String a = "a";
        assertThat(set.add(a)).isTrue();
        assertThat(set.add(a)).isFalse();
        assertThat(set).hasSize(1);
    }

    @Test
    @DisplayName("add returns true for an element equal to one present but not the same instance")
    public void addOfAnEqualCopyAddsIt() {
        final Set<String> set = new IdentitySet<>();
        set.add("a");
        assertThat(set.add(copyOfA())).isTrue();
        assertThat(set).hasSize(2);
    }

    @Test
    @DisplayName("add of null returns true once and then false")
    public void addOfNull() {
        final Set<String> set = new IdentitySet<>();
        assertThat(set.add(null)).isTrue();
        assertThat(set.add(null)).isFalse();
        assertThat(set).hasSize(1);
    }

    @Test
    @DisplayName("remove returns true for a present element and false for an absent one")
    public void removeReportsWhetherTheSetChanged() {
        final Set<String> set = new IdentitySet<>(List.of("a"));
        assertThat(set.remove("b")).isFalse();
        assertThat(set.remove("a")).isTrue();
        assertThat(set.remove("a")).isFalse();
        assertThat(set).isEmpty();
    }

    @Test
    @DisplayName("remove returns false for an element equal to one present but not the same instance")
    public void removeOfAnEqualCopyRemovesNothing() {
        final Set<String> set = new IdentitySet<>(List.of("a"));
        assertThat(set.remove(copyOfA())).isFalse();
        assertThat(set).hasSize(1);
    }

    @Test
    @DisplayName("remove of null returns true when null is present and false when it is not")
    public void removeOfNull() {
        final Set<String> set = new IdentitySet<>();
        assertThat(set.remove(null)).isFalse();
        set.add(null);
        assertThat(set.remove(null)).isTrue();
        assertThat(set).isEmpty();
    }

    @Test
    @DisplayName("removeAll removes the elements the collection contains, by its equals, whatever the sizes")
    public void removeAllAsksTheCollection() {
        final String a = copyOfA();
        final Set<String> larger = new IdentitySet<>(List.of(a, "x"));
        assertThat(larger.removeAll(List.of(copyOfA()))).isTrue();
        assertThat(larger).containsExactly("x");

        final Set<String> smaller = new IdentitySet<>(List.of(a));
        assertThat(smaller.removeAll(List.of(copyOfA(), "b"))).isTrue();
        assertThat(smaller).isEmpty();
    }

    @Test
    @DisplayName("addAll, removeAll and retainAll report whether the set changed")
    public void bulkOperationsReportWhetherTheSetChanged() {
        final Set<String> set = new IdentitySet<>();
        assertThat(set.addAll(List.of("a", "b"))).isTrue();
        assertThat(set.addAll(List.of("a", "b"))).isFalse();
        assertThat(set.removeAll(List.of("c"))).isFalse();
        assertThat(set.retainAll(List.of("a", "b"))).isFalse();
        assertThat(set.retainAll(List.of("a"))).isTrue();
        assertThat(set).containsExactly("a");
    }
}
