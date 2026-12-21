---
github-repo: soliscode/soliscode-common
---
# soliscode-common: the project file for the soliscode plugin

The values and the parts of the shared skills and reviewers that are this project's own (soliscode-parent's docs/design/reference/claude-plugin.md, "The project file"). Added in #45, from what this project's own copies of the skills, the reviewers and the review standard said of it.

## Project

SolisCode Common, Java libraries of common idioms (`common-core`) and collection classes (`common-collection`) used by the other SolisCode libraries.

## Labels

- `module::common-core`, `module::common-collection`: the modules a task touches. `area::build` for the build and its gates, `area::ai-dev` for the agent instructions, skills and reviewers. These are the project's own.
- `fix` (a bug), `quality`, `design`, `performance` and `documentation` may be used too, and the status labels `workflow::planned` and `workflow::blocked`. `workflow::in-progress` is not created yet (#61): it is the user's to create, and until then a task in progress keeps `workflow::planned`.
- This project has no features of its own, so no feature labels; the group's `feature::F-###` labels belong to other projects.
- GitHub has no group labels: each label is this repository's own (#61). Never put one on an issue here unless it is listed above, and don't create, rename or delete one without the user's ask.

## Other projects

soliscode-parent is the GitHub repository `soliscode/soliscode-parent`, soliscode-test `soliscode/soliscode-test`, soliscode-quant `soliscode/soliscode-quant`. A blocker there is written fully qualified (`**Blocked by:** soliscode/soliscode-parent#M`) and linked as a *blocked by* dependency on that issue (`soliscode:github-task`). Each repository's issues kept their GitLab numbers when they moved (#61), so a reference to an issue there means the same issue it did.

## Decisions that are the user's

A new compile-scope dependency; a change to public API that breaks callers, which from 1.0.0 also moves the version to the next major (semantic versioning, #61; `docs/design/reference/maven-central.md`), each break recorded in `RELEASES.md`; a deploy to Maven Central (`scripts/release/deploy.sh`, a dry run too) and the Publish in the Portal; a suppression of a kind `java-conventions.md` does not list; a gate rule that doesn't fit the code; a performance baseline recorded, updated, accepted or removed; and a benchmark's `@Tolerance` above the gate's default, per case, with its numbers (#45).

## Design

Read `docs/design/system/constitution.md` and `architecture.md` before writing code, `docs/design/reference/java-conventions.md`, and `build-and-test.md` for a change to the build or the tests. Where the docs and the code disagree, the code says what exists; fix the doc in the task, or say why not. A task's design is written under `docs/design/`, or on the issue for a small task.

## Implement

- For a bug, reproduce it first with a failing test, and keep the test.
- A collection, map or view follows the JDK's documentation of the interface it implements, cited where it reads it strictly or loosely, and a new implementation's tests run the contracts `soliscode-test` has for that interface.
- Keep the docs that describe what changed in step, marking what is built and what is only designed.
- What a user of the libraries sees differently goes under `## Unreleased` in `RELEASES.md`.

## Review focus

**Read first:** `CLAUDE.md` (the gates, the modules and the conventions), `docs/design/reference/java-conventions.md`, and for a design `docs/design/system/constitution.md` and `architecture.md`.

**Also review against:** the JDK's documentation of the interface a class implements; a collection or view that is stricter or looser than that documentation, without saying so, is a finding. A suppression outside what `java-conventions.md` allows is a finding however it is justified.

**What to look for:**
- **The JDK contracts.** `equals` and `hashCode` that disagree; `compareTo` inconsistent with `equals`; a collection that breaks the `java.util` interface it implements (iterator removal, fail-fast iteration, views that should reflect the backing collection, `null` handling as documented); the contract tests from `soliscode-test` not run against a new implementation. For a collection or view, read the JDK's documentation of its interface and compare it with what the code does and its tests assert; a design for one names which of `soliscode-test`'s contracts its tests will run.
- **Concurrency.** A synchronized or locked view that reaches the backing collection without its lock; thread safety claimed without saying what is locked; a thread-safety test with no bound on its time, a `Thread.sleep`, a race the test relies on but cannot show, worker threads left running after a test; state shared between threads without the documentation saying it is safe.
- **Nullness.** A value that may be null without `@Nullable`, a `@Nullable` whose null is not handled, an override whose nullness differs from the method it overrides.
- **Mutability and sharing.** A value type that is not immutable, a mutable array or collection exposed or returned without a copy, a public constant that a caller can change; a built object or copy that shares state with its builder or original.
- **Failure and edge cases.** Invalid input accepted silently, or refused with an unhelpful message; an exception that loses its cause; `null`, empty and single-element collections, and unsupported optional methods, and what the caller sees then. Paths with no test.
- **The public API.** A change to a public type or method that breaks callers without being recorded in `RELEASES.md`, or a type made public that need not be.
- **The modules.** A dependency against the graph in `architecture.md` (for example `common-core` depending on another module, or a main source set depending on `soliscode-test`); public API placed in the wrong module or package.
- **Benchmarks and the performance gate.** A limit (`@Factor`, `@AllocationBound`, `@Tolerance`) that does not match the target its design states, a baseline changed without the user's recorded approval, a benchmark whose result the JIT can remove, or a contended case gated on a row that is not the one it claims to measure.

**Finding uses:** every use of a symbol is found with a text search across `common-*/src`, main and test (`grep -rn '<Name>' common-*/src`); the Java language server's answers are a lower bound.

**Commands a reviewer may run** (read-only): `git diff`, `git log`, `grep`, `gh issue view`, and a single targeted Maven test (`mvn -B -pl <module> -Dtest=Class test`) to confirm a finding, only if no other build is running (`pgrep -f maven` shows none). No Maven build in a design review, and never `mvn install`.
