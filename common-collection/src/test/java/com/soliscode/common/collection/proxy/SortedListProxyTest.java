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

package com.soliscode.common.collection.proxy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.list.SortedList;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests [SortedListProxy]'s neighbour methods: each returns what the wrapped list's method of the same name
/// returns (#24).
@DisplayName("SortedListProxy")
public class SortedListProxyTest {

    /// The elements probed: each element of the lists below, each gap between them, and one before and after.
    private static final int[] PROBES = {5, 10, 15, 20, 25, 30, 35};

    /// A sorted list of the elements.
    private static SortedList<Integer> sorted(final int... elements) {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (final int i : elements) {
            list.add(i);
        }
        return list;
    }

    @Test
    @DisplayName("floor gives the element itself if present, else the greatest element below it")
    public void floor() {
        final SortedListProxy<Integer> proxy = new SortedListProxy<>(sorted(10, 20, 30));
        assertThat(proxy.floor(20)).as("present").isEqualTo(20);
        assertThat(proxy.floor(10)).as("present, the first").isEqualTo(10);
        assertThat(proxy.floor(25)).as("absent").isEqualTo(20);
        assertThat(proxy.floor(5)).as("absent, before the first").isNull();
    }

    @Test
    @DisplayName("each neighbour method returns what the wrapped list returns")
    public void neighboursMatchTheWrappedList() {
        assertNeighboursMatch(sorted(10, 20, 30));
        assertNeighboursMatch(sorted(10, 20, 20, 20, 30));
        assertNeighboursMatch(sorted());
    }

    /// Asserts that a proxy of `list` answers each neighbour method as `list` does, for each of [#PROBES].
    private static void assertNeighboursMatch(final SortedList<Integer> list) {
        final SortedListProxy<Integer> proxy = new SortedListProxy<>(list);
        for (final int e : PROBES) {
            assertThat(proxy.lower(e)).as("%s.lower(%d)", list, e).isEqualTo(list.lower(e));
            assertThat(proxy.floor(e)).as("%s.floor(%d)", list, e).isEqualTo(list.floor(e));
            assertThat(proxy.ceiling(e)).as("%s.ceiling(%d)", list, e).isEqualTo(list.ceiling(e));
            assertThat(proxy.higher(e)).as("%s.higher(%d)", list, e).isEqualTo(list.higher(e));
            assertThat(proxy.lowerIndex(e)).as("%s.lowerIndex(%d)", list, e).isEqualTo(list.lowerIndex(e));
            assertThat(proxy.floorIndex(e)).as("%s.floorIndex(%d)", list, e).isEqualTo(list.floorIndex(e));
            assertThat(proxy.ceilingIndex(e)).as("%s.ceilingIndex(%d)", list, e).isEqualTo(list.ceilingIndex(e));
            assertThat(proxy.higherIndex(e)).as("%s.higherIndex(%d)", list, e).isEqualTo(list.higherIndex(e));
        }
    }
}
