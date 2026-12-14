## 1. Project Overview

VDU (Великий день України) is a web application for organizing birdwatching competitions in Ukraine.

The application allows administrators to organize competitions, teams to participate, and participants to record bird observations. Competition results are based on the number of unique bird species observed by each team.

The project is being developed as an MVP. Prefer simple, maintainable solutions over premature optimization or unnecessary abstractions.

### Main development goals

- Build a functional Java/Spring Boot backend.
- Build a React frontend with TypeScript.
- Learn and apply modern full-stack development practices.
- Maintain a clear separation between frontend and backend responsibilities.
- Keep the codebase understandable and easy to extend.

## 2. Technology Stack

### Backend

- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA / Hibernate
- Spring Validation
- PostgreSQL
- Flyway
- Maven
- JWT authentication
- JUnit and Spring Boot testing
- H2 for isolated tests where appropriate

### Frontend

- React
- TypeScript

Inspect the existing frontend structure and dependencies before introducing additional libraries or making architectural decisions.

### Infrastructure

- Docker / Docker Compose
- GitHub Actions for CI
- GitHub Issues for task management
- GitHub Pull Requests for code review and merging

## 3. Architecture and Package Structure

### Backend

Base package:

`com.project.vdu`

Follow the existing package structure and conventions.

Organize backend functionality by business module.

Expected module structure:

- `controller` — REST endpoints and HTTP request handling.
- `service` — business logic.
- `repository` — database access.
- `entity` — JPA entities.
- `dto` — request and response objects.
- `mapper` — mapping logic, when it is useful.

Do not introduce unnecessary layers or abstractions.

Keep controllers thin. Business logic belongs in services.

Do not expose JPA entities directly through REST APIs. Use DTOs for requests and responses.

### Frontend

Keep frontend functionality organized by feature or business domain.

Separate:
- API communication.
- UI components.
- Pages and routing.
- Domain types.
- Authentication and authorization concerns.

Avoid mixing API calls, business logic, and presentation logic in the same components.

Follow the existing frontend architecture rather than introducing a new structure without a reason.

## 4. Domain Rules and Business Decisions

The following decisions have already been made and must not be changed without explicit approval.

### User roles

There are exactly two global user roles:

- `ADMIN`
- `USER`

`CAPTAIN` is not a global user role. Captain is a team membership role.

Do not introduce additional global roles without approval.

### Authentication

- Authentication uses JWT access tokens.
- Passwords are stored as BCrypt hashes.
- JWT signing uses HS256.
- JWT subject (`sub`) contains the user ID.
- JWT contains the user's global role.
- JWT secrets are supplied through environment variables.
- Do not hardcode credentials or secrets.
- Do not introduce refresh tokens unless explicitly requested.
- Do not implement custom JWT filters when Spring Security Resource Server already provides the required functionality.

Existing authentication endpoints:

- `POST /api/auth/login`
- `GET /api/auth/me`
- `POST /api/auth/bootstrap-admin`

The initial ADMIN is created explicitly through the bootstrap API, not automatically during application startup.

The bootstrap operation must not allow additional administrators to be created through repeated bootstrap requests.

Do not reimplement or unnecessarily refactor the completed Authentication module.

### Competitions

Competitions are independent business entities.

The initial competition status is `DRAFT`.

Currently defined statuses:

- `DRAFT`
- `PUBLISHED`

Do not introduce automatic status transitions or additional statuses without approval.

### Teams and participation

- A team can participate in multiple competitions.
- Team participation is represented separately from the Team entity.
- `team_participation` must not contain `region_id`.
- Participants join a team through a shared invitation link.
- Individual accounts and passwords are not required for ordinary team participants in the MVP.
- Captain transfer is outside the MVP scope.
- Captains must not be able to transfer their permissions in the MVP.

### Bird observations and results

- Each "Add observation" action creates a separate observation record.
- The number of unique bird species determines the competition ranking.
- The number of individual birds is also recorded for statistics.
- Do not implement automatic biological plausibility validation for bird counts.
- Use one rarity scale. Do not introduce separate local and national rarity scales.
- Rarity is used for moderator flagging, not as a ranking criterion.

### Results

- Results are based on the number of unique species.
- Ties are allowed.
- Results can be published or unpublished.
- Published results use a snapshot.
- Post-deadline captain corrections are allowed according to the agreed business rules.

Do not change these domain decisions without explicit approval.

## 5. Database and Persistence

- PostgreSQL is the production database.
- Flyway manages database schema changes.
- H2 is used for isolated tests where appropriate.

### Flyway rules

- Always create a new migration for schema changes.
- Inspect existing migration versions before creating a new one.
- Never edit an already-applied migration.
- Use sequential migration versions.
- Keep migrations compatible with PostgreSQL and the test configuration.
- Use explicit constraints for important database invariants.
- Do not create unnecessary tables or relationships.

If a previously applied migration needs correction, create a new migration instead of modifying the old one.

### JPA rules

- Use appropriate entity relationships and fetch strategies.
- Avoid unnecessary eager loading.
- Avoid N+1 queries.
- Do not expose entities directly through API responses.
- Do not add cascade operations without understanding their consequences.

## 6. REST API Conventions

- Use RESTful resource-oriented endpoints.
- Use appropriate HTTP methods and status codes.
- Validate request DTOs with Jakarta Bean Validation.
- Return clear and consistent error responses.
- Use HTTP 400 for invalid request data.
- Use HTTP 401 for unauthenticated requests.
- Use HTTP 403 for insufficient permissions.
- Use HTTP 404 when a requested resource does not exist.
- Use HTTP 409 for conflicts where appropriate.
- Use HTTP 201 for successful resource creation.
- Use HTTP 204 for successful deletion without a response body.

Do not return stack traces, internal exception details, passwords, hashes, or secrets in API responses.

Reuse the existing global exception-handling mechanism.

Do not introduce a second conflicting exception handler.

## 7. Security Rules

- Protect business endpoints by default.
- Explicitly define which roles can access each operation.
- Use the existing Spring Security configuration.
- Reuse the existing JWT authentication mechanism.
- Never trust a user ID or role supplied by the client when the information can be obtained from the authenticated security context.
- Never store passwords in plain text.
- Never log passwords, JWT secrets, bootstrap tokens, or complete authentication credentials.

Do not weaken existing security rules to make tests or local development easier.

## 8. Coding Standards

- Prefer constructor injection.
- Prefer immutable fields where practical.
- Use meaningful names.
- Keep methods focused and reasonably small.
- Avoid duplicated logic.
- Avoid unnecessary interfaces when there is only one implementation and no clear need for abstraction.
- Avoid premature optimization.
- Do not add dependencies without a clear reason.
- Follow the existing formatting and naming conventions.
- Use Java features compatible with Java 21.

Do not introduce Lombok or other libraries unless they are already used or explicitly approved.

Do not suppress compiler warnings or static-analysis warnings without understanding their cause.

## 9. Testing Requirements

Every new backend feature should include appropriate tests.

Use:
- Unit tests for business logic.
- Repository tests for persistence behavior.
- Integration tests for important API flows.
- Security tests for authorization rules.

Test both successful and unsuccessful scenarios.

Important cases include:
- Invalid input.
- Missing resources.
- Unauthorized access.
- Insufficient permissions.
- Boundary conditions.
- Database constraints.

Tests must be independent of production secrets and external services.

Use test-specific configuration and credentials.

Do not modify production database configuration just to make tests pass.

Before considering a backend task complete, run:

`./mvnw -B clean verify`

Do not claim tests pass unless they have actually been executed successfully.

## 10. Configuration and Secrets

- Use environment variables for environment-specific configuration.
- Do not commit real secrets or credentials.
- Do not hardcode production configuration.
- Keep `.env` files out of Git.
- Update `.env.example` when new environment variables are introduced, using placeholders only.
- Never print secret values in logs or reports.

## 11. Git Workflow

The development workflow is:

1. Create a feature branch from `main`.
2. Implement one GitHub Issue per feature branch where practical.
3. Commit related changes with meaningful messages.
4. Push the feature branch.
5. Open a Pull Request into `main`.
6. Review the changes and CI results.
7. Merge the Pull Request.
8. Delete the merged feature branch.

Do not commit directly to `main` unless explicitly requested.

Do not amend, reset, force-push, or rewrite shared Git history without explicit approval.

Do not delete user changes or unrelated files.

## 12. AI Agent Working Rules

These rules are especially important.

### Before implementation

1. Inspect the existing code and relevant configuration.
2. Read the relevant domain rules in this file.
3. Understand the scope of the GitHub Issue.
4. Identify existing classes and functionality that can be reused.
5. Report significant architectural conflicts before implementing a workaround.

Do not assume that a class, method, dependency, or configuration is missing without checking.

### During implementation

- Implement only the requested scope.
- Do not add unrequested functionality.
- Do not refactor unrelated modules.
- Do not duplicate existing functionality.
- Do not introduce additional database tables, abstractions, or dependencies without a clear technical reason.
- Do not silently change previously agreed domain decisions.
- Do not invent requirements that are not present in the Issue or this file.
- Preserve existing behavior unless the task explicitly requires changing it.

If a technical decision is ambiguous, prefer the simplest solution consistent with the existing architecture.

If the ambiguity affects business behavior, ask for clarification rather than inventing a business rule.

### After implementation

Provide a concise report containing:

1. What was implemented.
2. Which files were created or modified.
3. Important technical decisions.
4. Tests executed and their actual results.
5. Any warnings, risks, or issues not addressed.

Do not claim that an implementation is complete if tests have not been run or known issues remain.

### Code understanding

The developer wants to understand and review the generated code, not just receive an implementation.

Prefer straightforward, readable code over clever or unnecessarily complex solutions.

Explain non-obvious technical decisions and trade-offs in the implementation report.

Do not hide architectural changes or silently make decisions outside the task scope.

## 13. Scope Control

The VDU application is an MVP.

Prioritize:
1. Correct business behavior.
2. Security.
3. Readability and maintainability.
4. Sufficient automated tests.
5. Simplicity.

Do not build infrastructure for hypothetical future requirements.

Do not implement features marked as out of scope in the current GitHub Issue.

When an improvement is useful but not necessary for the current task, mention it separately instead of implementing it automatically.