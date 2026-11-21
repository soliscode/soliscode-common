/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.util;

import java.util.Objects;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

/// A lazy initializer that gets its value from a supplier function on the first call to [#get()].
///
/// It is safe to share between threads. The value is computed at most once, by the first call to
/// [#get()] that succeeds, and is safely published to every thread that calls [#get()] after it.
/// Threads that call [#get()] while the value is being computed wait for it, and call the supplier
/// themselves if that computation fails. The supplier must not call [#get()] on the same initializer,
/// on its own thread or on one it waits for.
///
/// @author evanbergstrom
/// @since 1.0.0
/// @param <T> The type of the object instance to create.
public class Initializer<T> {
    private final Object lock = new Object();
    private final Supplier<T> supplier;
    // Guarded by lock: true while the supplier runs, to refuse a supplier that calls get() again.
    private boolean initializing;
    private volatile @Nullable T value;

    /// Creates an initializer using a supplier function.
    /// @param supplierArg The function to use to produce the object instance.
    /// @throws NullPointerException if `supplierArg` is `null`.
    public Initializer(final Supplier<T> supplierArg) {
        this.supplier = Objects.requireNonNull(supplierArg, "supplier");
    }

    /// Gets the object instance, calling the supplier if it has not yet returned one.
    ///
    /// Anything the supplier throws propagates unchanged, and no value is kept: the next call
    /// calls the supplier again.
    ///
    /// @return the instance of the object.
    /// @throws NullPointerException if the supplier returns `null`.
    /// @throws IllegalStateException if the supplier, on the thread that runs it, calls this method on the
    /// same initializer.
    public T get() {
        T result = value;
        if (result == null) {
            synchronized (lock) {
                result = value;
                if (result == null) {
                    if (initializing) {
                        throw new IllegalStateException("the supplier called get() on its own initializer");
                    }
                    initializing = true;
                    try {
                        result = Objects.requireNonNull(supplier.get(), "the supplier returned null");
                    } finally {
                        initializing = false;
                    }
                    value = result;
                }
            }
        }
        return result;
    }
}
