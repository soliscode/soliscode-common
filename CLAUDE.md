# CLAUDE.md

soliscode-common: two Java libraries used by the other SolisCode libraries, `com.soliscode:common-core` (preconditions, predicates, lazy initialisation, builders, mutable holders, proxies) and `com.soliscode:common-collection` (sorted array lists, series, identity sets, typed and bidirectional maps, multimaps, views), under the root `com.soliscode:soliscode-common`. They came from soliscode-quant's `quant-core` and `quant-collection` at its commit `4b76c3a`, in the split of the quant libraries (soliscode/soliscode-quant#6), so that soliscode-quant and other projects can use them; their history stays in soliscode-quant. The tests use `com.soliscode:soliscode-test`. The build is on the shared parent `com.soliscode:soliscode-parent`, and the project is developed with Claude Code, with Codex reviewing; [`AGENTS.md`](AGENTS.md) points Codex at this file.

Built (#1): the two modules and their packages, the parent and its gates, this file's structure, the scripts and git hooks, and the design docs; since #45 the skills, reviewers and hooks are the soliscode plugin's. **Don't describe a gate or anything else as existing without checking the code**: each document marks its parts Built, Partly built or Designed, and this file does the same.

## Where things are

| Path | What |
|------|------|
| [`README.md`](README.md), [`CONTRIBUTING.md`](CONTRIBUTING.md), [`docs/README.md`](docs/README.md) | The landing page, for someone deciding whether to use the libraries; the entry point into the developer guide; the documentation's home (#50), from the same templates as the guides. The README's code examples are compiled and run against the newest release, and its version moves with each release |
| [`NOTICE`](NOTICE), [`CLA.md`](CLA.md), [`CLA-SIGNATURES.md`](CLA-SIGNATURES.md) | The copyright notice, the SolisCode Individual CLA and its signatures, from soliscode-parent's at `v0.1.14` (#50). With `CLA-SIGNATURES.md` on `main`, `soliscode:commit-and-merge` runs the plugin's CLA check before each squash |
| [`docs/design/system/constitution.md`](docs/design/system/constitution.md) | What the project is, its goals, scope, quality requirements, gates and anti-patterns. **Read before writing code**, with `architecture.md`. |
| [`docs/design/system/architecture.md`](docs/design/system/architecture.md) | The modules, what each may depend on, the packages, threading, nullness |
| [`docs/design/reference/`](docs/design/reference/) | `java-conventions.md` (public API, naming, `final`, nullness, suppressions, Javadoc, imports, tests), `build-and-test.md` (commands, the gates, coverage, releases, the git hooks), `dependency-management.md` |
| [`docs/user-guide/`](docs/user-guide/README.md) | The user guide (#48), from soliscode-parent's documentation templates at the revision in `docs/.doc-templates-version`: installation, the first-steps tutorial, how-to guides, concepts, the API and error references, troubleshooting, upgrading, the glossary. A change a user sees updates its page, and `upgrading.md` when the user must act; its code examples are compiled, not read, to check them |
| [`docs/developer-guide/`](docs/developer-guide/README.md) | The developer guide (#49), from the same templates: setting up, building and running the tests, the architecture map and code layout, the contribution workflow, the coding, commit, testing and documentation standards, the release process, triage and security. It links into `docs/design/`, this file and the parent's guide at its tag rather than repeating them; a change to how the libraries are built, tested or released updates its page |
| [`RELEASES.md`](RELEASES.md) | The version scheme, and each release's entry; `## Unreleased` collects what tasks change for users |
| `common-core/`, `common-collection/` | The two modules; their code is under `src/main/java/com/soliscode/common/core/` and `.../common/collection/`, their tests under `src/test/java/` |

When the docs and the code disagree, the code says what exists; fix the doc in the task that finds it, or say why not.

## Claude Code setup

The task workflow, the reviewers and the shared rules come from the soliscode plugin (pinned in `.claude/settings.json`), whose session hook adds the rules, and the path and GitLab values of `.claude/soliscode-project.md`, to the context. If no `soliscode:` skill is available, or the shared rules are not in the context, stop and tell the user to install the plugin before doing anything else.

Built (#45; it had its own copies of the skills, reviewers and hooks until then):
- **The plugin**, `soliscode@soliscode-0.1.17` (0.1.14 until #54, 0.1.13 until #47, 0.1.12 until #46), pinned to the parent's release: the marketplace `soliscode-0.1.17` (`https://gitlab.com/soliscode/soliscode-parent.git`, `ref` `v0.1.17`) in `.claude/settings.json`. It gives the skills `soliscode:proceed` (a task from start to ready-to-merge), `soliscode:commit-and-merge`, `soliscode:gitlab-task` (the task workflow in full), `soliscode:codex-review` and, since 0.1.14 (#47), `soliscode:docs` (the README, CONTRIBUTING, user and developer guides from the parent's documentation templates, and the set-up to publish the Javadoc to GitLab Pages; #48 to #51), the reviewers `soliscode:design-reviewer` and `soliscode:code-reviewer`, the shared rules (`rules.md`: tasks, branches, reviews, context, commits, the Maven settings file) and the hooks: the refusing ones (an edit under `target/`, `generated-sources/` or to `.flattened-pom.xml`; a shell command that names both `.m2` and `settings`, prints the effective settings, or refers to the `.m2` directory outside `repository/`: rephrase a command it refuses for another reason, or use the Edit tool), the approval hook, which asks before most of what the approval list below names (its properties, the gates' profiles, the JVM-options variables, and the baselines; not a `@SuppressWarnings`, a `@Tolerance` or a POM setting, which the list still covers), and the session hook, which checks the pin.
- **Moving the pin.** The parent's release is in five places, changed in one commit: the `<parent>` in `pom.xml`, the marketplace's name, its `ref` and the enabled plugin in `.claude/settings.json`, and the marketplace path in `AGENTS.md`. Then each person runs, once, from the root, and restarts Claude Code: `claude plugin marketplace add https://gitlab.com/soliscode/soliscode-parent.git#v0.1.N` and `claude plugin install soliscode@soliscode-0.1.N --scope project`.
- **This project's own**, in `.claude/`: the skills `gates` and `release` (only on the user's `/release`, or where a task's acceptance list asks for a release), and `soliscode-project.md` (the GitLab project, `soliscode/soliscode-common`, ID `88563715`; the labels; the decisions that are the user's; the design to read; how a change is implemented; the review focus).
- **Settings:** `.claude/settings.json` holds the schema, the plugin's marketplace and enablement, and `deny` rules on the Maven settings file. Personal allows go in `.claude/settings.local.json`. It is git-ignored, with `.claude/scheduled_tasks.lock`, `.claude/worktrees/` and `.mcp.json`.

## Build and test

All commands run from the repository root. Detail and pitfalls are in [`build-and-test.md`](docs/design/reference/build-and-test.md); the `gates` skill says which to run. **Never run two Maven builds at once**: they share `target/` and `~/.m2`.

Built (#1): Java 25, from the JDK on the `PATH`; Maven 3.9 or later. The enforcer refuses anything older. The parent, `com.soliscode:soliscode-parent:0.1.17` (0.1.14 until #54, 0.1.13 until #47, 0.1.12 until #46, 0.1.10 until #45, 0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32), and `com.soliscode:soliscode-test:0.1.6` (0.1.5 until #45, 0.1.4 until #34, 0.1.2 until #32, 0.1.3 until #29) come from `~/.m2`.

```bash
mvn -B -Djacoco.check.skip=true -DskipTests install   # the install gate: enforcer, licences, Checkstyle, compile with ErrorProne and NullAway, Javadoc
scripts/verify.sh                                     # the full verify from clean (every test, the coverage checks, the jars' module names), recorded for release.sh
mvn -B verify                                         # the same build, unrecorded
mvn -B -pl <module> -am install                       # one module and the modules it needs, with tests
mvn -B -pl <module> -Dtest='Class#method' test        # one test (common-collection needs common-core installed)
scripts/install-git-hooks.sh                          # once per clone: the pre-commit and pre-push hooks
```

Every test passes: 6744 (53 in `common-core`, 6691 in `common-collection`). soliscode-quant at `4b76c3a` ran 87 (22 and 65); 94 more are `CollectionOpsPreventNullsTest`, which did not run there (its name ended in `TestContract`), 35 are #2's `LockedIterableViewTest` and `LockedIterableViewContractTest`, #13's `InitializerTest` has 8 where it had 2, #14 added 21 (`SortedArrayListTest`'s 17 parameterised cases and 3 tests, and `SeriesTest.outOfOrderKeysAreSorted`), #5 added 20 (`ListOpsTest`'s 11 parameterised cases and 3 tests, and `SortedArrayListSearchTest`'s 6), #15 added 9 to `SortedArrayListSearchTest`, #25 added 12 (`ReverseSortedListViewTest`'s 11 and one in `SortedArrayListSearchTest`), #18 added 11 (`SeriesKeyRangeViewTest`), #23 added 20 (`SortedArrayListNullTest`'s 16 parameterised cases and 4 tests), and #19 removed the old series' 24 tests (`SeriesTest`, `SeriesKeyRangeViewTest`, one in `StaticAnalysisFixesTest`) and added 693 (`SeriesContractTest`'s 606 contract tests, and `SeriesOperationsTest`, `SeriesDifferentialTest` and `SegmentedArrayStorageTest`), and #21 added 714 (`SeriesContractTest` runs `SeriesContract`'s 164 tests on 8 series and views, 1312 where `NavigableMapContract`'s 101 ran on 6, and `SeriesContractCoverageTest`'s 5 and `SeriesContractDependencyTest`'s 3), and #20 added 2458 (`SeriesContractTest`'s 2362 on the concurrent series and their views, 281 on each of 8, and `SpliteratorMethodContract`'s 19 on each of 6 sets; 48 in `SeriesOperationsTest` and 2 in `SeriesDifferentialTest` on the concurrent series; `ConcurrentSeriesTest`'s 26 and `ConcurrentSeriesStressTest`'s 20), and #22 added 737 (`SeriesContractTest`'s 752 on the concurrent series and their views, 94 on each of 8, from the `ConcurrentSeries` contracts, and `ConcurrentSeriesContractCoverageTest`'s 5, less `ConcurrentSeriesStressTest`'s 20, removed), #27 added 13 (`SortedArrayListSubListTest`), #24 added 2 (`SortedListProxyTest`), #6 added 6 (`IteratorOpsTest`), #7 added 13 (`CollectionOpsTest`'s 10 and `CollectionProxyTest`'s 3), and #8 added 510 (the `ListContract` runs on `FilteredListView` and `PreventNullsList`, 137 each, `SetContract` on `FilteredSetView`, 97, `CollectionContract` on `PreventNullsCollection`, 94, and `FilteredListIteratorViewTest`'s 14, `FilteredListViewTest`'s 15, `FilteredIteratorViewTest`'s 8, `PreventNullsIteratorTest`'s 4 and `ViewsFilteredTest`'s 4), and #9 added 29 (`SegmentedArrayTest`'s 16, `ArrayOpsTest`'s 12, and `SeriesOperationsTest.dateSubSeriesByPeriod`), and #32 added 81, soliscode-test 0.1.3's new contract tests (of `addAll` with present elements, of `forEachRemaining` relaying its action's exception, and of the concurrent series' weakly consistent iterators): 70 in `SeriesContractTest` (64 weak-consistency tests, 8 iterators on each of the 8 concurrent series and views, and 6 of `forEachRemaining` on their spliterator sets), 2 in each `ListContract`, `SetContract` and `CollectionContract` run and in `CollectionOpsPreventNullsTest`, and 1 in `LockedIterableViewContractTest`, and #10 added 25 (`TypedTreeMapTest`'s 11, `TypedMapEqualityTest`'s 8, `MultiMapTest`'s 4 and `BidirectionalMapTest`'s 2), and #16 added 3 to `EqualsHashCodeTest`, and #12 added 28 (`MappedListCursorTest`'s 16, 12 of them parameterised cases, and `ListCursorTest`'s 12, 8 of them parameterised cases), and #30 added 5 (`FilteredSetViewTest`), and #33 added 117 (`MappedCollectionViewContractTest`'s 96, `CollectionContract` on `Views.mappedCollection`, `FilteredCollectionViewTest`'s 8, `MappedCollectionViewTest`'s 5, `FilteredMapViewValuesTest`'s 5 and `TypedMapClassViewsTest`'s 3), and #34 added 35 (soliscode-parent 0.1.9's architecture gate, `SolisCodeArchitectureTest`'s 8 rules in each module, and 19 for its method coverage rule: `TypedMapDefaultsTest`'s 3, `TypedKeyTest`'s 2, `ReverseListViewTest`'s 2, `FilteredSequencedMapViewTest`'s 2, 5 parameterised cases of `SeriesOperationsTest.entrySetContains`, and one each in `IteratorOpsTest`, `CollectionOpsTest`, `ListOpsTest`, `ViewsFilteredTest` and `BidirectionalMapTest`), and #35 added 108 (`IdentitySetContractTest`'s 99, `SetContract` on `IdentitySet`, `IdentitySetTest`'s 8 and one in `CollectionOpsTest`), and #37 added 703 (`IntObjectMapContractTest`'s 462, `ConcurrentIntObjectMapContract`'s 83 on 4 ranges of `ConcurrentIntObjectArrayMap` and on a map on the interfaces' defaults, and `IntObjectMapContract`'s 47 on a single-threaded one, `ConcurrentIntObjectArrayMapJdkContractTest`'s 218, `ThreadSafeConcurrentMapContract`'s 158 and `SpliteratorMethodContract`'s 20 on each of 3 views, `ConcurrentIntObjectArrayMapTest`'s 15, `IntObjectMapContractCoverageTest`'s 5 and `IntObjectMapContractDependencyTest`'s 3), and #36 added 7 (`SynchronizedSortedListViewTest`), and #43 added 149 (`ReverseListViewContractTest`'s 139, `ListContract` on `ReverseListView`, `UnmodifiableSortedListViewTest`'s 7 and 3 in `ReverseListViewTest`), and #52 added 17 (`PredicatesTest`'s 16 parameterised cases and 1 test). A failure is the branch's to fix or report. A full verify takes 30 to 35 seconds (2026-11-15, 18 cores; build-and-test.md has the detail).

The git hooks (`scripts/git-hooks/`) compile the modules a commit changes, with the modules they need and those that need them (all of them for a change to the root `pom.xml` or `.mvn/`), and refuse a push to `main` of a commit that skipped them (`--no-verify`). They start Maven, so don't commit while a background build runs.

Measure performance with `-Djacoco.skip=true`: the coverage agent slows the tests.

Built (#51): the Javadoc is published to GitLab Pages, `https://soliscode.gitlab.io/soliscode-common/` (each release at `/<version>/`, the newest at `/latest/`, members only while the project is private), by `scripts/publish-javadoc.sh 0.1.N` and the one pipeline, `.gitlab-ci.yml`, both unchanged copies of soliscode-parent 0.1.17's (0.1.14's until #54; the `soliscode:docs` skill). The script builds `mvn -B -Drevision=0.1.N -DskipTests -Dmaven.test.skip.exec=true package site`, without the tests, which the release ran (since parent 0.1.15), in a worktree of the tag, stores the Javadoc in the package registry and starts the pipeline, whose one job runs on a project runner on the publisher's Mac; CI builds nothing. The `release` skill runs it after it pushes `main` and the tag; the first version published is 0.1.6, as the earlier tags' site cannot be built. `scripts/publish-javadoc.sh --check 0.1.N` changes nothing. Detail: build-and-test.md, "Publishing the Javadoc". `mvn -B site` builds the same Javadoc into `target/site/en/apidocs/`.

## Static-analysis gates

The parent's gates are **gates, not advisories**: a finding fails the task like a compile error, and "the tests pass" is no substitute.

| Gate | State |
|------|-------|
| Checkstyle (the parent's `soliscode/checkstyle.xml`, severity error, main and test sources, at `validate`; since 0.1.9 a method's cyclomatic complexity at most 15, its NPath complexity at most 500 and its length at most 200 lines; since 0.1.13 the copyright header, `[CopyrightHeader]`) | Built, #1; the limits #34; the header #46 |
| Javadoc (`doclint` all, `failOnWarnings`, classic and Markdown `///` comments, main sources, at `verify`) | Built, #1 |
| ErrorProne and NullAway (`error-prone` profile, each module's `.errorprone`, main sources, at `compile`; NullAway at ERROR, ErrorProne's warnings fatal through `failOnWarning`), JSpecify `@NullMarked` packages | Built, #1 |
| JaCoCo `check` (line coverage, at `verify`; `jacoco.minimum.coverage` 0.60 in `common-core`, 0.05 in `common-collection`, as in soliscode-quant; since 0.1.9 also each method's missed complexity at most 3, #34), Maven enforcer (Java 25, Maven 3.9, dependency convergence, no duplicate classes, no `system` scope, at `validate`) | Built, #1 |
| Licences (every dependency, in any scope, under an OSI-approved licence; the `license-main` and `license-test` profiles, at `validate`) | Built, #1 |
| Performance (soliscode-parent 0.1.11's gate, turned on by `common-collection/.performance`: its JMH benchmarks `SeriesBenchmark`, `ConcurrentSeriesBenchmark` and `ConcurrentIntObjectArrayMapBenchmark` against their `@Factor`s, `@AllocationBound`s and the committed baseline under `common-collection/src/performance/baselines/`; not part of `verify`, but `mvn -B -pl common-collection -am soliscode-performance:run` on a quiet machine, about 10 minutes, on a committed branch: no merge needs a run (since parent 0.1.13, #46; while working on a change to performance, a filtered run with `-Dsoliscode.performance.include` shows its effect), and the full run is made at a release, on `main`, when `release-check` in `release.sh` names `common-collection`, which since 0.1.13 is after a change under `src/main/`; build-and-test.md, "When it runs") | Built, #45 (build-and-test.md, "Performance") |
| Architecture (soliscode-parent 0.1.9's eight ArchUnit rules on each module's main classes, among them no package cycles and no `Throwable`, `Exception` or `RuntimeException` constructed; Surefire's `soliscode-architecture` execution, at `prepare-package`, so `mvn test` does not run it) | Built, #34 |

As each is built, the task that builds it marks it Built in every place that names its issue as Designed or Partly built: `grep -rn '#<N>' CLAUDE.md AGENTS.md RELEASES.md docs .claude` lists them. Before calling Java work done, run every gate that is built and confirm zero new findings. ErrorProne findings print with an `errorprone.info` link: count them with `grep -c 'errorprone.info' <log>`.

Never use the following without the user's approval in the current session (approval on another task doesn't carry over):
- `-Dcheckstyle.skip=true`, `-Dmaven.javadoc.skip=true`, `-Denforcer.skip=true`
- `-P '!error-prone'`, `-P '!checkstyle-main'`, `-P '!checkstyle-test'`, `-P '!license-main'`, `-P '!license-test'` or `-P '!coverage'`, or an ErrorProne option that turns a check off or demotes it (`-XepAllErrorsAsWarnings`, `-Xep:<Check>:WARN|OFF`).
- `-DskipTests` or `-Djacoco.skip=true` in a full verify (they leave the coverage check nothing to check); `-DskipTests` is fine in the install gate
- `-Dmaven.test.skip=true`, and `-Dmaven.test.failure.ignore=true` in a gate
- `-Dmaven.test.skip.exec=true` in a full verify (since parent 0.1.15, #54; `scripts/publish-javadoc.sh` uses it to build the site)
- `-Djacoco.haltOnFailure=false`, Surefire's `-DforkCount=0`, a command-line `-DargLine`, the enforcer's `-Denforcer.rules`
- a `-D` in `MAVEN_OPTS`, `JAVA_TOOL_OPTIONS`, `_JAVA_OPTIONS` or `JDK_JAVA_OPTIONS` (verify.sh and release.sh refuse one)
- a property, `-D` or plugin configuration that narrows a gate (Checkstyle's `includes`, `excludes`, `suppressionsLocation`, `violationIgnore`; the enforcer's `rulesToSkip`; Javadoc's `excludePackageNames` (the plugin's; the parent's `soliscode.javadoc.site.excludePackageNames` and `soliscode.javadoc.site.skippedModules`, which only the site's reports read, are this project's to set, since parent 0.1.17, #54); the licence plugin's `includedTypes`, `missingLicensesFileArtifact`, or a licence list or exception of this project's own), a plugin of this project's own that writes under `target/license/`, a module's `.errorprone` removed, and a `system`-scope dependency
- changing a performance baseline under `src/performance/baselines/` by any means: the `baseline` goal (`record`, `update`, `accept`, `remove`), an edit, `git rm`, `git checkout`; and `-P '!performance'`
- a `@Tolerance` on a benchmark above the gate's default (10% on a time), per case, with its numbers (#45)
- a `@SuppressWarnings` for a check, except as `java-conventions.md` ("Suppressions") allows: code that does on purpose what the check warns against, one finding, the smallest declaration, a one-line reason. A workaround that hides a finding instead is not allowed.

If a gate fires on code you didn't touch, pre-existing or not: stop and tell the user the gate, file and count, and offer:
- (a) fix in line;
- (b) a filed clean-up task, the default recommendation;
- (c) a narrow time-boxed suppression, which must come with a filed task to remove it.

## Java tooling

The `LSP` tool, if a Java language server is installed, is reliable for one file: use `documentSymbol` to skim a file's structure, and `hover` and `goToDefinition`. Its cross-file answers (`findReferences`, `workspaceSymbol`, `incomingCalls`) are a lower bound, because a language server that has not imported the Maven build finds only what it has happened to open.

**Before renaming or removing a non-private symbol, find its uses with a text search across `common-*/src`, main and test** (`grep -rn '<Name>' common-*/src`), and use `findReferences` only to add to them. Compile with Maven to find what broke. A public symbol may also be used by soliscode-quant and other projects: renaming or removing one is a break recorded in `RELEASES.md`.

## Modules

Two modules; the dependency graph and the packages are in `architecture.md`.

| Module | What | Depends on |
|--------|------|------------|
| `common-core` | `Preconditions`, `Predicates`, `Initializer`; builders; mutable holders; `ObjectProxy`. Module `com.soliscode.common.core` (#44) | nothing in the project (JSpecify) |
| `common-collection` | Sorted array lists, series, identity sets, typed and bidirectional maps, multimaps, views. Module `com.soliscode.common.collection` (#44) | `common-core` (and JSpecify) |

Both test with `com.soliscode:soliscode-test:0.1.6` (0.1.1 until #20, 0.1.2 until #32, 0.1.3 until #29, 0.1.4 until #34, 0.1.5 until #45), at test scope only, with JUnit 6 and AssertJ.

## Design constraints

- **A module depends only on what `architecture.md` allows.** `common-core` depends on no other module. No main source set depends on `soliscode-test`.
- **Nothing depends on a path or project outside this repository** but the parent and soliscode-test, from `~/.m2`. Other dependencies come from Maven Central.
- **Collections keep the `java.util` contract** they implement, shown by soliscode-test's contracts where a test runs one.
- **Invalid arguments are refused** with an exception naming the argument, never answered wrongly. `Preconditions` does not name the argument yet, so give such a check an explicit message.
- **A mutable type says so**, and so does a type that is safe to share between threads.

## Conventions

- **Checkstyle** (Built, #1; the rules are in `java-conventions.md`): `final` parameters; lines of at most 120 characters; no star imports; the parent's import order; declaration order; no hidden fields (a constructor parameter that would hide one ends in `Arg`); no `System.out`/`System.err`; test methods named in plain camelCase, the sentence in `@DisplayName` (soliscode/soliscode-parent#2). There is no formatter configuration: match the surrounding code.
- **Nullness:** JSpecify (Built, #1). Every package is `@NullMarked`; mark what may be null `@Nullable` (`org.jspecify.annotations.Nullable`, a type annotation: `Map.@Nullable Entry`, `String @Nullable []`). There is no `@NonNull`; the rules are in `java-conventions.md`, "Nullness".
- **Javadoc:** every public and protected type, method and field (the Javadoc gate). Markdown `///` comments.
- **Licence:** Apache 2.0 (`LICENSE.txt`). Every Java file, main and test, starts with the copyright header, `/*`, ` * Copyright 2025 Evan Bergstrom`, ` * SPDX-License-Identifier: Apache-2.0`, ` */` (Checkstyle's `CopyrightHeader`, parent 0.1.13, #46); put it on new files.
- **Mermaid:** no semicolons in diagrams (node text, edge labels, `Note over`); Mermaid reads `;` as a statement end.
- **Commits:** stage explicitly (no `git add -A`, `git commit -a` or bare `git stash`), and end the message with the `Co-Authored-By:` trailer.
- **Changes a user of the libraries would see** go under `## Unreleased` in `RELEASES.md`, in the task that makes them.
