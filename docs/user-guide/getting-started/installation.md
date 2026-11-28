# Installation

## Requirements

| Requirement | Version | Notes |
|---|---|---|
| Java | 25 | A JDK on the `PATH` |
| Maven | 3.9 or later | |
| Operating system | macOS or Linux | |
| Git | any recent version | To check out the release you install |

## Install

Before 1.0.0, no SolisCode release is deployed to a remote repository. You build each one from its tag and install it into your local Maven repository, `~/.m2/repository`. Do it in this order, since each build needs the ones before it.

### 1. The SolisCode parent

SolisCode Common 0.1.5 builds on the SolisCode parent 0.1.9. Install the parent at its tag `v0.1.9`, as its guide says in [Installing a release on another machine](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.19/docs/guide/08-maintainers.md#installing-a-release-on-another-machine).

### 2. The SolisCode libraries it depends on

SolisCode Common 0.1.5 uses these SolisCode libraries, its tests' included: the install runs the tests, so a library they use, such as soliscode-test, must be installed too. Install each one the same way as step 3, from its own repository, at the version shown:

| Library | Version | Repository |
|---|---|---|
| `com.soliscode:soliscode-test` | 0.1.5 | `https://gitlab.com/soliscode/soliscode-test` |

Your own code never depends on soliscode-test: the libraries use it at test scope only.

### 3. SolisCode Common

```sh
git clone https://gitlab.com/soliscode/soliscode-common.git soliscode-common
cd soliscode-common
git checkout v0.1.5
mvn -B -Drevision=0.1.5 install
```

The POM at a tag says `0.1-SNAPSHOT`. `-Drevision=0.1.5` gives the build the release's own version, so that it installs `0.1.5`. The build runs every test and gate first, and takes a few minutes. It installs both modules, `common-core` and `common-collection`, and the root POM `com.soliscode:soliscode-common` they inherit from.

If the project is private, you need to be a member of it. Clone it over SSH instead, with your GitLab key: `git clone git@gitlab.com:soliscode/soliscode-common.git soliscode-common`.

### 4. Add it to your POM

```xml
<dependency>
  <groupId>com.soliscode</groupId>
  <artifactId>common-collection</artifactId>
  <version>0.1.5</version>
</dependency>
```

There are two modules. Add the one you need:

| Module | What it is for | Brings with it |
|---|---|---|
| `com.soliscode:common-collection` | The collections and views: sorted lists, series, maps keyed by `int`, typed maps, identity sets, the views, and the operations on iterables, iterators, lists, sets and arrays | `common-core` and JSpecify |
| `com.soliscode:common-core` | The building blocks alone: `Preconditions`, `Predicates`, `Initializer`, the builder interfaces, `MutableBoolean` and `MutableInteger`, `ObjectProxy` | JSpecify |

The only outside dependency is [JSpecify](https://jspecify.dev/) 1.0.1, its nullness annotations, at compile scope.

On the module path, the jars are the automatic modules `com.soliscode.common.core` and `com.soliscode.common.collection`: write `requires com.soliscode.common.collection;` in your `module-info.java`. On the class path there is nothing to do.

### From source

To build `main` rather than a release, see [Building](../../developer-guide/getting-started/building.md) in the developer guide.

## Verify the installation

```sh
ls ~/.m2/repository/com/soliscode/common-collection/0.1.5/
```

It lists the installed jar and POM, beside Maven's own bookkeeping file:

```text
_remote.repositories
common-collection-0.1.5.jar
common-collection-0.1.5.pom
```

`~/.m2/repository/com/soliscode/common-core/0.1.5/` holds `common-core`'s, in the same way.

## Uninstall

```sh
rm -rf ~/.m2/repository/com/soliscode/common-core/ ~/.m2/repository/com/soliscode/common-collection/ ~/.m2/repository/com/soliscode/soliscode-common/
```

That removes every version you installed. The clone you built it from stays where you made it; delete it too if you no longer need it.

## See also

- [First steps](first-steps.md)
- [Troubleshooting](../troubleshooting.md#installation)
