# IntelliDispatch — Multi-Platform Priority Notification Dispatcher

> **Course:** Design and Analysis of Algorithms (CS3212) — Units I–V  
> **Stack:** Java 17 + Spring Boot 3 (Maven, H2), Python ML Priority Service (`:5001`), React + TypeScript Frontend  
> **Progress:** Phases A–G Complete (50/50 tests passing, 98-config benchmark CSV generated) — see [PHASES.md](PHASES.md)

---

## 1. Overview

**IntelliDispatch** receives notifications from multiple platforms, scores them via a lightweight ML priority service (`:5001`, with a deterministic offline fallback), and schedules, optimizes, delivers, and logs them across a **13-stage pipeline** backed by pure-Java **DAA Units I–V** modules:

- **Unit I (Data Structures & Asymptotics):** O(1) average `(platform, externalId)` hash-set deduplication, `FIFO` (`ArrayDeque`), `SortedList` (`ArrayList` binary-search + shift), `HeapPriorityQueue` (`java.util.PriorityQueue`), and `CustomBinaryHeap` (`siftUp` / `siftDown` + $O(N)$ Floyd `buildHeap`).
- **Unit II (Divide & Conquer):** `MergeSortBulk` ($O(n \log n)$), `MergeSortInversionCounter` ($O(n \log n)$ FIFO reordering metric), and `QuickselectTopK` (3-way randomized Quickselect, expected $O(n)$).
- **Unit III (Dynamic Programming):** `KnapsackDpBatchSelector` (0/1 Knapsack $O(n \cdot T)$ vs greedy ratio baseline).
- **Unit IV (Greedy & Backtracking):** `EarliestDeadlineFirst` (with exchange-argument proof in [docs/EDF_PROOF.md](docs/EDF_PROOF.md)), `BacktrackingSlotAssigner` (conflict graph + channel rate limits + pruning + timeout vs greedy coloring), and `HuffmanLogCompressor` (greedy prefix-free log compression).
- **Unit V (Network Flow):** `FordFulkersonAssigner` (Edmonds-Karp BFS augmenting paths + min-cut/bottleneck identification).

---

## 2. Project Structure

```text
DAA_CP/
├── springboot-dispatcher/          # Java 17 + Spring Boot 3 backend (Maven Wrapper)
│   └── src/main/java/com/intellidispatch/
│       ├── queue/                  # Pure-Java Unit I queues & workload generator
│       ├── analysis/               # Pure-Java Units II-V algorithms (Stages 6-10)
│       ├── compression/            # Pure-Java Unit IV Huffman log compressor (Stage 13)
│       ├── connector/              # Official API adapters (Telegram, GitHub, Gmail, WhatsApp, Instagram, X)
│       ├── controller/             # REST, SSE (/api/stream), and /webhooks/{platform} endpoints
│       ├── delivery/               # Fixed worker pool, retries, SSE & Telegram outbound (Stages 11-12)
│       ├── metrics/                # Throughput, wait/processing times, log compression service
│       ├── model/ & repository/    # H2 JPA Notification & ProcessingLogEntry entities
│       ├── scheduler/              # QueueService wrapping pure-Java queues
│       └── service/                # Ingestion, dedup, normalizer, PriorityClient, BenchmarkService
├── benchmark/
│   ├── scripts/run_all.py          # Automated N=10k..1M benchmark runner
│   └── results/results.csv         # Measured benchmark results (98 configurations)
├── docs/
│   └── EDF_PROOF.md                # Exchange-argument correctness proof for EDF
├── reports/                        # Standalone phase reports (PHASE_A..G) + INDEX.md
├── src/                            # Phase 1 React 19 + TypeScript + Vite demo UI (Sand & Espresso)
├── PHASES.md                       # Phase tracking table
└── PROPOSAL.md                     # Approved v2 project proposal
```

> **Architecture rule:** `queue`, `analysis`, and `compression` are **pure Java** (zero Spring, DB, or HTTP dependencies) so benchmarks isolate algorithmic cost from I/O.

---

## 3. Running the Spring Boot Dispatcher

### Prerequisites
- Java 17+ (tested on JDK 25 compiling with `--release 17`)
- Maven Wrapper included (`springboot-dispatcher/mvnw` / `mvnw.cmd`)
- Python 3.10+ (for `benchmark/scripts/run_all.py` and optional ML service on `:5001`)

### Run Tests (50 Unit & Integration Tests)

```bash
cd springboot-dispatcher
./mvnw -o test      # Windows: .\mvnw.cmd -o test
```

*(Omit `-o` on the very first run to download Maven dependencies.)*

### Running in Simulator Mode (Default — No Credentials Required)

All connectors default to `connector.<platform>.mode=simulator`. Start the dispatcher and open the live SSE receiver dashboard at **`http://localhost:8080/`**:

```bash
cd springboot-dispatcher
./mvnw spring-boot:run   # Windows: .\mvnw.cmd spring-boot:run
```

Exercise the full pipeline via REST:

```bash
# 1. Generate realistic simulated events across all 6 platforms (Stages 1-4)
curl -X POST "http://localhost:8080/api/simulate/all?count=2"

# 2. Enqueue prioritized items & dispatch through the worker pool (Stages 5, 11, 12)
curl -X POST "http://localhost:8080/api/delivery/dispatch?autoEnqueue=true&all=true"

# 3. Inspect queue status, metrics, and Huffman log compression (Stage 13)
curl http://localhost:8080/api/queue/status
curl http://localhost:8080/api/metrics
curl -X POST http://localhost:8080/api/logs/compress
```

### Running in Live Mode (Official APIs Only)

Supply credentials **only** via environment variables or a gitignored `springboot-dispatcher/src/main/resources/application-local.yml` (copied from [application-local.example.yml](springboot-dispatcher/src/main/resources/application-local.example.yml)). Never commit secrets or log tokens/message bodies.

| Platform | Config Mode Env Var | Required Credentials | Notes & Limitations |
|---|---|---|---|
| **Telegram** | `CONNECTOR_TELEGRAM_MODE=live` | `TELEGRAM_BOT_TOKEN` (optional `TELEGRAM_WEBHOOK_SECRET`, `TELEGRAM_CHAT_ID`) | Defaults to Bot API `getUpdates` long polling; also accepts `POST /webhooks/telegram` and supports outbound `sendMessage` when `TELEGRAM_OUTBOUND_ENABLED=true`. |
| **GitHub** | `CONNECTOR_GITHUB_MODE=live` | `GITHUB_WEBHOOK_SECRET` | `POST /webhooks/github` verifies `X-Hub-Signature-256` for issues, PRs, and comments. |
| **Gmail** | `CONNECTOR_GMAIL_MODE=live` | `GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`, `GMAIL_REFRESH_TOKEN` | OAuth 2.0 installed-app flow in **test-user mode**, read-only scope (`gmail.readonly`), polls by `historyId`. |
| **WhatsApp** | `CONNECTOR_WHATSAPP_MODE=live` | `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_APP_SECRET` | **Business Cloud API webhook only** (`GET`/`POST /webhooks/whatsapp` with `X-Hub-Signature-256`). **Note:** This only receives messages sent to a registered WhatsApp Business number, **not personal chats**. |
| **Instagram** | `CONNECTOR_INSTAGRAM_MODE=live` | `IG_VERIFY_TOKEN`, `IG_APP_SECRET` | **Graph API / Messenger Platform webhook** (`GET`/`POST /webhooks/instagram` with `X-Hub-Signature-256`) for **Business/Creator accounts** (messages, comments, mentions). **Note:** Does **not** support personal DMs. |
| **X (Twitter)** | `CONNECTOR_X_MODE=live` (`connector.x.enabled=true`) | `X_BEARER_TOKEN`, `X_USER_ID` | Optional API v2 mentions polling with automatic `429` rate-limit backoff (API access may be paid/limited). |

---

## 4. REST & SSE Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/notifications`, `/api/notifications/external` | Ingest, deduplicate, normalize, and prioritize one notification |
| `POST` | `/api/notifications/bulk` | Bulk ingestion with O(1) dedup and batch prioritization |
| `GET` | `/api/notifications/{id}`, `/api/notifications` | Inspect single or recent notifications |
| `POST` | `/api/simulate/{platform}` | Generate simulated events (`telegram`, `github`, `gmail`, `whatsapp`, `instagram`, `x`, `all`) |
| `GET` | `/api/connectors/status` | Safe connector mode/running status (no secrets) |
| `GET` | `/api/queue/status` | Active queue strategy, depth, peak size, status counts |
| `POST` | `/api/queue/enqueue`, `/api/queue/strategy/{strategy}` | Enqueue prioritized items or switch strategy (`FIFO`, `SORTED_LIST`, `HEAP_PRIORITY_QUEUE`, `CUSTOM_BINARY_HEAP`) |
| `POST` | `/api/delivery/dispatch`, `GET`/`POST` `/api/delivery/config` | Dispatch batches and configure workers/batchSize/retries/failureRate |
| `GET` | `/api/stream` | Server-Sent Events (SSE) stream of processed notifications (consumed by `/` dashboard) |
| `GET` | `/api/metrics`, `/api/logs`, `POST /api/logs/compress` | Performance metrics, delivery logs, and Huffman compression report |
| `POST` | `/api/benchmark` | Run pure-algorithm synthetic benchmarks (warm-up + 3 runs, mean/stdev, timeouts) |
| `GET`/`POST` | `/webhooks/{platform}` | Official webhook challenge verification and HMAC-SHA256 ingestion |

---

## 5. Benchmarks (Phase G)

Run the automated experimental suite across $N \in \{10\text{k}, 50\text{k}, 100\text{k}, 500\text{k}, 1\text{M}\}$:

```bash
python benchmark/scripts/run_all.py
```

Results are saved to [benchmark/results/results.csv](benchmark/results/results.csv) (98 configurations, 1 warm-up + 3 measured runs each, recording `"timeout"` cleanly when slow algorithms such as `SORTED_LIST` or `BACKTRACKING` exceed budget).

---

## 6. Phase 1 React Frontend (`src/`)

The React 19 + TypeScript + Vite UI (Sand & Espresso design system) lives in `src/` and runs independently via:

```bash
npm install
npm run dev
npm run build
```

Routes: `/` (Overview), `/notifications`, `/submit`, `/queue`, `/analytics`, `/benchmark`, `/settings`.
