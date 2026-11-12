package org.gratefulcoast.plugin.stats;

public enum Stat {
    VITALITY("Vitality"),
    MIGHT("Might"),
    RESILIENCE("Resilience"),
    SWIFTNESS("Swiftness"),
    SPIRIT("Spirit"),
    INSIGHT("Insight");

    private final String displayName;

    Stat(String displayName) { this.displayName = displayName; }

    public String displayName() { return displayName; }

    /** Finds a stat from what the player typed, ignoring capitals. Returns null if unknown. */
    public static Stat fromName(String input) {
        if (input == null) return null;
        for (Stat s : values()) {
            if (s.name().equalsIgnoreCase(input) || s.displayName.equalsIgnoreCase(input)) return s;
        }
        return null;
    }
}