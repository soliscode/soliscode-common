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

package com.soliscode.common.collection.view.locked;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Consumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.view.Views;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Tests that each call on a [LockedIterableView] holds the lock it should while it reaches the underlying
/// iterable, and that no lock is held once the call returns or throws.
@DisplayName("Tests of LockedIterableView's locking")
public class LockedIterableViewTest {

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    private final RecordingIterable underlying = new RecordingIterable(List.of(1, 2, 3, 4), lock);

    private final LockedIterableView<Integer> view = new LockedIterableView<>(underlying, lock);

    @Test
    @DisplayName("The iterator's next() holds the read lock and releases it")
    void iteratorNextHoldsReadLock() {
        final Iterator<Integer> iterator = view.iterator();

        assertThat(iterator.next()).isEqualTo(1);

        assertThat(underlying.holds).containsExactly(Hold.READ);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("The iterator's next() releases the read lock when it throws")
    void iteratorNextReleasesReadLockWhenItThrows() {
        final Iterator<Integer> iterator = new LockedIterableView<>(new RecordingIterable(List.of(), lock), lock)
                .iterator();

        assertThatThrownBy(iterator::next).isInstanceOf(NoSuchElementException.class);

        assertNoLockHeld();
    }

    @Test
    @DisplayName("The iterator's forEachRemaining() holds the read lock and releases it")
    void iteratorForEachRemainingHoldsReadLock() {
        final Iterator<Integer> iterator = view.iterator();
        iterator.next();
        underlying.holds.clear();

        final List<Integer> seen = new ArrayList<>();
        iterator.forEachRemaining(recording(seen));

        assertThat(seen).containsExactly(2, 3, 4);
        assertThat(underlying.holds).isNotEmpty().containsOnly(Hold.READ);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("The iterator's remove() holds the write lock and releases it")
    void iteratorRemoveHoldsWriteLock() {
        final Iterator<Integer> iterator = view.iterator();
        iterator.next();
        underlying.holds.clear();

        iterator.remove();

        assertThat(underlying.holds).containsExactly(Hold.WRITE);
        assertThat(underlying.elements).containsExactly(2, 3, 4);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("forEach() holds the read lock and releases it")
    void forEachHoldsReadLock() {
        final List<Integer> seen = new ArrayList<>();

        view.forEach(recording(seen));

        assertThat(seen).containsExactly(1, 2, 3, 4);
        assertThat(underlying.holds).isNotEmpty().containsOnly(Hold.READ);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("The spliterator's tryAdvance() holds the read lock and releases it")
    void spliteratorTryAdvanceHoldsReadLock() {
        final List<Integer> seen = new ArrayList<>();

        assertThat(view.spliterator().tryAdvance(recording(seen))).isTrue();

        assertThat(seen).containsExactly(1);
        assertThat(underlying.holds).isNotEmpty().containsOnly(Hold.READ);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("The spliterator's forEachRemaining() holds the read lock and releases it")
    void spliteratorForEachRemainingHoldsReadLock() {
        final List<Integer> seen = new ArrayList<>();

        view.spliterator().forEachRemaining(recording(seen));

        assertThat(seen).containsExactly(1, 2, 3, 4);
        assertThat(underlying.holds).isNotEmpty().containsOnly(Hold.READ);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("The spliterator's estimateSize() and getExactSizeIfKnown() hold the read lock and release it")
    void spliteratorSizesHoldReadLock() {
        final Spliterator<Integer> spliterator = view.spliterator();

        assertThat(spliterator.estimateSize()).isEqualTo(4);
        assertThat(spliterator.getExactSizeIfKnown()).isEqualTo(4);

        assertThat(underlying.holds).hasSize(2).containsOnly(Hold.READ);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("The spliterator's trySplit() holds the read lock, and the part split off is locked too")
    void spliteratorTrySplitReturnsLockedSpliterator() {
        final Spliterator<Integer> spliterator = view.spliterator();

        final Spliterator<Integer> prefix = spliterator.trySplit();

        assertThat(prefix).isNotNull();
        assertThat(underlying.holds).containsExactly(Hold.READ);
        assertNoLockHeld();
        underlying.holds.clear();

        final List<Integer> seen = new ArrayList<>();
        assertThat(prefix.tryAdvance(recording(seen))).isTrue();
        prefix.forEachRemaining(recording(seen));
        spliterator.forEachRemaining(recording(seen));

        assertThat(seen).containsExactly(1, 2, 3, 4);
        assertThat(underlying.holds).isNotEmpty().containsOnly(Hold.READ);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("The spliterator's trySplit() returns null when the underlying spliterator cannot split")
    void spliteratorTrySplitReturnsNullWhenUnderlyingCannotSplit() {
        final Spliterator<Integer> spliterator =
                new LockedIterableView<>(new RecordingIterable(List.of(1), lock), lock).spliterator();

        assertThat(spliterator.trySplit()).isNull();
        assertNoLockHeld();
    }

    @Test
    @DisplayName("Views.lockedIterable(iterable, lock) returns a view locked by the lock given")
    void viewsLockedIterableWithLockUsesTheLock() {
        final List<Integer> seen = new ArrayList<>();

        final Iterable<Integer> locked = Views.lockedIterable(underlying, lock);
        locked.forEach(recording(seen));

        assertThat(locked).isInstanceOf(LockedIterableView.class);
        assertThat(seen).containsExactly(1, 2, 3, 4);
        assertThat(underlying.holds).isNotEmpty().containsOnly(Hold.READ);
        assertNoLockHeld();
    }

    @Test
    @DisplayName("Views.lockedIterable(iterable) returns a locked view of the iterable")
    void viewsLockedIterableReturnsLockedView() {
        final Iterable<Integer> locked = Views.lockedIterable(new ArrayList<>(List.of(1, 2, 3)));

        assertThat(locked).isInstanceOf(LockedIterableView.class).containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("A null iterable or lock is refused with an exception naming it")
    void nullArgumentsAreRefused() {
        assertThatNullPointerException().isThrownBy(() -> Views.lockedIterable(null)).withMessage("iterable");
        assertThatNullPointerException().isThrownBy(() -> Views.lockedIterable(null, lock)).withMessage("iterable");
        assertThatNullPointerException().isThrownBy(() -> Views.lockedIterable(underlying, null)).withMessage("lock");
    }

    private Consumer<Integer> recording(final List<Integer> seen) {
        return element -> {
            underlying.record();
            seen.add(element);
        };
    }

    private void assertNoLockHeld() {
        assertThat(lock.getReadLockCount()).as("read locks held").isZero();
        assertThat(lock.isWriteLocked()).as("write lock held").isFalse();
    }

    /// The lock the current thread holds when the underlying iterable is reached.
    private enum Hold { NONE, READ, WRITE, BOTH }

    /// An iterable over a list that records, at each call that reaches its elements, which lock the current thread
    /// holds.
    private static final class RecordingIterable implements Iterable<Integer> {

        private final List<Integer> elements;

        private final ReentrantReadWriteLock lock;

        private final List<Hold> holds = new ArrayList<>();

        RecordingIterable(final List<Integer> elementsArg, final ReentrantReadWriteLock lockArg) {
            this.elements = new ArrayList<>(elementsArg);
            this.lock = lockArg;
        }

        @Override
        public Iterator<Integer> iterator() {
            final Iterator<Integer> iterator = elements.iterator();
            return new Iterator<>() {

                @Override
                public boolean hasNext() {
                    return iterator.hasNext();
                }

                @Override
                public Integer next() {
                    record();
                    return iterator.next();
                }

                @Override
                public void remove() {
                    record();
                    iterator.remove();
                }
            };
        }

        @Override
        public Spliterator<Integer> spliterator() {
            return new RecordingSpliterator(elements.spliterator());
        }

        void record() {
            final boolean read = lock.getReadHoldCount() == 1;
            final boolean write = lock.isWriteLockedByCurrentThread();
            if (read && write) {
                holds.add(Hold.BOTH);
            } else if (read) {
                holds.add(Hold.READ);
            } else if (write) {
                holds.add(Hold.WRITE);
            } else {
                holds.add(Hold.NONE);
            }
        }

        /// A spliterator that records the lock held at each call that reaches the elements, and whose split-off
        /// parts record too.
        private final class RecordingSpliterator implements Spliterator<Integer> {

            private final Spliterator<Integer> spliterator;

            RecordingSpliterator(final Spliterator<Integer> spliteratorArg) {
                this.spliterator = spliteratorArg;
            }

            @Override
            public boolean tryAdvance(final Consumer<? super Integer> action) {
                record();
                return spliterator.tryAdvance(action);
            }

            @Override
            public void forEachRemaining(final Consumer<? super Integer> action) {
                record();
                spliterator.forEachRemaining(action);
            }

            @Override
            public Spliterator<Integer> trySplit() {
                record();
                final Spliterator<Integer> prefix = spliterator.trySplit();
                return prefix == null ? null : new RecordingSpliterator(prefix);
            }

            @Override
            public long estimateSize() {
                record();
                return spliterator.estimateSize();
            }

            @Override
            public long getExactSizeIfKnown() {
                record();
                return spliterator.getExactSizeIfKnown();
            }

            @Override
            public int characteristics() {
                return spliterator.characteristics();
            }
        }
    }
}
