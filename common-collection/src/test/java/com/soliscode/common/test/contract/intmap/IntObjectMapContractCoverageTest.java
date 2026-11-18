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

package com.soliscode.common.test.contract.intmap;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.map.ConcurrentIntObjectMap;
import com.soliscode.common.collection.map.IntObjectMap;
import com.soliscode.test.annotations.ConcurrencyTest;
import com.soliscode.test.breakable.Break;

import static org.assertj.core.api.Assertions.assertThat;

/// Shows that [ConcurrentIntObjectMapContract] covers [IntObjectMap] and [ConcurrentIntObjectMap], in the manner of
/// `SeriesContractCoverageTest`: every method the two interfaces declare has an [IntObjectMapMethods] constant and a
/// contract, every contract has tests of its own, and each passes against a correct map and fails against a
/// [BreakableIntObjectMap] broken in what it checks (int-object-map.md section 5).
///
/// A contract's test methods are run reflectively, outside JUnit, each on a daemon thread of its own, with a limit of
/// [#TIMEOUT_SECONDS], so that a break that makes a contract loop fails the test rather than hanging the build.
@DisplayName("ConcurrentIntObjectMapContract covers the int-keyed maps, and each contract fails for a break")
public class IntObjectMapContractCoverageTest {

    /// How long a contract's test method may run before it is reported as hanging.
    static final int TIMEOUT_SECONDS = 20;

    /// The least key of the maps the contracts run on.
    private static final int MIN_KEY = 0;
    /// The greatest key of the maps the contracts run on.
    private static final int MAX_KEY = 1022;

    /// The contract each break of [BreakableIntObjectMap] is meant for.
    private static final Map<Break, Class<?>> BREAK_TARGETS = targets();

    /// Makes the coverage test.
    public IntObjectMapContractCoverageTest() {
        super();
    }

    private static Map<Break, Class<?>> targets() {
        final Map<Break, Class<?>> t = new LinkedHashMap<>();
        t.put(BreakableIntObjectMap.GET_RETURNS_NULL, GetContract.class);
        t.put(BreakableIntObjectMap.PUT_RETURNS_NULL, PutContract.class);
        t.put(BreakableIntObjectMap.REMOVE_KEEPS_KEY, RemoveContract.class);
        t.put(BreakableIntObjectMap.CONTAINS_KEY_ALWAYS_TRUE, ContainsKeyContract.class);
        t.put(BreakableIntObjectMap.GET_OR_DEFAULT_IGNORES_VALUE, GetOrDefaultContract.class);
        t.put(BreakableIntObjectMap.PUT_IF_ABSENT_OVERWRITES, PutIfAbsentContract.class);
        t.put(BreakableIntObjectMap.REMOVE_IF_EQUAL_BY_IDENTITY, RemoveIfEqualContract.class);
        t.put(BreakableIntObjectMap.REPLACE_PUTS_ABSENT, ReplaceContract.class);
        t.put(BreakableIntObjectMap.COMPUTE_IF_ABSENT_OVERWRITES, ComputeIfAbsentContract.class);
        t.put(BreakableIntObjectMap.FOR_EACH_SKIPS_FIRST, ForEachContract.class);
        t.put(BreakableIntObjectMap.CURSOR_READS_BEFORE_ADVANCE, CursorContract.class);
        t.put(BreakableIntObjectMap.KEY_SET_SIZED, ViewsContract.class);
        t.put(BreakableIntObjectMap.ENTRY_SET_REMOVE_IF_BY_KEY, ViewRemovalContract.class);
        t.put(BreakableIntObjectMap.PUT_ALL_STOPS_AT_NULL, BulkContract.class);
        t.put(BreakableIntObjectMap.HASH_CODE_IGNORES_KEYS, EqualityContract.class);
        t.put(BreakableIntObjectMap.MERGE_IGNORES_FUNCTION, ComputeContract.class);
        t.put(BreakableIntObjectMap.PUT_IF_ABSENT_NOT_ATOMIC, AtomicWritesContract.class);
        t.put(BreakableIntObjectMap.PUT_NOT_ATOMIC, AtomicWritesContract.class);
        t.put(BreakableIntObjectMap.REMOVE_IF_EQUAL_NOT_ATOMIC, AtomicWritesContract.class);
        t.put(BreakableIntObjectMap.COMPUTE_IF_ABSENT_NOT_ATOMIC, ConcurrentComputeIfAbsentContract.class);
        t.put(BreakableIntObjectMap.CURSOR_FAIL_FAST, WeakConsistencyContract.class);
        return t;
    }

    /// Every contract of [ConcurrentIntObjectMapContract]: those of [IntObjectMapContract] and those it adds.
    private static Set<Class<?>> contracts() {
        final Set<Class<?>> all = new LinkedHashSet<>(Arrays.asList(IntObjectMapContract.class.getInterfaces()));
        for (final Class<?> c : ConcurrentIntObjectMapContract.class.getInterfaces()) {
            if (c != IntObjectMapContract.class) {
                all.add(c);
            }
        }
        return all;
    }

    /// The signature of a method, as [IntObjectMapMethods] writes it: its name and its erased parameter types.
    private static String signature(final Method method) {
        return method.getName() + Arrays.stream(method.getParameterTypes()).map(Class::getSimpleName)
                .collect(Collectors.joining(", ", "(", ")"));
    }

    /// The test methods a contract interface declares itself, by name.
    private static List<Method> testMethods(final Class<?> contract) {
        return Arrays.stream(contract.getDeclaredMethods())
                .filter(m -> !Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0)
                .filter(m -> m.isAnnotationPresent(Test.class) || m.isAnnotationPresent(ConcurrencyTest.class))
                .sorted(Comparator.comparing(Method::getName))
                .toList();
    }

    /// A contract instance on [BreakableIntObjectMap] with the given breaks.
    static final class Runner implements ConcurrentIntObjectMapContract<BreakableIntObjectMap> {
        private static final int[] KEYS = IntStream.rangeClosed(MIN_KEY / 2, MAX_KEY / 2).map(i -> i * 2).toArray();
        private final Set<Break> breaks;

        Runner(final Set<Break> breaksArg) {
            this.breaks = breaksArg;
        }

        @Override
        public BreakableIntObjectMap emptyMap() {
            return new BreakableIntObjectMap(breaks, MIN_KEY, MAX_KEY);
        }

        @Override
        public int[] keys() {
            return KEYS.clone();
        }

        @Override
        public OptionalInt unstorableKey() {
            return OptionalInt.of(MAX_KEY + 1);
        }
    }

    /// Runs each method on a new contract instance with the breaks, each on a daemon thread of its own, and returns
    /// a line for each that fails or does not finish in [#TIMEOUT_SECONDS].
    private static List<String> failures(final Set<Break> breaks, final List<Method> methods) {
        final List<String> failures = new ArrayList<>();
        for (final Method method : methods) {
            final Runner runner = new Runner(breaks);
            final FutureTask<Void> run = new FutureTask<>(() -> {
                method.invoke(runner);
                return null;
            });
            final Thread thread = new Thread(run, "int-object-map-contract-coverage-" + method.getName());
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

    /// Tests that every public method each interface declares has an [IntObjectMapMethods] constant, and the other
    /// way round.
    @Test
    @DisplayName("Every method the interfaces declare has an IntObjectMapMethods constant, and every constant a method")
    void everyMethodHasConstant() {
        for (final Class<?> owner : List.of(IntObjectMap.class, ConcurrentIntObjectMap.class)) {
            final Set<String> declared = Arrays.stream(owner.getDeclaredMethods())
                    .filter(m -> !m.isBridge() && !m.isSynthetic() && Modifier.isPublic(m.getModifiers()))
                    .map(IntObjectMapContractCoverageTest::signature)
                    .collect(Collectors.toSet());
            final List<String> constants = Arrays.stream(IntObjectMapMethods.values()).filter(m -> m.owner() == owner)
                    .map(IntObjectMapMethods::methodName).toList();
            assertThat(new HashSet<>(constants)).as("the constants of %s", owner.getSimpleName()).isEqualTo(declared);
            assertThat(constants).as("the constants of %s", owner.getSimpleName()).doesNotHaveDuplicates();
        }
    }

    /// Tests that every constant's contract is part of the contract, and that every contract has tests of its own.
    @Test
    @DisplayName("Every contract is part of ConcurrentIntObjectMapContract and has tests of its own")
    void everyContractHasTests() {
        final Set<Class<?>> all = contracts();
        assertThat(all).hasSize(19);
        for (final IntObjectMapMethods m : IntObjectMapMethods.values()) {
            assertThat(all).as("the contract of %s", m).contains(m.contract());
        }
        for (final Class<?> c : all) {
            assertThat(testMethods(c)).as("the tests %s declares", c.getSimpleName()).isNotEmpty();
        }
    }

    /// Tests that every break of [BreakableIntObjectMap] has a target, and every contract a break.
    @Test
    @DisplayName("Every contract has a break, and every break a contract")
    void everyContractHasBreak() {
        final Set<Break> fields = new HashSet<>();
        for (final var field : BreakableIntObjectMap.class.getDeclaredFields()) {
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
        assertThat(new HashSet<>(BREAK_TARGETS.values())).as("the contracts checked against a break")
                .isEqualTo(contracts());
    }

    /// Tests that every contract passes against a [BreakableIntObjectMap] with no break.
    @Test
    @DisplayName("Every contract passes against a map with no break")
    void everyContractPassesWithoutBreak() {
        for (final Class<?> contract : contracts()) {
            assertThat(failures(Set.of(), testMethods(contract))).as("%s with no break", contract.getSimpleName())
                    .isEmpty();
        }
    }

    /// Tests that each break makes its contract fail: at least one of the test methods the contract declares fails.
    @Test
    @DisplayName("Each break makes the contract for what it breaks fail")
    void everyBreakFailsItsContract() {
        final List<String> unseen = new ArrayList<>();
        for (final Map.Entry<Break, Class<?>> e : BREAK_TARGETS.entrySet()) {
            if (failures(Set.of(e.getKey()), testMethods(e.getValue())).isEmpty()) {
                unseen.add(e.getKey().description() + " (" + e.getValue().getSimpleName() + ")");
            }
        }
        assertThat(unseen).as("the breaks no contract sees").isEmpty();
    }
}
