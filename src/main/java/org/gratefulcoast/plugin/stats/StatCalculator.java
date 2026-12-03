package org.gratefulcoast.plugin.stats;

import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.cultivation.CultivationLogic;
import org.gratefulcoast.plugin.divine.DivineAbilityDef;
import org.gratefulcoast.plugin.divine.DivineRegistry;
import org.gratefulcoast.plugin.power.PowerRating;
import org.gratefulcoast.plugin.realm.EntryOption;
import org.gratefulcoast.plugin.realm.LevelTier;
import org.gratefulcoast.plugin.realm.RealmDef;
import org.gratefulcoast.plugin.realm.RealmLadder;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StatCalculator {

    public static final double BASE_STAT = 10.0;

    /** Spirit gained from spiritual sense: factor x log2(1 + sense). Slow and never decreasing. */
    public static final double SENSE_SPIRIT_FACTOR = 0.5;

    /** Sense raises Spirit but is deliberately left out of the power calculation. */
    private static final String SENSE_SOURCE = "Spiritual sense";

    private StatCalculator() {}

    /** Every bonus that applies to this character. New power systems add their lines here. */
    public static List<StatModifier> collectModifiers(QiComponent cult) {
        List<StatModifier> mods = new ArrayList<>();



        int required = Math.min(cult.getMeridians(), CultivationLogic.MERIDIAN_MIN);
        int surplus = Math.max(0, cult.getMeridians() - CultivationLogic.MERIDIAN_MIN);
        addMeridianMods(mods, "Meridians", required, true);
        addMeridianMods(mods, "Meridian surplus", surplus, false);

        if (cult.getSense() > 0) {
            double flat = SENSE_SPIRIT_FACTOR * Math.log(1.0 + cult.getSense()) / Math.log(2.0);
            mods.add(new StatModifier(SENSE_SOURCE, Stat.SPIRIT, flat, 0.0, true));
        }

        // Grades chosen when entering a realm (Foundation grades)
        for (RealmDef r : RealmLadder.all()) {
            String gradeId = cult.getGrade(r.id());
            if (gradeId.isEmpty()) continue;
            for (EntryOption o : r.entryOptions()) {
                if (o.id().equals(gradeId) && o.statPercent() != 0) {
                    addPercent(mods, o.name(), o.statPercent());
                }
            }
        }

        // Tiers earned by pushing a realm (Golden Core revolutions): live in the current realm,
        // remembered for realms already left.
        RealmDef current = RealmLadder.byId(cult.getRealmId());
        LevelTier live = RealmLadder.currentTier(current, cult.getLevel());
        if (live != null && live.statPercent() != 0) {
            addPercent(mods, live.name(), live.statPercent());
        }
        for (RealmDef r : RealmLadder.all()) {
            if (r.id().equals(current.id())) continue;
            LevelTier kept = RealmLadder.tierById(r, cult.getGrade(r.id() + "#tier"));
            if (kept != null && kept.statPercent() != 0) {
                addPercent(mods, kept.name(), kept.statPercent());
            }
        }

        for (DivineAbilityDef a : DivineRegistry.all()) {
            if (cult.hasDivine(a.id()) && a.statPercent() != 0) {
                addPercent(mods, a.name(), a.statPercent());
            }
        }
        return mods;
    }

    private static void addPercent(List<StatModifier> mods, String source, double percent) {
        for (Stat s : Stat.values()) {
            mods.add(new StatModifier(source, s, 0.0, percent, false));
        }
    }

    private static void addMeridianMods(List<StatModifier> mods, String source, int count, boolean baseline) {
        if (count <= 0) return;
        mods.add(new StatModifier(source, Stat.VITALITY,   count * 0.5, 0.0, baseline));
        mods.add(new StatModifier(source, Stat.MIGHT,      count * 0.4, 0.0, baseline));
        mods.add(new StatModifier(source, Stat.RESILIENCE, count * 0.3, 0.0, baseline));
        mods.add(new StatModifier(source, Stat.SWIFTNESS,  count * 0.3, 0.0, baseline));
    }

    /** Your real stats, as shown to the player. */
    public static Map<Stat, Double> compute(StatsComponent stats, QiComponent cult) {
        return build(stats, cult, false, false);
    }

    /** Your stats as used for combat power (spiritual sense left out). */
    public static Map<Stat, Double> computeForPower(StatsComponent stats, QiComponent cult) {
        return build(stats, cult, false, true);
    }

    /** What a normal character at your realm position would have: no spent points, no extras. */
    public static Map<Stat, Double> computeBaseline(QiComponent cult) {
        return build(null, cult, true, true);
    }

    public static double total(Map<Stat, Double> values) {
        double sum = 0.0;
        for (double v : values.values()) sum += v;
        return sum;
    }

    /** final stat = (base + points + flat bonuses) x (1 + percent bonuses) x realm scale */
    private static Map<Stat, Double> build(StatsComponent stats, QiComponent cult,
                                           boolean baselineOnly, boolean forPower) {
        Map<Stat, Double> flat = new EnumMap<>(Stat.class);
        Map<Stat, Double> percent = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) {
            flat.put(s, BASE_STAT + (baselineOnly ? 0 : stats.getAllocated(s)));
            percent.put(s, 0.0);
        }
        for (StatModifier mod : collectModifiers(cult)) {
            if (baselineOnly && !mod.baseline()) continue;
            if (forPower && mod.source().equals(SENSE_SOURCE)) continue;
            flat.merge(mod.stat(), mod.flat(), Double::sum);
            percent.merge(mod.stat(), mod.percent(), Double::sum);
        }
        double scale = realmScale(cult);
        Map<Stat, Double> result = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) {
            result.put(s, flat.get(s) * (1.0 + percent.get(s)) * scale);
        }
        return result;
    }

    // ----- realm scaling (unchanged) -----
    public static final double REALM_STAT_FACTOR = 2.0;
    public static final double PROGRESS_SHARE = 0.7;

    public static double realmScale(QiComponent cult) {
        int index = RealmLadder.indexOf(RealmLadder.byId(cult.getRealmId()));
        double position = index + PROGRESS_SHARE * PowerRating.fullness(cult);
        return Math.pow(REALM_STAT_FACTOR, position);
    }

    /** Text for /cultivation breakdown. */
    public static String describe(StatsComponent stats, QiComponent cult) {
        StringBuilder sb = new StringBuilder("Where your stats come from:\n");
        sb.append("Base: +").append((int) BASE_STAT).append(" to every stat\n");

        StringBuilder spent = new StringBuilder();
        for (Stat s : Stat.values()) {
            if (stats.getAllocated(s) > 0) {
                if (spent.length() > 0) spent.append(", ");
                spent.append(s.displayName()).append(" +").append(stats.getAllocated(s));
            }
        }
        sb.append("Spent points [extra]: ").append(spent.length() > 0 ? spent : "none").append("\n");

        Map<String, List<StatModifier>> bySource = new LinkedHashMap<>();
        for (StatModifier mod : collectModifiers(cult)) {
            bySource.computeIfAbsent(mod.source(), k -> new ArrayList<>()).add(mod);
        }
        for (Map.Entry<String, List<StatModifier>> entry : bySource.entrySet()) {
            List<StatModifier> list = entry.getValue();
            sb.append(entry.getKey()).append(list.get(0).baseline() ? "" : " [extra]").append(": ");
            boolean first = true;
            for (StatModifier m : list) {
                if (m.flat() != 0) {
                    if (!first) sb.append(", ");
                    sb.append(m.stat().displayName()).append(" ").append(String.format("%+.1f", m.flat()));
                    first = false;
                }
                if (m.percent() != 0) {
                    if (!first) sb.append(", ");
                    sb.append(m.stat().displayName()).append(" ").append(String.format("%+.0f%%", m.percent() * 100));
                    first = false;
                }
            }
            sb.append("\n");
        }
        sb.append("Realm scaling: x").append(String.format("%.2f", realmScale(cult))).append("\n");
        sb.append("Only sources marked [extra] count toward overreach. Spiritual sense raises Spirit only.");
        return sb.toString();
    }
}