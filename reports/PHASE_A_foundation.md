# Phase A Report — Foundation

**Date:** 2026-12-03
**Phase:** A (Foundation)

---

## 1. Phase Summary
Built the Java 17 + Spring Boot 3 Maven backend in `springboot-dispatcher/` with H2 persistence, the `Notification` JPA entity and status lifecycle, bean validation, rule-based normalization, O(1) average `(platform, externalId)` deduplication, `PriorityClient` for `python-priority-service`, REST ingestion/query/health endpoints, and `/api/simulate/{platform}` sample payload generation.

## 2. Status
**Status:** Done — **100%** (of Phase A scope)

| Phase | Work | Stages | Status | Report |
|---|---|---|---|---|
| 1 | Notification model & Phase 1 React demo UI | 4 | Done | – |
| 2 | Python ML priority service specification (`python-priority-service/`) | 4 | Done (external) | – |
| A | Foundation: Spring Boot setup, Notification model, REST API, H2 persistence, `PriorityClient`, validation, dedup, simulator endpoint | 2, 3, 4 | Done | [PHASE_A_foundation.md](PHASE_A_foundation.md) |
| B | Connectors: `SourceConnector`, Telegram, GitHub, Gmail, WhatsApp, Instagram, X, simulator mode, webhook HMAC tests | 1, 2 | Not started | – |
| C | Queue strategies: FIFO, SortedList, HeapPriorityQueue, CustomBinaryHeap + randomized equivalence tests | 5 | Not started | – |
| D | DAA paradigm modules: MergeSortBulk, InversionCounter, TopKSelector, EarliestDeadlineFirst, ConflictSlotBacktracking, KnapsackBatchSelector, FordFulkersonAssigner | 6–10 | Not started | – |
| E | Delivery & receiver: fixed thread pool, configurable batch size/workers, retries, SSE live dashboard, Telegram outbound | 11, 12 | Not started | – |
| F | Logs & metrics: Huffman log compression + throughput/wait/processing/queue-size metrics | 13 | Not started | – |
| G | Benchmarks: `/api/benchmark`, JVM warm-up, 3 runs (mean/stdev), `benchmark/scripts/run_all.py`, timeouts for slow algorithms | all | Not started | – |
| H | Analysis & presentation: `plot.py` graphs from `results.csv`, `docs/ANALYSIS.md`, `docs/FLOW.md`, 10-slide outline | all | Not started | – |

## 3. Files Created or Changed
- `PHASES.md` — Created phase tracking table covering Phases 1–2 and A–H.
- `.gitignore` — Added secret patterns (`application-local.yml`, `.env`, `*.pem`, `credentials.json`), Java `target/`, H2 DB files, and Python cache ignores.
- `springboot-dispatcher/pom.xml` — Spring Boot 3.4.5 Maven project targeting Java 17 (`--release 17`), with Web, Data JPA, Validation, H2, and Test starters.
- `springboot-dispatcher/mvnw`, `springboot-dispatcher/mvnw.cmd`, `springboot-dispatcher/.mvn/wrapper/maven-wrapper.properties` — Apache Maven 3.9.9 wrapper so builds run without a global `mvn` install.
- `springboot-dispatcher/src/main/resources/application.yml` — H2 in-memory config, optional `application-local.yml` import, and `intellidispatch.priority-service` properties.
- `springboot-dispatcher/src/main/java/com/intellidispatch/IntelliDispatchApplication.java` — Spring Boot application entry point.
- `springboot-dispatcher/src/main/java/com/intellidispatch/model/NotificationStatus.java` — Lifecycle enum (`RECEIVED`, `PRIORITIZED`, `QUEUED`, `PROCESSING`, `SENT`, `FAILED`).
- `springboot-dispatcher/src/main/java/com/intellidispatch/model/Notification.java` — JPA entity with unique constraint `uk_platform_external_id` on `(platform, external_id)`.
- `springboot-dispatcher/src/main/java/com/intellidispatch/model/NotificationRequest.java` — Validated ingestion request DTO.
- `springboot-dispatcher/src/main/java/com/intellidispatch/model/BulkNotificationRequest.java` — Validated bulk request wrapper DTO.
- `springboot-dispatcher/src/main/java/com/intellidispatch/model/NotificationResponse.java` — API response record.
- `springboot-dispatcher/src/main/java/com/intellidispatch/model/BulkIngestionResponse.java` — Bulk/simulator summary response record.
- `springboot-dispatcher/src/main/java/com/intellidispatch/repository/NotificationRepository.java` — Spring Data JPA repository with `(platform, externalId)` lookup.
- `springboot-dispatcher/src/main/java/com/intellidispatch/service/DeduplicationService.java` — O(1) average hash-set + DB-backed duplicate filter.
- `springboot-dispatcher/src/main/java/com/intellidispatch/service/NotificationNormalizer.java` — Field normalization and rule-based urgency/deadline feature derivation.
- `springboot-dispatcher/src/main/java/com/intellidispatch/service/PriorityClient.java` — HTTP client for `:5001` (`/health`, `/predict`, `/predict/batch`) with deterministic fallback.
- `springboot-dispatcher/src/main/java/com/intellidispatch/service/NotificationIngestionService.java` — Coordinates dedup, `RECEIVED` persistence, prioritization, and `PRIORITIZED` persistence.
- `springboot-dispatcher/src/main/java/com/intellidispatch/service/SimulatorPayloadService.java` — Generates realistic sample payloads for `telegram`, `github`, `gmail`, `whatsapp`, `instagram`, `x`, and `all`.
- `springboot-dispatcher/src/main/java/com/intellidispatch/controller/NotificationController.java` — REST endpoints under `/api`.
- `springboot-dispatcher/src/main/java/com/intellidispatch/controller/GlobalExceptionHandler.java` — Structured 400 error mapping.
- `springboot-dispatcher/src/test/java/com/intellidispatch/service/DeduplicationServiceTest.java` — Unit tests for hash-set and repository deduplication.
- `springboot-dispatcher/src/test/java/com/intellidispatch/service/NotificationNormalizerTest.java` — Unit tests for normalization and keyword/deadline extraction.
- `springboot-dispatcher/src/test/java/com/intellidispatch/service/PriorityClientTest.java` — `MockRestServiceServer` tests for ML endpoints and fallback.
- `springboot-dispatcher/src/test/java/com/intellidispatch/controller/NotificationControllerIntegrationTest.java` — End-to-end MockMvc + H2 integration tests.
- `reports/PHASE_A_foundation.md`, `reports/INDEX.md` — Phase A report and report index.

## 4. Pipeline Stages Covered
- **Stage 2 (partial — deduplication & simulated payloads):** O(1) average duplicate filtering on `(platform, externalId)` and simulator payload generation. Real platform adapters arrive in Phase B.
- **Stage 3 (complete):** Ingestion API validation, normalization, feature derivation, and persistence with initial status `RECEIVED`.
- **Stage 4 (complete):** Calling ML priority service (`POST /predict`, `POST /predict/batch`, `GET /health`) with fallback scoring and updating status to `PRIORITIZED`.

## 5. Algorithms Implemented

### 5.1 Hash-Set Deduplication Filter
- **Name, paradigm, syllabus unit:** Hash-based Duplicate Detection (Data Structures / Hashing, **Unit I**).
- **Problem definition:**
  - *Input:* A stream of incoming `(platform, externalId)` pairs.
  - *Output:* Boolean decision (`true` if unseen, `false` if duplicate).
  - *Objective:* Reject duplicate external deliveries across webhooks/polling in constant expected time.
- **Complexity & analysis:**
  - *Time:* $O(1)$ average lookup and insertion via `ConcurrentHashMap.newKeySet()` (single hash probe + `equals`), $O(n)$ worst-case on hash collision; backed by an indexed DB check `existsByPlatformAndExternalId` on cold keys.
  - *Space:* $O(U)$ for $U$ unique `(platform, externalId)` keys retained in memory.
- **Baseline compared with:** Linear scan over prior records $O(N)$ per check (not benchmarked in Phase A; deferred to Phase G if needed).
- **Key code:** `springboot-dispatcher/src/main/java/com/intellidispatch/service/DeduplicationService.java` — `registerIfUnique`, `evict`, `clearCache`.

## 6. Tests
**Command:**
```powershell
.\springboot-dispatcher\mvnw.cmd -f .\springboot-dispatcher\pom.xml -o test
```
*(First run without `-o` downloads Maven 3.9.9 and dependencies from Maven Central.)*

**Actual output:**
```text
[INFO] Results:
[INFO]
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  12.896 s
```

**Coverage:**
- `DeduplicationServiceTest` (4 tests): same-platform duplicate rejection, cross-platform same `externalId` allowance, null/blank `externalId` bypass, repository check after cache clear.
- `NotificationNormalizerTest` (2 tests): default field mapping, keyword urgency boost, minute/hour/phrase deadline extraction.
- `PriorityClientTest` (2 tests): `MockRestServiceServer` verification of `GET /health`, `POST /predict`, `POST /predict/batch`, and deterministic fallback on HTTP 500.
- `NotificationControllerIntegrationTest` (5 tests): single ingestion + H2 persistence + dedup, bulk ingestion with duplicate dropping, Bean Validation 400 + 404 responses, `/api/simulate/all` + invalid platform handling, repeated manual submissions without `externalId`.

## 7. Results
None yet (benchmarks are in Phase G).

## 8. How to Run or Verify
```powershell
# 1. Run all Phase A unit and integration tests
.\springboot-dispatcher\mvnw.cmd -f .\springboot-dispatcher\pom.xml test

# 2. Start the Spring Boot dispatcher (port 8080)
.\springboot-dispatcher\mvnw.cmd -f .\springboot-dispatcher\pom.xml spring-boot:run

# 3. Test simulator ingestion across all 6 platforms
curl -X POST "http://localhost:8080/api/simulate/all?count=1"

# 4. Submit a manual notification
curl -X POST http://localhost:8080/api/notifications -H "Content-Type: application/json" -d "{\"platform\":\"manual\",\"sender\":\"Prof. Rao\",\"message\":\"Urgent assignment due within 2 hours\"}"
```

## 9. Connectors
All six platforms are currently in **simulator payload generation mode** via `POST /api/simulate/{platform}` (`SimulatorPayloadService`); `SourceConnector` adapters and live/webhook endpoints will be implemented in Phase B.

| Platform | Current Mode | What Was Tested | Missing for Live Mode |
|---|---|---|---|
| Telegram | Simulator (`POST /api/simulate/telegram` & `all`) | Sample generation, normalization, H2 persistence, prioritization | `SourceConnector` adapter + `TELEGRAM_BOT_TOKEN` |
| GitHub | Simulator (`POST /api/simulate/github` & `all`) | Sample generation, normalization, H2 persistence, prioritization | Webhook endpoint + `GITHUB_WEBHOOK_SECRET` |
| Gmail | Simulator (`POST /api/simulate/gmail` & `all`) | Sample generation, normalization, H2 persistence, prioritization | OAuth 2.0 client credentials + `SourceConnector` |
| WhatsApp | Simulator (`POST /api/simulate/whatsapp` & `all`) | Sample generation, normalization, H2 persistence, prioritization | Business Cloud API webhook + `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_APP_SECRET` |
| Instagram | Simulator (`POST /api/simulate/instagram` & `all`) | Sample generation, normalization, H2 persistence, prioritization | Graph API webhook + `IG_VERIFY_TOKEN`, `IG_APP_SECRET` |
| X | Simulator (`POST /api/simulate/x` & `all`) | Sample generation, normalization, H2 persistence, prioritization | `SourceConnector` + `X_BEARER_TOKEN`, `X_USER_ID` |

## 10. Deviations and Decisions
- **Proposal vs prompt alignment:** `IntelliDispatch_DAA_Project_Document.docx` (v1) only covered Unit I structures and synthetic data, whereas `PROPOSAL.md` (v2) expands the scope to Units I–V, 13 stages, connectors, SSE receiver, and Huffman logs, matching the prompt.
- **Created `PHASES.md` and Maven Wrapper:** `PHASES.md` was missing from the workspace and `mvn` was not on `PATH`, so `PHASES.md` was initialized from `PROPOSAL.md` and `mvnw`/`mvnw.cmd` (Apache Maven 3.9.9) were added under `springboot-dispatcher/`.
- **Offline fallback in `PriorityClient`:** `python-priority-service/` is not present in `d:\DAA_CP`, so `PriorityClient` targets `http://localhost:5001` as specified and falls back to the deterministic 35%/35%/30% formula when `:5001` is unreachable.

## 11. Known Issues and Limitations
- `python-priority-service/` is not in this workspace, so live HTTP calls to Flask `:5001` were verified via `MockRestServiceServer` rather than a live Python process; exact `/predict/batch` JSON request/response wrapper keys (`{"notifications": [...]}` -> `{"predictions": [...]}` / `{"scores": [...]}`) should be verified once `python-priority-service/` is running.
- Existing React frontend in `src/` still uses `MockNotificationService` (`localStorage`); frontend-to-backend integration is deferred until the API/SSE stages are in place (Phase E).

## 12. Next Phase
**Phase B (Connectors):** Implement `SourceConnector`, live/simulator config (`connector.<name>.mode=simulator|live`), Telegram long-polling/webhook, GitHub & WhatsApp & Instagram HMAC-SHA256 webhook verification, Gmail OAuth2 history polling, X v2 mentions polling, and webhook signature tests.
Please confirm approval to proceed to **Phase B**.
