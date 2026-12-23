package com.hms.desktop.model;

/** A service the owner adds by name ("Spa", "Transport nga aeroporti"); {@code places} 0 = no places. */
public record Service(String name, int places) {}
