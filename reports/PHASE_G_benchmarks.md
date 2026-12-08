# Phase G Report — Benchmarks

**Date:** 2026-12-08  
**Phase:** G (Benchmarks)

---

## 1. Phase Summary
Implemented `BenchmarkService` and `POST /api/benchmark` using synthetic pre-scored data with zero network or DB I/O, JVM warm-up + 3 measured runs (mean and sample standard deviation), and clean `"timeout"` handling for slow algorithms (`SORTED_LIST` and `BACKTRACKING`). Built `benchmark/scripts/run_all.py` and executed all 98 benchmark configurations across $N \in \{10\text{k}, 50\text{k}, 100\text{k}, 500\text{k}, 1\text{M}\}$, saving results to `benchmark/results/results.csv`.

## 2. Status
**Status:** Done — **100%** (of Phase G scope)

| Phase | Work | Stages | Status | Report |
|---|---|---|---|---|
| 1 | Notification model & Phase 1 React demo UI | 4 | Done | – |
| 2 | Python ML priority service specification (`python-priority-service/`) | 4 | Done (external) | – |
| A | Foundation: Spring Boot setup, Notification model, REST API, H2 persistence, `PriorityClient`, validation, dedup, simulator endpoint | 2, 3, 4 | Done | [PHASE_A_foundation.md](PHASE_A_foundation.md) |
| B | Connectors: `SourceConnector`, Telegram, GitHub, Gmail, WhatsApp, Instagram, X, simulator mode, webhook HMAC tests | 1, 2 | Done | [PHASE_B_connectors.md](PHASE_B_connectors.md) |
| C | Queue strategies: FIFO, SortedList, HeapPriorityQueue, CustomBinaryHeap + randomized equivalence tests | 5 | Done | [PHASE_C_queue-strategies.md](PHASE_C_queue-strategies.md) |
| D | DAA paradigm modules: MergeSortBulk, InversionCounter, TopKSelector, EarliestDeadlineFirst, ConflictSlotBacktracking, KnapsackBatchSelector, FordFulkersonAssigner | 6–10 | Done | [PHASE_D_daa-modules.md](PHASE_D_daa-modules.md) |
| E | Delivery & receiver: fixed thread pool, configurable batch size/workers, retries, SSE live dashboard, Telegram outbound | 11, 12 | Done | [PHASE_E_delivery-receiver.md](PHASE_E_delivery-receiver.md) |
| F | Logs & metrics: Huffman log compression + throughput/wait/processing/queue-size metrics | 13 | Done | [PHASE_F_logs-metrics.md](PHASE_F_logs-metrics.md) |
| G | Benchmarks: `/api/benchmark`, JVM warm-up, 3 runs (mean/stdev), `benchmark/scripts/run_all.py`, timeouts for slow algorithms | all | Done | [PHASE_G_benchmarks.md](PHASE_G_benchmarks.md) |
| H | Analysis & presentation: `plot.py` graphs from `results.csv`, `docs/ANALYSIS.md`, `docs/FLOW.md`, 10-slide outline | all | Not started | – |

## 3. Files Created or Changed
- `springboot-dispatcher/src/main/java/com/intellidispatch/service/BenchmarkService.java` — Synthetic pre-scored benchmark harness (warm-up, 3 runs, mean/stdev, timeout guard) covering Queue, Pipeline Batch, Bulk Sort, Inversions, Top-K, EDF, Slot Coloring, Knapsack DP, Network Flow, and Huffman.
- `springboot-dispatcher/src/main/java/com/intellidispatch/controller/BenchmarkController.java` — `POST /api/benchmark` endpoint.
- `springboot-dispatcher/src/main/java/com/intellidispatch/analysis/BacktrackingSlotAssigner.java` — Tightened timeout check interval (`nodesVisited & 63L`).
- `springboot-dispatcher/src/test/java/com/intellidispatch/controller/BenchmarkControllerIntegrationTest.java` — Integration tests for multi-run metrics and `"timeout"` recording on `SORTED_LIST` and `SLOT_COLORING`.
- `benchmark/scripts/run_all.py` — Automated runner launching the Spring Boot JAR if needed and writing all 98 experiment rows to `benchmark/results/results.csv`.
- `benchmark/results/results.csv` — Measured benchmark dataset (98 rows, 1 warm-up + 3 measured runs per config).
- `PHASES.md`, `reports/INDEX.md`, `reports/PHASE_G_benchmarks.md` — Updated phase tracker and reports.

## 4. Pipeline Stages Covered
- **All algorithmic stages (Stages 5–10, 11–13):** Benchmarked purely in-memory on synthetic pre-scored data without network or H2 I/O.

## 5. Algorithms Implemented
No new DAA algorithms were added; Phase G harnesses all algorithms from Phases C, D, and F inside `BenchmarkService` with JVM warm-up, 3 timed iterations, sample standard deviation, and explicit timeout interception.

## 6. Tests
**Command:**
```powershell
.\springboot-dispatcher\mvnw.cmd -f .\springboot-dispatcher\pom.xml -o package
```

**Actual output:**
```text
[INFO] Results:
[INFO] 
[INFO] Tests run: 50, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  12.525 s
```

**Coverage:**
- `BenchmarkControllerIntegrationTest` (2 tests): verifies `POST /api/benchmark` returns `status="ok"`, 3 `runTimesMs`, mean/stdev, `maxQueueSize`, Knapsack `optimalityGap`, Ford-Fulkerson `maxFlow`, Huffman compression ratio, and `"timeout"` status on slow `SORTED_LIST` (80k descending, 1ms timeout) and `SLOT_COLORING` (35 nodes, 1ms timeout).
- Plus all 48 Phase A–F tests.

## 7. Results
**Environment:** `Windows-11-10.0.26300-SP0`, 16 CPU cores, `Java(TM) SE Runtime Environment (build 25+37-LTS-3491)` (`Java HotSpot(TM) 64-Bit Server VM`, `-Xms512m -Xmx2g`), **1 JVM warm-up + 3 measured runs** per configuration (`benchmark/results/results.csv`).

### Queue Scaling (`RANDOM` workload, ms: mean ± stdev)
| N | FIFO | SortedList | HeapPriorityQueue | CustomBinaryHeap |
|---:|---:|---:|---:|---:|
| 10,000 | 1.104 ± 0.522 | 4.945 ± 1.385 | 3.522 ± 1.179 | 2.822 ± 0.626 |
| 50,000 | 2.204 ± 0.598 | 56.889 ± 3.138 | 11.577 ± 0.446 | 12.130 ± 2.017 |
| 100,000 | 1.894 ± 0.070 | 212.221 ± 7.715 | 26.737 ± 1.651 | 27.001 ± 0.700 |
| 500,000 | 14.321 ± 3.536 | `timeout` (>4000 ms) | 291.421 ± 24.788 | 245.761 ± 4.302 |
| 1,000,000 | 36.256 ± 12.351 | `timeout` (>4000 ms) | 650.387 ± 0.995 | 644.969 ± 24.904 |

### Selected Paradigm Highlights (`benchmark/results/results.csv`)
| Experiment | Configuration | Measured Result |
|---|---|---|
| Workload Case Analysis (`N=50k`) | `SORTED_LIST` (`ASC` vs `RAND` vs `DESC`) | 2.084 ms vs 52.429 ms vs 84.887 ms |
| Batch Size Scaling (`N=50k, w=4`) | `b=1` vs `b=100` vs `b=500` vs `b=1000` | 436.978 ms vs 28.717 ms vs 19.376 ms vs 21.942 ms |
| Bulk D&C vs Heap (`N=500k`) | `MergeSort` vs `N Heap Inserts` vs `Floyd buildHeap` | 131.792 ms vs 278.624 ms vs 20.065 ms |
| Slot Coloring (`timeout=1000ms`) | `n=6..40` vs `n=55, 75` | `0.04..20.513 ms` vs `timeout` (Greedy: ~0.33 ms) |
| Knapsack DP vs Greedy (`T=2000ms`) | `n=500` | DP 8006.0 (0.843 ms) vs Greedy 7997.0 (0.120 ms), gap 9.0 |
| Network Flow (`n=2500, w=8`) | `Ford-Fulkerson` vs `Greedy` | MaxFlow 2500 (53.478 ms) vs GreedyFlow 2479 |
| Huffman Logs (`50,000` lines) | `HuffmanLogCompressor` | 4,902,229 B -> 3,066,786 B (`1.598x` total ratio, 56.868 ms) |

## 8. How to Run or Verify
```powershell
# 1. Build JAR and run all 50 tests
.\springboot-dispatcher\mvnw.cmd -f .\springboot-dispatcher\pom.xml -o package

# 2. Run the full 98-experiment benchmark matrix (starts/stops Spring Boot JAR automatically)
python benchmark/scripts/run_all.py
```

## 9. Connectors
Not modified in Phase G (benchmarks use synthetic pre-scored datasets only).

## 10. Deviations and Decisions
- **1,500-step CPU work in `PIPELINE_BATCH`:** Added a tiny deterministic per-item loop (~microseconds) inside worker tasks so batching (`b=1` vs `100..1000`) and worker concurrency reflect realistic CPU dispatch rather than zero-work thread spawn overhead; even so, `workers=1` (18.2 ms) outperformed `workers=8` (22.7 ms) at `N=50k, b=100` because `b=100` synchronizes every 100 items across threads.
- **Included `N=1,000,000`:** Hardware (16 cores, 2 GB heap) completed 1M queue benchmarks smoothly in under 0.7 s for `FIFO` and both binary heaps.

## 11. Known Issues and Limitations
- `benchmark/scripts/run_all.py` uses a 4,000 ms timeout for `QUEUE` and 1,000 ms for `SLOT_COLORING`; slow configurations (`SORTED_LIST` at 500k/1M and `SLOT_COLORING` at $n \ge 55$) intentionally terminate at the timeout boundary and record `"timeout"`.

## 12. Next Phase
**Phase H (Analysis & Presentation):** Create `benchmark/scripts/plot.py` generating all 8 required graphs strictly from `benchmark/results/results.csv`, write `docs/ANALYSIS.md` (theory vs measured per module and why they diverge, plus one short Unit VI paragraph), write `docs/FLOW.md` (13-stage diagram with algorithm per stage), and draft a 10-slide presentation outline.  
Please confirm approval to proceed to **Phase H**.
