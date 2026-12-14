# Architecture Decisions

All approved by the owner on 2026-12-13.

| ADR | Decision | Why | Trade-off | Status |
|---|---|---|---|---|
| 001 | Modular monolith | One developer, clear boundaries | Modules scale together | Approved |
| 002 | Monorepo | Contracts change together | Path filters later | Approved |
| 003 | Java 21, Boot 4.2.0, Spring AI 2.1.0 | Current line | Very new | Approved |
| 004 | Own ports over Spring AI | Provider swap | Adapter code | Approved |
| 005 | Sonnet 5.5 primary, Haiku 5.5 light, per-step config | Owner's cost preference; verify by evaluation | Quality to be proven | Approved (owner instruction) |
| 006 | Local 384-d embeddings | Free, private | English-focused, uses RAM | Approved |
| 007 | pgvector plus full text | One database | Tuning | Approved |
| 008 | Deterministic orchestration, two agents | Testable, bounded cost | Less open-ended | Approved |
| 009 | Model references IDs | Limits fabrication | Known places only | Approved |
| 010 | Edits as confirmed change sets | No silent changes | Extra click | Approved |
| 011 | Server sessions | Revocable, simple | Mobile would need tokens | Approved |
| 012 | No Redis yet | One instance | Revisit on scale | Approved |
| 013 | SPA served by Spring Boot | One image, no CORS | Coupled release | Approved |
| 014 | Geoapify for places, openrouteservice for routes; public OSM services as fallback | Free quotas, commercial-friendly geocoding | Two keys | Approved |
| 015 | Flights and stays start as demo data | No free live source | Not real prices | Approved |
| 016 | Reuse existing Colima | Already installed | Shared VM resources | Approved |
| 017 | MapLibre with OpenFreeMap | No key in the browser | No warranty | Approved |
| 018 | Tavily for web search, only for time-sensitive facts | Free tier | Non-official results need labels | Approved |
| 019 | Own conversation tables, not Spring AI ChatMemory | ChatMemory deprecated in 2.1 | More code | Approved |
| 020 | No LLM access for guests | Protects the budget | Less to try before sign-up | Approved |
| 021 | Embedding model files pinned to a tag and checksum | The default fetches from a moving branch and failed twice from Java | One setup script | Made in Phase 2 |
