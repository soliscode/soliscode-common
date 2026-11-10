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
