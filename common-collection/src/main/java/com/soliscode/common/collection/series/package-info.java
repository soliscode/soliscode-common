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
