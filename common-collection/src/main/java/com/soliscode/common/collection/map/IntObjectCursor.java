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

/// A walk over the entries of an [IntObjectMap] that does not box its keys, made by [IntObjectMap#cursor()].
///
/// ```java
/// IntObjectCursor<Session> c = sessions.cursor();
/// while (c.advance()) {
///     publish(c.key(), c.value());
/// }
/// ```
///
/// A cursor starts before the first entry; each [#advance()] moves it to the next, and [#key()] and [#value()] read
/// the entry it is on. It reads; it does not remove. A cursor is not safe to share between threads, though the map it
/// walks may be: what it sees of writes made while it walks is the map's to say.
///
/// The iterators of [IntObjectMap]'s default views remove through the map while their cursor walks, so a map whose
/// cursor cannot go on after the entry it is on is removed (one that fails fast, say) overrides the views whose
/// iterators' `remove` it supports.
///
/// @param <V> the type of values
public interface IntObjectCursor<V> {

    /// Moves to the next entry.
    ///
    /// @return `true` if the cursor is on an entry, `false` if there is no next entry
    boolean advance();

    /// The key of the entry the cursor is on.
    ///
    /// @return the key
    /// @throws IllegalStateException if [#advance()] has not been called, or last returned `false`
    int key();

    /// The value of the entry the cursor is on, as read when the cursor moved to it.
    ///
    /// @return the value, never `null`
    /// @throws IllegalStateException if [#advance()] has not been called, or last returned `false`
    V value();

    /// How this cursor walks, as [Spliterator][java.util.Spliterator] characteristics, for the spliterators of the
    /// map's views: [ORDERED][java.util.Spliterator#ORDERED] if it walks in an order the map defines,
    /// [CONCURRENT][java.util.Spliterator#CONCURRENT] if the map may be written by other threads while it walks. A
    /// view's spliterator takes only those two bits from it.
    ///
    /// @implSpec Returns `0`: no order, and no concurrent writes.
    /// @return the characteristics
    default int characteristics() {
        return 0;
    }
}
