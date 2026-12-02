# IntelliDispatch: A Multi-Platform, Priority-Based Notification Processing System

**Course:** Design and Analysis of Algorithms (CS3212)
**Document:** Revised proposal (v2)
**Stack:** Java 17 + Spring Boot 3 (dispatcher), Python + scikit-learn (priority model), H2/PostgreSQL

---

## Changes from v1 (original proposal)

| Area | v1 | v2 |
|---|---|---|
| DAA coverage | Queue, sorted list, binary heap, batching (data structures) | Adds divide and conquer, dynamic programming, greedy, backtracking and network flow (Units I to V) |
| Sources | Synthetic generator only | Synthetic generator plus real connectors (Telegram, GitHub, Gmail, WhatsApp Business, Instagram Business, X) with a simulator mode |
| Pipeline | 9 steps | 13 stages, each mapped to an algorithm |
| Analysis | Complexity table and benchmarks | Adds case analysis, correctness arguments, and paradigm-vs-baseline comparisons |
| Output | Status updates only | Adds receiver stage (live dashboard, optional Telegram) and Huffman-compressed logs |
| Scope exclusion | Kafka, Redis, cloud, advanced ML | Unchanged, and Unit VI (NP-completeness) is out of scope |

---

## 1. Executive Summary

Applications generate large volumes of notifications from messaging, email, development and social platforms. First-come-first-served processing ignores importance and degrades as load grows.

IntelliDispatch receives notifications from several platforms, predicts a priority score for each with a lightweight ML model, and then processes them with classical algorithms. The project studies how different algorithm design paradigms behave on the same scheduling problem and measures them empirically as the input size grows.

The project does not claim that one machine can process millions of notifications instantly. It compares algorithms under controlled workloads and relates measured behavior to theoretical complexity.

## 2. Problem Statement

Given a stream of N notifications, each with a predicted priority, a deadline, a user and a processing cost, decide:
1. In what order notifications are processed.
2. Which notifications are sent in each processing cycle, given a time budget.
3. How notifications are assigned to workers and channels with limited capacity.
4. How conflicts (the same user, channel rate limits) are avoided.

Research questions:
- How does a heap compare with FIFO and a sorted list under best, average and adversarial workloads?
- When does divide and conquer (merge sort, quickselect) beat repeated heap operations?
- How far does a greedy batch choice fall short of the optimal dynamic-programming answer, and at what cost?
- When does exact backtracking stop being practical compared with greedy assignment?
- How does max-flow assignment behave as worker capacity changes?
- How do batch size and worker count affect throughput?

## 3. Objectives

1. Receive notifications from real platforms through official APIs, with a simulator for every connector.
2. Predict a 0 to 100 priority with a Python ML service.
3. Implement FIFO, sorted-list, binary-heap and custom-heap queues.
4. Implement one algorithm module per paradigm (Section 6), each with a baseline.
5. Process in batches with a configurable worker pool and retries.
6. Deliver results to a receiver (dashboard, optional Telegram).
7. Measure throughput, execution time, queue wait, processing time and success rate.
8. Present theory (recurrences, complexity, correctness arguments) alongside measured results.

## 4. Scope

| Included | Excluded or future |
|---|---|
| Python priority model and API | Kafka / RabbitMQ |
| Spring Boot REST API, persistence | Redis, Kubernetes, cloud auto-scaling |
| FIFO, sorted list, heap, custom heap | Reinforcement learning |
| D&C, DP, greedy, backtracking, flow modules | NP-completeness (Unit VI) |
| Connectors with simulator mode | Reading personal WhatsApp/Instagram chats |
| Batch + worker processing, retries | Production-scale deployment |
| Benchmarks, graphs, analysis | Unofficial or scraping-based integrations |

## 5. End-to-End Flow (13 Stages)

| # | Stage | Action | Algorithm / paradigm | Unit |
|---|---|---|---|---|
| 1 | Sender | A person or service sends a message on a platform | – | – |
| 2 | Connector | Adapter receives by webhook or polling, maps to Notification, drops duplicates | Hash set, O(1) average | I |
| 3 | Ingestion API | Validate, normalize, persist as RECEIVED | – | – |
| 4 | ML priority | Python service returns score 0 to 100, status PRIORITIZED | Random Forest (supplies input, not graded as DAA) | – |
| 5 | Queue | Insert, status QUEUED | FIFO O(1); sorted list O(N) insert; binary heap O(log N); custom heap with O(N) build | I |
| 6 | Backlog analysis | Order bulk, measure disorder, extract urgent items | Merge sort; inversion counting O(n log n); randomized quickselect | II |
| 7 | Deadline ordering | Minimize missed deadlines | Earliest-deadline-first (greedy), exchange-argument proof | IV |
| 8 | Conflict-free slots | Avoid same-user and channel-limit conflicts | Backtracking with pruning vs greedy coloring | IV |
| 9 | Batch selection | Maximize priority within time budget | 0/1 knapsack DP O(n·T) vs greedy ratio | III |
| 10 | Worker assignment | Match batch to capacity-limited workers | Ford-Fulkerson max-flow / bipartite matching | V |
| 11 | Delivery | Thread pool, batches, retries; SENT or FAILED | – (engineering) | – |
| 12 | Receiver | Live SSE dashboard, optional Telegram message | – | – |
| 13 | Logs and metrics | Compress logs, record performance metrics | Huffman coding (greedy) | IV |

Status flow: RECEIVED, PRIORITIZED, QUEUED, PROCESSING, SENT or FAILED.

## 6. DAA Modules

Each module has: a precise problem statement, an algorithm with a recurrence or loop analysis, a correctness argument, a baseline, unit tests and benchmarks.

### 6.1 Queue strategies (Unit I)
| Operation | FIFO | Sorted list | Binary heap |
|---|---|---|---|
| Insert | O(1) | O(N) | O(log N) |
| Get next | O(1) | O(1) | O(log N) |
| Peek | O(1) | O(1) | O(1) |
| Build from N | O(N) | O(N log N) | O(N) |

Workloads: ascending, descending, random and clustered priorities to show best, average and worst cases. Built-in vs custom heap are compared.

### 6.2 Divide and conquer (Unit II)
- **Bulk ordering:** merge sort, T(n) = 2T(n/2) + O(n) = O(n log n) by the Master theorem, compared with n heap inserts and with O(N) build-heap.
- **Priority inversions:** merge-sort variant counting pairs where a lower-priority item arrived earlier than a higher-priority one, a measure of how much priority scheduling reorders FIFO.
- **Top-K urgent:** randomized quickselect, expected O(n), compared with a heap O(n log K).

### 6.3 Dynamic programming (Unit III)
Choose the batch maximizing total priority within time budget T, where each item has a priority (value) and processing time (cost). This is 0/1 knapsack, solved in O(n·T), compared with greedy by value/cost ratio (optimality gap and time).

### 6.4 Greedy (Unit IV)
- **Earliest-deadline-first** scheduling with an exchange-argument proof.
- **Huffman coding** of stored logs, reporting the compression ratio.

### 6.5 Backtracking (Unit IV)
Assign notifications to time slots so that the same user or channel has no conflict and rate limits hold. Conflicts form a graph and assignment is graph coloring, solved by backtracking with pruning and compared with greedy coloring. A timeout marks sizes where exact search becomes impractical.

### 6.6 Network flow (Unit V)
Build a flow network source, notifications, workers/channels (capacity), sink. Ford-Fulkerson with BFS augmenting paths computes the maximum assignment and identifies the min-cut bottleneck, which links to the max-flow min-cut theorem.

## 7. Connectors

Each connector implements `SourceConnector`, reads credentials from environment variables, and has a simulator mode.

| Platform | Official mechanism | Notes |
|---|---|---|
| Telegram | Bot API (long polling or webhook) | Easiest to set up; also used for outbound delivery |
| GitHub | Webhooks, HMAC signature check | Issues, PRs, mentions |
| Gmail | Gmail API, OAuth 2.0 | Read-only, test-user mode |
| WhatsApp | Business Cloud API webhook | Business numbers only, not personal chats |
| Instagram | Graph API / Messenger Platform webhook | Business/Creator accounts only |
| X | API v2 (mentions polling) | Optional; access may be paid or limited |
| Android (optional) | NotificationListenerService app | Only route to personal-app notifications |

Constraints: official APIs only; no scraping or unofficial libraries; own accounts and test data only; secrets never committed or logged.

## 8. ML Priority Service

Features: source, sender type, category, urgency (1 to 5), base importance (1 to 5), deadline hours. Model: Random Forest regressor (score 0 to 100) trained on synthetic labelled data.
Current status: implemented; MAE 3.5, R² 0.91 on a 20% hold-out. The model supplies realistic priorities and is not the subject of evaluation.

## 9. REST API

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/notifications | Submit one notification |
| POST | /api/notifications/bulk | Submit many |
| GET | /api/notifications/{id} | Status |
| GET | /api/queue/status | Queue statistics |
| GET | /api/metrics | Performance metrics |
| POST | /api/benchmark | Run a benchmark scenario |
| POST | /api/simulate/{platform} | Generate simulated platform events |
| GET | /api/stream | Live dashboard (SSE) |
| POST/GET | /webhooks/{platform} | Platform webhooks |

## 10. Experimental Evaluation

Benchmarks use synthetic, pre-scored notifications so that they are reproducible and measure algorithms rather than network or database time. Each configuration has a JVM warm-up and three runs (mean and standard deviation). Slow algorithms use a timeout recorded as a result.

| Experiment | N |
|---|---|
| E1 | 10,000 |
| E2 | 50,000 |
| E3 | 100,000 |
| E4 | 500,000 |
| E5 | 1,000,000 (if hardware permits) |

Recorded: total time, throughput, average queue wait, average processing time, maximum queue size, success vs failure, and (optional) CPU and memory.

Comparisons: FIFO vs heap vs sorted list; built-in vs custom heap; merge sort vs repeated insert vs build-heap; quickselect vs heap top-K; DP vs greedy knapsack (gap and time); backtracking vs greedy coloring; batch sizes 1/100/500/1000; 1/2/4/8 workers.

Graphs (generated from results only): N vs total time, N vs throughput, strategy vs average processing time, batch size vs throughput, workers vs throughput, N vs max queue size, DP-vs-greedy gap, backtracking-vs-greedy time.

## 11. Reliability

Configurable retry limit, attempt counting, FAILED status with reason, and isolation so one failure does not stop others.

## 12. Project Structure

```
notification-dispatcher/
├── springboot-dispatcher/
│   └── controller / service / connector / queue / scheduler /
│       analysis / delivery / compression / metrics / model / repository
├── python-priority-service/   (done)
├── benchmark/  datasets / scripts / results
├── reports/    one Markdown report per phase + INDEX.md
├── docs/       FLOW.md, ANALYSIS.md
└── README.md, PHASES.md, PROPOSAL.md
```

The DAA modules (queue, analysis, compression) are pure Java with no framework, database or network code.

## 13. Development Plan

| Phase | Work | Stages | Status |
|---|---|---|---|
| 1 | Notification model and synthetic dataset | 4 | Done |
| 2 | Train and expose Python priority service | 4 | Done |
| A | REST API, persistence, validation, dedup, simulator | 2, 3, 4 | Not started |
| B | Connectors (Telegram, GitHub, Gmail, WhatsApp, Instagram, X) | 1, 2 | Not started |
| C | Queue strategies | 5 | Not started |
| D | DAA paradigm modules | 6 to 10 | Not started |
| E | Delivery, workers, receiver | 11, 12 | Not started |
| F | Logs, Huffman compression, metrics | 13 | Not started |
| G | Benchmarks | all | Not started |
| H | Graphs, analysis, presentation | all | Not started |

A Markdown report is written after each phase.

## 14. Minimum Viable Version

Phases 1 and 2, A, C, D (at least merge sort/inversions, quickselect, knapsack DP, EDF), E, G and H, with the Telegram and GitHub connectors and simulators for the rest.

## 15. Expected Outcome

A working multi-platform dispatcher plus a comparative study showing, with theory and measurements, how a heap, divide and conquer, dynamic programming, greedy, backtracking and network flow each solve a different part of one scheduling problem, and where theoretical complexity and observed performance diverge.

## 16. One-Line Definition

*IntelliDispatch receives notifications from multiple platforms, predicts their priority with a machine-learning model, and processes them with queues, divide and conquer, dynamic programming, greedy, backtracking and network-flow algorithms, with every stage measured and compared against theory.*
