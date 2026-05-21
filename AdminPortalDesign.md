# Admin Portal — Design Plan

**Date:** 2026-05-12
**Author:** AI-assisted design session (Claude Sonnet 4.6)
**Status:** Draft — pending engineering review

**Context:**
This document describes how the Admin Portal UI and backend should be designed and structured. It is derived from the requirements across:
- `FusionConnectorArchitecture.md` — system architecture, auth model, role hierarchy, data flows
- `TenantOnboarding.md` — tenant provisioning, role map config, webhook setup, error reference
- `PLAN_AND_SCOPE 1.md` — full feature scope, permission matrix, admin management requirements (v1.2)
- `detailedimpplan.md` — workstream breakdown, CQRS task list, phased roadmap

All backend code follows the **DDD + Hexagonal Architecture + CQRS** patterns defined in `AGENTS.md`.

---

## Table of Contents

1. [Overview](#1-overview)
2. [Backend — Domain Layer](#2-backend--domain-layer)
3. [Backend — Application Layer](#3-backend--application-layer)
4. [Backend — Infrastructure Layer](#4-backend--infrastructure-layer)
5. [Frontend — Standalone Portal](#5-frontend--standalone-portal)
6. [Frontend — Embeddable Component](#6-frontend--embeddable-component)
7. [Request Flow](#7-request-flow)
8. [Out of Scope (v1)](#8-out-of-scope-v1)

---

## 1. Overview

The Admin Portal has two surfaces that share one backend:

| Surface | Technology | Auth |
|---|---|---|
| Standalone portal (`manage.ims.io`) | Next.js 15, React 19, Tailwind CSS, SSR | SAML / OIDC / SSO |
| Embeddable component (`<ims-admin-management />`) | Lit web component + typed React adapters | Tenant Admin JWT passed as prop |

Both surfaces call the same REST API endpoints. The backend is implemented as part of the existing Fusion Connector service, following the same three-layer hexagonal structure.

**Role hierarchy enforced throughout:**
```
TENANT_OWNER  (weight 40) — full control; only role that can rotate API key or transfer ownership
TENANT_ADMIN  (weight 30) — manages all orgs; cannot assign other Tenant Admins
ORG_ADMIN     (weight 20) — manages one org only; cannot create orgs or modify role maps
ORG_USER      (weight 10) — resolves manifests; connects personal CRM
```

---

## 2. Backend — Domain Layer

**Location:** `src/main/java/com/foxit/fusion/files/domain/`

Pure Java — zero Spring annotations. No framework coupling at this layer.

### 2.1 Models (`domain/model/`)

| Class | Key Fields |
|---|---|
| `Tenant` | id, name, contactEmail, status, webhookUrl |
| `Org` | id, tenantId, externalOrgId, name, status |
| `RoleMap` | tenantId, mappings `Map<String,ImsRole>`, defaultRole, allowOrgAdminSelfAssign |
| `AdminUser` | id, tenantId, orgId (nullable), email, externalUserId, state, role |
| `AuditEntry` | id, tenantId, actorUserId, action, targetUserId, orgId (nullable), createdAt |
| `ImsRole` | enum: TENANT_OWNER(40), TENANT_ADMIN(30), ORG_ADMIN(20), ORG_USER(10) |
| `AdminState` | enum: PENDING, ACTIVE, SUSPENDED, REVOKED |

### 2.2 Repository Interfaces (`domain/repository/`)

| Interface | Key Methods |
|---|---|
| `TenantRepository` | findById, save, existsByName |
| `OrgRepository` | findById, findAllByTenantId, save |
| `RoleMapRepository` | findByTenantId, save |
| `AdminUserRepository` | findById, findAllByTenantId, findAllByOrgId, save |
| `AuditEntryRepository` | findAllByTenantId, findAllByOrgId, save |

### 2.3 Domain Events (`domain/event/`)

- `TenantCreatedEvent`
- `AdminInvitedEvent`
- `AdminRoleChangedEvent` — covers ASSIGN / REVOKE / SUSPEND / REINSTATE transitions
- `OrgCreatedEvent`
- `RoleMapUpdatedEvent`
- `OwnershipTransferInitiatedEvent`

### 2.4 Ports (`domain/port/`)

| Port Interface | Responsibility |
|---|---|
| `AdminNotificationPort` | `sendInviteEmail(AdminUser, inviteToken)` |
| `ApiKeyHashingPort` | `hash(rawKey): String` · `verify(rawKey, hash): boolean` |
| `TokenIssuerPort` | `issueOrgToken(orgId, tenantId): String` · `issueUserSessionToken(userId, orgId, externalRole): String` |
| `RoleResolverPort` | `resolveRole(externalRole, RoleMap): ImsRole` |

---

## 3. Backend — Application Layer

**Location:** `src/main/java/com/foxit/fusion/files/application/`

Each user action maps to exactly one Command or Query handler. No generic services.

**Key rule:** `accountId` (tenantId) and `organizationId` (orgId) are extracted from request headers in the controller and passed into the command — never fetched inside a handler.

### 3.1 Commands → Handlers → Responses

| Command | Handler | Response | Notes |
|---|---|---|---|
| `CreateTenantCommand` | `CreateTenantCommandHandler` | `CreateTenantResponse` | Raw API key returned once only |
| `UpdateTenantCommand` | `UpdateTenantCommandHandler` | `UpdateTenantResponse` | |
| `RotateApiKeyCommand` | `RotateApiKeyCommandHandler` | `RotateApiKeyResponse` | Old key invalidated immediately |
| `CreateOrgCommand` | `CreateOrgCommandHandler` | `CreateOrgResponse` | Enforces UNIQUE(tenantId, externalOrgId) |
| `InviteTenantAdminCommand` | `InviteTenantAdminCommandHandler` | `InviteAdminResponse` | Sends invite email via port |
| `AcceptAdminInviteCommand` | `AcceptAdminInviteCommandHandler` | `AcceptInviteResponse` | PENDING → ACTIVE |
| `RevokeAdminCommand` | `RevokeAdminCommandHandler` | `RevokeAdminResponse` | |
| `SuspendAdminCommand` | `SuspendAdminCommandHandler` | `SuspendAdminResponse` | |
| `ReinstateAdminCommand` | `ReinstateAdminCommandHandler` | `ReinstateAdminResponse` | SUSPENDED → ACTIVE |
| `UpdateRoleMapCommand` | `UpdateRoleMapCommandHandler` | `UpdateRoleMapResponse` | Rejects mapping to TENANT_OWNER |
| `InitiateOwnershipTransferCommand` | `InitiateOwnershipTransferCommandHandler` | `OwnershipTransferResponse` | Step 1 of 2 |
| `ConfirmOwnershipTransferCommand` | `ConfirmOwnershipTransferCommandHandler` | `OwnershipTransferResponse` | Step 2 of 2 |
| `IssueOrgTokenCommand` | `IssueOrgTokenCommandHandler` | `OrgTokenResponse` | 24h TTL |
| `IssueUserSessionTokenCommand` | `IssueUserSessionTokenCommandHandler` | `UserSessionTokenResponse` | 1h TTL; role resolved via role map |

### 3.2 Queries → Handlers → Responses

| Query | Handler | Response |
|---|---|---|
| `GetTenantQuery` | `GetTenantQueryHandler` | `TenantResponse` |
| `ListOrgsQuery` | `ListOrgsQueryHandler` | `ListOrgsResponse` |
| `GetOrgQuery` | `GetOrgQueryHandler` | `OrgResponse` |
| `ListTenantAdminsQuery` | `ListTenantAdminsQueryHandler` | `ListAdminsResponse` |
| `ListOrgAdminsQuery` | `ListOrgAdminsQueryHandler` | `ListAdminsResponse` |
| `GetRoleMapQuery` | `GetRoleMapQueryHandler` | `RoleMapResponse` |
| `TestRoleMapQuery` | `TestRoleMapQueryHandler` | `TestRoleMapResponse` (resolvedRole, source) |
| `ListAuditEntriesQuery` | `ListAuditEntriesQueryHandler` | `ListAuditEntriesResponse` |

### 3.3 Event Listeners (`application/eventlistener/`)

| Listener | Trigger | Action |
|---|---|---|
| `AdminInviteEventListener` | `AdminInvitedEvent` | Calls `AdminNotificationPort.sendInviteEmail()` |
| `AuditWriterEventListener` | Any `AdminRoleChangedEvent` | Writes `AuditEntry` to DB |

### 3.4 Domain Exceptions (`application/exceptionhandler/`)

| Exception | HTTP Status | Cause |
|---|---|---|
| `TenantNotFoundException` | 404 | Tenant ID not found |
| `OrgNotFoundException` | 404 | Org ID not found |
| `AdminNotFoundException` | 404 | Admin user not found |
| `DuplicateOrgException` | 409 | UNIQUE(tenantId, externalOrgId) violation |
| `RoleEscalationException` | 403 | Role map attempts to assign TENANT_OWNER |
| `InsufficientRoleException` | 403 | Caller role weight below required threshold |
| `InvalidInviteTokenException` | 400 | Invite token expired or not found |
| `OwnershipTransferPendingException` | 422 | Second transfer initiated before first confirmed |

Global `@ControllerAdvice` maps each exception to the standard error envelope:
```json
{
  "error": {
    "code": "NOT_FOUND",
    "message": "Tenant 'tenant_xxx' not found.",
    "requestId": "req_Kx9mT...",
    "docsUrl": "https://docs.ims.io/errors/NOT_FOUND"
  }
}
```

---

## 4. Backend — Infrastructure Layer

**Location:** `src/main/java/com/foxit/fusion/files/infrastructure/`

### 4.1 REST Controllers (`infrastructure/controller/`)

| Controller | Endpoints |
|---|---|
| `TenantController` | `POST /api/v1/tenants` · `GET /api/v1/tenants/{id}` · `PATCH /api/v1/tenants/{id}` · `POST /api/v1/tenants/{id}/rotate-key` |
| `OrgController` | `POST /api/v1/orgs` · `GET /api/v1/orgs/{id}` |
| `AdminController` | `POST /api/v1/tenants/{id}/admins` · `POST /api/v1/admins/accept-invite` · `POST /api/v1/orgs/{id}/admins` · `PATCH /api/v1/admins/{id}` · `DELETE /api/v1/admins/{id}` |
| `RoleMapController` | `GET /api/v1/tenants/{id}/role-map` · `PUT /api/v1/tenants/{id}/role-map` · `POST /api/v1/tenants/{id}/role-map/test` |
| `TokenController` | `POST /api/v1/tokens/org-token` · `POST /api/v1/tokens/user-session` |
| `AuditController` | `GET /api/v1/tenants/{id}/audit` · `GET /api/v1/orgs/{id}/audit` |

Each controller is thin: extract headers → build command/query → call handler → return response.

### 4.2 JPA Entities + Mappers (`infrastructure/entity/`)

| Entity | Notes |
|---|---|
| `TenantEntity` | Maps to `tenants` table |
| `OrgEntity` | Maps to `orgs` table; UNIQUE(tenant_id, external_org_id) |
| `ApiKeyEntity` | Stores argon2id **hash only** — plaintext never persisted |
| `AdminUserEntity` | Maps to `admin_users` table |
| `RoleMapEntity` | Stores mappings as JSONB column |
| `AuditEntryEntity` | Append-only; no UPDATE or DELETE allowed |

Each entity has a corresponding `*Mapper` class that converts to/from the domain model.

### 4.3 Repository Implementations (`infrastructure/repository/`)

| Implementation | Interface |
|---|---|
| `PostgresTenantRepository` | `implements TenantRepository` |
| `PostgresOrgRepository` | `implements OrgRepository` |
| `PostgresAdminUserRepository` | `implements AdminUserRepository` |
| `PostgresRoleMapRepository` | `implements RoleMapRepository` |
| `PostgresAuditEntryRepository` | `implements AuditEntryRepository` |

### 4.4 Port Adapters (`infrastructure/adapter/`)

| Adapter | Port Implemented | Detail |
|---|---|---|
| `ArgonApiKeyHashingAdapter` | `ApiKeyHashingPort` | argon2id (memoryCost 64MB, t=3, p=1) |
| `JwtTokenIssuerAdapter` | `TokenIssuerPort` | HS256 JWT signing; `jti` written to Redis revocation list on rotation |
| `RoleEngineAdapter` | `RoleResolverPort` | Delegates to `@fusion/role-engine` package |
| `SmtpAdminNotificationAdapter` | `AdminNotificationPort` | Invite email dispatch via SMTP / SES |

### 4.5 Database Migrations (`infrastructure/liquibase/`)

```
001_create_tenants.sql
002_create_api_keys.sql
003_create_orgs.sql
004_create_admin_users.sql
005_create_role_maps.sql
006_create_audit_entries.sql
```

All tables include `tenant_id` column for multi-tenant row-level isolation. All foreign keys cascade DELETE.

### 4.6 Security

- All endpoints protected via `@PreAuthorize("hasAuthority('PERM_*')")`
- Headers `x-account-id` (tenantId) and `x-organization-id` (orgId) injected by API Gateway; extracted in controllers
- Permission constants:

| Permission | Required for |
|---|---|
| `PERM_TENANT_MANAGE` | Create/update tenant, rotate API key, ownership transfer |
| `PERM_ORG_MANAGE` | Create org, invite/revoke Org Admins |
| `PERM_ROLE_MAP_WRITE` | PUT /role-map |
| `PERM_AUDIT_READ` | GET /audit endpoints |

---

## 5. Frontend — Standalone Portal

**App:** `manage.ims.io`
**Stack:** Next.js 15, React 19, Tailwind CSS
**Auth:** SAML / OIDC / SSO login; session stored server-side

### 5.1 Page Structure

```
/login                          SAML/OIDC/SSO entry point

/dashboard                      Tenant health summary:
                                  • org count
                                  • active connector count
                                  • recent audit events (last 10)

/tenants/[tenantId]             Tenant detail:
                                  • name, contactEmail, status
                                  • API key rotation button (TENANT_OWNER only)
                                  • webhook URL + secret config

/orgs                           List all orgs (TENANT_ADMIN+ view)
/orgs/[orgId]                   Org detail:
                                  • active connectors
                                  • field map versions
                                  • assigned Org Admins

/admins/tenant                  Tenant Admin management (TENANT_OWNER only):
                                  • list all Tenant Admins + state
                                  • invite, revoke, suspend, reinstate

/admins/org/[orgId]             Org Admin management (TENANT_ADMIN+):
                                  • list Org Admins for this org
                                  • invite, revoke, suspend, reinstate

/role-map                       Role Map editor:
                                  • key-value pairs (externalRole → ImsRole)
                                  • defaultRole selector
                                  • live test simulator (enter role → see resolved ImsRole)

/audit                          Tenant-wide audit log:
                                  • filterable by actor, action, date range

/audit/[orgId]                  Org-scoped audit log

/settings/ownership             Two-step ownership transfer:
                                  • Step 1: nominate new owner (TENANT_OWNER only)
                                  • Step 2: confirm via secondary email verification

/settings/webhooks              Webhook config:
                                  • webhook URL
                                  • secret rotation
                                  • test payload sender
```

### 5.2 Data Fetching Rules

- **Server Components** for all initial page loads (SSR) — data fetched server-side before render
- **Client Components** only for interactive elements: role map editor, invite modals, token tester
- All API calls go through `@fusion/ims-sdk/server` (server module) — `imsApiKey` is never sent to the browser
- Session tokens stored in httpOnly cookies; refreshed via re-issue on 401

---

## 6. Frontend — Embeddable Component

**Component:** `<ims-admin-management />`
**Stack:** Lit web component with typed React adapters (framework-agnostic for tenants)

### 6.1 Tab Structure

| Tab | Accessible by | Content |
|---|---|---|
| **Tenant Admins** | TENANT_OWNER | List all Tenant Admins; invite, revoke, suspend, reinstate |
| **Org Admins** | TENANT_ADMIN+ | List Org Admins per org; invite, revoke, suspend, reinstate |
| **Role Map** | TENANT_ADMIN+ | Key-value editor for external role → ImsRole mapping; live test simulator |
| **Audit Log** | TENANT_ADMIN+ | Filterable table: actor, action, date range, org filter |
| **Settings** | TENANT_OWNER | Webhook URL + secret config; API key rotation button |

### 6.2 Auth & Integration Rules

- Accepts a Tenant Admin JWT via component prop — `imsApiKey` is **never** passed to the component
- Tabs are conditionally rendered based on the role encoded in the JWT
- Emits typed `postMessage` events to the host page for actions requiring host-side navigation:
  - `ims:ownership-transfer-complete` → host redirects to login
  - `ims:api-key-rotated` → host updates stored key
- Iframe-fallback rendering available for tenants that cannot load web components

---

## 7. Request Flow

```
Browser (manage.ims.io or <ims-admin-management />)
    │
    │  HTTPS + Bearer JWT (Tenant Admin token)
    │  Headers: x-account-id (tenantId), x-organization-id (orgId)
    ▼
Controller (TenantController / RoleMapController / AuditController / …)
    │  Extracts headers → builds immutable Command or Query
    ▼
CommandHandler / QueryHandler
    │  Pure business logic — talks only to domain interfaces
    ▼
Domain Repository interfaces / Port interfaces
    │
    ├── PostgresTenantRepository      → PostgreSQL (via JPA)
    ├── PostgresAuditEntryRepository  → PostgreSQL (via JPA)
    ├── ArgonApiKeyHashingAdapter     → argon2id
    ├── JwtTokenIssuerAdapter         → HS256 JWT + Redis jti revocation
    ├── RoleEngineAdapter             → role-engine package
    └── SmtpAdminNotificationAdapter  → SMTP / AWS SES (invite emails)
```

Domain events emitted by handlers are published to Kafka topic `admin.audit.v1` and consumed by `AuditWriterEventListener` and `AdminInviteEventListener`.

---

## 8. Out of Scope (v1)

- Self-serve tenant signup UI — tenants onboard via API + sales-assisted process only
- Org User management UI — Org Users are established implicitly via `sessionToken` issuance; no admin UI needed
- Mobile-native admin surface — web only
- CRM write-back from the admin portal — resolves are read-only at GA
- Non-CRM categories (HRIS, Ticketing, ATS) — deferred per scope doc Section 16
