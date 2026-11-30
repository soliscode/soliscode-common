/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection;

import java.util.Comparator;
import java.util.List;
import java.util.Spliterator;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.ListCursor;
import com.soliscode.common.collection.list.ListOps;
import com.soliscode.common.collection.list.MappedListCursor;
import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.map.TypedKey;
import com.soliscode.common.collection.view.filter.FilteredSpliteratorView;
import com.soliscode.common.collection.view.mapping.MappedCollectionView;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/// The constructors and methods that check their arguments with `Preconditions` name the argument they refuse (#59).
@DisplayName("Refused arguments are named")
public class ArgumentMessagesTest {

    private static final List<Integer> LIST = List.of(1, 2, 3);
    private static final Function<Integer, Integer> IDENTITY = Function.identity();
    private static final Comparator<Integer> ORDER = Comparator.naturalOrder();

    @Test
    @DisplayName("SortedArrayList refuses a negative initial capacity, naming it and giving the value")
    public void sortedArrayListInitialCapacity() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SortedArrayList<Integer>(-1))
                .withMessage("initialCapacity must be 0 or more: -1");
    }

    @Test
    @DisplayName("TypedKey refuses a null key or value class, naming it")
    public void typedKey() {
        assertThatNullPointerException()
                .isThrownBy(() -> TypedKey.of(null, Integer.class))
                .withMessage("key must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> TypedKey.of("a", null))
                .withMessage("valueClass must not be null");
    }

    @Test
    @DisplayName("ListCursor refuses a null list, naming it, from either constructor")
    public void listCursor() {
        assertThatNullPointerException()
                .isThrownBy(() -> new ListCursor<Integer>(null))
                .withMessage("list must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new ListCursor<Integer>(null, 0))
                .withMessage("list must not be null");
    }

    @Test
    @DisplayName("MappedListCursor refuses a null list, mapper or comparator, naming it, from either constructor")
    public void mappedListCursor() {
        assertThatNullPointerException()
                .isThrownBy(() -> new MappedListCursor<Integer, Integer>(null, IDENTITY, ORDER))
                .withMessage("list must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new MappedListCursor<Integer, Integer>(LIST, null, ORDER))
                .withMessage("mapper must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new MappedListCursor<Integer, Integer>(LIST, IDENTITY, null))
                .withMessage("compare must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new MappedListCursor<Integer, Integer>(LIST, 0, IDENTITY, null))
                .withMessage("compare must not be null");
    }

    @Test
    @DisplayName("ListOps.binarySearch refuses a null key, naming it")
    public void binarySearchKey() {
        assertThatNullPointerException()
                .isThrownBy(() -> ListOps.binarySearch(LIST, null, ORDER, 0, LIST.size()))
                .withMessage("key must not be null");
    }

    @Test
    @DisplayName("MappedCollectionView with an unmapper refuses a null collection, mapper or unmapper, naming it")
    public void mappedCollectionView() {
        assertThatNullPointerException()
                .isThrownBy(() -> new MappedCollectionView<Integer, Integer>(null, IDENTITY, IDENTITY))
                .withMessage("collection must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new MappedCollectionView<Integer, Integer>(LIST, null, IDENTITY))
                .withMessage("mapper must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new MappedCollectionView<Integer, Integer>(LIST, IDENTITY, null))
                .withMessage("unmapper must not be null");
    }

    @Test
    @DisplayName("FilteredSpliteratorView refuses a null spliterator or filter, naming it")
    public void filteredSpliteratorView() {
        final Spliterator<Integer> spliterator = LIST.spliterator();

        assertThatNullPointerException()
                .isThrownBy(() -> new FilteredSpliteratorView<Integer>(null, x -> true))
                .withMessage("iterator must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new FilteredSpliteratorView<>(spliterator, null))
                .withMessage("filter must not be null");
    }
}
