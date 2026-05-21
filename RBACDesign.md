# IMS RBAC Design

**PRD Reference:** Plan & Scope v1.2  
**Date:** 2026-05-17  
**Scope:** Full RBAC architecture for the IMS API — covers credential types, role hierarchy, scope matrix, org isolation, token issuance rules, and a complete list of implementation changes mapped to source files.

---

## 1. The Three Auth Layers

Every IMS API request passes through three enforcement layers in sequence. All three must pass.

```
Layer 1 — Credential    Is the token real and unexpired?
Layer 2 — Role          Does the caller's role meet the minimum for this endpoint?
Layer 3 — Scope         Does the token carry the specific scope this action needs?
Layer 4 — Resource      Does the caller's org match the org being accessed?
```

> Layer 4 (Resource/Org isolation) only applies to JWT callers. API-key holders can access any org within their tenant.

---

## 2. Credential Types

IMS recognises three credential shapes. The auth middleware must detect the shape and fill `request.imsAuth` accordingly.

```
┌─────────────────────────────────────────────────────────────────────────────┐
│  Credential              │  Who holds it       │  Role assigned             │
├──────────────────────────┼─────────────────────┼────────────────────────────┤
│  ims_live_…              │  TENANT_OWNER /      │  TENANT_OWNER              │
│  (long-lived API key)    │  Foxit server        │  (all permissions)         │
├──────────────────────────┼─────────────────────┼────────────────────────────┤
│  orgToken  (JWT, 15 min) │  Org Admin browser   │  ORG_ADMIN (or higher)    │
│                          │  mounted in embed    │  resolved via Role Map     │
├──────────────────────────┼─────────────────────┼────────────────────────────┤
│  sessionToken (JWT,15min)│  Org User browser    │  ORG_USER (resolved via   │
│                          │  mounted in embed    │  Role Map)                 │
└──────────────────────────┴─────────────────────┴────────────────────────────┘
```

**API key → always TENANT_OWNER.** The PRD says the `imsApiKey` is issued to and held by the Tenant Owner's server. Tenant Admins share the same key via the server (§5.2). A future `adminToken` (§16) will add sub-owner role distinction. For now, every valid `ims_live_…` key = full TENANT_OWNER access.

**JWT tokens carry a frozen role claim.** The role is resolved at token issuance time (via the Role Map + explicit assignment lookup) and embedded as a signed JWT claim. No re-resolution on each request — the JWT is trusted for its duration.

---

## 3. Role Hierarchy

```
TENANT_OWNER  (weight 40) — one per tenant, full control
      │
TENANT_ADMIN  (weight 30) — assigned by Owner; all org management
      │
  ORG_ADMIN   (weight 20) — assigned per org; manages one org only
      │
  ORG_USER    (weight 10) — end user; CRM connect + resolve + canvas
```

`hasRole(actual, required)` passes when `ROLE_WEIGHT[actual] >= ROLE_WEIGHT[required]`.  
A TENANT_OWNER passes every role check. An ORG_USER fails any check requiring ORG_ADMIN or higher.

---

## 4. Scope Matrix

Scopes travel inside JWTs. API-key holders never carry scopes — they have all permissions implicitly.

### 4.1 orgToken scopes (Org Admin surface)

| Scope | What it gates |
|---|---|
| `marketplace:read` | `GET /api/v1/connectors` (catalog) |
| `connectors:read` | `GET /api/v1/orgs/:id/connectors` and detail |
| `connectors:write` | `POST`, `PATCH`, `DELETE` connectors; sync; link-token/org |
| `field-maps:read` | `GET` field map, versions, remote fields |
| `field-maps:write` | `PUT`, `PATCH` field map; rollback; export |
| `user-connections:read` | `GET /api/v1/users/:id/connections` (admin view) |

### 4.2 sessionToken scopes (Org User surface)

| Scope | What it gates |
|---|---|
| `connections:read` | `GET /api/v1/users/:id/connections` (own only) |
| `connections:write` | `POST /api/v1/merge/link-token/user`; exchange; disconnect own |
| `resolve:execute` | `POST /api/v1/resolve` and `/resolve/preview` |
| `canvas:read` | `GET` field map (read-only canvas view) |
| `canvas:write` | `POST /api/v1/manifests/validate` |

### 4.3 Scope enforcement rules

1. **API-key callers** — no scope check; they have implicit full access
2. **JWT callers** — every route that needs a scope must declare it in `requireRole(role, [scopes])`; the middleware enforces all declared scopes
3. **Scope bleed prevention** — an `orgToken` must never carry user scopes (`connections:*`, `resolve:*`, `canvas:*`); a `sessionToken` must never carry admin scopes (`connectors:*`, `field-maps:*`). This is enforced at issuance by `filterScopes`.

---

## 5. Auth Decision Tree (full flow)

```
Request arrives with Authorization: Bearer <credential>
│
├── No header → 401 UNAUTHORIZED
│
├── credential starts with "ims_live_" → API KEY PATH
│   │
│   ├── Look up by prefix (8 chars) in api_keys table
│   ├── No match / hash mismatch → 401
│   ├── revokedAt IS NOT NULL → 401
│   ├── tenant.status = SUSPENDED → 403
│   └── OK → imsAuth { role: TENANT_OWNER, credentialType: 'api-key', tenantId }
│
└── anything else → JWT PATH
    │
    ├── Signature invalid / expired → 401
    ├── issuer ≠ "ims.io" → 401
    ├── [NEW] tenant.status = SUSPENDED → 403   ← currently missing
    └── OK → imsAuth { role: JWT.imsRole, scopes: JWT.scopes,
                        orgId: JWT.orgId, credentialType: 'jwt', tenantId }
    
    After credential resolution (both paths):
    │
    ├── hasRole(imsAuth.role, minRole) = false → 403
    ├── credentialType='jwt' AND missing required scopes → 403
    └── [Resource check — per-route, not in middleware]
        └── credentialType='jwt' AND imsAuth.orgId ≠ route :orgId → 403
```

---

## 6. Org Isolation Rules

Org isolation is **not** enforced in the generic `requireRole` middleware because not every route has an `:orgId` parameter. Each route that deals with a specific org must call `assertOrgScope` after the middleware.

**Rule:** If the caller holds a JWT with `orgId: X`, any route that operates on org `Y ≠ X` must return 403, regardless of the caller's role weight.

**Exception:** API-key callers (`credentialType: 'api-key'`) skip the org check — they can access all orgs in their tenant.

```typescript
// Pattern every org-scoped route must follow:
const targetOrgId = req.params.orgId
if (!assertOrgScope(req, reply, targetOrgId)) return  // sends 403 and returns false
```

---

## 7. Token Issuance Rules

### 7.1 orgToken (`POST /api/v1/tokens/org-token`)

| Rule | Current | Correct |
|---|---|---|
| Caller minimum role | `TENANT_ADMIN` ✅ | `TENANT_ADMIN` |
| Org belongs to tenant | Checked ✅ | Checked |
| Caller JWT orgId must match body orgId | ❌ Not checked | Must check |
| Resolve externalRole via Role Map | ✅ | Role Map + explicit assignment DB lookup |
| Resolved role < ORG_ADMIN → 403 | ❌ Silently promoted | Must 403 |
| Resolved role = TENANT_OWNER via Role Map | N/A (blocked by role-engine) | Must 403 |
| Allowed scopes | `ORG_TOKEN_SCOPES` ✅ | No user scopes in orgToken |

### 7.2 sessionToken (`POST /api/v1/tokens/user-session`)

| Rule | Current | Correct |
|---|---|---|
| Caller minimum role | `ORG_ADMIN` ✅ | `ORG_ADMIN` |
| Org belongs to tenant | Checked ✅ | Checked |
| Caller JWT orgId must match body orgId | ❌ Not checked | Must check |
| Resolve externalRole via Role Map | ✅ | Role Map + explicit assignment DB lookup |
| imsUserId derivation | ❌ Random `ids.user()` | Deterministic from `SHA-256(tenantId:orgId:externalUserId)` |
| Allowed scopes | `USER_SESSION_SCOPES` ✅ | No admin scopes in sessionToken |

### 7.3 Explicit assignment lookup

At token issuance, after resolving via Role Map, IMS must check the explicit assignment tables:

```
For orgToken:
  1. Query orgAdmins WHERE orgId = body.orgId AND externalUserId = body.externalUserId AND state = 'ACTIVE'
  2. If found → use that role (EXPLICIT beats ROLE_MAP)
  3. If SUSPENDED → 403

For sessionToken:
  1. Same query — check if the user has an explicit ORG_ADMIN override
  2. SUSPENDED explicit assignments → 403
```

---

## 8. Current Implementation Gaps (Priority Order)

### P0 — Security / Correctness

| # | Gap | Location | Fix |
|---|---|---|---|
| P0-1 | JWT callers can access any org regardless of `orgId` claim | Every org-scoped route | Add `assertOrgScope(req, reply, orgId)` after `requireRole` |
| P0-2 | JWT callers' tenant suspension never checked | `auth.ts` JWT branch | Query `tenants` table; 403 if `SUSPENDED` |
| P0-3 | `orgToken` silently promotes `ORG_USER → ORG_ADMIN` | `tokens.ts:91` | Return `403 FORBIDDEN` if resolved role < `ORG_ADMIN` |
| P0-4 | Org-token caller's own JWT `orgId` not validated against `body.orgId` | `tokens.ts` | Check `req.imsAuth.orgId` matches `body.orgId` for JWT callers |

### P1 — Data Integrity

| # | Gap | Location | Fix |
|---|---|---|---|
| P1-1 | `imsUserId` is random on every session | `tokens.ts:144` | Use `deriveImsUserId(tenantId, orgId, externalUserId)` |
| P1-2 | Explicit assignments never checked at token issuance | `tokens.ts` | Query `orgAdmins` / `tenantAdmins` before role resolution |
| P1-3 | `GET /api/v1/connectors` ignores `allowedCrmSlugs` | `connectors.ts:57` | Filter catalog by `tenant.allowedCrmSlugs` |

### P2 — Missing Scope Enforcement

| # | Gap | Location | Fix |
|---|---|---|---|
| P2-1 | Routes don't declare required scopes | All routes | Pass `requiredScopes` arg to every `requireRole` call |
| P2-2 | `ORG_ADMIN` in role-engine gets all scopes including user scopes | `role-engine` | Remove `connections:*`, `resolve:*`, `canvas:*` from `ORG_ADMIN` scope set |
| P2-3 | `POST /api/v1/merge/link-token/org` doesn't check org-scope | `connectors.ts:295` | Add `assertOrgScope` |
| P2-4 | Field map routes don't enforce `field-maps:read`/`write` scopes | `fieldMaps.ts` | Add scope declarations |

### P3 — Missing Endpoints

| Feature | Missing endpoints (count) |
|---|---|
| User connections (Feature 5) | 4 |
| Admin management — Tenant Admins (§6.10) | 5 |
| Admin management — Org Admins (§6.11) | 4 |
| Bulk Org Admin assign (§6.11.3) | 1 |
| Ownership transfer (§6.12) | 3 |
| Webhooks (§6.8) | 3 |
| Audit logs (§6.9) | 1 |
| Merge exchange / preview resolve | 2 |
| Role map test (§6.13.3) | 1 |
| Remote fields (§6.5.1) | 1 |

---

## 9. Implementation Plan

### 9.1 `packages/shared-types/src/roles.ts` — No changes needed

Scope list and ImsRole type are correct.

### 9.2 `packages/role-engine/src/index.ts` — Fix scope matrix

**Problem:** `ORG_ADMIN` has all scopes including user scopes (`connections:write`, `resolve:execute`, `canvas:write`). This is wrong — those scopes belong on `sessionToken`, not `orgToken`. The scope matrix in the role engine should reflect what the *role* is capable of, but the actual token scopes are controlled by `filterScopes` at issuance time using `ORG_TOKEN_SCOPES` / `USER_SESSION_SCOPES`.

**Decision:** Keep role-engine scope matrix as-is (it represents full capability). The `filterScopes` in tokens.ts already enforces which scopes go into which token type. This is the right design — role = capability ceiling, token = actual granted subset.

**Only change:** `TENANT_OWNER` scope list should include `admin:*` scopes for future use. No code change required now.

### 9.3 `services/ims-api/src/middleware/auth.ts` — Two fixes

1. Add tenant suspension check for JWT callers (currently only done for API-key)
2. Document that API-key = TENANT_OWNER is intentional

### 9.4 `services/ims-api/src/lib/guards.ts` — NEW FILE

Central helpers used by all route handlers:

```typescript
assertOrgScope(req, reply, orgId)     // org isolation for JWT callers
assertCrmAllowed(req, reply, crmSlug) // tenant allowedCrmSlugs enforcement
deriveImsUserId(tenantId, orgId, externalUserId) // stable user ID
```

### 9.5 `services/ims-api/src/routes/tokens.ts` — Three fixes

1. Remove silent `ORG_USER → ORG_ADMIN` promotion; return 403
2. Replace `ids.user()` with `deriveImsUserId(...)`
3. Add explicit assignment DB lookup before role resolution
4. Add JWT org-scope check (`assertOrgScope`)

### 9.6 `services/ims-api/src/routes/connectors.ts` — Two fixes

1. Filter catalog by `tenant.allowedCrmSlugs`
2. Add `assertOrgScope` on all `:orgId` routes
3. Add required scopes to all `requireRole` calls

### 9.7 `services/ims-api/src/routes/fieldMaps.ts` — One fix

Add `assertOrgScope` and declare `field-maps:read`/`write` scopes.

---

## 10. Route Permission Table (complete)

Every IMS API endpoint with its minimum role, required scopes, and org-isolation rule.

| Method | Path | Min Role | Required Scopes (JWT) | Org Isolated |
|---|---|---|---|---|
| POST | `/api/v1/tenants` | none (public) | — | — |
| GET | `/api/v1/tenants/:id` | TENANT_OWNER | — | — |
| PATCH | `/api/v1/tenants/:id` | TENANT_ADMIN | — | — |
| POST | `/api/v1/tenants/:id/rotate-key` | TENANT_OWNER | — | — |
| POST | `/api/v1/orgs` | TENANT_ADMIN | — | — |
| GET | `/api/v1/orgs/:id` | ORG_ADMIN | `connectors:read` | ✅ |
| GET | `/api/v1/orgs/:id/connectors` | ORG_ADMIN | `connectors:read` | ✅ |
| POST | `/api/v1/tokens/org-token` | TENANT_ADMIN | — | jwt orgId→body orgId |
| POST | `/api/v1/tokens/user-session` | ORG_ADMIN | — | jwt orgId→body orgId |
| GET | `/api/v1/connectors` (catalog) | ORG_ADMIN | `marketplace:read` | — (tenant filter) |
| POST | `/api/v1/orgs/:id/connectors` | ORG_ADMIN | `connectors:write` | ✅ |
| GET | `/api/v1/orgs/:id/connectors/:cid` | ORG_ADMIN | `connectors:read` | ✅ |
| PATCH | `/api/v1/orgs/:id/connectors/:cid` | ORG_ADMIN | `connectors:write` | ✅ |
| DELETE | `/api/v1/orgs/:id/connectors/:cid` | ORG_ADMIN | `connectors:write` | ✅ |
| POST | `/api/v1/orgs/:id/connectors/:cid/sync` | ORG_ADMIN | `connectors:write` | ✅ |
| POST | `/api/v1/merge/link-token/org` | ORG_ADMIN | `connectors:write` | ✅ |
| POST | `/api/v1/merge/link-token/user` | ORG_USER | `connections:write` | ✅ |
| POST | `/api/v1/merge/exchange` | ORG_USER | `connections:write` | ✅ |
| GET | `/api/v1/orgs/:id/connectors/:cid/field-map` | ORG_ADMIN | `field-maps:read` | ✅ |
| PUT | `/api/v1/orgs/:id/connectors/:cid/field-map` | ORG_ADMIN | `field-maps:write` | ✅ |
| PATCH | `/api/v1/orgs/:id/connectors/:cid/field-map` | ORG_ADMIN | `field-maps:write` | ✅ |
| GET | `/api/v1/orgs/:id/connectors/:cid/field-map/versions` | ORG_ADMIN | `field-maps:read` | ✅ |
| POST | `/api/v1/orgs/:id/connectors/:cid/field-map/rollback` | ORG_ADMIN | `field-maps:write` | ✅ |
| GET | `/api/v1/orgs/:id/connectors/:cid/remote-fields` | ORG_ADMIN | `field-maps:read` | ✅ |
| GET | `/api/v1/users/:uid/connections` | ORG_USER | `connections:read` | uid must match sub |
| GET | `/api/v1/users/:uid/connections/:slug` | ORG_USER | `connections:read` | uid must match sub |
| DELETE | `/api/v1/users/:uid/connections/:slug` | ORG_USER | `connections:write` | uid must match sub |
| POST | `/api/v1/users/:uid/connections/:slug/reconnect` | ORG_USER | `connections:write` | uid must match sub |
| POST | `/api/v1/manifests/validate` | ORG_USER | `canvas:write` | — |
| POST | `/api/v1/resolve` | ORG_USER | `resolve:execute` | — |
| POST | `/api/v1/resolve/preview` | ORG_USER | `resolve:execute` | — |
| GET | `/api/v1/resolve-audits` | TENANT_ADMIN | — | — |
| GET | `/api/v1/orgs/:id/resolve-audits` | ORG_ADMIN | — | ✅ |
| GET | `/api/v1/tenants/:id/role-map` | TENANT_ADMIN | — | — |
| PUT | `/api/v1/tenants/:id/role-map` | TENANT_ADMIN | — | — |
| POST | `/api/v1/tenants/:id/role-map/test` | TENANT_ADMIN | — | — |
| GET | `/api/v1/tenants/:id/admins` | TENANT_OWNER | — | — |
| POST | `/api/v1/tenants/:id/admins` | TENANT_OWNER | — | — |
| PATCH | `/api/v1/tenants/:id/admins/:aid` | TENANT_OWNER | — | — |
| DELETE | `/api/v1/tenants/:id/admins/:aid` | TENANT_OWNER | — | — |
| POST | `/api/v1/tenants/:id/admins/:aid/resend-invite` | TENANT_OWNER | — | — |
| GET | `/api/v1/orgs/:id/admins` | ORG_ADMIN | — | ✅ |
| POST | `/api/v1/orgs/:id/admins` | TENANT_ADMIN | — | allowSelfAssign check |
| POST | `/api/v1/orgs/admins/bulk` | TENANT_ADMIN | — | — |
| PATCH | `/api/v1/orgs/:id/admins/:aid` | TENANT_ADMIN | — | — |
| DELETE | `/api/v1/orgs/:id/admins/:aid` | TENANT_ADMIN | — | — |
| POST | `/api/v1/tenants/:id/transfer-ownership` | TENANT_OWNER | — | — |
| POST | `/api/v1/tenants/:id/transfer-ownership/:tid/accept` | none (invite token) | — | — |
| DELETE | `/api/v1/tenants/:id/transfer-ownership/:tid` | TENANT_OWNER | — | — |
| POST | `/api/v1/webhooks` | TENANT_ADMIN | — | — |
| GET | `/api/v1/webhooks` | TENANT_ADMIN | — | — |
| POST | `/api/v1/webhooks/test` | TENANT_ADMIN | — | — |
| GET | `/api/v1/audit-logs` | TENANT_ADMIN | — | orgId filter enforced in handler |
| POST | `/api/v1/invitations/:token/accept` | none (invite token) | — | — |

---

## 11. User-Connection Isolation Rule

For user-connection routes (`/api/v1/users/:uid/connections/…`), the isolation rule is different from org isolation. It is **user isolation**:

- API-key callers (Tenant Owner) can read any user's connections
- ORG_ADMIN orgToken can read connections for users in their org (`user-connections:read` scope)
- ORG_USER sessionToken can **only** read/write connections where `uid = JWT.sub` (their own)

```typescript
function assertUserScope(req: FastifyRequest, reply: FastifyReply, targetUid: string): boolean {
  if (req.imsAuth.credentialType === 'api-key') return true
  
  const isOrgAdmin = hasRole(req.imsAuth.imsRole, 'ORG_ADMIN')
  const isOwnRecord = req.imsAuth.sub === targetUid
  
  if (!isOrgAdmin && !isOwnRecord) {
    sendError(reply, 'FORBIDDEN', 'You can only access your own connections.')
    return false
  }
  return true
}
```

---

## 12. imsUserId Derivation

The `imsUserId` must be **stable** across sessions. The same external user should always produce the same `imsUserId` so their CRM connections persist.

**Algorithm:**

```typescript
import { createHash } from 'node:crypto'

export function deriveImsUserId(
  tenantId: string,
  orgId: string,
  externalUserId: string,
): string {
  // SHA-256 of the composite key, truncated to 24 hex chars
  const hash = createHash('sha256')
    .update(`${tenantId}:${orgId}:${externalUserId}`)
    .digest('hex')
    .slice(0, 24)
  return `usr_${hash}`
}
```

This is deterministic, collision-resistant for practical purposes, and never requires a DB write — the same inputs always produce the same `imsUserId`.

**JWT `sub` claim** is set to the derived `imsUserId`. All user-connection records are keyed by `imsUserId`. This means:
- Reconnect flows find the existing `userConnections` record
- Audit logs link resolves to the same user identity across sessions
- The user's CRM token (`mergeAccountToken`) is retrieved by `imsUserId`

---

## 13. allowedCrmSlugs Enforcement

**Rule:** `GET /api/v1/connectors` must filter the catalog by `tenant.allowedCrmSlugs`. If the tenant registered with `["salesforce", "hubspot", "pipedrive"]`, no other CRM appears in the catalog regardless of what is in the connector_catalog table.

**Implementation:**

```typescript
// In GET /api/v1/connectors handler:
const tenant = await db.query.tenants.findFirst({
  where: eq(tenants.id, req.imsAuth.tenantId),
  columns: { allowedCrmSlugs: true }
})

const conditions = [eq(connectorCatalog.isActive, true)]
if (tenant?.allowedCrmSlugs?.length) {
  conditions.push(inArray(connectorCatalog.crmSlug, tenant.allowedCrmSlugs))
}
```

**Also enforced at enable time:** `POST /api/v1/orgs/:id/connectors` must reject `crmSlug` values not in `allowedCrmSlugs`, even if they appear in the catalog.

---

## 14. TENANT_ADMIN vs TENANT_OWNER Distinction (endpoints)

Some endpoints are TENANT_OWNER only (§6.10.1–6.10.5, §6.12). The PRD requires:

| Endpoint | TENANT_OWNER only |
|---|---|
| Assign / revoke Tenant Admins | ✅ |
| Rotate imsApiKey | ✅ |
| Initiate / cancel ownership transfer | ✅ |
| Suspend a tenant | ✅ |
| List pending invitations | ✅ |

Since all API-key callers are currently treated as TENANT_OWNER, and TENANT_ADMIN will only have JWT access (which doesn't yet exist for admin-level operations), these endpoints are already effectively Owner-only in the current implementation.

When `adminToken` is introduced (§16), the middleware will need to distinguish Owner from Admin API-key callers. The DB `api_keys` table should get a `role` column (`TENANT_OWNER | TENANT_ADMIN`) at that point.

---

## 15. Summary of File Changes

| File | Type | Change |
|---|---|---|
| `middleware/auth.ts` | Fix | Add tenant suspension check for JWT path |
| `lib/guards.ts` | **New** | `assertOrgScope`, `assertUserScope`, `assertCrmAllowed`, `deriveImsUserId` |
| `routes/tokens.ts` | Fix | Deterministic imsUserId; no silent role upgrade; org-scope check; explicit assignment lookup |
| `routes/connectors.ts` | Fix | `allowedCrmSlugs` filter; `assertOrgScope` on all `:orgId` routes; scope declarations |
| `routes/fieldMaps.ts` | Fix | `assertOrgScope`; scope declarations |
| `routes/orgs.ts` | Fix | `assertOrgScope` on `GET /orgs/:id` |
| `routes/resolve.ts` | Fix | Scope declarations (`resolve:execute`) |
| `routes/manifests.ts` | Fix | Scope declarations (`canvas:write`) |
| `routes/roleMaps.ts` | No change | Already requires TENANT_ADMIN ✅ |
| `routes/tenants.ts` | Minor | Clarify Owner-only guard on rotate-key, status field |

