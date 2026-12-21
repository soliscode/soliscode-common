/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

/// SolisCode's common collections: sorted array lists (`collection.list`), series (`collection.series`), identity
/// sets (`collection.set`), typed, bidirectional, multi- and int-keyed maps (`collection.map`), segmented arrays
/// (`collection.array`), proxies (`collection.proxy`), and views of collections, made by
/// [com.soliscode.common.collection.view.Views].
///
/// Every exported package is public API. The views' implementations, in the packages under `collection.view`,
/// are not exported: get a view through `Views`, and name it by its interface.
///
/// @since 1.0.0
module com.soliscode.common.collection {
    requires transitive com.soliscode.common.core;
    requires static transitive org.jspecify;

    exports com.soliscode.common.collection;
    exports com.soliscode.common.collection.array;
    exports com.soliscode.common.collection.list;
    exports com.soliscode.common.collection.map;
    exports com.soliscode.common.collection.proxy;
    exports com.soliscode.common.collection.series;
    exports com.soliscode.common.collection.set;
    exports com.soliscode.common.collection.view;
}
