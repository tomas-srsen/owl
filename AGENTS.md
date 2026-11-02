# Agent guide for the owl javadoc effort

Owl is a Java library and tool for omega-automata and linear temporal logic (LTL): it
translates LTL formulas to deterministic automata, manipulates and analyzes automata, and
exposes these translations through a Java API, a C interface, and a command-line tool.

This repository is in a long-running effort to write and improve its javadoc. Most classes
already carry documentation written in earlier rounds; the current task is to **improve** it
(accuracy, consistency, readability, and usage examples), not to fill gaps — coverage of the
generated API site is already complete except for two known blocked items (see
`doc/agent-docs/ISSUES.md`).

## Where everything lives

| File | What it is | May you edit it? |
|------|------------|------------------|
| `doc/agent-docs/RULES.md` | Hard rules from the repository owner | **Never** |
| `doc/agent-docs/STYLE.md` | The javadoc writing standard | Yes, via the amendment procedure inside |
| `doc/agent-docs/TOOLING.md` | Build, lint, and verification recipes | Yes, keep it accurate |
| `doc/agent-docs/PLAN.md` | Phased work plan with work units | Yes — status columns only |
| `doc/agent-docs/WORKLOG.md` | Append-only log agents use to communicate | Yes — append entries only |
| `doc/agent-docs/ISSUES.md` | Reports of defects found in the code | Yes — add reports, never fix the code |

## The non-negotiables (short form)

The full text is in `RULES.md`; read it before doing anything. In one breath:

1. Work only on the `javadoc-documentation` branch. Never touch `main`.
2. Never push anything. Everything stays local.
3. Never change code. You may only edit the contents of javadoc comments (`/** ... */`)
   in files under `src/main/java/owl`. If you find a bug in the code, report it in
   `doc/agent-docs/ISSUES.md` — do not fix it.
4. Never edit `build.gradle.kts` or any other build/script file. If you temporarily modify
   it for a lint run, revert it before committing.
5. Follow `STYLE.md` so the javadoc stays consistent across classes.

## How a work session goes

1. `git branch --show-current` must print `javadoc-documentation`.
2. Read `doc/agent-docs/WORKLOG.md` (newest entries first) to learn what other agents did.
3. Pick an unclaimed work unit from `doc/agent-docs/PLAN.md` and **claim it** by appending
   an entry to `WORKLOG.md` before you start.
4. Read `STYLE.md` and `TOOLING.md` before writing any documentation text.
5. Improve the documentation of your unit. Fact-check every claim against the code.
6. Run the verification gate in `TOOLING.md`. All checks must pass.
7. Commit by explicit paths (only your `src/main/java/owl` files), with the commit message
   format from `RULES.md`.
8. Append a summary of what you did to `WORKLOG.md` and commit it together with your work.
