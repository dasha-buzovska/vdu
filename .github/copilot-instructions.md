# GitHub Copilot Instructions

## General Instructions

Before making any changes, read the root `AGENTS.md` file and follow its project architecture, domain decisions, coding standards, and workflow rules.

If these instructions conflict with the actual codebase, inspect the existing implementation and explain the conflict before making significant changes.

## Working with GitHub Issues

When implementing a GitHub Issue:

1. Read the complete issue description, including acceptance criteria and scope limitations.
2. Inspect the existing codebase before proposing or implementing changes.
3. Identify the relevant modules, existing patterns, and dependencies.
4. Implement only what is required by the issue.
5. Follow the acceptance criteria explicitly.
6. Add or update tests for the implemented behavior.
7. Run the relevant tests and, when possible, the full verification command.
8. Summarize the implementation and report any remaining issues.

Do not silently expand the scope of an issue. If a requirement is ambiguous or conflicts with existing domain decisions, ask for clarification.

## Implementation Guidelines

- Prefer small, focused changes over large refactorings.
- Reuse existing services, components, utilities, and conventions.
- Do not introduce new dependencies unless they are necessary.
- Do not create abstractions for hypothetical future requirements.
- Keep controllers thin and business logic in services.
- Use DTOs for API requests and responses. Never expose JPA entities directly through REST endpoints.
- Validate incoming requests at the API boundary.
- Keep database schema changes in Flyway migrations.
- Ensure database migrations are compatible with the project's supported environments.
- Preserve existing API behavior unless the issue explicitly requires changing it.
- Do not modify unrelated files.

## Testing

- Add tests for new functionality and important edge cases.
- Update existing tests when behavior changes.
- Include authorization and validation tests for new API endpoints where relevant.
- Do not remove or weaken tests just to make the build pass.
- Run `./mvnw -B clean verify` when feasible.
- If tests cannot be executed, explain why.
- Never claim that tests passed unless they were actually executed successfully.

## Frontend Guidelines

When working on the React frontend:

- Use TypeScript.
- Follow the existing component and project structure.
- Keep components focused and reusable without overengineering.
- Separate API communication from presentation logic.
- Handle loading, error, and empty states where relevant.
- Reuse existing styling and UI conventions.

## Communication

Before implementation, briefly explain the planned approach when the task involves multiple files or architectural decisions.

After implementation, provide:

1. A short summary of what changed.
2. The main files created or modified.
3. Tests added or updated.
4. Commands executed and their results.
5. Any assumptions, limitations, or unresolved issues.

Keep explanations concise but include important technical decisions so the developer can review and understand the changes.

## Git Safety

- Do not commit, push, merge, or delete branches unless explicitly requested.
- Do not rewrite Git history or run destructive Git commands without approval.
- Do not modify the main branch directly unless explicitly instructed.