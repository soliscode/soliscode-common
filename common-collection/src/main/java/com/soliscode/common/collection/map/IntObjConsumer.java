/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.map;

import java.util.function.BiConsumer;

/// An action on a primitive `int` key and an object value, the action of
/// [IntObjectMap#forEach(IntObjConsumer)].
///
/// It is a [BiConsumer] of `Integer` keys too, so that `map.forEach((k, v) -> ...)` on an [IntObjectMap] chooses the
/// primitive `forEach` and gives the lambda an `int` key: with two unrelated functional interfaces of two arguments,
/// that call would be ambiguous. The boxed [#accept(Integer, Object)] unboxes the key and calls [#accept(int, Object)].
///
/// @param <V> the type of values
@FunctionalInterface
public interface IntObjConsumer<V> extends BiConsumer<Integer, V> {

    /// Performs this action on a key and its value.
    ///
    /// @param key the key
    /// @param value the value
    void accept(int key, V value);

    /// Performs this action on a boxed key and its value, by unboxing the key.
    ///
    /// @param key the key, not `null`
    /// @param value the value
    /// @throws NullPointerException if `key` is `null`
    @Override
    default void accept(final Integer key, final V value) {
        accept(key.intValue(), value);
    }
}
