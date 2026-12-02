package org.gratefulcoast.plugin.dao;

/** Names and thresholds for Dao comprehension. 1,000,000 units = 100% of one Dao. */
public final class DaoStates {

    public static final long FULL = 1_000_000L;
    public static final long UNITS_PER_PERCENT = 10_000L;

    // minimum units for each state, lowest first
    private static final long[] STATE_MIN = {0L, 100L, 1_000L, 10_000L, 100_000L, 1_000_000L};
    private static final String[] STATE_NAMES = {
            "Unawakened", "Dao Resonance", "Nascent Soul Attunement",
            "Law Embryonic Form", "Law Refinement", "Dao Completion"};

    // exact thresholds that count as milestones
    private static final long[] MILESTONE_AT = {1_000L, 10_000L, 100_000L, 1_000_000L};
    private static final String[] MILESTONE_NAMES = {
            "First Insight", "Law Awakening", "Law Manifestation", "Dao Completion"};

    private DaoStates() {}

    public static String stateName(long units) {
        String name = STATE_NAMES[0];
        for (int i = 0; i < STATE_MIN.length; i++) {
            if (units >= STATE_MIN[i]) name = STATE_NAMES[i];
        }
        return name;
    }

    /** The highest milestone crossed going from before to after, or "" if none. */
    public static String milestoneCrossed(long before, long after) {
        String found = "";
        for (int i = 0; i < MILESTONE_AT.length; i++) {
            if (before < MILESTONE_AT[i] && after >= MILESTONE_AT[i]) found = MILESTONE_NAMES[i];
        }
        return found;
    }

    public static String percent(long units) {
        return String.format("%.4f%%", units / (double) UNITS_PER_PERCENT);
    }
}