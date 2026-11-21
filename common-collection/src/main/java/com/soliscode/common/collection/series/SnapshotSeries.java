/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.series;

import java.util.Comparator;

import org.jspecify.annotations.Nullable;

/// A root series on a storage that already holds points: a published state of a [CopyOnWriteSeries] or a snapshot
/// (on a [FrozenStorage], immutable), or a writer's fork of one (on a [CopyOnWriteStorage]). See
/// concurrent-series.md section 3.1.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
final class SnapshotSeries<K, V> extends AbstractSeries<K, V> {

    private final SeriesStorage<K, V> points;

    /// Makes a series on `pointsArg`, whose points are in the order of `comparatorArg`.
    SnapshotSeries(final SeriesStorage<K, V> pointsArg, final @Nullable Comparator<? super K> comparatorArg) {
        super(pointsArg, comparatorArg, true);
        this.points = pointsArg;
    }

    /// The storage.
    SeriesStorage<K, V> points() {
        return points;
    }
}
