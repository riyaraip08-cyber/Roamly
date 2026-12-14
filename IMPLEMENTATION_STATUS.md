# Implementation Status

Last updated 2026-12-14.

## Phase 1: design (approved)
- [x] Product, architecture, agents, RAG, APIs, database, frontend and security design

## Phase 2: foundation

### Completed and verified
- [x] Monorepo; 13 backend modules with dependency rules checked by a test
- [x] Java 21, Spring Boot 4.2.0, Maven wrapper; React and TypeScript frontend
- [x] PostgreSQL 18 with pgvector 0.8.7 on Colima; Flyway migration applied
- [x] `dev` and `prod` profiles; `.env` and `.env.example`
- [x] Health, liveness and readiness (with database) checks
- [x] Status API, central problem-document errors, request IDs, structured logs in `prod`
- [x] Landing and not-found pages; frontend calls the API (screenshots at 1100 and 500 px)
- [x] Dockerfile and Compose files; packaged app runs healthy as a non-root user
- [x] Backend `verify`: 18 tests. Frontend: format, lint, 4 tests, type check and build
- [x] Compatibility: Claude request shape and structured output (fake server), local embedding, circuit breaker
- [x] Staged files pass a secret scan; CI workflow passes actionlint

Redis is not part of the approved architecture (ADR 012).

### Not complete
- [x] First commit pushed to github.com/riyaraip08-cyber/Roamly; CI on `main` passed (backend, frontend, image, secret scan)
- [ ] `dependency-review` on pull requests fails with "Forbidden": enable the dependency graph in repository settings
- [ ] Branch protection on `main`: needs the owner

### Not verified
- No real Claude API call.
- Layout at the 360 px target; accessibility; Playwright on macOS 13.

## Showcase features (requested by the owner 2026-12-14)

### Completed and verified
- [x] Phase 3 core: register, sign in and out, delete account; server sessions, CSRF, sign-in and registration limits; trips visible only to their owner
- [x] Destination catalogue: 15 destinations and 3 Meghalaya bases, Wikivoyage summaries, Commons photos with credits
- [x] Hand-written day plans, expense tracker, map with straight-line distances
- [x] Backend `verify`: 32 tests. Frontend: format, lint, type check, 12 tests, build
- [x] Browser walkthrough of the packaged app: sign up, trip, plans, expenses, map, delete account; 1280 and 390 px

### Automatic itineraries (owner request 2026-12-14)
- [x] Rule-based planner over a stored OpenStreetMap snapshot (about 1,400 places); pace, transport, stay type and the traveller's own daily rates
- [x] Regenerate one day, replace, edit, remove, add; edited stops survive regeneration; map per day
- [x] Backend `verify`: 44 tests. Frontend: format, lint, type check, 12 tests. Browser walkthrough for Meghalaya, 6 days
- Limits: not AI; hours and fees are unverified community data and most are missing; only simple opening-hour formats are used; distances are straight line × 1.4; place quality varies and some days have free time; accommodation type is recorded but no stays are suggested; travel to the destination is not costed; no dates means no generation
- [ ] Refreshing the place snapshot is a manual step

### Not built
- AI chat, AI-written itineraries, retrieval and agents (need a Claude API key and approval of spend)
- Road routes, attractions, weather, flights and stays (need provider keys)
- Editing a plan or expense in place; admin; export and sharing
- From Phase 3: audit log, general API rate limit, email verification, password reset, profile preferences
- Dawki has no description or map pin: no Wikivoyage article was found

### Before showing it to clients
- TLS and hosting; email verification and password reset; privacy notice and terms
- Map boundaries come from OpenStreetMap and may differ from India's official depiction
- Remaining limits in SECURITY.md

## Pending
Rest of phases 4 to 11 (ROADMAP.md).
