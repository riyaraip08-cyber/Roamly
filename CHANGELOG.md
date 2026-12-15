# Changelog

## Unreleased
### 2026-12-14, discovery coverage (branch `atlas-ui`)
- "Explore all of ..." for Goa, Meghalaya, Coorg and Wayanad: places are fetched by boundary, one sub-region at a time, stored, and listed with region and type filters and a link to each OpenStreetMap record. A retry continues with the missing regions, and places no sub-region covers appear under "Elsewhere".
- Migration V9. The fetcher uses public Overpass servers; `DISCOVERY_USER_AGENT` can set how it identifies itself.
### 2026-12-14, ATLAS navigation (branch `atlas-ui`)
- One shell for every page: sidebar on wide screens, top and bottom bars on phones, skip link. The separate signed-in sidebar is gone; addresses are unchanged.
- Phones reach the map from the top bar, and the budget planner and sign out from the profile page.
### 2026-12-14, ATLAS design system (branch `atlas-ui`)
- The app is shown as ATLAS, "Find your somewhere." Code, database and repository names are unchanged.
- Theme tokens, light and optional dark theme (remembered in the browser), self-hosted DM Serif Display and Inter.
- Restyled buttons, cards and fields; loading placeholders and empty states; dark map in dark theme.
### 2026-12-14, deployment preparation
- `render.yaml` and deployment steps for Render with a Neon database. Nothing is deployed yet.
- The server port can be set with `PORT`.
- Sign-in and sign-up limits that do not depend on the client address.
### 2026-12-14, automatic itineraries
- Rule-based day-by-day planner with meals, travel estimates, costs, per-day maps and per-day regeneration.
- Place data from OpenStreetMap (ODbL).
### 2026-12-14, showcase features
- Accounts and sessions; private trips; destination catalogue with credited text and photos.
- Hand-written day plans, expense tracker, interactive map, redesigned UI.
- Content security policy now allows OpenFreeMap for the map. Anonymous calls to unknown API paths return 401.
- Dependabot no longer proposes major Java, Node or @types/node upgrades.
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
