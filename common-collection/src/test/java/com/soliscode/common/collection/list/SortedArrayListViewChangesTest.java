/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.list;

import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests the views of a [SortedArrayList] after the list changes other than through them (#53). A view made by
/// element (`subList(E, E)`, `subList(E, boolean, E, boolean)`, `headList`, `tailList`) shows the list's elements
/// inside its bounds whatever the change; a view made by index (`subList(int, int)`), and anything made from one,
/// throws `ConcurrentModificationException`, as `ArrayList.subList`'s does; the same holds for a view of a view and
/// for the views of `descendingList()`. A change made through a view leaves it, and the views it was made from,
/// right.
@DisplayName("SortedArrayList views after the list changes")
public class SortedArrayListViewChangesTest {

    // Boxed, so that subList(E, E) is called, not subList(int, int).
    private static final Integer TEN = 10;
    private static final Integer TWENTY = 20;
    private static final Integer FORTY = 40;
    private static final Integer FIFTY = 50;

    private static SortedArrayList<Integer> fifty() {
        return new SortedArrayList<>(List.of(10, 20, 30, 40, 50));
    }

    /// The element views, each with the elements of the list it shows, in its order.
    static Stream<Arguments> elementViews() {
        return Stream.of(
                elementView("subList(20, 40)", l -> l.subList(TWENTY, FORTY), e -> e >= 20 && e < 40, false),
                elementView("subList(20, false, 40, true)", l -> l.subList(20, false, 40, true),
                        e -> e > 20 && e <= 40, false),
                elementView("headList(30)", l -> l.headList(30), e -> e < 30, false),
                elementView("headList(30, true)", l -> l.headList(30, true), e -> e <= 30, false),
                elementView("tailList(30)", l -> l.tailList(30), e -> e >= 30, false),
                elementView("tailList(30, false)", l -> l.tailList(30, false), e -> e > 30, false),
                elementView("subList(10, 50).subList(20, 40)", l -> l.subList(TEN, FIFTY).subList(TWENTY, FORTY),
                        e -> e >= 20 && e < 40, false),
                elementView("tailList(20).headList(40, true)", l -> l.tailList(20).headList(40, true),
                        e -> e >= 20 && e <= 40, false),
                elementView("descendingList().headList(30)", l -> l.descendingList().headList(30), e -> e > 30, true),
                elementView("descendingList().tailList(30)", l -> l.descendingList().tailList(30), e -> e <= 30, true),
                elementView("descendingList().subList(40, 20)", l -> l.descendingList().subList(FORTY, TWENTY),
                        e -> e <= 40 && e > 20, true),
                elementView("tailList(20).descendingList()", l -> l.tailList(20).descendingList(), e -> e >= 20, true));
    }

    private static Arguments elementView(final String name, final Function<SortedArrayList<Integer>,
            List<Integer>> view, final Predicate<Integer> inView, final boolean descending) {
        return Arguments.of(name, view, inView, descending);
    }

    /// The changes made to the list other than through a view.
    static Stream<Arguments> changes() {
        return Stream.of(
                change("add before", l -> l.add(5)),
                change("add inside", l -> l.add(25)),
                change("add an equal element", l -> l.add(30)),
                change("add after", l -> l.add(60)),
                change("add at a bound", l -> l.add(20)),
                change("remove an element", l -> l.remove(Integer.valueOf(30))),
                change("remove a bound", l -> l.remove(Integer.valueOf(20))),
                change("remove by index", l -> l.remove(0)),
                change("clear", SortedArrayList::clear),
                change("clear and refill", l -> {
                    l.clear();
                    l.addAll(List.of(15, 25, 35, 45));
                }),
                change("set that moves the element", l -> l.set(0, 33)));
    }

    private static Arguments change(final String name, final Consumer<SortedArrayList<Integer>> change) {
        return Arguments.of(name, change);
    }

    static Stream<Arguments> elementViewsAndChanges() {
        return elementViews().flatMap(v -> changes().map(c -> Arguments.of(
                v.get()[0] + " after " + c.get()[0], v.get()[1], v.get()[2], v.get()[3], c.get()[1])));
    }

    /// The index views, and the views made from them, each failing after a change to the list.
    static Stream<Arguments> indexViews() {
        return Stream.of(
                indexView("subList(1, 3)", l -> l.subList(1, 3)),
                indexView("subList(0, 5)", l -> l.subList(0, 5)),
                indexView("subList(1, 4).subList(1, 2)", l -> l.subList(1, 4).subList(1, 2)),
                indexView("subList(1, 4).headList(35)", l -> l.subList(1, 4).headList(35)),
                indexView("tailList(20).subList(0, 2)", l -> l.tailList(20).subList(0, 2)),
                indexView("descendingList().subList(1, 3)", l -> l.descendingList().subList(1, 3)),
                indexView("descendingList().subList(0, 4).tailList(30)",
                        l -> l.descendingList().subList(0, 4).tailList(30)));
    }

    private static Arguments indexView(final String name, final Function<SortedArrayList<Integer>,
            List<Integer>> view) {
        return Arguments.of(name, view);
    }

    static Stream<Arguments> indexViewsAndChanges() {
        return indexViews().flatMap(v -> changes().map(c -> Arguments.of(
                v.get()[0] + " after " + c.get()[0], v.get()[1], c.get()[1])));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("elementViewsAndChanges")
    @DisplayName("an element view shows the list's elements in its bounds after the list changes")
    public void elementViewFollowsTheList(final String name, final Function<SortedArrayList<Integer>,
            List<Integer>> view, final Predicate<Integer> inView, final boolean descending,
            final Consumer<SortedArrayList<Integer>> change) {
        final SortedArrayList<Integer> list = fifty();
        final List<Integer> v = view.apply(list);
        assertThat(v).containsExactlyElementsOf(expected(list, inView, descending));
        change.accept(list);
        final List<Integer> expected = expected(list, inView, descending);
        assertThat(v).containsExactlyElementsOf(expected);
        assertThat(v).hasSize(expected.size());
        for (int i = 0; i < expected.size(); i++) {
            assertThat(v.get(i)).isEqualTo(expected.get(i));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("indexViewsAndChanges")
    @DisplayName("an index view, and a view made from one, throws ConcurrentModificationException after the list "
            + "changes")
    public void indexViewFailsFast(final String name, final Function<SortedArrayList<Integer>, List<Integer>> view,
                                   final Consumer<SortedArrayList<Integer>> change) {
        final SortedArrayList<Integer> list = fifty();
        final List<Integer> v = view.apply(list);
        change.accept(list);
        assertThatThrownBy(v::size).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(() -> v.get(0)).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(() -> v.iterator().next()).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(() -> v.add(30)).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("an index view still works after a set that keeps the element in place, and shows the new value")
    public void indexViewSurvivesSetInPlace() {
        final SortedArrayList<Integer> list = fifty();
        final List<Integer> v = list.subList(1, 3);
        list.set(1, 25);
        assertThat(v).containsExactly(25, 30);
    }

    @Test
    @DisplayName("an element view shows an element added after it was made, inside its bounds")
    public void tailListShowsAddedElements() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(98, 101, 105, 110));
        final SortedList<Integer> tail = list.tailList(101);
        list.add(120);
        assertThat(tail).containsExactly(101, 105, 110, 120);
        list.add(99);
        assertThat(tail).containsExactly(101, 105, 110, 120);
    }

    @Test
    @DisplayName("an index view made before an add no longer shows the elements it was made with")
    public void subListIndexFailsAfterAdd() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(10, 20, 30, 40));
        final SortedList<Integer> sub = list.subList(1, 3);
        assertThat(sub).containsExactly(20, 30);
        list.add(5);
        assertThatThrownBy(sub::size).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("a change through one element view shows in a sibling element view")
    public void siblingElementViews() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> head = list.headList(35);
        final SortedList<Integer> tail = list.tailList(25);
        head.add(27);
        assertThat(tail).containsExactly(27, 30, 40, 50);
        tail.remove(Integer.valueOf(30));
        assertThat(head).containsExactly(10, 20, 27);
        assertThat(list).containsExactly(10, 20, 27, 40, 50);
    }

    @Test
    @DisplayName("a change through one index view fails a sibling index view, and leaves the first one right")
    public void siblingIndexViews() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> first = list.subList(0, 3);
        final SortedList<Integer> second = list.subList(2, 5);
        first.add(15);
        assertThat(first).containsExactly(10, 15, 20, 30);
        assertThatThrownBy(second::size).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("a change through a view of a view leaves both views and the list right")
    public void changeThroughNestedViews() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> outer = list.subList(0, 4);
        final SortedList<Integer> middle = outer.tailList(20);
        final SortedList<Integer> inner = middle.subList(0, 2);
        inner.add(25);
        assertThat(inner).containsExactly(20, 25, 30);
        assertThat(middle).containsExactly(20, 25, 30, 40);
        assertThat(outer).containsExactly(10, 20, 25, 30, 40);
        assertThat(list).containsExactly(10, 20, 25, 30, 40, 50);
        inner.remove(Integer.valueOf(20));
        assertThat(inner).containsExactly(25, 30);
        assertThat(middle).containsExactly(25, 30, 40);
        assertThat(outer).containsExactly(10, 25, 30, 40);
        inner.clear();
        assertThat(middle).containsExactly(40);
        assertThat(outer).containsExactly(10, 40);
        assertThat(list).containsExactly(10, 40, 50);
    }

    @Test
    @DisplayName("an element view made from an element view follows a change made through the outer one")
    public void elementViewOfElementViewFollowsOuterChanges() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> outer = list.tailList(20);
        final SortedList<Integer> inner = outer.headList(40);
        outer.add(35);
        outer.add(45);
        assertThat(inner).containsExactly(20, 30, 35);
        outer.clear();
        assertThat(inner).isEmpty();
        list.add(22);
        assertThat(inner).containsExactly(22);
    }

    @Test
    @DisplayName("an element view's iterator throws ConcurrentModificationException after the list changes")
    public void elementViewIteratorFailsFast() {
        final SortedArrayList<Integer> list = fifty();
        final Iterator<Integer> it = list.tailList(20).iterator();
        it.next();
        list.add(25);
        assertThatThrownBy(it::next).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("the list's iterator throws ConcurrentModificationException after the list changes other than "
            + "through it")
    public void listIteratorFailsFast() {
        final SortedArrayList<Integer> list = fifty();
        final Iterator<Integer> it = list.iterator();
        it.next();
        list.add(25);
        assertThatThrownBy(it::next).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("an element view refuses an element outside its bounds after the list changes")
    public void elementViewAdmitsByBoundsAfterChange() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(TWENTY, FORTY);
        list.add(25);
        list.remove(Integer.valueOf(20));
        assertThat(sub.add(20)).isTrue();
        assertThat(sub).containsExactly(20, 25, 30);
        assertThatThrownBy(() -> sub.add(40)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> sub.add(15)).isInstanceOf(IllegalArgumentException.class);
        assertThat(list).containsExactly(10, 20, 25, 30, 40, 50);
    }

    static Stream<Arguments> elementViewIterators() {
        return Stream.of(
                Arguments.of("iterator()", (Function<SortedList<Integer>, Iterator<Integer>>) SortedList::iterator),
                Arguments.of("listIterator()",
                        (Function<SortedList<Integer>, Iterator<Integer>>) SortedList::listIterator),
                Arguments.of("listIterator(0)",
                        (Function<SortedList<Integer>, Iterator<Integer>>) v -> v.listIterator(0)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("elementViewIterators")
    @DisplayName("each iterator of an element view throws ConcurrentModificationException after an outside add or "
            + "remove")
    public void everyElementViewIteratorFailsFast(final String name,
                                                  final Function<SortedList<Integer>, Iterator<Integer>> iterator) {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> tail = list.tailList(TWENTY);
        final Iterator<Integer> added = iterator.apply(tail);
        added.next();
        list.add(25);
        assertThatThrownBy(added::next).isInstanceOf(ConcurrentModificationException.class);
        final Iterator<Integer> removed = iterator.apply(tail);
        removed.next();
        list.remove(TWENTY);
        assertThatThrownBy(removed::next).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("set through an element view replaces in place, moves an element inside the view, and refuses one "
            + "outside it")
    public void setThroughElementView() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(TWENTY, true, FORTY, true);
        assertThat(sub.set(1, 33)).isEqualTo(30);
        assertThat(sub).containsExactly(20, 33, 40);
        assertThat(sub.set(0, 37)).isEqualTo(20);
        assertThat(sub).containsExactly(33, 37, 40);
        assertThat(list).containsExactly(10, 33, 37, 40, 50);
        assertThatThrownBy(() -> sub.set(0, 45)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("element out of range: 45");
        assertThatThrownBy(() -> sub.set(0, 15)).isInstanceOf(IllegalArgumentException.class);
        assertThat(list).containsExactly(10, 33, 37, 40, 50);
    }

    @Test
    @DisplayName("set through an index view replaces in place, moves an element inside the view, and refuses one "
            + "outside it")
    public void setThroughIndexView() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> sub = list.subList(1, 4);
        final Iterator<Integer> it = sub.iterator();
        assertThat(sub.set(1, 25)).isEqualTo(30);
        assertThat(it.next()).isEqualTo(20);
        assertThat(sub.set(0, 35)).isEqualTo(20);
        assertThat(sub).containsExactly(25, 35, 40);
        assertThat(list).containsExactly(10, 25, 35, 40, 50);
        assertThatThrownBy(() -> sub.set(2, 55)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("element out of range: 55");
        assertThatThrownBy(() -> sub.set(0, 5)).isInstanceOf(IllegalArgumentException.class);
        assertThat(list).containsExactly(10, 25, 35, 40, 50);
    }

    @Test
    @DisplayName("set through a view of a view replaces in place without failing the views between, or moves the "
            + "element inside every view")
    public void setThroughNestedViews() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> outer = list.subList(0, 4);
        final SortedList<Integer> middle = outer.tailList(TWENTY);
        final SortedList<Integer> inner = middle.subList(0, 2);
        final SortedList<Integer> sibling = outer.subList(0, 2);
        final Iterator<Integer> it = middle.iterator();
        it.next();
        assertThat(inner.set(1, 33)).isEqualTo(30);
        assertThat(it.next()).isEqualTo(33);
        assertThat(sibling).containsExactly(10, 20);
        assertThat(inner.set(0, 37)).isEqualTo(20);
        assertThat(inner).containsExactly(33, 37);
        assertThat(middle).containsExactly(33, 37, 40);
        assertThat(outer).containsExactly(10, 33, 37, 40);
        assertThat(list).containsExactly(10, 33, 37, 40, 50);
        assertThatThrownBy(it::next).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(sibling::size).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("set on the list leaves it, and its views, unchanged when the comparator throws")
    public void setWhoseComparisonThrows() {
        final Comparator<Integer> refusesNegatives = (a, b) -> {
            if (a < 0 || b < 0) {
                throw new ClassCastException("negative");
            }
            return Integer.compare(a, b);
        };
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(10), refusesNegatives);
        final SortedList<Integer> tail = list.tailList(5);
        assertThat(tail).containsExactly(10);
        assertThatThrownBy(() -> list.set(0, -1)).isInstanceOf(ClassCastException.class);
        assertThat(list).containsExactly(10);
        assertThat(tail).containsExactly(10);
    }

    @Test
    @DisplayName("set on the list replaces in place, without a structural change, when the element fits between its "
            + "neighbours")
    public void setInPlaceKeepsIterators() {
        final SortedArrayList<Integer> list = fifty();
        final Iterator<Integer> it = list.iterator();
        it.next();
        assertThat(list.set(1, 29)).isEqualTo(20);
        assertThat(it.next()).isEqualTo(29);
        assertThat(list).containsExactly(10, 29, 30, 40, 50);
    }

    @Test
    @DisplayName("an in-place set that moves an element across an element view's bound changes the view, and fails "
            + "its iterators and its index views")
    public void inPlaceSetAcrossABound() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(10, 20, 30));
        final SortedList<Integer> head = list.headList(25);
        final SortedList<Integer> rootIndex = list.subList(0, 2);
        final SortedList<Integer> headIndex = head.subList(0, 2);
        final SortedList<Integer> descendingIndex = head.descendingList().subList(0, 2);
        final Iterator<Integer> it = head.iterator();
        it.next();
        list.set(1, 27);
        assertThat(head).containsExactly(10);
        assertThat(rootIndex).containsExactly(10, 27);
        assertThatThrownBy(it::next).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(headIndex::size).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(descendingIndex::size).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("an element view's iterator throws from hasNext, not ending early, after an in-place set shrinks the "
            + "view")
    public void elementViewIteratorHasNextFailsFast() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(10, 20, 30));
        final Iterator<Integer> it = list.headList(25).iterator();
        it.next();
        list.set(1, 27);
        assertThatThrownBy(it::hasNext).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("an element view's iterator goes on after removing through it")
    public void elementViewIteratorRemove() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> tail = list.tailList(TWENTY);
        final Iterator<Integer> it = tail.iterator();
        it.next();
        it.remove();
        assertThat(it.hasNext()).isTrue();
        assertThat(it.next()).isEqualTo(30);
        assertThat(tail).containsExactly(30, 40, 50);
    }

    @Test
    @DisplayName("a view of a view fails its iterator and its index views after two in-place sets change what it "
            + "holds without moving its indexes in its parent")
    public void twoReplacementsAroundAViewOfAView() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(10, 20, 30, 40));
        final SortedList<Integer> view = list.tailList(15).headList(35);
        final SortedList<Integer> index = view.subList(0, 2);
        final Iterator<Integer> it = view.iterator();
        assertThat(it.next()).isEqualTo(20);
        list.set(0, 16);
        list.set(2, 36);
        assertThat(view).containsExactly(16, 20);
        assertThatThrownBy(it::next).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(index::size).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("a set through a view goes through the list's own set, so a list that refuses set refuses it")
    public void setThroughAViewUsesTheListsSet() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(10, 20, 30, 40)) {
            @Override
            public Integer set(final int index, final Integer element) {
                throw new UnsupportedOperationException();
            }
        };
        final SortedList<Integer> view = list.tailList(TWENTY);
        assertThatThrownBy(() -> view.set(0, 35)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> view.set(0, 25)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(list).containsExactly(10, 20, 30, 40);
    }

    @Test
    @DisplayName("a moving set keeps the element on the near side of the elements equal to it, inside the view")
    public void movingSetStaysInsideTheViewAmongEqualElements() {
        final Comparator<String> byLength = Comparator.comparingInt(String::length);
        final SortedArrayList<String> right =
                new SortedArrayList<>(List.of("a", "bb", "ccc", "xxxx", "yyyy"), byLength);
        final SortedList<String> head = right.subList(0, 3);
        assertThat(head.set(1, "zzzz")).isEqualTo("bb");
        assertThat(head).containsExactly("a", "ccc", "zzzz");
        assertThat(right).containsExactly("a", "ccc", "zzzz", "xxxx", "yyyy");
        final SortedArrayList<String> left =
                new SortedArrayList<>(List.of("a", "pp", "qq", "bbb", "cccc", "ddddd"), byLength);
        final SortedList<String> tail = left.subList(3, 6);
        assertThat(tail.set(2, "zz")).isEqualTo("ddddd");
        assertThat(tail).containsExactly("zz", "bbb", "cccc");
        assertThat(left).containsExactly("a", "pp", "qq", "zz", "bbb", "cccc");
    }

    @Test
    @DisplayName("an in-place set that crosses no bound of an element view leaves its iterators and index views going")
    public void inPlaceSetInsideABound() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> tail = list.tailList(TWENTY);
        final SortedList<Integer> tailIndex = tail.subList(0, 2);
        final Iterator<Integer> it = tail.iterator();
        it.next();
        list.set(2, 33);
        assertThat(it.next()).isEqualTo(33);
        assertThat(tail).containsExactly(20, 33, 40, 50);
        assertThat(tailIndex).containsExactly(20, 33);
    }

    @Test
    @DisplayName("an index view of a tailList fails after an in-place set that moves the tailList's range")
    public void indexViewOfElementViewAfterInPlaceSet() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(10, 20, 30, 40));
        final SortedList<Integer> first = list.tailList(25).subList(0, 1);
        final SortedList<Integer> second = list.headList(35).subList(1, 3);
        list.set(1, 27);
        assertThatThrownBy(first::size).isInstanceOf(ConcurrentModificationException.class);
        list.set(2, 37);
        assertThatThrownBy(() -> second.get(1)).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    @DisplayName("a mapped view's index views fail fast through the list it maps, and its element views follow it")
    public void mappedSortedListViews() {
        final SortedArrayList<Integer> list = fifty();
        final SortedList<Integer> doubled = Views.mappedSortedList(list, x -> x * 2);
        final SortedList<Integer> index = doubled.subList(1, 3);
        final SortedList<Integer> tail = doubled.tailList(60);
        assertThat(index).containsExactly(40, 60);
        assertThat(tail).containsExactly(60, 80, 100);
        list.add(35);
        assertThatThrownBy(index::size).isInstanceOf(ConcurrentModificationException.class);
        assertThat(tail).containsExactly(60, 70, 80, 100);
    }

    @Test
    @DisplayName("an index view of a mapped view's element view fails fast when the element view's indexes move")
    public void indexViewOfMappedElementView() {
        final SortedArrayList<Integer> list = new SortedArrayList<>(List.of(10, 20, 30));
        final SortedList<Integer> mapped = Views.mappedSortedList(list, x -> x);
        final SortedList<Integer> first = mapped.headList(30).subList(0, 1);
        final SortedList<Integer> tail = mapped.tailList(15);
        final SortedList<Integer> second = tail.subList(0, 1);
        assertThat(first).containsExactly(10);
        assertThat(second).containsExactly(20);
        list.add(5);
        assertThatThrownBy(first::size).isInstanceOf(ConcurrentModificationException.class);
        assertThatThrownBy(second::size).isInstanceOf(ConcurrentModificationException.class);
        assertThat(tail).containsExactly(20, 30);
    }

    @Test
    @DisplayName("a view nested five deep in a mapped view finds its indexes with a search at each level, not one "
            + "for each element read below it")
    public void nestedMappedViewsSearchOncePerLevel() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (int i = 0; i < 1024; i++) {
            list.add(i);
        }
        final int[] mapped = new int[1];
        final SortedList<Integer> view = Views.mappedSortedList(list, x -> {
            mapped[0]++;
            return x;
        });
        final SortedList<Integer> nested = view.headList(1000).headList(900).headList(800).headList(700).headList(600);
        mapped[0] = 0;
        assertThat(nested.size()).isEqualTo(600);
        // Five levels, one binary search of 1024 elements each: about 55 mappings; a search at each level for each
        // read below it would make about 11 to the power 5.
        assertThat(mapped[0]).isLessThan(200);
    }

    @Test
    @DisplayName("index views between element views nested in a mapped view do not repeat the searches above them")
    public void nestedMappedIndexViewsSearchOncePerLevel() {
        final SortedArrayList<Integer> list = new SortedArrayList<>();
        for (int i = 0; i < 1024; i++) {
            list.add(i);
        }
        final int[] mapped = new int[1];
        SortedList<Integer> nested = Views.mappedSortedList(list, x -> {
            mapped[0]++;
            return x;
        });
        for (int level = 0; level < 10; level++) {
            nested = nested.headList(1000 - level).subList(0, 900 - level);
        }
        mapped[0] = 0;
        assertThat(nested.size()).isEqualTo(891);
        // Ten element views, one binary search each: about 110 mappings; searching again for each index view would
        // double them at each level, about 2 to the power 10 searches.
        assertThat(mapped[0]).isLessThan(400);
    }

    @Test
    @DisplayName("a mapped view's methods that need its comparator throw UnsupportedOperationException")
    public void mappedViewNeedsNoComparatorElsewhere() {
        final SortedList<Integer> mapped = Views.mappedSortedList(fifty(), x -> x);
        assertThatThrownBy(() -> mapped.search(TWENTY)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> mapped.subList(TWENTY, FORTY)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> mapped.contains(TWENTY)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> mapped.indexOf(TWENTY)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> mapped.lastIndexOf(TWENTY)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(mapped.headList(30)).containsExactly(10, 20);
        assertThat(mapped.ceiling(25)).isEqualTo(30);
    }

    @Test
    @DisplayName("ListCursor and MappedListCursor give the range after the list grows at its end")
    public void cursorsAfterAppend() {
        final SortedArrayList<Integer> list = fifty();
        final ListCursor<Integer> cursor = ListCursor.fromStart(list);
        final MappedListCursor<Integer, Integer> mapped =
                new MappedListCursor<>(list, 0, x -> x, Integer::compare);
        assertThat(cursor.subList(20, 40)).containsExactly(20, 30);
        assertThat(mapped.subList(20, 40)).containsExactly(20, 30);
        list.add(60);
        assertThat(cursor.subList(20, 40)).containsExactly(20, 30);
        assertThat(mapped.subList(20, 40)).containsExactly(20, 30);
    }

    @Test
    @DisplayName("a view's listIterator() refuses set and add")
    public void viewListIteratorRefusesSetAndAdd() {
        final SortedArrayList<Integer> list = fifty();
        final ListIterator<Integer> it = list.tailList(TWENTY).listIterator();
        it.next();
        assertThatThrownBy(() -> it.set(25)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> it.add(25)).isInstanceOf(UnsupportedOperationException.class);
    }

    private static List<Integer> expected(final SortedArrayList<Integer> list, final Predicate<Integer> inView,
                                          final boolean descending) {
        final List<Integer> in = list.stream().filter(inView).toList();
        return descending ? in.reversed() : in;
    }
}
