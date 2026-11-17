/*
 * Copyright 2024 Evan Bergstrom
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

package com.soliscode.common.collection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.SequencedCollection;
import java.util.Set;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.array.ArrayOps;
import com.soliscode.common.collection.set.IdentitySet;

/// This class consists exclusively of static utility methods that operate on or return collections.
///
/// @author evanbergstrom
/// @since 1.0.0
public final class CollectionOps {

    /// The largest collection [#useFastContains(Collection)] scans as it is; a larger one is copied to a
    /// [HashSet], since scanning a few elements costs less than copying them. The threshold has not been measured.
    private static final int MAX_SCAN_SIZE = 3;

    /// The class of the lists `Arrays.asList` returns, one of those [#isEqualsList(Collection)] accepts.
    private static final Class<?> ARRAYS_AS_LIST = Arrays.asList().getClass();

    /// The class of the lists `List.of` returns for more than 2 elements, and `Stream.toList` returns, one of those
    /// [#isEqualsList(Collection)] accepts.
    private static final Class<?> LIST_OF = List.of(1, 2, 3).getClass();

    private CollectionOps() {
    }

    // Collection operations

    /// Returns the number of elements in this iterable.  If this iterable contains more than `Integer.MAX_VALUE`
    /// elements, returns `Integer.MAX_VALUE`.
    ///
    /// @param i The iterable.
    /// @return the number of elements in this iterable.
    public static int size(final Iterable<?> i) {
        if (i instanceof Collection<?> c) {
            return c.size();
        } else {
            return IteratorOps.remainingSize(i.iterator());
        }
    }

    /// Returns `true` if the iterable contains no elements.
    ///
    /// @param i The iterable.
    /// @return `true` if the iterable contains no elements, `false` otherwise.
    public static boolean isEmpty(final Iterable<?> i) {
        if (i instanceof Collection<?> c) {
            return c.isEmpty();
        } else {
            return IteratorOps.isEmpty(i.iterator());
        }
    }

    /// Returns an array containing the elements of the iterable, in iteration order, as
    /// [Collection#toArray()] does.
    ///
    /// @param iterable the iterable
    /// @return an array of the elements
    public static Object[] toArray(final Iterable<?> iterable) {
        if (iterable instanceof Collection<?> collection) {
            return collection.toArray();
        } else {
            final Object[] array = new Object[size(iterable)];
            ArrayOps.fill(array, iterable.iterator());
            return array;
         }
    }

    /// Returns an array containing the elements of the iterable, in iteration order, as
    /// [Collection#toArray(Object\[\])] does: the given array if it is large enough, otherwise a new array of the
    /// same component type.
    ///
    /// @param <T> the component type of the array
    /// @param iterable the iterable
    /// @param array the array to fill, if it is large enough
    /// @return an array of the elements
    @SuppressWarnings("unchecked")
    public static <T> T[] toArray(final Iterable<T> iterable, final T[] array) {
        if (iterable instanceof Collection<?> collection) {
            return collection.toArray(array);
        } else {
            T[] result = array;
            int length = size(iterable);
            if (array.length < length) {
                result = (T[])java.lang.reflect.Array.newInstance(array.getClass().getComponentType(), length);
            }

            int end = ArrayOps.fill(result, iterable.iterator());
            if (end < result.length) {
                if (end < array.length) {
                    result[end] = null;
                }
            }
            return result;
        }
    }

    /// Returns `true` if this iterable contains the specified element. Returns `true` if and only if this
    /// iterable contains at least one element `e` such that `Objects.equals(o, e)`.
    ///
    /// @param i The iterable.
    /// @param o element whose presence in this iterable is to be tested
    /// @return {@code true} if this iterable contains the specified element, `false` otherwise.
    /// @throws ClassCastException if the type of the specified element is incompatible with this collection
    /// @throws NullPointerException if the specified element is null and this iterable does not permit null elements
    public static boolean contains(final Iterable<?> i, final Object o) {
        if (i instanceof Collection<?> c) {
            return c.contains(o);
        } else {
            return IteratorOps.contains(i.iterator(), o);
        }
    }

    /// Returns `true` if this iterable contains the specified element. Returns `true` if and only if this
    /// iterable contains this element by identity.
    ///
    /// @param i The iterable.
    /// @param o element whose presence in this iterable is to be tested
    /// @return `true` if this iterable contains the specified element, `false` otherwise.
    /// @throws ClassCastException if the type of the specified element is incompatible with this collection
    /// @throws NullPointerException if the specified element is null and this iterable does not permit null elements
    public static boolean containsByIdentity(final Iterable<?> i, final Object o) {
        if (i instanceof IdentitySet<?> identity) {
            return identity.contains(o);
        }
        return IteratorOps.containsByIdentity(i.iterator(), o);
    }

    /// Returns `true` if the iterable contains every element of the collection.
    ///
    /// @param iterable the iterable
    /// @param c the elements to look for
    /// @return `true` if the iterable contains every element of the collection
    public static boolean containsAll(final Iterable<?> iterable, final Collection<?> c) {
        if (iterable instanceof Collection<?> collection) {
            return collection.containsAll(c);
        }
        return IteratorOps.containsAll(iterable.iterator(), c);
    }

    /// Returns `true` if the iterable contains every element of the collection, compared by identity.
    ///
    /// @param iterable the iterable
    /// @param c the elements to look for
    /// @return `true` if the iterable contains, by identity, every element of the collection
    public static boolean containsAllByIdentity(final Iterable<?> iterable, final Collection<?> c) {
        if (iterable instanceof IdentitySet<?> identity) {
            return identity.containsAll(c);
        }
        Collection<?> remaining = new IdentitySet<>(c);
        for(final Object e : iterable) {
            remaining.remove(e);
        }
        return remaining.isEmpty();
    }

    /// Removes one element of the iterable that equals the object.
    ///
    /// @param iterable the iterable
    /// @param o the object to remove
    /// @return `true` if an element was removed
    public static boolean remove(final Iterable<?> iterable, final Object o) {
        if (iterable instanceof Collection<?> collection) {
            return collection.remove(o);
        }
        return  IteratorOps.remove(iterable.iterator(), o);
    }

    /// Removes every element of the iterable that the collection contains.
    ///
    /// @param iterable the iterable
    /// @param c the elements to remove
    /// @return `true` if the iterable was modified
    public static boolean removeAll(final Iterable<?> iterable, final Collection<?> c) {
        if (iterable instanceof Set<?> set) {
            // AbstractSet.removeAll chooses how to remove by comparing the sizes, and a copy without the
            // duplicates could change its choice, and so its answer for a set that does not compare by equals.
            return set.removeAll(c);
        }
        final Collection<?> elements = useFastContains(c);
        if (iterable instanceof Collection<?> collection) {
            return collection.removeAll(elements);
        }
        return IteratorOps.removeAll(iterable.iterator(), elements);
    }

    /// Removed all the elements in a collection that have the same identity as the elements in another collection.
    /// @param iterable the iterable to remove the elements from
    /// @param c the collection of elements to remove.
    /// @return `true` if the collection was modified, `false` otherwise.
    public static boolean removeAllByIdentity(final Iterable<?> iterable,
                                              final Collection<?> c) {
        if (iterable instanceof IdentitySet<?> identity) {
            // IdentitySet.removeAll asks c's contains, which compares by equals.
            boolean modified = false;
            for (final Object o : c) {
                modified |= identity.remove(o);
            }
            return modified;
        }
        return IteratorOps.removeAllByIdentity(iterable.iterator(), c);
    }

    /// Removes every element of the iterable that satisfies the predicate.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @param filter the predicate that selects the elements to remove
    /// @return `true` if the iterable was modified
    public static <E> boolean removeIf(final Iterable<E> iterable,
                                       final Predicate<? super E> filter) {
        if (iterable instanceof Collection<E> collection) {
            return collection.removeIf(filter);
        }
        return IteratorOps.removeIf(iterable.iterator(), filter);
    }

    /// Removes every element of the iterable that the collection does not contain.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @param c the elements to keep
    /// @return `true` if the iterable was modified
    public static <E> boolean retainAll(final Iterable<E> iterable,
                                        final Collection<?> c) {
        if (iterable instanceof Collection<E> collection) {
            return collection.retainAll(useFastContains(c));
        }
        return IteratorOps.retainAll(iterable.iterator(), c);
    }

    /// Removes every element of the iterable that does not satisfy the predicate.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @param filter the predicate that selects the elements to keep
    /// @return `true` if the iterable was modified
    public static <E> boolean retainIf(final Iterable<E> iterable,
                                       final Predicate<? super E> filter) {
        if (iterable instanceof Collection<E> collection) {
            return collection.removeIf(Predicate.not(filter));
        }
        return IteratorOps.retainIf(iterable.iterator(), filter);
    }

    // SequencedCollection operations

    /// Returns the first element of the iterable.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @return the first element; for an iterable that is not a [SequencedCollection], `null` if it is empty
    /// @throws java.util.NoSuchElementException if the iterable is an empty [SequencedCollection]
    public static <E> @Nullable E getFirst(final Iterable<E> iterable) {
        if (iterable instanceof SequencedCollection<E> sequenced) {
            return sequenced.getFirst();
        }
        return IteratorOps.getFirst(iterable.iterator());
    }

    /// Returns the last element of the iterable.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @return the last element; for an iterable that is not a [SequencedCollection], the result of
    ///         [IteratorOps#getLast(java.util.Iterator)]
    /// @throws java.util.NoSuchElementException if the iterable is an empty [SequencedCollection]
    public static <E> @Nullable E getLast(final Iterable<E> iterable) {
        if (iterable instanceof SequencedCollection<E> sequenced) {
            return sequenced.getLast();
        }
        return IteratorOps.getLast(iterable.iterator());
    }

    /// Removes and returns the first element of the iterable.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @return the element removed; for an iterable that is not a [SequencedCollection], `null` if it is empty
    /// @throws java.util.NoSuchElementException if the iterable is an empty [SequencedCollection]
    public static <E> @Nullable E removeFirst(final Iterable<E> iterable) {
        if (iterable instanceof SequencedCollection<E> sequenced) {
            return sequenced.removeFirst();
        }
        return IteratorOps.removeFirst(iterable.iterator());
    }

    // other operations

    /// Returns the first element of the iterable that satisfies the condition, as
    /// [IteratorOps#findFirst(java.util.Iterator, Predicate)] finds it.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @param condition the condition the element must satisfy
    /// @return the element found, or `null` if none was found
    public static <E> @Nullable E findFirst(final Iterable<E> iterable, final Predicate<E> condition) {
        return IteratorOps.findFirst(iterable.iterator(), condition);
    }

    /// Returns the last element of the iterable that satisfies the condition: for a [SequencedCollection], the
    /// first one found in its reversed order; otherwise as [IteratorOps#findLast(java.util.Iterator, Predicate)]
    /// finds it.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @param condition the condition the element must satisfy
    /// @return the element found, or `null` if none was found
    public static <E> @Nullable E findLast(final Iterable<E> iterable, final Predicate<E> condition) {
        if (iterable instanceof SequencedCollection<E> sequenced) {
            return findFirst(sequenced.reversed(), condition);
        }
        return IteratorOps.findLast(iterable.iterator(), condition);
    }

    /// Removes and returns the first element of the iterable that satisfies the condition, as
    /// [IteratorOps#removeFirst(java.util.Iterator, Predicate)] finds it.
    ///
    /// @param <E> the type of the elements
    /// @param iterable the iterable
    /// @param condition the condition the element must satisfy
    /// @return the element removed, or `null` if none was removed
    public static <E> @Nullable E removeFirst(final Iterable<E> iterable, final Predicate<E> condition) {
        return IteratorOps.removeFirst(iterable.iterator(), condition);
    }


    // internal operations

    /// Returns a collection with the elements of `c` whose `contains` is fast, for a caller that calls it once
    /// for each of many elements: a [HashSet] copy of `c` if [#isEqualsList(Collection)] accepts it and it holds
    /// more than [#MAX_SCAN_SIZE] elements, or else `c` itself. Those lists answer `contains` by `equals`, so the
    /// copy answers as `c` would for elements whose `equals` and `hashCode` agree, but that it answers `false` for
    /// `null` where `List.of`'s list throws `NullPointerException`.
    ///
    /// @param <E> the type of the elements
    /// @param c the collection
    /// @return `c`, or a hash set of its elements
    static <E> Collection<E> useFastContains(final Collection<E> c) {
        if (c.size() > MAX_SCAN_SIZE && isEqualsList(c)) {
            return new HashSet<>(c);
        }
        return c;
    }

    /// Returns `true` if `c` is one of the JDK's lists whose `contains` is `equals`: an [ArrayList], a
    /// [LinkedList], or a list from `Arrays.asList`, `List.of` or `Stream.toList`, of exactly that class. A list of
    /// another class may answer `contains` by its own rule (a `SortedArrayList` by its comparator), which a hash set
    /// would change.
    ///
    /// @param c the collection
    /// @return `true` if `c`'s `contains` is known to be `equals`
    private static boolean isEqualsList(final Collection<?> c) {
        final Class<?> type = c.getClass();
        return type == ArrayList.class || type == LinkedList.class || type == ARRAYS_AS_LIST || type == LIST_OF;
    }
}
