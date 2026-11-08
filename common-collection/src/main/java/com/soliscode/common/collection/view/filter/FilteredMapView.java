/*
 * Copyright 2024 Evan Bergstrom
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

package com.soliscode.common.collection.view.filter;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.view.mapping.MappedCollectionView;

/// A view of an underlying map that contains only the entries whose key satisfies a key filter and whose value
/// satisfies a value filter. Query operations read through to the underlying map, and write operations write through
/// to it. An attempt to put an entry that does not satisfy the filters throws an [IllegalArgumentException].
///
/// @param <K> the class of the keys in the map.
/// @param <V> the class of the values in the map.
public class FilteredMapView<K,V> implements Map<K,V> {

    private final Map<K,V> map;
    private final Predicate<? super K> keyFilter;
    private final Predicate<? super V> valueFilter;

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
    public boolean containsKey(final Object key) {
        return  get(key) != null;
    }

    @Override
    public boolean containsValue(final Object value) {
        return entrySet().stream().anyMatch((e) -> e.getValue().equals(value));
    }

    @Override
    public @Nullable V get(final Object key) {
        if (applyKeyFilter(key)) {
            V value = map.get(key);
            if (value != null && applyValueFilter(value)) {
                return value;
            }
        }
        return null;
    }

    @Override
    public @Nullable V remove(final Object key) {
        if (get(key) != null) {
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
        return new FilteredSetView<>(map.keySet(), this::applyKeyFilter);
    }

    @Override
    public Collection<V> values() {
        return new MappedCollectionView<>(entrySet(), Entry::getValue);
    }

    @Override
    public Set<Entry<K,V>> entrySet() {
        return new FilteredSetView<>(map.entrySet(), new EntryFilter());
    }

    @Override
    public boolean equals(final Object o) {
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
        int code = 0;
        for (final Entry<K, V> entry : entrySet()) {
            code += entry.hashCode();
        }
        return code;
    }

    @Override
    public void putAll(final Map<? extends K, ? extends V> m) {
        m.forEach(this::put);
    }

    @Override
    public @Nullable V put(final K key, final V value) {
        if (applyFilter(key, value)) {
            return map.put(key, value);
        }
        throw new IllegalArgumentException();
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

    /// Tests whether the specified key and value satisfy the key and value filters.
    ///
    /// @param k the key to test.
    /// @param v the value to test.
    /// @return `true` if the key satisfies the key filter and the value satisfies the value filter.
    protected boolean applyFilter(final K k, final V v) {
        return applyKeyFilter(k) && applyValueFilter(v);
    }

    /// Tests the specified object against the key filter, treating an object of the wrong class as not satisfying it.
    ///
    /// @param o the object to test.
    /// @return `true` if the object satisfies the key filter, `false` if it does not or if the filter cannot accept
    ///         its class.
    @SuppressWarnings("unchecked")
    protected boolean applyKeyFilter(final Object o) {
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
    protected boolean applyValueFilter(final Object o) {
        try {
            return valueFilter.test((V) o);
        } catch (ClassCastException _) {
            return false;
        }
    }

    /// Tests whether the key and value of the specified entry satisfy the key and value filters.
    ///
    /// @param entry the entry to test.
    /// @return `true` if the entry's key satisfies the key filter and its value satisfies the value filter.
    protected boolean applyEntryFilter(final Map.Entry<K,V> entry) {
        return keyFilter.test(entry.getKey()) && valueFilter.test(entry.getValue());
    }

    private final class EntryFilter implements Predicate<Map.Entry<? super K,? super V>> {
        @Override
        public boolean test(final Entry<? super K, ? super V> entry) {
            return applyKeyFilter(entry.getKey()) && applyValueFilter(entry.getValue());
        }
    }
}


