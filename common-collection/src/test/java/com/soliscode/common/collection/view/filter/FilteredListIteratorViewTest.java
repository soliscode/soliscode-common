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
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests [FilteredListIteratorView] (#8) against `ArrayList`'s list iterator over the same elements, since
/// soliscode-test 0.1.2 has no `ListIterator` contract. The view hides the negative integers and accepts `null`,
/// so a `null` element is one the iterator must return.
@DisplayName("FilteredListIteratorView")
public class FilteredListIteratorViewTest {

    /// Accepts `null` and the non-negative integers.
    private static final Predicate<Integer> VISIBLE = e -> e == null || e >= 0;

    /// The number of random operations in each run.
    private static final int OPERATIONS = 400;

    /// What one call of an operation gave: its result, or the class of what it threw.
    private static String outcome(final ListIterator<Integer> i, final Function<ListIterator<Integer>, ?> op) {
        try {
            return "= " + op.apply(i);
        } catch (final RuntimeException e) {
            return "! " + e.getClass().getSimpleName();
        }
    }

    /// The hidden (negative) elements of a list, in order.
    private static List<Integer> hidden(final List<Integer> list) {
        return list.stream().filter(e -> e != null && e < 0).toList();
    }

    @ParameterizedTest(name = "seed {0}")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12})
    @DisplayName("random sequences of operations give what ArrayList's list iterator gives")
    public void matchesArrayListIterator(final int seed) {
        final Random random = new Random(seed);
        final List<Integer> underlying = new ArrayList<>();
        final List<Integer> expected = new ArrayList<>();
        for (int n = 0; n < 6 + random.nextInt(6); n++) {
            for (int h = random.nextInt(3); h > 0; h--) {
                underlying.add(-1 - random.nextInt(100));
            }
            final Integer e = random.nextInt(8) == 0 ? null : random.nextInt(100);
            underlying.add(e);
            expected.add(e);
        }
        if (random.nextBoolean()) {
            underlying.add(-1000);
        }
        final List<Integer> hiddenBefore = hidden(underlying);
        final int start = random.nextInt(expected.size() + 1);
        final ListIterator<Integer> actual = new FilteredListView<>(underlying, VISIBLE).listIterator(start);
        final ListIterator<Integer> model = expected.listIterator(start);

        for (int step = 0; step < OPERATIONS; step++) {
            final Integer value = random.nextInt(8) == 0 ? null : 100 + random.nextInt(100);
            final Function<ListIterator<Integer>, ?> op = switch (random.nextInt(9)) {
                case 0 -> ListIterator::hasNext;
                case 1 -> ListIterator::hasPrevious;
                case 2, 3 -> ListIterator::next;
                case 4, 5 -> ListIterator::previous;
                case 6 -> random.nextBoolean() ? ListIterator::nextIndex : ListIterator::previousIndex;
                case 7 -> i -> {
                    i.remove();
                    return "removed";
                };
                default -> random.nextBoolean()
                        ? i -> {
                            i.set(value);
                            return "set " + value;
                        }
                        : i -> {
                            i.add(value);
                            return "added " + value;
                        };
            };
            final String want = outcome(model, op);
            final String got = outcome(actual, op);
            assertThat(got).as("step %d", step).isEqualTo(want);
            assertThat(underlying.stream().filter(VISIBLE).toList()).as("step %d", step).isEqualTo(expected);
            assertThat(hidden(underlying)).as("hidden elements, step %d", step).isEqualTo(hiddenBefore);
        }
    }

    @Test
    @DisplayName("set and add refuse an element the filter refuses")
    public void setAndAddRefuseFilteredOutElements() {
        final List<Integer> underlying = new ArrayList<>(Arrays.asList(-1, 10, 20));
        final ListIterator<Integer> i = new FilteredListView<>(underlying, VISIBLE).listIterator();
        i.next();
        assertThatThrownBy(() -> i.set(-5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> i.add(-5)).isInstanceOf(IllegalArgumentException.class);
        assertThat(underlying).containsExactly(-1, 10, 20);
    }

    @Test
    @DisplayName("an iterator made on an underlying iterator part-way starts there, with the index in the view")
    public void constructorStartsWhereUnderlyingIteratorIs() {
        final List<Integer> underlying = Arrays.asList(-1, 10, -2, 20, 30);
        final ListIterator<Integer> i = new FilteredListIteratorView<>(underlying.listIterator(3), VISIBLE);
        assertThat(i.nextIndex()).isEqualTo(1);
        assertThat(i.next()).isEqualTo(20);
        assertThat(i.previous()).isEqualTo(20);
        assertThat(i.previous()).isEqualTo(10);
        assertThat(i.hasPrevious()).isFalse();
        assertThat(Objects.requireNonNull(i.next())).isEqualTo(10);
    }
}
