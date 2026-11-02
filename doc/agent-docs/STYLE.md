# Javadoc writing standard

This file is the single authority for *how* documentation text is written. It is based on
the repository's own `CONTRIBUTING.md` §"Javadoc", the Oracle and Google Java style guides,
and the conventions established by the ~50 documentation commits already on this branch.
When this file and an external guide disagree, this file wins.

Agents **may amend** this file as they learn more about the project — see
"Amendment procedure" at the end. The sections marked *(binding)* must not be weakened.

## Audience and tone

Assume the reader knows omega-automata and LTL: never explain what a Büchi automaton or
the until-operator is. But write prose that a person enjoys reading — complete sentences,
concrete statements, no jargon used as filler, no sentence that merely echoes the method
name. When a class is central to the public API, add a short usage example (see
"Examples" below).

## What to document, what not to

- Every class, interface, enum, and record carries a class-level doc; every public and
  protected member that is part of the consumer API carries a doc.
- **Skip** `@Override` methods whose superclass or interface already has a doc — javadoc
  inherits it. Only re-document an override when the behaviour genuinely differs or the
  contract needs restating.
- **Skip** trivially generated members (`hashCode`, `toString`) unless their contract is
  surprising (`equals` often is — state the equivalence notion).
- **Do** document factories (`of(...)`, `copyOf`), builders, and every public static entry
  point, including the contract: what is returned, when it throws, whether the result is
  mutable, whether null is possible, whether the method is total.
- Internal-only helpers (private, package-private) may stay undocumented or get a short
  `//` comment.

## Layout and formatting *(binding)*

1. 100-column hard limit. Two-space indent; the javadoc ` * ` aligns under the declaration.
2. First sentence = summary, third person, starting with a verb: `Returns the acceptance
   condition of this automaton.` Typical openers: `Returns`, `Tests`, `Creates`, `Applies`,
   `Collects`, `Computes`, `Rewrites`, `Throws`.
3. Continuation paragraphs: blank ` *` line, then `<p>` attached to the first word.
   Omit the closing `</p>` — this matches the repository style:

   ```
    * <p>The order is total and consistent with {@link #equals}, which allows ...
   ```
4. Block tags continue with a **lower-case** sentence and have **no trailing period**:
   `@return the thing`, `@throws IllegalArgumentException if the state is unreachable`.
   (Required by `CONTRIBUTING.md`; roughly half the pre-existing repo violates it — all
   newly written or rewritten text must follow it.)
5. `@param` and `@throws` put the description on the following lines with a 4-space hanging
   indent; `@return` keeps its description on the tag line, wrapping with the same 4-space
   continuation:

   ```
    * @param automaton2
    *     the second automaton
    * @return true if the language of the first automaton is contained
    *     in the language of the second automaton
   ```
6. `{@link}` to types and members; `{@code}` for formula or notation snippets. Prefer
   linking over naming classes in prose. Cite literature with
   `{@value owl.Bibliography#X_CITEKEY}` / `{@link owl.Bibliography#X}` — never invent a
   reference.
7. No `@author`, no `@since` tags (the repository carries none).
8. Escape literal `<` and `>` in prose as `&lt;` and `&gt;` unless they are HTML tags.
9. Do not write a doc block that merely restates the signature; if there is nothing to say
   beyond the name, the doc is not ready yet.

## Terminology *(binding)*

- `Büchi` in prose, never `Buchi` (identifiers like `BuchiAcceptance` stay as written).
- `Fin` and `Inf` capitalized in prose, set in `{@code}`; the HOA output uses the same spelling.
- `non-deterministic` in prose (identifiers unchanged).
- `omega-automaton`, `omega-word` — ASCII, hyphenated.
- US spelling: `optimization`, `color`, `minimization`, `generalization`.
- Operator names follow `doc/FORMATS.md`: `X` next-time, `F` future, `G` global, `U` strong
  until, `W` weak until, `R` weak release, `M` strong release.
- Prefer the term already used by the majority of the codebase over a novel synonym; when
  you introduce a new standardized term, add it here (see amendment procedure).

## Fact-checking *(binding — the most important rule)*

Never state behaviour you have not read in the code. Open the implementation and confirm
the claim before writing it. Pitfalls that already occurred in this repository's drafts:

- **Which construction implements which paper.** The authority is
  `owl/translations/LtlTranslationRepository.java`, where each enum constant carries its
  `Bibliography.*_CITEKEY` and `*_DESCRIPTION` string. Example: GANDALF_17 (`MS17`) is
  `owl.translations.delag`, *not* `ltl2dela` (which is `SLM21` / UNDER_SUBMISSION_21).
- **Attributing an algorithm** (nested depth-first search, Safra, simulation games, ...) to
  code that does not implement it — read the method body first.
- **Claiming a factory simplifies in a specific way.** The safe phrasing is the
  repository's own: "The method examines the operands and might choose to construct a
  simpler formula. However, the size of the syntax tree is not increased."
- **Duality and semantics of operators.** Ground truth is the `Fixpoint.LeastFixpoint` /
  `GreatestFixpoint` marker on each operator class and their `not()` implementations.
- **`@throws` claims.** Only document an exception you saw thrown (`Preconditions.*`,
  explicit `throw`, `assert`) and describe it honestly: `assert` is disabled in production;
  `Preconditions` always throws.

If a claim cannot be verified from the code, describe only what is obvious from the
signature, or skip it. Do not guess. If unverifiable behaviour looks like a defect, report
it in `ISSUES.md` (see `RULES.md` R4).

## Examples

For the central, most-used API — `owl.automaton.Automaton` and its neighbourhood,
`owl.ltl.Formula` and the operator/factory classes, the acceptance classes, the
translation entry points in `owl.translations`, `owl.collections`, and the CLI in
`owl.command` — add a short usage example to the class-level doc when it genuinely helps:

```
 * <p>Parse a formula and translate it to a deterministic automaton:
 * <pre>{@code
 * Formula formula = Parser.formula("F G p");
 * Automaton<?, ?> automaton = LtlTranslationRepository.defaultTranslation()
 *     .apply(formula, ...);
 * }</pre>
```

Rules for examples: they must compile against the real API (check signatures before
writing them), show the two or three calls a consumer actually makes, and stay under ~10
lines. Do not add examples to internal helper classes — an example that has to mock half
the internals is worse than none. Note that `{@code ...}` inside `<pre>` disables HTML
markup and `{@link}` processing inside the block; write plain code there.

## Amendment procedure

This file improves as agents learn the project. To amend it:

1. Verify the new rule against the code or the rendered site — no drive-by rewrites.
2. Make the smallest change that captures the lesson; keep existing *(binding)* sections
   intact or strengthen them.
3. Record the change in the "Amendment log" below **and** in your `WORKLOG.md` entry, so
   other agents notice the new rule.
4. Commit the amendment together with the documentation work that motivated it.

### Amendment log

- 2026-11-02 — initial version, distilled from the conventions used by the first ~50
  documentation commits (written for the generator tooling) plus the owner's direction:
  re-verify accuracy, keep terminology consistent, write understandable prose, and add
  examples to the most-used API.
- 2026-11-02 — unit 3 — added the `Fin`/`Inf` capitalization rule to §Terminology; the
  acceptance docs mixed `{@code inf}`, `<b>Inf</b>` and `{@code Inf}` before.
