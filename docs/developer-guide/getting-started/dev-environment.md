# Setting up the development environment

## Required tools

| Tool | Version | Purpose |
|---|---|---|
| Git | any recent version | Version control |
| Java | 25, a JDK on the `PATH` | Compiler and runtime. The build refuses an older one |
| Maven | 3.9 or later | The build. The build refuses an older one |
| macOS or Linux | | The scripts are Bash |
| [Claude Code](https://claude.com/claude-code) | | Optional. The task workflow and the reviews use it, with the SolisCode plugin (below) |
| [`gh`](https://cli.github.com/), the GitHub command line | any recent version | Optional. The task workflow reads and updates the issues with it, and `scripts/publish-javadoc.sh` needs it, logged in |
| Node, with `npm` | 22.23.4 or later | Only for the website, `site/` (#64): to build it, and for a maintainer to deploy it ([`site/README.md`](../../../site/README.md)). The libraries' build needs Java and Maven alone |
| GnuPG (`gpg`) | any recent version | Only for a maintainer who deploys a release to Maven Central: it signs the artifacts ([Release process](../maintainers/release-process.md#set-up-once)) |

## Local setup

1. Nothing to do for the SolisCode parent: since 1.1.0 it is on Maven Central, and the first build downloads the version `pom.xml`'s `<parent>` names, 1.1.0, into your local Maven repository, with the parent's other artifacts the build uses: `soliscode-build-tools`, `soliscode-architecture`, `soliscode-performance-api` and `soliscode-performance-maven-plugin`, each at 1.1.0.
2. Nothing to do for `com.soliscode:soliscode-test` either: the tests use 1.0.0, which `soliscode-test.version` in the root `pom.xml` names, and Maven downloads it from Maven Central. The libraries use it at test scope only, but the build runs the tests, so it needs it. Every other dependency comes from Maven Central too ([dependency-management.md](../../design/reference/dependency-management.md)).
3. Clone this repository, and install its git hooks:

   ```sh
   git clone git@github.com:soliscode/soliscode-common.git
   cd soliscode-common
   scripts/install-git-hooks.sh
   ```

   The project is public: anyone can clone it, over HTTPS (`https://github.com/soliscode/soliscode-common.git`) or, with a GitHub key, over SSH as above. The hooks run when you commit and push. The pre-commit hook compiles the modules a commit changes, with the modules they need and those that need them (all of them for a change to the root `pom.xml` or `.mvn/`), which runs the gates that come before the tests. The pre-push hook refuses a push to `main` of a commit that skipped it. [build-and-test.md](../../design/reference/build-and-test.md#git-hooks) has the detail.

## The SolisCode plugin for Claude Code

If you use Claude Code, the task workflow, the reviewers and the shared rules come from the `soliscode` plugin, pinned to the parent's release in `.claude/settings.json`. Install it once, from the repository's root, then restart Claude Code:

```sh
claude plugin marketplace add https://github.com/soliscode/soliscode-parent.git#v1.1.0
claude plugin install soliscode@soliscode-1.1.0 --scope project
```

[CLAUDE.md](../../../CLAUDE.md), "Claude Code setup", says what the plugin gives, and how the pin moves with `<parent>`.

## Verify your setup

```sh
scripts/verify.sh
```

It runs the full build from clean, with every gate. It should end with a line that starts `verify.sh: green.`, and it records the green build for the tree, which a release needs. If not, see [Troubleshooting](../troubleshooting.md).

## Editor setup

- Import the project as a Maven project, from the root `pom.xml`, so that the editor sees both modules. The editor takes the Java version and the dependencies from the POMs.
- The Checkstyle rules are `soliscode/checkstyle.xml` in the jar `com.soliscode:soliscode-build-tools`, at the parent's version, in your local Maven repository. An editor's Checkstyle plugin can read them from there. The build is what counts.
- Lines are at most 120 characters, and every Java file starts with the copyright header ([Coding standards](../contributing/coding-standards.md#the-copyright-header)). There is no formatter configuration: match the code around yours.

## Environment variables

Don't set a `-D` in `MAVEN_OPTS`, `JAVA_TOOL_OPTIONS`, `_JAVA_OPTIONS` or `JDK_JAVA_OPTIONS`, and leave `MAVEN_ARGS` unset. They would change the build without showing it, and `scripts/verify.sh`, `scripts/release/release.sh` and `scripts/release/deploy.sh` refuse to run with them set.

**Never commit a secret**, and never print or change your Maven settings file, which may hold credentials, such as a maintainer's Central Portal token.

## See also

- [Building](building.md)
- [Troubleshooting the development environment](../troubleshooting.md)
