package dev.voidclient.core;

public enum Category {
    COMBAT("Combat"),
    CLIENT("Client");

    private final String displayName;

    Category(String displayName) { this.displayName = displayName; }

    public String getDisplayName() { return displayName; }
}
