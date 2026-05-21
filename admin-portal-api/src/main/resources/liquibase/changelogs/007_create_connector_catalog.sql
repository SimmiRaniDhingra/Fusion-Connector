--liquibase formatted sql
--changeset fusion:007

CREATE TABLE connector_catalog (
    id              VARCHAR(64)  PRIMARY KEY,
    crm_slug        VARCHAR(100) NOT NULL UNIQUE,
    display_name    VARCHAR(255) NOT NULL,
    tier            VARCHAR(50)  NOT NULL,                 -- Enterprise | Mid-Market | Specialist | Emerging
    auth_type       VARCHAR(50)  NOT NULL DEFAULT 'OAuth2',
    enabled_objects JSONB        NOT NULL DEFAULT '[]',    -- ["Contact","Account","Lead","Opportunity","Stage","Note","Task","Engagement"]
    logo_url        VARCHAR(500),
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_connector_catalog_slug ON connector_catalog(crm_slug);
CREATE INDEX idx_connector_catalog_tier ON connector_catalog(tier);

-- Seed: 24 CRMs from architecture spec
INSERT INTO connector_catalog (id, crm_slug, display_name, tier, auth_type, enabled_objects) VALUES
('cc-01', 'salesforce',       'Salesforce',            'Enterprise',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task","Engagement"]'),
('cc-02', 'hubspot',          'HubSpot',               'Enterprise',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task","Engagement"]'),
('cc-03', 'ms-dynamics-365',  'Microsoft Dynamics 365','Enterprise',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task"]'),
('cc-04', 'zoho-crm',         'Zoho CRM',              'Enterprise',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task"]'),
('cc-05', 'pipedrive',        'Pipedrive',             'Mid-Market',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task"]'),
('cc-06', 'copper',           'Copper',                'Mid-Market',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task"]'),
('cc-07', 'close',            'Close',                 'Mid-Market',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task"]'),
('cc-08', 'insightly',        'Insightly',             'Mid-Market',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note"]'),
('cc-09', 'zendesk-sell',     'Zendesk Sell',          'Mid-Market',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task"]'),
('cc-10', 'affinity',         'Affinity',              'Specialist',  'API Key',  '["Contact","Account","Opportunity","Note"]'),
('cc-11', 'keap',             'Keap',                  'Specialist',  'OAuth2',   '["Contact","Account","Lead","Note","Task"]'),
('cc-12', 'nutshell',         'Nutshell',              'Specialist',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note"]'),
('cc-13', 'sugarcrm',         'SugarCRM',              'Specialist',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task"]'),
('cc-14', 'vtiger',           'Vtiger',                'Specialist',  'API Key',  '["Contact","Account","Lead","Opportunity","Stage","Note"]'),
('cc-15', 'activecampaign',   'ActiveCampaign',        'Specialist',  'OAuth2',   '["Contact","Account","Lead","Opportunity","Note","Task"]'),
('cc-16', 'accelo',           'Accelo',                'Emerging',    'OAuth2',   '["Contact","Account","Opportunity","Note","Task"]'),
('cc-17', 'capsule',          'Capsule',               'Emerging',    'OAuth2',   '["Contact","Account","Opportunity","Note","Task"]'),
('cc-18', 'pipeliner',        'Pipeliner CRM',         'Emerging',    'OAuth2',   '["Contact","Account","Opportunity","Stage","Note"]'),
('cc-19', 'salesflare',       'Salesflare',            'Emerging',    'OAuth2',   '["Contact","Account","Opportunity","Note","Task"]'),
('cc-20', 'teamleader',       'Teamleader',            'Emerging',    'OAuth2',   '["Contact","Account","Opportunity","Note","Task"]'),
('cc-21', 'teamwork-crm',     'Teamwork CRM',          'Emerging',    'OAuth2',   '["Contact","Account","Opportunity","Note"]'),
('cc-22', 'streak',           'Streak',                'Emerging',    'OAuth2',   '["Contact","Account","Opportunity","Note"]'),
('cc-23', 'nimble',           'Nimble',                'Emerging',    'OAuth2',   '["Contact","Account","Opportunity","Note","Task"]'),
('cc-24', 'freshsales',       'Freshsales',            'Emerging',    'OAuth2',   '["Contact","Account","Lead","Opportunity","Stage","Note","Task"]');
