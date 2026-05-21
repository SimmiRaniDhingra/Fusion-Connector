package com.foxit.fusion.adminportal.domain.model;

public enum ImsRole {
    TENANT_OWNER(40), TENANT_ADMIN(30), ORG_ADMIN(20), ORG_USER(10);

    private final int weight;

    ImsRole(int weight) { this.weight = weight; }

    public int getWeight() { return weight; }

    public boolean isAtLeast(ImsRole required) { return this.weight >= required.weight; }
}
