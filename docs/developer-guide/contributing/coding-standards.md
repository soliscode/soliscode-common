# Coding standards

## The gates

Every build runs the SolisCode parent's gates. A gate fails the build like a compile error: there is no warning to ignore, and no switch to turn one off. Each is described, with what a failure looks like and how to fix it, in the parent's guide:

| Gate | What it checks | When |
|---|---|---|
| [Checkstyle](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/checkstyle.md) | Layout, naming, the copyright header, method complexity and length, in main and test code | `validate` |
| [The enforcer](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/enforcer.md) | Java 25, Maven 3.9, dependency convergence, no dependency older than one asks for, no version range, no banned artifact (such as JUnit 4 or `commons-logging`), no duplicate classes, no `system` scope, the coverage minimum set | `validate` |
| [Licences](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/licences.md) | Every dependency under an OSI-approved licence, and no strong copyleft in what the jars ship | `validate` |
| [ErrorProne and NullAway](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/errorprone-nullaway.md) | Common bugs, and null safety, type arguments and array contents included, in main code | `compile` |
| [Architecture](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/architecture.md) | Package cycles, `internal` packages, standard streams, logging and the other rules, in main code | `prepare-package` |
| [Javadoc](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/javadoc.md) | A well-formed comment on every public and protected member | `verify` |
| [Coverage](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/coverage.md) | Line coverage, and each method's missed complexity | `verify` |
| [Performance](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/performance.md) | `common-collection`'s benchmarks against their limits and baseline | on its own command, before a release |

[The gates](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/README.md) says when each runs. [Ground rules](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/07-ground-rules.md) says what you must not do to a gate (skip it, narrow it, configure its plugin), and how to ask for a change to one. A failed build is explained in the parent's [Troubleshooting](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/06-troubleshooting.md). How each gate stands in this project is in [build-and-test.md](../../design/reference/build-and-test.md#gates), and the switches that need the maintainer's approval are listed in [CLAUDE.md](../../../CLAUDE.md), "Static-analysis gates".

A gate that fires on code your change did not touch is not yours to silence: say so on the issue, with the gate, the file and the count, and the maintainer decides whether it is fixed in your task or in a task of its own.

The git hooks run the early gates when you commit; `scripts/verify.sh` runs them all.

## The copyright header

Every Java file starts with it, and Checkstyle fails a file without it:

```java
/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */
```

The year is when the project began, not when the file was written, and it never changes. The parent's templates give a script the same two lines as `#` comments, after the shebang line. This project's scripts under `scripts/` still carry the older Apache 2.0 notice, with the year 2026, which no gate checks; a new script takes the two lines.

## The library's own conventions

[java-conventions.md](../../design/reference/java-conventions.md) holds them. In short:

### Naming

- Types are PascalCase, with no `I` prefix and no `Impl` suffix. A view is `<Kind><Interface>View` (`FilteredListView`), a proxy `<Interface>Proxy`, a class of static operations a `final` `<Subject>Ops` ([java-conventions.md](../../design/reference/java-conventions.md#naming) has the table, and where each kind goes).
- A constructor or setter parameter that would hide a field ends in `Arg` (`this.iterable = Objects.requireNonNull(iterableArg)`). Checkstyle's `HiddenField` fails one that hides it.
- Parameters of methods, constructors, `catch` clauses and for-each loops are `final` (Checkstyle's `FinalParameters`).

### Nullness

- Every package is `@NullMarked` in its `package-info.java`, so everything is non-null unless it is `@Nullable` (`org.jspecify.annotations.Nullable`). There is no `@NonNull`.
- `@Nullable` is a type annotation: `Map.@Nullable Entry<K, V>`, and `T @Nullable []` for a nullable array. A "not found" result is `@Nullable`. Type parameters stand for non-null types ([java-conventions.md](../../design/reference/java-conventions.md#nullness)).

### Errors and validation

- An invalid argument is refused, never answered wrongly: `IllegalArgumentException`, or `NullPointerException` for a null, with a message that names the argument. Check it with `Preconditions`' named forms, which name the argument and give the value: `Preconditions.notNull(xArg, "x")`, `Preconditions.notNegative(nArg, "n")`. Its forms without a name are deprecated; don't call them ([java-conventions.md](../../design/reference/java-conventions.md#errors-and-validation)).
- An exception caught and rethrown keeps its cause, and none is swallowed without the method's comment saying so.

### Suppressions

- Where code does on purpose what an ErrorProne or NullAway check warns against, it gets one `@SuppressWarnings` for that one check, on the smallest declaration, with a one-line reason. A workaround that hides the finding instead is not allowed, except the one that [java-conventions.md](../../design/reference/java-conventions.md#suppressions) records (#56), and a suppression of a kind [java-conventions.md](../../design/reference/java-conventions.md#suppressions) does not list is the maintainer's decision.

### Dependencies

- A new third-party library is named without a version, and only once the parent manages it. Ask for one in an [issue of the parent](https://github.com/soliscode/soliscode-parent/issues), as [Ground rules](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/07-ground-rules.md#a-new-managed-library-or-a-new-version) says.
- A new compile-scope dependency is the maintainer's decision, since everyone who uses the libraries gets it. `common-core` depends on no other module, and no main code depends on soliscode-test ([dependency-management.md](../../design/reference/dependency-management.md#adding-a-dependency)).

## Public API design

- Public API is every public class and member of an exported package, the packages each module's `module-info.java` exports, and the jars' module names, `com.soliscode.common.core` and `com.soliscode.common.collection` ([architecture.md](../../design/system/architecture.md#21-the-module-declarations)). The 8 packages under `collection.view` that hold the views' implementations are not exported, and not API. No exported signature may name one of their types: `-Xlint:exports` fails the compile on one. Nor may an exported type's Javadoc link to one ([java-conventions.md](../../design/reference/java-conventions.md#public-api)).
- From 1.0.0, versions follow semantic versioning: a change that breaks callers is the maintainer's decision, and moves the next release to a new major version; new public API moves it to a new minor version ([Release process](../maintainers/release-process.md#versioning)). Before 1.0.0, any release could change the public API. Record each change a user sees under `## Unreleased` in [RELEASES.md](../../../RELEASES.md), in the task that makes it, and say what a user must do in [Upgrading](../../user-guide/upgrading.md).
- Deprecate before removing where you can: `@Deprecated(since = "<version>", forRemoval = <true or false>)`, with the Javadoc's `@deprecated` naming what to use instead.
- A collection, map or view keeps the `java.util` contract of the interface it implements, as the JDK's documentation of it says. Where it is stricter or looser, its Javadoc says so, and its tests run soliscode-test's contract for that interface ([Testing standards](testing-standards.md#contracts)).
- A type that is mutable says so in its Javadoc, and so does a type that is safe to share between threads, with what it locks.

## Review checklist

A review checks:

- [ ] Correctness and edge cases: `null`, empty and single-element collections, unsupported optional methods
- [ ] Tests cover the change, and a new collection or view runs soliscode-test's contracts
- [ ] Public API changes are intended, documented in the Javadoc, and listed under `## Unreleased` in `RELEASES.md`
- [ ] No needless complexity or dependency
- [ ] The user guide and the developer guide match the change
- [ ] The design documents under `docs/design/` match the change

The reviewers' full list is the project file's "Review focus", in `.claude/soliscode-project.md`.

## See also

- [Testing standards](testing-standards.md)
- [Documentation standards](documentation.md)
