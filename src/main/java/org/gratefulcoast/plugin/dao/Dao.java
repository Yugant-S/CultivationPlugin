package org.gratefulcoast.plugin.dao;

public enum Dao {
    FIRE("Fire"),
    WATER("Water"),
    WOOD("Wood"),
    METAL("Metal"),
    EARTH("Earth");

    private final String displayName;

    Dao(String displayName) { this.displayName = displayName; }

    public String displayName() { return displayName; }

    /** Finds a Dao from what the player typed, ignoring capitals. Returns null if unknown. */
    public static Dao fromName(String input) {
        if (input == null) return null;
        for (Dao d : values()) {
            if (d.name().equalsIgnoreCase(input) || d.displayName.equalsIgnoreCase(input)) return d;
        }
        return null;
    }
}