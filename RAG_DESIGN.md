# RAG Design

Status: approved 2026-12-13.

## Pipeline
```mermaid
flowchart TD
  subgraph Ingestion
    M[Source manifest with licence] --> F[Fetch]
    F --> X[Extract text]
    X --> CL[Clean and classify volatility]
    CL --> CH[Chunk by heading]
    CH --> E[Embed locally]
    E --> S[(documents and document_chunks)]
  end
  subgraph Answering
    Q[Question and destination] --> FL[Filter by destination, visibility, freshness]
    FL --> VS[Vector search]
    FL --> KS[Keyword search]
    VS --> RRF[Reciprocal rank fusion]
    KS --> RRF
    RRF --> TH{Relevant enough?}
    TH -->|no| IDK[Say we do not know]
    TH -->|yes| G[Generate with numbered passages]
    G --> CV[Check citations]
  end
  S --> VS
  S --> KS
```

## Content and where it comes from
| Topic | Source | Handling |
|---|---|---|
| Attractions, hidden gems, activities | Wikivoyage, OpenStreetMap | Ingest |
| Best seasons, food, local transport, safety basics | Wikivoyage, permitted government pages | Ingest with review date |
| Accommodation areas and styles | Wikivoyage | Ingest the areas; rates and availability are never ingested |
| Restaurants | Wikivoyage listings, place provider | Listings can close; show retrieval date |
| Approximate costs | Curated table with a source per row | Structured data, not RAG |
| Public transport connectivity | Wikivoyage, official operators | Stable facts only; timetables are not ingested |
| Permits, closures, entry fees, timings, alerts, weather, fares | Fetched at request time | **Never stored as knowledge** |

### Licences
Wikivoyage text is CC BY-SA 4.0: attribute and share alike. Images are licensed individually and are not ingested. meghalaya.gov.in states its material may be reproduced with accurate, acknowledged reuse; this does not cover other sites. Incredible India requires permission, so we link only. A site is ingested only after its terms are read and recorded. Unclear terms mean link only.

## Ingestion
- **Fetch:** Wikivoyage through its published dumps or API; other approved pages individually, respecting robots rules.
- **Extract:** MediaWiki markup parser for Wikivoyage; Apache Tika (through Spring AI) for PDF and HTML.
- **Clean:** remove navigation and templates; keep headings and listings.
- **Change detection:** content hash; unchanged documents are skipped.
- **Review:** new or changed documents from non-Wikivoyage sources wait for admin approval.

## Chunking
Split on headings, then paragraphs; a listing stays whole where it fits. Target 90 to 110 tokens with about 20 overlap. The pinned tokenizer for all-MiniLM-L6-v2 **truncates at 128 tokens** and silently ignores the rest (checked by `LocalEmbeddingTest`). Each chunk is prefixed with its destination and section title, which count towards the limit. Ingestion rejects any chunk over the limit. In Phase 5, compare this with a longer-input model before ingesting all 15 destinations, and keep about 10 small chunks per answer instead of 6.

## Embeddings and storage
Local all-MiniLM-L6-v2, 384 dimensions, free and private, English-focused. `vector(384)` with an HNSW cosine index, plus a `tsvector` column.

## Metadata
destination, sub-area, topic, source, source URL, licence, fetched_at, verified_at, review_after, volatility, confidence, language, visibility (public or owner), embedding model.

## Retrieval and reranking
Filter first, then top 20 vector and top 20 keyword, fuse, keep about 10 within a token budget. Exact place names make the keyword half important.

**No reranker at first.** Add a local cross-encoder only if evaluation shows the right passage is usually in the top 20 but often missing from the top 10.

## Citations
Passages are numbered. The answer must cite numbers; code rejects numbers that were not retrieved and renders title, link and retrieval date. A valid citation shows the source was retrieved, not that the sentence is supported, so evaluation also samples support by hand.

## Freshness
| Volatility | Examples | Review after |
|---|---|---|
| Stable | Geography, history | 12 months |
| Seasonal | Seasons, transport options, restaurants | 3 months |
| Dynamic | Prices, permits, closures, timings | Not ingested |

Overdue passages rank lower, are labelled "may be outdated", drop to LOW confidence and appear in the admin review queue. Answers about permits, closures or fees trigger a live search and link the official source, or say it could not be verified.

## Evaluation
A hand-labelled set, starting with about 10 questions for each of 3 destinations and growing to all 15, including unanswerable and stale-content cases. Measure recall@10 and @20, mean reciprocal rank, citation validity, sampled support, correct "I don't know" and freshness labelling. Initial target: recall@10 of 0.8 or better, revisited after a baseline exists.
