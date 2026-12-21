# SolisCode Common user guide

This guide is for **Java developers** who want to use SolisCode Common's two libraries in their own code: `common-core`, small building blocks (argument checks, lazy initialisation, builders, mutable holders), and `common-collection`, collections the JDK does not have (sorted lists, series, maps keyed by `int`, typed maps, identity sets, and views that filter, map, reverse or lock a collection without copying it). It assumes you know Java and Maven, and the `java.util` collection interfaces (`List`, `NavigableMap`, `ConcurrentMap`) the libraries implement.

> It describes `main`, which becomes 1.0.0, the first release on Maven Central (coming, not yet published; the newest release until then is 0.1.7); [Upgrading](upgrading.md) says what changed.

## How this guide is organised

The guide follows the [Diátaxis](https://diataxis.fr/) framework. Each part answers a different kind of question:

| Part | Use it when you want to… | Style |
|---|---|---|
| [Getting started](getting-started/installation.md) | **learn** by doing | Guided lessons, start to finish |
| [How-to guides](how-to/README.md) | **do** a specific task | Recipes for one goal each |
| [Reference](reference/api.md) | **look up** exact details | Complete, short, structured |
| [Concepts](concepts/README.md) | **understand** how and why | Discussion and background |

## Contents

### Getting started
1. [Installation](getting-started/installation.md)
2. [First steps](getting-started/first-steps.md)
3. [Next steps](getting-started/next-steps.md)

### How-to guides
See the [how-to index](how-to/README.md).

### Reference
- [API reference](reference/api.md) (the Javadoc)
- [Error messages](reference/errors.md)

The libraries have no configuration file, system properties or command-line interface: everything is set in code, through constructors and factory methods.

### Concepts
See the [concepts index](concepts/README.md).

### Other
- [Troubleshooting and FAQ](troubleshooting.md)
- [Upgrading](upgrading.md)
- [Glossary](glossary.md)

## See also

- [Documentation home](../README.md)
- [Developer guide](../developer-guide/README.md)
