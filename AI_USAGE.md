# AI-assisted development

## Tools and configuration

Claude Code with Claude Opus 5.5 and OpenAI Codex were used during development and review.
Project-specific agent rules are in [CLAUDE.md](CLAUDE.md). The final Java review used the local
`java-code-review` skill to examine correctness, tests, persistence and API behaviour.

To reproduce the Claude Code setup, start it at the repository root so it loads the project rules:

```sh
npm install -g @anthropic-ai/claude-code
cd time-deposit-take-home-kata
claude
```

Provide the assignment in [README.md](README.md) and the review guidance as context. The review
skill is installed locally; its workflow can be repeated by reviewing the Java module and
validating findings with tests or reproductions.

## AI-assisted work

AI assisted with analysing the original implementation, generating and refactoring code and tests,
and reviewing the solution for regressions. Design and scope decisions were made through review
and iteration. Maven and Docker were used to verify the result with JDK 21:

```sh
cd java
./mvnw clean verify
```
