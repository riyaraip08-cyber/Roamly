# ATLAS UI: audit and plan (Phase 0)

Written 2026-12-14 against commit `991f844`; "What exists" describes that commit. Phases 1 and 2 are built on the `atlas-ui` branch. Data work is planned separately in `DISCOVERY_PLAN.md`.

## What exists
React 19, TypeScript, Vite, Tailwind 4, react-router, TanStack Query, zod, MapLibre. 16 routes, 12 frontend tests, 15 credited destination photos (2.8 MB). Styles are five Tailwind utilities (`field`, `btn*`, `card`) with colours written directly into components. Two navigation shells: a top bar (`Layout`) and a signed-in sidebar (`AppShell`). Light theme only.

**There is no AI in the app.** No assistant, agent or model call exists, and no API key is set. The itinerary planner follows fixed rules.

## What each requested item needs
| Ready with existing data (frontend only) | Needs new backend or data | Cannot be done honestly at ₹0 |
|---|---|---|
| Theme, tokens, navigation | Country-to-village search, regions, nearby (discovery Phases 2 and 3) | Ratings and review counts |
| Explore: hero, search over 15 destinations, collections from tags, continue planning, recently explored (kept in the browser) | Saved places, custom areas | "Trending" (no usage data): call it "Featured" |
| Destination and place details from stored facts, attractions and map | Hidden gems labels (discovery Phase 6) | Image galleries for places (no licensed photos) |
| Itinerary timeline, editing, budget breakdown | Travel journal | Conversational AI assistant (needs a language model) |
| Upcoming, completed and draft trips (from dates) | Profile editing, currency choice per trip | Currency conversion, best season, live accommodation |
| Theme, travel and budget preferences (kept in the browser) | Attractions and food for a destination need a new read-only API | Language: translation is a separate project |

## Design decisions
- **Tokens:** CSS variables for surface, text, accent and border, mapped into Tailwind, with a dark set. Components stop naming raw colours.
- **Terracotta:** `#C77D5B` is 2.96:1 on ivory and 3.22:1 under white text, below the 4.5:1 needed for normal text. Keep it for decoration and large accents; use `#9C5637` (5.07:1) for text and buttons. Forest on ivory is 10.99:1.
- **Fonts:** DM Serif Display and Inter as self-hosted packages (`@fontsource`, free). The content security policy blocks Google Fonts. These are the only new dependencies.
- **Theme:** light by default, dark optional, saved in the browser. A dark map style is to be checked.
- **Navigation:** one shell. Desktop sidebar, mobile bottom bar. An item appears only when its screen works, so Hidden Gems, Nearby and Saved arrive with their data. The mobile "AI Plan" is labelled "Plan" while planning is rule-based.
- **Routes:** existing addresses keep working; Account becomes part of Settings.
- **Name:** rename what users see to ATLAS. Package, database and repository names stay, so no data is touched.

## Phases
| Phase | Delivers |
|---|---|
| 1 | Tokens, fonts, light and dark themes, restyled buttons, cards, fields, loading skeletons, empty states, new name |
| 2 | Sidebar and bottom bar, keyboard and route tests |
| 3 | Explore home and destination discovery |
| 4 | Destination and place details |
| 5 | Itinerary and trips |
| 6 | Settings and preferences. Assistant only if a model is approved |
| 7 | Accessibility, screen sizes, image loading, size of the map bundle |

Each phase ends with format, lint, type check, tests, build and screenshots at desktop and phone widths.

**Order with discovery:** UI Phases 1 and 2, then discovery Phases 2 and 3, then UI Phase 3 onward, so the discovery screens are built once, on real data.

## Release
Pushes to `main` will deploy automatically once Render is connected, so the redesign should be built on a branch and merged when approved.
