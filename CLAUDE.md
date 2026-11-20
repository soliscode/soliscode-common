# CLAUDE.md

soliscode-common: two Java libraries used by the other SolisCode libraries, `com.soliscode:common-core` (preconditions, predicates, lazy initialisation, builders, mutable holders, proxies) and `com.soliscode:common-collection` (sorted array lists, series, identity sets, typed and bidirectional maps, multimaps, views), under the root `com.soliscode:soliscode-common`. They came from soliscode-quant's `quant-core` and `quant-collection` at its commit `4b76c3a`, in the split of the quant libraries (soliscode/soliscode-quant#6), so that soliscode-quant and other projects can use them; their history stays in soliscode-quant. The tests use `com.soliscode:soliscode-test`. The build is on the shared parent `com.soliscode:soliscode-parent`, and the project is developed with Claude Code, with Codex reviewing; [`AGENTS.md`](AGENTS.md) points Codex at this file.

Built (#1): the two modules and their packages, the parent and its gates, this file's structure, the skills and agents, the scripts and git hooks, and the design docs. **Don't describe a gate or anything else as existing without checking the code**: each document marks its parts Built, Partly built or Designed, and this file does the same.

## Where things are

| Path | What |
|------|------|
| [`docs/design/system/constitution.md`](docs/design/system/constitution.md) | What the project is, its goals, scope, quality requirements, gates and anti-patterns. **Read before writing code**, with `architecture.md`. |
| [`docs/design/system/architecture.md`](docs/design/system/architecture.md) | The modules, what each may depend on, the packages, threading, nullness |
| [`docs/design/reference/`](docs/design/reference/) | `java-conventions.md` (public API, naming, `final`, nullness, suppressions, Javadoc, imports, tests), `build-and-test.md` (commands, the gates, coverage, releases, the git hooks), `dependency-management.md` |
| [`RELEASES.md`](RELEASES.md) | The version scheme, and each release's entry; `## Unreleased` collects what tasks change for users |
| `common-core/`, `common-collection/` | The two modules; their code is under `src/main/java/com/soliscode/common/core/` and `.../common/collection/`, their tests under `src/test/java/` |

When the docs and the code disagree, the code says what exists; fix the doc in the task that finds it, or say why not.

## Claude Code setup

- **Skills** (`.claude/skills/`):
  - `proceed`: a task from start to ready-to-merge.
  - `commit-and-merge`.
  - `gitlab-task`: the task workflow in full.
  - `gates`.
  - `codex-review`.
  - `release`: only on the user's `/release`, or where a task's acceptance list asks for a release.
- **Agents** (`.claude/agents/`): `design-reviewer` and `code-reviewer`. Both are read-only, run on Opus at high effort, and review to [`.claude/review-standard.md`](.claude/review-standard.md), the standard Codex reviews to as well.
- **Reviews** (the `codex-review` skill). Every task's design is reviewed before its code, and every branch before "commit and merge".
  - The stand-in agent goes first, and runs again until it approves.
  - Codex then reviews the approved version once. It reviews again only if its findings lead to changes in behaviour, which the stand-in checks first.
  - If Codex is at its limit, the stand-in's approval is enough to merge.
  - To spend fewer tokens: the first round gets a tight brief, later rounds resume the same reviewer on what changed since, and a documentation-only fix waits for the next round.
  - Run the stand-ins at effort high, not max: max-effort rounds use the usage limits too fast.
- **Hooks** (`.claude/hooks/`, set in `.claude/settings.json`): edits under `target/` and `generated-sources/` and to `.flattened-pom.xml` are refused, and so are shell commands that name both `.m2` and `settings` (in any order, with any command), print the effective settings, or refer to `~/.m2` itself or to anything in it outside `repository/`: `~/.m2/settings.xml` must not be printed, changed or removed. Commands on `~/.m2/repository/...` pass. A command that needs to mention both for another reason is refused too; rephrase it, or use the Edit tool for a file that mentions them.
- **Settings:** `.claude/settings.json` holds only the schema, the hooks and `deny` rules. Personal allows go in `.claude/settings.local.json`. It is git-ignored, with `.claude/scheduled_tasks.lock`, `.claude/worktrees/` and `.mcp.json`.
- **Never** print or change `~/.m2/settings.xml`: it holds credentials, and Maven reads it without being told to. Never commit `.claude/settings.local.json` or `.mcp.json`.

## Tasks (GitLab issues)

Tasks are issues in [`soliscode/soliscode-common`](https://gitlab.com/soliscode/soliscode-common/-/issues) (project ID `88563715`). GitLab is reached with `glab` only, not an MCP server, and a task lands on `main` as one squash commit.
- **Numbering.** Issue #N is task `T-N`, padded to four digits (#7 is T-0007). Call tasks by issue number (#7) when talking to the user; the T-tag goes in titles, branch names and commit messages.
- **Status.** Status is a `workflow::planned`, `workflow::in-progress` or `workflow::blocked` label on an open issue; done is closed. The `gitlab-task` skill has the procedure and the labels.

The rules:
- **Commit only when the user asks.** "Proceed with #N" means the `proceed` skill: do the task and stop before committing. "Commit and merge" means the `commit-and-merge` skill.
- **One branch per task**, `T-####-<kebab-slug>` off `main`, made before the first edit, design-only tasks included, never reused. Its child tasks are done on it too. Only `main` is pushed (`git push origin main`).
- **Ship the whole acceptance list.** Don't split a filed task, defer listed work to a follow-up, call it out of scope, or close with a box unticked. If it looks too large for one session, say so before starting, say what makes it large, and ask. Don't quote effort estimates. A regression the work exposes is fixed in the task.
- **The task's title and opening paragraph say what it is.** If a later section seems to say otherwise, ask.
- **A blocked task** (`workflow::blocked`) is not started without the user's word. Say what blocks it.
- **Decisions that are the user's go to the user**, with a recommended option first. That includes a new compile-scope dependency, a change to public API that breaks callers once 0.1.1 is released, a suppression of a kind `java-conventions.md` does not list, and a gate rule that doesn't fit the code. Before 0.1.1, public API may break where the task calls for it, each break recorded in `RELEASES.md`.
- **GitLab work items are the only work tracker.** A task is an issue. A step of a task worth tracking on its own (a review round, a decision, a measurement to redo) is a child task under it, never a list in a document. Work on a task may file child tasks under it for its own steps without asking; a new task waits for the user's ask, and so does anything in another project.

## Context

Recommend clearing the context (`/clear`, or a new session) in one line of the closing report; never clear it yourself. The points:
- after a task merges and its issue is closed, before the next task starts (the issue, this file, the skills and the docs carry what the next task needs);
- after a release;
- before a task in an unrelated area, even mid-session;
- when the session has been compacted and a new task is about to start;
- never in the middle of a task: its review rounds, its test runs and its merge belong to one context.

## Build and test

All commands run from the repository root. Detail and pitfalls are in [`build-and-test.md`](docs/design/reference/build-and-test.md); the `gates` skill says which to run. **Never run two Maven builds at once**: they share `target/` and `~/.m2`.

Built (#1): Java 25, from the JDK on the `PATH`; Maven 3.9 or later. The enforcer refuses anything older. The parent, `com.soliscode:soliscode-parent:0.1.10` (0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32), and `com.soliscode:soliscode-test:0.1.5` (0.1.4 until #34, 0.1.2 until #32, 0.1.3 until #29) come from `~/.m2`.

```bash
mvn -B -Djacoco.check.skip=true -DskipTests install   # the install gate: enforcer, licences, Checkstyle, compile with ErrorProne and NullAway, Javadoc
scripts/verify.sh                                     # the full verify from clean (every test, the coverage checks, the jars' module names), recorded for release.sh
mvn -B verify                                         # the same build, unrecorded
mvn -B -pl <module> -am install                       # one module and the modules it needs, with tests
mvn -B -pl <module> -Dtest='Class#method' test        # one test (common-collection needs common-core installed)
scripts/install-git-hooks.sh                          # once per clone: the pre-commit and pre-push hooks
```

Every test passes: 6727 (36 in `common-core`, 6691 in `common-collection`). soliscode-quant at `4b76c3a` ran 87 (22 and 65); 94 more are `CollectionOpsPreventNullsTest`, which did not run there (its name ended in `TestContract`), 35 are #2's `LockedIterableViewTest` and `LockedIterableViewContractTest`, #13's `InitializerTest` has 8 where it had 2, #14 added 21 (`SortedArrayListTest`'s 17 parameterised cases and 3 tests, and `SeriesTest.outOfOrderKeysAreSorted`), #5 added 20 (`ListOpsTest`'s 11 parameterised cases and 3 tests, and `SortedArrayListSearchTest`'s 6), #15 added 9 to `SortedArrayListSearchTest`, #25 added 12 (`ReverseSortedListViewTest`'s 11 and one in `SortedArrayListSearchTest`), #18 added 11 (`SeriesKeyRangeViewTest`), #23 added 20 (`SortedArrayListNullTest`'s 16 parameterised cases and 4 tests), and #19 removed the old series' 24 tests (`SeriesTest`, `SeriesKeyRangeViewTest`, one in `StaticAnalysisFixesTest`) and added 693 (`SeriesContractTest`'s 606 contract tests, and `SeriesOperationsTest`, `SeriesDifferentialTest` and `SegmentedArrayStorageTest`), and #21 added 714 (`SeriesContractTest` runs `SeriesContract`'s 164 tests on 8 series and views, 1312 where `NavigableMapContract`'s 101 ran on 6, and `SeriesContractCoverageTest`'s 5 and `SeriesContractDependencyTest`'s 3), and #20 added 2458 (`SeriesContractTest`'s 2362 on the concurrent series and their views, 281 on each of 8, and `SpliteratorMethodContract`'s 19 on each of 6 sets; 48 in `SeriesOperationsTest` and 2 in `SeriesDifferentialTest` on the concurrent series; `ConcurrentSeriesTest`'s 26 and `ConcurrentSeriesStressTest`'s 20), and #22 added 737 (`SeriesContractTest`'s 752 on the concurrent series and their views, 94 on each of 8, from the `ConcurrentSeries` contracts, and `ConcurrentSeriesContractCoverageTest`'s 5, less `ConcurrentSeriesStressTest`'s 20, removed), #27 added 13 (`SortedArrayListSubListTest`), #24 added 2 (`SortedListProxyTest`), #6 added 6 (`IteratorOpsTest`), #7 added 13 (`CollectionOpsTest`'s 10 and `CollectionProxyTest`'s 3), and #8 added 510 (the `ListContract` runs on `FilteredListView` and `PreventNullsList`, 137 each, `SetContract` on `FilteredSetView`, 97, `CollectionContract` on `PreventNullsCollection`, 94, and `FilteredListIteratorViewTest`'s 14, `FilteredListViewTest`'s 15, `FilteredIteratorViewTest`'s 8, `PreventNullsIteratorTest`'s 4 and `ViewsFilteredTest`'s 4), and #9 added 29 (`SegmentedArrayTest`'s 16, `ArrayOpsTest`'s 12, and `SeriesOperationsTest.dateSubSeriesByPeriod`), and #32 added 81, soliscode-test 0.1.3's new contract tests (of `addAll` with present elements, of `forEachRemaining` relaying its action's exception, and of the concurrent series' weakly consistent iterators): 70 in `SeriesContractTest` (64 weak-consistency tests, 8 iterators on each of the 8 concurrent series and views, and 6 of `forEachRemaining` on their spliterator sets), 2 in each `ListContract`, `SetContract` and `CollectionContract` run and in `CollectionOpsPreventNullsTest`, and 1 in `LockedIterableViewContractTest`, and #10 added 25 (`TypedTreeMapTest`'s 11, `TypedMapEqualityTest`'s 8, `MultiMapTest`'s 4 and `BidirectionalMapTest`'s 2), and #16 added 3 to `EqualsHashCodeTest`, and #12 added 28 (`MappedListCursorTest`'s 16, 12 of them parameterised cases, and `ListCursorTest`'s 12, 8 of them parameterised cases), and #30 added 5 (`FilteredSetViewTest`), and #33 added 117 (`MappedCollectionViewContractTest`'s 96, `CollectionContract` on `Views.mappedCollection`, `FilteredCollectionViewTest`'s 8, `MappedCollectionViewTest`'s 5, `FilteredMapViewValuesTest`'s 5 and `TypedMapClassViewsTest`'s 3), and #34 added 35 (soliscode-parent 0.1.9's architecture gate, `SolisCodeArchitectureTest`'s 8 rules in each module, and 19 for its method coverage rule: `TypedMapDefaultsTest`'s 3, `TypedKeyTest`'s 2, `ReverseListViewTest`'s 2, `FilteredSequencedMapViewTest`'s 2, 5 parameterised cases of `SeriesOperationsTest.entrySetContains`, and one each in `IteratorOpsTest`, `CollectionOpsTest`, `ListOpsTest`, `ViewsFilteredTest` and `BidirectionalMapTest`), and #35 added 108 (`IdentitySetContractTest`'s 99, `SetContract` on `IdentitySet`, `IdentitySetTest`'s 8 and one in `CollectionOpsTest`), and #37 added 703 (`IntObjectMapContractTest`'s 462, `ConcurrentIntObjectMapContract`'s 83 on 4 ranges of `ConcurrentIntObjectArrayMap` and on a map on the interfaces' defaults, and `IntObjectMapContract`'s 47 on a single-threaded one, `ConcurrentIntObjectArrayMapJdkContractTest`'s 218, `ThreadSafeConcurrentMapContract`'s 158 and `SpliteratorMethodContract`'s 20 on each of 3 views, `ConcurrentIntObjectArrayMapTest`'s 15, `IntObjectMapContractCoverageTest`'s 5 and `IntObjectMapContractDependencyTest`'s 3), and #36 added 7 (`SynchronizedSortedListViewTest`), and #43 added 149 (`ReverseListViewContractTest`'s 139, `ListContract` on `ReverseListView`, `UnmodifiableSortedListViewTest`'s 7 and 3 in `ReverseListViewTest`). A failure is the branch's to fix or report. A full verify takes 30 to 35 seconds (2026-11-15, 18 cores; build-and-test.md has the detail).

The git hooks (`scripts/git-hooks/`) compile the modules a commit changes, with the modules they need and those that need them (all of them for a change to the root `pom.xml` or `.mvn/`), and refuse a push to `main` of a commit that skipped them (`--no-verify`). They start Maven, so don't commit while a background build runs.

Measure performance with `-Djacoco.skip=true`: the coverage agent slows the tests.

## Static-analysis gates

The parent's gates are **gates, not advisories**: a finding fails the task like a compile error, and "the tests pass" is no substitute.

| Gate | State |
|------|-------|
| Checkstyle (the parent's `soliscode/checkstyle.xml`, severity error, main and test sources, at `validate`; since 0.1.9 a method's cyclomatic complexity at most 15, its NPath complexity at most 500 and its length at most 200 lines) | Built, #1; the limits #34 |
| Javadoc (`doclint` all, `failOnWarnings`, classic and Markdown `///` comments, main sources, at `verify`) | Built, #1 |
| ErrorProne and NullAway (`error-prone` profile, each module's `.errorprone`, main sources, at `compile`; NullAway at ERROR, ErrorProne's warnings fatal through `failOnWarning`), JSpecify `@NullMarked` packages | Built, #1 |
| JaCoCo `check` (line coverage, at `verify`; `jacoco.minimum.coverage` 0.60 in `common-core`, 0.05 in `common-collection`, as in soliscode-quant; since 0.1.9 also each method's missed complexity at most 3, #34), Maven enforcer (Java 25, Maven 3.9, dependency convergence, no duplicate classes, no `system` scope, at `validate`) | Built, #1 |
| Licences (every dependency, in any scope, under an OSI-approved licence; the `license-main` and `license-test` profiles, at `validate`) | Built, #1 |
| Architecture (soliscode-parent 0.1.9's eight ArchUnit rules on each module's main classes, among them no package cycles and no `Throwable`, `Exception` or `RuntimeException` constructed; Surefire's `soliscode-architecture` execution, at `prepare-package`, so `mvn test` does not run it) | Built, #34 |

As each is built, the task that builds it marks it Built in every place that names its issue as Designed or Partly built: `grep -rn '#<N>' CLAUDE.md AGENTS.md RELEASES.md docs .claude` lists them. Before calling Java work done, run every gate that is built and confirm zero new findings. ErrorProne findings print with an `errorprone.info` link: count them with `grep -c 'errorprone.info' <log>`.

Never use the following without the user's approval in the current session (approval on another task doesn't carry over):
- `-Dcheckstyle.skip=true`, `-Dmaven.javadoc.skip=true`, `-Denforcer.skip=true`
- `-P '!error-prone'`, `-P '!checkstyle-main'`, `-P '!checkstyle-test'`, `-P '!license-main'`, `-P '!license-test'` or `-P '!coverage'`, or an ErrorProne option that turns a check off or demotes it (`-XepAllErrorsAsWarnings`, `-Xep:<Check>:WARN|OFF`).
- `-DskipTests` or `-Djacoco.skip=true` in a full verify (they leave the coverage check nothing to check); `-DskipTests` is fine in the install gate
- `-Dmaven.test.skip=true`, and `-Dmaven.test.failure.ignore=true` in a gate
- `-Djacoco.haltOnFailure=false`, Surefire's `-DforkCount=0`, a command-line `-DargLine`, the enforcer's `-Denforcer.rules`
- a `-D` in `MAVEN_OPTS`, `JAVA_TOOL_OPTIONS`, `_JAVA_OPTIONS` or `JDK_JAVA_OPTIONS` (verify.sh and release.sh refuse one)
- a property, `-D` or plugin configuration that narrows a gate (Checkstyle's `includes`, `excludes`, `suppressionsLocation`, `violationIgnore`; the enforcer's `rulesToSkip`; Javadoc's `excludePackageNames`; the licence plugin's `includedTypes`, `missingLicensesFileArtifact`, or a licence list or exception of this project's own), a plugin of this project's own that writes under `target/license/`, a module's `.errorprone` removed, and a `system`-scope dependency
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

Both test with `com.soliscode:soliscode-test:0.1.5` (0.1.1 until #20, 0.1.2 until #32, 0.1.3 until #29, 0.1.4 until #34), at test scope only, with JUnit 6 and AssertJ.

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
- **Licence:** Apache 2.0 (`LICENSE.txt`). 223 of the 252 Java source files carry its header; put it on new files.
- **Mermaid:** no semicolons in diagrams (node text, edge labels, `Note over`); Mermaid reads `;` as a statement end.
- **Commits:** stage explicitly (no `git add -A`, `git commit -a` or bare `git stash`), and end the message with the `Co-Authored-By:` trailer.
- **Changes a user of the libraries would see** go under `## Unreleased` in `RELEASES.md`, in the task that makes them.
