# AI-assisted development

## Tools and setup

| Item | Value |
|---|---|
| Coding agent | [Claude Code](https://claude.com/claude-code) (Anthropic's CLI agent), run in the terminal at the repository root |
| Model | Claude Opus 5.5 (`claude-opus-5-5`) |
| Project rules | [`CLAUDE.md`](CLAUDE.md), loaded automatically by Claude Code in every session in this repository |
| Tools the agent used | shell (Maven, git, curl, Docker), file read/write/edit |
| Verification loop | `./mvnw verify` after every step; the app was started locally and both endpoints were called through curl and Swagger UI |

### Reproducing the setup

```bash
npm install -g @anthropic-ai/claude-code   # or see https://docs.claude.com/en/docs/claude-code
cd time-deposit-take-home-kata
claude                                      # CLAUDE.md is picked up automatically
```

Then give it the task, for example: *"Implement the requirements in README.md in the java folder,
following CLAUDE.md."*

### Prompt and rules

The session started from a prompt containing the challenge brief (the root `README.md`) and the
reviewer guidance for the assessment. That guidance covered tests before refactoring, boundary tests,
no over-engineering, small verified steps, and reviewing all generated code. `CLAUDE.md` turns it into
standing rules, so a new session works the same way without the original prompt. No other custom
system prompts, sub-agents or MCP servers were used.

## What was AI-assisted, and why

| Part | AI role | Human role |
|---|---|---|
| Analysing the original code | Found the placeholder test (`assertThat(1).isEqualTo(1)`) and the boundary rules hidden in the nested `if`s | Confirmed the reading of the requirements |
| Characterization tests | Generated the boundary cases, ran them against the original code before refactoring | Reviewed that the expected values are right (checked by hand: 10000 * 1% / 12 = 8.333 -> 8.33) |
| Strategy refactoring of the calculator | Generated it | Reviewed that the arithmetic is unchanged, line by line |
| Spring Boot, ports and adapters, Flyway, OpenAPI contract, Testcontainers | Generated it, one layer per commit | Reviewed the design decisions listed in `java/README.md` |
| Architecture test | Generated it, and proved it fails by temporarily adding a Spring annotation to the domain | Reviewed |
| Debugging | Found that Maven ran on JDK 26, which ArchUnit cannot read, and that springdoc turns Swagger UI off when its own api-docs are disabled | |
| Design review | When asked, critiqued its first version (concurrency, performance, SOLID), then implemented row locking with a race test (proved to fail without the lock), keyset batching and opt-in paging. Tried a single parameterised policy record and policies as Spring beans; both were dropped | Challenged the first version, chose which fixes to make, and settled the policy design: one self-contained class per plan, no shared base, registered in one list |
| Production-readiness review | Pointed out that a parameterless update cannot be idempotent and prototyped a period parameter with an `interest_runs` table, verified on a live PostgreSQL. Also added fail-fast configuration (no default database password, batch size of at least 1) | Judged the idempotency table over-engineering for the brief; it was removed and documented as the first next step instead |
| Scope review | Removed what was neither asked for nor needed: a run-summary type that only fed a log line, and virtual threads (no benefit with a 10-connection pool). Kept batching and paging for scalability | Weighed the interviewer's "don't over-engineer" against the recruiter's note that solutions often fail for not scaling, and decided what stays |
| Documentation | Drafted it | Edited it |

**Why AI was used this way:** the agent is fast at the mechanical parts (boilerplate, test matrices,
build configuration, wiring) and at running the verification loop on every step. The decisions that
change behaviour or design are written down as assumptions in `java/README.md`. The characterization
tests and the architecture test check the agent's output automatically, so its correctness does not
rest on trust alone.
