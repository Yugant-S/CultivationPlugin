package org.gratefulcoast.plugin.realm;

import java.util.ArrayList;
import java.util.List;

public final class RealmLadder {

    private static volatile List<RealmDef> realms = List.of();
    private static volatile double stepGrowth = 1.15;
    private static volatile double groupMultiplier = 3.0;

    static {
        load(new RealmLadderConfig());   // safe defaults until the real file is loaded
    }

    private RealmLadder() {}

    public static void load(RealmLadderConfig config) {
        List<RealmDef> loaded = new ArrayList<>();
        RealmEntry[] entries = config.getRealms();
        if (entries != null) {
            for (RealmEntry e : entries) {
                if (e != null) loaded.add(e.toDef());
            }
        }
        if (loaded.isEmpty()) {   // an empty or broken list falls back to the defaults
            for (RealmEntry e : new RealmLadderConfig().getRealms()) loaded.add(e.toDef());
        }
        realms = List.copyOf(loaded);
        stepGrowth = Math.max(1.0, config.getStepGrowth());
        groupMultiplier = Math.max(1.0, config.getGroupMultiplier());
    }

    public static int indexOf(RealmDef realm) {
        return Math.max(0, realms.indexOf(realm));
    }

    /** Finds a realm by id. Unknown or empty ids fall back to the first realm. */
    public static RealmDef byId(String id) {
        for (RealmDef r : realms) {
            if (r.id().equals(id)) return r;
        }
        return realms.get(0);
    }

    /** The realm after this one, or null if this is the last. */
    public static RealmDef next(RealmDef realm) {
        int i = realms.indexOf(realm);
        return (i >= 0 && i + 1 < realms.size()) ? realms.get(i + 1) : null;
    }

    public static long costToAdvance(RealmDef realm, int level) {
        int group = (level - 1) / 3;
        int pos = (level - 1) % 3;
        double cost = realm.baseCost() * Math.pow(stepGrowth, pos) * Math.pow(groupMultiplier, group);
        return Math.max(1L, Math.round(cost));
    }

    public static String stageLabel(int level) {
        if (level <= 3) return "Early";
        if (level <= 6) return "Mid";
        return "Late";
    }

    public static List<RealmDef> all() {
        return realms;
    }

    /** Spiritual sense needed to complete this level. Same growth curve as qi. */
    public static long senseCost(RealmDef realm, int level) {
        int group = (level - 1) / 3;
        int pos = (level - 1) % 3;
        double cost = realm.senseBaseCost() * Math.pow(stepGrowth, pos) * Math.pow(groupMultiplier, group);
        return Math.max(1L, Math.round(cost));
    }

    /** The highest tier this level has reached, or null. Tiers are sorted by level. */
    public static LevelTier currentTier(RealmDef realm, int level) {
        LevelTier best = null;
        for (LevelTier t : realm.tiers()) {
            if (level >= t.minLevel()) best = t;
        }
        return best;
    }

    public static LevelTier tierById(RealmDef realm, String id) {
        for (LevelTier t : realm.tiers()) {
            if (t.id().equals(id)) return t;
        }
        return null;
    }

    /** "Revolution 3" above the breakthrough level where the realm names them, else Early/Mid/Late. */
    public static String levelLabel(RealmDef realm, int level) {
        if (!realm.extraLevelName().isEmpty() && level > realm.breakthroughLevel()) {
            return realm.extraLevelName() + " " + (level - realm.breakthroughLevel());
        }
        return stageLabel(level);
    }

    public static RealmDef find(String id) {
        for (RealmDef r : realms) {
            if (r.id().equals(id)) return r;
        }
        return null;
    }
}