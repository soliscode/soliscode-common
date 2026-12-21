/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

/// Adapters that present one collection type as another: a collection as a `Set`, an iterable as a
/// `Collection`.
///
/// Not exported by the module `com.soliscode.common.collection`, and not public API: a minor or patch release may
/// change or remove its classes. Get these views through [com.soliscode.common.collection.view.Views].
@NullMarked
package com.soliscode.common.collection.view.adapter;

import org.jspecify.annotations.NullMarked;
