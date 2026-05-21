package com.foxit.fusion.adminportal.application.command.rolemap;

import java.util.Map;

public final class UpdateRoleMapCommand {
    private final String tenantId;
    private final Map<String, String> mappings;
    private final String defaultRole;
    private final boolean allowOrgAdminSelfAssign;

    private UpdateRoleMapCommand(Builder builder) {
        this.tenantId = builder.tenantId;
        this.mappings = builder.mappings;
        this.defaultRole = builder.defaultRole;
        this.allowOrgAdminSelfAssign = builder.allowOrgAdminSelfAssign;
    }

    public String getTenantId() { return tenantId; }
    public Map<String, String> getMappings() { return mappings; }
    public String getDefaultRole() { return defaultRole; }
    public boolean isAllowOrgAdminSelfAssign() { return allowOrgAdminSelfAssign; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;
        private Map<String, String> mappings;
        private String defaultRole;
        private boolean allowOrgAdminSelfAssign;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder mappings(Map<String, String> mappings) { this.mappings = mappings; return this; }
        public Builder defaultRole(String defaultRole) { this.defaultRole = defaultRole; return this; }
        public Builder allowOrgAdminSelfAssign(boolean allowOrgAdminSelfAssign) { this.allowOrgAdminSelfAssign = allowOrgAdminSelfAssign; return this; }
        public UpdateRoleMapCommand build() { return new UpdateRoleMapCommand(this); }
    }
}
