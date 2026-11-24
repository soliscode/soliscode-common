# SolisCode Common developer guide

This guide is for people who want to **build, change or contribute to** SolisCode Common, and for the maintainers who release it. If you only want to *use* SolisCode Common, see the [User guide](../user-guide/README.md).

SolisCode Common is two libraries, `com.soliscode:common-core` and `com.soliscode:common-collection`, built together under the root POM `com.soliscode:soliscode-common`. It builds on the SolisCode parent, `com.soliscode:soliscode-parent` 0.1.14, which gives it its versions, its plugins and its gates. The [parent's user guide](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.14/docs/guide/README.md) describes them, and this guide links to it rather than repeating it. The design of the libraries is in [`docs/design/`](../design/), and this guide links there too.

## Path for new contributors

```mermaid
flowchart LR
    A[Set up the environment] --> B[Build]
    B --> C[Run the tests]
    C --> D[Read the architecture map]
    D --> E[Pick an issue]
    E --> F[Open a merge request]
```

1. [Set up your environment](getting-started/dev-environment.md)
2. [Build from source](getting-started/building.md)
3. [Run the tests](getting-started/running-tests.md)
4. [Read the architecture overview](architecture/overview.md)
5. Follow the [contribution workflow](contributing/workflow.md)

## Contents

### Getting started
- [Development environment](getting-started/dev-environment.md)
- [Building](getting-started/building.md)
- [Running tests](getting-started/running-tests.md)

### Architecture
- [Overview](architecture/overview.md)
- [Code layout](architecture/code-layout.md)

### Contributing
- [Workflow](contributing/workflow.md)
- [Coding standards](contributing/coding-standards.md)
- [Commit conventions](contributing/commit-conventions.md)
- [Testing standards](contributing/testing-standards.md)
- [Documentation standards](contributing/documentation.md)

### Maintainers
- [Release process](maintainers/release-process.md)
- [CI and the Javadoc site](maintainers/ci-cd.md)
- [Issue triage](maintainers/triage.md)
- [Security response](maintainers/security.md)

### Other
- [Troubleshooting the development environment](troubleshooting.md)

## Getting help

Ask in an [issue](https://gitlab.com/soliscode/soliscode-common/-/issues). There is no forum or chat.

## See also

- [Contributing](../../CONTRIBUTING.md)
- [Documentation home](../README.md)
