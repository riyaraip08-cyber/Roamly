# Discovery engine: audit and plan (Phase 1)

Written 2026-12-14 against commit `991f844`; "What exists" and "Findings" describe that commit. Phase 2 (coverage) is built on the `atlas-ui` branch for Goa, Meghalaya, Coorg and Wayanad. It differs from the design below in two ways: each region keeps up to 100 places per category, and one extra query collects what lies in no sub-region.

## What exists and will be reused
| Area | Existing | Reuse |
|---|---|---|
| Places | `places` table (OSM snapshot), `PlaceCatalogue` interface, `StoredPlaceCatalogue` | Extend; the interface stays the planner's only way to get places |
| Destinations | `destinations` table (15, with bases), `DestinationController`, `DestinationsPage`, `DestinationPanel` | Explore view is added to the panel and its page |
| Trips | `TripPlanning`, `activities.place_id`, itinerary replace and alternatives | "Add to itinerary" writes ordinary activities |
| Map | `MapView` (MapLibre, OpenFreeMap tiles) | Keep it. Adding Leaflet would duplicate it |
| Data loading | `scripts/places/fetch.py`, `seed.py` | Their tag mapping and junk filters move into Java |
| Limits, errors | `RateLimiter`, problem responses, `Feedback` components | `RateLimiter` moves to `shared` |

Modules: `places` owns discovery, `planning` keeps itineraries, `trip` is unchanged.

## Findings
1. **Coverage is a radius, not the destination.** Goa is a 50 km circle around Panaji, capped at 120 sights and 60 places to eat. Palolem, Agonda and Dudhsagar are not in it.
2. **OpenStreetMap holds far more.** Named features inside Goa's boundary today: 83 beaches, 15 waterfalls, 143 attractions, viewpoints and museums, 120 historic sites, 758 places of worship, 2598 restaurants and cafés, 336 villages and towns. Counts include duplicates and minor entries.
3. **Regions come from boundaries.** OSM gives Goa three districts (North Goa, South Goa, Kushavati) and 12 talukas. There is no official "Central Goa".
4. **Public Overpass is unreliable.** Today one server answered 502 and another returned a database error before a retry worked. Discovery cannot depend on it inside a page request.
5. **Destinations are fixed rows.** Worldwide support needs destinations to be created from a search.

## Data sources
| Source | Use | Rules | Cost |
|---|---|---|---|
| Overpass | Places and boundaries | Shared public servers; one request at a time, cache, back off | Free |
| Nominatim | Search for a destination or area | At most 1 request/s, no autocomplete, identify the app, attribute, cache | Free |
| Wikidata | Popularity evidence, official website | 60 s query limit | Free |
| Wikivoyage | Guide listings and warnings | CC BY-SA; listings are uneven (Panaji 28, Arambol 4) | Free |
| Official tourism sites | Links only | No scraping without permission | Free |
| Google Places | Ratings | Billing account with a card; India free cap 7,000 Enterprise calls/month; its content may not be shown with a non-Google map | Optional, not now |

## What cannot be done honestly at ₹0
| Request | Reality | Proposal |
|---|---|---|
| Ratings and review counts | No free source that may be stored and shown on this map | "Rating unavailable" and a "Check on Google Maps" link; a `RatingProvider` interface for later |
| Less crowded | No crowd data | Replace with "Lesser-known" |
| Family-friendly | Very little data | Leave out |
| Budget-friendly | Only some entry fees are recorded | "Free entry (as listed)" |
| Verified fees and hours | Community data | Show as "listed, not verified" with date |
| Road distance | No routing key | Straight line and a labelled estimate |
| "Why the AI recommends" | No AI key, and ₹0 budget | Reasons built from facts, labelled as Roamly's; no language model |

## Popularity labels
| Label | Evidence |
|---|---|
| Popular | Has a Wikipedia article or a Wikivoyage listing |
| Lesser-known | Neither |
| Offbeat | Lesser-known and far from a town |
| Hidden gem (popularity unverified) | Offbeat nature, heritage or food with a descriptive tag or website |

Missing evidence does not prove a place is quiet, and the screen will say so. Safety and access notes come only from OSM tags and Wikivoyage text, plus general advice labelled as general.

## Design
**Database (new migrations only)**
- `areas`: a searched or bounded area (OSM reference, name, level, parent, centre, fetch status, fetched date).
- `area_places`: which areas a place belongs to.
- `places`: add address, website, Wikidata and Wikipedia references, access and season tags, source link; `destination_slug` becomes optional.
- `destinations`: add country and OSM reference.
- `saved_places`: per user, a place or a private custom map point.
- No ratings table: Google's terms do not allow storing them.

**Fetching:** a single background worker with one request at a time. A request returns stored results at once, or `FETCHING`; the page polls. Areas are fetched by sub-region so no region is skipped, with a per-category limit per region so popular ones do not crowd out the rest.

**API**
| Call | Purpose |
|---|---|
| `GET /areas/search?q=` | Submit-only search (Nominatim, cached) |
| `POST /areas` | Explore a result, or a map point with radius 10, 25, 50 or 100 km |
| `GET /areas/{id}` | Status and regions |
| `GET /areas/{id}/places?region&category&label&page` | Filtered results |
| `GET/POST/DELETE /saved-places` | Saved and custom places |
| `POST /trips/{id}/itinerary/places` | Add several places |

At 100 km only sights are fetched, not restaurants, to keep queries answerable.

**Screens:** an Explore view with region tabs, combinable filters, cards, and a clustered map with a marker colour and symbol per category.

## Phases
| Phase | Delivers | Done when |
|---|---|---|
| 2 Coverage | Boundary-based fetch, regions, worker, cache, Explore list | Palolem, Agonda and Dudhsagar appear for Goa, grouped by region |
| 3 Custom areas | Search, map point, radius, saved places | Palolem with 25 km returns nearby places |
| 4 Sources | Source, date and map links on every card; `RatingProvider` | No card shows an unsourced value |
| 5 Map | Markers, clusters, details, distances, multi-select | Selection works on phone and desktop |
| 6 Filters and itinerary | Labels, combined filters, add to itinerary | Added places survive day regeneration |
| 7 Hardening | End-to-end tests, limits, a destination outside India | All checks and CI pass |

Each phase has backend tests with recorded source responses, so CI never calls a public server.

## Risks
- Public servers can be down or block heavy use; this design suits a demo, not commercial traffic.
- OSM coverage differs by country and can be wrong or old.
- The free server's slow startup (not yet tried on Render) also delays background fetching.
