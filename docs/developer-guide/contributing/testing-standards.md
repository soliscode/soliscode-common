# Testing standards

For how to *run* the tests, see [Running tests](../getting-started/running-tests.md).

## What must be tested

| Change | Tests it needs |
|---|---|
| Bug fix | A test that fails without the fix, kept |
| New feature | Tests of its behaviour, through the public API |
| Public API change | Tests for every new or changed public class and method |
| A new collection, map or view | soliscode-test's contracts for the interface it implements ([Contracts](#contracts)) |
| Refactoring | The existing tests pass unchanged |
| A code sample in the docs | Compiled and run against the built jars before the merge, and its output checked against the page. The samples are not kept as tests |

## Coverage

The coverage gate fails the build when a module's line coverage is below its `jacoco.minimum.coverage`, or when any method misses more than 3 of its complexity ([the parent's coverage page](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/coverage.md)).

SolisCode Common's minimums, each set in its module's `pom.xml`, are **0.70** in `common-core` and **0.80** in `common-collection`, each module's measured coverage rounded down to the nearest 0.05 (#58). [build-and-test.md](../../design/reference/build-and-test.md#coverage) gives each module's measured coverage.

- Don't lower the minimum to make a change pass. Changing it is the maintainer's decision. A task that raises a module's coverage may raise its minimum.
- A new or changed class should not lower the coverage.
- Coverage is a guide, not the goal. A meaningful assertion is worth more than a line run without one.
- Never pass `-DskipTests`, `-Dmaven.test.skip.exec=true` or `-Djacoco.skip=true` to a build you rely on: without tests, the coverage check passes without checking ([Ground rules](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/07-ground-rules.md#dont-skip-the-tests-or-the-coverage-check)).

## Test organisation

- Tests are in `src/test/java`, in the same package as the class they test.
- A test class ends in `Test`, and only a test class does: Surefire runs no other. An abstract base class of tests starts with `Abstract`.
- A test method's name is plain camelCase, with no underscores. Checkstyle fails one with an underscore. Put the readable sentence in `@DisplayName`.
- JUnit 6 and AssertJ, at the versions the parent manages, and `com.soliscode:soliscode-test` 1.0.0, from Maven Central, for its contracts. Parameterised tests use `@ParameterizedTest`, with `@MethodSource`, `@ValueSource` or `@EnumSource`.
- No `Thread.sleep` in a test (Checkstyle fails one). A thread-safety test bounds its waits with a time limit, so that a deadlock fails it rather than hanging the build.

```java
@Test
@DisplayName("set returns the element it replaced, whether or not the new one moves")
public void setReturnsTheReplacedElement() {
    final SortedArrayList<Integer> list = tens();
    assertThat(list.set(2, 25)).isEqualTo(30);
}
```

## Contracts

A collection is tested with soliscode-test's contracts: implement the contract interfaces for it, with a provider, rather than writing the same tests again. `ListContract`, `SetContract` and `CollectionContract` run on the filtered, null-refusing and reversed views and on `IdentitySet`, for example.

Where this project defines an interface, its contract is written in soliscode-test's manner: one interface per method or group of methods, with default `@Test` methods, in a test package of its own (`com.soliscode.common.test.contract.series`, `…contract.intmap`). It uses only the JDK, JUnit, AssertJ, JSpecify, soliscode-test and the library's public main types, so that it can move into a test library unchanged, and a coverage test shows that each contract fails against a broken implementation. [java-conventions.md](../../design/reference/java-conventions.md#tests) and [series.md](../../design/system/series.md) have the detail.

## Writing good tests

- **One behaviour per test**, named after that behaviour.
- **Deterministic:** no reliance on the clock, the network or an unseeded random source.
- **Fast:** a unit test takes milliseconds. Measure speed in a benchmark, not a test.
- **Isolated:** no mutable state shared between tests.

## Mocks and test doubles

No mocking library is used. Prefer a real object, or a small fake written for the test: a `java.lang.reflect.Proxy` of the interface, as `ConcurrentSeriesTest` uses, or a deliberately broken implementation, as the contracts' coverage tests use (`BreakableSeries`, `BreakableConcurrentSeries`, `BreakableIntObjectMap`).

## Flaky tests

A flaky test is a bug. Open an issue for it, and fix it before the next release. Don't disable it without an issue that says why. A thread-safety test that fails once in many runs is a finding, not noise.

## Benchmarks

A JMH benchmark is in `src/test/java`, named `*Benchmark`, never `*Test`. The build checks its code but never runs it. `common-collection` has a `.performance` file, so the [performance gate](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/performance.md) checks its benchmarks' results against limits and a baseline before a release. Changing a baseline, or a benchmark's `@Tolerance` above the gate's default, needs the maintainer's approval.

## See also

- [Running tests](../getting-started/running-tests.md)
- [Coding standards](coding-standards.md)
