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

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ConcurrentSeries;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.annotations.ConcurrencyTest;
import com.soliscode.test.breakable.Break;
import com.soliscode.test.contract.concurrentmap.ThreadSafeConcurrentMapContract;
import com.soliscode.test.contract.concurrentnavigablemap.ConcurrentNavigableMapContract;
import com.soliscode.test.contract.sequencedmap.SequencedMapMethods;
import com.soliscode.test.provider.IntegerProvider;
import com.soliscode.test.provider.MapProvider;
import com.soliscode.test.provider.MapProviders;
import com.soliscode.test.provider.StringProvider;

import static org.assertj.core.api.Assertions.assertThat;

/// Shows that [ConcurrentSeriesContract] covers `ConcurrentSeries`, as `SeriesContractCoverageTest` shows it for
/// `Series` (concurrent-series.md section 7.1): every method `ConcurrentSeries` declares has a
/// [ConcurrentSeriesMethods] constant and a contract; every contract `ConcurrentSeriesContract` adds has tests of its
/// own; each passes against a correct series; and each break of [BreakableConcurrentSeries] makes the test method
/// it is meant for fail a check.
///
/// A test method is run reflectively, outside JUnit, once (a `@ConcurrencyTest` without its repetitions), on a
/// daemon thread of its own with a limit of [SeriesContractCoverageTest#TIMEOUT_SECONDS], so that a break that makes
/// a test hang fails this test rather than hanging the build. A break counts as seen only if its test method fails
/// with an [AssertionError] (thrown, or every one of the suppressed causes of the `ContentionCoordinator`'s
/// "Operations failed") that is not a timeout (a message beginning `Timeout:`) or a deadlock: a timeout, a deadlock,
/// any other exception, and a test that passes fail this test.
@DisplayName("ConcurrentSeriesContract covers ConcurrentSeries, and each break fails the test meant for it")
public class ConcurrentSeriesContractCoverageTest {

    /// What each break is meant for: a [ConcurrentSeriesMethods] constant or a contract, and the test method of
    /// that contract that must fail.
    private static final Map<Break, Target> BREAK_TARGETS = targets();

    /// Makes the coverage test.
    public ConcurrentSeriesContractCoverageTest() {
        super();
    }

    /// What a break is meant for.
    ///
    /// @param target the [ConcurrentSeriesMethods] constant, or the contract of a promise made of every method
    /// @param contract the contract whose test must fail
    /// @param test the name of that test method
    private record Target(Object target, Class<?> contract, String test) {
    }

    private static Target of(final ConcurrentSeriesMethods method, final String test) {
        return new Target(method, method.contract(), test);
    }

    private static Target of(final Class<?> contract, final String test) {
        return new Target(contract, contract, test);
    }

    private static Map<Break, Target> targets() {
        final String view = "viewKeyRangeSeesLaterWritesInConcurrentSeries";
        final String computeWrite = "computeFunctionWriteRefusedInConcurrentSeries";
        final String removal = "removalTakesEachPointOnceInConcurrentSeries";
        final Map<Break, Target> t = new LinkedHashMap<>();
        t.put(BreakableConcurrentSeries.SNAPSHOT_IS_LIVE,
                of(ConcurrentSeriesMethods.SNAPSHOT, "snapshotIsUnchangedByLaterWrites"));
        t.put(BreakableConcurrentSeries.PUT_ALL_STOPS_AT_NULL,
                of(ConcurrentSeriesMethods.PUT_ALL, "putAllWithNullAddsNothingInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.PUT_ALL_ONE_BY_ONE,
                of(ConcurrentSeriesMethods.PUT_ALL, "putAllBlocksSeenWholeInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.REPLACE_ALL_STOPS_AT_FAILURE,
                of(ConcurrentSeriesMethods.REPLACE_ALL, "replaceAllFailureLeavesValuesInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.COMPUTE_IF_ABSENT_CALLS_TWICE,
                of(ConcurrentSeriesMethods.COMPUTE_IF_ABSENT, "computeFunctionRunsOnceInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.COMPUTE_OUTSIDE_LOCK, of(ConcurrentSeriesMethods.COMPUTE, computeWrite));
        t.put(BreakableConcurrentSeries.COMPUTE_IF_PRESENT_OUTSIDE_LOCK,
                of(ConcurrentSeriesMethods.COMPUTE_IF_PRESENT, computeWrite));
        t.put(BreakableConcurrentSeries.MERGE_OUTSIDE_LOCK, of(ConcurrentSeriesMethods.MERGE, computeWrite));
        t.put(BreakableConcurrentSeries.CLEAR_ONE_BY_ONE,
                of(ConcurrentSeriesMethods.CLEAR, "clearSeenWholeInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.SET_VALUE_AT_NOT_ATOMIC,
                of(ConcurrentSeriesMethods.SET_VALUE_AT, "setValueAtLosesNoUpdateInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.REMOVE_AT_NOT_ATOMIC, of(ConcurrentSeriesMethods.REMOVE_AT, removal));
        t.put(BreakableConcurrentSeries.POLL_FIRST_NOT_ATOMIC, of(ConcurrentSeriesMethods.POLL_FIRST_ENTRY, removal));
        t.put(BreakableConcurrentSeries.POLL_LAST_NOT_ATOMIC, of(ConcurrentSeriesMethods.POLL_LAST_ENTRY, removal));
        t.put(BreakableConcurrentSeries.SUB_MAP_FOUR_ARG_COPY, of(ConcurrentSeriesMethods.SUB_MAP_FOUR_ARG, view));
        t.put(BreakableConcurrentSeries.SUB_MAP_COPY, of(ConcurrentSeriesMethods.SUB_MAP, view));
        t.put(BreakableConcurrentSeries.HEAD_MAP_TWO_ARG_COPY, of(ConcurrentSeriesMethods.HEAD_MAP_TWO_ARG, view));
        t.put(BreakableConcurrentSeries.HEAD_MAP_COPY, of(ConcurrentSeriesMethods.HEAD_MAP, view));
        t.put(BreakableConcurrentSeries.TAIL_MAP_TWO_ARG_COPY, of(ConcurrentSeriesMethods.TAIL_MAP_TWO_ARG, view));
        t.put(BreakableConcurrentSeries.TAIL_MAP_COPY, of(ConcurrentSeriesMethods.TAIL_MAP, view));
        t.put(BreakableConcurrentSeries.DESCENDING_MAP_COPY, of(ConcurrentSeriesMethods.DESCENDING_MAP, view));
        t.put(BreakableConcurrentSeries.REVERSED_COPY, of(ConcurrentSeriesMethods.REVERSED, view));
        t.put(BreakableConcurrentSeries.SUB_SERIES_LIVE_INDEXES,
                of(ConcurrentSeriesMethods.SUB_SERIES, "subSeriesBoundsFixedAtCreationInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.KEY_SET_FAIL_FAST,
                of(ConcurrentSeriesMethods.KEY_SET, "keySetIteratorWeaklyConsistentInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.ENTRY_WRITES_THROUGH, of(WeaklyConsistentIterationContract.class,
                "weaklyConsistentEntriesAreSnapshotsInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.ENTRY_AT_TORN, of(ConcurrentPositionalReadContract.class,
                "positionalReadsUnderMiddleWritesInConcurrentSeries"));
        t.put(BreakableConcurrentSeries.HASH_CODE_TORN,
                of(ConcurrentEqualityContract.class, "equalityOnOneStateInConcurrentSeries"));
        return t;
    }

    /// The contracts `ConcurrentSeriesContract` adds to `SeriesContract` and soliscode-test's contracts.
    private static List<Class<?>> addedContracts() {
        return Arrays.stream(ConcurrentSeriesContract.class.getInterfaces())
                .filter(c -> c != SeriesContract.class && c != ConcurrentNavigableMapContract.class
                        && c != ThreadSafeConcurrentMapContract.class)
                .toList();
    }

    /// The contracts of the promises `ConcurrentSeries` makes of every method, not of one.
    private static List<Class<?>> classWideContracts() {
        return List.of(WeaklyConsistentIterationContract.class, ConcurrentPositionalReadContract.class,
                ConcurrentEqualityContract.class);
    }

    /// The signature of a method, as [ConcurrentSeriesMethods] writes it: its name and its erased parameter types.
    private static String signature(final Method method) {
        return method.getName() + Arrays.stream(method.getParameterTypes()).map(Class::getSimpleName)
                .collect(Collectors.joining(", ", "(", ")"));
    }

    private static boolean isTest(final Method m) {
        return !Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0
                && (m.isAnnotationPresent(Test.class) || m.isAnnotationPresent(ConcurrencyTest.class));
    }

    /// The test methods a contract interface declares itself.
    private static List<Method> declaredTests(final Class<?> contract) {
        return Arrays.stream(contract.getDeclaredMethods()).filter(ConcurrentSeriesContractCoverageTest::isTest)
                .sorted(Comparator.comparing(Method::getName)).toList();
    }

    /// The test methods of a contract interface, those it inherits included.
    private static List<Method> allTests(final Class<?> contract) {
        return Arrays.stream(contract.getMethods()).filter(ConcurrentSeriesContractCoverageTest::isTest)
                .sorted(Comparator.comparing(Method::getName)).toList();
    }

    private static Method test(final Class<?> contract, final String name) {
        return allTests(contract).stream().filter(m -> m.getName().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError(contract.getSimpleName() + " has no test " + name));
    }

    /// A contract instance on [BreakableConcurrentSeries] with the given breaks.
    static final class Runner extends AbstractTest
            implements ConcurrentSeriesContract<ConcurrentSeries<Integer, String>, Integer, String> {
        private final Set<Break> breaks;

        Runner(final Set<Break> breaksArg) {
            super();
            this.breaks = breaksArg;
            doesNotSupportMethod(SequencedMapMethods.PUT_FIRST);
            doesNotSupportMethod(SequencedMapMethods.PUT_LAST);
        }

        @Override
        public MapProvider<Integer, String, ConcurrentSeries<Integer, String>> provider() {
            return MapProviders.<Integer, String, ConcurrentSeries<Integer, String>>from(
                    () -> BreakableConcurrentSeries.create(breaks), m -> BreakableConcurrentSeries.create(breaks, m),
                    m -> BreakableConcurrentSeries.create(breaks, m), new IntegerProvider(), new StringProvider());
        }
    }

    /// Runs a test method once on a new contract instance with the breaks, on a daemon thread of its own, and
    /// returns what it threw, or `null` if it passed. A run that does not finish in time returns a [TimeoutException].
    private static @Nullable Throwable run(final Set<Break> breaks, final Method method) {
        final Runner runner = new Runner(breaks);
        final FutureTask<Void> task = new FutureTask<>(() -> {
            method.invoke(runner);
            return null;
        });
        final Thread thread = new Thread(task, "concurrent-series-contract-coverage-" + method.getName());
        thread.setDaemon(true);
        thread.start();
        try {
            task.get(SeriesContractCoverageTest.TIMEOUT_SECONDS, TimeUnit.SECONDS);
            return null;
        } catch (final ExecutionException e) {
            return e.getCause() instanceof InvocationTargetException ite ? ite.getCause() : e.getCause();
        } catch (final TimeoutException e) {
            task.cancel(true);
            return e;
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }

    /// Whether a failure is a failed check: an [AssertionError] that is not a timeout or a deadlock, or the
    /// coordinator's "Operations failed" whose causes are all such errors (one that is not means a fault in the
    /// break's own code).
    static boolean isCheckFailure(final @Nullable Throwable thrown) {
        if (!(thrown instanceof AssertionError) || isTimeout(thrown)) {
            return false;
        }
        if (String.valueOf(thrown.getMessage()).startsWith("Operations failed")) {
            final Throwable[] causes = thrown.getSuppressed();
            return causes.length > 0
                    && Arrays.stream(causes).allMatch(s -> s instanceof AssertionError && !isTimeout(s));
        }
        return true;
    }

    /// Whether a failure is the coordinator's timeout, or the deadlock it reports after one.
    private static boolean isTimeout(final Throwable thrown) {
        final String message = String.valueOf(thrown.getMessage());
        return message.startsWith("Timeout:") || message.contains("Deadlock(s) detected");
    }

    /// Tests that every public method `ConcurrentSeries` declares has a [ConcurrentSeriesMethods] constant, and the
    /// other way round.
    @Test
    @DisplayName("Every method ConcurrentSeries declares has a ConcurrentSeriesMethods constant, and every constant a "
            + "method")
    void everyConcurrentSeriesMethodHasConstant() {
        final Set<String> declared = Arrays.stream(ConcurrentSeries.class.getDeclaredMethods())
                .filter(m -> !m.isBridge() && !m.isSynthetic() && Modifier.isPublic(m.getModifiers()))
                .map(ConcurrentSeriesContractCoverageTest::signature)
                .collect(Collectors.toSet());
        final Set<String> constants = Arrays.stream(ConcurrentSeriesMethods.values())
                .map(ConcurrentSeriesMethods::methodName).collect(Collectors.toSet());
        assertThat(constants).as("the ConcurrentSeriesMethods constants").isEqualTo(declared);
        assertThat(constants).hasSize(ConcurrentSeriesMethods.values().length);
    }

    /// Tests that every constant's contract is part of `ConcurrentSeriesContract`, and that every contract it adds
    /// has test methods of its own.
    @Test
    @DisplayName("Every contract is part of ConcurrentSeriesContract and has tests of its own")
    void everyContractIsPartOfConcurrentSeriesContract() {
        final List<Class<?>> added = addedContracts();
        assertThat(added).hasSize(12).containsAll(classWideContracts());
        for (final ConcurrentSeriesMethods m : ConcurrentSeriesMethods.values()) {
            assertThat(added).as("the contract of %s", m).contains(m.contract());
        }
        for (final Class<?> c : added) {
            assertThat(declaredTests(c)).as("the tests %s declares", c.getSimpleName()).isNotEmpty();
        }
    }

    /// Tests that every break of [BreakableConcurrentSeries] has a target, that every constant and every contract of
    /// a promise made of every method has a break, and that every break names a test of one of the contracts.
    @Test
    @DisplayName("Every constant, and every class-wide contract, has a break")
    void everyContractHasBreak() {
        final Set<Break> fields = new HashSet<>();
        for (final var field : BreakableConcurrentSeries.class.getDeclaredFields()) {
            final int mod = field.getModifiers();
            if (field.getType() == Break.class && Modifier.isStatic(mod) && Modifier.isPublic(mod)) {
                try {
                    fields.add((Break) field.get(null));
                } catch (final IllegalAccessException e) {
                    throw new AssertionError(e);
                }
            }
        }
        assertThat(BREAK_TARGETS.keySet()).as("the breaks with a target").isEqualTo(fields);
        final Set<Object> targets = BREAK_TARGETS.values().stream().map(Target::target).collect(Collectors.toSet());
        assertThat(targets).as("the targets of the breaks")
                .containsAll(Arrays.asList(ConcurrentSeriesMethods.values())).containsAll(classWideContracts());
        final Set<Class<?>> checked = BREAK_TARGETS.values().stream().map(Target::contract)
                .collect(Collectors.toSet());
        assertThat(checked).as("the contracts checked against a break")
                .containsExactlyInAnyOrderElementsOf(addedContracts());
        for (final Target target : BREAK_TARGETS.values()) {
            assertThat(test(target.contract(), target.test())).isNotNull();
        }
    }

    /// Tests that every test of every contract `ConcurrentSeriesContract` adds, those they inherit included, passes
    /// against a [BreakableConcurrentSeries] with no break.
    @Test
    @DisplayName("Every contract passes against a series with no break")
    void everyContractPassesWithoutBreak() {
        final List<String> failures = new ArrayList<>();
        final Set<Method> done = new HashSet<>();
        for (final Class<?> contract : addedContracts()) {
            for (final Method method : allTests(contract)) {
                if (done.add(method)) {
                    final Throwable thrown = run(Set.of(), method);
                    if (thrown != null) {
                        failures.add(contract.getSimpleName() + "." + method.getName() + ": " + thrown);
                    }
                }
            }
        }
        assertThat(failures).as("the tests that fail with no break").isEmpty();
    }

    /// Tests that each break makes the test method it is meant for fail a check.
    @Test
    @DisplayName("Each break makes the test meant for it fail a check")
    void everyBreakFailsItsTest() {
        final List<String> unseen = new ArrayList<>();
        for (final Map.Entry<Break, Target> e : BREAK_TARGETS.entrySet()) {
            final Target target = e.getValue();
            final Throwable thrown = run(Set.of(e.getKey()), test(target.contract(), target.test()));
            if (!isCheckFailure(thrown)) {
                unseen.add(e.getKey().description() + " (" + target.contract().getSimpleName() + "."
                        + target.test() + "): " + (thrown == null ? "passed" : thrown));
            }
        }
        assertThat(unseen).as("the breaks no check sees").isEmpty();
    }
}
