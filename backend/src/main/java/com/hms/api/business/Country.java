package com.hms.api.business;

import java.util.regex.Pattern;

public enum Country {
    AL("Shqipëri", "ALL", "NIPT", "[A-Z]\\d{8}[A-Z]", "NIPT-i ka një shkronjë, 8 shifra dhe një shkronjë."),
    XK("Kosovë", "EUR", "NUI", "\\d{9}", "NUI ka 9 shifra.");

    private final String label;
    private final String currency;
    private final String taxNumberName;
    private final Pattern taxNumber;
    private final String taxNumberHint;

    Country(String label, String currency, String taxNumberName, String taxNumber, String taxNumberHint) {
        this.label = label;
        this.currency = currency;
        this.taxNumberName = taxNumberName;
        this.taxNumber = Pattern.compile(taxNumber);
        this.taxNumberHint = taxNumberHint;
    }

    public String label() {
        return label;
    }

    public String currency() {
        return currency;
    }

    public String taxNumberName() {
        return taxNumberName;
    }

    boolean acceptsTaxNumber(String value) {
        return taxNumber.matcher(value).matches();
    }

    String taxNumberHint() {
        return taxNumberHint;
    }
}
