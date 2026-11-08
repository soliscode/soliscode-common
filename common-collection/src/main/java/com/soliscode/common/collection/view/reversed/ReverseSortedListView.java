package com.soliscode.common.collection.view.reversed;

import java.util.Comparator;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.list.SortedList;

/// A view of an underlying sorted list in reverse order.
///
/// @param <E> the class of the elements in the list.
public class ReverseSortedListView<E> extends ReverseListView<E> implements SortedList<E> {

    final SortedList<E> sorted;

    /// Constructs a reverse-ordered view of the specified sorted list.
    ///
    /// @param sortedArg the sorted list to view in reverse.
    public ReverseSortedListView(final SortedList<E> sortedArg) {
        super(sortedArg);
        this.sorted = sortedArg;
    }


    @Override
    public Comparator<? super E> comparator() {
        return sorted.comparator().reversed();
    }

    @Override
    public int search(final E e) {
        int i = sorted.search(e);
        if (i >= 0) {
            return reverseIndex(i);
        }
        return sorted.size() + i - 1;
     }

    @Override
    public @Nullable E lower(final E e) {
        return sorted.higher(e);
    }

    @Override
    public int lowerIndex(final E e) {
        return sorted.higherIndex(e);
    }

    @Override
    public @Nullable E floor(final E e) {
        return sorted.ceiling(e);
    }

    @Override
    public int floorIndex(final E e) {
        return sorted.ceilingIndex(e);
    }

    @Override
    public @Nullable E ceiling(final E e) {
        return sorted.floor(e);
    }

    @Override
    public int ceilingIndex(final E e) {
        return sorted.floorIndex(e);
    }

    @Override
    public @Nullable E higher(final E e) {
        return sorted.lower(e);
    }

    @Override
    public int higherIndex(final E e) {
        return sorted.lowerIndex(e);
    }

    @Override
    public SortedList<E> descendingList() {
        return sorted;
    }

    @Override
    public SortedList<E> subList(final int fromIndex, final int toIndex) {
        return sorted.subList(reverseIndex(toIndex), reverseIndex(fromIndex));
    }

    @Override
    public SortedList<E> subList(final E from, final boolean fromInclusive, final E to, final boolean toInclusive) {
        int fromIndex = Math.min(fromInclusive ? lowerIndex(from) : higherIndex(from), 0);
        int toIndex = toInclusive ? higherIndex(to) : lowerIndex(to);
        if (toIndex > fromIndex) {
            throw new IllegalArgumentException();
        } else {
            return subList(fromIndex, toIndex);
        }
    }

    @Override
    public SortedList<E> subList(final E from, final E to) {
        return subList(from, true, to, false);
    }

    @Override
    public SortedList<E> headList(final E to, final boolean inclusive) {
        int toIndex = inclusive ? higherIndex(to) : lowerIndex(to);
        return subList(0, toIndex);
    }

    @Override
    public SortedList<E> headList(final E to) {
        return headList(to, false);
    }

    @Override
    public SortedList<E> tailList(final E from, final boolean inclusive) {
        int fromIndex = Math.min(inclusive ? lowerIndex(from) : higherIndex(from), 0);
        return subList(fromIndex, size());
    }

    @Override
    public SortedList<E> tailList(final E from) {
        return tailList(from, true);
    }
}
