# Product Definition and Requirements

Status: approved 2026-12-13.

## Product
Roamly turns a plain-language travel wish into a feasible, sourced, editable plan. It is non-commercial for now and built so it can be commercialised later. The first release covers 15 Indian destinations: Goa, Coorg, Ooty, Mysore, Wayanad, Munnar, Varkala, Alleppey, Meghalaya (Shillong, Cherrapunji, Dawki), Hampi, Jaipur, Udaipur, Varanasi, Manali, Rishikesh.

## Reference journey
> "I want to travel from Bangalore to Meghalaya for 6 days with 4 people. My budget is ₹25,000 per person. I like waterfalls, mountains, nature and less-crowded places. I cannot drive."

| # | Step | System behaviour | Handled by |
|---|---|---|---|
| 1 | Understand | Extract origin Bangalore, destination Meghalaya, 6 days, 4 travellers, ₹25,000 each (₹1,00,000 total), interests, constraint "no self-drive" | LLM extraction |
| 2 | Find gaps | Compare with the required-field list | Code |
| 3 | Ask | At most 4 questions per turn: dates or month; does the budget include travel from Bangalore; who is travelling (ages, mobility, trekking comfort); room sharing and stay style. Skippable ones get a stated assumption | LLM phrasing, code decides which |
| 4 | Research | Read the knowledge base for the three Meghalaya bases | Research agent |
| 5 | Attractions | Candidate list filtered by interests, with IDs and sources | Research agent + places |
| 6 | Current information | Weather, alerts, permits or closures, from tools | Code |
| 7 | Itinerary | Days grouped by base, limited road time, arrival and departure days kept light | Composer |
| 8 | Budget | Per line and per person, with data quality and unknowns | Code |
| 9 | Stays and transport | Likely via Guwahati by air then road; local taxi or shared cab | Providers + curated data |
| 10 | Compare | Time, cost quality, changes, comfort | Code ranks, LLM explains |
| 11 | Map | Day routes and travel times | Routing + map |
| 12 | Feasibility | Drive hours per day, travel-day loss, budget gap | Code |
| 13 | Risks | Monsoon and road conditions for the dates, alerts, permit rules, swimming and trek hazards, connectivity | Tools + knowledge |
| 14 | Edit | "Skip Dawki, add a waterfall trek" becomes a diff to confirm | Conversation agent |
| 15 | Final plan | Printable plan with sources, timestamps and a list of things to verify before going | Code |

**Honesty rules for this journey**
- There is no crowd data source. "Less crowded" is a judgement from descriptive sources, labelled as such.
- Fares and room rates are not live. Any figure is a labelled cached value, estimate or demo value, or the line says unknown.
- If ₹25,000 cannot be shown to fit because lines are unknown, the plan says so instead of declaring it feasible.

## Roles and permissions
| Capability | Guest | Traveller | Admin |
|---|---|---|---|
| Landing page, destination discovery, sample itinerary (labelled sample) | Yes | Yes | Yes |
| Any LLM-backed action | No | Yes, within quota | Yes, within quota |
| Create, edit, delete own trips; chat; export; share | No | Yes | Yes (own) |
| Open a read-only share link | Yes | Yes | Yes |
| Manage own profile, preferences, data export, account deletion | No | Yes | Yes |
| Read other users' trips or messages | No | No | No |
| Manage knowledge documents, review stale content | No | No | Yes |
| View usage, cost, provider health, agent run metadata | No | No | Yes (no message content) |
| Disable users, change quotas | No | No | Yes, audited |

Guests get no LLM access so anonymous traffic cannot spend the budget. The first admin is created by a controlled database step, never by self-registration.

## Functional requirements
| ID | Requirement | Phase |
|---|---|---|
| F1 | Register, sign in and out, delete account | 3 |
| F2 | Trip creation by form and by chat, with follow-up questions | 3, 6 |
| F3 | Destination discovery and place lookup | 4 |
| F4 | Cited destination answers | 5 |
| F5 | Day-wise itinerary from verified places | 6 |
| F6 | Budget with data-quality labels and optimisation suggestions | 7 |
| F7 | Map with routes and travel times; feasibility checks | 7 |
| F8 | Conversational edits with confirmation; version history | 8 |
| F9 | Transport and accommodation research and comparison | 9 |
| F10 | Weather, alerts, risks and restrictions | 9 |
| F11 | Final plan export and share link | 10 |
| F12 | Admin panel | 10 |

## Out of scope
Booking, payment, ticketing, scraping against terms, medical or legal advice, native apps.

## Non-functional targets (not yet measured)
| Area | Target |
|---|---|
| Non-AI API latency | p95 under 500 ms locally |
| Planning | First progress event under 2 s, finished under 3 min |
| LLM spend | Under $10 per month in development, enforced in code |
| Accessibility | WCAG 2.2 AA for core flows |
| Width | 360 px upward |
| Coverage | 80% line coverage on budget, validation and provenance logic |
