# Release process

## Versioning

From 1.0.0, versions follow semantic versioning, `MAJOR.MINOR.PATCH`. `main` is `1.0-SNAPSHOT`: the POM's version is `${revision}`, and a release sets it with `-Drevision`. A release is one past the highest `vMAJOR.MINOR.*` tag of the series in `revision` (`1.0.0`, then `1.0.1`), and is tagged `vMAJOR.MINOR.PATCH`. A change to public API that breaks callers is the maintainer's decision, and moves the series to the next major (`revision` `2.0-SNAPSHOT`); new public API moves it to the next minor (`1.1-SNAPSHOT`). The task that makes such a change moves `revision` where the series in it has a release already, or is too small a step, and says so under `## Unreleased` ([maven-central.md](../../design/reference/maven-central.md), section 1, decision 4). [RELEASES.md](../../../RELEASES.md) holds the version scheme and says what each release changed; [maven-central.md](../../design/reference/maven-central.md), section 4, has the detail.

The `0.1.N` releases, 0.1.1 to 0.1.7, came before: they were tagged and installed locally, never deployed, and their tags are not counted.

Each release is deployed to Maven Central by hand, from the maintainer's Mac: `com.soliscode:common-core:<version>` and `com.soliscode:common-collection:<version>`, with the root POM `com.soliscode:soliscode-common:<version>` they inherit from. The deploy stops at the Central Portal's validation, and the maintainer publishes it there. A release on Central can never be changed or deleted.

## When to release

A release is made only when the maintainer asks for one, with `/release` in Claude Code (the project's `release` skill, `.claude/skills/release/SKILL.md`), or when a task's acceptance list asks for one. Never just because a task merged.

## Release flow

```mermaid
flowchart LR
    A[Clean main] --> B[scripts/verify.sh]
    B --> C[release.sh]
    C --> D[Release commit and tag v1.0.N]
    D --> E[Push main and the tag]
    E --> G[deploy.sh]
    G --> H[Publish in the Central Portal]
    H --> F[publish-javadoc.sh]
```

## Set up once

A maintainer who deploys needs, on their Mac:

- **A Central Portal user token**, for the namespace `com.soliscode`, in a `<server>` with the id `central` in your Maven settings file. The Portal makes the token (your account, then "Generate User Token"); never commit it, print it, or paste it anywhere else.
- **The signing key** in GnuPG, with its public half on a key server, and its key ID in the property `env.GPG_KEY_ID`, set by an active profile in your Maven settings file. The parent's profile `soliscode-publish` signs with `--pinentry-mode loopback`, so `gpg` must sign without a prompt, and a deploy run in the background cannot answer one. Keep the key's passphrase in the macOS Keychain item `maven-gpg-passphrase`, and the deploy is given it as `MAVEN_GPG_PASSPHRASE` (below).
- `gh`, logged in, for the Javadoc ([CI and the Javadoc site](ci-cd.md)).

Nothing in this repository, and no script, reads, prints or changes the Maven settings file.

## Checklist

### Prepare

- [ ] You are on `main`, with a clean working copy (`git status --porcelain` prints nothing), and no other build running. Save anything an editor changed as a patch, restore it, and apply the patch after the release.
- [ ] The git hooks are installed (`git config core.hooksPath` says `scripts/git-hooks`): the release commit runs the pre-commit hook.
- [ ] The tags are fetched: `git fetch --tags origin`.
- [ ] At least one task has merged since the last release tag: `git log --first-parent --oneline $(git tag --list 'v[0-9]*' --sort=-v:refname | head -1)..HEAD` lists one.
- [ ] `scripts/verify.sh` is green for this tree. `release.sh` refuses a tree without a green record. A task branch's run counts when the squash merge's tree is the branch's; otherwise run it once on `main`.
- [ ] `mvn -B soliscode-performance:release-check`, from the root, passes. It names `common-collection` when its last passing full run no longer counts, after a change under `src/main/` in either module, and then the release needs a full run on `main` first, `mvn -B -pl common-collection -am soliscode-performance:run`, about 10 minutes on a quiet machine ([the parent's release check](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/03-gates/performance.md#the-release-check), and [build-and-test.md](../../design/reference/build-and-test.md#the-release-check)). A run that fails, or is `NOT CHECKED`, stops the release; a baseline is changed only with the maintainer's approval. `release.sh` runs the check too, and stops before it builds anything if it fails.
- [ ] The release's changes are written as Markdown bullets, without a heading, in a file **outside** the repository, in the style of `RELEASES.md`'s entries, grouped by task. The script does not carry the bullets under `## Unreleased` in `RELEASES.md` into the entry, it replaces them: copy every one into the file, then add what they miss, and write "None." if nothing a user sees changes.
- [ ] [Upgrading](../../user-guide/upgrading.md) says what a user must do for each breaking change, and `revision` is in the series the changes need: a break needs the next major, new public API the next minor.

### Release

- [ ] Run:

  ```sh
  scripts/release/release.sh --changes <file> --trailer "Co-Authored-By: …"
  ```

  `--trailer` is optional, and may be given more than once. The script takes the series from `revision`, picks the version, checks the green record and the performance record, builds and installs it from clean (`-Drevision=1.0.N`, the tests' results taken from the record), writes its entry in `RELEASES.md` from the changes file, in place of everything under `## Unreleased`, and leaves an empty `## Unreleased` above it, commits `Release 1.0.N`, and makes the annotated tag `v1.0.N`. It counts the tags `origin` has as well as the local ones, and refuses, before it builds anything, when `origin` has a tag of the series this clone lacks (run `git fetch --tags` then), or this clone has one `origin` lacks (push it if it is a release, or delete it with `git tag -d`). It pushes nothing. The tag is not signed; the artifacts the deploy uploads are. [build-and-test.md](../../design/reference/build-and-test.md#releasesh) says what each step does, and what the script does when one fails.
- [ ] Push `main` and the tag: `git push origin main`, then `git push origin refs/tags/v1.0.N`. The deploy and the Javadoc both need the tag on GitHub. If the push of `main` is refused, `origin` has moved on and the release was made on a stale `main`: stop, and don't deploy or publish until `main` is reconciled and pushed.

### Deploy to Maven Central

- [ ] With the maintainer's go-ahead, run, in the background:

  ```sh
  MAVEN_GPG_PASSPHRASE=$(security find-generic-password -s maven-gpg-passphrase -w) scripts/release/deploy.sh 1.0.N
  ```

  The passphrase comes from the macOS Keychain, since a deploy in the background cannot answer `gpg`'s prompt. Without the Keychain item, check that `gpg` signs without a prompt first (`echo test | gpg --batch --pinentry-mode loopback --clearsign > /dev/null`), and run `scripts/release/deploy.sh 1.0.N` alone.

  It refuses unless the tag `v1.0.N` is here and on `origin` at the same commit, the tag's commit changes only `RELEASES.md` from its parent, and a green record of `scripts/verify.sh` exists for the tree the release was made from. It builds the tag's commit in a temporary worktree, with `-Drevision=1.0.N` and the parent's profile `soliscode-publish`, running the full suite and every gate again, signs the artifacts, and uploads them to the Central Portal. It then checks the bundle it uploaded: the root POM, and each module's POM, jar, sources jar and Javadoc jar, each with its signature, and nothing else. It stops at the Portal's validation; it publishes nothing. Run no other build, and make no commit, until it ends.
- [ ] Open https://central.sonatype.com/publishing/deployments, and check the deployment `com.soliscode 1.0.N`: the root POM, each module's four files, their signatures, and the POMs' metadata. Then **Publish** it, or **Drop** it if anything is wrong. Once published, it reaches Maven Central after a while, and can never be changed or deleted.

A failed deploy does not undo the release: the tag stands. If the cause is outside the tagged tree (the network, the Portal, the key, the token), fix it and run the deploy again. If it is in the tree (the POM's metadata, the bundle), the tag cannot change: Drop any deployment, fix it on `main`, and release the next patch; the unpublished version's entry in `RELEASES.md` gets a line saying it was never on Central, and why. The version the user pages name (`README.md`, the user guide's `README.md`, `installation.md` and `upgrading.md`) moves to the new release with it. `scripts/release/deploy.sh --dry-run <next version>`, from a clean branch whose tree has a green record, uploads `HEAD` as the next version for the Portal's validation alone: Drop that deployment, never Publish it. [maven-central.md](../../design/reference/maven-central.md), section 5, has the detail.

The scripts have their own tests, `scripts/tests/test-release.sh` and `scripts/tests/test-deploy.sh`, which run `release.sh` and `deploy.sh` against stubs in scratch repositories; run them after a change to either script.

### Publish the Javadoc

Only once you have clicked **Publish** for the deployment: after a Drop or a failed deploy, stop here, so that the Javadoc of a version not on Maven Central never becomes `/latest/`.

- [ ] Run:

  ```sh
  scripts/publish-javadoc.sh 1.0.N
  ```

  It builds the release's Javadoc in a worktree of its tag (`mvn -B -Drevision=1.0.N -DskipTests -Dmaven.test.skip.exec=true package site`), running none of the tests, which the release ran already, stores it on the tag's GitHub release, and starts the Pages workflow, whose one job runs on GitHub's runner and puts the newest stored versions into the site (three, or the root POM's `soliscode.javadoc.site.versions`), refusing a site too large for GitHub Pages. Then it checks the site. Run no other build, and make no commit, until it ends: the git hooks start Maven. It needs `gh`, logged in, `zip`, `curl` and `python3` ([CI and the Javadoc site](ci-cd.md)). The workflow runs on the repository's default branch as GitHub has it, `main`, and reads `.github/workflows/pages.yml` from there, so push `main` first. In Claude Code, the `release` skill runs it in the background.
- [ ] Open `https://soliscode.github.io/soliscode-common/1.0.N/` and `https://soliscode.github.io/soliscode-common/latest/`. The script prints the site's address.

A failed publish does not undo the release: the tag and the deployed artifacts stand. Run the script again; it skips a version already stored. `scripts/publish-javadoc.sh --check 1.0.N` prints what the project's settings let it publish, and changes nothing. [CI and the Javadoc site](ci-cd.md) has the detail.

### After the release

- [ ] Check that `## Unreleased` in `RELEASES.md` is empty again, and the new entry is right.
- [ ] Check that `https://repo1.maven.org/maven2/com/soliscode/common-collection/1.0.N/` and `.../common-core/1.0.N/` list the release, once Central has it.
- [ ] Tell the libraries that depend on SolisCode Common, [soliscode-quant](https://github.com/soliscode/soliscode-quant) among them, that the release is out.
- [ ] The user guide's [Installation](../../user-guide/getting-started/installation.md) page names the newest release, and the parent version it is built on: update it, the [README](../../../README.md)'s dependency and `common-core` coordinates, the user guide's `README.md`, `upgrading.md`, and the other pages that name the newest release, for the new one. This is the first task after the release: the release's commit may change only `RELEASES.md`.
- [ ] Once that task is on `main`, and with the user's word, deploy the website, whose landing page names the newest release in `RELEASES.md`: in `site/`, `npm ci && npm run deploy`, then open <https://soliscode.com/soliscode-common/> and check the version it shows, a guide page and a missing page. Not before Central has the release and the version has moved: until then the website's build fails on the version, as it should. [`site/README.md`](../../../site/README.md), "When to deploy", has the detail.

## No release branches, and no rollback

There are no release branches and no back-ported fixes. A fault in a release is fixed on `main`, and ships in the next release. A release is never withdrawn: its tag stays, and Maven Central keeps what was published. The artifacts are signed with the maintainer's GPG key; there is no SBOM or provenance step.

## See also

- [CI and the Javadoc site](ci-cd.md)
- [RELEASES.md](../../../RELEASES.md)
- [maven-central.md](../../design/reference/maven-central.md), the design of the deploy
- [Moving to a new release](https://github.com/soliscode/soliscode-parent/blob/v1.1.0/docs/guide/05-new-release.md), in the parent's guide, for moving `<parent>`; [CLAUDE.md](../../../CLAUDE.md), "Moving the pin", for the places this project names the parent's release
