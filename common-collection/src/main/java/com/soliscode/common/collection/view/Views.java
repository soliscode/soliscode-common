/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedCollection;
import java.util.SequencedMap;
import java.util.Set;
import java.util.Spliterator;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.soliscode.common.collection.list.ListOps;
import com.soliscode.common.collection.list.SortedList;
import com.soliscode.common.collection.view.adapter.IterableAsCollection;
import com.soliscode.common.collection.view.filter.FilteredCollectionView;
import com.soliscode.common.collection.view.filter.FilteredIterableView;
import com.soliscode.common.collection.view.filter.FilteredIteratorView;
import com.soliscode.common.collection.view.filter.FilteredListView;
import com.soliscode.common.collection.view.filter.FilteredMapView;
import com.soliscode.common.collection.view.filter.FilteredSequencedCollectionView;
import com.soliscode.common.collection.view.filter.FilteredSequencedMapView;
import com.soliscode.common.collection.view.filter.FilteredSetView;
import com.soliscode.common.collection.view.filter.FilteredSpliteratorView;
import com.soliscode.common.collection.view.locked.LockedIterableView;
import com.soliscode.common.collection.view.mapping.MappedCollectionView;
import com.soliscode.common.collection.view.mapping.MappedIterableView;
import com.soliscode.common.collection.view.mapping.MappedIteratorView;
import com.soliscode.common.collection.view.mapping.MappedListView;
import com.soliscode.common.collection.view.mapping.MappedSortedListView;
import com.soliscode.common.collection.view.nulls.PreventNullsCollection;
import com.soliscode.common.collection.view.nulls.PreventNullsList;
import com.soliscode.common.collection.view.reversed.ReverseListView;
import com.soliscode.common.collection.view.sync.SynchronizedIterableView;
import com.soliscode.common.collection.view.sync.SynchronizedSortedListView;
import com.soliscode.common.collection.view.unmodifiable.UnmodifiableIterableView;
import com.soliscode.common.collection.view.unmodifiable.UnmodifiableSortedListView;
import com.soliscode.common.core.builder.Builder;
import com.soliscode.common.core.util.Preconditions;
import com.soliscode.common.core.util.Predicates;

/// Utility class to create views on collections.
/// @author evanbergstrom
/// @since 1.0
public final class Views {

    private Views() {}

    // Views on Iterators

    /// Constructs a filtered view of the specified iterator using the provided predicate.
    ///
    /// @param <E> the element type contained in the iterator.
    /// @param iterator the iterator that will be filtered
    /// @param filter the filter that the elements must satisfy.
    /// @return a filtered view of the iterator.
    /// @throws NullPointerException if the specified iterator or filter is null
    public static <E> Iterator<E> filteredIterator(final Iterator<E> iterator,
                                                            final Predicate<? super E> filter) {
        return new FilteredIteratorView<>(iterator,filter);
    }

    /// Constructs a view of the specified iterator that returns the result of applying the mapping function to each
    /// element.
    ///
    /// @param <E> the element type of the iterator.
    /// @param <R> the element type of the returned view.
    /// @param iterator the iterator whose elements will be mapped.
    /// @param mapper the function applied to each element.
    /// @return a mapped view of the iterator.
    public static <E, R> Iterator<R> mappedIterator(final Iterator<E> iterator, final Function<? super E, R> mapper) {
        return new MappedIteratorView<>(iterator, mapper);
    }

    /// Constructs a filtered view of the specified spliterator using the provided predicate.
    ///
    /// @param <E> the element type contained in the spliterator.
    /// @param iterator the spliterator that will be filtered
    /// @param filter the filter that the elements must satisfy.
    /// @return a filtered view of the spliterator.
    /// @throws NullPointerException if the specified spliterator or filter is null
    public static <E> Spliterator<E> filteredSpliterator(final Spliterator<E> iterator,
                                                                  final Predicate<? super E> filter) {
        return new FilteredSpliteratorView<>(iterator,filter);
    }

    // Views on Iterables

    /// A builder class for views on a collection. This builder facilitates the construction of one or more views on
    /// a collection using a fluent interface in a similar way to the [Stream][java.util.stream.Stream] class.
    ///
    /// @param <E> the element type of the collection
    /// @author evanbergstrom
    /// @since 1.0
    /// @see #builder(Iterable)
    public static class IterableViewBuilder<E> implements Builder<IterableViewBuilder<E>, Iterable<E>> {

        private Iterable<E> iterable;

        /// Creates a view builder on an iterable.
        /// @param iterableArg the iterable to create the builder on.
        public IterableViewBuilder(final Iterable<E> iterableArg) {
            this.iterable = Objects.requireNonNull(iterableArg);
        }

        @Override
        public IterableViewBuilder<E> self() {
            return this;
        }

        @Override
        public Iterable<E> build() {
            return iterable;
        }

        /// Create a filter view on the iterable.
        /// @param filter the condition (predicate) to use for the filter.
        /// @return the builder.
        public IterableViewBuilder<E> filter(final Predicate<? super E> filter) {
            iterable = filteredIterable(iterable, filter);
            return this;
        }

        /// Create a mapped view on the iterable.
        /// @param <R> the type that is being mapped to.
        /// @param mapper the method to use for the mapping.
        /// @return the builder.
        public <R> IterableViewBuilder<R> map(final Function<? super E, R> mapper) {
            Iterable<R> mapped = new MappedIterableView<>(iterable, mapper);
            return new IterableViewBuilder<>(mapped);
        }

        /// Create an unmodifiable view on the iterable.
        /// @return the builder.
        public IterableViewBuilder<E> unmodifiable() {
            iterable = unmodifiableIterable(iterable);
            return this;
        }
    }

    /// Creates a view builder on an iterable.
    /// @param <E> the type of the elements for the iterable.
    /// @param i the iterable to create a view on.
    /// @return a builder.
    public static <E> IterableViewBuilder<E> builder(final Iterable<E> i) {
        return new IterableViewBuilder<>(i);
    }

    /// Constructs a filtered view of the specified iterable using the provided predicate.
    ///
    /// @param <E> the element type contained in the iterable.
    /// @param iterable the iterable that will be filtered
    /// @param filter the filter that the collection elements must satisfy.
    /// @return a filtered view of the iterable.
    /// @throws NullPointerException if the specified collection or filter is `null`
    public static <E> Iterable<E> filteredIterable(final Iterable<E> iterable,
                                                            final Predicate<? super E> filter) {
        return new FilteredIterableView<>(iterable, filter);
    }

    /// Returns an unmodifiable view of the specified iterable. Operations on the returned iterable "read through"
    /// to the specified iterable, and attempts to modify the returned iterable, whether direct or via its iterator,
    /// result in an {@link UnsupportedOperationException}. The operations that will result in an exception on
    /// invocation are:
    /// - `Iterator::remove`
    ///
    /// The returned iterable will be serializable if the specified iterable is serializable.
    ///
    /// @param  <E> the class of the objects in the collection
    /// @param  i the iterable for which an unmodifiable view is to be returned.
    /// @return an unmodifiable view of the specified iterable.
    // @implNote This method may return its argument if the argument is already unmodifiable
    public static <E> Iterable<E> unmodifiableIterable(final Iterable<E> i) {
        if (i instanceof UnmodifiableIterableView<E> u) {
            return u;
        }
        return new UnmodifiableIterableView<>(i);
    }

    /// Constructs a synchronized view of the specified iterable, locked on itself: its `forEach` holds the lock.
    /// Its `iterator()` and `spliterator()` do not, so, as with [java.util.Collections#synchronizedCollection], a
    /// caller that iterates or streams it holds the lock itself, on the view, for the whole iteration.
    ///
    /// @param <E> the element type contained in the iterable.
    /// @param iterable the iterable to view.
    /// @return a synchronized view of the iterable, locked on itself.
    /// @throws NullPointerException if `iterable` is `null`, with the message `iterable must not be null`
    /// @since 1.0.0
    public static <E> Iterable<E> synchronizedIterable(final Iterable<E> iterable) {
        return new SynchronizedIterableView<>(Preconditions.notNull(iterable, "iterable"));
    }

    /// Constructs a synchronized view of the specified iterable, locked on the specified mutex: its `forEach` holds
    /// it, and a caller that iterates or streams the view holds it for the whole iteration.
    ///
    /// @param <E> the element type contained in the iterable.
    /// @param iterable the iterable to view.
    /// @param mutex the object the view's methods synchronize on.
    /// @return a synchronized view of the iterable, locked on `mutex`.
    /// @throws NullPointerException if `iterable` or `mutex` is `null`, with the message `<name> must not be null`
    /// @since 1.0.0
    public static <E> Iterable<E> synchronizedIterable(final Iterable<E> iterable, final Object mutex) {
        return new SynchronizedIterableView<>(Preconditions.notNull(iterable, "iterable"),
                Preconditions.notNull(mutex, "mutex"));
    }

    /// Returns a view of the specified iterable whose iterator, spliterator and `forEach` take the read lock of a
    /// new [java.util.concurrent.locks.ReentrantReadWriteLock] while they read the iterable, and whose iterator's
    /// `remove` takes its write lock. The lock is the view's own, so it excludes only the view's own `remove`; a
    /// caller that writes to the iterable by other means shares a lock with the view through
    /// [#lockedIterable(Iterable, ReadWriteLock)].
    ///
    /// @param <E> the element type contained in the iterable.
    /// @param iterable the iterable to lock.
    /// @return a locked view of the iterable.
    /// @throws NullPointerException if the iterable is `null`.
    /// @since 0.1.2
    public static <E> Iterable<E> lockedIterable(final Iterable<E> iterable) {
        return new LockedIterableView<>(iterable);
    }

    /// Returns a view of the specified iterable whose iterator, spliterator and `forEach` take the read lock of the
    /// specified lock while they read the iterable, and whose iterator's `remove` takes its write lock.
    ///
    /// @param <E> the element type contained in the iterable.
    /// @param iterable the iterable to lock.
    /// @param lock the lock that controls access to the iterable.
    /// @return a locked view of the iterable.
    /// @throws NullPointerException if the iterable or the lock is `null`.
    /// @since 0.1.2
    public static <E> Iterable<E> lockedIterable(final Iterable<E> iterable, final ReadWriteLock lock) {
        return new LockedIterableView<>(iterable, lock);
    }

    // Views on Collections

    /// A builder class for views on a collection. This builder facilitates the construction of one or more views on
    /// a collection using a fluent interface in a similar way to the [Stream][java.util.stream.Stream] class.
    ///
    /// @param <E> the element type of the collection
    /// @author evanbergstrom
    /// @since 1.0
    /// @see #builder(Collection)
    public static class CollectionViewBuilder<E> implements Builder<CollectionViewBuilder<E>, Collection<E>> {

        private Collection<E> collection;

        /// Constructs a view builder on the specified collection.
        /// @param collectionArg the collection to build the view on.
        /// @throws NullPointerException if the specified collection is `null`.
        CollectionViewBuilder(final Collection<E> collectionArg) {
            this.collection = Objects.requireNonNull(collectionArg);
        }

        /// {@inheritDoc}
        @Override
        public CollectionViewBuilder<E> self() {
            return this;
        }

        @Override
        public Collection<E> build() {
            return collection;
        }

        /// Applies a filter to the underlying collection that filters the elements using the specified predicate. Any
        /// element for which the predicate filter returns `true` will be included in the view.
        ///
        /// @param filter the filter that the collection elements must satisfy.
        /// @return the builder
        /// @throws NullPointerException if the filter is null.
        public CollectionViewBuilder<E> filter(final Predicate<? super E> filter) {
            collection = new FilteredCollectionView<>(collection, filter);
            return self();
        }

        /// Create a mapped view on the collection.
        /// @param <R> the type that is being mapped to.
        /// @param mapper the method to use for the mapping.
        /// @return the builder.
        public <R> CollectionViewBuilder<R> map(final Function<? super E, R> mapper) {
            Collection<R> mapped = mappedCollection(collection, mapper);
            return new CollectionViewBuilder<>(mapped);
        }

        /// Create an unmodifiable view on the collection.
        /// @return the builder.
        public CollectionViewBuilder<E> unmodifiable() {
            collection = Collections.unmodifiableCollection(collection);
            return self();
        }

        /// Create a synchronized (thread-safe) view of the collection.
        /// @return the builder.
        /// @see Collections#synchronizedCollection(Collection)
        public CollectionViewBuilder<E> synchronize() {
            collection = Collections.synchronizedCollection(collection);
            return self();
        }

        /// Create a dynamically type-safe (thread-safe) view of the collection.
        /// @param type The class to use to check the elements.
        /// @return the builder.
        /// @see Collections#checkedCollection(Collection,Class)
        public CollectionViewBuilder<E> checked(final Class<E> type) {
            collection = Collections.checkedCollection(collection, type);
            return self();
        }
    }

    /// Constructs a view builder on the specified collection.
    /// @param <E> the element type of the collection
    /// @param c the collection to build the view on.
    /// @return a filtered view of the collection.
    /// @throws NullPointerException if the specified collection is `null`.
    public static <E> CollectionViewBuilder<E> builder(final Collection<E> c) {
        return new CollectionViewBuilder<>(c);
    }

    /// Constructs a filtered view of the specified collection using the provided predicate.
    ///
    /// @param <E> the element type contained in the collection.
    /// @param collection the collection that will be filtered
    /// @param filter the filter that the collection elements must satisfy.
    /// @throws NullPointerException if the specified collection or filter is `null`
    /// @return a filtered view of the collection.
    public static <E> Collection<E> filteredCollection(final Collection<E> collection,
                                                                final Predicate<? super E> filter) {
        // Prevent this method from applying the same filter multiple times.
        if (collection instanceof FilteredCollectionView<E> filtered && filtered.getFilter().equals(filter)) {
            return collection;
        }
        return new FilteredCollectionView<>(collection, filter);
    }

    /// Constructs a view of the specified collection that contains only the elements that are instances of the
    /// specified class, typed as that class.
    ///
    /// @param <E> the class of the elements in the returned view.
    /// @param c the collection that will be filtered.
    /// @param classFilter the class that the elements must be instances of.
    /// @return a view of the elements of the collection that are instances of the class.
    @SuppressWarnings("unchecked")
    public static <E> Collection<E> classFilteredCollection(final Collection<Object> c, final Class<E> classFilter) {
        return new MappedCollectionView<>(filteredCollection(c, (e) -> classFilter.isAssignableFrom(e.getClass())),
                (o) -> (E)o);
    }

    /// Create a view on the collection that uses the specified function to map each element value. The returned
    /// mapped collection is backed by the specified collection, so changes in the returned collection are reflected in
    /// the specified collection, and vice versa. The returned view _will not_ support adding new elements.
    ///
    /// @param <E> The type of the elements to be mapped.
    /// @param <R> GThe type to map the elements to.
    /// @param collection The collection of elements to be mapped.
    /// @param mapper The function to map the elements.
    /// @return A view of the collection with mapped elements.
    /// @throws NullPointerException if any of the arguments are null.
    public static <E, R> Collection<R> mappedCollection(final Collection<E> collection,
                                                        final Function<? super E, ? extends R> mapper) {
        return new MappedCollectionView<>(collection, mapper);
    }

    /// Create a view on the collection that uses the specified mapper function to map each element value. The returned
    /// mapped collection is backed by the specified collection, so changes in the returned collection are reflected in
    /// the specified collection, and vice versa. The returned view _will_ support adding new elements using the
    /// specified unmapper function.
    ///
    /// @param <E> The type of the elements to be mapped.
    /// @param <R> GThe type to map the elements to.
    /// @param collection The collection of elements to be mapped.
    /// @param mapper The function to map the elements.
    /// @param unmapper The function to reverse the elements mapping.
    /// @return A view of the collection with mapped elements.
    /// @throws NullPointerException if any of the arguments are null.
    public static <E, R> Collection<R> mappedCollection(final Collection<E> collection,
                                                        final Function<? super E, ? extends R> mapper,
                                                        final Function<? super R, ? extends E> unmapper) {
        return new MappedCollectionView<>(collection, mapper, unmapper);
    }

    /// Creates a collection backed by the provided collection that does not accept null values as elements, and
    /// hides any null the collection holds. `size` and `isEmpty` take linear time, since they skip the nulls.
    ///
    /// @param <E> The element type of the collection
    /// @param c The collection.
    /// @return A collection that does not accept null values.
    public static <E> Collection<E> preventNullsCollection(final Collection<E> c) {
        return new PreventNullsCollection<>(c);
    }

    /// Returns a view of the collection as an instance of [Set]. The returned set is backed by the specified
    /// collection, so changes in the returned set are reflected in the collection, and vice versa.
    /// @param <E> the element type
    /// @param collection the collection to create the view on.
    /// @return a set view of the collection.
    public static <E> Set<E> asSet(final Collection<E> collection) {
        return new Set<E>() {

            @Override
            public int size() {
                return collection.size();
            }

            @Override
            public boolean isEmpty() {
                return collection.isEmpty();
            }

            @Override
            public boolean contains(final Object o) {
                return collection.contains(o);
            }

            @Override
            public Iterator<E> iterator() {
                return collection.iterator();
            }

            @Override
            public void forEach(final Consumer<? super E> action) {
                collection.forEach(action);
            }

            @Override
            public Object [] toArray() {
                return collection.toArray();
            }

            @Override
            public <T> T [] toArray(final T [] a) {
                return collection.toArray(a);
            }

            @Override
            public <T> T[] toArray(final IntFunction<T[]> generator) {
                return collection.toArray(generator);
            }

            @Override
            public boolean add(final E e) {
                return collection.add(e);
            }

            @Override
            public boolean remove(final Object o) {
                return collection.remove(o);
            }

            @Override
            public boolean containsAll(final Collection<?> c) {
                return collection.containsAll(c);
            }

            @Override
            public boolean addAll(final Collection<? extends E> c) {
                return collection.addAll(c);
            }

            @Override
            public boolean retainAll(final Collection<?> c) {
                return collection.retainAll(c);
            }

            @Override
            public boolean removeAll(final Collection<?> c) {
                return collection.removeAll(c);
            }

            @Override
            public boolean removeIf(final Predicate<? super E> filter) {
                return collection.removeIf(filter);
            }

            @Override
            public void clear() {
                collection.clear();
            }

            @Override
            public Spliterator<E> spliterator() {
                return collection.spliterator();
            }

            @Override
            public Stream<E> stream() {
                return collection.stream();
            }

            @Override
            public Stream<E> parallelStream() {
                return collection.parallelStream();
            }
        };
    }

    /// Returns a view of the iterable as a [Collection], backed by it: the collection's size, contents and
    /// iteration are the iterable's at each call, and its iterator's `remove` removes from the iterable where the
    /// iterable's iterator supports it. Unlike [com.soliscode.common.collection.IterableOps#asCollection(Iterable)],
    /// it copies nothing.
    ///
    /// @param <E> the element type
    /// @param iterable the iterable to view.
    /// @return a collection view of the iterable.
    /// @throws NullPointerException if `iterable` is `null`, with the message `iterable must not be null`
    /// @since 1.0.0
    public static <E> Collection<E> asCollection(final Iterable<E> iterable) {
        return new IterableAsCollection<>(Preconditions.notNull(iterable, "iterable"));
    }

    // Views on SequencedCollections

    /// Constructs a filtered view of the specified sequenced collection using the provided predicate.
    ///
    /// @param <E> the element type contained in the collection.
    /// @param sequenced the sequenced collection that will be filtered
    /// @param filter the filter that the collection's elements must satisfy.
    /// @return a filtered view of the collection, itself a `SequencedCollection`.
    /// @throws NullPointerException if the specified collection or filter is null
    public static <E> SequencedCollection<E> filteredSequencedCollection(
            final SequencedCollection<E> sequenced, final Predicate<? super E> filter) {
        // Prevent this method from applying the same filter multiple times.
        if (sequenced instanceof FilteredSequencedCollectionView<E> filtered && filtered.getFilter().equals(filter)) {
            return sequenced;
        }
        return new FilteredSequencedCollectionView<>(sequenced, filter);
    }


    // Views on Lists

    /// A builder class for views on a list. This builder facilitates the construction of one or more views on
    /// a list using a fluent interface in a similar way to the [Stream][java.util.stream.Stream] class.
    ///
    /// @param <E> the element type of the list
    /// @author evanbergstrom
    /// @since 1.0
    /// @see #builder(List)
    public static class ListViewBuilder<E> implements Builder<ListViewBuilder<E>, List<E>> {

        private List<E> list;

        /// Constructs a view builder on the specified list.
        /// @param listArg the list to build the view on.
        /// @throws NullPointerException if the specified list is `null`.
        ListViewBuilder(final List<E> listArg) {
            this.list = Objects.requireNonNull(listArg);
        }

        /// {@inheritDoc}
        @Override
        public ListViewBuilder<E> self() {
            return this;
        }

        @Override
        public List<E> build() {
            return list;
        }

        /// Applies a filter to the underlying list that filters the elements using the specified predicate. Any
        /// element for which the predicate filter returns `true` will be included in the view.
        ///
        /// @param filter the filter that the list elements must satisfy.
        /// @return the builder
        /// @throws NullPointerException if the filter is null.
        public ListViewBuilder<E> filter(final Predicate<? super E> filter) {
            list = new FilteredListView<>(list, filter);
            return self();
        }

        /// Create a mapped view on the list.
        /// @param <R> the type that is being mapped to.
        /// @param mapper the method to use for the mapping.
        /// @return the builder.
        public <R> ListViewBuilder<R> map(final Function<? super E, R> mapper) {
            List<R> mapped = new MappedListView<>(list, mapper);
            return new ListViewBuilder<>(mapped);
        }

        /// Create an unmodifiable view on the list.
        /// @return the builder.
        /// @see Collections#unmodifiableList(List)
        public ListViewBuilder<E> unmodifiable() {
            list = Collections.unmodifiableList(list);
            return self();
        }

        /// Create a synchronized (thread-safe) view of the list.
        /// @return the builder.
        /// @see Collections#synchronizedList(List)
        public ListViewBuilder<E> synchronize() {
            list = Collections.synchronizedList(list);
            return self();
        }

        /// Create a dynamically type-safe (thread-safe) view of the list.
        /// @param type The class to use to check the elements.
        /// @return the builder.
        /// @see Collections#checkedList(List,Class)
        public ListViewBuilder<E> checked(final Class<E> type) {
            list = Collections.checkedList(list, type);
            return self();
        }
    }

    /// Constructs a view builder on the specified list.
    /// @param <E> the element type of the list
    /// @param c the list to build the view on.
    /// @return a filtered view of the list.
    /// @throws NullPointerException if the specified list is `null`.
    public static <E> ListViewBuilder<E> builder(final List<E> c) {
        return new ListViewBuilder<>(c);
    }

    /// Constructs a filtered view of the specified list using the provided predicate.
    ///
    /// @param <E> the element type contained in the list.
    /// @param list the list that will be filtered
    /// @param filter the filter that the list elements must satisfy.
    /// @return a filtered view of the list.
    /// @throws NullPointerException if the specified list or filter is null
    public static <E> List<E> filteredList(final List<E> list, final Predicate<? super E> filter) {
        if (list instanceof FilteredListView<E> filtered && filtered.getFilter().equals(filter)) {
            return list;
        }
        return new FilteredListView<>(list, filter);
    }

    /// Constructs a view of the specified list whose elements are the results of applying the mapping function to the
    /// elements of the list.
    ///
    /// @param <E> the element type of the list.
    /// @param <R> the element type of the returned view.
    /// @param list the list whose elements will be mapped.
    /// @param mapper the function applied to each element.
    /// @return a mapped view of the list.
    public static <E,R> List<R> mappedList(final List<E> list,
                                                    final Function<? super E, ? extends R> mapper) {
        return new MappedListView<>(list, mapper);
    }

    /// Constructs a view of the specified list that refuses `null` elements, and hides any null the list holds. Its
    /// indexes count only the other elements, so `size`, `get`, `set`, `add(int, E)` and `remove(int)` take linear
    /// time.
    ///
    /// @param <E> the element type of the list.
    /// @param l the list to view.
    /// @return a view of the list that does not permit `null` elements.
    public static <E> List<E> preventNullsList(final List<E> l) {
        return new PreventNullsList<>(l);
    }

    /// Constructs a view of the specified list in reverse order.
    ///
    /// @param <E> the element type of the list.
    /// @param l the list to view.
    /// @return a reverse-ordered view of the list.
    public static <E> List<E> reverseList(final List<E> l) {
        return new ReverseListView<>(l);
    }

    // Views on Sorted Lists

    /// A builder class for views on a sorted list. This builder facilitates the construction of one or more views on
    /// a sorted list using a fluent interface in a similar way to the [Stream][java.util.stream.Stream] class.
    ///
    /// @param <E> the element type of the sorted list
    /// @author evanbergstrom
    /// @since 1.0
    /// @see #builder(SortedList)
    /// @see SortedList
    public static class SortedListViewBuilder<E> implements Builder<SortedListViewBuilder<E>, SortedList<E>> {

        private SortedList<E> sorted;

        /// Constructs a view builder on the specified sorted list.
        /// @param list the sorted list to build the view on.
        /// @throws NullPointerException if the specified sorted list is `null`.
        SortedListViewBuilder(final SortedList<E> list) {
            this.sorted = Objects.requireNonNull(list);
        }
        /// {@inheritDoc}
        @Override
        public SortedListViewBuilder<E> self() {
            return this;
        }

        @Override
        public SortedList<E> build() {
            return sorted;
        }

        /// Create a mapped view on the sorted list.
        /// @param <R> the type that is being mapped to.
        /// @param mapper the method to use for the mapping.
        /// @return the builder.
        public <R> SortedListViewBuilder<R> map(final Function<? super E, R> mapper) {
            SortedList<R> mapped = new MappedSortedListView<>(sorted, mapper);
            return new SortedListViewBuilder<>(mapped);
        }

        /// Create a synchronized (thread-safe) view of the sorted list.
        /// @return the builder.
        public SortedListViewBuilder<E> synchronize() {
            sorted = new SynchronizedSortedListView<>(sorted);
            return self();
        }

        /// Create a unmodifiable view of the sorted list.
        /// @return the builder.
        public SortedListViewBuilder<E> unmodifiable() {
            sorted = new UnmodifiableSortedListView<>(sorted);
            return self();
        }


    }

    /// Constructs a view builder on the specified sorted list.
    /// @param <E> the element type of the sorted list
    /// @param c the sorted list to build the view on.
    /// @return a filtered view of the sorted list.
    /// @throws NullPointerException if the specified sorted list is `null`.
    public static <E> SortedListViewBuilder<E> builder(final SortedList<E> c) {
        return new SortedListViewBuilder<>(c);
    }

    /// Constructs a view of the specified sorted list whose elements are the results of applying the mapping function
    /// to the elements of the list.
    ///
    /// @param <E> the element type of the sorted list.
    /// @param <R> the element type of the returned view.
    /// @param list the sorted list whose elements will be mapped.
    /// @param mapper the function applied to each element.
    /// @return a mapped view of the sorted list.
    public static <E,R> SortedList<R> mappedSortedList(final SortedList<E> list,
                                                                final Function<? super E, ? extends R> mapper) {
        return new MappedSortedListView<>(list, mapper);
    }

    /// Constructs a view of the specified sorted list in reverse order.
    ///
    /// @param <E> the element type of the sorted list.
    /// @param list the sorted list to view.
    /// @return a reverse-ordered view of the sorted list, as [ListOps#reverseSortedList(SortedList)] gives.
    /// @throws NullPointerException if `list` is `null`, with the message `list must not be null`
    public static <E> SortedList<E> reverseSortedList(final SortedList<E> list) {
        return ListOps.reverseSortedList(list);
    }

    /// Returns a synchronized (thread-safe) sorted list backed by the specified sorted list.
    /// It is imperative that the user manually synchronize on the returned sorted list when traversing it via
    /// [Iterator], [Spliterator] or [Stream]:
    /// ```java
    ///  SortedList sorted = Views.synchronizedXSortedList(new SortedArrayList<Integer>());
    ///      ...
    ///  synchronized (sorted) {
    ///      Iterator i = sorted.iterator(); // Must be in synchronized block
    ///      while (i.hasNext())
    ///          foo(i.next());
    ///  }
    /// ```
    /// Failure to follow this advice may result in non-deterministic behavior.
    ///
    /// The returned sorted list will be serializable if the specified list is serializable.
    ///
    /// @param  <E> the class of the objects in the list
    /// @param  sorted the sorted list to be "wrapped" in a synchronized sorted list.
    /// @return a synchronized view of the specified sorted list.
    public static <E> SortedList<E> synchronizedSortedList(final SortedList<E> sorted) {
        return new SynchronizedSortedListView<>(sorted);
    }

    /// Returns a synchronized (thread-safe) sorted list backed by the specified sorted list.
    /// It is imperative that the user manually synchronize on the returned sorted list when traversing it via
    /// Iterator], [Spliterator] or [Stream]:
    /// ```java
    ///  SortedList sorted = Views.synchronizedXSortedList(new SortedArrayList<Integer>());
    ///      ...
    ///  synchronized (sorted) {
    ///      Iterator i = sorted.iterator(); // Must be in synchronized block
    ///      while (i.hasNext())
    ///          foo(i.next());
    ///  }
    /// ```
    /// Failure to follow this advice may result in non-deterministic behavior.
    ///
    /// The returned sorted list will be serializable if the specified list is serializable.
    ///
    /// @param  <E> the class of the objects in the list
    /// @param  sorted the sorted list to be "wrapped" in a synchronized sorted list.
    /// @param  mutex the object to synchronize the operations on this list on.
    /// @return a synchronized view of the specified sorted list.
    public static <E> SortedList<E> synchronizedSortedList(final SortedList<E> sorted,
                                                                    final Object mutex) {
        return new SynchronizedSortedListView<>(sorted, mutex);
    }

    /// Constructs an unmodifiable view of the specified sorted list.
    ///
    /// @param <E> the element type of the sorted list.
    /// @param sorted the sorted list to view.
    /// @return an unmodifiable view of the sorted list.
    public static <E> SortedList<E> unmodifiableSortedList(
            final SortedList<E> sorted) {
        return new UnmodifiableSortedListView<>(sorted);
    }

    // Views on Sets

    /// Constructs a filtered view of the specified set using the provided predicate.
    ///
    /// @param <E> the element type contained in the set.
    /// @param set the set that will be filtered
    /// @param filter the filter that the set elements must satisfy.
    /// @return a filtered view of the set.
    /// @throws NullPointerException if the specified set or filter is null
    public static <E> Set<E> filteredSet(final Set<E> set, final Predicate<? super E> filter) {
        // Prevent this method from applying the same filter multiple times.
        if (set instanceof FilteredSetView<E> filtered && filtered.getFilter().equals(filter)) {
            return set;
        }
        return new FilteredSetView<>(set, filter);
    }


    // Views on Maps

    /// Constructs a filtered view of the specified map that contains only the entries whose key satisfies the key
    /// filter and whose value satisfies the value filter.
    ///
    /// Its key set, values and entry set hold the visible entries only. `put` refuses a mapping the filters refuse
    /// with an [IllegalArgumentException], and so does an entry's `setValue` a value the value filter refuses; a
    /// `put` over a mapping the view hides replaces it and returns `null`.
    ///
    /// To test whether it holds a key (`containsKey`, `remove`, and its key set's `contains` and `remove`) the view
    /// reads the key's value with the map's `get`, as its `get` does. In an access-ordered `LinkedHashMap` each is an
    /// access, which moves the entry, so such a key-set query made while a view of the same map is being iterated can
    /// throw `ConcurrentModificationException`: `keySet().containsAll(keySet())`, for one. For no value filter, use
    /// [#keyFilteredMap(Map, Predicate)], whose key queries read no value.
    ///
    /// @param <K> the key type of the map.
    /// @param <V> the value type of the map.
    /// @param map the map that will be filtered.
    /// @param keyFilter the filter that the keys must satisfy.
    /// @param valueFilter the filter that the values must satisfy.
    /// @return a filtered view of the map.
    /// @throws NullPointerException if the map or either filter is null.
    public static <K,V> Map<K,V> filteredMap(final Map<K,V> map,
                                                      final Predicate<? super K> keyFilter,
                                                      final Predicate<? super V> valueFilter) {
        // Prevent this method from applying the same filter multiple times.
        if (map instanceof FilteredMapView<K,V> filtered &&
                filtered.getKeyFilter().equals(keyFilter) &&
                filtered.getValueFilter().equals(valueFilter)) {
            return map;
        }
        return new FilteredMapView<>(map, keyFilter, valueFilter);
    }

    /// Constructs a view of the specified map that contains only the entries whose key satisfies the filter. Its key
    /// queries (`containsKey`, and its key set's `contains` and `remove`) read the map's `containsKey`, not its `get`.
    ///
    /// @param <K> the key type of the map.
    /// @param <V> the value type of the map.
    /// @param map the map that will be filtered.
    /// @param keyFilter the filter that the keys must satisfy.
    /// @return a filtered view of the map.
    public static <K,V> Map<K,V> keyFilteredMap(final Map<K,V> map, final Predicate<? super K> keyFilter) {
        return new FilteredMapView<>(map, keyFilter, FilteredMapView.ANY_VALUE);
    }

    /// Constructs a view of the specified map that contains only the entries whose value satisfies the filter.
    ///
    /// @param <K> the key type of the map.
    /// @param <V> the value type of the map.
    /// @param map the map that will be filtered.
    /// @param valueFilter the filter that the values must satisfy.
    /// @return a filtered view of the map.
    public static <K,V> Map<K,V> valueFilteredMap(final Map<K,V> map, final Predicate<? super V> valueFilter) {
        return new FilteredMapView<>(map, Predicates.alwaysTrue(), valueFilter);
    }

    /// Constructs a filtered view of the specified sequenced map that contains only the entries whose key satisfies
    /// the key filter and whose value satisfies the value filter, in the map's order; its `reversed()` is the
    /// filtered view of the map's. It is otherwise as [#filteredMap(Map, Predicate, Predicate)]'s view is: its
    /// `firstEntry()`, `lastEntry()`, `pollFirstEntry()` and `pollLastEntry()` skip the hidden entries and return
    /// snapshots, and `putFirst` and `putLast` refuse a mapping the filters refuse, as `put` does.
    ///
    /// @param <K> the key type of the map.
    /// @param <V> the value type of the map.
    /// @param map the sequenced map that will be filtered.
    /// @param keyFilter the filter that the keys must satisfy.
    /// @param valueFilter the filter that the values must satisfy.
    /// @return a filtered view of the sequenced map.
    /// @throws NullPointerException if the map or either filter is `null`, with the message `<name> must not be null`
    /// @since 1.0.0
    public static <K,V> SequencedMap<K,V> filteredSequencedMap(final SequencedMap<K,V> map,
                                                              final Predicate<? super K> keyFilter,
                                                              final Predicate<? super V> valueFilter) {
        return new FilteredSequencedMapView<>(Preconditions.notNull(map, "map"),
                Preconditions.notNull(keyFilter, "keyFilter"), Preconditions.notNull(valueFilter, "valueFilter"));
    }

}
