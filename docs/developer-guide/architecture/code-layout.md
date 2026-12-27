# Code layout

The repository is a Maven build of two modules under one root POM. Each module has its own `src/`, so that each is a jar of its own, and `common-collection` can depend on `common-core` but never the other way.

```text
soliscode-common/
├── common-core/
│   ├── src/main/java/              # The library: com.soliscode.common.core
│   ├── src/test/java/              # Its tests
│   ├── .errorprone                 # An empty file that turns ErrorProne on
│   └── pom.xml                     # Its dependencies and coverage minimum
├── common-collection/
│   ├── src/main/java/              # The library: com.soliscode.common.collection
│   ├── src/test/java/              # Its tests, the contracts of its own interfaces, and its JMH benchmarks (*Benchmark)
│   ├── src/performance/baselines/  # The performance gate's baselines, one file a machine
│   ├── .errorprone                 # An empty file that turns ErrorProne on
│   ├── .performance                # An empty file that turns the performance gate on
│   └── pom.xml                     # Its dependencies, coverage minimum and the performance gate's settings
├── docs/
│   ├── user-guide/                 # For people who use the libraries
│   ├── developer-guide/            # For people who change them
│   └── design/                     # The design, and the decisions in it
├── site/                           # The website, soliscode.com/soliscode-common: an Astro project outside the Maven build (site/README.md)
├── scripts/                        # verify.sh, release/release.sh and release/deploy.sh, publish-javadoc.sh, pages-site.sh (the Pages job's), the git hooks and their installer, lib/ and tests/ (the release scripts' tests)
├── .github/                        # pull_request_template.md, and workflows/pages.yml, the one workflow: it puts the stored Javadoc into the Pages site
├── .mvn/jvm.config                 # The JVM options ErrorProne needs
├── .claude/                        # Claude Code: the plugin's pin, the gates and release skills, the project file
├── CLAUDE.md, AGENTS.md            # The instructions for Claude Code, and the pointer for Codex
├── pom.xml                         # The root build, on the SolisCode parent: the modules and the versions
├── RELEASES.md                     # The version scheme, and what changed in each release
└── LICENSE.txt                     # The licence, Apache 2.0
```

## Where to put new code

| If you add… | Put it in | Notes |
|---|---|---|
| A public class | `<module>/src/main/java/com/soliscode/common/core/…` or `…/common/collection/…`, in the package [architecture.md](../../design/system/architecture.md#3-packages) gives that kind of class | Needs Javadoc; see [Documentation standards](../contributing/documentation.md). A public type is public API if its package is exported (`module-info.java`) |
| A new package | the same, with a `package-info.java` that says what it holds and is `@NullMarked` | The package graph must stay free of cycles ([architecture.md](../../design/system/architecture.md#31-what-depends-on-what)). Export it in the module's `module-info.java` if it is API, or say in its `package-info.java` that it is not, and add it to the root POM's `soliscode.javadoc.site.excludePackageNames` |
| A helper | package-private, in the package that uses it | No package here is named `internal` yet. In a SolisCode library such a package is not public API, and only its own package tree may use it |
| A test | `src/test/java`, in the same package as the class it tests | Named `*Test` |
| A contract for an interface of this project's own | a test package of its own, such as `com.soliscode.common.test.contract.series` | Uses only the JDK, JUnit, AssertJ, JSpecify, soliscode-test and the library's public main types ([Testing standards](../contributing/testing-standards.md#contracts)) |
| A benchmark | `common-collection/src/test/java`, beside the tests | Named `*Benchmark`, never `*Test` |

## Generated files

Don't edit these by hand, and don't commit them:

| Path | Made by | Made again with |
|---|---|---|
| `target/`, in the root and each module | Maven | `mvn -B verify` |
| `target/site/en/apidocs/`, in the root | The Javadoc tool | `mvn -B site` |
| `.flattened-pom.xml`, in the root and each module | The flatten plugin, for the installed POM | `mvn -B install` |
| `<module>/target/generated-sources/license/THIRD-PARTY.txt` | The licence gate | `mvn -B compile` |
| `common-collection/target/generated-test-sources/` | JMH's annotation processor, from the benchmarks | `mvn -B test-compile` |

Hand-written code never goes in a package named `generated`, `artiogen` or `jmh_generated`: the Javadoc, coverage and architecture gates leave those packages out as generated.

## Dependency rules

```mermaid
flowchart TD
    coll[common-collection] --> core[common-core]
    core --> jdk[the JDK and JSpecify]
    coll -. test scope only .-> test[soliscode-test]
    core -. test scope only .-> test
```

Dependencies point **down only**. The architecture gate fails a package cycle and a use of an `internal` package from outside its tree. This project's own rules, in [architecture.md](../../design/system/architecture.md#2-modules-and-their-dependencies): `common-core` depends on no other module; no main source set depends on soliscode-test; neither module depends on soliscode-quant, which depends on them. The POMs hold the module rules, and a new compile-scope dependency is the maintainer's decision ([dependency-management.md](../../design/reference/dependency-management.md#adding-a-dependency)).

## See also

- [Architecture overview](overview.md)
- [Coding standards](../contributing/coding-standards.md)
