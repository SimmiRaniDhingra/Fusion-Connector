-- ============================================================
--  FusionConnectors — Sample Seed Data
--  Company: Foxit Software Inc.
--  Products: eSign | DMS | Agreements
-- ============================================================

-- Clean existing data (safe re-run)
TRUNCATE audit_entries, role_maps, admin_users, api_keys, orgs, tenants RESTART IDENTITY CASCADE;


-- ─────────────────────────────────────────────
-- 1. TENANT  — Foxit Software Inc.
-- ─────────────────────────────────────────────
INSERT INTO tenants (id, name, contact_email, webhook_url, allowed_origins, allowed_crm_slugs, status, default_connection_mode, owner_user_id, created_at, updated_at)
VALUES (
    'ten-foxit-0001',
    'Foxit Software Inc.',
    'platform@foxit.com',
    'https://api.foxit.com/webhooks/fusion',
    '["https://app.foxit.com","https://esign.foxit.com","https://dms.foxit.com","https://agreements.foxit.com"]',
    '["salesforce","hubspot","zoho","pipedrive","ms-dynamics"]',
    'ACTIVE',
    'OAUTH',
    'usr-owner-0001',
    NOW(),
    NOW()
);


-- ─────────────────────────────────────────────
-- 2. API KEYS  — Foxit tenant keys
-- ─────────────────────────────────────────────
INSERT INTO api_keys (id, tenant_id, hash, prefix, last_used_at, created_at)
VALUES
    (
        'key-foxit-prod-01',
        'ten-foxit-0001',
        'sha256$9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08',
        'fxt_prod',
        NOW() - INTERVAL '2 hours',
        NOW() - INTERVAL '30 days'
    ),
    (
        'key-foxit-dev-01',
        'ten-foxit-0001',
        'sha256$60303ae22b998861bce3b28f33eec1be758a213c86c93c076dbe9f558c11c752',
        'fxt_dev',
        NOW() - INTERVAL '1 day',
        NOW() - INTERVAL '15 days'
    );


-- ─────────────────────────────────────────────
-- 3. ORGS  — 3 Foxit product divisions
-- ─────────────────────────────────────────────
INSERT INTO orgs (id, tenant_id, external_org_id, name, status, connector_count, active_user_connection_count, created_at, updated_at)
VALUES
    (
        'org-esign-0001',
        'ten-foxit-0001',
        'ext-foxit-esign',
        'Foxit eSign',
        'ACTIVE',
        3,
        128,
        NOW() - INTERVAL '25 days',
        NOW() - INTERVAL '1 day'
    ),
    (
        'org-dms-0001',
        'ten-foxit-0001',
        'ext-foxit-dms',
        'Foxit DMS',
        'ACTIVE',
        2,
        74,
        NOW() - INTERVAL '20 days',
        NOW() - INTERVAL '2 days'
    ),
    (
        'org-agreements-0001',
        'ten-foxit-0001',
        'ext-foxit-agreements',
        'Foxit Agreements',
        'ACTIVE',
        4,
        52,
        NOW() - INTERVAL '10 days',
        NOW() - INTERVAL '3 hours'
    );


-- ─────────────────────────────────────────────
-- 4. ADMIN USERS
--    TENANT_OWNER  → no org_id (tenant-level)
--    TENANT_ADMIN  → no org_id (tenant-level)
--    ORG_ADMIN     → org_id set
--    ORG_USER      → org_id set
-- ─────────────────────────────────────────────
INSERT INTO admin_users (id, tenant_id, org_id, email, external_user_id, state, role, invited_by, invited_at, accepted_at)
VALUES
    -- Tenant Owner (Platform Head)
    (
        'usr-owner-0001',
        'ten-foxit-0001',
        NULL,
        'sarah.chen@foxit.com',
        'ext-user-sarah-chen',
        'ACTIVE',
        'TENANT_OWNER',
        NULL,
        NOW() - INTERVAL '30 days',
        NOW() - INTERVAL '30 days'
    ),
    -- Tenant Admin (Platform Manager)
    (
        'usr-tadmin-0001',
        'ten-foxit-0001',
        NULL,
        'mike.johnson@foxit.com',
        'ext-user-mike-johnson',
        'ACTIVE',
        'TENANT_ADMIN',
        'usr-owner-0001',
        NOW() - INTERVAL '28 days',
        NOW() - INTERVAL '27 days'
    ),
    -- Tenant Admin (DevOps)
    (
        'usr-tadmin-0002',
        'ten-foxit-0001',
        NULL,
        'priya.sharma@foxit.com',
        'ext-user-priya-sharma',
        'ACTIVE',
        'TENANT_ADMIN',
        'usr-owner-0001',
        NOW() - INTERVAL '20 days',
        NOW() - INTERVAL '19 days'
    ),

    -- eSign — Org Admin
    (
        'usr-oadmin-esign',
        'ten-foxit-0001',
        'org-esign-0001',
        'lisa.park@foxit.com',
        'ext-user-lisa-park',
        'ACTIVE',
        'ORG_ADMIN',
        'usr-tadmin-0001',
        NOW() - INTERVAL '24 days',
        NOW() - INTERVAL '23 days'
    ),
    -- eSign — Org User 1
    (
        'usr-user-esign-01',
        'ten-foxit-0001',
        'org-esign-0001',
        'tom.garcia@foxit.com',
        'ext-user-tom-garcia',
        'ACTIVE',
        'ORG_USER',
        'usr-oadmin-esign',
        NOW() - INTERVAL '22 days',
        NOW() - INTERVAL '21 days'
    ),
    -- eSign — Org User 2
    (
        'usr-user-esign-02',
        'ten-foxit-0001',
        'org-esign-0001',
        'rachel.kim@foxit.com',
        'ext-user-rachel-kim',
        'ACTIVE',
        'ORG_USER',
        'usr-oadmin-esign',
        NOW() - INTERVAL '18 days',
        NOW() - INTERVAL '17 days'
    ),
    -- eSign — Pending invite
    (
        'usr-user-esign-03',
        'ten-foxit-0001',
        'org-esign-0001',
        'carlos.ruiz@foxit.com',
        NULL,
        'PENDING',
        'ORG_USER',
        'usr-oadmin-esign',
        NOW() - INTERVAL '2 days',
        NULL
    ),

    -- DMS — Org Admin
    (
        'usr-oadmin-dms',
        'ten-foxit-0001',
        'org-dms-0001',
        'david.brown@foxit.com',
        'ext-user-david-brown',
        'ACTIVE',
        'ORG_ADMIN',
        'usr-tadmin-0001',
        NOW() - INTERVAL '19 days',
        NOW() - INTERVAL '18 days'
    ),
    -- DMS — Org User 1
    (
        'usr-user-dms-01',
        'ten-foxit-0001',
        'org-dms-0001',
        'anna.martinez@foxit.com',
        'ext-user-anna-martinez',
        'ACTIVE',
        'ORG_USER',
        'usr-oadmin-dms',
        NOW() - INTERVAL '16 days',
        NOW() - INTERVAL '15 days'
    ),
    -- DMS — Suspended user
    (
        'usr-user-dms-02',
        'ten-foxit-0001',
        'org-dms-0001',
        'john.doe@foxit.com',
        'ext-user-john-doe',
        'SUSPENDED',
        'ORG_USER',
        'usr-oadmin-dms',
        NOW() - INTERVAL '14 days',
        NOW() - INTERVAL '13 days'
    ),

    -- Agreements — Org Admin
    (
        'usr-oadmin-agr',
        'ten-foxit-0001',
        'org-agreements-0001',
        'emma.wilson@foxit.com',
        'ext-user-emma-wilson',
        'ACTIVE',
        'ORG_ADMIN',
        'usr-tadmin-0002',
        NOW() - INTERVAL '9 days',
        NOW() - INTERVAL '8 days'
    ),
    -- Agreements — Org User 1
    (
        'usr-user-agr-01',
        'ten-foxit-0001',
        'org-agreements-0001',
        'james.lee@foxit.com',
        'ext-user-james-lee',
        'ACTIVE',
        'ORG_USER',
        'usr-oadmin-agr',
        NOW() - INTERVAL '7 days',
        NOW() - INTERVAL '6 days'
    ),
    -- Agreements — Org User 2
    (
        'usr-user-agr-02',
        'ten-foxit-0001',
        'org-agreements-0001',
        'nina.patel@foxit.com',
        'ext-user-nina-patel',
        'ACTIVE',
        'ORG_USER',
        'usr-oadmin-agr',
        NOW() - INTERVAL '5 days',
        NOW() - INTERVAL '4 days'
    );


-- ─────────────────────────────────────────────
-- 5. ROLE MAP  — Foxit CRM role → IMS role mapping
-- ─────────────────────────────────────────────
INSERT INTO role_maps (tenant_id, mappings_json, default_role, allow_org_admin_self_assign, updated_at)
VALUES (
    'ten-foxit-0001',
    '[
        {"crmRole": "admin",      "imsRole": "ORG_ADMIN"},
        {"crmRole": "manager",    "imsRole": "ORG_ADMIN"},
        {"crmRole": "executive",  "imsRole": "ORG_USER"},
        {"crmRole": "sales_rep",  "imsRole": "ORG_USER"},
        {"crmRole": "viewer",     "imsRole": "ORG_USER"}
    ]',
    'ORG_USER',
    TRUE,
    NOW()
);


-- ─────────────────────────────────────────────
-- 6. AUDIT ENTRIES  — activity log
-- ─────────────────────────────────────────────
INSERT INTO audit_entries (id, tenant_id, actor_user_id, action, target_user_id, org_id, created_at)
VALUES
    ('aud-001', 'ten-foxit-0001', 'usr-owner-0001',   'TENANT_CREATED',       NULL,                 NULL,                  NOW() - INTERVAL '30 days'),
    ('aud-002', 'ten-foxit-0001', 'usr-owner-0001',   'ADMIN_INVITED',        'usr-tadmin-0001',    NULL,                  NOW() - INTERVAL '28 days'),
    ('aud-003', 'ten-foxit-0001', 'usr-owner-0001',   'ADMIN_INVITED',        'usr-tadmin-0002',    NULL,                  NOW() - INTERVAL '20 days'),
    ('aud-004', 'ten-foxit-0001', 'usr-tadmin-0001',  'ORG_CREATED',          NULL,                 'org-esign-0001',      NOW() - INTERVAL '25 days'),
    ('aud-005', 'ten-foxit-0001', 'usr-tadmin-0001',  'ORG_CREATED',          NULL,                 'org-dms-0001',        NOW() - INTERVAL '20 days'),
    ('aud-006', 'ten-foxit-0001', 'usr-tadmin-0002',  'ORG_CREATED',          NULL,                 'org-agreements-0001', NOW() - INTERVAL '10 days'),
    ('aud-007', 'ten-foxit-0001', 'usr-tadmin-0001',  'ADMIN_INVITED',        'usr-oadmin-esign',   'org-esign-0001',      NOW() - INTERVAL '24 days'),
    ('aud-008', 'ten-foxit-0001', 'usr-tadmin-0001',  'ADMIN_INVITED',        'usr-oadmin-dms',     'org-dms-0001',        NOW() - INTERVAL '19 days'),
    ('aud-009', 'ten-foxit-0001', 'usr-tadmin-0002',  'ADMIN_INVITED',        'usr-oadmin-agr',     'org-agreements-0001', NOW() - INTERVAL '9 days'),
    ('aud-010', 'ten-foxit-0001', 'usr-oadmin-esign', 'USER_INVITED',         'usr-user-esign-01',  'org-esign-0001',      NOW() - INTERVAL '22 days'),
    ('aud-011', 'ten-foxit-0001', 'usr-oadmin-esign', 'USER_INVITED',         'usr-user-esign-02',  'org-esign-0001',      NOW() - INTERVAL '18 days'),
    ('aud-012', 'ten-foxit-0001', 'usr-oadmin-esign', 'USER_INVITED',         'usr-user-esign-03',  'org-esign-0001',      NOW() - INTERVAL '2 days'),
    ('aud-013', 'ten-foxit-0001', 'usr-oadmin-dms',   'USER_INVITED',         'usr-user-dms-01',    'org-dms-0001',        NOW() - INTERVAL '16 days'),
    ('aud-014', 'ten-foxit-0001', 'usr-oadmin-dms',   'USER_INVITED',         'usr-user-dms-02',    'org-dms-0001',        NOW() - INTERVAL '14 days'),
    ('aud-015', 'ten-foxit-0001', 'usr-oadmin-dms',   'USER_SUSPENDED',       'usr-user-dms-02',    'org-dms-0001',        NOW() - INTERVAL '5 days'),
    ('aud-016', 'ten-foxit-0001', 'usr-oadmin-agr',   'USER_INVITED',         'usr-user-agr-01',    'org-agreements-0001', NOW() - INTERVAL '7 days'),
    ('aud-017', 'ten-foxit-0001', 'usr-oadmin-agr',   'USER_INVITED',         'usr-user-agr-02',    'org-agreements-0001', NOW() - INTERVAL '5 days'),
    ('aud-018', 'ten-foxit-0001', 'usr-owner-0001',   'API_KEY_ROTATED',      NULL,                 NULL,                  NOW() - INTERVAL '3 days'),
    ('aud-019', 'ten-foxit-0001', 'usr-tadmin-0001',  'ROLE_MAP_UPDATED',     NULL,                 NULL,                  NOW() - INTERVAL '1 day'),
    ('aud-020', 'ten-foxit-0001', 'usr-user-esign-01','CONNECTOR_CONNECTED',  NULL,                 'org-esign-0001',      NOW() - INTERVAL '12 hours');


-- ─────────────────────────────────────────────
-- Verify all data
-- ─────────────────────────────────────────────
SELECT 'tenants'      AS table_name, COUNT(*) AS rows FROM tenants      UNION ALL
SELECT 'api_keys',                   COUNT(*)         FROM api_keys      UNION ALL
SELECT 'orgs',                       COUNT(*)         FROM orgs          UNION ALL
SELECT 'admin_users',                COUNT(*)         FROM admin_users   UNION ALL
SELECT 'role_maps',                  COUNT(*)         FROM role_maps     UNION ALL
SELECT 'audit_entries',              COUNT(*)         FROM audit_entries
ORDER BY table_name;
