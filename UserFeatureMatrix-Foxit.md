# Foxit × IMS — User × Feature Coverage Matrix

**PRD Reference:** Plan & Scope v1.2  
**Date:** 2026-05-16  
**Purpose:** End-to-end walkthrough showing exactly how every IMS feature works for a real tenant — Foxit — across its three products: **eSign**, **DMS**, and **Agreements**. Each feature section shows which user can do what, the exact credential they use, the API call they make, and what happens when someone tries something they are not allowed to do.

---

## How to Read This Document

| Icon | Meaning |
|---|---|
| ✅ | Allowed — the operation succeeds |
| ❌ | Blocked — IMS returns an HTTP error |
| ⚠️ | Partial — allowed but with conditions or limitations |
| 🔲 | Not Applicable — the feature has no meaning for this user in this context |

Every API example uses real IDs defined in the setup below. The same IDs appear consistently across all features so you can trace a single user's journey end-to-end.

---

## Part 1 — Foxit Tenant Setup

### 1.1 Who Foxit Is

Foxit is a document software company. It registers once with IMS as a **single tenant** and uses that one IMS tenancy to power three different products:

| Foxit Product | What it does | CRM use case |
|---|---|---|
| **Foxit eSign** | Send documents for electronic signature | Each sales rep prepopulates the signer's name, email, and deal value from their own Salesforce account |
| **Foxit DMS** | Document management and collaboration | Editors fill document templates with company-wide contact and account data from a shared HubSpot |
| **Foxit Agreements** | Contract lifecycle management | Contract authors pull contact fields from their own Pipedrive deals, and company fields from a shared HubSpot |

Foxit does not build separate CRM integrations for each product. One IMS tenant, one `imsApiKey`, one Role Map — shared across all three.

---

### 1.2 Tenant Registration

When Foxit's Head of Platform Integrations (**Sarah Chen**) first onboarded:

```http
POST https://api.ims.io/api/v1/tenants
Content-Type: application/json

{
  "name": "Foxit Software",
  "contactEmail": "integrations@foxit.com",
  "webhookUrl": "https://platform.foxit.com/ims/webhooks",
  "webhookSecret": "whsec_foxit_signing_secret_abc123",
  "allowedOrigins": [
    "https://esign.foxit.com",
    "https://dms.foxit.com",
    "https://agreements.foxit.com"
  ],
  "allowedCrmSlugs": ["salesforce", "hubspot", "pipedrive"]
}
```

**Response:**
```json
{
  "tenantId": "tenant_foxit_001",
  "name": "Foxit Software",
  "imsApiKey": "ims_live_foxit_xxxxxxxxxxxxxxxxxxxx",
  "createdAt": "2026-04-01T09:00:00Z"
}
```

Sarah is now **Tenant Owner**. The `imsApiKey` is stored server-side in Foxit's secrets vault. It is never sent to any browser.

---

### 1.3 Entity Tree

```
IMS Tenant: Foxit Software  (tenant_foxit_001)
│
├── Tenant Owner:  Sarah Chen        (Foxit, Head of Platform Integrations)
├── Tenant Admin:  Mark Rivera       (Foxit, Integration Manager)
│
├── Org: Acme Corp         (org_acme_001)       ← eSign customer
│   ├── Org Admin:  Carol Ng         (Acme, IT Admin)
│   └── Org User:   Tom Walsh        (Acme, Sales Rep — has USER_LEVEL Salesforce)
│
├── Org: GlobalTech        (org_globaltech_002) ← DMS customer
│   ├── Org Admin:  Dave Patel       (GlobalTech, Account Manager)
│   └── Org User:   Jane Okafor     (GlobalTech, Doc Editor — shares ORG_LEVEL HubSpot)
│
└── Org: LexCorp           (org_lexcorp_003)    ← Agreements customer
    ├── Org Admin:  Lisa Park        (LexCorp, IT Admin)
    └── Org User:   Amy Chen        (LexCorp, Sales Rep — USER_LEVEL Pipedrive + ORG_LEVEL HubSpot)
```

> **Note:** LexCorp / Lisa / Amy are referenced in feature explanations to illustrate the mixed-mode (USER_LEVEL + ORG_LEVEL on the same org) scenario. The per-user detail tables focus on the six primary users.

---

### 1.4 Six Primary Users

| # | Name | Title | Foxit Role String | IMS Role (resolved) | Credential |
|---|---|---|---|---|---|
| 1 | **Sarah Chen** | Head of Platform Integrations | *(Tenant Owner — set at registration)* | `TENANT_OWNER` | `imsApiKey` bearer (server-side) |
| 2 | **Mark Rivera** | Integration Manager | `integration_manager` | `TENANT_ADMIN` | `imsApiKey` bearer (server-side via Role Map) |
| 3 | **Carol Ng** | IT Admin, Acme Corp | `it_admin` | `ORG_ADMIN` for `org_acme_001` | `orgToken` (JWT, 15 min) |
| 4 | **Dave Patel** | Account Manager, GlobalTech | `account_manager` | `ORG_ADMIN` for `org_globaltech_002` | `orgToken` (JWT, 15 min) |
| 5 | **Tom Walsh** | Sales Rep, Acme Corp | `sales_rep` | `ORG_USER` in `org_acme_001` | `sessionToken` (JWT, 15 min) |
| 6 | **Jane Okafor** | Doc Editor, GlobalTech | `doc_editor` | `ORG_USER` in `org_globaltech_002` | `sessionToken` (JWT, 15 min) |

---

### 1.5 Role Map (configured by Sarah, day one)

```json
PUT /api/v1/tenants/tenant_foxit_001/role-map
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "mappings": [
    { "externalRole": "integration_manager", "imsRole": "TENANT_ADMIN" },
    { "externalRole": "it_admin",            "imsRole": "ORG_ADMIN" },
    { "externalRole": "account_manager",     "imsRole": "ORG_ADMIN" },
    { "externalRole": "sales_rep",           "imsRole": "ORG_USER" },
    { "externalRole": "doc_editor",          "imsRole": "ORG_USER" }
  ],
  "defaultRole": "ORG_USER",
  "allowOrgAdminSelfAssign": false
}
```

**How this works at runtime:** When Foxit's backend calls `POST /api/v1/tokens/org-token` with `externalRole: "it_admin"`, IMS looks up this map, resolves `it_admin → ORG_ADMIN`, and issues a JWT with `imsRole: "ORG_ADMIN"` and the appropriate scope claims. Foxit never maintains a separate IMS user list; its own role system is the source of truth.

---

### 1.6 CRM Connectors Enabled Per Org

| Org | Product | CRM | connectorId | connectionMode | enabledObjects | resolutionMode on fields |
|---|---|---|---|---|---|---|
| Acme Corp | eSign | Salesforce | `conn_sf_acme` | `USER_LEVEL` | Contact, Opportunity, Account | `USER_LINKED_ACCOUNT` |
| GlobalTech | DMS | HubSpot | `conn_hs_globaltech` | `ORG_LEVEL` | Contact, Account, Opportunity | `ORG_LINKED_ACCOUNT` |
| LexCorp | Agreements | Pipedrive | `conn_pd_lexcorp` | `USER_LEVEL` | Contact, Opportunity | `USER_LINKED_ACCOUNT` |
| LexCorp | Agreements | HubSpot | `conn_hs_lexcorp` | `ORG_LEVEL` | Contact, Account | `ORG_LINKED_ACCOUNT` |

**Why USER_LEVEL for eSign?**
Each sales rep at Acme has their own Salesforce account. When Tom sends a contract to his contact "Sarah Johnson at Globex Corp," the system pulls Sarah's details from *Tom's* Salesforce — not from a shared pool. No other rep's contacts appear in Tom's canvas. This requires each user to authenticate individually via Merge Link.

**Why ORG_LEVEL for DMS?**
GlobalTech's HubSpot is managed centrally by the IT team. All editors at GlobalTech pull from the same company-wide CRM. Dave (Org Admin) authenticated once during connector setup; every subsequent resolve uses that shared `account_token`. No individual user OAuth is needed or possible.

**Why both modes for Agreements (LexCorp)?**
Amy (a sales rep at LexCorp) uses *her own* Pipedrive for deal-specific fields (`opportunity.amount`, `contact.email`) — user-level. But company and account-level fields are pulled from the shared HubSpot that LexCorp's IT admin connected — org-level. A single document manifest can contain fields with `resolutionMode: "USER_LINKED_ACCOUNT"` (Pipedrive fields) and `resolutionMode: "ORG_LINKED_ACCOUNT"` (HubSpot fields) side by side.

---

### 1.7 Token Summary (who gets what token and how)

| User | Token type | Issued by | Foxit backend call | JWT claims |
|---|---|---|---|---|
| Sarah | `imsApiKey` | Set at registration | N/A — uses raw key | Role enforced server-side |
| Mark | `imsApiKey` | Set at registration | N/A — uses raw key | TENANT_ADMIN checked via Role Map at assignment |
| Carol | `orgToken` | Foxit eSign backend | `POST /tokens/org-token` with `externalRole: "it_admin"` | `imsRole: ORG_ADMIN, orgId: org_acme_001` |
| Dave | `orgToken` | Foxit DMS backend | `POST /tokens/org-token` with `externalRole: "account_manager"` | `imsRole: ORG_ADMIN, orgId: org_globaltech_002` |
| Tom | `sessionToken` | Foxit eSign backend | `POST /tokens/user-session` with `externalRole: "sales_rep"` | `imsRole: ORG_USER, orgId: org_acme_001, imsUserId: usr_tom_001` |
| Jane | `sessionToken` | Foxit DMS backend | `POST /tokens/user-session` with `externalRole: "doc_editor"` | `imsRole: ORG_USER, orgId: org_globaltech_002, imsUserId: usr_jane_002` |

---

## Part 2 — Feature Walkthroughs

---

### Feature 1 — Embeddable Connector Marketplace

**PRD §4.1 · FR-1.1 through FR-1.7**

**What it does:** Foxit embeds `<ims-marketplace />` (or builds its own UI using `GET /api/v1/connectors`) inside its admin settings area. Org Admins browse available CRM connectors, see which are already enabled for their org, and initiate connector setup. The marketplace only shows connectors from Foxit's `allowedCrmSlugs: ["salesforce", "hubspot", "pipedrive"]` — IMS filters out all other CRMs automatically (FR-1.6).

**Minimum role required:** `ORG_ADMIN` (to see org status badges and initiate setup); Org Users cannot access the marketplace.

---

#### 1a — Sarah Chen (Tenant Owner)

✅ **Full access — server-side, all orgs**

Sarah calls the catalog API with the raw `imsApiKey`. Because she is Tenant Owner she can query any org's connector list.

```http
GET /api/v1/connectors?limit=50
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx
```

```json
{
  "data": [
    { "crmSlug": "salesforce", "crmName": "Salesforce", "tier": "enterprise",
      "supportedObjects": ["Contact","Account","Lead","Opportunity","Stage","Note","Task"],
      "authMethod": "oauth2" },
    { "crmSlug": "hubspot",    "crmName": "HubSpot",    "tier": "enterprise",
      "supportedObjects": ["Contact","Account","Opportunity","Note","Task"],
      "authMethod": "oauth2" },
    { "crmSlug": "pipedrive",  "crmName": "Pipedrive",  "tier": "mid-market",
      "supportedObjects": ["Contact","Account","Lead","Opportunity"],
      "authMethod": "oauth2" }
  ],
  "hasMore": false
}
```

Only 3 connectors appear — IMS enforces `allowedCrmSlugs`. Microsoft Dynamics, Zoho, Copper etc. are invisible. Sarah can also check which connectors are enabled for any org:

```http
GET /api/v1/orgs/org_acme_001/connectors?status=ACTIVE
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx
```

---

#### 1b — Mark Rivera (Tenant Admin)

✅ **Full access — same as Tenant Owner for catalog browsing**

Mark uses the same `imsApiKey` (shared server-side secret). He gets identical catalog results. This is the typical day-to-day flow: Mark manages connectors across all of Foxit's customer orgs without needing to involve Sarah.

---

#### 1c — Carol Ng (Org Admin, Acme Corp / eSign)

✅ **Allowed — org-scoped via orgToken + marketplace component**

Foxit eSign's admin settings page mounts:

```html
<ims-marketplace
  org-token="eyJ..."
  tenant-id="tenant_foxit_001"
  org-id="org_acme_001"
></ims-marketplace>
```

Carol sees only Salesforce, HubSpot, and Pipedrive (Foxit's allowed slugs). Salesforce shows an **"Active"** badge because she already enabled it. HubSpot shows **"Not Enabled"**. The component calls internally:

```http
GET /api/v1/connectors
Authorization: Bearer eyJ...carolOrgToken...
X-IMS-Tenant-Id: tenant_foxit_001
```

Carol can click **"Set Up"** on HubSpot to initiate connector setup (handled in Feature 2). She cannot see connectors from other orgs — GlobalTech's HubSpot is invisible to her.

---

#### 1d — Dave Patel (Org Admin, GlobalTech / DMS)

✅ **Allowed — org-scoped, GlobalTech view**

Dave's marketplace shows HubSpot as **"Active"** and Salesforce and Pipedrive as **"Not Enabled"**. His token is scoped to `org_globaltech_002` — he has no visibility into Acme Corp.

---

#### 1e — Tom Walsh (Org User, Acme Corp / eSign)

❌ **Blocked — Org Users cannot view the marketplace**

Tom is a sales rep. When he opens eSign, his session token carries `imsRole: ORG_USER`. If Foxit's frontend inadvertently tries to mount `<ims-marketplace />` with his token:

```json
{
  "error": {
    "code": "FORBIDDEN",
    "message": "Marketplace access requires ORG_ADMIN or higher. Caller has role ORG_USER.",
    "requestId": "req_001"
  }
}
```

**HTTP 403.** Tom never sees a CRM connector list — he goes straight to using the field canvas (Feature 6).

---

#### 1f — Jane Okafor (Org User, GlobalTech / DMS)

❌ **Blocked — same reason as Tom**

Jane's `doc_editor` role maps to `ORG_USER`. The marketplace is not accessible to her.

---

### Feature 2 — Admin Connector Enable, Connect & Settings Management

**PRD §4.2 · FR-2.1 through FR-2.8**

**What it does:** Org Admins enable a CRM connector for their org. For `USER_LEVEL` connectors the connector becomes `ACTIVE` immediately and users connect individually later (Feature 5). For `ORG_LEVEL` connectors, the admin completes a Merge Link OAuth flow as part of setup — the resulting shared `account_token` is stored encrypted and used for all resolve calls in that org.

**Minimum role required:** `ORG_ADMIN`

---

#### Setup A — Carol enables Salesforce (USER_LEVEL) for Acme Corp / eSign

Carol opens the admin panel in Foxit eSign. Her browser holds an `orgToken` with `imsRole: ORG_ADMIN`. She clicks "Enable" on Salesforce in the marketplace.

**Foxit eSign's backend sends:**

```http
POST /api/v1/orgs/org_acme_001/connectors
Authorization: Bearer eyJ...carolOrgToken...
X-IMS-Tenant-Id: tenant_foxit_001
Content-Type: application/json

{
  "crmSlug": "salesforce",
  "connectionMode": "USER_LEVEL",
  "enabledObjects": ["Contact", "Account", "Opportunity"],
  "syncFrequency": "DAILY",
  "allowedRoles": ["sales_rep", "account_manager"]
}
```

**IMS Response 201:**
```json
{
  "connectorId": "conn_sf_acme",
  "orgId": "org_acme_001",
  "crmSlug": "salesforce",
  "connectionMode": "USER_LEVEL",
  "status": "ACTIVE",
  "enabledObjects": ["Contact", "Account", "Opportunity"],
  "syncFrequency": "DAILY",
  "allowedRoles": ["sales_rep", "account_manager"],
  "createdAt": "2026-05-01T10:00:00Z"
}
```

`status: "ACTIVE"` immediately — no admin OAuth needed for USER_LEVEL. Users will each go through Merge Link individually. The `allowedRoles` field means only Foxit users with `sales_rep` or `account_manager` roles will have this connector appear in their canvas.

---

#### Setup B — Dave enables HubSpot (ORG_LEVEL) for GlobalTech / DMS

For ORG_LEVEL, Dave must complete a Merge Link OAuth flow himself. This is a two-step process.

**Step 1 — Enable the connector:**

```http
POST /api/v1/orgs/org_globaltech_002/connectors
Authorization: Bearer eyJ...daveOrgToken...
X-IMS-Tenant-Id: tenant_foxit_001
Content-Type: application/json

{
  "crmSlug": "hubspot",
  "connectionMode": "ORG_LEVEL",
  "enabledObjects": ["Contact", "Account", "Opportunity"],
  "syncFrequency": "DAILY"
}
```

**IMS Response 201:**
```json
{
  "connectorId": "conn_hs_globaltech",
  "status": "PENDING_AUTH",
  "connectionMode": "ORG_LEVEL",
  "message": "Call POST /api/v1/merge/link-token/org to start the HubSpot OAuth flow."
}
```

Status is `PENDING_AUTH` — the connector is registered but not yet authorized.

**Step 2 — Get the Merge Link token and complete OAuth:**

```http
POST /api/v1/merge/link-token/org
Authorization: Bearer eyJ...daveOrgToken...

{
  "orgId": "org_globaltech_002",
  "connectorId": "conn_hs_globaltech",
  "crmSlug": "hubspot",
  "linkExpiryMinutes": 30
}
```

**IMS Response 200:**
```json
{
  "linkToken": "lt_merge_xxxxxxxxxxxxxx",
  "expiresAt": "2026-05-01T10:30:00Z",
  "mergePublicKey": "pk_merge_foxit",
  "instructions": "Mount Merge Link in your UI using this linkToken. On success, IMS will receive the account_token and set connector status to ACTIVE."
}
```

Foxit DMS mounts the Merge Link component in Dave's browser using `lt_merge_xxxxxxxxxxxxxx`. Dave clicks through HubSpot's OAuth screen, authenticating with GlobalTech's HubSpot admin account. Merge Link calls back IMS directly. IMS stores the `account_token` encrypted (AES-256-GCM). The connector status changes to `ACTIVE`. An `IMS_CONNECTOR_ENABLED` webhook fires to `https://platform.foxit.com/ims/webhooks`.

**From this moment:** Every resolve call in `org_globaltech_002` for HubSpot fields uses Dave's shared OAuth token — Jane never needs to connect anything.

---

#### Feature 2 — Per-user breakdown

| User | Status | Notes |
|---|---|---|
| Sarah (Owner) | ✅ | Can enable connectors for any org using `imsApiKey` |
| Mark (T-Admin) | ✅ | Manages connectors across all orgs day-to-day |
| Carol (O-Admin, Acme) | ✅ | Acme only — `orgToken` JWT org claim enforces isolation |
| Dave (O-Admin, GlobalTech) | ✅ | GlobalTech only — also handles ORG_LEVEL re-auth |
| Tom (O-User) | ❌ 403 | `ORG_USER` has no `connectors:write` scope |
| Jane (O-User) | ❌ 403 | Same — cannot manage connectors |

**Isolation check — Carol tries to update GlobalTech's connector:**
```http
PATCH /api/v1/orgs/org_globaltech_002/connectors/conn_hs_globaltech
Authorization: Bearer eyJ...carolOrgToken... (scoped to org_acme_001)
```
```json
{ "error": { "code": "FORBIDDEN", "message": "Token is scoped to org_acme_001. Cannot access org_globaltech_002.", "requestId": "req_002" } }
```

---

### Feature 3 — Admin Connector Disconnect

**PRD §4.3 · FR-3.1 through FR-3.5**

**What it does:** Org Admins can disconnect a CRM connector for their org. The disconnect is destructive: the Merge linked account is deleted, the connector is marked `DISCONNECTED`, all user connections for that CRM in the org are revoked (FR-3.3), and an `IMS_CONNECTOR_DISCONNECTED` webhook fires. Field mappings are retained in `PAUSED` state for reconnect without reconfiguration (FR-3.4). Cached CRM data is purged within 24 hours (FR-3.5).

**Minimum role required:** `ORG_ADMIN`

---

#### Scenario: Carol wants to disconnect Salesforce from Acme Corp

Carol first runs a **preview** (`force=false`) to understand the impact:

```http
DELETE /api/v1/orgs/org_acme_001/connectors/conn_sf_acme?force=false
Authorization: Bearer eyJ...carolOrgToken...
```

**Response 200:**
```json
{
  "wouldDisconnect": {
    "orgConnector": "conn_sf_acme",
    "userConnectionCount": 8,
    "pausedFieldMaps": 1
  },
  "message": "8 user Salesforce connections would be revoked. 1 field map would be paused. Pass ?force=true to confirm."
}
```

Carol sees 8 of her sales reps (including Tom) would lose their Salesforce connection. She confirms:

```http
DELETE /api/v1/orgs/org_acme_001/connectors/conn_sf_acme?force=true
Authorization: Bearer eyJ...carolOrgToken...
```

**Response 200:**
```json
{
  "connectorId": "conn_sf_acme",
  "status": "DISCONNECTED",
  "userConnectionsRevoked": 8,
  "fieldMapsPaused": 1,
  "disconnectedAt": "2026-05-10T14:00:00Z"
}
```

**What happens to Tom:** His `mergeAccountToken` is deleted. His next canvas session immediately shows a reconnect prompt (FR-5.9): *"Your Salesforce connection has been removed by your administrator."* The field map (`fm_sf_acme`) moves to `PAUSED` — when Carol reconnects Salesforce, fields are restored without manual reconfiguration.

**Webhook fired to Foxit:**
```json
{
  "eventType": "IMS_CONNECTOR_DISCONNECTED",
  "tenantId": "tenant_foxit_001",
  "orgId": "org_acme_001",
  "data": { "connectorId": "conn_sf_acme", "crmSlug": "salesforce", "userConnectionsRevoked": 8 }
}
```

---

#### Feature 3 — Per-user breakdown

| User | Status | Notes |
|---|---|---|
| Sarah (Owner) | ✅ | Can disconnect any connector in any org |
| Mark (T-Admin) | ✅ | Can disconnect any connector in any org |
| Carol (O-Admin, Acme) | ✅ | Acme connectors only — preview + execute both available |
| Dave (O-Admin, GlobalTech) | ✅ | GlobalTech connectors only |
| Tom (O-User) | ❌ 403 | `ORG_USER` cannot disconnect |
| Jane (O-User) | ❌ 403 | `ORG_USER` cannot disconnect |

---

### Feature 4 — Admin Field Naming and Mapping Management

**PRD §4.4 · FR-4.1 through FR-4.7**

**What it does:** Org Admins define which Merge Common Model fields are exposed to their users, what those fields are called in the UI, and which are required or hidden. This is the "translation layer" between raw Merge field paths (`contact.first_name`) and the labels users see in the field picker (`"Recipient First Name"`). Field maps are versioned — admins can view history and roll back (FR-4.6). Changes take effect immediately for new document sessions (FR-4.5).

**Three-layer model (PRD §4.4.2):**
```
Layer 1: Merge Common Model  →  e.g. contact.first_name  (Merge normalizes from Salesforce)
             ↓
Layer 2: IMS Org Field Map   →  admin renames to "Recipient First Name", hides probability
             ↓
Layer 3: Document Manifest   →  field placed at x:120.5, y:340.2 on page 1
```

**Minimum role required:** `ORG_ADMIN`

---

#### Scenario A: Carol configures the eSign field map for Salesforce at Acme Corp

```http
PUT /api/v1/orgs/org_acme_001/connectors/conn_sf_acme/field-map
Authorization: Bearer eyJ...carolOrgToken...
Content-Type: application/json

{
  "groups": [
    { "groupId": "grp_recipient", "label": "Recipient Details" },
    { "groupId": "grp_deal",      "label": "Deal Details" }
  ],
  "fields": [
    {
      "imsFieldKey": "contact.first_name",
      "displayLabel": "Recipient First Name",
      "groupId": "grp_recipient",
      "visible": true,
      "required": true,
      "fallbackValue": ""
    },
    {
      "imsFieldKey": "contact.last_name",
      "displayLabel": "Recipient Last Name",
      "groupId": "grp_recipient",
      "visible": true,
      "required": true,
      "fallbackValue": ""
    },
    {
      "imsFieldKey": "contact.email_addresses",
      "displayLabel": "Recipient Email",
      "groupId": "grp_recipient",
      "visible": true,
      "required": true,
      "fallbackValue": ""
    },
    {
      "imsFieldKey": "opportunity.amount",
      "displayLabel": "Deal Value",
      "groupId": "grp_deal",
      "visible": true,
      "required": false,
      "fallbackValue": "0.00"
    },
    {
      "imsFieldKey": "opportunity.close_date",
      "displayLabel": "Agreement Date",
      "groupId": "grp_deal",
      "visible": true,
      "required": false,
      "fallbackValue": ""
    },
    {
      "imsFieldKey": "opportunity.probability",
      "displayLabel": "Win Probability",
      "groupId": "grp_deal",
      "visible": false,
      "required": false,
      "fallbackValue": ""
    }
  ]
}
```

**Result:** `opportunity.probability` is hidden (`visible: false`). When Tom opens the field canvas, he will not see "Win Probability" in his sidebar. If a manifest already contains that field, the canvas shows a warning badge (FR-6.7). The field map is saved as **version 1** with Carol's email and a timestamp recorded.

---

#### Scenario B: Dave configures the DMS field map for HubSpot at GlobalTech

GlobalTech's DMS use case is document headers and company info — not deal-specific fields:

```http
PUT /api/v1/orgs/org_globaltech_002/connectors/conn_hs_globaltech/field-map
Authorization: Bearer eyJ...daveOrgToken...

{
  "groups": [
    { "groupId": "grp_client",   "label": "Client Information" },
    { "groupId": "grp_company",  "label": "Company Details" }
  ],
  "fields": [
    { "imsFieldKey": "contact.first_name",          "displayLabel": "Client First Name",  "groupId": "grp_client",  "visible": true,  "required": true,  "fallbackValue": "" },
    { "imsFieldKey": "contact.last_name",           "displayLabel": "Client Last Name",   "groupId": "grp_client",  "visible": true,  "required": true,  "fallbackValue": "" },
    { "imsFieldKey": "contact.email_addresses",     "displayLabel": "Client Email",       "groupId": "grp_client",  "visible": true,  "required": false, "fallbackValue": "" },
    { "imsFieldKey": "account.name",                "displayLabel": "Company Name",       "groupId": "grp_company", "visible": true,  "required": false, "fallbackValue": "" },
    { "imsFieldKey": "account.industry",            "displayLabel": "Industry",           "groupId": "grp_company", "visible": true,  "required": false, "fallbackValue": "" },
    { "imsFieldKey": "account.number_of_employees", "displayLabel": "Company Size",       "groupId": "grp_company", "visible": false, "required": false, "fallbackValue": "" }
  ]
}
```

---

#### Field Map Versioning — Carol rolls back after a bad update

After Carol's version 2 change hid the wrong fields, she checks history:

```http
GET /api/v1/orgs/org_acme_001/connectors/conn_sf_acme/field-map/versions
Authorization: Bearer eyJ...carolOrgToken...
```

```json
{
  "versions": [
    { "version": 2, "updatedAt": "2026-05-10T16:00:00Z", "updatedByEmail": "carol@acme.com", "changeCount": 3 },
    { "version": 1, "updatedAt": "2026-05-01T10:30:00Z", "updatedByEmail": "carol@acme.com", "changeCount": 6 }
  ]
}
```

She rolls back to version 1:

```http
POST /api/v1/orgs/org_acme_001/connectors/conn_sf_acme/field-map/rollback
Authorization: Bearer eyJ...carolOrgToken...

{ "targetVersion": 1 }
```

The field map is restored to version 1's state and saved as **version 3** — history is immutable; the rollback is itself a new version record.

---

#### Feature 4 — Per-user breakdown

| User | Status | Notes |
|---|---|---|
| Sarah (Owner) | ✅ | Can manage field maps for any org |
| Mark (T-Admin) | ✅ | Can manage field maps for any org |
| Carol (O-Admin, Acme) | ✅ | `org_acme_001` field maps only |
| Dave (O-Admin, GlobalTech) | ✅ | `org_globaltech_002` field maps only |
| Tom (O-User) | ❌ 403 | No `field-maps:write` scope on `sessionToken` |
| Jane (O-User) | ❌ 403 | Same |

---

### Feature 5 — User-Level Connector Authorization

**PRD §4.5 · FR-5.1 through FR-5.9**

**What it does:** For `USER_LEVEL` connectors, each user authenticates their own CRM account. IMS generates a Merge Link token (or a `magicLinkUrl`), the user completes OAuth, and IMS exchanges the `public_token` for a `mergeAccountToken` which is stored encrypted. Every resolve call for that user uses their own token — they only ever see their own CRM records. One linked account per CRM per user (Merge limit, FR-5.5).

**This feature applies only to USER_LEVEL connectors.** Jane (GlobalTech/DMS with ORG_LEVEL HubSpot) has nothing to do here — her data comes from Dave's shared org token. Tom (Acme/eSign with USER_LEVEL Salesforce) must complete this flow before he can use the field canvas.

**Minimum role required:** `ORG_USER` (any authenticated IMS user can connect their own CRM)

---

#### Scenario: Tom connects his Salesforce account (5-step flow)

Tom opens Foxit eSign for the first time. The app detects he has no Salesforce connection and mounts `<ims-user-connect />`.

**Step 1 — Foxit eSign backend issues Tom a session token:**

```http
POST /api/v1/tokens/user-session
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "orgId": "org_acme_001",
  "externalUserId": "foxit_user_tom_005",
  "email": "tom@acme.com",
  "externalRole": "sales_rep",
  "expiresInMinutes": 15,
  "scopes": ["connections:write", "resolve:execute", "canvas:write"]
}
```

**IMS Response:**
```json
{
  "sessionToken": "eyJ...tomSessionToken...",
  "imsUserId": "usr_tom_001",
  "expiresAt": "2026-05-07T10:15:00Z"
}
```

`imsUserId: "usr_tom_001"` is stable — IMS derives it deterministically from `(tenantId + orgId + externalUserId)`. The same call tomorrow returns the same `imsUserId`, so Tom's connection record persists across sessions.

**Step 2 — Foxit eSign backend requests a Merge Link token for Tom:**

```http
POST /api/v1/merge/link-token/user
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "imsUserId": "usr_tom_001",
  "orgId": "org_acme_001",
  "crmSlug": "salesforce",
  "linkExpiryMinutes": 20
}
```

**IMS Response:**
```json
{
  "linkToken": "lt_user_xxxxxxxxxxxxxxx",
  "magicLinkUrl": "https://link.merge.dev/?token=lt_user_xxx",
  "expiresAt": "2026-05-07T10:20:00Z"
}
```

**Step 3 — Foxit eSign mounts Merge Link in Tom's browser:**

```html
<ims-user-connect
  session-token="eyJ...tomSessionToken..."
  org-id="org_acme_001"
  crm-slug="salesforce"
></ims-user-connect>
```

The component uses `lt_user_xxxxxxxxxxxxxxx` internally. Tom sees the Merge Link UI, clicks through Salesforce's OAuth screen, and authenticates with his personal Salesforce credentials.

**Step 4 — IMS exchanges the public token:**

```http
POST /api/v1/merge/exchange
Authorization: Bearer eyJ...tomSessionToken...

{
  "publicToken": "public_token_from_merge_link_callback",
  "imsUserId": "usr_tom_001",
  "orgId": "org_acme_001",
  "crmSlug": "salesforce",
  "connectionMode": "USER_LEVEL"
}
```

**IMS Response:**
```json
{
  "connectionId": "conn_user_tom_sf_001",
  "status": "ACTIVE",
  "connectedAt": "2026-05-07T10:08:00Z"
}
```

IMS stores Tom's `mergeAccountToken` encrypted (AES-256-GCM, per-tenant KMS key). The token is **never returned** in any API response. A `USER_CONNECTED` webhook fires to Foxit's endpoint.

**Step 5 — Tom's connection is confirmed:**

```http
GET /api/v1/users/usr_tom_001/connections
Authorization: Bearer eyJ...tomSessionToken...
```

```json
{
  "data": [
    {
      "connectionId": "conn_user_tom_sf_001",
      "crmSlug": "salesforce",
      "crmName": "Salesforce",
      "status": "ACTIVE",
      "connectedAt": "2026-05-07T10:08:00Z",
      "tokenHealth": "HEALTHY"
    }
  ]
}
```

Tom can now use the field canvas and trigger resolves.

---

#### Expired token — reconnect flow

When Tom's Salesforce OAuth token expires, the next resolve returns:

```json
{
  "fieldId": "fld_001",
  "resolvedValue": null,
  "status": "RESOLUTION_ERROR",
  "errorCode": "TOKEN_EXPIRED",
  "reconnectUrl": "https://esign.foxit.com/reconnect?imsUserId=usr_tom_001&crmSlug=salesforce"
}
```

The canvas shows a reconnect prompt inline in the document editor. Tom clicks the link, goes through Merge Link again, and his connection is refreshed — no admin involvement needed (FR-5.9).

---

#### Jane's situation — ORG_LEVEL HubSpot (NOT APPLICABLE)

🔲 Jane never connects a CRM personally.

- `<ims-user-connect />` is never mounted in Foxit DMS for Jane
- `GET /api/v1/users/usr_jane_002/connections` returns `{ "data": [] }` — zero personal connections
- Her resolve calls use `resolutionMode: "ORG_LINKED_ACCOUNT"` — IMS internally uses `conn_hs_globaltech`'s shared token
- She never sees an OAuth screen; CRM data appears automatically in her canvas

---

#### LexCorp / Amy — Mixed-mode (Agreements)

Amy uses **both** connection types simultaneously in the same document:

- She connects her **personal Pipedrive** via the 5-step USER_LEVEL flow (identical to Tom above)
- She has **no personal HubSpot connection** — LexCorp's shared HubSpot (ORG_LEVEL, set up by Lisa) provides company-level fields
- Her manifest contains fields with `resolutionMode: "USER_LINKED_ACCOUNT"` (Pipedrive: `contact.email`, `opportunity.amount`) and `resolutionMode: "ORG_LINKED_ACCOUNT"` (HubSpot: `account.name`, `account.industry`) — IMS resolves both in a single `POST /api/v1/resolve` call

---

#### Feature 5 — Per-user breakdown

| User | Status | Notes |
|---|---|---|
| Sarah (Owner) | ✅ | Can connect CRM; can also view/revoke any user's connection via `imsApiKey` |
| Mark (T-Admin) | ✅ | Same as Sarah |
| Carol (O-Admin, Acme) | ✅ | Can connect her own Salesforce; can view all connections in `org_acme_001` |
| Dave (O-Admin, GlobalTech) | ✅ | Completed the ORG_LEVEL HubSpot OAuth flow during Feature 2 setup |
| Tom (O-User, Acme) | ✅ | Full 5-step flow; can only see and disconnect his own connection |
| Jane (O-User, GlobalTech) | 🔲 | ORG_LEVEL connector — no personal OAuth needed or applicable |

---

### Feature 6 — Embeddable Document Field Canvas & Document Manifest

**PRD §4.6 · FR-6.1 through FR-6.8**

**What it does:** `<ims-field-canvas />` mounts inside the Foxit document editor. Users see a sidebar listing all fields from the org's field map grouped by category. They drag fields onto the document; the canvas shows live CRM data preview with real values. Every change emits a `manifest:updated` event, and Foxit saves the resulting Document Manifest JSON. This manifest is the standard handoff to the resolve step.

**The Document Manifest** records each field's `imsFieldKey`, `displayLabel`, `objectType`, page position, and — crucially — `resolutionMode` (`USER_LINKED_ACCOUNT`, `ORG_LINKED_ACCOUNT`, or `STATIC`). IMS uses the `resolutionMode` at resolve time to know which account token to use.

**Minimum role required:** `ORG_USER`

---

#### Scenario A: Tom uses the eSign canvas — USER_LEVEL Salesforce

Foxit eSign mounts the canvas in Tom's document editor:

```html
<ims-field-canvas
  session-token="eyJ...tomSessionToken..."
  org-id="org_acme_001"
  connector-id="conn_sf_acme"
  document-id="doc_contract_001"
  page-dimensions='[{"page": 1, "width": 612, "height": 792}]'
></ims-field-canvas>
```

**What Tom sees in the sidebar:**
- **Recipient Details** (group)
  - Recipient First Name ← `contact.first_name`
  - Recipient Last Name ← `contact.last_name`
  - Recipient Email ← `contact.email_addresses`
- **Deal Details** (group)
  - Deal Value ← `opportunity.amount`
  - Agreement Date ← `opportunity.close_date`
  - *(Win Probability is hidden by Carol — not shown)*

Tom drags "Recipient First Name" and "Deal Value" onto page 1 of the contract. The live preview shows **"Sarah Johnson"** and **"$87,500.00"** pulled from his Salesforce in real time.

**Canvas emits `manifest:updated`:**

```json
{
  "manifestVersion": "1.0",
  "documentId": "doc_contract_001",
  "tenantId": "tenant_foxit_001",
  "orgId": "org_acme_001",
  "createdAt": "2026-05-07T11:00:00Z",
  "connectors": [
    {
      "connectorId": "conn_sf_acme",
      "crmSlug": "salesforce",
      "requiredObjects": ["Contact", "Opportunity"]
    }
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
    },
    {
      "fieldId": "fld_002",
      "imsFieldKey": "opportunity.amount",
      "displayLabel": "Deal Value",
      "objectType": "Opportunity",
      "mergeFieldPath": "amount",
      "isMergeCommonModel": true,
      "fallbackValue": "0.00",
      "position": { "pageNumber": 1, "x": 380.0, "y": 340.2, "width": 120.0, "height": 24.0 },
      "formatting": { "fontFamily": "Arial", "fontSize": 12, "textAlign": "right" },
      "resolutionMode": "USER_LINKED_ACCOUNT",
      "required": false
    }
  ]
}
```

Foxit eSign saves this manifest JSON in its database, associated with `doc_contract_001`. It will be passed verbatim to IMS at resolve time.

---

#### Scenario B: Jane uses the DMS canvas — ORG_LEVEL HubSpot

Jane's session token carries `imsRole: ORG_USER` for `org_globaltech_002`. The canvas mounts identically, but the manifest fields carry `resolutionMode: "ORG_LINKED_ACCOUNT"`:

```json
{
  "fieldId": "fld_003",
  "imsFieldKey": "contact.first_name",
  "displayLabel": "Client First Name",
  "objectType": "Contact",
  "mergeFieldPath": "first_name",
  "resolutionMode": "ORG_LINKED_ACCOUNT",
  "required": true
}
```

At resolve time, IMS sees `ORG_LINKED_ACCOUNT` and uses `conn_hs_globaltech`'s shared account token — not any token belonging to Jane personally. Jane never connected a CRM and never needs to.

---

#### Scenario C: Headless manifest build (no canvas — Foxit Agreements)

For Foxit Agreements, contract templates are predefined programmatically. Foxit's backend builds the manifest and validates it before storing:

```http
POST /api/v1/manifests/validate
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{ "manifestVersion": "1.0", "documentId": "tmpl_nda_001", "tenantId": "tenant_foxit_001", "orgId": "org_lexcorp_003", ... }
```

```json
{
  "valid": true,
  "fieldCount": 8,
  "warnings": [
    {
      "fieldId": "fld_005",
      "code": "FIELD_LOW_COVERAGE",
      "message": "opportunity.probability has 43% coverage in Pipedrive — consider setting a fallback value."
    }
  ]
}
```

---

#### Feature 6 — Per-user breakdown

| User | Status | Notes |
|---|---|---|
| Sarah (Owner) | ✅ | Can use canvas; can validate manifests server-side |
| Mark (T-Admin) | ✅ | Same — can build and validate manifests server-side |
| Carol (O-Admin, Acme) | ✅ | Canvas uses her `orgToken`; sees all visible fields from the field map she configured |
| Dave (O-Admin, GlobalTech) | ✅ | Canvas uses ORG_LEVEL HubSpot fields; sees GlobalTech field map |
| Tom (O-User, eSign) | ✅ | Full canvas; sidebar shows USER_LEVEL Salesforce fields; live preview shows *his* CRM data |
| Jane (O-User, DMS) | ✅ | Full canvas; sidebar shows ORG_LEVEL HubSpot fields; live preview shows shared CRM data |

---

### Feature 7 — Runtime Data Merge (Resolve)

**PRD §4.7 · FR-7.1 through FR-7.9**

**What it does:** When the document author clicks "Send," Foxit's backend calls `POST /api/v1/resolve` with the saved manifest. IMS fetches the CRM record values for each field, populates `resolvedValue`, and returns a **Resolved Manifest**. Foxit uses that to render the final document. IMS never modifies the document file — it only supplies the data (FR-7.4). Resolved values are cached per `{userId, crmSlug, objectType, recordId}` for 5 minutes by default (FR-7.6). Every resolve is logged to the audit trail (FR-7.7).

**Minimum role required:** `ORG_USER`

---

#### Scenario A: Tom sends a contract — USER_LEVEL Salesforce resolve

Tom clicks "Send" in Foxit eSign. Foxit's backend:

```http
POST /api/v1/resolve
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx
Content-Type: application/json

{
  "documentId": "doc_contract_001",
  "manifest": { "...": "the full manifest JSON from Feature 6" },
  "resolveForUserId": "usr_tom_001",
  "previewOnly": false,
  "context": {
    "Contact":     { "mergeObjectId": "sf_contact_sarah_johnson" },
    "Opportunity": { "mergeObjectId": "sf_opp_q2_deal_005" }
  },
  "options": { "cacheTtlSeconds": 300, "failOnMissingContext": false }
}
```

**IMS internal resolution steps:**
1. Looks up `usr_tom_001`'s `mergeAccountToken` for Salesforce → finds `conn_user_tom_sf_001`, decrypts with AES-256-GCM
2. Calls Merge Unified API with Tom's token: `GET /crm/v1/contacts/sf_contact_sarah_johnson`
3. Extracts `first_name: "Sarah"`
4. Calls Merge: `GET /crm/v1/opportunities/sf_opp_q2_deal_005`
5. Extracts `amount: 87500`, formats as `"$87,500.00"`
6. Writes audit log entry (action: RESOLVE, imsUserId: usr_tom_001, crmSlug: salesforce, fieldCount: 2)

**IMS Response 200:**
```json
{
  "documentId": "doc_contract_001",
  "resolvedAt": "2026-05-07T14:30:00Z",
  "resolveId": "res_001",
  "fields": [
    {
      "fieldId": "fld_001",
      "resolvedValue": "Sarah",
      "status": "RESOLVED",
      "source": "salesforce",
      "cacheHit": false
    },
    {
      "fieldId": "fld_002",
      "resolvedValue": "$87,500.00",
      "status": "RESOLVED",
      "source": "salesforce",
      "cacheHit": true
    }
  ],
  "errors": []
}
```

Foxit eSign renders the final PDF with "Sarah" at position x:120.5, y:340.2 on page 1, and "$87,500.00" at x:380.0, y:340.2. The PDF is sent to the recipient.

**Isolation guarantee:** Only Tom's Salesforce contacts are resolved. Another Acme sales rep resolving the same manifest template uses *their own* `mergeAccountToken`. CRM data never crosses user boundaries.

---

#### Scenario B: Jane generates a DMS document — ORG_LEVEL HubSpot resolve

Jane clicks "Generate" in Foxit DMS. The manifest uses `resolutionMode: "ORG_LINKED_ACCOUNT"` on all fields.

```http
POST /api/v1/resolve
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "documentId": "doc_report_007",
  "manifest": { "...": "Jane's manifest with ORG_LINKED_ACCOUNT fields" },
  "resolveForUserId": "usr_jane_002",
  "context": {
    "Contact": { "mergeObjectId": "hs_contact_client_001" },
    "Account": { "mergeObjectId": "hs_account_globex_corp" }
  }
}
```

**IMS internal steps:**
1. Sees `resolutionMode: "ORG_LINKED_ACCOUNT"` on all fields
2. Looks up `org_globaltech_002`'s shared HubSpot token → `conn_hs_globaltech` (Dave's OAuth), decrypts
3. Calls Merge Unified API with the org shared token: `GET /crm/v1/contacts/hs_contact_client_001`
4. Extracts `first_name: "Michael"`, `last_name: "Torres"`
5. Calls Merge: `GET /crm/v1/accounts/hs_account_globex_corp`
6. Extracts `name: "Globex Corp"`, `industry: "Manufacturing"`

**IMS Response:**
```json
{
  "fields": [
    { "fieldId": "fld_003", "resolvedValue": "Michael",       "status": "RESOLVED", "source": "hubspot", "cacheHit": false },
    { "fieldId": "fld_004", "resolvedValue": "Torres",        "status": "RESOLVED", "source": "hubspot", "cacheHit": false },
    { "fieldId": "fld_005", "resolvedValue": "Globex Corp",   "status": "RESOLVED", "source": "hubspot", "cacheHit": false },
    { "fieldId": "fld_006", "resolvedValue": "Manufacturing", "status": "RESOLVED", "source": "hubspot", "cacheHit": false }
  ]
}
```

Jane gets fully populated CRM data without having ever connected a CRM account herself.

---

#### Scenario C: Preview resolve before sending

Tom wants to check values before clicking "Send":

```http
POST /api/v1/resolve/preview
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "documentId": "doc_contract_001",
  "manifest": { "..." },
  "resolveForUserId": "usr_tom_001",
  "previewOnly": true
}
```

This is identical to `/resolve` but **no audit log entry is written** (FR-7.9). Tom sees real values in a preview modal. When satisfied, he clicks "Send" — the real `/resolve` call is made and logged.

---

#### Scenario D: Expired token during resolve

```json
{
  "fieldId": "fld_001",
  "resolvedValue": null,
  "status": "RESOLUTION_ERROR",
  "errorCode": "TOKEN_EXPIRED",
  "reconnectUrl": "https://esign.foxit.com/reconnect?imsUserId=usr_tom_001&crmSlug=salesforce"
}
```

Foxit eSign shows Tom: *"Your Salesforce connection has expired. Click here to reconnect."* The document is not sent until he reconnects.

---

#### Scenario E: Missing context — fallback value used

If Tom's manifest has `opportunity.close_date` but no Opportunity context is provided:

```json
{
  "fieldId": "fld_close_date",
  "resolvedValue": "",
  "status": "FALLBACK",
  "fallbackReason": "No Opportunity context provided and failOnMissingContext is false"
}
```

The field renders as the fallback value (empty string, or `"0.00"` for amount) and the document still sends. If `failOnMissingContext: true` were set, the entire resolve would fail with `422 UNPROCESSABLE`.

---

#### Feature 7 — Per-user breakdown

| User | Status | USER_LEVEL resolve | ORG_LEVEL resolve |
|---|---|---|---|
| Sarah (Owner) | ✅ | ✅ For any user's `resolveForUserId` | ✅ |
| Mark (T-Admin) | ✅ | ✅ For any user | ✅ |
| Carol (O-Admin, Acme) | ✅ | ✅ If she has a Salesforce connection | 🔲 Acme is USER_LEVEL |
| Dave (O-Admin, GlobalTech) | ✅ | 🔲 GlobalTech is ORG_LEVEL | ✅ Uses shared HubSpot token |
| Tom (O-User, eSign) | ✅ | ✅ Resolves from *his* Salesforce only | 🔲 Acme is USER_LEVEL |
| Jane (O-User, DMS) | ✅ | ❌ No personal connection | ✅ Uses shared HubSpot token |

---

## Part 3 — Admin Features

---

### Admin Feature A — Token Issuance

**PRD §5.2, §6.4**

**What it does:** Foxit's backend server issues short-lived JWTs (15 min) to authenticate frontend users with IMS. Two types: `orgToken` (for Org Admin operations — connector enable, field map edits) and `sessionToken` (for Org User operations — canvas, CRM connect, resolve). The `imsApiKey` is **never** sent to a browser; token issuance always happens server-side.

---

#### How Foxit eSign issues tokens (backend pattern from PRD §10.3)

```typescript
// Foxit eSign backend — admin settings page
app.get('/api/ims-tokens/admin', authenticate, async (req, res) => {
  const org = await db.orgs.findByExternalId(req.user.orgId);
  const { orgToken } = await ims.tokens.issueOrgToken({
    orgId: org.imsOrgId,
    externalUserId: req.user.id,
    email: req.user.email,
    externalRole: req.user.role,        // "it_admin" → IMS resolves to ORG_ADMIN
    expiresInMinutes: 15,
    scopes: ['connectors:write', 'field-maps:write'],
  });
  res.json({ orgToken });
});

// Foxit eSign backend — document editor
app.get('/api/ims-tokens/user', authenticate, async (req, res) => {
  const { sessionToken, imsUserId } = await ims.tokens.issueUserSession({
    orgId: req.user.imsOrgId,
    externalUserId: req.user.id,
    email: req.user.email,
    externalRole: req.user.role,        // "sales_rep" → IMS resolves to ORG_USER
    scopes: ['connections:write', 'resolve:execute', 'canvas:write'],
  });
  res.json({ sessionToken, imsUserId });
});
```

---

#### Role resolution at token issuance — step by step for Carol

1. Foxit eSign backend calls `POST /api/v1/tokens/org-token` with `externalRole: "it_admin"`, `orgId: "org_acme_001"`
2. IMS looks up Foxit's Role Map for `tenant_foxit_001`
3. Finds mapping: `{ "externalRole": "it_admin", "imsRole": "ORG_ADMIN" }`
4. Checks if Carol (`externalUserId: "acme_user_carol_009"`) has an explicit override for `org_acme_001` — she does (Mark assigned her in §C2 below); explicit takes precedence
5. Issues JWT:

```json
{
  "iss": "ims.io",
  "sub": "usr_carol_001",
  "tenantId": "tenant_foxit_001",
  "orgId": "org_acme_001",
  "imsRole": "ORG_ADMIN",
  "scopes": ["connectors:read", "connectors:write", "field-maps:read", "field-maps:write"],
  "exp": 1746612300
}
```

Every IMS API call Carol makes is validated against this JWT. No extra database lookup per request — the role is embedded in the token.

---

#### Token issuance permissions

| Who issues | orgToken (any org) | orgToken (own org) | sessionToken |
|---|---|---|---|
| Sarah (Owner) | ✅ | ✅ | ✅ |
| Mark (T-Admin) | ✅ | ✅ | ✅ |
| Carol (O-Admin, Acme) | ❌ 403 | ✅ org_acme_001 | ✅ org_acme_001 |
| Dave (O-Admin, GlobalTech) | ❌ 403 | ✅ org_globaltech_002 | ✅ org_globaltech_002 |
| Tom (O-User) | ❌ 403 | ❌ 403 | ❌ 403 |
| Jane (O-User) | ❌ 403 | ❌ 403 | ❌ 403 |

---

### Admin Feature B — Role Map Configuration

**PRD §3.3, §6.13**

**What it does:** The Tenant Owner or Tenant Admin configures a table mapping Foxit's internal role strings to IMS roles. Configured once; applies automatically to every token issuance thereafter. Foxit's user directory is the source of truth — IMS trusts `externalRole` claims from Foxit's authenticated backend without verifying against a third-party system (PRD §9.9).

Key security constraints (PRD §9.7):
- `TENANT_OWNER` **cannot** appear as an `imsRole` value — blocked at validation with `400 VALIDATION_ERROR`
- `TENANT_ADMIN` *can* be added (Mark gets it via `integration_manager` mapping)
- Explicit assignments always override Role Map derivations

---

#### Testing the Role Map — Sarah checks how "account_manager" resolves for Dave

```http
POST /api/v1/tenants/tenant_foxit_001/role-map/test
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "externalRole": "account_manager",
  "externalUserId": "foxit_user_dave_004",
  "orgId": "org_globaltech_002"
}
```

```json
{
  "resolvedImsRole": "ORG_ADMIN",
  "resolutionPath": "ROLE_MAP",
  "matchedMapping": { "externalRole": "account_manager", "imsRole": "ORG_ADMIN" },
  "explicitOverride": null,
  "wouldGrantPermissions": ["connectors:read", "connectors:write", "field-maps:read", "field-maps:write"]
}
```

---

#### Role Map access by user

| Action | Sarah | Mark | Carol | Dave | Tom | Jane |
|---|---|---|---|---|---|---|
| GET role map | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| PUT role map | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| Test role resolution | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |

---

### Admin Feature C — Admin Management (Tenant Admins & Org Admins)

**PRD §3.4, §6.10–6.12**

**What it does:** Sarah (Tenant Owner) can assign, suspend, and revoke Tenant Admins. Tenant Admins (and the Owner) can assign Org Admins across any org. `manage.ims.io/admins` provides a standalone UI; `<ims-admin-management />` is the embeddable version. All capabilities are available via REST API.

---

#### C1 — Sarah assigns Mark as Tenant Admin

```http
POST /api/v1/tenants/tenant_foxit_001/admins
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "email": "mark@foxit.com",
  "externalUserId": "foxit_user_mark_002",
  "sendInvite": true,
  "inviteMessage": "Hi Mark, you've been added as IMS Tenant Admin for Foxit's integration platform."
}
```

**Response 201:**
```json
{
  "assignmentId": "ta_mark_001",
  "imsRole": "TENANT_ADMIN",
  "email": "mark@foxit.com",
  "status": "PENDING",
  "inviteExpiresAt": "2026-05-08T09:00:00Z"
}
```

Mark receives a 256-bit cryptographically random invite link (single-use, stored hashed). When he accepts:

```http
POST /api/v1/invitations/inv_mark_abc/accept

{ "name": "Mark Rivera" }
```

Mark's assignment moves to `ACTIVE`. His explicit `TENANT_ADMIN` record means even if his Foxit role changes, his explicit assignment remains until revoked.

---

#### C2 — Mark assigns Carol as Org Admin for Acme Corp

```http
POST /api/v1/orgs/org_acme_001/admins
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "email": "carol@acme.com",
  "externalUserId": "acme_user_carol_009",
  "sendInvite": false
}
```

```json
{
  "assignmentId": "oa_carol_001",
  "orgId": "org_acme_001",
  "imsRole": "ORG_ADMIN",
  "email": "carol@acme.com",
  "status": "ACTIVE",
  "source": "EXPLICIT"
}
```

`sendInvite: false` → status `ACTIVE` immediately (silent assignment). `source: "EXPLICIT"` means this overrides Role Map derivations.

---

#### C3 — Mark bulk-assigns Carol across multiple eSign orgs

```http
POST /api/v1/orgs/admins/bulk
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "email": "carol@acme.com",
  "externalUserId": "acme_user_carol_009",
  "orgIds": ["org_acme_001", "org_beta_esign_004", "org_gamma_esign_007"],
  "sendInvite": false
}
```

```json
{
  "created": [
    { "orgId": "org_acme_001",        "assignmentId": "oa_carol_001", "status": "ACTIVE" },
    { "orgId": "org_beta_esign_004",  "assignmentId": "oa_carol_002", "status": "ACTIVE" },
    { "orgId": "org_gamma_esign_007", "assignmentId": "oa_carol_003", "status": "ACTIVE" }
  ],
  "skipped": []
}
```

---

#### C4 — Embeddable Admin Management in Foxit's settings page

Foxit embeds the admin management component inside its own settings area so Mark can manage Org Admins without leaving the Foxit product:

```html
<ims-admin-management
  session-token="{markAdminToken}"
  tenant-id="tenant_foxit_001"
  view="org-admins"
  org-id="org_acme_001"
></ims-admin-management>
```

Mark sees a table of Org Admins for Acme Corp with assign/revoke buttons. When he assigns someone, the component emits:
```json
{ "event": "admin:assigned", "role": "ORG_ADMIN", "email": "new_admin@acme.com", "orgId": "org_acme_001" }
```

---

#### C5 — Ownership Transfer (Sarah → Mark)

```http
POST /api/v1/tenants/tenant_foxit_001/transfer-ownership
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "targetAssignmentId": "ta_mark_001",
  "confirmationMessage": "Transferring Foxit IMS ownership to Mark Rivera."
}
```

```json
{
  "transferId": "xfr_001",
  "status": "PENDING_ACCEPTANCE",
  "targetEmail": "mark@foxit.com",
  "acceptanceDeadline": "2026-05-18T09:00:00Z"
}
```

Mark has 48 hours to accept. On acceptance: Mark becomes `TENANT_OWNER`, Sarah is automatically demoted to `TENANT_ADMIN`. Only one owner can exist at any time.

---

#### Admin Management permissions

| Action | Sarah (Owner) | Mark (T-Admin) | Carol (O-Admin) | Tom (O-User) |
|---|---|---|---|---|
| List / assign Tenant Admins | ✅ | ❌ 403 | ❌ 403 | ❌ 403 |
| Suspend / revoke Tenant Admin | ✅ | ❌ 403 | ❌ 403 | ❌ 403 |
| List Org Admins (any org) | ✅ | ✅ | ❌ 403 | ❌ 403 |
| Assign Org Admin (any org) | ✅ | ✅ | ❌ * | ❌ 403 |
| Assign Org Admin (own org only) | ✅ | ✅ | ❌ * | ❌ 403 |
| Bulk assign Org Admins | ✅ | ✅ | ❌ 403 | ❌ 403 |
| Initiate ownership transfer | ✅ | ❌ 403 | ❌ 403 | ❌ 403 |
| View `manage.ims.io` Tenant Admins tab | ✅ | ❌ hidden | ❌ | ❌ |
| View `manage.ims.io` Org Admins tab | ✅ | ✅ | ❌ | ❌ |

> *Org Admins can self-assign co-admins only if `allowOrgAdminSelfAssign: true` in the Role Map — Foxit has it set to `false`.

---

### Admin Feature D — Webhooks & Audit Logs

**PRD §6.8–6.9**

**What it does:** Webhooks let Foxit's backend react to IMS events in real time — user connections, connector state changes, admin assignments. Audit logs let Tenant Admins inspect all activity across all orgs; Org Admins can query their own org's logs only.

---

#### Webhooks — Sarah registers all events

```http
POST /api/v1/webhooks
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx

{
  "url": "https://platform.foxit.com/ims/webhooks",
  "secret": "whsec_foxit_signing_secret_abc123",
  "events": ["*"]
}
```

**Events Foxit's system receives and how it uses them:**

| IMS Event | Trigger | Foxit's reaction |
|---|---|---|
| `USER_CONNECTED` | Tom connects Salesforce | Foxit marks Tom's profile "CRM Ready"; removes connect prompt |
| `USER_DISCONNECTED` | Tom manually disconnects | Foxit shows "Connect CRM" prompt on next login |
| `USER_TOKEN_EXPIRED` | Tom's Salesforce token expires | Foxit queues reconnect email to Tom with `reconnectUrl` |
| `IMS_CONNECTOR_ENABLED` | Carol enables Salesforce for Acme | Foxit admin dashboard marks Acme as "CRM Connected" |
| `IMS_CONNECTOR_DISCONNECTED` | Carol disconnects Salesforce | Foxit disables canvas for all Acme users |
| `IMS_CONNECTOR_SYNC_COMPLETED` | Merge syncs Acme's data | Foxit logs sync duration and record count for SLA reporting |
| `ADMIN_ASSIGNED` | Mark assigns Carol as Org Admin | Foxit's audit trail records the assignment |
| `ADMIN_REVOKED` | Mark revokes an Org Admin | Foxit removes IMS admin UI from that person's settings view |

**Signature verification (Foxit's webhook handler):**

```typescript
import { verifyWebhookSignature } from '@fusion/ims-sdk';

app.post('/ims/webhooks', express.raw({ type: 'application/json' }), (req, res) => {
  const valid = verifyWebhookSignature({
    rawBody: req.rawBody,
    signature: req.headers['x-ims-signature'],
    secret: process.env.IMS_WEBHOOK_SECRET,
  });
  if (!valid) return res.sendStatus(401);

  const { eventType, orgId, data } = req.body;
  switch (eventType) {
    case 'USER_TOKEN_EXPIRED':
      notifyUser(data.imsUserId, data.reconnectUrl);
      break;
    case 'IMS_CONNECTOR_DISCONNECTED':
      disableCanvasForOrg(orgId);
      break;
    case 'ADMIN_ASSIGNED':
      syncAdminRecord(data.externalUserId, data.imsRole, data.orgId);
      break;
  }
  res.sendStatus(200);
});
```

---

#### Audit Logs

**Tenant-wide query (Sarah or Mark — all orgs, all actions):**

```http
GET /api/v1/audit-logs?from=2026-05-01T00:00:00Z&to=2026-05-07T23:59:59Z&action=RESOLVE&limit=100
Authorization: Bearer ims_live_foxit_xxxxxxxxxxxxxxxxxxxx
```

```json
{
  "data": [
    {
      "logId": "log_001",
      "action": "RESOLVE",
      "imsUserId": "usr_tom_001",
      "orgId": "org_acme_001",
      "crmSlug": "salesforce",
      "documentId": "doc_contract_001",
      "resolveId": "res_001",
      "fieldCount": 2,
      "resolvedAt": "2026-05-07T14:30:00Z",
      "ipAddress": "203.0.113.50"
    }
  ],
  "nextCursor": "cur_abc",
  "hasMore": true
}
```

**Org-scoped query (Carol — Acme Corp only):**

```http
GET /api/v1/audit-logs?orgId=org_acme_001&action=CONNECT
Authorization: Bearer eyJ...carolOrgToken...
```

Carol can see all `CONNECT` actions in Acme — who connected which CRM and when. Cross-org query (`orgId=org_globaltech_002`) returns `403 FORBIDDEN` — the JWT `orgId` claim enforces isolation.

---

#### Webhooks & Audit Log access

| Action | Sarah | Mark | Carol | Dave | Tom | Jane |
|---|---|---|---|---|---|---|
| Register / list webhooks | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| Test webhook delivery | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| View tenant-wide audit logs | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| View org-scoped audit logs | ✅ any org | ✅ any org | ✅ Acme only | ✅ GlobalTech only | ❌ 403 | ❌ 403 |

---

## Part 4 — Master Summary Matrix

All 39 permissions across 11 features and 6 users. Read across a row to see who can do that action; read down a column to see a user's full capabilities.

| # | Action | Sarah (Owner) | Mark (T-Admin) | Carol (O-Admin, Acme) | Dave (O-Admin, GlobalTech) | Tom (O-User, Acme) | Jane (O-User, GlobalTech) |
|---|---|:---:|:---:|:---:|:---:|:---:|:---:|
| **Feature 1 — Marketplace** |
| 1 | Browse connector catalog | ✅ | ✅ | ✅ | ✅ | ❌ 403 | ❌ 403 |
| 2 | See org connector status badges | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ | ❌ |
| **Feature 2 — Connector Enable & Settings** |
| 3 | Enable USER_LEVEL connector | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| 4 | Enable ORG_LEVEL connector + admin OAuth | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| 5 | Update connector settings | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| 6 | Get Merge Link token (org-level auth) | ✅ | ✅ | ✅ Acme | ✅ GT | ❌ | ❌ |
| 7 | Trigger manual sync | ✅ | ✅ | ✅ Acme | ✅ GT | ❌ | ❌ |
| **Feature 3 — Connector Disconnect** |
| 8 | Preview disconnect (impact report) | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| 9 | Execute disconnect (force=true) | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| **Feature 4 — Field Mapping** |
| 10 | Read field map | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| 11 | Replace or patch field map | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| 12 | View field map version history | ✅ | ✅ | ✅ Acme | ✅ GT | ❌ | ❌ |
| 13 | Roll back field map | ✅ | ✅ | ✅ Acme | ✅ GT | ❌ | ❌ |
| 14 | Export field map JSON | ✅ | ✅ | ✅ Acme | ✅ GT | ❌ | ❌ |
| 15 | List Merge remote / custom fields | ✅ | ✅ | ✅ Acme | ✅ GT | ❌ | ❌ |
| **Feature 5 — User CRM Auth** |
| 16 | Get Merge Link token (user-level) | ✅ | ✅ | ✅ | ✅ | ✅ | 🔲 ORG_LEVEL |
| 17 | Exchange public_token → account_token | ✅ | ✅ | ✅ | ✅ | ✅ | 🔲 ORG_LEVEL |
| 18 | View own CRM connections | ✅ | ✅ | ✅ | ✅ | ✅ own | ✅ own (empty) |
| 19 | View another user's connections | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| 20 | Disconnect own CRM | ✅ | ✅ | ✅ | ✅ | ✅ | 🔲 |
| 21 | Get reconnect link (expired token) | ✅ | ✅ | ✅ | ✅ | ✅ | 🔲 |
| **Feature 6 — Field Canvas & Manifest** |
| 22 | Mount and use field canvas | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| 23 | See hidden fields in canvas | ❌ badge | ❌ badge | ❌ badge | ❌ badge | ❌ badge | ❌ badge |
| 24 | Validate manifest (POST /manifests/validate) | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| **Feature 7 — Runtime Resolve** |
| 25 | Resolve manifest (POST /resolve) | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| 26 | Preview resolve (no audit log) | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| 27 | Resolve USER_LINKED_ACCOUNT fields | ✅ | ✅ | ✅ if connected | ✅ if connected | ✅ Salesforce | ❌ no user conn |
| 28 | Resolve ORG_LINKED_ACCOUNT fields | ✅ | ✅ | 🔲 Acme=USER | ✅ HubSpot | 🔲 Acme=USER | ✅ HubSpot |
| **Admin A — Token Issuance** |
| 29 | Issue orgToken for any org | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| 30 | Issue orgToken for own org | ✅ | ✅ | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| 31 | Issue sessionToken | ✅ | ✅ | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |
| **Admin B — Role Map** |
| 32 | Read / update Role Map | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| 33 | Test role resolution | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| **Admin C — Admin Management** |
| 34 | Assign / revoke Tenant Admins | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| 35 | Assign / revoke Org Admins | ✅ any | ✅ any | ❌ self-assign off | ❌ self-assign off | ❌ 403 | ❌ 403 |
| 36 | Initiate ownership transfer | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| **Admin D — Webhooks & Audit Logs** |
| 37 | Register / manage webhooks | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| 38 | View tenant-wide audit logs | ✅ | ✅ | ❌ 403 | ❌ 403 | ❌ 403 | ❌ 403 |
| 39 | View org-scoped audit logs | ✅ any | ✅ any | ✅ Acme | ✅ GT | ❌ 403 | ❌ 403 |

> **GT** = GlobalTech (`org_globaltech_002`)

---

## Part 5 — End-to-End Journeys

### Journey 1: Tom sends his first eSign contract with live CRM data

```
Day 0  Sarah registers Foxit tenant
         → POST /api/v1/tenants → imsApiKey issued
         → PUT /api/v1/tenants/tenant_foxit_001/role-map → Role Map set
         → POST /api/v1/webhooks → event subscription registered

Day 1  Mark creates org_acme_001 for Acme Corp
         → POST /api/v1/orgs

Day 1  Mark assigns Carol as Org Admin for Acme
         → POST /api/v1/orgs/org_acme_001/admins (sendInvite: false → ACTIVE immediately)

Day 2  Carol (orgToken, ORG_ADMIN) opens Foxit eSign admin settings
         → Foxit backend: POST /tokens/org-token (externalRole: "it_admin" → ORG_ADMIN)
         → Carol enables Salesforce USER_LEVEL for Acme
             POST /api/v1/orgs/org_acme_001/connectors
             → status: ACTIVE (no admin OAuth needed for USER_LEVEL)
             → IMS_CONNECTOR_ENABLED webhook fires
         → Carol configures field map with 2 groups, 6 fields (probability hidden)
             PUT /api/v1/orgs/org_acme_001/connectors/conn_sf_acme/field-map

Day 3  Tom (sales_rep) opens Foxit eSign for the first time
         → Foxit backend: POST /tokens/user-session (externalRole: "sales_rep" → ORG_USER)
             → sessionToken issued, imsUserId: usr_tom_001 (stable, derived)
         → App detects Tom has no Salesforce connection
         → <ims-user-connect /> mounts

Day 3  Tom clicks "Connect Salesforce"
         → Foxit backend: POST /api/v1/merge/link-token/user
             → linkToken + magicLinkUrl returned
         → Merge Link OAuth screen opens in Tom's browser
         → Tom authenticates with his personal Salesforce credentials
         → IMS exchanges public_token: POST /api/v1/merge/exchange
             → mergeAccountToken stored encrypted
             → connectionId: conn_user_tom_sf_001, status: ACTIVE
         → USER_CONNECTED webhook fires
         → Foxit marks Tom's profile "CRM Ready"

Day 3  Tom opens a new contract template
         → <ims-field-canvas /> mounts with Tom's sessionToken
         → Sidebar shows: "Recipient Details" (3 fields), "Deal Details" (2 visible fields)
             (Win Probability not shown — hidden by Carol)
         → Tom drags "Recipient First Name" and "Deal Value" onto page 1
         → Live preview shows: "Sarah Johnson", "$87,500.00" from Tom's Salesforce
         → Canvas emits manifest:updated → Foxit saves manifest JSON

Day 3  Tom clicks "Preview"
         → POST /api/v1/resolve/preview (previewOnly: true → no audit log)
         → IMS resolves: "Sarah", "$87,500.00"
         → Tom sees real values in preview modal ✓

Day 3  Tom clicks "Send"
         → POST /api/v1/resolve (previewOnly: false → audit log written)
         → IMS: decrypts Tom's mergeAccountToken → calls Merge API → returns resolved values
         → Foxit renders final PDF: "Sarah Johnson" and "$87,500.00" at their canvas positions
         → Foxit sends PDF to recipient
         → Audit log: { action: RESOLVE, imsUserId: usr_tom_001, crmSlug: salesforce, fieldCount: 2 }
```

---

### Journey 2: Jane generates a DMS document — no CRM auth ever required

```
Day 0  Same tenant setup as Journey 1 (Sarah, Role Map, webhooks)

Day 1  Mark creates org_globaltech_002 for GlobalTech
         → POST /api/v1/orgs

Day 1  Mark assigns Dave as Org Admin for GlobalTech
         → POST /api/v1/orgs/org_globaltech_002/admins

Day 2  Dave (account_manager → ORG_ADMIN) opens Foxit DMS admin settings
         → Foxit backend: POST /tokens/org-token (externalRole: "account_manager" → ORG_ADMIN)
         → Dave enables HubSpot ORG_LEVEL for GlobalTech
             Step 1: POST /api/v1/orgs/org_globaltech_002/connectors
                     → status: PENDING_AUTH
             Step 2: POST /api/v1/merge/link-token/org
                     → linkToken for Merge Link returned
         → Dave completes HubSpot OAuth in his browser (GlobalTech admin account)
         → IMS stores shared account_token for org_globaltech_002 (encrypted)
         → connector status → ACTIVE
         → IMS_CONNECTOR_ENABLED webhook fires
         → Dave configures field map with "Client Information" and "Company Details" groups
             PUT /api/v1/orgs/org_globaltech_002/connectors/conn_hs_globaltech/field-map

Day 3  Jane (doc_editor → ORG_USER) opens Foxit DMS
         → Foxit backend: POST /tokens/user-session (externalRole: "doc_editor" → ORG_USER)
             → sessionToken issued, imsUserId: usr_jane_002
         → NO connect prompt — ORG_LEVEL connector has no user auth step
         → <ims-field-canvas /> mounts immediately

Day 3  Jane opens a document template
         → Sidebar shows: "Client Information" (3 fields), "Company Details" (2 visible fields)
         → Jane drags "Client First Name", "Company Name", "Industry" onto the document header
         → Live preview shows: "Michael Torres", "Globex Corp", "Manufacturing"
             (pulled from Dave's shared HubSpot org account_token)
         → Canvas emits manifest:updated with resolutionMode: "ORG_LINKED_ACCOUNT" on all fields
         → Foxit DMS saves manifest

Day 3  Jane clicks "Generate"
         → POST /api/v1/resolve
         → IMS: sees ORG_LINKED_ACCOUNT → uses conn_hs_globaltech shared token (not Jane's)
         → Resolves: "Michael", "Torres", "Globex Corp", "Manufacturing"
         → Foxit DMS renders final document
         → Audit log written: { imsUserId: usr_jane_002, crmSlug: hubspot, fieldCount: 4 }

Key difference from Journey 1:
  Jane never saw an OAuth screen.
  Jane has zero entries in GET /api/v1/users/usr_jane_002/connections.
  Yet her documents are fully populated with live HubSpot data.
  This is the ORG_LEVEL model: one admin authenticates once, all users benefit.
```

---

*Generated from PRD Plan & Scope v1.2, Fusion Connectors (IMS). All entity IDs, role strings, API paths, and field keys reference the PRD exactly.*
