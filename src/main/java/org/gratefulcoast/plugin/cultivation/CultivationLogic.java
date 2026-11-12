package org.gratefulcoast.plugin.cultivation;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.realm.RealmDef;
import org.gratefulcoast.plugin.realm.RealmLadder;
import org.gratefulcoast.plugin.stats.Stat;

public final class CultivationLogic {

    public static final int MERIDIAN_MIN = 36;
    public static final int MERIDIAN_MAX = 108;
    public static final int MERIDIAN_COST = 100;
    public static final int MERIDIANS_PER_LEVEL = 12;

    private CultivationLogic() {}

    // ----- point grants (placeholder numbers, tune freely) -----

    /** Points for each level gained. Higher realms give more. */
    public static int pointsPerLevel(int realmIndex) { return 3 + realmIndex; }

    /** Points for breaking through into a realm. Higher realms give more. */
    public static int breakthroughPoints(int newRealmIndex) { return 10 + 5 * newRealmIndex; }

    // ----- component access -----

    public static QiComponent getOrCreate(Store<EntityStore> store, Ref<EntityStore> ref) {
        QiComponent c = store.getComponent(ref, QiComponent.getComponentType());
        if (c == null) {
            c = new QiComponent();
            store.addComponent(ref, QiComponent.getComponentType(), c);
        }
        return c;
    }

    public static StatsComponent getOrCreateStats(Store<EntityStore> store, Ref<EntityStore> ref) {
        StatsComponent s = store.getComponent(ref, StatsComponent.getComponentType());
        if (s == null) {
            s = new StatsComponent();
            store.addComponent(ref, StatsComponent.getComponentType(), s);
        }
        return s;
    }

    // ----- progress -----

    /** Adds qi, handles automatic level-ups, and grants stat points for levels gained. */
    public static void addProgress(QiComponent c, StatsComponent stats, long amount) {
        int oldLevel = c.getLevel();
        applyProgress(c, amount);
        int gained = c.getLevel() - oldLevel;
        if (gained > 0) {
            int realmIndex = RealmLadder.indexOf(RealmLadder.byId(c.getRealmId()));
            stats.addUnspent(gained * pointsPerLevel(realmIndex));
        }
    }

    private static void applyProgress(QiComponent c, long amount) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        c.setQi(c.getQi() + amount);

        if (realm.meridianBased()) {
            while (c.getQi() >= MERIDIAN_COST && c.getMeridians() < MERIDIAN_MAX) {
                c.setQi(c.getQi() - MERIDIAN_COST);
                c.setMeridians(c.getMeridians() + 1);
            }
            if (c.getMeridians() >= MERIDIAN_MAX) c.setQi(0);
            c.setLevel(Math.min(realm.hardCap(), c.getMeridians() / MERIDIANS_PER_LEVEL + 1));
            return;
        }

        while (c.getLevel() < realm.breakthroughLevel()
                && c.getQi() >= RealmLadder.costToAdvance(realm, c.getLevel())) {
            c.setQi(c.getQi() - RealmLadder.costToAdvance(realm, c.getLevel()));
            c.setLevel(c.getLevel() + 1);
        }
        long cap = RealmLadder.costToAdvance(realm, c.getLevel());
        if (c.getQi() > cap) c.setQi(cap);
    }

    public static long testGain(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        if (realm.meridianBased()) return 1000;
        return RealmLadder.costToAdvance(realm, c.getLevel());
    }

    public static String deepen(QiComponent c, StatsComponent stats) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        if (realm.meridianBased() || c.getLevel() < realm.breakthroughLevel()) {
            return "You can only deepen once your qi is full at the breakthrough level.";
        }
        if (c.getLevel() >= realm.hardCap()) {
            return "You have reached the limit of this realm.";
        }
        long need = RealmLadder.costToAdvance(realm, c.getLevel());
        if (c.getQi() < need) {
            return "Your qi is not full yet (" + fmt(c.getQi()) + " / " + fmt(need) + ").";
        }
        c.setQi(0);
        c.setLevel(c.getLevel() + 1);
        int points = pointsPerLevel(RealmLadder.indexOf(realm));
        stats.addUnspent(points);
        return "You deepen your cultivation to level " + c.getLevel() + ". (+" + points + " stat points)";
    }

    public static String breakthrough(QiComponent c, StatsComponent stats) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());

        if (realm.meridianBased()) {
            if (c.getMeridians() < MERIDIAN_MIN) {
                return "You need at least " + MERIDIAN_MIN + " open meridians (you have "
                        + c.getMeridians() + ").";
            }
        } else {
            if (c.getLevel() < realm.breakthroughLevel()) {
                return "You must reach level " + realm.breakthroughLevel() + " first.";
            }
            long need = RealmLadder.costToAdvance(realm, c.getLevel());
            if (c.getQi() < need) {
                return "Your qi is not full yet (" + fmt(c.getQi()) + " / " + fmt(need) + ").";
            }
        }

        RealmDef next = RealmLadder.next(realm);
        if (next == null) {
            String extra = realm.id().equals("qi_refining")
                    ? " At level " + c.getLevel() + " you could attempt a "
                    + RealmLadder.maxFoundationGrade(c.getLevel()) + " Foundation."
                    : "";
            return "The next realm is not implemented yet." + extra;
        }

        c.setRealmId(next.id());
        c.setLevel(1);
        c.setQi(0);
        int points = breakthroughPoints(RealmLadder.indexOf(next));
        stats.addUnspent(points);
        return "Breakthrough! You enter " + next.name() + ". (+" + points + " stat points)";
    }

    public static String status(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        StringBuilder sb = new StringBuilder();
        sb.append("Realm: ").append(realm.name()).append(" - ")
                .append(RealmLadder.stageLabel(c.getLevel()))
                .append(" (level ").append(c.getLevel()).append("/").append(realm.hardCap()).append(")\n");
        if (realm.meridianBased()) {
            sb.append("Meridians: ").append(c.getMeridians()).append("/").append(MERIDIAN_MAX)
                    .append(" (breakthrough at ").append(MERIDIAN_MIN).append(")\n");
            sb.append("Progress to next meridian: ").append(c.getQi()).append("/").append(MERIDIAN_COST);
        } else {
            sb.append("Qi: ").append(fmt(c.getQi())).append(" / ")
                    .append(fmt(RealmLadder.costToAdvance(realm, c.getLevel()))).append("\n");
            sb.append("Meridians kept: ").append(c.getMeridians());
        }
        return sb.toString();
    }

    // ----- stat points -----

    public static String allocate(StatsComponent stats, String statName, int amount) {
        Stat stat = Stat.fromName(statName);
        if (stat == null) {
            return "Unknown stat. Choose from: vitality, might, resilience, swiftness, spirit, insight.";
        }
        if (amount <= 0) return "Amount must be at least 1.";
        if (amount > stats.getUnspent()) {
            return "You only have " + stats.getUnspent() + " unspent points.";
        }
        stats.addAllocated(stat, amount);
        stats.addUnspent(-amount);
        return "Added " + amount + " to " + stat.displayName() + " (" + stats.getAllocated(stat)
                + " spent there, " + stats.getUnspent() + " points left).";
    }

    /** TEST ONLY: remove before real players use the server. */
    public static String grantPoints(StatsComponent stats, int amount) {
        if (amount <= 0 || amount > 100_000) return "Amount must be between 1 and 100000.";
        stats.addUnspent(amount);
        return "Granted " + amount + " test points. Unspent: " + stats.getUnspent() + ".";
    }

    private static String fmt(long n) { return String.format("%,d", n); }
}