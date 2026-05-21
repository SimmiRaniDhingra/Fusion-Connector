# Fusion Connectors — Plan & Scope Requirements Document

**Version:** 1.2  
**Date:** 2026-05-07  
**Author:** Fusion Connectors Product Team  
**Status:** Draft for Review

**Changelog:**
- **v1.0** — Initial core platform scope (7 features, Merge.dev integration)
- **v1.1** — Added Section 5 (SDK & API Dual-Access Model), full REST API reference (Section 6), SDK reference (Section 7)
- **v1.2** — Merged IMS User & Admin Management scope: Role Hierarchy (Section 3.2), Role Mapping (Section 3.3), Admin Management UI (Section 3.4), updated auth model (Section 5), admin API endpoints (Sections 6.10–6.14), admin SDK (Sections 7.13–7.14), updated data model/security/phases/glossary. Added Section 16: Identified Gaps & Future Scope.

---

## 1. Executive Summary

Fusion Connectors (IMS — Integration Middleware Service) is an intermediary platform that enables Document Management Systems (DMS) and Agreement Management Systems (AMS) to surface CRM data natively within their workflows. IMS wraps the Merge.dev Unified CRM API and exposes it through a set of embeddable UI components and a REST/event-driven API layer.

**Every capability IMS exposes has two consumption paths:** a REST API (for server-side integrations and custom UI builds) and an official JavaScript/TypeScript SDK (for faster frontend and Node.js integration). No feature is SDK-only or API-only.

**Access is role-governed end-to-end.** IMS defines a four-level role hierarchy (Tenant Owner → Tenant Admin → Org Admin → Org User). Connecting DMS/AMS products configure a Role Map once — declaring how their own internal role names map to IMS roles — and IMS enforces the correct permissions automatically at every token issuance. A standalone admin portal (`manage.ims.io`) and an embeddable component (`<ims-admin-management />`) let Tenant Owners and Admins manage who can do what across all their customer organizations.

The user experience is designed so that document authors and signers perceive CRM data as being pulled directly into their documents — IMS is transparent middleware. Data access is always scoped to the individual user; no user can access another user's CRM data, and no connector is available to a user unless an administrator has explicitly enabled it for their organization.

---

## 2. Background & Problem Statement

### 2.1 The Integration Problem

DMS and AMS products need CRM data for common workflows:
- Auto-populating contract parties (contact name, email, company, title) from Salesforce or HubSpot
- Filling agreement templates with opportunity values, close dates, and stage names
- Attaching signed documents back to CRM deal records
- Triggering document workflows when a CRM opportunity reaches a qualifying stage

Today, each DMS/AMS must build and maintain individual CRM integrations. The cost is high (each integration takes 2–6 months), the coverage is low (typically only Salesforce + HubSpot), and the ongoing maintenance burden is significant as CRM APIs evolve.

### 2.2 The Merge.dev Opportunity

Merge.dev provides a Unified CRM API that normalizes 20+ CRM platforms into a single set of Common Models (Contacts, Accounts, Leads, Opportunities, Stages, Notes, Tasks, Engagements). A single integration to Merge gives access to all covered CRMs immediately, plus:
- **Merge Link** — embeddable OAuth UI component for end-user CRM authorization
- **Field Mapping** — integration-wide and per-linked-account custom field mapping
- **Custom Objects** — CRM-platform-specific non-standard object access
- **Webhooks** — real-time sync completion notifications
- **Remote Data / Passthrough** — access to unmapped or provider-specific fields

### 2.3 IMS as the Right Abstraction Layer

Rather than every DMS/AMS building directly on Merge, IMS provides:
- A shared credential and token vault (Merge API keys are never exposed to DMS/AMS products)
- A governed field mapping layer (admins control which fields are available and what they are called)
- Embeddable UI components that DMS/AMS products iframe or SDK-mount
- A document manifest standard for consistent field referencing across products
- Role-based access control — users only see what their org admin has enabled; admins only manage what the Tenant has authorized them for
- A dual-access surface (REST API + SDK) so consumer teams integrate in the style that suits their stack

### 2.4 The Multi-Admin Governance Problem

A DMS or AMS product is not managed by a single person. A typical integration team includes:
- An **integration lead** who registered the product with IMS and holds the master API key
- **Platform engineers** who build connector flows and need API/SDK access
- **Customer success managers** who configure connectors for individual customer orgs
- **Customer IT admins** (inside each customer org) who manage their own CRM connections

Without a formal role model, sharing the master `imsApiKey` is the only way to give team members access — a security risk with no audit trail. IMS solves this with explicit role assignment and a Role Map that lets connecting systems define eligibility from their own user directory.

---

## 3. System Architecture Overview

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                           External Products                                  │
│   ┌──────────────────────────┐          ┌──────────────────────────────────┐ │
│   │  DMS Product (e.g. Foxit)│          │  AMS Product                     │ │
│   │  Server  │  Frontend     │          │  Server  │  Frontend             │ │
│   └────┬─────┴──────┬────────┘          └────┬──────┴──────┬───────────────┘ │
│        │ REST API   │ SDK/iframe              │ REST API    │ SDK/iframe       │
└────────┼────────────┼────────────────────────┼─────────────┼─────────────────┘
         │            │                        │             │
         ▼            ▼                        ▼             ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                          IMS — Fusion Connectors                             │
│                                                                              │
│  ┌─────────────────────────────────────────────────────────────────────┐     │
│  │             IMS REST API  (api.ims.io/api/v1)                       │     │
│  │  Bearer imsApiKey (server) · orgToken (admin embed) ·               │     │
│  │  sessionToken (user embed)                                          │     │
│  └─────────────────────────────────────────────────────────────────────┘     │
│                                                                              │
│  ┌─────────────────────────────────────────────────────────────────────┐     │
│  │          IMS JavaScript / TypeScript SDK  (@fusion/ims-sdk)         │     │
│  │  Thin typed wrapper over REST API                                   │     │
│  └─────────────────────────────────────────────────────────────────────┘     │
│                                                                              │
│  ┌──────────────┐ ┌───────────────┐ ┌──────────────────┐ ┌──────────────┐   │
│  │<ims-market-  │ │<ims-admin-    │ │<ims-user-connect │ │<ims-admin-   │   │
│  │ place />     │ │ portal />     │ │ />               │ │ management/> │   │
│  │ orgToken     │ │ orgToken      │ │ sessionToken     │ │ adminToken   │   │
│  └──────┬───────┘ └──────┬────────┘ └────────┬─────────┘ └──────┬───────┘   │
│         │                │                   │                   │           │
│         ▼                ▼                   ▼                   ▼           │
│  ┌──────────────────────────────────────────────────────────────────────┐    │
│  │                        IMS Core Services                             │    │
│  │  Role Engine  │ Token Vault     │ Connector Lifecycle │ Field Maps   │    │
│  │  Org Manager  │ Audit Logger    │ Merge Proxy         │ Webhook Relay│    │
│  │  Admin Mgmt   │ Invite System   │ Document Manifest   │ Rate Limiter │    │
│  └──────────────────────────┬───────────────────────────────────────────┘    │
│                              │                                               │
└──────────────────────────────┼───────────────────────────────────────────────┘
                               │
          ┌────────────────────┴────────────────────┐
          ▼                                         ▼
┌─────────────────────┐             ┌───────────────────────────────────────┐
│  manage.ims.io      │             │         Merge.dev Platform            │
│  Admin portal       │             │  Merge Link │ CRM API │ Field Mapping │
│  (standalone UI)    │             │  Webhooks   │ Passthru│ Remote Data   │
└─────────────────────┘             └───────────────────────────────────────┘
                                                    │
                                                    ▼
                                    ┌───────────────────────────────────────┐
                                    │        CRM Platforms (20+)            │
                                    │  Salesforce · HubSpot · Pipedrive ... │
                                    └───────────────────────────────────────┘
```

### 3.1 Key Entities

| Entity | Description |
|---|---|
| **IMS Tenant** | A DMS or AMS product that has registered with IMS; holds the `imsApiKey` |
| **Tenant Owner** | The person or team who registered the Tenant; one per tenant; holds full control |
| **Tenant Admin** | A person assigned by the Tenant Owner to manage IMS across all orgs |
| **Org** | A customer organization within a DMS/AMS tenant |
| **Org Admin** | A person assigned to manage IMS for a single specific org |
| **Org User** | An end user within an org who connects their personal CRM and uses the canvas |
| **Connector** | An IMS-managed bridge to a specific CRM platform via Merge |
| **Linked Account** | A Merge `account_token` representing one User's CRM authorization |
| **Field Map** | Admin-defined mapping from Merge Common Model fields to display names and visibility rules |
| **Role Map** | A Tenant-level configuration table mapping DMS/AMS role strings to IMS roles |
| **Document Manifest** | A standardized JSON schema describing CRM field placeholders within a document |
| **Resolved Manifest** | A Document Manifest with `resolvedValue` populated from live CRM data |

---

### 3.2 Role Hierarchy & Permission Model

#### 3.2.1 Role Hierarchy

```
IMS
└── Tenant  (e.g. Foxit PDF Editor)
    │
    ├── Tenant Owner       ← 1 per tenant · registrant · full control · holds imsApiKey
    │
    ├── Tenant Admin       ← assigned by Tenant Owner · manages all orgs
    │
    └── Org  (e.g. Acme Corp)
        │
        ├── Org Admin      ← assigned by Tenant Admin or Owner · one org only
        │
        └── Org User       ← end user · connects personal CRM · uses canvas
```

#### 3.2.2 Role Definitions

**Tenant Owner**
- Auto-assigned to the user/service that called `POST /api/v1/tenants`
- Exactly one per tenant at all times; transferable to a Tenant Admin
- Has all permissions; only role that can assign/revoke Tenant Admins
- Only role that can rotate `imsApiKey` or initiate ownership transfer

**Tenant Admin**
- Assigned by the Tenant Owner
- Can manage all orgs (create orgs, enable/disconnect connectors, manage field maps)
- Can assign and revoke Org Admins within any org
- Can issue `orgToken` and `sessionToken` on behalf of any org
- Can configure the Tenant's Role Map
- Cannot assign other Tenant Admins, rotate `imsApiKey`, or transfer ownership

**Org Admin**
- Assigned by a Tenant Admin or Tenant Owner; scoped to a specific org
- Can enable, configure, disconnect connectors for their assigned org only
- Can manage field maps for their assigned org only
- Can issue `orgToken` and `sessionToken` scoped to their org
- Can view org-level audit logs
- Cannot create new orgs, access other orgs, or modify Role Maps

**Org User**
- Established when a `sessionToken` is issued for them (no explicit assignment needed)
- Can connect/disconnect their personal CRM accounts
- Can use the field canvas and trigger document resolves
- Cannot manage connectors, field maps, or other users

#### 3.2.3 Permission Matrix

| Permission | Tenant Owner | Tenant Admin | Org Admin | Org User |
|---|:---:|:---:|:---:|:---:|
| Register / update tenant | ✅ | ❌ | ❌ | ❌ |
| Rotate `imsApiKey` | ✅ | ❌ | ❌ | ❌ |
| Transfer tenant ownership | ✅ | ❌ | ❌ | ❌ |
| Assign / revoke Tenant Admins | ✅ | ❌ | ❌ | ❌ |
| Assign / revoke Org Admins (any org) | ✅ | ✅ | ❌ | ❌ |
| Assign / revoke Org Admins (own org) | ✅ | ✅ | ✅* | ❌ |
| Create orgs | ✅ | ✅ | ❌ | ❌ |
| Enable / disconnect connectors (any org) | ✅ | ✅ | ❌ | ❌ |
| Enable / disconnect connectors (own org) | ✅ | ✅ | ✅ | ❌ |
| Manage field maps (any org) | ✅ | ✅ | ❌ | ❌ |
| Manage field maps (own org) | ✅ | ✅ | ✅ | ❌ |
| Issue `orgToken` (any org) | ✅ | ✅ | ❌ | ❌ |
| Issue `orgToken` (own org) | ✅ | ✅ | ✅ | ❌ |
| Issue `sessionToken` | ✅ | ✅ | ✅ | ❌ |
| Connect personal CRM | ✅ | ✅ | ✅ | ✅ |
| Trigger document resolve | ✅ | ✅ | ✅ | ✅ |
| Configure Tenant Role Map | ✅ | ✅ | ❌ | ❌ |
| View tenant-wide audit logs | ✅ | ✅ | ❌ | ❌ |
| View org-level audit logs | ✅ | ✅ | ✅ | ❌ |
| Manage webhooks | ✅ | ✅ | ❌ | ❌ |
| View connector catalog | ✅ | ✅ | ✅ | ❌ |

> *Org Admins can assign co-Org-Admins within their own org only if `allowOrgAdminSelfAssign: true` is set in the tenant Role Map config.

#### 3.2.4 Assignment States

All admin assignments (Tenant Admin and Org Admin) move through these states:

| State | Meaning |
|---|---|
| `PENDING` | Invitation sent; user has not yet accepted |
| `ACTIVE` | Assignment in effect; user has full role permissions |
| `SUSPENDED` | Temporarily disabled; user retains the record but loses access until reinstated |
| `REVOKED` | Permanently removed |

---

### 3.3 Role Mapping from the Connecting System

#### 3.3.1 What It Solves

DMS/AMS products already maintain their own role system. Rather than maintaining a separate admin list inside IMS for every user, the Tenant declares a **Role Map** once. When the DMS/AMS issues an IMS token, it passes the user's external role — IMS resolves it to an IMS role automatically. The DMS/AMS is the **source of truth** for eligibility; IMS enforces the permissions.

#### 3.3.2 Role Map Example

```json
{
  "mappings": [
    { "externalRole": "integration_manager", "imsRole": "TENANT_ADMIN" },
    { "externalRole": "org_admin",           "imsRole": "ORG_ADMIN" },
    { "externalRole": "account_manager",     "imsRole": "ORG_ADMIN" },
    { "externalRole": "editor",              "imsRole": "ORG_USER" },
    { "externalRole": "viewer",              "imsRole": "ORG_USER" }
  ],
  "defaultRole": "ORG_USER",
  "allowOrgAdminSelfAssign": false
}
```

`TENANT_OWNER` cannot be assigned via the Role Map — it is set at registration and transferred manually only.

#### 3.3.3 Resolution at Token Issuance

When the DMS/AMS calls `POST /api/v1/tokens/org-token` with an `externalRole`:
1. IMS looks up the tenant's Role Map
2. Maps the external role → IMS role
3. Checks for an explicit override (explicit assignments win over Role Map derivations)
4. Issues the token JWT with the resolved IMS role and permission claims

If no role map is configured, IMS falls back to `defaultRole` (default: `ORG_USER`).

#### 3.3.4 Explicit Assignment vs. Role Map

| Mechanism | When to use |
|---|---|
| **Role Map** | DMS/AMS has role data and wants IMS permissions to flow automatically |
| **Explicit Assignment** | One-off assignments for specific people not in the DMS/AMS user directory |

Explicit assignments always take precedence over Role Map derivations.

---

### 3.4 IMS Admin Management UI

IMS provides a dedicated Admin Management interface in two forms:

| Form | Use case |
|---|---|
| **Standalone page** `manage.ims.io/admins` | Direct access for Tenant Owners/Admins without embedding |
| **Embeddable component** `<ims-admin-management />` | DMS/AMS embeds admin management inside their own settings area |

Both forms are served by the same API (Section 6.10–6.14). No capability is available in the standalone page that is not also available via the API.

#### 3.4.1 `manage.ims.io` Tabs

| Tab | Visible to | Purpose |
|---|---|---|
| **Tenant Admins** | Tenant Owner only | Invite, suspend, revoke Tenant Admins; initiate ownership transfer |
| **Org Admins** | Tenant Owner, Tenant Admins | Assign/revoke Org Admins across all orgs; filter by org; bulk assign |
| **Role Map** | Tenant Owner, Tenant Admins | Visual role map editor + live test panel |
| **Audit Log** | Tenant Owner, Tenant Admins | Filterable log of all admin management events with CSV export |
| **Settings** | Tenant Owner only | Invite expiry, notification preferences, SSO/SAML/OIDC configuration |

#### 3.4.2 Embeddable Component

```html
<ims-admin-management
  session-token="{tenantAdminSessionToken}"
  tenant-id="tenant_abc123"
  view="org-admins"
  org-id="org_xyz789"
></ims-admin-management>
```

| Attribute | Type | Description |
|---|---|---|
| `session-token` | string | Tenant Admin–scoped token from IMS |
| `tenant-id` | string | Identifies the tenant |
| `view` | string | `"all"` (default), `"tenant-admins"`, `"org-admins"`, `"role-map"`, `"audit-log"` |
| `org-id` | string | Scopes `view="org-admins"` to a single org |
| `read-only` | boolean | Render without assign/revoke actions |

**Events emitted:**

| Event | Payload |
|---|---|
| `admin:assigned` | `{ role, email, externalUserId, orgId? }` |
| `admin:revoked` | `{ role, email, orgId? }` |
| `role-map:updated` | `{ mappings, defaultRole }` |
| `ownership:transfer-requested` | `{ targetEmail }` |

---

## 4. Feature Scope

> **Note on role-gating:** All features in this section are role-gated per Section 3.2. "Admin" actions require at minimum `ORG_ADMIN` for their org; "User" actions require `ORG_USER`; tenant-wide actions require `TENANT_ADMIN` or `TENANT_OWNER`.

### Feature 1: Embeddable Connector Marketplace

**Goal:** Allow DMS/AMS products to surface an iframe or web component showing available CRM connectors, enabling admin users to browse, discover, and initiate setup.

#### 4.1.1 Functional Requirements

- **FR-1.1** IMS provides `<ims-marketplace />` (or iframe URL) that DMS/AMS products embed in their admin settings area.
- **FR-1.2** Displays all connectors IMS supports: CRM name, logo, description, connection status, supported objects.
- **FR-1.3** Connectors are categorized and searchable/filterable.
- **FR-1.4** Each connector card shows CRM logo, name, supported objects, and enabled/not-enabled badge for the Org.
- **FR-1.5** Accepts `orgToken` for authentication; `ORG_ADMIN` or higher required to initiate connector setup.
- **FR-1.6** Respects `allowedCrmSlugs` configured by the Tenant.
- **FR-1.7** DMS/AMS products can build their own marketplace UI by calling `GET /api/v1/connectors` directly.

#### 4.1.2 Supported CRM Connectors at Launch

| Tier | Connectors |
|---|---|
| Enterprise | Salesforce, HubSpot, Microsoft Dynamics 365 Sales, Zoho CRM |
| Mid-Market | Pipedrive, Copper, Close, Insightly, Zendesk Sell |
| Specialist | Affinity, Keap, Nutshell, SugarCRM, Vtiger, ActiveCampaign |
| Emerging | Accelo, Capsule, Pipeliner, Salesflare, Teamleader, Teamwork CRM |

---

### Feature 2: Admin Connector Enable, Connect & Settings Management

**Goal:** Allow Org Admins to enable a connector for their Org, configure its settings, and manage the connection lifecycle.

#### 4.2.1 Functional Requirements

- **FR-2.1** "Enable" action requires `ORG_ADMIN` role for the org.
- **FR-2.2** Connector setup displays: objects accessed, permissions required, connection mode (org-level vs. user-level).
- **FR-2.3** For org-level connections, IMS initiates a Merge Link flow scoped to the admin's credentials.
- **FR-2.4** For user-level connections, the admin enables the connector and sets policy; users connect individually (Feature 5).
- **FR-2.5** Connector settings include: status, last sync, sync frequency, enabled objects, re-auth trigger, error logs.
- **FR-2.6** Merge `account_token` stored encrypted; never returned to DMS/AMS.
- **FR-2.7** Admin can restrict connector to specific external role names (`allowedRoles` field on connector record).
- **FR-2.8** All connector lifecycle actions available via Admin Portal UI and IMS REST API/SDK.

---

### Feature 3: Admin Connector Disconnect

- **FR-3.1** Admins can disconnect from Admin Portal UI or `DELETE /api/v1/orgs/{id}/connectors/{connectorId}?force=true`.
- **FR-3.2** Preview (force=false) shows what will be affected before executing.
- **FR-3.3** Disconnect: deletes Merge linked account, marks IMS record `DISCONNECTED`, cascades to all user connections, emits `IMS_CONNECTOR_DISCONNECTED` webhook.
- **FR-3.4** Field mappings retained in `PAUSED` state for reconnect without reconfiguration.
- **FR-3.5** Cached CRM data purged within 24 hours.

---

### Feature 4: Admin Field Naming and Mapping Management

**Goal:** Admins define which CRM fields are visible, what they are called, and how they map to Merge Common Model fields.

#### 4.4.1 Merge Common Model Fields

**Contact:** `first_name`, `last_name`, `email_addresses`, `phone_numbers`, `account`, `title`, `lead_source`, `modified_at`

**Account:** `name`, `description`, `industry`, `website`, `number_of_employees`, `addresses`, `phone_numbers`, `owner`

**Lead:** `first_name`, `last_name`, `title`, `company`, `lead_source`, `email_addresses`, `phone_numbers`, `converted_date`, `owner`

**Opportunity:** `name`, `description`, `amount`, `close_date`, `stage`, `owner`, `account`, `probability`, `last_activity_at`

**Stage:** `name`, `stage_order`

**Note / Task / Engagement** (abbreviated):
- Notes: `content`, `contact`, `account`, `opportunity`, `author`, `modified_at`
- Tasks: `subject`, `content`, `status`, `due_date`, `assignee`, `contact`, `account`
- Engagements: `subject`, `type`, `direction`, `date`, `duration`, `account`, `contacts`

#### 4.4.2 Three-Layer Field Mapping Model

```
Layer 1: Merge Common Model (Merge normalizes CRM-specific → Common Model)
Layer 2: IMS Org-Level Field Map (admin renames, hides, groups fields)
Layer 3: Document Manifest (how fields appear on the document)
```

#### 4.4.3 Functional Requirements

- **FR-4.1** All field map operations available via Admin Portal UI and IMS API/SDK.
- **FR-4.2** Per field: rename display label, toggle visibility, mark required, set fallback value.
- **FR-4.3** Custom field groups (e.g., "Contract Parties", "Deal Details") organizable in the user picker.
- **FR-4.4** Remote Fields (platform custom fields) mappable via Merge Field Mapping API with coverage percentages and JMESPath for nested fields.
- **FR-4.5** Field map changes take effect immediately for new document sessions.
- **FR-4.6** Field maps versioned; admin can view history and roll back.
- **FR-4.7** Field maps exportable/importable as JSON.

---

### Feature 5: User-Level Connector Authorization

**Goal:** Users authenticate their personal CRM account for connectors their admin has enabled.

#### 4.5.1 Architecture Rationale

Each user gets their own Merge Linked Account (`account_token`). IMS uses that user's token for resolve calls — users only ever see their own CRM records.

#### 4.5.2 Functional Requirements

- **FR-5.1** `<ims-user-connect />` component and equivalent API/magic-link flow both supported.
- **FR-5.2** Only shows connectors the Org Admin has enabled.
- **FR-5.3** Connect flow: Merge Link (UI) or `magicLinkUrl` redirect (API).
- **FR-5.4** On success, IMS exchanges `public_token` → `account_token` and stores encrypted.
- **FR-5.5** One linked account per CRM per user (Merge limit).
- **FR-5.6** User can disconnect via UI or `DELETE /api/v1/users/{userId}/connections/{crmSlug}`.
- **FR-5.7** Org Admin disconnect (Feature 3) invalidates all user connections for that CRM in the org.
- **FR-5.8** IMS emits `USER_CONNECTED` / `USER_DISCONNECTED` events.
- **FR-5.9** Expired connections show reconnect prompt inline in document editor.

#### 4.5.3 Token Vault Design

```json
{
  "imsUserId": "usr_abc123",
  "orgId": "org_xyz789",
  "tenantId": "tenant_foxit",
  "crmSlug": "salesforce",
  "mergeAccountToken": "<AES-256-GCM encrypted>",
  "status": "ACTIVE | EXPIRED | REVOKED",
  "connectedAt": "2026-05-07T10:00:00Z",
  "lastSyncAt": "2026-05-07T14:30:00Z"
}
```

---

### Feature 6: Embeddable Document Field Canvas & Document Manifest

#### 4.6.1 Document Manifest Standard (v1.0)

```json
{
  "manifestVersion": "1.0",
  "documentId": "doc_abc123",
  "tenantId": "tenant_foxit",
  "orgId": "org_xyz789",
  "createdAt": "2026-05-07T10:00:00Z",
  "connectors": [
    { "connectorId": "conn_salesforce_org_xyz789", "crmSlug": "salesforce",
      "requiredObjects": ["Contact", "Opportunity", "Account"] }
  ],
  "fields": [
    {
      "fieldId": "fld_001",
      "imsFieldKey": "contact.first_name",
      "displayLabel": "Recipient First Name",
      "objectType": "Contact",
      "mergeFieldPath": "first_name",
      "isMergeCommonModel": true,
      "fallbackValue": "",
      "position": { "pageNumber": 1, "x": 120.5, "y": 340.2, "width": 180.0, "height": 24.0 },
      "formatting": { "fontFamily": "Arial", "fontSize": 12, "textAlign": "left" },
      "resolutionMode": "USER_LINKED_ACCOUNT",
      "required": true
    }
  ]
}
```

**resolutionMode values:** `USER_LINKED_ACCOUNT` · `ORG_LINKED_ACCOUNT` · `STATIC`

#### 4.6.2 Functional Requirements

- **FR-6.1** `<ims-field-canvas />` overlays the document rendering area; host provides page dimensions.
- **FR-6.2** Field picker sidebar lists all visible fields for the user per the org's field map.
- **FR-6.3** Drag-and-drop field placement; preview shows live CRM data.
- **FR-6.4** Fields resizable, repositionable, deletable.
- **FR-6.5** Canvas emits `manifest:updated` on every change with the full manifest JSON.
- **FR-6.6** Initializable with an existing manifest for re-editing.
- **FR-6.7** Fields hidden by admin show a warning badge.
- **FR-6.8** DMS/AMS products with custom editors can use `POST /api/v1/manifests/validate` to validate programmatically built manifests.

---

### Feature 7: Runtime Data Merge (Print CRM Data at Send/Share Time)

#### 4.7.1 Functional Requirements

- **FR-7.1** DMS/AMS calls `POST /api/v1/resolve` with manifest and sender's userId at send time.
- **FR-7.2** IMS resolves each field: fetches CRM record via the user's token, extracts value, applies formatting, falls back on null.
- **FR-7.3** IMS returns Resolved Manifest with `resolvedValue` on every field.
- **FR-7.4** DMS/AMS renders the final document — IMS never modifies the document file.
- **FR-7.5** Expired tokens return `RESOLUTION_ERROR` with `reconnectUrl`.
- **FR-7.6** Resolved values cached per `{userId, crmSlug, objectType, recordId}` for configurable TTL (default 5 min).
- **FR-7.7** All resolutions logged to audit trail.
- **FR-7.8** No CRM data stored persistently beyond the TTL.
- **FR-7.9** Preview Resolve available (`previewOnly: true`) before final send.

#### 4.7.2 CRM Context Linking

```json
"context": {
  "Contact":     { "mergeObjectId": "contact_abc" },
  "Opportunity": { "mergeObjectId": "opp_xyz" },
  "Account":     { "mergeObjectId": "acc_123" }
}
```

If no context provided, IMS uses smart defaults (first active opportunity + associated contact and account for the user).

---

## 5. SDK and API Dual-Access Model

### 5.1 Design Principle

Every IMS capability is available through two paths:

| Path | Package / Base URL | Best for |
|---|---|---|
| **REST API** | `https://api.ims.io/api/v1` | Server-to-server, language-agnostic, custom UI |
| **JS/TS SDK** | `npm install @fusion/ims-sdk` | Node.js, React/Vue, typed integration |

The SDK is a thin typed wrapper. Any SDK call produces an identical HTTP request to a raw API call.

### 5.2 Consumer Types and Authentication

IMS recognizes four caller identity types:

| Caller | Credential | How Obtained | Permitted Scope |
|---|---|---|---|
| **Tenant Owner** | `imsApiKey` (long-lived Bearer) | Issued at registration; rotatable | Everything including role assignment, key rotation, ownership transfer |
| **Tenant Admin** | `imsApiKey` (same key, role-gated internally) OR scoped `adminToken` (future — see Section 16) | Tenant Owner issues; or role-map derivation | All org management; cannot rotate key or assign Tenant Admins |
| **Org Admin (embed)** | `orgToken` (short-lived JWT, 15 min) | Tenant/Admin server calls `POST /api/v1/tokens/org-token` with `externalRole` | Org-scoped operations; connectors, field maps |
| **Org User (embed)** | `sessionToken` (short-lived JWT, 15 min) | Tenant/Admin server calls `POST /api/v1/tokens/user-session` with `externalRole` | User-scoped: connect CRM, trigger resolves, canvas |

**Rule:** Frontends (embed components or custom UI) never hold the `imsApiKey`. All token issuance happens server-side.

### 5.3 Authentication Headers

```
Authorization: Bearer <credential>
Content-Type: application/json
X-IMS-Tenant-Id: <tenantId>       (required for orgToken and sessionToken calls)
```

### 5.4 Standard Error Envelope

```json
{
  "error": {
    "code": "CONNECTOR_NOT_FOUND",
    "message": "No connector with id 'conn_abc' found for org 'org_xyz'.",
    "requestId": "req_def456",
    "docsUrl": "https://docs.ims.io/errors/CONNECTOR_NOT_FOUND"
  }
}
```

| HTTP Status | Code | Meaning |
|---|---|---|
| `400` | `VALIDATION_ERROR` | Body failed schema validation |
| `401` | `UNAUTHORIZED` | Missing or invalid credential |
| `403` | `FORBIDDEN` | Valid credential but insufficient role for this operation |
| `404` | `NOT_FOUND` | Resource does not exist or not visible to this caller |
| `409` | `CONFLICT` | Resource already exists |
| `422` | `UNPROCESSABLE` | Semantically invalid request |
| `429` | `RATE_LIMITED` | Too many requests; `retryAfterMs` in response |
| `502` | `UPSTREAM_ERROR` | Merge.dev returned an error; `upstreamCode` in response |

### 5.5 Pagination

```
GET /api/v1/connectors?limit=20&cursor=<cursor>
```
```json
{ "data": [...], "pagination": { "hasMore": true, "nextCursor": "cur_abc", "total": 47 } }
```

### 5.6 Role-Based Token Claims

When issuing `orgToken` or `sessionToken`, the server passes the user's `externalRole`. IMS resolves it via the Role Map and embeds the IMS role as a JWT claim. The token carries `imsRole`, `orgId`, `tenantId`, and `scopes` — all verified on every API call.

```json
POST /api/v1/tokens/org-token
{
  "orgId": "org_xyz789",
  "externalUserId": "foxit_user_5432",
  "externalRole": "org_admin",
  "email": "carol@acme.com",
  "expiresInMinutes": 15
}
```

IMS resolves: `"org_admin"` → `ORG_ADMIN` (via Role Map) → issues token with full Org Admin permission set for `org_xyz789`.

If the same user has an explicit override (e.g., explicitly assigned as `ORG_ADMIN`), the explicit assignment takes precedence regardless of the `externalRole` passed.

---

## 6. IMS REST API — Full Reference

**Base URL:** `https://api.ims.io/api/v1`  
**Protocol:** HTTPS only · JSON bodies · URL-based versioning (`/v1`)

---

### 6.1 Tenant Management

#### 6.1.1 Register Tenant
```
POST /api/v1/tenants
```
**Auth:** None (rate-limited: 10/hour per IP)

**Request body:**
```json
{
  "name": "Foxit PDF Editor",
  "contactEmail": "integrations@foxit.com",
  "webhookUrl": "https://app.foxit.com/ims/webhooks",
  "webhookSecret": "whsec_your_signing_secret",
  "allowedOrigins": ["https://app.foxit.com"],
  "allowedCrmSlugs": ["salesforce", "hubspot", "pipedrive"]
}
```

**Response 201:**
```json
{
  "tenantId": "tenant_abc123",
  "name": "Foxit PDF Editor",
  "imsApiKey": "ims_live_xxxxxxxxxxxxxxxxxxx",
  "createdAt": "2026-05-07T10:00:00Z"
}
```
> Store `imsApiKey` server-side only. It cannot be retrieved again; rotate via `POST /api/v1/tenants/{id}/rotate-key`.

**Errors:** `400 VALIDATION_ERROR`, `409 CONFLICT`

---

#### 6.1.2 Get Tenant
```
GET /api/v1/tenants/{tenantId}
```
**Auth:** Bearer `imsApiKey`

**Response 200:** Tenant object (name, webhookUrl, allowedCrmSlugs, createdAt — no `imsApiKey`).

---

#### 6.1.3 Update Tenant
```
PATCH /api/v1/tenants/{tenantId}
```
**Auth:** Bearer `imsApiKey` (Tenant Owner only for security fields; Tenant Admins for non-security fields)

**Request body:** Any subset of `name`, `webhookUrl`, `webhookSecret`, `allowedOrigins`, `allowedCrmSlugs`.

**Response 200:** Updated tenant object.

---

#### 6.1.4 Rotate API Key
```
POST /api/v1/tenants/{tenantId}/rotate-key
```
**Auth:** Bearer `imsApiKey` (Tenant Owner only)

Immediately invalidates the existing key and issues a new one.

**Response 200:** `{ "imsApiKey": "ims_live_yyy_new_key" }`

---

### 6.2 Organization Management

#### 6.2.1 Create Org
```
POST /api/v1/orgs
```
**Auth:** Bearer `imsApiKey` (Tenant Admin or Owner)

**Request body:**
```json
{
  "externalOrgId": "foxit_customer_9876",
  "name": "Acme Corp",
  "adminEmail": "admin@acme.com"
}
```

**Response 201:**
```json
{
  "orgId": "org_xyz789",
  "externalOrgId": "foxit_customer_9876",
  "tenantId": "tenant_abc123",
  "name": "Acme Corp",
  "createdAt": "2026-05-07T10:00:00Z"
}
```
**Errors:** `400`, `409 CONFLICT` (externalOrgId already exists for this tenant)

---

#### 6.2.2 Get Org
```
GET /api/v1/orgs/{orgId}
```
**Auth:** Bearer `imsApiKey` OR `orgToken`

**Response 200:** Org object plus `connectorCount`, `activeUserConnectionCount`.

---

#### 6.2.3 List Org Connectors
```
GET /api/v1/orgs/{orgId}/connectors?status=ACTIVE
```
**Auth:** Bearer `imsApiKey` OR `orgToken`

**Response 200:** Paginated list of connector status objects (connectorId, crmSlug, status, syncFrequency, lastSyncAt, userConnectionCount).

---

### 6.3 Connector Catalog & Lifecycle

#### 6.3.1 List Available Connectors
```
GET /api/v1/connectors?tier=enterprise&search=sales&limit=50
```
**Auth:** Bearer `imsApiKey` OR `orgToken`

**Response 200:** Paginated catalog (crmSlug, crmName, logoUrl, tier, supportedObjects, supportedOperations, authMethod).

---

#### 6.3.2 Enable Connector for Org
```
POST /api/v1/orgs/{orgId}/connectors
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (ORG_ADMIN+)

**Request body:**
```json
{
  "crmSlug": "salesforce",
  "connectionMode": "USER_LEVEL",
  "enabledObjects": ["Contact", "Account", "Opportunity"],
  "syncFrequency": "DAILY",
  "allowedRoles": ["sales_rep", "account_manager"]
}
```

**Response 201:** Connector record with `status: "PENDING_AUTH"`.

For `ORG_LEVEL` connectors: call `POST /api/v1/merge/link-token/org` next to start Merge Link flow.  
For `USER_LEVEL` connectors: status becomes `ACTIVE` immediately; users connect individually.

**Errors:** `404 NOT_FOUND` (crmSlug not in catalog), `409 CONFLICT`

---

#### 6.3.3 Get Connector Details
```
GET /api/v1/orgs/{orgId}/connectors/{connectorId}
```
**Auth:** Bearer `imsApiKey` OR `orgToken`

**Response 200:** Full connector object including status, lastSyncAt, lastSyncError, userConnectionCount.

---

#### 6.3.4 Update Connector Settings
```
PATCH /api/v1/orgs/{orgId}/connectors/{connectorId}
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (ORG_ADMIN+)

**Request body:** Subset of `enabledObjects`, `syncFrequency`, `allowedRoles`.

---

#### 6.3.5 Disconnect Connector
```
DELETE /api/v1/orgs/{orgId}/connectors/{connectorId}?force=false
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (ORG_ADMIN+)

**force=false (preview):**
```json
{ "wouldDisconnect": { "orgConnector": "...", "userConnectionCount": 8, "pausedFieldMaps": 1 },
  "message": "Pass ?force=true to confirm." }
```

**force=true (execute):**
```json
{ "connectorId": "...", "status": "DISCONNECTED", "userConnectionsRevoked": 8, "fieldMapsPaused": 1 }
```

**Errors:** `422 UNPROCESSABLE` (sync in progress; retry in 60s)

---

#### 6.3.6 Trigger Manual Sync
```
POST /api/v1/orgs/{orgId}/connectors/{connectorId}/sync
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (ORG_ADMIN+)

**Response 202:** `{ "syncJobId": "sync_job_001", "status": "QUEUED" }`

---

### 6.4 Authentication & Token Management

#### 6.4.1 Issue Org Token
```
POST /api/v1/tokens/org-token
```
**Auth:** Bearer `imsApiKey` (Tenant Admin or Owner)

**Request body:**
```json
{
  "orgId": "org_xyz789",
  "externalUserId": "foxit_user_5432",
  "externalRole": "org_admin",
  "email": "carol@acme.com",
  "expiresInMinutes": 15,
  "scopes": ["connectors:write", "field-maps:write"]
}
```

**Available scopes:** `marketplace:read`, `connectors:read`, `connectors:write`, `field-maps:read`, `field-maps:write`, `user-connections:read`

**Response 200:** `{ "orgToken": "eyJ...", "expiresAt": "..." }`

---

#### 6.4.2 Issue User Session Token
```
POST /api/v1/tokens/user-session
```
**Auth:** Bearer `imsApiKey` (Tenant/Org Admin)

**Request body:**
```json
{
  "orgId": "org_xyz789",
  "externalUserId": "foxit_user_5432",
  "email": "sarah@acme.com",
  "externalRole": "editor",
  "expiresInMinutes": 15,
  "scopes": ["connections:write", "resolve:execute", "canvas:write"]
}
```

**Available user scopes:** `connections:read`, `connections:write`, `resolve:execute`, `canvas:read`, `canvas:write`

**Response 200:** `{ "sessionToken": "eyJ...", "imsUserId": "usr_abc123", "expiresAt": "..." }`

---

#### 6.4.3 Create Merge Link Token (Org-Level)
```
POST /api/v1/merge/link-token/org
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (ORG_ADMIN+)

**Request body:** `{ "orgId", "connectorId", "crmSlug", "linkExpiryMinutes": 30 }`

**Response 200:** `{ "linkToken", "expiresAt", "mergePublicKey", "instructions" }`

---

#### 6.4.4 Create Merge Link Token (User-Level)
```
POST /api/v1/merge/link-token/user
```
**Auth:** Bearer `imsApiKey` OR `sessionToken` (connections:write)

**Request body:** `{ "imsUserId", "orgId", "crmSlug", "linkExpiryMinutes": 20 }`

**Response 200:** `{ "linkToken", "magicLinkUrl", "expiresAt", "mergePublicKey" }`

`magicLinkUrl` is an alternative redirect-based flow (no Merge Link component required).

---

#### 6.4.5 Exchange Public Token
```
POST /api/v1/merge/exchange
```
**Auth:** Bearer `imsApiKey` OR `sessionToken`

**Request body:**
```json
{
  "publicToken": "public_token_from_merge_link",
  "imsUserId": "usr_abc123",
  "orgId": "org_xyz789",
  "crmSlug": "salesforce",
  "connectionMode": "USER_LEVEL"
}
```

**Response 200:** `{ "connectionId", "status": "ACTIVE", "connectedAt" }` (account_token stored internally; never returned)

**Errors:** `410 GONE` (token already exchanged/expired), `502 UPSTREAM_ERROR`

---

### 6.5 Field Mapping

#### 6.5.1 List Remote Fields
```
GET /api/v1/orgs/{orgId}/connectors/{connectorId}/remote-fields?objectType=Account
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (field-maps:read)

**Response 200:** Paginated list of `{ remoteFieldId, remoteFieldName, crmLabel, objectType, dataType, coveragePercent, sampleValues[] }`.

---

#### 6.5.2 Get Field Map
```
GET /api/v1/orgs/{orgId}/connectors/{connectorId}/field-map?version=3
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (field-maps:read)

**Response 200:** `{ fieldMapId, version, updatedAt, groups[], fields[] }` where each field has `imsFieldKey`, `displayLabel`, `visible`, `required`, `fallbackValue`, `groupId`.

---

#### 6.5.3 Replace Field Map
```
PUT /api/v1/orgs/{orgId}/connectors/{connectorId}/field-map
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (field-maps:write)

**Request body:** `{ "groups": [...], "fields": [...] }` — replaces entire map; increments version.

---

#### 6.5.4 Patch Field Map
```
PATCH /api/v1/orgs/{orgId}/connectors/{connectorId}/field-map
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (field-maps:write)

**Request body:** `{ "upsertFields": [...], "removeFields": ["opportunity.probability"], "upsertGroups": [], "removeGroups": [] }`

---

#### 6.5.5 Get Field Map Version History
```
GET /api/v1/orgs/{orgId}/connectors/{connectorId}/field-map/versions
```
**Response 200:** List of `{ version, updatedAt, updatedByEmail, changeCount }`.

---

#### 6.5.6 Roll Back Field Map
```
POST /api/v1/orgs/{orgId}/connectors/{connectorId}/field-map/rollback
```
**Request body:** `{ "targetVersion": 2 }`

**Response 200:** Restored field map with new version number.

---

### 6.6 User Connections

#### 6.6.1 List User's Connections
```
GET /api/v1/users/{imsUserId}/connections
```
**Auth:** Bearer `imsApiKey` OR `sessionToken` (connections:read — users can only read their own)

**Response 200:** Paginated list of `{ connectionId, crmSlug, crmName, status, connectedAt, lastSyncAt }`.

---

#### 6.6.2 Get Single Connection
```
GET /api/v1/users/{imsUserId}/connections/{crmSlug}
```
**Response 200:** Connection object plus `lastSyncStatus`, `tokenHealth` (`HEALTHY | EXPIRING_SOON | EXPIRED | UNKNOWN`).

---

#### 6.6.3 Disconnect User Connection
```
DELETE /api/v1/users/{imsUserId}/connections/{crmSlug}
```
**Auth:** Bearer `imsApiKey` OR `sessionToken` (connections:write — users can only disconnect their own)

**Response 200:** `{ "status": "REVOKED", "revokedAt": "..." }`

---

#### 6.6.4 Get Reconnect Link (Expired Token)
```
POST /api/v1/users/{imsUserId}/connections/{crmSlug}/reconnect
```
**Response 200:** `{ "linkToken", "magicLinkUrl", "expiresAt" }`

---

### 6.7 Document Manifest & Resolve

#### 6.7.1 Validate Manifest
```
POST /api/v1/manifests/validate
```
**Auth:** Bearer `imsApiKey` OR `sessionToken` (canvas:write)

**Request body:** Full Document Manifest JSON.

**Response 200:**
```json
{
  "valid": true,
  "fieldCount": 12,
  "warnings": [{ "fieldId": "fld_003", "code": "FIELD_LOW_COVERAGE", "message": "..." }]
}
```
Or on failure: `{ "valid": false, "errors": [{ "fieldId": "fld_007", "code": "FIELD_KEY_NOT_FOUND", "message": "..." }] }`

---

#### 6.7.2 Resolve Manifest
```
POST /api/v1/resolve
```
**Auth:** Bearer `imsApiKey` OR `sessionToken` (resolve:execute)

**Request body:**
```json
{
  "documentId": "doc_abc123",
  "manifest": { "...": "full manifest JSON" },
  "resolveForUserId": "usr_abc123",
  "previewOnly": false,
  "context": {
    "Contact": { "mergeObjectId": "contact_abc" },
    "Opportunity": { "mergeObjectId": "opp_xyz" }
  },
  "options": { "cacheTtlSeconds": 300, "failOnMissingContext": false }
}
```

**Response 200:**
```json
{
  "documentId": "doc_abc123",
  "resolvedAt": "2026-05-07T14:30:00Z",
  "resolveId": "res_001",
  "fields": [
    { "fieldId": "fld_001", "resolvedValue": "Sarah", "status": "RESOLVED", "source": "salesforce", "cacheHit": false },
    { "fieldId": "fld_002", "resolvedValue": "$125,000.00", "status": "RESOLVED", "source": "salesforce", "cacheHit": true },
    { "fieldId": "fld_003", "resolvedValue": "Standard", "status": "FALLBACK", "fallbackReason": "Remote field returned null" },
    { "fieldId": "fld_004", "resolvedValue": null, "status": "RESOLUTION_ERROR",
      "errorCode": "TOKEN_EXPIRED", "reconnectUrl": "https://app.ims.io/reconnect?token=eyJ..." }
  ],
  "errors": []
}
```

**Field `status` values:** `RESOLVED` · `FALLBACK` · `RESOLUTION_ERROR` · `STATIC`

---

#### 6.7.3 Preview Resolve
```
POST /api/v1/resolve/preview
```
Identical to `/resolve` but always `previewOnly: true`. No audit log entry written.

---

### 6.8 Webhook Management

#### 6.8.1 Register Webhook
```
POST /api/v1/webhooks
```
**Auth:** Bearer `imsApiKey` (Tenant Admin or Owner)

**Request body:**
```json
{
  "url": "https://app.foxit.com/ims/webhooks",
  "secret": "whsec_your_signing_secret",
  "events": ["IMS_CONNECTOR_ENABLED", "IMS_CONNECTOR_DISCONNECTED",
             "IMS_CONNECTOR_SYNC_COMPLETED", "IMS_CONNECTOR_ERROR",
             "USER_CONNECTED", "USER_DISCONNECTED", "USER_TOKEN_EXPIRED",
             "ADMIN_ASSIGNED", "ADMIN_REVOKED"]
}
```

Use `"events": ["*"]` to subscribe to all events.

---

#### 6.8.2 Webhook Event Envelope

```json
{
  "eventId": "evt_abc123",
  "eventType": "USER_CONNECTED",
  "tenantId": "tenant_abc123",
  "orgId": "org_xyz789",
  "occurredAt": "2026-05-07T14:00:00Z",
  "data": { "...event-specific payload..." }
}
```

Signed with `X-IMS-Signature: sha256=<hmac>` using the tenant's `webhookSecret`.

**Key event `data` payloads:**
- `USER_CONNECTED`: `{ imsUserId, crmSlug, connectionId }`
- `IMS_CONNECTOR_SYNC_COMPLETED`: `{ connectorId, crmSlug, syncDurationMs, recordsCounted }`
- `USER_TOKEN_EXPIRED`: `{ imsUserId, crmSlug, reconnectUrl }`
- `ADMIN_ASSIGNED`: `{ imsRole, email, externalUserId, orgId? }`
- `ADMIN_REVOKED`: `{ imsRole, email, orgId? }`

---

#### 6.8.3 Test Webhook
```
POST /api/v1/webhooks/test
```
**Response 200:** `{ "delivered": true, "responseStatusCode": 200, "latencyMs": 143 }`

---

### 6.9 Audit Logs

#### 6.9.1 Query Audit Logs
```
GET /api/v1/audit-logs
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (ORG_ADMIN+ for org-scoped queries)

**Query params:** `orgId`, `userId`, `action`, `crmSlug`, `from`, `to`, `limit` (max 1000), `cursor`

**`action` categories:** `RESOLVE`, `CONNECT`, `DISCONNECT`, `FIELD_MAP_UPDATE`, `ADMIN_MANAGEMENT`

**Response 200:** Paginated list of log entries with `logId`, `action`, `imsUserId`, `orgId`, `crmSlug`, `resolvedAt`, `ipAddress`.

---

### 6.10 Admin Management — Tenant Admins

#### 6.10.1 List Tenant Admins
```
GET /api/v1/tenants/{tenantId}/admins?status=ACTIVE
```
**Auth:** Bearer `imsApiKey` (Tenant Owner only)

**Response 200:** Paginated list of `{ assignmentId, imsRole, email, externalUserId, status, assignedAt, assignedByEmail, acceptedAt, lastActiveAt }`.

---

#### 6.10.2 Assign Tenant Admin
```
POST /api/v1/tenants/{tenantId}/admins
```
**Auth:** Bearer `imsApiKey` (Tenant Owner only)

**Request body:**
```json
{
  "email": "alice@foxit.com",
  "externalUserId": "foxit_user_001",
  "sendInvite": true,
  "inviteMessage": "Hi Alice, you've been added as an IMS admin for our Foxit integration."
}
```

| Field | Required | Description |
|---|---|---|
| `email` | Conditional | Required if `sendInvite: true` |
| `externalUserId` | Conditional | At least one of `email` or `externalUserId` must be provided |
| `sendInvite` | No | `true` → status: PENDING (email sent); `false` → status: ACTIVE immediately |
| `inviteMessage` | No | Optional personal note in invitation email |

**Response 201:** Assignment record with `status: "PENDING"` or `"ACTIVE"`, `inviteExpiresAt`.

**Errors:** `403 FORBIDDEN` (not Tenant Owner), `409 CONFLICT`

---

#### 6.10.3 Update Tenant Admin Assignment
```
PATCH /api/v1/tenants/{tenantId}/admins/{assignmentId}
```
**Auth:** Bearer `imsApiKey` (Tenant Owner only)

**Body:** `{ "status": "SUSPENDED" }` — valid transitions: `ACTIVE→SUSPENDED`, `SUSPENDED→ACTIVE`, any→`REVOKED`.

---

#### 6.10.4 Revoke Tenant Admin
```
DELETE /api/v1/tenants/{tenantId}/admins/{assignmentId}
```
**Auth:** Bearer `imsApiKey` (Tenant Owner only)

**Response 200:** `{ "assignmentId", "status": "REVOKED", "revokedAt" }`

---

#### 6.10.5 Resend Invitation
```
POST /api/v1/tenants/{tenantId}/admins/{assignmentId}/resend-invite
```
**Auth:** Bearer `imsApiKey` (Tenant Owner only). Resets `inviteExpiresAt`.

**Errors:** `422 UNPROCESSABLE` (assignment not in PENDING state)

---

### 6.11 Admin Management — Org Admins

#### 6.11.1 List Org Admins
```
GET /api/v1/orgs/{orgId}/admins?status=ACTIVE
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (ORG_ADMIN+)

**Response 200:** List of `{ assignmentId, imsRole, email, externalUserId, status, assignedAt, source ("EXPLICIT"|"ROLE_MAP") }`.

---

#### 6.11.2 Assign Org Admin
```
POST /api/v1/orgs/{orgId}/admins
```
**Auth:** Bearer `imsApiKey` (Tenant Admin/Owner) OR `orgToken` (ORG_ADMIN, only if `allowOrgAdminSelfAssign: true`)

**Request body:** `{ email, externalUserId, sendInvite, inviteMessage }` (same shape as 6.10.2).

**Response 201:** Assignment record.

**Errors:** `403 FORBIDDEN` (Org Admin but self-assign disabled)

---

#### 6.11.3 Bulk Assign Org Admin
```
POST /api/v1/orgs/admins/bulk
```
**Auth:** Bearer `imsApiKey` (Tenant Admin/Owner)

**Request body:** `{ email, externalUserId, orgIds: ["org_1", "org_2", ...], sendInvite }`

**Response 200:** `{ "created": [{ orgId, assignmentId, status }], "skipped": [{ orgId, reason }] }`

---

#### 6.11.4 Update / Revoke Org Admin
```
PATCH /api/v1/orgs/{orgId}/admins/{assignmentId}
DELETE /api/v1/orgs/{orgId}/admins/{assignmentId}
```
**Auth:** Bearer `imsApiKey` OR `orgToken` (ORG_ADMIN with self-assign; only their own created assignments)

---

### 6.12 Ownership Transfer

#### 6.12.1 Initiate Transfer
```
POST /api/v1/tenants/{tenantId}/transfer-ownership
```
**Auth:** Bearer `imsApiKey` (Tenant Owner only)

**Request body:** `{ "targetAssignmentId": "ta_001", "confirmationMessage": "..." }`

`targetAssignmentId` must reference an ACTIVE Tenant Admin.

**Response 200:** `{ transferId, status: "PENDING_ACCEPTANCE", targetEmail, acceptanceDeadline }`

---

#### 6.12.2 Accept Transfer
```
POST /api/v1/tenants/{tenantId}/transfer-ownership/{transferId}/accept
```
Target admin must accept within 48 hours. On acceptance: previous owner demoted to Tenant Admin.

**Response 200:** `{ newOwnerEmail, previousOwnerEmail, previousOwnerNewRole: "TENANT_ADMIN" }`

---

#### 6.12.3 Cancel Transfer
```
DELETE /api/v1/tenants/{tenantId}/transfer-ownership/{transferId}
```
**Auth:** Bearer `imsApiKey` (current Tenant Owner)

---

### 6.13 Role Map Configuration

#### 6.13.1 Get Role Map
```
GET /api/v1/tenants/{tenantId}/role-map
```
**Auth:** Bearer `imsApiKey` (Tenant Admin or Owner)

**Response 200:**
```json
{
  "roleMapId": "rm_001",
  "mappings": [
    { "externalRole": "org_admin", "imsRole": "ORG_ADMIN" },
    { "externalRole": "editor", "imsRole": "ORG_USER" }
  ],
  "defaultRole": "ORG_USER",
  "allowOrgAdminSelfAssign": false,
  "updatedAt": "2026-05-01T09:00:00Z",
  "updatedByEmail": "owner@foxit.com"
}
```

---

#### 6.13.2 Set Role Map
```
PUT /api/v1/tenants/{tenantId}/role-map
```
**Auth:** Bearer `imsApiKey` (Tenant Admin or Owner)

**Request body:**
```json
{
  "mappings": [
    { "externalRole": "integration_manager", "imsRole": "TENANT_ADMIN" },
    { "externalRole": "org_admin",           "imsRole": "ORG_ADMIN" },
    { "externalRole": "account_manager",     "imsRole": "ORG_ADMIN" },
    { "externalRole": "editor",              "imsRole": "ORG_USER" }
  ],
  "defaultRole": "ORG_USER",
  "allowOrgAdminSelfAssign": false
}
```

`TENANT_OWNER` cannot appear in `imsRole` values — blocked by validation.

**Errors:** `400 VALIDATION_ERROR` (invalid imsRole), `403 FORBIDDEN`

---

#### 6.13.3 Test Role Resolution
```
POST /api/v1/tenants/{tenantId}/role-map/test
```
**Auth:** Bearer `imsApiKey` (Tenant Admin or Owner)

**Request body:** `{ "externalRole": "org_admin", "externalUserId": "u5432", "orgId": "org_xyz789" }`

**Response 200:**
```json
{
  "resolvedImsRole": "ORG_ADMIN",
  "resolutionPath": "ROLE_MAP",
  "matchedMapping": { "externalRole": "org_admin", "imsRole": "ORG_ADMIN" },
  "explicitOverride": null,
  "wouldGrantPermissions": ["connectors:read", "connectors:write", "field-maps:read", "field-maps:write"]
}
```

`resolutionPath`: `EXPLICIT_OVERRIDE` · `ROLE_MAP` · `DEFAULT`

---

### 6.14 Invitation Management

#### 6.14.1 Accept Invitation
```
POST /api/v1/invitations/{inviteToken}/accept
```
**Auth:** None (invite token is self-authenticating; public but rate-limited)

**Request body:** `{ "name": "Alice Johnson", "password": "..." }` (password ignored if SSO configured)

**Response 200:** `{ "assignmentId", "imsRole", "tenantName", "acceptedAt", "redirectUrl" }`

**Errors:** `404 NOT_FOUND`, `410 GONE` (expired), `409 CONFLICT` (already accepted)

---

#### 6.14.2 List Pending Invitations
```
GET /api/v1/tenants/{tenantId}/invitations
```
**Auth:** Bearer `imsApiKey` (Tenant Owner)

**Response 200:** List of `{ inviteId, email, imsRole, orgId, status, sentAt, expiresAt }`.

---

## 7. IMS JavaScript / TypeScript SDK Reference

### 7.1 Installation and Initialization

```bash
npm install @fusion/ims-sdk
```

**Server-side (Node.js):**
```typescript
import { ImsClient } from '@fusion/ims-sdk';
const ims = new ImsClient({
  apiKey: process.env.IMS_API_KEY,
  tenantId: process.env.IMS_TENANT_ID,
});
```

**Frontend (short-lived token):**
```typescript
import { ImsUserClient } from '@fusion/ims-sdk';
const imsUser = new ImsUserClient({ sessionToken: tokenFromBackend, tenantId: 'tenant_abc123' });
```

---

### 7.2 Tenant Management
```typescript
const tenant = await ims.tenants.register({ name, contactEmail, webhookUrl, webhookSecret, allowedOrigins, allowedCrmSlugs });
const tenant = await ims.tenants.get('tenant_abc123');
await ims.tenants.update('tenant_abc123', { webhookUrl: 'https://new.url/hook' });
const { imsApiKey } = await ims.tenants.rotateKey('tenant_abc123');
```

---

### 7.3 Organization Management
```typescript
const org = await ims.orgs.create({ externalOrgId: 'foxit_9876', name: 'Acme Corp', adminEmail: 'admin@acme.com' });
const org = await ims.orgs.get('org_xyz789');
const { data: connectors } = await ims.orgs.listConnectors('org_xyz789', { status: 'ACTIVE' });
```

---

### 7.4 Token Issuance
```typescript
// With role claim — IMS resolves via Role Map
const { orgToken } = await ims.tokens.issueOrgToken({
  orgId: 'org_xyz789',
  externalUserId: 'foxit_user_5432',
  email: 'carol@acme.com',
  externalRole: 'org_admin',       // maps to ORG_ADMIN via Role Map
  expiresInMinutes: 15,
  scopes: ['connectors:write', 'field-maps:write'],
});

const { sessionToken, imsUserId } = await ims.tokens.issueUserSession({
  orgId: 'org_xyz789',
  externalUserId: 'foxit_user_5432',
  email: 'sarah@acme.com',
  externalRole: 'editor',          // maps to ORG_USER
  scopes: ['connections:write', 'resolve:execute', 'canvas:write'],
});
```

---

### 7.5 Connector Lifecycle
```typescript
const { data: catalog } = await ims.connectors.list({ tier: 'enterprise' });
const connector = await ims.connectors.enable('org_xyz789', { crmSlug: 'salesforce', connectionMode: 'USER_LEVEL', enabledObjects: ['Contact', 'Account', 'Opportunity'] });
const connector = await ims.connectors.get('org_xyz789', 'conn_salesforce_org_xyz789');
await ims.connectors.update('org_xyz789', 'conn_salesforce_org_xyz789', { syncFrequency: 'HIGHEST' });
const preview = await ims.connectors.disconnect('org_xyz789', 'conn_salesforce_org_xyz789', { force: false });
await ims.connectors.disconnect('org_xyz789', 'conn_salesforce_org_xyz789', { force: true });
const { syncJobId } = await ims.connectors.triggerSync('org_xyz789', 'conn_salesforce_org_xyz789');
```

---

### 7.6 Merge Link Token Flow
```typescript
const { linkToken } = await ims.merge.createOrgLinkToken({ orgId, connectorId, crmSlug: 'salesforce' });
const { linkToken, magicLinkUrl } = await ims.merge.createUserLinkToken({ imsUserId, orgId, crmSlug: 'salesforce' });
const connection = await ims.merge.exchange({ publicToken, imsUserId, orgId, crmSlug: 'salesforce', connectionMode: 'USER_LEVEL' });
```

---

### 7.7 Field Mapping
```typescript
const { data: remoteFields } = await ims.fieldMaps.listRemoteFields('org_xyz789', 'conn_salesforce_org_xyz789', { objectType: 'Account' });
const fieldMap = await ims.fieldMaps.get('org_xyz789', 'conn_salesforce_org_xyz789');
const updated = await ims.fieldMaps.replace('org_xyz789', 'conn_salesforce_org_xyz789', { groups, fields });
await ims.fieldMaps.patch('org_xyz789', 'conn_salesforce_org_xyz789', { upsertFields: [...], removeFields: ['opportunity.probability'] });
const { data: versions } = await ims.fieldMaps.listVersions('org_xyz789', 'conn_salesforce_org_xyz789');
await ims.fieldMaps.rollback('org_xyz789', 'conn_salesforce_org_xyz789', { targetVersion: 2 });
```

---

### 7.8 User Connections
```typescript
const { data: connections } = await ims.userConnections.list('usr_abc123');
const connection = await imsUser.connections.get('salesforce');
await imsUser.connections.disconnect('salesforce');
const { magicLinkUrl } = await imsUser.connections.getReconnectLink('salesforce');
```

---

### 7.9 Document Manifest & Resolve
```typescript
const validation = await ims.manifests.validate(manifestJson);
if (!validation.valid) throw new Error(JSON.stringify(validation.errors));

const resolved = await ims.resolve.execute({
  documentId: 'doc_abc123', manifest: manifestJson, resolveForUserId: 'usr_abc123',
  context: { Contact: { mergeObjectId: 'contact_abc' } },
});
const errorFields = resolved.fields.filter(f => f.status === 'RESOLUTION_ERROR');

const preview = await ims.resolve.preview({ documentId: 'doc_abc123', manifest: manifestJson, resolveForUserId: 'usr_abc123' });
```

---

### 7.10 Webhooks
```typescript
await ims.webhooks.register({ url, secret, events: ['USER_CONNECTED', 'ADMIN_ASSIGNED', '*'] });
const result = await ims.webhooks.test();

import { verifyWebhookSignature } from '@fusion/ims-sdk';
app.post('/ims/webhooks', (req, res) => {
  if (!verifyWebhookSignature({ rawBody: req.rawBody, signature: req.headers['x-ims-signature'], secret: process.env.IMS_WEBHOOK_SECRET })) return res.sendStatus(401);
  const { eventType, data } = req.body;
  // handle event
  res.sendStatus(200);
});
```

---

### 7.11 Audit Logs
```typescript
const { data: logs } = await ims.auditLogs.query({ orgId: 'org_xyz789', action: 'RESOLVE', from: '2026-05-01T00:00:00Z', to: '2026-05-07T23:59:59Z', limit: 100 });
```

---

### 7.12 Core TypeScript Types
```typescript
export type CrmSlug = 'salesforce' | 'hubspot' | 'pipedrive' | 'zoho' | 'dynamics_365' | 'copper' | 'close' | 'insightly' | 'zendesk_sell' | 'affinity' | 'keap' | 'nutshell' | 'sugarcrm' | 'vtiger' | 'active_campaign' | 'accelo' | 'capsule' | 'pipeliner' | 'salesflare' | 'teamleader' | 'teamwork_crm';
export type ConnectionMode = 'ORG_LEVEL' | 'USER_LEVEL';
export type ConnectorStatus = 'PENDING_AUTH' | 'ACTIVE' | 'SYNCING' | 'ERROR' | 'DISCONNECTED';
export type ResolutionMode = 'USER_LINKED_ACCOUNT' | 'ORG_LINKED_ACCOUNT' | 'STATIC';
export type FieldResolutionStatus = 'RESOLVED' | 'FALLBACK' | 'RESOLUTION_ERROR' | 'STATIC';
export type SyncFrequency = 'HIGHEST' | 'DAILY' | 'MANUAL';
export type CrmObject = 'Contact' | 'Account' | 'Lead' | 'Opportunity' | 'Stage' | 'Note' | 'Task' | 'Engagement' | 'EngagementType' | 'User';

export interface DocumentManifest {
  manifestVersion: '1.0'; documentId: string; tenantId: string; orgId: string;
  createdAt: string; connectors: ManifestConnector[]; fields: ManifestField[];
}
export interface ManifestField {
  fieldId: string; imsFieldKey: string; displayLabel: string; objectType: CrmObject;
  mergeFieldPath: string; isMergeCommonModel: boolean; remoteFieldMappingId?: string;
  fallbackValue: string; position?: FieldPosition; formatting?: FieldFormatting;
  resolutionMode: ResolutionMode; required: boolean;
}
export interface ResolvedField {
  fieldId: string; imsFieldKey: string; resolvedValue: string | null;
  status: FieldResolutionStatus; fallbackReason?: string; errorCode?: string;
  errorMessage?: string; reconnectUrl?: string; source: string; cacheHit: boolean;
}
```

---

### 7.13 Admin Management SDK

```typescript
// ── Tenant Admins (Sections 6.10.1–6.10.5) ─────────────────────────────────
const { data: admins } = await ims.tenantAdmins.list('tenant_abc123', { status: 'ACTIVE' });

const assignment = await ims.tenantAdmins.assign('tenant_abc123', {
  email: 'alice@foxit.com', externalUserId: 'foxit_user_001',
  sendInvite: true, inviteMessage: 'Welcome to IMS admin access.',
});

await ims.tenantAdmins.update('tenant_abc123', 'ta_002', { status: 'SUSPENDED' });
await ims.tenantAdmins.update('tenant_abc123', 'ta_002', { status: 'ACTIVE' });
await ims.tenantAdmins.revoke('tenant_abc123', 'ta_002');
await ims.tenantAdmins.resendInvite('tenant_abc123', 'ta_002');

// ── Org Admins (Sections 6.11.1–6.11.4) ─────────────────────────────────────
const { data: orgAdmins } = await ims.orgAdmins.list('org_xyz789', { status: 'ACTIVE' });

const assignment = await ims.orgAdmins.assign('org_xyz789', {
  email: 'carol@acme.com', externalUserId: 'acme_user_9', sendInvite: true,
});

const result = await ims.orgAdmins.bulkAssign({
  email: 'dave@partner.com', externalUserId: 'partner_user_99',
  orgIds: ['org_xyz789', 'org_abc456'], sendInvite: false,
});

await ims.orgAdmins.update('org_xyz789', 'oa_001', { status: 'SUSPENDED' });
await ims.orgAdmins.revoke('org_xyz789', 'oa_001');

// ── Ownership Transfer (Section 6.12) ───────────────────────────────────────
const transfer = await ims.ownership.initiateTransfer('tenant_abc123', {
  targetAssignmentId: 'ta_001', confirmationMessage: 'Transferring to Alice.',
});
await ims.ownership.cancelTransfer('tenant_abc123', transfer.transferId);

// ── Role Map (Section 6.13) ─────────────────────────────────────────────────
const roleMap = await ims.roleMap.get('tenant_abc123');

await ims.roleMap.set('tenant_abc123', {
  mappings: [
    { externalRole: 'integration_manager', imsRole: 'TENANT_ADMIN' },
    { externalRole: 'org_admin',           imsRole: 'ORG_ADMIN' },
    { externalRole: 'editor',              imsRole: 'ORG_USER' },
  ],
  defaultRole: 'ORG_USER',
  allowOrgAdminSelfAssign: false,
});

const resolution = await ims.roleMap.test('tenant_abc123', {
  externalRole: 'org_admin', externalUserId: 'foxit_user_5432', orgId: 'org_xyz789',
});
console.log(resolution.resolvedImsRole);  // "ORG_ADMIN"
console.log(resolution.resolutionPath);   // "ROLE_MAP"
```

---

### 7.14 TypeScript Types — User & Admin Management

```typescript
export type ImsRole = 'TENANT_OWNER' | 'TENANT_ADMIN' | 'ORG_ADMIN' | 'ORG_USER';
export type AssignmentStatus = 'PENDING' | 'ACTIVE' | 'SUSPENDED' | 'REVOKED';
export type AssignmentSource = 'EXPLICIT' | 'ROLE_MAP';
export type RoleResolutionPath = 'EXPLICIT_OVERRIDE' | 'ROLE_MAP' | 'DEFAULT';

export interface TenantAdminAssignment {
  assignmentId: string; tenantId: string; imsRole: 'TENANT_ADMIN';
  email?: string; externalUserId?: string; status: AssignmentStatus;
  assignedAt: string; assignedByEmail: string; acceptedAt?: string; lastActiveAt?: string;
}

export interface OrgAdminAssignment {
  assignmentId: string; orgId: string; imsRole: 'ORG_ADMIN';
  email?: string; externalUserId?: string; status: AssignmentStatus;
  assignedAt: string; assignedByEmail: string; source: AssignmentSource;
}

export interface RoleMapEntry {
  externalRole: string;
  imsRole: Exclude<ImsRole, 'TENANT_OWNER'>;
}

export interface TenantRoleMap {
  roleMapId: string; tenantId: string; mappings: RoleMapEntry[];
  defaultRole: 'ORG_USER' | 'ORG_ADMIN'; allowOrgAdminSelfAssign: boolean;
  updatedAt: string; updatedByEmail: string;
}

export interface RoleResolutionResult {
  resolvedImsRole: ImsRole; resolutionPath: RoleResolutionPath;
  matchedMapping: RoleMapEntry | null;
  explicitOverride: TenantAdminAssignment | OrgAdminAssignment | null;
  wouldGrantPermissions: string[];
}
```

---

## 8. Data Model

### 8.1 CRM & Document Tables

```
tenants
  id, name, apiKeyHash, webhookUrl, webhookSecret (encrypted),
  allowedCrmSlugs[], allowedOrigins[], createdAt

orgs
  id, tenantId, name, externalOrgId, adminEmail, createdAt

org_connectors
  id, orgId, crmSlug, mergeAccountToken (encrypted), status,
  connectionMode, enabledObjects[], syncFrequency, allowedRoles[],
  connectedAt, lastSyncAt, lastSyncStatus, lastSyncError

org_field_maps
  id, orgId, connectorId, version, groups (JSONB), fields (JSONB),
  createdAt, updatedAt, updatedByEmail

field_map_history
  id, fieldMapId, version, snapshotJson (JSONB), createdAt

user_connections
  id, imsUserId, orgId, tenantId, crmSlug,
  mergeAccountToken (encrypted), status, connectedAt, lastSyncAt, tokenHealth

audit_logs (append-only)
  id, tenantId, orgId, imsUserId, action, crmSlug, documentId,
  resolveId, fieldCount, mergeRequestId, resolvedAt, ipAddress
```

### 8.2 Admin Management Tables

```
tenant_admins (explicit Tenant Admin assignments)
  id, tenantId, imsRole, email, externalUserId,
  status (PENDING | ACTIVE | SUSPENDED | REVOKED),
  inviteToken (hashed), inviteExpiresAt,
  assignedAt, assignedByUserId, acceptedAt, revokedAt

org_admins (explicit Org Admin assignments)
  id, orgId, tenantId, imsRole, email, externalUserId,
  status (PENDING | ACTIVE | SUSPENDED | REVOKED),
  source (EXPLICIT | ROLE_MAP),
  inviteToken (hashed), inviteExpiresAt,
  assignedAt, assignedByUserId, acceptedAt, revokedAt

tenant_role_maps
  id, tenantId, version,
  mappings (JSONB: [ { externalRole, imsRole } ]),
  defaultRole, allowOrgAdminSelfAssign,
  createdAt, updatedAt, updatedByUserId

role_map_history (immutable snapshots)
  id, tenantId, version, snapshotJson (JSONB), createdAt

ownership_transfers
  id, tenantId, initiatedByUserId, targetAssignmentId,
  status (PENDING_ACCEPTANCE | ACCEPTED | CANCELLED | EXPIRED),
  initiatedAt, acceptedAt, expiresAt

ims_admin_sessions (for manage.ims.io logins)
  id, tenantId, userEmail, externalUserId,
  sessionToken (hashed), expiresAt, createdAt, lastActiveAt
```

---

## 9. Security & Data Governance

### 9.1 Encryption

- All `mergeAccountToken` values encrypted at rest using AES-256-GCM
- Per-tenant KMS keys (AWS KMS / GCP Cloud KMS); rotated quarterly
- `inviteToken` values stored hashed (SHA-256); plaintext never persisted

### 9.2 Access Control

- **Tenant isolation:** One tenant cannot access another tenant's data — enforced at API gateway
- **Org isolation:** One org cannot access another org's data within the same tenant
- **User isolation:** `USER_LINKED_ACCOUNT` resolution mode uses only the requesting user's token
- **Role enforcement:** Every API endpoint validates the caller's `imsRole` claim against the permission matrix (Section 3.2.3)
- **SDK enforcement:** SDK mirrors API scopes exactly; no SDK method bypasses the auth model

### 9.3 Audit Trail

- Every resolve call logged: who, what field, what CRM, what record, when
- All admin management events logged (Section 6.9, `action=ADMIN_MANAGEMENT`)
- Logs immutable (append-only); retained 90 days by default, configurable per tenant
- Tenants can export via `GET /api/v1/audit-logs` or S3 delivery

### 9.4 Data Minimization

- IMS does not store CRM records; resolved values cached max 5 min then discarded
- Field maps store field keys (paths), not field values
- Audit logs record metadata, not resolved values

### 9.5 Token Hygiene

- `mergeAccountToken` never returned in any API response
- `imsApiKey` never exposed in SDK frontend bundle
- Session tokens are audience-restricted JWTs
- All inter-service communication uses mutual TLS
- `imsApiKey` callable only from IMS-registered `allowedOrigins` (header enforcement)

### 9.6 GDPR / Privacy

- User disconnect → deletion of cached data and `mergeAccountToken` for that user
- Org Admin disconnect → purge of all org-level data including all user connections
- `DELETE /api/v1/users/{userId}` — right-to-be-forgotten; purges all records for a user ID across all tenants

### 9.7 Privilege Escalation Prevention

- A Tenant Admin cannot assign another Tenant Admin — only the Tenant Owner can
- The Role Map cannot contain `TENANT_OWNER` as an `imsRole` value — blocked at validation
- Org Admins cannot assign users to scopes outside their own org
- `allowOrgAdminSelfAssign` defaults to `false`; any change to `true` is logged and triggers a Tenant Owner notification

### 9.8 Invitation Token Security

- Invitation tokens are single-use, cryptographically random (256-bit), stored hashed
- Tokens expire after the configured TTL (default: 7 days)
- Accepted tokens are immediately invalidated to prevent replay attacks
- Clicking an expired link shows a clear error; the Tenant Owner can resend

### 9.9 Role Map Trust Boundary

- The DMS/AMS passes `externalRole` as an assertion IMS trusts; IMS does not verify it against any third-party system
- The DMS/AMS is responsible for passing accurate role data — a compromised DMS/AMS backend could escalate roles if it passes false `externalRole` values
- Role map changes are logged; Tenant Owners receive email notifications on every Role Map update
- Mitigation: Explicit assignments (persistent records) take precedence and cannot be overridden by `externalRole` assertions

---

## 10. Integration Guide for DMS/AMS Products

### 10.1 Onboarding Checklist

1. `POST /api/v1/tenants` — register; save `imsApiKey` as a server secret
2. `PATCH /api/v1/tenants/{id}` — configure `webhookUrl`, `allowedCrmSlugs`, `allowedOrigins`
3. `POST /api/v1/webhooks` — register webhook endpoint; verify with `POST /api/v1/webhooks/test`
4. `PUT /api/v1/tenants/{tenantId}/role-map` — configure Role Map (maps your role names to IMS roles)
5. For each customer org: `POST /api/v1/orgs` — create IMS org record
6. (Optional) `POST /api/v1/tenants/{tenantId}/admins` — assign Tenant Admins for your team
7. Embed `<ims-marketplace />` or call `GET /api/v1/connectors` to build custom UI
8. Embed `<ims-admin-management />` or link to `manage.ims.io/admins` for your admin team

### 10.2 End-to-End Document Flow

```
Step  Who        Action                                        API / SDK
────  ─────────  ────────────────────────────────────────────  ───────────────────────────────────────
1     Org Admin  Enables CRM connector                         POST /api/v1/orgs/{id}/connectors
2     Org Admin  Configures field map                          PUT  /api/v1/orgs/{id}/connectors/{c}/field-map
3     Org User   Connects personal CRM account                 POST /api/v1/merge/link-token/user → exchange
4     Doc Author Opens editor; DMS/AMS mounts canvas           <ims-field-canvas sessionToken={...} />
5     Doc Author Places CRM fields; canvas emits manifest      manifest:updated event → DMS/AMS saves manifest
6     Doc Author (Optional) Preview resolve                    POST /api/v1/resolve/preview
7     Doc Author Clicks "Send"                                 POST /api/v1/resolve
8     DMS/AMS    Renders final document from Resolved Manifest DMS/AMS renders PDF/doc
9     DMS/AMS    Sends document                                DMS/AMS send flow
```

### 10.3 Backend Authentication Pattern (Token Issuance with Role)

```typescript
// DMS/AMS backend: issue org token for an admin user
app.get('/api/ims-tokens/admin', authenticate, async (req, res) => {
  const org = await db.orgs.findByExternalId(req.user.orgId);
  const { orgToken } = await ims.tokens.issueOrgToken({
    orgId: org.imsOrgId,
    externalUserId: req.user.id,
    email: req.user.email,
    externalRole: req.user.role,   // ← your existing role string; IMS resolves via Role Map
    expiresInMinutes: 15,
  });
  res.json({ orgToken });
});

// DMS/AMS backend: issue session token for an end user
app.get('/api/ims-tokens/user', authenticate, async (req, res) => {
  const { sessionToken, imsUserId } = await ims.tokens.issueUserSession({
    orgId: req.user.imsOrgId,
    externalUserId: req.user.id,
    email: req.user.email,
    externalRole: req.user.role,   // ← your role string
    scopes: ['connections:write', 'resolve:execute', 'canvas:write'],
  });
  res.json({ sessionToken, imsUserId });
});
```

### 10.4 Headless API-Only Integration (No Embed Components)

All 7 features can be driven purely via API/SDK:

```typescript
// 1. Enable connector
await ims.connectors.enable(orgId, { crmSlug: 'salesforce', connectionMode: 'USER_LEVEL' });

// 2. Set field map
await ims.fieldMaps.replace(orgId, connectorId, fieldMapConfig);

// 3. Get magic link URL for user CRM auth (no Merge Link component)
const { magicLinkUrl } = await ims.merge.createUserLinkToken({ imsUserId, orgId, crmSlug: 'salesforce' });
// Redirect user to magicLinkUrl; webhook USER_CONNECTED fires when done

// 4. Build manifest programmatically (no canvas component)
const manifest: DocumentManifest = { manifestVersion: '1.0', documentId: 'doc_abc', ... };

// 5. Validate manifest
const validation = await ims.manifests.validate(manifest);
if (!validation.valid) throw new Error(JSON.stringify(validation.errors));

// 6. Resolve at send time
const resolved = await ims.resolve.execute({ documentId: 'doc_abc', manifest, resolveForUserId: imsUserId });
```

---

## 11. Non-Functional Requirements

| Requirement | Target |
|---|---|
| API availability | 99.9% uptime SLA |
| Resolve API latency (p95) | < 800ms (cached token) |
| Resolve API latency (p99) | < 2000ms (cold path) |
| Token vault read latency | < 20ms p99 |
| Role map resolution at token issuance | < 5ms added latency |
| Webhook delivery | At-least-once; retry 3× with exponential backoff |
| Invitation email delivery | < 60 seconds |
| Audit log retention | 90 days default; configurable per tenant |
| Data residency | US (primary); EU region on request |
| CRM token TTL check | On every resolve call |
| Max fields per manifest | 200 |
| Max concurrent resolves per org | 50 (configurable by tier) |
| Max Tenant Admins per tenant | 50 (soft limit; configurable) |
| Max Org Admins per org | 20 (soft limit; configurable) |
| Max role map entries | 50 mappings per tenant |
| Invite token entropy | 256-bit (cryptographically secure) |
| Ownership transfer acceptance window | 48 hours |
| `manage.ims.io` session timeout | 8 hours (configurable: 1h–24h) |
| SDK bundle size (browser) | < 40KB gzipped |
| SDK TypeScript coverage | 100% of public surface |

---

## 12. Merge.dev API Rate Limits & Handling

| Merge Tier | Rate Limit | IMS Strategy |
|---|---|---|
| Launch | 100 req/min per linked account | Token bucket per user; queue overflow |
| Professional | 400 req/min per linked account | Parallel resolution with jitter |
| Enterprise | 600 req/min per linked account | Full parallel; predictive pre-fetch |

IMS handles Merge 429 responses with automatic retry (exponential backoff, max 3 retries) and surfaces `RATE_LIMITED` to the caller with a `retryAfterMs` hint.

---

## 13. Phased Delivery Plan

Phases interleave core platform features (P&S v1.0) with admin management (P&S v1.2 additions).

### Phase 1 — Foundation + Role Model (Weeks 1–8)

**Core Platform:**
- IMS Core API: Tenant, Org, Connector management (Sections 6.1–6.3)
- Merge Link integration + token vault
- Auth token endpoints with `externalRole` (Section 6.4)
- Feature 2: Admin enable/connect
- Feature 3: Admin disconnect

**Admin Management:**
- Tenant Owner designation at registration
- `POST /api/v1/tenants/{id}/admins` — silent Tenant Admin assignment
- `POST /api/v1/orgs/{id}/admins` — silent Org Admin assignment
- Role Map API: `GET` and `PUT /api/v1/tenants/{id}/role-map`
- Role Map resolution at token issuance
- Permission enforcement across all API endpoints

**SDK v0.1:** `tenants`, `orgs`, `connectors`, `tokens`, `merge`, `tenantAdmins`, `orgAdmins`, `roleMap`

**Deliverables:** All IMS API calls are role-gated. Salesforce + HubSpot connectable. Role Map configurable. Tokens issued with correct role claims.

---

### Phase 2 — User Connections, Field Mapping & Invitations (Weeks 9–16)

**Core Platform:**
- Feature 5: User connect/disconnect API + SDK
- Feature 4: Field mapping engine + API
- Merge Remote Fields integration
- Embeddable Admin Portal (`<ims-admin-portal />`)
- Embeddable User Auth (`<ims-user-connect />`)

**Admin Management:**
- Email invitation system (SMTP, invite token generation)
- `POST /api/v1/invitations/{token}/accept`
- Resend invite, expiry handling
- Ownership transfer flow (initiate, accept, cancel)
- SDK: invitation helpers, ownership transfer methods

**SDK v0.2:** `fieldMaps`, `userConnections`, invitation/ownership modules, embed helpers

**Deliverables:** Users can connect CRM accounts. Field maps configurable via API and UI. Non-programmatic admin assignment works end-to-end via email invite.

---

### Phase 3 — Canvas, Resolve & Admin Management UI (Weeks 17–26)

**Core Platform:**
- Feature 6: Document Manifest v1.0 + `<ims-field-canvas />`
- Feature 7: Resolve API + Preview Resolve
- Audit logging (Section 6.9)
- Webhook relay (Section 6.8)

**Admin Management:**
- `manage.ims.io` standalone admin management page (all 5 tabs)
- `<ims-admin-management />` embeddable component
- SSO / SAML / OIDC configuration for `manage.ims.io`
- Bulk Org Admin assignment

**SDK v0.3:** `manifests`, `resolve`, `webhooks`, `auditLogs` modules

**Deliverables:** Full end-to-end document flow via API/SDK and embedded UI. Tenant Owners and Admins have full UI for managing who can do what.

---

### Phase 4 — Marketplace, Role Map UI & GA (Weeks 27–32)

**Core Platform:**
- Feature 1: Embeddable marketplace (`<ims-marketplace />`)
- Connector health dashboard
- Field map versioning and rollback UI
- Multi-region EU support

**Admin Management:**
- Role Map visual editor + live test panel in `manage.ims.io`
- Role map version history and rollback
- `allowOrgAdminSelfAssign` enforcement
- Admin management audit log export (CSV + API)

**SDK v1.0:** Stable release; full TypeScript types for all modules

**Deliverables:** All 7 features GA. Full role management via API, SDK, and UI. SDK v1.0 on npm. First external partners onboarded.

---

## 14. Open Questions

### 14.1 Open Questions for Merge.dev

1. **Custom Objects GA Status:** Which of the 20+ CRM connectors support custom object reads/writes? Needed to accurately scope Feature 4's remote field mapping.

2. **Field Mapping per Linked Account:** Can we programmatically create Linked Account-level field mappings via the Merge API for all CRM platforms, or only certain ones?

3. **Merge Link for Specific Integration:** Does passing `integration` slug to `create-link-token` bypass the CRM picker and go directly to OAuth?

4. **Multiple Linked Accounts per User:** The docs state "one Linked Account per category per `end_user_origin_id`." Does this prevent a user connecting both Salesforce and HubSpot simultaneously? How do we handle multi-CRM orgs?

5. **Webhook Granularity:** Do webhooks fire per-linked-account or globally? Can we subscribe to field-level change events or only object-level `sync_completed`?

6. **Passthrough Request Limits:** Are passthrough requests subject to the same rate limits? Available on all plan tiers?

7. **Token Refresh:** Do `account_tokens` expire? Can they be refreshed without re-authenticating through Merge Link?

8. **EU / APAC Data Residency:** Does switching to `api-eu.merge.dev` guarantee EU data residency? How does this affect Merge Link (frontend component)?

9. **Audit / Compliance Logs:** Does Merge provide per-request audit logs accessible via API?

10. **Sync Frequency per User Account:** Can sync frequency be set per-account rather than per-integration for user-level linked accounts?

### 14.2 Open Questions for IMS Design

1. **DMS/AMS SSO for `manage.ims.io`:** Should IMS offer native email+password login as a fallback alongside SAML/OIDC, or require SSO? Native login adds password management complexity.

2. **Invite Email Branding:** Should invitation emails be IMS-branded or white-labeled with the Tenant's branding (logo, colors)?

3. **Org Admin Self-Assign Cap:** When `allowOrgAdminSelfAssign: true`, should there be a hard cap on co-Org-Admins assigned per org to prevent runaway escalation?

4. **Scoped API Keys for Tenant Admins:** Tenant Admins currently operate via short-lived `orgToken` (15 min). For server-side automation, they'd need the master `imsApiKey`. Should IMS issue scoped, long-lived API keys limited to specific orgs or operations for Tenant Admins? (See also Section 16, Gap #2.)

5. **Role Map — Multiple Orgs per User:** When `externalRole` maps to `ORG_ADMIN`, the resolved role is scoped to the `orgId` in the token request. This is correct — but should be confirmed as the canonical intended behavior.

---

## 15. Glossary

| Term | Definition |
|---|---|
| IMS | Integration Middleware Service — the Fusion Connectors backend platform |
| Merge | Merge.dev — the third-party Unified CRM API provider |
| Merge Link | Merge's embeddable OAuth UI component for end-user CRM authorization |
| Linked Account | A Merge entity representing one user's authorized connection to a CRM platform |
| `account_token` | Long-lived token Merge issues per Linked Account, used in `X-Account-Token` header |
| Common Model | Merge's normalized data model for CRM objects (Contact, Account, etc.) |
| Remote Field | CRM-platform-specific field not covered by Merge's Common Model |
| Field Map | Admin-defined mapping from Merge fields to IMS display names and visibility rules |
| Document Manifest | JSON schema describing CRM field placeholders placed within a document |
| Resolved Manifest | A Document Manifest with `resolvedValue` populated from live CRM data |
| DMS | Document Management System — an IMS Tenant product |
| AMS | Agreement Management System — an IMS Tenant product |
| Tenant | A DMS or AMS product registered with IMS |
| Tenant Owner | The person/service who registered the Tenant; holds `imsApiKey`; one per tenant |
| Tenant Admin | A person assigned by the Tenant Owner to manage IMS across all orgs |
| Org | A customer organization within a Tenant's product |
| Org Admin | A person assigned to manage IMS for a single specific org |
| Org User | An end user within an org who connects their personal CRM and uses document workflows |
| Role Map | Tenant-level config table mapping DMS/AMS role strings to IMS roles |
| Explicit Assignment | A persistent admin assignment record created via API/UI, independent of the Role Map |
| Role Map Derivation | An IMS role determined at token-issuance time from the Role Map; no persistent record |
| `externalRole` | A role string from the DMS/AMS system passed at token issuance; resolved via Role Map |
| Invitation Token | Single-use cryptographic token embedded in admin invitation emails |
| Self-Assign | Org Admin ability to assign co-admins within their own org; opt-in (`allowOrgAdminSelfAssign: true`) |
| Ownership Transfer | Process of changing which person holds the Tenant Owner role |
| `manage.ims.io` | Standalone IMS Admin Management web portal for Tenant Owners and Admins |
| `<ims-admin-management />` | Embeddable web component version of the Admin Management UI |
| `orgToken` | Short-lived IMS JWT authorizing embed components to act on behalf of an Org (with role claims) |
| `sessionToken` | Short-lived IMS JWT authorizing embed components to act on behalf of a User |
| `imsApiKey` | Long-lived server secret issued at tenant registration; used for all server-to-server calls |
| `@fusion/ims-sdk` | Official IMS JavaScript/TypeScript SDK; thin typed wrapper over the REST API |
| Headless Integration | Using IMS purely via API/SDK without any embed UI components |

---

## 16. Identified Gaps & Future Scope

The following gaps were identified by cross-referencing the full platform scope against common integration, security, and operational requirements. These are not currently scoped into Phases 1–4 and require design decisions before they can be phased in.

---

### Gap 1: Scoped API Keys for Tenant Admins

**Problem:** The only server-side credential is `imsApiKey`, held exclusively by the Tenant Owner. Tenant Admins can only operate via short-lived `orgToken` (15-minute JWTs). This means Tenant Admins cannot run automated server-side scripts, CI/CD integrations, or backend monitoring without the owner sharing the master key.

**Proposed solution:** Introduce `scopedApiKey` — a long-lived API key that a Tenant Owner can issue to a Tenant Admin, constrained to:
- Specific org IDs (e.g., only able to call endpoints for `org_xyz789`)
- Specific operations (read-only, or write to connectors but not to field maps)
- An optional expiry date

New endpoints: `POST /api/v1/tenants/{id}/api-keys`, `GET`, `DELETE`.

---

### Gap 2: Tenant & Org Deprovisioning

**Problem:** There is no defined lifecycle for removing a Tenant (DMS/AMS offboarding from IMS) or an Org (customer churns from the DMS/AMS). No `DELETE /api/v1/tenants/{id}` endpoint exists. All data — connector tokens, field maps, user connections, audit logs — would remain orphaned.

**Proposed solution:**
- `DELETE /api/v1/tenants/{tenantId}` — removes all tenant data; requires `force=true` and 2FA/confirmation; emits no further webhooks (destination is gone)
- `DELETE /api/v1/orgs/{orgId}` — cascades: disconnect all connectors, revoke all user connections, delete field maps, retain audit logs per retention policy
- Soft-delete flag retained for audit log compliance; hard purge on GDPR request

---

### Gap 3: User Deprovisioning (Bulk Revoke)

**Problem:** When a user leaves a company, the DMS/AMS needs to revoke all their IMS connections and tokens atomically. The current `DELETE /api/v1/users/{userId}/connections/{crmSlug}` endpoint requires one call per CRM. The GDPR "right to be forgotten" endpoint is mentioned in Section 9.6 but not fully specified.

**Proposed solution:**
- `DELETE /api/v1/users/{imsUserId}` — revokes all CRM connections, invalidates all active tokens for this user, purges all cached data, and creates a deletion audit record. Accepts `orgId` to scope to a single org or omit to purge globally.
- Add `externalUserId` lookup: `DELETE /api/v1/users?externalUserId=foxit_user_5432&orgId=org_xyz789` — for when the DMS/AMS doesn't know the `imsUserId`.

---

### Gap 4: Token Revocation Before Expiry

**Problem:** `orgToken` and `sessionToken` are short-lived JWTs (15 min). If one is compromised, there is no way to invalidate it before it expires. A 15-minute window is a meaningful attack surface for a document-send workflow.

**Proposed solution:**
- Implement a token blocklist (Redis-backed per-region) checked on every API call
- `POST /api/v1/tokens/revoke` — accepts a token JTI (JWT ID) and adds it to the blocklist; the blocklist entry expires when the token would have naturally expired
- SDK helper: `ims.tokens.revoke(token)` for immediate invalidation on logout

---

### Gap 5: SCIM 2.0 Provisioning

**Problem:** Enterprise tenants using Okta, Azure AD, or Google Workspace manage users and roles centrally. Manual Role Map configuration and per-user token issuance is insufficient for organizations with hundreds of users. There is no automated provisioning/deprovisioning path.

**Proposed solution:** Implement a SCIM 2.0 endpoint:
- `GET/POST /api/v1/scim/v2/Users` — provision IMS users from the identity provider
- `GET/PATCH/DELETE /api/v1/scim/v2/Users/{id}` — update and deprovision
- `GET/POST /api/v1/scim/v2/Groups` — map IdP groups to IMS roles (SCIM groups → IMS role map entries)
- SCIM tokens issued separately from `imsApiKey`

---

### Gap 6: Connector Access Policy per User Role

**Problem:** Feature 2 includes an `allowedRoles` field on the connector record (e.g., only `sales_rep` and `account_manager` can use the Salesforce connector). However, the role model in Section 3.2 defines IMS roles (`ORG_ADMIN`, `ORG_USER`), not DMS/AMS-specific roles. There is a semantic gap: `allowedRoles` contains DMS/AMS role strings, but IMS resolves only to its own four roles.

**Proposed solution:** `allowedRoles` on connectors should accept IMS role names (`ORG_ADMIN`, `ORG_USER`) OR external role strings that are then resolved via the Role Map. Document this explicitly and enforce it in the connector access check during token issuance and resolve calls.

---

### Gap 7: Field-Level Access Control per Role

**Problem:** Field maps are currently org-wide. There is no mechanism to show different field subsets to different user roles within the same org. Example: managers should see `opportunity.probability`; individual reps should not.

**Proposed solution:** Add a `visibleToRoles` property to each field in the field map:
```json
{
  "imsFieldKey": "opportunity.probability",
  "displayLabel": "Win Probability",
  "visible": true,
  "visibleToRoles": ["ORG_ADMIN"]  // hidden from ORG_USER
}
```
The field picker in the canvas and the field map API respect this when the token's `imsRole` is evaluated.

---

### Gap 8: Direct Admin Alerting for Connector Health

**Problem:** When a connector breaks (sync error, token expiry), IMS emits a webhook to the DMS/AMS (`IMS_CONNECTOR_ERROR`). But if the DMS/AMS does not relay the alert, the Org Admin who manages that connector never knows. There is no direct IMS-to-admin notification path.

**Proposed solution:**
- When `IMS_CONNECTOR_ERROR` fires and the Org Admin has an email on record, IMS sends a direct notification email to the Org Admin(s) of that org.
- Configurable per Tenant in Settings tab (`notify admins directly: on/off`), defaulting to `on`.
- Include reconnect URL in the email if the root cause is token expiry.

---

### Gap 9: IP Allowlisting for `imsApiKey`

**Problem:** The `imsApiKey` can be used from any IP address. For enterprise security requirements, tenants should be able to restrict which IP ranges can call the IMS API with their key.

**Proposed solution:** Add `allowedIpRanges` (CIDR list) to the tenant configuration:
- `PATCH /api/v1/tenants/{id}` accepts `"allowedIpRanges": ["10.0.0.0/8", "203.0.113.0/24"]`
- Requests from outside the allowlist receive `403 FORBIDDEN` with code `IP_NOT_ALLOWED`
- Empty list (default) = no restriction

---

### Gap 10: Audit Log Access via `orgToken`

**Problem:** The audit log endpoint (`GET /api/v1/audit-logs`) currently specifies `imsApiKey` auth only. The permission matrix in Section 3.2.3 states that Org Admins can view org-level audit logs, but the endpoint doesn't accept `orgToken`. This means Org Admins must go through the DMS/AMS backend to view their own logs.

**Proposed solution:** Accept `orgToken` auth on `GET /api/v1/audit-logs`:
- When called with `orgToken`, automatically scopes the query to the token's `orgId`
- Org Admin cannot pass a different `orgId` or access tenant-wide logs
- This also enables the Audit Log tab in `<ims-admin-management />` to work without a server round-trip

---

### Gap 11: Multi-Tenant Admin Login Disambiguation on `manage.ims.io`

**Problem:** A consultant or partner may be an Org Admin for orgs in multiple Tenant accounts (e.g., they advise both Foxit and a competing DMS product, both of which use IMS). There is no spec for how `manage.ims.io` handles login and tenant-context switching for such cross-tenant users.

**Proposed solution:**
- `manage.ims.io` login resolves to the user's IMS account (identified by email)
- On login, if the user has assignments in multiple tenants, they see a tenant picker ("Which workspace would you like to manage?")
- A `tenantId` context switcher persists in the UI header for easy switching
- Each Tenant's SSO configuration scopes to that tenant's users only — cross-tenant SSO is not supported; such users fall back to IMS native login

---

### Gap 12: Document Manifest Canvas Access Policy

**Problem:** Any user with a `sessionToken` containing `canvas:write` scope can place any visible CRM field on any document. There is no org-level policy limiting which user roles can use the canvas, or which fields can appear in which document types.

**Proposed solution:**
- Add optional `canvasPolicy` to org config: `{ "allowedRoles": ["ORG_ADMIN", "ORG_USER"], "restrictedFields": ["opportunity.probability"] }`
- Canvas `session-token` issuance rejects users whose `imsRole` is not in `allowedRoles`
- `restrictedFields` fields are excluded from the canvas field picker regardless of the field map visibility setting

---

### Gap 13: Email / Notification System Specification

**Problem:** Multiple features reference email sending (invitations, token expiry alerts, connector health alerts, ownership transfer) without specifying: the email provider, template system, per-tenant branding, opt-out handling, or bounce management.

**Proposed solution:** Define IMS Notification Service as a first-class component:
- SMTP provider: transactional email (SES or SendGrid)
- Per-tenant: `branding` config (logo URL, primary color, sender name override)
- Per-Org Admin: notification preferences (invite accepted, connector error, token expired)
- All emails include an `X-IMS-Tenant-Id` header for traceability
- Bounce handling: failed deliveries log a `NOTIFICATION_FAILED` audit event

---

### Gap 14: Rate Limiting for Admin Management Operations

**Problem:** Rate limits in Section 12 cover CRM data endpoints (Merge tiers). There are no rate limits defined for admin management operations (e.g., an attacker could call `POST /api/v1/orgs/{id}/admins` in a loop to spam invitations).

**Proposed solution:** Add admin management rate limits:
- `POST /api/v1/tenants/{id}/admins`: max 10 assignments/minute per tenant
- `POST /api/v1/orgs/{id}/admins`: max 20 assignments/minute per org
- `POST /api/v1/invitations/{token}/accept`: max 5 attempts per token per 15 minutes (brute-force protection)
- `POST /api/v1/tenants/{id}/role-map`: max 10 updates/hour per tenant

---
