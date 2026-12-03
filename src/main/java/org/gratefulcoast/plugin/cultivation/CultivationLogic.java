package org.gratefulcoast.plugin.cultivation;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.divine.DivineAbilityDef;
import org.gratefulcoast.plugin.divine.DivineRegistry;
import org.gratefulcoast.plugin.realm.LevelTier;
import org.gratefulcoast.plugin.realm.RealmDef;
import org.gratefulcoast.plugin.realm.RealmLadder;
import org.gratefulcoast.plugin.stats.Stat;
import org.gratefulcoast.plugin.realm.EntryOption;
import org.gratefulcoast.plugin.dao.DaoStates;
import org.gratefulcoast.plugin.dao.DaoDef;
import org.gratefulcoast.plugin.dao.DaoRegistry;
import org.gratefulcoast.plugin.util.Numbers;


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
    public static void addProgress(QiComponent c, StatsComponent stats, long qiAmount, long senseAmount) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        if (usesSense(realm) && senseAmount > 0) {
            c.setSense(Numbers.addSaturating(c.getSense(), senseAmount));
        }
        int oldLevel = c.getLevel();
        applyProgress(c, qiAmount);
        int gained = c.getLevel() - oldLevel;
        if (gained > 0) {
            stats.addUnspent(gained * pointsPerLevel(RealmLadder.indexOf(realm)));
        }
    }

    private static void applyProgress(QiComponent c, long amount) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        c.setQi(Numbers.addSaturating(c.getQi(), amount));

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
                && c.getQi() >= RealmLadder.costToAdvance(realm, c.getLevel())
                && senseOk(c, realm)) {
            c.setQi(c.getQi() - RealmLadder.costToAdvance(realm, c.getLevel()));
            c.setLevel(c.getLevel() + 1);
        }
        long cap = RealmLadder.costToAdvance(realm, c.getLevel());
        if (c.getQi() > cap) c.setQi(cap);
    }

    public static long testSenseGain(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        if (!usesSense(realm)) return 0;
        return Math.max(1L, RealmLadder.senseCost(realm, c.getLevel()) / 4);
    }

    /** TEST ONLY: one test meditation. Real meditation will supply real amounts. */
    public static void testMeditate(QiComponent c, StatsComponent stats) {
        addProgress(c, stats, testGain(c), testSenseGain(c));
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
            return "Your qi is not full yet (" + barText(c.getQi(), need) + ").";
        }
        if (!senseOk(c, realm)) {
            return "Your spiritual sense is not strong enough yet (" + barText(c.getSense(), RealmLadder.senseCost(realm, c.getLevel())) + ").";
        }
        c.setQi(0);
        c.setLevel(c.getLevel() + 1);
        int points = pointsPerLevel(RealmLadder.indexOf(realm));
        stats.addUnspent(points);
        return "You deepen your cultivation to level " + c.getLevel() + ". (+" + points + " stat points)";
    }

    private static EntryOption findOption(RealmDef realm, String optionId) {
        if (optionId == null) return null;
        for (EntryOption o : realm.entryOptions()) {
            if (o.id().equalsIgnoreCase(optionId)) return o;
        }
        return null;
    }

    public static String optionsText(QiComponent c, RealmDef next) {
        StringBuilder sb = new StringBuilder("Ways to enter " + next.name() + ":");
        for (EntryOption o : next.entryOptions()) {
            sb.append("\n- ").append(o.id()).append(": ").append(o.name())
                    .append(", needs level ").append(o.minPreviousLevel())
                    .append(c.getLevel() >= o.minPreviousLevel() ? " (ok)" : " (not yet)");
            if (!o.requiresToken().isEmpty()) {
                sb.append(", needs ").append(o.requiresToken())
                        .append(c.hasToken(o.requiresToken()) ? " (have)" : " (missing)");
            }
            if (o.statPercent() != 0) {
                sb.append(", stats ").append(String.format("%+.0f%%", o.statPercent() * 100));
            }
        }
        return sb.toString();
    }

    public static String choose(QiComponent c, String optionId) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        RealmDef next = RealmLadder.next(realm);
        if (next == null || next.entryOptions().isEmpty()) {
            return "There is nothing to choose before your next breakthrough.";
        }
        EntryOption o = findOption(next, optionId);
        if (o == null) {
            return "Unknown choice.\n" + optionsText(c, next);
        }
        c.setChosenOption(o.id());
        String warning = c.getLevel() < o.minPreviousLevel()
                ? " You cannot attempt it yet: it needs " + realm.name() + " level " + o.minPreviousLevel() + "."
                : "";
        return "You set your mind on the " + o.name() + "." + warning
                + " Use /cultivation breakthrough when you are ready.";
    }

    /** TEST ONLY: stands in for finding a pill or treasure. Remove once real items exist. */
    public static String grantToken(QiComponent c, String id) {
        String clean = id == null ? "" : id.trim().replaceAll("[:;,\\s]", "_");
        if (clean.isEmpty()) return "Give a token name.";
        c.addToken(clean);
        return "Test token added: " + clean + ". You hold: " + c.getTokens();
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
            if (!senseOk(c, realm)) {
                return "Your spiritual sense is not strong enough yet (" + fmt(c.getSense()) + " / "
                        + fmt(RealmLadder.senseCost(realm, c.getLevel())) + ").";
            }
        }

        RealmDef next = RealmLadder.next(realm);
        if (next == null) {
            return "The next realm is not implemented yet.";
        }

        if (next.entryComprehension() > 0 && bestDaoUnits(c) < next.entryComprehension()) {
            return "Entering " + next.name() + " needs at least "
                    + DaoStates.percent(next.entryComprehension()) + " comprehension of one Dao (your best is "
                    + DaoStates.percent(bestDaoUnits(c)) + ").";
        }

        String gradeNote = "";
        if (!next.entryOptions().isEmpty()) {
            EntryOption opt = findOption(next, c.getChosenOption());
            if (opt == null) {
                return "You must choose how to enter " + next.name()
                        + " first: /cultivation choose <option>\n" + optionsText(c, next);
            }
            if (c.getLevel() < opt.minPreviousLevel()) {
                return "The " + opt.name() + " needs " + realm.name() + " level " + opt.minPreviousLevel()
                        + " (you are at level " + c.getLevel() + ").";
            }
            if (!opt.requiresToken().isEmpty() && !c.hasToken(opt.requiresToken())) {
                return "The " + opt.name() + " also needs: " + opt.requiresToken() + ".";
            }
            if (!opt.requiresToken().isEmpty()) c.removeToken(opt.requiresToken());
            c.setGrade(next.id(), opt.id());
            c.setChosenOption("");
            gradeNote = " You achieve the " + opt.name() + ".";
        }

        LevelTier sealed = recordTier(c, realm);
        if (sealed != null) gradeNote += " Your " + sealed.name() + " is sealed.";

        c.setRealmId(next.id());
        c.setLevel(1);
        c.setQi(0);
        int points = breakthroughPoints(RealmLadder.indexOf(next));
        stats.addUnspent(points);
        return "Breakthrough! You enter " + next.name() + "." + gradeNote
                + " (+" + points + " stat points)";
    }

    public static String status(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        StringBuilder sb = new StringBuilder();
        sb.append("Realm: ").append(realm.name()).append(" - ")
                .append(RealmLadder.levelLabel(realm, c.getLevel()))
                .append(" (level ").append(c.getLevel()).append("/").append(realm.hardCap()).append(")\n");
        if (realm.meridianBased()) {
            sb.append("Meridians: ").append(c.getMeridians()).append("/").append(MERIDIAN_MAX)
                    .append(" (breakthrough at ").append(MERIDIAN_MIN).append(")\n");
            sb.append("Progress to next meridian: ").append(c.getQi()).append("/").append(MERIDIAN_COST);
        } else {
            long qiNeed = RealmLadder.costToAdvance(realm, c.getLevel());
            int qiPct = qiNeed > 0 ? (int) Math.min(100L, (long) Math.floor(100.0 * c.getQi() / qiNeed)) : 0;
            sb.append("Qi: ").append(qiPct).append("% (").append(fmt(c.getQi())).append(" / ")
                    .append(fmt(qiNeed)).append(")\n");
            sb.append("Meridians kept: ").append(c.getMeridians());
        }

        if (usesSense(realm)) {
            sb.append("\nSpiritual sense: ").append(fmt(c.getSense())).append(" / ")
                    .append(fmt(RealmLadder.senseCost(realm, c.getLevel())));
        } else if (c.getSense() > 0) {
            sb.append("\nSpiritual sense: ").append(fmt(c.getSense()));
        }
        for (RealmDef r : RealmLadder.all()) {
            String g = c.getGrade(r.id());
            if (g.isEmpty()) continue;
            for (EntryOption o : r.entryOptions()) {
                if (o.id().equals(g)) sb.append("\n").append(r.name()).append(": ").append(o.name());
            }
        }
        if (!c.getChosenOption().isEmpty()) sb.append("\nChosen path: ").append(c.getChosenOption());

        LevelTier liveTier = RealmLadder.currentTier(realm, c.getLevel());
        if (liveTier != null) sb.append("\nCore grade: ").append(liveTier.name());
        for (RealmDef r : RealmLadder.all()) {
            if (r.id().equals(realm.id())) continue;
            LevelTier kept = RealmLadder.tierById(r, c.getGrade(r.id() + "#tier"));
            if (kept != null) sb.append("\n").append(r.name()).append(": ").append(kept.name());
        }

        for (DaoDef d : DaoRegistry.all()) {
            long units = c.getDao(d.id());
            if (units > 0) {
                sb.append("\nDao of ").append(d.name()).append(": ")
                        .append(DaoStates.percent(units)).append(" - ").append(DaoStates.stateName(units));
            }
        }

        StringBuilder held = new StringBuilder();
        for (DivineAbilityDef a : DivineRegistry.all()) {
            if (c.hasDivine(a.id())) {
                if (held.length() > 0) held.append(", ");
                held.append(a.name());
            }
        }
        if (held.length() > 0) sb.append("\nDivine abilities: ").append(held);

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

    private static String fmt(long n) { return Numbers.compact(n); }

    /** "97%, 231.01K / 238.05K". The percent never shows 100 until the bar is truly full. */
    private static String barText(long have, long need) {
        int pct = need > 0 ? (int) Math.min(100L, (long) Math.floor(100.0 * have / need)) : 0;
        return pct + "%, " + fmt(have) + " / " + fmt(need);
    }

    public static boolean usesSense(RealmDef realm) {
        return realm.senseBaseCost() > 0;
    }

    private static boolean senseOk(QiComponent c, RealmDef realm) {
        return !usesSense(realm) || c.getSense() >= RealmLadder.senseCost(realm, c.getLevel());
    }

    /** Remembers the core tier reached, so it keeps applying after the realm is left. */
    public static LevelTier recordTier(QiComponent c, RealmDef realm) {
        LevelTier tier = RealmLadder.currentTier(realm, c.getLevel());
        if (tier != null) c.setGrade(realm.id() + "#tier", tier.id());
        return tier;
    }

    public static long bestDaoUnits(QiComponent c) {
        long best = 0L;
        for (DaoDef d : DaoRegistry.all()) best = Math.max(best, c.getDao(d.id()));
        return best;
    }

    /** TEST ONLY: stands in for real comprehension. The amount is in hundredths of a percent. */
    public static String comprehend(QiComponent c, String daoName, int hundredths) {
        DaoDef dao = DaoRegistry.find(daoName);
        if (dao == null) return "Unknown Dao. Use /cultivation daos to see the list.";
        if (hundredths <= 0 || hundredths > 10_000) {
            return "Amount must be between 1 and 10000 (hundredths of a percent, so 10 means 0.10%).";
        }
        long before = c.getDao(dao.id());
        long after = Math.min(DaoStates.FULL, before + hundredths * 100L);
        c.setDao(dao.id(), after);
        String text = "Your Dao of " + dao.name() + " comprehension: " + DaoStates.percent(after)
                + " (" + DaoStates.stateName(after) + ")";
        String milestone = DaoStates.milestoneCrossed(before, after);
        if (!milestone.isEmpty()) text += "\nMilestone reached: " + milestone + "!";
        return text;
    }
}