# API Contracts

Status: **proposed**. Base path `/api/v1`. Once code exists, the generated OpenAPI document is authoritative and frontend types are generated from it.

## Conventions
Session cookie authentication; CSRF token header on state-changing requests; errors as `application/problem+json`; cursor pagination; `Idempotency-Key` on plan generation; another user's resource returns 404.

## Endpoints
| Method and path | Purpose |
|---|---|
| GET /system/status | Provider modes (**implemented**) |
| GET /csrf | CSRF token |
| POST /auth/register, /auth/login, /auth/logout | Session auth |
| GET /me, DELETE /me | Profile, account deletion |
| GET /places/search?q= | Submit-based lookup (no autocomplete against Nominatim) |
| GET, POST /trips | List, create |
| GET, PATCH, DELETE /trips/{id} | Read, update, delete |
| POST /trips/{id}/plan-runs | Start planning, returns 202 and runId |
| GET /runs/{runId} | Status |
| GET /runs/{runId}/events | SSE progress |
| POST /runs/{runId}/cancel | Cancel |
| GET /trips/{id}/itinerary | Current itinerary |
| GET /trips/{id}/versions | History |
| POST /trips/{id}/versions/{versionId}/restore | Restore as new version |
| GET /trips/{id}/budget | Lines and totals |
| GET /trips/{id}/routes?date= | Geometry and durations |
| GET /trips/{id}/weather | Forecast or unavailable |
| GET /trips/{id}/quotes?type= | Flight or hotel results |
| GET /trips/{id}/messages | Chat history |
| POST /trips/{id}/messages | Send; reply streams as SSE |
| POST /change-sets/{id}/apply, /reject | User decision |
| POST /knowledge/ask | Cited answer |

## Implemented
`/system/status`, `/csrf`, `/auth/register`, `/auth/login`, `/auth/logout`, `GET` and `DELETE /me` (password in body), `/destinations`, `/destinations/{slug}`, `GET, POST /trips`, `GET, PUT, DELETE /trips/{id}` (`version` required on update), `GET /trips/{id}/budget`, `POST /trips/{id}/expenses`, `DELETE /trips/{id}/expenses/{expenseId}`, `GET, POST /trips/{id}/activities`, `DELETE /trips/{id}/activities/{activityId}`, `POST /areas` (`{"destination": "goa"}`; returns status and regions, and starts a fetch if needed), `GET /areas/{id}/places?region&category&page` (30 per page). Both area calls are public.

Itinerary: `GET /trips/{id}/itinerary`, `POST .../itinerary/generate` (pace, transport, stayType, optional stayRate, foodRate, transportRate), `POST .../itinerary/days/{n}/regenerate`, `GET .../itinerary/entries/{id}/alternatives`, `PUT .../itinerary/entries/{id}`.

Differences from the proposal above: `PUT` instead of `PATCH`; the trip list is capped at 50 instead of paginated.

## Shared shapes
```json
{
  "amount": "8450.00",
  "currency": "INR",
  "provenance": {
    "kind": "DEMO",
    "source": "Duffel test mode",
    "sourceUrl": null,
    "retrievedAt": "2026-12-13T10:15:00Z",
    "validUntil": null,
    "confidence": "LOW"
  }
}
```
The values above are illustrative, not real data.

Unavailable value:
```json
{ "status": "UNAVAILABLE", "reason": "NO_PROVIDER", "officialLink": "https://www.irctc.co.in" }
```

## SSE events
| Event | Data |
|---|---|
| step_started, step_completed | runId, step |
| token | text delta (chat only) |
| change_proposed | changeSetId, operations |
| run_completed | itineraryVersionId |
| run_failed | code, message safe to show |
