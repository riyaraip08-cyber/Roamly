# AI and Agent Design

Status: approved 2026-12-13.

## Rule for classification
Something is an **agent** only if the model must decide which tools to call, in what order, based on what it finds. A **LLM step** is one structured call. A **service** is ordinary code.

| Component | Type | Why |
|---|---|---|
| Travel Orchestrator | Service (state machine) | Order, retries, limits and persistence must be predictable and testable |
| Requirement intake | LLM step (Haiku) | One extraction into a schema |
| Destination Research Agent | **Agent** (Sonnet) | Searches iteratively until interests are covered |
| Itinerary Agent | LLM step (Sonnet) | One composition over gathered candidates |
| Budget Agent | Service | Arithmetic must be exact |
| Transport Agent | Service | Query providers, apply constraints, rank; LLM only explains |
| Accommodation Agent | Service | Same |
| Weather and Safety Agent | Service | Safety facts must be fetched and ruled on, never inferred |
| RAG Knowledge Agent | Service exposed as a tool | Retrieval is a fixed pipeline |
| Itinerary Review Agent | Validators plus one LLM critique step | Code checks hard rules; the model checks fit to preferences |
| Conversation Agent | **Agent** (Sonnet) | Chooses tools according to what the user asks |

Two agents, a few LLM steps, and services. Splitting more roles into agents would multiply tokens and failure modes without adding capability. Coordination happens through typed shared state held by the orchestrator, not through agents chatting to each other. A role can be promoted to an agent later if evaluation shows a need.

## Execution
```mermaid
sequenceDiagram
  actor U as Traveller
  participant O as Orchestrator
  participant I as Intake step
  participant R as Research agent
  participant T as Tools and services
  participant C as Composer
  participant V as Review
  U->>O: Trip request
  O->>I: Extract requirements
  I-->>O: Requirements and gaps
  alt Required information missing
    O-->>U: Follow-up questions
    U->>O: Answers
  end
  O->>R: Research destination and interests
  loop Bounded tool calls
    R->>T: search_knowledge, search_attractions
    T-->>R: Records with IDs and provenance
  end
  R-->>O: Candidates and cited notes
  par Gathered by code
    O->>T: Weather, alerts, routes
    O->>T: Transport and stay options
  end
  O->>C: Candidates, constraints, travel times
  C-->>O: Plan referring to IDs
  O->>V: Validate and critique
  alt Violations, at most 2 repairs
    O->>C: Repair with violations
  end
  O->>T: Compute budget and save version
  O-->>U: Plan, budget, risks, unknowns
```

## Run states
```mermaid
stateDiagram-v2
  [*] --> INTAKE
  INTAKE --> NEEDS_INPUT
  NEEDS_INPUT --> INTAKE
  INTAKE --> RESEARCH
  RESEARCH --> GATHER
  GATHER --> COMPOSE
  COMPOSE --> REVIEW
  REVIEW --> COMPOSE: repair
  REVIEW --> COMPLETED
  REVIEW --> FAILED
  RESEARCH --> FAILED
  COMPLETED --> [*]
  FAILED --> [*]
```
Any running state can also move to CANCELLED or BUDGET_EXCEEDED.

## Review checks (code)
All IDs exist; dates match the trip; no overlaps; daily road time within a limit; arrival and departure realistic; no self-drive when excluded; budget lines complete or marked unknown; alerts for the dates surfaced; no prices in model prose.

## Tools
Read-only: `search_knowledge`, `search_attractions`, `get_attraction`, `get_route`, `get_weather`, `get_alerts`, `web_search`, `search_transport`, `search_stays`, `convert_currency`, `get_budget`, `get_trip`.
Proposal only: `propose_change`.

No tool writes, books, sends, or fetches an arbitrary URL. User and trip identity come from the server session.

## Memory
| Kind | Storage |
|---|---|
| Structured trip state (requirements, decisions, constraints) | Trip tables, the source of truth |
| Recent turns | Last messages within a token budget |
| Older turns | Rolling summary per conversation |
| Long-term preferences | `user_preferences`, editable by the user |

We keep our own tables. Spring AI 2.1 deprecates `ChatMemory`, and chat history is not embedded into the vector store.

## Models and comparison
Default: Sonnet 5.5 for research, composition and chat; Haiku 5.5 for intake, classification and summaries. Each step's model is configuration. In Phase 6 the same test set runs on Haiku, Sonnet and (with approval, because of cost) Opus, recording validity, constraint satisfaction, a scored quality rubric, latency and measured tokens. The cheapest model that meets the bar wins that step.

The LLM port is provider-neutral; an OpenAI adapter follows. Request options differ between providers, so each adapter has its own tests.
