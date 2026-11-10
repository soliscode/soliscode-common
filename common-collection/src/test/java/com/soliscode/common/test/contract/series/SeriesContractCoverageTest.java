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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.Series;
import com.soliscode.test.AbstractTest;
import com.soliscode.test.breakable.Break;
import com.soliscode.test.contract.navigablemap.NavigableMapContract;
import com.soliscode.test.contract.sequencedmap.SequencedMapMethods;
import com.soliscode.test.provider.IntegerProvider;
import com.soliscode.test.provider.MapProvider;
import com.soliscode.test.provider.MapProviders;
import com.soliscode.test.provider.StringProvider;

import static org.assertj.core.api.Assertions.assertThat;

/// Shows that [SeriesContract] covers `Series`, in the manner of soliscode-test's `ContractCoverageTest`: every
/// method `Series` declares has a [SeriesMethods] constant and a contract, every contract `SeriesContract` adds has
/// tests of its own, and each passes against a correct series and fails against a [BreakableSeries] broken in what
/// it checks (series.md section 13).
///
/// A contract's test methods are run reflectively, outside JUnit, as soliscode-test's `ContractRuns` (which is not
/// published) runs them: each on a daemon thread of its own, with a limit of [#TIMEOUT_SECONDS], so that a break that
/// makes a contract loop fails the test rather than hanging the build.
@DisplayName("SeriesContract covers Series, and each contract fails for a break in what it checks")
public class SeriesContractCoverageTest {

    /// How long a contract's test method may run before it is reported as hanging, as in `ContractRuns`.
    static final int TIMEOUT_SECONDS = 10;

    /// What each break of [BreakableSeries] is meant for: a [SeriesMethods] constant, or [SeriesNullsContract].
    private static final Map<Break, Object> BREAK_TARGETS = targets();

    /// Makes the coverage test.
    public SeriesContractCoverageTest() {
        super();
    }

    private static Map<Break, Object> targets() {
        final Map<Break, Object> t = new LinkedHashMap<>();
        t.put(BreakableSeries.VALUE_AS_OF_RETURNS_CEILING, SeriesMethods.VALUE_AS_OF);
        t.put(BreakableSeries.ENTRY_AT_OFF_BY_ONE, SeriesMethods.ENTRY_AT);
        t.put(BreakableSeries.KEY_AT_OFF_BY_ONE, SeriesMethods.KEY_AT);
        t.put(BreakableSeries.VALUE_AT_OFF_BY_ONE, SeriesMethods.VALUE_AT);
        t.put(BreakableSeries.SET_VALUE_AT_DOES_NOT_WRITE, SeriesMethods.SET_VALUE_AT);
        t.put(BreakableSeries.REMOVE_AT_DOES_NOT_REMOVE, SeriesMethods.REMOVE_AT);
        t.put(BreakableSeries.INDEX_OF_KEY_UNENCODED, SeriesMethods.INDEX_OF_KEY);
        t.put(BreakableSeries.LOWER_INDEX_RETURNS_FLOOR, SeriesMethods.LOWER_INDEX);
        t.put(BreakableSeries.FLOOR_INDEX_RETURNS_LOWER, SeriesMethods.FLOOR_INDEX);
        t.put(BreakableSeries.CEILING_INDEX_RETURNS_HIGHER, SeriesMethods.CEILING_INDEX);
        t.put(BreakableSeries.HIGHER_INDEX_RETURNS_CEILING, SeriesMethods.HIGHER_INDEX);
        t.put(BreakableSeries.OFFSET_INDEX_ZERO_RETURNS_CEILING, SeriesMethods.OFFSET_INDEX);
        t.put(BreakableSeries.OFFSET_ENTRY_IGNORES_OFFSET, SeriesMethods.OFFSET_ENTRY);
        t.put(BreakableSeries.SUB_SERIES_TO_INCLUSIVE, SeriesMethods.SUB_SERIES);
        t.put(BreakableSeries.SUB_MAP_FROM_ALWAYS_INCLUSIVE, SeriesMethods.SUB_MAP_FOUR_ARG);
        t.put(BreakableSeries.SUB_MAP_TWO_ARG_TO_INCLUSIVE, SeriesMethods.SUB_MAP);
        t.put(BreakableSeries.HEAD_MAP_INVERTS_INCLUSIVE, SeriesMethods.HEAD_MAP_TWO_ARG);
        t.put(BreakableSeries.HEAD_MAP_ONE_ARG_INCLUSIVE, SeriesMethods.HEAD_MAP);
        t.put(BreakableSeries.TAIL_MAP_INVERTS_INCLUSIVE, SeriesMethods.TAIL_MAP_TWO_ARG);
        t.put(BreakableSeries.TAIL_MAP_ONE_ARG_EXCLUSIVE, SeriesMethods.TAIL_MAP);
        t.put(BreakableSeries.DESCENDING_MAP_ASCENDING, SeriesMethods.DESCENDING_MAP);
        t.put(BreakableSeries.REVERSED_ASCENDING, SeriesMethods.REVERSED);
        t.put(BreakableSeries.PUT_IF_ABSENT_ACCEPTS_NULL_VALUE, SeriesNullsContract.class);
        t.put(BreakableSeries.GET_NULL_KEY_UNNAMED, SeriesNullsContract.class);
        return t;
    }

    /// The contract a break is checked against.
    private static Class<?> contractOf(final Object target) {
        return target instanceof SeriesMethods m ? m.contract() : (Class<?>) target;
    }

    /// The contracts `SeriesContract` adds to soliscode-test's `NavigableMapContract`.
    private static List<Class<?>> addedContracts() {
        return Arrays.stream(SeriesContract.class.getInterfaces())
                .filter(c -> c != NavigableMapContract.class)
                .toList();
    }

    /// The signature of a method, as [SeriesMethods] writes it: its name and its erased parameter types.
    private static String signature(final Method method) {
        return method.getName() + Arrays.stream(method.getParameterTypes()).map(Class::getSimpleName)
                .collect(Collectors.joining(", ", "(", ")"));
    }

    /// The test methods a contract interface declares itself, by name.
    private static List<Method> testMethods(final Class<?> contract) {
        return Arrays.stream(contract.getDeclaredMethods())
                .filter(m -> !Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0)
                .filter(m -> m.isAnnotationPresent(Test.class))
                .sorted(Comparator.comparing(Method::getName))
                .toList();
    }

    /// A contract instance on [BreakableSeries] with the given breaks.
    static final class Runner extends AbstractTest implements SeriesContract<Series<Integer, String>, Integer, String> {
        private final Set<Break> breaks;

        Runner(final Set<Break> breaksArg) {
            super();
            this.breaks = breaksArg;
            doesNotSupportMethod(SequencedMapMethods.PUT_FIRST);
            doesNotSupportMethod(SequencedMapMethods.PUT_LAST);
        }

        @Override
        public MapProvider<Integer, String, Series<Integer, String>> provider() {
            return MapProviders.<Integer, String, Series<Integer, String>>from(() -> new BreakableSeries<>(breaks),
                    m -> new BreakableSeries<>(breaks, m), m -> new BreakableSeries<>(breaks, m),
                    new IntegerProvider(), new StringProvider());
        }
    }

    /// Runs each method on a new contract instance with the breaks, each on a daemon thread of its own, and returns
    /// a line for each that fails or does not finish in [#TIMEOUT_SECONDS]. A method that hangs costs only its own
    /// run: the next starts on a new thread.
    private static List<String> failures(final Set<Break> breaks, final List<Method> methods) {
        final List<String> failures = new ArrayList<>();
        for (final Method method : methods) {
            final Runner runner = new Runner(breaks);
            final FutureTask<Void> run = new FutureTask<>(() -> {
                method.invoke(runner);
                return null;
            });
            final Thread thread = new Thread(run, "series-contract-coverage-" + method.getName());
            thread.setDaemon(true);
            thread.start();
            try {
                run.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (final ExecutionException e) {
                final Throwable cause = e.getCause() instanceof InvocationTargetException ite
                        ? ite.getCause() : e.getCause();
                failures.add(method.getName() + ": " + cause);
            } catch (final TimeoutException e) {
                run.cancel(true);
                failures.add(method.getName() + ": did not finish in " + TIMEOUT_SECONDS + " s");
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
        }
        return failures;
    }

    /// Tests that every public method `Series` declares has a [SeriesMethods] constant, and the other way round.
    @Test
    @DisplayName("Every method Series declares has a SeriesMethods constant, and every constant a method")
    void everySeriesMethodHasConstant() {
        final Set<String> declared = Arrays.stream(Series.class.getDeclaredMethods())
                .filter(m -> !m.isBridge() && !m.isSynthetic() && Modifier.isPublic(m.getModifiers()))
                .map(SeriesContractCoverageTest::signature)
                .collect(Collectors.toSet());
        final Set<String> constants = Arrays.stream(SeriesMethods.values()).map(SeriesMethods::methodName)
                .collect(Collectors.toSet());
        assertThat(constants).as("the SeriesMethods constants").isEqualTo(declared);
        assertThat(constants).hasSize(SeriesMethods.values().length);
    }

    /// Tests that every constant's contract is part of `SeriesContract`, and that every contract `SeriesContract`
    /// adds has test methods of its own.
    @Test
    @DisplayName("Every contract is part of SeriesContract and has tests of its own")
    void everyContractIsPartOfSeriesContract() {
        final List<Class<?>> added = addedContracts();
        assertThat(added).hasSize(17);
        for (final SeriesMethods m : SeriesMethods.values()) {
            assertThat(added).as("the contract of %s", m).contains(m.contract());
        }
        for (final Class<?> c : added) {
            assertThat(testMethods(c)).as("the tests %s declares", c.getSimpleName()).isNotEmpty();
        }
    }

    /// Tests that every break of [BreakableSeries] has a target, that every constant and [SeriesNullsContract] have
    /// a break, and so that every contract `SeriesContract` adds is checked against one.
    @Test
    @DisplayName("Every constant, and the nulls contract, has a break")
    void everyContractHasBreak() {
        final Set<Break> fields = new HashSet<>();
        for (final var field : BreakableSeries.class.getDeclaredFields()) {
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
        final Set<Object> targets = new HashSet<>(BREAK_TARGETS.values());
        assertThat(targets).as("the targets of the breaks").containsAll(Arrays.asList(SeriesMethods.values()))
                .contains(SeriesNullsContract.class);
        final Set<Class<?>> checked = BREAK_TARGETS.values().stream()
                .map(SeriesContractCoverageTest::contractOf).collect(Collectors.toSet());
        assertThat(checked).as("the contracts checked against a break").containsExactlyInAnyOrderElementsOf(
                addedContracts());
    }

    /// Tests that every contract `SeriesContract` adds passes against a [BreakableSeries] with no break.
    @Test
    @DisplayName("Every contract passes against a series with no break")
    void everyContractPassesWithoutBreak() {
        for (final Class<?> contract : addedContracts()) {
            assertThat(failures(Set.of(), testMethods(contract))).as("%s with no break", contract.getSimpleName())
                    .isEmpty();
        }
    }

    /// Tests that each break makes its contract fail: at least one of the test methods the contract declares fails.
    @Test
    @DisplayName("Each break makes the contract for what it breaks fail")
    void everyBreakFailsItsContract() {
        final List<String> unseen = new ArrayList<>();
        for (final Map.Entry<Break, Object> e : BREAK_TARGETS.entrySet()) {
            final Class<?> contract = contractOf(e.getValue());
            if (failures(Set.of(e.getKey()), testMethods(contract)).isEmpty()) {
                unseen.add(e.getKey().description() + " (" + contract.getSimpleName() + ")");
            }
        }
        assertThat(unseen).as("the breaks no contract sees").isEmpty();
    }
}
