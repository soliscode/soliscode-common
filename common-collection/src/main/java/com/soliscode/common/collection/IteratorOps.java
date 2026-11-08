package com.soliscode.common.collection;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.set.IdentitySet;

/// Static utility methods that operate on iterators. Most consume the elements they visit, and those that remove
/// elements use [Iterator#remove()].
///
/// @author evanbergstrom
/// @since 1.0.0
public final class IteratorOps {

    private IteratorOps() {
    }

    /// Returns the number of elements remaining in the iterator, consuming them.
    ///
    /// @param i the iterator
    /// @return the number of elements the iterator returned
    public static int remainingSize(final Iterator<?> i) {
        int s = 0;
        while (i.hasNext()) {
            i.next();
            s++;
        }
        return s;
    }

    /// Returns `true` if the iterator has no more elements.
    ///
    /// @param i the iterator
    /// @return `true` if the iterator has no more elements
    public static boolean isEmpty(final Iterator<?> i) {
        return !i.hasNext();
    }

    /// Removes every remaining element of the iterator.
    ///
    /// @param i the iterator
    /// @throws UnsupportedOperationException if the iterator does not support `remove`
    public static void clear(final Iterator<?> i) {
        while(i.hasNext()) {
            i.next();
            i.remove();
        }
    }

    /// Returns `true` if one of the remaining elements of the iterator equals the value, consuming the elements up
    /// to and including it.
    ///
    /// @param i the iterator
    /// @param value the value to look for
    /// @return `true` if an element equal to the value was found
    /// @throws NullPointerException if an element is `null`
    public static boolean contains(final Iterator<?> i, final Object value) {
        while (i.hasNext()) {
            if (i.next().equals(value)) {
                return true;
            }
        }
        return false;
    }

    /// Returns `true` if one of the remaining elements of the iterator is the value itself (`==`), consuming the
    /// elements up to and including it.
    ///
    /// @param i the iterator
    /// @param value the value to look for
    /// @return `true` if the value was found
    @SuppressWarnings("ReferenceEquality") // comparing by identity is what this method is for
    public static boolean containsByIdentity(final Iterator<?> i, final Object value) {
        while (i.hasNext()) {
            if (i.next() == value) {
                return true;
            }
        }
        return false;
    }

    /// Returns `true` if the remaining elements of the iterator include every element of the collection. The
    /// current implementation also removes, through the iterator, each element it finds in the collection.
    ///
    /// @param i the iterator
    /// @param c the elements to look for
    /// @return `true` if every element of the collection was found
    public static boolean containsAll(final Iterator<?> i, final Collection<?> c) {
        Collection<?> remaining = new HashSet<>(c);
        while (i.hasNext()) {
            Object e = i.next();
            if (remaining.contains(e)) {
                i.remove();
                remaining.remove(e);
            }
        }
        return remaining.isEmpty();
    }

    /// Returns `true` if the remaining elements of the iterator include every element of the collection, compared
    /// by identity. The current implementation also removes, through the iterator, each element it finds in the
    /// collection.
    ///
    /// @param i the iterator
    /// @param c the elements to look for
    /// @return `true` if every element of the collection was found
    public static boolean containsAllByIdentity(final Iterator<?> i, final Collection<?> c) {
        Collection<?> remaining = new IdentitySet<>(c);
        while (i.hasNext()) {
            Object e = i.next();
            if (remaining.contains(e)) {
                i.remove();
                remaining.remove(e);
            }
        }
        return remaining.isEmpty();
    }

    /// Removes the first remaining element of the iterator that equals the object.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @param o the object to remove
    /// @return `true` if an element was removed
    /// @throws NullPointerException if an element is `null`
    public static <E> boolean remove(final Iterator<? extends E> i, final Object o) {
        while (i.hasNext()) {
            if (i.next().equals(o)) {
                i.remove();
                return true;
            }
        }
        return false;
    }

    /// Removes every remaining element of the iterator that the collection contains.
    ///
    /// @param i the iterator
    /// @param c the elements to remove
    /// @return `true` if any element was removed
    public static boolean removeAll(final Iterator<?> i, final Collection<?> c) {
        boolean removed = false;
        while(i.hasNext()) {
            if (c.contains(i.next())) {
                i.remove();
                removed = true;
            }
        }
        return removed;
    }

    /// Removes every remaining element of the iterator that is, by identity, an element of the collection.
    ///
    /// @param i the iterator
    /// @param c the elements to remove
    /// @return `true` if any element was removed
    public static boolean removeAllByIdentity(final Iterator<?> i, final Collection<?> c) {
        final Collection<?> s = (c instanceof IdentitySet<?>) ? c : new IdentitySet<>(c);
        boolean removed = false;
        while (i.hasNext()) {
            if (s.contains(i.next())) {
                i.remove();
                removed = true;
            }
        }
        return removed;
    }

    /// Removes every remaining element of the iterator that satisfies the predicate.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @param filter the predicate that selects the elements to remove
    /// @return `true` if any element was removed
    public static <E> boolean removeIf(final Iterator<E> i,
                                       final Predicate<? super E> filter) {
        boolean removed = false;
        while (i.hasNext()) {
            if (filter.test(i.next())) {
                i.remove();
                removed = true;
            }
        }
        return removed;
    }

    /// Removes and returns the next element of the iterator.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @return the element removed, or `null` if the iterator has no more elements
    public static <E> @Nullable E removeFirst(final Iterator<E> i) {
        if (i.hasNext()) {
            E e = i.next();
            i.remove();
            return e;
        }
        return null;
    }

    /// Removes and returns the first element of the iterator that satisfies the condition. The current
    /// implementation tests only the next element.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @param condition the condition the element must satisfy
    /// @return the element removed, or `null` if none was removed
    public static <E> @Nullable E removeFirst(final Iterator<E> i, final Predicate<E> condition) {
        if (i.hasNext()) {
            E e = i.next();
            if (condition.test(e)) {
                i.remove();
                return e;
            }
        }
        return null;
    }


    /// Removes every remaining element of the iterator that the collection does not contain.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @param c the elements to keep
    /// @return `true` if any element was removed
    public static <E> boolean retainAll(final Iterator<E> i,
                                        final Collection<?> c) {
        final Collection<?> elements = CollectionOps.useFastContains(c);
        boolean removed = false;
        while (i.hasNext()) {
            if (!elements.contains(i.next())) {
                i.remove();
                removed = true;
            }
        }
        return removed;
    }

    /// Removes every remaining element of the iterator that is not, by identity, an element of the collection.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @param c the elements to keep
    /// @return `true` if any element was removed
    public static <E> boolean retainAllByIdentity(final Iterator<E> i,
                                                  final Collection<?> c) {
        final Collection<?> elements = new IdentitySet<>(c);
        boolean removed = false;
        while (i.hasNext()) {
            if (!elements.contains(i.next())) {
                i.remove();
                removed = true;
            }
        }
        return removed;
    }

    /// Removes every remaining element of the iterator that does not satisfy the predicate.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @param filter the predicate that selects the elements to keep
    /// @return `true` if any element was removed
    public static <E> boolean retainIf(final Iterator<E> i,
                                       final Predicate<? super E> filter) {
        boolean removed = false;
        while (i.hasNext()) {
            if (!filter.test(i.next())) {
                i.remove();
                removed = true;
            }
        }
        return removed;
    }

    /// Returns the next element of the iterator.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @return the next element, or `null` if the iterator has no more elements
    public static <E> @Nullable E getFirst(final Iterator<E> i) {
        if (i.hasNext()) {
            return i.next();
        }
        return null;
    }

    /// Returns the last element of the iterator. The current implementation returns it only when exactly one
    /// element remains, and `null` otherwise.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @return the last element, or `null`
    public static <E> @Nullable E getLast(final Iterator<E> i) {
        if (i.hasNext()) {
            E last = i.next();
            if (!i.hasNext()) {
                return last;
            }
        }
        return null;
    }

    /// Returns the first element of the iterator that satisfies the condition. The current implementation tests
    /// only the next element.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @param condition the condition the element must satisfy
    /// @return the element found, or `null` if none was found
    public static <E> @Nullable E findFirst(final Iterator<E> i, final Predicate<E> condition) {
        if (i.hasNext()) {
            E e = i.next();
            if (condition.test(e)) {
                return e;
            }
        }
        return null;
    }

    /// Returns the last element of the iterator that satisfies the condition. The current implementation tests
    /// only the next element.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterator
    /// @param condition the condition the element must satisfy
    /// @return the element found, or `null` if none was found
    public static <E> @Nullable E findLast(final Iterator<E> i, final Predicate<E> condition) {
        E last = null;
        if (i.hasNext()) {
            E e = i.next();
            if (condition.test(e)) {
                last = e;
            }
        }
        return last;
    }
}
