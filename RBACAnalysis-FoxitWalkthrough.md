# User × Feature Coverage Matrix — Foxit Tenant Walkthrough

**Companion to:** `RBACAnalysis.md`  
**Date:** 2026-05-16  
**Scenario:** Foxit is a single IMS Tenant using Fusion Connectors across three products: **eSign**, **DMS** (Document Management System), and **Agreements**.

---

## 1. Foxit Tenant Setup

### 1.1 Entity Map

```
IMS Platform
└── Tenant: Foxit  (tenant_foxit_abc123)
    │   imsApiKey: ims_live_foxit_xxxxxxxxxxxx  (server-side secret, never in browser)
    │   allowedCrmSlugs: ["salesforce","hubspot","pipedrive","dynamics_365"]
    │   allowedOrigins:  ["https://esign.foxit.com","https://dms.foxit.com","https://agreements.foxit.com"]
    │   webhookUrl: https://integrations.foxit.com/ims/events
    │
    ├── [TENANT_OWNER]   Sarah Chen       VP Integrations, Foxit
    ├── [TENANT_ADMIN]   Mark Patel       Platform Engineer, Foxit
    ├── [TENANT_ADMIN]   Lisa Wong        CSM Lead, Foxit
    │
    ├── Org: Acme Corp  (org_acme_001)
    │   ├── [ORG_ADMIN]   Carol James     IT Manager, Acme Corp
    │   ├── [ORG_USER]    Tom Brady       Sales Rep — uses eSign + DMS
    │   ├── [ORG_USER]    Amy Lee         Sales Rep — uses eSign
    │   └── [ORG_USER]    Jane Park       Legal Counsel — uses Agreements
    │
    ├── Org: Beta Inc   (org_beta_002)
    │   ├── [ORG_ADMIN]   Dave Singh      Office Manager, Beta Inc
    │   └── [ORG_USER]    Bob Kim         Sales — uses eSign only
    │
    └── Org: Gamma LLC  (org_gamma_003)
        ├── [ORG_ADMIN]   Priya Nair      IT Lead, Gamma LLC
        ├── [ORG_USER]    Alex Chen       DMS Author
        └── [ORG_USER]    Sam Torres      Contracts Lead — uses Agreements
```

### 1.2 CRM Connectors per Org

| Org | CRM | Connection Mode | Used By |
|---|---|---|---|
| Acme Corp | Salesforce | USER_LEVEL | eSign, DMS — each rep uses their own Salesforce |
| Acme Corp | HubSpot | ORG_LEVEL | Agreements — one shared HubSpot for contract data |
| Beta Inc | Pipedrive | USER_LEVEL | eSign — each user's own Pipedrive |
| Gamma LLC | Dynamics 365 | ORG_LEVEL | DMS + Agreements — shared service account |

### 1.3 Foxit Role Map

Foxit passes its own role strings when issuing IMS tokens. IMS resolves them automatically:

```json
{
  "mappings": [
    { "externalRole": "platform_engineer", "imsRole": "TENANT_ADMIN" },
    { "externalRole": "csm_lead",          "imsRole": "TENANT_ADMIN" },
    { "externalRole": "it_manager",        "imsRole": "ORG_ADMIN"    },
    { "externalRole": "office_manager",    "imsRole": "ORG_ADMIN"    },
    { "externalRole": "sales_rep",         "imsRole": "ORG_USER"     },
    { "externalRole": "legal_team",        "imsRole": "ORG_USER"     },
    { "externalRole": "document_author",   "imsRole": "ORG_USER"     }
  ],
  "defaultRole": "ORG_USER",
  "allowOrgAdminSelfAssign": false
}
```

### 1.4 Products and Their IMS Surface

| Foxit Product | Who Uses IMS | IMS Components Used |
|---|---|---|
| **eSign** | Sales reps send signed envelopes with CRM-filled fields | `<ims-user-connect />`, `POST /resolve`, Merge Link (user OAuth) |
| **DMS** | Document authors build templates with CRM field placeholders | `<ims-field-canvas />`, `POST /resolve`, `GET /field-map` |
| **Agreements** | Legal team creates contracts using shared CRM opportunity data | `POST /resolve` (ORG_LEVEL tokens), `<ims-marketplace />` |

---

## 2. Token Flow per Product

Before diving into features, here is how each Foxit product issues IMS tokens for its users.

### eSign Backend (issues for Tom Brady, sales_rep)

```typescript
// eSign backend — called when Tom opens a document in eSign
app.get('/esign/ims-token', authenticate, async (req, res) => {
  const { sessionToken, imsUserId } = await ims.tokens.issueUserSession({
    orgId:          'org_acme_001',
    externalUserId: 'foxit_user_tom_brady',
    email:          'tom@acme.com',
    externalRole:   'sales_rep',         // → resolves to ORG_USER via Role Map
    scopes: ['connections:write', 'resolve:execute', 'canvas:write'],
    expiresInMinutes: 15,
  })
  res.json({ sessionToken, imsUserId })
})
```

### DMS Backend (issues for Carol James, it_manager / ORG_ADMIN)

```typescript
// DMS backend — called when Carol opens the connector settings in DMS admin panel
app.get('/dms/ims-admin-token', authenticate, async (req, res) => {
  const { orgToken } = await ims.tokens.issueOrgToken({
    orgId:          'org_acme_001',
    externalUserId: 'foxit_user_carol_james',
    email:          'carol@acme.com',
    externalRole:   'it_manager',        // → resolves to ORG_ADMIN via Role Map
    scopes: ['connectors:write', 'field-maps:write'],
    expiresInMinutes: 15,
  })
  res.json({ orgToken })
})
```

### Agreements Backend (issues for Jane Park, legal_team / ORG_USER)

```typescript
// Agreements backend — called when Jane opens a contract editor
app.get('/agreements/ims-token', authenticate, async (req, res) => {
  const { sessionToken, imsUserId } = await ims.tokens.issueUserSession({
    orgId:          'org_acme_001',
    externalUserId: 'foxit_user_jane_park',
    email:          'jane@acme.com',
    externalRole:   'legal_team',        // → resolves to ORG_USER via Role Map
    scopes: ['resolve:execute'],         // legal team only needs resolve, not canvas:write
    expiresInMinutes: 15,
  })
  res.json({ sessionToken, imsUserId })
})
```

---

## 3. Feature 1 — Embeddable Connector Marketplace

**Goal:** Allow admins to browse available CRM connectors and initiate setup from within any Foxit product.

### Who Can See It

| User | Role | Can See Marketplace? | Can Initiate Setup? |
|---|---|---|---|
| Sarah Chen | TENANT_OWNER | ✅ Yes — all orgs, all CRMs | ✅ Yes |
| Mark Patel | TENANT_ADMIN | ✅ Yes — all orgs, all CRMs | ✅ Yes |
| Lisa Wong | TENANT_ADMIN | ✅ Yes — all orgs, all CRMs | ✅ Yes |
| Carol James | ORG_ADMIN | ✅ Yes — Acme Corp's marketplace only | ✅ Yes (own org) |
| Dave Singh | ORG_ADMIN | ✅ Yes — Beta Inc's marketplace only | ✅ Yes (own org) |
| Tom Brady | ORG_USER | ❌ Cannot access marketplace | ❌ No |
| Jane Park | ORG_USER | ❌ Cannot access marketplace | ❌ No |

### How It Works — Per Product

**eSign:** Foxit embeds the marketplace in eSign's admin settings page. Only Carol (as Acme's IT manager with `orgToken`) sees it.

```html
<!-- eSign admin settings page — Carol's view -->
<ims-marketplace
  org-token="{carolOrgToken}"
  tenant-id="tenant_foxit_abc123"
  org-id="org_acme_001"
/>
```

The marketplace shows only `allowedCrmSlugs` configured for the Foxit tenant: Salesforce, HubSpot, Pipedrive, Dynamics 365. Even if IMS supports 21 CRMs, Foxit has limited the set.

**DMS:** Same embed, different page. DMS admin panel shows the same marketplace for the same org. Carol uses the same `orgToken` regardless of which Foxit product surface she's on.

**Agreements:** Agreements embeds `<ims-marketplace />` scoped to `ORG_LEVEL` CRMs first (surfacing HubSpot and Dynamics 365 prominently) since the legal team typically uses shared accounts.

### What Tom Brady Sees

Tom opens eSign as a sales rep. He never sees the marketplace component. The eSign frontend does not render `<ims-marketplace />` for `ORG_USER` tokens — the `orgToken` is never issued to him. His `sessionToken` carries `ORG_USER` role and would receive a `403 FORBIDDEN` if the marketplace API was called.

---

## 4. Feature 2 — Admin Connector Enable, Connect & Settings

**Goal:** Org Admins enable a CRM connector for their org and configure how it connects.

### Responsibility Matrix

| Action | Sarah (Owner) | Mark/Lisa (T.Admin) | Carol (Org Admin, Acme) | Dave (Org Admin, Beta) | Tom/Jane (Users) |
|---|:---:|:---:|:---:|:---:|:---:|
| Enable connector for Acme | ✅ | ✅ | ✅ | ❌ | ❌ |
| Enable connector for Beta | ✅ | ✅ | ❌ | ✅ | ❌ |
| Enable connector for any org | ✅ | ✅ | ❌ | ❌ | ❌ |
| Change syncFrequency | ✅ | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| Change connectionMode | ✅ | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| Set allowedRoles | ✅ | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| Trigger manual sync | ✅ | ✅ | ✅ (own org) | ✅ (own org) | ❌ |

### Step-by-Step: Carol Enables Salesforce for Acme (eSign Use Case)

**Step 1 — DMS admin page loads for Carol:**
Foxit DMS backend issues an `orgToken` for Carol (it_manager → ORG_ADMIN).

**Step 2 — Carol opens the connector marketplace in DMS:**
```
GET /api/v1/connectors
Authorization: Bearer {carolOrgToken}    ← orgToken, ORG_ADMIN role
```
Returns: Salesforce, HubSpot, Pipedrive, Dynamics 365 (filtered by Foxit's `allowedCrmSlugs`)

**Step 3 — Carol enables Salesforce with USER_LEVEL for eSign:**
```json
POST /api/v1/orgs/org_acme_001/connectors
Authorization: Bearer {carolOrgToken}
{
  "crmSlug":        "salesforce",
  "connectionMode": "USER_LEVEL",
  "enabledObjects": ["Contact", "Account", "Opportunity"],
  "syncFrequency":  "DAILY",
  "allowedRoles":   ["sales_rep"]
}
```
→ Response: connector `conn_sf_acme_001` created, `status: "ACTIVE"` (USER_LEVEL goes active immediately — users connect individually)

**Step 4 — Carol enables HubSpot with ORG_LEVEL for Agreements:**
```json
POST /api/v1/orgs/org_acme_001/connectors
Authorization: Bearer {carolOrgToken}
{
  "crmSlug":        "hubspot",
  "connectionMode": "ORG_LEVEL",
  "enabledObjects": ["Contact", "Account", "Opportunity", "Stage"],
  "syncFrequency":  "DAILY",
  "allowedRoles":   ["legal_team", "it_manager"]
}
```
→ Response: connector `conn_hs_acme_001` created, `status: "PENDING_AUTH"` (ORG_LEVEL requires admin to complete Merge Link before it goes live)

**Step 5 — Carol completes ORG_LEVEL OAuth for HubSpot:**
```json
POST /api/v1/merge/link-token/org
Authorization: Bearer {carolOrgToken}
{ "orgId": "org_acme_001", "connectorId": "conn_hs_acme_001" }
```
→ Returns `linkToken` and `magicLinkUrl`. Carol is redirected to Merge Link, authenticates with Acme Corp's HubSpot service account. On success, Merge returns `publicToken` → IMS exchanges for `account_token` → stored encrypted → connector status becomes `ACTIVE`.

### What Tom Brady Cannot Do

Tom attempts to enable a connector for eSign (e.g., he wants to add Pipedrive):
```
POST /api/v1/orgs/org_acme_001/connectors
Authorization: Bearer {tomSessionToken}    ← sessionToken, ORG_USER role
```
→ `403 FORBIDDEN: Requires role ORG_ADMIN or higher. Your role: ORG_USER.`

Tom is also blocked from changing connector settings or triggering sync.

### Cross-Product Behavior

The same connectors are visible across all Foxit products. Salesforce `conn_sf_acme_001` is used by:
- **eSign** when Tom's sends a signing envelope (resolve uses his personal Salesforce token)
- **DMS** when Tom creates a document template (same connector, same token)
- **Agreements** cannot use USER_LEVEL Salesforce because Jane (legal_team) is not in `allowedRoles: ["sales_rep"]` — Jane receives a `403` if she tries to use it. She uses HubSpot (ORG_LEVEL) instead.

---

## 5. Feature 3 — Admin Connector Disconnect

**Goal:** Org Admins can safely disconnect a CRM connector, purging all associated data.

### Responsibility Matrix

| Action | Sarah/Mark/Lisa | Carol (Acme Admin) | Dave (Beta Admin) | Tom/Jane (Users) |
|---|:---:|:---:|:---:|:---:|
| Preview disconnect (force=false) | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| Execute disconnect (force=true) | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| Disconnect any org | ✅ | ❌ | ❌ | ❌ |

### Step-by-Step: Carol Disconnects Salesforce from Acme

**Step 1 — Preview (what will be affected):**
```
DELETE /api/v1/orgs/org_acme_001/connectors/conn_sf_acme_001?force=false
Authorization: Bearer {carolOrgToken}
```
Response:
```json
{
  "wouldDisconnect": {
    "connectorId": "conn_sf_acme_001",
    "crmSlug": "salesforce",
    "status": "ACTIVE",
    "userConnectionCount": 3,
    "pausedFieldMaps": 1
  },
  "message": "Pass ?force=true to confirm."
}
```
Carol sees: 3 users (Tom, Amy, and one other) would lose their personal CRM connections.

**Step 2 — Execute:**
```
DELETE /api/v1/orgs/org_acme_001/connectors/conn_sf_acme_001?force=true
Authorization: Bearer {carolOrgToken}
```
→ `status: "DISCONNECTED"`, all 3 user connections revoked, field maps paused

**Webhooks Fired (to Foxit's backend):**
```json
{ "eventType": "IMS_CONNECTOR_DISCONNECTED", "orgId": "org_acme_001", "data": { "crmSlug": "salesforce" } }
{ "eventType": "USER_DISCONNECTED", "orgId": "org_acme_001", "data": { "imsUserId": "usr_tom", "crmSlug": "salesforce" } }
{ "eventType": "USER_DISCONNECTED", "orgId": "org_acme_001", "data": { "imsUserId": "usr_amy", "crmSlug": "salesforce" } }
```

**Cross-Product Impact:**
- eSign: Tom's next send → all Salesforce fields return `RESOLUTION_ERROR` with `reconnectUrl`
- DMS: Tom's templates lose CRM data — field map is paused
- Agreements: Unaffected (Agreements uses HubSpot, a different connector)

### What Tom Cannot Do

Tom tries to disconnect HubSpot because he finds it annoying:
```
DELETE /api/v1/orgs/org_acme_001/connectors/conn_hs_acme_001?force=true
Authorization: Bearer {tomSessionToken}
```
→ `403 FORBIDDEN`

---

## 6. Feature 4 — Admin Field Naming and Mapping Management

**Goal:** Org Admins define which CRM fields are visible to users, what they're called, and how they map to Merge Common Model fields.

### Responsibility Matrix

| Action | Sarah/Mark/Lisa | Carol (Acme) | Dave (Beta) | Tom/Jane (Users) |
|---|:---:|:---:|:---:|:---:|
| View field map (any org) | ✅ | ❌ | ❌ | ❌ |
| View field map (own org) | ✅ | ✅ | ✅ | ❌ |
| Create/update field map | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| View version history | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| Roll back field map | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| Export/import field map | ✅ | ✅ (own org) | ✅ (own org) | ❌ |
| View available remote fields | ✅ | ✅ (own org) | ✅ (own org) | ❌ |

### Three Separate Field Maps for Three Products

Even though it's the same Salesforce connector (`conn_sf_acme_001`), each Foxit product needs different field configurations. In IMS, this is handled by having **one field map per connector**, but Foxit can version and segment fields using groups:

**eSign Field Map — "Signer Info" group:**
```json
{
  "groups": [{ "groupId": "signers", "label": "Signer Information", "sortOrder": 0 }],
  "entries": [
    { "fieldKey": "contact.first_name",  "displayLabel": "Signer First Name", "visible": true,  "required": true  },
    { "fieldKey": "contact.last_name",   "displayLabel": "Signer Last Name",  "visible": true,  "required": true  },
    { "fieldKey": "contact.email",       "displayLabel": "Signer Email",      "visible": true,  "required": true  },
    { "fieldKey": "account.name",        "displayLabel": "Company Name",      "visible": true,  "required": false },
    { "fieldKey": "opportunity.amount",  "displayLabel": "Deal Value",        "visible": false, "required": false }
  ]
}
```
`opportunity.amount` is hidden — Carol decided sales reps should not see deal values in the signer UI.

**Agreements Field Map — "Contract Terms" group:**
```json
{
  "groups": [{ "groupId": "contract", "label": "Contract Terms", "sortOrder": 0 }],
  "entries": [
    { "fieldKey": "opportunity.name",       "displayLabel": "Contract Name",     "visible": true, "required": true  },
    { "fieldKey": "opportunity.amount",     "displayLabel": "Contract Value",    "visible": true, "required": true  },
    { "fieldKey": "opportunity.close_date", "displayLabel": "Effective Date",    "visible": true, "required": true  },
    { "fieldKey": "account.name",           "displayLabel": "Client Name",       "visible": true, "required": true  },
    { "fieldKey": "contact.title",          "displayLabel": "Signatory Title",   "visible": true, "required": false }
  ]
}
```
`opportunity.amount` is now visible — Jane (legal team) needs to see contract values.

### Step-by-Step: Carol Configures Field Map for eSign

```
PUT /api/v1/orgs/org_acme_001/connectors/conn_sf_acme_001/field-map
Authorization: Bearer {carolOrgToken}
{ "groups": [...], "entries": [...], "comment": "eSign launch config v1" }
```
→ Creates version 1 of the field map. Auto-provisions if none existed.

**Later, Carol realizes she made a mistake and rolls back:**
```
GET /api/v1/orgs/org_acme_001/connectors/conn_sf_acme_001/field-map/versions
→ Returns: [ { versionNumber: 2, ... }, { versionNumber: 1, ... } ]

POST /api/v1/orgs/org_acme_001/connectors/conn_sf_acme_001/field-map/rollback
{ "versionId": "fmap_001_v1" }
→ Creates version 3 (copy of v1); v2 is retained in history
```

**Lisa (Tenant Admin) copies the field map from Acme to another org:**
```
GET /api/v1/orgs/org_acme_001/connectors/conn_sf_acme_001/field-map/export
→ Downloads field-map-conn_sf_acme_001.json

POST /api/v1/orgs/org_gamma_003/connectors/conn_dyn_gamma_001/field-map/import
Authorization: Bearer {lisaApiKey}  ← Tenant Admin uses imsApiKey
{ "exportVersion": "1.0", "entries": [...] }
```
Lisa can do this cross-org because she holds the `imsApiKey`. Carol cannot do this — Carol can only access Acme's field maps.

### What Tom Sees After Field Map Is Applied

When Tom opens DMS and picks fields from the sidebar, he only sees:
- ✅ Signer First Name
- ✅ Signer Last Name
- ✅ Signer Email
- ✅ Company Name
- ❌ Deal Value (hidden by Carol — shows warning badge if was in an existing doc)

---

## 7. Feature 5 — User-Level Connector Authorization

**Goal:** Each user authenticates their own CRM account for USER_LEVEL connectors.

### Who Goes Through CRM OAuth

| User | Product | Connector | Connection Mode | Must Complete OAuth? |
|---|---|---|---|---|
| Tom Brady | eSign, DMS | Salesforce | USER_LEVEL | ✅ Yes — his own Salesforce login |
| Amy Lee | eSign | Salesforce | USER_LEVEL | ✅ Yes — her own Salesforce login |
| Jane Park | Agreements | HubSpot | ORG_LEVEL | ❌ No — Carol already authenticated the shared account |
| Carol James | all | Salesforce | USER_LEVEL | ✅ Yes (as an admin user she can also connect her own) |
| Dave Singh | eSign | Pipedrive | USER_LEVEL | ✅ Yes — Beta uses USER_LEVEL |

### Step-by-Step: Tom Connects His Salesforce in eSign

**Step 1 — eSign detects Tom has no connection:**
eSign backend calls IMS:
```
GET /api/v1/users/usr_tom/connections
Authorization: Bearer {tomSessionToken}
```
→ Returns empty list → eSign shows "Connect your Salesforce" prompt in the UI

**Step 2 — eSign mounts the connect component:**
```html
<ims-user-connect
  session-token="{tomSessionToken}"
  org-id="org_acme_001"
  crm-slug="salesforce"
/>
```
OR via magic link (headless, no component):
```
POST /api/v1/merge/link-token/user
Authorization: Bearer {tomSessionToken}
{ "orgId": "org_acme_001", "crmSlug": "salesforce" }
→ { "magicLinkUrl": "https://app.merge.dev/link/tok_xxxxx" }
```
Tom is redirected to Merge Link, authenticates with his personal Salesforce credentials.

**Step 3 — Merge returns public_token; eSign backend exchanges it:**
```
POST /api/v1/merge/exchange
Authorization: Bearer {imsApiKey}   ← server-side; Tom's browser never touches this
{
  "publicToken":    "public_xxx",
  "imsUserId":      "usr_tom",
  "orgId":          "org_acme_001",
  "crmSlug":        "salesforce",
  "connectionMode": "USER_LEVEL"
}
```
→ IMS stores Tom's `account_token` encrypted in `user_crm_connections`. Tom's browser never sees it.

**Step 4 — Webhook fires:**
```json
{ "eventType": "USER_CONNECTED", "data": { "imsUserId": "usr_tom", "crmSlug": "salesforce" } }
```
Foxit's backend receives this and updates its own user record.

**Step 5 — Tom's connection is now live across ALL Foxit products:**
- eSign: resolves Salesforce data when Tom sends envelopes
- DMS: resolves Salesforce data when Tom creates documents
- Agreements: Tom is not in `allowedRoles` for HubSpot — Salesforce is USER_LEVEL, which Jane can't use

### What Jane Park Sees (ORG_LEVEL)

Jane never goes through OAuth. For HubSpot (ORG_LEVEL), Carol already authenticated the shared account. Jane's `sessionToken` carries `ORG_USER` role. When Jane opens Agreements:
- No "connect your CRM" prompt is shown
- Agreements resolves using the shared HubSpot `account_token` stored on `org_connectors`
- Jane sees contract data from Acme Corp's company-wide HubSpot

### Token Expiry — Tom's Salesforce Token Expires

Merge fires a webhook:
```json
{ "eventType": "USER_TOKEN_EXPIRED", "data": { "imsUserId": "usr_tom", "crmSlug": "salesforce", "reconnectUrl": "https://..." } }
```
eSign shows Tom an inline reconnect prompt. Tom clicks → goes through Merge Link again → new token stored. This is transparent to Jane, Dave, and all other users.

---

## 8. Feature 6 — Embeddable Document Field Canvas & Document Manifest

**Goal:** Users place CRM field placeholders on documents. The canvas produces a Document Manifest — the standard JSON describing what CRM data goes where.

### Who Uses the Canvas

| User | Product | Can Place CRM Fields? | Can Preview Live Data? |
|---|---|:---:|:---:|
| Tom Brady | DMS | ✅ Yes (his own Salesforce) | ✅ Yes |
| Tom Brady | eSign | ✅ Yes (Signer fields) | ✅ Yes |
| Amy Lee | eSign | ✅ Yes | ✅ Yes |
| Jane Park | Agreements | ✅ Yes (HubSpot fields only) | ✅ Yes (shared account) |
| Carol James | all | ✅ Yes (as ORG_USER when editing) | ✅ Yes |
| Dave Singh | eSign (Beta) | ✅ Yes | ✅ Yes |
| Mark/Lisa | — | ❌ Not document authors | ❌ No |

### Per-Product Canvas Behavior

**eSign — Tom creates an envelope template:**

Foxit eSign backend issues a `sessionToken` for Tom (ORG_USER, scopes: `canvas:write`, `resolve:execute`). eSign mounts:

```html
<ims-field-canvas
  session-token="{tomSessionToken}"
  org-id="org_acme_001"
  connector-id="conn_sf_acme_001"
  document-id="doc_envelope_template_001"
  page-width="612"
  page-height="792"
/>
```

Tom sees in the field picker sidebar (from Acme's field map):
- ✅ Signer First Name
- ✅ Signer Last Name
- ✅ Signer Email
- ✅ Company Name
- ❌ Deal Value (hidden — shows warning badge if dropped)

Tom drags "Signer First Name" → drops at position (120, 340) on page 1. Canvas fires:
```json
{
  "eventType": "manifest:updated",
  "manifest": {
    "manifestVersion": "1.0",
    "documentId": "doc_envelope_template_001",
    "tenantId": "tenant_foxit_abc123",
    "orgId": "org_acme_001",
    "connectors": [{ "connectorId": "conn_sf_acme_001", "crmSlug": "salesforce" }],
    "fields": [
      {
        "fieldId": "fld_001",
        "imsFieldKey": "contact.first_name",
        "displayLabel": "Signer First Name",
        "objectType": "Contact",
        "mergeFieldPath": "first_name",
        "resolutionMode": "USER_LINKED_ACCOUNT",
        "position": { "pageNumber": 1, "x": 120, "y": 340, "width": 180, "height": 24 },
        "required": true,
        "fallbackValue": ""
      }
    ]
  }
}
```
eSign saves this manifest JSON to its own database, attached to the template.

**Agreements — Jane creates a contract template:**

Jane's `sessionToken` has scope `resolve:execute` only (legal team doesn't need `canvas:write` if Agreements has its own field-picker UI). Foxit Agreements uses the headless API:

```typescript
// Agreements builds the manifest programmatically based on Jane's selections
const manifest: DocumentManifest = {
  manifestVersion: '1.0',
  documentId: 'doc_contract_001',
  connectors: [{ connectorId: 'conn_hs_acme_001', crmSlug: 'hubspot' }],
  fields: [
    { fieldId: 'fld_001', imsFieldKey: 'opportunity.name',       resolutionMode: 'ORG_LINKED_ACCOUNT', ... },
    { fieldId: 'fld_002', imsFieldKey: 'opportunity.amount',     resolutionMode: 'ORG_LINKED_ACCOUNT', ... },
    { fieldId: 'fld_003', imsFieldKey: 'opportunity.close_date', resolutionMode: 'ORG_LINKED_ACCOUNT', ... },
    { fieldId: 'fld_004', imsFieldKey: 'account.name',           resolutionMode: 'ORG_LINKED_ACCOUNT', ... }
  ]
}

// Validate before saving
const validation = await ims.manifests.validate(manifest)
// { valid: true, fieldCount: 4, warnings: [] }
```

Note: `resolutionMode: 'ORG_LINKED_ACCOUNT'` — all Jane's contract fields resolve from the shared HubSpot account, not her personal CRM.

---

## 9. Feature 7 — Runtime Data Merge (Resolve at Send Time)

**Goal:** When a document is sent/printed/executed, IMS fills all CRM placeholders with live data.

### Resolution Flow per Product

#### eSign — Tom Sends an Envelope

Tom clicks "Send" in eSign. eSign's backend calls IMS resolve:

```json
POST /api/v1/manifests/resolve
Authorization: Bearer {imsApiKey}   ← server-side, imsApiKey

{
  "manifest": { "...saved manifest from Step 6..." },
  "context": {
    "recordIds": {
      "Contact":     "sf_contact_abc123",
      "Account":     "sf_account_xyz789",
      "Opportunity": "sf_opp_deal_456"
    },
    "userAccountToken": "{tom_salesforce_account_token}",
    "connectorId": "conn_sf_acme_001"
  }
}
```

IMS resolves each field using Tom's personal Salesforce token and returns:
```json
{
  "resolvedManifest": {
    "fields": [
      { "fieldId": "fld_001", "resolvedValue": "Sarah",        "status": "RESOLVED",  "source": "salesforce", "cacheHit": false },
      { "fieldId": "fld_002", "resolvedValue": "Johnson",      "status": "RESOLVED",  "source": "salesforce", "cacheHit": false },
      { "fieldId": "fld_003", "resolvedValue": "sarah@acme.com","status": "RESOLVED",  "source": "salesforce", "cacheHit": false },
      { "fieldId": "fld_004", "resolvedValue": "Acme Corp",    "status": "RESOLVED",  "source": "salesforce", "cacheHit": true  }
    ]
  },
  "stats": { "fieldsTotal": 4, "fieldsResolved": 4, "fieldsFailed": 0, "cacheHits": 1, "latencyMs": 312 }
}
```
eSign renders the PDF with these values substituted in. IMS never touches the document file — it only returns the data.

#### Agreements — Jane Sends a Contract

Jane's contract uses `ORG_LINKED_ACCOUNT` resolution — the shared HubSpot token, not Jane's personal one.

```json
POST /api/v1/manifests/resolve
Authorization: Bearer {imsApiKey}

{
  "manifest": { "...Jane's contract manifest..." },
  "context": {
    "recordIds": {
      "Opportunity": "hs_opp_contract_789",
      "Account":     "hs_account_acme_001"
    },
    "orgAccountToken": "{acme_hubspot_shared_account_token}",
    "connectorId": "conn_hs_acme_001"
  }
}
```

Returns:
```json
{
  "fields": [
    { "fieldId": "fld_001", "resolvedValue": "Acme Corp Enterprise License 2026", "status": "RESOLVED" },
    { "fieldId": "fld_002", "resolvedValue": "$250,000.00",                       "status": "RESOLVED" },
    { "fieldId": "fld_003", "resolvedValue": "2026-12-31",                        "status": "RESOLVED" },
    { "fieldId": "fld_004", "resolvedValue": "Acme Corp",                         "status": "RESOLVED" }
  ]
}
```

Jane, Amy, or any other user sending a contract from Agreements gets the same resolved values — because they all use the shared ORG_LEVEL account.

### Resolution Error Scenarios

| Scenario | Who | What Happens |
|---|---|---|
| Tom's Salesforce token expired | eSign | Field returns `RESOLUTION_ERROR` + `reconnectUrl`; eSign shows inline "Reconnect Salesforce" banner |
| HubSpot shared account expired | Agreements | ALL Agreements users see errors; Carol must re-authenticate the ORG_LEVEL connector |
| Jane tries to resolve using Salesforce (not in allowedRoles) | Agreements | IMS returns `RESOLUTION_ERROR: CONNECTOR_ACCESS_DENIED` |
| CRM record deleted in Salesforce | eSign | Field returns `FALLBACK` with the `fallbackValue` defined in the field map (e.g., empty string) |
| DMS template used without Tom connecting Salesforce first | DMS | `RESOLUTION_ERROR: NO_USER_CONNECTION` with `reconnectUrl` |

### Preview Resolve (Before Send)

Tom can preview how his document will look before sending. eSign calls:
```
POST /api/v1/resolve/preview
```
Same as `/resolve` but no audit log entry is written. Tom sees a live preview of filled values without the resolve being counted/logged.

---

## 10. Feature 8 — Admin Management (Tenant & Org Admins, Role Map)

### 10.1 Sarah Assigns Mark as Tenant Admin

```json
POST /api/v1/tenants/tenant_foxit_abc123/admins
Authorization: Bearer {sarahApiKey}   ← TENANT_OWNER only
{
  "email": "mark@foxit.com",
  "externalUserId": "foxit_user_mark",
  "sendInvite": true,
  "inviteMessage": "Hi Mark, you now have IMS admin access."
}
```
→ Assignment created with `status: "PENDING"`. Mark receives email with invite link.

Mark clicks link → `POST /api/v1/invitations/{inviteToken}/accept` → Assignment becomes `ACTIVE`.

**What Mark can and cannot do after:**
- ✅ Create orgs for any Foxit customer
- ✅ Enable/disconnect connectors for any org
- ✅ Assign Org Admins for any org
- ✅ Configure Role Map
- ❌ Assign other Tenant Admins (only Sarah can)
- ❌ Rotate `imsApiKey` (only Sarah can)
- ❌ Transfer ownership (only Sarah can)

### 10.2 Lisa Assigns Carol as Acme Org Admin

```json
POST /api/v1/orgs/org_acme_001/admins
Authorization: Bearer {lisaApiKey}
{
  "email": "carol@acme.com",
  "externalUserId": "foxit_user_carol",
  "sendInvite": false   ← instant assignment (Carol's role auto-resolved from Role Map)
}
```
→ Assignment `status: "ACTIVE"` immediately. Carol now manages Acme's connectors.

**Alternative — Role Map handles this automatically:**
Foxit can skip explicit assignment entirely. When Carol's DMS admin panel issues an `orgToken` with `externalRole: "it_manager"`, IMS resolves this to `ORG_ADMIN` via the Role Map, so Carol gets full org admin permissions without any manual assignment step.

### 10.3 Role Map Configuration (Sarah or Mark)

The Role Map is the most powerful RBAC configuration. Foxit sets it once:

```json
PUT /api/v1/tenants/tenant_foxit_abc123/role-map
Authorization: Bearer {sarahOrMarkApiKey}
{
  "mappings": [
    { "externalRole": "platform_engineer", "imsRole": "TENANT_ADMIN" },
    { "externalRole": "csm_lead",          "imsRole": "TENANT_ADMIN" },
    { "externalRole": "it_manager",        "imsRole": "ORG_ADMIN"    },
    { "externalRole": "office_manager",    "imsRole": "ORG_ADMIN"    },
    { "externalRole": "sales_rep",         "imsRole": "ORG_USER"     },
    { "externalRole": "legal_team",        "imsRole": "ORG_USER"     },
    { "externalRole": "document_author",   "imsRole": "ORG_USER"     }
  ],
  "defaultRole": "ORG_USER",
  "allowOrgAdminSelfAssign": false
}
```

After this, Foxit's three products never need to manually assign roles in IMS. When any Foxit product issues a token with `externalRole: "it_manager"`, IMS resolves it to `ORG_ADMIN` automatically.

**Testing the Role Map:**
```json
POST /api/v1/tenants/tenant_foxit_abc123/role-map/test
{ "externalRole": "legal_team" }
→ { "resolvedTo": "ORG_USER", "scopes": ["connections:read","connections:write","resolve:execute","canvas:read","canvas:write"], "source": "ROLE_MAP" }
```

### 10.4 Ownership Transfer (Future)

Sarah wants to hand off IMS ownership to Mark before leaving:
1. Mark must already be an ACTIVE Tenant Admin
2. Sarah initiates: `POST /api/v1/tenants/tenant_foxit_abc123/transfer-ownership` with Mark's assignmentId
3. Mark accepts within 48 hours
4. Mark becomes TENANT_OWNER; Sarah is demoted to TENANT_ADMIN

---

## 11. Feature 9 — Token Issuance & Role Resolution

This feature underlies everything. Here is the complete token decision tree for each Foxit product scenario:

### Decision Tree

```
User opens a Foxit product
  │
  ├── Is the user a Foxit platform engineer or CSM? (TENANT-level admin)
  │     → Foxit backend uses imsApiKey directly
  │     → No token needed for server-side calls
  │
  ├── Is the user an Org Admin (IT manager, office manager)?
  │     → Foxit backend issues orgToken
  │         POST /api/v1/tokens/org-token
  │         { orgId, externalUserId, externalRole: "it_manager" }
  │         IMS resolves: "it_manager" → ORG_ADMIN
  │         Token valid 15 min, scoped to org_acme_001
  │     → orgToken used by: <ims-marketplace />, <ims-admin-portal />, connector settings UI
  │
  └── Is the user an end user (sales rep, legal team, document author)?
        → Foxit backend issues sessionToken
            POST /api/v1/tokens/user-session
            { orgId, externalUserId, externalRole: "sales_rep", scopes: [...] }
            IMS resolves: "sales_rep" → ORG_USER
            Token valid 15 min, scoped to user
        → sessionToken used by: <ims-user-connect />, <ims-field-canvas />, resolve endpoint
```

### Token Scope Matrix per Product

| Product | User | Token Type | Role Resolved | Scopes Granted |
|---|---|---|---|---|
| eSign | Tom (sales_rep) | sessionToken | ORG_USER | `connections:write`, `resolve:execute`, `canvas:write` |
| eSign | Carol (it_manager) | orgToken | ORG_ADMIN | `connectors:write`, `field-maps:write` |
| DMS | Tom (sales_rep) | sessionToken | ORG_USER | `canvas:write`, `resolve:execute` |
| DMS | Alex (document_author) | sessionToken | ORG_USER | `canvas:write`, `resolve:execute` |
| DMS | Carol (it_manager) | orgToken | ORG_ADMIN | `connectors:read`, `field-maps:write` |
| Agreements | Jane (legal_team) | sessionToken | ORG_USER | `resolve:execute` |
| Agreements | Sam (contracts_lead) | sessionToken | ORG_USER | `resolve:execute` |
| Agreements | Priya (it_manager, Gamma) | orgToken | ORG_ADMIN | `connectors:write`, `field-maps:write` |

---

## 12. Feature 10 — Webhook Events

**Goal:** IMS notifies Foxit's backend in real-time when key events occur.

### Setup (Sarah or Mark, one-time)

```json
POST /api/v1/webhooks
Authorization: Bearer {sarahApiKey}
{
  "url":    "https://integrations.foxit.com/ims/events",
  "secret": "whsec_foxit_signing_secret_xxxxxxx",
  "events": ["*"]
}
```

### Events Foxit Receives and What Each Product Does With Them

| Event | Triggered By | What Foxit Does |
|---|---|---|
| `USER_CONNECTED` | Tom/Amy connects Salesforce | eSign marks user CRM as connected; shows green indicator in UI |
| `USER_DISCONNECTED` | Carol disconnects a connector | All 3 products disable CRM field insertion for affected users |
| `USER_TOKEN_EXPIRED` | Tom's Salesforce token expires | eSign shows "Reconnect Salesforce" banner inline in Tom's editor |
| `IMS_CONNECTOR_ENABLED` | Carol enables HubSpot | Agreements shows "HubSpot connected" in org settings |
| `IMS_CONNECTOR_DISCONNECTED` | Any admin disconnects | All products disable CRM features for that org |
| `IMS_CONNECTOR_SYNC_COMPLETED` | Nightly Salesforce sync finishes | DMS caches field list; surface "last synced X min ago" |
| `IMS_CONNECTOR_ERROR` | Merge reports sync failure | Foxit alerts Carol via email; shows error badge in admin panel |
| `ADMIN_ASSIGNED` | Sarah assigns Mark | Foxit's internal audit log records new IMS admin |
| `ADMIN_REVOKED` | Sarah revokes a Tenant Admin | Foxit invalidates any cached tokens for that user |

### Webhook Security

Each event is signed:
```
X-IMS-Signature: sha256=<hmac>
```
Foxit's webhook handler verifies:
```typescript
import { verifyWebhookSignature } from '@fusion/ims-sdk'

app.post('/ims/events', (req, res) => {
  const valid = verifyWebhookSignature({
    rawBody:   req.rawBody,
    signature: req.headers['x-ims-signature'],
    secret:    process.env.IMS_WEBHOOK_SECRET,
  })
  if (!valid) return res.sendStatus(401)
  // Route to correct Foxit product handler
  const { eventType, orgId, data } = req.body
  ...
})
```

---

## 13. Feature 11 — Audit Logs

**Goal:** Every CRM data access is logged. Admins can see who resolved what, when, and from which CRM.

### Who Can Query What

| User | Can Query | Scope |
|---|---|---|
| Sarah (TENANT_OWNER) | `GET /api/v1/audit-logs` | All orgs — every resolve, connect, disconnect, admin change across all Foxit products |
| Mark/Lisa (TENANT_ADMIN) | `GET /api/v1/audit-logs` | All orgs |
| Carol (ORG_ADMIN, Acme) | `GET /api/v1/orgs/org_acme_001/resolve-audits` | Acme Corp only |
| Dave (ORG_ADMIN, Beta) | `GET /api/v1/orgs/org_beta_002/resolve-audits` | Beta Inc only |
| Tom/Jane/Amy (ORG_USER) | ❌ No access | Cannot query audit logs |

### Sample Audit Entries per Product

**eSign — Tom resolves a signing envelope:**
```json
{
  "auditId":       "aud_001",
  "action":        "RESOLVE",
  "imsUserId":     "usr_tom",
  "orgId":         "org_acme_001",
  "crmSlug":       "salesforce",
  "documentId":    "doc_envelope_001",
  "fieldsTotal":   4,
  "fieldsResolved":4,
  "fieldsFailed":  0,
  "cacheHits":     1,
  "latencyMs":     312,
  "createdAt":     "2026-05-16T09:30:00Z"
}
```

**Agreements — Jane sends a contract:**
```json
{
  "action":        "RESOLVE",
  "imsUserId":     "usr_jane",
  "orgId":         "org_acme_001",
  "crmSlug":       "hubspot",
  "documentId":    "doc_contract_001",
  "fieldsTotal":   4,
  "fieldsResolved":4,
  "fieldsFailed":  0,
  "latencyMs":     198
}
```

**Carol queries Acme's audit log:**
```
GET /api/v1/orgs/org_acme_001/resolve-audits?limit=50
Authorization: Bearer {carolOrgToken}
```
Carol sees: Tom's 12 resolves today, Amy's 3, Jane's 1. She can see that Tom had 2 failed fields at 14:00 (token expired), resolved after he reconnected.

**Mark queries all resolves across all orgs (for SLA reporting):**
```
GET /api/v1/audit-logs?from=2026-05-01&to=2026-05-16&action=RESOLVE
Authorization: Bearer {markApiKey}
```
Returns all resolve events for all Foxit customer orgs combined — useful for Foxit's own SLA and usage dashboards.

---

## 14. Complete User × Feature Summary

The table below shows every user in the Foxit scenario against every IMS feature:

| Feature | Sarah (T.Owner) | Mark/Lisa (T.Admin) | Carol (Org Admin, Acme) | Dave (Org Admin, Beta) | Tom (ORG_USER, eSign/DMS) | Jane (ORG_USER, Agreements) | Amy (ORG_USER, eSign) |
|---|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| **F1: Browse Connector Marketplace** | ✅ All orgs | ✅ All orgs | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F2: Enable Connector** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F2: Configure Connector Settings** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F2: Initiate ORG_LEVEL OAuth (Merge Link)** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F2: Trigger Manual Sync** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F3: Disconnect Connector (preview)** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F3: Disconnect Connector (execute)** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F4: View Field Map** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F4: Create/Update Field Map** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F4: View Version History / Rollback** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F4: Export/Import Field Map** | ✅ Any org | ✅ Any org (cross-org) | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F5: Connect Personal CRM (USER_LEVEL)** | ✅ | ✅ | ✅ (as user too) | ✅ | ✅ Salesforce | ❌ (uses ORG_LEVEL HubSpot) | ✅ Salesforce |
| **F5: Disconnect Personal CRM** | ✅ | ✅ | ✅ | ✅ | ✅ (own) | ❌ | ✅ (own) |
| **F5: Get Reconnect Link (expired token)** | ✅ | ✅ | ✅ | ✅ | ✅ (own) | ❌ N/A | ✅ (own) |
| **F6: Place Fields on Canvas (eSign)** | ✅ | ❌ not doc authors | ✅ | ❌ | ✅ | ❌ | ✅ |
| **F6: Place Fields on Canvas (DMS)** | ✅ | ❌ | ✅ | ❌ | ✅ | ❌ | ❌ |
| **F6: Place Fields on Canvas (Agreements)** | ✅ | ❌ | ✅ | ❌ | ❌ | ✅ | ❌ |
| **F6: Validate Manifest (API)** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| **F7: Resolve (live CRM data at send time)** | ✅ | ✅ | ✅ | ✅ | ✅ Salesforce/USER | ✅ HubSpot/ORG | ✅ Salesforce/USER |
| **F7: Preview Resolve (no audit)** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| **F8: Assign Tenant Admin** | ✅ Only Sarah | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **F8: Assign Org Admin** | ✅ Any org | ✅ Any org | ✅ Acme (if self-assign=true) | ✅ Beta (if self-assign=true) | ❌ | ❌ | ❌ |
| **F8: Configure Role Map** | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **F8: Transfer Ownership** | ✅ Only Sarah | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **F8: Suspend / Revoke Admin** | ✅ (any level) | ✅ (Org Admins only) | ❌ | ❌ | ❌ | ❌ | ❌ |
| **F9: Issue orgToken** | ✅ Any org | ✅ Any org | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |
| **F9: Issue sessionToken** | ✅ | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ |
| **F9: Rotate imsApiKey** | ✅ Only Sarah | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **F10: Register/manage Webhooks** | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **F10: Receive Webhook Events** | ✅ (Foxit backend) | ✅ (Foxit backend) | ❌ | ❌ | ❌ | ❌ | ❌ |
| **F11: Query tenant-wide Audit Logs** | ✅ All orgs | ✅ All orgs | ❌ | ❌ | ❌ | ❌ | ❌ |
| **F11: Query org-level Audit Logs** | ✅ | ✅ | ✅ Acme only | ✅ Beta only | ❌ | ❌ | ❌ |

---

## 15. Cross-Product Data Isolation Rules

Since all three Foxit products share one IMS tenant and one org per customer, these isolation guarantees apply:

| Rule | Example |
|---|---|
| Tom's Salesforce data never crosses to Jane | Jane's resolve always uses HubSpot ORG_LEVEL; Tom's USER_LEVEL token is never used for her resolves |
| Acme cannot see Beta's connectors or field maps | All queries are scoped by `tenantId + orgId`; Carol cannot access Beta's data even with a valid orgToken |
| Carol cannot see other Acme users' CRM tokens | `mergeAccountToken` is never returned by any API; Carol can see that Tom is connected but not his token |
| Foxit backend (imsApiKey) can see all data | Intentional — Foxit's servers orchestrate token issuance and resolve calls on behalf of users |
| HubSpot shared data visible to all Agreements users | By design for ORG_LEVEL — Jane and Sam both see the same Acme HubSpot data (same `account_token`) |
| Beta's Pipedrive is not visible in Acme's field map | Connector catalog respects org isolation; Acme's catalog response doesn't include Beta's connectors |
