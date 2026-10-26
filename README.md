# IntelliDispatch — Phase 1: Priority-Based Notification Processing System

> **DAA Academic Coursework Project**  
> **Status:** Phase 1 Complete (Professional Frontend & Basic Client Functionality)  
> **Evaluation Mode:** Local Frontend Demo (Deterministic Simulated Mocks)

---

## 1. Overview

**IntelliDispatch** is an enterprise-grade operations platform designed for managing, prioritizing, and monitoring notification dispatch workflows. Developed as a Design and Analysis of Algorithms (DAA) project, it focuses on evaluating priority-driven scheduling algorithms (FIFO vs. Sorted List vs. Binary Heap Priority Queue) under high-throughput workloads.

**Phase 1 Scope:** A complete, responsive, interactive client-side application built with strict adherence to the **Sand & Espresso** design system, shared dataset state management, deterministic simulated priority scoring, and transparent placeholders for future backend/benchmark engines.

---

## 2. Design System: Sand & Espresso

The interface uses a calibrated, technical palette avoiding saturated neons, arbitrary gradients, and visual clutter.

### Core Tokens (Light Theme)
- **Page Background:** `#F4EFE7`
- **Primary Surface:** `#FFFCF7`
- **Secondary Surface:** `#EEE6DB`
- **Sidebar:** `#352E29`
- **Primary Text:** `#352E29`
- **Secondary Text:** `#74695E`
- **Primary Accent:** `#98724F`
- **Accent Hover:** `#805D3E`
- **Soft Accent:** `#E9DDCD`
- **Borders:** `#E5DCD0`
- **Strong Border:** `#C7B59D`
- **Muted Neutral:** `#D8CEC1`

### Semantic Status Colors
- **Success / Processed:** Text `#47775C` | Background `#E7F0E8`
- **Pending / Queued:** Text `#946A2D` | Background `#F5EBDD`
- **Processing:** Text `#526C83` | Background `#E8EEF3`
- **Failed / Error:** Text `#A84D46` | Background `#F5E7E4`
- **Neutral / Inactive:** Text `#74695E` | Background `#EEE6DB`

### Dark Theme Extension
- **Main Background:** `#211D1A`
- **Sidebar:** `#181512`
- **Primary Surface:** `#2D2722`
- **Secondary Surface:** `#393129`
- **Primary Text:** `#F4EFE7`
- **Secondary Text:** `#C1B4A5`
- **Primary Accent:** `#C3A17D`
- **Borders:** `#4A4037`

---

## 3. Application Routes & Pages

| Route | Page | Description |
|---|---|---|
| `/` | **Overview** | KPI cards (Total, Pending, Processing, Processed, Failed, Avg Priority), volume over time chart, status donut, priority tier distribution, recent notifications table with detail modal, and queue health summary. |
| `/notifications` | **Notifications** | Full notification record manager with search (by ID, sender, message), multi-dimensional filtering (source, category, status, priority tier), sorting (date, score), pagination, and detail inspection. |
| `/submit` | **Submit Notification** | Ingestion form with validation, source/category selectors, urgency/importance sliders, deadline countdown, live deterministic score preview, and client state updates. |
| `/queue` | **Queue Monitor** | Dispatch buffer inspection, illustrative queue positioning, strategy selector (FIFO, Sorted List, Binary Heap) with theoretical complexity analyses and synthetic event feed. |
| `/analytics` | **Analytics** | Deep analytical breakdown (source-wise, category-wise, status, priority tiers, hourly curve), plus an honest Phase 2 roadmap section for engine metrics. |
| `/benchmark` | **Benchmark Lab** | Experimental testbed configuration (10k to 1M items, worker count, batch size) with honest empty states that explicitly avoid fabricating fake test numbers. |
| `/settings` | **Settings** | Light/dark theme toggle, table page size preference (5, 10, 20, 50), demo dataset reset dialog (restoring 25 baseline items), and architectural project information. |

---

## 4. Deterministic Simulated Priority Scoring

IntelliDispatch calculates a deterministic demo score clamped to the `[0, 100]` range:

$$\text{Score} = \text{Urgency Contribution (35%)} + \text{Base Importance Contribution (35%)} + \text{Deadline Proximity Contribution (30%)}$$

- **Urgency (1–5):** $\frac{\text{urgency}}{5} \times 35$ (up to 35 pts)
- **Base Importance (1–5):** $\frac{\text{baseImportance}}{5} \times 35$ (up to 35 pts)
- **Deadline Proximity:**
  - $\le 1\text{ hr}$: 30 pts
  - $\le 4\text{ hrs}$: 26 pts
  - $\le 12\text{ hrs}$: 20 pts
  - $\le 24\text{ hrs}$: 14 pts
  - $\le 48\text{ hrs}$: 8 pts
  - $> 48\text{ hrs}$: 4 pts

*Note: Clearly labelled as a demonstration formula, not an ML prediction or server inference.*

---

## 5. Technology Stack

- **Framework:** React 19 + TypeScript
- **Bundler / Tooling:** Vite 8
- **Routing:** React Router v7
- **Styling:** Tailwind CSS v3 with centralized CSS design tokens (`tokens.css`, `global.css`)
- **Icons:** Lucide React
- **Charts:** Recharts
- **Typography:** Inter with sans-serif fallbacks and tabular figures (`tabular-nums`)

---

## 6. Installation & Local Execution

### Prerequisites
- Node.js (v18+ recommended, tested with v22.15.1)
- npm (v9+)

### Steps

```bash
# 1. Install dependencies
npm install

# 2. Start local development server
npm run dev

# The application will be accessible at:
# http://127.0.0.1:3000/ or http://localhost:5173/

# 3. Build production bundle and run TypeScript type checks
npm run build
```

---

## 7. Phase 1 Explicit Scope Restrictions

In strict adherence to Phase 1 boundaries, the following components are **intentionally omitted**:
- No Java Spring Boot backend or REST API server.
- No database connection (PostgreSQL / MySQL / H2).
- No machine learning model training or inference service.
- No native binary heap or C++ priority dispatch threads.
- No real Kafka / RabbitMQ broker connections.
- No fake benchmark executions (Benchmark Lab controls are interactive for planning, with honest informational banners).
- No production auth or git repository commits/pushes.

---

## 8. Proposed Phase 2 Integration Boundary

When Phase 2 commences, the frontend connects seamlessly via:
1. Replacing `src/services/mockNotificationService.ts` with an HTTP/REST Axios or Fetch client.
2. Connecting `QueueMonitorPage` and activity feeds to WebSocket / SSE streams emitted by the Spring Boot dispatch daemon.
3. Hooking the `BenchmarkLabPage` configuration controls to a native benchmark test runner endpoint (`POST /api/v1/benchmarks/run`).
