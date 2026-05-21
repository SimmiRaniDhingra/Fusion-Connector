# Fusion IMS — Connector Control Center
## Development Log & Setup Guide

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Tech Stack](#2-tech-stack)
3. [Repository Structure](#3-repository-structure)
4. [Local Development Setup](#4-local-development-setup)
5. [Database Schema](#5-database-schema)
6. [Backend — What We Built](#6-backend--what-we-built)
7. [Frontend — What We Built](#7-frontend--what-we-built)
8. [Authentication Flow](#8-authentication-flow)
9. [API Reference](#9-api-reference)
10. [Known Issues & Fixes Applied](#10-known-issues--fixes-applied)
11. [New Features Added (Session 2 — 2026-05-20)](#11-new-features-added-session-2--2026-05-20)
12. [Known Issues & Fixes Applied (Session 2)](#12-known-issues--fixes-applied)
13. [Local Dev Credentials](#13-local-dev-credentials)

---

## 1. Project Overview

Fusion IMS (Integration Management System) is a multi-tenant platform that allows SaaS companies (tenants) to manage CRM connector integrations for their customers (organizations). 

The **Connector Control Center** is the admin portal where tenants can:
- Browse a catalog of 24 CRM connectors
- Enable connectors per organization
- Manage field maps between IMS fields and CRM fields
- View audit logs and role mappings

---

## 2. Tech Stack

### Backend (`admin-portal-api`)
| Layer | Technology |
|-------|-----------|
| Language | Java 17 |
| Framework | Spring Boot 3.3.5 |
| Architecture | DDD + Hexagonal (Ports & Adapters) + CQRS |
| ORM | Spring Data JPA + Hibernate 6 |
| Database | PostgreSQL 15 (via Docker) |
| Migrations | Liquibase |
| Cache | Redis |
| Security | Spring Security + JWT (JJWT) |
| Build | Gradle 8.7 |
| Container | Docker (multi-stage build) |

### Frontend (`fusion-ims/apps/admin-portal`)
| Layer | Technology |
|-------|-----------|
| Framework | Next.js 14 (App Router) |
| Language | TypeScript |
| Styling | Tailwind CSS |
| Package Manager | pnpm |
| Auth | Cookie-based session + localStorage |

---

## 3. Repository Structure

```
FusionConnectors/
├── admin-portal-api/                  # Spring Boot backend
│   ├── src/main/java/com/foxit/fusion/adminportal/
│   │   ├── domain/
│   │   │   ├── model/                 # Domain records (ConnectorCatalog, OrgConnector, FieldMap, etc.)
│   │   │   └── repository/            # Repository interfaces (ports)
│   │   ├── application/
│   │   │   ├── command/               # CQRS write side (Enable, Update, Save commands)
│   │   │   └── query/                 # CQRS read side (List, Get queries)
│   │   └── infrastructure/
│   │       ├── config/                # SecurityConfig, AppConfig
│   │       ├── entity/                # JPA entities
│   │       ├── repository/            # Postgres repository adapters
│   │       └── web/                   # REST controllers + DTOs
│   └── src/main/resources/
│       └── liquibase/changelogs/      # DB migration SQL files (001–010)
│
└── fusion-ims/apps/admin-portal/      # Next.js frontend
    └── src/
        ├── app/
        │   ├── dashboard/             # All dashboard pages
        │   │   ├── page.tsx           # Overview
        │   │   ├── connectors/        # Connector Control Center
        │   │   ├── orgs/              # Organizations + org detail
        │   │   ├── role-map/          # Role mapping
        │   │   ├── audit/             # Audit logs
        │   │   └── settings/          # Tenant settings
        │   └── login/page.tsx         # Login page
        ├── components/
        │   ├── Sidebar.tsx
        │   └── AuthGuard.tsx
        ├── lib/
        │   ├── api.ts                 # All API call functions
        │   ├── auth.ts                # Credential storage + cookie management
        │   ├── mockData.ts            # Fallback mock data (demo mode only)
        │   └── utils.ts
        └── middleware.ts              # Next.js route protection
```

---

## 4. Local Development Setup

### Prerequisites
- Docker Desktop
- Java 17+
- Node.js 18+
- pnpm

### Step 1 — Start Docker services

```bash
cd admin-portal-api
docker compose up -d
```

This starts:
- PostgreSQL on port `5432` (database: `fusion_connectors`)
- Redis on port `6380`
- LocalStack on port `4566`
- Spring Boot API on port `8080`

### Step 2 — Verify backend is running

```bash
curl http://localhost:8080/actuator/health
# Expected: {"status":"UP"}
```

### Step 3 — Start the frontend

```bash
cd fusion-ims/apps/admin-portal
pnpm install
pnpm dev
```

Frontend runs at **http://localhost:3000**

### Step 4 — Sign in

Navigate to http://localhost:3000 — you will be redirected to `/login`.

| Field | Value |
|-------|-------|
| **Tenant ID** | `ten-foxit-0001` *(pre-filled automatically)* |
| **API Key** | `dev` *(any non-empty string works in local mode)* |

> **Why any key works locally:** The backend container runs with `FUSION_SECURITY_ENABLED=false`, which disables JWT validation. The frontend detects non-JWT keys and omits the `Authorization` header, sending only `x-account-id` which is all the backend needs for tenant scoping.

### Step 5 — Rebuilding the backend after code changes

```bash
cd admin-portal-api

# Build new Docker image
docker build -t admin-portal-api:latest .

# Force-recreate the container (IMPORTANT: do NOT use docker restart — it uses the old image)
docker compose up -d --force-recreate app
```

---

## 5. Database Schema

Database: `fusion_connectors` (PostgreSQL)

### Tables

| Table | Purpose |
|-------|---------|
| `tenants` | Multi-tenant root — one row per SaaS company |
| `api_keys` | Hashed API keys per tenant |
| `orgs` | Customer organizations within a tenant |
| `role_maps` | External role → IMS role mappings |
| `audit_entries` | Immutable activity log |
| `admin_users` | Admin portal users |
| `connector_catalog` | Master list of 24 supported CRMs |
| `org_connectors` | Per-org enabled connectors with status |
| `field_maps` | Field mapping header per org+connector |
| `field_map_versions` | Versioned JSONB field mapping entries |

### Seeded Data (from Liquibase migrations 001–010)

```
Tenant:  ten-foxit-0001  →  Foxit Software Inc.
Orgs:
  org-esign-0001       →  Foxit eSign      (connectors: HubSpot, Salesforce)
  org-dms-0001         →  Foxit DMS
  org-agreements-0001  →  Foxit Agreements
Connectors: 24 CRMs (Salesforce, HubSpot, Dynamics 365, Pipedrive, Zoho, ...)
Audit:  20 seeded entries
```

### Useful DB queries

```bash
# Connect to the database
docker exec -it admin-portal-api-postgres-1 psql -U postgres -d fusion_connectors

# View all orgs
SELECT id, name, status FROM orgs;

# View enabled connectors
SELECT oc.id, oc.org_id, oc.crm_slug, oc.status FROM org_connectors oc;

# View connector catalog
SELECT id, crm_slug, display_name, tier FROM connector_catalog;

# Get a fresh API key (rotate)
SELECT * FROM api_keys;
```

---

## 6. Backend — What We Built

### 6.1 New Domain Models (all Java records)

```
domain/model/
  ConnectorCatalog.java      # id, crmSlug, displayName, tier, authType, enabledObjects, isActive
  OrgConnector.java          # id, tenantId, orgId, connectorId, crmSlug, connectionMode, status, ...
  FieldMap.java              # id, tenantId, orgId, connectorId, currentVersion
  FieldMapVersion.java       # id, fieldMapId, version, entries (JSONB), isActive, changeNote
```

### 6.2 New REST Endpoints

#### Connector Catalog
```
GET  /api/v1/connectors              → List all active CRM connectors
```

#### Org Connectors
```
GET    /api/v1/orgs/{orgId}/connectors              → List org's enabled connectors
POST   /api/v1/orgs/{orgId}/connectors              → Enable a connector for an org
PATCH  /api/v1/orgs/{orgId}/connectors/{id}         → Update connector status/errorMessage
DELETE /api/v1/orgs/{orgId}/connectors/{id}         → Remove a connector
```

#### Field Maps
```
GET  /api/v1/orgs/{orgId}/connectors/{connectorId}/field-map           → Get field map
PUT  /api/v1/orgs/{orgId}/connectors/{connectorId}/field-map           → Save new version
GET  /api/v1/orgs/{orgId}/connectors/{connectorId}/field-map/versions  → List all versions
```

### 6.3 Architecture Pattern (DDD + Hexagonal + CQRS)

Each feature follows this layer structure:

```
REST Controller (web layer)
    ↓
Command/Query Handler (application layer)
    ↓
Repository Interface (domain port)
    ↓
Postgres Repository (infrastructure adapter)
    ↓
JPA Entity + Mapper
```

### 6.4 Key Technical Fixes Applied

| Issue | Fix |
|-------|-----|
| `findByIsActiveTrue()` fails in Spring Data JPA | `private boolean isActive` → renamed field to `private boolean active`. Spring strips `is` prefix from boolean getters |
| JSONB columns return `PGobject` not `String` | Added `@JdbcTypeCode(SqlTypes.JSON)` from `org.hibernate.annotations` on all `jsonb`-mapped String fields |
| JPQL uses wrong field name | `SET fmv.isActive = false` → `SET fmv.active = false` (JPQL uses Java field names, not column names) |
| Liquibase checksum mismatch | Updated `databasechangelog.md5sum` with correct `1:<hex>` format checksums |
| `docker restart` uses stale image | Must use `docker compose up -d --force-recreate app` after rebuilding |

---

## 7. Frontend — What We Built

### 7.1 Connector Control Center (`/dashboard/connectors`)

Two-tab page:
- **Catalog tab** — Grid of all 24 CRM cards with tier badge, search, filter by tier, Enable button
- **Enabled tab** — Per-org list of active connectors with status badge, Manage button

Modals:
- **Enable Connector Modal** — Org selector, connection mode (ORG_LEVEL / USER_LEVEL), object toggle pills
- **Manage Connector Modal** — Status info, Mark Active / Disconnect actions, Remove with confirmation

### 7.2 Organizations (`/dashboard/orgs/[id]`)

- Lists all orgs for the tenant
- Org detail shows enabled connectors with Settings panel (status editor)
- Links to Field Map editor per connector

### 7.3 Field Map Editor (`/dashboard/orgs/[id]/field-map/[connectorId]`)

- Inline-editable table of field mappings (merge path, display label, fallback, visible, required)
- Version history panel with rollback support
- Save creates a new version in the backend

### 7.4 API Client (`src/lib/api.ts`)

Key design decisions:
- **No silent mock fallbacks in real mode** — when `NEXT_PUBLIC_API_URL` is set, errors throw (not swallowed). Mock data only returns in `DEMO_MODE` (no API URL configured)
- **JWT-aware Authorization header** — Bearer token only sent when stored key is a real JWT (`eyJ...`). IMS API keys (`ims_live_...`) are NOT sent as Bearer to avoid JWT filter rejection
- **Response normalization** — Raw backend shapes normalized to frontend interface types via `normalizeCatalogConnector()`, `normalizeOrgConnector()`, etc.

### 7.5 Authentication (`src/middleware.ts` + `src/lib/auth.ts`)

```
Visit /dashboard (no cookie)
    → middleware redirects to /login

Submit login form
    → saveCredentials() stores in localStorage
    → sets ims_session=1 cookie (7-day, SameSite=Lax)
    → redirect to /dashboard

Visit /login (cookie present)
    → middleware redirects to /dashboard

Click Sign out
    → logout() clears localStorage + expires cookie
    → redirect to /login
```

---

## 8. Authentication Flow

### Local Development (security disabled)

```
Browser → x-account-id: ten-foxit-0001 → Backend
                                        ↓
                          FUSION_SECURITY_ENABLED=false
                          → all requests permitted
                          → tenant scoped by x-account-id header
```

### Production (security enabled)

```
Browser → Authorization: Bearer <JWT> → JWT filter validates signature
        → x-account-id: <tenantId>   → Backend scopes to tenant
```

### Why IMS API keys don't work as Bearer tokens

The backend JWT filter rejects any `Authorization: Bearer <value>` where the value is not a valid JWT. IMS API keys (`ims_live_...`) are not JWTs. The frontend now detects this and omits the header for non-JWT keys.

---

## 9. API Reference

### Base URL
```
http://localhost:8080  (local)
```

### Required Headers
```
x-account-id: ten-foxit-0001     # Tenant scoping (always required)
Content-Type: application/json   # For POST/PUT/PATCH
```

### Quick Test Commands

```bash
# List orgs
curl http://localhost:8080/api/v1/orgs \
  -H "x-account-id: ten-foxit-0001"

# Get tenant
curl http://localhost:8080/api/v1/tenants/ten-foxit-0001 \
  -H "x-account-id: ten-foxit-0001"

# List connector catalog
curl http://localhost:8080/api/v1/connectors \
  -H "x-account-id: ten-foxit-0001"

# List org connectors
curl http://localhost:8080/api/v1/orgs/org-esign-0001/connectors \
  -H "x-account-id: ten-foxit-0001"

# Enable a connector
curl -X POST http://localhost:8080/api/v1/orgs/org-esign-0001/connectors \
  -H "x-account-id: ten-foxit-0001" \
  -H "Content-Type: application/json" \
  -d '{"crmSlug":"pipedrive","connectionMode":"ORG_LEVEL","enabledObjects":["Contact","Deal"]}'

# Update connector status
curl -X PATCH http://localhost:8080/api/v1/orgs/org-esign-0001/connectors/<id> \
  -H "x-account-id: ten-foxit-0001" \
  -H "Content-Type: application/json" \
  -d '{"status":"ACTIVE"}'

# Delete a connector
curl -X DELETE http://localhost:8080/api/v1/orgs/org-esign-0001/connectors/<id> \
  -H "x-account-id: ten-foxit-0001"

# Get field map
curl http://localhost:8080/api/v1/orgs/org-esign-0001/connectors/<connectorId>/field-map \
  -H "x-account-id: ten-foxit-0001"

# Audit log
curl http://localhost:8080/api/v1/tenants/ten-foxit-0001/audit \
  -H "x-account-id: ten-foxit-0001"
```

---

## 10. Known Issues & Fixes Applied

### Backend

| Problem | Root Cause | Fix |
|---------|-----------|-----|
| Spring Data JPA `findByIsActiveTrue()` not found | Java Beans convention strips `is` prefix: field `isActive` → property `active` | Renamed entity field to `boolean active` everywhere |
| `PGobject cannot be cast to String` on JSONB columns | Hibernate 6 needs explicit type hint for PostgreSQL `jsonb` | Added `@JdbcTypeCode(SqlTypes.JSON)` on all jsonb String fields |
| JPQL update sets wrong column | JPQL references Java field names, not DB column names | Changed `SET fmv.isActive` → `SET fmv.active` |
| Liquibase `ValidationFailedException` | Manually-registered changesets had `md5sum='manually'` but Liquibase computed real hashes | Updated `databasechangelog` rows with correct `1:<hex>` checksums |
| Container keeps running old code after rebuild | `docker restart` reuses existing image layers | Use `docker compose up -d --force-recreate app` |
| `api_keys` table always empty — login never worked | `CreateTenantCommandHandler` computed the Argon2id hash but never saved it to `api_keys` | Fixed handler to create and save `ApiKeyEntity` with `prefix` (first 16 chars) + `hash` |
| `RotateApiKeyCommandHandler` not saving new hash | Same issue — hash was computed but entity not saved | Fixed to revoke old keys via `revokeAllForTenant()` then save new `ApiKeyEntity` |
| `ApiKeyEntity` missing `prefix` field | Entity had no `prefix` field; DB column existed but was never populated | Added `@Column(name="prefix")` field + getter/setter to `ApiKeyEntity` |
| `POST /api/v1/auth/validate` returns 404 "No static resource" | `AuthController` was new code — Docker container was still running old compiled JAR | Ran `docker compose build app` then `docker compose up -d --force-recreate app` to rebuild |

### Frontend

| Problem | Root Cause | Fix |
|---------|-----------|-----|
| Dashboard always shows mock data | `isAuthenticated()` always returned `true`; all API errors silently fell back to mock | Fixed `isAuthenticated()` to check localStorage; removed `.catch(() => MOCK_*)` in real mode |
| 401 on all API calls | Frontend sent `Authorization: Bearer ims_live_...`; JWT filter rejected non-JWT tokens | Frontend now detects JWT vs non-JWT: only sends Bearer header for real JWTs (`eyJ...`) |
| Stale webpack chunk error | Old `.next` cache after code changes | Delete `.next` folder and restart dev server |
| Wrong tenant ID stored | Login demo mode accepted `ten_foxit_001` (underscore) but real DB ID is `ten-foxit-0001` (hyphen) | Added `NEXT_PUBLIC_TENANT_ID=ten-foxit-0001` to `.env.local`; login form pre-fills it |
| `mockData.ts` type errors | Interfaces changed (`id`, `displayName`, `isActive` added; `syncFrequency` removed) but mock data not updated | Rewrote all mock objects to match current interfaces |
| Login accepted any API key on localhost | Frontend had `DEMO_MODE` check that bypassed validation when `hostname === 'localhost'` | Removed localhost from `DEMO_MODE` condition; login always calls `POST /api/v1/auth/validate` |
| Field Map page showed no fields | Field Map link used `connector.connectorId` (catalog ID e.g. `cc-02`) but DB stores org_connector UUID | Changed link `href` in `orgs/[id]/page.tsx` from `connector.connectorId` → `connector.id` |
| Sidebar logout button not visible without scrolling | Sidebar used `min-h-screen` — it grew with content instead of staying fixed height | Changed aside to `h-screen sticky top-0 overflow-y-auto` |
| Hover menu disappeared when moving mouse into popover | `mb-2` gap between footer div and popover triggered `onMouseLeave` before cursor reached menu | Added transparent bridge `<div className="absolute bottom-full left-0 right-0 h-2" />` inside hover container |

---

## 11. New Features Added (Session 2 — 2026-05-20)

### 11.1 Real API Key Validation on Login

Login now validates against the database instead of accepting any key.

**Flow:**
```
Login form → POST /api/v1/auth/validate
           → Backend: lookup api_keys by tenantId + prefix (first 16 chars)
           → Argon2id verify(rawKey, storedHash)
           → 200 OK (valid) or 401 UNAUTHORIZED (invalid)
           → Frontend: save credentials + redirect to dashboard
```

**New files:**
- `AuthController.java` — `POST /api/v1/auth/validate` (public endpoint, no auth required)
- `PostgresApiKeyRepository.java` — JPA repository with `findActiveByTenantIdAndPrefix`, `revokeAllForTenant`, `updateLastUsedAt`

**Modified files:**
- `SecurityConfig.java` — added `/api/v1/auth/validate` to permit list
- `ApiKeyEntity.java` — added missing `prefix` field
- `CreateTenantCommandHandler.java` — now saves API key hash to `api_keys` table
- `RotateApiKeyCommandHandler.java` — now revokes old keys and saves new hash
- `api.ts` — added `validateCredentials()` function
- `login/page.tsx` — removed localhost bypass; always calls validate endpoint

**How to get a valid API key for an existing tenant:**
```bash
curl -X POST http://localhost:8080/api/v1/tenants/ten-foxit-0001/rotate-key \
  -H "x-account-id: ten-foxit-0001"
# Returns: { "apiKey": "ims_live_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx" }
```

### 11.2 Sidebar Redesign

- **Fixed/sticky layout** — sidebar no longer scrolls with content; logout always visible
- **Merged footer** — tenant info + sign-out merged into a single profile card row (replaced the previous two-panel design)
- **Hover popover menu** — hovering the footer reveals a popover with Settings and Sign out options
- **Hover dead zone fix** — transparent bridge div fills the gap between footer and popover so mouse movement doesn't collapse the menu

### 11.3 Field Map Data Seeded

Seeded real CRM field data from the Merge Common Model for 4 connectors:

| Connector | Fields | Objects Covered |
|-----------|--------|-----------------|
| Salesforce | 56 | Contact, Account, Lead, Opportunity, Stage, Note, Task, Engagement |
| HubSpot | 44 | Contact, Account, Lead, Opportunity, Stage, Note, Task, Engagement |
| MS Dynamics | 31 | Contact, Account, Lead, Opportunity, Stage, Note, Task |
| Pipedrive | 27 | Contact, Account, Lead, Opportunity, Stage, Note |

Seed file: `seed_field_maps.sql` (run via docker exec into postgres container)

### 11.4 Field Map Schema — Why Two Tables?

```
field_maps           → identity (which org + which connector)
field_map_versions   → history (JSONB snapshot of all fields at each save)
```

Every **Save Changes** click creates a new `field_map_versions` row with an incremented version number. Old versions are never deleted — this enables the **Version History** panel and rollback functionality.

Each entry in `field_map_versions.entries` (JSONB array):

```json
{
  "fieldId": "fld_sf_c01",
  "imsFieldKey": "contact.first_name",
  "objectType": "Contact",
  "mergeFieldPath": "first_name",
  "displayLabel": "First Name",
  "visible": true,
  "resolutionMode": "USER_LINKED_ACCOUNT",
  "required": true,
  "fallbackValue": ""
}
```

---

## 12. Known Issues & Fixes Applied

### Backend

| Problem | Root Cause | Fix |
|---------|-----------|-----|
| Spring Data JPA `findByIsActiveTrue()` not found | Java Beans convention strips `is` prefix: field `isActive` → property `active` | Renamed entity field to `boolean active` everywhere |
| `PGobject cannot be cast to String` on JSONB columns | Hibernate 6 needs explicit type hint for PostgreSQL `jsonb` | Added `@JdbcTypeCode(SqlTypes.JSON)` on all jsonb String fields |
| JPQL update sets wrong column | JPQL references Java field names, not DB column names | Changed `SET fmv.isActive` → `SET fmv.active` |
| Liquibase `ValidationFailedException` | Manually-registered changesets had `md5sum='manually'` but Liquibase computed real hashes | Updated `databasechangelog` rows with correct `1:<hex>` checksums |
| Container keeps running old code after rebuild | `docker restart` reuses existing image layers | Use `docker compose up -d --force-recreate app` |

---

## 13. Local Dev Credentials

### Login credentials (frontend)
| Field | Value |
|-------|-------|
| Tenant ID | `ten-foxit-0001` *(pre-filled)* |
| API Key | Run `rotate-key` API to get a fresh key (see §11.1) |

> **Note:** Login now validates against the real database. A valid Argon2id-hashed key must exist in `api_keys`. Use the rotate-key endpoint to generate one.

### Database
| Field | Value |
|-------|-------|
| Host | `localhost:5432` |
| Database | `fusion_connectors` |
| Username | `postgres` |
| Password | `postgres` |

### Environment variables (`.env.local`)
```env
NEXT_PUBLIC_API_URL=http://localhost:8080
NEXT_PUBLIC_TENANT_ID=ten-foxit-0001
```

### Container environment variables
```env
FUSION_SECURITY_ENABLED=false
DATABASE_URL=jdbc:postgresql://postgres:5432/fusion_connectors
JWT_SECRET=local-dev-secret-that-is-at-least-256-bits-long-for-jjwt
```

### Useful DB queries for field maps

```bash
# Connect to the database
docker exec -it fusion-postgres psql -U fusionuser -d fusiondb

# View all field map headers
SELECT id, org_id, connector_id FROM field_maps;

# View field entries for a connector (flat view)
SELECT
    e->>'imsFieldKey'    AS field_key,
    e->>'objectType'     AS object_type,
    e->>'mergeFieldPath' AS merge_path,
    e->>'displayLabel'   AS display_label,
    e->>'visible'        AS visible,
    e->>'required'       AS required
FROM field_map_versions fmv
JOIN field_maps fm ON fm.id = fmv.field_map_id
CROSS JOIN jsonb_array_elements(fmv.entries) AS e
WHERE fm.connector_id = '<org_connector_uuid>'
ORDER BY e->>'objectType', e->>'fieldId';
```

### Clearing a bad browser session
Open DevTools → Console and run:
```js
localStorage.clear();
document.cookie = 'ims_session=; max-age=0; path=/';
location.href = '/login';
```

---

*Last updated: 2026-05-20*
