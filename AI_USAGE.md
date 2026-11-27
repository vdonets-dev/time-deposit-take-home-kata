# AI-assisted development

## Tools and configuration

| Item | Value |
|---|---|
| Coding agent | [Claude Code](https://docs.claude.com/en/docs/claude-code) with Claude Opus 5.5, run at the repository root |
| Project rules | [CLAUDE.md](CLAUDE.md), loaded automatically by Claude Code in every session in this repository |
| Review skill | [`.claude/skills/java-code-review/SKILL.md`](.claude/skills/java-code-review/SKILL.md): scope, what to look for, how to validate each finding, and the report format |
| Verification | `./mvnw clean verify` after every step; the endpoints were also called on the running application |

No other system prompts, sub-agents or MCP servers were used.

## Reproducing the setup

Prerequisites: Node.js 18 or newer and an Anthropic account or API key for Claude Code; JDK 21 and a
running Docker daemon to build and test the result.

```sh
npm install -g @anthropic-ai/claude-code
git clone <this repository>
cd time-deposit-take-home-kata
claude
```

Starting `claude` at the repository root loads `CLAUDE.md` and the review skill. Then:

1. Implement:

   > Implement the requirements in README.md in the java folder, following CLAUDE.md. Pin the
   > current behaviour of TimeDepositCalculator with tests before refactoring it, and run
   > ./mvnw verify after every step.

2. Review: run `/java-code-review`. It writes its findings to `review.md`. Each finding is then
   fixed or rejected by hand, and every fix is checked by `./mvnw clean verify`.

## AI-assisted work

| Part | Why AI was used | How the result was checked |
|---|---|---|
| Analysing the original calculator | Fast reading of the nested conditions into explicit boundary rules | Boundaries confirmed against the requirements |
| Characterization tests | Generating the boundary matrix (29/30/31, 44/45/46, 364/365/366) and rounding cases | Run against the original code before any refactoring |
| Refactoring into interest policies | Mechanical extraction once the tests were in place | Characterization tests stay green; the shared classes keep their original public API (`javap -public`) |
| Spring Boot layers, SQL, OpenAPI, Testcontainers | Boilerplate and wiring | Integration tests on PostgreSQL; ArchUnit for the dependency direction |
| Concurrency and rollback | Writing the race and rollback tests | Each test was shown to fail with the protection removed |
| Review | Looking for regressions with fresh eyes | Every finding reproduced before it was fixed; rejected findings stay unchanged |

Design and scope decisions, such as what to leave out, were made by hand and are recorded in
[java/README.md](java/README.md).
