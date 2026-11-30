/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.map;

import java.util.Comparator;
import java.util.Objects;

import com.soliscode.common.core.util.Preconditions;

/// Class used for the keys in a [TypedHashMap].
///
/// @param <K> The type of the key.
/// @param <V> The type of the object stored in the map for the key.
/// @author evanbergstrom
/// @since 1.0.0
public class TypedKey<K, V> {

    private final K key;
    private final Class<V> valueClass;

    /// The constructor for a `TypedKey`.
    ///
    /// @param keyArg         The name of the key.
    /// @param valueClassArg  The class of the value returned by the key.
    /// @throws NullPointerException if `keyArg` or `valueClassArg` is `null`, with the message `key must not be null`
    ///     or `valueClass must not be null`
    public TypedKey(final K keyArg, final Class<V> valueClassArg) {
        this.key = Preconditions.notNull(keyArg, "key");
        this.valueClass = Preconditions.notNull(valueClassArg, "valueClass");
    }

    /// Utility function for creating instances of `TypedKey`.
    ///
    /// @param <K> the type of the key
    /// @param <V> the type of the value stored in the map for the key.
    /// @param key the key.
    /// @param valueClass The class object for the value class.
    /// @return A new instance of `TypedKey`
    /// @throws NullPointerException if `key` or `valueClass` is `null`
    public static <K, V> TypedKey<K, V> of(final K key, final Class<V> valueClass) {
        return new TypedKey<>(key, valueClass);
    }

    /// Creates a typed key for factors where the class is a generic type. This version of the method relaxes the
    /// type checking for the class object, so the keys can be created for values where the type is a generic type.
    ///
    /// For example, trying to create a key with the `of()` method will fail:
    /// ```java
    ///      TypedKe&lt;String, List&lt;Double>> key = TypedKey.of("KeyName", List.class);
    /// ```
    /// Using his version of the method will succeed:
    /// ```java
    ///      TypedKey&lt;String, List&lt;Double>> key = TypedKey.ofGenericType("KeyName", List.class);
    /// ```
    ///
    /// @param <K>        the type of the key
    /// @param <V>        the type of the value stored in the map for the key.
    /// @param key        the key.
    /// @param valueClass the class that the value must be.
    /// @return The typed key for the name and class.
    /// @throws NullPointerException if either the `name` or `valueClass` argument is null.
    @SuppressWarnings("unchecked")
    public static <K, V> TypedKey<K, V> ofGenericType(final K key, final Class<?> valueClass) {
        return new TypedKey<>(key, (Class<V>) valueClass);
    }

    /// Gets the name of the key.
    ///
    /// @return the name of the key.
    public K getKey() {
        return key;
    }

    /// Gets the type of the value for the key.
    /// @return the class object for the value.
    public Class<V> getValueClass() {
        return valueClass;
    }

    /// Creates a hash code for the key.
    ///
    /// @return the hash code.
    @Override
    public int hashCode() {
        return Objects.hash(key, valueClass);
    }

    /// Compare this object to another object for equality.
    ///
    /// @param other An object to compare this one too.
    /// @return {code true} is the objects are equal and `false` if they are not.
    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        } else if (other == null) {
            return false;
        } else if (other instanceof TypedKey<?, ?> otherKey) {
            return Objects.equals(key, otherKey.key) && Objects.equals(valueClass, otherKey.valueClass);
        } else {
            return false;
        }
    }

    /// Converts the typed key into it's string representation. The string representation of the key will be:
    /// `["key","class"]`.
    ///
    /// @return the string representation of the key.
    @Override
    public String toString() {
        return "[" + key + "," + valueClass.getSimpleName() + "]";
    }

    /// Returns a comparator that orders typed keys by their keys, ignoring their value classes.
    ///
    /// @param <K>           the type of the key
    /// @param keyComparator the comparator for the keys
    /// @return a comparator that compares the keys of two typed keys with `keyComparator`
    public static <K> Comparator<TypedKey<K,?>> compareByKey(final Comparator<? super K> keyComparator) {
        return (o1, o2) -> keyComparator.compare(o1.getKey(), o2.getKey());
    }
}
