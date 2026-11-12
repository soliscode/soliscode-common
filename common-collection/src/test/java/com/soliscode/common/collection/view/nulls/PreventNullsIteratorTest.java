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

package com.soliscode.common.collection.view.nulls;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests that [PreventNullsIterator] skips nulls in `hasNext` and `next`, not only in `forEachRemaining` (#8).
@DisplayName("PreventNullsIterator")
public class PreventNullsIteratorTest {

    @Test
    @DisplayName("hasNext and next skip nulls")
    public void hasNextAndNextSkipNulls() {
        final Iterator<Integer> i = new PreventNullsIterator<>(Arrays.asList(null, 1, null, null, 2, null).iterator());
        assertThat(i.hasNext()).isTrue();
        assertThat(i.next()).isEqualTo(1);
        assertThat(i.next()).isEqualTo(2);
        assertThat(i.hasNext()).isFalse();
        assertThatThrownBy(i::next).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("an iterator over nulls alone has no next element")
    public void onlyNulls() {
        assertThat(new PreventNullsIterator<>(Arrays.asList(null, null).iterator()).hasNext()).isFalse();
    }

    @Test
    @DisplayName("remove after hasNext has looked past the element refuses, and removes nothing")
    public void removeAfterHasNextRefuses() {
        final List<Integer> underlying = new ArrayList<>(Arrays.asList(1, null));
        final Iterator<Integer> i = new PreventNullsIterator<>(underlying.iterator());
        assertThat(i.next()).isEqualTo(1);
        assertThat(i.hasNext()).isFalse();
        assertThatThrownBy(i::remove).isInstanceOf(IllegalStateException.class);
        assertThat(underlying).containsExactly(1, null);
    }

    @Test
    @DisplayName("forEachRemaining skips nulls, and remove after next removes that element")
    public void forEachRemainingAndRemove() {
        final List<Integer> underlying = new ArrayList<>(Arrays.asList(null, 1, null, 2, 3));
        final Iterator<Integer> i = new PreventNullsIterator<>(underlying.iterator());
        assertThat(i.next()).isEqualTo(1);
        i.remove();
        final List<Integer> rest = new ArrayList<>();
        i.forEachRemaining(rest::add);
        assertThat(rest).containsExactly(2, 3);
        assertThat(underlying).containsExactly(null, null, 2, 3);
    }
}
