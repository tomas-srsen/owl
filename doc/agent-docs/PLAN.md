# Work plan for the javadoc improvement effort

Status: 2026-11-02. The branch `javadoc-documentation` carries ~50 commits of documentation
work: every member rendered on the API site is documented, except two groups blocked on
build-file or code edits (see `ISSUES.md` I-2 and I-3). The owner has set the direction for
the next round — improve what is there, in three dimensions, roughly in this order:

1. **Accuracy** — re-verify factual claims against the code.
2. **Consistency** — terminology and style uniform across all classes.
3. **Readability** — understandable prose and usage examples on the most-used API.

Work the phases in order per work unit (a unit can finish all three phases before the next
one starts). Phases 1 and 2 apply to every unit; phase 3 applies to the units marked with
an asterisk (`*`) — the consumer-facing core of the library.

## The phases, concretely

### Phase 1 — Accuracy re-verification

For each class in your unit, read the javadoc *against the implementation* and fix every
claim that does not hold. The known risk classes, in order of how often they have bitten:

- **Paper/construction attributions.** Cross-check every `Bibliography` citation against
  the enum constants in `owl/translations/LtlTranslationRepository.java` — it is the
  authority for which translation implements which paper. (Past error: attributing
  GANDALF_17 to `ltl2dela` instead of `owl.translations.delag`.)
- **`@throws` and `@param` contracts.** Every documented exception must be thrown in the
  code path (`Preconditions.*`, explicit `throw`, `assert`); every claimed nullability,
  mutability, or totality must be visible in the implementation.
- **Complexity and performance claims** ("linear", "minimal", "the number of ...") —
  verify the loop structure or delete the claim.
- **Operator semantics and duality** — check `Fixpoint.LeastFixpoint`/`GreatestFixpoint`
  and `not()` on the operator classes.

Anything that looks like a genuine code defect goes into `ISSUES.md` (R4); the doc then
describes the behaviour as it is.

### Phase 2 — Consistency sweep

- Terminology against `STYLE.md` §"Terminology" (`grep` is your friend:
  `grep -rn 'Buchi' --include='*.java' src/main/java/owl` finds prose violations).
- Tag style: lower-case continuation, no trailing period, 4-space hanging indent, no
  empty tags (`emptytags.py`).
- Wrapping and `<p>` placement: `python3 ~/.cache/owl-docs/reflow.py --dry` reports
  violations; fix what it lists.
- Summary sentences: third person, verb-first. Rewrite docs that merely echo the signature.

### Phase 3 — Readability and examples (`*` units only)

- Rework thin or telegraphic docs on the classes a consumer touches first into full,
  readable prose — same domain assumptions, but complete sentences and concrete
  statements (see `STYLE.md` §"Audience and tone").
- Add a short usage example to the class-level doc where it helps (`STYLE.md`
  §"Examples"): it must compile against the real signatures and stay under ~10 lines.
- Add `{@link}`s where a consumer would otherwise have to hunt for the related type.

## Work units

Status is `todo` / `claimed by <agent> <date>` / `done <commit-sha>`. Update the table in
your final commit for the unit. File counts in parentheses are the guide for sizing; take
one unit at a time.

| # | Unit (packages) | Phases | Status |
|---|------------------|--------|--------|
| 1 | `owl` root, `owl.util`, `owl.util.annotation` (7) | 1–3 `*` | done d51f15a3, 30c9ca80 |
| 2 | `owl.automaton` core — `Automaton`, `MutableAutomaton`, views, utilities (15) | 1–3 `*` | done 9f176a53, 8cc91bd7 |
| 3 | `owl.automaton.acceptance` + `optimization` + `transformer` + `degeneralization` (21) | 1–3 `*` | done 73d57e4a, c73db948, 1aa4de1b |
| 4 | `owl.automaton.edge`, `owl.automaton.hoa`, `owl.automaton.symbolic` (17) | 1–3 `*` | done a300ad65, 3d737682, e9afdeae, 3d9215fb |
| 5 | `owl.automaton.algorithm` + `owl.automaton.algorithm.simulations` (21) | 1–2 | done 5da18dbe, 486ab9b4 |
| 6 | `owl.automaton.minimization` + `owl.automaton.determinization` (4) | 1–2 | done 9a6a57e8 |
| 7 | `owl.ltl` — `Formula`, operators, factories (23) | 1–3 `*` | done 0e71556e |
| 8 | `owl.ltl.rewriter` (13) | 1–2 | done 1ed980e6 |
| 9 | `owl.ltl.visitors` (11) | 1–2 | done d4b59fe6 |
| 10 | `owl.ltl.parser` + `owl.ltl.robust` + `owl.ltl.util` + `owl.ltl.algorithms` (18) | 1–3 `*` | done 4ba722e2 |
| 11 | `owl.translations` root + `owl.translations.rabinizer` (16) | 1–3 `*` | done 03582147 |
| 12 | `owl.translations.delag` + `owl.translations.ltl2dela` (12) | 1–3 `*` | done 08bf989f, 073531e0 |
| 13 | `owl.translations.nbadet` + `owl.translations.nba2ldba` (15) | 1–2 | done 68efcced |
| 14 | `owl.translations.canonical` + `owl.translations.mastertheorem` (17) | 1–2 | done 650f2d12, ad7957ef |
| 15 | `owl.translations.ltl2dpa` + `ltl2ldba` + `ltl2dra` + `ltl2nba` (23) | 1–3 `*` | done af38b736 |
| 16 | `owl.collections` (13) | 1–3 `*` | done 8e3cdb58, e4a3ced2 |
| 17 | `owl.bdd` + `owl.bdd.jbdd` + `owl.logic.propositional` + `owl.logic.propositional.sat` (18) | 1–3 `*` | done 5b70e7a8, 8b7fbcf8 |
| 18 | `owl.cinterface` (12) | 1–2 | done ae6f96fa, ac98cb3e |
| 19 | `owl.command` (10) | 1–3 `*` | done 1e47165d, 9d5e7425 |
| 20 | `owl.game` + `owl.game.algorithms` + `owl.game.output` (16) | 1–2 | done c361067c, 76da6a9d, 030271fd |

`owl.thirdparty` is out of scope (excluded from the generated site, R9).

## Claiming work

Agents may run concurrently, so coordination happens through `WORKLOG.md`:

1. Pick a `todo` unit nobody has claimed in `WORKLOG.md`.
2. Append a claim entry to `WORKLOG.md` **before** editing any file, and commit it
   immediately — the commit timestamp settles races if two agents claim the same unit.
3. If you must abandon a unit, set its status back to `todo` and note why in the log.
4. When done, run the verification gate, commit the documentation changes, and append a
   summary entry with the commit SHA; update this table's Status column in the same commit.

Units are independent: never edit files outside your claimed unit (R7), and base your
phase-2/3 decisions on the docs as you find them, not on plans you announced in the log.

## Definition of done (per unit)

- Phase 1: every documented claim on the classes of the unit has been re-read against the
  implementation; suspect code behaviour is in `ISSUES.md`.
- Phase 2: `reflow.py --dry`, `emptytags.py`, and the terminology greps over the unit's
  files report nothing; no doc block merely echoes a signature.
- Phase 3 (where applicable): the central classes of the unit have readable class-level
  docs, and the entry-point classes have a compiling usage example.
- Verification gate green (see `TOOLING.md`); changes committed in logical steps;
  `WORKLOG.md` entry and the status table updated.

## When all units are done

- Re-run `htmlgap.py --members` and `pagemissing.py` against a fresh site build to confirm
  nothing regressed to signature-only.
- Run the full `Xdoclint:all,-missing` variant of the gate once over the whole tree.
- Append a closing summary to `WORKLOG.md` listing every issue reported to `ISSUES.md`
  during the effort, so the owner has one place to look before merging.
