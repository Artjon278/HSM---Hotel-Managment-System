package com.hms.desktop.model;

/** Who is signed in. The owner sees everything; staff do not see money, people or reviews. */
public enum Role {
    OWNER("Pronar"),
    STAFF("Punonjës");

    private final String label;

    Role(String label) { this.label = label; }

    public String label() { return label; }
}
