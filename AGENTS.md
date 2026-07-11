# Repository Guidelines

## Project Structure & Module Organization
This repository is a Java 21 Spring Boot Maven application. `pom.xml` defines the main dependencies: Spring Boot web, Spring Boot test, Lombok, MyBatis-Plus, and the MySQL driver. Production code lives under `src/main/java/com/example/boss`, with `BossApplication.java` as the application entry point. Tests mirror the package structure under `src/test/java/com/example/boss`. Configuration belongs in `src/main/resources`; `application.yaml` currently sets the application name, datasource, and server port `1234`. Maven build output is generated in `target/` and should not be committed.

## Global Project Memory
Before reading, analyzing, or modifying project files, every contributor or coding agent must read `docs/PROJECT_MEMORY.md`. Treat it as project-level long-term memory and the shared coordination center for parallel frontend and backend development.

After any change that affects frontend behavior, backend behavior, API contracts, database schema, page fields, task status, or product decisions, update the relevant section in `docs/PROJECT_MEMORY.md` before finishing the task. Frontend-related updates go in the frontend section, backend-related updates go in the backend section, and cross-team contract changes go in the contract or cross-end request sections.

When frontend and backend agents exchange requests, answers, confirmations, conflicts, or implementation decisions, append the conversation record to `docs/AGENT_INTERACTION_LOG.md`. Use `docs/PROJECT_MEMORY.md` for current state and `docs/AGENT_INTERACTION_LOG.md` for the chronological communication history.

These two files are permanent project memory. Do not ignore, delete, reset, or rewrite their history during normal development. Only append or carefully update the relevant section when the project state changes.

## Build, Test, and Development Commands
- `mvn spring-boot:run`: run the service locally on the configured port.
- `mvn test`: run the JUnit/Spring Boot test suite.
- `mvn package`: compile, test, and build the application artifact in `target/`.
- `mvn clean`: remove generated Maven build output.

The repository contains `.mvn/wrapper` metadata but no root `mvnw` scripts, so use a locally installed Maven unless wrapper scripts are added.

## Coding Style & Naming Conventions
Use 4-space indentation for Java and 2-space indentation for YAML. Keep Java packages under `com.example.boss`. Name classes in `PascalCase`, methods and fields in `camelCase`, and constants in `UPPER_SNAKE_CASE`. As the project grows, group code by responsibility, for example `controller`, `service`, `mapper`, `entity`, and `dto`. Prefer clear Spring stereotypes such as `@RestController`, `@Service`, and `@Mapper`; use Lombok only where it keeps models or configuration objects simpler.

## Testing Guidelines
Tests use JUnit 5 through `spring-boot-starter-test`. Place tests in `src/test/java` with package paths matching the production class under test. Use names such as `UserServiceTests` or `BossApplicationTests`, and keep integration tests explicit with `@SpringBootTest`. Run `mvn test` before opening a pull request.

## Commit & Pull Request Guidelines
No local Git history is available in this workspace, so no existing commit convention can be inferred. Use concise, imperative commit messages such as `Add user controller` or `Configure datasource profile`. Pull requests should describe the change, list verification steps such as `mvn test`, link related issues, and include screenshots or sample requests for user-facing API changes.

## Security & Configuration Tips
Do not commit real database passwords or environment-specific hosts in `application.yaml`. Prefer environment variables, local profile files, or deployment-specific configuration for datasource credentials.
