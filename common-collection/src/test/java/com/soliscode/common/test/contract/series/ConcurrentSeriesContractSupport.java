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
package com.soliscode.common.test.contract.series;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.safety.ContentionCoordinator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

/// Support for the [ConcurrentSeries] contracts (concurrent-series.md section 7.1): the size of a concurrent run,
/// the keys and values it writes, and the checks the contracts share.
///
/// A concurrent check runs [#RUN_THREADS] threads in all on a [ContentionCoordinator], each a fixed number of calls,
/// so that it is bounded in threads; the coordinator's start and shutdown limits and the `@ConcurrencyTest`
/// annotation's `@Timeout` bound it in time. The names are not soliscode-test's `THREADS` and `ITERATIONS`, which
/// `ConcurrentSeriesContract` inherits too, and which count threads per operation.
///
/// The keys of a run are unique keys from the key provider, sorted in the order of the series under test, so that
/// "the next key" is after the last point of a series or view in its own order. The values are unique, so that a
/// value read says which write put it. The provider gives the same instances on every call, so a check draws all
/// the keys it needs, and all the values, in one call each.
///
/// @param <S> the type of series
/// @param <K> the type of keys
/// @param <V> the type of values
public interface ConcurrentSeriesContractSupport<S extends ConcurrentSeries<K, V>, K, V>
        extends SeriesContractSupport<S, K, V> {

    /// The number of threads a concurrent check runs, in all.
    int RUN_THREADS = 4;

    /// The number of calls each thread of a concurrent check makes, unless the check says otherwise.
    int RUN_CALLS = 400;

    /// The number of points in a block the concurrent `putAll` and `clear` checks write in one call.
    int BLOCK = 8;

    /// Counts down the calls one side of a concurrent check makes, so that the other side, on whose calls a race
    /// depends, runs until that side is done rather than for a number of calls that may end first. Each thread of the
    /// other side makes one call on the coordinator, [#until], which runs its body at least once and then again until
    /// the side is done, the thread is interrupted (the coordinator interrupts its workers after its shutdown limit),
    /// or [#UNTIL_SECONDS] have passed, so that a side that hangs never leaves a thread spinning.
    ///
    /// Safe to share between threads.
    final class Countdown {
        /// The longest a side that runs [#until] the other is done goes on, in case the other side hangs.
        public static final long UNTIL_SECONDS = 10;

        private final AtomicLong left;

        /// Makes a countdown of `calls` calls.
        ///
        /// @param calls the calls the side makes
        public Countdown(final long calls) {
            this.left = new AtomicLong(calls);
        }

        /// Returns an operation that runs `operation` and counts the call; if the call throws, the side is done at
        /// once, so that the other side stops and the failure is reported rather than a timeout.
        ///
        /// @param <S> the type of the subject
        /// @param operation the side's operation
        /// @return the counted operation
        public <S> Consumer<S> counting(final Consumer<S> operation) {
            return subject -> {
                try {
                    operation.accept(subject);
                } catch (final RuntimeException | Error e) {
                    left.set(0);
                    throw e;
                } finally {
                    left.decrementAndGet();
                }
            };
        }

        /// Returns an operation that runs `body` at least once, then again until the side this counts is done, the
        /// thread is interrupted, or [#UNTIL_SECONDS] have passed.
        ///
        /// @param <S> the type of the subject
        /// @param body what the other side does each time
        /// @return the operation, for one call on the coordinator
        public <S> Consumer<S> until(final Consumer<S> body) {
            return subject -> {
                final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(UNTIL_SECONDS);
                do {
                    body.accept(subject);
                } while (!isDone() && !Thread.currentThread().isInterrupted() && System.nanoTime() < deadline);
            };
        }

        /// Returns whether the side has made all its calls.
        ///
        /// @return whether it is done
        public boolean isDone() {
            return left.get() <= 0;
        }
    }

    /// Returns a random int in `[0, bound)`.
    ///
    /// @param bound the bound, positive
    /// @return the int
    default int randomIndex(final int bound) {
        return ThreadLocalRandom.current().nextInt(bound);
    }

    /// Returns `count` unique keys, sorted in the order of the series the provider makes.
    ///
    /// @param count how many
    /// @return the keys, in the series' order
    default List<K> runKeys(final int count) {
        final Comparator<? super K> order = order(provider().emptyInstance());
        final List<K> keys = new ArrayList<>(keyProvider().createUniqueInstances(count));
        keys.sort(order);
        for (int i = 1; i < keys.size(); i++) {
            assertThat(order.compare(keys.get(i - 1), keys.get(i))).as("the provider's keys are distinct").isNegative();
        }
        return keys;
    }

    /// Returns `count` unique values.
    ///
    /// @param count how many
    /// @return the values
    default List<V> runValues(final int count) {
        return new ArrayList<>(valueProvider().createUniqueInstances(count));
    }

    /// Returns a new coordinator for a concurrent check.
    ///
    /// @return the coordinator
    default ContentionCoordinator<S> contention() {
        return new ContentionCoordinator<>();
    }

    /// Returns a thread-safe record of the values written at each key, empty for each, to which a check adds a value
    /// before the call that writes it.
    ///
    /// @param keys the keys
    /// @return the record
    default Map<K, Set<V>> writtenAt(final List<K> keys) {
        final Map<K, Set<V>> written = new ConcurrentHashMap<>();
        for (final K key : keys) {
            written.put(key, ConcurrentHashMap.newKeySet());
        }
        return written;
    }

    /// Asserts that a point read under contention is one a write made: its key is one of the run's, and its value
    /// one written at that key.
    ///
    /// @param written the values written at each key
    /// @param key the key read
    /// @param value the value read
    /// @param description what was read, for the failure message
    default void assertWritten(final Map<K, Set<V>> written, final K key, final V value, final String description) {
        final Set<V> values = written.get(key);
        assertThat(values).as("%s: the key %s is one of the run's", description, key).isNotNull();
        assertThat(values).as("%s: the value at %s is one written there", description, key).contains(value);
    }

    /// Asserts that keys are in strictly increasing order.
    ///
    /// @param order the order
    /// @param keys the keys
    /// @param description what the keys are, for the failure message
    default void assertStrictlyOrdered(final Comparator<? super K> order, final List<K> keys,
                                       final String description) {
        for (int i = 1; i < keys.size(); i++) {
            if (order.compare(keys.get(i - 1), keys.get(i)) >= 0) {
                fail("%s: %s is not before %s, at %d", description, keys.get(i - 1), keys.get(i), i);
            }
        }
    }

    /// Asserts that an exception a call made under contention is an [IndexOutOfBoundsException] naming one of the
    /// arguments, which the positional methods may throw when another thread changes the series between two calls.
    /// Any other exception is rethrown, so that it fails the test as itself, not as a failed check: the coverage
    /// test counts only failed checks as a break seen.
    ///
    /// @param thrown the exception
    /// @param arguments the arguments it may name
    default void assertIndexRace(final RuntimeException thrown, final String... arguments) {
        if (!(thrown instanceof IndexOutOfBoundsException)) {
            throw thrown;
        }
        final String message = String.valueOf(thrown.getMessage());
        for (final String argument : arguments) {
            if (message.matches("(?s).*\\b" + argument + "\\b.*")) {
                return;
            }
        }
        fail("%s names none of %s", thrown, List.of(arguments));
    }

    /// Returns block `b` of the keys, in reverse order, each with the value.
    ///
    /// @param keys the keys, in the series' order
    /// @param b the block
    /// @param value the value
    /// @return the block, as a map in reverse order
    default Map<K, V> blockOf(final List<K> keys, final int b, final V value) {
        final Map<K, V> points = new LinkedHashMap<>();
        for (int i = BLOCK - 1; i >= 0; i--) {
            points.put(keys.get(b * BLOCK + i), value);
        }
        return points;
    }
}
