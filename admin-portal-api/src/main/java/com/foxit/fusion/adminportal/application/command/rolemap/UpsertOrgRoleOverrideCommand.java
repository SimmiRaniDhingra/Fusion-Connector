package com.foxit.fusion.adminportal.application.command.rolemap;

import java.util.Map;

public class UpsertOrgRoleOverrideCommand {
    private String tenantId;
    private String orgId;
    private Map<String, String> mappings;

    public UpsertOrgRoleOverrideCommand() {}

    public UpsertOrgRoleOverrideCommand(String tenantId, String orgId, Map<String, String> mappings) {
        this.tenantId = tenantId;
        this.orgId = orgId;
        this.mappings = mappings;
    }

    public String getTenantId() { return tenantId; }
    public String getOrgId() { return orgId; }
    public Map<String, String> getMappings() { return mappings; }
}
