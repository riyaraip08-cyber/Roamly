# Changelog

## Unreleased
### 2026-12-14, rename
- The application is now called Roamly (previously TripMind AI), including Java packages, configuration keys and database names.

### 2026-12-14, Phase 2 foundation completed locally
- Module packages with enforced dependencies; `dev` and `prod` profiles.
- Problem-document error handling, request IDs, readiness check, structured logging.
- Frontend split into pages, components, hooks, services and types; React Router; landing page.
- Dockerfile, production Compose file, image build in CI.
- Flight and hotel provider modes now default to `off`: no demo data exists yet.

### 2026-12-13, Phase 2
- Git repository, backend and frontend skeletons, database Compose file, CI workflow, Dependabot, README.
- Compatibility tests for Claude requests, local embeddings and circuit breaker.
- Corrected RAG chunk size: the embedding tokenizer stops at 128 tokens, not 256.

### 2026-12-13
- Added initial blueprint documentation; approved by the owner.
- Installed Temurin 21 for this project.
- Phase 1 design: added AGENT_DESIGN, RAG_DESIGN, API_INTEGRATION, FRONTEND_DESIGN and `.env.example`; rewrote requirements, architecture, database design and roadmap (phases renumbered).
- Changed proposals: Sonnet and Haiku defaults, Geoapify, Tavily, MapLibre. Awaiting approval.
