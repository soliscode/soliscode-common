# Running tests

## Run everything

```sh
scripts/verify.sh
```

The full build from clean: every test and every gate, with the coverage check last. It records a green build for the tree, which a release needs. Run it before you say a change is done. `mvn -B verify` runs the same build without the record.

No CI runs the tests. They run on your machine, and the record shows they passed.

Every test passes. [CLAUDE.md](../../../CLAUDE.md), "Build and test", keeps the count, and what each task added to it. A test that fails is the branch's to fix or report.

## Test suites

| Suite | Command | Location | Needs |
|---|---|---|---|
| Unit and contract tests | `mvn -B test` | each module's `src/test/java` | Nothing |
| Thread-safety tests | run with the others | `common-collection/src/test/java` | Nothing. Each waits for its threads within a time limit, so a deadlock fails the test and does not hang the build |
| Architecture rules | `mvn -B verify` (at `prepare-package`) | from the parent | Nothing. `mvn -B test` does not run them |
| Benchmarks | `mvn -B -pl common-collection test-compile exec:exec@soliscode-benchmark` | `common-collection/src/test/java`, classes named `*Benchmark` | `common-core` installed, and a quiet machine |

Surefire runs the classes named `*Test`, and no others. Failsafe would run classes named `*IT` after them, by their JUnit tag (the [parent's categories](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.19/docs/design/reference/categories.md) say which run when), but this project has none. Most of `common-collection`'s tests are contracts: soliscode-test's `java.util` contracts, and this project's own for `Series`, `ConcurrentSeries`, `IntObjectMap` and `ConcurrentIntObjectMap`, run on each implementation and view ([Testing standards](../contributing/testing-standards.md#contracts)). The thread-safety tests are tagged `concurrency`, but the build selects no tags, so no test is left out by its tag: the full verify runs them all.

## Running a subset

```sh
mvn -B -pl common-collection -Dtest='SortedArrayListTest' test                          # one class
mvn -B -pl common-collection -Dtest='SortedArrayListTest#setReturnsTheReplacedElement' test   # one method
```

Stop at `test`. At `verify`, the coverage check would measure only the tests you ran. Name the module with `-pl`, since a module with no test of that name fails ([parent's guide, "One test"](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.19/docs/guide/04-everyday-work.md#one-test)). `-pl common-collection` without `-am` uses the `common-core` last installed in `~/.m2`, so run the install gate first after a change to `common-core` ([Building](building.md#commands)).

## Coverage

```sh
mvn -B verify
```

Each module's report is its own `target/site/jacoco/index.html`. The coverage gate fails the build below the module's `jacoco.minimum.coverage` (0.70 in `common-core`, 0.80 in `common-collection`), or when a method misses more than 3 of its complexity. What it expects is in [Testing standards](../contributing/testing-standards.md#coverage).

## Benchmarks

The JMH benchmarks, all in `common-collection`, run on their own, never in the build:

```sh
mvn -B -Djacoco.check.skip=true -DskipTests install
mvn -B -pl common-collection test-compile exec:exec@soliscode-benchmark
mvn -B -pl common-collection test-compile exec:exec@soliscode-benchmark -Djmh.args='-foe true -f 1 -wi 0 -i 1 -r 100ms ConcurrentIntObjectArrayMapBenchmark'
```

The first installs `common-core`, which `-pl common-collection` takes from `~/.m2`. Without `-pl`, the execution runs in `common-core` and the root too, where JMH is not on the class path, and fails. The last is a quick check of one benchmark. The benchmarks are `SeriesBenchmark`, `ConcurrentSeriesBenchmark` and `ConcurrentIntObjectArrayMapBenchmark`. The [parent's guide](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.19/docs/guide/04-everyday-work.md#benchmarks) shows how to write and run one, and [build-and-test.md](../../design/reference/build-and-test.md#benchmarks) what each of this project's measures and the settings recorded for it.

## The performance gate

`common-collection` has a `.performance` file, so its benchmarks are gated against their limits and a baseline. It runs before a release, not before each merge:

```sh
mvn -B -pl common-collection -am soliscode-performance:run
mvn -B -pl common-collection -am soliscode-performance:run -Dsoliscode.performance.include='.*\.(Concurrent)?SeriesBenchmark\..*'
```

The first is the full run, about 10 minutes. The second runs only the classes that measure a change, here the series' benchmarks, to show its effect while you work on it; a filtered run never counts for a release. The gate judges a clean, committed tree only. It waits for a quiet machine, so close what you can, and keep the machine on mains power and awake. Recording or changing a baseline needs the maintainer's approval. The [parent's performance page](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.19/docs/guide/03-gates/performance.md#running-it) says how to run it, when, and what its outcomes mean; [build-and-test.md](../../design/reference/build-and-test.md#when-it-runs) says which pattern measures which change.

## Debugging tests

- The reports are in each module's `target/surefire-reports/`: a `TEST-*.xml` and a `*.txt` for each test class, with the failure's stack trace.
- `mvn install` stops at the first module with a failure. `mvn -B -Dmaven.test.failure.ignore=true install` shows both modules' results; use it only to look, never for a build you rely on.
- To attach a debugger, run one test with `-Dmaven.surefire.debug`: Surefire waits for a debugger on port 5005.
- Measure a test's time with `-Djacoco.skip=true`, since the coverage agent slows the tests; never in a build you rely on.
- A thread-safety test that fails once in many runs is a fault, not noise: run it again on its own, and report it.

## See also

- [Testing standards](../contributing/testing-standards.md)
- [Building](building.md)
- [CI and the Javadoc site](../maintainers/ci-cd.md)
