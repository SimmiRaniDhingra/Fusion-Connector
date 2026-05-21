# RBAC Analysis — Fusion Connectors (IMS)

**Date:** 2026-05-16  
**Scope:** Current implementation vs. PLAN_AND_SCOPE 1.md v1.2  
**Files analysed:** `services/ims-api/src/routes/*.ts`, `middleware/auth.ts`

---

## 1. Role Hierarchy (PRD Definition)

```
TENANT_OWNER  ── highest privilege; imsApiKey holder; one per tenant
  └── TENANT_ADMIN  ── assigned by Owner; manages all orgs
        └── ORG_ADMIN  ── scoped to one org; orgToken JWT
              └── ORG_USER  ── end user; sessionToken JWT
```

Each role inherits all permissions of roles below it. `hasRole()` in `@fusion/role-engine` enforces this ordering.

---

## 2. Authentication Model (Implementation)

| Credential | Format | Role Assigned | Source |
|---|---|---|---|
| `imsApiKey` | `ims_live_...` Bearer | Always `TENANT_OWNER` (hardcoded) | `auth.ts:82` |
| `orgToken` | JWT | Role from JWT claim (`ORG_ADMIN`+) | `auth.ts:90-101` |
| `sessionToken` | JWT | Role from JWT claim (`ORG_USER`+) | `auth.ts:90-101` |

---

## 3. User × Feature Coverage Matrix

### Legend
| Symbol | Meaning |
|---|---|
| ✅ | Correctly implemented per PRD |
| ⚠️ | Implemented but with a RBAC gap |
| ❌ | Not implemented (endpoint missing) |
| 🔴 | Implemented with wrong role guard |

---

### 3.1 Tenant Management

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `POST /api/v1/tenants` | None (rate-limited) | None | ✅ | Correct |
| `GET /api/v1/tenants/:id` | `imsApiKey` (any level) | `TENANT_ADMIN` | ✅ | Correct — API key = TENANT_OWNER ≥ TENANT_ADMIN |
| `PATCH /api/v1/tenants/:id` | Owner for security fields; Admin for others | `TENANT_ADMIN` | ⚠️ | **Gap:** `status` (SUSPEND/ACTIVATE) should be TENANT_OWNER only. Currently any API key holder can suspend the tenant. |
| `POST /api/v1/tenants/:id/rotate-key` | `imsApiKey` (Tenant Owner only) | `TENANT_OWNER` | ⚠️ | Guard is correct BUT all API key holders are assigned `TENANT_OWNER` in `auth.ts:82`, so TENANT_ADMIN could rotate the key too. |

---

### 3.2 Organization Management

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `POST /api/v1/orgs` | `imsApiKey` (Tenant Admin+) | `TENANT_ADMIN` | ✅ | Correct |
| `GET /api/v1/orgs` | `imsApiKey` (Tenant Admin+) | `TENANT_ADMIN` | ✅ | Correct |
| `GET /api/v1/orgs/:orgId` | `imsApiKey` OR `orgToken` | `ORG_ADMIN` | ⚠️ | **Gap:** No org-scope check — an `orgToken` for `org_A` can read `org_B` (see §4.2) |
| `PATCH /api/v1/orgs/:orgId` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ⚠️ | Same lateral org-scope gap |

---

### 3.3 Connector Catalog & Lifecycle

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `GET /api/v1/connectors` | `imsApiKey` OR `orgToken` | `ORG_ADMIN` | ⚠️ | **Gap:** `allowedCrmSlugs` tenant filter not applied — all active CRMs returned regardless of tenant config (FR-1.6 unmet) |
| `GET /api/v1/orgs/:orgId/connectors` | `imsApiKey` OR `orgToken` | `ORG_ADMIN` | ⚠️ | Org-scope gap (see §4.2) |
| `POST /api/v1/orgs/:orgId/connectors` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ✅ | Correct; org-tenant ownership verified in handler |
| `GET /api/v1/orgs/:orgId/connectors/:connectorId` | `imsApiKey` OR `orgToken` | `ORG_ADMIN` | ✅ | DB query scoped to orgId |
| `PATCH /api/v1/orgs/:orgId/connectors/:connectorId` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ✅ | Correct |
| `DELETE /api/v1/orgs/:orgId/connectors/:connectorId` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ✅ | Correct |
| `POST /api/v1/orgs/:orgId/connectors/:connectorId/sync` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ✅ | Correct |
| `GET /api/v1/orgs/:orgId/connectors/:connectorId/remote-fields` | `imsApiKey` OR `orgToken` | **❌ Missing** | ❌ | Endpoint not implemented (PRD §6.5.1) |

---

### 3.4 Token Issuance

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `POST /api/v1/tokens/org-token` | `imsApiKey` (Tenant Admin+) | `TENANT_ADMIN` | ⚠️ | **Gap:** Force-upgrades any `ORG_USER` resolved role → `ORG_ADMIN` silently (see §4.4) |
| `POST /api/v1/tokens/user-session` | `imsApiKey` (Tenant/Org Admin) | `ORG_ADMIN` | ✅ | Correct; role map resolution happens inside handler |
| `POST /api/v1/merge/link-token/org` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ✅ | Correct |
| `POST /api/v1/merge/link-token/user` | `imsApiKey` OR `sessionToken` | `ORG_USER` | ✅ | Correct |
| `POST /api/v1/merge/exchange` | `imsApiKey` OR `sessionToken` | **❌ Missing** | ❌ | Public token → account_token exchange not implemented (PRD §6.4.5) |

---

### 3.5 Field Mapping

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `GET .../field-map` | `imsApiKey` OR `orgToken` (field-maps:read) | `ORG_ADMIN` | ⚠️ | Scope `field-maps:read` not enforced — any ORG_ADMIN JWT can read even without the scope |
| `PUT .../field-map` | `imsApiKey` OR `orgToken` (field-maps:write) | `ORG_ADMIN` | ⚠️ | Scope `field-maps:write` not enforced |
| `GET .../field-map/versions` | `imsApiKey` OR `orgToken` | `ORG_ADMIN` | ✅ | Correct |
| `POST .../field-map/rollback` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ✅ | Correct |
| `GET .../field-map/export` | `imsApiKey` OR `orgToken` | `ORG_ADMIN` | ✅ | Correct |
| `POST .../field-map/import` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ✅ | Correct |
| `PATCH .../field-map` | `imsApiKey` OR `orgToken` (field-maps:write) | **❌ Missing** | ❌ | Partial update (upsertFields/removeFields) not implemented — only full PUT exists (PRD §6.5.4) |

---

### 3.6 User Connections (Feature 5 — USER_LEVEL CRM Auth)

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `GET /api/v1/users/:userId/connections` | `imsApiKey` OR `sessionToken` (connections:read) | **❌ Missing** | ❌ | Entire user-connections resource not implemented |
| `GET /api/v1/users/:userId/connections/:crmSlug` | `imsApiKey` OR `sessionToken` | **❌ Missing** | ❌ | Missing |
| `DELETE /api/v1/users/:userId/connections/:crmSlug` | `imsApiKey` OR `sessionToken` (connections:write) | **❌ Missing** | ❌ | Missing |
| `POST /api/v1/users/:userId/connections/:crmSlug/reconnect` | `imsApiKey` OR `sessionToken` | **❌ Missing** | ❌ | Missing |

> **Impact:** USER_LEVEL connectors cannot complete the full auth flow. The Merge Link token is issued (`/merge/link-token/user`) but the resulting `public_token` cannot be exchanged, and user connections cannot be managed.

---

### 3.7 Document Manifest & Resolve

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `POST /api/v1/manifests/validate` | `imsApiKey` OR `sessionToken` (canvas:write) | `ORG_USER` | ⚠️ | Scope `canvas:write` not enforced |
| `POST /api/v1/manifests/resolve` | `imsApiKey` OR `sessionToken` (resolve:execute) | `ORG_USER` | ⚠️ | Scope `resolve:execute` not enforced |
| `POST /api/v1/resolve/preview` | same as resolve | **❌ Missing** | ❌ | Preview resolve (no audit trail) not implemented (PRD §6.7.3) |

---

### 3.8 Audit Logs

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `GET /api/v1/audit-logs` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | **❌ Missing** | ❌ | General audit log not implemented; only resolve-audits exist |
| `GET /api/v1/resolve-audits` | `imsApiKey` (Tenant Admin+) | `TENANT_ADMIN` | ✅ | Correct |
| `GET /api/v1/orgs/:orgId/resolve-audits` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | `ORG_ADMIN` | ✅ | Correct |

---

### 3.9 Webhook Management

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `POST /api/v1/webhooks` | `imsApiKey` (Tenant Admin+) | **❌ Missing** | ❌ | Webhook registration not implemented |
| `GET /api/v1/webhooks` | `imsApiKey` (Tenant Admin+) | **❌ Missing** | ❌ | Missing |
| `DELETE /api/v1/webhooks/:webhookId` | `imsApiKey` (Tenant Owner) | **❌ Missing** | ❌ | Missing |
| `POST /api/v1/webhooks/test` | `imsApiKey` (Tenant Admin+) | **❌ Missing** | ❌ | Missing |

---

### 3.10 Admin Management (Sections 6.10–6.14)

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status |
|---|---|---|---|
| `GET /api/v1/tenants/:id/admins` | `imsApiKey` (Owner only) | **❌ Missing** | ❌ |
| `POST /api/v1/tenants/:id/admins` | `imsApiKey` (Owner only) | **❌ Missing** | ❌ |
| `PATCH /api/v1/tenants/:id/admins/:assignmentId` | `imsApiKey` (Owner only) | **❌ Missing** | ❌ |
| `DELETE /api/v1/tenants/:id/admins/:assignmentId` | `imsApiKey` (Owner only) | **❌ Missing** | ❌ |
| `POST /api/v1/tenants/:id/admins/:assignmentId/resend-invite` | `imsApiKey` (Owner only) | **❌ Missing** | ❌ |
| `GET /api/v1/orgs/:orgId/admins` | `imsApiKey` OR `orgToken` (ORG_ADMIN+) | **❌ Missing** | ❌ |
| `POST /api/v1/orgs/:orgId/admins` | `imsApiKey` (Admin+) OR `orgToken` (if self-assign enabled) | **❌ Missing** | ❌ |
| `POST /api/v1/orgs/admins/bulk` | `imsApiKey` (Tenant Admin+) | **❌ Missing** | ❌ |
| `PATCH/DELETE /api/v1/orgs/:orgId/admins/:assignmentId` | `imsApiKey` OR `orgToken` (ORG_ADMIN) | **❌ Missing** | ❌ |
| `POST /api/v1/tenants/:id/transfer-ownership` | `imsApiKey` (Owner only) | **❌ Missing** | ❌ |
| `POST /api/v1/tenants/:id/transfer-ownership/:transferId/accept` | Invite token (self-auth) | **❌ Missing** | ❌ |
| `DELETE /api/v1/tenants/:id/transfer-ownership/:transferId` | `imsApiKey` (Owner only) | **❌ Missing** | ❌ |
| `POST /api/v1/invitations/:inviteToken/accept` | None (self-auth) | **❌ Missing** | ❌ |
| `GET /api/v1/tenants/:id/invitations` | `imsApiKey` (Owner only) | **❌ Missing** | ❌ |

> **All Admin Management endpoints are unimplemented.** This is the largest missing surface area.

---

### 3.11 Role Map

| Endpoint | PRD Required Auth | Impl. `requireRole()` | Status | Notes |
|---|---|---|---|---|
| `GET /api/v1/tenants/:id/role-map` | `imsApiKey` (Tenant Admin+) | `TENANT_ADMIN` | ✅ | Correct |
| `PUT /api/v1/tenants/:id/role-map` | `imsApiKey` (Tenant Admin+) | `TENANT_ADMIN` | ✅ | Correct; blocks TENANT_OWNER from being mapped |
| `POST /api/v1/tenants/:id/role-map/test` | `imsApiKey` (Tenant Admin+) | `TENANT_ADMIN` | ✅ | Correct |

---

## 4. RBAC Gaps & Security Issues

### 4.1 🔴 CRITICAL: No TENANT_OWNER vs TENANT_ADMIN Distinction for API Keys

**Location:** `middleware/auth.ts:82`
```typescript
request.imsAuth = {
  imsRole: 'TENANT_OWNER', // ← ALL API key holders get TENANT_OWNER
  ...
}
```

**Problem:** The PRD defines two distinct imsApiKey-level roles:
- `TENANT_OWNER` — rotate key, transfer ownership, assign Tenant Admins
- `TENANT_ADMIN` — manage orgs, cannot rotate key or assign Tenant Admins

But today everyone holding `imsApiKey` is silently elevated to `TENANT_OWNER`. The `rotate-key` guard (`requireRole('TENANT_OWNER')`) is therefore meaningless — any Tenant Admin would pass it.

**PRD Reference:** Section 3.2.2 & 5.2

**Fix Required:**
- Introduce separate API keys per admin role (`TENANT_ADMIN` gets a distinct scoped key), OR
- Move Tenant Admins to JWT-based `adminToken` (flagged as future scope in PRD §5.2), OR
- Store a `role` column on the `api_keys` table and assign it at key-issuance time

---

### 4.2 🔴 HIGH: Missing Org-Scope Check on JWT Auth

**Affected routes:** `GET /orgs/:orgId`, `PATCH /orgs/:orgId`, `GET /orgs/:orgId/connectors`, and all connector/field-map routes that accept an `orgToken`

**Problem:** When a JWT-authenticated caller hits a route with an `:orgId` path parameter, the middleware only checks that the caller has the minimum role (`ORG_ADMIN`) but does NOT verify that `req.imsAuth.orgId === req.params.orgId`.

An Org Admin for `org_A` who holds a valid `orgToken` could read and modify resources for `org_B` by simply changing the URL.

**Example exploit:**
```
# Attacker holds orgToken for org_A
GET /api/v1/orgs/org_B/connectors   → 200 OK (should be 403)
GET /api/v1/orgs/org_B/connectors/conn_1/field-map  → 200 OK (should be 403)
```

**Fix Required:** Add an org-scope guard to all `org/:orgId` routes:
```typescript
// In handler, after requireRole('ORG_ADMIN'):
if (req.imsAuth.credentialType === 'jwt' && req.imsAuth.orgId !== req.params.orgId) {
  return sendError(reply, 'FORBIDDEN', 'Token is not scoped to this org.')
}
```

---

### 4.3 🔴 HIGH: Tenant Suspension Not Checked for JWT Holders

**Location:** `middleware/auth.ts` — JWT branch (lines 87-101)

**Problem:** When the tenant is suspended, only API key holders are blocked (line 76-79). An `orgToken` or `sessionToken` issued before suspension remains usable for up to 15 minutes. For an intentional suspension (e.g., billing, abuse), this is a real gap.

**PRD Reference:** Section 3.2.4 — `SUSPENDED` state blocks access immediately.

**Fix Required:** Add tenant status check in the JWT auth branch:
```typescript
const tenant = await db.query.tenants.findFirst({ where: eq(tenants.id, payload.tenantId) })
if (!tenant || tenant.status === 'SUSPENDED') {
  return sendError(reply, 'FORBIDDEN', 'Tenant is suspended.')
}
```

---

### 4.4 ⚠️ MEDIUM: Silent Privilege Escalation in org-token Issuance

**Location:** `routes/tokens.ts:90-92`
```typescript
const effectiveRole: ImsRole =
  resolved.imsRole === 'ORG_USER' ? 'ORG_ADMIN' : resolved.imsRole
```

**Problem:** If an `externalRole` resolves (via Role Map) to `ORG_USER`, the code silently upgrades it to `ORG_ADMIN` for the org-token. This means a user who should only have `ORG_USER` access could be issued an `orgToken` granting `ORG_ADMIN` permissions if the caller uses the wrong endpoint.

**PRD Reference:** Section 6.4.1 — org-token is explicitly for Org Admin embed; callers should use `user-session` for ORG_USER roles.

**Fix Required:** Return a `403 FORBIDDEN` instead of silently escalating:
```typescript
if (resolved.imsRole === 'ORG_USER') {
  return sendError(reply, 'FORBIDDEN', 'org-token requires ORG_ADMIN or higher. Use /tokens/user-session for ORG_USER roles.')
}
```

---

### 4.5 ⚠️ MEDIUM: Non-Deterministic imsUserId Per Session

**Location:** `routes/tokens.ts:144`
```typescript
const imsUserId = ids.user() // ← generates a NEW random ID every call
```

**Problem:** Every call to `POST /tokens/user-session` generates a brand-new random `imsUserId`. This breaks:
- Resolve audit linkage (same user's audits cannot be correlated across sessions)
- Future user-connection lookups (once user-connections endpoint is built, `GET /users/:userId/connections` will never find anything because the ID was different last session)
- The PRD's intent: user identity should be deterministic from `tenantId + externalUserId`

**Fix Required:** Derive `imsUserId` deterministically:
```typescript
// Stable UUID derived from tenant + external user
const imsUserId = uuidv5(`${tenantId}:${externalUserId}`, NAMESPACE_UUID)
```

---

### 4.6 ⚠️ MEDIUM: Scope Checks Not Enforced on Field Maps and Canvas Routes

**Problem:** JWT scopes (`field-maps:read`, `field-maps:write`, `canvas:write`, `resolve:execute`) are defined in token issuance and written into JWT claims, but `requireRole()` is called without `requiredScopes` on the routes that need them.

**PRD Reference:** Section 5.2 & 6.4 — scopes exist to allow fine-grained access beyond role alone.

**Affected routes:**
- `GET/PUT .../field-map` — should check `field-maps:read` / `field-maps:write`
- `POST /manifests/validate` — should check `canvas:write`
- `POST /manifests/resolve` — should check `resolve:execute`

**Fix Required:** Pass `requiredScopes` to `requireRole()`:
```typescript
requireRole('ORG_ADMIN', ['field-maps:write'])
requireRole('ORG_USER', ['resolve:execute'])
```

---

### 4.7 ⚠️ LOW: Connector Catalog Ignores `allowedCrmSlugs`

**Location:** `routes/connectors.ts:56-59`

**Problem:** `GET /api/v1/connectors` returns all active CRMs from the catalog without filtering by the tenant's `allowedCrmSlugs` setting. A tenant that restricted connectors to `["salesforce", "hubspot"]` would still see the full 20+ CRM list.

**PRD Reference:** FR-1.6 — "Respects `allowedCrmSlugs` configured by the Tenant."

**Fix Required:**
```typescript
const tenant = await db.query.tenants.findFirst({ where: eq(tenants.id, req.imsAuth.tenantId) })
if (tenant?.allowedCrmSlugs?.length) {
  conditions.push(inArray(connectorCatalog.crmSlug, tenant.allowedCrmSlugs))
}
```

---

## 5. Missing Endpoints Summary

| Domain | Missing Count | Highest Impact |
|---|---|---|
| Admin Management (Tenant Admins, Org Admins, Invites, Ownership Transfer) | 15 endpoints | 🔴 Blocks the entire invite/assign workflow |
| User Connections (Feature 5) | 4 endpoints | 🔴 USER_LEVEL connectors non-functional end-to-end |
| Webhooks | 4 endpoints | 🔴 No event delivery to Foxit's backend |
| Merge Token Exchange | 1 endpoint | 🔴 Cannot complete CRM OAuth after Merge Link |
| General Audit Logs | 1 endpoint | ⚠️ Only resolve-audits exist |
| Remote Fields | 1 endpoint | ⚠️ Cannot list available CRM custom fields |
| Preview Resolve | 1 endpoint | ⚠️ No safe pre-send preview |
| PATCH Field Map (partial update) | 1 endpoint | ⚠️ Only full-replace PUT exists |
| **Total** | **28 endpoints** | |

---

## 6. PRD Permission Matrix vs Implementation

The PRD defines this permission matrix (Section 3.2.3). Below is the implementation status for each row:

| Permission | T.Owner | T.Admin | Org.Admin | Org.User | Impl. Status |
|---|:---:|:---:|:---:|:---:|---|
| Register / update tenant | ✅ | ❌ | ❌ | ❌ | ⚠️ Update allows TENANT_ADMIN (all API key holders = TENANT_OWNER) |
| Rotate `imsApiKey` | ✅ | ❌ | ❌ | ❌ | ⚠️ Guard exists but all API key holders bypass it (Gap §4.1) |
| Transfer tenant ownership | ✅ | ❌ | ❌ | ❌ | ❌ Endpoint missing |
| Assign / revoke Tenant Admins | ✅ | ❌ | ❌ | ❌ | ❌ Endpoint missing |
| Assign / revoke Org Admins | ✅ | ✅ | ✅* | ❌ | ❌ Endpoint missing |
| Create orgs | ✅ | ✅ | ❌ | ❌ | ✅ Correct |
| Enable / disconnect connectors (any org) | ✅ | ✅ | ❌ | ❌ | ✅ Correct (API key = tenant-wide) |
| Enable / disconnect connectors (own org) | ✅ | ✅ | ✅ | ❌ | ⚠️ Org-scope not enforced for JWT (Gap §4.2) |
| Manage field maps (own org) | ✅ | ✅ | ✅ | ❌ | ⚠️ Scopes not enforced; org-scope gap |
| Issue `orgToken` (any org) | ✅ | ✅ | ❌ | ❌ | ✅ Correct |
| Issue `sessionToken` | ✅ | ✅ | ✅ | ❌ | ✅ Correct |
| Connect personal CRM | ✅ | ✅ | ✅ | ✅ | ❌ `/merge/link-token/user` exists but exchange + storage missing |
| Trigger document resolve | ✅ | ✅ | ✅ | ✅ | ✅ Correct (ORG_USER+) |
| Configure Tenant Role Map | ✅ | ✅ | ❌ | ❌ | ✅ Correct |
| View tenant-wide audit logs | ✅ | ✅ | ❌ | ❌ | ✅ Correct (resolve-audits only) |
| View org-level audit logs | ✅ | ✅ | ✅ | ❌ | ✅ Correct |
| Manage webhooks | ✅ | ✅ | ❌ | ❌ | ❌ Endpoint missing |
| View connector catalog | ✅ | ✅ | ✅ | ❌ | ⚠️ allowedCrmSlugs filter missing (FR-1.6) |

---

## 7. Remediation Priority

| Priority | Issue | Effort |
|---|---|---|
| 🔴 P0 | Gap §4.1 — All API keys treated as TENANT_OWNER (no Owner vs Admin split) | High |
| 🔴 P0 | Gap §4.2 — Org-scope not enforced for JWT holders (lateral movement) | Low |
| 🔴 P0 | Missing: User Connections endpoints (USER_LEVEL flow broken end-to-end) | Medium |
| 🔴 P0 | Missing: Merge token exchange endpoint | Low |
| 🔴 P1 | Gap §4.3 — Tenant suspension not checked for JWT holders | Low |
| 🔴 P1 | Missing: Webhook management endpoints | Medium |
| 🔴 P1 | Missing: Admin Management endpoints (invite, assign, revoke) | High |
| ⚠️ P2 | Gap §4.4 — Silent ORG_USER → ORG_ADMIN escalation in org-token | Low |
| ⚠️ P2 | Gap §4.5 — Non-deterministic imsUserId per session | Low |
| ⚠️ P2 | Gap §4.6 — JWT scopes not enforced on field-map and canvas routes | Low |
| ⚠️ P3 | Gap §4.7 — allowedCrmSlugs not applied to catalog endpoint | Low |
| ⚠️ P3 | Missing: PATCH field map (partial update) | Low |
| ⚠️ P3 | Missing: Preview resolve endpoint | Low |
| ⚠️ P3 | Missing: General audit log endpoint | Low |

---

## 8. What Is Correctly Implemented

The following RBAC boundaries are correctly enforced and match the PRD:

- ✅ `POST /api/v1/tenants` — open registration, no auth required
- ✅ `POST /api/v1/tenants/:id/rotate-key` — correctly requires `TENANT_OWNER` (gap is upstream in key assignment)
- ✅ `POST /api/v1/orgs` and `GET /api/v1/orgs` — correctly requires `TENANT_ADMIN`
- ✅ All connector enable/update/delete/sync routes — correctly requires `ORG_ADMIN`
- ✅ Org-level link token — correctly requires `ORG_ADMIN`
- ✅ User-level link token — correctly requires `ORG_USER`
- ✅ Field map CRUD (all 6 routes) — correctly requires `ORG_ADMIN`
- ✅ Role map GET/PUT/test — correctly requires `TENANT_ADMIN`; correctly blocks `TENANT_OWNER` from being mapped
- ✅ Resolve manifest — correctly accessible to `ORG_USER` (all users can resolve)
- ✅ Tenant-scoped resolve audits — correctly requires `TENANT_ADMIN`
- ✅ Org-scoped resolve audits — correctly requires `ORG_ADMIN`
- ✅ Tenant isolation — all queries scope by `req.imsAuth.tenantId` preventing cross-tenant data access
- ✅ `TENANT_OWNER` cannot appear in Role Map (actively blocked in role map PUT handler)
