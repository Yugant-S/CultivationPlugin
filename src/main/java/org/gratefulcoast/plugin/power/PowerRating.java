package org.gratefulcoast.plugin.power;

import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.cultivation.CultivationLogic;
import org.gratefulcoast.plugin.realm.RealmDef;
import org.gratefulcoast.plugin.realm.RealmLadder;
import org.gratefulcoast.plugin.stats.StatCalculator;

public final class PowerRating {

    /** K: how many times stronger one full realm is. */
    public static final double REALM_FACTOR = 10.0;
    /** Gamma: how harshly the power ratio affects damage. Lower = more forgiving. */
    public static final double DAMAGE_EXPONENT = 1.0;

    private PowerRating() {}

    /** How complete you are inside your current realm, from 0.0 to 1.0. */
    public static double fullness(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        if (realm.meridianBased()) {
            return clamp01(c.getMeridians() / (double) CultivationLogic.MERIDIAN_MAX);
        }
        long cost = RealmLadder.costToAdvance(realm, c.getLevel());
        double bar = cost > 0 ? Math.min(1.0, c.getQi() / (double) cost) : 0.0;
        if (realm.senseBaseCost() > 0) {
            double senseBar = Math.min(1.0, c.getSense() / (double) RealmLadder.senseCost(realm, c.getLevel()));
            bar = Math.min(bar, senseBar);
        }
        return clamp01(((c.getLevel() - 1) + bar) / realm.hardCap());
    }

    /** Your total stats divided by what a normal character at your position has. */
    public static double statAdvantage(StatsComponent stats, QiComponent c) {
        double total = StatCalculator.total(StatCalculator.computeForPower(stats, c));
        double baseline = StatCalculator.total(StatCalculator.computeBaseline(c));
        if (baseline <= 0 || total <= 0) return 1.0;
        return total / baseline;
    }

    /** Extra realms' worth of power from stats. A 10x advantage is one full realm. No cap. */
    public static double overreach(StatsComponent stats, QiComponent c) {
        return Math.log(statAdvantage(stats, c)) / Math.log(REALM_FACTOR);
    }

    /** E = realm index + fullness + overreach. */
    public static double exponent(StatsComponent stats, QiComponent c) {
        int index = RealmLadder.indexOf(RealmLadder.byId(c.getRealmId()));
        return index + fullness(c) + overreach(stats, c);
    }

    /** CP = K ^ E. */
    public static double combatPower(StatsComponent stats, QiComponent c) {
        return Math.pow(REALM_FACTOR, exponent(stats, c));
    }

    public static double damageMultiplier(double attackerPower, double defenderPower) {
        return Math.pow(attackerPower / defenderPower, DAMAGE_EXPONENT);
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    /** Headline power measure: 100 x the exponent. Every 100 points is one full realm (10x combat power). */
    public static long rating(StatsComponent stats, QiComponent c) {
        return Math.round(100.0 * exponent(stats, c));
    }
}