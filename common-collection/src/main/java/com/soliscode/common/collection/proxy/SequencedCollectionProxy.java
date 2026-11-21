/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.proxy;

import java.util.SequencedCollection;


/// This class proxies an original SequencedCollection and passes all of the method calls through to the original
/// object. It is used to provide default a implementations when creating a wrapper class for SequencedCollection
/// objects, to avoid code duplication. Classes that extend this class only need to implement methods where the
/// behavior differs from the wrapped object.
///
/// @param <E> The type of the element in the sequenced collection.
/// @author evanbergstrom
/// @since 1.0
public class SequencedCollectionProxy<E> extends CollectionProxy<E> implements SequencedCollection<E> {

    private final SequencedCollection<E> sequenced;

    /// Creates a proxy SequencedCollection that passes all methods called through to the original collection.
    /// @param original the original sequenced collection being proxied.
    public SequencedCollectionProxy(final SequencedCollection<E> original) {
        super(original);
        this.sequenced = original;
    }

    @Override
    public SequencedCollection<E> origin() {
        return sequenced;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SequencedCollection<E> reversed() {
        return sequenced.reversed();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addFirst(final E e) {
        sequenced.addFirst(e);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addLast(final E e) {
        sequenced.addLast(e);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public E getFirst() {
        return sequenced.getFirst();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public E getLast() {
        return sequenced.getLast();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public E removeFirst() {
        return sequenced.removeFirst();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public E removeLast() {
        return sequenced.removeLast();
    }
}
