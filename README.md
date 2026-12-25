# Roamly

An agentic AI travel planner (non-commercial portfolio project). **Early stage:** AI planning is not built yet. See [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md).

## What works
- Browse 15 Indian destinations with photos, search and filters. Descriptions and photos are credited.
- Accounts, and private trips with dates, travellers, budget and interests.
- Automatic day-by-day itineraries (rules, not AI) with meals, travel estimates and costs; edit, replace or remove stops, and regenerate a single day.
- Budget and expense tracker with totals by category.
- Interactive map with straight-line distances between chosen places.

None of this needs an API key. The map loads tiles from OpenFreeMap, so it needs a network connection.

## Tour
Screenshots use a made-up traveller, trip and expenses. The destination text, photos and day plan come from the data and planner in this repository.

**1. Start** — what the app does, and places to begin.

![Home page with a photo of Meghalaya, two buttons and the three steps](docs/screenshots/home.jpg)

**2. Explore** — search and filter destinations. Each description names its source and licence.

![Destination list beside the Meghalaya details panel](docs/screenshots/destinations.jpg)

**3. Plan the days** — choose pace, transport and your own daily rates. Each stop can be edited, replaced or removed, and costs the app does not know are counted as unknown.

![Four-day Meghalaya plan with the settings form, known cost and the first two days](docs/screenshots/itinerary.jpg)

**4. Track spending** — record expenses and see what is left of the budget.

![Budget page with totals, a chart by category and recent expenses](docs/screenshots/budget.jpg)

The map page is not shown: its tiles load from the network.

Photos in the screenshots are from Wikimedia Commons, resized; authors and licences are listed in [photoCredits.ts](frontend/src/utils/photoCredits.ts). Place data © OpenStreetMap contributors (ODbL).

## Requirements
- Java 21
- Node 24.15 or later
- A Docker engine with Compose (Docker Desktop, Colima or similar)

## Structure
```
backend/            Spring Boot (Maven wrapper)
  src/main/java/com/roamly/
    identity trip places travel safety budget knowledge ai planning providers admin   modules
    system/         status API
    shared/web/     errors, request IDs, serving the built UI
  src/main/resources/   application*.yaml, db/migration/
  src/test/         tests; compat/ checks third-party behaviour
frontend/src/
  pages/ components/ hooks/ services/ types/ test/
scripts/            env.sh (shell setup), fetch-model.sh (embedding model)
compose.yaml        database
compose.prod.yaml   packaged app on top of it
Dockerfile          one image: API plus built UI
.github/            CI and Dependabot
*.md                design and project documents
```

## First run
```sh
source scripts/env.sh          # optional: selects a user-level Java 21 and Colima if present
cp -n .env.example .env        # keeps an existing .env; then set DB_PASSWORD if it is empty
docker compose up -d --wait    # PostgreSQL with pgvector on 127.0.0.1:5433
./scripts/fetch-model.sh       # embedding model, about 90 MB; needed by tests
```

## Develop
Backend, terminal 1 (http://127.0.0.1:8081, profile `dev`):
```sh
source scripts/env.sh
cd backend && ./mvnw spring-boot:run
```
Frontend, terminal 2 (http://localhost:5174, `/api` is forwarded to the backend):
```sh
cd frontend && npm ci && npm run dev
```

Health: `curl http://127.0.0.1:8081/actuator/health` (also `/liveness` and `/readiness`).

## Run the packaged app (profile `prod`)
```sh
source scripts/env.sh
docker build -t roamly:local .
docker compose -f compose.yaml -f compose.prod.yaml up -d --wait   # http://127.0.0.1:8082
docker compose -f compose.yaml -f compose.prod.yaml stop
```
It has no TLS and is not hardened, so it listens on your machine only. Do not expose it (see [SECURITY.md](SECURITY.md)).

## Deploy (free tiers: Render and Neon)
Meant for showing the app, not for real users: no email verification, password reset or privacy notice yet. Free services sleep when idle, so the first visit after a pause is slow. Check each provider's current limits. These steps have not been tried on Render yet, and startup on its free 0.1 CPU may take many minutes: in a local test limited to 0.1 CPU the app had not started after about 9 minutes of running time.

1. At [neon.com](https://neon.com) create a free project with PostgreSQL 18 in the Singapore region. Copy the direct (not pooled) connection details.
2. At [render.com](https://render.com) choose New, then Blueprint, and connect this repository. Render reads `render.yaml`.
3. Enter the three values Render asks for, in its dashboard only:

| Name | Value |
|---|---|
| `DB_URL` | `jdbc:postgresql://<neon-host>/<database>?sslmode=require` (no user or password in it) |
| `DB_USERNAME` | Neon role name |
| `DB_PASSWORD` | Neon password |

Flyway creates the tables on first start. Later pushes to `main` deploy after CI passes.

## Checks
```sh
source scripts/env.sh
(cd backend && ./mvnw verify -Dexcluded.groups=)   # tests, format check, coverage; needs Docker
(cd frontend && npm run format:check && npm run lint && npm test && npm run build)
```
Fix formatting with `./mvnw spotless:apply` or `npm run format`.

## Stop
`docker compose stop` keeps the data. `docker compose down -v` **deletes the database**.

## Errors and logs
API errors are RFC 9457 problem documents carrying a `requestId`, which also appears in the `X-Request-Id` header and in the logs. Logs are plain text in `dev` and structured JSON in `prod`.

## Secrets
Keys go in `.env`, which git and Docker builds ignore. Never commit them or put them in frontend code.

## Branching
`main` stays releasable. Work on short-lived `feat/`, `fix/` or `docs/` branches, open a pull request, wait for CI, squash merge. Tag each finished phase.

## Documentation
[Requirements](REQUIREMENTS.md) · [Architecture](ARCHITECTURE.md) · [Agents](AGENT_DESIGN.md) · [RAG](RAG_DESIGN.md) · [APIs used](API_INTEGRATION.md) · [API contracts](API_CONTRACTS.md) · [Database](DATABASE_DESIGN.md) · [Frontend](FRONTEND_DESIGN.md) · [Stack](TECH_STACK.md) · [Roadmap](ROADMAP.md) · [Decisions](ARCHITECTURE_DECISIONS.md) · [Testing](TESTING_STRATEGY.md) · [Security](SECURITY.md) · [Changelog](CHANGELOG.md)
