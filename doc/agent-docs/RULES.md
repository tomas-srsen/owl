# Hard rules — immutable

These rules come from the repository owner. **No agent may edit, weaken, or delete this
file.** If a rule turns out to conflict with reality, describe the conflict in
`WORKLOG.md` and leave the decision to the owner. Everything else in `doc/agent-docs/`
may be improved by agents; this file may not.

## R1 — Branch

Work only on the branch `javadoc-documentation`. Never commit to `main`, never create other
branches, never rebase onto `main` without the owner's instruction. Before every commit,
`git branch --show-current` must print `javadoc-documentation`.

## R2 — Local only

Do not push. Do not create, add, or fetch from remotes; do not create tags. Everything
stays in this local repository. `git push` and anything like it is forbidden.

## R3 — Documentation only

You may only edit the text **inside** javadoc comments (`/** ... */`) of files under
`src/main/java/owl`, including the bodies of `package-info.java` files. Never change:

- any Java code, signature, modifier, or annotation (leave `@Override`,
  `@EverythingIsNonnullByDefault`, and similar annotations untouched),
- imports, license headers (GPL), or formatting outside doc comments,
- any file outside `src/main/java/owl`, with two exceptions: the coordination files under
  `doc/agent-docs/` and `AGENTS.md`, which follow their own edit policies.

In particular, never edit `build.gradle.kts`, `settings.gradle.kts`, `scripts/`, tests, or
`src/main/c` sources. If the verification gate in `TOOLING.md` requires temporarily
modifying `build.gradle.kts`, revert the file (`git checkout -- build.gradle.kts`) before
staging anything, and never commit it.

## R4 — Code defects are reported, never fixed

If you discover an error or suspicious behaviour in the code, add a report to
`doc/agent-docs/ISSUES.md` using the template there, and write the surrounding javadoc to
describe the behaviour **as it is**, not as it should be. Do not "fix" the code, even if
the fix looks like a one-liner.

## R5 — Consistency

Follow `STYLE.md` without exception for every sentence you write or rewrite. The point of
that file is that the documentation reads as if written by one person.

## R6 — Fact-checking

Never state behaviour you have not read in the code (details and known pitfalls are in
`STYLE.md` §"Fact-checking"). If a claim cannot be verified from the source, describe only
what is obvious from the signature, or leave it out.

## R7 — Commit discipline

- One logical unit of work per commit; do not mix packages or concerns.
- Stage files by explicit path (`git add src/main/java/owl/ltl/Formula.java`), never with
  `git add -A` or `git add .`. Never stage a file another agent is working on — check
  `WORKLOG.md` for active claims.
- Commit message format:
  - one-line imperative subject,
  - blank line, then a body explaining what changed and why,
  - end the message with:

    ```
    Co-Authored-By: Claude Code <noreply@anthropic.com>
    ```
- The verification gate in `TOOLING.md` must pass **before** every commit.

## R8 — Coordination

- Before starting work, read `WORKLOG.md`; claim your work unit there before touching
  files (see `PLAN.md` §"Claiming work").
- After finishing, append a summary entry to `WORKLOG.md` and commit it together with your
  documentation changes.
- Never rewrite or delete other agents' log entries; the log is append-only.

## R9 — Scope of documentation work

The target of the javadoc is the API a library consumer touches: every public and
protected member of classes in `src/main/java/owl`, plus a class-level doc for every
type. `owl/thirdparty` is excluded from the generated site (`build.gradle.kts` excludes
`**/thirdparty/**`) and is out of scope. Private and package-private internals may carry a
short comment or none; they are not the target of this effort.
