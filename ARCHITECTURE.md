# Architecture

Status: approved 2026-12-13. Related: AGENT_DESIGN.md, RAG_DESIGN.md, API_INTEGRATION.md, DATABASE_DESIGN.md, FRONTEND_DESIGN.md, SECURITY.md.

## Core principle
**The model chooses and explains. Code supplies facts and does arithmetic.** Plans refer to records by ID. The model has no output field for a price, coordinate, opening hour or availability.

## System
```mermaid
flowchart LR
  U[Traveller or admin] --> SPA[React SPA]
  SPA -->|REST and SSE, same origin| API
  subgraph APP[Spring Boot modular monolith]
    API[Web and security layer] --> TRIP[Trip and budget services]
    API --> ORCH[Travel orchestrator]
    ORCH --> AG[Agents and LLM steps]
    ORCH --> DET[Deterministic services]
    AG --> TOOLS[Tool layer]
    TOOLS --> DET
    TOOLS --> RAG[Retrieval service]
    DET --> PORTS[Provider ports]
    RAG --> EMB[Local ONNX embeddings]
    AG --> LLMPORT[LLM port]
  end
  TRIP --> DB[(PostgreSQL and pgvector)]
  RAG --> DB
  ORCH --> DB
  LLMPORT --> LLM[Claude, later OpenAI]
  PORTS --> EXT[Maps, routing, weather, alerts, search, FX, flights, hotels]
```

## Modules
One deployable. Boundaries are checked by Spring Modulith tests.

```mermaid
flowchart TD
  planning --> trip
  planning --> budget
  planning --> knowledge
  planning --> ai
  planning --> places
  planning --> travel
  planning --> safety
  admin --> knowledge
  admin --> identity
  trip --> identity
  budget --> trip
  budget --> travel
  places --> providers
  travel --> providers
  safety --> providers
  knowledge --> ai
```

| Module | Responsibility |
|---|---|
| identity | Accounts, sessions, roles, preferences |
| trip | Trips, travellers, itineraries, versions, change sets, sharing |
| places | Destinations, attractions, geocoding, routes |
| travel | Transport and accommodation options, FX |
| safety | Weather, alerts, advisories, restrictions |
| budget | Cost references, totals, optimisation rules |
| knowledge | Ingestion, retrieval, citations, freshness |
| ai | Model ports, prompts, structured output, usage ledger, spend cap |
| planning | Orchestrator, agents, tools, jobs |
| providers | HTTP adapters, resilience, provider cache, source records |
| admin | Admin use cases |
| system | Application and provider status |
| shared | Errors, request IDs, web setup; later Money and Provenance (used by all) |

Each module is a package with its allowed dependencies declared in `package-info.java` and checked by a test. As code is added, a module splits into `api`, `application`, `domain` and `infrastructure`; empty layers are not created in advance. Domain code imports neither Spring AI nor provider DTOs.

## Provenance
| Field | Meaning |
|---|---|
| kind | LIVE, CACHED, ESTIMATE, CURATED, WEB, USER_PROVIDED, DEMO |
| source, sourceUrl | Origin |
| retrievedAt, validUntil | Age and expiry |
| confidence | HIGH, MEDIUM, LOW, set by rules in code |

Missing data is `UNAVAILABLE` with a reason, never zero.

| Confidence | Rule |
|---|---|
| HIGH | Official source or live API, within its validity window |
| MEDIUM | Community source (Wikivoyage, OpenStreetMap) or forecast, within window |
| LOW | Non-official web result, expired, estimate without recent review, or demo |

## Built for later commercial use
Every provider sits behind a port chosen by configuration, licences are recorded per source, and quotas are enforced per user. Going commercial still needs: replacing non-commercial services (Open-Meteo free tier, public Nominatim and Overpass), reviewing CC BY-SA obligations and all provider terms, and privacy compliance. These are configuration and legal work, not a rewrite. Multi-tenancy and billing are not built now.

## Cross-cutting production design
| Concern | Design |
|---|---|
| Jobs | Database job table, virtual threads, SSE progress; runs resume or fail cleanly after restart |
| Errors | RFC 9457 problem details; a failed provider degrades one section; model refusal, truncation and invalid output are distinct outcomes |
| Resilience | Timeouts everywhere, retry with backoff for safe calls, circuit breakers, no silent fallback to demo data |
| Rate limiting | Bucket4j in process, per user and IP; outbound limiter per provider |
| Logging | Structured JSON with correlation and run IDs; no prompts, messages or secrets in logs |
| Monitoring | Actuator health; Micrometer metrics for latency, errors, tokens, cost, provider quota; alert at 70% and 100% of budget |
| Caching | PostgreSQL and in-process; Redis deferred |
| Deployment | One container image serving API and SPA; Flyway on start; backups with a tested restore |

## Deployment
Local: Colima, `pgvector/pgvector:0.8.7-pg18` on port 5433, backend 8081, frontend 5174. CI: GitHub Actions. Hosting is chosen in Phase 11 after measuring memory use; any paid host needs approval.

## Technical risks
| Risk | Impact | Response |
|---|---|---|
| No free live fares or rates | Budget may be largely estimates or unknown | Label; curated ranges with sources; ports for paid providers |
| No train or bus API | Comparison is incomplete | Say unavailable, link official sites |
| Curated cost data is manual work | Thin budget for some destinations | Start with 3 destinations, expand |
| Spring Boot 4.2 and Spring AI 2.1 are new | Integration defects | Phase 2 spikes; fallback 4.1 with 2.0.3 |
| Model request constraints (no forced tool choice) | Structured output may fail | Spike; schema output plus validation |
| $10 budget | Limits iteration and evaluation | Fake model in tests, spend cap, Haiku for light tasks |
| 8 GB RAM, Colima shared with another project | Out-of-memory, slow builds | Small containers, check VM headroom, heavy tests in CI |
| Alert feed unofficially documented and rate limited | Missed warnings | Never imply "no alerts means safe"; always link official pages |
| Stale knowledge | Wrong advice | Volatility classes, review dates, dynamic facts never ingested |
| Prompt injection | Manipulated answers | Read-only tools, confirmed writes (SECURITY.md) |

## Cost
LLM use is the only planned paid item. Rates checked on Anthropic pages 2026-12-13, per million tokens (input/output): Haiku 5.5 $0.10/$0.50 up to 100K-token prompts, Sonnet 5.5 $2/$10, Opus 5.5 $4/$20.

Illustration on **assumed** 60K input and 8K output per plan: Sonnet about $0.20, so $10 covers roughly 50 full plans a month, fewer with evaluation runs. This is not measured. Controls: per-run token cap, monthly spend cap in code plus a Console spend limit, prompt caching, small models for light steps, fake model in CI. Claude web search ($10 per 1,000 searches) is not used by default.
