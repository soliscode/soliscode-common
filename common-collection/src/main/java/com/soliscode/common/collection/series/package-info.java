/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

/// Series: sorted maps of points, one per key, that can also be read by position.
///
/// [Series] is a [java.util.NavigableMap] with an as-of lookup ([Series#valueAsOf]) and positional reads
/// ([Series#entryAt], [Series#indexOfKey], [Series#floorIndex] and the like). [AbstractSeries] implements it on a
/// [SeriesStorage], the storage strategy: [ParallelArraySeries] on [ParallelArrayStorage], two parallel arrays, and
/// [SegmentedArraySeries] on [SegmentedArrayStorage], arrays in segments. Those two are mutable and not thread-safe.
///
/// [ConcurrentSeries] is a [Series] safe to share between threads, and a [java.util.concurrent.ConcurrentNavigableMap]:
/// [CopyOnWriteSeries] publishes immutable states to readers that take no lock, and [ReadWriteLockedSeries] holds a
/// segmented series behind a read-write lock.
@NullMarked
package com.soliscode.common.collection.series;

import org.jspecify.annotations.NullMarked;
