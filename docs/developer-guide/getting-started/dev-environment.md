# Setting up the development environment

## Required tools

| Tool | Version | Purpose |
|---|---|---|
| Git | any recent version | Version control |
| Java | 25, a JDK on the `PATH` | Compiler and runtime. The build refuses an older one |
| Maven | 3.9 or later | The build. The build refuses an older one |
| macOS or Linux | | The scripts are Bash |
| [Claude Code](https://claude.com/claude-code) | | Optional. The task workflow and the reviews use it, with the SolisCode plugin (below) |
| [`glab`](https://gitlab.com/gitlab-org/cli) | any recent version | Optional. The task workflow reaches GitLab's issues with it, logged in to `gitlab.com` |

## Local setup

1. Install the SolisCode parent at 0.1.17 into your local Maven repository, as its guide says in [Installing a release on another machine](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.17/docs/guide/08-maintainers.md#installing-a-release-on-another-machine). The parent's version is the `<parent>` in `pom.xml`. Its release installs the parent's other artifacts too: `soliscode-build-tools`, `soliscode-architecture`, `soliscode-performance-api` and `soliscode-performance-maven-plugin`, each at 0.1.17.
2. Install `com.soliscode:soliscode-test` 0.1.6, from its tag `v0.1.6` in `https://gitlab.com/soliscode/soliscode-test`, the same way the [user guide's installation page](../../user-guide/getting-started/installation.md#install) installs a release. `main` needs that version, which `soliscode-test.version` in the root `pom.xml` names; the installation page gives the versions a release needs, which may be older. The libraries use soliscode-test at test scope only, but the build runs the tests, so it must be there.
3. Clone this repository, and install its git hooks:

   ```sh
   git clone git@gitlab.com:soliscode/soliscode-common.git
   cd soliscode-common
   scripts/install-git-hooks.sh
   ```

   The hooks run when you commit and push. The pre-commit hook compiles the modules a commit changes, with the modules they need and those that need them (all of them for a change to the root `pom.xml` or `.mvn/`), which runs the gates that come before the tests. The pre-push hook refuses a push to `main` of a commit that skipped it. [build-and-test.md](../../design/reference/build-and-test.md#git-hooks) has the detail.

## The SolisCode plugin for Claude Code

If you use Claude Code, the task workflow, the reviewers and the shared rules come from the `soliscode` plugin, pinned to the parent's release in `.claude/settings.json`. Install it once, from the repository's root, then restart Claude Code:

```sh
claude plugin marketplace add https://gitlab.com/soliscode/soliscode-parent.git#v0.1.17
claude plugin install soliscode@soliscode-0.1.17 --scope project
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

Don't set a `-D` in `MAVEN_OPTS`, `JAVA_TOOL_OPTIONS`, `_JAVA_OPTIONS` or `JDK_JAVA_OPTIONS`, and leave `MAVEN_ARGS` unset. They would change the build without showing it, and `scripts/verify.sh` and `scripts/release/release.sh` refuse to run with them set.

**Never commit a secret**, and never print or change `~/.m2/settings.xml`, which may hold credentials.

## See also

- [Building](building.md)
- [Troubleshooting the development environment](../troubleshooting.md)
