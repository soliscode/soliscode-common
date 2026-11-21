# Build and test

How to build and test, what each gate is here, and what the build does not have yet. All commands run from the repository root. Each part is marked **Built**, **Partly built** or **Designed**, with the task that builds it.

The gates, their switches and the flags never to use are soliscode-parent's, and every child inherits them: [soliscode-parent's build-and-test.md](https://gitlab.com/soliscode/soliscode-parent/-/blob/main/docs/design/reference/build-and-test.md) defines them, and "What a child adds" there says what a child must add. This document says what this project adds and how the gates stand here. Related: [java-conventions.md](java-conventions.md), [dependency-management.md](dependency-management.md).

## Prerequisites

- Maven 3.9 or later.
- Built (#1): JDK 25 on the `PATH`, with no toolchains entry. No preview feature is used. The enforcer refuses an older JDK or Maven.
- In `~/.m2`: `com.soliscode:soliscode-parent:0.1.12` with `soliscode-build-tools:0.1.12`, `soliscode-architecture:0.1.12`, `soliscode-performance-api:0.1.12` and `soliscode-performance-maven-plugin:0.1.12`, and `com.soliscode:soliscode-test:0.1.6` (all 0.1.10, and soliscode-test 0.1.5, until #45; parent, build-tools and soliscode-architecture 0.1.9 until #42; parent and build-tools 0.1.8 and soliscode-test 0.1.4 until #34; parent and build-tools 0.1.3, soliscode-test 0.1.2, until #32; and soliscode-test 0.1.3 until #29). None is on Maven Central; a release of each, made in its own clone, installs it. The root POM names the parent with an empty `<relativePath/>`, so Maven never looks for it in a sibling directory.
- Never print or change `~/.m2/settings.xml`. It holds credentials, and Maven reads it without being told to.

## Commands

Built (#1):

```bash
scripts/verify.sh                                # the full verify from clean, with the jars' module names checked, recorded for releases
mvn -B clean verify                              # the same build, unrecorded: every gate, every test
mvn -B install                                   # build, test and install both modules (0.1-SNAPSHOT) into ~/.m2
mvn -B -pl common-collection -am install         # one module and the modules it needs
mvn -B -pl common-core test -Dtest='Class#method'   # one test
mvn -B dependency:analyze                        # libraries used but not declared, or declared but not used
scripts/install-git-hooks.sh                     # once per clone
```

**Never run two Maven builds at once.** They share `target/` and `~/.m2`.

The full verify takes 30 to 35 seconds (2026-11-15, after #29, on an Apple machine with 18 cores): about 3 for `common-core` and 25 to 30 for `common-collection`, of which its tests are about 16, most of them `SeriesContractTest` (about 10) and `ConcurrentSeriesContractCoverageTest` (about 5) (#20, #22). It took about 120 seconds on 2026-11-10, after #22, on a machine with 12 cores, with soliscode-test 0.1.2, whose `ContentionCoordinator` yielded on half of all calls (soliscode/soliscode-test#12, fixed in 0.1.4). The time of the thread-safety contracts varies with the machine's load. `common-collection` resolves `common-core` from the reactor; a build of it alone (`-pl common-collection` without `-am`) uses the `common-core` last installed in `~/.m2`. Since soliscode-parent 0.1.2 the licence gate resolves a module's dependencies at `validate`, so `mvn validate` alone fails in `common-collection` when `common-core` is not installed; a build that reaches `compile` is not affected.

## Gates

Every gate is inherited from soliscode-parent 0.1.12 (0.1.10 until #45, 0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32). This project configures none of them itself, and each passes in both modules with no finding (#1, on 0.1.8 #32, on 0.1.9 #34, on 0.1.10 #42, and on 0.1.12 #45). 0.1.11 adds the performance gate, which `common-collection` turns on ("Performance"), and 0.1.12 HdrHistogram's version. 0.1.10 changes no gate: it adds the management of JMH and the `soliscode-benchmark` execution ("Benchmarks"). 0.1.9 adds the architecture gate, three Checkstyle limits and a second coverage rule; on moving to it (#34) they found two tangles of packages in `common-collection`, four cycles between pairs of packages (architecture.md section 3.1 says how they were broken), three test methods over the Checkstyle limits, split, and 13 main methods over the coverage rule, now tested. Since 0.1.4 the parent's gate guard (enforcer executions at `validate`) fails the build if a child sets a gate plugin's version, dependencies or deciding settings, a property that narrows a gate, Surefire's `forkCount` 0 or an `argLine` without `@{argLine}`, or (since 0.1.6) a setting the parent fixes given twice in a gate's execution; this project's POMs set none of them. Since 0.1.5 the Javadoc gate leaves out `jmh_generated` packages, and since 0.1.6 the coverage gate leaves out `generated`, `artiogen` and `jmh_generated` packages; this project has none.

| Gate | Phase | State here |
|------|-------|------------|
| Maven enforcer: Java 25, Maven 3.9, dependency convergence, no class twice on a module's class path, no `system`-scope dependency, `jacoco.minimum.coverage` set in each module with main code | `validate` | Built (#1). Passes. `scripts/verify.sh` also refuses a class in both modules' jars, which the enforcer cannot see |
| Licences: every dependency, in any scope, transitive ones included, names an OSI-approved licence (the MojoHaus License Maven Plugin, `add-third-party`, the `license-main` and `license-test` profiles; it writes `target/generated-sources/license/THIRD-PARTY.txt` in each module) | `validate` | Built (#1; the gate is soliscode/soliscode-parent#3). Passes: 13 dependencies in `common-core`, 14 in `common-collection` (`common-core` the extra one), each EPL-2.0 (JUnit's six) or Apache-2.0 |
| Checkstyle, the parent's rules (`soliscode/checkstyle.xml` from soliscode-build-tools), main and test sources, the `checkstyle-main` and `checkstyle-test` profiles; since 0.1.9 `CyclomaticComplexity` at most 15, `NPathComplexity` at most 500 and `MethodLength` at most 200 lines, which nothing suppresses | `validate` | Built (#1; the limits #34). Passes. The rule for test-method names, `[TestMethodName]`, is soliscode/soliscode-parent#2's (java-conventions.md, "Test method names") |
| ErrorProne 2.52.0 and NullAway 0.14.3, at ERROR, `failOnWarning`, main sources, activated in each module by its empty `.errorprone` file | `compile` | Built (#1). Passes, with the suppressions java-conventions.md lists |
| Javadoc, `doclint` all, `failOnWarnings`, main sources, classic and Markdown `///` comments, the custom tags `apiNote`, `implSpec`, `implNote` and `complexity` | `verify` | Built (#1). Passes |
| JaCoCo `check`: line coverage of each module at least its `jacoco.minimum.coverage`, and, since 0.1.9, each method's missed complexity (`COMPLEXITY`, `MISSEDCOUNT`) at most 3 | `verify` | Built (#1; the method rule #34). Passes ("Coverage" below) |
| Architecture: soliscode-parent 0.1.9's eight ArchUnit rules (`soliscode-architecture`) on each module's main classes: no package cycles (each package a slice, read from the class files), no `System.out`, `System.err` or `java.lang.IO`, no `java.util.logging`, no `Throwable`, `Exception` or `RuntimeException` constructed, no field injection, no Joda-Time, no `internal` package used from outside its tree, no test framework in main code. Surefire's own execution, `soliscode-architecture`, after the tests; `-DskipTests` skips it, and `-Dtest` filters only this project's tests | `prepare-package` | Built (#34). Passes. Its 8 tests a module are counted with the others ("Tests") |
| Performance: the module's JMH benchmarks against their `@Factor`s, `@AllocationBound`s and the committed baseline of the machine's host key, activated by `common-collection/.performance`; not part of `verify` | on its own command, `soliscode-performance:run`; `release.sh` runs `soliscode-performance:release-check` | Built (#45) ("Performance") |
| OWASP dependency-check, key from `NVD_API_KEY` | on request, `-P dependency-check` | Inherited, advisory. Not run here yet |

A change is done only with zero findings from every gate. The flags never to use, and what to do when a gate fires on code you did not touch, are in the parent's document ("Flags never to use") and in `CLAUDE.md`; the same list holds here, with no addition. Deactivating the Checkstyle profiles (`-P '!checkstyle-main,!checkstyle-test'`) is on it, so it needs the user's approval in the current session.

## What this project adds

Built (#1). The seven things the parent's "What a child adds" asks for, and what a multi-module child adds:
1. The parent, `com.soliscode:soliscode-parent:0.1.12` (0.1.10 until #45, 0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32), with `<relativePath/>`, in the root POM; each module's parent is the root, `com.soliscode:soliscode-common`.
2. `revision` `0.1-SNAPSHOT` in the root `pom.xml`; the root's and the modules' version is `${revision}`.
3. `.mvn/jvm.config`, exactly the parent's ten `--add-exports` and `--add-opens` lines for ErrorProne.
4. An empty `.errorprone` file in each module: `common-core/.errorprone` and `common-collection/.errorprone`. The root has none, since it has no sources.
5. `jacoco.minimum.coverage` in each module: 0.60 in `common-core`, 0.05 in `common-collection`.
6. Their dependencies, without versions; the root's `dependencyManagement` names `common-core` and soliscode-test, with `soliscode-test.version` (dependency-management.md).
7. `.flattened-pom.xml` in `.gitignore`.
8. The root's `<modules>`, `common-core` before `common-collection`.
9. Built (#44): `automatic.module.name` in each module, `com.soliscode.common.core` and `com.soliscode.common.collection`, which the root's `pluginManagement` of `maven-jar-plugin` writes as `Automatic-Module-Name` in the jar's manifest (architecture.md section 1).
10. Built (#44, the user's decision): `legacyMode` `true` for `maven-javadoc-plugin`, in the root's `pluginManagement`. With a module name in the jar, the plugin otherwise runs javadoc in module mode, with `common-core`'s jar patched into `common-collection`'s module (`--patch-module`), where an `{@inheritDoc}` on a method that overrides one `common-core` declares (`Views.CollectionViewBuilder.self()`, over `Builder.self()`) fails the gate. In legacy mode javadoc runs on the class path, with the parent's doclint options, on every source file. Two things differ from before #44: the plugin passes no `-sourcepath`, only the list of files, and it leaves any `module-info.java` out of what javadoc documents and checks. There is none today; the task that adds one (architecture.md section 2) removes `legacyMode`.
11. Built (#42): in `common-collection`, `jmh-core` at test scope and JMH's annotation processor, `jmh-generator-annprocess`, on `maven-compiler-plugin`'s `default-testCompile` `annotationProcessorPaths`, both without a version, as soliscode-parent's "Benchmarks in a child" says ("Benchmarks"). The test compile alone; the main compile, with ErrorProne's processor path, is the parent's.
12. Built (#45): an empty `common-collection/.performance`, which turns the parent's performance gate on there, and in `common-collection`'s POM the gate plugin's `<configuration>`, its `<defaults>` alone, with no version, dependencies or execution ("Performance").

It adds no Surefire, JaCoCo or Checkstyle configuration, and no plugin of its own.

## Tests

Built (#1, and each task `CLAUDE.md`, "Build and test", names). 6727 tests on 2026-11-20, and every one passes: 36 in `common-core`, 6691 in `common-collection`, the architecture gate's 8 in each included (#34). soliscode-quant's `quant-core` and `quant-collection` ran 87 of them (22 and 65); `CLAUDE.md`, "Build and test", says what each task since has added or removed, and is the count to keep up to date. The JMH benchmarks are not JUnit tests, and are never counted ("Benchmarks"). 4 of `common-core`'s are soliscode-test's `IntegerContract`, run by `MutableIntegerTest`. Of `common-collection`'s, most are soliscode-test's contracts and this project's own: `SeriesContractTest`'s, on the series and the concurrent series and their views (#19, #20, #21, #22, #32); `ListContract`, `SetContract` and `CollectionContract` on the filtered and null-preventing views (#8), and `SetContract` on `IdentitySet` (#35); `CollectionContract`'s 96, run by `CollectionOpsPreventNullsTest` against soliscode-test's `CollectionTestUtils.preventNulls`; and the 23 of `SpliteratorMethodContract`, `IteratorMethodContract` and `ForEachMethodContract`, run by `LockedIterableViewContractTest` (#2). The rest are the test sources' own methods, with the parameterised ones (`ListCursorTest`'s, `MappedListCursorTest`'s, `SortedArrayListTest`'s, `SortedArrayListNullTest`'s, `ListOpsTest`'s and others) counted once per case.

The parent's Surefire runs the classes named `**/*Test.java` and no others, and JUnit runs no abstract class: a test class ends in `Test`, an abstract base ends in `Test` and begins with `Abstract`, and a helper does not end in `Test`. In the imported code, `CollectionOpsPreventNullsTest` was `CollectionOpsPreventNullsTestContract` and did not run; #1 renamed it. The one consequence that remained, 8 methods of the old `SeriesTest` without `@Test` (#4), went with that class (#19).

The thread-safety tests are tagged (soliscode-test's `@ConcurrencyTest` carries `@Tag("concurrency")`, and its own contracts' `@VerySlow`), but the build selects no tags: every test runs in every build. No test sleeps. The thread-safety tests wait on threads, each within a time limit: soliscode-test's thread-safety contracts and the `ConcurrentSeries` contracts (#20, #22) run their threads through soliscode-test's `ContentionCoordinator`, which waits at most 5 seconds for them to start and to stop, and each is a `@ConcurrencyTest`, which repeats it 5 times with a `@Timeout` of 10 seconds a repetition; `ConcurrentSeriesTest`'s threaded test and `ConcurrentPutAllContract`'s have a JUnit `@Timeout` of their own; so a deadlock fails a test and does not hang the build. `ConcurrentSeriesContractCoverageTest`'s breakable series, only in the test of the tests, yield while they wait for a racing call, at most 50 ms a wait and 2 s a series (concurrent-series.md section 7.1).

`mvn install` stops at the first module with a failure; `mvn -Dmaven.test.failure.ignore=true install` shows both modules' results. That flag is for looking only: no gate may use it.

## Coverage

Built (#1). The parent's `coverage` profile, which a module's `src/main/java` turns on (the root has none), runs JaCoCo's `report` (`target/site/jacoco/`) and `check` at `verify`: the `LINE` covered ratio of the module as a whole must be at least its `jacoco.minimum.coverage`, and (since soliscode-parent 0.1.9, #34) no method may have more than 3 of its `COMPLEXITY` counter missed, that is, branches no test takes. The method rule fails at `verify` with `Rule violated for method <class>.<method>(<parameter types>)`; the fix is a test that takes the missed branches (the report marks them), or a smaller method. #34 found 13 such methods, all in `common-collection`, and tested them. The minimums are soliscode-quant's, kept by #1. Measured on 2026-11-08 (the `LINE` counter at the end of each module's `target/site/jacoco/jacoco.xml`):

| Module | Lines covered | Lines | Coverage | `jacoco.minimum.coverage` |
|--------|---------------|-------|----------|---------------------------|
| `common-core` | 74 | 113 | 65.5% | 0.60 |
| `common-collection` | 326 | 2,196 | 14.8% | 0.05 |

A task that raises a module's coverage may raise its minimum; none lowers one without the user's word. `-Djacoco.check.skip=true` skips the check alone, for a build that runs no tests (`release.sh` uses it); the full verify never passes it. Measure test time with `-Djacoco.skip=true`, since the coverage agent slows the tests; never in a full verify.

## Benchmarks

Built (#42), on soliscode-parent 0.1.10's support for JMH benchmarks in a child's test sources (soliscode-parent's build-and-test.md, "Benchmarks in a child"). `common-collection` declares `org.openjdk.jmh:jmh-core` at `test` scope and names JMH's annotation processor, `jmh-generator-annprocess`, on `default-testCompile`'s `annotationProcessorPaths`, both at the parent's `jmh.version` (1.37). Its JMH benchmarks are `ConcurrentIntObjectArrayMapBenchmark`, in `com.soliscode.common.collection.map`'s test sources ([int-object-map.md](../system/int-object-map.md) section 6, which records the results), and, since #45, `SeriesBenchmark` and `ConcurrentSeriesBenchmark`, in `com.soliscode.common.collection.series`'s ([series.md](../system/series.md) section 11, [concurrent-series.md](../system/concurrent-series.md) section 8). The performance gate measures all three ("Performance"); this command runs them by JMH alone, for a look outside the gate, such as the allocation figures the gate's bounds were set from:

```bash
mvn -B -Djacoco.check.skip=true -DskipTests install       # the install gate: common-core installed, the benchmark compiled
mvn -B -pl common-collection test-compile exec:exec@soliscode-benchmark \
    -Djmh.args='-foe true -prof gc -f 3 -wi 5 -i 5 -w 1s -r 1s ConcurrentIntObjectArrayMapBenchmark'
```

- **No test runs them.** They are JMH `@Benchmark` classes, not JUnit tests: Surefire hands JUnit the classes JMH generates (`*_jmhTest`, in `jmh_generated` packages), and JUnit finds no test in them, so the test count does not change. The `soliscode-benchmark` execution of `exec-maven-plugin` runs only on its own command, and the performance gate on its own ("Performance").
- **No coverage agent.** The execution runs `org.openjdk.jmh.Main` in a JVM of its own on the module's test class path, with no `argLine`, so neither it nor JMH's forks have JaCoCo's agent: JMH prints `# VM options: <none>`.
- **Their settings** are each class's annotations, and JMH's defaults (5 forks of 5 and 5 iterations of 10 s) where a class has none: the three set the mode and unit, and the build cases their iterations, so give the rest on JMH's command line, as above, where `-f 3 -wi 5 -i 5 -w 1s -r 1s` are int-object-map.md section 6's recorded settings (the gate gives them the module's `<defaults>`). `-foe true` makes a case that throws fail the run; `-prof gc` adds each case's allocation per operation. `jmh.args` is JMH's own command line: a regular expression after the options picks the cases (`ConcurrentIntObjectArrayMapBenchmark.mapGet`), and `-f 1 -wi 1 -i 1` makes a quick run, not one to record.
- **`-pl common-collection`, after the install.** Without `-pl` the execution runs in `common-core` and the root too, where JMH is not on the class path, and fails; with `-pl`, `common-collection` resolves `common-core` from the local repository, hence the install first.
- **On a quiet machine.** Nothing else should run meanwhile, a Maven build least of all.

Until #45, `SeriesBenchmark` and `ConcurrentSeriesBenchmark` were JUnit test classes that timed their own loops and ran only with `-Dseries.benchmark=true`.

## Performance

Built (#45). soliscode-parent's performance gate, turned on in `common-collection`, which holds the project's benchmarks; `common-core` has none, and no `.performance`. The gate is the parent's (its user guide's `03-gates/performance.md`, and its build-and-test.md, "Performance"); this section says what this project adds and how it runs here.

### Versions and the Claude Code plugin

- **The parent at 0.1.12** (from 0.1.10): 0.1.11 adds the gate and the management of `jackson-databind` and the Maven plugin API, 0.1.12 HdrHistogram's version; this project names none of them, so neither asks it to change anything else.
- **soliscode-test at 0.1.6** (from 0.1.5), whose parent is 0.1.12 and which holds the gate's test-side library, `com.soliscode.test.performance`. This project measures JMH benchmarks only, no scenario, so its code uses none of that library; 0.1.6 is taken so that the tests and the gate are on one parent. Its POM brings `soliscode-performance-api` (JMH excluded) and `org.hdrhistogram:HdrHistogram` 2.2.2 (CC0 or BSD-2-Clause) to both modules' test class paths, which the licence gate checks. Its other changes are contracts this project's tests do not run (`ThreadSafeClearContract`, `ThreadSafeSequencedCollectionContract`) and a fix to a `Breakable` collection; the full verify shows whether any test changes.
- **The plugin.** The criterion "the shared plugin's pin moved with the parent" assumes a pin, and this project had none: its `.claude/` kept its own copies of the skills, reviewers and hooks. By the user's decision on #45 it moves onto the plugin `soliscode`, pinned to 0.1.12, as the parent guide's `10-claude-code.md`, "Turn it on", says:
  - `.claude/settings.json` gains the marketplace `soliscode-0.1.12` (a `git` source at `https://gitlab.com/soliscode/soliscode-parent.git`, `ref` `v0.1.12`) and `enabledPlugins` `soliscode@soliscode-0.1.12`, and loses its `hooks` block (the plugin's now); it keeps its `deny` rules.
  - The copies go: `.claude/hooks/` (byte-identical to the plugin's at `v0.1.12`), `.claude/review-standard.md`, `.claude/agents/`, and `.claude/skills/proceed`, `commit-and-merge`, `gitlab-task` and `codex-review`. The `gates` and `release` skills stay.
  - `CLAUDE.md` keeps what is this project's own (the modules, the build, the gates, the approval list, the conventions, the design constraints, the Java tooling) and gains the guide's paragraph about the plugin; the shared rules (tasks, reviews, context, commits, the Maven settings file) leave it for the plugin's `rules.md`.
  - `AGENTS.md` names `~/.claude/plugins/marketplaces/soliscode-0.1.12/claude-plugin/` (`rules.md`, `review-standard.md`, `agents/`) and `.claude/soliscode-project.md`, and keeps its paragraph on Java tooling (Codex has none: a text search across `common-*/src`, and the install gate's compile errors).
  - The parent's release then appears in five places, moved together: the `<parent>`, three in `.claude/settings.json` (the marketplace's name, its `ref`, the enabled plugin), and the marketplace path in `AGENTS.md`. The plugin's session hook checks them at each session start, and its approval hook asks before the `baseline` goal, `-P '!performance'` and a write under `src/performance/baselines/`.
  - **The install**, once per person, from the root, then a restart: `claude plugin marketplace add https://gitlab.com/soliscode/soliscode-parent.git#v0.1.12` and `claude plugin install soliscode@soliscode-0.1.12 --scope project`.
- **The project file**, `.claude/soliscode-project.md`, with what the removed copies and `CLAUDE.md`'s shared sections said of this project:

  | Section | From |
  |---------|------|
  | front matter | `gitlab-project: soliscode/soliscode-common`, `gitlab-project-id: 88563715` (the `gitlab-task` skill) |
  | Project | The reviewers' role line: SolisCode Common, Java libraries of common idioms (`common-core`) and collection classes (`common-collection`) used by the other SolisCode libraries |
  | Labels | The `gitlab-task` skill: `module::common-core`, `module::common-collection`, `area::build`, `area::ai-dev`, the group's `fix` and `quality`, no feature labels, never another group label |
  | Other projects | soliscode-parent `72688995`, soliscode-test `72689075`, soliscode-quant `88456548` (the `gitlab-task` skill) |
  | Decisions that are the user's | `CLAUDE.md`, "Tasks": a new compile-scope dependency, a public API break once 0.1.1 is released (before it, a break the task calls for, recorded in `RELEASES.md`), a suppression of a kind `java-conventions.md` does not list, a gate rule that doesn't fit the code; and from #45, a baseline changed and a `@Tolerance` above the default |
  | Design | The `proceed` skill, step 4: `constitution.md` and `architecture.md` before code, `java-conventions.md`, `build-and-test.md` for the build or the tests; a design under `docs/design/`, or on the issue for a small task |
  | Implement | The `proceed` skill, step 6: a bug reproduced by a kept failing test; a collection, map or view follows the JDK's documentation of its interface, cited where read strictly or loosely, and its tests run soliscode-test's contracts for it; the docs kept in step; `RELEASES.md` `## Unreleased` for what a user sees |
  | Review focus | The old `review-standard.md`'s project lines (the JDK's documentation as a thing to review against; suppressions beyond `java-conventions.md`; the JDK contracts, concurrency, nullness, mutability and sharing, failure paths, the public API, the modules; finding uses by a text search across `common-*/src`), the old design reviewer's checks 4 to 7 (the module graph; the JDK's contracts and which of soliscode-test's contracts the tests will run, thread safety without saying what is locked, concurrency tests with no bound on their time; `null`, empty and single-element collections, unsupported optional methods; the public API and `RELEASES.md`), and the old code reviewer's commands (`git diff`, `git log`, `grep`, `glab issue view`, and one targeted `mvn -B -pl <module> -Dtest=Class test` when `pgrep -f maven` shows no other build) |

### Turning it on

- An empty `common-collection/.performance`, which activates the parent's `performance` profile there: the API jar at test scope, the plugin, and the guard.
- In `common-collection`'s POM, the plugin's `<configuration>`, with no version, dependencies or execution (the guard refuses them): `<defaults>` of 1 fork, 3 warm-up and 5 measurement iterations of 500 ms. A case is then 5 s (`8 × 0.5 s + 1 s` for the fork's start), against the plugin default's 30 s, with the gate's minimum of 5 samples. The run's cost grows with the cases, and the library's benchmarks will grow with it, so each case is kept cheap and a task runs only its own benchmarks ("When it runs", below; the user's decision on #45, which replaced the design's first 2 forks of 1 s and 19 minutes). A benchmark's own annotations win over the defaults: the build cases, whose one operation takes up to 0.3 s, keep 1 s iterations by their own `@Warmup(iterations = 3, time = 1)` and `@Measurement(iterations = 5, time = 1)`, 9 s a case, so that each iteration holds several operations; `ConcurrentIntObjectArrayMapBenchmark` sets no forks or iterations of its own since #45, and takes the defaults. One fork does not sample the spread between JVMs, so a case that lands on a slow one can read as a regression; the gate measures a regression again before it fails, and a case too noisy for its tolerance goes to the user. Five samples also make the noise check strict: the error is JMH's 99.9% half-width, about 3.85 times a case's coefficient of variation at 5 samples (t = 8.61 at 4 degrees of freedom), against about 1.51 times at 10, so a case passes the 10% tolerance only if its iterations vary by under about 2.6%, where 10 samples allowed about 6.6%. The first full run's numbers go to the user before the baseline is recorded; where many cases are too noisy, the choice is more measurement iterations for their classes (10 of 500 ms, about 7 s a case) or a `@Tolerance` per case. The first full run (2026-11-20, on #45) bore that out: 15 of the 53 cases were too noisy, 13 of them `ConcurrentSeriesBenchmark`'s, the contended ones above all, and `SeriesBenchmark`'s `buildOrderedParallel` (11.7%) and `asOfSegmented` (10.2%). By the user's decision on #45, those take 10 measurement iterations by their own annotations: `ConcurrentSeriesBenchmark` on the class (its `build` setting its own), the two others on the method, and later `asOfParallel` and `asOfTreeMap` too, the latter too noisy at 13.2% on the run compared with the first baseline; a case still too noisy goes to the user for a `@Tolerance`. The second full run left three over 10% (`asOfReaders` on `ReadWriteLockedSeries` 16.0%, `putWriters` on `CopyOnWriteSeries` 15.7%, `writerUnderReaders` on `ReadWriteLockedSeries` 13.5%), which have `@Tolerance(time = 0.25)`, the ceiling, and two just under it (`asOfWithWriter` on `ConcurrentSkipListMap` 9.6%, `buildOrderedParallel` 9.8%), which have `@Tolerance(time = 0.15)`, all by the user's decisions on #45. A tolerance on a `ConcurrentSeriesBenchmark` method covers its four implementations, and widens the regression check as much as the noise check. The first run compared with a baseline then failed on `asOfTreeMap` (443 ns against 343) and found `ConcurrentSeriesBenchmark.build` on the locked `ParallelArraySeries` 30% slow, while the run's median case moved +0.7% and 8 fresh JVMs all scored `asOfTreeMap` at 355 to 374 ns: one fork sees one JVM, and a memory-heavy, single-threaded case is about 30% slower in some JVMs than others (most likely where macOS placed its thread, which the gate cannot pin on macOS). By the user's decision on #45, every `SeriesBenchmark` case and `ConcurrentSeriesBenchmark.build` run in 3 forks of 2 warm-up and 3 measurement iterations (500 ms for the reads, 1 s for the builds), 9 samples, so that a slow JVM widens a case's error rather than reading as a regression; the as-of reads' 10 iterations go with it. The next run left `asOfTreeMap` at 20.4% across its forks, and `putWriters` on `CopyOnWriteSeries` at 28.2%, over the ceiling; by the user's decision, `asOfTreeMap`, the JDK's reference row, has `@Tolerance(time = 0.25)`, and `putWriters` runs in 3 forks of its class's 10 iterations. The estimate: `SeriesBenchmark`'s 9 reads at 10.5 s and 6 builds at 21 s, `ConcurrentSeriesBenchmark`'s 4 builds at 21 s and 20 other cases at 7.5 s, `putWriters`' 4 at 22.5 s, and the map's 10 at 5 s: about 10 minutes. No setting makes every run clean on this machine: the run after the updated baseline was `NOT CHECKED` on two of the map benchmark's contended groups (`contendedChm` 14.7%, `contendedInterface` 10.3%, each from one outlier iteration of its one fork), where every earlier run had them under 1%. A run that is not checked is run again; a case that keeps failing goes to the user. 
- No `<tolerances>`: the defaults (10% on a time, 0.01 B/op on an allocation) hold. A `@Tolerance` above them loosens the gate for its case, and is set only with the user's word, per case, with its numbers (the user's decision on #45).
- No `thresholds.json`: the factors and allocation bounds hold on every host, and the baseline catches a regression.

### The benchmarks

All three are JMH `@Benchmark` classes in `common-collection`'s test sources, which the gate finds through JMH's `META-INF/BenchmarkList`. The two JUnit timing classes are rewritten as JMH classes of the same names (the user's decision on #45), and their `-Dseries.benchmark` switch, their `target/*.txt` files and their `measure()` tests go. Their measurements are kept, in JMH's terms; the targets of series.md section 11 become `@Factor`s where a target compares two of them.

**What the gate reads of a case.** Only JMH's primary metric and `gc.alloc.rate.norm` (the plugin's `RawOutput.benchmarkCase` at `v0.1.12`; the parent's design.md, section 12.3, "Units"). A `@Group` case is one case, gated on its primary row, which mixes its methods' scores; the per-method rows are in the raw JMH output only. So the series benchmarks measure under contention with no `@Group`: the side that is not measured runs on threads of the benchmark's own, started in an `@Setup(Level.Iteration)` and stopped and joined in the `@TearDown(Level.Iteration)`, and the measured side is the case's primary row. A `@Factor`'s reference is the method or group of that name with the same mode, threads and parameters.

**`SeriesBenchmark`** (`com.soliscode.common.collection.series`). `Mode.AverageTime`. One method per measurement and implementation, so that each runs in its own fork (JMH forks each benchmark method) and no call site sees two classes, as the JUnit harness got with `-Dseries.benchmark.only`. The state:
- `Keys` (`Scope.Benchmark`, read only): 1,000,000 keys every other day from 1900-01-01; the first 100,000 of them shuffled with a fixed seed; and 1,000,000 query dates (any day of the large series' span) and 1,000,000 indexes, drawn with a fixed seed, as many as the JUnit class's, so that the reads land anywhere in the structure and are not cache-resident.
- One state class an implementation (`Scope.Benchmark`), holding the concrete type (`ParallelArraySeries<LocalDate, Double>`, `SegmentedArraySeries<…>`, `TreeMap<LocalDate, Double>`), built in `@Setup(Level.Trial)` from `Keys`: the 1M-point instance, and for the ends the 1k-point one. JMH creates only the states a method uses, so a fork builds only its own implementation.
- `Cursor` (`Scope.Thread`): the position in the query arrays. A read case walks the next 1,024 queries from it, giving each result to the `Blackhole`, with `@OperationsPerInvocation(1024)`, and moves it on, wrapping at the end: a score is one read.

| Method (for each of `Parallel`, `Segmented`, `TreeMap` unless said) | One operation | Limit |
|------|------|------|
| `buildOrdered<impl>` | `put` the 1M keys in order into a new instance, returned | The two series: `@Factor(reference = "buildOrderedTreeMap", max = 1.0)` (section 11: no slower than `TreeMap`; measured 0.30 and 0.13 on #19) |
| `buildRandom<impl>` | `put` the 100k shuffled keys into a new instance, returned | `buildRandomSegmented`: `@Factor(reference = "buildRandomTreeMap", max = 3.0)` (within 3 times; measured 0.98). `buildRandomParallel` has none: its insertion is `O(n)` by design |
| `asOf<impl>` | One as-of lookup on the 1M points (`valueAsOf`, `floorEntry(k).getValue()`) | The two series: `@Factor(reference = "asOfTreeMap", max = 1.0)` (no slower than `TreeMap.floorEntry`; measured 0.65 and 0.79) |
| `endsSmall<impl>`, `endsLarge<impl>`, the two series only | `firstEntry().getValue()` and `lastEntry().getValue()`, each to the `Blackhole`, on the 1k and the 1M points; one pair an invocation, no loop, so that nothing is hoisted out of one | `endsLarge<impl>`: `@Factor(reference = "endsSmall<impl>", max = 1.5)` (constant per read, beyond noise; measured 0.86 and 0.27) |
| `index<impl>`, the two series only | `valueAt` a random index of the 1M points | None, the user's decision on #45: section 11's target (`Segmented` within 2 times `Parallel`) was missed on #19 at 2.9, and stays recorded there as missed; the baseline alone gates it |

`TreeMap`'s ends, measured by the JUnit class with no target, and the old `ArraySeries`'s targets, whose class is gone, are dropped: 15 cases.

**`ConcurrentSeriesBenchmark`** (same package). `Mode.AverageTime`, `@Timeout(time = 60)` on the class (JMH interrupts an iteration that runs longer), `@Param` `impl` over `CopyOnWriteSeries`, `ReadWriteLockedSeries`, `ConcurrentSkipListMap` and `LockedParallelArraySeries` (a `ParallelArraySeries` behind a `ReentrantLock` taken for every call, the benchmark's own class, with `put` and `valueAsOf`). JMH forks each parameter value, so each implementation runs in a JVM of its own, where every call is monomorphic. The state:
- `Subject` (`Scope.Benchmark`): the `@Param`, and from it a factory of the `Map<LocalDate, Double>` and its as-of function, made in `@Setup(Level.Trial)`. The other states take it as a parameter of their `@Setup`.
- `Points` (`Scope.Benchmark`): a series of 100,000 points every other day, built in `@Setup(Level.Iteration)`, so that each iteration starts from the same series; `SmallPoints` the same with 10,000, for the `put` cases.
- `Queries` (`Scope.Thread`): 1,024 query dates or keys drawn with a seed of its own, taken from a counter in `Subject`, so that each thread of a method has its own; a reader walks them, `@OperationsPerInvocation(1024)`.
- The background threads of `asOfWithWriter` and `writerUnderReaders`, in states of their own (`Scope.Benchmark`), started in an `@Setup(Level.Iteration)` that takes `Points` as a parameter, which is how JMH runs it after `Points`'s own, stopped and joined in `@TearDown(Level.Iteration)`. A background thread keeps the first `Throwable` it meets; the teardown throws it, or an `AssertionError` if a thread does not stop within 60 s, each with the implementation's name, so that a failed writer or reader, or a deadlock, fails the benchmark and the gate run, as the JUnit class's kept failure and joins did.

The measurements of concurrent-series.md section 8:

| Method | Measured threads | One operation |
|------|------|------|
| `asOf` | 1 | An as-of lookup on 100k points |
| `asOfReaders` | `@Threads(4)` | The same, four readers at once |
| `asOfWithWriter` | `@Threads(4)` | The same, while a background writer appends keys after the last, parking 10 µs (`LockSupport.parkNanos`) after each, so that it makes about 100,000 appends a second at most (50,000 in a 500 ms iteration) and the series stays under 200,000 points; every implementation appends at about the park's rate (an append after the last is `O(1)` amortised in each, concurrent-series.md section 3). The JUnit class appended as fast as it could, for as long as its readers ran; in JMH's continuous iterations an unpaced writer would grow the series without bound |
| `build` | 1 | `put` 100k keys in order into a new instance, returned |
| `put` | 1 | A `put` of each of 1,024 random keys on 10k points (any day of its span: insertions and replacements at first, replacements once each key is in) |
| `putWriters` | `@Threads(4)` | The same, four writers at once on one series, each with its own keys |
| `writerUnderReaders` | 1 | A `put` of each of 1,024 random keys on 100k points, while four background readers look up without pause |

28 cases. There were no targets, so there are no factors: the baseline gates them. The numbers are not comparable with #20's (section 8 measured 50,000 puts on a series built inside the timing, and readers each walking 1M dates), and concurrent-series.md section 8 says so.

**`ConcurrentIntObjectArrayMapBenchmark`** keeps its cases (int-object-map.md section 6), loses its fork and iteration annotations (the gate gives it the module's defaults; section 6's recorded settings are given on JMH's command line, "Benchmarks"), and gains `@Factor(reference = "arrayGetAcquire", max = 1.2)` on `mapGet`: section 6's criterion, the map's `get` within 1.2 times the bare `getAcquire`, on the gross factor, as the gate computes a factor (score over score). Section 6 judged the net factor, net of `loopOnly`; when the map is slower the gross is the smaller, so the gate's check is the looser of the two and does not replace section 6's, which stays the recorded judgement. Its five contended groups stay `@Group`s, since section 6 measures them so: the gate gates each on its mixed row, which is mostly the writer's paced `put` (about 810 ns against the readers' 0.56), so their baselines catch a change in the writers and hardly one in the contended reads, and section 6's contended criterion stays recorded, not gated. A contended factor (`contendedMap` against `contendedArray`) would compare those mixed rows, so there is none. Its Javadoc's "Run by no gate" changes.

**Allocation bounds.** The runner turns JMH's `gc` profiler on only for a case that declares `@AllocationBound` (its `PlannedBenchmark.profilesAllocation()` at `v0.1.12`), so a gate run cannot tell what an unbounded case allocates. Before the first gate run, the series' read cases (`asOf`, `ends`, `index` of the two series; `asOf` of the four concurrent ones) are measured once with `-prof gc` through `exec:exec@soliscode-benchmark` ("Benchmarks"), and each that allocates under 0.01 B/op gets `@AllocationBound(bytesPerOp = 0.5)`. A limit on a `@Param` method holds for every value of the parameter (the runner reads a method's annotations once for all its parameter values, `BenchmarkPlanner` at `v0.1.12`), so `ConcurrentSeriesBenchmark.asOf` gets the bound only if all four implementations allocate under 0.01 B/op, and none otherwise, its figures recorded either way; the list, with each case's figure, is recorded on #45 and in series.md section 11 and concurrent-series.md section 8. The map gets `@AllocationBound(bytesPerOp = 0.5)` on `mapGet`, `interfaceGet`, `arrayGetAcquire` and `loopOnly`, which allocated nothing in section 6.1; `chmGet` allocates its boxed key and has none.

**Noise.** A case whose error is over its tolerance makes the run `NOT CHECKED (too-noisy cases)`. That holds only when no check fails: a failed check makes the run `FAILED`, whatever the noise. A case over 10% on a full run on a quiet machine is taken to the user, with its numbers and a proposed `@Tolerance(time = …)` up to the ceiling 0.25; one the user agrees to is set with its reason in the Javadoc. On a `ConcurrentSeriesBenchmark` method a tolerance covers all four implementations, and the user is told so with the four cases' numbers.

### When it runs

Not in `verify`, and not in every task (the user's decision on #45):
- **In a task that changes what a benchmark measures, or a benchmark**, a run of those benchmark classes alone, on a commit of the branch, before "commit and merge": `-Dsoliscode.performance.include` with a pattern of the classes, compared with the baseline for those cases. A change under `common-collection/src/main/java/com/soliscode/common/collection/series/` runs `'.*\.(Concurrent)?SeriesBenchmark\..*'`; one to `ConcurrentIntObjectArrayMap` or `ConcurrentIntObjectMap` runs `'.*\.ConcurrentIntObjectArrayMapBenchmark\..*'`; a change to `common-core`, or to code the benchmarked classes call in another package, runs the full suite. It must pass, or not be `NOT CHECKED` for a cause the task can remove; a filtered run never counts for a release.
- **At a release**, the full run, on `main`, once, which `release-check` needs ("The release check").

```bash
mvn -B -pl common-collection -am soliscode-performance:run -Dsoliscode.performance.include='.*\.(Concurrent)?SeriesBenchmark\..*'
```

### Running it, and the baselines

```bash
mvn -B -pl common-collection -am soliscode-performance:run         # or from the root, every module
mvn -B -pl common-collection soliscode-performance:baseline -Dsoliscode.performance.baseline=record   # with the user's approval
```

The gate judges a clean tree only, so the runs are made on commits of the task's branch, each with the user's word under "Commit only when the user asks"; the squash merge then makes one commit of them on `main`. The order, so that no review fix lands after the baseline:
1. The code, the limits and `.performance` written, the gates green, and the branch's code review approved.
2. A commit on the branch; a full run, which must pass (its outcome without a baseline is `PASSED`, saying none was compared).
3. `record`, with the user's approval in the session; the file, `common-collection/src/performance/baselines/<host key>.json`, reviewed with the user and committed.
4. A second full run, compared with the baseline, which must pass. Its record is the one `release-check` reads.

A fix under `src/` or a POM after step 3 needs a new full run, and `update` (or `accept`) where the baseline no longer fits, each with the user's approval. The run records are in `.git/soliscode/performance/runs/`, never committed, shared by the clone's worktrees.

**For the release.** `release-check` takes, for the module and this host's key, the latest full run from any branch (step 2), which must have passed, compared every case and metric, on a clean tree (step 3), with no failed or unfinished run on that key after it (step 4); and its commit may differ from `HEAD` only where no path under `src/`, no POM and nothing under `.mvn/` differs (step 5). So the branch's last run counts for the squash merge on `main` when `main` gained nothing in those paths meanwhile, and no later full run on another branch, failed run or stopped run intervened; otherwise the release needs a full run on `main` first, which the `release` skill says.

**On the approval list** (`CLAUDE.md`): changing a baseline under `src/performance/baselines/` by any means (the `baseline` goal, an edit, `git rm`, `git checkout`), and `-P '!performance'`.

### The release check

`scripts/release/release.sh` gains a step between its step 3 (the record of a green verify) and step 4 (the build with `-Drevision`, its version bump): `mvn -B soliscode-performance:release-check`, from the root, with every module and no `-pl`, on the clean `main` that step 1 requires. A failure stops the release before anything is built or written; its message names the module and the command that makes a new record. `common-core` has no `.performance`, so only `common-collection` is checked.

### Documents this changes

- This document: "Prerequisites" and "Gates" (the parent 0.1.12 and soliscode-test 0.1.6, and the gate's row), "What this project adds" (`.performance` and the plugin's configuration), "Benchmarks" (three JMH classes, the gate's), `release.sh`'s steps, "What the build does not have" (its "No benchmark in a gate" line goes); this section marked Built.
- `CLAUDE.md`: the versions, the gates table's row, the approval list's two entries, the test count (unchanged, and checked: the JUnit classes' `measure()` tests were skipped and never counted), the plugin paragraph, the shared sections moved out; `AGENTS.md`; the `release` skill (a full run on `main` when the branch's record does not count).
- series.md section 11 and concurrent-series.md section 8: the JMH classes, their commands and limits, the allocation figures, and the change in what concurrent-series' `put` and readers measure; int-object-map.md sections 6 and the documents it lists: the gate's factor, bounds and mixed group rows, "by no gate" gone.
- The versions in constitution.md (with its list of the SolisCode artifacts resolved from the local Maven repository, which gains `soliscode-performance-api` and the plugin), dependency-management.md (its test-class-path inventory and its list of local SolisCode artifacts likewise), architecture.md (both modules' test class paths gain `soliscode-performance-api` and HdrHistogram through soliscode-test, and `common-collection`'s gains `soliscode-performance-api` directly too, through the `performance` profile).
- `RELEASES.md` `## Unreleased`: the parent 0.1.12 and soliscode-test 0.1.6, and that a release now needs a passed performance record for `common-collection`.

## Releases

The version scheme and the release history are in [RELEASES.md](../../../RELEASES.md). The version is `${revision}`, `0.1-SNAPSHOT` on `main`; releases are `0.1.N`, installed in the local Maven repository only, and the parent's flatten plugin writes each installed POM (the root's and the modules') with the version resolved. Releases 0.1.1 to 0.1.5 have been made, with `v0.1.2` to `v0.1.5` tagged.

### The record of a green build

Built (#1), as in soliscode-quant. `scripts/verify.sh` takes no arguments. It refuses to run if `MAVEN_ARGS` is set, since Maven would add it to the build, or if `MAVEN_OPTS`, `JAVA_TOOL_OPTIONS`, `_JAVA_OPTIONS` or `JDK_JAVA_OPTIONS` sets a property, which the JVM would pass to Maven; `release.sh` refuses the same. It runs the full verify from clean, `mvn -B clean verify`, with its log in `$(git rev-parse --git-common-dir)/soliscode/verify.log` (outside `target/`, which the `clean` deletes), and, if the build is green, records it:
- **Key:** the tree of the working copy when the build started: every tracked file, and every untracked file `.gitignore` does not exclude. The script names it with `git write-tree` from a temporary index (`git read-tree HEAD`, then `git add -A`), so the real index is not touched.
- **Where:** `$(git rev-parse --git-common-dir)/soliscode/verified/<tree>`, inside `.git`: local to the clone, shared by its worktrees, never committed.
- **What:** the date, the commit `HEAD` was at, the tree, and the test totals summed from every module's `common-*/target/surefire-reports/TEST-*.xml`.
- A build is recorded only if it ran tests and none failed or errored; if as many modules met their coverage check (`All coverage checks have been met.` in the log) as have `src/main/java`, and no JaCoCo goal was skipped (`Skipping JaCoCo execution`); if no class is in both modules' jars (`common-*/target/common-*.jar`, `module-info` aside); and, since #44, if each module with `src/main/java` has exactly one jar, `common-<x>/target/common-<x>-*.jar`, whose module name is `com.soliscode.common.<x>`. The script reads the name from the `<name>[@<version>] automatic` line `jar --describe-module` prints, not from its exit status, which is 0 for a name derived from the file (`common.core`) and for an invalid one, and prints each jar's name.
- If the tree changed while the build ran, nothing is recorded, and the script says so.

A branch's green verify counts for its squash merge on `main` when the merge's tree is the branch's working copy. Otherwise there is no record for the merge (never a wrong one), and the `release` skill runs the verify once on `main`.

### `release.sh`

Built (#1). `scripts/release/release.sh --changes <file> [--trailer <line>]...`. `<file>` holds the release's changes as bullets, in the entry format's style, without a heading; the script adds `### Changes`, and refuses a file with a heading line. Each `--trailer` line (the session's `Co-Authored-By`, say) is added to the release commit. It runs with `set -euo pipefail`:
1. Refuses unless it runs on `main` with a clean working copy (`git status --porcelain` empty), and `<file>` exists and is not empty.
2. Finds the version: `0.1.N`, one past the highest tag of the form `v0.1.<digits>`, or `0.1.1` if there is none. Refuses if `v0.1.N` exists.
3. Refuses unless a record of a green build exists for `HEAD`'s tree, and says to run `scripts/verify.sh`.
   - Built (#45): then runs `mvn -B soliscode-performance:release-check` from the root, which fails unless `common-collection`'s latest full run of the performance gate on this machine counts for the code being released ("Performance", "The release check"); a failure stops the release before anything is built or written.
4. Builds and installs the release from clean, `mvn -B -Drevision=0.1.N -DskipTests -Djacoco.check.skip=true clean install`: the root POM and both modules. The record shows the tests green for this tree.
5. Writes the release's entry to `RELEASES.md`: the version and date, `HEAD`'s commit, the test count from the record, the install coordinates (`com.soliscode:<module>:0.1.N`, for `common-core` and `common-collection`), and `### Changes` followed by the contents of `<file>`. The entry takes the place of the `## Unreleased` section's contents (up to the next `## ` heading), and an empty `## Unreleased` stays above it, so the next tasks' changes go there. The line "No release has been made yet." is removed.
6. Commits `RELEASES.md` alone as `Release 0.1.N`, with the `--trailer` lines given, then tags that commit `v0.1.N`, annotated. Nothing is pushed. If writing or committing fails, `RELEASES.md` is restored from `HEAD`; if only the tag fails, the script prints the `git tag -a` command to run by hand.

## Git hooks

Built (#1). `scripts/install-git-hooks.sh` sets `core.hooksPath` to `scripts/git-hooks/`; run it once per clone. The scripts share `scripts/lib/records.sh`, which says where the records live and names a working copy's tree.
- **pre-commit:** refuses a commit that leaves a file under `pom.xml`, `.mvn/` or a module (`common-*/`) unstaged or untracked, since Maven builds the working copy and the build would vouch for something the commit lacks. It then compiles the main and test sources (`-DskipTests -Djacoco.skip=true test-compile`), which runs the enforcer, the licence gate, Checkstyle, ErrorProne and NullAway: of every module when the staged changes touch the root `pom.xml` or `.mvn/`, or when `HEAD`'s tree has no pre-commit record (the first commit after installing, an amended `--no-verify` commit); otherwise of the modules with staged changes, with the modules they need and those that need them (`-pl <list> -am -amd`). A commit with no staged change in a module, the root POM or `.mvn/`, on a `HEAD` with a record (a documentation-only commit, a release's `RELEASES.md`), runs no Maven. On success it records the staged tree in `$(git rev-parse --git-common-dir)/soliscode/pre-commit/`.
- **pre-push:** refuses a push to `main` of any commit whose tree has no pre-commit record here, such as one made with `--no-verify`. A commit with no files (the empty tree, such as `main`'s empty root commit) needs no record, since there is nothing to build. Pushes to other refs are not checked.

The hooks start Maven: don't commit while a background build is running.

## Site and reports

Inherited, not run here since #1: `mvn site` would produce the project reports, Javadoc (with the build-tools stylesheet), the Surefire, Checkstyle and JaCoCo reports and the source cross-reference. Each module has a `src/site/site.xml`, and `common-collection` has `src/site/markdown/user-guide.md`, both imported from soliscode-quant; the root has no `src/site`. Nothing in this repository publishes the site.

## What the build does not have

- No CI pipeline: the gates run locally.
- No deployment to a remote repository: releases are installed in `~/.m2` only.
- No module-name check in a plain `mvn verify`: `scripts/verify.sh` makes it (#44), and the `gates` skill runs that before every merge of a change to Java, a POM, `.mvn/` or `scripts/`. An enforcer `requireProperty` on `automatic.module.name` was considered and turned down: it would check the property, not the manifest.
