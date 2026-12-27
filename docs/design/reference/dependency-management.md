# Dependency management

Where versions are set, what the modules depend on, and how to change or add a dependency.

Related: [soliscode-parent's dependency-management.md](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/design/reference/dependency-management.md), which lists what the parent manages, and [build-and-test.md](build-and-test.md).

## Where versions are set

Built (#1). Three places, each for its own kind of version:
- **soliscode-parent 1.1.0** (0.1.19 until #61, 0.1.17 until #57, 0.1.14 until #54, 0.1.13 until #47, 0.1.12 until #46, 0.1.10 until #45, 0.1.9 until #42, 0.1.8 until #34, 0.1.3 until #32) sets every third-party version: its `dependencyManagement` names each library (JUnit's through its BOM, `org.junit:junit-bom`, imported, so that the Jupiter and Platform artifacts agree), and its `pluginManagement` names each plugin. It manages no SolisCode library.
- **The root `pom.xml`** sets this project's own versions: `revision` (`1.0-SNAPSHOT`; `0.1-SNAPSHOT` until #61), the parent's `1.1.0`, and, in its `dependencyManagement`, `com.soliscode:common-core` at `${revision}` and `com.soliscode:soliscode-test` at `${soliscode-test.version}`, a property set to `1.0.0` (`0.1.6` until #61, `0.1.1` until #20, whose concurrent series need its `ConcurrentNavigableMapContract`, `0.1.2` until #32, `0.1.3` until #29, whose contention tests need its fix of `ContentionCoordinator`, and `0.1.4` until #34, which moved to parent 0.1.9; 0.1.5 moved its method enums to `com.soliscode.test.methods`, and `0.1.5` until #45, which moved to parent 0.1.12 with the performance gate's test library).
- **The module POMs** name their dependencies without versions, and set no plugin version or compiler level. Each sets only its `jacoco.minimum.coverage` (and, from #44 until #62, its `automatic.module.name`) and, since #62, `-Xlint:exports` on `maven-compiler-plugin`'s `default-compile`; and `common-collection` names JMH's annotation processor, without a version, on `default-testCompile` (since #42), with the test compile's module reads, and Surefire's `default-test` `argLine` (since #62; build-and-test.md, "What this project adds", items 11 and 13).

Built (#51, #61): the versions outside Maven are the Pages workflow's, in `.github/workflows/pages.yml`: its runner image `ubuntu-24.04` and the actions `actions/checkout`, `actions/upload-pages-artifact` and `actions/deploy-pages`, each pinned to a commit SHA with its tag in a comment (until #61, the GitLab Pages job's image `alpine:3.22.2`). It is not part of the build, and the file is an unchanged copy of soliscode-parent's, from the revision in `docs/.doc-templates-version`, so they move with it when the `soliscode:docs` skill updates it after `<parent>` moves (build-and-test.md, "Publishing the Javadoc").

Built (#64): the website's versions are npm packages, in `site/package.json` and its committed `package-lock.json`, outside the Maven build and its gates (the licence gate, the enforcer and the parent's gate guard do not see them; build-and-test.md, "The website"): Astro (`astro`, 7.5.2), its remark Markdown pipeline (`@astrojs/markdown-remark`, 7.4.0, the version Astro 7.5.2 is built against; the guide's link and code-block plugins run on it) and `mermaid` (13.0.0), each pinned exactly; the SolisCode web kit (`@soliscode/webkit`), from GitHub at its tag, `github:soliscode/soliscode-webkit#v1.0.0`; and Wrangler (`^4.176.0`), the Cloudflare CLI that deploys it. They are soliscode-test's site's (soliscode/soliscode-test#84). None ships with the libraries. `npm ci` installs what the lockfile names; a version moves with `npm install <package>@<version>` in `site/`, a build and a look at the preview.

The parent's enforcer, at `validate`, refuses a dependency graph that does not converge (`dependencyConvergence`) and a class found in two artifacts on a module's class path (`banDuplicateClasses`). The rule sees a module's dependencies, not its own classes, so `scripts/verify.sh` also refuses a class that is in both modules' jars (build-and-test.md, "The record of a green build").

## What the modules depend on

Built (#1). Each declared at the version the parent or the root sets:

| Library | Version | Used by | Scope | Why |
|---------|---------|---------|-------|-----|
| JSpecify (`org.jspecify:jspecify`) | 1.0.1 | both | compile | `@NullMarked` and `@Nullable` (java-conventions.md, "Nullness"); at compile scope so that users' tools see them |
| `com.soliscode:common-core` | `${revision}` | `common-collection` | compile | `Preconditions`, `Predicates`, `Builder`, `MutableBoolean`, `ObjectProxy` |
| soliscode-test (`com.soliscode:soliscode-test`) | 1.0.0 (0.1.6 until #61, 0.1.5 until #45) | both | test | `AbstractTest`, the contracts (`IntegerContract`, `CollectionContract`), providers and `CollectionTestUtils`. It replaces soliscode-quant's `quant-test` (#1) |
| JUnit Jupiter (`junit-jupiter`, `junit-jupiter-api`), from `org.junit:junit-bom` | 6.1.3 | both | test | The tests; `junit-jupiter` is declared for its engine, which the tests need only at run time |
| JUnit Jupiter Params (`junit-jupiter-params`) | 6.1.3 | `common-collection` | test | `ListCursorTest` and `MappedListCursorTest` |
| AssertJ (`org.assertj:assertj-core`) | 3.27.7 | both | test | The tests' assertions |
| JMH (`org.openjdk.jmh:jmh-core`) | 1.37 | `common-collection` | test | `ConcurrentIntObjectArrayMapBenchmark` (#42, int-object-map.md section 6); its annotation processor, `jmh-generator-annprocess`, at the same version, is on the test compile's processor path, not a dependency. GPL-2.0 with the Classpath exception, which the parent's licence gate accepts |
| soliscode-performance-api (`com.soliscode:soliscode-performance-api`) | the parent's, 1.1.0 | `common-collection` | test | `@Factor` and `@AllocationBound` on the benchmarks (#45, build-and-test.md, "Performance"); not declared in the POM: the parent's `performance` profile adds it, which `common-collection/.performance` turns on |

Transitive, not declared: OpenTest4J 1.3.0, `apiguardian-api` 1.1.2, JUnit Platform Commons and Engine 6.1.3 (from JUnit and soliscode-test, which carries JUnit at compile scope as a test library), Byte Buddy 1.18.3 (from AssertJ), and jopt-simple 5.0.4 (MIT) and commons-math3 3.6.1 (Apache 2.0, at the parent's managed version, so that the enforcer's convergence holds) from JMH (#42), and, since #45, from soliscode-test (1.0.0 since #61) in both modules `soliscode-performance-api` (JMH excluded) and HdrHistogram 2.2.2 (`org.hdrhistogram:HdrHistogram`, CC0 or BSD-2-Clause), all on the test class path only. A user of the libraries gets JSpecify, and `common-core` with `common-collection`.

No main source imports soliscode-test, JUnit or AssertJ (constitution, goal 1). `mvn -B dependency:analyze` lists what is used but not declared, or declared but not used; the parent's configuration of it ignores `junit-jupiter` (declared for its engine). Its result here is not recorded yet.

Every dependency comes from Maven Central, the SolisCode artifacts among them since #61 (before, they were in `~/.m2` only): the parent (with `soliscode-build-tools`, which its gates read, and since #45 `soliscode-performance-api` and the performance gate's plugin, `soliscode-performance-maven-plugin`) and soliscode-test (build-and-test.md, "Prerequisites").

## Changing a version

A third-party version changes in soliscode-parent, not here:
1. The parent changes the version's property and makes a new release (`1.1.N`), by its own procedure, on Maven Central.
2. This project moves to that release by changing `<parent>`'s `<version>` in the root `pom.xml`.
3. Read the library's release notes for changes in behaviour, and say what they are in the task.
4. Run the full verify (the `gates` skill).
5. Record it under `## Unreleased` in [RELEASES.md](../../../RELEASES.md) when it reaches users: a changed version of a compile-scope dependency (JSpecify) does.

A SolisCode library's version changes here: soliscode-test's in the `soliscode-test.version` property of the root `pom.xml`, to a release on Maven Central. Since parent 0.1.19 (#57), `<parent>` must be at least the parent each SolisCode dependency was released with, or the enforcer's `requireUpperBoundDeps` fails on what that dependency asks for (`soliscode-performance-api`, say): move `<parent>` first, or in the same commit, never after. A change this project needs in soliscode-test or soliscode-parent is made there, in a task of that project, and released; then this project moves to the release. `common-core`'s version is always `${revision}`, this project's own.

## Adding a dependency

A new compile-scope dependency is a decision for the user: it becomes a dependency of everyone who uses the libraries. Propose it with the reason, the licence and the alternatives, and prefer the JDK. A test-scope dependency needs only the task's agreement.

Built (soliscode/soliscode-parent#3, here #1). Every dependency, at any scope and with its transitive ones, must name an OSI-approved licence in its POM: the parent's licence gate fails the build at `validate` otherwise (build-and-test.md, "Gates"), and its allowed list and exceptions are in soliscode-build-tools, where this project cannot change them. A dependency the gate refuses needs an exception in soliscode-parent, in a task there, with its reason. The enforcer refuses a `system`-scope dependency, which the licence gate cannot check.

To add one, once agreed:
1. If the parent does not manage it, it is added to the parent first (soliscode-parent's "Adding a managed dependency"), and released. A SolisCode library is managed in the root `dependencyManagement` instead, with its version a root property.
2. Declare it in the module that uses it, without a version, at the narrowest scope that works (`<scope>test</scope>` for a library only the tests use). Never a dependency of `common-core` on `common-collection`.
3. Run `mvn -B dependency:analyze` and the full verify. The enforcer's convergence rule and the licence gate must still pass.
4. Record a compile-scope addition under `## Unreleased` in `RELEASES.md`.

Built (#13): Apache Commons Lang (`org.apache.commons:commons-lang3`, 3.21.0 until then) is removed from `common-core`, replaced with the JDK (the `common-core` part of soliscode/soliscode-quant#30, which moved here in soliscode/soliscode-quant#40). Its one use was `AtomicSafeInitializer`, behind `core.util.Initializer`. JSpecify is the libraries' only outside dependency. soliscode-parent still manages its version, for the projects that use it.

## Security

Inherited: OWASP dependency-check, advisory, in the parent's `dependency-check` profile, reading the NVD key from the `NVD_API_KEY` environment variable: `NVD_API_KEY=<key> mvn -B -P dependency-check -DskipTests verify`. Not run here yet. A key is never written in a file in the repository.
