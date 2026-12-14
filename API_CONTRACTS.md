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
