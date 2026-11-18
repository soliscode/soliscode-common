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

import java.util.AbstractCollection;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

/// The key set, values and entry set of an [IntObjectMap], on its cursor (int-object-map.md section 2.1).
///
/// Their spliterators report [Spliterator#NONNULL], [Spliterator#DISTINCT] for the key and entry sets, and the
/// cursor's [Spliterator#ORDERED] and [Spliterator#CONCURRENT], never [Spliterator#SIZED]: a size read before a
/// walk need not match what the walk finds while others write. A removal through the entry set or the values removes
/// a key only while it still holds a value equal to the one tested, with [IntObjectMap#remove(int, Object)], as
/// `ConcurrentHashMap`'s views do. The bulk removals
/// (`removeIf`, `removeAll`, `retainAll`) walk the cursor to the end before they remove anything, so that a map whose
/// cursor cannot go on after a write is not written while one walks.
final class IntObjectMapViews {

    /// The characteristics a view's spliterator takes from its cursor.
    private static final int FROM_CURSOR = Spliterator.ORDERED | Spliterator.CONCURRENT;

    private IntObjectMapViews() {
    }

    /// A spliterator over an iterator on a cursor, with the cursor's characteristics and the view's own.
    private static <E> Spliterator<E> spliterator(final CursorIterator<?, E> iterator, final int characteristics) {
        return Spliterators.spliteratorUnknownSize(iterator,
                Spliterator.NONNULL | characteristics | (iterator.cursor.characteristics() & FROM_CURSOR));
    }

    /// Removes each entry whose key and value pass a test: by key if `byKey`, else only while the key still holds
    /// the value tested. The whole walk comes first, then the removals.
    private static <V> boolean removeEntries(final IntObjectMap<V> map, final boolean byKey,
            final EntryTest<? super V> test) {
        final List<Map.Entry<Integer, V>> matched = new ArrayList<>();
        final IntObjectCursor<V> cursor = map.cursor();
        while (cursor.advance()) {
            final int key = cursor.key();
            final V value = cursor.value();
            if (test.test(key, value)) {
                matched.add(new AbstractMap.SimpleImmutableEntry<>(key, value));
            }
        }
        boolean changed = false;
        for (final Map.Entry<Integer, V> e : matched) {
            final int key = e.getKey();
            if (byKey ? map.remove(key) != null : map.remove(key, e.getValue())) {
                changed = true;
            }
        }
        return changed;
    }

    /// A test of an entry's key and value.
    @FunctionalInterface
    private interface EntryTest<V> {
        boolean test(int key, V value);
    }

    /// An iterator on a cursor, which keeps the entry it last returned so that `remove` can remove it.
    private abstract static class CursorIterator<V, E> implements Iterator<E> {
        final IntObjectMap<V> map;
        final IntObjectCursor<V> cursor;
        private boolean looked;
        private boolean hasNext;
        private boolean removable;
        private int lastKey;
        private @Nullable V lastValue;

        CursorIterator(final IntObjectMap<V> mapArg) {
            this.map = mapArg;
            this.cursor = mapArg.cursor();
        }

        @Override
        public final boolean hasNext() {
            if (!looked) {
                hasNext = cursor.advance();
                looked = true;
            }
            return hasNext;
        }

        @Override
        public final E next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            looked = false;
            lastKey = cursor.key();
            final V value = cursor.value();
            lastValue = value;
            removable = true;
            return element(lastKey, value);
        }

        @Override
        public final void remove() {
            if (!removable) {
                throw new IllegalStateException("no element to remove");
            }
            removable = false;
            removeLast(lastKey, Objects.requireNonNull(lastValue));
        }

        /// The element for an entry.
        abstract E element(int key, V value);

        /// Removes the entry last returned.
        abstract void removeLast(int key, V value);
    }

    /// The keys, which remove by key.
    static final class KeySet<V> extends AbstractSet<Integer> {
        private final IntObjectMap<V> map;

        KeySet(final IntObjectMap<V> mapArg) {
            this.map = mapArg;
        }

        @Override
        public int size() {
            return map.size();
        }

        @Override
        public boolean isEmpty() {
            return map.isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            return map.containsKey(o);
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            return map.remove(o) != null;
        }

        @Override
        public boolean removeIf(final Predicate<? super Integer> filter) {
            Objects.requireNonNull(filter, "filter");
            return removeEntries(map, true, (k, v) -> filter.test(k));
        }

        @Override
        public boolean removeAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removeEntries(map, true, (k, v) -> c.contains(k));
        }

        @Override
        public boolean retainAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removeEntries(map, true, (k, v) -> !c.contains(k));
        }

        @Override
        public void clear() {
            map.clear();
        }

        @Override
        public Iterator<Integer> iterator() {
            return new KeyIterator<>(map);
        }

        @Override
        public Spliterator<Integer> spliterator() {
            return IntObjectMapViews.spliterator(new KeyIterator<>(map), Spliterator.DISTINCT);
        }
    }

    /// An iterator over the keys, whose `remove` removes by key.
    private static final class KeyIterator<V> extends CursorIterator<V, Integer> {
        KeyIterator(final IntObjectMap<V> mapArg) {
            super(mapArg);
        }

        @Override
        Integer element(final int key, final V value) {
            return key;
        }

        @Override
        void removeLast(final int key, final V value) {
            map.remove(key);
        }
    }

    /// The values, which remove a key only while it holds the value tested.
    static final class Values<V> extends AbstractCollection<V> {
        private final IntObjectMap<V> map;

        Values(final IntObjectMap<V> mapArg) {
            this.map = mapArg;
        }

        @Override
        public int size() {
            return map.size();
        }

        @Override
        public boolean isEmpty() {
            return map.isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            return map.containsValue(o);
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            if (o == null) {
                return false;
            }
            final IntObjectCursor<V> cursor = map.cursor();
            while (cursor.advance()) {
                if (o.equals(cursor.value()) && map.remove(cursor.key(), o)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean removeIf(final Predicate<? super V> filter) {
            Objects.requireNonNull(filter, "filter");
            return removeEntries(map, false, (k, v) -> filter.test(v));
        }

        @Override
        public boolean removeAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removeEntries(map, false, (k, v) -> c.contains(v));
        }

        @Override
        public boolean retainAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removeEntries(map, false, (k, v) -> !c.contains(v));
        }

        @Override
        public void clear() {
            map.clear();
        }

        @Override
        public Iterator<V> iterator() {
            return new ValueIterator<>(map);
        }

        @Override
        public Spliterator<V> spliterator() {
            return IntObjectMapViews.spliterator(new ValueIterator<>(map), 0);
        }
    }

    /// An iterator over the values, whose `remove` removes the key only while it holds the value returned.
    private static final class ValueIterator<V> extends CursorIterator<V, V> {
        ValueIterator(final IntObjectMap<V> mapArg) {
            super(mapArg);
        }

        @Override
        V element(final int key, final V value) {
            return value;
        }

        @Override
        void removeLast(final int key, final V value) {
            map.remove(key, value);
        }
    }

    /// The entries, immutable snapshots, which remove a key only while it holds the value tested.
    static final class EntrySet<V> extends AbstractSet<Map.Entry<Integer, V>> {
        private final IntObjectMap<V> map;

        EntrySet(final IntObjectMap<V> mapArg) {
            this.map = mapArg;
        }

        @Override
        public int size() {
            return map.size();
        }

        @Override
        public boolean isEmpty() {
            return map.isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            if (o instanceof Map.Entry<?, ?> e && e.getKey() instanceof Integer k) {
                final V value = map.get(k.intValue());
                return value != null && value.equals(e.getValue());
            }
            return false;
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            return o instanceof Map.Entry<?, ?> e && e.getKey() instanceof Integer k
                    && map.remove(k.intValue(), e.getValue());
        }

        @Override
        public boolean removeIf(final Predicate<? super Map.Entry<Integer, V>> filter) {
            Objects.requireNonNull(filter, "filter");
            return removeEntries(map, false, (k, v) -> filter.test(new AbstractMap.SimpleImmutableEntry<>(k, v)));
        }

        @Override
        public boolean removeAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removeEntries(map, false, (k, v) -> c.contains(new AbstractMap.SimpleImmutableEntry<>(k, v)));
        }

        @Override
        public boolean retainAll(final Collection<?> c) {
            Objects.requireNonNull(c, "c");
            return removeEntries(map, false, (k, v) -> !c.contains(new AbstractMap.SimpleImmutableEntry<>(k, v)));
        }

        @Override
        public void clear() {
            map.clear();
        }

        @Override
        public Iterator<Map.Entry<Integer, V>> iterator() {
            return new EntryIterator<>(map);
        }

        @Override
        public Spliterator<Map.Entry<Integer, V>> spliterator() {
            return IntObjectMapViews.spliterator(new EntryIterator<>(map), Spliterator.DISTINCT);
        }
    }

    /// An iterator over the entries, whose `remove` removes the key only while it holds the value returned.
    private static final class EntryIterator<V> extends CursorIterator<V, Map.Entry<Integer, V>> {
        EntryIterator(final IntObjectMap<V> mapArg) {
            super(mapArg);
        }

        @Override
        Map.Entry<Integer, V> element(final int key, final V value) {
            return new AbstractMap.SimpleImmutableEntry<>(key, value);
        }

        @Override
        void removeLast(final int key, final V value) {
            map.remove(key, value);
        }
    }
}
