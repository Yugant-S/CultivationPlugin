package org.gratefulcoast.plugin.dev;

import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.cultivation.CultivationLogic;
import org.gratefulcoast.plugin.power.PowerRating;
import org.gratefulcoast.plugin.realm.RealmDef;
import org.gratefulcoast.plugin.realm.RealmLadder;
import org.gratefulcoast.plugin.stats.Stat;
import org.gratefulcoast.plugin.stats.StatCalculator;

import java.util.EnumMap;
import java.util.Map;

/** Plays a character automatically and checks the rules. Run it with the green arrow next to main. */
public class Simulation {

    private static int failures = 0;

    private record Snap(double exponent, double power, double advantage, Map<Stat, Double> stats) {
        static Snap of(QiComponent c, StatsComponent s) {
            return new Snap(PowerRating.exponent(s, c), PowerRating.combatPower(s, c),
                    PowerRating.statAdvantage(s, c), new EnumMap<>(StatCalculator.compute(s, c)));
        }
    }

    public static void main(String[] args) {
        play("RUSH: break through as soon as allowed", false, false);
        play("MAX: finish every realm completely first", true, false);
        play("RUSH + every point into Might", false, true);
        System.out.println();
        System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
    }

    private static void play(String title, boolean maxOut, boolean spendInMight) {
        System.out.println();
        System.out.println("=== " + title + " ===");
        QiComponent c = new QiComponent();
        StatsComponent s = new StatsComponent();
        row("start", c, s);

        for (int step = 0; step < 5000; step++) {
            RealmDef realm = RealmLadder.byId(c.getRealmId());

            if (!maxOut || isMaxed(c, realm)) {
                Snap before = Snap.of(c, s);
                String msg = CultivationLogic.breakthrough(c, s);
                if (msg.startsWith("Breakthrough!")) {
                    Snap after = Snap.of(c, s);
                    String label = realm.id() + " -> " + RealmLadder.byId(c.getRealmId()).id();
                    row(">> " + label, c, s);
                    checkBreakthrough(label, before, after);
                    if (spendInMight) spend(s);
                    continue;
                }
                if (msg.startsWith("The next realm")) {
                    System.out.println("(end of the ladder at " + realm.name() + ")");
                    return;
                }
            }

            if (maxOut && !realm.meridianBased()
                    && CultivationLogic.deepen(c, s).startsWith("You deepen")) {
                row("deepen", c, s);
                if (spendInMight) spend(s);
                continue;
            }

            double powerBefore = PowerRating.combatPower(s, c);
            CultivationLogic.addProgress(c, s, CultivationLogic.testGain(c));
            if (spendInMight) spend(s);
            row("meditate", c, s);
            double powerAfter = PowerRating.combatPower(s, c);
            check(powerAfter >= powerBefore - 1e-9,
                    "combat power dropped while meditating: " + powerBefore + " -> " + powerAfter);
        }
        System.out.println("Stopped: step limit reached (something is not progressing).");
        failures++;
    }

    private static boolean isMaxed(QiComponent c, RealmDef realm) {
        if (realm.meridianBased()) return c.getMeridians() >= CultivationLogic.MERIDIAN_MAX;
        return c.getLevel() >= realm.hardCap()
                && c.getQi() >= RealmLadder.costToAdvance(realm, c.getLevel());
    }

    private static void spend(StatsComponent s) {
        if (s.getUnspent() > 0) CultivationLogic.allocate(s, "might", s.getUnspent());
    }

    private static void checkBreakthrough(String label, Snap before, Snap after) {
        check(after.power() >= before.power() * 0.9999,
                label + ": combat power dropped " + fmtPower(before.power()) + " -> " + fmtPower(after.power()));
        check(Math.abs(after.advantage() - before.advantage()) <= 0.005,
                label + ": stat advantage changed "
                        + String.format("%.3f -> %.3f", before.advantage(), after.advantage()));
        for (Stat st : Stat.values()) {
            check(after.stats().get(st) >= before.stats().get(st) - 1e-9,
                    label + ": " + st.displayName() + " dropped "
                            + String.format("%.1f -> %.1f", before.stats().get(st), after.stats().get(st)));
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            failures++;
            System.out.println("   FAIL: " + message);
        }
    }

    private static String fmtPower(double cp) {
        return cp >= 1_000_000 ? String.format("%.3e", cp) : String.format("%,.1f", cp);
    }

    private static void row(String what, QiComponent c, StatsComponent s) {
        Map<Stat, Double> st = StatCalculator.compute(s, c);
        System.out.printf("%-30s %-12s L%-2d mer %-3d | exp %5.2f | CP %10s | adv x%.3f | Vit %7.1f Might %7.1f | pts %d%n",
                what, RealmLadder.byId(c.getRealmId()).id(), c.getLevel(), c.getMeridians(),
                PowerRating.exponent(s, c), fmtPower(PowerRating.combatPower(s, c)),
                PowerRating.statAdvantage(s, c), st.get(Stat.VITALITY), st.get(Stat.MIGHT), s.getUnspent());
    }
}