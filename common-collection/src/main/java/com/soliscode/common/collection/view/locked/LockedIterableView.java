/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.locked;

import java.io.Serial;
import java.io.Serializable;
import java.util.Comparator;
import java.util.Iterator;
import java.util.Objects;
import java.util.Spliterator;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;


/// A locked view of an iterable that uses a reader/writer lock to control access to the elements.
/// Query operations on the view "read through" to the underlying iterable.
///
/// When creating a locked iterable, the [Views][com.soliscode.common.collection.view.Views] utility class
/// should be used:
/// ```java
///     Iterable<E> locked = Views.lockedIterable(underlying);
/// ```
/// This class should be used instead of a synchronized iterable
/// ([SynchronizedIterableView][com.soliscode.common.collection.view.sync.SynchronizedIterableView]) where multiple
/// simultaneous reads should be permitted.
///
/// ## What the lock covers
/// - The read lock is held during each call that reads the underlying iterable: `forEach`, the iterator's `next`
///   and `forEachRemaining`, and the spliterator's `tryAdvance`, `forEachRemaining`, `trySplit`, `estimateSize`
///   and `getExactSizeIfKnown`. A spliterator that `trySplit` returns is locked in the same way.
/// - The write lock is held during the iterator's `remove`.
/// - `iterator()`, `spliterator()`, the iterator's `hasNext`, and the spliterator's `characteristics`,
///   `hasCharacteristics` and `getComparator` take no lock.
/// - The lock is taken for each call, not for a whole traversal, so a traversal is not atomic: a write between two
///   calls of `next` can make a fail-fast underlying iterator throw a
///   [java.util.ConcurrentModificationException].
/// - With [#LockedIterableView(Iterable)] the lock is the view's own, so it excludes only the view's own `remove`.
///   A caller that writes to the underlying iterable by other means passes the lock it writes under to
///   [#LockedIterableView(Iterable, ReadWriteLock)].
/// - A [ReentrantReadWriteLock]'s read lock is not upgraded to its write lock: an action given to `forEach` or
///   `forEachRemaining` that calls the iterator's `remove`, or takes the write lock, blocks its thread for ever.
///
/// @param <E> the class of the elements in the iterable.
/// @author evanbergstrom
/// @since 1.0
public class LockedIterableView<E> implements Iterable<E>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /// The reader/writer lock that controls access to the elements.
    protected final ReadWriteLock lock;

    /// The underlying iterable that this view locks.
    private final Iterable<E> iterable;

    /// Constructs a reader/writer locked view of the specified iterable, with a new [ReentrantReadWriteLock].
    ///
    /// @param iterableArg the iterable that will be locked
    /// @throws NullPointerException if the specified iterable is null.
    public LockedIterableView(final Iterable<E> iterableArg) {
        this.iterable = Objects.requireNonNull(iterableArg, "iterable");
        this.lock = new ReentrantReadWriteLock();
    }

    /// Constructs a reader/writer locked view of the specified iterable using the provided lock.
    ///
    /// @param iterableArg the iterable that will be locked
    /// @param lockArg the lock to use to control access to the iterable.
    /// @throws NullPointerException if the specified iterable or lock is null
    public LockedIterableView(final Iterable<E> iterableArg, final ReadWriteLock lockArg) {
        this.iterable = Objects.requireNonNull(iterableArg, "iterable");
        this.lock = Objects.requireNonNull(lockArg, "lock");
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {

            private final Iterator<E> iterator = iterable.iterator();

            @Override
            public boolean hasNext() {
                return iterator.hasNext();
            }

            @Override
            public E next() {
                lock.readLock().lock();
                try {
                    return iterator.next();
                } finally {
                    lock.readLock().unlock();
                }
            }

            @Override
            public void remove() {
                lock.writeLock().lock();
                try {
                    iterator.remove();
                } finally {
                    lock.writeLock().unlock();
                }
            }

            @Override
            public void forEachRemaining(final Consumer<? super E> action) {
                lock.readLock().lock();
                try {
                    iterator.forEachRemaining(action);
                } finally {
                    lock.readLock().unlock();
                }
            }
        };
    }

    @Override
    public void forEach(final Consumer<? super E> action) {
        lock.readLock().lock();
        try {
            iterable.forEach(action);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Spliterator<E> spliterator() {
        return new LockedSpliterator(iterable.spliterator());
    }

    /// A spliterator that holds the view's read lock while it reads the underlying spliterator, and whose
    /// split-off parts do the same.
    private final class LockedSpliterator implements Spliterator<E> {

        private final Spliterator<E> spliterator;

        LockedSpliterator(final Spliterator<E> spliteratorArg) {
            this.spliterator = spliteratorArg;
        }

        @Override
        public boolean tryAdvance(final Consumer<? super E> action) {
            lock.readLock().lock();
            try {
                return spliterator.tryAdvance(action);
            } finally {
                lock.readLock().unlock();
            }
        }

        @Override
        public void forEachRemaining(final Consumer<? super E> action) {
            lock.readLock().lock();
            try {
                spliterator.forEachRemaining(action);
            } finally {
                lock.readLock().unlock();
            }
        }

        @Override
        public @Nullable Spliterator<E> trySplit() {
            final @Nullable Spliterator<E> prefix;
            lock.readLock().lock();
            try {
                prefix = spliterator.trySplit();
            } finally {
                lock.readLock().unlock();
            }
            return prefix == null ? null : new LockedSpliterator(prefix);
        }

        @Override
        public long estimateSize() {
            lock.readLock().lock();
            try {
                return spliterator.estimateSize();
            } finally {
                lock.readLock().unlock();
            }
        }

        @Override
        public long getExactSizeIfKnown() {
            lock.readLock().lock();
            try {
                return spliterator.getExactSizeIfKnown();
            } finally {
                lock.readLock().unlock();
            }
        }

        @Override
        public int characteristics() {
            return spliterator.characteristics();
        }

        @Override
        public boolean hasCharacteristics(final int characteristics) {
            return spliterator.hasCharacteristics(characteristics);
        }

        @Override
        public @Nullable Comparator<? super E> getComparator() {
            return spliterator.getComparator();
        }
    }
}
