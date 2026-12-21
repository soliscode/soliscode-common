# Issue triage

## Response times

The project sets none. Issues and pull requests are answered as time allows.

## Issue lifecycle

```mermaid
stateDiagram-v2
    [*] --> Planned
    Planned --> InProgress: work starts on a branch
    InProgress --> Blocked: waits for another task
    Blocked --> InProgress: the other task is done
    Planned --> Closed: duplicate or will not do
    InProgress --> Closed: the squash commit reaches main
    Closed --> [*]
```

## Labels

Each open issue has one `workflow::` label, which says its state:

| Label | Meaning |
|---|---|
| `workflow::planned` | Filed, and not started |
| `workflow::in-progress` | Being worked on, on its branch |
| `workflow::blocked` | Waiting for another task, which the issue names (`**Blocked by:** #M`) and links to |

A closed issue is done. The project's other labels are listed in its project file, `.claude/soliscode-project.md`, under "Labels":

| Label | Meaning |
|---|---|
| `module::common-core` | The task touches `common-core` |
| `module::common-collection` | The task touches `common-collection` |
| `area::build` | The build and its gates |
| `area::ai-dev` | The agent instructions, skills and reviewers |
| `fix` | A bug |
| `quality` | A quality improvement |
| `design`, `performance`, `documentation` | A design change, a performance change, a change to the documentation |

The project has no features of its own, so it uses no `feature::` label. On GitHub each label is the repository's own; there are no group labels. Don't put any other label on an issue here: not GitHub's defaults other than `documentation` (`bug`, `enhancement`, `question` and the others), nor `gitlab-placeholder`, which kept the migrated issues' numbers in line with GitLab's. Don't create, rename or delete a label without the maintainer's ask.

## Triage steps

1. Reproduce the problem, or check that it is a clear request.
2. Look for a duplicate. Close the new issue with a link to the old one if there is one.
3. Add `workflow::planned` and the labels that fit from the project file. Title it `T-NNNN: <title>`, from its number.
4. A question: answer it in the issue, and close it when it is answered.
5. A security problem filed in public: ask the reporter to report it privately, delete the issue at once, and follow [Security response](security.md).

## See also

- [Contribution workflow](../contributing/workflow.md)
- [Security response](security.md)
