# Agent work log

This is the communication channel between agents working on the javadoc effort. It is
**append-only**: never rewrite or delete another agent's entries. Newest entry at the top,
directly under the `---` line.

Entry format:

```markdown
## YYYY-MM-DD HH:MM — <agent name or model> — <unit or scope>

**Claim:** <unit # from PLAN.md, or "infra" for coordination files>   (claim entries look like this)
**Status:** done | in progress | abandoned
**Commits:** <sha> <subject>

<One short paragraph: what you did, what you found, what the next agent should know.
Note any surprises — a convention that had to be amended (say where in STYLE.md), a
suspicious piece of code (say that it is in ISSUES.md), a tool that failed.>
```

Claim before you edit (see `PLAN.md` §"Claiming work"), and summarize when you commit.
Commit the claim/summary entries together with the work they describe.

---

## 2026-11-25 15:00 — Claude (glm-5.3) — closing sweep (infra)

**Claim:** infra — the closing sweep of `PLAN.md` §"When all units are done"
**Status:** done
**Commits:** 14eed904 Claim the closing sweep in the work log

This entry closes the effort: all 20 units are done and the three items of `PLAN.md`
§"When all units are done" were executed against the tree as of `72d5c85e` (no
`src/main/java/owl` file was touched).

**The checks.** A fresh site build (`./gradlew javadoc --rerun-tasks --offline`):
`htmlgap.py --members` reports 0 undocumented members in every hand-written package — the
only gap is `owl.grammar`, 238 of 338 rows, the known ANTLR pollution of I-2 — and
`pagemissing.py` reports 68 empty rows, every one of them the implicit default constructor
of a public type (I-3; the count is unchanged from the first audit on 2026-10-24). Nothing
regressed to signature-only. The full-tree `Xdoclint:all,-missing` gate variant (temporary
`build.gradle.kts` edit, reverted immediately) completed with exit 0 and no warning or
error line in the javadoc output — the tree is clean at the strictest doclint level, which
is what I-4 asks the owner to switch the build to.

**Every issue reported to `ISSUES.md` during the effort.** 33 entries, numbered I-1
through I-34 — the number I-14 was never assigned (unit 4 filed its report as I-15; the
gap is a numbering skip, not a deletion — nothing was renumbered or removed). Confirmed =
probe-verified behaviour; open = verified by reading only, or blocked on a build/code
edit the agents may not make.

| # | Issue (one line) | Status |
|---|------------------|--------|
| I-1 | `EmersonLeiAcceptance.equals` violates its contract (exact-class compare, `null` throws) | confirmed |
| I-2 | ANTLR-generated `owl.grammar` classes pollute the API site (238 undocumented rows) | open (build edit) |
| I-3 | implicit default constructors of public types stay undocumented (68 rows) | open (code edit) |
| I-4 | javadoc task builds with `Xdoclint:none` although sources pass `all,-missing` | open (build edit) |
| I-5 | `ArraysSupport.newLength` silently violates its minimum-growth contract | confirmed |
| I-6 | `Statistics.geometricMean` returns `Infinity` for a representable mean | confirmed |
| I-7 | `OwlVersion.getNameAndVersion` throws on jars whose manifest version differs | open (read) |
| I-8 | `ParallelEvaluation.evaluate` leaks its thread pool on failure | open (read) |
| I-9 | `Automaton.initialState` throws on automata without initial states instead of null | confirmed |
| I-10 | `BooleanOperations.deterministicUnion` does not check operands for determinism | confirmed |
| I-11 | `ParityAcceptance.acceptingSet`/`rejectingSet` return `empty()` although a witness exists | confirmed |
| I-12 | `minimizeMergePairs` never removes the merged pairs from the acceptance condition | confirmed |
| I-13 | `ParityAcceptanceOptimizations.minimizePriorities` reads the wrong colour for max parity | confirmed |
| I-15 | `VariableAllocation.typeOf` implementations throw `IndexOutOfBoundsException`, not the documented `IllegalArgumentException` | confirmed |
| I-16 | `LanguageMembership.contains` reads the prefix of the word in reverse order | confirmed |
| I-17 | `SccDecomposition.scc` throws NPE for a state in no component; documented IAE unreachable | confirmed |
| I-18 | `Transition.isValid` decides the acceptance flag by any edge from the base state | confirmed |
| I-19 | `ForwardDirectLookaheadSimulation` never uses its `knownPairs` argument | open (read) |
| I-20 | `History.stepHistory` rejects the 64th atomic proposition, crashing delag on 64-AP formulas | confirmed |
| I-21 | constant-guard of the round-robin breakpoint state factories is a tautology | open (tautology) |
| I-22 | `ImmutableBitSet.higher(Integer.MAX_VALUE)` returns the first element | confirmed |
| I-23 | `Collections3.add(Set, E)` returns the argument itself when it contains the element | confirmed |
| I-24 | varargs `union`/`intersection` overloads of the jbdd sets skip the factory check | confirmed |
| I-25 | DNF distinctness re-check of `StateFeatures` reads the CNF map | confirmed |
| I-26 | `UnmanagedMemory.realloc*Pointer(ptr, 0)` returns a non-null pointer outside a native image | confirmed |
| I-27 | `CAutomaton.parse` dies on `StringIndexOutOfBoundsException` for input ending inside an `AP:` line | open (read) |
| I-28 | `aut-inspect --format` promises a `%M` escape the command does not implement | confirmed |
| I-29 | `aut-inspect` consumes one automaton per *escape* of the format string, not per line | confirmed |
| I-30 | `OinkGameSolver.toOinkInstance` prints successor indices with an inverted duplicate check | confirmed |
| I-31 | `GameFactory.copyOf` drops all but the last of parallel edges | confirmed |
| I-32 | `GameFactory.copyOf` re-reads colourless edges as acceptance set `Integer.MAX_VALUE` | confirmed |
| I-33 | `AigFactory.cube` conjoins `BitSet.size() + 1` literals over the capacity | confirmed |
| I-34 | `Game.feedTo` conflates atomic-proposition indices with circuit-variable positions | confirmed |

Of the 25 confirmed issues, the ones with the widest blast radius for a library consumer:
I-16 (language membership decides the wrong word), I-9 (every automaton shares the throwing
default), I-10 (silent wrong-language union), I-20 (delag crashes on 64-AP formulas),
I-29 and I-30 (the `aut-inspect` output loop and the oink export are broken at the core).
The three build/code-blocked completeness items the owner should decide on before merging
are I-2, I-3, and I-4; the per-unit WORKLOG entries below additionally carry owner notes
that are *not* in `ISSUES.md` because no behaviour is wrong (dead public API, inert view
wrappers, a javadoc comment that cannot attach to its declaration) — see the ends of the
unit 19 and unit 20 entries.

---

## 2026-11-25 14:30 — Claude (glm-5.3) — closing sweep (infra)

**Claim:** infra — the closing sweep of `PLAN.md` §"When all units are done"
(no `src/main/java/owl` files touched, only this log)

---

## 2026-11-07 — Claude (glm-5.3) — unit 19

**Claim:** unit 19 (`owl.command`, 10 files)
**Status:** done
**Commits:** 9d5e7425 Report the two aut-inspect defects found while documenting unit 19;
1e47165d Improve the javadoc of the command-line interface (unit 19)

All three phases done. Every documented claim of the unit was re-read against the
implementation; the option names were verified against the `@Command`/`@Option` strings and the
`Bibliography` citekeys they are concatenated from, and the `-t` defaults and translation
catalogue against `LtlTranslationRepository`. Two of the 10 files (`AbstractOwlCommand`,
`AbstractOwlSubcommand`) needed no change. Two code defects are new in `ISSUES.md`, both
probe-confirmed with a throwaway picocli run of the package-private command (kept outside the
repository per the TOOLING recipe; the probe class lives in package `owl.command` and needs the
graal-sdk jar on its classpath for `ImageInfo`). I-28: the `--format` help of `aut-inspect`
promises a `%M` escape the `PATTERNS` map does not implement — printed verbatim. I-29 (the
interesting one): the output loop of `aut-inspect` calls `automatonIterator.next()` once per
*distinct escape that matches*, not once per line — a format combining k escapes builds one line
from k consecutive automata (probe: `states=%S accsets=%A` over two automata printed the single
line `states=2 accsets=1`, the second automaton's state count next to the first's acceptance
sets), drops one output line per extra escape, throws a bare `NoSuchElementException` when the
input runs dry mid-line, and — with no implemented escape in the format — never consumes an
automaton and loops forever.

The worst doc bugs: the `ltl2dpa` doc named the two construction-specific flags
`--MS17-skip-complement` and `--21-lookahead` — the options are concatenated from
`Bibliography.TACAS_17_1_CITEKEY` ("EKRS17") and `UNDER_SUBMISSION_21_CITEKEY` ("SLM21"), so the
real names are `--EKRS17-skip-complement` and `--SLM21-lookahead`, and the lookahead is the
budget-of-states contract of `NormalformDPAConstruction` (the unit-11/15 correction), not "the
exploration of successor states performed for the alternating cycle decomposition". The
`ltl2dela` doc claimed the subcommand is "the construction that the removed delag subcommand
provided" although its `-t` default is the `SLM21` normal-form construction; `MS17` is only one
of the choices. The `rltl2ltl` gloss in the `LtlConversionCommands` container doc promised "the
set of LTL formulas" — the command prints the single formula of the truth value selected by
`-t`. The `delag` doc said the subcommand "reports" the move although `run()` prints nothing and
succeeds; only the description in the usage help points on. The package-info credited
`AbstractOwlSubcommand` with reading input files, running constructions in parallel, and choosing
the output format — those duties live in the mixins and the per-command base classes — and
`{@link}`ed the package-private containers, which have no page on the rendered site (verified
against `build/docs/javadoc/owl/command/`; now `{@code}`, matching `OwlCommand`'s precedent).
Smaller fixes: `gfg-minimisation` was consistently misspelled "gfg-minimization" in two docs
(the command name is code and British-spelled), `ngba2ldba` now says plain-Büchi inputs are
accepted too, `Nba2DpaCommand.toString` lists nine switches (not eight), `FormulaReader` skips
blank (not only empty) lines, the reflection feature's `@throws` names the two failures that can
actually occur (the `NoSuchMethodException` catch is dead — nothing in the `try` throws it), the
`dpa2pg` doc gained the completion, max-even recast, and the `IllegalArgumentException`s of its
two `checkArgument`s, and `ltl2delta2`'s `--strict`/`--verify` glosses were sharpened to the
checked fragment conditions. Phase 3 added the invocation example to `OwlCommand` (shell form,
grounded in the usage strings of `aut2parity` — the class's only Java API is `main`, which exits
the JVM, so a Java example would mislead).

The full gate including both `Xdoclint:reference` and `Xdoclint:all,-missing` plus
`reflow.py --dry`, `emptytags.py`, `blockcheck.py` and the terminology greps is green;
`htmlgap.py --members` reports the same 68 empty rows as before (all I-3 implicit constructors)
and `pagemissing.py` nothing. The only over-100 lines the `awk` flags in the unit's files are
pre-existing *code* lines (the `import static` of `LtlTranslationCommands` and its long
CLI-description strings, the license texts of `MiscCommands`) plus the known `ISSUES.md` line
216. One deliberate linter exception: `spellown.py` reports 2 fixable lines — both are the
literal command name `gfg-minimisation` inside `{@code}`, which must stay as the code spells it
(the doc's previous wrong "gfg-minimization" passed the linter precisely because it was
US-spelled); do not run `spellown.py --fix` over this unit. Prose keeps "normalisation" (the term
of the `Normalisation` class, unit-14 precedent). No STYLE.md amendment was needed.

Note for the owner (not filed in `ISSUES.md` because no behaviour is wrong): the javadoc of the
private `AbstractAutomaton2AutomatonCommand.conversion()` sits between the modifiers and the
return type of the declaration, so javadoc never attaches it; moving it would be a
code-formatting edit (R3) and was left as is. Unit 20 (`owl.game` + `algorithms` + `output`,
phases 1–2) is left; after it, the closing sweep of `PLAN.md` §"When all units are done"
applies.

---

## 2026-11-21 — Claude (glm-5.3) — unit 20

**Claim:** unit 20 (`owl.game` + `owl.game.algorithms` + `owl.game.output`, 16 files)
**Status:** done
**Commits:** c361067c Report the five defects found while documenting unit 20;
76da6a9d Improve the javadoc of the game classes (unit 20);
030271fd Confirm the five unit-20 defects with throwaway probes

Phases 1 and 2 done (the unit carries no phase-3 asterisk). Every documented claim of the unit
was re-read against the implementation; `LabelledAig` and `AigPrintable` needed no change.
Five code defects are new in `ISSUES.md` (I-30–I-34), all probe-confirmed (the probes live
outside the repository per the TOOLING recipe; one had to be killed after 120 s — see I-33).
I-30 is the worst for the live path: `toOinkInstance` gates the printing of a successor index
on its being already printed, so first occurrences are never printed and repeats are printed
again — the exported game is not valid oink input, and since `BuchiSimulation.compute`
instantiates `OinkGameSolver` directly (unit-5 note), every simulation with oink on the
`PATH` feeds it garbage. I-31/I-32: `GameFactory.copyOf` lets the last of parallel edges
replace the earlier ones (probe: a two-edge node came back with one edge and its second
valuation uncovered) and re-reads colourless edges as acceptance set 2147483647 (the
constructor stores the sentinel `Integer.MAX_VALUE`, the reader compares against -1).
I-33: `AigFactory.cube` iterates to `BitSet.size()` inclusive — the capacity, a multiple of
64 — so every cube spans at least 65 literals over variables that do not exist (probe: 65
literals, largest variable 65), and printing such a circuit never terminates because
`AigerPrinter.visitAig` push/pops forever on the unindexed variable leaves. I-34: `feedTo`
throws a `NullPointerException` on every game of `GameViews` — the successor of a player-2
state is a player-1 node, absent from the encoding keyed by player-2 states — and
additionally conflates atomic-proposition indices with circuit-variable positions in three
independent ways.

The worst doc bugs: `OinkGameSolver` claimed the game is exported "through
`PgSolverFormat`" — the class has its own `toOinkInstance`, which reads the *last* colour
(`PgSolverFormat` the first), does not shift priorities, and maps `PLAYER_2` to player 0;
both exporters' docs now state their mapping, and the class doc states the `MAX_EVEN`-only
restriction. `ParityGameSolver.realizable` promised a strategy "from every initial state"
although both implementations inspect the single state `initialState()` yields.
`Game.choice` claimed the bits index `variables(Owner)` — they index `atomicPropositions()`;
the doc now also states the availability restriction of the player-2 choice (probe:
`IllegalArgumentException: expected one element but was 2` on a two-edge node) and its two
exceptions. `Game.feedTo`'s "states and inputs of the owner are represented by latches and
inputs respectively" was garbled, and its "complete games with a single initial state"
precondition is not what the code needs — the initial states play no role at all; the real
precondition (a single player-2 edge to a player-2 successor, never met by the alternating
split games, see I-34) is now stated. `GameViews.filter` did not keep "all their edges":
edges to filtered-out states are absent, and the state set is the accepted states reachable
from the accepted initial states (`AbstractMemoizingAutomaton.states()` is
reachability-based). `GameViews` recommended combining views with `GameFactory#copyOf`
"before solving" and `GameFactory` claimed to be "the representation consumed by the game
solvers exporting to external formats" — no solver uses `copyOf` (only tests do;
`OinkGameSolver` exports straight from the views). `ZielonkaGameSolver` lost the
unverifiable "solving games of small treewidth quickly" claim and gained a precise
description of the recursion; `zielonkaRealizability` no longer explains the
`replaceInitialStates` view as covering "states unreachable from the initial one" — the
recursion never consults initial states, so the view is inert (owner note below). The
algorithms package-info credited the solvers with "deciding language inclusion and for
transforming acceptance conditions" — their only in-repo consumer is the Büchi simulation
machinery (`BuchiSimulation`, one parity game per pair of states). Smaller fixes: the
"and-including graph" typo in `Aig`, `AigerPrinter.print(OutputStream)` does not close the
stream (it flushes), `AigFactory` fixes no "fixed set of variables", `Aig.variable()`
returns 0 for inner nodes, the two package-infos no longer call the `Game` interface
"parity games" (it is Emerson-Lei) nor list "automata" among the AIG-encodable structures
(no automaton implements `AigPrintable`), "dissatisfy"/"refute"/"violate" unified to
"violate", the single-line `@param` layouts of `GameViews` converted to hanging indent,
stray blank lines before `@return` removed, and the missing `@return`/`@throws` tags added
(`solve`, `realizable`, `WinningRegions.of`, `getNode`, `copyOf`, the dead-end rejections
of both exporters). The `split` docs gained the completeness `@throws` and the note that a
non-deterministic automaton silently loses branches (`edge` picks arbitrarily).

Tooling note: this session lost and regained command execution mid-run. The first half of
the work and the first two commits were made with the gradle/javac-based gate unavailable
(the sandbox denied every access outside the repository; only the manual greps and the
line-length check ran), and the five defects were initially filed as "open (confirmed by
reading)". The sandbox then recovered, the probes ran (commit 030271fd upgraded the
statuses), and the full gate is green as of this entry: `compileJava`, both
`Xdoclint:reference` and `Xdoclint:all,-missing`, `reflow.py --dry`, `emptytags.py`,
`blockcheck.py`, `spellown.py` (the 2 remaining fixable lines are the `gfg-minimisation`
exception of unit 19; note spellown also wants "materialized" where GameFactory's
pre-branch summary said "Materialises" — both now US-spelled), the line-length check, and
the site checks — `htmlgap.py --members` reports the same 68 empty rows as before (all
I-3 implicit constructors) and `pagemissing.py` nothing. No STYLE.md amendment was needed.

Notes for the owner (not filed in `ISSUES.md` because no behaviour is wrong):
`zielonkaRealizability` wraps the game in `GameViews.replaceInitialStates(game,
game.states())`, but `recursiveZielonka` never queries `initialStates()` — the view has no
effect and the line could be dropped. `OinkGameSolver.solve`'s incompleteness log message
lacks a space ("...initial state Xis incomplete"). `Game.feedTo` and `AigFactory.cube`
have no callers in `src/main` or `src/test` — dead public API (the AIGER path is exercised
only by a test that builds its own circuit) — worth knowing before the site is pruned;
I-33 and I-34 sit in that dead path, I-30 does not (`toOinkInstance` is reached from
`solve`). The oink executable is not installed on this machine, so I-30 was probed through
`toOinkInstance` directly rather than a full `solve` run.

Unit 20 was the last unit; the closing sweep of `PLAN.md` §"When all units are done" is the
only remaining item: its site checks were re-run here without regression and the full-tree
`Xdoclint:all,-missing` ran green with this unit's gate, so what remains is the closing
WORKLOG summary listing every issue reported to `ISSUES.md` during the effort.

---

## 2026-11-16 — Claude (glm-5.3) — unit 20

**Claim:** unit 20 (`owl.game` + `owl.game.algorithms` + `owl.game.output`, 16 files)
**Status:** in progress

Starting accuracy/consistency improvement of unit 20, phases 1–2.

---

## 2026-11-07 — Claude (glm-5.3) — unit 19

**Claim:** unit 19 (`owl.command`, 10 files)
**Status:** in progress

Starting accuracy/consistency improvement of unit 19, phases 1–3.

---

## 2026-11-07 — Claude (glm-5.3) — unit 18

**Claim:** unit 18 (`owl.cinterface`, 12 files)
**Status:** done
**Commits:** ae6f96fa Report the three defects found while documenting unit 18;
ac98cb3e Improve the javadoc of the C interface classes (unit 18)

Phases 1 and 2 done (the unit carries no phase-3 asterisk). Every documented claim of the unit
was re-read against the implementation and cross-checked against `src/main/c/include/owl_types.h`,
`HoaReader`, `LtlTranslationRepository` (the `fromCValue` null-return contracts), and — for the
`toCString`-based entry points — the vendored GraalVM 22.1.0 SDK, whose `CTypeConversionSupportImpl`
source I fetched from the graalvm/graal tag `vm-22.1.0`: it copies `min(length, bufferSize)` content
bytes, writes **no** terminating zero, and returns that count, so the "including the terminating
zero" `@return`s of `printObjectHandle`, `owlVersion`, and `automaton_atomic_propositions_label`
were wrong in both directions and now state the real contract. Four of the 12 files
(`CIntVector`, `CDoubleVector`, `CIntVectorBuilder`, `CDoubleVectorBuilder`) needed no change; the
`CDoubleVectorBuilder` growth warning was re-verified by probe on a plain JVM (`IndexOutOfBounds`
in `EmulatedCDoublePointer.write` after one growth).

Three code defects are new in `ISSUES.md`. I-25 (probe-confirmed): the DNF retry of
`StateFeatures.extractFeaturesFromEquivalenceClass` assigns
`unambiguousDnf = hasDistinctValues(featuresMapCnf)` — the CNF map — so with the classes of
`F a & G (F a | b)` and `G (F a | b)` both distinct classes receive the identical feature
`temporalOperatorsProfile=[0]` although their CNFs differ; the enum doc no longer asserts the
(intended) selection rule the defect breaks. I-26 (probe-confirmed): outside a native image
`reallocCIntPointer`/`reallocCDoublePointer` return a non-null pointer for size 0, contradicting
the null-pointer contract the image path honors; both docs describe the divergence as it is.
I-27 (confirmed by reading, no probe possible — `CTypeConversion` dies on a plain JVM with
`ImageSingletons` errors): `CAutomaton.parse` cuts the `AP:`/`controllable-AP:` header value with
`substring(0, indexOf('\n'))` and hits `StringIndexOutOfBoundsException` for input ending within
that line; the doc now lists the exception as it is.

The worst doc bugs: `CInterface`'s `SEPARATOR`/`FEATURE_SEPARATOR` docs claimed "the value the C
header declares as `OWL_SEPARATOR`" — no C header declares either constant (not `owl_types.h`, and
the fields carry no `@CConstant`); the docs now say no header declares them. The `of`-family
referenced "the family `automaton_of` to `automaton_of5`" although `automaton_of` takes no
lookahead (now `of0`..`of5`), its `of1`..`of5` docs had the `@return` glued onto the last
`@param` line, and all seven lacked `@param thread`. `edgeTree` said the groups of an edge
buffer are "separated by `owlEdgeDelimiter`" — the delimiter separates the edges *within* a group,
each group being ended by the group delimiter — and dropped the caller-initialization assumption
behind "reports a size of zero and a null pointer" for an untouched score vector.
`extractFeatures` described "the formula of the underlying deterministic limit-equivalent
automaton" (it is the state formula of the normal-form construction) and threw its
`ClassCastException` for the missing Zielonka-tree lookup, not "not in the Zielonka normal form".
`UnmanagedMemory` carried the class-level "this class wraps around GraalVM infrastructure"
paragraph inside four method docs (now folded into the class doc), `mallocCIntPointer`/
`mallocCDoublePointer` had no tags at all and "an double array", and the package-info handed out
object handles "through UnmanagedMemory" (handles come from `ObjectHandles`; the class allocates
buffers, and `CIntVectors` even bypasses it for the GraalVM `malloc`). `CLabelledFormula.simplify`
now states the push-next/restricted-NNF preprocessing its result underwent (the returned formula
is rewritten, not merely simplified) and that status writes past the formula's propositions are
`UNUSED`; the `AtomicPropositionStatus` summary described occurrence polarities instead of the
reported fates. The "Spot-style notation" claims were verified against `doc/FORMATS.md` and kept.
Terminology: "Serialises" and the one "behaviour" I touched aligned to US spelling (the
`@CEntryPoint` documentation strings and the `serialise` identifiers are code, R3). The struct
member docs of `ZielonkaNormalFormState` lost the "DELW" typo, backticked field names, and
"non-continuous".

The full gate including both `Xdoclint:reference` and `Xdoclint:all,-missing` plus
`reflow.py --dry`, `emptytags.py`, `blockcheck.py`, `spellown.py` and the terminology greps is
green; `htmlgap.py --members` reports the same 68 empty rows as before (all I-3 implicit
constructors, `CInterface.CDirectives` among them) and `pagemissing.py` nothing. The only
over-100 lines the `awk` flags are the known `ISSUES.md` line 216 plus pre-existing *code* lines
(the long imports of `CAutomaton`/`StateFeatures` and the `CALL_DESTROY`/`simplify` documentation
strings). No STYLE.md amendment was needed.

Note for the owner (not filed in `ISSUES.md` because no behaviour is wrong): `StateFeatures` is
dead public API — `extract` and `extractFeaturesFromEquivalenceClass` have no callers in
`src/main` (the live feature extraction of `CAutomaton` uses `EquivalenceClassEncoder`), so the
public `Feature` class and the `TemporalOperatorsProfileNormalForm` enum exist only for the
uncalled machinery; worth knowing before the site is pruned, and I-25 sits in that dead path.

Units 19 (`owl.command`, phases 1–3) and 20 (`owl.game` + `algorithms` + `output`, phases 1–2)
are left; after those, the closing sweep of `PLAN.md` §"When all units are done" applies.

---

## 2026-11-06 — Claude (glm-5.3) — unit 18

**Claim:** unit 18 (`owl.cinterface`, 12 files)
**Status:** in progress

Starting accuracy/consistency improvement of unit 18, phases 1–2.

---

## 2026-11-06 — Claude (glm-5.3) — unit 17

**Claim:** unit 17 (`owl.bdd` + `owl.bdd.jbdd` + `owl.logic.propositional` +
`owl.logic.propositional.sat`, 18 files)
**Status:** done
**Commits:** 5b70e7a8 Improve the javadoc of the BDD and propositional-logic classes (unit 17);
8b7fbcf8 Report the unchecked factory combination of the varargs set operations

All three phases done. Every documented claim of the unit was re-read against `jbdd`, the
`MtBdd` implementation and the propositional records; four files needed no change (`Factories`,
`JBddGcManagedFactory`, `JBddSupplier`, and `ConjunctiveNormalForm` beyond its constructor tag
style). One code defect found and confirmed by probes, now I-24 in `ISSUES.md`: the varargs
`union`/`intersection` overloads of `JBddSet` and `JBddSetFactory` skip the `getNode` factory
check that the binary operations perform, so sets of different factories are silently combined
with a BDD their node numbers do not belong to (`AssertionError` with assertions, a corrupted set
with `StackOverflowError` in `toString` and non-terminating `support()` without — probed with two
factories from `FactorySupplier.defaultSupplier()`); the four implementations now say so in their
javadoc, and the interface docs keep the `IllegalArgumentException` their default methods honor.

The worst doc bugs: `BddSetFactory`'s class doc claimed its variables are "the propositional
variables of an `EquivalenceClassFactory`" — in the actual consumers (`MonitorBuilder`,
`RabinizerBuilder`, …) they are the indices of the atomic propositions, and the class doc now
says so. The `owl.bdd` package-info said the backend is "selected through `Factories`" (it is
`FactorySupplier#defaultSupplier()`), and the `owl.bdd.jbdd` package-info demanded that the
factories "be closed once they are no longer needed" — no `close` exists anywhere in the package.
`JBddEquivalenceClassFactory.withDefaultEncoding` claimed the returned re-encoding factory
"shares the jbdd memory of this factory" although it constructs a fresh `Bdd`; both it and the
interface version replaced the misleading "requested encoding is coarser" with the concrete
`AP_COMBINED`-to-`AP_SEPARATE` rejection, matching the terminology of `EquivalenceClass.encode`.
The `Encoding` constants said temporal operators are encoded "separate from their negation" only
in one of the two encodings — the constructor gives every temporal operator one variable in
*both* encodings, and the constants now state the real difference (one shared variable per
literal versus one per polarity). `BddSet`'s three `iterator` docs used the invalid `{@param}`
tag and promised an exception for a support "smaller than the largest element of support()" — the
probed behaviour is `IndexOutOfBoundsException` for a negative `int` support and
`IllegalArgumentException` for a set depending on a variable outside the given support, and the
docs now say that; `element()`'s bit-set-subset-of-support claim was verified to hold
(`of(0).union(of(5))` yields `{5}`). `PropositionalFormula` no longer promises a "new expression"
from `nnf()`, its `map` doc no longer derives simplification from variables mapping to the same
result (only `Biconditional`/`Negation` collapse equal operands), and the class doc dropped the
leftover GraalVM `TODO` in favour of prose about the manual `equals`/`hashCode`.
`MtBdd.of(int, MtBdd, MtBdd)` restricts its `IndexOutOfBoundsException` to node children (leaves
carry no variable), and `MtBddOperations.cartesianProductWithNull` no longer deduces "no list is
ever stored twice" from the arity (equal lists collapse because the leaves store sets). Phase 3
added real class docs and probe-compiled *and executed* usage examples to `PropositionalFormula`
(`(a ∨ (b ∧ ¬c))` evaluates true on `{a}`, false on `{c}`), `Solver` (`DPLL.model` of `a ∨ b`
yields `[a, b]` via the pure-literal rule; `DEFAULT_MAXIMAL_MODELS.maximalModels(a ∧ ¬b, {a,b})`
yields `[[a]]`), `BddSetFactory` (`contains`/`intersection` on `of(0).union(of(1))`),
`EquivalenceClassFactory` (`of(LtlParser.parse("p U q", …).formula())`) and `MtBdd` (`of(Map)`
with two guards, `get` of the empty valuation yields the negated guard's label). The full gate
including both `Xdoclint:reference` and `Xdoclint:all,-missing` plus `reflow.py --dry`,
`emptytags.py`, `blockcheck.py`, `spellown.py` and the terminology greps is green;
`htmlgap.py --members` reports the same 68 empty rows as before (all I-3 implicit constructors)
and `pagemissing.py` nothing. The only over-100 lines the `awk` flags in the unit's files are two
pre-existing *code* lines (`MtBdd.java`'s recursive `of` call and the `nodeComparator` field of
`JBddEquivalenceClassFactory`, both over 100 columns at HEAD already, untouchable per R3) plus
the known `ISSUES.md` line 216. No STYLE.md amendment was needed.

Units 18 (`owl.cinterface`), 19 (`owl.command`), and 20 (`owl.game`) are left; after those, the
closing sweep of `PLAN.md` §"When all units are done" applies.

## 2026-11-06 — Claude (glm-5.3) — unit 16

**Claim:** unit 16 (`owl.collections`, 13 files)
**Status:** done
**Commits:** 8e3cdb58 Improve the javadoc of the collections classes (unit 16);
e4a3ced2 Report two defects found while documenting unit 16

All three phases done. Every documented claim of the unit was re-read against the
implementation, and the usage claims of the package-info were checked against the two
consumers of the tries (`SmartSucc`, `StateFeatures`). All of the 13 files needed a change; a
throwaway probe (kept outside the repository per the TOOLING recipe) confirmed the two code
defects now reported as I-22 and I-23 in `ISSUES.md`: `ImmutableBitSet.higher` overflows on
`Integer.MAX_VALUE` (returns the least element of a large set instead of an empty optional; the
dual `lower` is safe), and `Collections3.add(Set, E)` returns the argument itself — with its
modifiability — when the element is already contained, contradicting its unmodifiable-result doc.

The worst doc bug was `Pair`'s class doc claiming "a lexicographic compareTo when the components
are comparable" — no compareTo exists anywhere in the class (AutoValue generates only equals,
hashCode, and toString). `BitSet2.asSet(BitSet, IntFunction)` collected into a fresh set while
the class doc attributed a view to "the asSet methods" — the two-arg overload now says it is
unconnected to the bit set. `BitSet2.toInt`/`fromInt` had no real contracts: toInt now states the
little-endian encoding, the empty-set `0`, the `IllegalArgumentException` for a set bit at index
64 or above, and the `ArithmeticException` when the two's-complement value does not fit an int
(probe: `{31}` and `{63}` throw it, `fromInt(-1)` round-trips); fromInt states the sign
extension that sets the indices 32–63. `powerSet(int)` "returns an iterator" (it returns an
Iterable whose iterator throws `IndexOutOfBoundsException` for a negative argument), and
`powerSet(BitSet)` now says the yielded subsets draw from the elements of the basis, contiguity
not required. `Collections3.add(List, E)` claimed the argument was "copied" (it is wrapped in a
reading-through view); the BddSet `transformMap` "resolved collisions arbitrarily" (it unites
the values); `maximalElements` "does not support null elements" (it silently drops them, and
deduplicates equal ones); `partition` and the `transformList`/`transformSet` docs followed the
tag and wrapping rules and gained the modifiability contracts (immutable results for empty and
singleton inputs). `ImmutableBitSet` gained a natural-ordering paragraph (the empty set and the
singletons before all larger sets, larger sets by size then lexicographically — not consistent
with equals, verified against the `Small`/`Large` `compareTo` implementations), the
at-least-two-elements contract of `of(int...)` (probe: zero or one vararg element throws
`IllegalArgumentException` from the `Large` constructor), the overflow note on `higher`, and
its `Collection.html#unmodifiable` relative anchor — broken on the rendered site — was replaced
by plain italic text. `Either`'s accessors now state the `UnsupportedOperationException` of the
wrong side (read off the generated `AutoOneOf_Either`) and the factories their `NPE` on null;
`Numbering.lookup(int)` documents the `IndexOutOfBoundsException` for negative indices (the
documented `IllegalArgumentException` only covers the too-large case) and `asMap` that it is a
live view; the trie interfaces lost their camelCase "trieSet"/"trieMap" wording, trailing
periods, and "vice-versa"; the package-info no longer says the tries "map lists of keys to
values" (one of them is a set) and no longer claims the "share states between automata" usage
it half-had. Phase 3 added compiling usage examples to `ImmutableBitSet` and
`UpwardClosedSet`, both probe-compiled *and executed* (`of(1,3)` union `of(3,7)` yields
`{1, 3, 7}`, intersection `{1, 3}`; the upward-closed set of `{0, 1}` contains `{0, 1, 5}` and
not `{0}`); `UpwardClosedSet` also got a real class doc (representatives packed into one `long`
each, bucketed by bit count) replacing the telegraphic one-liner. The full gate including
`Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`, `blockcheck.py`, `spellown.py`
and the terminology greps is green; `htmlgap.py --members` reports the same 68 empty rows as
before (all I-3 implicit constructors, `Pair` among them), and the only over-100 line the `awk`
flags is the known `ISSUES.md` line 216. No STYLE.md amendment was needed.

Unit 17 (`owl.bdd` + `owl.bdd.jbdd` + `owl.logic.propositional` +
`owl.logic.propositional.sat`, 18 files, phases 1–3) is next.

---

## 2026-11-05 — Claude (glm-5.3) — unit 15

**Claim:** unit 15 (`owl.translations.ltl2dpa` + `ltl2ldba` + `ltl2dra` + `ltl2nba`, 22 files)
**Status:** done
**Commits:** 1e5a7336 Claim unit 15 in the work log;
af38b736 Improve the javadoc of the ltl2dpa, ltl2ldba, ltl2dra, and ltl2nba classes (unit 15)

All three phases done. Every documented claim of the unit was re-read against the
implementation; every citation was checked against the enum constants of
`LtlTranslationRepository` (SEJK16_EKRS17/EKS20_EKRS17 = TACAS_17_1 for the ranking-state DPA
constructions, SLM21 = UNDER_SUBMISSION_21 with ICALP_21 depending on the lookahead for
`NormalformDPAConstruction`, SYMBOLIC_SE20_BKS10 = LICS_20 + FSTTCS_10 for `SymbolicDPAConstruction`,
EKS20 = JACM_20 for every symmetric construction, SEJK16 = CAV_16 asymmetric, SE20 = LICS_20 for
the normal-form DRA constructions) and `owl.Bibliography`. No code defects found, so no new
`ISSUES.md` entries. Five of the 22 files needed no change (`AsymmetricDPAConstruction`,
`AsymmetricRankingState`, `AsymmetricProductState`, `SymmetricProductState`, `AnnotatedLDBA`).

The worst doc bugs: `NormalformDPAConstruction`'s class doc and constructor `@param` said the
lookahead bounds "the number of letters the transformation of the acceptance condition may look
ahead", contradicting the budget-of-states contract of `ZielonkaTreeTransformations.transform` —
the correction the unit-11 agent left for this unit is applied (both spots now state the budget of
states shared by the component searches triggered while computing the successors of one state).
`SymmetricNBAConstruction` claimed to run "the resulting deterministic safety and co-safety
components in parallel" — `NonDeterministicAutomata` builds both components from
`NonDeterministicConstructions`, and the initial component has one initial state per clause of the
reduced DNF (`NonLooping`'s constructor), so the doc now says non-deterministic and states the
initial states. `SymmetricDPAConstruction`'s ranking was "pruned and saturated by language
inclusion" — the code prunes by component availability (`allowedComponents.remove`) and run
termination, with no implication check (that is the asymmetric construction's pruning). The
`ltl2dra` package-info attributed the whole package to DISSERTATION_19/LICS_18 although
`NormalformDRAConstruction` is SE20/LICS_20 per the repository; the `ltl2dpa` package-info said
`NormalformDPAConstruction` "rewrites the formula into a normal form first" and juxtaposed it with
"a symbolic variant" — the symbolic construction is a variant of the *normal-form Rabin* path
(ltl2dra), not of the DELA path, and both package-infos now describe the two paths with their
citations. `SymmetricLDBAConstruction` "tracks the left derivative" — the macro state holds one
class per group of the partitioned DNF; `applyWithShortcuts` now states the singleton-bucket-0
condition the contraction actually tests (`successor.size() == 1 && containsKey(0)` plus a
liveness-free accepting-component state with the same safety class). Smaller fixes: both symmetric
ranking-state docs no longer describe the ranking index as "the position of the initial-component
state that was left when it was added"; `LTL2DPAFunction`'s complement option returns the smaller
automaton instead of "combining" the two; `SymmetricDRAConstruction`'s pairs are per macro-state
index plus one further pair reserved for the blocked-state edges, and `scoringFunction` describes
the trueness-based computation (levels discounted by `2^-(i+1)`, colors active at one level only)
instead of the unverifiable "how soon the next acceptance event" claim, with the rounding slack of
its `@return`; `AbstractNormalformDRAConstruction` states that the dual keeps the normal form with
fewer relevant level-two temporal operators rather than "optionally" normalizing by the dual;
`SymbolicNormalformDRAConstruction` names the round-robin co-safety-safety/safety-co-safety
constructions instead of a "round-robin breakpoint automaton", replaces the "contradictory
formulas" of the empty grouping by the pair of `false` constants the code builds, and mentions the
negation-normal-form step; `NormalformDRAConstruction` splits the portfolio description into the
Sigma_2/Pi_2 parts with the round-robin fallbacks and the alone/intersect split of the pairs.
Terminology: "nondeterministic" → "non-deterministic" (ltl2nba), one stray prose "colour" →
"color", closing `</p>` tags dropped from three package-infos, and the symmetric constructions now
cite JACM_20 as the preferred reference per the repository's own description strings. Phase 3 added
compiling usage examples to the eight public construction classes, all probe-compiled *and*
executed (`F G p` yields 1–2 states in each; the probe lives outside the repository per the TOOLING
recipe). The full gate including `Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`,
`blockcheck.py`, `spellown.py` and the terminology greps is green; the only over-100 lines the
`awk` flags are pre-existing *code* lines (the long imports of `NormalformDPAConstruction`,
`SymmetricDPAConstruction` line 120, and `AbstractNormalformDRAConstruction`'s static imports) and
the known `WORKLOG.md`/`ISSUES.md` long lines. No STYLE.md amendment was needed.

Unit 16 (`owl.collections`, 13 files, phases 1–3) is next.

---

## 2026-11-05 — Claude (glm-5.3) — unit 15

**Claim:** unit 15 (`owl.translations.ltl2dpa` + `ltl2ldba` + `ltl2dra` + `ltl2nba`, 22 files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 15, phases 1–3. Will apply the
unit-11 correction for `NormalformDPAConstruction`'s lookahead wording.

---

## 2026-11-05 — Claude (glm-5.3) — unit 14

**Claim:** unit 14 (`owl.translations.canonical` + `owl.translations.mastertheorem`, 17 files)
**Status:** done
**Commits:** 650f2d12 Report the vacuous constant guard of the round-robin states;
ad7957ef Improve the javadoc of the canonical and mastertheorem classes (unit 14)

Phases 1 and 2 done (the unit carries no phase-3 asterisk). Every documented claim of the unit was
re-read against the implementation; the fragment glosses were verified against
`SyntacticFragments` (isCoSafetySafety = SIGMA_2, isSafetyCoSafety = PI_2, the
least/greatest-fixpoint markers against `owl.ltl.Fixpoint`), the citations of the mastertheorem
package-info against `owl.Bibliography` (LICS_18/DISSERTATION_19 for the Master Theorem, LICS_20 for
the normalisation, CAV_16 = the SEJK16 LDBA construction that `AsymmetricLDBAConstruction`
implements), and the acceptance colours against `BuchiAcceptance`/`CoBuchiAcceptance` (Inf(0)
accepting, Fin(0) rejecting). One code defect is reported as I-21 in `ISSUES.md`: the
constant-guard `!isTrue() || !isFalse()` of the two three-argument round-robin breakpoint state
factories is a tautology, so the intended rejection is dead — harmless, because the support and
profile checks reject the case anyway; no probe is possible (the guarded situation cannot be
constructed), so the status is open rather than confirmed. Two of the 17 files needed no change:
`AbstractPortfolio` (its doc is accurate) and `ExtendedRewriter` (package-private, no javadoc —
out of scope per R9). A throwaway probe (kept outside the repository per the TOOLING recipe) pinned
down the component directions of the evaluated fixpoints and the shape of the two normal forms:
`F G (a U b)` normalises to `GF b & FG (a | b)` under SE20_SIGMA_2_AND_GF_SIGMA_1 and to
`GF b & FG (a W b)` under SE20_PI_2_AND_FG_PI_1 — both disjunctions of conjunctions, so the
"conjunction of disjunctions" claim on the pi constant was wrong.

The worst doc bugs: the canonical package-info claimed a portfolio "runs several translations
concurrently and returns the automaton with the fewest states" — the portfolios dispatch by
syntactic fragment and return the first match (the racing belongs to
`LtlTranslationRepository.smallestAutomaton`); `SymmetricEvaluatedFixpoints` had the component
directions inverted (least fixpoints yield GF-co-safety components in `infinitelyOften`, greatest
fixpoints F G components in `almostAlways` — probe-confirmed on `G (F a | (b U c))`); `Rewriter`'s
doc said `ToCoSafety` "turns every selected greatest fixpoint into a co-safety formula and returns
the conjunction of the results" — selected fixpoints are replaced by `true` and only the
*unselected* weak releases become their strong counterparts (M/U), dually for `ToSafety`;
`Fixpoints.simplified` does not drop "fixpoints that are implied by others" but rewrites each to
its F- or G-companion (`a U b` and `c M d` both map to the F of the operand they bind), which the
LDBA constructions use to key their evaluation maps; the `Selector` does not keep "the minimal
selections" but composes them per clause element, per-element subsets combined by union;
`CoSafetySafety` was for "a formula that splits into two co-safety parts" and implemented "the
breakpoint construction of the second author" — it targets the sigma-2 class and the attribution
is dropped; the breakpoint state components held "fulfilled" / "already violated" obligations —
they hold the safety, respectively co-safety, obligations extracted from the active ones whose
fate the acceptance condition watches; `GfCoSafety` ran "an alternating cycle ... in the order
recorded by RoundRobinState" with "the conjuncts lying in SINGLE_STEP" — it is the obligation
under G and F that must be propositional, and the eager first step only reduces the chance of an
unreachable initial state (the code comment hedges); the round-robin variants "avoid the
exponential blow-up of the breakpoint construction" (unverifiable, dropped) and
`explorationCompleted` claimed "a further query would rebuild the exploration" — the transition
trees of explored states stay memoized (`AbstractMemoizingAutomaton.edgeTree`), only a query for
an unexplored state would fail since the partition cache is nulled. Smaller fixes: the
non-deterministic initial states are the clauses of the reduced DNF, not "the formula itself", and
suspendable F/G operators are left folded rather than "obligations that have already been
satisfied" being dropped; `FgSafety` is not "terminal with all states except the initial ones
accepting" — a run stays in the initial state guessing that the obligation has yet to start;
`delay` now states the shifted language (suffix after the given steps) and gained its missing
`@param automaton`/`@return`; the `deactivateSuspensionCheckOnInitialFormula` switches do not
"derive the blocking obligations from true" but drop the per-formula blocking set (the no-arg
`SuspensionCheck` constructor); the `safety`/`coSafetySafety` construction-order lists in the
portfolios now match the code (the X-unwrapping sits between the FG-safety and the breakpoint
constructions, respectively before GF-co-safety); `GenericConstructions`' package-info mention,
`RoundRobinState`'s `Integer.MAX_VALUE` edge, `Normalisation`'s enum glosses, the missing
`@return`s on `deterministicAutomata`/`nonDeterministicAutomata`/`build`, the leftover generator
text on `AsymmetricEvaluatedFixpoints.build`, and the closing `</p>` tags of the mastertheorem
package-info. The full gate including `Xdoclint:all,-missing` plus `reflow.py --dry`,
`emptytags.py`, `blockcheck.py`, `spellown.py` and the terminology greps is green; the only
over-100 lines the `awk` flags are pre-existing *code* lines (the long `import static`s of the two
touched files) and the known `ISSUES.md` line 216. No STYLE.md amendment was needed; prose keeps
"normalisation" (the term of the class and parameter names) and uses "color" per the binding
terminology rule.

Unit 15 (`owl.translations.ltl2dpa` + `ltl2ldba` + `ltl2dra` + `ltl2nba`, 23 files, phases 1–3)
is next; note the unit-11 agent left a correction for `NormalformDPAConstruction`'s lookahead
wording there.

---

## 2026-11-04 — Claude (glm-5.3) — unit 13

**Claim:** unit 13 (`owl.translations.nbadet` + `owl.translations.nba2ldba`, 15 files)
**Status:** done
**Commits:** 68efcced Improve the javadoc of the nbadet and nba2ldba classes (unit 13)

Phases 1 and 2 done (the unit carries no phase-3 asterisk). Every documented claim of the unit was
re-read against the implementation; the flag names (`--sep-rej`, `--sep-acc`, `--sep-acc-cycle`,
`--sep-det`, `--sep-sccs` behind the `sepMix` getter, `--use-sim-external`, `--use-sim-internal`,
`--use-smart-succ`, `--use-powersets`, `--verbosity`) were verified against
`AutomatonConversionCommands.Nba2DpaCommand`, the citations against `owl.Bibliography`
(ICALP_19_1/LP19b and ATVA_19/LP19a both match the packages), and the SimType descriptions
against the unit-5 game classes. Two of the 15 files (`NbaDetStateFactory`, all `//` comments on a
package-private class, and `NbaDet`'s `determinizeNbaTopo`/`determinizeNbaAlongScc` docs, which
were already accurate) needed no change; `NbaDetStateFactory` was left untouched on purpose.
No code defects found, so no new `ISSUES.md` entries; the full gate including
`Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`, `blockcheck.py`, `spellown.py`
and the terminology greps is green, and a probe pinned down `RankedSlice.fullMerge` (kept outside
the repository per the TOOLING recipe).

The worst doc bugs: `NbaDetState.toTrieEncoding` claimed "the det. components are ignored here"
while the code adds their unpruned slices to the encoding — the cache keys on exactly those, so
the claim was not just wrong but inverted; the doc now lists what the word contains.
`NbaDetConf.UpdateMode.MAX_MERGE` claimed to "merge as SAFRA does" plus a final full merge, but
the scan performs neither the Müller-Schupp nor the Safra move for MAX_MERGE — only the
afterwards `fullMerge` into the dominating rank runs (probe: `[0,2,3,1]` with dominating rank 1
collapses to ranks `[0,1]`, while `[1,0,2]` stays untouched because a run must *start* above the
dominating rank). `SmartSucc.kCutMask` described the second component as "the union of all
entries from that level on" — the unions run the other way, from the cut *up to and including*
each level; `notWorse`'s doc was garbled ("states of t2 that never appear >= k in t2") and now
states the three checks the code makes; `NbaDetConf.filterExternalIncl`'s "an inclusion of b into
a is usable only if b does not reach a back" was ambiguous about the direction — the doc now
reads the pair as "a may be dropped once b is tracked, which requires b not to reach a".
`NbaDetConfSets.dsccsStates` claimed the deterministic components are "neither accepting nor
rejecting", but the code only skips SCCs the sep-rej/sep-acc switches actually claimed, so a
deterministic rejecting component lands there when `--sep-rej` is off — now "that no other part
claims". Smaller fixes: `NbaDetState`'s six accessors and the rank/priority helpers were
telegraphic one-liners (one dropped the unverifiable "states with same powerSet are
lang-equiv." claim), `NbaDet.determinize` gained the `@throws` for a bad `--verbosity` level
name, `NbaDet.overrideLogLevel` no longer says "FINE and below" (the logger also uses CONFIG),
and `extMask` now notes that the command hides `--use-sim-external` and describes the
optimization as broken. `RankedSlice` carried an orphaned shadowed class doc above the real one
(deleted, unit-5 precedent) and telegraphic factory docs; `NbaAdjMat.powerSucc` said "only that
sink is returned" where the code returns the whole pseudo-sink set as both components.

In nba2ldba, the unit-6 correction is applied: the package-info attributed the determinization to
"the breakpoint construction of `owl.automaton.determinization.Determinization`, yielding a
co-Büchi automaton" — the class runs its own nested `BreakpointAutomaton` with a Büchi condition,
and the package-info also missed the subset-construction path for trivial acceptance and the fact
that only Büchi (not generalized) inputs are offered the `ldbaSplit` shortcut. `NBA2LDBA`'s class
doc repeated the co-Büchi claim (now: input states stay as the non-accepting initial component,
breakpoint states form the deterministic accepting one), and `BreakpointState` described mx/nx
as "universally/existentially tracked" — nx is the subset whose runs have passed an edge of the
acceptance set currently checked since the round began, which the doc now states.

Unit 14 (`owl.translations.canonical` + `owl.translations.mastertheorem`, 17 files, phases 1–2)
is next.

---

## 2026-11-04 — Claude (glm-5.3) — unit 12

**Claim:** unit 12 (`owl.translations.delag` + `owl.translations.ltl2dela`, 12 files)
**Status:** done
**Commits:** 08bf989f Report the History guard defect found while documenting unit 12;
073531e0 Improve the javadoc of the delag and ltl2dela classes (unit 12)

All three phases done. Every documented claim of the unit was re-read against the
implementation; every citation was checked against the enum constants and `*_DESCRIPTION`
strings of `LtlTranslationRepository` (GANDALF_17/MS17 for delag, UNDER_SUBMISSION_21/SLM21
plus LICS_20 for the normal form of ltl2dela) and `owl.Bibliography`. Two of the 12 files
(`State`, `RequiredHistory`) needed no change. One code defect is confirmed with a probe and
reported as I-20 in `ISSUES.md`: `History.stepHistory` guards with
`present.length() < 64`, so a letter in which the 64th atomic proposition is set is rejected
although `History.get` and `RequiredHistory` allow atom indices below 64 — the delag
translation of `G F X p63` over 64 atomic propositions crashes with a bare
`IllegalArgumentException` on its first edge-tree computation; the `History` doc now states
the real bound (indices below 63).

The worst doc bug was `PropositionalFormulaHelper.findPartialAssignment`: the doc described
the returned map exactly backwards — the variables absent from the refined formula are the
ones the assignment picks and they carry the chosen truth value, while the refined formula's
variables are not in the map at all (probe: pinning `a & b` to `a` yields `{1=true}`); it
also claimed the map covers "every variable of formula". The delag package-info and
`DelagBuilder` attributed to the construction a "delay-automaton", a history of "recently
visited states" (the history stores letters), and an acceptance "read off the alternating
cycles of the derived graph" — none of this is visible in the code, which reads the
condition off the skeleton of the dependency tree; the docs now say so (the
`MS17_DESCRIPTION` string of the repository likewise never mentions alternating cycles).
`DelagBuilder.apply`'s "stands for a rejecting sink" became the no-successor semantics of
the dropped edge, and the fallback `@param` now states the determinism requirement that
`FallbackLeaf` asserts. `DependencyTreeFactory` no longer claims "one acceptance colour per
leaf" (a fallback leaf reserves as many colours as its automaton has sets, a piggybacking
leaf reuses another leaf's). `SatisfactionRelation.models` documented neither the `present`
parameter nor the anchoring — the formula is evaluated at the position its `X`-depth steps
before the present letter — nor that an `X`-depth above the history length yields false.

In ltl2dela, `NormalformDELAConstruction` does not keep subformulas that are "already
safety or co-safety": the converter keeps those in the `Pi_2` class or whose negation is
(following the repository's own "not in Δ₂" phrasing); the components are tracked in a
single shared deterministic Büchi automaton for the safety-co-safety fragment (a `Sigma_2`
component through its negation), not in "the deterministic Büchi automaton for the GF
fragment"; and `applyConstruction` returns the per-state acceptance information
(`alpha`), not a "mapping from states to accepting components". `State.inDifferentSccs`
claimed a precondition ("must track the same set of components and share their skeleton")
that the code deliberately handles by returning true — the doc now describes both early
returns (sound because the tracked indices only shrink along edges) plus the pairwise
`BlockingElements` comparison; the record's canonical constructor documents its
`NullPointerException` and `IllegalArgumentException`. `ProductState.safety` covers the
co-safety components too. Phase 3 added compiling usage examples to `DelagBuilder` and
`NormalformDELAConstruction`, both probe-compiled and executed (`F G p` yields a 1-state
automaton with one acceptance set in both). The full gate including `Xdoclint:all,-missing`
plus `reflow.py --dry`, `emptytags.py`, `blockcheck.py`, `spellown.py` and the terminology
greps is green; the only over-100 lines the `awk` flags are pre-existing *code* lines
(`NormalformDELAConstruction` imports and the commented-out self-assignment at line 529)
and the known `ISSUES.md` line 216. No STYLE.md amendment was needed.

Note for the owner (R7 — `LtlTranslationRepository` belongs to the closed unit 11, so I
could not edit it): the repository's MS17 javadoc still says the translation "reads the
acceptance condition off the alternating cycles of the derived graph", which I could not
verify in the delag code; the owner may want to align it with the tree-skeleton description
that the delag docs now carry. While fact-checking I read `DeterministicConstructions`
(unit 14) — `SafetyCoSafety.initialState`'s warning that the returned state is not a state
of that automaton is exactly what ltl2dela exploits, and its docs looked sound.

Unit 13 (`owl.translations.nbadet` + `owl.translations.nba2ldba`, 15 files, phases 1–2) is
next; note the unit-6 agent left a correction for its `nba2ldba` package-info there.

---

## 2026-11-04 — Claude (glm-5.3) — unit 11

**Claim:** unit 11 (`owl.translations` root + `owl.translations.rabinizer`, 16 files)
**Status:** done
**Commits:** 03582147 Improve the javadoc of the translation repository and Rabinizer classes (unit 11)

All three phases done. Every documented claim of the unit was re-read against the implementation;
every citation was checked against the enum constants of `LtlTranslationRepository` (the STYLE.md
authority) and `owl.Bibliography`. Three of the 16 files (`GSet`, `MonitorState`, `RabinizerState`)
needed no change. No code defects found, so no new `ISSUES.md` entries. The worst doc bug was
`RabinizerConfiguration.eager`: the doc described the eager mode exactly backwards — the code
applies the temporal step first and unfolds the successor before storing it
(`unfold().temporalStep(...)` is the *lazy* mode, in both the master and the monitor factory), and
the unfolding of a monitor state leaves the `G` operators folded (`MonitorUnfoldVisitor`). The
rabinizer package-info claimed the master automaton of `a U b | X a` has a state `false`, which
`MasterStateFactory.edgeTree` never creates (probe: the states are the whole formula, `a`,
`a | b | X (a U b)`, and `tt`); it also carried a broken `@{code}` tag, closing `</p>` tags, the
unverifiable `G a XOR G b` active-set example (dropped, following the unit-4 precedent for
unverifiable claims — the code-backed entailment/promise checks and the rankings machinery are
described instead), and no citation of the defining paper, which is now
`{@value owl.Bibliography#FMSD_16_CITEKEY}`.

The root package-info credited `BlockingElements` with shortcutting on languages "known to be
empty or universal" (it recognizes classes decided by a finite prefix — its users in
ltl2ldba/ltl2dra/ltl2dpa/canonical confirm that reading) and `LtlTranslationRepository` with
"resolving a command-line specification", which no method does. `defaultTranslation` now states
which acceptance classes each branching mode supports (verified against the assignability tests:
(G)Büchi for the first two modes; exactly parity, (generalized) Rabin, or exactly Emerson-Lei for
the deterministic mode). `smallestAutomaton` described a uniform racing that is not what runs: a
deterministic translation with an Emerson-Lei condition uses **only** `MS17`, and a
non-deterministic one with a (generalized) Büchi condition only `EKS20` (whose default options
include the portfolio); the doc now says so. `citeKey` returns the constant *name*, which for the
compound-named constants (`SEJK16_EKRS17`, `SYMBOLIC_SE20_BKS10`) is not a `Bibliography` key —
the doc states the ends-with-suffix convention that `assertCiteKey` enforces. The `lookahead`
`@param` was a per-component state count; the real contract (from
`ZielonkaTreeTransformations.transform`) is a budget of states shared by the component searches
triggered while computing the successors of one state. Smaller fixes:
`MasterStatePartition.sccs` holds only the non-transient components (transient ones are collapsed
into `transientStates` and never tracked by a monitor), `MonitorBuilder` names the three fragment
variants and their trigger conditions, `RabinizerProductEdge` states that equality ignores the
accumulated acceptance, `NatCartesianProductIterator` documents its domain and odometer order,
`RabinizerBuilder.build` returns the constructed automaton (not "a mutable copy"), and the
`ExternalTranslator` `%f` placeholder must be an exact argument. British spellings (recognises,
behaviour, colours, honours) aligned with STYLE.md. Phase 3 added compiling usage examples to
`LtlTranslationRepository` and `RabinizerBuilder`, both probe-compiled *and executed* (`F G p`
yields a 1-state DPA and a 1-state DGRA). The full gate including `Xdoclint:all,-missing` plus
`reflow.py --dry`, `emptytags.py`, `blockcheck.py`, `spellown.py` and the terminology greps is
green; the only over-100 lines the `awk` flags are pre-existing *code* lines of the
`*_DESCRIPTION` string constants, which R3 forbids shortening. No STYLE.md amendment was needed.

Notes for the owner (not filed in `ISSUES.md` because no behaviour is wrong):
`smallestAutomaton(DETERMINISTIC, EmersonLeiAcceptance.class)` racing only `MS17` while every
sibling branch races the full enum looks deliberate but conservative — the owner may want
`LtlToDelaTranslation.SMALLEST_AUTOMATON` there; `LtlToLdbaTranslation.SEJK16`/`EKS20` pass
`BranchingMode.DETERMINISTIC` to `applyPreAndPostProcessing`, which I read as deliberate (the
portfolio shortcut must itself be limit-deterministic, and only the non-deterministic portfolio
would violate that). Note for the unit-15 agent (R7 — I could not edit their file):
`NormalformDPAConstruction`'s class doc says the lookahead bounds "the number of letters", which
contradicts `ZielonkaTreeTransformations`' budget-of-states contract that the repository-level
`translation` doc now follows.

Unit 12 (`owl.translations.delag` + `owl.translations.ltl2dela`, 12 files, phases 1–3) is next.

---

## 2026-11-04 — Claude (glm-5.3) — unit 10

**Claim:** unit 10 (`owl.ltl.parser` + `owl.ltl.robust` + `owl.ltl.util` + `owl.ltl.algorithms`, 16 files)
**Status:** done
**Commits:** 4ba722e2 Improve the javadoc of the LTL parser and analysis classes (unit 10)

All three phases done (the unit carries the phase-3 asterisk). Every documented claim of the unit was
re-read against the implementation, the grammar claims against `src/main/antlr/LTLLexer.g4` and
`LTLParser.g4`. No code defects found, so no new `ISSUES.md` entries. The worst doc bugs: `LtlParser`
claimed "the implication, the equivalence and the exclusive disjunction are not operators of `Formula`
and are expanded while parsing" — only the implication is expanded (into a disjunction); the other
two are built as a `Biconditional` (`a ^ b` as `!a <-> b`). `RobustLtlParser` claimed the equivalence
"is not even present in the grammar" — `BIIMP` (`<->`, `<=>`) is in the shared grammar and is rejected
with a `ParseCancellationException` while the parse tree is translated. `Split` said an rLTL formula is
"evaluated in four truth values" (there are five, `Robustness` declares them; the split holds the four
components above the least one) and described the `grFree` flag as "obtained without an occurrence of
the robust G operator", which the implication case of `RobustLtlVisitor` violates (a non-grFree left
operand with a grFree right one yields a flagged split built *with* G, whose four components provably
coincide — flag set ⟺ components coincide holds over all construction paths, "without G ⟹ flag set"
holds, the converse does not); the flag doc now states the coinciding-components invariant.
`LtlfParser.parseAndTranslateToLtl` claimed the result's propositions may be followed by "further
fresh propositions" of the tail name — exactly one tail name is ever appended. The
`FormulaIsomorphism` and `LanguageAnalysis` class docs each had a `<p>` glued mid-sentence (a
docgen-pipeline artifact); the algorithms package-info claimed the decisions reduce to "the emptiness
or the inclusion problem" although nothing reduces to inclusion.

Unverifiable attributions dropped (unit-4 precedent): the parser package-info contrasted "the
notation used by owl itself" with "the ltlf inputs accepted by the LTL Syntax Competition", and
`LtlfParser` cited "the LTL fragment of the SYNTCOMP syntax competition" — both parsers read the
*same* ANTLR grammar and differ only in the semantics (infinite vs finite words), and no SYNTCOMP
connection exists anywhere in the repo. `LtlfToLtlTranslator`'s tail proposition "marking the last
position of the run" marks the positions *of* the run (the axiom `tail && (tail W G !tail) && F
!tail` makes it true exactly on the prefix); the vague "dually for the until and release operators"
is replaced by the four concrete binary rewritings, and the `visit` methods of `LtlfToLtlVisitor` now
carry the rewriting rules their class doc promises (the promise was false before — only `visit(X)`
had a doc). `PreprocessorVisitor` contracts only F and G towers (X towers are rebuilt, not "left
untouched") and no longer claims the contraction is "required" (the translator's own FF/GG filtering
and X-tower handling make it redundant). Smaller fixes: `LtlParser`'s unmatched-capital sentence
(rejected at parse time, not "lexed as an operator"), the undocumented parse exceptions
(`RecognitionException`/`ParseCancellationException`) and fixed-list exceptions
(`IllegalArgumentException` duplicates, `IllegalStateException` unknown variable) plus the
trailing-unused-name dropping on all four parse methods, `LanguageAnalysis` "complete" → "exact" with
the disjunction shortcut and the generalized-Büchi translation stated, `FormulaIsomorphism`'s
factorial search and the `-1` entries of the returned array. Phase 3 added compiling usage examples
to `LtlParser`, `LtlfParser`, `RobustLtlParser` and `LanguageAnalysis` (accessors verified against
`LabelledFormula`). The full gate including `Xdoclint:all,-missing` plus `reflow.py --dry`,
`emptytags.py`, `blockcheck.py`, `spellown.py` and the terminology greps is green. No STYLE.md
amendment was needed.

`FormulaIsomorphism`'s
factorial search and the `-1` entries of the returned array. Phase 3 added compiling usage examples
to `LtlParser`, `LtlfParser`, `RobustLtlParser` and `LanguageAnalysis` (accessors verified against
`LabelledFormula`). The full gate including `Xdoclint:all,-missing` plus `reflow.py --dry`,
`emptytags.py`, `blockcheck.py`, `spellown.py` and the terminology greps is green. No STYLE.md
amendment was needed.

Unit 11 (`owl.translations` root + `owl.translations.rabinizer`, 16 files, phases 1–3) is next.

---

## 2026-11-04 — Claude (glm-5.3) — unit 10

**Claim:** unit 10 (`owl.ltl.parser` + `owl.ltl.robust` + `owl.ltl.util` + `owl.ltl.algorithms`, 18 files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 10, phases 1–3.

---

## 2026-11-04 — Claude (glm-5.3) — unit 9

**Claim:** unit 9 (`owl.ltl.visitors`, 11 files)
**Status:** done
**Commits:** d4b59fe6 Improve the javadoc of the LTL visitor classes (unit 9)

Phases 1 and 2 done (the unit carries no phase-3 asterisk). Every documented claim of the unit was
re-read against the implementation; `Visitor` and `IntVisitor` needed no change (their docs are
accurate). No code defects found, so no new `ISSUES.md` entries. The worst doc bugs were in the
package-info: `Converter` was said to rewrite into an "equisatisfiable" formula (its own class doc
and every rewrite in the package produce *equivalent* formulas), `IntVisitor` was said to compute
"the size of a formula" (no implementation in the tree does — `XDepthVisitor` is the integer
visitor that exists, and the delag `RequiredHistory`/`SatisfactionRelation` extractors are the
other `IntVisitor` implementors), and "the remaining classes print a formula" was false for
`XDepthVisitor`, `UnabbreviateVisitor` and the two propositional skeletons, which the paragraph
did not mention at all. `LatexPrintVisitor` claimed "subscripted indices" although `visit(Literal)`
prints the alphabet's name, negated as `\overline{name}`. `PrintVisitor` claimed the
`parenthesize` flag reaches "every operand" — the private binary-temporal `visit` wraps its
operands unconditionally and never consults the flag — and that "the temporal operators" put their
symbol in front of the operand, which the binary ones do not (symbol goes between).
`XDepthVisitor`'s "number of X operators stacked in front of a subformula" became "the largest
number of X operators on a path from the root of the syntax tree to one of its leaves", which is
what the max-taking visit methods compute. `BinaryVisitor` does not carry its parameter "through
the recursion": `apply` hands it to the root `accept` once, and any threading is the
implementation's business.

`UnabbreviateVisitor` now states the three concrete rewrite rules (`a W b → G a | (a U b)`,
`a M b → b U (a & b)`, `a R b → G b | (b U (a & b))` — all verified sound via the W/M duality
and the identity `a M b ≡ F a ∧ (a R b)`), the NNF input requirement (the super constructor gets
`SyntacticFragment.NNF`, so a `Negation` or `Biconditional` root throws), and that only `W`, `M`
and `R` in the constructor's set are consulted — other classes in the set are silently ignored.
Smaller fixes: `Converter`'s class doc no longer says every operator is rebuilt "with `of`" (the
negation has no factory; it uses `new Negation`) and states the unsupported-operator rejection;
the propositional visitors call their atoms "maximal temporal subformulas" (an atom is the whole
`F a`, not the `F` node) and note that constants are also left to the implementation;
`PrintVisitor.toString`'s `@param parenthesize` said "every operator" where it parenthesizes
operands. `PrintVisitor`'s "syntax that the parser accepts" claim was verified against
`LTLLexer.g4` (`true`/`false`, `p0` as VARIABLE, `!`, `&`, `|`, `<->`, F/G/X/U/W/R/M all lex).
The full gate including `Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`,
`blockcheck.py`, `spellown.py` and the terminology greps is green. No STYLE.md amendment was
needed.

Unit 10 (`owl.ltl.parser` + `owl.ltl.robust` + `owl.ltl.util` + `owl.ltl.algorithms`, 18 files,
phases 1–3 with examples) is next.

---

## 2026-11-04 — Claude (glm-5.3) — unit 8

**Claim:** unit 8 (`owl.ltl.rewriter`, 13 files)
**Status:** done
**Commits:** 1ed980e6 Improve the javadoc of the LTL rewriter classes (unit 8)

Phases 1 and 2 done (the unit carries no phase-3 asterisk). Every documented claim of the unit was
re-read against the implementation; three of the 13 files (`SyntacticFairnessSimplifier`,
`PullUpXVisitor`, `PushDownXVisitor`) are package-private and carry no javadoc, so the work
concentrated on the ten public files. No code defects found, so no new `ISSUES.md` entries. The
worst doc bug was `SyntacticSimplifier.visitConjunction`: the doc claimed "{@code Fa} together with
{@code bRa} becomes {@code bMa}", following a wrong code comment, but the rule fires when the F's
operand equals the release's *left* (releasing) operand — `F a ∧ (a R b) → a M b`, which is sound
because `a M b` is exactly `a R b` plus `F a`; the comment "Fa & bRa -> bMa" in the code (which I
may not edit, R3) mislabels the operands and the owner may want to fix it. The rule list is also
completed with the absorption rules it had omitted. Two more semantic claims were wrong:
`PropositionalSimplifier` did not leave "the temporal structure untouched" (its unit propagation
replaces temporal subformulas by constants and it factors shared disjuncts/conjuncts), and
`SyntacticSimplifier` did not "subsume the propositional laws" of `PropositionalSimplifier` (the
factoring rule has no counterpart). `SimplifierRepository`'s SYNTACTIC/SYNTACTIC_FAIRNESS/
SYNTACTIC_FIXPOINT did not "put the formula into negation normal form":
`substitute(Formula::nnf)` replaces every *maximal* temporal subformula by its nnf and keeps the
propositional skeleton (`Negation`/`Biconditional` survive, and the pipeline output can still
contain a biconditional); SYNTACTIC_FIXPOINT also failed to mention its initial nnf step.
`NormalForms.toCnf`/`toDnf` now document that only inclusion-minimal clauses/terms are returned
(verified against `UpwardClosedSet.representatives` and the subsumption-maintaining `insert` used
by `union`/`intersection`), that the sets are unmodifiable, and that a negation or biconditional in
the propositional skeleton throws `UnsupportedOperationException` (the visitors leave those cases
to `Visitor`'s throwing defaults — previously undocumented). `DeduplicationRewriter`'s complexity
claim was backwards: the traversal visits every occurrence, so it is linear in the syntax tree,
and the cache only keeps each distinct subformula from being rebuilt. `LiteralMapper`'s mapping
does not record "every original index" — it ends at the highest index the formula uses (trailing
unused indices get no entry at all, not `UNDEFINED`). The package-info claimed
`SyntacticSimplifier` rewrites "until it stabilizes" (it is a single bottom-up pass; only
SYNTACTIC_FIXPOINT iterates), that the fairness simplifier works "under a syntactic fairness
assumption" (it simplifies FG/GF formulas, no assumption involved), and that `NormalForms`
computes "the negation normal form and the positive forms" (it computes CNF/DNF over temporal
atoms). Smaller fixes: `CombineUntilVisitor`'s "as few U operators as possible" dropped,
`apply(LabelledFormula)` states that trailing unused atomic propositions are dropped via
`LabelledFormula.of`, the X visitors state where pushed X operators end up, and a malformed
`{@param}` tag on a private constructor of `SyntacticSimplifier` was replaced. The full gate
including `Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`, `blockcheck.py`,
`spellown.py` and the terminology greps is green. No STYLE.md amendment was needed.

Notes for the owner (not filed in `ISSUES.md` because no behaviour is wrong):
`DeduplicationRewriter.deduplicate` and `LiteralMapper.shiftLiterals` have no callers in
`src/main` (dead public API — worth knowing before the site is pruned); the mapping of
`ShiftedLabelledFormula` is shorter than the input's atomic-proposition list whenever the formula
leaves trailing indices unused. Unit 9 (`owl.ltl.visitors`, 11 files) is next; while fact-checking
this unit I read `Converter`, `PropositionalVisitor`, `BinaryVisitor`, and `Visitor` (their docs
looked sound, and `PropositionalVisitor`'s "Boolean connectives are left to the implementation"
plus `Visitor`'s throwing defaults are what the new `NormalForms` @throws rests on) but did not
edit them.

---

## 2026-11-03 — Claude (glm-5.3) — unit 7

**Claim:** unit 7 (`owl.ltl` — `Formula`, operators, factories, 23 files)
**Status:** done
**Commits:** 0e71556e Improve the javadoc of the LTL formula and operator classes (unit 7)

All three phases done. Every documented claim of the unit was re-read against the implementation
(the `EquivalenceClass` interface was checked against `JBddEquivalenceClassFactory`, the
pure-eventual/universal claims against `SyntacticSimplifier` in unit 8's package, read-only). No
code defects found, so no new `ISSUES.md` entries. The worst doc bug was `WOperator`'s satisfaction
condition: "every suffix that does not satisfy psi satisfies phi" is wrong whenever psi releases the
obligation and later fails again (W(phi,psi) with psi true only at position 0 holds although phi
fails later); the doc now states the fixpoint semantics. Two claims were confirmed false with a
throwaway probe and are now corrected: `Formula.unfold` is *not* "saturated" —
unfold(unfold(p0 U p1)) grows the formula, and only the class-level unfold of `EquivalenceClass` is
idempotent — and the `Conjunction`/`Disjunction` varargs constructors do not "deduplicate":
`Set.of` rejects duplicate operands with `IllegalArgumentException` while the collection
constructors silently deduplicate (the asymmetry is now stated on both constructors). The
`isPureEventual`/`isPureUniversal` docs had the inductive definition wrong (constants are both,
negations and biconditionals are neither, X propagates) and the simplifier usage swapped (the
simplifier collapses `F` over an eventual operand and `G` over a universal one). Other corrections:
`SyntacticFragment.FGMU` excluded "both release operators" while including the strong release `M`;
the sigma-2/pi-2 glosses ("Boolean combinations of sigma-1 under a leading F") contradict the
classifier and were replaced by the classify rule with probed examples; `isGfCoSafety`/`isFgSafety`
require the *inner* formula (`F phi`/`G phi`) to be co-safety/safety, not `phi`; `EquivalenceClass`
did not document that `encode` only converts AP_SEPARATE to AP_COMBINED and throws otherwise.
Phase 3 added compiling usage examples to `Formula`, `LabelledFormula`, and `EquivalenceClass`
(probe verified both compilation and the commented outputs). The full gate including
`Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`, `blockcheck.py`, `spellown.py` is
green. No STYLE.md amendment was needed.

Notes for the owner (not filed in `ISSUES.md` because no documented behaviour is wrong): the
varargs-vs-collection constructor asymmetry of `Conjunction`/`Disjunction` is a deliberate-looking
fail-fast but is surprising; `MOperator.of` compares `rightOperand == BooleanConstant.TRUE` by
reference (works, since the constants are singletons, and is annotated accordingly); the method
names `SyntacticFragments.isCoSafetySafety`/`isSafetyCoSafety` suggest a co-safety/safety
combination but simply test the sigma-2/pi-2 classes. Unit 8 (`owl.ltl.rewriter`, 13 files) is next;
while reading `SyntacticSimplifier` I did not edit it, but its `visit(MOperator)`/`visit(ROperator)`
rules looked sound at first glance.

---

## 2026-11-03 — Claude (glm-5.3) — unit 7

**Claim:** unit 7 (`owl.ltl` — `Formula`, operators, factories, 23 files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 7, phases 1–3.

---

## 2026-11-03 — Claude (glm-5.3) — unit 6

**Claim:** unit 6 (`owl.automaton.minimization` + `owl.automaton.determinization`, 4 files)
**Status:** done
**Commits:** 9a6a57e8 Improve the javadoc of the minimization and determinization classes (unit 6)

Phases 1 and 2 done (the unit carries no phase-3 asterisk). Every documented claim was re-read
against the implementation. No code defects found, so no new `ISSUES.md` entries. The worst doc
bug was in `Determinization.determinizeCoBuchiAcceptance` and `BreakpointState`: the tracked
subset keeps the runs that do **not** cross an edge carrying color 0 — the rejecting color under
`Fin(0)` — but the docs said "has not crossed an accepting edge" (reading color-0 edges as
"accepting" because they are the acceptance-set edges); all such spots now say "an edge carrying
the rejecting color {@code 0}", the undocumented reset of the subset (to all successors, and to
all initial states initially) is now stated, and the vague "last marking" became "last reset".
The `determinization` package-info claimed the construction runs "as the first step of the
determinization pipeline in owl.translations.nbadet" — false, `nbadet` has its own determinization
and never touches this class; the real users are the containment checks of
`LanguageContainment.containsCoBuchi`/`containsAll` and `NBA2LDBA.applyLDBA`
(`determinizeAllAcceptance` for inputs with trivial acceptance), and the package-info now says
so. `GfgCoBuchiMinimization`'s summary claimed normalization makes "only the edges leaving a safe
component carry the rejecting colour" — normalization *adds* color 0 to every edge crossing
between components but keeps already-rejecting intra-component edges, and centralization prefers
non-rejecting edges and redirects the rejecting ones plus the initial state into a frontier of
maximal safe components; the paragraph now describes that. British spellings ("colour",
"behaviour") and "nondeterministic" were aligned with STYLE.md. The ICALP_19_2 attribution
(AK19, Abu Radi and Kupferman, "Minimizing GFG Transition-Based Automata") was verified against
`owl.Bibliography` and matches the `gfg-minimisation` CLI command's own description. The full
gate including `Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`, `blockcheck.py`,
`spellown.py` is green.

Note for the unit-13 agent (not filed in `ISSUES.md` because it is a doc bug in that unit's
files, which I may not edit per R7): `owl/translations/nba2ldba/package-info.java` claims the
automaton "is determinized by the breakpoint construction of
`owl.automaton.determinization.Determinization`, yielding a co-Büchi automaton" — `NBA2LDBA`
actually uses `determinizeAllAcceptance` (the subset construction, for inputs with trivial
acceptance) and its own `BreakpointAutomaton` for the general case; neither call yields a
co-Büchi automaton. The unit-13 doc should be corrected when that package is claimed. Unit 7
(`owl.ltl` — `Formula`, operators, factories, 23 files) is next.

---

## 2026-11-03 — Claude (glm-5.3) — unit 6

**Claim:** unit 6 (`owl.automaton.minimization` + `owl.automaton.determinization`, 4 files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 6, phases 1–2.

---

## 2026-11-03 — Claude (glm-5.3) — unit 5

**Claim:** unit 5 (`owl.automaton.algorithm` + `owl.automaton.algorithm.simulations`, 21 files)
**Status:** done
**Commits:** 5da18dbe Improve the javadoc of the language algorithms (unit 5);
486ab9b4 Improve the javadoc of the simulation classes (unit 5);
723e4433 Report four defects found while documenting unit 5

Phases 1 and 2 done (the unit carries no phase-3 asterisk). Every documented claim was re-read
against the implementation. Four code defects surfaced and are reported as I-16 through I-19 in
`ISSUES.md`; I-16, I-17 and I-18 were confirmed with one throwaway probe covering all three
(`LanguageMembership.contains(a b (c)^w)` on the chain automaton for exactly that word returned
false while the reversed-prefix word returned true; `SccDecomposition.of(...).scc(3)` threw NPE;
`Transition.isValid` on a state with one accepting and one non-accepting edge under the same
valuation contradicted its documented contract in both directions). I-16 is the worst:
`LanguageMembership` consumes the prefix of an ultimately periodic word **in reverse order**,
so `contains` decides membership of a different word whenever the prefix has more than one
letter — the doc now says so. I-17: `SccDecomposition.scc` NPEs on states in no component and
its documented `IllegalArgumentException` is unreachable. I-18: `Transition.isValid` decides
acceptance by *any* edge from the base state rather than an edge to the recorded target. I-19:
`ForwardDirectLookaheadSimulation` stores but never consults `knownPairs`.

Doc bugs fixed without an ISSUES entry: `BackwardDirectSimulation` had the losing condition of
the game inverted (Duplicator, not Spoiler, loses when Spoiler reaches an initial state);
`BuchiSimulation.backwardSimulation` claimed Duplicator moves in the right automaton although
both players move in the left one; `MultiPebble.universe`/`successors` build tuples of *exactly*
k pebbles, not at most k; `SccDecomposition.bottomSccs` claimed bottom components are
non-transient although a dead-end singleton qualifies; `anyMatch`/`allMatch` carried copied
java.util.stream boilerplate with links to anchors that do not exist in this package (dropped
in favour of own words); `NeighborType.dominates` claimed a valuation implication where the code
requires equality; `Neighborhood.dominates` missed the available-valuation containment;
`Pebble.predecessors` documented a `NoSuchElementException` that the guarding filter makes
unreachable; `BuchiSimulation.automatonTrivial` (private) claimed to test for an empty state set.
The `ColorRefinement` docs cited an algorithm name "StrongFairSimulationReduction" from Etessami
and Holzmann 2000 that I could not verify anywhere (no `Bibliography` entry, no web evidence) —
the citation is softened to the paper plus a description of what the code does, following the
unit-4 precedent for unverifiable attributions. Three stray orphaned doc comments in
`SccDecomposition` (shadowed duplicates from an older round) were deleted.

Terminology decision: the simulations docs personify the players with gendered pronouns
("her pebble") inconsistently (Spoiler and Duplicator both got "her" in different files); all
such pronouns are replaced by possessives ("Spoiler's pebble"). Prose keeps "color" per the
binding STYLE.md rule; identifiers such as `NeighborType.colour()` stay as written. The
simulations package-info no longer promises "bisimulation" relations (none exist in the code)
and no longer lists "Büchi simulation" as a relation (it is the engine, not a relation). The
full gate including `Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`,
`blockcheck.py`, `spellown.py` is green. No STYLE.md amendment was needed.

Notes for the owner (not filed in `ISSUES.md` because no documented behaviour is wrong):
`BuchiSimulation.compute` always instantiates `new OinkGameSolver()` directly instead of the
default constructor that falls back to the Zielonka solver when no Oink executable is available;
`compute` does not restore the overridden log levels when it throws; `LanguageEmptiness.isEmpty`
carries a commented-out Büchi branch and two TODOs (move to exploration stage, direct algorithm).
`ISSUES.md` line 216 (I-12's file path, unit 3) is still the one pre-existing over-100 line the
gate's `awk` flags when `ISSUES.md` is in the diff. Unit 6 (`owl.automaton.minimization` +
`determinization`, 4 files) is next.

---

## 2026-11-03 — Claude (glm-5.3) — unit 5

**Claim:** unit 5 (`owl.automaton.algorithm` + `owl.automaton.algorithm.simulations`, 21 files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 5, phases 1–2.

---

## 2026-11-03 — Claude (glm-5.3) — unit 4

**Claim:** unit 4 (`owl.automaton.edge` + `owl.automaton.hoa` + `owl.automaton.symbolic`, 17 files)
**Status:** done
**Commits:** a300ad65 Improve the javadoc of the edge classes (unit 4);
3d737682 Improve the javadoc of the HOA reader and writer (unit 4);
e9afdeae Improve the javadoc of the symbolic automaton representation (unit 4);
3d9215fb Improve the javadoc of the symbolic solver and construction classes (unit 4);
9df88047 Report the typeOf exception mismatch found while documenting unit 4

All three phases done. Every documented claim of the unit was re-read against the implementation.
One code defect is reported as I-15 in `ISSUES.md` and was confirmed with a throwaway probe:
`VariableAllocation.typeOf` documents `IllegalArgumentException`, but both concrete
implementations range-check first and throw `IndexOutOfBoundsException` (probe:
`SymbolicAutomaton.of(HoaReader.read(...)).variableAllocation().typeOf(999)`). The worst doc bugs
were in `SymbolicAutomaton`: the initial states do *not* have every colour unset — the BDD leaves
the colour variables unrestricted, only the state variables are in the support; "a single symbolic
state stands for exponentially many explicit ones" was false (a state is one bit vector; it is the
diagrams that stand for exponentially many states or edges); and the package-private "constructor"
is a factory. The `SymbolicDRA2DPAConstruction` docs cited KMWW17 and "index appearance records" —
the class keeps the state space instead of tracking appearance records, and
`LtlTranslationRepository` does not associate KMWW17 with any code here, so the citation is dropped
and replaced by a description of what the code does. `HoaReader` did not "blow up the state space"
on state acceptance — `ToTransitionAcceptance` only pushes the state marks onto the outgoing edges.

A suspicion that was *refuted* by a probe, so the next agent does not re-chase it: `HoaReader`'s
`parity` branch never checks the acceptance formula itself, but the bundled jhoafparser runs with
its default `validate` flag on, whose `HOAIntermediateCheckValidity` rejects an acc-name that does
not match the acceptance formula syntactically — a mismatched `parity` header is rejected at parse
time (probe output in the entry for the claim of unit 4). The docs now say the parity check is
performed by the bundled parser.

Terminology decision: this unit writes "color" in prose, following the binding `STYLE.md`
§Terminology (US spelling); identifiers such as `colours()` and `COLOUR` stay as written. Unit 2
deliberately kept "colour" in two prose spots outside this unit (`MutableAutomaton.java:78`,
`Views.java:571`), so whoever owns those files in a later consistency pass should align them.

Notes for the owner (not filed in `ISSUES.md` because no behaviour is wrong): `doc/FORMATS.md`
still claims that parsing state acceptance "may blow up the state space", which the code
contradicts (see above); `SequentialVariableAllocationCombiner.globalToLocal(int,
VariableAllocation)` is a public method that always throws `UnsupportedOperationException` —
documented as such, but unimplemented; `NumberingStateEncoderFactory.create` throws on exactly
`Integer.MAX_VALUE` states with the misleading message "Cannot encode automaton using 32 bits".
`HoaWriter.java` line 165 is a pre-existing *code* line over 100 columns that cannot be shortened
without a code edit (R3), and `ISSUES.md` line 216 (I-12's file path) is likewise over 100 — the
`awk` step of the gate flags both. The full gate including `Xdoclint:all,-missing` plus
`reflow.py --dry`, `emptytags.py`, `blockcheck.py`, `spellown.py` is green. Phase 3 added usage
examples to `Edge`, `HoaReader`, `HoaWriter`, and `SymbolicAutomaton`. No `STYLE.md` amendment was
needed. Unit 5 (`owl.automaton.algorithm` + `simulations`) is next.

---

## 2026-11-03 — Claude (glm-5.3) — unit 4

**Claim:** unit 4 (`owl.automaton.edge` + `owl.automaton.hoa` + `owl.automaton.symbolic`, 17 files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 4, phases 1–3.

---

## 2026-11-02 17:40 — Claude (glm-5.3) — unit 3

**Claim:** unit 3 (`owl.automaton.acceptance` + `optimization` + `transformer` + `degeneralization`, 21 files)
**Status:** done
**Commits:** 73d57e4a Improve the javadoc of the acceptance condition classes (unit 3);
c73db948 Improve the javadoc of the acceptance optimization classes (unit 3);
1aa4de1b Improve the javadoc of the transformer and degeneralization classes (unit 3);
c9f9c514 Report three defects found while documenting unit 3

All three phases done. Every documented claim of the unit was re-read against the implementation.
Three code defects surfaced and are reported as I-11 through I-13 in `ISSUES.md`; all three were
confirmed with a throwaway probe (see the entries for the probes' outcome). I-11 is
`ParityAcceptance.acceptingSet`/`rejectingSet` returning `Optional.empty()` although the empty set
of indices witnesses the (negated) expression whenever the priorities include none of the right
parity; the overrides are now documented with the singletons they return. I-12 is
`minimizeMergePairs` computing its index-removal set with `andNot` on an initially empty `BitSet`,
so merged pairs are never removed from the condition — its doc now states that they remain. I-13
is `minimizePriorities` looking up the first colour of an edge for max parity although it
collected the last, which crashes on multi-coloured edges. The worst doc bug was the hierarchy
boilerplate repeated on seven classes, claiming a subclass guarantees a *weaker* condition — it
guarantees a more specific one; the paragraph is now correct on `EmersonLeiAcceptance` and the
copies on the leaves are a one-line pointer. Also corrected: `RabinAcceptance.ofPartial`'s claim
that the parent class accepts Fin-less disjuncts (it rejects them too),
`GeneralizedRabinAcceptance.ofPartial`'s "at most one" Fin literal (exactly one is required), and
the "weaker condition"/"guessing the order" phrasings in three package-infos. Phase 3 rewrote the
two Rabin class docs into prose and added a usage example to `OmegaAcceptanceCast`. The full gate
including `Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`, `blockcheck.py`,
`spellown.py` is green. One STYLE.md amendment was made: the `Fin`/`Inf` capitalization rule in
§Terminology (the package mixed `{@code inf}`, `<b>Inf</b>` and `{@code Inf}`). TOOLING.md gained
a recipe for the throwaway probes used to confirm the defects.

Notes for the next agent: `RabinAcceptance.java` line 120 is a pre-existing *code* line over 100
columns (a `// TEMPORAL_FIN` comment) that cannot be shortened without a code edit (R3), so the
`awk` step of the gate flags it for anyone touching that file. By my reading the wrap-around loop
in `BuchiDegeneralization.transformEdge` and the `rejectingSet` branch in
`AcceptanceOptimizations.removeDeadStates` are unreachable dead code; no ISSUES entries were
filed since no behaviour is wrong, but the owner may want to know. Unit 4 (`owl.automaton.edge`,
`hoa`, `symbolic`) is next.

---

## 2026-11-02 16:10 — Claude (glm-5.3) — unit 3

**Claim:** unit 3 (`owl.automaton.acceptance` + `optimization` + `transformer` + `degeneralization`, 21 files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 3, phases 1–3.

---

## 2026-11-02 15:50 — Claude (glm-5.3) — unit 2

**Claim:** unit 2 (`owl.automaton` core, 15 top-level files)
**Status:** done
**Commits:** 9f176a53 Improve the javadoc of the owl.automaton core classes (unit 2);
8cc91bd7 Report two defects found while documenting unit 2

All three phases done. Every documented claim of the unit was re-read against the
implementation. Two code defects surfaced and are reported as I-9 and I-10 in `ISSUES.md`;
both were confirmed with a throwaway probe (see the entries for the commands' outcome).
I-9 is `Automaton.initialState`, which throws `NoSuchElementException` on automata without
initial states although the doc promised `null` — the doc now states the throwing behaviour.
I-10 is the missing determinism check in `BooleanOperations.deterministicUnion` for operands
that have a rejecting acceptance set (the probe showed a silently dropped branch, i.e. a
wrong language, not just a missing check); the docs now say exactly which operands are
verified. The other accuracy corrections are listed in the commit message of 9f176a53; the
largest ones are the `moveAtoB` union semantics (jump edges are available at every state of
the first component, not only at dead ends) and the `LIMIT_DETERMINISTIC` notion, which now
matches what `AutomatonUtil.ldbaSplit` actually checks. Phase 3 added compiling usage
examples to `HashMapAutomaton` and `BooleanOperations`. The full gate including
`Xdoclint:all,-missing` plus `reflow.py --dry`, `emptytags.py`, `blockcheck.py`, `spellown.py`
is green. No STYLE.md amendment was needed; prose keeps "colour" to stay consistent with
the `Edge.colours()` identifier.

Next agent: unit 3 covers `owl.automaton.acceptance` — while fact-checking this unit I read
`EmersonLeiAcceptance.rejectingSet`, `OmegaAcceptanceCast` (the cast maps), and
`ParityAcceptance.complement`/`Parity.max` but did not edit them; their docs looked sound at
first glance. `Views.convertParity` builds its view on a fresh default `BddSetFactory`
instead of the source's — I investigated and deemed it benign (every `getBddSetFactory()`
call returns a fresh factory anyway), so there is no ISSUES entry for it.

---

## 2026-11-02 14:05 — Claude (glm-5.3) — unit 2

**Claim:** unit 2 (`owl.automaton` core, 15 top-level files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 2, phases 1–3.

---

## 2026-11-02 13:20 — Claude (glm-5.3) — unit 1

**Claim:** unit 1 (`owl` root, `owl.util`, `owl.util.annotation`)
**Status:** done
**Commits:** d51f15a3 Correct the javadoc of the owl.util classes against the code;
30c9ca80 Fix overstated claims in the owl.util package docs;
84515c55 Report four defects found while documenting unit 1

All three phases done. Every documented claim of the unit was re-read against the
implementation. Four code defects surfaced and are reported as I-5 through I-8 in
`ISSUES.md`; two of them (I-5 `ArraysSupport.newLength` violating its minimum-growth
bound, I-6 `Statistics.geometricMean` returning `Infinity`) were confirmed with a
throwaway probe and the docs now describe the behaviour as it is. The worst doc bug was
`OwlVersion.getNameAndVersion`, which claimed a stack-trace search that the code never
performs — it reads the jar manifest. `Bibliography` and the two remaining package
descriptions needed no factual correction; the `owl.util.annotation` package-info claimed
"every package" carries the non-null annotation, but `owl.command` and the third-party
packages do not (weakened to "nearly every"). The linters (`reflow.py --dry`,
`emptytags.py`, `blockcheck.py`, `spellown.py`) and the full gate, including a
`Xdoclint:all,-missing` run, are green. No STYLE.md amendment was needed for this unit.

Next agent: the `takeSmallest` tie-breaking and the `evaluate` exception semantics in
`owl.util.ParallelEvaluation` are now stated precisely; unit 15 (ltl2dpa etc.) may want
to cross-check its own docs against them.

---

## 2026-11-02 12:06 — Claude (glm-5.3) — unit 1

**Claim:** unit 1 (`owl` root, `owl.util`, `owl.util.annotation`, 7 files)
**Status:** in progress

Starting accuracy/consistency/readability improvement of unit 1, phases 1–3.

---

## 2026-11-02 — infrastructure session — infra

**Status:** done

Created the coordination layer for the improvement effort: `AGENTS.md` at the repository
root, and `doc/agent-docs/` with `RULES.md` (owner's hard rules, immutable), `STYLE.md`
(writing standard distilled from the conventions of the first ~50 doc commits),
`TOOLING.md` (build/verify recipes and the `~/.cache/owl-docs/` helper scripts),
`PLAN.md` (the three improvement phases and 20 work units), `ISSUES.md`, and this log.

Context for whoever starts next: the branch already carries ~50 commits of javadoc
(c. +15,800 lines over 285 files, October 2026). Coverage of the generated site is
complete except the two blocked items in `ISSUES.md` (I-2 `owl.grammar` ANTLR rows, I-3
implicit default constructors). That earlier work was produced with the batch generator
(`~/.cache/owl-docs/docgen.py`) — for improvement work prefer hand-editing plus
`reflow.py --dry` (see `TOOLING.md`). One known code defect is already recorded as I-1
(`EmersonLeiAcceptance.equals`); if you touch that class, describe the behaviour as it is.

---

## History before 2026-11-02 (summary, written retroactively)

The first ~50 commits on `javadoc-documentation` (October 2026) documented the entire
rendered API site: package-info files for every package, class-level docs for all types,
and member docs everywhere the site showed a signature only. Highlights in order:
2ee56ecc (all package-info files), 9ed5e895/5db9a1b5 (Formula and LTL operators),
ce1dd891 (automaton API and acceptance), 0f1720af (LtlTranslationRepository and its
enums), 3b45127d (Rabin pairs, ACD), 824240ec (games, AIGER), 842c9eca (propositional
API, SAT), 1822e6ac (BDD sets, MTBDDs), 698e1911 (bibliography), and a tail of polish
commits fixing wrapping, hyphenation, and parser quirks of the generator pipeline. See
`git log --oneline main..javadoc-documentation` for the full list.
