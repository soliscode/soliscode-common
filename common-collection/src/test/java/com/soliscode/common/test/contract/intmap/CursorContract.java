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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.IntObjectCursor;
import com.soliscode.common.collection.map.IntObjectMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Contract for [cursor()][IntObjectMap#cursor()]: a cursor visits each entry once, and refuses to read before its
/// first [advance][IntObjectCursor#advance()] and after its last.
///
/// @param <M> the type of map
public interface CursorContract<M extends IntObjectMap<String>> extends IntObjectMapContractSupport<M> {

    /// Tests that a cursor visits each entry once and then reports no more.
    @Test
    @DisplayName("A cursor visits each entry once")
    default void cursorVisitsEachEntryOnce() {
        final M map = mapOf(6);
        final Map<Integer, String> seen = new HashMap<>();
        final IntObjectCursor<String> cursor = map.cursor();
        while (cursor.advance()) {
            assertThat(seen.put(cursor.key(), cursor.value())).as("%d seen twice", cursor.key()).isNull();
        }
        assertThat(seen).isEqualTo(expectedOf(6));
        assertThat(cursor.advance()).isFalse();
        assertThat(emptyMap().cursor().advance()).isFalse();
    }

    /// Tests that a cursor's `key` and `value` throw [IllegalStateException] before the first `advance` and after
    /// the last.
    @Test
    @DisplayName("A cursor's key and value throw IllegalStateException off an entry")
    default void cursorRefusesReadsOffEntry() {
        final IntObjectCursor<String> cursor = mapOf(1).cursor();
        assertThatThrownBy(cursor::key).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(cursor::value).isInstanceOf(IllegalStateException.class);
        assertThat(cursor.advance()).isTrue();
        assertThat(cursor.key()).isEqualTo(key(0));
        assertThat(cursor.advance()).isFalse();
        assertThatThrownBy(cursor::key).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(cursor::value).isInstanceOf(IllegalStateException.class);
    }
}
