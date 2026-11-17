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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.common.collection.series.CopyOnWriteSeries;
import com.soliscode.test.breakable.Break;

/// Makes a [ConcurrentSeries] that can be broken, one way at a time, so that `ConcurrentSeriesContractCoverageTest`
/// can show that each contract of [ConcurrentSeriesContract] fails when what it checks is wrong
/// (concurrent-series.md section 7.1). Each break is a `public static final` [Break] field; with no break, the
/// series is a correct one.
///
/// The concurrent series are `final`, so the series made here is a [Proxy] of [ConcurrentSeries] whose handler hands
/// each call to a [CopyOnWriteSeries], but for the method a break changes. It forwards `equals`, `hashCode`,
/// `toString` and the default methods like any other call, and rethrows the cause of an
/// [InvocationTargetException], so that a correct series throws what the copy-on-write series throws. The views it
/// returns are the copy-on-write series' own, but where a break changes a view method.
///
/// A break that only a concurrent test can see waits between its read and its write for the call that races it:
/// another call of the same method that has made its read, a completed write (`put`, `remove`, `replaceAll`), or a
/// read (`size`, `snapshot`) that started after the broken call noted the count. It yields while it waits, at most
/// [#WAIT_MILLIS] for a wait and [#BUDGET_MILLIS] for all the waits of one series, so that a break adds little to a
/// run and never makes a test hang.
///
/// Safe to share between threads, as [CopyOnWriteSeries] is, with no break; a broken series is as broken under
/// contention as its break makes it.
public final class BreakableConcurrentSeries {

    /// `snapshot` returns the live series.
    public static final Break SNAPSHOT_IS_LIVE = new Break("snapshot returns the live series");
    /// `putAll` puts point by point, and stops at a null value, leaving the points before it.
    public static final Break PUT_ALL_STOPS_AT_NULL = new Break("putAll stops at a null, keeping the points before");
    /// `putAll` checks every entry first, then puts point by point, waiting for a reader after the first.
    public static final Break PUT_ALL_ONE_BY_ONE = new Break("putAll adds its points one at a time");
    /// `replaceAll` replaces point by point, and stops where the function throws or returns null.
    public static final Break REPLACE_ALL_STOPS_AT_FAILURE =
            new Break("replaceAll stops at a failure, keeping the rest");
    /// `computeIfAbsent` calls its function twice on an absent key.
    public static final Break COMPUTE_IF_ABSENT_CALLS_TWICE = new Break("computeIfAbsent calls its function twice");
    /// `compute` runs its function outside the lock, so a write from it is allowed.
    public static final Break COMPUTE_OUTSIDE_LOCK = new Break("compute runs its function outside the lock");
    /// `computeIfPresent` runs its function outside the lock, so a write from it is allowed.
    public static final Break COMPUTE_IF_PRESENT_OUTSIDE_LOCK =
            new Break("computeIfPresent runs its function outside the lock");
    /// `merge` runs its function outside the lock, so a write from it is allowed.
    public static final Break MERGE_OUTSIDE_LOCK = new Break("merge runs its function outside the lock");
    /// `clear` removes the points one by one, waiting for a reader after the first.
    public static final Break CLEAR_ONE_BY_ONE = new Break("clear removes its points one at a time");
    /// `setValueAt` reads the old value, waits for another call to read it too, then writes.
    public static final Break SET_VALUE_AT_NOT_ATOMIC = new Break("setValueAt reads, then writes");
    /// `removeAt` reads the point, waits for another call to read it too, then removes it.
    public static final Break REMOVE_AT_NOT_ATOMIC = new Break("removeAt reads, then removes");
    /// `pollFirstEntry` reads the first point, waits for another call to read it too, then removes it.
    public static final Break POLL_FIRST_NOT_ATOMIC = new Break("pollFirstEntry reads, then removes");
    /// `pollLastEntry` reads the last point, waits for another call to read it too, then removes it.
    public static final Break POLL_LAST_NOT_ATOMIC = new Break("pollLastEntry reads, then removes");
    /// The four-argument `subMap` returns a copy of the view.
    public static final Break SUB_MAP_FOUR_ARG_COPY = new Break("subMap(from, b, to, b) returns a copy");
    /// The two-argument `subMap` returns a copy of the view.
    public static final Break SUB_MAP_COPY = new Break("subMap(from, to) returns a copy");
    /// The two-argument `headMap` returns a copy of the view.
    public static final Break HEAD_MAP_TWO_ARG_COPY = new Break("headMap(to, b) returns a copy");
    /// The one-argument `headMap` returns a copy of the view.
    public static final Break HEAD_MAP_COPY = new Break("headMap(to) returns a copy");
    /// The two-argument `tailMap` returns a copy of the view.
    public static final Break TAIL_MAP_TWO_ARG_COPY = new Break("tailMap(from, b) returns a copy");
    /// The one-argument `tailMap` returns a copy of the view.
    public static final Break TAIL_MAP_COPY = new Break("tailMap(from) returns a copy");
    /// `descendingMap` returns a copy of the view.
    public static final Break DESCENDING_MAP_COPY = new Break("descendingMap returns a copy");
    /// `reversed` returns a copy of the view.
    public static final Break REVERSED_COPY = new Break("reversed returns a copy");
    /// `subSeries` returns a live index range: each call on the view is made on `subSeries(from, to)` made again.
    public static final Break SUB_SERIES_LIVE_INDEXES = new Break("subSeries is a live index range");
    /// `keySet`'s iterator throws [ConcurrentModificationException] after the series changes.
    public static final Break KEY_SET_FAIL_FAST = new Break("keySet's iterator is fail-fast");
    /// The entry set's iterator returns entries whose `setValue` writes through.
    public static final Break ENTRY_WRITES_THROUGH = new Break("the entry set's entries write through");
    /// `entryAt` reads the key and the value in two calls, waiting for a write between them.
    public static final Break ENTRY_AT_TORN = new Break("entryAt reads the key and the value apart");
    /// `hashCode` reads each point with calls of its own, waiting for a write halfway.
    public static final Break HASH_CODE_TORN = new Break("hashCode reads the points one at a time");

    /// The longest a broken call waits for the call that races it.
    static final long WAIT_MILLIS = 50;

    /// The longest all the waits of one series may take, after which a break no longer waits.
    static final long BUDGET_MILLIS = 2000;

    private BreakableConcurrentSeries() {
    }

    /// Makes an empty series with the given breaks.
    ///
    /// @param <K> the type of keys
    /// @param <V> the type of values
    /// @param breaks the breaks
    /// @return the series
    public static <K, V> ConcurrentSeries<K, V> create(final Set<Break> breaks) {
        return proxy(new Handler(breaks, new CopyOnWriteSeries<>()));
    }

    /// Makes a series of the points of `map`, with the given breaks.
    ///
    /// @param <K> the type of keys
    /// @param <V> the type of values
    /// @param breaks the breaks
    /// @param map the points
    /// @return the series
    public static <K, V> ConcurrentSeries<K, V> create(final Set<Break> breaks,
                                                     final Map<? extends K, ? extends V> map) {
        final CopyOnWriteSeries<Object, Object> delegate = new CopyOnWriteSeries<>();
        delegate.putAll(map);
        return proxy(new Handler(breaks, delegate));
    }

    /// Returns a proxy of [ConcurrentSeries] on a handler.
    @SuppressWarnings("unchecked") // a proxy of ConcurrentSeries is one, of whatever key and value types
    private static <K, V> ConcurrentSeries<K, V> proxy(final InvocationHandler handler) {
        return (ConcurrentSeries<K, V>) Proxy.newProxyInstance(ConcurrentSeries.class.getClassLoader(),
                new Class<?>[] {ConcurrentSeries.class}, handler);
    }

    /// Calls a method on a target, rethrowing what it throws.
    private static @Nullable Object call(final Object target, final Method method, final @Nullable Object[] args)
            throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (final InvocationTargetException e) {
            throw Objects.requireNonNull(e.getCause());
        }
    }

    /// The handler: the series' state is the copy-on-write series it holds; the counts are those the breaks wait on.
    private static final class Handler implements InvocationHandler {
        /// A marker: the method's break is not on, so the call goes to the delegate.
        private static final Object NOT_BROKEN = new Object();

        private final Set<Break> breaks;
        private final CopyOnWriteSeries<Object, Object> delegate;
        private final AtomicLong writesDone = new AtomicLong();
        private final AtomicLong readsStarted = new AtomicLong();
        private final AtomicLong readsDone = new AtomicLong();
        private final Map<String, AtomicLong> sameReads = new ConcurrentHashMap<>();
        private final AtomicLong waitedNanos = new AtomicLong();

        Handler(final Set<Break> breaksArg, final CopyOnWriteSeries<Object, Object> delegateArg) {
            this.breaks = Set.copyOf(breaksArg);
            this.delegate = delegateArg;
        }

        private boolean has(final Break b) {
            return breaks.contains(b);
        }

        @Override
        public @Nullable Object invoke(final Object proxy, final Method method, final @Nullable Object[] args)
                throws Throwable {
            final String name = method.getName();
            final int n = args == null ? 0 : args.length;
            final Object[] a = args == null ? new Object[0] : args;
            @Nullable Object result = write(name, n, a);
            if (result == NOT_BROKEN) {
                result = brokenAtomicity(name, n, a);
            }
            if (result == NOT_BROKEN) {
                result = readOrView(name, n, a, proxy, method);
            }
            // Every other method, and every method whose break is off, is the copy-on-write series'.
            return result == NOT_BROKEN ? call(delegate, method, a) : result;
        }

        /// Handles the writes, counting them, and the breaks of the compound writes; [#NOT_BROKEN] for any other call.
        private @Nullable Object write(final String name, final int n, final Object[] a) throws Throwable {
            switch (name) {
                case "put" -> {
                    if (n == 2) {
                        return written(delegate.put(a[0], a[1]));
                    }
                }
                case "remove" -> {
                    if (n == 1) {
                        return written(delegate.remove(a[0]));
                    }
                }
                case "replaceAll" -> {
                    @SuppressWarnings("unchecked") // replaceAll's argument is a BiFunction of keys and values
                    final BiFunction<Object, Object, Object> function = (BiFunction<Object, Object, Object>) a[0];
                    return replaceAll(function);
                }
                case "putAll" -> {
                    @SuppressWarnings("unchecked") // putAll's argument is a map of keys to values
                    final Map<Object, Object> map = (Map<Object, Object>) a[0];
                    putAll(map);
                    return null;
                }
                case "clear" -> {
                    if (has(CLEAR_ONE_BY_ONE)) {
                        clearOneByOne();
                        return null;
                    }
                }
                case "computeIfAbsent" -> {
                    if (has(COMPUTE_IF_ABSENT_CALLS_TWICE)) {
                        @SuppressWarnings("unchecked") // computeIfAbsent's second argument is a Function of keys
                        final Function<Object, Object> f = (Function<Object, Object>) a[1];
                        if (!delegate.containsKey(a[0])) {
                            f.apply(a[0]);
                        }
                        return delegate.computeIfAbsent(a[0], f);
                    }
                }
                case "compute", "computeIfPresent", "merge" -> {
                    final @Nullable Object result = computeOutsideLock(name, a);
                    if (result != NOT_BROKEN) {
                        return result;
                    }
                }
                default -> {
                    // Not one of these methods.
                }
            }
            return NOT_BROKEN;
        }

        /// Handles the breaks that make a positional or polling write, or `hashCode`, see two states; [#NOT_BROKEN]
        /// for any other call.
        private @Nullable Object brokenAtomicity(final String name, final int n, final Object[] a) throws Throwable {
            switch (name) {
                case "setValueAt" -> {
                    if (has(SET_VALUE_AT_NOT_ATOMIC)) {
                        final int index = (Integer) a[0];
                        final Object old = delegate.valueAt(index);
                        awaitSame(name);
                        delegate.setValueAt(index, a[1]);
                        writesDone.incrementAndGet();
                        return old;
                    }
                }
                case "removeAt" -> {
                    if (has(REMOVE_AT_NOT_ATOMIC)) {
                        final Map.Entry<Object, Object> e = delegate.entryAt((Integer) a[0]);
                        awaitSame(name);
                        return removedLater(e);
                    }
                }
                case "pollFirstEntry" -> {
                    if (has(POLL_FIRST_NOT_ATOMIC)) {
                        final Map.@Nullable Entry<Object, Object> e = delegate.firstEntry();
                        if (e == null) {
                            return null;
                        }
                        awaitSame(name);
                        return removedLater(e);
                    }
                }
                case "pollLastEntry" -> {
                    if (has(POLL_LAST_NOT_ATOMIC)) {
                        final Map.@Nullable Entry<Object, Object> e = delegate.lastEntry();
                        if (e == null) {
                            return null;
                        }
                        awaitSame(name);
                        return removedLater(e);
                    }
                }
                case "hashCode" -> {
                    if (n == 0 && has(HASH_CODE_TORN)) {
                        return tornHashCode();
                    }
                }
                default -> {
                    // Not one of these methods.
                }
            }
            return NOT_BROKEN;
        }

        /// Handles the reads that are counted and the breaks of the views; [#NOT_BROKEN] for any other call.
        private @Nullable Object readOrView(final String name, final int n, final Object[] a, final Object proxy,
                final Method method) throws Throwable {
            switch (name) {
                case "size", "snapshot" -> {
                    if (n == 0) {
                        return read(proxy, method, a);
                    }
                }
                case "subMap", "headMap", "tailMap", "descendingMap", "reversed" -> {
                    if (has(copyBreak(name, n))) {
                        @SuppressWarnings("unchecked") // a view method of the series returns a series of its types
                        final SortedMap<Object, Object> view = (SortedMap<Object, Object>) call(delegate, method, a);
                        return new CopyOnWriteSeries<>(view);
                    }
                }
                case "subSeries" -> {
                    if (has(SUB_SERIES_LIVE_INDEXES)) {
                        final int from = (Integer) a[0];
                        final int to = (Integer) a[1];
                        return proxy((p, m, viewArgs) -> call(delegate.subSeries(from, to), m, viewArgs));
                    }
                }
                case "keySet" -> {
                    if (has(KEY_SET_FAIL_FAST)) {
                        return failFastKeySet();
                    }
                }
                case "entrySet" -> {
                    if (has(ENTRY_WRITES_THROUGH)) {
                        return writingEntrySet();
                    }
                }
                case "entryAt" -> {
                    if (has(ENTRY_AT_TORN)) {
                        final int index = (Integer) a[0];
                        final Object key = delegate.keyAt(index);
                        awaitAfter(writesDone, writesDone.get());
                        return new AbstractMap.SimpleImmutableEntry<>(key, delegate.valueAt(index));
                    }
                }
                default -> {
                    // Not one of these methods.
                }
            }
            return NOT_BROKEN;
        }

        /// Calls a read (`size`, `snapshot`), counting it when it starts and when it is done; `snapshot` returns the
        /// live series if [#SNAPSHOT_IS_LIVE] is on.
        private @Nullable Object read(final Object proxy, final Method method, final Object[] a) throws Throwable {
            final long started = readsStarted.incrementAndGet();
            try {
                if ("snapshot".equals(method.getName()) && has(SNAPSHOT_IS_LIVE)) {
                    return proxy;
                }
                return call(delegate, method, a);
            } finally {
                readsDone.accumulateAndGet(started, Math::max);
            }
        }

        private @Nullable Object written(final @Nullable Object result) {
            writesDone.incrementAndGet();
            return result;
        }

        private @Nullable Object replaceAll(final BiFunction<Object, Object, Object> function) {
            if (has(REPLACE_ALL_STOPS_AT_FAILURE)) {
                for (final Object key : new ArrayList<>(delegate.keySet())) {
                    final Object value = function.apply(key, delegate.get(key));
                    delegate.put(key, Objects.requireNonNull(value, "value"));
                }
            } else {
                delegate.replaceAll(function);
            }
            writesDone.incrementAndGet();
            return null;
        }

        private void putAll(final Map<Object, Object> map) {
            if (has(PUT_ALL_STOPS_AT_NULL)) {
                for (final Map.Entry<Object, Object> e : map.entrySet()) {
                    delegate.put(e.getKey(), Objects.requireNonNull(e.getValue(), "map"));
                }
            } else if (has(PUT_ALL_ONE_BY_ONE)) {
                // Checks every entry first, as the real putAll does, so that only a reader can see the break.
                @SuppressWarnings("unchecked") // the series' comparator compares its keys, all of which are Objects
                final Comparator<Object> comparator = (Comparator<Object>) delegate.comparator();
                (comparator == null ? new CopyOnWriteSeries<>() : new CopyOnWriteSeries<>(comparator)).putAll(map);
                boolean first = true;
                for (final Map.Entry<Object, Object> e : map.entrySet()) {
                    delegate.put(e.getKey(), e.getValue());
                    if (first) {
                        // Noted after the first point is in, so that the read waited for sees part of the block.
                        awaitAfter(readsDone, readsStarted.get());
                        first = false;
                    }
                }
            } else {
                delegate.putAll(map);
            }
            writesDone.incrementAndGet();
        }

        private void clearOneByOne() {
            final List<Object> keys = new ArrayList<>(delegate.keySet());
            for (int i = 0; i < keys.size(); i++) {
                delegate.remove(keys.get(i));
                if (i == 0) {
                    // Noted after the first point is out, so that the read waited for sees part of the clear.
                    awaitAfter(readsDone, readsStarted.get());
                }
            }
            writesDone.incrementAndGet();
        }

        /// Runs `compute`, `computeIfPresent` or `merge` with its function outside the lock if its break is on:
        /// reads, applies the function, then writes. Returns [#NOT_BROKEN] if the break is off.
        private @Nullable Object computeOutsideLock(final String name, final Object[] a) {
            final Object key = a[0];
            final @Nullable Object old = delegate.get(key);
            final @Nullable Object value;
            if ("compute".equals(name) && has(COMPUTE_OUTSIDE_LOCK)) {
                @SuppressWarnings("unchecked") // compute's second argument is a BiFunction of keys and values
                final BiFunction<Object, @Nullable Object, @Nullable Object> f =
                        (BiFunction<Object, @Nullable Object, @Nullable Object>) a[1];
                value = f.apply(key, old);
            } else if ("computeIfPresent".equals(name) && has(COMPUTE_IF_PRESENT_OUTSIDE_LOCK)) {
                if (old == null) {
                    return null;
                }
                @SuppressWarnings("unchecked") // computeIfPresent's second argument is a BiFunction of keys and values
                final BiFunction<Object, Object, @Nullable Object> f =
                        (BiFunction<Object, Object, @Nullable Object>) a[1];
                value = f.apply(key, old);
            } else if ("merge".equals(name) && has(MERGE_OUTSIDE_LOCK)) {
                @SuppressWarnings("unchecked") // merge's third argument is a BiFunction of values
                final BiFunction<Object, Object, @Nullable Object> f =
                        (BiFunction<Object, Object, @Nullable Object>) a[2];
                value = old == null ? a[1] : f.apply(old, a[1]);
            } else {
                return NOT_BROKEN;
            }
            if (value == null) {
                delegate.remove(key);
            } else {
                delegate.put(key, value);
            }
            writesDone.incrementAndGet();
            return value;
        }

        /// Removes a point read earlier and returns it, whether or not another call removed it meanwhile.
        private Map.Entry<Object, Object> removedLater(final Map.Entry<Object, Object> e) {
            delegate.remove(e.getKey());
            writesDone.incrementAndGet();
            return e;
        }

        private @Nullable Break copyBreak(final String name, final int n) {
            return switch (name) {
                case "subMap" -> n == 4 ? SUB_MAP_FOUR_ARG_COPY : SUB_MAP_COPY;
                case "headMap" -> n == 2 ? HEAD_MAP_TWO_ARG_COPY : HEAD_MAP_COPY;
                case "tailMap" -> n == 2 ? TAIL_MAP_TWO_ARG_COPY : TAIL_MAP_COPY;
                case "descendingMap" -> DESCENDING_MAP_COPY;
                case "reversed" -> REVERSED_COPY;
                default -> null;
            };
        }

        private NavigableSet<Object> failFastKeySet() {
            final NavigableSet<Object> keys = delegate.keySet();
            @SuppressWarnings("unchecked") // a proxy of NavigableSet is one, of whatever element type
            final NavigableSet<Object> set = (NavigableSet<Object>) Proxy.newProxyInstance(
                    NavigableSet.class.getClassLoader(), new Class<?>[] {NavigableSet.class}, (p, m, a) -> {
                        if ("iterator".equals(m.getName()) && (a == null || a.length == 0)) {
                            final Iterator<Object> it = keys.iterator();
                            final int size = delegate.size();
                            return new Iterator<>() {
                                @Override
                                public boolean hasNext() {
                                    check();
                                    return it.hasNext();
                                }

                                @Override
                                public Object next() {
                                    check();
                                    return it.next();
                                }

                                private void check() {
                                    if (delegate.size() != size) {
                                        throw new ConcurrentModificationException();
                                    }
                                }
                            };
                        }
                        return call(keys, m, a);
                    });
            return set;
        }

        private Set<Map.Entry<Object, Object>> writingEntrySet() {
            return new AbstractSet<>() {
                @Override
                public Iterator<Map.Entry<Object, Object>> iterator() {
                    final Iterator<Map.Entry<Object, Object>> it = delegate.entrySet().iterator();
                    return new Iterator<>() {
                        @Override
                        public boolean hasNext() {
                            return it.hasNext();
                        }

                        @Override
                        public Map.Entry<Object, Object> next() {
                            final Map.Entry<Object, Object> e = it.next();
                            return new AbstractMap.SimpleEntry<>(e.getKey(), e.getValue()) {
                                @Override
                                public Object setValue(final Object value) {
                                    delegate.put(e.getKey(), value);
                                    return super.setValue(value);
                                }
                            };
                        }
                    };
                }

                @Override
                public int size() {
                    return delegate.size();
                }
            };
        }

        private int tornHashCode() {
            final int size = delegate.size();
            final long noted = writesDone.get();
            int hash = 0;
            for (int i = 0; i < size; i++) {
                if (i == size / 2) {
                    awaitAfter(writesDone, noted);
                }
                try {
                    hash += delegate.keyAt(i).hashCode() ^ delegate.valueAt(i).hashCode();
                } catch (final IndexOutOfBoundsException e) {
                    break;
                }
            }
            return hash;
        }

        /// Waits for another call of the same method to make its read after this one.
        private void awaitSame(final String method) {
            final AtomicLong reads = sameReads.computeIfAbsent(method, m -> new AtomicLong());
            awaitAfter(reads, reads.incrementAndGet());
        }

        /// Yields until a count is past a value, at most [#WAIT_MILLIS], and not at all once the series' waits have
        /// taken [#BUDGET_MILLIS].
        private void awaitAfter(final AtomicLong count, final long noted) {
            if (waitedNanos.get() >= TimeUnit.MILLISECONDS.toNanos(BUDGET_MILLIS)) {
                return;
            }
            final long start = System.nanoTime();
            final long limit = TimeUnit.MILLISECONDS.toNanos(WAIT_MILLIS);
            while (count.get() <= noted && System.nanoTime() - start < limit) {
                Thread.yield();
            }
            waitedNanos.addAndGet(System.nanoTime() - start);
        }
    }
}
