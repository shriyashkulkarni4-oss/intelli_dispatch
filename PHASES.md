# IntelliDispatch — Implementation Phases

> **Course:** Design and Analysis of Algorithms (CS3212)
> **Scope:** DAA Units I–V across a 13-stage multi-platform notification pipeline (Unit VI NP-completeness excluded except one short paragraph in the final report).

## Phase Status Table

| Phase | Work | Stages | Status | Report |
|---|---|---|---|---|
| 1 | Notification model & Phase 1 React demo UI | 4 | Done | – |
| 2 | Python ML priority service specification (`python-priority-service/`) | 4 | Done (external) | – |
| A | Foundation: Spring Boot setup, Notification model, REST API, H2 persistence, `PriorityClient`, validation, dedup, simulator endpoint | 2, 3, 4 | Done | [PHASE_A_foundation.md](reports/PHASE_A_foundation.md) |
| B | Connectors: `SourceConnector`, Telegram, GitHub, Gmail, WhatsApp, Instagram, X, simulator mode, webhook HMAC tests | 1, 2 | Not started | – |
| C | Queue strategies: FIFO, SortedList, HeapPriorityQueue, CustomBinaryHeap + randomized equivalence tests | 5 | Not started | – |
| D | DAA paradigm modules: MergeSortBulk, InversionCounter, TopKSelector, EarliestDeadlineFirst, ConflictSlotBacktracking, KnapsackBatchSelector, FordFulkersonAssigner | 6–10 | Not started | – |
| E | Delivery & receiver: fixed thread pool, configurable batch size/workers, retries, SSE live dashboard, Telegram outbound | 11, 12 | Not started | – |
| F | Logs & metrics: Huffman log compression + throughput/wait/processing/queue-size metrics | 13 | Not started | – |
| G | Benchmarks: `/api/benchmark`, JVM warm-up, 3 runs (mean/stdev), `benchmark/scripts/run_all.py`, timeouts for slow algorithms | all | Not started | – |
| H | Analysis & presentation: `plot.py` graphs from `results.csv`, `docs/ANALYSIS.md`, `docs/FLOW.md`, 10-slide outline | all | Not started | – |

## Notes
- Each phase ends with: running tests, updating this status table, writing `reports/PHASE_<letter>_<short-name>.md`, updating `reports/INDEX.md`, and stopping for approval.
- Pure DAA packages (`queue`, `analysis`, `compression`) contain zero Spring, DB, or HTTP dependencies.
