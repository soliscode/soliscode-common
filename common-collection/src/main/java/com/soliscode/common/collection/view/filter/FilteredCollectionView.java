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

package com.soliscode.common.collection.view.filter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.Iterator;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.soliscode.common.collection.array.ArrayOps;
import com.soliscode.common.core.util.Preconditions;

/// Returns a filtered view of the specified collection. Query operations on the returned collection "read through"
/// to the specified collection, filtering out any elements that do not satisfy the filter. write operation will write
/// through to the underlying collection. Any attempts to write an element that does not satisfy the filter will result
/// in an [IllegalArgumentException] being thrown. Any exceptions thrown by the filter will be relayed to the caller of
/// the view method.
///
/// When creating a filtered collection, the [Views][com.soliscode.common.collection.view.Views] utility class
/// should be used:
/// ```java
///     Collection<T> filtered = Views.filteredCollection(underlying, filter);
/// ```
/// If the goal is to perform an operation on the filtered collection rather than pass it along to another method, it
/// may be more efficient to use a filtered stream:
/// ```java
///    underlying.stream.filter(filter).forEach(...);
/// ```
/// There are some methods (_i.e._ `size`, `isEmpty`, `clear`) that might be _constant time_ operations on the
/// underlying collection, that will take _linear time_ in the filtered collection because of the need to apply the
/// filter to the elements.
///
/// If the filtered collection should support null elements, the underlying collection will need to support null
/// elements _and_ the filter will need to accept null values. The returned collection will be serializable if the
/// specified collection and filter are both serializable.
///
/// @param <E> the class of the elements in the collection being filtered.
/// @author evanbergstrom
/// @since 1.0
public class FilteredCollectionView<E> extends FilteredIterableView<E> implements Collection<E>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /// The underlying collection that this view filters.
    private final Collection<E> collection;

    /// Constructs a filtered view of the specified collection using the provided predicate.
    ///
    /// @param collectionArg the collection that will be filtered
    /// @param filter the filter that the collection elements must satisfy.
    /// @throws NullPointerException if the specified collection or filter is null
    public FilteredCollectionView(final Collection<E> collectionArg,
                                  final Predicate<? super E> filter) {
        super(collectionArg, filter);
        this.collection = collectionArg;
    }

    /// Returns the number of elements in this collection that pass the filter.  If this collection
    /// contains more than `Integer.MAX_VALUE` elements, returns `Integer.MAX_VALUE`.
    /// ```java
    /// Collection<Integer> integers = List.of(1,2,3,4,5,6);
    /// Collection<Integer> evenOnly = CollectionOps.filteredCollection(integers, Predicates.even());
    /// int allSize = integers.size() // allSize = 6;
    /// int evenSize = evenOnly.size();  // evenSize = 3
    /// ```
    /// @return the number of elements in this collection that pass the filter
    /// @complexity _linear time_ based upon the number of elements.
    @Override
    public int size() {
        //noinspection ReplaceInefficientStreamCount
        return (int) stream().count();
    }

    /// Returns `true` if this collection contains no elements that satisfy the filter.
    /// ```java
    /// Collection<Integer> integers = List.of(1,2,3,4,5,6);
    /// Collection<Integer> evenOnly = CollectionOps.filteredCollection(integers, Predicates.even());
    /// integers.removeAll(List.of(2,4,6));
    /// integers.isEmpty(); // == false
    /// evenOnly.isEmpty(); // == true
    /// ```
    /// @return `true` if this filtered collection contains no elements
    /// @complexity _linear time_ based upon the number of elements.
    @Override
    public boolean isEmpty() {
        return collection.isEmpty() || stream().findFirst().isEmpty();
    }

    /// Returns `true` if the filtered collection contains the specified element. Note that this means that if  the
    /// element provided as an argument does not satisfy the filer, this method will return `false` even if the element
    /// is contained in the unfiltered underlying collection.
    /// ```java
    /// Collection<Integer> integers = List.of(1,2,3,4,5,6);
    /// Collection<Integer> evenOnly = CollectionOps.filteredCollection(integers, Predicates.even());
    /// integers.contains(3); // == true
    /// evenOnly.contains(3); // == false
    /// ```
    /// @param o element whose presence in the filtered collection is to be tested
    /// @return `true` if the filtered  collection contains the specified element.
    /// @throws ClassCastException if the type of the specified element is incompatible with the underlying collection
    /// @throws NullPointerException if the specified element is null and this collection or filter does not permit
    ///         null elements
    /// @complexity equal to the complexity of the `contains` method of the underlying collection.
    @Override
    public boolean contains(final Object o) {
        if (!applyFilter(o)) {
            return false;
        } else {
            return collection.contains(o);
        }
    }

    /// Returns an array containing the elements in the underlying  collection that satisfy the filter. If the
    /// underlying collection makes any guarantees as to what order its elements are returned by its iterator, this
    /// method must return the elements in the same order. This method will allocate a new array to return, so it will
    /// be "safe" in that no references to it are maintained by this collection.
    ///
    /// @return an array containing the elements that satisfy the filter.
    /// @complexity _linear time_ based upon the number of elements in the underlying collection.
    @Override
    public Object [] toArray() {
        //noinspection SimplifyStreamApiCallChains
        return stream().toArray();
    }

    /// Returns an array containing all the elements in this collection that satisfy the filter. If the filtered
    /// collection fits in the specified array, it is used to return the result. Otherwise, a new array is allocated
    /// with the runtime type of the specified array and the size of this collection.
    ///
    /// If this collection fits in the specified array with room to spare the element in the array immediately
    /// following the end of the collection is set to `null`.
    ///
    /// If this collection makes any guarantees as to what order its elements are returned by its iterator, this method
    /// must return the elements in the same order.
    ///
    /// @param <T> the component type of the array to contain the collection
    /// @param a the array into which the elements of this collection are to be stored, if it is big enough; otherwise,
    ///        a new array is allocated and returned.
    /// @return an array containing all the elements in this collection that satisfy the filter.
    /// @throws ArrayStoreException if the runtime type of any element in this collection is not assignable to the
    ///                             runtime component type of the specified array
    /// @throws NullPointerException if the specified array is null
    @Override
    public <T> T [] toArray(final T [] a) {
        var s = size();
        if (a.length < s) {
            //noinspection SimplifyStreamApiCallChains
            return stream().toArray(ArrayOps.generator(a));
        } else {
            ArrayOps.fill(a, this);
            if (a.length > s) {
                a[s] = null;
            }
            return a;
        }
    }

    /// Returns an array containing all the elements in this collection that satisfy the filter, using the provided
    /// `generator` function to allocate the returned array. If this collection makes any guarantees as to what order
    /// its elements are returned by its iterator, this method must return the elements in the same order.
    ///
    /// @param <T> the component type of the array to contain the collection
    /// @param generator a function which produces a new array of the desired type and the provided length
    /// @return an array containing all the elements in this collection
    /// @throws ArrayStoreException if the runtime type of any element in this collection is not assignable to the
    ///          type of the generated array
    /// @throws NullPointerException if the generator function is null
    /// @since 1.0
    @Override
    public <T> T[] toArray(final IntFunction<T[]> generator) {
        //noinspection SimplifyStreamApiCallChains
        return stream().toArray(generator);
    }

    /// Ensures that this collection contains the specified element. Returns `true` if this collection changed as a
    /// result of the call.  Returns `false` if the specified element does not satisfy the filter or is this collection
    /// does not permit duplicates and already contains the element.
    ///
    /// @param e element whose presence in this filtered collection is to be ensured.
    /// @return `true` if this collection changed as a result of the call.
    /// @throws UnsupportedOperationException if the `add` operation is not supported by the underlying collection.
    /// @throws ClassCastException if the class of the specified element prevents it from being added to the filtered
    ///         collection
    /// @throws NullPointerException if the specified element is null and the collection or the filter does not permit
    ///         null elements
    /// @throws IllegalArgumentException if some property of the element prevents it from being added to the underlying
    ///         collection.
    /// @throws IllegalStateException if the element cannot be added at this time due to insertion restrictions
    /// @see    Collection#add(Object)
    /// @complexity Equal to the complexity of the `add` method of the underlying collection.
    @Override
    public boolean add(final E e) {
        if (filter.test(e)) {
            return collection.add(e);
        } else {
            throw new IllegalArgumentException();
        }
    }

    /// Removes a single instance of the specified element from the filtered collection, if it is present.
    /// If the element to be removed does not satisfy the filter, it will not be removed even if it exists
    /// in the underlying unfiltered collection. Returns `true` if this filtered collection contained the specified
    /// element (or equivalently, if this collection changed as a result of the call).
    ///
    /// @apiNote
    /// If the filter supports `null` value inputs but the `null` values do not satisfy the filter, and the underlying
    /// collection does not support nulls, this method will return `false` rather than throw a `NullPointerException`.
    ///
    /// @param o element to be removed from this filtered collection
    /// @return `true` if an element was removed as a result of this call
    /// @throws ClassCastException if the type of the specified element is incompatible with this collection
    /// @throws NullPointerException if the specified element is null and this collection or filter does not permit
    ///         null elements.
    /// @throws UnsupportedOperationException if the `remove` operation is not supported by this collection
    /// @see Collection#remove
    @Override
    public boolean remove(final Object o) {
        if (applyFilter(o)) {
            return collection.remove(o);
        }
        return false;
    }

    /// Returns `true` if this filtered collection contains all the elements in the specified collection.
    ///
    /// @param  c collection to be checked for containment in this filtered collection
    /// @return `true` if this collection contains all the elements in the specified collection
    /// @throws ClassCastException if the types of one or more elements in the specified collection are incompatible
    ///         with this filtered collection.
    /// @throws NullPointerException if the specified collection contains one or more null elements and this collection
    ///         does not permit null elements. or if the specified collection is null.
    /// @see    #contains(Object)
    @Override
    public boolean containsAll(final Collection<?> c) {
        return c.stream().allMatch(this::contains);
    }

    /// Adds all the elements in the specified collection to this filtered collection. Only elements that satisfy the
    /// filter will be added to the collection.
    ///
    /// @param c collection containing elements to be added to this filtered collection
    /// @return `true` if this collection changed as a result of the call
    /// @throws UnsupportedOperationException if the `addAll` operation is not supported by the underlying collection
    /// @throws ClassCastException if the class of an element of the specified collection prevents it from being added
    ///         to this collection
    /// @throws NullPointerException if the specified collection contains a null element and this collection or the
    ///         filter does not permit null elements, or if the specified collection is null
    /// @throws IllegalArgumentException if some property of an element of the specified collection prevents it from
    /// being added to this collection
    /// @throws IllegalStateException if not all the elements can be added at this time due to insertion restrictions
    /// @see Collection#addAll(Collection)
    @Override
    public boolean addAll(final Collection<? extends E> c) {
        Preconditions.notNull(c);
        return collection.addAll(new FilteredCollectionView<>(c, filter));
    }

    /// Removes all of this filtered collection's elements that are also contained in the
    /// specified collection. After this call returns, this collection will contain no elements in common with the
    /// specified collection.
    ///
    /// @implNote
    /// There is not a good type-safe way to apply the filter to the elements if the specified collection due to the
    /// lack of constraints on the type of element in the collection, so instead of calling `removeAll` on the
    /// underlying collection and providing a filtered version of the specified collection, the implementation will
    /// iterate over this collection and remove ann object contained in the specified collection.
    ///
    /// @param c collection containing elements to be removed from this filtered collection
    /// @return `true` if this filtered collection changed as a result of the call
    /// @throws UnsupportedOperationException if the `removeAll` operation is not supported by the underlying collection
    /// @throws ClassCastException if the types of one or more elements in this collection are incompatible with the
    ///         specified collection.
    /// @throws NullPointerException if this collection contains one or more `null` elements and the underlying
    ///         collection or filter does not support null elements or if the specified collection is `null`.
    /// @see Iterator#remove()
    @Override
    public boolean removeAll(final Collection<?> c) {
        boolean modified = false;
        final Iterator<E> i = iterator();
        while(i.hasNext()) {
            E e = i.next();
            if (c.contains(e)) {
                i.remove();
                modified = true;
            }
        }
        return modified;
    }

    /// Removes all the elements of this collection that satisfy the filter and the given predicate. Errors or runtime
    /// exceptions thrown during iteration or by the predicate are relayed to the caller.
    ///
    /// @param otherFilter a predicate which returns `true` for elements to be removed.
    /// @return `true` if any elements were removed
    /// @throws NullPointerException if the specified filter is null.
    /// @throws UnsupportedOperationException if the `removeIf` operation is not supported by the underlying collection.
    @Override
    public boolean removeIf(final Predicate<? super E> otherFilter) {
        return collection.removeIf((E e) -> filter.test(e) && otherFilter.test(e));
    }

    /// Retains only the elements in this filtered collection that are contained in the specified collection.
    ///
    /// @param c collection containing elements to be retained in this filtered collection
    /// @return `true` if this collection changed as a result of the call
    /// @throws UnsupportedOperationException if this operation is not supported by the underlying collection
    /// @throws ClassCastException if the types of one or more elements in this collection are incompatible with the
    ///         specified collection.
    /// @throws NullPointerException if this collection contains one or more null elements and the specified collection
    ///        does not permit null elements or if the specified collection is null
    @Override
    public boolean retainAll(final Collection<?> c) {
        boolean modified = false;
        final Iterator<E> i = iterator();
        while(i.hasNext()) {
            E e = i.next();
            if (!c.contains(e)) {
                i.remove();
                modified = true;
            }
        }
        return modified;
    }

    /// Removes all the elements from this filtered collection. The filtered collection will be empty after this method
    /// returns. Only elements that satisfy the filter will be removed from the underlying collection.
    /// @throws UnsupportedOperationException if the `removeIf` operation is not supported by the underlying collection.
    @Override
    public void clear() {
        collection.removeIf(filter);
    }

    /// Returns a sequential `Stream` with this collection as its source. This will be equivalent to creating a stream
    /// on the underlying collection and then applying the filter to the stream.
    /// ```java
    /// Predicate<E> f = ...;</E>
    /// Collection<E> underlying = List.of(...);
    /// underlying.stream().filter(f);
    /// ```
    ///
    /// @return a sequential `Stream` over the elements in this filtered collection
    @Override
    public Stream<E> stream() {
        return collection.stream().filter(filter);
    }
}
