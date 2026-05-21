# Fusion IMS — Database Schema Reference

**Version:** 1.0  
**Date:** 2026-05-17  
**Source files:** `fusion-ims/packages/db/src/schema/`  
**PRD reference:** `PLAN_AND_SCOPE 1.md` v1.2, `detailedimpplan.md`

All tables live in a single PostgreSQL 16 database. Every tenant-scoped table carries `tenant_id` for row-level isolation. All foreign keys cascade `DELETE`.

---

## Table of Contents

1. [Domain Groups](#1-domain-groups)
2. [Entity-Relationship Diagram](#2-entity-relationship-diagram)
3. [Schema: Identity & Auth](#3-schema-identity--auth)
   - 3.1 tenants
   - 3.2 api_keys
   - 3.3 tenant_admins
   - 3.4 orgs
   - 3.5 org_admins
   - 3.6 role_maps
   - 3.7 assignment_audits
4. [Schema: Connectors](#4-schema-connectors)
   - 4.1 connector_catalog
   - 4.2 org_connectors
   - 4.3 sync_jobs
   - 4.4 user_connections
5. [Schema: Field Maps](#5-schema-field-maps)
   - 5.1 field_maps
   - 5.2 field_map_versions
6. [Schema: Documents & Resolution](#6-schema-documents--resolution)
   - 6.1 stored_manifests
   - 6.2 resolve_audits
7. [Schema: Webhooks](#7-schema-webhooks)
   - 7.1 webhook_deliveries
8. [Enums Reference](#8-enums-reference)
9. [Constraints & Indexes](#9-constraints--indexes)
10. [JSON Column Shapes](#10-json-column-shapes)

---

## 1. Domain Groups

```
┌─────────────────────────────────────────────────────────────────┐
│  IDENTITY & AUTH                                                │
│  tenants · api_keys · tenant_admins · orgs · org_admins         │
│  role_maps · assignment_audits                                  │
└─────────────────────────────────────────────────────────────────┘
┌─────────────────────────────────────────────────────────────────┐
│  CONNECTORS                                                     │
│  connector_catalog (seeded, 24 CRMs)                           │
│  org_connectors · sync_jobs · user_connections                 │
└─────────────────────────────────────────────────────────────────┘
┌─────────────────────────────────────────────────────────────────┐
│  FIELD MAPS                                                     │
│  field_maps · field_map_versions                                │
└─────────────────────────────────────────────────────────────────┘
┌─────────────────────────────────────────────────────────────────┐
│  DOCUMENTS & RESOLUTION                                         │
│  stored_manifests · resolve_audits                              │
└─────────────────────────────────────────────────────────────────┘
┌─────────────────────────────────────────────────────────────────┐
│  WEBHOOKS                                                       │
│  webhook_deliveries                                             │
└─────────────────────────────────────────────────────────────────┘
```

---

## 2. Entity-Relationship Diagram

```mermaid
erDiagram

    %% ── IDENTITY & AUTH ──────────────────────────────────────────

    TENANTS {
        text id PK "tenant_xxx"
        text name
        text contact_email
        text webhook_url
        text webhook_secret_hash
        jsonb allowed_origins
        jsonb allowed_crm_slugs
        text status "ACTIVE | SUSPENDED"
        text default_connection_mode "USER_LEVEL | ORG_LEVEL"
        text owner_user_id
        timestamp created_at
        timestamp updated_at
    }

    API_KEYS {
        text id PK "apikey_xxx"
        text tenant_id FK
        text key_hash "argon2id — never plaintext"
        text prefix "first 8 chars: ims_live"
        timestamp last_used_at
        timestamp rotated_at
        timestamp revoked_at
        timestamp created_at
    }

    TENANT_ADMINS {
        text id PK
        text tenant_id FK
        text email
        text external_user_id
        text state "PENDING | ACTIVE | SUSPENDED | REVOKED"
        text invited_by
        timestamp invited_at
        timestamp accepted_at
        timestamp revoked_at
    }

    ORGS {
        text id PK "org_xxx"
        text tenant_id FK
        text external_org_id "DMS/AMS own ID"
        text name
        integer connector_count
        integer active_user_connection_count
        timestamp created_at
        timestamp updated_at
    }

    ORG_ADMINS {
        text id PK
        text org_id FK
        text tenant_id FK
        text email
        text external_user_id
        text state "PENDING | ACTIVE | SUSPENDED | REVOKED"
        text invited_by
        timestamp invited_at
        timestamp accepted_at
        timestamp revoked_at
    }

    ROLE_MAPS {
        text tenant_id PK_FK "1 per tenant"
        jsonb mappings "externalRole → imsRole array"
        text default_role "ORG_USER default"
        text allow_org_admin_self_assign "true | false"
        timestamp updated_at
        text updated_by
    }

    ASSIGNMENT_AUDITS {
        text id PK
        text tenant_id
        text actor_user_id
        text target_user_email
        text action "ASSIGN | REVOKE | SUSPEND | REINSTATE | TRANSFER"
        text role "ims_role enum"
        text org_id "null for tenant-level actions"
        timestamp created_at
    }

    %% ── CONNECTORS ───────────────────────────────────────────────

    CONNECTOR_CATALOG {
        text crm_slug PK "salesforce | hubspot | …"
        text crm_name
        text logo_url
        text tier "enterprise | mid-market | specialist | emerging"
        jsonb supported_objects "Contact | Account | Lead | …"
        jsonb supported_operations "read | write"
        text auth_method "oauth2 | api_key"
        boolean is_active
    }

    ORG_CONNECTORS {
        text id PK "conn_xxx"
        text org_id FK
        text tenant_id FK
        text crm_slug FK
        text connection_mode "USER_LEVEL | ORG_LEVEL"
        text status "PENDING_AUTH | ACTIVE | SYNCING | ERROR | DISCONNECTED | PAUSED"
        jsonb enabled_objects "subset of supported_objects"
        text sync_frequency "HIGHEST | DAILY | MONTHLY | MANUAL"
        jsonb allowed_roles "IMS roles permitted to use this connector"
        text merge_account_token_kid "KMS key version (ORG_LEVEL only)"
        text merge_account_token_ciphertext "AES-256-GCM (ORG_LEVEL only)"
        text merge_linked_account_id
        timestamp last_sync_at
        text last_sync_error
        text buy_now_url
        timestamp created_at
        timestamp updated_at
    }

    SYNC_JOBS {
        text id PK "sync_job_xxx"
        text connector_id FK
        text org_id
        text tenant_id
        text status "QUEUED | RUNNING | DONE | FAILED"
        text triggered_by "manual | schedule | webhook"
        timestamp started_at
        timestamp completed_at
        text error_message
        timestamp created_at
    }

    USER_CONNECTIONS {
        text id PK "uc_xxx"
        text ims_user_id "SHA-256(tenantId:orgId:userId) — not a FK"
        text org_id FK
        text tenant_id FK
        text crm_slug FK
        text status "ACTIVE | EXPIRED | REVOKED"
        text merge_account_token_kid "KMS key version"
        text merge_account_token_ciphertext "AES-256-GCM"
        text merge_linked_account_id
        timestamp connected_at
        timestamp last_sync_at
        timestamp revoked_at
        timestamp expires_at
    }

    %% ── FIELD MAPS ───────────────────────────────────────────────

    FIELD_MAPS {
        text id PK "fm_xxx"
        text org_id FK
        text tenant_id FK
        text connector_id FK
        text current_version_id "→ field_map_versions.id"
        jsonb groups "FieldGroup[] — custom grouping metadata"
        timestamp created_at
        timestamp updated_at
    }

    FIELD_MAP_VERSIONS {
        text id PK "fmv_xxx (fm_xxx_vN)"
        text field_map_id FK
        integer version_number
        jsonb entries "FieldMapEntry[] — immutable snapshot"
        timestamp created_at
        text created_by
        text comment
    }

    %% ── DOCUMENTS & RESOLUTION ───────────────────────────────────

    STORED_MANIFESTS {
        text id PK "mfst_xxx"
        text tenant_id FK
        text org_id FK
        text document_id "DMS/AMS document reference"
        integer version
        jsonb schema "DocumentManifest v1.0 JSON"
        text created_by
        timestamp created_at
        timestamp updated_at
    }

    RESOLVE_AUDITS {
        text id PK "rsv_xxx"
        text tenant_id FK
        text org_id FK
        text ims_user_id "resolved user (soft ref)"
        text document_id "soft ref to stored_manifests.document_id"
        text connector_id "soft ref to org_connectors.id"
        integer fields_total
        integer fields_resolved
        integer fields_failed
        integer latency_ms
        integer cache_hits
        timestamp created_at
    }

    %% ── WEBHOOKS ─────────────────────────────────────────────────

    WEBHOOK_DELIVERIES {
        text id PK "whd_xxx"
        text tenant_id FK
        text event_id "idempotency key"
        text event_type "IMS_CONNECTOR_ENABLED | IMS_USER_CONNECTED | …"
        jsonb payload "full event body"
        text webhook_url "snapshot of tenant endpoint at send time"
        text status "PENDING | DELIVERED | FAILED | DEAD_LETTER"
        integer attempt_count
        timestamp last_attempt_at
        timestamp next_retry_at
        timestamp delivered_at
        integer response_status "HTTP status of last attempt"
        text error_message
        timestamp created_at
    }

    %% ── RELATIONSHIPS ────────────────────────────────────────────

    TENANTS ||--o{ API_KEYS : "issues"
    TENANTS ||--o{ TENANT_ADMINS : "has"
    TENANTS ||--o{ ORGS : "owns"
    TENANTS ||--|| ROLE_MAPS : "configures (1:1)"
    TENANTS ||--o{ ASSIGNMENT_AUDITS : "logs"
    TENANTS ||--o{ WEBHOOK_DELIVERIES : "dispatches to"

    ORGS ||--o{ ORG_ADMINS : "has"
    ORGS ||--o{ ORG_CONNECTORS : "enables"
    ORGS ||--o{ FIELD_MAPS : "owns"
    ORGS ||--o{ USER_CONNECTIONS : "contains"
    ORGS ||--o{ STORED_MANIFESTS : "stores"
    ORGS ||--o{ RESOLVE_AUDITS : "generates"

    CONNECTOR_CATALOG ||--o{ ORG_CONNECTORS : "instantiated as"
    CONNECTOR_CATALOG ||--o{ USER_CONNECTIONS : "connected via"

    ORG_CONNECTORS ||--o{ SYNC_JOBS : "triggers"
    ORG_CONNECTORS ||--o{ FIELD_MAPS : "has field map for"

    FIELD_MAPS ||--o{ FIELD_MAP_VERSIONS : "versions"
```

---

## 3. Schema: Identity & Auth

### 3.1 `tenants`

Represents a SaaS product (DMS or AMS) registered with IMS. Holds the top-level configuration and API key anchor.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `tenant_xxx` (nanoid) |
| `name` | `text` | ❌ | — | Human-readable product name |
| `contact_email` | `text` | ❌ | — | Primary contact for billing/alerts |
| `webhook_url` | `text` | ✅ | — | Tenant's IMS event receiver endpoint |
| `webhook_secret_hash` | `text` | ✅ | — | argon2id hash of the HMAC-SHA256 signing secret |
| `allowed_origins` | `jsonb` | ❌ | `[]` | CORS allowlist for embed BFF |
| `allowed_crm_slugs` | `jsonb` | ❌ | `[]` | CRM allowlist (empty = all CRMs permitted) |
| `status` | `tenant_status` | ❌ | `ACTIVE` | `ACTIVE \| SUSPENDED` |
| `default_connection_mode` | `connection_mode` | ✅ | — | Applied when enabling a connector without specifying mode |
| `owner_user_id` | `text` | ✅ | — | Set after the first Tenant Admin is created |
| `created_at` | `timestamptz` | ❌ | `now()` | — |
| `updated_at` | `timestamptz` | ❌ | `now()` | — |

---

### 3.2 `api_keys`

One or more API keys per tenant. Keys are rotated; old rows are kept with `revoked_at` set.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `apikey_xxx` |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `key_hash` | `text` | ❌ | — | argon2id hash (memoryCost 64 MB, t=3, p=1). Plaintext returned once at creation, never stored. |
| `prefix` | `text` | ❌ | — | First 8 chars of raw key (e.g. `ims_live`) for DB lookup optimisation |
| `last_used_at` | `timestamptz` | ✅ | — | Updated fire-and-forget on each authenticated request |
| `rotated_at` | `timestamptz` | ✅ | — | Set when `POST /rotate-key` creates a replacement |
| `revoked_at` | `timestamptz` | ✅ | — | Set on rotation or explicit revoke; NULL = active |
| `created_at` | `timestamptz` | ❌ | `now()` | — |

---

### 3.3 `tenant_admins`

Explicit assignment of a person to the `TENANT_ADMIN` role. Assignments follow the `PENDING → ACTIVE → SUSPENDED / REVOKED` lifecycle.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `email` | `text` | ❌ | — | Invite target; used as display identifier |
| `external_user_id` | `text` | ✅ | — | DMS/AMS user ID; set on invite acceptance |
| `state` | `assignment_state` | ❌ | `PENDING` | `PENDING \| ACTIVE \| SUSPENDED \| REVOKED` |
| `invited_by` | `text` | ❌ | — | externalUserId of the inviting Tenant Owner |
| `invited_at` | `timestamptz` | ❌ | `now()` | — |
| `accepted_at` | `timestamptz` | ✅ | — | Set when user accepts the invite |
| `revoked_at` | `timestamptz` | ✅ | — | Set on revoke |

---

### 3.4 `orgs`

A customer organisation within a tenant. Uniquely identified by `(tenant_id, external_org_id)`.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `org_xxx` |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `external_org_id` | `text` | ❌ | — | DMS/AMS own organization ID |
| `name` | `text` | ❌ | — | Display name |
| `connector_count` | `integer` | ❌ | `0` | Denormalised counter; bumped on enable/disconnect |
| `active_user_connection_count` | `integer` | ❌ | `0` | Denormalised; bumped on user connect/revoke |
| `created_at` | `timestamptz` | ❌ | `now()` | — |
| `updated_at` | `timestamptz` | ❌ | `now()` | — |

**Unique constraint:** `UNIQUE(tenant_id, external_org_id)`

---

### 3.5 `org_admins`

Explicit assignment of a person to the `ORG_ADMIN` role for a specific org.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK |
| `org_id` | `text` | ❌ | — | FK → `orgs.id` CASCADE |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `email` | `text` | ❌ | — | Invite target |
| `external_user_id` | `text` | ✅ | — | DMS/AMS user ID; set on invite acceptance |
| `state` | `assignment_state` | ❌ | `PENDING` | `PENDING \| ACTIVE \| SUSPENDED \| REVOKED` |
| `invited_by` | `text` | ❌ | — | externalUserId of the inviting admin |
| `invited_at` | `timestamptz` | ❌ | `now()` | — |
| `accepted_at` | `timestamptz` | ✅ | — | — |
| `revoked_at` | `timestamptz` | ✅ | — | — |

---

### 3.6 `role_maps`

One row per tenant. Declares how the tenant's own role strings map to IMS roles. Queried at every token issuance.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `tenant_id` | `text` | ❌ | — | PK + FK → `tenants.id` CASCADE |
| `mappings` | `jsonb` | ❌ | `[]` | `Array<{ externalRole: string; imsRole: ImsRole }>` |
| `default_role` | `ims_role` | ❌ | `ORG_USER` | Applied when externalRole is not in mappings |
| `allow_org_admin_self_assign` | `text` | ❌ | `'false'` | `'true'` allows Org Admins to add co-admins (PRD §3.2.3 footnote) |
| `updated_at` | `timestamptz` | ❌ | `now()` | — |
| `updated_by` | `text` | ✅ | — | externalUserId of the last editor |

---

### 3.7 `assignment_audits`

Append-only log of all admin role state transitions. Never mutated after insert.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK |
| `tenant_id` | `text` | ❌ | — | Tenant context (no FK — retained even if tenant deleted) |
| `actor_user_id` | `text` | ❌ | — | externalUserId of who performed the action |
| `target_user_email` | `text` | ❌ | — | Email of the user whose assignment changed |
| `action` | `text` | ❌ | — | `ASSIGN \| REVOKE \| SUSPEND \| REINSTATE \| TRANSFER` |
| `role` | `ims_role` | ❌ | — | Which IMS role was affected |
| `org_id` | `text` | ✅ | — | Non-null for Org Admin actions; null for Tenant Admin actions |
| `created_at` | `timestamptz` | ❌ | `now()` | — |

---

## 4. Schema: Connectors

### 4.1 `connector_catalog`

Static seed table — 24 rows, one per supported CRM. Never mutated by the application; updated via migrations when Merge adds new CRM support.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `crm_slug` | `text` | ❌ | — | PK · Stable identifier (e.g. `salesforce`, `hubspot`) |
| `crm_name` | `text` | ❌ | — | Display name (e.g. `Salesforce`) |
| `logo_url` | `text` | ❌ | — | Served from IMS CDN |
| `tier` | `crm_tier` | ❌ | — | `enterprise \| mid-market \| specialist \| emerging` |
| `supported_objects` | `jsonb` | ❌ | `[]` | `string[]` — Merge Common Model object types |
| `supported_operations` | `jsonb` | ❌ | `[]` | `("read" \| "write")[]` |
| `auth_method` | `text` | ❌ | `oauth2` | `oauth2 \| api_key` |
| `is_active` | `boolean` | ❌ | `true` | False = hidden from catalog (decommissioned CRM) |

---

### 4.2 `org_connectors`

One row per active or past connection between an org and a CRM. The merge account token is stored here for `ORG_LEVEL` connections (shared credential). For `USER_LEVEL` connections the token lives in `user_connections`.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `conn_xxx` |
| `org_id` | `text` | ❌ | — | FK → `orgs.id` CASCADE |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `crm_slug` | `text` | ❌ | — | FK → `connector_catalog.crm_slug` |
| `connection_mode` | `connection_mode` | ❌ | — | `USER_LEVEL \| ORG_LEVEL` |
| `status` | `connector_status` | ❌ | `PENDING_AUTH` | State machine — see §8 |
| `enabled_objects` | `jsonb` | ❌ | `[]` | Subset of `connector_catalog.supported_objects` |
| `sync_frequency` | `sync_frequency` | ❌ | `DAILY` | `HIGHEST \| DAILY \| MONTHLY \| MANUAL` |
| `allowed_roles` | `jsonb` | ❌ | `[]` | IMS roles allowed to use this connector (empty = all) |
| `merge_account_token_kid` | `text` | ✅ | — | KMS key ID for decryption (ORG_LEVEL only) |
| `merge_account_token_ciphertext` | `text` | ✅ | — | AES-256-GCM encrypted Merge account token (ORG_LEVEL) |
| `merge_linked_account_id` | `text` | ✅ | — | Merge's own reference ID |
| `last_sync_at` | `timestamptz` | ✅ | — | Timestamp of last successful sync completion |
| `last_sync_error` | `text` | ✅ | — | Last error message from sync failure |
| `buy_now_url` | `text` | ✅ | — | Deep-link for upsell if connector requires paid tier |
| `created_at` | `timestamptz` | ❌ | `now()` | — |
| `updated_at` | `timestamptz` | ❌ | `now()` | — |

**Status state machine:**

```
PENDING_AUTH ──▶ ACTIVE ──▶ SYNCING ──▶ ACTIVE
                   │            │
                   │            └──▶ ERROR ──▶ ACTIVE (on retry)
                   │
                   └──▶ DISCONNECTED ◀── (manual or cascade)
                   └──▶ PAUSED       ◀── (field map invalidated or admin pause)
```

---

### 4.3 `sync_jobs`

One row per background sync execution. Written by the resolve worker; never mutated by the API layer.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `sync_job_xxx` |
| `connector_id` | `text` | ❌ | — | FK → `org_connectors.id` CASCADE |
| `org_id` | `text` | ❌ | — | Denormalised for query efficiency |
| `tenant_id` | `text` | ❌ | — | Denormalised |
| `status` | `text` | ❌ | `QUEUED` | `QUEUED \| RUNNING \| DONE \| FAILED` |
| `triggered_by` | `text` | ❌ | `manual` | `manual \| schedule \| webhook` |
| `started_at` | `timestamptz` | ✅ | — | Set when worker picks up the job |
| `completed_at` | `timestamptz` | ✅ | — | Set on DONE or FAILED |
| `error_message` | `text` | ✅ | — | Non-null on FAILED |
| `created_at` | `timestamptz` | ❌ | `now()` | — |

---

### 4.4 `user_connections`

One row per `(imsUserId × crmSlug)`. Holds the encrypted user-level Merge account token for `USER_LEVEL` connectors. `ims_user_id` is a deterministic SHA-256 hash — see `deriveImsUserId()` in `guards.ts`.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `uc_xxx` |
| `ims_user_id` | `text` | ❌ | — | Derived hash `usr_<24 hex chars>` — no FK (computed identity) |
| `org_id` | `text` | ❌ | — | FK → `orgs.id` CASCADE |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `crm_slug` | `text` | ❌ | — | FK → `connector_catalog.crm_slug` |
| `status` | `user_connection_status` | ❌ | `ACTIVE` | `ACTIVE \| EXPIRED \| REVOKED` |
| `merge_account_token_kid` | `text` | ✅ | — | KMS key version used for encryption |
| `merge_account_token_ciphertext` | `text` | ✅ | — | AES-256-GCM encrypted Merge account token |
| `merge_linked_account_id` | `text` | ✅ | — | Merge's reference ID |
| `connected_at` | `timestamptz` | ❌ | `now()` | When OAuth exchange completed |
| `last_sync_at` | `timestamptz` | ✅ | — | Last time this token was used in a resolve |
| `revoked_at` | `timestamptz` | ✅ | — | Set on explicit disconnect or cascade revocation |
| `expires_at` | `timestamptz` | ✅ | — | Set when Merge reports upstream token expiry |

**Unique constraint:** `UNIQUE(ims_user_id, crm_slug)` — a user has at most one active connection per CRM.

---

## 5. Schema: Field Maps

### 5.1 `field_maps`

One row per `(org × connector)`. Points to the currently-active version. Auto-provisioned with Merge Common Model defaults on first `GET`.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `fm_xxx` |
| `org_id` | `text` | ❌ | — | FK → `orgs.id` CASCADE |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `connector_id` | `text` | ❌ | — | FK → `org_connectors.id` CASCADE |
| `current_version_id` | `text` | ✅ | — | Soft FK → `field_map_versions.id` (null before first save) |
| `groups` | `jsonb` | ❌ | `[]` | `FieldGroup[]` — admin-defined display groupings |
| `created_at` | `timestamptz` | ❌ | `now()` | — |
| `updated_at` | `timestamptz` | ❌ | `now()` | Updated on every version promotion |

**Unique constraint:** `UNIQUE(org_id, connector_id)`

---

### 5.2 `field_map_versions`

Immutable snapshot of a field map at a point in time. New versions are appended; existing rows are never mutated. Rollback creates a new version that copies an older entry (audit trail stays intact).

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `{fieldMapId}_vN` |
| `field_map_id` | `text` | ❌ | — | FK → `field_maps.id` CASCADE |
| `version_number` | `integer` | ❌ | — | Monotonically incrementing per field map |
| `entries` | `jsonb` | ❌ | `[]` | `FieldMapEntry[]` — full field definitions snapshot |
| `created_at` | `timestamptz` | ❌ | `now()` | — |
| `created_by` | `text` | ❌ | `system` | externalUserId or `'system'` (auto-provision) |
| `comment` | `text` | ✅ | — | Optional change note; auto-populated on rollback |

**`FieldMapEntry` shape** (see §10 for full JSON schema):
```jsonc
{
  "fieldKey":          "contact.first_name",   // ^[a-z_]+\.[a-z_]+$
  "objectType":        "Contact",               // Merge Common Model object
  "mergeFieldPath":    "first_name",            // dot-path into Merge response
  "displayLabel":      "First Name",
  "visible":           true,
  "required":          false,
  "fallbackValue":     "",
  "groupId":           null,
  "isMergeCommonModel": true,
  "isRemoteField":     false,
  "remoteFieldPath":   null,                    // JMESPath for passthrough fields
  "sortOrder":         0
}
```

---

## 6. Schema: Documents & Resolution

### 6.1 `stored_manifests`

Versioned storage of `DocumentManifest v1.0` definitions. Each DMS/AMS document template is stored here once; resolve events reference `document_id` as a soft link.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `mfst_xxx` |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `org_id` | `text` | ❌ | — | FK → `orgs.id` CASCADE |
| `document_id` | `text` | ❌ | — | DMS/AMS document reference (external ID) |
| `version` | `integer` | ❌ | `1` | Increments on each update; old rows are retained |
| `schema` | `jsonb` | ❌ | — | Full `DocumentManifest v1.0` JSON payload |
| `created_by` | `text` | ❌ | — | externalUserId of the saving admin/user |
| `created_at` | `timestamptz` | ❌ | `now()` | — |
| `updated_at` | `timestamptz` | ❌ | `now()` | — |

**Unique constraint:** `UNIQUE(org_id, document_id, version)`

---

### 6.2 `resolve_audits`

Append-only record of every `POST /manifests/resolve` call. Written fire-and-forget (no latency impact on the resolve response). Never mutated.

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `rsv_xxx` |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `org_id` | `text` | ❌ | — | FK → `orgs.id` CASCADE |
| `ims_user_id` | `text` | ✅ | — | Soft ref — `usr_xxx` hash of the resolving user |
| `document_id` | `text` | ❌ | — | Soft ref to `stored_manifests.document_id` |
| `connector_id` | `text` | ✅ | — | Soft ref to `org_connectors.id` |
| `fields_total` | `integer` | ❌ | `0` | Total fields in manifest |
| `fields_resolved` | `integer` | ❌ | `0` | Fields successfully resolved |
| `fields_failed` | `integer` | ❌ | `0` | Fields that returned null/error |
| `latency_ms` | `integer` | ❌ | `0` | End-to-end resolve latency in milliseconds |
| `cache_hits` | `integer` | ❌ | `0` | Number of fields served from Redis cache |
| `created_at` | `timestamptz` | ❌ | `now()` | — |

> Soft references (no DB-level FK) are used here because the audit record must survive even if the connector or manifest is later deleted. The `tenant_id` and `org_id` FKs do cascade to ensure row-level isolation is maintained.

---

## 7. Schema: Webhooks

### 7.1 `webhook_deliveries`

Tracks the full lifecycle of every outbound event delivery to a tenant's webhook endpoint. Mutated on each retry; never deleted (used for audit and replay).

| Column | Type | Nullable | Default | Notes |
|---|---|:---:|---|---|
| `id` | `text` | ❌ | — | PK · Format: `whd_xxx` |
| `tenant_id` | `text` | ❌ | — | FK → `tenants.id` CASCADE |
| `event_id` | `text` | ❌ | — | Idempotency key — used for `POST /webhooks/replay/:eventId` |
| `event_type` | `text` | ❌ | — | See event catalog below |
| `payload` | `jsonb` | ❌ | — | Full event body delivered to tenant endpoint |
| `webhook_url` | `text` | ❌ | — | Snapshot of `tenants.webhook_url` at send time |
| `status` | `webhook_delivery_status` | ❌ | `PENDING` | `PENDING \| DELIVERED \| FAILED \| DEAD_LETTER` |
| `attempt_count` | `integer` | ❌ | `0` | Incremented on each attempt |
| `last_attempt_at` | `timestamptz` | ✅ | — | Timestamp of most recent attempt |
| `next_retry_at` | `timestamptz` | ✅ | — | Null when DELIVERED or DEAD_LETTER |
| `delivered_at` | `timestamptz` | ✅ | — | Timestamp of first 2xx response |
| `response_status` | `integer` | ✅ | — | HTTP status returned on last attempt |
| `error_message` | `text` | ✅ | — | Connection error or non-2xx detail |
| `created_at` | `timestamptz` | ❌ | `now()` | — |

**Event type catalog:**

| Event Type | Trigger |
|---|---|
| `IMS_CONNECTOR_ENABLED` | `org_connectors.status` → `ACTIVE` |
| `IMS_CONNECTOR_DISCONNECTED` | `org_connectors.status` → `DISCONNECTED` |
| `IMS_CONNECTOR_ERROR` | Sync failure; `last_sync_error` set |
| `IMS_SYNC_COMPLETED` | Background sync finished successfully |
| `IMS_USER_CONNECTED` | `user_connections.status` → `ACTIVE` |
| `IMS_USER_DISCONNECTED` | `user_connections.status` → `REVOKED` |
| `IMS_RESOLVE_COMPLETED` | `POST /manifests/resolve` returned 200 |
| `IMS_FIELD_MAP_UPDATED` | New `field_map_versions` row created |
| `IMS_ADMIN_ASSIGNED` | `assignment_audits.action` = `ASSIGN` |
| `IMS_ADMIN_REVOKED` | `assignment_audits.action` = `REVOKE` |

**Retry schedule (exponential backoff, WS-9 §9.3):**

```
attempt 1 → immediate
attempt 2 → 30 s
attempt 3 → 5 min
attempt 4 → 30 min
attempt 5 → 2 h
attempt 6 → 8 h
attempt 7 → 24 h → DEAD_LETTER (payload archived to S3)
```

---

## 8. Enums Reference

| Enum name | Values | Used by |
|---|---|---|
| `tenant_status` | `ACTIVE`, `SUSPENDED` | `tenants.status` |
| `connection_mode` | `USER_LEVEL`, `ORG_LEVEL` | `tenants.default_connection_mode`, `org_connectors.connection_mode` |
| `connector_status` | `PENDING_AUTH`, `ACTIVE`, `SYNCING`, `ERROR`, `DISCONNECTED`, `PAUSED` | `org_connectors.status` |
| `sync_frequency` | `HIGHEST`, `DAILY`, `MONTHLY`, `MANUAL` | `org_connectors.sync_frequency` |
| `crm_tier` | `enterprise`, `mid-market`, `specialist`, `emerging` | `connector_catalog.tier` |
| `assignment_state` | `PENDING`, `ACTIVE`, `SUSPENDED`, `REVOKED` | `tenant_admins.state`, `org_admins.state` |
| `ims_role` | `TENANT_OWNER`, `TENANT_ADMIN`, `ORG_ADMIN`, `ORG_USER` | `role_maps.default_role`, `assignment_audits.role` |
| `user_connection_status` | `ACTIVE`, `EXPIRED`, `REVOKED` | `user_connections.status` |
| `webhook_delivery_status` | `PENDING`, `DELIVERED`, `FAILED`, `DEAD_LETTER` | `webhook_deliveries.status` |

---

## 9. Constraints & Indexes

| Table | Constraint | Columns | Type |
|---|---|---|---|
| `orgs` | `uq_org_external` | `(tenant_id, external_org_id)` | UNIQUE |
| `org_connectors` | *(implied by field_maps FK)* | `id` | PK |
| `field_maps` | `uq_field_map_connector` | `(org_id, connector_id)` | UNIQUE |
| `user_connections` | `uq_user_connection` | `(ims_user_id, crm_slug)` | UNIQUE |
| `stored_manifests` | `uq_manifest_version` | `(org_id, document_id, version)` | UNIQUE |
| `role_maps` | *(PK is also FK)* | `tenant_id` | PK + FK |

**Recommended indexes (not yet in schema migrations):**

| Table | Index columns | Reason |
|---|---|---|
| `api_keys` | `(prefix, revoked_at)` | Fast lookup on auth hot path |
| `org_connectors` | `(org_id, status)` | List active connectors per org |
| `sync_jobs` | `(connector_id, created_at DESC)` | Recent jobs per connector |
| `resolve_audits` | `(tenant_id, created_at DESC)` | Admin audit feed |
| `resolve_audits` | `(org_id, created_at DESC)` | Org-level audit feed |
| `webhook_deliveries` | `(tenant_id, status, next_retry_at)` | Retry queue scan |
| `user_connections` | `(ims_user_id, status)` | User connection status checks |
| `stored_manifests` | `(org_id, document_id, version DESC)` | Latest version lookup |

---

## 10. JSON Column Shapes

### `tenants.allowed_origins`
```jsonc
["https://app.foxit.com", "https://staging.foxit.com"]
```

### `tenants.allowed_crm_slugs`
```jsonc
["salesforce", "hubspot", "ms-dynamics-365"]
// Empty array [] means all CRMs in connector_catalog are permitted
```

### `role_maps.mappings`
```jsonc
[
  { "externalRole": "integration_manager", "imsRole": "TENANT_ADMIN" },
  { "externalRole": "org_admin",           "imsRole": "ORG_ADMIN" },
  { "externalRole": "editor",              "imsRole": "ORG_USER" }
]
// TENANT_OWNER cannot be set via role map — assigned at registration only
```

### `org_connectors.enabled_objects`
```jsonc
["Contact", "Account", "Opportunity", "Stage"]
// Subset of connector_catalog.supported_objects
```

### `org_connectors.allowed_roles`
```jsonc
["ORG_ADMIN", "ORG_USER"]
// Empty [] means all roles can use this connector
```

### `field_maps.groups`
```jsonc
[
  { "groupId": "contract_parties", "label": "Contract Parties", "sortOrder": 0 },
  { "groupId": "deal_details",     "label": "Deal Details",     "sortOrder": 1 }
]
```

### `field_map_versions.entries`
```jsonc
[
  {
    "fieldKey":          "contact.first_name",
    "objectType":        "Contact",
    "mergeFieldPath":    "first_name",
    "displayLabel":      "First Name",
    "visible":           true,
    "required":          true,
    "fallbackValue":     "",
    "groupId":           "contract_parties",
    "isMergeCommonModel": true,
    "isRemoteField":     false,
    "remoteFieldPath":   null,
    "sortOrder":         0
  },
  {
    "fieldKey":          "opportunity.custom_clause",
    "objectType":        "Opportunity",
    "mergeFieldPath":    "remote_data.custom_fields.special_clause",
    "displayLabel":      "Special Clause",
    "visible":           true,
    "required":          false,
    "fallbackValue":     "Standard terms apply",
    "groupId":           "deal_details",
    "isMergeCommonModel": false,
    "isRemoteField":     true,
    "remoteFieldPath":   "remote_data.custom_fields.special_clause",
    "sortOrder":         12
  }
]
```

### `stored_manifests.schema` (DocumentManifest v1.0)
```jsonc
{
  "manifestVersion": "1.0",
  "documentId":      "doc_contract_nda",
  "tenantId":        "tenant_foxit",
  "orgId":           "org_acme_law",
  "createdAt":       "2026-05-17T10:00:00Z",
  "connectors": [
    { "connectorId": "conn_sf_acme", "crmSlug": "salesforce", "requiredObjects": ["Contact", "Account"] }
  ],
  "fields": [
    {
      "fieldId":        "fld_001",
      "imsFieldKey":    "contact.first_name",
      "objectType":     "Contact",
      "mergeFieldPath": "first_name",
      "resolutionMode": "USER_LINKED_ACCOUNT",
      "position":       { "pageNumber": 1, "x": 72, "y": 200, "width": 200, "height": 20 },
      "formatting":     { "fontFamily": "Arial", "fontSize": 11, "textAlign": "left" },
      "required":       true,
      "fallbackValue":  ""
    }
  ]
}
```

### `webhook_deliveries.payload`
```jsonc
{
  "eventId":   "evt_xxxxxxxxxxxx",
  "eventType": "IMS_CONNECTOR_ENABLED",
  "tenantId":  "tenant_foxit",
  "orgId":     "org_acme_law",
  "timestamp": "2026-05-17T10:00:00Z",
  "data": {
    "connectorId": "conn_sf_acme",
    "crmSlug":     "salesforce",
    "status":      "ACTIVE"
  }
}
```
