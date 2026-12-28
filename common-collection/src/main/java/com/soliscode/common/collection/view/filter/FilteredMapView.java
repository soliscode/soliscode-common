/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.view.filter;

import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.view.mapping.MappedCollectionView;
import com.soliscode.common.collection.view.mapping.MappedIteratorView;

/// A view of an underlying map that contains only the entries whose key satisfies a key filter and whose value
/// satisfies a value filter. Query operations read through to the underlying map, and write operations write through
/// to it. An attempt to put an entry that does not satisfy the filters, or to set an entry's value to one that does
/// not satisfy the value filter, throws an [IllegalArgumentException].
///
/// A `put` of a key whose mapping the view hides (its value fails the value filter) replaces that mapping and
/// returns `null`, as for a key the view does not hold. The key set, the values and the entry set hold the visible
/// entries only, and their iterators read the underlying map's entry set.
///
/// `get` reads the underlying map's `get`. To test whether it holds a key, the view reads the key's value with `get`
/// too, unless its value filter is [#ANY_VALUE], when it reads `containsKey` instead. So in an access-ordered
/// `LinkedHashMap`, `get` is an access, which moves the entry, as the map's own `get` is (and so, during an
/// iteration of that map or a view of it, a structural change), and so are `containsKey`, `remove`, and the key
/// set's `contains` and `remove`, unless the value filter is [#ANY_VALUE]. `LinkedHashMap`'s own key set does
/// neither. So over an access-ordered map with a value filter, a key-set query made while a view of the same map is
/// being iterated can throw `ConcurrentModificationException`: `keySet().containsAll(keySet())`, for one.
///
/// @param <K> the class of the keys in the map.
/// @param <V> the class of the values in the map.
public class FilteredMapView<K,V> implements Map<K,V> {

    /// The value filter that accepts every value. A view with it tests whether it holds a key without reading the
    /// key's value, so its key queries are not accesses in an access-ordered `LinkedHashMap`. `Views.keyFilteredMap`
    /// uses it.
    public static final Predicate<@Nullable Object> ANY_VALUE = new AnyValue();

    private final Map<K,V> map;
    private final Predicate<? super K> keyFilter;
    private final Predicate<? super V> valueFilter;
    /// Whether the value filter is [#ANY_VALUE], so that a key query need not read the key's value.
    private final boolean anyValue;
    /// The key set, one for the view, so that it is equal to itself without a query of the map.
    private final KeySet keySet = new KeySet();

    /// Constructs a filtered view of the specified map using the provided key and value filters.
    ///
    /// @param mapArg the map that will be filtered.
    /// @param keyFilterArg the filter that the keys must satisfy.
    /// @param valueFilterArg the filter that the values must satisfy.
    /// @throws NullPointerException if the map or either filter is null.
    public FilteredMapView(final Map<K, V> mapArg, final Predicate<? super K> keyFilterArg,
                           final Predicate<? super V> valueFilterArg) {
        this.map = Objects.requireNonNull(mapArg);
        this.keyFilter = Objects.requireNonNull(keyFilterArg);
        this.valueFilter = Objects.requireNonNull(valueFilterArg);
        this.anyValue = valueFilterArg instanceof AnyValue;
    }

    @Override
    public int size() {
        return entrySet().size();
    }

    @Override
    public boolean isEmpty() {
        return map.isEmpty() || entrySet().isEmpty();
    }

    @Override
    public boolean containsKey(final @Nullable Object key) {
        return visible(key);
    }

    @Override
    public boolean containsValue(final @Nullable Object value) {
        for (final Entry<K, V> e : entrySet()) {
            if (Objects.equals(value, e.getValue())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public @Nullable V get(final @Nullable Object key) {
        if (applyKeyFilter(key)) {
            final V value = map.get(key);
            if (value != null && (anyValue || applyValueFilter(value))) {
                return value;
            }
        }
        return null;
    }

    @Override
    public @Nullable V remove(final @Nullable Object key) {
        if (visible(key)) {
            return map.remove(key);
        }
        return null;
    }

    @Override
    public void clear() {
        entrySet().clear();
    }

    @Override
    public Set<K> keySet() {
        return keySet;
    }

    @Override
    public Collection<V> values() {
        return new MappedCollectionView<>(entrySet(), Entry::getValue);
    }

    @Override
    public Set<Entry<K,V>> entrySet() {
        return new EntrySet();
    }

    @Override
    public boolean equals(final @Nullable Object o) {
        if (o == this) {
            return true;
        }
        if (o instanceof Map<?, ?> m) {
            return entrySet().equals(m.entrySet());
        }
        return false;
    }

    @Override
    public int hashCode() {
        return entrySet().hashCode();
    }

    /// Returns the visible entries in `AbstractMap`'s form, `{k1=v1, k2=v2}`, in the underlying map's order, with
    /// `(this Map)` for a key or value that is this view.
    ///
    /// @return the visible entries as a string.
    @Override
    public String toString() {
        final StringBuilder s = new StringBuilder("{");
        String separator = "";
        for (final Entry<K, V> e : entrySet()) {
            s.append(separator).append(show(e.getKey())).append('=').append(show(e.getValue()));
            separator = ", ";
        }
        return s.append('}').toString();
    }

    @SuppressWarnings("ReferenceEquality") // marks the map itself as a key or value, as AbstractMap.toString does
    private Object show(final @Nullable Object o) {
        return o == this ? "(this Map)" : String.valueOf(o);
    }

    @Override
    public void putAll(final Map<? extends K, ? extends V> m) {
        m.forEach(this::put);
    }

    /// Puts the mapping in the underlying map, if the key satisfies the key filter and the value the value filter.
    ///
    /// @param key the key.
    /// @param value the value.
    /// @return the value the view showed for the key, or `null` if it showed none (the key was absent, or its
    ///         mapping hidden, which this replaces).
    /// @throws IllegalArgumentException if the key or the value does not satisfy its filter; the map is unchanged.
    /// @throws ClassCastException if the key or the value is of a class its filter cannot take; the map is
    ///         unchanged.
    @Override
    public @Nullable V put(final K key, final V value) {
        return putChecked(key, value, map::put);
    }

    /// Returns the filter that the keys of this view satisfy.
    ///
    /// @return the key filter.
    public Predicate<? super K> getKeyFilter() {
        return keyFilter;
    }

    /// Returns the filter that the values of this view satisfy.
    ///
    /// @return the value filter.
    public Predicate<? super V> getValueFilter() {
        return valueFilter;
    }

    /// Puts a mapping through the given write, if the key and value satisfy the filters, and returns the old value
    /// the write replaced if the view showed it. Before the write it tests the key's old value against the value
    /// filter, so that a filter that throws on it throws before anything is written; the value returned is the one
    /// the write itself returned, so that over a concurrent map it is the value this write replaced.
    ///
    /// @param key the key.
    /// @param value the value.
    /// @param write the write to the underlying map, such as its `put`, returning the old value or `null`.
    /// @return the old value the write replaced, if it is not `null` and satisfies the value filter, or `null`.
    /// @throws IllegalArgumentException if the key or the value does not satisfy its filter; nothing is written.
    /// @throws ClassCastException if the key or the value is of a class its filter cannot take; nothing is written.
    protected @Nullable V putChecked(final K key, final V value,
                                     final BiFunction<? super K, ? super V, ? extends @Nullable V> write) {
        checkFilter(key, value);
        if (!anyValue) {
            final V current = map.get(key);
            if (current != null) {
                // Its result is read again from the write's return; this call is for a filter that throws.
                applyValueFilter(current);
            }
        }
        final V old = write.apply(key, value);
        return old != null && (anyValue || applyValueFilter(old)) ? old : null;
    }

    /// Refuses a key and value that do not satisfy the key and value filters. It calls the filters directly, so
    /// that an exception one throws, a `ClassCastException` for an argument of a class it cannot take among them,
    /// reaches the caller.
    ///
    /// @param k the key to test.
    /// @param v the value to test.
    /// @throws IllegalArgumentException if the key does not satisfy the key filter or the value the value filter.
    protected void checkFilter(final K k, final V v) {
        if (!keyFilter.test(k)) {
            throw new IllegalArgumentException("key " + k + " does not satisfy the key filter");
        }
        checkValue(v);
    }

    /// Refuses a value that does not satisfy the value filter, calling the filter directly.
    ///
    /// @param v the value to test.
    /// @throws IllegalArgumentException if the value does not satisfy the value filter.
    private void checkValue(final V v) {
        if (!valueFilter.test(v)) {
            throw new IllegalArgumentException("value " + v + " does not satisfy the value filter");
        }
    }

    /// Tests the specified object against the key filter, treating an object of the wrong class as not satisfying it.
    ///
    /// @param o the object to test.
    /// @return `true` if the object satisfies the key filter, `false` if it does not or if the filter cannot accept
    ///         its class.
    @SuppressWarnings("unchecked")
    protected boolean applyKeyFilter(final @Nullable Object o) {
        try {
            return keyFilter.test((K) o);
        } catch (ClassCastException _) {
            return false;
        }
    }

    /// Tests the specified object against the value filter, treating an object of the wrong class as not satisfying
    /// it.
    ///
    /// @param o the object to test.
    /// @return `true` if the object satisfies the value filter, `false` if it does not or if the filter cannot accept
    ///         its class.
    @SuppressWarnings("unchecked")
    protected boolean applyValueFilter(final @Nullable Object o) {
        try {
            return valueFilter.test((V) o);
        } catch (ClassCastException _) {
            return false;
        }
    }

    /// Whether the view holds the key: it satisfies the key filter, the underlying map holds it, and its value
    /// satisfies the value filter. One `get`, and a `containsKey` only if the value is `null`; only `containsKey` if
    /// the value filter is [#ANY_VALUE].
    private boolean visible(final @Nullable Object key) {
        if (!applyKeyFilter(key)) {
            return false;
        }
        if (anyValue) {
            return map.containsKey(key);
        }
        final V value = map.get(key);
        if (value != null) {
            return applyValueFilter(value);
        }
        return map.containsKey(key) && applyValueFilter(null);
    }

    /// The characteristics of a spliterator over a view of the underlying map's keys or entries: `DISTINCT`, and
    /// `ORDERED` if the map's key set's spliterator is.
    private int characteristics() {
        return Spliterator.DISTINCT | (map.keySet().spliterator().characteristics() & Spliterator.ORDERED);
    }

    /// The class of [#ANY_VALUE], which a view recognises by its class (a lambda's identity is not guaranteed).
    private static final class AnyValue implements Predicate<@Nullable Object> {
        @Override
        public boolean test(final @Nullable Object value) {
            return true;
        }
    }

    private final class EntryFilter implements Predicate<Map.Entry<? super K,? super V>> {
        @Override
        public boolean test(final Entry<? super K, ? super V> entry) {
            return applyKeyFilter(entry.getKey()) && applyValueFilter(entry.getValue());
        }
    }

    /// The entry set: the underlying map's entries that pass both filters, each handed out as a [FilteredEntry].
    /// `forEach`, `toArray` and `spliterator` go through `iterator()`. `stream()` wraps the entries of the underlying
    /// entry set's stream, filtered, so that a short-circuiting stream reads no further than it needs, and
    /// `removeIf` passes wrapped entries to the underlying entry set's own `removeIf`, so that over a concurrent map
    /// an entry is removed only while it holds the value the predicate tested.
    /// `add` and `addAll` throw `UnsupportedOperationException`, as [Map#entrySet()] says.
    private final class EntrySet extends AbstractSet<Entry<K, V>> {
        private final FilteredSetView<Entry<K, V>> base = new FilteredSetView<>(map.entrySet(), new EntryFilter());

        @Override
        public Iterator<Entry<K, V>> iterator() {
            return new MappedIteratorView<>(base.iterator(), FilteredEntry::new);
        }

        @Override
        public Spliterator<Entry<K, V>> spliterator() {
            return Spliterators.spliterator(this, characteristics());
        }

        @Override
        public Stream<Entry<K, V>> stream() {
            return base.stream().map(FilteredEntry::new);
        }

        @Override
        public int size() {
            return base.size();
        }

        @Override
        public boolean isEmpty() {
            return base.isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            return o != null && base.contains(o);
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            return o != null && base.remove(o);
        }

        @Override
        public void clear() {
            base.clear();
        }

        @Override
        public boolean removeIf(final Predicate<? super Entry<K, V>> filter) {
            Objects.requireNonNull(filter, "filter");
            return base.removeIf(e -> filter.test(new FilteredEntry(e)));
        }
    }

    /// The key set: the keys of the visible entries, iterated through the entry set, so that iterating never calls
    /// the underlying map's `get`. `add` and `addAll` throw `UnsupportedOperationException`, as [Map#keySet()] says.
    private final class KeySet extends AbstractSet<K> {
        @Override
        public Iterator<K> iterator() {
            return new MappedIteratorView<>(entrySet().iterator(), Entry::getKey);
        }

        @Override
        public Spliterator<K> spliterator() {
            return Spliterators.spliterator(this, characteristics());
        }

        @Override
        public Stream<K> stream() {
            return entrySet().stream().map(Entry::getKey);
        }

        @Override
        public int size() {
            return FilteredMapView.this.size();
        }

        @Override
        public boolean isEmpty() {
            return FilteredMapView.this.isEmpty();
        }

        @Override
        public boolean contains(final @Nullable Object o) {
            return visible(o);
        }

        @Override
        public boolean remove(final @Nullable Object o) {
            if (visible(o)) {
                map.remove(o);
                return true;
            }
            return false;
        }

        @Override
        public void clear() {
            FilteredMapView.this.clear();
        }
    }

    /// An entry of the underlying map, whose `setValue` refuses a value the value filter refuses and otherwise
    /// writes through.
    private final class FilteredEntry implements Entry<K, V> {
        private final Entry<K, V> entry;

        FilteredEntry(final Entry<K, V> entryArg) {
            this.entry = entryArg;
        }

        @Override
        public K getKey() {
            return entry.getKey();
        }

        @Override
        public V getValue() {
            return entry.getValue();
        }

        @Override
        public V setValue(final V value) {
            checkValue(value);
            return entry.setValue(value);
        }

        @Override
        public boolean equals(final @Nullable Object o) {
            return o instanceof Map.Entry<?, ?> e && Objects.equals(getKey(), e.getKey())
                    && Objects.equals(getValue(), e.getValue());
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(getKey()) ^ Objects.hashCode(getValue());
        }

        @Override
        public String toString() {
            return getKey() + "=" + getValue();
        }
    }
}
