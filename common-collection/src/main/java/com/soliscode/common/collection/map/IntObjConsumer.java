/*
 * Copyright 2026 Evan Bergstrom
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
