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


/// Returns a locked view of the specified iterable the uses a reader/writer lock to control access to the elements.
/// Query operations on the returned iterable "read through" to the specified iterable.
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

    /// Constructs a reader/writer locked view of the specified iterable.
    ///
    /// @param iterableArg the iterable that will be locked
    /// @throws NullPointerException if the specified collection is null.
    public LockedIterableView(final Iterable<E> iterableArg) {
        this.iterable = Objects.requireNonNull(iterableArg);
        this.lock = new ReentrantReadWriteLock();
    }

    /// Constructs a reader/writer locked view of the specified iterable using the provided lock.
    ///
    /// @param iterableArg the iterable that will be locked
    /// @param lockArg the lock to use to control access to the collection.
    /// @throws NullPointerException if the specified iterable or lock is null
    public LockedIterableView(final Iterable<E> iterableArg, final ReadWriteLock lockArg) {
        this.iterable = Objects.requireNonNull(iterableArg);
        this.lock = Objects.requireNonNull(lockArg);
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
                lock.readLock();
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
                lock.readLock();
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
        return new Spliterator<>() {

            private final Spliterator<E> spliterator = iterable.spliterator();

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
            public Spliterator<E> trySplit() {
                return spliterator.trySplit();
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
            public Comparator<? super E> getComparator() {
                return spliterator.getComparator();
            }
        };
    }
}
