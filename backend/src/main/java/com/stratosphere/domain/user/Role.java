package com.stratosphere.domain.user;

/**
 * RBAC roles for the platform. Order matters - higher enum ordinal == more privilege,
 * which is leveraged by {@code RoleHierarchyUtil} when comparing access levels.
 */
public enum Role {
    USER,
    MANAGER,
    ADMIN,
    SUPER_ADMIN;

    public boolean isAtLeast(Role other) {
        return this.ordinal() >= other.ordinal();
    }
}
