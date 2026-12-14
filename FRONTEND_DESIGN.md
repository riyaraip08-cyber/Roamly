# Frontend Design

Status: approved 2026-12-13. React, TypeScript, Tailwind, React Router, TanStack Query, MapLibre.

## Pages
| Route | Page | Access | Main content |
|---|---|---|---|
| / | Landing | All | Value, example, labelled sample plan, sign-up |
| /login, /register | Authentication | Guest | Forms, clear errors |
| /app | Dashboard | Traveller | Upcoming and draft trips, usage left |
| /app/plan, /app/trips/:id/chat | Planning chat | Traveller | Chat, question chips, live progress steps |
| /destinations, /destinations/:slug | Discovery | All | Cards, filters, cited guide, sources |
| /app/trips/:id | Itinerary builder | Traveller | Day columns, reorder, edit, version history, change diff |
| /app/trips/:id/map | Map | Traveller | Day layers, markers, routes, list alternative |
| /app/trips/:id/budget | Budget | Traveller | Totals, per person, by category, quality breakdown, unknowns, savings ideas |
| /app/trips/:id/transport | Transport comparison | Traveller | Mode table; train shows unavailable with official links |
| /app/trips/:id/stays | Accommodation comparison | Traveller | Options with quality badges |
| /app/trips/:id/final | Final plan | Traveller | Print view, risks, pre-departure checks |
| /app/saved | Saved trips | Traveller | Bookmarks |
| /app/profile | Profile and preferences | Traveller | Preferences, export, delete account |
| /share/:token | Shared plan | All | Read-only |
| /admin/* | Admin | Admin | Documents and review queue, users and quotas, cost, provider health, run metadata |

## Main flow
```mermaid
flowchart LR
  L[Landing] --> A[Register or sign in] --> D[Dashboard] --> C[Planning chat]
  C -->|questions| C
  C --> I[Itinerary builder]
  I <--> M[Map]
  I <--> B[Budget]
  B <--> T[Transport and stays]
  I -->|chat edit| X[Review diff] -->|confirm| I
  I --> F[Final plan and share]
```

## Design rules
- One `SourcedValue` component: no price or time-sensitive value renders without a quality badge, source and age.
- Every view handles loading, empty, partial, error and unavailable states.
- A persistent banner when any demo data is on screen, repeated in print.
- Mobile first from 360 px; keyboard operable; contrast AA; the map never the only way to get information; badges use text, not colour alone.
- Model text is sanitised Markdown with no raw HTML.
- Attribution for OpenStreetMap, Geoapify, Open-Meteo and Wikivoyage.
