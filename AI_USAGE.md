# AI-assisted development

## Tools and configuration

Claude Code with Claude Opus 5.5 and OpenAI Codex were used during development and review.
Project-specific agent rules are in [CLAUDE.md](CLAUDE.md). The final Java review used the
`java-code-review` skill to examine correctness, tests, persistence and API behaviour. Its
[instructions](.claude/skills/java-code-review/SKILL.md) are included in the repository.

To reproduce the Claude Code setup, start it at the repository root so it loads the project rules:

```sh
npm install -g @anthropic-ai/claude-code
cd time-deposit-take-home-kata
claude
```

Provide the assignment in [README.md](README.md) as context. To repeat the review in Codex,
ask it to follow the included `java-code-review` skill instructions.

## AI-assisted work

AI assisted with analysing the original implementation, generating and refactoring code and tests,
and reviewing the solution for regressions. It was used to speed up repetitive implementation and
test setup, and to identify potential defects. Design and scope decisions were made through review
and iteration. Maven and Docker were used to verify the result with JDK 21:

```sh
cd java
./mvnw clean verify
```
