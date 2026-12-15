# Database Design

Status: approved 2026-12-13. PostgreSQL 18 with pgvector; Flyway migrations; Hibernate validates only.

## ER diagram
```mermaid
erDiagram
  users ||--o| user_preferences : has
  users ||--o{ trips : owns
  users ||--o{ saved_trips : bookmarks
  trips ||--o{ saved_trips : saved_as
  trips ||--o{ travelers : includes
  destinations ||--o{ trips : target_of
  destinations ||--o{ destinations : contains
  destinations ||--o{ attractions : has
  destinations ||--o{ documents : described_by
  documents ||--o{ document_chunks : split_into
  trips ||--o{ itinerary_versions : has
  itinerary_versions ||--o{ itinerary_days : has
  itinerary_days ||--o{ itinerary_activities : has
  attractions ||--o{ itinerary_activities : used_in
  trips ||--o{ transport_options : considers
  trips ||--o{ accommodation_options : considers
  itinerary_versions ||--o{ budget_items : costs
  trips ||--o{ conversations : has
  conversations ||--o{ messages : contains
  trips ||--o{ change_sets : proposes
  trips ||--o{ agent_runs : triggers
  agent_runs ||--o{ agent_execution_logs : records
  api_source_records ||--o{ attractions : sourced
  api_source_records ||--o{ transport_options : sourced
  api_source_records ||--o{ accommodation_options : sourced
  api_source_records ||--o{ budget_items : sourced
```

## Conventions
`id uuid` (`uuidv7()`), `created_at` and `updated_at timestamptz`, `version` for optimistic locking on editable rows, money as `numeric(14,2)` with `char(3)` currency.
"Provenance" = `kind, source, source_url, retrieved_at, valid_until, confidence, source_record_id`.

## Tables
| Table | Columns | Constraints and indexes |
|---|---|---|
| users | email, password_hash, display_name, role, status, deleted_at | unique lower(email); role in (TRAVELER, ADMIN) |
| user_preferences | user_id, interests[], pace, stay_style, diet, mobility_notes, home_city, currency | unique user_id |
| destinations | slug, name, parent_id, state, country, lat, lon, summary | unique slug |
| trips | user_id, title, origin_text, origin_lat, origin_lon, destination_id, start_date, end_date, month_hint, traveler_count, budget_amount, currency, budget_scope, constraints jsonb, status | index (user_id, start_date); end ≥ start; count 1 to 20 |
| travelers | trip_id, label, age_band, notes | no names, IDs or passport data |
| saved_trips | user_id, trip_id | unique (user_id, trip_id) |
| trip_shares | trip_id, token_hash, expires_at, revoked_at | unique token_hash |
| attractions | destination_id, name, category, lat, lon, description, opening_hours, attributes jsonb, provenance | unique (source, provider_ref); index (destination_id, category) |
| itinerary_versions | trip_id, version_no, created_by, agent_run_id | unique (trip_id, version_no); immutable |
| itinerary_days | itinerary_version_id, day_number, day_date, base_destination_id, summary | unique (itinerary_version_id, day_number) |
| itinerary_activities | day_id, position, type, attraction_id, start_time, end_time, travel_minutes, note | unique (day_id, position); end > start |
| transport_options | trip_id, mode, from_text, to_text, depart_at, duration_min, amount, currency, details jsonb, provenance | index (trip_id, mode); amount ≥ 0 |
| accommodation_options | trip_id, destination_id, name, type, area, amount, currency, price_basis, details jsonb, provenance | index (trip_id, destination_id) |
| cost_references | destination_id, category, unit, low, high, currency, source_url, as_of, reviewed_by | low ≤ high; source_url required |
| budget_items | itinerary_version_id, category, label, amount, currency, quantity, fx_rate, fx_date, status, provenance | amount null only when status is UNKNOWN |
| conversations | trip_id, user_id, summary | index trip_id |
| messages | conversation_id, seq, role, content, citations jsonb | unique (conversation_id, seq) |
| change_sets | trip_id, base_version_id, operations jsonb, status | status in (PROPOSED, APPLIED, REJECTED, STALE) |
| documents | destination_id, owner_user_id, title, source_url, licence, content_hash, volatility, status, fetched_at, verified_at, review_after | unique (source_url, content_hash); index review_after |
| document_chunks | document_id, ordinal, section, content, token_count, embedding vector(384), embedding_model, search_vector | unique (document_id, ordinal); HNSW cosine; GIN |
| agent_runs | trip_id, user_id, type, status, idempotency_key, started_at, finished_at, error_code | unique idempotency_key; one active planning run per trip |
| agent_execution_logs | run_id, step, attempt, event_type, tool, model, input_tokens, output_tokens, cost_usd, latency_ms, status, detail jsonb | index (run_id), (created_at) |
| api_source_records | provider, capability, request_hash, status, payload jsonb, retrieved_at, expires_at, terms_note | index (provider, request_hash), expires_at |
| audit_log | actor_id, action, target_type, target_id, detail jsonb, ip_hash, occurred_at | append-only; index (actor_id, occurred_at) |

Spring Session tables hold sessions.

### Built so far (migrations V1 to V6)
`users`, `destinations` (keyed by slug, with source, licence, retrieval date and coordinates), `trips` (refers to a destination by slug), `expenses`, `activities` (hand-written day plans), session tables, and from V7 and V8 `places` (OpenStreetMap snapshot), `plan_settings`, and place, duration and generated columns on `activities`. V9 adds `areas` (a destination boundary and its sub-regions, with fetch status), `area_places`, `destinations.osm_relation`, and website, Wikidata and Wikipedia references on `places`, whose destination is now optional. These are simpler than the design above; `activities` is to be folded into the versioned itinerary tables in Phase 6.

## Audit and retention
- Audited: sign-in failures, password change, share create and revoke, role and quota changes, admin document actions, account deletion.
- `audit_log` rejects update and delete from the application role.
- Proposed retention: execution logs 90 days, provider payloads until their terms or expiry require removal, audit 1 year.
- Account deletion removes personal rows; audit and usage rows are anonymised.
