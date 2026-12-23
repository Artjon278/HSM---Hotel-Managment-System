package com.hms.api.business;

public enum Permission {
    SELL,
    BOOK,
    /** Not in the plan's table: seeing and editing customers. Accountants do not get it. */
    CLIENTS,
    CATALOG,
    REFUND,
    REPORTS,
    EXPENSES,
    PEOPLE,
    /** Modules, subscription and the details of the business. */
    SETTINGS,
    EXPORT
}
