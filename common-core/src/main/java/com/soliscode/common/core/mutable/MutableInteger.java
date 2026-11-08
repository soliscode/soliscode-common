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

/// The MutableInteger class wraps a value of the primitive type `int` in an object. An object of type
/// `MutableInteger` contains a single field whose type is `int`. This class should be used in cases where a
/// `mutable` version of the 'Integer' class is needed.
///
/// @author evanbergstrom
/// @since  1.0
/// @see Integer
public final class MutableInteger extends Number implements Comparable<MutableInteger>, Mutable<Integer>, Serializable {

    @java.io.Serial
    private static final long serialVersionUID = 1L;

    /// The value held, part of the serialized form.
    private int value;

    /// Creates a `MutableInteger` object representing the `value` argument.
    /// @param   valueArg   the value of the `MutableInteger`.
    private MutableInteger(final int valueArg) {
        this.value = valueArg;
    }

    /// Returns a `MutableInteger` instance representing the specified `int` value.
    ///
    /// @param  value an int value.
    /// @return a `MutableInteger` instance representing `value`.
    public static MutableInteger valueOf(final int value) {
        return new MutableInteger(value);
    }

    /// Returns a `MutableInteger` with a value represented by the specified string.
    ///
    /// @param   value a string.
    /// @return  the `MutableInteger` value represented by the string.
    public static MutableInteger valueOf(final String value) {
        return new MutableInteger(Integer.parseInt(value));
    }

    /// Sets the value to `value`.
    ///
    /// @param valueArg the new value.
    public void set(final int valueArg) {
        this.value = valueArg;
    }

    /// Returns the current value.
    ///
    /// @return the current value
    public int get() {
        return value;
    }

    // Returns an immutable `Integer` object with the same value as this `MutableInteger`.
    // @return A `Integer` object with the same value as this one.
    @Override
    public Integer immutable() {
        return value;
    }

    /// Returns `true` if and only if the argument is not `null` and is a `MutableInteger` object that
    /// represents the same `int` value as this object.
    ///
    /// @param   obj   the object to compare with.
    /// @return  `true` if the MutableInteger objects represent the same value, `false` otherwise.
    @Override
    public boolean equals(final @Nullable Object obj) {
        if (obj instanceof MutableInteger other) {
            return value == other.value;
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(value);
    }

    @Override
    public String toString() {
        return Integer.toString(value);
    }

    @Override
    public int compareTo(final MutableInteger o) {
        return Integer.compare(value, o.value);
    }

    /// Returns the value of this `MutableInteger` as an `int`.
    /// @return the value as an `int`.
    @Override
    public int intValue() {
        return value;
    }

    /// Returns the value of this `MutableInteger` as an `long`.
    /// @return the value as an `long`.
    @Override
    public long longValue() {
        return value;
    }

    /// Returns the value of this `MutableInteger` as an `float`.
    /// @return the value as an `float`.
    @Override
    public float floatValue() {
        return (float) value;
    }

    /// Returns the value of this `MutableInteger` as an `double`.
    /// @return the value as an `double`.
    @Override
    public double doubleValue() {
        return value;
    }
}
