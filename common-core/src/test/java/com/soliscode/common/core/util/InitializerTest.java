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

package com.soliscode.common.core.util;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Tests for Initializer")
public class InitializerTest {

    private static final int THREADS = 8;

    private static final long WAIT_SECONDS = 10;

    @Test
    @DisplayName("The supplier is called once, and every get() returns the same instance")
    public void supplierCalledOnce() {
        final AtomicInteger calls = new AtomicInteger();
        final Initializer<Object> initializer = new Initializer<>(() -> {
            calls.incrementAndGet();
            return new Object();
        });

        final Object first = initializer.get();
        assertThat(initializer.get()).isSameAs(first);
        assertThat(initializer.get()).isSameAs(first);
        assertThat(calls).hasValue(1);
    }

    @Test
    @DisplayName("A RuntimeException from the supplier propagates unwrapped, and the next get() tries again")
    public void runtimeExceptionPropagatesAndRetries() {
        final IllegalArgumentException failure = new IllegalArgumentException("first call");
        assertPropagatesThenRetries(failure);
    }

    @Test
    @DisplayName("An Error from the supplier propagates unwrapped, and the next get() tries again")
    public void errorPropagatesAndRetries() {
        final AssertionError failure = new AssertionError("first call");
        assertPropagatesThenRetries(failure);
    }

    @Test
    @DisplayName("A checked exception the supplier throws sneakily propagates unwrapped, and get() tries again")
    public void checkedExceptionPropagatesAndRetries() {
        final IOException failure = new IOException("first call");
        assertPropagatesThenRetries(failure);
    }

    @Test
    @DisplayName("A null supplier is refused")
    public void nullSupplierRefused() {
        assertThatNullPointerException()
            .isThrownBy(() -> new Initializer<Object>(null))
            .withMessage("supplier");
    }

    @Test
    @DisplayName("A null result is refused and not kept, and the next get() tries again")
    public void nullResultRefusedAndRetried() {
        final AtomicInteger calls = new AtomicInteger();
        final Object value = new Object();
        final Initializer<Object> initializer = new Initializer<>(() ->
            calls.incrementAndGet() == 1 ? null : value);

        assertThatNullPointerException()
            .isThrownBy(initializer::get)
            .withMessage("the supplier returned null");
        assertThat(initializer.get()).isSameAs(value);
        assertThat(initializer.get()).isSameAs(value);
        assertThat(calls).hasValue(2);
    }

    @Test
    @DisplayName("A supplier that calls get() on its own initializer is refused, and a later get() works")
    public void reentrantSupplierRefused() {
        final AtomicInteger calls = new AtomicInteger();
        final Object value = new Object();
        final List<Initializer<Object>> self = new ArrayList<>();
        final Initializer<Object> initializer = new Initializer<>(() -> {
            if (calls.incrementAndGet() == 1) {
                return self.getFirst().get();
            }
            return value;
        });
        self.add(initializer);

        assertThatIllegalStateException()
            .isThrownBy(initializer::get)
            .withMessage("the supplier called get() on its own initializer");
        assertThat(initializer.get()).isSameAs(value);
        assertThat(calls).hasValue(2);
    }

    @Test
    @Timeout(30)
    @DisplayName("Threads that call get() at once wait for one call of the supplier, and all get its value")
    public void concurrentGetCallsSupplierOnce() throws InterruptedException {
        final AtomicInteger calls = new AtomicInteger();
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final Initializer<Object> initializer = new Initializer<>(() -> {
            calls.incrementAndGet();
            entered.countDown();
            awaitOrFail(release);
            return new Object();
        });

        final AtomicReferenceArray<Object> results = new AtomicReferenceArray<>(THREADS);
        final List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            final int index = i;
            threads.add(Thread.ofPlatform().start(() -> results.set(index, initializer.get())));
        }

        try {
            assertThat(entered.await(WAIT_SECONDS, TimeUnit.SECONDS)).as("a thread entered the supplier").isTrue();
            final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
            while (countBlocked(threads) < THREADS - 1) {
                assertThat(System.nanoTime() - deadline).as("the other threads blocked on the lock").isNegative();
                Thread.onSpinWait();
            }
        } finally {
            // Released on failure too, so that no thread is left waiting in the supplier after the test.
            release.countDown();
        }
        for (final Thread thread : threads) {
            thread.join(TimeUnit.SECONDS.toMillis(WAIT_SECONDS));
            assertThat(thread.isAlive()).as("thread finished").isFalse();
        }

        assertThat(calls).hasValue(1);
        final Object first = results.get(0);
        assertThat(first).isNotNull();
        for (int i = 0; i < THREADS; i++) {
            assertThat(results.get(i)).isSameAs(first);
        }
    }

    private static void assertPropagatesThenRetries(final Throwable failure) {
        final AtomicInteger calls = new AtomicInteger();
        final Object value = new Object();
        final Initializer<Object> initializer = new Initializer<>(() -> {
            if (calls.incrementAndGet() == 1) {
                throw InitializerTest.<RuntimeException>sneakyThrow(failure);
            }
            return value;
        });

        assertThatThrownBy(initializer::get).isSameAs(failure);
        assertThat(initializer.get()).isSameAs(value);
        assertThat(initializer.get()).isSameAs(value);
        assertThat(calls).hasValue(2);
    }

    private static long countBlocked(final List<Thread> threads) {
        return threads.stream().filter(t -> t.getState() == Thread.State.BLOCKED).count();
    }

    private static void awaitOrFail(final CountDownLatch latch) {
        try {
            if (!latch.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("the test did not release the supplier");
            }
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted", e);
        }
    }

    // Throws any throwable, checked or not, without wrapping it, as a supplier cannot declare one.
    @SuppressWarnings("unchecked") // the cast to E is erased, so the checked exception passes unchanged
    private static <E extends Throwable> E sneakyThrow(final Throwable t) throws E {
        throw (E) t;
    }
}
