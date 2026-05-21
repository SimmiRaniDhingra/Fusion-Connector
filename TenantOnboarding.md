# Fusion IMS — Tenant Onboarding Guide

> **Version:** 1.0 · **Last updated:** 2026-05-11  
> This guide covers the complete onboarding process for a new tenant on Fusion IMS, from initial provisioning through live document resolution. It is split into two parts: **Part A — Internal (IMS Team)** and **Part B — External (Tenant-Facing)**.

---

## Table of Contents

### Part A — Internal Onboarding (IMS Team)
1. [Pre-Provisioning Checklist](#1-pre-provisioning-checklist)
2. [Tenant Provisioning](#2-tenant-provisioning)
3. [Role Map Configuration](#3-role-map-configuration)
4. [CRM Catalog Validation](#4-crm-catalog-validation)
5. [Environment & Rate Limit Configuration](#5-environment--rate-limit-configuration)
6. [Webhook Setup](#6-webhook-setup)
7. [Handoff Package](#7-handoff-package)
8. [Internal Monitoring Setup](#8-internal-monitoring-setup)

### Part B — External Onboarding (Tenant-Facing)
9. [Overview & Prerequisites](#9-overview--prerequisites)
10. [Quickstart via REST API](#10-quickstart-via-rest-api)
11. [Quickstart via SDK](#11-quickstart-via-sdk)
12. [Step-by-Step: Onboarding an Org](#12-step-by-step-onboarding-an-org)
13. [Enabling a CRM Connector](#13-enabling-a-crm-connector)
14. [Configuring Field Maps](#14-configuring-field-maps)
15. [Building a Document Manifest](#15-building-a-document-manifest)
16. [Resolving a Manifest](#16-resolving-a-manifest)
17. [Role Map & Access Control](#17-role-map--access-control)
18. [Testing & Validation](#18-testing--validation)
19. [Going to Production](#19-going-to-production)
20. [Error Reference](#20-error-reference)

---

# Part A — Internal Onboarding (IMS Team)

---

## 1. Pre-Provisioning Checklist

Before creating a tenant record, the IMS team must confirm the following with the commercial and solutions engineering teams:

### 1.1 Commercial Confirmation
- [ ] Signed MSA is on file
- [ ] Tier confirmed: **Starter** / **Growth** / **Enterprise**
- [ ] Billing entity and invoicing email captured
- [ ] Allowed CRM list agreed (e.g., "Enterprise tier: Salesforce + HubSpot, others on request")
- [ ] Rate limits agreed (resolves/month, orgs cap, connectors per org cap)

### 1.2 Technical Discovery
- [ ] Tenant's primary contact email (used as `contactEmail`)
- [ ] Tenant's preferred environment: **US** / **EU** (data residency)
- [ ] Webhook receiver URL confirmed and reachable
- [ ] Webhook secret agreed (shared out-of-band)
- [ ] Expected object types (Contact, Account, Opportunity, etc.)
- [ ] Connection mode preference: **ORG_LEVEL** (shared CRM creds) or **USER_LEVEL** (per-user)
- [ ] Role mapping requirement — does the tenant have custom role names (e.g., "manager", "rep")?

### 1.3 Integration Mode
- [ ] Does the tenant use the **SDK** or **REST API** directly?
- [ ] Is there a staging / sandbox environment required first?
- [ ] Does the tenant need a dedicated Merge API key (Enterprise) or shared pool?

---

## 2. Tenant Provisioning

All provisioning is done via the IMS Admin API using the **platform API key** (IMS team only, not distributed to tenants).

### 2.1 Create the Tenant

```bash
curl -X POST https://api.ims.io/api/v1/tenants \
  -H "Authorization: Bearer ims_live_<PLATFORM_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Foxit Sign",
    "contactEmail": "integrations@foxit.com"
  }'
```

**Response:**
```json
{
  "tenantId": "tenant_KxT9mW2p...",
  "name": "Foxit Sign",
  "contactEmail": "integrations@foxit.com",
  "imsApiKey": "ims_live_Xx7yZ...",
  "createdAt": "2026-05-11T10:00:00Z"
}
```

> **CRITICAL:** The `imsApiKey` is returned **once only** and never stored in plain text by IMS. Copy it immediately and deliver it to the tenant via a secure channel (1Password Send, encrypted email, or in-person handoff). If lost, use `/rotate-key` to issue a new one.

### 2.2 Verify the Tenant

```bash
curl https://api.ims.io/api/v1/tenants/tenant_KxT9mW2p... \
  -H "Authorization: Bearer ims_live_<TENANT_KEY>"
```

### 2.3 API Key Rotation (if needed)

```bash
curl -X POST https://api.ims.io/api/v1/tenants/tenant_KxT9mW2p.../rotate-key \
  -H "Authorization: Bearer ims_live_<CURRENT_KEY>"
```

Returns a new `imsApiKey`. The old key is invalidated immediately. Coordinate with the tenant before rotating.

### 2.4 Staging vs Production

If the tenant needs a staging environment:
1. Create two tenant records: `Foxit Sign (Staging)` and `Foxit Sign (Production)`
2. Issue separate API keys for each
3. Note: staging environment points to a separate Merge API key with test sandboxes

---

## 3. Role Map Configuration

Most tenants use roles from their own IdP (e.g., "manager", "rep", "owner") that don't directly match IMS role names. The role map translates tenant role names to IMS roles.

### 3.1 Default Role Map

If no role map is configured, IMS assigns all users `ORG_USER` by default. This is safe but limits admin functionality.

### 3.2 Configuring a Role Map

```bash
curl -X PUT https://api.ims.io/api/v1/tenants/tenant_KxT9mW2p.../role-map \
  -H "Authorization: Bearer ims_live_<TENANT_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "mappings": {
      "admin":    "ORG_ADMIN",
      "manager":  "ORG_ADMIN",
      "rep":      "ORG_USER",
      "viewer":   "ORG_USER",
      "owner":    "TENANT_ADMIN"
    },
    "defaultRole": "ORG_USER",
    "allowOrgAdminSelfAssign": false
  }'
```

### 3.3 Test the Role Map

```bash
curl -X POST https://api.ims.io/api/v1/tenants/tenant_KxT9mW2p.../role-map/test \
  -H "Authorization: Bearer ims_live_<TENANT_KEY>" \
  -H "Content-Type: application/json" \
  -d '{ "externalRole": "manager" }'
```

Expected: `{ "resolvedRole": "ORG_ADMIN", "source": "role_map" }`

### 3.4 Role Map Restrictions

- Role maps **cannot** map any role to `TENANT_OWNER` — this is reserved for IMS platform team provisioning.
- Role maps **can** map to `TENANT_ADMIN`, but only with explicit IMS approval for that tenant tier.
- Document the approved mappings in the tenant's internal record.

---

## 4. CRM Catalog Validation

### 4.1 Confirm Available CRMs

```bash
curl https://api.ims.io/api/v1/connectors \
  -H "Authorization: Bearer ims_live_<TENANT_KEY>"
```

Verify the CRMs the tenant contracted for appear in the catalog and are `isActive: true`. If a CRM is missing or inactive, contact the Merge.dev integration team.

### 4.2 Tier Verification

| Tier | CRMs |
|---|---|
| Enterprise | Salesforce, HubSpot, MS Dynamics 365, Zoho CRM |
| Mid-Market | + Pipedrive, Copper, Close, Insightly, Zendesk Sell |
| Specialist | + Affinity, Keap, Nutshell, SugarCRM, Vtiger, ActiveCampaign |
| Emerging | + Accelo, Capsule, Pipeliner, Salesflare, Teamleader, Teamwork CRM, Streak, Nimble, Freshsales |

If the tenant's contracted CRMs don't match their tier, escalate to the commercial team before proceeding.

---

## 5. Environment & Rate Limit Configuration

### 5.1 Current Defaults (all tiers)

| Limit | Value |
|---|---|
| Resolve calls / minute / org | 120 |
| Connector enables / org | 10 |
| Field map versions stored | Unlimited (immutable) |
| Orgs per tenant | Unlimited |
| Redis cache TTL | 300 seconds |

### 5.2 Environment Variables (per deployment)

```bash
# IMS API
DATABASE_URL=postgresql://ims:***@db.internal:5432/ims
REDIS_URL=redis://redis.internal:6379
JWT_SECRET=<256-bit random secret, generated per environment>
MERGE_API_KEY=<from Merge.dev dashboard, per tenant tier>
NODE_ENV=production
LOG_LEVEL=info
PORT=3001

# Per-tenant overrides are stored in the tenants table,
# not environment variables, to allow live changes.
```

### 5.3 Merge API Key Allocation

- **Shared pool** (Starter/Growth): all tenants on this tier share one Merge API key
- **Dedicated** (Enterprise): each Enterprise tenant gets their own Merge API key for isolation and higher rate limits

Update the tenant record with the allocated Merge key before going live.

---

## 6. Webhook Setup

Webhooks are used for Merge Link callbacks (when a user or org completes CRM OAuth). The tenant must provide a webhook receiver endpoint.

### 6.1 Registering the Webhook Endpoint

```bash
curl -X PATCH https://api.ims.io/api/v1/tenants/tenant_KxT9mW2p... \
  -H "Authorization: Bearer ims_live_<TENANT_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "webhookUrl": "https://api.foxit.com/ims-webhook",
    "webhookSecret": "whs_<shared_secret>"
  }'
```

### 6.2 Webhook Events (v1)

| Event | Payload | Triggered by |
|---|---|---|
| `connector.auth_completed` | `{ connectorId, orgId, accountToken }` | Org-level Merge Link complete |
| `connector.user_auth_completed` | `{ userId, orgId, crmSlug, accountToken }` | User-level Merge Link complete |
| `sync.completed` | `{ syncJobId, connectorId, orgId, stats }` | Sync job finishes |
| `sync.failed` | `{ syncJobId, connectorId, orgId, error }` | Sync job fails |

### 6.3 Webhook Signature Verification

All webhook calls include a `X-IMS-Signature` header:
```
HMAC-SHA256(webhookSecret, rawRequestBody)
```
The tenant MUST verify this signature before processing the event.

---

## 7. Handoff Package

Once provisioning is complete, deliver the following to the tenant's integration lead:

```
Handoff Package Contents:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
1. Tenant ID:        tenant_KxT9mW2p...
2. API Key:          ims_live_Xx7yZ... (via 1Password Send)
3. Base URL:         https://api.ims.io/api/v1/
4. Environment:      production / staging
5. Merge API Key:    (if dedicated, via 1Password Send)
6. Role Map Config:  [attached JSON]
7. Supported CRMs:   [list from catalog]
8. Webhook Config:   [endpoint + test payload]
9. Rate Limits:      [from §5.1]
10. Onboarding Doc:  [link to Part B of this document]
11. Support:         integrations@ims.io + Slack #tenant-{name}
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 8. Internal Monitoring Setup

After go-live, ensure the following alerts are configured in the IMS monitoring stack:

| Alert | Threshold | Channel |
|---|---|---|
| Resolve error rate | > 5% over 5 min | PagerDuty |
| Circuit breaker opens (Merge) | Any opening | Slack #oncall |
| API key auth failures | > 50/min per tenant | Slack #sec-alerts |
| DB connection pool exhaustion | > 90% | PagerDuty |
| Redis cache miss rate | > 80% sustained 10 min | Slack #perf |
| Resolve p95 latency | > 2000ms | PagerDuty |

Create a per-tenant dashboard in Grafana with:
- Resolve calls / day
- Cache hit rate
- Error breakdown by type (resolutionError vs. auth failure vs. upstream)
- Connector status (ACTIVE / ERROR / SYNCING) per org

---

# Part B — External Onboarding (Tenant-Facing)

---

## 9. Overview & Prerequisites

Welcome to Fusion IMS. This guide walks you through integrating the IMS connector platform into your product — from provisioning your first org to resolving live CRM field data into document templates.

### 9.1 What IMS Does

IMS connects your document platform to your customers' CRMs. When a customer signs a document:
1. IMS reads the document's field placeholders (a "manifest")
2. Fetches the corresponding data from the customer's CRM
3. Returns a filled manifest with all values resolved

You get one consistent API regardless of which of the 24 supported CRMs the customer uses.

### 9.2 Prerequisites

Before you start:
- [ ] API key received from IMS team (`ims_live_...`)
- [ ] Base URL confirmed (`https://api.ims.io/api/v1/` or staging URL)
- [ ] Your customer-facing application can make server-side HTTPS requests
- [ ] You have a Merge Link callback receiver ready (for CRM OAuth flows)
- [ ] Your user system can provide a stable `externalUserId` per user

### 9.3 Key Concepts

| Term | Meaning |
|---|---|
| **Tenant** | You — the SaaS company embedding IMS |
| **Org** | One of your customers (e.g., a law firm) |
| **Connector** | A CRM connection for an org (e.g., org's Salesforce) |
| **Field Map** | The mapping between IMS field keys and CRM data paths |
| **Manifest** | A document template with field placeholders |
| **Resolve** | The act of fetching CRM data and filling a manifest |
| **Account Token** | A Merge.dev credential representing one CRM connection |

---

## 10. Quickstart via REST API

Get from zero to a resolved manifest in 5 API calls:

```bash
# 1. Create an org for your first customer
curl -X POST https://api.ims.io/api/v1/orgs \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -H "x-ims-tenant-id: tenant_YOUR_ID" \
  -H "Content-Type: application/json" \
  -d '{ "externalOrgId": "your-customer-id-123", "name": "Acme Corp" }'
# → { "orgId": "org_xxx", "externalOrgId": "your-customer-id-123" }

# 2. Enable Salesforce for that org
curl -X POST https://api.ims.io/api/v1/orgs/org_xxx/connectors \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -d '{
    "crmSlug": "salesforce",
    "connectionMode": "USER_LEVEL",
    "enabledObjects": ["Contact", "Account", "Opportunity"]
  }'
# → { "connectorId": "conn_xxx", "status": "ACTIVE" }

# 3. Get a user session token (for your end user)
curl -X POST https://api.ims.io/api/v1/tokens/user-session \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -d '{ "orgId": "org_xxx", "externalUserId": "user-456", "externalRole": "rep" }'
# → { "sessionToken": "eyJ...", "expiresAt": "..." }

# 4. Validate a manifest
curl -X POST https://api.ims.io/api/v1/manifests/validate \
  -H "Authorization: Bearer eyJ..." \
  -d '{ ...DocumentManifest... }'
# → { "valid": true, "errors": [] }

# 5. Resolve the manifest
curl -X POST https://api.ims.io/api/v1/manifests/resolve \
  -H "Authorization: Bearer eyJ..." \
  -d '{
    "manifest": { ...DocumentManifest... },
    "context": {
      "recordIds": { "Contact": "sf_contact_id_001" },
      "userAccountToken": "merge_account_token_from_link_callback"
    }
  }'
# → { "resolvedManifest": { ... fields with resolvedValue ... } }
```

---

## 11. Quickstart via SDK

> The Fusion IMS SDK is currently in alpha (Sprint S12). The REST API is the production interface. The SDK wraps the REST API with TypeScript types and helper utilities.

### 11.1 Installation

```bash
npm install @fusion/ims-sdk
# or
yarn add @fusion/ims-sdk
# or
pnpm add @fusion/ims-sdk
```

### 11.2 Initialization

```typescript
import { FusionIMS } from '@fusion/ims-sdk'

// Server-side only — never expose your API key to the browser
const ims = new FusionIMS({
  apiKey: process.env.IMS_API_KEY!,   // ims_live_...
  tenantId: process.env.IMS_TENANT_ID!,
  baseUrl: 'https://api.ims.io/api/v1',  // or staging
})
```

### 11.3 Creating an Org

```typescript
const org = await ims.orgs.create({
  externalOrgId: 'your-customer-id-123',
  name: 'Acme Corp',
})
console.log(org.orgId) // org_xxx
```

### 11.4 Enabling a Connector

```typescript
const connector = await ims.connectors.enable(org.orgId, {
  crmSlug: 'salesforce',
  connectionMode: 'USER_LEVEL',
  enabledObjects: ['Contact', 'Account', 'Opportunity'],
})
```

### 11.5 Issuing a User Session Token

```typescript
// Call this server-side when a user starts a document session
const { sessionToken, expiresAt } = await ims.tokens.userSession({
  orgId: org.orgId,
  externalUserId: 'user-456',
  externalRole: 'rep',  // mapped to ORG_USER via role map
})
// Pass sessionToken to your frontend securely (httpOnly cookie recommended)
```

### 11.6 Initiating the Merge Link Flow (User-Level)

```typescript
// Server-side: get a link token for a user to connect their CRM
const { linkToken, magicLinkUrl } = await ims.merge.userLinkToken({
  crmSlug: 'salesforce',
  orgId: org.orgId,
  sessionToken,  // the user's session token
})

// Redirect user to magicLinkUrl, or embed Merge Link in an iframe
// Merge will call your webhook when the user completes OAuth
```

### 11.7 Resolving a Manifest

```typescript
import type { DocumentManifest } from '@fusion/ims-sdk'

const manifest: DocumentManifest = {
  manifestVersion: '1.0',
  documentId: 'doc_contract_001',
  tenantId: ims.tenantId,
  orgId: org.orgId,
  createdAt: new Date().toISOString(),
  connectors: [{ connectorId: connector.connectorId, crmSlug: 'salesforce', requiredObjects: ['Contact'] }],
  fields: [
    {
      fieldId: 'fld_signer_name',
      imsFieldKey: 'contact.first_name',
      displayLabel: 'Signer First Name',
      objectType: 'Contact',
      mergeFieldPath: 'first_name',
      isMergeCommonModel: true,
      fallbackValue: '',
      position: { pageNumber: 1, x: 100, y: 200, width: 180, height: 24 },
      resolutionMode: 'USER_LINKED_ACCOUNT',
      required: true,
    },
  ],
}

// Validate before resolving (optional but recommended)
const validation = await ims.manifests.validate(manifest)
if (!validation.valid) throw new Error(validation.errors[0]?.message)

// Resolve
const { resolvedManifest, stats } = await ims.manifests.resolve({
  manifest,
  context: {
    recordIds: { Contact: 'sf_003xx_contact_id' },
    userAccountToken: accountTokenFromMergeCallback,
  },
})

console.log(resolvedManifest.fields[0].resolvedValue) // "Jane"
console.log(stats.latencyMs) // e.g., 47
```

---

## 12. Step-by-Step: Onboarding an Org

An "org" is one of your customers. You typically create orgs when a customer activates a paid plan or opts into the CRM integration feature.

### 12.1 When to Create an Org

Create an org record in IMS when:
- A customer completes your onboarding / setup flow
- A customer's admin navigates to a "Connect CRM" section in your app
- You receive a webhook from your own platform indicating a new customer account is active

### 12.2 Org Creation

**REST:**
```bash
curl -X POST https://api.ims.io/api/v1/orgs \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -H "x-ims-tenant-id: tenant_YOUR_ID" \
  -H "Content-Type: application/json" \
  -d '{
    "externalOrgId": "your-internal-customer-id",
    "name": "Customer Company Name"
  }'
```

**SDK:**
```typescript
const org = await ims.orgs.create({
  externalOrgId: customer.id,   // your system's customer ID
  name: customer.companyName,
})
```

**Notes:**
- `externalOrgId` is YOUR system's ID for the customer. IMS uses it to prevent duplicate orgs (`UNIQUE(tenant_id, external_org_id)`). Calling create twice with the same `externalOrgId` returns a 409 — safe to use as an idempotency key.
- Store the returned `orgId` in your database. You'll need it for all subsequent connector and resolve operations.

### 12.3 Org Lookup

If you need to retrieve the `orgId` later and don't have it stored:
```bash
# Get org by IMS orgId
curl https://api.ims.io/api/v1/orgs/org_xxx \
  -H "Authorization: Bearer ims_live_YOUR_KEY"
```

---

## 13. Enabling a CRM Connector

### 13.1 Connection Mode Decision

| Mode | Use when | Flow |
|---|---|---|
| `USER_LEVEL` | Each user connects their own CRM account. Field resolution uses their individual credentials. Common for sales teams. | Each user completes Merge Link. Resolution uses per-user account token. |
| `ORG_LEVEL` | One shared CRM account (integration user). All documents use the same connection. Common for legal/finance orgs. | Admin completes Merge Link once. Resolution uses shared account token. |

### 13.2 Browsing Available CRMs

```bash
# List all CRMs (with tier filter)
curl "https://api.ims.io/api/v1/connectors?tier=enterprise" \
  -H "Authorization: Bearer ims_live_YOUR_KEY"
```

### 13.3 Enabling the Connector

```bash
curl -X POST https://api.ims.io/api/v1/orgs/org_xxx/connectors \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "crmSlug": "salesforce",
    "connectionMode": "USER_LEVEL",
    "enabledObjects": ["Contact", "Account", "Opportunity"],
    "syncFrequency": "DAILY",
    "allowedRoles": ["ORG_ADMIN", "ORG_USER"]
  }'
```

**Status after creation:**
- `USER_LEVEL` → `ACTIVE` immediately (users still need to individually authenticate via Merge Link)
- `ORG_LEVEL` → `PENDING_AUTH` (admin must complete Merge Link before any resolution works)

### 13.4 Org-Level Merge Link (ORG_LEVEL mode)

```bash
# Get link token for admin to authenticate
curl -X POST https://api.ims.io/api/v1/merge/link-token/org \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -d '{ "connectorId": "conn_xxx", "orgId": "org_xxx" }'
# → { "linkToken": "...", "magicLinkUrl": "https://app.merge.dev/link/..." }
```

Redirect the admin to `magicLinkUrl`. When they complete OAuth, Merge calls your webhook. Your webhook receives `publicToken` → exchange it for `accountToken` → store against the connector.

### 13.5 User-Level Merge Link (USER_LEVEL mode)

```bash
# Get link token for a specific user
curl -X POST https://api.ims.io/api/v1/merge/link-token/user \
  -H "Authorization: Bearer eyJ_USER_SESSION_TOKEN" \
  -d '{ "crmSlug": "salesforce", "orgId": "org_xxx" }'
# → { "linkToken": "...", "magicLinkUrl": "..." }
```

Show the `magicLinkUrl` in your UI when a user first accesses a document that requires CRM data. The link is single-use; once the user completes it, store their `accountToken` from your webhook callback.

### 13.6 Connector Status Lifecycle

```
PENDING_AUTH → (admin completes Merge Link) → ACTIVE
ACTIVE       → (sync triggered)              → SYNCING
SYNCING      → (sync completes)              → ACTIVE
ACTIVE       → (admin disconnects)           → DISCONNECTED
DISCONNECTED → (admin re-enables)            → ACTIVE (reactivation)
ACTIVE/SYNCING → (Merge error threshold)     → ERROR
```

---

## 14. Configuring Field Maps

A field map defines which CRM fields can be used in documents. IMS auto-provisions sensible defaults the first time you request a field map.

### 14.1 Getting the Current Field Map

```bash
# First call auto-provisions defaults for the connector's enabledObjects
curl https://api.ims.io/api/v1/orgs/org_xxx/connectors/conn_xxx/field-map \
  -H "Authorization: Bearer ims_live_YOUR_KEY"
```

**Response includes:**
```json
{
  "fieldMapId": "fm_xxx",
  "currentVersionId": "fm_xxx_v1",
  "versionNumber": 1,
  "groups": [],
  "entries": [
    {
      "fieldKey": "contact.first_name",
      "objectType": "Contact",
      "mergeFieldPath": "first_name",
      "displayLabel": "First Name",
      "visible": true,
      "required": false,
      "fallbackValue": "",
      "isMergeCommonModel": true,
      "isRemoteField": false,
      "sortOrder": 1
    }
    // ... more fields
  ]
}
```

### 14.2 Customizing Field Map Entries

```bash
curl -X PUT https://api.ims.io/api/v1/orgs/org_xxx/connectors/conn_xxx/field-map \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "entries": [
      {
        "fieldKey": "contact.first_name",
        "objectType": "Contact",
        "mergeFieldPath": "first_name",
        "displayLabel": "First Name",
        "visible": true,
        "required": false,
        "fallbackValue": "",
        "groupId": "signer-info",
        "isMergeCommonModel": true,
        "isRemoteField": false,
        "sortOrder": 1
      }
    ],
    "groups": [
      { "groupId": "signer-info", "label": "Signer Information", "sortOrder": 1 }
    ],
    "comment": "Customized for contract template v2"
  }'
```

**Every PUT creates an immutable version.** The previous version is always accessible via `/field-map/versions`.

### 14.3 Adding Custom CRM Fields (Remote Fields)

For CRM-specific fields not in the Merge Common Model:
```json
{
  "fieldKey": "contact.custom_rep_region",
  "objectType": "Contact",
  "mergeFieldPath": "remote_data.custom_fields.rep_region",
  "displayLabel": "Rep Region",
  "visible": true,
  "required": false,
  "fallbackValue": "Unknown",
  "groupId": "custom",
  "isMergeCommonModel": false,
  "isRemoteField": true,
  "remoteFieldPath": "custom_fields.rep_region",
  "sortOrder": 99
}
```

### 14.4 Version History & Rollback

```bash
# List all versions
curl https://api.ims.io/api/v1/orgs/org_xxx/connectors/conn_xxx/field-map/versions \
  -H "Authorization: Bearer ims_live_YOUR_KEY"

# Roll back to version 2
curl -X POST https://api.ims.io/api/v1/orgs/org_xxx/connectors/conn_xxx/field-map/rollback \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -d '{ "versionId": "fm_xxx_v2" }'
```

### 14.5 Export & Import

```bash
# Export from one org (e.g., staging)
curl https://api.ims.io/api/v1/orgs/org_staging/connectors/conn_xxx/field-map/export \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  > field-map-salesforce.json

# Import to another org (e.g., production)
curl -X POST https://api.ims.io/api/v1/orgs/org_prod/connectors/conn_yyy/field-map/import \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -d @field-map-salesforce.json
```

---

## 15. Building a Document Manifest

A `DocumentManifest` describes all the CRM fields a document template needs filled. You generate one manifest per document template (not per document instance).

### 15.1 Manifest Structure

```typescript
const manifest: DocumentManifest = {
  manifestVersion: '1.0',           // must be exactly "1.0"
  documentId: 'your-template-id',   // your template identifier
  tenantId: 'tenant_xxx',           // from your API key provisioning
  orgId: 'org_xxx',                 // the customer's org
  createdAt: new Date().toISOString(),

  connectors: [{
    connectorId: 'conn_xxx',        // the org's CRM connector
    crmSlug: 'salesforce',
    requiredObjects: ['Contact', 'Account'],
  }],

  fields: [
    // Each placeholder in your PDF template becomes one entry
    {
      fieldId: 'fld_001',           // unique within this manifest
      imsFieldKey: 'contact.first_name',  // must match field map entry
      displayLabel: 'Signer First Name',
      objectType: 'Contact',        // which CRM object to read from
      mergeFieldPath: 'first_name', // dot-path into Merge Common Model
      isMergeCommonModel: true,
      fallbackValue: '',            // used when CRM returns null
      position: {                   // where on the PDF page
        pageNumber: 1,
        x: 100, y: 200,
        width: 180, height: 24,
      },
      resolutionMode: 'USER_LINKED_ACCOUNT',  // or ORG_LINKED_ACCOUNT, STATIC
      required: true,
    },
    {
      fieldId: 'fld_002',
      imsFieldKey: 'contact.last_name',
      displayLabel: 'Signer Last Name',
      objectType: 'Contact',
      mergeFieldPath: 'last_name',
      isMergeCommonModel: true,
      fallbackValue: '',
      position: { pageNumber: 1, x: 300, y: 200, width: 180, height: 24 },
      resolutionMode: 'USER_LINKED_ACCOUNT',
      required: true,
    },
    {
      fieldId: 'fld_003',
      imsFieldKey: 'opportunity.amount',
      displayLabel: 'Contract Value',
      objectType: 'Opportunity',
      mergeFieldPath: 'amount',
      isMergeCommonModel: true,
      fallbackValue: 'TBD',
      position: { pageNumber: 2, x: 150, y: 400, width: 120, height: 24 },
      resolutionMode: 'ORG_LINKED_ACCOUNT',
      required: false,
    },
    {
      fieldId: 'fld_004',
      imsFieldKey: 'contact.title',
      displayLabel: 'Signer Title',
      objectType: 'Contact',
      mergeFieldPath: 'title',
      isMergeCommonModel: true,
      fallbackValue: '',
      position: { pageNumber: 1, x: 100, y: 240, width: 240, height: 24 },
      resolutionMode: 'STATIC',     // No CRM call — use fallbackValue
      required: false,
    },
  ],
}
```

### 15.2 Resolution Mode Guide

| Mode | When to use | Requires |
|---|---|---|
| `USER_LINKED_ACCOUNT` | The value should come from the signer's own CRM record (e.g., their Contact record) | User must have completed Merge Link |
| `ORG_LINKED_ACCOUNT` | The value comes from a shared org-level CRM record (e.g., the customer's Account record) | Org must have completed org-level Merge Link |
| `STATIC` | The value is always the `fallbackValue` — no CRM lookup needed | Nothing — works always |

### 15.3 Validate Before Storing

Always validate your manifest before persisting it:
```bash
curl -X POST https://api.ims.io/api/v1/manifests/validate \
  -H "Authorization: Bearer eyJ_USER_SESSION_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{ ...DocumentManifest... }'
# → { "valid": true, "errors": [], "errorCount": 0 }
```

---

## 16. Resolving a Manifest

Resolution is the core operation — it fetches live CRM data and returns the filled manifest. Call this at document signing time, not at template creation time.

### 16.1 Resolve Request

```bash
curl -X POST https://api.ims.io/api/v1/manifests/resolve \
  -H "Authorization: Bearer eyJ_USER_SESSION_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "manifest": { ...DocumentManifest... },
    "context": {
      "recordIds": {
        "Contact": "sf_003xx000001AbCdA",
        "Account": "sf_001xx000003GhIjB",
        "Opportunity": "sf_006xx000004KlMnC"
      },
      "userAccountToken": "merge_account_token_for_this_user",
      "orgAccountToken": "merge_account_token_for_org",
      "connectorId": "conn_xxx"
    }
  }'
```

**Notes on `recordIds`:**
- Provide only the objectTypes your manifest actually uses
- Record IDs are the **Merge Common Model IDs** (not native CRM IDs). Get them from your sync metadata or from Merge API searches
- Missing recordIds are handled gracefully: the field gets `resolutionError: "No recordId provided"` rather than a 500

### 16.2 Resolve Response

```json
{
  "resolvedManifest": {
    "manifestVersion": "1.0",
    "documentId": "your-template-id",
    "resolvedAt": "2026-05-11T10:00:47Z",
    "fields": [
      { "fieldId": "fld_001", "resolvedValue": "Jane", "resolutionError": null },
      { "fieldId": "fld_002", "resolvedValue": "Smith", "resolutionError": null },
      { "fieldId": "fld_003", "resolvedValue": "125000", "resolutionError": null },
      { "fieldId": "fld_004", "resolvedValue": "VP of Engineering", "resolutionError": null }
    ]
  },
  "stats": {
    "fieldsTotal": 4,
    "fieldsResolved": 4,
    "fieldsFailed": 0,
    "cacheHits": 2,
    "latencyMs": 47
  },
  "auditId": "rsv_Tq8wX9mP..."
}
```

### 16.3 Handling Partial Resolution

Resolution always returns HTTP 200. A field may have `resolvedValue: null` with a `resolutionError` string if:
- The CRM record wasn't found
- The Merge API is temporarily unavailable (circuit open)
- The user hasn't connected their CRM yet
- The field path didn't match anything in the CRM record

**Recommended handling:**
```typescript
const allResolved = resolvedManifest.fields.every(
  (f) => f.resolvedValue !== null || !f.required
)

if (!allResolved) {
  const failed = resolvedManifest.fields.filter(
    (f) => f.resolvedValue === null && f.required
  )
  // Show user which required fields couldn't be filled
  // Consider: block signing, or allow with manual entry override
}
```

### 16.4 Caching Behaviour

IMS caches CRM object responses in Redis for 5 minutes. This means:
- The second `resolve` call for the same Contact record within 5 minutes will be near-instant
- `stats.cacheHits` tells you how many objects were served from cache
- Cache is keyed per `(connectorId, objectType, recordId)` — different connectors don't share cache

---

## 17. Role Map & Access Control

IMS uses a 4-level role hierarchy. You map your own role names to IMS roles via the role map.

### 17.1 Issuing Tokens with Roles

```bash
# Org token (server-to-server, for admin operations)
curl -X POST https://api.ims.io/api/v1/tokens/org-token \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -d '{ "orgId": "org_xxx", "externalOrgId": "your-customer-id" }'

# User session token (for individual users)
curl -X POST https://api.ims.io/api/v1/tokens/user-session \
  -H "Authorization: Bearer ims_live_YOUR_KEY" \
  -d '{
    "orgId": "org_xxx",
    "externalUserId": "user-456",
    "externalRole": "manager"   ← your role name, mapped via role map
  }'
```

### 17.2 What Each Role Can Do

| IMS Role | Can call |
|---|---|
| `TENANT_OWNER` | All endpoints including tenant management |
| `TENANT_ADMIN` | All org and connector endpoints; cannot manage other tenants |
| `ORG_ADMIN` | Enable/manage connectors, configure field maps, manage org users |
| `ORG_USER` | Resolve manifests, initiate user-level Merge Link |

### 17.3 Token Expiry

- User session tokens expire in **1 hour** by default
- Org tokens expire in **24 hours**
- Refresh by re-issuing (call the token endpoint again)

---

## 18. Testing & Validation

### 18.1 Development Mode (No Merge Key)

If you don't have a Merge API key yet, IMS runs in **dev mode** automatically when `MERGE_API_KEY` is unset or set to `dev`. In dev mode:
- Resolution uses realistic mock CRM data (not real CRM calls)
- Merge Link returns mock tokens
- All other API behaviour is identical to production

This lets you build and test your integration end-to-end before obtaining a Merge API key.

### 18.2 Manifest Validation Checklist

Before going live, verify each manifest template:
```bash
curl -X POST https://api.ims.io/api/v1/manifests/validate \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d @your-manifest.json
```

Common validation errors:
| Error | Fix |
|---|---|
| `manifestVersion` must be `"1.0"` | Set exactly `"1.0"` |
| `imsFieldKey` must match `^[a-z_]+\.[a-z_]+$` | Use format `objecttype.fieldname` |
| `objectType` is not in enum | Use one of: Contact, Account, Lead, Opportunity, Stage, Note, Task, Engagement |
| `resolutionMode` is not in enum | Use: USER_LINKED_ACCOUNT, ORG_LINKED_ACCOUNT, or STATIC |
| `connectors` must have at least 1 item | Include at least one connector entry |
| `fields` must have at least 1 item | Include at least one field |

### 18.3 Integration Test Checklist

- [ ] Create org with known `externalOrgId` — verify 409 on duplicate
- [ ] Enable connector — verify status is correct per `connectionMode`
- [ ] GET field map — verify auto-provisioning returns entries for `enabledObjects`
- [ ] PUT field map — verify versionNumber increments
- [ ] POST rollback — verify new version is created, not a mutation
- [ ] Validate a correct manifest — verify `valid: true`
- [ ] Validate a manifest with wrong `manifestVersion` — verify `valid: false`
- [ ] Resolve with dev mock — verify all fields return non-null `resolvedValue`
- [ ] Resolve with missing `recordIds` — verify `resolutionError`, not 500
- [ ] Resolve with required field missing — verify `fieldsFailed: 1` in stats
- [ ] GET resolve-audits — verify audit record written

---

## 19. Going to Production

### 19.1 Pre-Launch Checklist

- [ ] Replace staging API key with production key in all environments
- [ ] Webhook receiver is live and signature verification is implemented
- [ ] Merge Link callback handler is deployed
- [ ] Account tokens from Merge callbacks are stored securely (encrypted at rest)
- [ ] Error handling implemented for `resolutionError` on required fields
- [ ] Token refresh logic implemented (session tokens expire in 1 hour)
- [ ] All manifests validated against the v1.0 schema
- [ ] Role map tested with your actual user role names
- [ ] Rate limit headroom confirmed (default: 120 resolves/min/org)

### 19.2 Recommended Architecture for Token Handling

```
Your Backend
    │
    ├── On user login:
    │   POST /tokens/user-session  → store sessionToken in httpOnly cookie
    │
    ├── On document open:
    │   1. Read sessionToken from cookie
    │   2. POST /manifests/resolve with sessionToken + recordIds
    │   3. Return resolvedManifest to frontend renderer
    │
    └── On session expiry (401 from IMS):
        Re-issue via POST /tokens/user-session
        Retry original request
```

### 19.3 Performance Targets

| Operation | Expected p50 | Expected p95 |
|---|---|---|
| GET /health | < 5ms | < 20ms |
| POST /tenants, /orgs | < 200ms | < 500ms |
| POST /tokens/* | < 3000ms (argon2) | < 5000ms |
| POST /manifests/validate | < 10ms | < 30ms |
| POST /manifests/resolve (cache cold) | < 300ms | < 1500ms |
| POST /manifests/resolve (cache warm) | < 20ms | < 100ms |

---

## 20. Error Reference

| HTTP Code | `error.code` | Meaning | Fix |
|---|---|---|---|
| 400 | `VALIDATION_ERROR` | Request body failed schema validation | Check `error.message` for field details |
| 401 | `UNAUTHORIZED` | Missing or invalid credentials | Check API key format; re-issue session token if expired |
| 403 | `FORBIDDEN` | Valid credentials but insufficient role | User needs higher role; check role map |
| 404 | `NOT_FOUND` | Resource not found | Verify IDs; check tenant ownership |
| 409 | `CONFLICT` | Duplicate resource | Org/connector already exists; safe to ignore if idempotent |
| 422 | `UNPROCESSABLE` | Business rule violation | e.g., connector is SYNCING; retry in 60s |
| 429 | `RATE_LIMITED` | Too many requests | Implement exponential backoff |
| 502 | `UPSTREAM_ERROR` | Merge API unavailable | Circuit breaker may have tripped; check `retryAfterMs` |
| 500 | `INTERNAL_ERROR` | Unexpected server error | Contact support with `requestId` from error body |

All error responses include:
```json
{
  "error": {
    "code": "NOT_FOUND",
    "message": "Org 'org_xxx' not found.",
    "requestId": "req_Kx9mT...",
    "docsUrl": "https://docs.ims.io/errors/NOT_FOUND"
  }
}
```

Use `requestId` when contacting support — it identifies the specific request in server logs.
