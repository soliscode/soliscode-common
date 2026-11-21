/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.sync;

import java.io.Serial;
import java.io.Serializable;
import java.util.Iterator;
import java.util.Spliterator;
import java.util.function.Consumer;


/// A wrapper class for iterable objects that synchronizes all of the operations on the wrapped instance.
/// @param <E> the element type
/// @author evanbergstrom
/// @since 1.0
public class SynchronizedIterableView<E> implements Iterable<E>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /// The underlying iterable that this view synchronizes.
    private final Iterable<E> iterable;
    /// The object that the operations are synchronized on.
    private final Object mutex;

    /// Creates a synchronization wrapper class for an iterable list. The operations will be synchronized on the
    /// iterable object being wrapped.
    /// @param iterableArg the iterable to wrap.
    public SynchronizedIterableView(final Iterable<E> iterableArg) {
        this.iterable = iterableArg;
        this.mutex= this;
    }

    /// Creates a synchronization wrapper class for an iterable list. The operations will be synchronized on the
    /// mutex object specified.
    /// @param iterableArg the iterable to wrap.
    /// @param mutexArg the object to use to synchronize the iterable.
    public SynchronizedIterableView(final Iterable<E> iterableArg, final Object mutexArg) {
        this.iterable = iterableArg;
        this.mutex= mutexArg;
    }

    /// {@inheritDoc}
    /// @implNote The returned iterator must be manually synchronized by the user.
    @Override
    public Iterator<E> iterator() {
        return iterable.iterator(); // Must be manually synchronized by the user
    }

    /// {@inheritDoc}
    /// @implSpec This method is synchronized on this object or an external mutex.
    @Override
    public void forEach(final Consumer<? super E> action) {
        synchronized (mutex) {
            iterable.forEach(action);
        }
    }

    /// {@inheritDoc}
    /// @implNote The returned spliterator must be manually synchronized by the user.
    @Override
    public Spliterator<E> spliterator() {
        return iterable.spliterator(); // Must be manually synchronized by the user
    }
}
