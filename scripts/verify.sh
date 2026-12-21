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

# The full verify, from clean, and the record of it that release.sh needs
# (docs/design/reference/build-and-test.md, "The record of a green build").
#
# Usage: scripts/verify.sh        (no arguments)

set -euo pipefail

die() { echo "verify.sh: $*" >&2; exit 1; }

[[ $# -eq 0 ]] || die "takes no arguments: the record must stand for the full verify"
[[ -z "${MAVEN_ARGS:-}" ]] || die "MAVEN_ARGS is set (its value is not shown); Maven would add it to the build. Unset it."
for var in MAVEN_OPTS JAVA_TOOL_OPTIONS _JAVA_OPTIONS JDK_JAVA_OPTIONS; do
    [[ "${!var:-}" != *-D* ]] || die "$var sets a property (its value is not shown), which the JVM passes to Maven and could change the build. Unset it."
done

root=$(git rev-parse --show-toplevel)
cd "$root"
# shellcheck source=lib/records.sh
source "$root/scripts/lib/records.sh"

records=$(records_dir)
mkdir -p "$records/verified"
log="$records/verify.log"

tree=$(working_tree)
commit=$(git rev-parse HEAD)
echo "verify.sh: mvn -B clean verify, for tree $tree (HEAD $commit); log in $log"

if ! mvn -B clean verify > "$log" 2>&1; then
    grep -E '\[ERROR\]|Tests run:.*(Failures: [1-9]|Errors: [1-9])' "$log" | head -30 >&2 || true
    die "the build failed; nothing recorded. Log: $log"
fi

# The test totals, from every module's Surefire XML.
totals=$(python3 -I - "$root" <<'EOF'
import glob, sys, xml.etree.ElementTree as ET
t = f = e = s = 0
for p in glob.glob(sys.argv[1] + "/common-*/target/surefire-reports/TEST-*.xml"):
    r = ET.parse(p).getroot()
    t += int(r.get("tests", 0)); f += int(r.get("failures", 0))
    e += int(r.get("errors", 0)); s += int(r.get("skipped", 0))
print(t, f, e, s)
EOF
)
read -r tests failures errors skipped <<< "$totals"
[[ "$tests" -gt 0 ]] || die "the build ran no tests; nothing recorded"
[[ "$failures" -eq 0 && "$errors" -eq 0 ]] || die "the reports show $failures failures and $errors errors; nothing recorded"

# Every module with main code met its coverage check; none was skipped (no jacoco.exec, a skip flag).
expected=$(ls -d common-*/src/main/java 2> /dev/null | wc -l | tr -d ' ')
met=$(grep -c 'All coverage checks have been met.' "$log" || true)
[[ "$met" -eq "$expected" ]] || die "$met of $expected modules met a coverage check; nothing recorded"
if grep -q 'Skipping JaCoCo execution' "$log"; then
    die "a JaCoCo goal was skipped; nothing recorded"
fi

# No class in two of the modules' jars. The enforcer's banDuplicateClasses sees only a module's
# dependencies, so it never compares a module's own classes with those of a module that does not depend on it.
dups=$(for jar in common-*/target/common-*.jar; do unzip -Z1 "$jar" | grep '\.class$' | grep -v 'module-info' || true; done \
    | sort | uniq -d)
[[ -z "$dups" ]] || die "classes in more than one module: $dups; nothing recorded"

# Each module's jar is an explicit module with its stable module name (#44, #62): common-core's is
# com.soliscode.common.core, from its module-info.class. jar --describe-module exits 0 on a missing or invalid
# name, so its first line, '<name>[@<version>] jar:file:<jar>!/module-info.class', is read instead; an automatic
# module's ('<name> automatic'), a jar built without its module-info.class, is refused.
for main in common-*/src/main/java; do
    module=${main%%/*}
    expected="com.soliscode.${module//-/.}"
    jars=("$module"/target/"$module"-*.jar)
    [[ ${#jars[@]} -eq 1 && -f "${jars[0]}" ]] || die "$module has no jar, or more than one, in $module/target; nothing recorded"
    name=$(jar --describe-module --file "${jars[0]}" | head -1 \
        | sed -n 's/^\([^@ ]*\)\(@[^ ]*\)\{0,1\} jar:file:.*!\/module-info\.class$/\1/p')
    [[ "$name" == "$expected" ]] \
        || die "${jars[0]} is not the explicit module $expected (module-info.class), but '${name:-an automatic or unnamed module}'; nothing recorded"
    echo "verify.sh: ${jars[0]} is module $name"
done

after=$(working_tree)
[[ "$after" == "$tree" ]] || die "the working copy changed while the build ran ($tree, now $after); nothing recorded"

cat > "$records/verified/$tree" <<EOF
date=$(date -u +%Y-%m-%dT%H:%M:%SZ)
commit=$commit
tree=$tree
tests=$tests
failures=$failures
errors=$errors
skipped=$skipped
EOF
echo "verify.sh: green. Tests run: $tests, Failures: 0, Errors: 0, Skipped: $skipped. Recorded for tree $tree."
