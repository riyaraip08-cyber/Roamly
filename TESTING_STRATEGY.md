# Testing and AI Evaluation

Status: proposed. **No tests exist yet.**

| Level | Tools | Covers |
|---|---|---|
| Unit | JUnit, AssertJ, Mockito | Budget, validators, provenance, mappers |
| Architecture | Spring Modulith | Module boundaries |
| Integration | Testcontainers with pgvector | Migrations, repositories, retrieval, security |
| Provider contract | WireMock | Errors, timeouts, rate limits, malformed data |
| API | MockMvc | Status codes, authorisation, CSRF |
| Frontend | Vitest, Testing Library, MSW | Components, data states, badges |
| End to end | Playwright in CI | Register, plan, edit, confirm |
| Load (Phase 11) | k6 | Non-AI endpoints |

CI uses a fake model, including invalid JSON, unknown IDs, refusal and truncation. It needs no key and costs nothing.

## AI evaluation
Run by hand, with an estimated cost shown and approval before spending. The reference Meghalaya request is the first case.

| Measure | Target |
|---|---|
| Unknown IDs after validation | 0 |
| Hard-constraint violations (no self-drive, days, travellers) | 0 |
| Schema-valid output after at most 2 repairs | 95% or better |
| Missing-information questions asked when needed | Scored per case |
| Fabricated price or availability | 0 |
| Retrieval recall@10 | 0.8 initial target |
| Injection cases causing a write or leak | 0 |
| Quality rubric, latency, tokens, cost | Recorded per model and prompt version |

## Rules
A result is reported only if the test ran. A feature is complete only when its tests pass and it has been exercised in the running app. Bug fixes get regression tests. Live smoke tests are opt-in.

## Repository and CI (Phase 2)
Trunk-based: protected `main`, short-lived `feat/`, `fix/` and `docs/` branches, pull requests, squash merge, a tag per phase. GitHub Actions: backend build, test and format check; frontend lint, type check, test and build; secret scan; dependency review.
