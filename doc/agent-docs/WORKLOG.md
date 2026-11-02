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
