# Agent rules for this repository

Claude Code loads this file automatically at the start of every session in this repository. It holds
the constraints of the kata and the way of working the agent must follow.

## Scope

- The solution lives in `java/`. Do not modify the other language folders.
- Requirements are in the root `README.md`. Read them before changing code.

## Hard constraints

- Do not change the public API of `org.ikigaidigital.TimeDeposit` (fields, constructor, getters,
  setters) and do not move it.
- Do not change the signature of `TimeDepositCalculator.updateBalance(List<TimeDeposit>)`, and keep
  its behaviour exactly as it is. `TimeDepositCalculatorTest` is the safety net and must stay green.
- Keep exactly two HTTP endpoints. Never add another one.
- The OpenAPI contract (`java/src/main/resources/static/openapi.yaml`) is the source of truth. Change
  the contract first, then the code generated from it.

## Workflow

1. Requirements -> read the existing code and tests -> list the issues -> write tests -> refactor ->
   review architecture and dependencies -> remove dead code -> run the full test suite.
2. Before refactoring, write tests that pin the current behaviour, and run them against the
   unchanged code first.
3. Test edge cases at the boundaries (for a limit of N days: N-1, N, N+1). Assert outcomes, not
   interactions. Prefer real collaborators or in-memory fakes over mocks.
4. Work in small steps and run the relevant tests after each one. Make one logical change per commit,
   and make sure each commit builds and passes `./mvnw verify`.
5. When a test is meant to guard something (such as an architecture rule), prove it can fail.

## Architecture

- Hexagonal: `adapter.in.web` -> `application` (use cases and ports) -> domain (the root package
  `org.ikigaidigital` and `org.ikigaidigital.interest`).
- The domain must not depend on Spring or on any infrastructure. `ArchitectureTest` enforces this.
- Don't add abstractions without a concrete benefit. Renaming alone does not count as refactoring.

## Code style

- Java 21. Use its features (pattern matching `switch`, records, sequenced collections, virtual
  threads) where they make the code simpler. No preview features.
- Prefer streams over index loops; keep side effects out of `map`/`filter`.
- No emojis in code, comments, docs or commit messages.
- Comments explain why (assumptions, constraints), not what the code does.
- Money in new code uses `BigDecimal`; the database stores exact `NUMERIC(19,2)` cents.

## Commands

- `cd java && ./mvnw verify`: full build and all tests (needs Docker for Testcontainers).
- `cd java && ./mvnw spring-boot:test-run`: run locally with a throwaway PostgreSQL and demo data.
