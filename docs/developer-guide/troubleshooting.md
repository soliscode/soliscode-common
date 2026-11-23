# Troubleshooting the development environment

## First steps

```sh
java -version              # 25
mvn -version               # 3.9 or later
mvn -B clean
scripts/verify.sh
```

## Setup

### Maven cannot find `com.soliscode:soliscode-parent:0.1.14`

**Cause:** the parent is not in `~/.m2`. No SolisCode release is deployed before 1.0.0.
**Fix:** install it as its guide says, in [Installing a release on another machine](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.14/docs/guide/08-maintainers.md#installing-a-release-on-another-machine).

### Maven cannot find `com.soliscode:soliscode-test:0.1.6`

**Cause:** soliscode-test is not in `~/.m2`. The tests need it, so every build that compiles them does too.
**Fix:** install it from its tag `v0.1.6`, as [Development environment](getting-started/dev-environment.md#local-setup) says.

### `verify.sh` refuses to run

**Cause:** `MAVEN_ARGS` is set, or a `-D` is set in `MAVEN_OPTS`, `JAVA_TOOL_OPTIONS`, `_JAVA_OPTIONS` or `JDK_JAVA_OPTIONS`, which would change the build without showing it.
**Fix:** unset the variable it names, and run it again.

## Build

### A gate fails the build

**Cause:** the code breaks one of the parent's rules.
**Fix:** find the gate's message in the output. The parent's [Troubleshooting](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.14/docs/guide/06-troubleshooting.md) page explains each one, and how to fix it. Don't turn the gate off: there is no switch that does, and the build refuses a change to a gate.

### `mvn validate` cannot resolve a sibling module

**Cause:** `common-collection`'s licence check needs the jar of `common-core`, which `validate` has not built.
**Fix:** run `mvn -B compile` instead ([the parent's page](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.14/docs/guide/06-troubleshooting.md#mvn-validate-cannot-resolve-a-sibling-module)).

### The pre-commit hook fails, or two builds clash

**Cause:** the hook starts Maven. Two Maven builds at once share `target/` and `~/.m2`, and break each other.
**Fix:** wait for the other build to end, then commit again.

### The pre-commit hook refuses a commit with unstaged changes

**Cause:** Maven builds the working copy, so the hook refuses a commit that leaves a file under `pom.xml`, `.mvn/` or a module unstaged or untracked: the build would vouch for something the commit lacks.
**Fix:** stage the file by name, or move it out of the way, and commit again ([build-and-test.md](../design/reference/build-and-test.md#git-hooks)).

### `common-collection` does not see a change to `common-core`

**Cause:** a build of `common-collection` alone (`-pl common-collection` without `-am`) uses the `common-core` last installed in `~/.m2`.
**Fix:** add `-am`, or install `common-core` first with the install gate, `mvn -B -Djacoco.check.skip=true -DskipTests install`.

### The benchmarks fail in `common-core` or the root

**Cause:** without `-pl common-collection`, the `soliscode-benchmark` execution runs in every module, and JMH is only on `common-collection`'s class path.
**Fix:** run it as [Running tests](getting-started/running-tests.md#benchmarks) says: the install gate first, then `-pl common-collection`.

## Tests

### `-Dtest` fails with "No tests matching pattern"

**Cause:** a module with no test of that name fails.
**Fix:** add `-pl <module>`, or `-Dsurefire.failIfNoSpecifiedTests=false` ([Running tests](getting-started/running-tests.md#running-a-subset)).

### The build refuses Surefire's `argLine`

**Cause:** a plain `<argLine>` in Surefire's configuration would replace JaCoCo's agent, and the coverage check would then pass without measuring anything. The build refuses one at `validate`.
**Fix:** put extra JVM flags in the `argLine` property, or after `@{argLine}` ([the parent's page](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.14/docs/guide/04-everyday-work.md#extra-jvm-flags-for-your-tests)).

## Docs build

### `mvn -B site` ends in `BUILD FAILURE` in `common-core`

**Cause:** each module's `src/site/site.xml`, from soliscode-quant, names a site skin the parent's site plugin cannot use. #51 fixes it.
**Fix:** none needed to read the Javadoc: the root's `target/site/en/apidocs/` is written before the failure, and holds both modules.

### A class or method is missing from the API reference

Check that it is public or protected, and has a comment. See [Documentation standards](contributing/documentation.md#the-api-reference). Build the Javadoc with `mvn -B site`, and look in `target/site/en/apidocs/`.

## Still stuck?

Ask in an [issue](https://gitlab.com/soliscode/soliscode-common/-/issues), with the output of `java -version`, `mvn -version` and the failing build.

## See also

- [Development environment](getting-started/dev-environment.md)
- [Building](getting-started/building.md)
