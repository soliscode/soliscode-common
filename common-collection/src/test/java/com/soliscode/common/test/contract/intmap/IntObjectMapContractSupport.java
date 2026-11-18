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

package com.soliscode.common.test.contract.intmap;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.soliscode.common.collection.map.IntObjectMap;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Support for the [IntObjectMap] contracts (int-object-map.md section 5): the map under test, the keys it can hold,
/// and the checks the contracts share.
///
/// The values are strings made from their keys by [#value(int)], a new instance at each call, so that a contract that
/// compares values compares them with `equals`, not by identity.
///
/// @param <M> the type of map
public interface IntObjectMapContractSupport<M extends IntObjectMap<String>> {

    /// A new, empty map.
    ///
    /// @return the map
    M emptyMap();

    /// Distinct keys the map can hold, at least 8, its least and greatest among them if it has bounds. The concurrent
    /// contracts write all of them.
    ///
    /// @return the keys
    int[] keys();

    /// A key the map cannot hold, if there is one.
    ///
    /// @return the key, or empty if the map can hold every `int`
    OptionalInt unstorableKey();

    /// The value the contracts put for a key: a new instance at each call.
    ///
    /// @param key the key
    /// @return the value
    static String value(final int key) {
        return new StringBuilder("v").append(key).toString();
    }

    /// Another value for a key, not equal to [#value(int)].
    ///
    /// @param key the key
    /// @return the value
    static String otherValue(final int key) {
        return new StringBuilder("w").append(key).toString();
    }

    /// The key at an index of [#keys()].
    ///
    /// @param i the index
    /// @return the key
    default int key(final int i) {
        return keys()[i];
    }

    /// A new map holding the first keys of [#keys()], each with its [#value(int)].
    ///
    /// @param count how many keys
    /// @return the map
    default M mapOf(final int count) {
        final M map = emptyMap();
        for (int i = 0; i < count; i++) {
            map.put(key(i), value(key(i)));
        }
        return map;
    }

    /// The entries a map made by [#mapOf(int)] holds, in a [HashMap].
    ///
    /// @param count how many keys
    /// @return the entries
    default Map<Integer, String> expectedOf(final int count) {
        final Map<Integer, String> expected = new HashMap<>();
        for (int i = 0; i < count; i++) {
            expected.put(key(i), value(key(i)));
        }
        return expected;
    }

    /// Checks that a call throws [NullPointerException] naming an argument.
    ///
    /// @param argument the argument's name
    /// @param call the call
    default void assertNullRefused(final String argument, final ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(NullPointerException.class).hasMessage(argument);
    }
}
