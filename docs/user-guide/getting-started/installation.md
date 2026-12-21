# Installation

## Requirements

| Requirement | Version | Notes |
|---|---|---|
| Java | 25 | A JDK on the `PATH` |
| Maven | 3.9 or later | |
| Operating system | macOS or Linux | |

## Install

SolisCode Common is on Maven Central from 1.0.0 on. 1.0.0 is coming and not yet published: until it is, the newest release is 0.1.7, which is not on Central, so build it locally: install `com.soliscode:soliscode-parent` 0.1.17 and `com.soliscode:soliscode-test` 0.1.6 from their tags (`v0.1.17` of soliscode-parent, `v0.1.6` of soliscode-test, each with `mvn -B -Drevision=<version> install`), then `git checkout v0.1.7` here and `mvn -B -Drevision=0.1.7 install` ([the tag's installation page](https://github.com/soliscode/soliscode-common/blob/v0.1.7/docs/user-guide/getting-started/installation.md) shows how, for 0.1.5's versions; clone from GitHub where it names GitLab). From 1.0.0 there is nothing to build or install yourself: add the dependency, and Maven downloads it, with what it needs, the first time a build uses it.

### Add it to your POM

```xml
<dependency>
  <groupId>com.soliscode</groupId>
  <artifactId>common-collection</artifactId>
  <version>1.0.0</version>
</dependency>
```

There are two modules. Add the one you need:

| Module | What it is for | Brings with it |
|---|---|---|
| `com.soliscode:common-collection` | The collections and views: sorted lists, series, maps keyed by `int`, typed maps, identity sets, the views, and the operations on iterables, iterators, lists, sets and arrays | `common-core` and JSpecify |
| `com.soliscode:common-core` | The building blocks alone: `Preconditions`, `Predicates`, `Initializer`, the builder interfaces, `MutableBoolean` and `MutableInteger`, `ObjectProxy` | JSpecify |

The only outside dependency is [JSpecify](https://jspecify.dev/) 1.0.1, its nullness annotations, at compile scope.

On the module path, the jars are the modules `com.soliscode.common.core` and `com.soliscode.common.collection`: write `requires com.soliscode.common.collection;` in your `module-info.java`, which reads `common-core` too. Each exports only its public API: the packages of the views' implementations, under `com.soliscode.common.collection.view`, are not exported ([API reference](../reference/api.md#stability-and-versioning)). Both read JSpecify transitively, where it is resolved: to use its annotations, add `requires static org.jspecify;` or put JSpecify on the module path. On the class path there is nothing to do.

### If your project builds on the SolisCode parent

SolisCode Common 1.0.0 is built on the SolisCode parent, `com.soliscode:soliscode-parent`, 1.1.0, which Maven downloads from Maven Central with it: the root POM `com.soliscode:soliscode-common`, which the modules inherit from, names it. Your project need not use the parent, and if it does, any release of it will do: the libraries bring only JSpecify, at the version the parent manages in each of its releases from 0.1.2 to 1.1.0 (1.0.1), so the parent's enforcer, which refuses a dependency managed to a version older than another one asks for ([the parent's enforcer page](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/enforcer.md#a-dependency-older-than-another-one-needs)), has nothing to refuse. A parent before 1.1.0 is not on Maven Central, so it resolves only where it was installed.

### From source

To build `main` rather than a release, see [Building](../../developer-guide/getting-started/building.md) in the developer guide. `main` installs into your local Maven repository as `1.0-SNAPSHOT`.

## Verify the installation

```sh
mvn -B dependency:tree -Dincludes=com.soliscode
```

It lists `common-collection`, at the version in your POM, and `common-core` under it:

```text
[INFO] \- com.soliscode:common-collection:jar:1.0.0:compile
[INFO]    \- com.soliscode:common-core:jar:1.0.0:compile
```

## Uninstall

Remove the dependency from your POM. Maven keeps the jars it downloaded in your local Maven repository, where they do no harm.

## See also

- [First steps](first-steps.md)
- [Troubleshooting](../troubleshooting.md#installation)
