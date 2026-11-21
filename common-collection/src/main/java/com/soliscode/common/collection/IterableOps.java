/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.jspecify.annotations.Nullable;

/// This class consists exclusively of static methods that operate on or return iterables.
///
/// The methods of this class all throw a [NullPointerException] if the iterables or class objects provided to
/// them are `null`.
///
/// @author evanbergstrom
/// @since 1.0.0
public final class IterableOps {

    private IterableOps() {
    }


    /// Returns a stream of the elements of the iterable, made from its spliterator.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterable
    /// @param parallel `true` for a parallel stream, `false` for a sequential one
    /// @return a stream of the elements
    public static <E> Stream<E> stream(final Iterable<E> i, final boolean parallel) {
        return  StreamSupport.stream(i.spliterator(), parallel);
    }

    /// Returns an iterable with no elements.
    ///
    /// @param <E> the type of the elements
    /// @return an empty iterable
    public static <E> Iterable<E> empty() {
        return new EmptyIterable<>();
    }

    private static final class EmptyIterable<E> implements Iterable<E> {
        @Override
        public Iterator<E> iterator() {
            return Collections.emptyIterator();
        }
    }


    /// Returns the first element of the iterable that satisfies the condition.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @param condition the condition the element must satisfy
    /// @return the first element that satisfies the condition, or `null` if there is none
    public static <E> @Nullable E findFirst(final Iterable<E> iterable, final Predicate<E> condition) {
        for (final E e : iterable) {
            if (condition.test(e)) {
                return e;
            }
        }
        return null;
    }

    /// Removes and returns the first element of the iterable that satisfies the condition.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @param condition the condition the element must satisfy
    /// @return the element removed, or `null` if no element satisfies the condition
    /// @throws UnsupportedOperationException if the iterable's iterator does not support `remove`
    public static <E> @Nullable E pollFirst(final Iterable<E> iterable, final Predicate<E> condition) {
        Iterator<E> i = iterable.iterator();
        while(i.hasNext()) {
            E e = i.next();
            if (condition.test(e)) {
                i.remove();
                return e;
            }
        }
        return null;
    }



    /// Returns the iterable as a collection: the iterable itself if it is a [Collection], otherwise a new
    /// [ArrayList] of its elements.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterable
    /// @return a collection of the elements
    public static <E> Collection<E> asCollection(final Iterable<E> i) {
        if (i instanceof Collection) {
            return (Collection<E>) i;
        } else {
            Collection<E> s = new ArrayList<>();
            i.forEach(s::add);
            return s;
        }
    }

    /// Returns the iterable as a set: the iterable itself if it is a [Set], otherwise a new [HashSet] of its
    /// elements.
    ///
    /// @param <E> the type of the elements
    /// @param i the iterable
    /// @return a set of the elements
    public static <E> Set<E> asSet(final Iterable<E> i) {
        if (i instanceof Set) {
            return (Set<E>) i;
        } else {
        Set<E> s = new HashSet<>();
            i.forEach(s::add);
            return s;
        }
    }
}
