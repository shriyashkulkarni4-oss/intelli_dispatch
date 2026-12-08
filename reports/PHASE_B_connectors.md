# Phase B Report — Connectors

**Date:** 2026-12-06  
**Phase:** B (Connectors)

---

## 1. Phase Summary
Implemented the `SourceConnector` interface, centralized `ConnectorProperties` + `ConnectorManager` lifecycle, constant-time `WebhookSignatureVerifier` (HMAC-SHA256 and secret tokens), and official API adapters for Telegram, GitHub, Gmail, WhatsApp Business, Instagram Business/Creator, and X (optional), with simulator/live mode configuration, webhook endpoints under `/webhooks/{platform}`, and README documentation.

## 2. Status
**Status:** Done — **100%** (of Phase B scope)

| Phase | Work | Stages | Status | Report |
|---|---|---|---|---|
| 1 | Notification model & Phase 1 React demo UI | 4 | Done | – |
| 2 | Python ML priority service specification (`python-priority-service/`) | 4 | Done (external) | – |
| A | Foundation: Spring Boot setup, Notification model, REST API, H2 persistence, `PriorityClient`, validation, dedup, simulator endpoint | 2, 3, 4 | Done | [PHASE_A_foundation.md](PHASE_A_foundation.md) |
| B | Connectors: `SourceConnector`, Telegram, GitHub, Gmail, WhatsApp, Instagram, X, simulator mode, webhook HMAC tests | 1, 2 | Done | [PHASE_B_connectors.md](PHASE_B_connectors.md) |
| C | Queue strategies: FIFO, SortedList, HeapPriorityQueue, CustomBinaryHeap + randomized equivalence tests | 5 | Not started | – |
| D | DAA paradigm modules: MergeSortBulk, InversionCounter, TopKSelector, EarliestDeadlineFirst, ConflictSlotBacktracking, KnapsackBatchSelector, FordFulkersonAssigner | 6–10 | Not started | – |
| E | Delivery & receiver: fixed thread pool, configurable batch size/workers, retries, SSE live dashboard, Telegram outbound | 11, 12 | Not started | – |
| F | Logs & metrics: Huffman log compression + throughput/wait/processing/queue-size metrics | 13 | Not started | – |
| G | Benchmarks: `/api/benchmark`, JVM warm-up, 3 runs (mean/stdev), `benchmark/scripts/run_all.py`, timeouts for slow algorithms | all | Not started | – |
| H | Analysis & presentation: `plot.py` graphs from `results.csv`, `docs/ANALYSIS.md`, `docs/FLOW.md`, 10-slide outline | all | Not started | – |

## 3. Files Created or Changed
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/SourceConnector.java` — Interface (`platform()`, `start()`, `stop()`, `isRunning()`).
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/ConnectorProperties.java` — `@ConfigurationProperties(prefix = "connector")` for all 6 platforms (`mode=simulator|live`, env-sourced credentials).
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/ConnectorManager.java` — Starts/stops enabled connectors and exposes safe status views without secrets.
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/WebhookSignatureVerifier.java` — Constant-time HMAC-SHA256 (`X-Hub-Signature-256`) and secret-token verification.
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/TelegramConnector.java` — Bot API `getUpdates` long-polling + `Update` mapper.
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/GitHubConnector.java` — Webhook payload mapper for `issues`, `pull_request`, `issue_comment`, and `pull_request_review_comment`.
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/GmailConnector.java` — OAuth 2.0 installed-app refresh (`gmail.readonly`) + `historyId` polling and message mapper.
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/WhatsAppConnector.java` — Meta WhatsApp Business Cloud API webhook mapper.
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/InstagramConnector.java` — Instagram Graph API Business/Creator `messaging` and `changes` webhook mapper.
- `springboot-dispatcher/src/main/java/com/intellidispatch/connector/XConnector.java` — Optional X API v2 mentions poller with `429` rate-limit exponential/header backoff.
- `springboot-dispatcher/src/main/java/com/intellidispatch/controller/WebhookController.java` — `GET`/`POST` endpoints under `/webhooks/{platform}` with challenge and HMAC checks.
- `springboot-dispatcher/src/main/java/com/intellidispatch/controller/ConnectorController.java` — `GET /api/connectors/status` endpoint.
- `springboot-dispatcher/src/main/java/com/intellidispatch/controller/NotificationController.java` — Added `/api/notifications/external` alias for external listeners.
- `springboot-dispatcher/src/main/resources/application.yml` — Added `connector.*` defaults (`mode: simulator`) and env var bindings.
- `springboot-dispatcher/src/main/resources/application-local.example.yml` — Safe template for local `application-local.yml`.
- `README.md` — Added Section 9 explaining Simulator Mode vs Live Mode, credentials, and Meta Business-only caveats.
- `springboot-dispatcher/src/test/java/com/intellidispatch/connector/WebhookSignatureVerifierTest.java` — Unit tests for HMAC-SHA256 and secret-token verification.
- `springboot-dispatcher/src/test/java/com/intellidispatch/connector/ConnectorMappingAndPollingTest.java` — `MockRestServiceServer` polling, backoff, and payload mapping tests across all 6 connectors.
- `springboot-dispatcher/src/test/java/com/intellidispatch/controller/WebhookControllerIntegrationTest.java` — MockMvc + H2 integration tests for webhook verification, signature rejection, ingestion, and dedup.
- `PHASES.md`, `reports/INDEX.md`, `reports/PHASE_B_connectors.md` — Updated phase tracker and reports.

## 4. Pipeline Stages Covered
- **Stage 1 (Sender -> Adapter):** Live official polling/webhook adapters plus `POST /api/simulate/{platform}` simulator mode.
- **Stage 2 (Connector -> Deduplication):** Platform payload mapping to `NotificationRequest` and O(1) average `(platform, externalId)` duplicate dropping during ingestion.

## 5. Algorithms Implemented
No new DAA syllabus unit algorithms were introduced in Phase B beyond Stage 2's O(1) average hash-set deduplication (documented in Phase A) and constant-time HMAC-SHA256 byte-array comparison (`MessageDigest.isEqual`, $O(L)$ for signature length $L=64$ hex chars) in `WebhookSignatureVerifier`. Queue and DAA paradigm modules start in Phases C and D.

## 6. Tests
**Command:**
```powershell
.\springboot-dispatcher\mvnw.cmd -f .\springboot-dispatcher\pom.xml -o test
```

**Actual output:**
```text
[INFO] Results:
[INFO] 
[INFO] Tests run: 23, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  45.215 s
```

**Coverage:**
- `WebhookSignatureVerifierTest` (2 tests): valid HMAC-SHA256 signature, tampered body, wrong secret, missing/bad prefix, plain secret match/mismatch.
- `ConnectorMappingAndPollingTest` (4 tests): Telegram `getUpdates` mock polling & mapping, Gmail OAuth2 refresh + `historyId` polling & read-only auth URL, X API v2 `429` rate-limit backoff, and GitHub/WhatsApp/Instagram payload mapping.
- `WebhookControllerIntegrationTest` (4 tests): Meta `GET` challenge pass/403, GitHub `POST` HMAC pass/dedup/401, WhatsApp/Instagram/Telegram `POST` signature verification & ingestion, `/api/connectors/status` check.
- Plus all 13 Phase A tests (`NotificationControllerIntegrationTest`, `DeduplicationServiceTest`, `NotificationNormalizerTest`, `PriorityClientTest`).

## 7. Results
None yet (benchmarks are in Phase G).

## 8. How to Run or Verify
```powershell
# 1. Run full test suite (Phase A + Phase B)
.\springboot-dispatcher\mvnw.cmd -f .\springboot-dispatcher\pom.xml -o test

# 2. Run dispatcher in simulator mode (no credentials required)
.\springboot-dispatcher\mvnw.cmd -f .\springboot-dispatcher\pom.xml spring-boot:run

# 3. Inspect connector status and trigger simulator events
curl http://localhost:8080/api/connectors/status
curl -X POST "http://localhost:8080/api/simulate/all?count=1"
```

## 9. Connectors
| Platform | Mode in Repo | What Was Tested | Credentials / Setup Missing for Live Mode |
|---|---|---|---|
| **Telegram** | `simulator` default (`live` supported) | `MockRestServiceServer` `getUpdates` polling, `POST /webhooks/telegram` secret check, mapper, simulator | `TELEGRAM_BOT_TOKEN` (env or `application-local.yml`) |
| **GitHub** | `simulator` default (`live` supported) | `POST /webhooks/github` HMAC-SHA256 pass/401/dedup, `issues`/`pull_request`/`ping` mapping, simulator | `GITHUB_WEBHOOK_SECRET` + public webhook URL |
| **Gmail** | `simulator` default (`live` supported) | `MockRestServiceServer` OAuth2 token refresh + `historyId` + metadata mapping, simulator | `GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`, `GMAIL_REFRESH_TOKEN` (test-user mode) |
| **WhatsApp** | `simulator` default (`live` supported) | `GET` challenge verification, `POST` HMAC-SHA256 pass/401, Business payload mapping, simulator | `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_APP_SECRET` (Business number only) |
| **Instagram** | `simulator` default (`live` supported) | `GET` challenge verification, `POST` HMAC-SHA256 pass/401, messaging/comments mapping, simulator | `IG_VERIFY_TOKEN`, `IG_APP_SECRET` (Business/Creator account only) |
| **X (Twitter)** | `simulator` (`enabled=false` default; optional) | `MockRestServiceServer` API v2 `429` rate-limit backoff + mention mapping, simulator | `X_BEARER_TOKEN`, `X_USER_ID`, `connector.x.enabled=true` |

## 10. Deviations and Decisions
- **Optional Android listener deferred:** Kept `/api/notifications/external` ready on `NotificationController`; the optional `android-listener/` sample app can be added last if desired.
- **Simulator-mode webhook tolerance:** When `mode=simulator` and no webhook secret is configured, unsigned local webhook tests are allowed unless an unverified signature header is sent; whenever `mode=live` or a secret is configured, `X-Hub-Signature-256` is strictly enforced.

## 11. Known Issues and Limitations
- Live external API calls (Telegram, Gmail, X) and live Meta/GitHub webhook deliveries were verified against `MockRestServiceServer` and `MockMvc` rather than live external platform credentials.
- X connector is disabled by default (`connector.x.enabled=false`) since X API v2 access may be paid or rate-limited.

## 12. Next Phase
**Phase C (Queue Strategies — Stage 5):** Implement pure-Java thread-safe queue strategies (`FIFOQueue`, `SortedListQueue`, `HeapPriorityQueue`, `CustomBinaryHeap` with hand-written `siftUp`/`siftDown` and $O(N)$ `buildHeap`), Javadoc complexity on every operation, earlier `createdAt` tie-breaking, unit tests, and a randomized equivalence test across heap implementations.  
Please confirm approval to proceed to **Phase C**.
