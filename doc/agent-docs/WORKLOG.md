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
