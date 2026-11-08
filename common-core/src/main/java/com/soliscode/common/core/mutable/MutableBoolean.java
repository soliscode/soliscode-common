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

package com.soliscode.common.core.mutable;

import java.io.Serializable;

import org.jspecify.annotations.Nullable;

/// The MutableBoolean class wraps a value of the primitive type `boolean` in an object. An object of type
/// `MutableBoolean` contains a single field whose type is `boolean`. This class should be used in cases where a
/// `mutable` version of the 'Boolean' class is needed.
///
/// @author evanbergstrom
/// @since  1.0
/// @see Boolean
public final class MutableBoolean implements Comparable<MutableBoolean>, Mutable<Boolean>, Serializable {

    @java.io.Serial
    private static final long serialVersionUID = 1L;

    /// The value held, part of the serialized form.
    private boolean value;

    /// Creates a `MutableBoolean` object representing the `value` argument.
    /// @param   valueArg   the value of the `MutableBoolean`.
    private MutableBoolean(final boolean valueArg) {
        this.value = valueArg;
    }

    /// Returns a `MutableBoolean` instance representing the specified `boolean` value.
    ///
    /// @param  value a boolean value.
    /// @return a `MutableBoolean` instance representing `value`.
    public static MutableBoolean valueOf(final boolean value) {
        return new MutableBoolean(value);
    }

    /// Returns a `MutableBoolean` with a value represented by the specified string.  The `MutableBoolean` returned
    /// represents a true value if the string argument is not `null`and is equal, ignoring case, to the string `"true"`.
    /// Otherwise, a false value is returned, including for a null argument.
    ///
    /// @param   value a string.
    /// @return  the `MutableBoolean` value represented by the string.
    public static MutableBoolean valueOf(final @Nullable String value) {
        return new MutableBoolean(Boolean.parseBoolean(value));
    }

    /// Sets the value to `value`.
    ///
    /// @param valueArg the new value.
    public void set(final boolean valueArg) {
        this.value = valueArg;
    }

    /// Returns the current value.
    ///
    /// @return the current value
    public boolean get() {
        return value;
    }

    // Returns an immutable `Boolean` object with the same value as this `MutableBoolean`.
    // @return A `Boolean` object with the same value as this one.
    @Override
    public Boolean immutable() {
        return value;
    }

    /// Returns `true` if and only if the argument is not `null` and is a `MutableBoolean` object that
    /// represents the same `boolean` value as this object.
    ///
    /// @param   obj   the object to compare with.
    /// @return  `true` if the MutableBoolean objects represent the same value, `false` otherwise.
    @Override
    public boolean equals(final @Nullable Object obj) {
        if (obj instanceof MutableBoolean other) {
            return value == other.value;
        }
        return false;
    }

    /// Returns a hash code for this `MutableBoolean` object.
    ///
    /// @return  the integer `1231` if this object represents `true`; returns the integer `1237` if this object
    ///          represents `false`.
    @Override
    public int hashCode() {
        return Boolean.hashCode(value);
    }

    /// Returns a `String` object representing this MutableBoolean's value.  If this object represents the value `true`,
    /// a string equal to "true" is returned. Otherwise, a string equal to "false" is returned.
    ///
    /// @return a string representation of this object.
    @Override
    public String toString() {
        return String.valueOf(value);
    }

    /// Compares this `MutableBoolean` instance with another.
    ///
    /// @param   obj the `MutableBoolean` instance to be compared
    /// @return  zero if this object represents the same boolean value as the argument; a positive value if this object
    ///          represents true and the argument represents false; and a negative value if this object represents
    ///          false and the argument represents true
    /// @throws  NullPointerException if the argument is `null`
    /// @see     Comparable
    @Override
    public int compareTo(final MutableBoolean obj) {
        return Boolean.compare(value, obj.value);
    }
}
