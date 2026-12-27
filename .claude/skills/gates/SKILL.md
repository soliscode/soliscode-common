---
name: gates
description: Run the build and quality gates for what the current branch changed — the install gate (enforcer, licences, Checkstyle, compile with ErrorProne and NullAway, Javadoc) with its ErrorProne count, the touched modules' tests, and the full verify through scripts/verify.sh (every test, the coverage checks, Javadoc, the jars' module names) — one Maven build at a time, and report green or the failures. Use before saying a task is done or before "commit and merge".
argument-hint: "[install | verify | <module>… | <TestClass>…]"
---

# Run the gates

Checkstyle, Javadoc, ErrorProne, NullAway, the JaCoCo coverage check and the architecture gate are gates, not advisories: a finding is a failure, like a compile error. Never pass `-Dcheckstyle.skip`, `-P '!error-prone'` or an ErrorProne option that demotes or turns off a check, `-Dmaven.test.skip`, `-Dmaven.test.failure.ignore` or `-Djacoco.haltOnFailure=false` (`-DskipTests` is fine for the install gate), and add no per-file suppression or `@SuppressWarnings` beyond what `java-conventions.md` allows, unless the user approves it in this session. If a gate fires on code the branch did not touch, stop and tell the user which gate, file and count, and offer: (a) fix in line, (b) file a clean-up task (recommended), (c) a narrow suppression paired with a filed task to remove it.

**Which gates exist today.** `CLAUDE.md`, "Static-analysis gates", marks each gate Built or Designed with the issue that builds it. Run what is built; for a gate still Designed, say in the report that it does not run yet. Don't treat a Designed gate's silence as a pass.

**Never run two Maven builds at once.** They share `target/` directories and `~/.m2`. Run each in the background with output to a log in the scratchpad, and wait for the notification.

1. **What changed**: `git diff --name-only main...HEAD` plus `git status --short`.
2. **Select**:

   | Changed | Run |
   |---|---|
   | Markdown, `.claude/**` only | Nothing from Maven; check links, and that the commands CLAUDE.md and build-and-test.md give still exist |
   | Java in a few classes of one module, while working | The install gate (it installs `common-core`, which `common-collection` needs), then the tests of those classes and of what tests them (`mvn -B -pl <module> -Dtest='Class1Test,Class2Test' test`), or all of the module's (`mvn -B -pl <module> test`) |
   | Any Java, before "commit and merge"; any of `common-core` (`common-collection` depends on it); a `pom.xml`, `.mvn/**`, an `.errorprone` file, `scripts/**` | The install gate, then the full verify |
   | `site/**`, the website (#64); and `README.md` or `docs/user-guide/**`, which it reads at build time (not `RELEASES.md` alone: the website reads only its release headings, which only `release.sh` writes) | Nothing from Maven for `site/**` alone. In `site/`: `npm ci && npm run build` (Node 22.23.4 or later; it fails on a broken guide link, a guide page missing from the sidebar or a sidebar entry with no page, and a version in the README or `installation.md` that is not the newest release), then `npx wrangler deploy --dry-run`; for a change to what a page shows, `npm run preview` and a look at it. A version failure just after a release is the pending version move (build-and-test.md, "The website"): run the build again once that move is on `main`. Never `npm run deploy` or `wrangler deploy` without `--dry-run`: a deploy is the user's word |
   | `scripts/release/**`, `scripts/lib/**`, `scripts/tests/**` | Also the scripts' tests, `scripts/tests/test-release.sh` and `scripts/tests/test-deploy.sh` (against stubs, seconds; #61) |
   | A change to performance, while working (#45; since parent 0.1.13, #46, no merge needs it) | Optionally, after the full verify, the performance gate on a commit of the branch (the user's word to commit), on a quiet machine, filtered to the benchmark classes that measure the change (build-and-test.md, "When it runs"); report its outcome. It is not a gate of "commit and merge". Never change a baseline or a `@Tolerance` without the user |

3. **Commands**:

   ```bash
   # The performance gate, optional, on a clean, committed tree: the series package's benchmarks, say; the module's last line is its outcome
   mvn -B -pl common-collection -am soliscode-performance:run -Dsoliscode.performance.include='.*\.(Concurrent)?SeriesBenchmark\..*' > <log> 2>&1; echo "exit $?"
   grep 'soliscode-performance: common-collection:' <log> | tail -15

   # The install gate: the enforcer, the licence gate and Checkstyle (validate), compile everything, tests compiled but not run,
   # ErrorProne and NullAway (compile, main sources of each module with an .errorprone file, Built #1), Javadoc (verify).
   # Checkstyle findings print as [ERROR] <file>:<line>:<col>: ... [Rule]; Javadoc's as <file>:<line>: warning|error:
   mvn -B -Djacoco.check.skip=true -DskipTests install > <log> 2>&1; echo "exit $?"
   grep -c 'errorprone.info' <log>    # ErrorProne findings print with this link: must be 0. javac stops at 100 warnings and 100 errors, so fix and re-run

   # The full verify, from clean: Checkstyle, every test, the coverage checks, Javadoc.
   # verify.sh writes its own log and, when green, the record release.sh needs.
   scripts/verify.sh > <log> 2>&1; echo "exit $?"
   tail -3 <log>; grep -E 'Tests run:.*Fail|BUILD|ERROR|Rule violated' "$(git rev-parse --git-common-dir)/soliscode/verify.log" | tail -20
   ```

   Run the full verify last, once nothing else is to change: its record is keyed by the working copy's tree, so an edit after it leaves the merge without a record. A coverage check that fails (`Rule violated for bundle SolisCode Common Core: lines covered ratio is ...`, the bundle named by the module's `<name>`) is a gate failure: add tests, never lower the module's `jacoco.minimum.coverage` (0.70 in `common-core`, 0.80 in `common-collection`, since #58) without the user's word. So is the method rule's `Rule violated for method <class>.<method>(<parameter types>): complexity missed count is <n>, but expected maximum is 3` (soliscode-parent 0.1.9, #34): add a test that takes the missed branches, which `target/site/jacoco/` marks, or make the method smaller. The architecture gate (0.1.9, #34) runs after the tests, at `prepare-package`, and fails as `SolisCodeArchitectureTest.<rule>` with ArchUnit's message; a package cycle is broken as architecture.md section 3.1 says, never suppressed.

4. **Report** each gate green or red with its first failing lines and the ErrorProne count. Re-run a failed test once on its own (`mvn -B -pl <module> -Dtest='Class#method' test`); if it then passes, report it as flaky with the failure, never as green. A thread-safety test that fails once in many runs is a finding, not noise.
