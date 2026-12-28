# Constitution

What soliscode-common is, what it is for, and the rules every change keeps. Read it, with [architecture.md](architecture.md), before writing code.

## 1. How to read

Each part of the system documents is marked:
- **Built**: the code does it today.
- **Partly built**: some of it exists; the text says which part.
- **Designed**: intended, not yet in the code. The issue that builds it is named.

An issue here is named `#N` (task T-N); an issue of another repository is named in full (`soliscode/soliscode-parent#2`). A rule or decision that no code builds names the task that recorded it.

When a document and the code disagree, the code says what exists. A change that finds a document wrong fixes the document in the same task, or says why not.

## 2. What the system is

Built (#1). Two Java libraries, built with Maven, under the root `com.soliscode:soliscode-common` (packaging `pom`), with `com.soliscode:soliscode-parent:1.1.0`, from Maven Central (0.1.19 until #61, 0.1.17 until #57, 0.1.14 until #54, 0.1.13 until #47, 0.1.12 until #46, 0.1.10 until #45, 0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32) as its parent:

| Module | Packages | What |
|--------|----------|------|
| `common-core` | `com.soliscode.common.core.*` | Small utilities the other SolisCode libraries use: argument checks (`Preconditions`), `Predicates`, a lazy `Initializer`, builders, mutable holders, `ObjectProxy` |
| `common-collection` | `com.soliscode.common.collection.*` | Collections that complement `java.util`: a sorted array list, series keyed by an ordered key (dates among them), an identity set, typed maps, and views (filtered, mapped, reversed, synchronized, locked, unmodifiable, null-refusing), with static operations on arrays, iterables, iterators, collections, lists and sets |

It is a library: there is no application, server or command line. Its users are soliscode-quant and the other SolisCode projects. It is part of the split of the quant libraries (the user's decisions of 2026-11-05, soliscode/soliscode-quant#6): the code is soliscode-quant's `quant-core` and `quant-collection` at commit `4b76c3a`, with the packages renamed from `com.soliscode.quant.core` and `com.soliscode.quant.collection`; its history stays in soliscode-quant. soliscode-quant moves to these libraries in soliscode/soliscode-quant#40.

The version is `${revision}`, `1.0-SNAPSHOT` on `main` (`0.1-SNAPSHOT` until #61); from 1.0.0, releases follow semantic versioning and are deployed to Maven Central by hand ([maven-central.md](../reference/maven-central.md)). Releases 0.1.1 to 0.1.7, installed into `~/.m2` only and never deployed, were made before, with `v0.1.2` to `v0.1.7` tagged. [RELEASES.md](../../../RELEASES.md) has the version scheme and each release.

Beside the two libraries, outside the Maven build, is their website, `site/` (#64, section 4.1).

## 3. Goals

Each goal has a "strong means" criterion: a test or a measurement that shows it met. Section 9 gives each criterion's state.

1. **Usable by any SolisCode library.**
   Strong means: `common-core`'s only compile-scope dependency is JSpecify (Apache Commons Lang 3 until #13); `common-collection`'s are `common-core` and JSpecify, at the parent's versions; no main source depends on soliscode-test or on any other SolisCode library; and a release is on Maven Central as `com.soliscode:common-core:<version>` and `com.soliscode:common-collection:<version>`, from 1.0.0 (#61; 0.1.1 to 0.1.7 were installed into `~/.m2` only); and each jar has a stable module name, `com.soliscode.common.core` and `com.soliscode.common.collection`, so that a modular dependent can `requires` it. The dependencies: Built (#1, #13). The releases: Built (#1, made by `release.sh`; 0.1.1 to 0.1.7, with `v0.1.2` to `v0.1.7` tagged); their deploy to Maven Central: Partly built (#61: `scripts/release/deploy.sh`; 1.0.0 is not released yet). The module names: Built (#44, checked by `scripts/verify.sh`).
2. **The same gates as every SolisCode library.**
   Strong means: every gate the parent gives (section 7) runs and passes in both modules, with no gate turned off or lowered, and no finding. Built (#1).

## 4. Scope

### 4.1 Built
The two modules of section 2, as imported from soliscode-quant at `4b76c3a`, renamed, with their tests on the released `com.soliscode:soliscode-test:0.1.1` (#1). 181 tests (22 in `common-core`, 159 in `common-collection`) pass; soliscode-quant ran 87 of them (22 and 65), and #1 renamed `CollectionOpsPreventNullsTestContract` to `CollectionOpsPreventNullsTest`, so that its 94 run.

Built by #1: the `com.soliscode` coordinates and packages; the shared parent; JSpecify nullness in every package (21, every one `@NullMarked`); ErrorProne and NullAway in both modules; Checkstyle, Javadoc, the coverage checks, the enforcer and the licence gate passing with no finding; `scripts/verify.sh`, `scripts/release/release.sh` and the git hooks, for two modules.

Built by #13: the `common-core` part of soliscode/soliscode-quant#30, Commons Lang replaced with the JDK, and `Initializer` no longer wrapping `Error`s.

Built by #44: each jar's stable module name, `com.soliscode.common.core` and `com.soliscode.common.collection` (architecture.md section 1), checked by `scripts/verify.sh`.

Built by #62: a `module-info.java` in each module, exporting only its API (the user's decision, soliscode/soliscode-quant#23), keeping #44's module names, before 1.0.0 (the user's decision, 2026-12-20), since after 1.0.0 it would be a break: every package is exported but the 8 view implementation packages under `collection.view` and `common-core`'s root package, which held no type (the user's decision on #62, 2026-12-21); public API is what the exported packages hold (java-conventions.md, "Public API"; architecture.md section 2.1).

Built by #64: the website, <https://soliscode.com/soliscode-common>, in `site/`: a landing page read from `README.md` and `RELEASES.md`, and the user guide read in place from `docs/user-guide/`, at build time; an Astro project of its own, soliscode-test's copied, outside the Maven build and its gates, deployed by hand to a Cloudflare Worker (build-and-test.md, "The website"). The API reference stays the Javadoc on GitHub Pages.

### 4.2 Designed
- The faults and unfinished parts soliscode-quant filed against `quant-collection` and `quant-core`: they move here, as tasks of this project, in soliscode/soliscode-quant#40. They are, in soliscode/soliscode-quant: #10 (8 methods of `SeriesTest` lack `@Test`, so they do not run), #12 (`ListOps` and `AbstractSortedList` binary searches), #13 (`IteratorOps`), #14 (`CollectionOps`), #15 (the filtered and null-refusing views, `Views`' return types), #16 (`DateSeries.subSeries`, `SegmentedArray`, `ArrayOps.fill`), #17 (the maps), #22 (`ArraySeries.get`), and the collection part of #25. Its #7 (`SegmentedList`) moves too, though the class was removed before the import (RELEASES.md).

### 4.3 Not goals
- A test library: that is soliscode-test. This project's tests use it; its main code never does.
- Financial or other domain logic. These libraries hold general-purpose utilities and collections only.
- A CI pipeline that builds or runs a gate: the gates run on the developer's machine (the user's decision, soliscode/soliscode-quant#6). A deploy to a remote repository was a non-goal before 1.0.0 too; from 1.0.0 every release is deployed to Maven Central, by hand, from the maintainer's Mac (#61, [maven-central.md](../reference/maven-central.md)). The published Javadoc (#51, #61) is no pipeline that builds: `scripts/publish-javadoc.sh` builds it locally and stores it as a zip on the release's GitHub release, and the Pages workflow only unpacks the stored versions into GitHub Pages (build-and-test.md, "Publishing the Javadoc"). The release pushes `main` and its tag. The website (#64) is deployed by hand too, from the maintainer's machine.

## 5. Constraints

- Java 25 and Maven 3.9 or later (Built, #1; the parent's enforcer refuses older).
- Dependencies come from Maven Central, the SolisCode artifacts too since #61 (until then, from `~/.m2`): the parent (`com.soliscode:soliscode-parent`, with `soliscode-build-tools`, and since #45 `soliscode-performance-api` and the performance gate's plugin) and `com.soliscode:soliscode-test`, each at a released version. Nothing depends on a path outside this repository or on another project's working copy. The website's npm dependencies (#64), in `site/package.json`, are not the libraries': none ships with them, and dependency-management.md lists them.
- `common-core` depends on no other module; `common-collection` depends on `common-core` ([architecture.md](architecture.md) section 2).

## 6. Rules every change keeps

- **Collection contracts kept.** Every collection keeps the contract of the `java.util` interface it implements, shown by soliscode-test's contract tests. Partly built: `MutableIntegerTest` runs `IntegerContract`; `CollectionOpsPreventNullsTest` runs `CollectionContract`, but against soliscode-test's own `CollectionTestUtils.preventNulls` wrapper, so it checks no class of this project; `SeriesContractTest` runs `SeriesContract` (#21), this project's contract for `Series`, which extends soliscode-test's `NavigableMapContract`, on `ParallelArraySeries`, `SegmentedArraySeries` and views of each (#19), and `ConcurrentSeriesContract` (#20), which adds soliscode-test's `ConcurrentNavigableMapContract` and `ThreadSafeConcurrentMapContract`, and, with #22, a contract for each method `ConcurrentSeries` declares and each promise it makes beyond `ConcurrentMap`, with a coverage test of its own, on `CopyOnWriteSeries`, `ReadWriteLockedSeries` and views of each, with `SpliteratorMethodContract` on their key sets, entry sets and values. With #8, `ListContract` runs on `FilteredListView` and `PreventNullsList`, `SetContract` on `FilteredSetView` and `CollectionContract` on `PreventNullsCollection`, each over an underlying collection holding elements the view hides. With #43, `ListContract` runs on `ReverseListView`. With #37, `IntObjectMapContractTest` runs `ConcurrentIntObjectMapContract` (with `IntObjectMapContract`, its own contract for `IntObjectMap`, and a coverage test of its own) on `ConcurrentIntObjectArrayMap` over four key ranges, and `ConcurrentIntObjectArrayMapJdkContractTest` runs soliscode-test's `ThreadSafeConcurrentMapContract` on it and `SpliteratorMethodContract` on its views. With #65, `MapContract` runs on `FilteredMapView` and `SequencedMapContract` on `FilteredSequencedMapView`, each over an underlying map holding entries the view hides by key and by value. The other collections are not run against a contract yet.
- **Invalid input refused.** A public method refuses invalid arguments with an exception that names the argument, and does not return a wrong answer. `Preconditions`' checks name it from 1.0.0 (#59; built after 0.1.7, and no 0.1.8 is released): `Preconditions.notNull(xArg, "x")` says `x must not be null`, and `notNegative(n, "n")` `n must be 0 or more: -1` (#59); its forms without a name, which do not, are removed before 1.0.0 (#63). `Objects.requireNonNull(x, "x")` names it too.
- **Nullness is stated.** Every main package is `@NullMarked`, and `@Nullable` (JSpecify, as a type annotation) marks what may be null (#1; from soliscode/soliscode-quant#5).
- **A finding is fixed, or suppressed on purpose.** Where the code does on purpose what an ErrorProne or NullAway check warns against, it gets one `@SuppressWarnings` per finding, on the smallest declaration, with a one-line reason; never a workaround that hides the finding (the user's decision, soliscode/soliscode-quant#5). A finding that points at a fault is fixed. [java-conventions.md](../reference/java-conventions.md) lists the suppressions in use, and the one exception to the rule, for NullAway's JSpecify mode, where the code states a fact the type cannot (the user's decision, #56).
- **Public API recorded.** Until `0.1.1`, public API may be broken by a task that calls for the break (the user's decision, soliscode/soliscode-quant#23); after it, a break is the user's decision. Either way, a change a user would notice goes under `## Unreleased` in `RELEASES.md`, a break marked as one.
- **Tests.** Every public behaviour has a test. A bug fix comes with a test that failed before it.

## 7. Gates

Gates fail the build like a compile error; "the tests pass" is no substitute. They come from soliscode-parent; `CLAUDE.md` lists them with the flags never to use, and [build-and-test.md](../reference/build-and-test.md) says how they run. In short, each Built (#1) and passing in both modules:
- **Checkstyle**, on main and test sources, with the parent's rules from soliscode-build-tools, test-method names included (soliscode/soliscode-parent#2), and, since 0.1.9 (#34), a method's cyclomatic complexity at most 15, NPath complexity at most 500 and length at most 200 lines, and, since 0.1.13 (#46), the copyright header in every file (`CopyrightHeader`).
- **Javadoc** with `doclint` all, failing on warnings.
- **ErrorProne and NullAway** at ERROR, on main sources, with JSpecify nullness.
- **JaCoCo line coverage**, one minimum per module: 0.70 for `common-core`, 0.80 for `common-collection`, since #58 (soliscode-quant's 0.60 and 0.05 until then); and, since 0.1.9 (#34), each method's missed complexity at most 3.
- **Architecture** (Built, #34): soliscode-parent 0.1.9's eight ArchUnit rules on each module's main classes, no package cycles among them.
- **Maven enforcer**.
- **Licences**: every dependency under an OSI-approved licence, and none at `system` scope (soliscode/soliscode-parent#3).

## 8. Anti-patterns

- A suppression with no reason, one that covers more than its finding, or a workaround that hides a finding instead.
- A skipped gate or a weakened rule to make a build pass.
- A test whose expected value is computed by the code under test.
- A collection that breaks the contract of the `java.util` interface it implements.
- A public mutable field, or a getter that returns a mutable internal array or collection where it is not documented as a view.
- A main source that depends on soliscode-test, or a dependency on soliscode-quant.
- A to-do list in a document: work is tracked as GitHub issues (`CLAUDE.md`; GitLab issues until #61, migrated at their numbers).
- Describing what is designed as if it were built.

## 9. Success criteria

| Criterion | State |
|-----------|-------|
| Every test passes, as many as in soliscode-quant | Yes: 6986 on 2026-11-25 (build-and-test.md, "Tests"), the 87 soliscode-quant ran among them but those of the series #19 replaced, `InitializerTest`'s 2 replaced by 8; `CLAUDE.md`, "Build and test", says what each task added or removed |
| Goal 1: only JSpecify and `common-core` at compile scope; no main source depends on soliscode-test | Yes (#1, #13) |
| Goal 1: a release on Maven Central | Yes: 1.0.0, 2026-12-27, deployed by `scripts/release/deploy.sh` (#61); 0.1.1 to 0.1.7 were only installed into `~/.m2`, with `v0.1.2` to `v0.1.7` tagged (RELEASES.md) |
| Goal 1: each jar has a stable module name | Yes (#44): `scripts/verify.sh` refuses to record a build whose jars lack `com.soliscode.common.core` and `com.soliscode.common.collection`; built (#62), as explicit modules |
| Goal 2: every gate in section 7 passes in both modules | Yes (#1) |
| Section 6: every collection shown to keep its contract by soliscode-test's contract tests | Partly: the series are (#19), against `SeriesContract` (#21), and the concurrent series against `ConcurrentSeriesContract` (#20); the filtered list and set views and the null-preventing collection and list against soliscode-test's contracts (#8); `ConcurrentIntObjectArrayMap` against `ConcurrentIntObjectMapContract`, this project's contract for `IntObjectMap` and `ConcurrentIntObjectMap`, and soliscode-test's `ThreadSafeConcurrentMapContract` (#37); the filtered map views against `MapContract` and `SequencedMapContract` (#65); the other collections are not run against a contract |
