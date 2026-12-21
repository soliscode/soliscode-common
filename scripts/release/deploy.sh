#!/usr/bin/env bash
# Copyright 2026 Evan Bergstrom
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

# Deploys a release of soliscode-common to Maven Central, by hand, stopping at the Central Portal's validation
# (docs/design/reference/maven-central.md, section 5). The maintainer then checks the deployment in the Portal and
# clicks Publish, or Drop. From soliscode-test's deploy.sh, with soliscode-parent's check of a bundle of several
# artifacts, for this project's three: the root POM and its two modules.
#
# Usage: scripts/release/deploy.sh [--dry-run] <version>
#   Without --dry-run: deploys the release <version>, from its tag v<version>, which must be here and on origin.
#   With --dry-run: deploys HEAD as <version>, the next, unreleased version, for the Portal's validation alone;
#   the deployment is then dropped.

set -euo pipefail

die() { echo "deploy.sh: $*" >&2; exit 1; }
root=""
work=""
usage="usage: deploy.sh [--dry-run] <version>"
# The artifacts a release deploys: the root POM, which the modules inherit from, and the two modules. The root's
# packaging is pom, so it deploys its POM alone (an empty Javadoc jar is allowed: the profile's Javadoc jar execution
# has no packaging check); each module deploys its jar, sources and Javadoc.
root_pom=soliscode-common
published=(soliscode-common common-core common-collection)

# What the tag's commit may change from the tree the full verify saw: release.sh's own commit.
release_files=(RELEASES.md)

# The Maven command line after -Drevision: the publishing profile, and the lighter categories off by name, as the
# parent's deploy does.
deploy_build=(-B -P 'soliscode-publish,!soliscode-merge,!soliscode-iterate' clean deploy)

# Prints why the version cannot be deployed, or nothing. No major of 0: the v0.1.* history is never deployed.
version_refusal() {
    [[ "$1" =~ ^[1-9][0-9]*\.[0-9]+\.[0-9]+$ ]] || echo "the version '$1' is not MAJOR.MINOR.PATCH with a major of 1 or more"
}

# Prints the commit a tag names on origin, or nothing. git ls-remote gives an annotated tag's peeled commit as <tag>^{}.
remote_tag_commit() {
    local out
    out=$(git ls-remote --tags origin "refs/tags/$1" "refs/tags/$1^{}") || die "cannot read the tags on origin"
    { grep -F "refs/tags/$1^{}" <<< "$out" || grep -F "refs/tags/$1" <<< "$out" || true; } | head -1 | cut -f1
}

# Prints the next release's version, as release.sh finds it from HEAD's POM and this clone's tags, or nothing if
# HEAD's revision is not MAJOR.MINOR-SNAPSHOT.
next_version() {
    local revision series last
    revision=$(git show HEAD:pom.xml | sed -n 's:.*<revision>\(.*\)</revision>.*:\1:p' | head -1)
    [[ "$revision" =~ ^([1-9][0-9]*\.(0|[1-9][0-9]*))-SNAPSHOT$ ]] || return 0   # release.sh's rule
    series="${BASH_REMATCH[1]}"
    last=$(git tag --list "v$series.*" | grep -E "^v${series//./\\.}\.[0-9]+$" | sort -t. -k3,3n | tail -1 || true)
    if [[ -z "$last" ]]; then
        echo "$series.0"
    else
        echo "$series.$(( 10#${last##*.} + 1 ))"   # base 10, as release.sh
    fi
}

# Checks the bundle the plugin staged (step 4), as soliscode-parent's check does: under com/soliscode/ only, and under
# each of the published artifacts only <version>'s files; the root POM's .pom, and each module's POM, jar, sources jar
# and Javadoc jar, each with its signature; the checksums the plugin writes, of each file and each signature, allowed
# and not required; nothing else; and an index.html in each module's Javadoc jar. Directory entries are ignored.
# Prints each problem; succeeds when there is none.
bundle_problems() {
    python3 -I - "$1" "$2" "${published[*]}" "$root_pom" <<'EOF'
import sys, zipfile, io
bundle, version, published, root_pom = sys.argv[1], sys.argv[2], sys.argv[3].split(), sys.argv[4]
problems = []
with zipfile.ZipFile(bundle) as z:
    names = {n for n in z.namelist() if not n.endswith("/")}
    artifacts = {n.split("/")[2] for n in names if n.startswith("com/soliscode/") and n.count("/") >= 3}
    for extra in sorted(artifacts - set(published)):
        problems.append(f"the bundle holds {extra}, which is never deployed")
    for other in sorted(n for n in names if not n.startswith("com/soliscode/")):
        problems.append(f"the bundle holds {other}, outside com/soliscode/")
    for stray in sorted(n for n in names if n.startswith("com/soliscode/") and n.count("/") < 3):
        problems.append(f"the bundle holds {stray}, under no artifact")
    sums = ("", ".md5", ".sha1", ".sha256", ".sha512")
    for a in published:
        base = f"com/soliscode/{a}/{version}/{a}-{version}"
        files = [base + ".pom"]
        if a != root_pom:
            files += [base + ".jar", base + "-sources.jar", base + "-javadoc.jar"]
        for f in files:
            if f not in names:
                problems.append(f"the bundle lacks {f}")
            elif f + ".asc" not in names:
                problems.append(f"the bundle has no signature for {f}")
        optional = [base + "-javadoc.jar"] if a == root_pom else []
        for f in optional:
            if f in names and f + ".asc" not in names:
                problems.append(f"the bundle has no signature for {f}")
        allowed = {f + sig + s for f in files + optional for sig in ("", ".asc") for s in sums}
        for n in sorted(n for n in names if n.startswith(f"com/soliscode/{a}/")):
            if n not in allowed:
                problems.append(f"the bundle holds {n}, which is not one of {a} {version}'s files")
        if a != root_pom and base + "-javadoc.jar" in names:
            with zipfile.ZipFile(io.BytesIO(z.read(base + "-javadoc.jar"))) as j:
                if "index.html" not in j.namelist():
                    problems.append(f"{a}'s Javadoc jar has no index.html: the Javadoc gate's output was not packaged")
for p in problems:
    print(p)
sys.exit(1 if problems else 0)
EOF
}

main() {
    local dry_run="" version=""
    while [[ $# -gt 0 ]]; do
        case "$1" in
            --dry-run) dry_run=yes; shift ;;
            -*) die "unknown option '$1'. $usage" ;;
            *) [[ -z "$version" ]] || die "$usage"; version=$1; shift ;;
        esac
    done
    [[ -n "$version" ]] || die "$usage"
    local why
    why=$(version_refusal "$version")
    [[ -z "$why" ]] || die "$why"

    # 1. Nothing from the environment may change the build, no other build runs, and gpg is there to sign.
    [[ -z "${MAVEN_ARGS:-}" ]] || die "MAVEN_ARGS is set (its value is not shown); Maven would add it to the build. Unset it."
    local var
    for var in MAVEN_OPTS JAVA_TOOL_OPTIONS _JAVA_OPTIONS JDK_JAVA_OPTIONS; do
        [[ "${!var:-}" != *-D* ]] || die "$var sets a property (its value is not shown), which the JVM passes to Maven and could change the build. Unset it."
    done
    if pgrep -f org.codehaus.plexus.classworlds.launcher.Launcher > /dev/null; then
        die "another Maven build is running; builds share the local repository. Wait for it."
    fi
    command -v gpg > /dev/null || die "gpg is not on the PATH; the profile soliscode-publish signs with it"

    local tag commit verified_tree
    root=$(git rev-parse --show-toplevel)
    cd "$root"
    # shellcheck source=../lib/records.sh
    source "$root/scripts/lib/records.sh"
    tag="v$version"
    if [[ -n "$dry_run" ]]; then
        [[ -z "$(git status --porcelain)" ]] || die "the working copy is not clean (git status); a dry run builds HEAD"
        ! git rev-parse -q --verify "refs/tags/$tag" > /dev/null \
            || die "$tag exists: a dry run is for the next, unreleased version, so that it never installs a branch's build under a released one"
        local next
        next=$(next_version)
        [[ -n "$next" ]] || die "the revision in HEAD's POM is not MAJOR.MINOR-SNAPSHOT, so there is no next release to dry-run"
        # The next version is read from this clone's tags, so each of the series must be on origin too.
        local remote_refs series_tag series_re_part
        series_re_part=${next%.*}
        series_re_part=${series_re_part//./\\.}
        remote_refs=$(git ls-remote --tags origin) || die "cannot read the tags on origin"
        while read -r series_tag; do
            [[ -n "$series_tag" ]] || continue
            grep -qE "[[:space:]]refs/tags/${series_tag//./\\.}$" <<< "$remote_refs" \
                || die "the tag $series_tag is here but not on origin, so $next may not be the next release. Push it or delete it (git tag -d $series_tag)."
        done < <(git tag --list "v${next%.*}.*" | grep -E "^v${series_re_part}"'\.[0-9]+$' || true)
        # The reverse, as release.sh: each tag of the series on origin must be here, at the same (peeled) commit, so
        # that a stale clone cannot dry-run a version origin has already passed.
        local sha ref name peeled local_commit
        while read -r sha ref; do
            [[ -n "$ref" ]] || continue
            name=${ref#refs/tags/}
            [[ "$name" == *'^{}' ]] && continue
            [[ "$name" =~ ^v${series_re_part}\.[0-9]+$ ]] || continue
            peeled=$(awk -v r="$ref^{}" '$2 == r {print $1}' <<< "$remote_refs")
            local_commit=$(git rev-parse -q --verify "refs/tags/$name^{commit}" || true)
            [[ -n "$local_commit" ]] \
                || die "origin has the tag $name, which this clone lacks, so $next may not be the next release. Fetch the tags (git fetch --tags origin)."
            [[ "$local_commit" == "${peeled:-$sha}" ]] \
                || die "the tag $name is at $local_commit here and at ${peeled:-$sha} on origin. Reconcile it before a dry run."
        done <<< "$remote_refs"
        [[ "$version" == "$next" ]] || die "a dry run is for the next release, $next, not $version"
        # The lookup is its own assignment, so that a failed git ls-remote stops the script here: a die inside a
        # substitution in [[ ]] would exit only the substitution.
        local on_origin
        on_origin=$(remote_tag_commit "$tag")
        [[ -z "$on_origin" ]] || die "$tag exists on origin: a dry run is for the next, unreleased version"
        commit=$(git rev-parse HEAD)
        verified_tree=$(git rev-parse 'HEAD^{tree}')
    else
        commit=$(git rev-parse -q --verify "refs/tags/$tag^{commit}") || die "no tag $tag here; release.sh makes it"
        local remote
        remote=$(remote_tag_commit "$tag")
        [[ -n "$remote" ]] || die "$tag is not on origin; the release skill pushes it (git push origin refs/tags/$tag)"
        [[ "$remote" == "$commit" ]] || die "$tag on origin names $remote, here $commit"
        # 2. The verify saw the release commit's parent; the release commit changes the release's files alone.
        verified_tree=$(git rev-parse "$tag^^{tree}")
        local changed f a allowed
        changed=$(git diff --name-only "$tag^" "$tag")
        while IFS= read -r f; do
            [[ -n "$f" ]] || continue
            allowed=""
            for a in "${release_files[@]}"; do [[ "$f" == "$a" ]] && allowed=yes; done
            [[ -n "$allowed" ]] || die "$tag changes $f from its parent; a release's commit changes only ${release_files[*]}"
        done <<< "$changed"
    fi

    # 2. A green full verify on record for that tree (verify.sh's record: it has one category, the full verify).
    if [[ ! -f "$(records_dir)/verified/$verified_tree" ]]; then
        if [[ -n "$dry_run" ]]; then
            die "no green full verify on record for tree $verified_tree. Run scripts/verify.sh first."
        fi
        # The release's verify saw the tag's parent, not the tag (Codex's code review): verify that tree.
        die "no green full verify on record for tree $verified_tree, the tree of $tag^, which the release's verify saw. Run scripts/verify.sh in a clean worktree of $tag^ (git worktree add --detach <dir> $tag^), then run this again."
    fi

    # 3. Build and upload, from a temporary worktree of the commit.
    # root and work are globals: the EXIT trap runs after main has returned
    work=$(mktemp -d "${TMPDIR:-/tmp}/soliscode-deploy.XXXXXX")
    trap 'git -C "$root" worktree remove --force "$work/tree" 2> /dev/null || true; git -C "$root" worktree prune; rm -rf "$work"' EXIT
    git worktree add --detach "$work/tree" "$commit" > /dev/null
    echo "deploy.sh: building $version from $(git rev-parse --short "$commit")${dry_run:+ (a dry run)}, and uploading it to the Central Portal"
    local status=0
    (cd "$work/tree" && mvn -Drevision="$version" "${deploy_build[@]}") || status=$?

    # 4. The bundle, whether or not the Portal accepted it.
    local bundle="$work/tree/target/central-publishing/central-bundle.zip" problems=""
    if [[ -f "$bundle" ]]; then
        # A checker that fails without naming a problem (a damaged zip, a traceback on standard error) is a failed
        # check, never an empty list.
        problems=$(bundle_problems "$bundle" "$version") \
            || problems=${problems:-"the bundle check could not complete (see its error above)"}
    elif [[ "$status" -ne 0 ]]; then
        die "the build failed before it staged a bundle (Maven's exit $status); see its output. Nothing was uploaded."
    else
        problems="no bundle was staged"
    fi
    local portal="https://central.sonatype.com/publishing/deployments"
    if [[ -n "$problems" ]]; then
        echo "deploy.sh: the bundle is wrong:" >&2
        sed 's/^/  /' <<< "$problems" >&2
        die "if it was uploaded, Drop the deployment 'com.soliscode $version' at $portal; never publish it"
    fi
    [[ "$status" -eq 0 ]] || die "the build or the upload failed (Maven's exit $status); see its output. If a deployment was made, Drop it at $portal."

    # 5. Validated: the maintainer decides in the Portal.
    if [[ -n "$dry_run" ]]; then
        echo "deploy.sh: the dry run of $version passed the Portal's validation. Drop the deployment 'com.soliscode $version' at $portal."
    else
        echo "deploy.sh: $version passed the Portal's validation. Check the deployment 'com.soliscode $version' at $portal (the root POM, and each module's POM, jar, sources and Javadoc jars; their signatures; the POMs' metadata), then Publish it, or Drop it. A published release can never be changed or deleted."
    fi
}

# Run, it deploys; sourced (by a shell, say), it only defines the helpers.
if [[ "${BASH_SOURCE[0]}" == "$0" ]]; then
    main "$@"
fi
