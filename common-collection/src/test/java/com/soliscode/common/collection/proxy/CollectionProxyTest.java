/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection.proxy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.CollectionOps;
import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;

/// Tests that [CollectionProxy]'s `retainAll`, which every proxy and the reversed list view inherit, retains
/// through to the collection it wraps and says whether it changed (#7; it returned `containsAll` and retained
/// nothing).
class CollectionProxyTest {

    @Test
    @DisplayName("retainAll on a proxy removes the other elements from the wrapped collection")
    void retainAllRetainsThroughTheProxy() {
        List<Integer> original = new ArrayList<>(List.of(1, 2, 3));
        CollectionProxy<Integer> proxy = new CollectionProxy<>(original);
        assertThat(proxy.retainAll(List.of(1))).isTrue();
        assertThat(original).containsExactly(1);
        assertThat(proxy.retainAll(List.of(1, 4))).isFalse();
        assertThat(original).containsExactly(1);
    }

    @Test
    @DisplayName("CollectionOps.retainAll on a proxy retains and says whether it changed")
    void collectionOpsRetainAllOnAProxy() {
        List<Integer> original = new ArrayList<>(List.of(1, 2, 3));
        assertThat(CollectionOps.retainAll(new CollectionProxy<>(original), List.of(1))).isTrue();
        assertThat(original).containsExactly(1);
    }

    @Test
    @DisplayName("retainAll on a reversed list view retains through to the list")
    void retainAllOnAReversedListView() {
        List<Integer> original = new ArrayList<>(List.of(1, 2, 3, 4));
        List<Integer> reversed = Views.reverseList(original);
        assertThat(reversed.retainAll(List.of(2, 4))).isTrue();
        assertThat(original).containsExactly(2, 4);
        assertThat(reversed).containsExactly(4, 2);
    }
}
