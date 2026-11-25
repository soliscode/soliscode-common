/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.list;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.proxy.ListIteratorProxy;

/// This class provides a skeletal implementation of the [SortedList] interface to minimize the effort required
/// to implement this interface.
///
/// #Implementation Spec
/// The implementation of several methods in this class assume that the use of a binary search
/// (via [Collections#binarySearch]) is the most efficient way of locating an element in the list. If the
/// structure of the underlying element store provides a more efficient way of locating an element, then these
/// methods will need to be overridden. These methods include:
/// [#contains(Object)],
/// [#remove(Object)],
/// [#indexOf(Object)].
///
/// @param <E> The type of the element in the list.
/// @author evanbergstrom
/// @since 1.0
public abstract class AbstractSortedList<E> extends AbstractList<E> implements SortedList<E> {

    private final Comparator<? super E> comparator;

    /// The number of in-place replacements by an element ranked differently ([#elementReplaced()]).
    private int replacements;

    /// Creates a list sorted by the natural ordering of its elements, which must implement [Comparable].
    protected AbstractSortedList() {
        this.comparator = (o1, o2) -> {
            @SuppressWarnings("unchecked")
            Comparable<E> c1 = (Comparable<E>)o1;
            return c1.compareTo(o2);
        };
    }

    /// Creates a list sorted by the given comparator.
    ///
    /// @param comparatorArg the comparator that orders the elements
    protected AbstractSortedList(final Comparator<? super E> comparatorArg) {
        this.comparator = comparatorArg;
    }

    // Methods for Collection Interface

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// The default implementation uses [Collections#binarySearch(List, Object, Comparator)] to locate
    /// the element. It returns `false` if the list is empty, so it will not throw [NullPointerException]
    /// if the argument is `null` in that case.
    ///
    /// @param o element whose presence in this list is to be tested
    /// @return `true` if this list contains the specified element
    /// @throws ClassCastException {@inheritDoc}
    /// @throws NullPointerException {@inheritDoc}
    @Override
    public boolean contains(final Object o) {
        if (isEmpty()) {
            return false;
        } else {
            @SuppressWarnings("unchecked")
            E e = (E) o;
            return Collections.binarySearch(this, e, comparator()) >= 0;
        }
    }

    /// Adds the specified element to the list in a position that maintains the sorted ordering.
    ///
    /// #Complexity
    /// If this method is being called on elements in an order consistent with the comparator for this collection,
    /// no search is made; otherwise the position is found by binary search, in *logarithmic time*. What inserting at
    /// that position costs depends on the subclass's storage (for [SortedArrayList], linear time except at the end).
    ///
    /// @param element The element to be added to this list
    /// @return `true` (as specified by [java.util.Collection#add])
    /// @throws NullPointerException if the specified element is `null`.
    @Override
    public boolean add(final E element) {
        return super.add(element);
    }


    /// Removes the first occurrence of the specified element from this list, if it is present. If this list does not
    /// contain the element, it is unchanged. Returns `true` if this list contained the specified element (or
    /// equivalently, if this list changed as a result of the call). The element is found by binary search, in
    /// *logarithmic time*; what removing it costs depends on the subclass's storage (for [SortedArrayList], linear
    /// time, as the elements after it move).
    ///
    /// @param o element to be removed from this list, if present
    /// @return `true` if this list contained the specified element
    /// @throws NullPointerException if the argument is `null`
    @Override
    public boolean remove(final Object o) {
        if (isEmpty()) {
            return false;
        }

        Optional<E> e = asElementType(o);
        if (e.isEmpty()) {
            return false;
        }

        int index = search(e.get());
        if (index >= 0) {
            remove(index);
            return true;
        }

        return false;
    }

    // Methods for List interface

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// An element matches the object when this list's comparator ranks them equal, as for [#contains(Object)]
    /// and [#remove(Object)]; for a comparator consistent with `equals`, that is the `List` contract. The first
    /// match is found by binary search ([#ceilingIndex]), in *logarithmic time*.
    ///
    /// @param o element to search for
    /// @return the index of the first element the comparator ranks equal to the object, or `-1` if there is none
    /// @throws NullPointerException if the argument is `null` and this list is not empty
    @Override
    public int indexOf(final Object o) {
        if (isEmpty()) {
            return -1;
        }
        final Optional<E> e = asElementType(o);
        if (e.isEmpty()) {
            return -1;
        }
        final int i = ceilingIndex(e.get());
        return i < size() && comparator().compare(get(i), e.get()) == 0 ? i : -1;
    }

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// An element matches the object when this list's comparator ranks them equal, as for [#indexOf(Object)].
    /// The last match is found by binary search ([#higherIndex]), in *logarithmic time*.
    ///
    /// @param o element to search for
    /// @return the index of the last element the comparator ranks equal to the object, or `-1` if there is none
    /// @throws NullPointerException if the argument is `null` and this list is not empty
    @Override
    public int lastIndexOf(final Object o) {
        if (isEmpty()) {
            return -1;
        }
        final Optional<E> e = asElementType(o);
        if (e.isEmpty()) {
            return -1;
        }
        final int i = higherIndex(e.get()) - 1;
        return i >= 0 && comparator().compare(get(i), e.get()) == 0 ? i : -1;
    }

    /// {@inheritDoc}
    ///
    /// The iterator does not support `set` or `add`, which throw [UnsupportedOperationException]: an element
    /// stored at the iterator's position would have to move to keep the order, and the iterator's position would then
    /// be wrong. `remove` is supported where this list's `remove(int)` is.
    ///
    /// @return a list iterator over the elements in this list, in order
    @Override
    public ListIterator<E> listIterator() {
        return sortedIterator(0);
    }

    /// {@inheritDoc}
    ///
    /// The iterator does not support `set` or `add`, which throw [UnsupportedOperationException] whatever the
    /// element and the iterator's state, as for [#listIterator()]. `remove` is supported where this list's
    /// `remove(int)` is.
    ///
    /// #Implementation Spec
    /// The iterator wraps [AbstractList]'s, whose `remove` calls this list's `remove(int)`, in one that refuses `set`
    /// and `add`. Unlike [AbstractList]'s, [#listIterator()] does not call this method, nor this method it: each
    /// makes the iterator itself. A subclass that overrides either should keep the refusal.
    ///
    /// @param index index of the first element to be returned from the list iterator (by a call to `next`)
    /// @return a list iterator over the elements in this list, in order, starting at the index
    /// @throws IndexOutOfBoundsException if the index is out of range (`index < 0 || index > size()`)
    @Override
    public ListIterator<E> listIterator(final int index) {
        return sortedIterator(index);
    }

    /// The list iterator of [#listIterator()] and [#listIterator(int)], so that neither calls the other, and a subclass
    /// that overrides one by calling the other through `super` does not recurse.
    private ListIterator<E> sortedIterator(final int index) {
        return new SortedListIterator<>(positionalIterator(index));
    }

    /// Returns the list iterator that [#listIterator(int)] wraps: [AbstractList]'s, which a sub-list wraps in turn.
    ///
    /// @param index index of the first element to be returned
    /// @return the list iterator to wrap
    ListIterator<E> positionalIterator(final int index) {
        return super.listIterator(index);
    }

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// The sub-list passes every change to this list. An insertion through it goes to the hinted index if that keeps
    /// this list sorted ([#isCorrectLocation]), and otherwise to the first index in its range that does, through this
    /// list's `add(int, E)`, which must then insert at that index; [SortedArrayList] does. A sub-list made from a
    /// sub-list passes its changes through that sub-list, so each one grows and shrinks with them, and an element
    /// must be in the range of each. `set` through it refuses an element outside its range, and passes any other to
    /// this list's `set`, which must keep an element that fits between the elements on either side of the index in
    /// place, and move any other no further than the order needs; [SortedArrayList] does.
    ///
    /// The sub-list is fail-fast: it compares this list's `modCount` with the one it last saw, and after a
    /// structural change made other than through it, its methods that read or change its elements, and those of the
    /// views and iterators made from it, throw [ConcurrentModificationException]. A subclass must therefore
    /// increment `modCount` on each structural change, as [AbstractList] documents, and call [#elementReplaced()]
    /// after replacing an element in place by one ranked differently; one that cannot returns `false` from
    /// [#countsStructuralChanges()], and its sub-lists then read the indexes they were made with. A view by element
    /// finds its indexes by binary search of this list's elements with the comparator given to the constructor, as
    /// [#ceilingIndex] and [#higherIndex] do, not with an override of `comparator()` or of those searches: a
    /// subclass's order must be that comparator's.
    @Override
    public SortedList<E> subList(final int fromIndex, final int toIndex) {
        return new SubList(this, fromIndex, toIndex);
    }

    /// Tests whether this list counts each of its structural changes in `modCount`, as [AbstractList] documents,
    /// so that its views can follow it: an element view finds its indexes again after a change, and an index view
    /// fails fast. A list that cannot, such as a view of another list, returns `false`; its element views then find
    /// their indexes on every call, and its index views read the indexes they were made with.
    ///
    /// @return `true`, unless a subclass that does not count its structural changes overrides it
    protected boolean countsStructuralChanges() {
        return true;
    }

    /// Records that an element was replaced in place by one this list's comparator does not rank equal to it, a
    /// change that is not structural but can move the element across an element view's bound. A subclass whose `set`
    /// replaces in place calls it after such a replacement, so that its element views find their indexes again; its
    /// index views and iterators are not affected, as `ArrayList`'s are not by a `set`.
    protected final void elementReplaced() {
        replacements++;
    }

    /// The list iterator of a sorted list: it allows removal, but refuses `set` and `add` before any other check, as
    /// an element stored at the iterator's position would have to move to keep the order, leaving the position wrong.
    ///
    /// @param <E> the type of the elements
    private static final class SortedListIterator<E> extends ListIteratorProxy<E> {

        SortedListIterator(final ListIterator<E> iterator) {
            super(iterator);
        }

        @Override
        public void set(final E e) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void add(final E e) {
            throw new UnsupportedOperationException();
        }
    }

    /// A span of indexes in the root list, `[from, to)`.
    ///
    /// @param from the first index
    /// @param to the index after the last
    record Span(int from, int to) {
    }

    /// The indexes of a sub-list in its parent, and the counts when they were last right: for a view by index, its
    /// parent's structure count ([#structure()]) and `0`; for a view by element, the root's `modCount` and count of
    /// replacements, and its parent's `modCount` when it was last brought up to date, which moves when the parent's own
    /// range moves. A sub-list keeps one behind a single field, and each method reads it once, so that it works from
    /// one state. Reading a sub-list can bring it up to date, a write, so a sub-list read by several threads needs
    /// the synchronization a list changed by them does.
    private record Range(int fromIndex, int toIndex, int expectedModCount, int expectedReplacements,
                         int parentModCount) {

        int size() {
            return toIndex - fromIndex;
        }
    }

    /// A view of a parent list, which may itself be a sub-list: by index, `[fromIndex, toIndex)` of the parent,
    /// fail-fast after a change to the root other than through it; or by element, the parent's elements inside its
    /// bounds, whose indexes it finds again after such a change. It takes an element only if it fits between the
    /// parent's elements just outside the view, lies inside the view's bounds, if any, and is taken by the parent
    /// ([#admits]).
    private class SubList extends AbstractSortedList<E> {

        private final AbstractSortedList<E> parent;
        private final AbstractSortedList<E> root;
        private final boolean byElement;
        private final @Nullable E lower;
        private final boolean lowerInclusive;
        private final @Nullable E upper;
        private final boolean upperInclusive;
        private Range range;

        /// A view of `[fromIndex, toIndex)` of the parent.
        SubList(final AbstractSortedList<E> parentArg, final int fromIndexArg, final int toIndexArg) {
            super(AbstractSortedList.this.comparator);
            Objects.checkFromToIndex(fromIndexArg, toIndexArg, parentArg.size());
            this.parent = parentArg;
            this.root = parentArg.root();
            this.byElement = false;
            this.lower = null;
            this.lowerInclusive = false;
            this.upper = null;
            this.upperInclusive = false;
            this.range = new Range(fromIndexArg, toIndexArg, parentArg.structure(), 0, 0);
        }

        /// A view of the parent's elements between the bounds; a `null` bound is none.
        SubList(final AbstractSortedList<E> parentArg,
                final @Nullable E lowerArg, final boolean lowerInclusiveArg,
                final @Nullable E upperArg, final boolean upperInclusiveArg) {
            super(AbstractSortedList.this.comparator);
            this.parent = parentArg;
            this.root = parentArg.root();
            this.byElement = true;
            this.lower = lowerArg;
            this.lowerInclusive = lowerInclusiveArg;
            this.upper = upperArg;
            this.upperInclusive = upperInclusiveArg;
            this.range = find(null);
        }

        @Override
        public int size() {
            return range().size();
        }

        @Override
        public boolean add(final E e) {
            add(size(), e);
            return true;
        }

        @Override
        public void add(final int index, final E element) {
            final Range r = range();
            checkPositionIndex(index, r);
            Objects.requireNonNull(element, "element");
            if (!admits(r, element)) {
                throw new IllegalArgumentException("element out of range: " + element);
            }
            insert(index, element);
        }

        @Override
        public boolean addAll(final Collection<? extends E> c) {
            final List<E> copy = checkedCopy(c);
            for (final E e : copy) {
                insert(size(), e);
            }
            return !copy.isEmpty();
        }

        @Override
        public boolean addAll(final int index, final Collection<? extends E> c) {
            checkPositionIndex(index, range());
            final List<E> copy = checkedCopy(c);
            int i = index;
            for (final E e : copy) {
                insert(i++, e);
            }
            return !copy.isEmpty();
        }

        @Override
        public void clear() {
            final Range r = range();
            final ListIterator<E> it = parent.listIterator(r.fromIndex());
            for (int i = 0, n = r.size(); i < n; i++) {
                it.next();
                it.remove();
            }
            changed(-r.size());
        }

        @Override
        public E get(final int index) {
            final Range r = range();
            Objects.checkIndex(index, r.size());
            return parent.get(r.fromIndex() + index);
        }

        /// Replaces the element at the index, refusing one outside this view's range, through the parent's `set`: in
        /// place if it fits between the elements on either side of the index, and otherwise moved as little as the
        /// order needs, which keeps it inside this view.
        @Override
        public E set(final int index, final E element) {
            final Range r = range();
            Objects.checkIndex(index, r.size());
            Objects.requireNonNull(element, "element");
            if (!admits(r, element)) {
                throw new IllegalArgumentException("element out of range: " + element);
            }
            final int at = r.fromIndex() + index;
            if (parent.fitsAt(at, element)) {
                final E previous = parent.set(at, element);
                range = stamped(r.fromIndex(), r.toIndex());
                return previous;
            }
            // Through the parent's own set, so that its rules for replacing hold; the element stays inside this view,
            // as the root moves it no further than the order needs ([SortedArrayList#set]).
            final E previous = parent.set(at, element);
            changed(0);
            return previous;
        }

        @Override
        public E remove(final int index) {
            final Range r = range();
            Objects.checkIndex(index, r.size());
            final E removed = parent.remove(r.fromIndex() + index);
            changed(-1);
            return removed;
        }

        @Override
        public SortedList<E> subList(final int fIndex, final int tIndex) {
            Objects.checkFromToIndex(fIndex, tIndex, size());
            return new SubList(this, fIndex, tIndex);
        }

        @Override
        public Iterator<E> iterator() {
            return listIterator();
        }

        @Override
        ListIterator<E> positionalIterator(final int index) {
            return new SyncingIterator(super.positionalIterator(index));
        }

        @Override
        public Comparator<? super E> comparator() {
            return parent.comparator();
        }

        @Override
        AbstractSortedList<E> root() {
            return root;
        }

        /// This view's own `modCount`, once the view is up to date: it moves with each structural change made
        /// through the view, and each time the view finds its indexes again after the root changed structurally or
        /// its range moved.
        @Override
        int structure() {
            range();
            return modCount;
        }

        @Override
        boolean admits(final E e) {
            return admits(range(), e);
        }

        /// In range: between the parent's elements just outside this view (an element equal to one of them is in
        /// range), inside this view's bounds, and in the parent's range.
        private boolean admits(final Range r, final E e) {
            final Comparator<? super E> order = parent.comparator();
            if (r.fromIndex() > 0 && order.compare(parent.get(r.fromIndex() - 1), e) > 0) {
                return false;
            }
            if (r.toIndex() < parent.size() && order.compare(e, parent.get(r.toIndex())) > 0) {
                return false;
            }
            if (lower != null) {
                final int c = order.compare(e, lower);
                if (c < 0 || (c == 0 && !lowerInclusive)) {
                    return false;
                }
            }
            if (upper != null) {
                final int c = order.compare(e, upper);
                if (c > 0 || (c == 0 && !upperInclusive)) {
                    return false;
                }
            }
            return parent.admits(e);
        }

        /// This view's indexes, made right for the root's current state. A view by index throws
        /// [ConcurrentModificationException] once its parent's structure count has changed other than through it:
        /// after a structural change to the root, or a change that moved the range of the view by element it was
        /// made from; it survives an in-place replacement that moves no such range, as `ArrayList`'s sub-list
        /// survives a `set`. A view by element finds its indexes again from its bounds after a structural change or
        /// a replacement, and increments its own `modCount` if the change was structural or its range moved, so that
        /// its open iterators and the views by index made from it fail fast. Under a root that does not count its
        /// changes, a view by element finds its indexes on every call, incrementing its own `modCount` when they
        /// move, and a view by index made from the root keeps the ones it was made with.
        private Range range() {
            return range(null);
        }

        /// [#range()], with the parent's span in the root's indexes if the caller has it, so that it is not found
        /// again: a view by element finds its indexes by searching the root within that span.
        private Range range(final @Nullable Span parentSpan) {
            final Range r = range;
            if (!root.countsStructuralChanges() && byElement) {
                final Range found = find(parentSpan);
                if (moved(found, r)) {
                    range = found;
                    modCount++;
                }
                return found;
            }
            if (!byElement) {
                // With the parent's span in hand, the parent was just brought up to date: its count needs no sync.
                final int parentStructure = parentSpan == null ? parent.structure() : parent.modCount;
                if (r.expectedModCount() != parentStructure) {
                    throw new ConcurrentModificationException();
                }
                return r;
            }
            if (r.expectedModCount() == root.modCount && r.expectedReplacements() == root.replacements) {
                return r;
            }
            final Range found = find(parentSpan);
            range = found;
            if (found.expectedModCount() != r.expectedModCount() || moved(found, r)) {
                modCount++;
            }
            return found;
        }

        /// Tests whether this view's elements may have shifted between two of its states: its indexes moved, or its
        /// parent's did (which moves the parent's `modCount`), as two replacements on either side of a view of a view
        /// can change what it holds and leave its indexes in its parent where they were.
        private static boolean moved(final Range found, final Range was) {
            return found.fromIndex() != was.fromIndex() || found.toIndex() != was.toIndex()
                    || found.parentModCount() != was.parentModCount();
        }

        /// A state of this view at the given indexes, with the counts it keeps as they are now.
        private Range stamped(final int fromIndex, final int toIndex) {
            return byElement
                    ? new Range(fromIndex, toIndex, root.modCount, root.replacements, parent.structure())
                    : new Range(fromIndex, toIndex, parent.structure(), 0, 0);
        }

        /// Finds this view's indexes in the parent from its bounds: the start at the first element in the lower
        /// bound, the end after the last in the upper, and the end at least the start, as bounds the comparator ranks
        /// equal, both exclusive, would otherwise give an end before the start. It searches the root within the
        /// parent's span, which it finds once, so that a view nested `d` deep under a root that does not count its
        /// changes costs `d` searches, not a search at each level for each element read at the level below.
        private Range find(final @Nullable Span parentSpan) {
            final Span span = parentSpan == null ? parent.rootSpan() : parentSpan;
            final int fromIndex = lower == null ? span.from() : searchRoot(lower, !lowerInclusive, span);
            final int toIndex = upper == null ? span.to() : searchRoot(upper, upperInclusive, span);
            // The parent was brought up to date in finding its span, so its count needs no sync.
            return new Range(fromIndex - span.from(), Math.max(fromIndex, toIndex) - span.from(),
                    root.modCount, root.replacements, parent.modCount);
        }

        /// The first index in the span whose element in the root is after the value (`afterEqual`), or not before
        /// it, by binary search with the root's ordering, or the span's end if there is none.
        private int searchRoot(final E value, final boolean afterEqual, final Span span) {
            int low = span.from();
            int high = span.to();
            while (low < high) {
                final int mid = (low + high) >>> 1;
                final int c = root.comparator.compare(root.get(mid), value);
                if (c < 0 || (afterEqual && c == 0)) {
                    low = mid + 1;
                } else {
                    high = mid;
                }
            }
            return low;
        }

        /// This view's span in the root's indexes: its parent's span, found once, and its own range within it.
        @Override
        Span rootSpan() {
            final Span span = parent.rootSpan();
            final Range r = range(span);
            return new Span(span.from() + r.fromIndex(), span.from() + r.toIndex());
        }

        /// Records a structural change made through this view: its end moves by the change in its size, the counts
        /// it keeps are the ones it has seen, and its own `modCount` moves, so that its other iterators, and the views
        /// by index made from it, fail fast.
        private void changed(final int sizeChange) {
            final Range r = range;
            range = stamped(r.fromIndex(), r.toIndex() + sizeChange);
            modCount++;
        }

        /// Inserts an element already checked to be in range: at the index if that keeps the parent sorted, and
        /// otherwise at the first index in this view's range that does.
        private void insert(final int index, final E element) {
            final Range r = range();
            int at = r.fromIndex() + index;
            if (!parent.isCorrectLocation(at, element)) {
                at = Math.max(r.fromIndex(), parent.ceilingIndex(element));
            }
            parent.add(at, element);
            changed(1);
        }

        /// Copies the collection, refusing it before anything changes if it is null, holds a null, or holds an
        /// element out of range.
        private List<E> checkedCopy(final Collection<? extends E> c) {
            final List<E> copy = nonNullCopy(c);
            final Range r = range();
            for (final E e : copy) {
                if (!admits(r, e)) {
                    throw new IllegalArgumentException("c contains an element out of range: " + e);
                }
            }
            return copy;
        }

        private static void checkPositionIndex(final int index, final Range r) {
            if (index < 0 || index > r.size()) {
                throw new IndexOutOfBoundsException("index: " + index + ", size: " + r.size());
            }
        }

        /// An iterator over this view that brings the view up to date before each call, and throws
        /// [ConcurrentModificationException] if that moved the view's own `modCount` since the iterator last changed
        /// the view, `hasNext` and `hasPrevious` included, so that a loop over a view that changed other than through
        /// the iterator fails rather than ending early.
        private final class SyncingIterator extends ListIteratorProxy<E> {

            private int expectedModCount = modCount;

            SyncingIterator(final ListIterator<E> iterator) {
                super(iterator);
            }

            @Override
            public boolean hasNext() {
                check();
                return super.hasNext();
            }

            @Override
            public E next() {
                check();
                return super.next();
            }

            @Override
            public boolean hasPrevious() {
                check();
                return super.hasPrevious();
            }

            @Override
            public E previous() {
                check();
                return super.previous();
            }

            @Override
            public int nextIndex() {
                check();
                return super.nextIndex();
            }

            @Override
            public int previousIndex() {
                check();
                return super.previousIndex();
            }

            @Override
            public void remove() {
                check();
                super.remove();
                expectedModCount = modCount;
            }

            @Override
            public void set(final E e) {
                check();
                super.set(e);
                expectedModCount = modCount;
            }

            @Override
            public void add(final E e) {
                check();
                super.add(e);
                expectedModCount = modCount;
            }

            private void check() {
                range();
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException();
                }
            }
        }
    }

    // Methods from the SortedList interface

    @Override
    public Comparator<? super E> comparator() {
        return comparator;
    }

    /// {@inheritDoc}
    @Override
    public int search(final E e) {
        return Collections.binarySearch(this, e, comparator());
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E lower(final E e) {
        final int i = lowerIndex(e);
        if (i >= 0) {
            return get(i);
        }
        return null;
    }

    /// {@inheritDoc}
    @Override
    public int lowerIndex(final E e) {
        return ListOps.binaryLowerIndexSearch(this, e, comparator);
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E floor(final E e) {
        final int i = floorIndex(e);
        if (i >= 0) {
            return get(i);
        }
        return null;
    }

    /// {@inheritDoc}
    @Override
    public int floorIndex(final E e) {
        return ListOps.binaryFloorIndexSearch(this, e, comparator);
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E ceiling(final E e) {
        final int i = ceilingIndex(e);
        if (i < size()) {
            return get(i);
        }
        return null;
    }

    /// {@inheritDoc}
    @Override
    public int ceilingIndex(final E e) {
        return ListOps.binaryCeilingIndexSearch(this, e, comparator);
    }

    /// {@inheritDoc}
    @Override
    public @Nullable E higher(final E e) {
        final int i = higherIndex(e);
        if (i < size()) {
            return get(i);
        }
        return null;
    }

    /// {@inheritDoc}
    @Override
    public int higherIndex(final E e) {
        return ListOps.binaryHigherIndexSearch(this, e, comparator);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> descendingList() {
        return new ReverseSortedListView<>(this);
    }

    /// {@inheritDoc}
    ///
    /// #Implementation Spec
    /// The bounds are found by binary search: the start at [#ceilingIndex] of `from` if it is inclusive and
    /// [#higherIndex] if not, the end at [#higherIndex] of `to` if it is inclusive and [#ceilingIndex] if not.
    /// The view keeps its bounds and finds its indexes again in the same way after this list changes other than
    /// through it, which it learns from `modCount` and [#elementReplaced()] ([#subList(int, int)]); so do the views
    /// made by `subList(E, E)`, `headList` and `tailList`.
    @Override
    public SortedList<E> subList(final E from, final boolean fromInclusive, final E to, final boolean toInclusive) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (comparator().compare(from, to) > 0) {
            throw new IllegalArgumentException("from is greater than to");
        }
        return new SubList(this, from, fromInclusive, to, toInclusive);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> subList(final E from, final E to) {
        return subList(from, true, to, false);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> headList(final E to, final boolean inclusive) {
        Objects.requireNonNull(to, "to");
        return new SubList(this, null, false, to, inclusive);
    }

    /// {@inheritDoc}
    @Override
    public SortedList<E> headList(final E to) {
        return headList(to, false);
    }


    /// {@inheritDoc}
    @Override
    public SortedList<E> tailList(final E from, final boolean inclusive) {
        Objects.requireNonNull(from, "from");
        return new SubList(this, from, inclusive, null, false);
    }


    /// {@inheritDoc}
    @Override
    public SortedList<E> tailList(final E from) {
        return tailList(from, true);
    }

    // Implementation Methods

    /// Returns the object as the element type of this list, if its class is assignable from the class of the first
    /// element of this list.
    ///
    /// @param o the object to convert
    /// @return the object as an element, or an empty optional if it is not of a compatible class
    @SuppressWarnings("unchecked")
    protected Optional<E> asElementType(final Object o) {
        if (o.getClass().isAssignableFrom(get(0).getClass())) {
            return Optional.of((E) o);
        } else {
            return Optional.empty();
        }
    }

    /// Tests whether inserting the element at the given index would keep this list in sorted order: the element
    /// before the index, if any, is no greater than it, and the one at the index, if any, no smaller. An index next
    /// to an equal element is a correct location.
    ///
    /// @param index the index at which the element would be inserted
    /// @param element the element to insert
    /// @return `true` if inserting the element at the index keeps the list sorted
    protected boolean isCorrectLocation(final int index, final E element) {
        Comparator<? super E> order = comparator();
        if (index == 0 && (isEmpty() || order.compare(get(0), element) >= 0)) {
            return true;
        }
        if (index == size() && (isEmpty() || order.compare(get(size() - 1), element) <= 0)) {
            return true;
        }
        return index > 0 && index < size() && order.compare(get(index - 1), element) <= 0
                && order.compare(get(index), element) >= 0;
    }

    /// Tests whether replacing the element at the index with the given one would keep this list in sorted order:
    /// the element before the index, if any, is no greater than it, and the one after, if any, no smaller.
    ///
    /// @param index the index of the element to replace, which must be in range
    /// @param element the replacement
    /// @return `true` if replacing the element at the index keeps the list sorted
    boolean fitsAt(final int index, final E element) {
        final Comparator<? super E> order = comparator();
        return (index == 0 || order.compare(get(index - 1), element) <= 0)
                && (index == size() - 1 || order.compare(element, get(index + 1)) <= 0);
    }

    /// Returns this list's structure count, which a view by index made from it keeps, and which changes when the
    /// elements at its indexes shift: its `modCount`, for a list that is not a sub-list.
    ///
    /// @return the structure count
    int structure() {
        return modCount;
    }

    /// Returns this list's span in the indexes of its root ([#root()]): all of it, for a list that is not a sub-list.
    ///
    /// @return the span
    Span rootSpan() {
        return new Span(0, size());
    }

    /// Returns the list this one is a view of, through any number of sub-lists: itself, if it is not a sub-list.
    ///
    /// @return the root list
    AbstractSortedList<E> root() {
        return this;
    }

    /// Tests whether an element is in this list's range, for a sub-list's insertions. A list that is not a sub-list
    /// takes any element.
    ///
    /// @param e the element
    /// @return `true` if the element may be inserted
    boolean admits(final E e) {
        return true;
    }

    /// Copies the collection, refusing it if it is null (with the message `c`) or holds a null element.
    ///
    /// @param <T> the element type
    /// @param c the collection
    /// @return a copy of the collection
    static <T> List<T> nonNullCopy(final Collection<? extends T> c) {
        final List<T> copy = new ArrayList<>(Objects.requireNonNull(c, "c"));
        for (final T e : copy) {
            if (e == null) {
                throw new NullPointerException("c contains a null element");
            }
        }
        return copy;
    }

    /// Returns the index of an element equal to the object under this list's ordering, found by binary search.
    /// If several elements are equal to it, which one's index is returned is not specified.
    ///
    /// @param o the object to search for
    /// @return the index of an element equal to the object, or `-1` if there is none
    protected int anyIndexOf(final Object o) {
        if (isEmpty()) {
            return -1;
        }
        final Optional<E> e = asElementType(o);
        if (e.isPresent()) {
            int i = search(e.get());
            return Math.max(i, -1);
        }
        return -1;
    }
}
