# Build, verification, and tooling recipes

How to build the javadoc site, verify your changes, and use the helper scripts. Keep this
file accurate: if a command stops working, fix the recipe here and note it in your
`WORKLOG.md` entry. The hard rule behind all of this is `RULES.md` R7: the gate below must
pass before every commit.

## Environment

```bash
cd /home/tomas/owl/owl
export JAVA_HOME=~/.gradle/jdks/adoptium-17-x64-hotspot-linux
```

## Building the site

```bash
./gradlew javadoc --offline          # renders to build/docs/javadoc
```

The task is configured in `build.gradle.kts` (`tasks.javadoc.configure`, around line 351):
it links against the Java 17 API docs, renders HTML5, runs with `Xdoclint:none` ("very
lenient" — see `ISSUES.md` I-4), calls `quiet()`, and excludes `**/thirdparty/**`.

## The verification gate (mandatory before every commit)

```bash
cd /home/tomas/owl/owl
export JAVA_HOME=~/.gradle/jdks/adoptium-17-x64-hotspot-linux
./gradlew compileJava -q                          # 1. must succeed
awk 'length>100 {print FILENAME" "FNR}' \
  $(git diff --name-only HEAD)                     # 2. must print nothing
# 3. broken links are invisible (doclint is off), so lint explicitly:
sed -i 's|"Xdoclint:none", true) // Very lenient|"Xdoclint:reference", true) // TEMP|' \
  build.gradle.kts
./gradlew javadoc --rerun-tasks 2>&1 | grep -E 'reference not found|error:'
git checkout -- build.gradle.kts                   # 4. ALWAYS revert; never commit it
```

Steps 2 and 3 apply only to files you touched (step 2 checks the working tree against
HEAD; run it before staging, or adapt the path list).

## Helper scripts (machine-local, outside the repository)

Previous rounds of this effort were driven by scripts in `~/.cache/owl-docs/`. They are
**not** in the repository — if you are working on this machine they exist; if the
directory is missing, fall back to the manual checks below.

| Script | What it does |
|--------|--------------|
| `reflow.py --dry` | reports javadoc blocks whose wrapping/`<p>` placement violates `STYLE.md` |
| `blockcheck.py` | structural checks on rendered doc blocks (tag order, indents) |
| `emptytags.py` | finds `@param`/`@return`/`@throws` tags with empty descriptions |
| `spellown.py` | spell-check against the project's own vocabulary |
| `htmlgap.py --members` | compares the built site against the sources: members rendered with signature only |
| `pagemissing.py` | types missing from the site entirely |
| `checksig.py` | checks that a batch's `sig` strings still match the source |
| `docgen.py <batch.json>` | renders a batch of doc blocks into the sources (bulk changes) |
| `repin.py` | refreshes line pins so a re-run batch stays idempotent |
| `fix_annotations.py`, `fix_hyphen_eol.py` | mechanical repairs for specific past defects |

Run them from the repository root, e.g. `python3 ~/.cache/owl-docs/reflow.py --dry`.
`htmlgap.py` and `pagemissing.py` need a fresh `build/docs/javadoc`.

### The batch generator

For bulk additions, prefer `docgen.py` over hand-editing dozens of files. A batch is a
JSON list (examples: `~/.cache/owl-docs/p2_ltl_*.json`):

```json
[{"file": "src/main/java/owl/...",
  "type": "class doc",
  "members": [{"sig": "public void foo()", "doc": "..."}],
  "force": false}]
```

- `sig` must match a source line uniquely (stripped, prefix match allowed).
- The generator wraps to 100 columns, attaches `<p>`, and applies the hanging-indent tag
  rules, so write doc text as plain paragraphs separated by blank lines; do **not** include
  `<p>`/`</p>` yourself.
- It never overwrites an existing doc unless `force: true`. You may replace a doc that is
  wrong or uninformative, but preserve accurate content.
- Put batch files in `~/.cache/owl-docs/`, never in the repository.

For **improvement** work (rewriting individual docs) hand-editing plus `reflow.py --dry`
is usually the better tool; the generator was built for bulk creation.

## Throwaway probes

To confirm a suspected code defect (see `ISSUES.md`), compile a small class with a `main`
method against the built classes instead of touching the repository. Keep the probe outside the
repository (a scratch dir); never commit it.

```bash
export JAVA_HOME=~/.gradle/jdks/adoptium-17-x64-hotspot-linux
cd <scratch dir>
CP="/home/tomas/owl/owl/build/classes/java/main"
for g in 'de.tum.in/jbdd' 'com.google.guava/guava' \
         'com.google.code.findbugs/jsr305' 'com.google.auto.value/auto-value-annotations' \
         'org.antlr/antlr4-runtime'; do
  CP="$CP:$(find ~/.gradle/caches/modules-2/files-2.1/$g -name '*.jar' | head -1)"
done
"$JAVA_HOME/bin/javac" -cp "$CP" Probe.java && "$JAVA_HOME/bin/java" -cp "$CP:." Probe
```

The `antlr4-runtime` jar is needed by every probe that parses a formula through `LtlParser`
(without it the probe dies with `NoClassDefFoundError: org/antlr/v4/runtime/CharStream`,
learned in unit 12). Note that `LtlParser.parse(String)` shrinks the alphabet to the
propositions the formula mentions — pass the full proposition list to the two-argument
`parse` when the probe depends on the indices of the atomic propositions.

Notes learned in unit 3: `HashMapAutomaton.create(propositions, acceptance)` builds a mutable
automaton without touching the BDD factories directly; call `trim()` before reading a
`MutableAutomaton` back (`readMode` throws `IllegalStateException` otherwise).

## Manual fallbacks (if the scripts are unavailable)

- Line length: the `awk` from the gate.
- Empty tags: `grep -rnE '@(param|return|throws)[[:space:]]*$' src/main/java/owl`
- Signature-only members on the site: open `build/docs/javadoc/<package>/<Class>.html`
  and look for method rows without a description block.
- Doclint in full: temporarily set `Xdoclint:all,-missing` instead of `Xdoclint:reference`
  in the gate above; the sources are expected to pass that level too.

## What is intentionally out of your hands

`build.gradle.kts` is never committed with changes (R3). Two site-completeness items that
would need build-file or code edits are recorded in `ISSUES.md` (I-2, I-3) — report, do
not fix.
