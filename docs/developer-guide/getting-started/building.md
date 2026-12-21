# Building

Run every command from the repository's root. Run one Maven build at a time: builds share `target/` and `~/.m2`.

## Quick build

```sh
mvn -B verify
```

That is the whole build, with every gate, of both modules: `common-core` first, then `common-collection`, which needs it. Each module's jar is in its own `target/`. The [parent's guide](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/04-everyday-work.md#the-whole-build) shows what its output means. It takes about half a minute ([build-and-test.md](../../design/reference/build-and-test.md#commands) has the measurement).

## Commands

| Command | What it does |
|---|---|
| `scripts/verify.sh` | The full build from clean, recorded. A release needs a green record for the tree it releases. It also checks each jar's module name. Run it before you say a change is done |
| `mvn -B verify` | The same build, not recorded: the full suite, every gate, the pre-release category |
| `mvn -B -P soliscode-merge verify` | The pre-merge category: every gate, and the integration tests not tagged `release`. Here it runs what `mvn -B verify` runs, since there are no integration tests |
| `mvn -B -P soliscode-iterate verify` | The iteration category, after each change: Checkstyle, ErrorProne and NullAway, the unit tests. It installs nothing, and is no gate: a merge needs `scripts/verify.sh` |
| `mvn -B clean` | Removes each `target/` |
| `mvn -B -Djacoco.check.skip=true -DskipTests install` | The install gate: every gate that comes before the tests, with the Javadoc, and both modules installed as `1.0-SNAPSHOT` into `~/.m2`. Quicker than the full build while you work |
| `mvn -B compile` | The gates that run before compiling (the enforcer, Checkstyle and the licence check), then ErrorProne and NullAway. `mvn -B validate` alone fails in `common-collection` when `common-core` is not installed ([Troubleshooting](../troubleshooting.md#mvn-validate-cannot-resolve-a-sibling-module)) |
| `mvn -B -pl <module> -am install` | One module and the modules it needs, with their tests |
| `mvn -B site` | The site, with the root's Javadoc of both modules in `target/site/en/apidocs/` |
| `mvn -B install` | Installs both modules, and the root POM, as `1.0-SNAPSHOT` into `~/.m2`, for another library to try before a release |
| `mvn -B -pl common-collection test-compile exec:exec@soliscode-benchmark` | Runs the JMH benchmarks, apart from the build, after the install gate ([Running tests](running-tests.md#benchmarks)) |
| `mvn -B -pl common-collection -am soliscode-performance:run` | The performance gate, in `common-collection`, the module with a `.performance` file ([Running tests](running-tests.md#the-performance-gate)) |

The [parent's guide](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/04-everyday-work.md#the-commands) lists the commands every SolisCode library shares, with their output. [build-and-test.md](../../design/reference/build-and-test.md#commands) lists this project's.

## What the build needs

The SolisCode parent at 1.1.0, and `com.soliscode:soliscode-test` 1.0.0 for the tests, which Maven downloads from Maven Central ([Development environment](dev-environment.md#local-setup)). The POM's version is `${revision}`, `1.0-SNAPSHOT` unless a release sets it with `-Drevision`.

The parent sets every plugin and the version of each library it manages. Don't add a version of your own for either: the build refuses a change to a gate's plugin, and a managed library is named without a `<version>`. [build-and-test.md](../../design/reference/build-and-test.md#what-this-project-adds) lists what this project adds to the parent's build.

## Build pipeline

The phases where the gates run, as the parent has them, in each module:

```mermaid
flowchart LR
    V[validate: enforcer, Checkstyle, licences] --> C[compile: ErrorProne and NullAway]
    C --> T[test]
    T --> A[prepare-package: architecture rules]
    A --> P[package: the jar]
    P --> R[verify: Javadoc, coverage]
```

`test-compile` also runs JMH's annotation processor on `common-collection`'s benchmarks.

## See also

- [Running tests](running-tests.md)
- [The gates](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/README.md), in the parent's guide
- [build-and-test.md](../../design/reference/build-and-test.md), this project's build and gates
