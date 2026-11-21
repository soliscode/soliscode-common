/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.series;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.Series;

import static org.assertj.core.api.Assertions.assertThat;

/// Contract for [valueAt(int)][Series#valueAt(int)]: the value of the point at each index, in the series' order, and
/// [IndexOutOfBoundsException] naming `index` outside `[0, size())`. It is checked on a series of one point and one of
/// [#defaultSize()] points, and on an empty series.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ValueAtContract<S extends Series<K, V>, K, V> extends SeriesContractSupport<S, K, V> {

    /// Tests that `valueAt` returns the value of the point at each index, from the first to the last.
    @Test
    @DisplayName("valueAt(int) returns the value of the point at each index")
    default void valueAtReturnsEachPointsValue() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            for (int i = 0; i < layout.size(); i++) {
                assertThat(series.valueAt(i)).as("valueAt(%d) of %d", i, layout.size()).isEqualTo(layout.valueAt(i));
            }
        }
    }

    /// Tests that `valueAt` refuses the indexes outside `[0, size())`, on a series with points and on an empty one.
    @Test
    @DisplayName("valueAt(int) throws IndexOutOfBoundsException naming index outside [0, size())")
    default void valueAtRefusesIndexOutOfRange() {
        for (final SeriesLayout<K, V> layout : layouts()) {
            final S series = createSeries(layout);
            assertIndexRefused(layout.size(), series::valueAt);
        }
        final S empty = provider().emptyInstance();
        assertIndexRefused(0, empty::valueAt);
    }
}
