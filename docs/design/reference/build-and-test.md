# Build and test

How to build and test, what each gate is here, and what the build does not have yet. All commands run from the repository root. Each part is marked **Built**, **Partly built** or **Designed**, with the task that builds it.

The gates, their switches and the flags never to use are soliscode-parent's, and every child inherits them: [soliscode-parent's build-and-test.md](https://gitlab.com/soliscode/soliscode-parent/-/blob/main/docs/design/reference/build-and-test.md) defines them, and "What a child adds" there says what a child must add. This document says what this project adds and how the gates stand here. Related: [java-conventions.md](java-conventions.md), [dependency-management.md](dependency-management.md).

## Prerequisites

- Maven 3.9 or later.
- Built (#1): JDK 25 on the `PATH`, with no toolchains entry. No preview feature is used. The enforcer refuses an older JDK or Maven.
- In `~/.m2`: `com.soliscode:soliscode-parent:0.1.10` with `soliscode-build-tools:0.1.10` and `soliscode-architecture:0.1.10`, and `com.soliscode:soliscode-test:0.1.5` (parent, build-tools and soliscode-architecture 0.1.9 until #42; parent and build-tools 0.1.8 and soliscode-test 0.1.4 until #34; parent and build-tools 0.1.3, soliscode-test 0.1.2, until #32; and soliscode-test 0.1.3 until #29). None is on Maven Central; a release of each, made in its own clone, installs it. The root POM names the parent with an empty `<relativePath/>`, so Maven never looks for it in a sibling directory.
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

Every gate is inherited from soliscode-parent 0.1.10 (0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32). This project configures none of them itself, and each passes in both modules with no finding (#1, on 0.1.8 #32, on 0.1.9 #34, and on 0.1.10 #42). 0.1.10 changes no gate: it adds the management of JMH and the `soliscode-benchmark` execution ("Benchmarks"). 0.1.9 adds the architecture gate, three Checkstyle limits and a second coverage rule; on moving to it (#34) they found two tangles of packages in `common-collection`, four cycles between pairs of packages (architecture.md section 3.1 says how they were broken), three test methods over the Checkstyle limits, split, and 13 main methods over the coverage rule, now tested. Since 0.1.4 the parent's gate guard (enforcer executions at `validate`) fails the build if a child sets a gate plugin's version, dependencies or deciding settings, a property that narrows a gate, Surefire's `forkCount` 0 or an `argLine` without `@{argLine}`, or (since 0.1.6) a setting the parent fixes given twice in a gate's execution; this project's POMs set none of them. Since 0.1.5 the Javadoc gate leaves out `jmh_generated` packages, and since 0.1.6 the coverage gate leaves out `generated`, `artiogen` and `jmh_generated` packages; this project has none.

| Gate | Phase | State here |
|------|-------|------------|
| Maven enforcer: Java 25, Maven 3.9, dependency convergence, no class twice on a module's class path, no `system`-scope dependency, `jacoco.minimum.coverage` set in each module with main code | `validate` | Built (#1). Passes. `scripts/verify.sh` also refuses a class in both modules' jars, which the enforcer cannot see |
| Licences: every dependency, in any scope, transitive ones included, names an OSI-approved licence (the MojoHaus License Maven Plugin, `add-third-party`, the `license-main` and `license-test` profiles; it writes `target/generated-sources/license/THIRD-PARTY.txt` in each module) | `validate` | Built (#1; the gate is soliscode/soliscode-parent#3). Passes: 13 dependencies in `common-core`, 14 in `common-collection` (`common-core` the extra one), each EPL-2.0 (JUnit's six) or Apache-2.0 |
| Checkstyle, the parent's rules (`soliscode/checkstyle.xml` from soliscode-build-tools), main and test sources, the `checkstyle-main` and `checkstyle-test` profiles; since 0.1.9 `CyclomaticComplexity` at most 15, `NPathComplexity` at most 500 and `MethodLength` at most 200 lines, which nothing suppresses | `validate` | Built (#1; the limits #34). Passes. The rule for test-method names, `[TestMethodName]`, is soliscode/soliscode-parent#2's (java-conventions.md, "Test method names") |
| ErrorProne 2.52.0 and NullAway 0.14.3, at ERROR, `failOnWarning`, main sources, activated in each module by its empty `.errorprone` file | `compile` | Built (#1). Passes, with the suppressions java-conventions.md lists |
| Javadoc, `doclint` all, `failOnWarnings`, main sources, classic and Markdown `///` comments, the custom tags `apiNote`, `implSpec`, `implNote` and `complexity` | `verify` | Built (#1). Passes |
| JaCoCo `check`: line coverage of each module at least its `jacoco.minimum.coverage`, and, since 0.1.9, each method's missed complexity (`COMPLEXITY`, `MISSEDCOUNT`) at most 3 | `verify` | Built (#1; the method rule #34). Passes ("Coverage" below) |
| Architecture: soliscode-parent 0.1.9's eight ArchUnit rules (`soliscode-architecture`) on each module's main classes: no package cycles (each package a slice, read from the class files), no `System.out`, `System.err` or `java.lang.IO`, no `java.util.logging`, no `Throwable`, `Exception` or `RuntimeException` constructed, no field injection, no Joda-Time, no `internal` package used from outside its tree, no test framework in main code. Surefire's own execution, `soliscode-architecture`, after the tests; `-DskipTests` skips it, and `-Dtest` filters only this project's tests | `prepare-package` | Built (#34). Passes. Its 8 tests a module are counted with the others ("Tests") |
| OWASP dependency-check, key from `NVD_API_KEY` | on request, `-P dependency-check` | Inherited, advisory. Not run here yet |

A change is done only with zero findings from every gate. The flags never to use, and what to do when a gate fires on code you did not touch, are in the parent's document ("Flags never to use") and in `CLAUDE.md`; the same list holds here, with no addition. Deactivating the Checkstyle profiles (`-P '!checkstyle-main,!checkstyle-test'`) is on it, so it needs the user's approval in the current session.

## What this project adds

Built (#1). The seven things the parent's "What a child adds" asks for, and what a multi-module child adds:
1. The parent, `com.soliscode:soliscode-parent:0.1.10` (0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32), with `<relativePath/>`, in the root POM; each module's parent is the root, `com.soliscode:soliscode-common`.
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

It adds no Surefire, JaCoCo or Checkstyle configuration, and no plugin of its own.

## Tests

Built (#1, and each task `CLAUDE.md`, "Build and test", names). 6571 tests on 2026-11-18, and every one passes: 36 in `common-core`, 6535 in `common-collection`, the architecture gate's 8 in each included (#34). soliscode-quant's `quant-core` and `quant-collection` ran 87 of them (22 and 65); `CLAUDE.md`, "Build and test", says what each task since has added or removed, and is the count to keep up to date. `SeriesBenchmark` runs only with `-Dseries.benchmark=true`, and is not counted otherwise. 4 of `common-core`'s are soliscode-test's `IntegerContract`, run by `MutableIntegerTest`. Of `common-collection`'s, most are soliscode-test's contracts and this project's own: `SeriesContractTest`'s, on the series and the concurrent series and their views (#19, #20, #21, #22, #32); `ListContract`, `SetContract` and `CollectionContract` on the filtered and null-preventing views (#8), and `SetContract` on `IdentitySet` (#35); `CollectionContract`'s 96, run by `CollectionOpsPreventNullsTest` against soliscode-test's `CollectionTestUtils.preventNulls`; and the 23 of `SpliteratorMethodContract`, `IteratorMethodContract` and `ForEachMethodContract`, run by `LockedIterableViewContractTest` (#2). The rest are the test sources' own methods, with the parameterised ones (`ListCursorTest`'s, `MappedListCursorTest`'s, `SortedArrayListTest`'s, `SortedArrayListNullTest`'s, `ListOpsTest`'s and others) counted once per case.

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

Built (#42), on soliscode-parent 0.1.10's support for JMH benchmarks in a child's test sources (soliscode-parent's build-and-test.md, "Benchmarks in a child"). `common-collection` declares `org.openjdk.jmh:jmh-core` at `test` scope and names JMH's annotation processor, `jmh-generator-annprocess`, on `default-testCompile`'s `annotationProcessorPaths`, both at the parent's `jmh.version` (1.37). Its one JMH benchmark is `ConcurrentIntObjectArrayMapBenchmark`, in `com.soliscode.common.collection.map`'s test sources ([int-object-map.md](../system/int-object-map.md) section 6, which records the results):

```bash
mvn -B -Djacoco.check.skip=true -DskipTests install       # the install gate: common-core installed, the benchmark compiled
mvn -B -pl common-collection test-compile exec:exec@soliscode-benchmark \
    -Djmh.args='-foe true -prof gc ConcurrentIntObjectArrayMapBenchmark'
```

- **No gate runs it.** It is a JMH `@Benchmark` class, not a JUnit test: Surefire hands JUnit the classes JMH generates (`*_jmhTest`, in `jmh_generated` packages), and JUnit finds no test in them, so the test count does not change. The `soliscode-benchmark` execution of `exec-maven-plugin` runs only on its own command.
- **No coverage agent.** The execution runs `org.openjdk.jmh.Main` in a JVM of its own on the module's test class path, with no `argLine`, so neither it nor JMH's forks have JaCoCo's agent: JMH prints `# VM options: <none>`.
- **Its settings** are the class's annotations (3 forks, 5 warm-up and 5 measurement iterations of 1 s, average time in ns). `-foe true` makes a case that throws fail the run; `-prof gc` adds each case's allocation per operation. `jmh.args` is JMH's own command line: a regular expression after the options picks the cases (`ConcurrentIntObjectArrayMapBenchmark.mapGet`), and `-f 1 -wi 1 -i 1` makes a quick run, not one to record.
- **`-pl common-collection`, after the install.** Without `-pl` the execution runs in `common-core` and the root too, where JMH is not on the class path, and fails; with `-pl`, `common-collection` resolves `common-core` from the local repository, hence the install first.
- **On a quiet machine.** Nothing else should run meanwhile, a Maven build least of all.

`SeriesBenchmark` and `ConcurrentSeriesBenchmark` are older and of another kind: JUnit test classes that time their own loops and run only with `-Dseries.benchmark=true` ([series.md](../system/series.md), [concurrent-series.md](../system/concurrent-series.md)).

## Releases

The version scheme and the release history are in [RELEASES.md](../../../RELEASES.md). The version is `${revision}`, `0.1-SNAPSHOT` on `main`; releases are `0.1.N`, installed in the local Maven repository only, and the parent's flatten plugin writes each installed POM (the root's and the modules') with the version resolved. Releases 0.1.1 to 0.1.4 have been made, with `v0.1.2` to `v0.1.4` tagged.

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
- No benchmark in a gate: the JMH benchmark ("Benchmarks") and the JUnit `SeriesBenchmark` and `ConcurrentSeriesBenchmark` run only on their own commands, and no gate compares their results with a baseline.
- No module-name check in a plain `mvn verify`: `scripts/verify.sh` makes it (#44), and the `gates` skill runs that before every merge of a change to Java, a POM, `.mvn/` or `scripts/`. An enforcer `requireProperty` on `automatic.module.name` was considered and turned down: it would check the property, not the manifest.
