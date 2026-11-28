# Release process

## Versioning

Before 1.0.0, a release is `0.1.N`: one past the highest `v0.1.*` tag. `main` is always `0.1-SNAPSHOT`. The POM's version is `${revision}`, and a release sets it with `-Drevision`. A release may break the public API, by the maintainer's decision since 0.1.1; [RELEASES.md](../../../RELEASES.md) says what each one changed, and has the version scheme.

Nothing is deployed to a remote repository before 1.0.0. A release is installed into the local Maven repository of the machine that made it, as `com.soliscode:common-core:0.1.N` and `com.soliscode:common-collection:0.1.N`, with the root POM `com.soliscode:soliscode-common:0.1.N` they inherit from, and tagged. Others build it from its tag ([Installation](../../user-guide/getting-started/installation.md)).

## When to release

A release is made only when the maintainer asks for one, with `/release` in Claude Code (the project's `release` skill, `.claude/skills/release/SKILL.md`), or when a task's acceptance list asks for one. Never just because a task merged.

## Release flow

```mermaid
flowchart LR
    A[Clean main] --> B[scripts/verify.sh]
    B --> C[release.sh]
    C --> D[Release commit and tag v0.1.N]
    D --> E[Push main and the tag]
    E --> F[publish-javadoc.sh]
```

## Checklist

### Prepare

- [ ] You are on `main`, with a clean working copy (`git status --porcelain` prints nothing), and no other build running. Save anything an editor changed as a patch, restore it, and apply the patch after the release.
- [ ] The git hooks are installed (`git config core.hooksPath` says `scripts/git-hooks`): the release commit runs the pre-commit hook.
- [ ] At least one task has merged since the last tag: `git log --first-parent --oneline $(git describe --tags --abbrev=0 --match 'v0.1.*')..HEAD` lists one.
- [ ] `scripts/verify.sh` is green for this tree. `release.sh` refuses a tree without a green record. A task branch's run counts when the squash merge's tree is the branch's; otherwise run it once on `main`.
- [ ] `mvn -B soliscode-performance:release-check`, from the root, passes. It names `common-collection` when its last passing full run no longer counts, after a change under `src/main/` in either module, and then the release needs a full run on `main` first, `mvn -B -pl common-collection -am soliscode-performance:run`, about 10 minutes on a quiet machine ([the parent's release check](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.19/docs/guide/03-gates/performance.md#the-release-check), and [build-and-test.md](../../design/reference/build-and-test.md#the-release-check)). A run that fails, or is `NOT CHECKED`, stops the release; a baseline is changed only with the maintainer's approval. `release.sh` runs the check too, and stops before it builds anything if it fails.
- [ ] The release's changes are written as Markdown bullets, without a heading, in a file **outside** the repository, in the style of `RELEASES.md`'s entries, grouped by task. The script does not carry the bullets under `## Unreleased` in `RELEASES.md` into the entry, it replaces them: copy every one into the file, then add what they miss, and write "None." if nothing a user sees changes.
- [ ] [Upgrading](../../user-guide/upgrading.md) says what a user must do for each breaking change.

### Release

- [ ] Run:

  ```sh
  scripts/release/release.sh --changes <file> --trailer "Co-Authored-By: …"
  ```

  `--trailer` is optional, and may be given more than once. The script picks the version, checks the green record and the performance record, builds and installs it from clean (`-Drevision=0.1.N`, the tests' results taken from the record), writes its entry in `RELEASES.md` from the changes file, in place of everything under `## Unreleased`, and leaves an empty `## Unreleased` above it, commits `Release 0.1.N`, and makes the annotated tag `v0.1.N`. It pushes nothing. The tag is not signed: no SolisCode release is signed before 1.0.0. [build-and-test.md](../../design/reference/build-and-test.md#releasesh) says what each step does, and what the script does when one fails.
- [ ] Push `main` and the tag, so that GitLab has the release commit and its tag before its Javadoc is published, and others can build the release from its tag: `git push origin main`, then `git push origin v0.1.N`.

### Publish the Javadoc

- [ ] Run:

  ```sh
  scripts/publish-javadoc.sh 0.1.N
  ```

  It builds the release's Javadoc in a worktree of its tag (`mvn -B -Drevision=0.1.N -DskipTests -Dmaven.test.skip.exec=true package site`), running none of the tests, which the release ran already, stores it in the project's package registry, and starts the Pages pipeline, whose one job runs on this Mac and puts the newest stored versions into the site (three, or the root POM's `soliscode.javadoc.site.versions`), refusing a site too large for GitLab Pages. Then it checks the site. It needs `glab`, logged in, `zip`, `curl` and `python3` 3.11 or later, and the runner its job runs on: `gitlab-runner` and Docker, with the runner registered once on this Mac ([CI and the Javadoc site](ci-cd.md)). The pipeline runs on the project's default branch as GitLab has it, `main`, and reads `.gitlab-ci.yml` from there, so push `main` first. In Claude Code, the `release` skill runs it in the background.
- [ ] Open `https://soliscode.gitlab.io/soliscode-common/0.1.N/` and `https://soliscode.gitlab.io/soliscode-common/latest/`, signed in to GitLab as a member: the site is for members only while the project is private. The script prints the site's address.

A failed publish does not undo the release: the tag and the installed artifacts stand. Run the script again; it skips a version already stored. `scripts/publish-javadoc.sh --check 0.1.N` prints what the project's settings let it publish, and changes nothing. [CI and the Javadoc site](ci-cd.md) has the detail.

### After the release

- [ ] Check that `## Unreleased` in `RELEASES.md` is empty again, and the new entry is right.
- [ ] Tell the libraries that depend on SolisCode Common, [soliscode-quant](https://gitlab.com/soliscode/soliscode-quant) among them, that the release is out.
- [ ] The user guide's [Installation](../../user-guide/getting-started/installation.md) page names the newest release, and the parent and soliscode-test versions it needs: update it, the [README](../../../README.md)'s dependency and `common-core` coordinates, and the other pages that name the newest release, for the new one.

## No release branches, and no rollback

There are no release branches and no back-ported fixes. A fault in a release is fixed on `main`, and ships in the next release. A release is never withdrawn: its tag stays. There is no signing, SBOM or provenance step before 1.0.0.

## See also

- [CI and the Javadoc site](ci-cd.md)
- [RELEASES.md](../../../RELEASES.md)
- [Moving to a new release](https://gitlab.com/soliscode/soliscode-parent/-/blob/v0.1.19/docs/guide/05-new-release.md), in the parent's guide, for moving `<parent>`; [CLAUDE.md](../../../CLAUDE.md), "Moving the pin", for the places this project names the parent's release
