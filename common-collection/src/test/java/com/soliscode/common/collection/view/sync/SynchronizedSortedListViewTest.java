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

package com.soliscode.common.collection.view.sync;

import java.lang.management.LockInfo;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.list.SortedArrayList;
import com.soliscode.common.collection.list.SortedList;
import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;

/// The views a [SynchronizedSortedListView] returns are synchronized on the list's mutex: a call through one,
/// made while another thread holds the mutex, waits for it.
@DisplayName("SynchronizedSortedListView's views share its mutex")
public class SynchronizedSortedListViewTest {

    /// How long a call may take to block on the mutex, or to finish once the mutex is released.
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Test
    @DisplayName("Calls on the descending list wait for the mutex the list was made with")
    public void descendingListHoldsTheMutex() throws InterruptedException {
        final Object mutex = new Object();
        final SortedList<Integer> descending = Views.synchronizedSortedList(list(), mutex).descendingList();

        assertEachWaitsFor(mutex, descending, calls());
    }

    @Test
    @DisplayName("Calls on the descending list wait for the list itself when it is its own mutex")
    public void descendingListHoldsTheListAsMutex() throws InterruptedException {
        final SortedList<Integer> synced = Views.synchronizedSortedList(list());

        assertEachWaitsFor(synced, synced.descendingList(), calls());
    }

    @Test
    @DisplayName("The descending list of the descending list is synchronized on the same mutex")
    public void descendingOfDescendingHoldsTheMutex() throws InterruptedException {
        final Object mutex = new Object();
        final SortedList<Integer> twice = Views.synchronizedSortedList(list(), mutex).descendingList().descendingList();

        assertThat(twice).containsExactly(10, 20, 30);
        assertEachWaitsFor(mutex, twice, calls());
    }

    @Test
    @DisplayName("Calls on the reversed list wait for the mutex")
    public void reversedHoldsTheMutex() throws InterruptedException {
        final Object mutex = new Object();
        final List<Integer> reversed = Views.synchronizedSortedList(list(), mutex).reversed();

        assertThat(reversed).containsExactly(30, 20, 10);
        final Map<String, Function<List<Integer>, @Nullable Object>> calls = new LinkedHashMap<>();
        calls.put("get", l -> l.get(0));
        calls.put("size", List::size);
        calls.put("contains", l -> l.contains(20));
        calls.put("getFirst", List::getFirst);
        calls.put("removeLast", List::removeLast);
        assertEachWaitsFor(mutex, reversed, calls);
    }

    @Test
    @DisplayName("Calls on the index and element sub-lists wait for the mutex")
    public void subListsHoldTheMutex() throws InterruptedException {
        final Object mutex = new Object();
        final SortedList<Integer> synced = Views.synchronizedSortedList(list(), mutex);

        assertEachWaitsFor(mutex, synced.subList(0, 3), calls());
        assertEachWaitsFor(mutex, synced.subList(Integer.valueOf(10), Integer.valueOf(31)), calls());
        assertEachWaitsFor(mutex, synced.subList(10, true, 30, true), calls());
        assertEachWaitsFor(mutex, synced.headList(31), calls());
        assertEachWaitsFor(mutex, synced.headList(30, true), calls());
        assertEachWaitsFor(mutex, synced.tailList(10), calls());
        assertEachWaitsFor(mutex, synced.tailList(10, true), calls());
    }

    @Test
    @DisplayName("forEach on the list and on its descending and reversed lists runs its action holding the mutex")
    public void forEachHoldsTheMutex() {
        final Object mutex = new Object();
        final SortedList<Integer> synced = Views.synchronizedSortedList(list(), mutex);
        final List<Boolean> held = new ArrayList<>();

        synced.forEach(e -> held.add(Thread.holdsLock(mutex)));
        synced.descendingList().forEach(e -> held.add(Thread.holdsLock(mutex)));
        synced.reversed().forEach(e -> held.add(Thread.holdsLock(mutex)));

        assertThat(held).hasSize(9).containsOnly(true);
    }

    @Test
    @DisplayName("The list and its views equal, hash and print as lists of their elements in their order")
    public void viewsAreListsOfTheirElements() {
        final SortedList<Integer> synced = Views.synchronizedSortedList(list());

        assertListOf(synced, List.of(10, 20, 30));
        assertListOf(synced.descendingList(), List.of(30, 20, 10));
        assertListOf(synced.reversed(), List.of(30, 20, 10));
        assertListOf(synced.subList(0, 2), List.of(10, 20));
        assertListOf(synced.headList(30), List.of(10, 20));
        assertThat(synced.equals(synced)).isTrue();
        assertThat(synced).isNotEqualTo(List.of(30, 20, 10));
    }

    /// Asserts that `list` equals `expected`, and has its hash code and string form.
    private static void assertListOf(final List<Integer> list, final List<Integer> expected) {
        assertThat(list.equals(expected)).isTrue();
        assertThat(expected.equals(list)).isTrue();
        assertThat(list.hashCode()).isEqualTo(expected.hashCode());
        assertThat(list.toString()).isEqualTo(expected.toString());
    }

    /// A sorted list of 10, 20 and 30.
    private static SortedList<Integer> list() {
        return new SortedArrayList<>(List.of(10, 20, 30));
    }

    /// Calls on a sorted list that read it and change it, each named.
    private static Map<String, Function<SortedList<Integer>, @Nullable Object>> calls() {
        final Map<String, Function<SortedList<Integer>, @Nullable Object>> calls = new LinkedHashMap<>();
        calls.put("get", l -> l.get(0));
        calls.put("size", SortedList::size);
        calls.put("contains", l -> l.contains(20));
        calls.put("lower", l -> l.lower(20));
        calls.put("ceilingIndex", l -> l.ceilingIndex(20));
        calls.put("search", l -> l.search(20));
        calls.put("add", l -> l.add(25));
        calls.put("remove", l -> l.remove((Object) 25));
        return calls;
    }

    /// Asserts that each call, made on `view` in another thread while this one holds `mutex`, blocks on `mutex`,
    /// and finishes once this thread releases it.
    private static <L> void assertEachWaitsFor(final Object mutex, final L view,
                                               final Map<String, Function<L, @Nullable Object>> calls)
            throws InterruptedException {
        for (final Map.Entry<String, Function<L, @Nullable Object>> call : calls.entrySet()) {
            assertWaitsFor(mutex, call.getKey(), () -> call.getValue().apply(view));
        }
    }

    /// Asserts that `call`, made in another thread while this one holds `mutex`, blocks on `mutex`, and finishes
    /// once this thread releases it.
    private static void assertWaitsFor(final Object mutex, final String name, final Runnable call)
            throws InterruptedException {
        final AtomicReference<@Nullable Throwable> failure = new AtomicReference<>();
        final Thread caller = new Thread(() -> {
            try {
                call.run();
            } catch (final Throwable t) {
                failure.set(t);
            }
        }, "caller-" + name);
        synchronized (mutex) {
            caller.start();
            final long deadline = System.nanoTime() + TIMEOUT.toNanos();
            while (caller.isAlive() && !blockedOn(caller, mutex) && System.nanoTime() < deadline) {
                Thread.onSpinWait();
            }
            assertThat(blockedOn(caller, mutex)).as("%s blocks on the mutex", name).isTrue();
        }
        caller.join(TIMEOUT.toMillis());
        assertThat(caller.isAlive()).as("%s finishes once the mutex is released", name).isFalse();
        assertThat(failure.get()).as("%s throws nothing", name).isNull();
    }

    /// Whether `thread` is blocked waiting to enter `monitor`.
    private static boolean blockedOn(final Thread thread, final Object monitor) {
        final ThreadInfo info = ManagementFactory.getThreadMXBean().getThreadInfo(thread.threadId());
        if (info == null || info.getThreadState() != Thread.State.BLOCKED) {
            return false;
        }
        final LockInfo lock = info.getLockInfo();
        return lock != null && lock.getIdentityHashCode() == System.identityHashCode(monitor)
                && lock.getClassName().equals(monitor.getClass().getName());
    }
}
