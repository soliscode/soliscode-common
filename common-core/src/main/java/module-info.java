/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

/// SolisCode's common core: argument checks, predicates and lazy initialisation (`core.util`), builders
/// (`core.builder`), mutable holders (`core.mutable`) and a base class for proxies (`core.proxy`).
///
/// Every exported package is public API. Nullness is marked with JSpecify's annotations, which a dependent reads
/// through this module when it resolves `org.jspecify`; nothing needs them at run time.
///
/// @since 1.0.0
module com.soliscode.common.core {
    requires static transitive org.jspecify;

    exports com.soliscode.common.core.builder;
    exports com.soliscode.common.core.mutable;
    exports com.soliscode.common.core.proxy;
    exports com.soliscode.common.core.util;
}
