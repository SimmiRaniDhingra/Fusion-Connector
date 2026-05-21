# Fusion IMS — Requirements Overview

> **Purpose:** Plain-English explanation of the full IMS requirement — who uses what portal, and what they do in it.

---

## 1. What is Fusion IMS?

**Fusion IMS** is a middleware platform that connects **document signing platforms** (like Foxit) to **CRM systems** (like Salesforce, HubSpot, Pipedrive).

**Simple example we will use throughout this document:**

| Actor | Who they are |
|---|---|
| **IMS Team** | The team that built and runs Fusion IMS |
| **Foxit** | A document signing company — integrates with IMS (the Tenant) |
| **TechCorp** | A company that uses Foxit to send contracts (the Organization) |
| **Sarah** | A salesperson at TechCorp who signs and sends contracts (the End User) |

---

## 2. The Big Picture — Three Portals, Three Users

There are **three separate portals/surfaces** in IMS. Each is for a different person.

```
┌─────────────────────────────────────────────────────────────────┐
│  PORTAL 1 — IMS Admin Portal                                    │
│  Used by: IMS Team                                              │
│  Purpose: Manage which companies (Tenants) use IMS              │
└─────────────────────────────┬───────────────────────────────────┘
                              │ creates & manages
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│  PORTAL 2 — Tenant Admin Portal                                 │
│  Used by: Foxit's Admin Team                                    │
│  Purpose: Set up CRM connectors & field maps for their          │
│           customers (TechCorp, etc.)                            │
└─────────────────────────────┬───────────────────────────────────┘
                              │ enables features for
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│  SURFACE 3 — Tenant User (inside Foxit's product)               │
│  Used by: Sarah (end user at TechCorp)                          │
│  Purpose: Connect to CRM, place fields on documents             │
└─────────────────────────────────────────────────────────────────┘
```

---

## 3. Portal 1 — IMS Admin Portal (IMS Team)

**Who uses it:** The IMS Team (the people who built Fusion IMS)

**What it is:** A management portal where the IMS team controls which companies are allowed to use IMS and how they are set up.

### What the IMS Team Does Here

| Requirement | Simple Explanation |
|---|---|
| **Enable / Disable a Tenant** | Turn Foxit's access to IMS on or off. If Foxit stops paying, IMS team disables them. |
| **Create a Tenant** | Register Foxit as a company on IMS. Give them a Tenant ID and API Key. |
| **Set Org vs User setup for the Tenant** | Decide at the tenant level whether Foxit's customers (TechCorp) will use Org Level connections or User Level connections. This becomes the default for all orgs under that tenant. |

### Org Level vs User Level — Set by IMS Team for the Tenant

| Mode | Meaning | Example |
|---|---|---|
| **Org Level** | TechCorp has ONE shared CRM connection for the whole company | TechCorp's IT admin connects one Salesforce account. All employees' documents pull from that shared account. |
| **User Level** | Each person at TechCorp connects their OWN CRM account | Sarah connects her own Salesforce. John connects his own. Each person's documents use their own CRM data. |

---

## 4. Portal 2 — Tenant Admin Portal (Foxit's Admin)

**Who uses it:** Foxit's integration manager / admin team

**What it is:** A portal where Foxit's team sets up and manages CRM connectors for their customers (like TechCorp).

### What Foxit's Admin Does Here

#### 4.1 Manage Connectors Available for Their Users
Foxit's admin chooses **which CRM connectors** to make available.

- Browse the catalog of 24 CRMs (Salesforce, HubSpot, Pipedrive, etc.)
- Enable Salesforce for TechCorp → makes an **admin-level connection** first (this is the master connection)
- This admin connection is what allows TechCorp's users to later connect individually (User Level) or use the shared one (Org Level)

#### 4.2 Field Mapping — What Data Appears in Documents
Foxit's admin defines **which CRM fields** appear as placeholders in Foxit documents.

For example, for TechCorp's Salesforce connector:
```
contact.first_name   → shows as "Client First Name" in the document
contact.email        → shows as "Client Email"
opportunity.amount   → shows as "Deal Value"
account.name         → shows as "Company Name"
```
Admin can rename fields, hide sensitive ones, mark some as required, group them.
Every change is versioned — can rollback anytime.

#### 4.3 Internal Application Connection — API or SDK
Foxit's engineering team chooses **how their application talks to IMS**:

| Method | What it means |
|---|---|
| **API Based** | Foxit's backend makes direct REST API calls to IMS (e.g., `POST /api/v1/manifests/resolve`) |
| **SDK Based** | Foxit installs the IMS JavaScript/TypeScript SDK (`@fusion/ims-sdk`) and calls typed methods instead |

Both methods do the same thing — this is just a technical choice for Foxit's developers.

#### 4.4 Org vs User Setup — Configured by Tenant Admin
Foxit's admin also sets the connection mode **per connector per organization**:

```
TechCorp
├── Salesforce → USER LEVEL  (each salesperson connects their own account)
└── HubSpot   → ORG LEVEL   (TechCorp's shared HubSpot for all employees)
```

One organization can have multiple connectors, each with a different mode.

#### 4.5 Connector Settings
For each enabled connector, Foxit's admin can manage:
- Sync frequency (how often CRM data is refreshed — Daily, Hourly, Manual)
- Which CRM objects are enabled (Contact, Account, Opportunity, Lead, etc.)
- Connection status (Active, Pending Auth, Error, Disconnected)
- Re-trigger authentication if the connection expires
- View error logs for failed syncs

#### 4.6 Buy Now URL
Each connector can have a **Buy Now URL** — a link that takes the user to a purchase/cart page.

- If a CRM connector requires an upgrade or paid plan, the Buy Now URL directs the user there
- Example: Clicking "Enable Salesforce Enterprise" shows a Buy Now button → takes the user to the Foxit pricing/cart page

---

## 5. Surface 3 — Tenant User (Inside Foxit's Product)

**Who uses it:** Sarah (an end user at TechCorp — Foxit's customer)

This is **not a separate portal**. This is embedded inside Foxit's own document product. Sarah never sees "IMS" — she just uses Foxit normally.

There are two experiences depending on the connection mode set by the admin:

---

### 5.1 User Level — Sarah Connects Her Own CRM

Sarah is at a company using **User Level** Salesforce.

**What Sarah can do:**

| Action | What Happens |
|---|---|
| **See available connectors** | Sarah opens Foxit settings and sees "Salesforce — Connect" (admin has enabled it for her org) |
| **Connect to connector** | Sarah clicks Connect → goes through Salesforce OAuth → her personal Salesforce account is linked |
| **Place field on document** | When editing a contract, Sarah can drag CRM field placeholders onto the document |
| **Select which field from which connector** | Sarah picks "Client First Name" from Salesforce, "Deal Value" from HubSpot, etc. |

When Sarah sends the contract, IMS fetches data from **Sarah's own Salesforce** to fill the fields.

---

### 5.2 Org Level — Sarah's Company Already Connected

Sarah is at a company using **Org Level** Salesforce.

TechCorp's IT admin already connected the shared Salesforce account. Sarah does **not** need to connect anything herself.

**What Sarah can do:**

| Action | What Happens |
|---|---|
| **Place field on document** | Sarah can drag CRM field placeholders onto the document |
| **Select which field from which connector** | Sarah picks fields from the available connectors (Salesforce, HubSpot) |

Sarah does **not** see a "Connect" button — the connection already exists at company level.
When she sends the contract, IMS fetches data from **TechCorp's shared Salesforce account**.

---

## 6. Full Flow — Start to Finish

```
Step 1 — IMS TEAM (Portal 1)
  Creates Foxit as a Tenant
  Enables Foxit's access to IMS
  Sets default Org/User mode for Foxit's tenant
        ↓

Step 2 — FOXIT ADMIN (Portal 2)
  Creates TechCorp as an Organization under Foxit
  Enables Salesforce for TechCorp → USER LEVEL
  Enables HubSpot for TechCorp → ORG LEVEL
  Configures field maps (which fields from Salesforce/HubSpot appear in documents)
  Sets up role map (TechCorp's "manager" role = ORG_USER, "it_admin" = ORG_ADMIN)
  Chooses API or SDK integration for Foxit's backend
        ↓

Step 3 — SARAH (User Level — Foxit product)
  Opens Foxit → sees "Connect your Salesforce"
  Connects her personal Salesforce account
        ↓

Step 4 — SARAH creates a contract in Foxit
  Drags "Client First Name" (from Salesforce) onto the document
  Drags "Deal Value" (from HubSpot) onto the document
  Sends the contract
        ↓

Step 5 — IMS resolves the document automatically
  Fetches Sarah's Salesforce Contact → fills "Client First Name"
  Fetches TechCorp's HubSpot Opportunity → fills "Deal Value"
  Returns filled document to Foxit
        ↓

Step 6 — Client receives a pre-filled contract
  Ready to review and sign
```

---

## 7. Summary — Who Does What, Where

| Portal / Surface | Used By | Key Actions |
|---|---|---|
| **IMS Admin Portal** | IMS Team | Enable/disable tenants, create tenants, set Org vs User default |
| **Tenant Admin Portal** | Foxit's Admin | Enable CRM connectors, configure field maps, set Org/User per connector, connector settings, Buy Now URL, choose API or SDK |
| **Foxit Product (User Level)** | Sarah (end user) | Connect own CRM, place fields on document, select fields from connectors |
| **Foxit Product (Org Level)** | Sarah (end user) | Place fields on document, select fields from connectors (no connection step needed) |

---

## 8. What Has Been Built So Far

### ✅ IMS Admin Portal — Implemented
- Login with Tenant ID + API Key
- Dashboard (org count, resolve stats, API health)
- Create and list organizations
- Enable CRM connectors with Org Level / User Level choice
- Field Map editor with version history and rollback
- Role Map editor with live test panel
- Audit Logs with org filter and pagination
- Tenant settings with API key rotation

### ⏳ Not Yet Built
| What | Which Portal |
|---|---|
| Enable / Disable Tenant (on/off switch) | IMS Admin Portal |
| Buy Now URL per connector | Tenant Admin Portal |
| Connector settings (sync frequency, error logs, re-auth) | Tenant Admin Portal |
| API vs SDK integration setup guide | Tenant Admin Portal |
| User connect flow (OAuth to personal CRM) | Foxit Product (User Level) |
| Document field canvas (drag & drop fields) | Foxit Product (both levels) |
| Field selector (pick field from connector) | Foxit Product (both levels) |

---

## 9. Live Environment

| Item | Value |
|---|---|
| **IMS Admin Portal URL** | `https://fusion-ims-portal.vercel.app` |
| **API Base URL** | `https://ims-api-xi.vercel.app` |
| **Tenant ID** | `tenant_WemGkzB5hKhSwseh` |
| **API Key** | `ims_live_OU-hxuYwHCv0l30o_iviM9qODmTTT87K` |

### Seeded Test Organizations

| Organization | External ID | Connectors |
|---|---|---|
| Happy Path Corp | `testbed-happy` | Salesforce (USER_LEVEL) + HubSpot (ORG_LEVEL) |
| Partial Failure Inc | `testbed-partial` | Pipedrive (USER_LEVEL) |
| No Connection Ltd | `testbed-pending` | Salesforce (ORG_LEVEL — awaiting admin auth) |
| CRM Down LLC | `testbed-down` | Zoho CRM (simulated fault state) |
