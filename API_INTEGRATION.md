# External API Research and Integration Strategy

Checked 2026-12-13, mostly through web searches of provider pages; no key has been obtained and no endpoint called. Re-check each provider when integrating it.

**No provider below gives Roamly free, live booking availability.**

## Chosen providers
| Need | Provider | Key and cost | Limits and caveats |
|---|---|---|---|
| Web search | Tavily | Free key, 1,000 credits/month, no card; basic search 1 credit | Terms on storing results not yet read |
| Geocoding, places | Geoapify | Free key, 3,000 credits/day, no card; commercial use allowed with attribution | Caching terms not yet read |
| Routing, matrix | openrouteservice (HeiGIT) | Free key; directions 2,000/day, matrix 500/day, 40/min | Use api.heigit.org |
| Map tiles | OpenFreeMap with MapLibre | No key | As-is, no warranty; commercial use not stated |
| Weather | Open-Meteo | No key; free tier non-commercial only | CC BY 4.0; limited forecast horizon |
| Alerts | NDMA SACHET CAP feed | No key found | No developer documentation or terms found; reports of rate limiting and cloud blocking |
| Currency | Frankfurter | No key; free including commercial | Reference rates, no SLA |
| Destination info | Wikivoyage | No key | CC BY-SA 4.0 |
| Flights (integration) | Duffel **test mode** | Free | Test prices are not real |
| Flights (indicative, optional) | Travelpayouts Data API | Free affiliate token | Cached from other users' searches, 2 to 7 days; not quotes; route coverage from India untested |
| Hotels | LiteAPI / Nuitee **sandbox** | Free key, 5 requests/s | Whether sandbox rates are realistic is not stated; API terms not located |
| Trains | **None** | n/a | See below |
| Buses, taxis | **None identified** | n/a | Curated, sourced ranges only |

## Considered and not chosen
| Provider | Reason |
|---|---|
| Duffel live | $0.005 per search beyond 1,500 per order, plus $3 per order. Roamly makes no bookings, so live searching would likely be charged (our inference) |
| LiteAPI live | Needs a card; non-booking use terms unknown |
| Amadeus Self-Service | Closed July 2026 |
| Google Maps Platform | India accounts get free monthly calls per SKU (70,000 / 35,000 / 7,000), but billing setup is needed and terms restrict use with non-Google maps. A later commercial option |
| Brave Search | $5 monthly credit, card required, storage rights tied to paid use |
| Claude web search | $10 per 1,000 searches |
| SerpApi | Scrapes Google; litigation |
| Public Nominatim | 1 request/s, no autocomplete. Fallback only |
| Public Overpass | About 10,000 requests/day guidance, not intended for commercial use. Fallback only |
| data.gov.in rail timetable | Data dates from about 2017 to 2018 |
| Unofficial rail APIs and scrapers | Unclear rights and reliability |
| IMD API | Official, but needs registration and may need IP whitelisting. Apply later for Phase 9 |

## Trains
No official public Indian Railways or IRCTC developer API was found. Roamly states that train data is unavailable and links to official enquiry and booking pages. It shows no train numbers, times, fares or seats.

## Official documentation
- Tavily: https://docs.tavily.com/documentation/api-credits
- Geoapify: https://apidocs.geoapify.com/
- openrouteservice limits: https://account.heigit.org/info/plans
- OpenFreeMap terms: https://openfreemap.org/tos/
- Open-Meteo terms: https://open-meteo.com/en/terms
- SACHET: https://sachet.ndma.gov.in/
- IMD APIs: https://mausam.imd.gov.in/responsive/apis.php
- Frankfurter: https://frankfurter.dev/
- Wikivoyage reuse: https://en.wikivoyage.org/wiki/Wikivoyage:How_to_re-use_Wikivoyage_guides
- Duffel pricing: https://duffel.com/pricing
- Duffel test mode: https://help.duffel.com/hc/en-gb/articles/4410085835282
- LiteAPI: https://docs.nuitee.com/docs/faq
- Travelpayouts: https://support.travelpayouts.com/hc/en-us/articles/203956083
- Google Maps pricing: https://developers.google.com/maps/billing-and-pricing/overview
- Nominatim policy: https://operations.osmfoundation.org/policies/nominatim/

## Integration strategy
- One Java port per capability; adapters chosen by configuration (`live`, `demo`, `off`).
- Demo data is fictional, marked DEMO everywhere, and never used as a silent fallback.
- Each call records provider, request hash, time, status and terms-based cache lifetime (`api_source_records`).
- Timeouts, retries for safe calls, circuit breaker, outbound rate limit, daily quota counter.
- Contract tests with sanitised fixtures; live smoke tests are opt-in.

## Keys
| Variable | Needed | From phase | Cost |
|---|---|---|---|
| ANTHROPIC_API_KEY | **Essential** for AI features | 2 (spike), 5 onward | Paid per use |
| GEOAPIFY_API_KEY | Essential | 4 | Free tier |
| ORS_API_KEY | Essential | 7 | Free tier |
| TAVILY_API_KEY | Recommended | 6 | Free tier |
| TRAVELPAYOUTS_TOKEN, DUFFEL_TEST_TOKEN, LITEAPI_SANDBOX_KEY | Optional | 9 | Free |
| IMD access, OPENAI_API_KEY | Optional | later | IMD terms unconfirmed; OpenAI paid |

Without a key the feature reports itself unavailable or runs in labelled demo mode. See `.env.example`.
