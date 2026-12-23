package com.hms.api.business;

import java.util.EnumSet;
import java.util.Set;

import static com.hms.api.business.Permission.*;

/** The four roles, as in the table on page 10 of the plan. */
public enum Role {
    PRONAR(EnumSet.allOf(Permission.class)),
    MENAXHER(EnumSet.of(SELL, BOOK, CLIENTS, CATALOG, REFUND, REPORTS, EXPENSES)),
    PUNONJES(EnumSet.of(SELL, BOOK, CLIENTS)),
    KONTABILIST(EnumSet.of(REPORTS, EXPENSES, EXPORT));

    private final Set<Permission> permissions;

    Role(Set<Permission> permissions) {
        this.permissions = permissions;
    }

    public Set<Permission> permissions() {
        return permissions;
    }

    static Role of(String code) {
        return valueOf(code.toUpperCase(java.util.Locale.ROOT));
    }
}
