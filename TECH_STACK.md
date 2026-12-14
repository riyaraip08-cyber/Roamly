# Tech Stack

Checked 2026-12-13 against Maven Central, npm, Docker Hub and official pages. Phase 2 built and tested the backend, database and frontend together on the development machine. CI passed on `main` on 2026-12-14. Spring Security, Spring Data JPA, Spring Session JDBC (versions managed by Spring Boot) and MapLibre GL 6.22.0 were added with the showcase features. springdoc, Bucket4j and Redis are not added (Redis is deferred by ADR 012). The packaged image is about 1 GB.

## Backend
| Component | Version | Note |
|---|---|---|
| Java | 21 (Temurin 21.0.13.1 installed) | |
| Spring Boot / Framework / Security | 4.2.0 / 7.1.0 / 7.2.0 | |
| Spring AI | 2.1.0 | Anthropic Java SDK 3.8.0 |
| Spring Modulith | 2.2.0 GA | The Spring Initializr template proposes 2.2.0-M1; use the GA release |
| Flyway | 12.11.0 | Boot-managed |
| Maven | 3.10.3 through the wrapper | No system install |
| Testcontainers / JUnit | 2.0.5 / 6.1.3 | |
| Resilience4j | 2.4.0 | Circuit breaker works on Boot 4.2.0 (test) |
| Bucket4j | 8.23.0 | Rate limiting |
| springdoc / Spotless / JaCoCo | 3.3.0 / 3.12.0 / 0.8.16 | |

## Data
PostgreSQL 18 with pgvector 0.8.7 (`pgvector/pgvector:0.8.7-pg18`); all-MiniLM-L6-v2 from Spring AI tag v2.1.0, 128-token input, fetched by `scripts/fetch-model.sh`.

MSW 3 renamed `onUnhandledRequest` to `onUnhandledFrame`.

## Frontend
| Component | Version |
|---|---|
| Node | 24.22.3 |
| React | 19.3.1 |
| Vite / @vitejs/plugin-react | 8.4.2 / 6.3.1 |
| TypeScript | 5.9.3 (7.x and 6.x conflict with tool peer ranges) |
| Tailwind CSS | 4.3.5 |
| React Router / TanStack Query / Zod | 8.5.4 / 5.108.7 / 4.6.7 |
| MapLibre GL | 6.22.0 |
| ESLint / Prettier | 10.17.0 / 3.10.2 |
| Vitest / Testing Library / MSW / Playwright | 5.1.2 / 16.3.3 / 3.0.10 / 1.66.0 |

## CI actions
checkout v7.0.1, setup-java v6.3.0, setup-node v7.2.0, dependency-review v5.0.1; gitleaks 8.30.1.

## Local machine
Apple Silicon, macOS 13.5, 8 GB.
- Already present: Colima 0.10.3 (2 CPU, 4 GB VM), Docker 29.10.1, Compose 5.8.1, all in `~/.local/bin`; Node; git.
- Installed for this project: Temurin 21 in `~/.local/share/jdks/temurin-21`. The system default stays Java 17; scripts set `JAVA_HOME` for this project.
- `~/.docker/config.json` still names Docker Desktop's credential helper, which is not installed. `scripts/env.sh` uses a private Docker config in `~/.config/roamly` instead of editing it.
- No Docker `buildx` here, so the Dockerfile uses no BuildKit-only syntax.
- Colima also runs the BookMyShow containers. Roamly uses ports 5433, 8081 and 5174.
- Homebrew fails because its own curl uses an old certificate bundle (2025-09-09). Not needed by this project and left unchanged.
