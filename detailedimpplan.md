# Fusion Connectors (IMS) — Detailed Implementation Plan

**Version:** 1.0
**Date:** 2026-05-10
**Owner:** Fusion Connectors Engineering
**Companion to:** `PLAN_AND_SCOPE 1.md` (v1.2)
**Status:** Draft for Engineering Review

---

## 0. How to Read This Document

This plan turns the v1.2 scope document into an executable engineering roadmap. It is organized as:

1. Goals, success metrics, assumptions, constraints
2. Architecture & technology choices
3. Workstream-by-workstream breakdown (what to build, in what order, with what dependencies)
4. A 6-phase delivery roadmap with sprint-level tasks
5. Cross-cutting concerns (security, observability, testing, DevOps)
6. RACI, staffing, risks, and exit criteria for GA

Each functional requirement (FR-x.y) from the scope doc is referenced where it lands.

---

## 1. Goals & Success Metrics

### 1.1 Engineering Goals
- Ship a multi-tenant CRM integration middleware with REST + SDK surfaces, embeddable UI components, and a standalone admin portal.
- Wrap Merge.dev for CRM normalization without ever exposing Merge credentials to tenant products.
- Enforce a four-level role hierarchy (Tenant Owner → Tenant Admin → Org Admin → Org User) at every API entrypoint.
- Deliver a Document Manifest standard and runtime resolve pipeline that DMS/AMS products can adopt with < 2 weeks of integration effort.

### 1.2 Launch Success Metrics (90 days post-GA)
| Metric | Target |
|---|---|
| Tenants live in production | ≥ 3 (Foxit + 2 design partners) |
| CRM connectors GA | ≥ 8 (all Enterprise + Mid-Market tier) |
| Resolve p95 latency | < 800 ms (warm cache) / < 2.5 s (cold) |
| Token issuance p95 latency | < 120 ms |
| Uptime (resolve + token APIs) | 99.9% |
| Merge passthrough error rate | < 0.5% of resolves |
| SDK adoption (vs raw API) | ≥ 60% of tenant frontends |

### 1.3 Out of Scope for v1
- Non-CRM unified categories (HRIS, Ticketing, ATS) — deferred per Section 16 of scope.
- Write-back to CRM (resolves are read-only at GA).
- Native mobile SDKs (web SDK only).
- Self-serve tenant signup UI (tenants onboard via API + sales-assisted today).

---

## 2. Architecture & Technology Choices

### 2.1 High-Level Service Topology

```
┌─────────────────────────────────────────────────────────────────┐
│                         Edge / API Gateway                       │
│       (AWS API Gateway or Kong · TLS · WAF · per-key RL)         │
└──────────────┬──────────────────────────┬───────────────────────┘
               │                          │
   ┌───────────▼──────────┐    ┌──────────▼──────────────┐
   │  ims-api (REST)      │    │  ims-embed-bff          │
   │  Auth, tenants, orgs │    │  Component data + WS    │
   │  connectors, fields  │    │  for marketplace,       │
   │  manifests, resolve  │    │  canvas, admin embed    │
   └─┬───────────┬────────┘    └──────────┬──────────────┘
     │           │                        │
     │           │                        ▼
     │           │              ┌────────────────────┐
     │           │              │  ims-admin-portal  │
     │           │              │  (manage.ims.io)   │
     │           │              │  Next.js SSR       │
     │           │              └────────────────────┘
     │           │
     ▼           ▼
┌─────────────────────────┐    ┌──────────────────────┐
│ ims-resolve-worker      │    │ ims-merge-relay      │
│ (queue consumer)        │    │ Outbound to Merge,   │
│ field resolution + cache│    │ rate-shaped, cached  │
└─────────┬───────────────┘    └──────────┬───────────┘
          │                               │
          └───────────────┬───────────────┘
                          ▼
        ┌────────────────────────────────────────┐
        │  Postgres │ Redis │ S3 │ Kafka/SQS     │
        │  Vault (KMS-backed token vault)        │
        └────────────────────────────────────────┘
```

### 2.2 Technology Choices

| Layer | Choice | Rationale |
|---|---|---|
| API runtime | **Node.js 20 + TypeScript + Fastify** | Shared types with SDK; high throughput; strong JSON Schema story |
| Admin portal | **Next.js 14 (App Router) + React 18 + Tailwind** | SSR for SEO-irrelevant but auth-flow-relevant pages; shared component library |
| Embed components | **Lit-based Web Components** (single bundle) wrapped by typed React adapters | Framework-agnostic for tenants; minimal runtime |
| Datastore (OLTP) | **Postgres 15** (RDS Aurora) | Strong constraints for role/tenant invariants |
| Cache | **Redis 7** (ElastiCache) | Resolve cache, idempotency keys, token revocation list |
| Object storage | **S3** | Manifest versions, audit log archives, field map exports |
| Async / events | **AWS SQS** for jobs + **Kafka (MSK)** for the audit + webhook event bus | SQS for retries; Kafka for fan-out and replay |
| Secrets / token vault | **AWS KMS + Postgres-backed vault**, AES-256-GCM envelope encryption | Per-tenant DEKs; offline rotation |
| Auth | **JWT (RS256)** for `orgToken`/`sessionToken`; opaque rotated key for `imsApiKey` | Short-lived JWTs verifiable at the edge |
| Observability | **OpenTelemetry → Datadog**, structured logs (Pino), Sentry for FE | Cross-service tracing essential for resolve path |
| CI/CD | **GitHub Actions → ArgoCD on EKS** | GitOps; per-PR ephemeral envs |
| IaC | **Terraform + Helm** | Standard at scale |
| SDK build | **tsup** for ESM/CJS dual output, sub-25 KB gzipped | Browser + Node parity |

### 2.3 Repositories (monorepo via pnpm workspaces)

```
fusion-connectors/
├─ services/
│  ├─ ims-api/                # Public REST API
│  ├─ ims-embed-bff/          # BFF for embed components
│  ├─ ims-resolve-worker/     # Async resolve + sync jobs
│  ├─ ims-merge-relay/        # Outbound Merge proxy
│  └─ ims-webhook-dispatcher/ # Tenant webhook fan-out
├─ apps/
│  └─ admin-portal/           # manage.ims.io (Next.js)
├─ packages/
│  ├─ sdk-js/                 # @fusion/ims-sdk
│  ├─ embed-components/       # <ims-marketplace />, <ims-field-canvas />, etc.
│  ├─ manifest-schema/        # JSON Schema + TS types for Document Manifest
│  ├─ shared-types/           # API types shared across services + SDK
│  ├─ role-engine/            # Role map resolution + permission matrix (pure)
│  └─ db/                     # Drizzle ORM models + migrations
└─ infra/
   ├─ terraform/
   └─ helm/
```

---

## 3. Workstreams

Each workstream has an owner, dependencies, and ordered deliverables. Workstreams run in parallel where dependencies allow.

### WS-1: Platform Foundations
**Owner:** Platform team · **Duration:** Phases 1–2 · **Blocks:** Everything

| # | Deliverable | Notes |
|---|---|---|
| 1.1 | Monorepo + tooling (pnpm, turbo, eslint, prettier, husky) | Day 1 |
| 1.2 | CI pipelines (lint, test, build, vuln scan, SAST) | Required before any merge |
| 1.3 | Local dev stack (docker-compose: postgres, redis, localstack-sqs, kafka) | One-command `make dev` |
| 1.4 | Terraform skeleton: VPC, EKS, RDS, ElastiCache, MSK, S3, KMS, ACM | Two envs first: `dev`, `staging` |
| 1.5 | Deploy pipeline → staging (ArgoCD app-of-apps) | Required before WS-2 ships |
| 1.6 | Observability baseline: OTel collector, Datadog, Sentry, log shipping | Before first prod call |
| 1.7 | Per-PR ephemeral preview env (namespace + DB schema clone) | Quality multiplier |

### WS-2: Identity, Tenants, Role Engine
**Owner:** Platform team · **Depends on:** WS-1 · **Blocks:** WS-3, WS-4, WS-5, WS-6, WS-7

Implements scope sections 3.2, 3.3, 5, 6.1, 6.4, 6.10–6.14.

| # | Deliverable |
|---|---|
| 2.1 | Postgres schema: `tenants`, `tenant_admins`, `orgs`, `org_admins`, `role_maps`, `assignment_audits`, `api_keys` |
| 2.2 | `imsApiKey` issuance + rotation; argon2id hashing; per-tenant DEK in KMS |
| 2.3 | `role-engine` package: pure function `resolveRole(externalRole, roleMap, explicitAssignments) → ImsRole + scopes` |
| 2.4 | JWT signing service (RS256, JWKS endpoint, 15-min TTL, kid rotation every 90 days) |
| 2.5 | `POST /tenants`, `GET/PATCH /tenants/{id}`, `POST /tenants/{id}/rotate-key` |
| 2.6 | `POST /orgs`, `GET /orgs/{id}` |
| 2.7 | `POST /tokens/org-token`, `POST /tokens/user-session` (with scope filtering + role map resolution) |
| 2.8 | Tenant Admin invite + accept flow (`POST /tenants/{id}/admins`, `POST /admins/accept-invite`) |
| 2.9 | Org Admin invite + accept flow (`POST /orgs/{id}/admins`, suspend/revoke) |
| 2.10 | Role Map CRUD (`GET/PUT /tenants/{id}/role-map`) + `POST /role-map/test` simulator |
| 2.11 | Ownership transfer ceremony (two-step email + secondary confirmation) |
| 2.12 | Admin audit log writer (every assignment-state transition emits to Kafka `admin.audit.v1`) |
| 2.13 | Authorization middleware (Fastify decorator) — every route declares `requiredRole + requiredScope` |
| 2.14 | Replay attack protection: JWT `jti` recorded in Redis revocation list on logout/rotate |

**Acceptance:** every permission row in scope §3.2.3 has a passing integration test.

### WS-3: Connector Catalog & Lifecycle (Merge Relay)
**Owner:** Connectors team · **Depends on:** WS-2 · **Blocks:** WS-5, WS-6, WS-7

Implements scope §4.1, §4.2, §4.3, §6.2.3, §6.3, §6.5.

| # | Deliverable |
|---|---|
| 3.1 | Connector catalog table seeded with 24 Merge-supported CRMs (4 tiers from §4.1.2) |
| 3.2 | `GET /connectors` (catalog), `GET /orgs/{id}/connectors` (org status) |
| 3.3 | `POST /orgs/{id}/connectors` enable (USER_LEVEL or ORG_LEVEL) |
| 3.4 | `ims-merge-relay` service: outbound HTTP client with circuit breaker, retry-with-jitter, per-tenant rate limiting (token bucket) |
| 3.5 | Merge Link token issuance: `POST /merge/link-token/org`, `POST /merge/link-token/user` |
| 3.6 | Public-token → account-token exchange + storage in encrypted token vault |
| 3.7 | `PATCH /orgs/{id}/connectors/{id}` (enabledObjects, syncFrequency, allowedRoles) |
| 3.8 | Disconnect with preview (`?force=false`) and execute (`?force=true`) — cascades to user connections, pauses field maps, emits `IMS_CONNECTOR_DISCONNECTED` |
| 3.9 | Manual sync trigger (`POST /sync`) → SQS job → `ims-resolve-worker` |
| 3.10 | Merge webhook receiver (`POST /webhooks/merge`) with signature verification; updates lastSyncAt, emits tenant webhooks |
| 3.11 | TTL purge job: removes cached CRM data within 24 h of disconnect (FR-3.5) |
| 3.12 | Sync state machine: `PENDING_AUTH → ACTIVE → SYNCING → ACTIVE / ERROR / DISCONNECTED` |

### WS-4: User Connections (Personal CRM)
**Owner:** Connectors team · **Depends on:** WS-3 · **Blocks:** WS-7

Implements scope §4.5, §6.6.

| # | Deliverable |
|---|---|
| 4.1 | `user_connections` table (one row per `{imsUserId, crmSlug}`); status `ACTIVE/EXPIRED/REVOKED` |
| 4.2 | `POST /users/{id}/connections` initiates Merge Link or returns `magicLinkUrl` |
| 4.3 | Magic link callback handler — exchanges public token, marks ACTIVE |
| 4.4 | `GET /users/{id}/connections`, `DELETE /users/{id}/connections/{crmSlug}` |
| 4.5 | Token refresh job (Merge handles upstream; we mark `EXPIRED` on 401) |
| 4.6 | Cascade-revocation when org-level connector disconnects |
| 4.7 | `USER_CONNECTED` / `USER_DISCONNECTED` events on Kafka `user.events.v1` |

### WS-5: Field Maps (Three-Layer Mapping)
**Owner:** Data team · **Depends on:** WS-3 · **Blocks:** WS-6, WS-7

Implements scope §4.4, §6.7.

| # | Deliverable |
|---|---|
| 5.1 | Schema: `field_maps`, `field_map_versions`, `field_map_entries` (org × connector scoped) |
| 5.2 | Seed default field map per CRM from Merge Common Models (Contact, Account, Lead, Opportunity, Stage, Note, Task, Engagement) |
| 5.3 | `GET/PUT /orgs/{id}/connectors/{id}/field-map` |
| 5.4 | Per-field config: `displayLabel`, `visible`, `required`, `fallbackValue`, `groupId` |
| 5.5 | Custom field groups CRUD |
| 5.6 | Remote Fields integration via Merge Field Mapping API; coverage % surfacing |
| 5.7 | JMESPath path support for nested fields (powered by `jmespath` lib in resolve worker) |
| 5.8 | Versioning: every save creates an immutable version row; `GET /field-map/versions`, `POST /field-map/rollback/{versionId}` |
| 5.9 | Export/import as JSON; idempotent re-apply |
| 5.10 | Cache invalidation broadcast on save (Redis pub/sub channel `field-map:invalidate`) |

### WS-6: Document Manifest, Canvas, Resolve
**Owner:** Documents team · **Depends on:** WS-2, WS-3, WS-5 · **Blocks:** GA

Implements scope §4.6, §4.7, §6.8, §6.9.

| # | Deliverable |
|---|---|
| 6.1 | `manifest-schema` package: JSON Schema v1.0 + TS types + AJV validator |
| 6.2 | `<ims-field-canvas />` web component: drag-drop, resize, multi-page, picker sidebar |
| 6.3 | Field picker reads field map via embed BFF; respects visibility |
| 6.4 | `manifest:updated` event emission with full payload |
| 6.5 | `POST /manifests/validate` server-side schema + reference check (verifies fieldKey exists in current field map) |
| 6.6 | `POST /resolve` synchronous endpoint with idempotency keys |
| 6.7 | Resolution pipeline (in `ims-resolve-worker`):<br>① load manifest → ② group fields by `{user, connector, objectType, recordId}` → ③ batch fetch via Merge relay → ④ extract via JMESPath → ⑤ apply fallback → ⑥ assemble Resolved Manifest |
| 6.8 | Smart-default context resolver (first active opportunity + linked contact + account) |
| 6.9 | Resolve cache (Redis): key `resolve:{userId}:{crmSlug}:{objectType}:{recordId}`, default TTL 300s, configurable per tenant |
| 6.10 | `previewOnly: true` mode (no audit log, no webhook) |
| 6.11 | Expired-token handling: returns `RESOLUTION_ERROR` with `reconnectUrl` |
| 6.12 | Resolution audit log (Kafka `resolve.audit.v1` → S3 archive after 30 days) |
| 6.13 | Backpressure: per-tenant resolve concurrency limit; 429 with `retryAfterMs` |

### WS-7: Embeddable UI Components & Admin Portal
**Owner:** Frontend team · **Depends on:** WS-2 (for tokens), WS-3 (marketplace), WS-5 (field map UI), WS-6 (canvas)

Implements scope §3.4, §4.1, §4.6, §6.10–6.14.

| # | Deliverable |
|---|---|
| 7.1 | Shared design system package (Tailwind config + Lit base components) |
| 7.2 | `<ims-marketplace />` (orgToken-authed) |
| 7.3 | `<ims-admin-portal />` (orgToken-authed) — connector enable/configure/disconnect, field map editor |
| 7.4 | `<ims-user-connect />` (sessionToken-authed) — Merge Link launcher + status |
| 7.5 | `<ims-field-canvas />` (sessionToken-authed) — see WS-6 |
| 7.6 | `<ims-admin-management />` (Tenant Admin token) — tabs: Tenant Admins, Org Admins, Role Map, Audit Log, Settings |
| 7.7 | Standalone `manage.ims.io` Next.js app — same React internals as `<ims-admin-management />`, served at custom domain with SSO/SAML/OIDC entry points |
| 7.8 | Iframe-fallback rendering for tenants that can't load web components |
| 7.9 | Cross-document `postMessage` event bridge (typed) |
| 7.10 | Component-level Storybook + visual regression (Chromatic) |

### WS-8: SDK (`@fusion/ims-sdk`)
**Owner:** DX team · **Depends on:** stable REST endpoints per workstream

Implements scope §5, §7.

| # | Deliverable |
|---|---|
| 8.1 | Auto-generated typed client from OpenAPI 3.1 spec (single source of truth) |
| 8.2 | Server module (`@fusion/ims-sdk/server`) — uses `imsApiKey`; admin/tenant ops |
| 8.3 | Browser module (`@fusion/ims-sdk/browser`) — uses `orgToken`/`sessionToken`; never accepts apiKey |
| 8.4 | Helper bundles: `tokens`, `connectors`, `fieldMaps`, `manifests`, `resolve`, `admins` |
| 8.5 | Webhook signature verifier helper (`verifyWebhook(body, signature, secret)`) |
| 8.6 | React hooks package (`@fusion/ims-sdk-react`) — `useResolve`, `useFieldMap`, `useUserConnections` |
| 8.7 | Examples repo (Foxit reference integration, generic Next.js app) |
| 8.8 | API parity test: every REST endpoint exercised through the SDK in CI |

### WS-9: Webhooks & Events
**Owner:** Platform team · **Depends on:** WS-3, WS-4, WS-6

| # | Deliverable |
|---|---|
| 9.1 | `ims-webhook-dispatcher` service consuming Kafka topics |
| 9.2 | HMAC-SHA256 signing with per-tenant `webhookSecret` |
| 9.3 | Retry policy: exponential backoff to 24 h; dead-letter to S3 |
| 9.4 | Tenant-facing webhook event catalog (documented + types in SDK) |
| 9.5 | Replay endpoint `POST /webhooks/replay/{eventId}` |

### WS-10: Security, Compliance, Audit
**Owner:** Security · **Depends on:** all

| # | Deliverable |
|---|---|
| 10.1 | Threat model (STRIDE) signed off before Phase 4 |
| 10.2 | Pen test (external) before Phase 5 GA |
| 10.3 | SOC 2 Type I controls in place by GA; Type II audit started |
| 10.4 | Data classification map (PII, secrets, audit data) + retention policy |
| 10.5 | KMS-backed envelope encryption verified for all token vault rows |
| 10.6 | Origin allowlist enforcement on every embed-BFF call |
| 10.7 | CSRF protection on standalone admin portal |
| 10.8 | Bug bounty (private, HackerOne) opens at GA |

### WS-11: Operational Readiness
**Owner:** SRE · **Depends on:** all

| # | Deliverable |
|---|---|
| 11.1 | SLOs published (resolve, token issuance, admin API) |
| 11.2 | Runbooks: token-vault key rotation, Merge outage, tenant suspension, mass disconnect |
| 11.3 | Synthetic monitoring (Datadog) for top 10 critical user journeys |
| 11.4 | Chaos drill: simulated Merge outage, simulated DB failover |
| 11.5 | On-call rotation, paging, escalation matrix |
| 11.6 | Tenant-facing status page (Statuspage.io) |

---

## 4. Phased Roadmap

Six phases over **~32 weeks** to GA, then continuous post-GA hardening.

### Phase 1 — Foundation (Weeks 1–4)
**Exit criteria:** Hello-world API deployable to staging via CI; observability live.

- WS-1.1 → 1.7 complete
- Architecture decision records (ADRs) merged for: monorepo, JWT format, encryption envelope, manifest schema versioning
- Threat model v0 reviewed

### Phase 2 — Identity & Role Engine (Weeks 3–9, overlaps Phase 1 from W3)
**Exit criteria:** Tenant can be registered, orgs created, tokens issued, role map resolves correctly per §3.2.3 matrix.

- WS-2 (all)
- WS-10.1 threat model signed off
- Internal alpha: Foxit integration team can call `POST /tenants` and issue tokens against staging

### Phase 3 — Connectors & User Connections (Weeks 8–16)
**Exit criteria:** Salesforce + HubSpot end-to-end, including admin enable, user connect, manual sync.

- WS-3 (all)
- WS-4 (all)
- Begin WS-7.1, 7.2, 7.4 (marketplace + user-connect components)
- First Merge Link flow runs in staging with real Salesforce sandbox

### Phase 4 — Field Maps, Manifest, Resolve (Weeks 14–24)
**Exit criteria:** A document with 10 placeholder fields can be resolved end-to-end against Salesforce + HubSpot in < 2 s p95.

- WS-5 (all)
- WS-6 (all)
- WS-7.3, 7.5 (admin portal connector UI, field canvas)
- WS-8 SDK alpha (resolve + fieldMaps + tokens helpers complete)
- WS-9 webhooks v1
- Performance benchmarking: synthetic 50 RPS resolve test

### Phase 5 — Admin Management Surface & Hardening (Weeks 22–30)
**Exit criteria:** Standalone `manage.ims.io` live; embeddable `<ims-admin-management />` ships; all 24 launch CRMs configured (8 fully tested, 16 in beta).

- WS-7.6, 7.7 (admin management UI both forms)
- WS-2.10, 2.11 polish (role map editor, ownership transfer)
- WS-8 SDK 1.0 candidate
- WS-10 pen test executed; findings remediated
- WS-11 runbooks, SLOs, on-call live
- Closed beta with 3 design partners; bug bash

### Phase 6 — GA & Post-Launch (Weeks 30–32+)
**Exit criteria:** Production traffic from 3 tenants; uptime SLO trending; bug bounty open.

- Production cutover; canary by tenant
- Status page goes public
- Marketing-ready docs portal
- Post-GA backlog grooming for v1.1 (write-back, more CRMs, mobile SDK)

### 4.1 Sprint Calendar (2-week sprints)

| Sprint | Phase | Focus |
|---|---|---|
| S1 | 1 | Repo, CI, IaC skeleton |
| S2 | 1→2 | Staging deploy, identity schema |
| S3 | 2 | Tenants, orgs, JWT, role engine |
| S4 | 2 | Tokens, role map, admin invites |
| S5 | 3 | Merge relay, connector catalog, enable flow |
| S6 | 3 | Org-level Merge Link, sync state machine |
| S7 | 3 | User connections, magic link |
| S8 | 3→4 | Marketplace + user-connect components, field map schema |
| S9 | 4 | Field map CRUD, versioning, defaults |
| S10 | 4 | Manifest schema, canvas component |
| S11 | 4 | Resolve pipeline + cache + audit |
| S12 | 4→5 | SDK alpha, webhooks v1 |
| S13 | 5 | Admin management UI (both forms) |
| S14 | 5 | Pen test remediation, perf hardening |
| S15 | 5 | Closed beta, bug bash, runbooks |
| S16 | 6 | GA cutover + canary |

---

## 5. Data Model (initial)

Postgres tables (PK in **bold**, FK indicated). Multi-tenant rows always include `tenant_id` for partition keys / row-level security.

```
tenants( **id**, name, contact_email, webhook_url, webhook_secret_kid,
         allowed_origins[], allowed_crm_slugs[], status, owner_user_id,
         created_at, updated_at )

api_keys( **id**, tenant_id→tenants, hash, last_used_at, rotated_at,
          revoked_at )

tenant_admins( **id**, tenant_id→tenants, email, external_user_id,
               state(PENDING|ACTIVE|SUSPENDED|REVOKED),
               invited_by, invited_at, accepted_at )

orgs( **id**, tenant_id→tenants, external_org_id, name, status,
      created_at )
      UNIQUE(tenant_id, external_org_id)

org_admins( **id**, org_id→orgs, tenant_id, email, external_user_id,
            state, invited_by, … )

role_maps( **tenant_id**, mappings(jsonb), default_role, allow_org_admin_self_assign,
           updated_at, updated_by )

connectors_catalog( **crm_slug**, name, tier, supported_objects[],
                    supported_operations[], auth_method, logo_url )

org_connectors( **id**, org_id, tenant_id, crm_slug, connection_mode,
                status(PENDING_AUTH|ACTIVE|SYNCING|ERROR|DISCONNECTED),
                enabled_objects[], sync_frequency, allowed_roles[],
                merge_account_token_kid, merge_account_token_ciphertext,
                last_sync_at, last_sync_error, created_at )

user_connections( **id**, ims_user_id, org_id, tenant_id, crm_slug,
                  status(ACTIVE|EXPIRED|REVOKED),
                  merge_account_token_kid, merge_account_token_ciphertext,
                  connected_at, last_sync_at )
                  UNIQUE(ims_user_id, crm_slug)

field_maps( **id**, org_id, connector_id, current_version_id, … )

field_map_versions( **id**, field_map_id, version_number, entries(jsonb),
                    created_at, created_by )

manifests( **id**, tenant_id, org_id, document_id, version, schema(jsonb),
           created_at, created_by )

resolve_audits( **id**, tenant_id, org_id, ims_user_id, manifest_id,
                fields_resolved, fields_failed, latency_ms, created_at )

assignment_audits( **id**, tenant_id, actor_user_id, target_user_id,
                   action(ASSIGN|REVOKE|SUSPEND|REINSTATE|TRANSFER),
                   role, org_id?, created_at )
```

Row-level security policies on all `tenant_id`-scoped tables — enforced at the DB even if app-layer auth has a bug.

---

## 6. API Contract & Versioning

- Source of truth: `openapi/ims-v1.yaml` (OpenAPI 3.1) committed to monorepo.
- SDK is generated from the spec; drift check in CI fails the build.
- Breaking changes require `/v2` prefix; never alter `/v1` semantics.
- Deprecation policy: 12-month sunset window with `Sunset` and `Deprecation` HTTP headers.
- Every endpoint declares its required role + scopes in the OpenAPI extension `x-ims-auth`; the auth middleware enforces it from the same source.

---

## 7. Security & Compliance Plan

| Area | Implementation |
|---|---|
| Secrets | AWS Secrets Manager + KMS; no secrets in env vars in pods (CSI driver) |
| Token vault | AES-256-GCM, per-tenant DEK wrapped by KMS CMK; nightly key inventory |
| `imsApiKey` storage | argon2id hash; we cannot recover the plaintext |
| JWTs | RS256, JWKS served from `api.ims.io/.well-known/jwks.json`; kid rotation 90d |
| Origin enforcement | Embed BFF rejects any `Origin` not in `tenants.allowed_origins` |
| Webhook signing | HMAC-SHA256, `t=` timestamp + `v1=` signature; reject > 5 min skew |
| Audit logs | Append-only, S3 Object Lock (compliance mode), 7-year retention for admin events |
| PII handling | CRM data never persisted beyond resolve TTL; documented in privacy notice |
| Compliance | SOC 2 Type I at GA, Type II within 12 months; GDPR + CCPA DPAs |
| Secure SDLC | Signed commits, branch protection, mandatory review, SCA + SAST gates, dependency pinning |

---

## 8. Testing Strategy

| Layer | Tools | Coverage Bar |
|---|---|---|
| Unit | Vitest | 85% statements on `role-engine`, resolve pipeline, manifest validator |
| Integration | Vitest + Testcontainers (Postgres, Redis, LocalStack) | Every REST endpoint × every role from §3.2.3 |
| Contract | Pact (consumer = SDK, provider = ims-api) | Every endpoint |
| E2E | Playwright | Top 12 user journeys (admin portal + embed components against staging) |
| Visual regression | Chromatic | All Storybook stories |
| Performance | k6 | Resolve p95 < 800 ms warm, < 2.5 s cold @ 100 RPS sustained |
| Security | OWASP ZAP (CI), Snyk, GitHub CodeQL | No high/critical at release |
| Chaos | Manual game day quarterly | Merge outage, DB failover, Redis loss, single-AZ loss |

CI gates: every PR must pass lint, unit, integration, contract, SAST, and a synthetic resolve check against an ephemeral preview env.

---

## 9. Observability

- **Tracing:** OTel spans across `ims-api → merge-relay → external Merge`; trace ID propagated to webhook payloads.
- **Metrics:** RED (Rate, Errors, Duration) per endpoint; USE for queues and DB.
- **Logging:** Structured JSON; correlation ID = `requestId` returned in error envelope (§5.4).
- **SLO dashboards:** one per service; alerting on burn rate (1h fast, 6h slow).
- **Tenant-scoped views:** Datadog facets on `tenant_id` so SRE can scope investigations.

---

## 10. Performance Targets

| Operation | Target p95 | Notes |
|---|---|---|
| Issue org/session token | < 120 ms | Pure DB + JWT sign |
| List connectors | < 200 ms | Cached catalog |
| Enable connector | < 600 ms | DB write + Merge Link prep |
| Resolve (warm cache) | < 800 ms | Cache hit per field |
| Resolve (cold) | < 2.5 s | One Merge round-trip per object type |
| Webhook delivery (first attempt) | < 5 s after event | At-least-once |

---

## 11. Risks & Mitigations

| Risk | Impact | Likelihood | Mitigation |
|---|---|---|---|
| Merge.dev outage | Resolve fails for all tenants | Med | Circuit breaker, cached fallback, tenant-visible status, "soft-fail" mode using last-known values for non-required fields |
| Role-map misconfiguration grants too much access | Privilege escalation | Med | `POST /role-map/test` simulator required before save; audit log; explicit assignment override; canary on one org first |
| Token leakage at tenant frontend | Cross-org data leakage | Low | Short TTL (15 min), origin allowlist, `jti` revocation list, no apiKey in browser |
| Schema drift between SDK and API | Tenant integration breaks | Med | Single OpenAPI source; CI drift check; semantic versioning |
| Merge Common Model coverage gaps | Tenants need fields Merge doesn't expose | High | Remote Fields + JMESPath in resolve worker; documented coverage % per CRM |
| Resolve cache poisoning across users | Wrong data on document | Low (high impact) | Cache key always includes `userId`; integration test enforces |
| Multi-tenant noisy neighbor | Latency for all from one heavy tenant | Med | Per-tenant rate limits + concurrency caps; isolated SQS queues |
| Compliance slip (SOC 2) | Sales blocker | Med | Controls embedded in Phase 1; auditor engaged by Phase 4 |

---

## 12. Staffing

Indicative team for the 32-week plan (FTE = full-time engineer):

| Function | FTEs | Phases |
|---|---|---|
| Platform / API | 3 | All |
| Connectors / Merge | 2 | 2–6 |
| Documents / Resolve | 2 | 3–6 |
| Frontend (components + portal) | 3 | 2–6 |
| DX / SDK | 1 | 3–6 |
| SRE / Infra | 2 | All |
| Security | 1 | 1, 4–6 |
| QA / Test eng | 2 | 2–6 |
| Eng Manager | 1 | All |
| Product Manager | 1 | All |
| Tech Writer | 0.5 | 4–6 |

**Total:** ~17.5 FTE peak.

---

## 13. RACI (top-level)

| Activity | Eng Lead | PM | SRE | Security | Tenants (Foxit) |
|---|:---:|:---:|:---:|:---:|:---:|
| Architecture decisions | A | C | C | C | I |
| API contract changes | R | A | I | I | C |
| Role engine logic | A | C | I | R | I |
| Merge integration | R | C | I | I | I |
| Pen test scope | C | I | C | A | I |
| GA cutover | R | A | R | C | C |
| Tenant onboarding | C | R | I | I | A |

---

## 14. Definition of Done — GA

- [ ] All FRs in scope §4.1–4.7 implemented and verified by integration tests
- [ ] Permission matrix §3.2.3 fully covered by automated tests
- [ ] All endpoints in §6 and SDK methods in §7 shipped and documented
- [ ] Standalone `manage.ims.io` and `<ims-admin-management />` both deployed
- [ ] 8 launch CRMs verified end-to-end against real sandboxes (SF, HubSpot, MS Dynamics, Zoho, Pipedrive, Copper, Close, Insightly)
- [ ] SLOs published; 30 days of staging traffic meeting targets
- [ ] Pen test findings: 0 high/critical open; mediums tracked
- [ ] SOC 2 Type I report issued
- [ ] Runbooks reviewed in a tabletop exercise
- [ ] Three design-partner tenants in production with live traffic
- [ ] Status page public; on-call rotation staffed; bug bounty open

---

## 15. Open Questions / Decisions Needed Before Phase 4

1. Do we ship a scoped `adminToken` in v1, or stay with `imsApiKey` for all server-side admin calls? (Scope §16 marks it as future — recommend deferring.)
2. Resolve cache TTL default — confirm 5 min (FR-7.6) is acceptable for top tenant; some may want sub-minute for live deals.
3. Webhook delivery semantics — at-least-once with idempotency keys (recommend) vs. exactly-once via dedupe store?
4. Region strategy — single-region (us-east-1) at GA, or dual-region active-passive? Affects Phase 1 IaC.
5. SSO/SAML for `manage.ims.io` — Tenant Owner-only at GA, or all admin levels?
6. Do we publish the OpenAPI spec publicly at GA, or behind tenant auth?

---

## 16. Companion Deliverables Tracked Separately

- **Merge.dev API surface mapping** → `merge_dev_apis.md` (in progress; pending fetch from Merge docs)
- **OpenAPI spec** → `openapi/ims-v1.yaml`
- **Threat model** → `security/threat-model.md`
- **Runbooks** → `ops/runbooks/`
- **Architecture Decision Records** → `docs/adr/NNNN-*.md`

---

*End of plan. This document is a living artifact — update it at each phase exit and record material deviations as ADRs.*
