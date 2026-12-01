package org.gratefulcoast.plugin.stats;

import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.cultivation.CultivationLogic;
import org.gratefulcoast.plugin.power.PowerRating;
import org.gratefulcoast.plugin.realm.RealmLadder;
import org.gratefulcoast.plugin.realm.EntryOption;
import org.gratefulcoast.plugin.realm.RealmDef;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StatCalculator {

    public static final double BASE_STAT = 10.0;
    public static final double REALM_STAT_FACTOR = 2.0;  // stats multiply by this per realm
    public static final double PROGRESS_SHARE = 0.7;     // share of that growth earned inside the realm
    public static final double SENSE_SPIRIT_RATE = 0.02;   // Spirit per point of spiritual sense

    public static double realmScale(QiComponent cult) {
        int index = RealmLadder.indexOf(RealmLadder.byId(cult.getRealmId()));
        double position = index + PROGRESS_SHARE * PowerRating.fullness(cult);
        return Math.pow(REALM_STAT_FACTOR, position);
    }

    private StatCalculator() {}

    /** Every bonus that applies to this character. New power systems add their lines here. */
    public static List<StatModifier> collectModifiers(QiComponent cult) {
        List<StatModifier> mods = new ArrayList<>();

        long required = Math.min(cult.getMeridians(), CultivationLogic.MERIDIAN_MIN);
        long surplus = Math.max(0, cult.getMeridians() - CultivationLogic.MERIDIAN_MIN);
        addMeridianMods(mods, "Meridians", (int) required, true);
        addMeridianMods(mods, "Meridian surplus", (int) surplus, false);

        if (cult.getSense() > 0) {
            RealmDef senseRealm = RealmLadder.byId(cult.getRealmId());
            required = CultivationLogic.usesSense(senseRealm)
                    ? RealmLadder.senseCost(senseRealm, cult.getLevel()) : 0L;
            long expected = Math.min(cult.getSense(), required);
            surplus = cult.getSense() - expected;
            if (expected > 0) {
                mods.add(new StatModifier("Spiritual sense", Stat.SPIRIT,
                        expected * SENSE_SPIRIT_RATE, 0.0, true));
            }
            if (surplus > 0) {
                mods.add(new StatModifier("Sense surplus", Stat.SPIRIT,
                        surplus * SENSE_SPIRIT_RATE, 0.0, false));
            }
        }

        for (RealmDef r : RealmLadder.all()) {
            String gradeId = cult.getGrade(r.id());
            if (gradeId.isEmpty()) continue;
            for (EntryOption o : r.entryOptions()) {
                if (o.id().equals(gradeId) && o.statPercent() != 0) {
                    for (Stat s : Stat.values()) {
                        mods.add(new StatModifier(o.name(), s, 0.0, o.statPercent(), false));
                    }
                }
            }
        }

        return mods;
    }

    private static void addMeridianMods(List<StatModifier> mods, String source, int count, boolean baseline) {
        if (count <= 0) return;
        mods.add(new StatModifier(source, Stat.VITALITY,   count * 0.5, 0.0, baseline));
        mods.add(new StatModifier(source, Stat.MIGHT,      count * 0.4, 0.0, baseline));
        mods.add(new StatModifier(source, Stat.RESILIENCE, count * 0.3, 0.0, baseline));
        mods.add(new StatModifier(source, Stat.SWIFTNESS,  count * 0.3, 0.0, baseline));
    }

    /** Your real stats. */
    public static Map<Stat, Double> compute(StatsComponent stats, QiComponent cult) {
        return build(stats, cult, false);
    }

    /** What a normal character at your realm position would have: no spent points, no extras. */
    public static Map<Stat, Double> computeBaseline(QiComponent cult) {
        return build(null, cult, true);
    }

    public static double total(Map<Stat, Double> values) {
        double sum = 0.0;
        for (double v : values.values()) sum += v;
        return sum;
    }

    /** final stat = (base + points + flat bonuses) x (1 + percent bonuses) */
    private static Map<Stat, Double> build(StatsComponent stats, QiComponent cult, boolean baselineOnly) {
        Map<Stat, Double> flat = new EnumMap<>(Stat.class);
        Map<Stat, Double> percent = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) {
            flat.put(s, BASE_STAT + (baselineOnly ? 0 : stats.getAllocated(s)));
            percent.put(s, 0.0);
        }
        for (StatModifier mod : collectModifiers(cult)) {
            if (baselineOnly && !mod.baseline()) continue;
            flat.merge(mod.stat(), mod.flat(), Double::sum);
            percent.merge(mod.stat(), mod.percent(), Double::sum);
        }
        Map<Stat, Double> result = new EnumMap<>(Stat.class);
        double scale = realmScale(cult);
        for (Stat s : Stat.values()) {
            result.put(s, flat.get(s) * (1.0 + percent.get(s)) * scale);
        }
        return result;
    }

    /** Text for /cultivation breakdown. */
    public static String describe(StatsComponent stats, QiComponent cult) {
        StringBuilder sb = new StringBuilder("Where your stats come from:\n");
        sb.append("Base: +").append((int) BASE_STAT).append(" to every stat\n");
        sb.append("Realm scaling: x").append(String.format("%.2f", realmScale(cult))).append("\n");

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
        sb.append("Only sources marked [extra] count toward overreach.");
        return sb.toString();
    }
}