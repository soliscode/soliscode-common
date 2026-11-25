/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.list;

import java.util.Comparator;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.Sorted;

/// A [List] that further provides a _total ordering_ on its elements. The map is ordered according to
/// the [natural ordering][Comparable] of its keys, or by a [Comparator] typically provided at sorted map
/// creation time. Several additional operations are provided to take advantage of the ordering.
///
/// All elements inserted into a sorted list must implement the `Comparable` interface (or be accepted by the
/// specified comparator).  Furthermore, all such elements must be _mutually comparable_:
/// `e1.compareTo(e2)` (or `comparator.compare(e1, e2)`) must not throw a `ClassCastException` for
/// any elements `e1` and `e2` in the sorted map.  Attempts to violate this restriction will cause the
/// offending method or constructor invocation to throw a `ClassCastException`.
///
/// Note that the ordering maintained by a sorted list (whether an explicit comparator is provided) must be
/// _consistent with equals_ if the sorted list is to correctly implement the `List` interface.  (See
/// the `Comparable` interface or `Comparator` interface for a precise definition of _consistent
/// with equals_.)  This is so because the `List` interface is defined in terms of the `equals`
/// operation, but a sorted list performs all element comparisons using either its `compareTo` or `equals`
/// methods, so two keys that are deemed equal by either of these method are, from the standpoint of the sorted list,
/// equal.
///
/// **Note**: several methods return a sublist with restricted element ranges. Such ranges are
/// _half-open_, that is, they include their low endpoint but not their high endpoint (where applicable).
/// If you need a _closed range_ (which includes both endpoints), and the element type allows for calculation
/// of the successor of a given element, merely request the sub-range from `lowEndpoint` to
/// `successor(highEndpoint)`.  For example, suppose that `l` is a list whose elements are strings. The
/// following idiom obtains a view containing all the elements in `m` whose value is between `low` and
/// `high`, inclusive:
/// ```java
///   SortedList<String> sub = l.subList(low, high + "\0");
/// ```
/// A similar technique can be used to generate an _open range_ (which contains neither endpoint).  The
/// following idiom obtains a view containing all the elements in `l` whose elements are between `low`
/// and `high`, exclusive:
/// ```java
///   SortedList<String, V> sub = l.subList(low + "\0", high);
/// ```
/// A `SortedList` supports navigation methods returning the closest matches for given search targets.
/// Methods [#lower], [#floor], [#ceiling], and [#higher] return elements less than,
/// less than or equal, greater than or equal, and greater than a given value, returning `null` if there is no
/// such element.  Similarly, methods [#lowerIndex], [#floorIndex], [#ceilingIndex], and
/// [#higherIndex] return only the associated indices. all these methods are designed for locating, not
/// traversing entries.
/// #API Spec
/// All general-purpose sorted list implementation classes should provide two version of each constructor:
///     - A constructor which creates a list sorted according to the natural ordering of its keys.
///     - A constructor which creates a list sorted according to the comparator provided as an argument of type
///       `Comparator`.
///
/// It is not possible to enforce this recommendation though as required constructors cannot be specified by
/// interfaces.
/// All classes that implement `SortedList` will violate the contract of the `List>` interface that:
/// "The user of this interface has precise control over where in the list each element is inserted.".
/// Implementations of `SortedList` must maintain the ordering of the elements, so insertion of any elements
/// at a specific index must be able to insert the element at a position consistent with this ordering regardless
/// of the index provided as an argument. This applies to the following methods from the `List` interface:
///  - [#add(int,Object)]
///  - [#addAll(int,Collection)]
///  - [#set(int,Object)]
///
/// The consequence of this is that algorithms that insert or modify elements at an index and then access the
/// element at that index may not (and in most cases will not) get the same element value back that was just
/// provided.
/// Even though these methods should not blindly insert the elements at the index provided, they should check if
/// the index is the correct position (before performing a search) and insert the element there if it is, reducing
/// the complexity for insertions at the correct index to _constant time_. This should also be true for the
/// methods that insert the element at the tail of the list:
///  - [#add(Object)]
///  - [#addAll(Collection)]
///
/// The list iterators, from [#listIterator()] and [#listIterator(int)], should not support `set` and `add`, which
/// [java.util.ListIterator] makes optional: an element stored at the iterator's position would have to move to keep
/// the order, and the iterator's position would then be wrong. They should support `remove`. [AbstractSortedList]'s,
/// and so those of [SortedArrayList] and its views, throw [UnsupportedOperationException] for `set` and `add`.
///
/// **API Note**
///
/// The choice to have `SortedList` extend the `List` interface despite the violation of the contract
/// for `List` pertaining to insertion is motivated by the number of methods that exist that support arguments
/// of type `List`. The vast majority of these methods will work as designed with sorted lists and declining to
/// implement the `List` interface would require alternate implementations of all these methods. If we were
/// to create an additional list-like interface for sorted list to implement, the versions of the insertion methods
/// that allow an index to be provided would still be useful as a hint to improve performance in some cases. That
/// would leave the documented contract as the only difference between the APIs, which seems like a very small
/// benefit for losing compatibility with the `List` interface.
///
/// @param <E> the type of elements in this list
/// @author evanbergstrom
/// @see List
/// @see Sorted
/// @see Comparator
/// @see Comparable
/// @since 1.0.0
public interface SortedList<E> extends List<E>, Sorted<E> {

    // Methods from the Collection interface

    /// {@inheritDoc}
    /// #API Spec
    /// Classes that implement `SortedList` should provide implementations of the `contains` method
    /// that run in _logarithmic time_ (O(log n)).
    ///
    /// @throws ClassCastException if the type of the specified element is incompatible with this list (optional)
    /// @throws NullPointerException if the specified element is null and this list does not permit null elements
    ///         (optional)
    @Override
    boolean contains(Object o);

    // Methods from the List Interface

    /// The sort method from the `List` API is not supported by the `SortedList` interface. If it is
    /// called with any comparator that is not equal to the comparator from the list it will throw and
    /// [UnsupportedOperationException].
    ///
    /// @param c the `Comparator` used to compare list elements.
    /// @throws UnsupportedOperationException unless the comparator passed as an argument is the same as the
    ///         comparator used by the list.
    @Override
    default void sort(final Comparator<? super E> c) {
        if (!c.equals(comparator())) {
            throw new UnsupportedOperationException();
        }
    }

    // Methods from the SortedList Interface



    /// Returns the comparator that is used to maintain the order of the list.
    /// #API Spec
    /// This must be the comparator that is used to maintain the ordering of the elements in the collection.
    ///
    /// @return the comparator.
    @Override
    Comparator<? super E> comparator();

    /// Searches the specified list for the specified object. If the list contains multiple elements equal to the
    /// specified object, there is no guarantee which one will be found.
    ///
    /// @param e the value to search for.
    /// @return the index of the search key, if it is contained in the list; otherwise,
    ///         <code>(-(_insertion point_) - 1)</code>.  The _insertion point_ is defined as the point at
    ///         which the key would be inserted into the list: the index of the first element greater than the key,
    ///         or `list.size()` if all elements in the list are less than the specified key.  Note that this
    ///         guarantees that the return value will be &gt;= 0 if and only if the key is found.
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the map
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    int search(E e);

    /// Returns the greatest element strictly less than the given value, or `null` if there is
    /// no such element.
    ///
    /// @param e the value
    /// @return an element with the greatest value less than `e`, or `null` if there is no such element
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the list
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    @Nullable E lower(E e);

    /// Returns the index of the greatest element strictly less than the given value, or `-1` if there is no
    /// such element.
    ///
    /// @param e the value
    /// @return the index of the greatest element less than `e`, or `-1` if there is no such element
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the map
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    int lowerIndex(E e);

    /// Returns the greatest element less than or equal to the given value, or `null` if there
    /// is no such element.
    ///
    /// @param e the value
    /// @return an element with the greatest value less than or equal to `e`, or `null` if there is no
    ///         such element
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the list
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    @Nullable E floor(E e);

    /// Returns the index of the greatest element less than or equal to the given value, or `-1` if there is no
    /// such element.
    ///
    /// @param e the value
    /// @return the index of the greatest element less than or equal to `e`, or `-1` if there is no such
    ///         element
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the map
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    int floorIndex(E e);

    /// Returns the least element greater than or equal to the given value, or `null` if there is no
    /// such element.
    ///
    /// @param e the value
    /// @return an element with the least value greater than or equal to `e`, or `null` if there is no
    ///         such element
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the list
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    @Nullable E ceiling(E e);

    /// Returns the index of least element greater than or equal to the given value, or `size()` if there is
    /// no such element.
    ///
    /// @param e the value
    /// @return the index of the least element greater than or equal to `e`, or `size()` if there is
    ///         no such element
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the list
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    int ceilingIndex(E e);

    /// Returns the least element strictly greater than the given value, or `null` if there is no such element.
    ///
    /// @param e the value
    /// @return the least element with the value strictly greater than `e`, or `null` if there is no
    ///         such element
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the list
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    @Nullable E higher(E e);

    /// Returns the index of least element strictly greater than the given value, or `size()` if there is
    /// no such element.
    ///
    /// @param e the value
    /// @return the index of the least element strictly greater than `e`, or `size()` if there is
    ///         no such element
    /// @throws ClassCastException if the specified value cannot be compared with the elements currently in the list
    /// @throws NullPointerException if the specified value is null and this list does not permit null elements
    int higherIndex(E e);

    /// Returns a reverse order view of the elements contained in this list. The descending list is backed by this
    /// list, so changes to the list are reflected in the descending list, and vice versa.  If either list is
    /// modified while an iteration over a collection view of either list is in progress the results of the iteration
    /// are undefined.
    ///
    /// The expression `l.descendingList().descendingList()` returns a view of `l` essentially equivalent
    /// to `l`.
    ///
    /// @return a reverse order view of this list
    SortedList<E> descendingList();

    /// Returns a view of the portion of this list from `fromIndex`, inclusive, to `toIndex`, exclusive, as
    /// [List#subList] does. Changes made through the view are reflected in it: it grows with the elements added
    /// through it, and shrinks with those removed.
    ///
    /// An element inserted through the view goes where it keeps this list sorted, inside the view. The view
    /// therefore takes only an element that fits between the elements of this list just outside it (one equal to
    /// either of them included), and throws `IllegalArgumentException` for any other, leaving both lists unchanged;
    /// `set` through it does the same.
    ///
    /// The view is _fail-fast_, as `ArrayList`'s is: after a structural change to this list made other than through
    /// it, its methods that read or change its elements, and those of the views and iterators made from it, throw
    /// [java.util.ConcurrentModificationException], on a best-effort basis. A replacement in place, by `set`, is not
    /// a structural change. This holds for a list that counts its structural changes, as [SortedArrayList] does
    /// ([AbstractSortedList#subList(int, int)]).
    ///
    /// @param fromIndex low endpoint (inclusive) of the view
    /// @param toIndex high endpoint (exclusive) of the view
    /// @return a view of the specified range within this list
    /// @throws IndexOutOfBoundsException if `fromIndex < 0`, `toIndex > size()` or `fromIndex > toIndex`
    @Override
    SortedList<E> subList(int fromIndex, int toIndex);

    /// Returns a view of the portion of this list whose keys range from `from` to `to`.  If `from`
    /// and `to` are equal, the returned list is empty unless `fromInclusive` and `toInclusive` are
    /// both true.  The returned list is backed by this list, so changes in the returned list are reflected in this
    /// list, and vice versa.  The returned list supports all optional list operations that this list supports.
    ///
    /// The returned list will throw an `IllegalArgumentException` on an attempt to insert an element outside
    /// its range, or to construct a subList either of whose endpoints lie outside its range; so does `set` through
    /// it.
    ///
    /// The view keeps its bounds, not its indexes: whether this list changes through it or not, it holds this list's
    /// elements in its range, as `TreeSet.subSet` does. Its iterators are _fail-fast_: after a structural change to
    /// this list made other than through them, or a replacement in place that moves an element across the view's
    /// bounds, they throw [java.util.ConcurrentModificationException], on a best-effort basis. So are the views made
    /// from it by index. This holds for a list that counts its changes, as [SortedArrayList] does
    /// ([AbstractSortedList#subList(int, int)]); the views by element of `subList(E, E)`, `headList` and `tailList`
    /// do the same.
    ///
    /// @param from low endpoint of the elements in the returned list
    /// @param fromInclusive `true` if the low endpoint is to be included in the returned view
    /// @param to high endpoint of the elements in the returned list
    /// @param toInclusive `true` if the high endpoint is to be included in the returned view
    /// @return a view of the portion of this list whose elements range from `from` to `to`
    /// @throws ClassCastException if `from` and `to` cannot be compared to one another using this list's
    ///         comparator (or, if the list has no comparator, using natural ordering). Implementations may, but are
    ///         not required to, throw this exception if `from` or `to` cannot be compared to elements
    ///         currently in the map.
    /// @throws NullPointerException if `from` or `to` is null and this list does not permit null elements
    /// @throws IllegalArgumentException if `from` is greater than `to`; or if this list itself has a
    ///         restricted range, and `from` or `to` lies outside the bounds of the range.
    SortedList<E> subList(E from, boolean fromInclusive, E to, boolean toInclusive);

    /// Returns a view of the portion of list map whose elements range from `from`, inclusive, to `to`,
    /// exclusive.  (If `from` and `to` are equal, the returned list is empty.)  The returned list is
    /// backed by this list, so changes in the returned list are reflected in this list, and vice versa. The returned
    /// list supports all optional list operations that this list supports.
    /// The returned list will throw an `IllegalArgumentException` on an attempt to insert an element outside
    /// its range; so does `set` through it.
    ///
    /// @param from low endpoint (inclusive) of the elements in the returned list
    /// @param to high endpoint (exclusive) of the elements in the returned list
    /// @return a view of the portion of this list whose elements range from`from`, inclusive, to `to`,
    ///         exclusive
    /// @throws ClassCastException if `from` and `to` cannot be compared to one another using this list's
    ///         comparator (or, if the list has no comparator, using natural ordering). Implementations may, but are
    ///         not required to, throw this exception if `from` or `to` cannot be compared to elements
    ///         currently in the list.
    /// @throws NullPointerException if `from` or `to` is null.
    /// @throws IllegalArgumentException if `from` is greater than `to`; or if this list itself has a
    ///         restricted range, and `from` or `to` lies outside the bounds of the range.
    SortedList<E> subList(E from, E to);

    /// Returns a view of the portion of this list whose elements are less than (or equal to, if `inclusive` is
    /// true) `to`.  The returned list is backed by this list, so changes in the returned list are reflected
    /// in this list, and vice versa.  The returned list supports all optional list operations that this list supports.
    ///
    /// The returned list will throw an `IllegalArgumentException` on an attempt to insert an element outside
    /// its range; so does `set` through it.
    ///
    /// @param to high endpoint of the elements in the returned map.
    /// @param inclusive `true` if the high endpoint is to be included in the returned view.
    /// @return a view of the portion of this list whose elements are less than (or equal to, if `inclusive` is
    ///         true) `to`.
    /// @throws ClassCastException if `to` is not compatible with this list's comparator (or, if the list has no
    ///         comparator, if `to` does not implement [Comparable]). Implementations may, but are not
    ///         required to, throw this exception if `to` cannot be compared to elements currently in the list.
    /// @throws NullPointerException if `to` is null and this list does not permit null elements.
    /// @throws IllegalArgumentException if this list itself has a restricted range, and `to` lies outside the
    ///         bounds of the range.
    SortedList<E> headList(E to, boolean inclusive);

    /// Returns a view of the portion of this list whose elements are strictly less than `to`.  The returned
    /// list is backed by this list, so changes in the returned list are reflected in this list, and vice versa.
    /// The returned list supports all optional list operations that this list supports.
    /// The returned list will throw an `IllegalArgumentException` on an attempt to insert an element
    /// outside its range; so does `set` through it.
    ///
    /// @param to high endpoint (exclusive) of the elements in the returned list
    /// @return a view of the portion of list map whose elements are strictly less than `to`
    /// @throws ClassCastException if `to` is not compatible with this list's comparator (or, if the list has
    ///         no comparator, if `to` does not implement [Comparable]). Implementations may, but are
    ///         not required to, throw this exception if `to` cannot be compared to elements currently in the
    ///         map.
    /// @throws NullPointerException if `to` is null and this list does not permit null keys
    /// @throws IllegalArgumentException if this list itself has a restricted range, and `to` lies outside
    ///         the bounds of the range.
    SortedList<E> headList(E to);

    /// Returns a view of the portion of this list whose keys are greater than (or equal to, if `inclusive` is
    /// true) `from`.  The returned list is backed by this list, so changes in the returned list are reflected
    /// in this list, and vice versa.  The returned list supports all optional list operations that this list supports.
    /// The returned list will throw an `IllegalArgumentException` on an attempt to insert an element outside
    /// its range; so does `set` through it.
    ///
    /// @param from low endpoint of the elements in the returned list
    /// @param inclusive `true` if the low endpoint is to be included in the returned view
    /// @return a view of the portion of this list whose elements are greater than (or equal to, if `inclusive`
    ///         is true) `from`
    /// @throws ClassCastException if `from` is not compatible with this map's comparator (or, if the list has
    ///         no comparator, if `from` does not implement [Comparable]). Implementations may, but are
    ///         not required to, throw this exception if `from` cannot be compared to elements currently in the
    ///         list.
    /// @throws NullPointerException if `from` is null and this list does not permit null elements.
    /// @throws IllegalArgumentException if this list itself has a restricted range, and `from` lies outside
    ///         the bounds of the range.
    SortedList<E> tailList(E from, boolean inclusive);

    /// Returns a view of the portion of this list whose elements are greater than or equal to `from`. The
    /// returned list is backed by this list, so changes in the returned list are reflected in this list, and
    /// vice versa. The returned list supports all optional list operations that this list supports.
    ///
    /// The returned list will throw an `IllegalArgumentException` on an attempt to insert an element
    /// outside its range; so does `set` through it.
    ///
    /// @param from low endpoint (inclusive) of the elements in the returned list
    /// @return a view of the portion of this list whose elements are greater than or equal to `from`
    /// @throws ClassCastException if `from` is not compatible with this list's comparator (or, if the list
    ///         has no comparator, if `from` does not implement [Comparable]). Implementations may,
    ///         but are not required to, throw this exception if `from` cannot be compared to elements
    ///         currently in the list.
    /// @throws NullPointerException if `from` is null and this list does not permit null elements
    /// @throws IllegalArgumentException if this list itself has a restricted range, and `from` lies outside
    ///         the bounds of the range
    SortedList<E> tailList(E from);
}
