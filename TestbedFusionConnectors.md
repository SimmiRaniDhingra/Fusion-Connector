# Fusion IMS — Testbed Application Specification

> **Version:** 1.0 · **Last updated:** 2026-05-11  
> This document defines the specification for the **Fusion IMS Testbed** — an internal application that simulates a real tenant but is purpose-built for testing, debugging, and monitoring the IMS platform. It behaves exactly like a production tenant while providing an operator panel to observe errors, failures, latency, cache behaviour, and API state in real time.

---

## Table of Contents

1. [Purpose & Goals](#1-purpose--goals)
2. [Architecture Overview](#2-architecture-overview)
3. [Core Features](#3-core-features)
4. [Panel: Error & Failure Explorer](#4-panel-error--failure-explorer)
5. [Panel: Resolve Debugger](#5-panel-resolve-debugger)
6. [Panel: Connector Status Board](#6-panel-connector-status-board)
7. [Panel: Field Map Inspector](#7-panel-field-map-inspector)
8. [Panel: Circuit Breaker Monitor](#8-panel-circuit-breaker-monitor)
9. [Panel: Auth & Token Lab](#9-panel-auth--token-lab)
10. [Panel: Scenario Runner](#10-panel-scenario-runner)
11. [Panel: Audit & Latency Dashboard](#11-panel-audit--latency-dashboard)
12. [Technical Specification](#12-technical-specification)
13. [Scenario Library](#13-scenario-library)
14. [Mock CRM Data Layer](#14-mock-crm-data-layer)
15. [Test Data Seed Plan](#15-test-data-seed-plan)
16. [CI / Smoke Test Integration](#16-ci--smoke-test-integration)
17. [Future Panels (Roadmap)](#17-future-panels-roadmap)

---

## 1. Purpose & Goals

### 1.1 Why a Testbed?

The IMS platform is asynchronous, multi-tenant, and depends on three external systems (Postgres, Redis, Merge.dev). Integration tests can confirm happy-path behaviour, but many failure modes only appear under realistic load with real state transitions:

- What happens when a Merge API call takes 9.8 seconds (approaching timeout)?
- What does the circuit breaker OPEN state look like from the tenant's perspective?
- What does partial resolution look like when 3 of 10 fields fail?
- Which fields in a complex manifest produce `resolutionError` and why?

The testbed provides a **live, operator-observable tenant** that can be driven into any of these states on demand.

### 1.2 Goals

| Goal | Description |
|---|---|
| **Observable** | Every IMS API call made by the testbed is shown in a live panel with status, latency, and response body |
| **Scriptable** | Scenarios can be triggered with one click — no curl commands needed |
| **Failure-first** | Failure scenarios are first-class citizens, not afterthoughts |
| **Safe** | The testbed tenant is isolated. Its data cannot affect production tenants |
| **Portable** | Runs locally with Docker Compose; deployable to staging |
| **Realistic** | Uses real IMS API flows (not mock overrides) so testbed results are meaningful |

### 1.3 Non-Goals

- Not a load testing tool (use k6 / Locust for that)
- Not a replacement for integration tests (those run in CI)
- Not a public-facing demo environment (internal tool only)

---

## 2. Architecture Overview

```
┌──────────────────────────────────────────────────────────────────────┐
│                     TESTBED APPLICATION                              │
│                     (Next.js 15 + TypeScript)                        │
│                                                                      │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  OPERATOR PANEL  (React, real-time via SSE / WebSocket)        │  │
│  │                                                                │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐ │  │
│  │  │ Error &      │  │ Resolve      │  │ Connector Status     │ │  │
│  │  │ Failure Log  │  │ Debugger     │  │ Board                │ │  │
│  │  └──────────────┘  └──────────────┘  └──────────────────────┘ │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐ │  │
│  │  │ Field Map    │  │ Circuit      │  │ Auth & Token Lab     │ │  │
│  │  │ Inspector    │  │ Breaker Mon. │  │                      │ │  │
│  │  └──────────────┘  └──────────────┘  └──────────────────────┘ │  │
│  │  ┌──────────────┐  ┌──────────────────────────────────────────┐ │  │
│  │  │ Scenario     │  │ Audit & Latency Dashboard               │ │  │
│  │  │ Runner       │  │                                         │ │  │
│  │  └──────────────┘  └──────────────────────────────────────────┘ │  │
│  └────────────────────────────────────────────────────────────────┘  │
│                              │                                       │
│  ┌────────────────────────────▼──────────────────────────────────┐   │
│  │  TESTBED BACKEND  (Node.js, @fusion/ims-sdk or raw HTTP)      │   │
│  │                                                               │   │
│  │  • Holds testbed tenant credentials                          │   │
│  │  • Manages scenario state machine                            │   │
│  │  • Intercepts all IMS responses for display                  │   │
│  │  • Streams events to operator panel via SSE                  │   │
│  │  • Maintains mock CRM data store (in-memory + SQLite)        │   │
│  └───────────────────────────────────────────────────────────────┘   │
└────────────────────────────────────┬─────────────────────────────────┘
                                     │  HTTPS
                                     ▼
                        ┌────────────────────────┐
                        │  FUSION IMS API        │
                        │  (real instance)       │
                        └────────────────────────┘
                                     │
                        ┌────────────▼───────────┐
                        │  Merge.dev API         │
                        │  (or Merge sandbox)    │
                        └────────────────────────┘
```

### 2.1 Testbed as a Tenant

The testbed provisions itself as a real tenant on first startup:

```
POST /api/v1/tenants
  → stores tenantId + apiKey in local SQLite
  → never re-provisions if already seeded

Creates standard test orgs:
  • "Happy Path Corp"         — all connectors working, full data
  • "Partial Failure Inc"     — some fields missing in CRM
  • "CRM Down LLC"            — Merge API returns errors
  • "No Connection Ltd"       — connector in PENDING_AUTH
  • "Rate Limited Org"        — exercises retry logic
```

---

## 3. Core Features

### 3.1 Request Interceptor

Every HTTP call the testbed makes to the IMS API is captured and stored:
```typescript
interface CapturedRequest {
  id: string
  timestamp: string
  method: string
  url: string
  requestBody: unknown
  responseStatus: number
  responseBody: unknown
  latencyMs: number
  scenarioId?: string
  panelSource: string  // which panel triggered this
  tags: string[]       // e.g., ["resolve", "cache-miss", "partial-failure"]
}
```

All captured requests are:
1. Displayed in the **Error & Failure Log** panel in real time
2. Saved to testbed SQLite for replay / comparison
3. Streamed to the operator browser via Server-Sent Events (SSE)

### 3.2 State Snapshot

The testbed can take a "state snapshot" — a point-in-time capture of:
- All test org connector statuses
- Current field map versions
- Redis cache state (key count, TTL distribution)
- Last N resolve audit records
- Circuit breaker state

Snapshots can be compared to detect regressions between deployments.

---

## 4. Panel: Error & Failure Explorer

The most important panel. Shows every error IMS returns, with full context.

### 4.1 UI Layout

```
┌─────────────────────────────────────────────────────────────────────┐
│  ERROR & FAILURE EXPLORER                          [Filter ▼] [Clear]│
│                                                                     │
│  ● LIVE    12 events in last 60s    3 errors    9 warnings          │
│                                                                     │
│  ┌──────────┬──────────────────────────────┬───────┬───────────────┐ │
│  │ Time     │ Error                        │ Code  │ Request       │ │
│  ├──────────┼──────────────────────────────┼───────┼───────────────┤ │
│  │ 10:02:47 │ Org 'org_xxx' not found      │ 404   │ POST /resolve │ │
│  │ 10:02:31 │ Required field 'amount' null │ —     │ POST /resolve │ │
│  │ 10:01:58 │ Circuit breaker OPEN         │ 502   │ POST /resolve │ │
│  │ 10:01:22 │ Missing recordId: Contact    │ —     │ POST /resolve │ │
│  └──────────┴──────────────────────────────┴───────┴───────────────┘ │
│                                                                     │
│  Selected event detail:                                             │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │  POST /api/v1/manifests/resolve                             │   │
│  │  Status: 200 (partial failure)  Latency: 234ms             │   │
│  │                                                             │   │
│  │  stats.fieldsFailed: 2                                      │   │
│  │  fields[2].resolutionError: "Required field 'amount'        │   │
│  │    was null in CRM response"                                │   │
│  │  fields[2].resolvedValue: null                              │   │
│  │                                                             │   │
│  │  [Copy as curl]  [Replay]  [View full response]             │   │
│  └─────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
```

### 4.2 Error Categories

| Category | What it shows |
|---|---|
| **HTTP errors** | 4xx / 5xx from any IMS endpoint |
| **Partial resolve failures** | `resolvedValue: null` fields even when HTTP 200 |
| **Required field failures** | Fields with `required: true` that resolved to null |
| **Circuit breaker events** | OPEN, HALF_OPEN, CLOSED state transitions |
| **Auth failures** | 401/403 with reason |
| **Validation errors** | Manifest schema rejections with path + message |
| **Upstream errors** | 502 with Merge API error details |

### 4.3 Filters

- By error code (`404`, `502`, etc.)
- By category (partial-resolve, auth, upstream, validation)
- By org (dropdown of all testbed orgs)
- By time range (last 5m / 15m / 1h / custom)
- By scenario (only show errors from Scenario X)

### 4.4 Actions per Event

- **Copy as curl** — generates the exact curl command that reproduced this error
- **Replay** — re-fires the request and shows the new result alongside the original
- **Mark resolved** — annotates the event (useful during bug bash sessions)
- **Create test case** — exports the request/response pair as a new Vitest test skeleton

---

## 5. Panel: Resolve Debugger

A step-through debugger for the resolve pipeline. Given a manifest + context, shows exactly what happened to each field.

### 5.1 UI Layout

```
┌─────────────────────────────────────────────────────────────────────┐
│  RESOLVE DEBUGGER                                    [New Resolve ▼] │
│                                                                     │
│  Manifest:  [contract_nda_v3.json ▼]    Org: [Happy Path Corp ▼]   │
│  Contact ID: [sf_003xx000001AbCd    ]   Account ID: [sf_001xx... ]  │
│                                                                     │
│  [▶ Resolve]   [▶ Resolve × 5 (cache test)]                        │
│                                                                     │
│  ──── Field Resolution Breakdown ─────────────────────────────────  │
│                                                                     │
│  fld_001  contact.first_name    ✓ "Jane"          2ms  [cache HIT]  │
│  fld_002  contact.last_name     ✓ "Smith"         0ms  [cache HIT]  │
│  fld_003  contact.email         ✓ "jane@acme.io"  0ms  [cache HIT]  │
│  fld_004  opportunity.amount    ✓ "125000"       18ms  [cache MISS] │
│  fld_005  opportunity.close_date ✗ null           2ms  [required!]  │
│                                                                     │
│  Stats:  Total: 5  Resolved: 4  Failed: 1  Cache hits: 3  42ms     │
│                                                                     │
│  ──── Raw CRM Objects Fetched ──────────────────────────────────── │
│  Contact  sf_003xxx  →  { first_name: "Jane", last_name: "Smith"…} │
│  Opportunity sf_006xx →  { name: "Deal", close_date: null, …}      │
│                                                                     │
│  [Export ResolvedManifest JSON]  [View Audit Record rsv_xxx]        │
└─────────────────────────────────────────────────────────────────────┘
```

### 5.2 Field-Level Details

Clicking any field row expands to show:
- `mergeFieldPath` used
- Raw CRM object value at that path
- Whether cache was used and cache key
- `resolutionMode`
- If failed: exact `resolutionError` string

### 5.3 Cache Test Mode

"Resolve × 5" runs the same resolve call 5 times and shows:
- Call 1: cache cold (MISS for all objects)
- Calls 2–5: cache warm (HIT for all objects)
- Latency comparison: call 1 vs. calls 2–5
- Expected: call 1 ~300ms, calls 2–5 ~5ms

---

## 6. Panel: Connector Status Board

Live view of all connector statuses across all test orgs.

### 6.1 UI Layout

```
┌─────────────────────────────────────────────────────────────────────┐
│  CONNECTOR STATUS BOARD                          [Refresh] [Sync All]│
│                                                                     │
│  Org                  CRM             Status      Last Sync        │
│  ─────────────────────────────────────────────────────────────────  │
│  Happy Path Corp      Salesforce      ● ACTIVE     2m ago          │
│  Happy Path Corp      HubSpot         ● ACTIVE     45m ago         │
│  Partial Failure Inc  Pipedrive       ● ACTIVE     never           │
│  CRM Down LLC         Zoho CRM        ✗ ERROR      failed 3m ago   │
│  No Connection Ltd    Salesforce      ⏳ PENDING   —               │
│  Rate Limited Org     Salesforce      ● SYNCING    started 10s ago │
│                                                                     │
│  Selected: CRM Down LLC / Zoho CRM                                 │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │  Status: ERROR                                              │   │
│  │  lastSyncError: "Upstream timeout: Merge API did not        │   │
│  │    respond within 10000ms"                                  │   │
│  │  lastSyncAt: 2026-05-11T09:47:12Z                          │   │
│  │                                                             │   │
│  │  [Trigger Sync]  [Disconnect]  [Re-enable]                  │   │
│  └─────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
```

### 6.2 Status Transition Controls

For each connector, the panel can:
- **Trigger Sync** → `POST /orgs/:id/connectors/:id/sync`
- **Simulate Timeout** → triggers a scenario that makes the next Merge call time out
- **Force Error** → injects a failed sync_jobs record to test error state
- **Disconnect / Re-enable** → full lifecycle test including UNIQUE constraint reactivation

---

## 7. Panel: Field Map Inspector

Browse and edit field maps with full version history visible.

### 7.1 UI Layout

```
┌─────────────────────────────────────────────────────────────────────┐
│  FIELD MAP INSPECTOR                                                │
│                                                                     │
│  Org: [Happy Path Corp ▼]   Connector: [Salesforce ▼]              │
│                                                                     │
│  Current: fm_xxx_v4   [v1] [v2] [v3] [▶v4]                        │
│                                                                     │
│  Version 4 — saved by "admin" — "Added opportunity fields"         │
│                                                                     │
│  Entries (12):                                                      │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │ # │ Field Key              │ Label          │ Req │ Visible  │  │
│  │ 1 │ contact.first_name     │ First Name     │ No  │ ✓       │  │
│  │ 2 │ contact.last_name      │ Last Name      │ No  │ ✓       │  │
│  │ 3 │ contact.email          │ Email          │ No  │ ✓       │  │
│  │ 4 │ opportunity.amount     │ Deal Value     │ No  │ ✓       │  │
│  │ 5 │ opportunity.close_date │ Close Date     │ Yes │ ✓       │  │
│  └──────────────────────────────────────────────────────────────┘  │
│                                                                     │
│  Diff v3 → v4:  +2 entries (opportunity.amount, opportunity.stage) │
│                                                                     │
│  [Export JSON]  [Rollback to v3]  [Add Entry]  [Validate All]      │
└─────────────────────────────────────────────────────────────────────┘
```

### 7.2 Validate All Entries

"Validate All" button runs `POST /manifests/validate` with a synthetic manifest containing all field map entries. Shows which entries would fail AJV validation.

### 7.3 Version Diff View

Side-by-side diff of any two versions, highlighting:
- Added entries (green)
- Removed entries (red)
- Modified entries (yellow — shows before/after for each changed field)

---

## 8. Panel: Circuit Breaker Monitor

Real-time view of the `ims-merge-relay` circuit breaker state.

### 8.1 UI Layout

```
┌─────────────────────────────────────────────────────────────────────┐
│  CIRCUIT BREAKER MONITOR                                            │
│                                                                     │
│  ● CLOSED    Failures: 1/5    Last reset: 4m ago                   │
│                                                                     │
│  State machine:                                                     │
│  ┌───────────────────────────────────────────────────────────────┐  │
│  │                                                               │  │
│  │  [CLOSED] ─── 5 failures ──→ [OPEN] ─── 30s ──→ [HALF_OPEN]  │  │
│  │     ↑                           ↑                    │        │  │
│  │     │                           └──── failure ───────┘        │  │
│  │     └───────────── 2 successes ──────────────────────┘        │  │
│  │                                                               │  │
│  │  Current state: ● CLOSED   failureCount: 1                   │  │
│  │  failureThreshold: 5   successThreshold: 2   timeout: 30s    │  │
│  └───────────────────────────────────────────────────────────────┘  │
│                                                                     │
│  Failure injection:                                                 │
│  [Inject 1 failure]  [Inject 5 failures (trip breaker)]            │
│  [Simulate 30s timeout → HALF_OPEN]  [Reset to CLOSED]             │
│                                                                     │
│  Recent events:                                                     │
│  10:03:12  CLOSED → failure #1 (timeout after 9843ms)              │
│  10:02:47  CLOSED  (reset after successful probe)                  │
│  10:02:44  HALF_OPEN → CLOSED (2 successes)                        │
│  10:01:58  OPEN (5 failures in 28s)                                │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.2 Failure Injection

The testbed can trigger controlled failures by routing resolves to a **fault injector** that returns:
- `502` responses (simulates Merge API being down)
- Slow responses (8–11 seconds, approaching the 10s timeout)
- Malformed JSON responses (tests error handling)

The operator can watch the circuit breaker trip, open, probe, and recover in real time.

---

## 9. Panel: Auth & Token Lab

Test the full authentication surface without needing real curl commands.

### 9.1 UI Layout

```
┌─────────────────────────────────────────────────────────────────────┐
│  AUTH & TOKEN LAB                                                   │
│                                                                     │
│  ── Issue User Session Token ──────────────────────────────────── │
│  Org:           [Happy Path Corp ▼]                                 │
│  External User: [user-alice-001        ]                            │
│  External Role: [manager              ]                             │
│  [Issue Token]                                                      │
│                                                                     │
│  Result:  eyJhbGciOiJIUzI1NiJ9.eyJ0ZW5hbnRJZCI6...               │
│  Decoded: { tenantId: "tenant_xxx", orgId: "org_xxx",              │
│             imsRole: "ORG_ADMIN", expiresAt: "..." }               │
│  Expires: 2026-05-11T11:05:22Z (in 58 minutes)                     │
│                                                                     │
│  ── Test Role Access ─────────────────────────────────────────────  │
│  Token: [paste or select above ▼]                                   │
│  Endpoint: [GET /orgs/:id/connectors ▼]                             │
│  [Test Access]  → ✓ 200 OK / ✗ 403 Forbidden                       │
│                                                                     │
│  ── Test Invalid Credentials ─────────────────────────────────────  │
│  [Test expired token]  [Test wrong tenant]  [Test forged signature] │
│  Expected: all → 401                                                │
└─────────────────────────────────────────────────────────────────────┘
```

### 9.2 Role Matrix Test

"Test all roles" button issues tokens for ORG_USER, ORG_ADMIN, TENANT_ADMIN roles and tests each against all endpoints, producing a table showing which role can access what:

```
Endpoint                    │ ORG_USER │ ORG_ADMIN │ TENANT_ADMIN │
────────────────────────────┼──────────┼───────────┼──────────────┤
POST /manifests/resolve     │    ✓     │     ✓     │      ✓       │
GET /field-map              │    ✗     │     ✓     │      ✓       │
PUT /field-map              │    ✗     │     ✓     │      ✓       │
GET /resolve-audits         │    ✗     │     ✓     │      ✓       │
GET /tenants/:id/role-map   │    ✗     │     ✗     │      ✓       │
```

---

## 10. Panel: Scenario Runner

Pre-built test scenarios that exercise specific IMS behaviours. Each scenario is a named sequence of API calls that validates expected outcomes.

### 10.1 Built-In Scenarios

#### Scenario S01: Happy Path End-to-End
```
Steps:
1. Create org "ScenarioTest-{timestamp}"
2. Enable Salesforce (USER_LEVEL, Contact + Account)
3. GET field map → assert auto-provisioned (v1)
4. PUT field map with 3 custom entries → assert v2
5. Validate a 5-field manifest → assert valid: true
6. Resolve manifest (all USER_LINKED_ACCOUNT) → assert fieldsResolved: 5
7. GET resolve-audits → assert 1 record with correct stats
8. Cleanup: disconnect connector

Expected: all steps pass, latency < 2000ms end-to-end
```

#### Scenario S02: Partial Resolution
```
Steps:
1. Build manifest with 5 fields, 3 required
2. Provide recordIds for Contact only (not Account, Opportunity)
3. Resolve

Expected:
- HTTP 200
- fieldsResolved: 2 (the Contact fields)
- fieldsFailed: 3
- Required fields with resolutionError populated
- Non-required fields with resolvedValue: null, no resolutionError
```

#### Scenario S03: Field Map Versioning
```
Steps:
1. GET field map (auto-provision v1)
2. PUT with 5 entries → v2
3. PUT with 3 entries → v3
4. GET versions → assert 3 versions, newest first
5. Rollback to v1 → assert v4 created as copy of v1
6. GET field map → assert currentVersionId = v4
7. Verify v4 entries match v1 entries

Expected: immutable version trail, rollback creates copy not mutation
```

#### Scenario S04: Cache Behaviour
```
Steps:
1. Flush Redis keys for test connector (testbed can do this)
2. Resolve manifest (Contact + Account) → record latency_A, cacheHits_A
3. Resolve same manifest again → record latency_B, cacheHits_B
4. Assert: cacheHits_B > cacheHits_A
5. Assert: latency_B < latency_A (warm cache is faster)
6. Wait 301 seconds (TTL + 1)
7. Resolve again → record latency_C, cacheHits_C
8. Assert: cacheHits_C == 0 (cache expired)

Expected: cache miss → hit → expiry cycle works correctly
```

#### Scenario S05: Circuit Breaker Trip & Recovery
```
Steps:
1. Inject 5 Merge API failures via fault injector
2. Attempt resolve → assert 502 UPSTREAM_ERROR with retryAfterMs
3. Check circuit state = OPEN via GET /health (future: circuit status endpoint)
4. Wait 30 seconds
5. Inject 2 Merge API successes
6. Resolve → assert HTTP 200 (circuit HALF_OPEN → CLOSED)

Expected: circuit breaker lifecycle is transparent to caller;
          they receive clean error, not a cascade
```

#### Scenario S06: Role Boundary Enforcement
```
Steps:
1. Issue ORG_USER token
2. Attempt PUT /field-map with ORG_USER token → assert 403
3. Issue ORG_ADMIN token
4. Attempt PUT /field-map with ORG_ADMIN token → assert 200
5. Attempt GET /tenants/:id/role-map with ORG_ADMIN token → assert 403
6. Issue TENANT_ADMIN token
7. Attempt GET /tenants/:id/role-map with TENANT_ADMIN token → assert 200

Expected: role boundaries are hard, not advisory
```

#### Scenario S07: Connector Lifecycle
```
Steps:
1. Enable connector (ACTIVE)
2. Trigger sync → assert SYNCING
3. Attempt DELETE while SYNCING → assert 422 UNPROCESSABLE
4. Wait (or simulate sync completion → ACTIVE)
5. DELETE with ?force=false → assert preview response (no actual disconnect)
6. DELETE with ?force=true → assert DISCONNECTED
7. Attempt resolve against disconnected connector → graceful failure
8. Re-enable same crmSlug → assert ACTIVE (reactivation path)

Expected: every state transition works, sync lock enforced
```

#### Scenario S08: Manifest Validation Failures
```
Steps:
1. Submit manifest with manifestVersion: "2.0" → assert valid: false, error on manifestVersion
2. Submit manifest with imsFieldKey: "BADFORMAT" → assert valid: false
3. Submit manifest with objectType: "Invoice" → assert valid: false
4. Submit manifest with resolutionMode: "MAGIC" → assert valid: false
5. Submit manifest with connectors: [] → assert valid: false (minItems: 1)
6. Submit valid manifest → assert valid: true, errors: []

Expected: all schema violations caught, valid manifest accepted
```

#### Scenario S09: Token Expiry Handling
```
Steps:
1. Issue user session token
2. Use it immediately → 200
3. Manually expire it (testbed can call IMS to mark expired, or mock with past expiresAt)
4. Use expired token → assert 401
5. Re-issue token
6. Retry → 200

Expected: 401 on expiry; re-issue resolves it cleanly
```

#### Scenario S10: Field Map Import/Export Round-Trip
```
Steps:
1. PUT field map v1 with 8 entries, 2 groups
2. GET /field-map/export → save as export.json
3. Create a second test org
4. Enable same connector on second org
5. POST /field-map/import on second org with export.json
6. GET field map on second org → assert entries match original
7. Assert versionNumber: 1 on second org (fresh start, not continued numbering)

Expected: export/import preserves all entries and groups; portable across orgs
```

### 10.2 Scenario UI

```
┌─────────────────────────────────────────────────────────────────────┐
│  SCENARIO RUNNER                                                    │
│                                                                     │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │  S01  Happy Path End-to-End            [▶ Run]  [⚙ Config] │   │
│  │  S02  Partial Resolution               [▶ Run]              │   │
│  │  S03  Field Map Versioning             [▶ Run]              │   │
│  │  S04  Cache Behaviour                  [▶ Run]              │   │
│  │  S05  Circuit Breaker Trip & Recovery  [▶ Run]              │   │
│  │  S06  Role Boundary Enforcement        [▶ Run]              │   │
│  │  S07  Connector Lifecycle              [▶ Run]              │   │
│  │  S08  Manifest Validation Failures     [▶ Run]              │   │
│  │  S09  Token Expiry Handling            [▶ Run]              │   │
│  │  S10  Field Map Import/Export          [▶ Run]              │   │
│  └─────────────────────────────────────────────────────────────┘   │
│                                                                     │
│  [▶ Run All]  [▶ Run Failed Only]  [Export Report]                  │
│                                                                     │
│  Last run: 2026-05-11 09:55:00  10/10 passed  0 failed  41s        │
│                                                                     │
│  Progress: [████████████████████░░░░░░░░░░] S07 running (step 4/8) │
└─────────────────────────────────────────────────────────────────────┘
```

### 10.3 Scenario Results

Each scenario produces a structured result:
```typescript
interface ScenarioResult {
  scenarioId: string
  name: string
  passed: boolean
  steps: Array<{
    stepNumber: number
    description: string
    passed: boolean
    actualValue: unknown
    expectedValue: unknown
    latencyMs: number
    requestId?: string  // from IMS error body for support lookup
  }>
  totalDurationMs: number
  timestamp: string
}
```

---

## 11. Panel: Audit & Latency Dashboard

Aggregated view of resolve performance and audit history.

### 11.1 Metrics Displayed

```
┌─────────────────────────────────────────────────────────────────────┐
│  AUDIT & LATENCY DASHBOARD          Range: [Last 1h ▼]             │
│                                                                     │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐             │
│  │  142     │ │  138     │ │  4       │ │  67%     │             │
│  │ Resolves │ │ Fields   │ │ Fields   │ │ Cache    │             │
│  │ Total    │ │ Resolved │ │ Failed   │ │ Hit Rate │             │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘             │
│                                                                     │
│  Latency (ms)          ┌─────────────────────────────────────────┐ │
│  p50:   43ms           │ ▁▂▁▃▂▁▁▄▂▁▂▁▁▁▃▂▁▁▁▄▂▁▁▁▂▁▁▁▁▄ (chart)│ │
│  p95:  127ms           │                                         │ │
│  p99:  489ms           └─────────────────────────────────────────┘ │
│  max: 1243ms                                                        │
│                                                                     │
│  Failure breakdown:                                                 │
│  • No recordId provided:    2 fields                                │
│  • CRM returned null:       1 field                                 │
│  • Merge API error:         1 field                                 │
│                                                                     │
│  Recent Audit Records:                                              │
│  rsv_xxx  Happy Path Corp  10:03:12  5/5 resolved  43ms  cacheH:3 │
│  rsv_yyy  Partial Failure  10:02:47  3/5 resolved  89ms  cacheH:0 │
│  rsv_zzz  CRM Down LLC     10:01:58  0/3 resolved  24ms  cacheH:0 │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 12. Technical Specification

### 12.1 Tech Stack

| Layer | Technology |
|---|---|
| Frontend | Next.js 15, React 19, Tailwind CSS |
| Backend | Node.js 24, TypeScript, Hono (lightweight, no Fastify overlap) |
| Real-time | Server-Sent Events (SSE) for live panel updates |
| Local storage | SQLite (via `better-sqlite3`) — testbed state + captured requests |
| CRM mock data | In-memory store seeded from `@fusion/manifest-schema` defaults |
| IMS client | `@fusion/ims-sdk` (when available) or raw `fetch` with typed wrappers |
| Fault injector | Custom HTTP proxy that sits between testbed and IMS API |

### 12.2 Configuration

```env
# testbed/.env
IMS_API_BASE_URL=http://localhost:3001/api/v1   # local IMS instance
IMS_TENANT_ID=tenant_testbed                    # auto-provisioned on first run
IMS_API_KEY=ims_live_testbed                    # auto-provisioned on first run
FAULT_INJECTOR_PORT=3002                        # proxy for failure simulation
TESTBED_PORT=3003
TESTBED_DB_PATH=./testbed.db
```

### 12.3 Fault Injector

The fault injector is a lightweight HTTP proxy between the testbed and IMS:

```
Testbed → Fault Injector (port 3002) → IMS API (port 3001)
```

Rules can be set via the Circuit Breaker panel:
```typescript
interface FaultRule {
  id: string
  matchPath: string       // regex, e.g. "/manifests/resolve"
  responseStatus: number  // e.g., 502
  delayMs?: number        // artificial delay in ms
  count?: number          // how many times to apply (undefined = forever)
  active: boolean
}
```

### 12.4 Real-Time Event Stream

The testbed backend emits SSE events:
```
GET /testbed/events  → text/event-stream

event: request
data: { "type": "request", "captured": { CapturedRequest } }

event: scenario-step
data: { "type": "scenario-step", "scenarioId": "S01", "step": 3, "passed": true }

event: circuit-state
data: { "type": "circuit-state", "state": "OPEN", "failureCount": 5 }

event: cache-flush
data: { "type": "cache-flush", "keysDeleted": 12 }
```

---

## 13. Scenario Library

### 13.1 File Structure

```
testbed/
├── scenarios/
│   ├── S01-happy-path.ts
│   ├── S02-partial-resolution.ts
│   ├── S03-field-map-versioning.ts
│   ├── S04-cache-behaviour.ts
│   ├── S05-circuit-breaker.ts
│   ├── S06-role-boundaries.ts
│   ├── S07-connector-lifecycle.ts
│   ├── S08-manifest-validation.ts
│   ├── S09-token-expiry.ts
│   └── S10-export-import.ts
├── lib/
│   ├── imsClient.ts       # typed IMS API wrapper
│   ├── faultInjector.ts   # rules API for fault injector
│   ├── captureMiddleware.ts # intercept all HTTP calls
│   └── assertions.ts      # type-safe step assertions
└── data/
    ├── manifests/         # test manifest JSON files
    ├── fieldMaps/         # test field map exports
    └── mockCRM/           # mock CRM data per objectType
```

### 13.2 Scenario Definition Interface

```typescript
interface Scenario {
  id: string
  name: string
  description: string
  tags: string[]
  // orgs created/used by this scenario (cleaned up after run)
  requiresOrgs: string[]
  steps: ScenarioStep[]
}

interface ScenarioStep {
  description: string
  run: (ctx: ScenarioContext) => Promise<unknown>
  expect: (result: unknown, ctx: ScenarioContext) => void | Promise<void>
}
```

---

## 14. Mock CRM Data Layer

The testbed maintains a mock CRM data store used in dev mode (no real Merge API key). This ensures deterministic test results.

### 14.1 Mock Contact Records

```typescript
const MOCK_CONTACTS = {
  'crm_contact_001': {
    id: 'crm_contact_001', first_name: 'Jane', last_name: 'Smith',
    title: 'VP of Engineering', lead_source: 'Website',
    modified_at: '2026-05-10T08:00:00Z',
    email_addresses: [{ email_address: 'jane.smith@acme.io', email_address_type: 'Work' }],
    phone_numbers: [{ phone_number: '+1-415-555-0101', phone_number_type: 'Mobile' }],
  },
  'crm_contact_002': {
    id: 'crm_contact_002', first_name: 'Bob', last_name: 'Johnson',
    title: 'CEO', lead_source: 'Referral',
    modified_at: '2026-05-09T14:30:00Z',
    email_addresses: [{ email_address: 'bob@betacap.com' }],
    phone_numbers: [],
  },
  // "partial" record — some required fields null
  'crm_contact_003': {
    id: 'crm_contact_003', first_name: 'Alice', last_name: null,
    title: null, lead_source: null,
    email_addresses: [], phone_numbers: [],
    modified_at: null,
  },
}
```

### 14.2 Object Type Coverage

All 8 object types have at least 3 mock records:
- 1 complete record (all fields populated)
- 1 partial record (some optional fields null)
- 1 minimal record (all optional fields null — maximum fallback exercise)

### 14.3 Mock Scenarios

Special mock record IDs that trigger specific behaviours:
```typescript
const MOCK_BEHAVIORS = {
  'crm_timeout':  'delays response by 11000ms (triggers timeout)',
  'crm_502':      'returns Merge API error 502',
  'crm_empty':    'returns record with all fields null',
  'crm_missing':  'returns 404 from Merge (record not found)',
}
```

---

## 15. Test Data Seed Plan

On first startup, the testbed auto-provisions all test data:

```typescript
async function seedTestbed() {
  // 1. Provision testbed tenant (if not already in SQLite)
  const tenant = await ims.tenants.create({ name: 'IMS Testbed', contactEmail: 'testbed@ims.io' })

  // 2. Configure role map
  await ims.roleMaps.put(tenant.tenantId, {
    mappings: { admin: 'ORG_ADMIN', user: 'ORG_USER', tester: 'TENANT_ADMIN' },
    defaultRole: 'ORG_USER',
  })

  // 3. Provision test orgs
  const happyOrg     = await ims.orgs.create({ externalOrgId: 'testbed-happy',    name: 'Happy Path Corp' })
  const partialOrg   = await ims.orgs.create({ externalOrgId: 'testbed-partial',  name: 'Partial Failure Inc' })
  const downOrg      = await ims.orgs.create({ externalOrgId: 'testbed-down',     name: 'CRM Down LLC' })
  const pendingOrg   = await ims.orgs.create({ externalOrgId: 'testbed-pending',  name: 'No Connection Ltd' })

  // 4. Enable connectors per org
  await ims.connectors.enable(happyOrg.orgId,   { crmSlug: 'salesforce', connectionMode: 'USER_LEVEL', enabledObjects: ['Contact','Account','Opportunity'] })
  await ims.connectors.enable(happyOrg.orgId,   { crmSlug: 'hubspot',    connectionMode: 'ORG_LEVEL',  enabledObjects: ['Contact','Account'] })
  await ims.connectors.enable(partialOrg.orgId, { crmSlug: 'pipedrive',  connectionMode: 'USER_LEVEL', enabledObjects: ['Contact','Lead'] })
  await ims.connectors.enable(pendingOrg.orgId, { crmSlug: 'salesforce', connectionMode: 'ORG_LEVEL',  enabledObjects: ['Contact'] })
  // downOrg connector enabled then faulted via fault injector

  // 5. Seed field maps (auto-provisioned on first GET)
  // 6. Store all IDs in testbed SQLite for panel reference
}
```

---

## 16. CI / Smoke Test Integration

The testbed scenario runner can be invoked headlessly for CI:

```bash
# Run all scenarios against staging
npx testbed run --all --env staging --reporter junit --output results.xml

# Run only critical scenarios (S01, S06, S08) on every PR
npx testbed run --scenarios S01,S06,S08 --env local

# Run scenarios and fail CI if any fails
npx testbed run --all --fail-fast
```

### 16.1 GitHub Actions Integration

```yaml
# .github/workflows/smoke-test.yml
name: IMS Smoke Tests
on:
  push:
    branches: [main]
  schedule:
    - cron: '0 * * * *'  # hourly against staging

jobs:
  smoke:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: docker compose -f docker-compose.test.yml up -d
      - run: pnpm install
      - run: npx testbed seed --env local
      - run: npx testbed run --all --reporter github
      - uses: actions/upload-artifact@v4
        with:
          name: testbed-results
          path: testbed-results.xml
```

---

## 17. Future Panels (Roadmap)

| Panel | Description | Sprint |
|---|---|---|
| **Webhook Inspector** | Live view of incoming webhook events (Merge Link callbacks, sync events) | S12 |
| **SDK Trace Debugger** | When SDK is built, trace each SDK method call to its underlying API calls | S12 |
| **Write-Back Lab** | Test CRM write operations (update Contact from IMS) | Post-GA |
| **Multi-Tenant Isolation Tester** | Attempt cross-tenant data access; verify all 403 | S14 |
| **Load Profile Runner** | Simple load scenarios (10 RPS / 50 RPS / 100 RPS) with latency percentile display | S14 |
| **Merge Sandbox Switcher** | Toggle between Merge sandbox CRMs (real OAuth with test accounts) | S9 |
| **Diff Deployer** | Compare API responses between two IMS versions (canary vs stable) | S16 |
