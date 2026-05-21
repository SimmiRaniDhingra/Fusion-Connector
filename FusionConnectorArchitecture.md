# Fusion IMS — Connector Architecture

> **Version:** 1.0 · **Last updated:** 2026-05-11  
> This document describes the full system architecture of the Fusion Integration Management System (IMS), with emphasis on the CRM connector pipeline, Merge.dev integration surface, and every use-case each integration point covers.

---

## Table of Contents

1. [System Overview](#1-system-overview)
2. [High-Level Architecture Diagram](#2-high-level-architecture-diagram)
3. [Component Breakdown](#3-component-breakdown)
4. [Data Flow Diagrams](#4-data-flow-diagrams)
   - 4.1 Tenant Provisioning Flow
   - 4.2 Connector Enable Flow (Org-Level)
   - 4.3 User Connection Flow (User-Level)
   - 4.4 Manifest Resolve Flow
5. [Merge.dev Integration Surface](#5-mergedev-integration-surface)
   - 5.1 Merge Endpoint Map
   - 5.2 Use Cases per Endpoint
   - 5.3 Circuit Breaker & Retry Policy
6. [Authentication Architecture](#6-authentication-architecture)
7. [Database Schema Overview](#7-database-schema-overview)
8. [Field Map & Manifest Pipeline](#8-field-map--manifest-pipeline)
9. [Multi-Tenancy Model](#9-multi-tenancy-model)
10. [Security Boundaries](#10-security-boundaries)
11. [Supported CRM Catalog (24 CRMs)](#11-supported-crm-catalog-24-crms)

---

## 1. System Overview

Fusion IMS is a **multi-tenant CRM integration layer** that sits between SaaS document platforms (e.g., Foxit) and the customer's existing CRM. Its job is to:

1. **Abstract CRM diversity** — normalize 24+ CRMs behind one consistent Merge Common Model API.
2. **Resolve document fields** — take a document template with placeholder fields and fill them with live CRM data at signing time.
3. **Manage authorization** — enforce a 4-level role hierarchy so the right people can configure and trigger integrations.
4. **Version field maps** — track every schema change as an immutable snapshot so regressions can be rolled back instantly.

**Primary actors:**

| Actor | Description |
|---|---|
| **IMS Platform Team** | Anthropic/Fusion — operates the infrastructure, provisions tenants |
| **Tenant** | A SaaS vendor (e.g., Foxit) embedding IMS in their product |
| **Org** | A customer of the tenant (e.g., a law firm using Foxit) |
| **Org Admin** | An end-user at the org with admin rights — configures CRM connectors |
| **Org User** | A document signer at the org — triggers field resolution |

---

## 2. High-Level Architecture Diagram

```
╔══════════════════════════════════════════════════════════════════════════════╗
║                         FUSION IMS — SYSTEM ARCHITECTURE                    ║
╚══════════════════════════════════════════════════════════════════════════════╝

  ┌────────────────────────────────────────────────────────────────────────┐
  │                        TENANT LAYER                                    │
  │                                                                        │
  │  ┌──────────────────┐        ┌──────────────────┐                     │
  │  │  Foxit Sign      │        │  Other SaaS       │                     │
  │  │  (Tenant A)      │        │  (Tenant B, C…)   │                     │
  │  │                  │        │                   │                     │
  │  │  • Embed SDK     │        │  • REST API       │                     │
  │  │  • Admin Portal  │        │  • Webhooks       │                     │
  │  └────────┬─────────┘        └────────┬──────────┘                     │
  │           │  ims_live_xxx API Key      │                               │
  └───────────┼───────────────────────────┼───────────────────────────────┘
              │                           │
              ▼                           ▼
  ┌───────────────────────────────────────────────────────────────────────┐
  │                    IMS API  (Fastify v5, Node 24, TypeScript)         │
  │                    https://api.ims.io/api/v1/                         │
  │                                                                        │
  │  ┌─────────────┐  ┌─────────────┐  ┌──────────────┐  ┌────────────┐  │
  │  │  /tenants   │  │  /orgs      │  │  /connectors │  │  /tokens   │  │
  │  │  /tokens    │  │  /connectors│  │  /field-map  │  │            │  │
  │  │  /role-map  │  │             │  │  /versions   │  │            │  │
  │  └──────┬──────┘  └──────┬──────┘  └──────┬───────┘  └─────┬──────┘  │
  │         │                │                 │                │         │
  │  ┌──────▼────────────────▼─────────────────▼────────────────▼──────┐  │
  │  │              MIDDLEWARE LAYER                                    │  │
  │  │  • Auth (argon2id API key verify / HS256 JWT verify)            │  │
  │  │  • Role Engine (TENANT_OWNER > TENANT_ADMIN > ORG_ADMIN >       │  │
  │  │                 ORG_USER; weight-based + scope checks)          │  │
  │  │  • Rate limiting (@fastify/rate-limit)                          │  │
  │  │  • CORS + Helmet                                                │  │
  │  └──────────────────────────────────────────────────────────────────┘  │
  │                                                                        │
  │  ┌──────────────────────────────────────────────────────────────────┐  │
  │  │              RESOLVE ENGINE                                      │  │
  │  │                                                                  │  │
  │  │  POST /manifests/resolve                                         │  │
  │  │                                                                  │  │
  │  │  1. Validate DocumentManifest (AJV + JSON Schema v1.0)          │  │
  │  │  2. For each field:                                              │  │
  │  │     STATIC → fallbackValue                                       │  │
  │  │     USER/ORG_LINKED_ACCOUNT → Merge API fetch (cached)          │  │
  │  │  3. Path resolver: "email_addresses[0].email_address"           │  │
  │  │  4. Write resolve_audit record (fire & forget)                  │  │
  │  └──────────────────────┬───────────────────────────────────────────┘  │
  └─────────────────────────┼──────────────────────────────────────────────┘
                            │
              ┌─────────────┼──────────────────┐
              │             │                  │
              ▼             ▼                  ▼
  ┌────────────────┐  ┌──────────┐   ┌─────────────────────────────────────┐
  │  PostgreSQL 16 │  │ Redis 7  │   │         MERGE.DEV API               │
  │  (primary DB)  │  │ (cache)  │   │  https://api.merge.dev/api/crm/v1/  │
  │                │  │          │   │                                     │
  │  • tenants     │  │ Object   │   │  ims-merge-relay package            │
  │  • api_keys    │  │ cache:   │   │  ┌──────────────────────────────┐   │
  │  • orgs        │  │ TTL 5min │   │  │ Circuit Breaker              │   │
  │  • org_admins  │  │          │   │  │ CLOSED→OPEN→HALF_OPEN        │   │
  │  • role_maps   │  └──────────┘   │  │ failureThreshold: 5          │   │
  │  • connectors  │                 │  │ timeout: 30s                 │   │
  │  • field_maps  │                 │  └──────────────────────────────┘   │
  │  • fmap_vers.  │                 │  ┌──────────────────────────────┐   │
  │  • resolve_aud │                 │  │ Retry (exponential backoff)  │   │
  │  • sync_jobs   │                 │  │ maxRetries: 3, base: 500ms   │   │
  └────────────────┘                 │  │ skips 4xx + CircuitOpenError │   │
                                     │  └──────────────────────────────┘   │
                                     │                                     │
                                     │  Endpoints used:                    │
                                     │  POST /link-token/                  │
                                     │  POST /account-token/               │
                                     │  GET  /contacts/:id                 │
                                     │  GET  /accounts/:id                 │
                                     │  GET  /leads/:id                    │
                                     │  GET  /opportunities/:id            │
                                     │  GET  /stages/:id                   │
                                     │  GET  /notes/:id                    │
                                     │  GET  /tasks/:id                    │
                                     │  GET  /engagements/:id              │
                                     └─────────────────────────────────────┘
                                                      │
                                                      │  X-Account-Token per user/org
                                                      ▼
                                     ┌─────────────────────────────────────┐
                                     │         CUSTOMER CRM                │
                                     │  Salesforce / HubSpot /             │
                                     │  MS Dynamics 365 / Zoho /           │
                                     │  Pipedrive / … (24 total)           │
                                     └─────────────────────────────────────┘
```

---

## 3. Component Breakdown

### 3.1 Monorepo Structure

```
fusion-ims/
├── packages/
│   ├── db/                  # Drizzle ORM schema + raw SQL migrations
│   ├── manifest-schema/     # AJV JSON Schema v1.0 validator + TS types
│   ├── role-engine/         # Role resolution (weight-based + scope checks)
│   └── shared-types/        # Shared TypeScript interfaces
│
└── services/
    ├── ims-api/             # Primary REST API (Fastify v5)
    └── ims-merge-relay/     # Merge.dev proxy (circuit breaker + retry)
```

### 3.2 Package Responsibilities

| Package | Responsibility | Key exports |
|---|---|---|
| `@fusion/db` | Drizzle ORM schema, migration runner, `getDb()` singleton | All table definitions, `getDb()` |
| `@fusion/manifest-schema` | AJV v1.0 validator, TypeScript types, default field entries | `validateManifest()`, `isDocumentManifest()`, `buildDefaultEntries()`, `DocumentManifest`, `ResolvedManifest` |
| `@fusion/role-engine` | `resolveRole()`, `hasRole()`, `hasScopes()` | Role weights, scope constants |
| `@fusion/shared-types` | Tenant/Org/Token request & response shapes | All API types |
| `@fusion/ims-merge-relay` | `MergeRelayClient`, circuit breaker state machine | `getMergeClient()`, `CircuitBreaker` |
| `@fusion/ims-api` | All REST endpoints, auth middleware, resolve engine | HTTP API |

### 3.3 Service: ims-api

```
src/
├── app.ts           — Fastify builder, plugin registration
├── config.ts        — Env-based config (DATABASE_URL, REDIS_URL, JWT_SECRET, …)
├── index.ts         — Server entry point + graceful shutdown
├── lib/
│   ├── crypto.ts        — argon2id hash/verify, HS256 JWT sign/verify
│   ├── errors.ts        — Typed error codes → HTTP status map
│   ├── ids.ts           — Nanoid-based prefixed ID generation
│   ├── pathResolver.ts  — Dot-path resolver for nested CRM objects
│   ├── redis.ts         — ioredis singleton with IRedisClient interface
│   └── resolveEngine.ts — Core manifest field resolution logic
├── middleware/
│   └── auth.ts      — API key (argon2) + JWT (jose) auth, role gating
└── routes/
    ├── health.ts        GET  /health
    ├── tenants.ts       POST/GET/PATCH /tenants, POST /rotate-key
    ├── orgs.ts          POST/GET /orgs
    ├── tokens.ts        POST /tokens/org-token, POST /tokens/user-session
    ├── roleMaps.ts      GET/PUT /tenants/:id/role-map, POST /test
    ├── connectors.ts    Full connector CRUD + sync + Merge Link
    ├── fieldMaps.ts     GET/PUT field-map, versions, rollback, export/import
    ├── manifests.ts     POST /manifests/validate
    └── resolve.ts       POST /manifests/resolve, GET /resolve-audits
```

---

## 4. Data Flow Diagrams

### 4.1 Tenant Provisioning Flow

```
IMS Platform Team
      │
      │  POST /api/v1/tenants
      │  { name, contactEmail }
      ▼
┌─────────────────────────────────┐
│  ims-api                        │
│  1. Generate tenant_id          │
│  2. Generate raw API key        │
│     "ims_live_<nanoid(32)>"     │
│  3. Hash key with argon2id      │
│     (memoryCost 64MB, t=3, p=1) │
│  4. INSERT tenants + api_keys   │
└─────────────────────────────────┘
      │
      │  201 { tenantId, imsApiKey }
      ▼
IMS Platform Team stores API key securely,
delivers to Tenant via secure channel.

The raw API key is ONLY returned once.
Every subsequent request hashes the
incoming key and compares against stored hash.
```

### 4.2 Connector Enable Flow (Org-Level OAuth)

```
Org Admin (browser)
      │
      │  POST /api/v1/orgs/:orgId/connectors
      │  { crmSlug: "salesforce", connectionMode: "ORG_LEVEL", enabledObjects: [...] }
      ▼
┌─────────────────────────────────────────────────────────┐
│  ims-api                                                │
│  1. Verify connector exists in connector_catalog        │
│  2. INSERT org_connectors, status = PENDING_AUTH        │
│  3. Bump orgs.connector_count                           │
└───────────────────┬─────────────────────────────────────┘
                    │
                    │  POST /api/v1/merge/link-token/org
                    │  { connectorId, orgId }
                    ▼
┌──────────────────────────────────────────────────────────┐
│  ims-merge-relay → Merge.dev POST /link-token/           │
│  { end_user_origin_id: orgId, categories: ["crm"],      │
│    integration: "salesforce" }                           │
│  ← { linkToken, magicLinkUrl }                          │
└──────────────────────────────────────────────────────────┘
                    │
                    │  linkToken → Tenant frontend
                    ▼
       Org Admin opens Merge Link modal
       Authenticates with Salesforce OAuth
                    │
                    │  Merge calls tenant webhook with publicToken
                    ▼
         POST /api/v1/merge/exchange-token (future)
         ← accountToken (stored encrypted, per-org)
                    │
                    │  PATCH org_connectors.status = ACTIVE
                    ▼
         Connector ready for field resolution
```

### 4.3 User Connection Flow (User-Level)

```
Org User (signing a document)
      │
      │  POST /api/v1/merge/link-token/user
      │  { crmSlug: "salesforce", orgId }
      │  Authorization: Bearer <userSessionToken>
      ▼
┌──────────────────────────────────────────────────────────┐
│  ims-api                                                 │
│  Merge.dev POST /link-token/                             │
│  { end_user_origin_id: "{orgId}:{userId}" }             │
│  ← { linkToken }                                        │
└──────────────────────────────────────────────────────────┘
      │
      │  User completes Merge Link in-browser
      │  (individual Salesforce OAuth)
      ▼
      Merge webhook → tenant → IMS exchange
      accountToken stored per-user (user_connections table)
      status = ACTIVE
```

### 4.4 Manifest Resolve Flow

```
Document Platform (at signing time)
      │
      │  POST /api/v1/manifests/resolve
      │  {
      │    manifest: { DocumentManifest v1.0 },
      │    context: {
      │      recordIds: { Contact: "sf_id_123", Account: "sf_id_456" },
      │      userAccountToken: "<merge_account_token>",
      │      connectorId: "conn_xxx"
      │    }
      │  }
      ▼
┌──────────────────────────────────────────────────────────────┐
│  ims-api / resolve route                                     │
│                                                              │
│  1. AJV validate manifest against JSON Schema v1.0           │
│  2. Verify org belongs to tenant                             │
│  3. resolveEngine.resolveManifest()                          │
│                                                              │
│  For each field (parallel Promise.all):                      │
│  ┌────────────────────────────────────────────────────────┐  │
│  │  resolutionMode === STATIC                             │  │
│  │    → resolvedValue = field.fallbackValue              │  │
│  ├────────────────────────────────────────────────────────┤  │
│  │  resolutionMode === USER_LINKED_ACCOUNT                │  │
│  │    → accountToken = context.userAccountToken          │  │
│  │    → Check Redis: ims:obj:{connId}:{type}:{recordId}  │  │
│  │      HIT  → parse JSON, extract value                  │  │
│  │      MISS → GET /crm/v1/{objectType}/{recordId}        │  │
│  │             via ims-merge-relay (circuit breaker)      │  │
│  │           → cache result (TTL 300s)                    │  │
│  │           → pathResolver("email_addresses[0].email")  │  │
│  ├────────────────────────────────────────────────────────┤  │
│  │  resolutionMode === ORG_LINKED_ACCOUNT                 │  │
│  │    → same as above, using context.orgAccountToken     │  │
│  └────────────────────────────────────────────────────────┘  │
│                                                              │
│  4. Build ResolvedManifest                                   │
│  5. INSERT resolve_audits (fire & forget, no latency impact) │
│  6. Return { resolvedManifest, stats, auditId }             │
└──────────────────────────────────────────────────────────────┘
      │
      │  200 OK
      │  {
      │    resolvedManifest: {
      │      ...manifest,
      │      resolvedAt: "2026-05-11T10:00:00Z",
      │      fields: [
      │        { fieldId: "fld_001", resolvedValue: "Jane", ... },
      │        { fieldId: "fld_002", resolvedValue: "Smith", ... },
      │        { fieldId: "fld_003", resolvedValue: null,
      │          resolutionError: "Required field was null" }
      │      ]
      │    },
      │    stats: { fieldsTotal: 3, fieldsResolved: 2, fieldsFailed: 1,
      │             cacheHits: 2, latencyMs: 47 },
      │    auditId: "rsv_xxxxxxxxxxxx"
      │  }
      ▼
Document Platform fills PDF placeholders
```

---

## 5. Merge.dev Integration Surface

Fusion IMS uses Merge.dev as a **unified CRM abstraction layer**. Instead of building and maintaining 24 separate CRM integrations, IMS delegates all CRM communication to Merge, which normalizes responses into the Merge Common Model.

### 5.1 Merge Endpoint Map

All requests hit:
```
Base URL: https://api.merge.dev/api/crm/v1/
Auth:     Authorization: Bearer {MERGE_API_KEY}
          X-Account-Token: {user_or_org_account_token}
```

| Merge Endpoint | HTTP Method | IMS Trigger | Description |
|---|---|---|---|
| `/link-token/` | POST | `POST /merge/link-token/org` or `/user` | Create an OAuth session link for a CRM. Returns `linkToken` + `magicLinkUrl` |
| `/account-token/` | POST | Token exchange webhook (future) | Exchange `publicToken` (from Merge Link callback) for permanent `accountToken` |
| `/contacts/{id}` | GET | `POST /manifests/resolve` | Fetch a single Contact record by Merge ID |
| `/accounts/{id}` | GET | `POST /manifests/resolve` | Fetch a single Account/Company record |
| `/leads/{id}` | GET | `POST /manifests/resolve` | Fetch a Lead record |
| `/opportunities/{id}` | GET | `POST /manifests/resolve` | Fetch an Opportunity/Deal record |
| `/stages/{id}` | GET | `POST /manifests/resolve` | Fetch a pipeline Stage record |
| `/notes/{id}` | GET | `POST /manifests/resolve` | Fetch a Note associated with any object |
| `/tasks/{id}` | GET | `POST /manifests/resolve` | Fetch a Task/Activity record |
| `/engagements/{id}` | GET | `POST /manifests/resolve` | Fetch an Engagement (call/email/meeting) record |

### 5.2 Use Cases per Endpoint

#### `/link-token/` — Merge OAuth Session Initiation

**Use case A — Org-level CRM connection (shared credentials)**
> An Org Admin at Acme Corp enables the Salesforce connector. The admin authenticates with their Salesforce account once. All documents in the org use this shared connection. Typical for: B2B SaaS, law firms, financial advisors where a dedicated integration user owns the CRM access.

**Use case B — User-level CRM connection (personal credentials)**
> Each document signer connects their own Salesforce account. The system fetches contacts owned by that individual rep. Typical for: sales teams where each rep has different CRM visibility, or where data access must be scoped to the individual.

**Flow:**
```
IMS → POST /link-token/ → Merge → returns { linkToken, magicLinkUrl }
User opens magicLinkUrl in browser → authenticates with CRM OAuth
Merge calls tenant callback → tenant calls IMS account-token exchange
IMS stores accountToken encrypted per org/user
```

#### `/account-token/` — Token Exchange

**Use case:** After a user completes Merge Link, Merge provides a `publicToken` (short-lived). IMS exchanges this for a permanent `accountToken` that is stored securely and used in all subsequent CRM API calls. The `accountToken` is passed as `X-Account-Token` on every Merge API request.

#### `/contacts/{id}` — Contact Resolution

**Use cases:**
- Pre-fill signer name, email, and phone on a contract cover page
- Auto-populate counterparty details (First Name, Last Name, Title)
- Embed Lead Source in an NDA preamble
- Fill "Last Modified Date" to show data freshness in an audit trail

**Common fields resolved:**
```
first_name           → Signer first name
last_name            → Signer last name
title                → Signer job title
email_addresses[0].email_address  → Primary email
phone_numbers[0].phone_number     → Primary phone
lead_source          → Origin of the contact
modified_at          → Last CRM update timestamp
```

#### `/accounts/{id}` — Account/Company Resolution

**Use cases:**
- Pre-fill company name and industry on an MSA or SLA
- Auto-populate billing address fields from CRM data
- Embed employee count in a tiered pricing agreement
- Link company website in a partner onboarding document

**Common fields resolved:**
```
name                 → Company legal name
industry             → Industry vertical
website              → Company URL
description          → Company overview
number_of_employees  → Headcount (for tiered SLAs)
phone_numbers[0].phone_number  → Company main line
```

#### `/leads/{id}` — Lead Resolution

**Use cases:**
- Auto-complete lead qualification forms at the point of e-signature
- Pre-fill "referred by" fields in referral agreements
- Embed lead company name in a demo agreement

**Common fields resolved:**
```
first_name / last_name  → Lead identity
company                 → Lead's employer
title                   → Lead's role
lead_source             → Channel attribution
converted_date          → When lead became an opportunity
```

#### `/opportunities/{id}` — Deal Resolution

**Use cases:**
- Pre-fill deal value and close date on a Statement of Work
- Auto-populate deal name and stage on an order form
- Embed probability % on internal approval documents
- Fill "last activity" to confirm deal is active before signing

**Common fields resolved:**
```
name           → Deal / opportunity name
amount         → Contract value
close_date     → Expected close / contract end date
stage          → Current pipeline stage
probability    → Win probability percentage
description    → Deal summary / scope
last_activity_at  → Last touch timestamp
```

#### `/stages/{id}` — Pipeline Stage Resolution

**Use cases:**
- Display current stage name on approval workflows
- Generate stage-conditional document variants
- Audit trail: embed pipeline stage at time of signing

**Common fields resolved:**
```
name         → Stage label (e.g., "Proposal / Price Quote")
stage_order  → Numeric position in pipeline
```

#### `/notes/{id}` — Notes Resolution

**Use cases:**
- Append CRM notes to a meeting summary document
- Pull handoff notes into an account transfer agreement
- Include support notes on a renewal document

**Common fields resolved:**
```
content      → Note body text
author       → Note author name
modified_at  → Note last update
```

#### `/tasks/{id}` — Task Resolution

**Use cases:**
- Pre-fill task subject on an action item signoff form
- Embed task due date on SLA performance documents
- Include task status on project completion certificates

**Common fields resolved:**
```
subject      → Task title
status       → OPEN / COMPLETED
due_date     → Deadline
content      → Task description / notes
```

#### `/engagements/{id}` — Engagement Resolution

**Use cases:**
- Auto-populate call summary on a post-meeting agreement
- Embed meeting duration on billable hours documents
- Fill email subject on correspondence approval forms
- Include engagement type (call/email/meeting) on audit documents

**Common fields resolved:**
```
subject      → Engagement subject
type         → CALL / EMAIL / MEETING
direction    → INBOUND / OUTBOUND
duration     → Duration in seconds
body         → Engagement content / transcript excerpt
```

### 5.3 Circuit Breaker & Retry Policy

The `ims-merge-relay` package wraps all Merge API calls in two resilience layers:

```
Request
  │
  ▼
CircuitBreaker.execute()
  │
  ├── State: CLOSED (normal)
  │     → allow through → withRetry()
  │
  ├── State: OPEN (tripped)
  │     → throw CircuitOpenError immediately (retryAfterMs included)
  │     → caller gets resolutionError, not a 500
  │
  └── State: HALF_OPEN (recovering)
        → allow 1 probe request
        → success × 2 → CLOSED
        → failure     → OPEN again

withRetry(fn, maxRetries=3, baseDelay=500ms):
  attempt 0 → immediate
  attempt 1 → 500ms delay
  attempt 2 → 1000ms delay
  attempt 3 → 2000ms delay (capped)

  Does NOT retry:
  • 4xx responses (client error — retrying won't help)
  • CircuitOpenError (let caller surface it cleanly)

Circuit thresholds:
  failureThreshold: 5 failures  → CLOSED → OPEN
  successThreshold: 2 successes → HALF_OPEN → CLOSED
  timeout:          30 seconds  → OPEN → HALF_OPEN
```

---

## 6. Authentication Architecture

IMS uses **two credential types** on a single auth middleware:

```
Request arrives with Authorization: Bearer <token>

                    ┌────────────────────────────────┐
                    │  auth middleware                │
                    └────────────────┬───────────────┘
                                     │
          ┌──────────────────────────┼──────────────────────────┐
          │                          │                          │
   token starts with          token is a JWT           neither → 401
   "ims_live_"
          │                          │
          ▼                          ▼
  ┌───────────────────┐    ┌────────────────────────────┐
  │  API Key Auth     │    │  JWT Auth (HS256)           │
  │                   │    │                             │
  │ 1. Hash incoming  │    │ 1. jose.jwtVerify()         │
  │    key (argon2id) │    │    secret = JWT_SECRET env  │
  │ 2. DB lookup by   │    │ 2. Extract claims:          │
  │    hash           │    │    { tenantId, orgId,       │
  │ 3. Compare timing │    │      imsRole, scopes,       │
  │    safe           │    │      externalUserId }       │
  │ 4. Extract tenant │    │ 3. Attach to req.imsAuth   │
  │    from api_keys  │    └────────────────────────────┘
  │    row            │
  └───────────────────┘
          │
          ▼
   req.imsAuth = {
     tenantId,
     imsRole,        ← resolved via role engine
     scopes,
     credentialType, ← "api-key" | "jwt"
     externalUserId?,
     orgId?
   }
          │
          ▼
   requireRole(minRole, requiredScopes[])
     → hasRole(actual, required)   → weight comparison
     → hasScopes(actual, required) → every-check
     → 403 if either fails
```

**Role hierarchy (weights):**

```
TENANT_OWNER  (40) ──── Can: manage tenants, rotate keys, configure role maps
    │
TENANT_ADMIN  (30) ──── Can: invite org admins, view all orgs, audit logs
    │
ORG_ADMIN     (20) ──── Can: enable connectors, manage field maps, invite users
    │
ORG_USER      (10) ──── Can: trigger resolve, connect personal CRM
```

**Scope system:**
```
marketplace:read      field-maps:read     resolve:execute
marketplace:write     field-maps:write    audit:read
connectors:read       manifests:validate  webhooks:manage
connectors:write      manifests:resolve
```

---

## 7. Database Schema Overview

```
┌─────────────────────────────────────────────────────────────────┐
│  IDENTITY & AUTH                                                │
│                                                                 │
│  tenants ──── api_keys                                         │
│     │                                                          │
│     ├── tenant_admins                                          │
│     └── orgs ──── org_admins                                   │
│            │                                                   │
│            └── role_maps (1 per tenant)                        │
│                 └── assignment_audits                          │
└─────────────────────────────────────────────────────────────────┘
┌─────────────────────────────────────────────────────────────────┐
│  CONNECTORS                                                     │
│                                                                 │
│  connector_catalog (24 CRMs, seeded)                           │
│     │                                                          │
│  org_connectors ──── sync_jobs                                 │
│     │                                                          │
│  field_maps (1 per org × connector)                            │
│     └── field_map_versions (immutable snapshots)               │
└─────────────────────────────────────────────────────────────────┘
┌─────────────────────────────────────────────────────────────────┐
│  RESOLUTION                                                     │
│                                                                 │
│  resolve_audits                                                 │
│  (written on every POST /manifests/resolve)                    │
└─────────────────────────────────────────────────────────────────┘

All rows carry tenant_id for multi-tenant row-level isolation.
All foreign keys cascade DELETE.
Unique constraints enforce data integrity:
  • orgs: UNIQUE(tenant_id, external_org_id)
  • org_connectors: UNIQUE(org_id, crm_slug)
  • field_maps: UNIQUE(org_id, connector_id)
```

---

## 8. Field Map & Manifest Pipeline

```
┌──────────────────────────────────────────────────────────────────┐
│  FIELD MAP LIFECYCLE                                             │
│                                                                  │
│  1. Org Admin enables a connector for { Contact, Account, ... } │
│                                                                  │
│  2. First GET /field-map → auto-provisions default entries       │
│     from Merge Common Model defaults (buildDefaultEntries())     │
│                                                                  │
│  3. Admin edits field map via PUT /field-map                     │
│     → Creates field_map_versions v2 (v1 preserved)             │
│     → Every save is IMMUTABLE — nothing deleted                  │
│                                                                  │
│  4. If something breaks → POST /field-map/rollback              │
│     → Creates vN+1 as snapshot copy of target version          │
│     → Audit trail intact                                        │
│                                                                  │
│  5. GET /field-map/export → portable JSON blob                  │
│     POST /field-map/import → creates new version from blob      │
│     (enables copy-paste between orgs or environments)           │
└──────────────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────────────┐
│  MANIFEST SCHEMA (DocumentManifest v1.0)                        │
│                                                                  │
│  {                                                               │
│    manifestVersion: "1.0",        ← strict const, enforced      │
│    documentId:      "doc_001",                                   │
│    tenantId:        "tenant_xxx",                                │
│    orgId:           "org_xxx",                                   │
│    createdAt:       "2026-05-11T10:00:00Z",  ← ISO 8601         │
│    connectors:      [ { connectorId, crmSlug, requiredObjects }], │
│    fields: [                                                     │
│      {                                                           │
│        fieldId:        "fld_001",                                │
│        imsFieldKey:    "contact.first_name",  ← pattern ^[a-z_]+\.[a-z_]+$ │
│        objectType:     "Contact",             ← enum validated   │
│        mergeFieldPath: "first_name",          ← dot-path        │
│        resolutionMode: "USER_LINKED_ACCOUNT", ← enum validated   │
│        position:       { pageNumber, x, y, width, height },     │
│        formatting?:    { fontFamily, fontSize, textAlign },      │
│        required:       true,                                     │
│        fallbackValue:  "",                                       │
│        // Set by resolve engine — not in input:                  │
│        resolvedValue?: "Jane",                                   │
│        resolutionError?: null                                    │
│      }                                                           │
│    ]                                                             │
│  }                                                               │
└──────────────────────────────────────────────────────────────────┘
```

---

## 9. Multi-Tenancy Model

```
┌─────────────────────────────────────────────────────────────────┐
│  TENANT A (Foxit Sign)                                          │
│  ├─ Org 1 (Acme Law LLP)                                       │
│  │   ├─ connector: salesforce (ACTIVE)                         │
│  │   ├─ connector: hubspot (DISCONNECTED)                      │
│  │   ├─ field_map: salesforce_v4                               │
│  │   └─ resolve_audits: 14,302 records                         │
│  │                                                             │
│  └─ Org 2 (Beta Capital)                                       │
│      ├─ connector: ms-dynamics-365 (ACTIVE)                    │
│      └─ field_map: dynamics_v1                                 │
│                                                                 │
│  TENANT B (Other SaaS)                                         │
│  └─ Org 3 (Gamma Corp)                                         │
│      └─ connector: pipedrive (PENDING_AUTH)                    │
└─────────────────────────────────────────────────────────────────┘

Isolation guarantees:
• Every DB query filters by tenant_id — cross-tenant leakage is
  structurally impossible (Drizzle always includes tenant_id in WHERE)
• API keys are issued per tenant — a key for Tenant A cannot
  query Tenant B's orgs
• JWT claims embed tenantId — forgery is detected by HS256 signature
• Merge account tokens are stored per (org or user) — one org's
  CRM credentials cannot be used by another org
```

---

## 10. Security Boundaries

| Boundary | Mechanism |
|---|---|
| API key at rest | argon2id hash (memoryCost: 64 MB, t: 3, parallelism: 1) |
| JWT signing | HS256 with `JWT_SECRET` environment variable |
| Cross-tenant isolation | `tenant_id` in every query; structurally enforced |
| Role escalation prevention | Role map cannot map to `TENANT_OWNER`; enforced in PUT /role-map |
| Merge account tokens | Will be encrypted at rest (AES-256-GCM, Sprint S7) |
| Transport | TLS enforced in production; Helmet CSP headers |
| Redis cache | Keys are namespaced `ims:obj:{connectorId}:…` — no plaintext PII |
| Audit trail | `resolve_audits` + `assignment_audits` — append-only |

---

## 11. Supported CRM Catalog (24 CRMs)

| Slug | Name | Tier | Objects | Auth |
|---|---|---|---|---|
| `salesforce` | Salesforce | Enterprise | Contact, Account, Lead, Opportunity, Stage, Note, Task, Engagement | OAuth2 |
| `hubspot` | HubSpot | Enterprise | Contact, Account, Lead, Opportunity, Stage, Note, Task, Engagement | OAuth2 |
| `ms-dynamics-365` | Microsoft Dynamics 365 | Enterprise | Contact, Account, Lead, Opportunity, Stage, Note, Task | OAuth2 |
| `zoho-crm` | Zoho CRM | Enterprise | Contact, Account, Lead, Opportunity, Stage, Note, Task | OAuth2 |
| `pipedrive` | Pipedrive | Mid-Market | Contact, Account, Lead, Opportunity, Stage, Note, Task | OAuth2 |
| `copper` | Copper | Mid-Market | Contact, Account, Lead, Opportunity, Stage, Note, Task | OAuth2 |
| `close` | Close | Mid-Market | Contact, Account, Lead, Opportunity, Stage, Note, Task | OAuth2 |
| `insightly` | Insightly | Mid-Market | Contact, Account, Lead, Opportunity, Stage, Note | OAuth2 |
| `zendesk-sell` | Zendesk Sell | Mid-Market | Contact, Account, Lead, Opportunity, Stage, Note, Task | OAuth2 |
| `affinity` | Affinity | Specialist | Contact, Account, Opportunity, Note | API Key |
| `keap` | Keap | Specialist | Contact, Account, Lead, Note, Task | OAuth2 |
| `nutshell` | Nutshell | Specialist | Contact, Account, Lead, Opportunity, Stage, Note | OAuth2 |
| `sugarcrm` | SugarCRM | Specialist | Contact, Account, Lead, Opportunity, Stage, Note, Task | OAuth2 |
| `vtiger` | Vtiger | Specialist | Contact, Account, Lead, Opportunity, Stage, Note | API Key |
| `activecampaign` | ActiveCampaign | Specialist | Contact, Account, Lead, Opportunity, Note, Task | OAuth2 |
| `accelo` | Accelo | Emerging | Contact, Account, Opportunity, Note, Task | OAuth2 |
| `capsule` | Capsule | Emerging | Contact, Account, Opportunity, Note, Task | OAuth2 |
| `pipeliner` | Pipeliner CRM | Emerging | Contact, Account, Opportunity, Stage, Note | OAuth2 |
| `salesflare` | Salesflare | Emerging | Contact, Account, Opportunity, Note, Task | OAuth2 |
| `teamleader` | Teamleader | Emerging | Contact, Account, Opportunity, Note, Task | OAuth2 |
| `teamwork-crm` | Teamwork CRM | Emerging | Contact, Account, Opportunity, Note | OAuth2 |
| `streak` | Streak | Emerging | Contact, Account, Opportunity, Note | OAuth2 |
| `nimble` | Nimble | Emerging | Contact, Account, Opportunity, Note, Task | OAuth2 |
| `freshsales` | Freshsales | Emerging | Contact, Account, Lead, Opportunity, Stage, Note, Task | OAuth2 |

**Object support summary:**

| Object | CRMs with read support | CRMs with write support |
|---|---|---|
| Contact | 24/24 | 18/24 |
| Account | 24/24 | 18/24 |
| Lead | 18/24 | 14/24 |
| Opportunity | 24/24 | 16/24 |
| Stage | 12/24 | 6/24 |
| Note | 22/24 | 14/24 |
| Task | 18/24 | 12/24 |
| Engagement | 2/24 | 2/24 |
