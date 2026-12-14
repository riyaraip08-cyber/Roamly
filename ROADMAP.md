# Roadmap

Each phase ends with tests, a demo, updated docs and a stop for approval. Each is split into small tasks when it starts.

| Phase | Delivers | Done when |
|---|---|---|
| 1 Product and architecture | These documents | **Approved by the owner** |
| 2 Foundation | Git, GitHub, CI, skeleton, database on Colima, compatibility spikes | Builds and a container test pass locally and in CI; spikes answered |
| 3 Identity and trips | Auth, roles, trip CRUD, base UI | Users can reach only their own trips |
| 4 Places and facts | Destinations, place provider, provenance, demo mode | Sourced values show badges |
| 5 RAG | Ingestion for 3 pilot destinations, then 15; cited answers | Retrieval targets met |
| 6 Planning agents | Intake, questions, research, composition, review, model comparison | Reference journey yields a valid plan; model chosen on evidence |
| 7 Map and budget | Routes, feasibility, budget and savings suggestions | Totals tested; unknowns explicit |
| 8 Conversational editing | Change sets, versions | No change without confirmation |
| 9 Transport, stays, safety | Comparisons, weather, alerts, restrictions | Every item labelled; unavailable shown honestly |
| 10 Final plan and admin | Export, share, admin panel | Journey steps 1 to 15 work end to end |
| 11 Hardening and deploy | Security review, load test, hosting | Deployed, monitored, restore tested |

**Minimum usable product: phases 2 to 8.**
