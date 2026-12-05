package org.gratefulcoast.plugin.dev;

import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.cultivation.CultivationLogic;
import org.gratefulcoast.plugin.power.PowerRating;
import org.gratefulcoast.plugin.realm.RealmDef;
import org.gratefulcoast.plugin.realm.RealmLadder;
import org.gratefulcoast.plugin.stats.Stat;
import org.gratefulcoast.plugin.stats.StatCalculator;
import org.gratefulcoast.plugin.stats.StatModifier;
import org.gratefulcoast.plugin.realm.EntryOption;
import org.gratefulcoast.plugin.dao.DaoDef;
import org.gratefulcoast.plugin.dao.DaoStates;
import org.gratefulcoast.plugin.dao.DaoConfig;
import org.gratefulcoast.plugin.dao.DaoRegistry;
import org.gratefulcoast.plugin.dao.DaoEntry;
import org.gratefulcoast.plugin.util.Numbers;
import org.gratefulcoast.plugin.divine.DivineAbilityDef;
import org.gratefulcoast.plugin.divine.DivineAbilityEntry;
import org.gratefulcoast.plugin.divine.DivineRegistry;
import org.gratefulcoast.plugin.divine.DivineConfig;
import org.gratefulcoast.plugin.cultivation.DivineLogic;
import java.util.EnumMap;
import java.util.Map;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;

/** Plays a character automatically and checks the rules. Run it with the green arrow next to main. */
public class Simulation {

    private static int failures = 0;
    private static final java.util.Set<String> FUTURE_REALMS =
            java.util.Set.of("body_integration", "mahayana", "tribulation_transcendence");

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
        foundationRun("human", 9, "");
        foundationRun("earthly", 11, "foundation_pill_high");
        foundationRun("heavenly", 13, "heavenly_treasure");
        foundationRefusals();
        senseTests();
        goldenCoreTests();
        scaleTests();
        daoTests();
        numberTests();
        daoListTests();
        growthTests();
        divineTests();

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
                if (msg.startsWith("The next realm") || msg.startsWith("You must choose")) {
                    System.out.println("(stopped at " + realm.name() + ": the next step needs a choice)");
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
            CultivationLogic.testMeditate(c, s);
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

    private static boolean climbToQiRefining(QiComponent c, StatsComponent s, int level) {
        for (int step = 0; step < 5000; step++) {
            RealmDef realm = RealmLadder.byId(c.getRealmId());
            if (realm.id().equals("qi_refining") && c.getLevel() >= level
                    && c.getQi() >= RealmLadder.costToAdvance(realm, c.getLevel())) return true;
            if (!realm.id().equals("qi_refining")) {
                if (CultivationLogic.breakthrough(c, s).startsWith("Breakthrough!")) continue;
            } else if (c.getLevel() >= realm.breakthroughLevel()
                    && CultivationLogic.deepen(c, s).startsWith("You deepen")) {
                continue;
            }
            CultivationLogic.testMeditate(c, s);
        }
        System.out.println("Stopped: step limit reached while climbing.");
        failures++;
        return false;
    }

    private static double optionPercent(String gradeId) {
        for (EntryOption o : RealmLadder.byId("foundation").entryOptions()) {
            if (o.id().equals(gradeId)) return o.statPercent();
        }
        return 0.0;
    }

    private static void foundationRun(String gradeId, int targetLevel, String token) {
        System.out.println();
        System.out.println("=== FOUNDATION: " + gradeId + " at Qi Refining level " + targetLevel + " ===");
        QiComponent c = new QiComponent();
        StatsComponent s = new StatsComponent();
        if (!climbToQiRefining(c, s, targetLevel)) return;

        row("ready", c, s);
        Snap before = Snap.of(c, s);
        double fullnessBefore = PowerRating.fullness(c);

        String chosen = CultivationLogic.choose(c, gradeId);
        check(chosen.startsWith("You set"), "choose failed: " + chosen);

        if (!token.isEmpty()) {
            String refused = CultivationLogic.breakthrough(c, s);
            check(refused.contains("also needs"), "should be refused without " + token + " but got: " + refused);
            c.addToken(token);
        }

        String msg = CultivationLogic.breakthrough(c, s);
        check(msg.startsWith("Breakthrough!"), "breakthrough failed: " + msg);
        if (!msg.startsWith("Breakthrough!")) return;

        Snap after = Snap.of(c, s);
        row(">> qi_refining -> foundation (" + gradeId + ")", c, s);

        double expectedGain = (1.0 - fullnessBefore) + Math.log10(1.0 + optionPercent(gradeId));
        double actualGain = after.exponent() - before.exponent();
        check(Math.abs(actualGain - expectedGain) < 1e-6,
                "exponent gain was " + String.format("%.4f", actualGain)
                        + ", expected " + String.format("%.4f", expectedGain));
        check(c.getGrade("foundation").equals(gradeId), "grade was not recorded");
        if (!token.isEmpty()) check(!c.hasToken(token), "token was not consumed");
        for (Stat st : Stat.values()) {
            check(after.stats().get(st) >= before.stats().get(st) - 1e-9, st.displayName() + " dropped");
        }
    }

    private static void foundationRefusals() {
        System.out.println();
        System.out.println("=== FOUNDATION: things that must be refused ===");
        QiComponent c = new QiComponent();
        StatsComponent s = new StatsComponent();
        if (!climbToQiRefining(c, s, 9)) return;

        String noChoice = CultivationLogic.breakthrough(c, s);
        check(noChoice.startsWith("You must choose"), "should demand a choice first: " + noChoice);

        CultivationLogic.choose(c, "heavenly");
        c.addToken("heavenly_treasure");
        String tooLow = CultivationLogic.breakthrough(c, s);
        check(tooLow.contains("needs Qi Refining level 13"), "level 9 must not allow Heavenly: " + tooLow);
        check(c.hasToken("heavenly_treasure"), "token must not be consumed by a refused attempt");
        check(c.getRealmId().equals("qi_refining"), "must still be Qi Refining after a refusal");

        String unknown = CultivationLogic.choose(c, "divine");
        check(unknown.startsWith("Unknown choice"), "unknown option was accepted: " + unknown);
        System.out.println("(refusal checks done)");
    }

    private static QiComponent freshFoundation() {
        QiComponent c = new QiComponent();
        c.setRealmId("foundation");
        c.setLevel(1);
        return c;
    }

    private static void senseTests() {
        System.out.println();
        System.out.println("=== SPIRITUAL SENSE ===");
        RealmDef realm = RealmLadder.byId("foundation");
        check(CultivationLogic.usesSense(realm), "Foundation should use spiritual sense");

        // A: a full qi bar is not enough without sense
        QiComponent c = freshFoundation();
        StatsComponent s = new StatsComponent();
        long qiLevel1 = RealmLadder.costToAdvance(realm, 1);
        CultivationLogic.addProgress(c, s, qiLevel1, 0);
        check(c.getLevel() == 1, "level rose without enough spiritual sense");
        check(c.getQi() == qiLevel1, "the bar should stay full while waiting for sense");
        row("full bar, no sense", c, s);

        // B: reaching the threshold lets the level rise, and sense is kept, not spent
        CultivationLogic.addProgress(c, s, 0, RealmLadder.senseCost(realm, 1));
        check(c.getLevel() == 2, "level did not rise once sense was enough");
        check(c.getSense() == RealmLadder.senseCost(realm, 1), "sense should not be consumed");
        check(s.getUnspent() == CultivationLogic.pointsPerLevel(RealmLadder.indexOf(realm)),
                "wrong stat points for the level gained: " + s.getUnspent());
        row("sense reached", c, s);

        // C: a full climb with test meditation
        c = freshFoundation();
        s = new StatsComponent();
        int waits = 0;
        int steps = 0;
        double previousPower = PowerRating.combatPower(s, c);
        while (steps < 200) {
            long needQi = RealmLadder.costToAdvance(realm, c.getLevel());
            if (c.getLevel() >= realm.hardCap() && c.getQi() >= needQi
                    && c.getSense() >= RealmLadder.senseCost(realm, c.getLevel())) break;
            int levelBefore = c.getLevel();
            CultivationLogic.testMeditate(c, s);
            steps++;
            if (c.getLevel() == levelBefore && levelBefore < realm.breakthroughLevel()
                    && c.getQi() >= RealmLadder.costToAdvance(realm, levelBefore)) waits++;
            double power = PowerRating.combatPower(s, c);
            check(power >= previousPower - 1e-9, "combat power dropped during the sense climb");
            previousPower = power;
            row("meditate", c, s);
        }
        check(steps < 200, "the climb never finished");
        check(waits > 0, "sense never held the player back, so the gate was not exercised");
        System.out.println("climb finished in " + steps + " meditations; held back by sense " + waits + " times");

        // D: the last level needs sense to break through
        c = freshFoundation();
        s = new StatsComponent();
        c.setLevel(9);
        c.setQi(RealmLadder.costToAdvance(realm, 9));
        String refused = CultivationLogic.breakthrough(c, s);
        check(refused.contains("spiritual sense"), "breakthrough should need spiritual sense: " + refused);
        c.setSense(RealmLadder.senseCost(realm, 9));
        String allowed = CultivationLogic.breakthrough(c, s);
        check(!allowed.contains("spiritual sense"), "enough sense should pass the sense check: " + allowed);

        // E: sense raises Spirit
        c = freshFoundation();
        s = new StatsComponent();
        double spiritBefore = StatCalculator.compute(s, c).get(Stat.SPIRIT);
        c.setSense(1000);
        double spiritAfter = StatCalculator.compute(s, c).get(Stat.SPIRIT);
        check(spiritAfter > spiritBefore, "spiritual sense should raise Spirit");
        System.out.println(String.format("Spirit with sense 0 -> 1000: %.1f -> %.1f", spiritBefore, spiritAfter));

        // F: at the peak, extra sense must not change combat power (sense is power-neutral)
        c = freshFoundation();
        s = new StatsComponent();
        c.setLevel(9);
        c.setQi(RealmLadder.costToAdvance(realm, 9));
        c.setSense(RealmLadder.senseCost(realm, 9));
        double peakStart = PowerRating.combatPower(s, c);
        for (int i = 0; i < 20; i++) {
            CultivationLogic.testMeditate(c, s);
            double now = PowerRating.combatPower(s, c);
            check(Math.abs(now - peakStart) <= 1e-9 * peakStart,
                    "extra sense at the peak changed combat power: " + peakStart + " -> " + now);
        }

        // G: banking a lot of sense and then levelling up must never lower power
        c = freshFoundation();
        s = new StatsComponent();
        c.setSense(5000);
        double before = PowerRating.combatPower(s, c);
        for (int i = 0; i < 100; i++) {
            long needQi = RealmLadder.costToAdvance(realm, c.getLevel());
            if (c.getLevel() >= realm.hardCap() && c.getQi() >= needQi) break;
            CultivationLogic.addProgress(c, s, needQi, 0);
            double now = PowerRating.combatPower(s, c);
            check(now >= before - 1e-9, "levelling with banked sense lowered power: " + before + " -> " + now);
            before = now;
        }
    }

    private static void goldenCoreTests() {
        System.out.println();
        System.out.println("=== GOLDEN CORE ===");
        RealmDef foundation = RealmLadder.byId("foundation");
        RealmDef core = RealmLadder.byId("golden_core");
        check(core.hardCap() == 18 && core.breakthroughLevel() == 9,
                "Golden Core should be 9 levels plus 9 revolutions");
        check(!core.tiers().isEmpty(), "Golden Core should define core tiers");
        check(RealmLadder.levelLabel(core, 12).equals("Revolution 3"),
                "level 12 should read Revolution 3, got " + RealmLadder.levelLabel(core, 12));

        // A: Foundation -> Golden Core needs no choice and must not lower anything
        QiComponent c = new QiComponent();
        StatsComponent s = new StatsComponent();
        c.setRealmId("foundation");
        c.setLevel(9);
        c.setQi(RealmLadder.costToAdvance(foundation, 9));
        c.setSense(RealmLadder.senseCost(foundation, 9));
        Snap before = Snap.of(c, s);
        String msg = CultivationLogic.breakthrough(c, s);
        check(msg.startsWith("Breakthrough!"), "Foundation -> Golden Core failed: " + msg);
        if (!msg.startsWith("Breakthrough!")) return;
        row(">> foundation -> golden_core", c, s);
        checkBreakthrough("foundation -> golden_core", before, Snap.of(c, s));

        // B: climb the nine revolutions
        c = new QiComponent();
        s = new StatsComponent();
        c.setRealmId("golden_core");
        c.setLevel(9);
        c.setQi(RealmLadder.costToAdvance(core, 9));
        c.setSense(RealmLadder.senseCost(core, 9));
        check(RealmLadder.currentTier(core, 9) == null, "level 9 should have no core tier yet");
        double previous = PowerRating.combatPower(s, c);
        int steps = 0;
        while (steps < 500) {
            long needQi = RealmLadder.costToAdvance(core, c.getLevel());
            if (c.getLevel() >= core.hardCap() && c.getQi() >= needQi
                    && c.getSense() >= RealmLadder.senseCost(core, c.getLevel())) break;
            int levelBefore = c.getLevel();
            if (!CultivationLogic.deepen(c, s).startsWith("You deepen")) {
                CultivationLogic.testMeditate(c, s);
            }
            steps++;
            double power = PowerRating.combatPower(s, c);
            check(power >= previous * (1.0 - 1e-9),
                    "combat power dropped on the way up: " + fmtPower(previous) + " -> " + fmtPower(power)
                            + " at level " + c.getLevel());
            previous = power;
            if (c.getLevel() != levelBefore) {
                row("revolution " + (c.getLevel() - core.breakthroughLevel()), c, s);
            }
        }
        check(steps < 500, "the revolution climb never finished");
        check(c.getLevel() == 18, "should reach the ninth revolution, stopped at level " + c.getLevel());
        check(Math.abs(PowerRating.statAdvantage(s, c) - 3.0) < 1e-6,
                "the Legendary core should give x3.0, got " + PowerRating.statAdvantage(s, c));
        System.out.println("golden core climb finished in " + steps + " steps");

        // C: the tier is remembered when the realm is left
        c = new QiComponent();
        c.setRealmId("golden_core");
        c.setLevel(14);
        CultivationLogic.recordTier(c, core);
        check(c.getGrade("golden_core#tier").equals("mid_core"),
                "tier was not recorded: " + c.getGrade("golden_core#tier"));
        c.setRealmId("foundation");   // pretend the realm was left: the saved tier must keep applying
        boolean applied = false;
        for (StatModifier m : StatCalculator.collectModifiers(c)) {
            if (m.source().equals("Mid-Grade Core")) applied = true;
        }
        check(applied, "a recorded core tier should keep applying after leaving the realm");
    }

    private static void scaleTests() {
        System.out.println();
        System.out.println("=== REALM SCALING ===");
        for (RealmDef r : RealmLadder.all()) {
            QiComponent c = new QiComponent();
            c.setRealmId(r.id());
            c.setLevel(1);
            StatsComponent s = new StatsComponent();
            double expected = StatCalculator.BASE_STAT
                    * Math.pow(StatCalculator.REALM_STAT_FACTOR, RealmLadder.indexOf(r));
            double actual = StatCalculator.compute(s, c).get(Stat.VITALITY);
            check(Math.abs(actual - expected) < 1e-9,
                    r.id() + ": a plain character's Vitality should be " + expected + " but is " + actual);
            check(PowerRating.rating(s, c) == 100L * RealmLadder.indexOf(r),
                    r.id() + ": the rating at the start of a realm should be 100 x its index, got "
                            + PowerRating.rating(s, c));
        }
    }

    private static void daoTests() {
        System.out.println();
        System.out.println("=== DAO COMPREHENSION ===");

        // A: state names and milestones exactly at their boundaries
        long[] units = {0, 99, 100, 999, 1_000, 9_999, 10_000, 99_999, 100_000, 999_999, 1_000_000};
        String[] names = {"Unawakened", "Unawakened", "Dao Resonance", "Dao Resonance",
                "Nascent Soul Attunement", "Nascent Soul Attunement", "Law Embryonic Form",
                "Law Embryonic Form", "Law Refinement", "Law Refinement", "Dao Completion"};
        for (int i = 0; i < units.length; i++) {
            check(DaoStates.stateName(units[i]).equals(names[i]),
                    units[i] + " units should be " + names[i] + " but is " + DaoStates.stateName(units[i]));
        }
        check(DaoStates.milestoneCrossed(999, 1_000).equals("First Insight"), "0.1% should be First Insight");
        check(DaoStates.milestoneCrossed(9_999, 10_000).equals("Law Awakening"), "1% should be Law Awakening");
        check(DaoStates.milestoneCrossed(99_999, 100_000).equals("Law Manifestation"), "10% should be Law Manifestation");
        check(DaoStates.milestoneCrossed(999_999, 1_000_000).equals("Dao Completion"), "100% should be Dao Completion");
        check(DaoStates.milestoneCrossed(50, 60).isEmpty(), "no milestone expected between 0.005% and 0.006%");
        check(DaoStates.percent(1_000).equals("0.1000%"), "formatting was " + DaoStates.percent(1_000));

        // B: the gate into Nascent Soul
        RealmDef core = RealmLadder.byId("golden_core");
        RealmDef nascent = RealmLadder.byId("nascent_soul");
        check(nascent.entryComprehension() == 1_000,
                "Nascent Soul should need 0.1% (1,000 units), got " + nascent.entryComprehension());

        QiComponent c = new QiComponent();
        StatsComponent s = new StatsComponent();
        c.setRealmId("golden_core");
        c.setLevel(9);
        c.setQi(RealmLadder.costToAdvance(core, 9));
        c.setSense(RealmLadder.senseCost(core, 9));

        String none = CultivationLogic.breakthrough(c, s);
        check(none.contains("comprehension"), "no comprehension should block the breakthrough: " + none);

        CultivationLogic.comprehend(c, "fire", 9);                       // 0.09%
        String almost = CultivationLogic.breakthrough(c, s);
        check(almost.contains("comprehension"), "0.09% should still block the breakthrough: " + almost);
        check(c.getRealmId().equals("golden_core"), "a refused breakthrough must not move the player");

        String insight = CultivationLogic.comprehend(c, "fire", 1);      // now exactly 0.10%
        check(insight.contains("First Insight"), "reaching 0.10% should announce First Insight: " + insight);

        Snap before = Snap.of(c, s);
        String done = CultivationLogic.breakthrough(c, s);
        check(done.startsWith("Breakthrough!"), "0.10% should allow the breakthrough: " + done);
        if (done.startsWith("Breakthrough!")) {
            row(">> golden_core -> nascent_soul", c, s);
            checkBreakthrough("golden_core -> nascent_soul", before, Snap.of(c, s));
        }

        // C: two Daos do not add up; only the best one counts
        c = new QiComponent();
        s = new StatsComponent();
        c.setRealmId("golden_core");
        c.setLevel(9);
        c.setQi(RealmLadder.costToAdvance(core, 9));
        c.setSense(RealmLadder.senseCost(core, 9));
        CultivationLogic.comprehend(c, "fire", 6);
        CultivationLogic.comprehend(c, "water", 6);
        String spread = CultivationLogic.breakthrough(c, s);
        check(spread.contains("comprehension"), "0.06% in two Daos must not add up to 0.1%: " + spread);

        // D: a Mid-Grade core is kept through the breakthrough
        c = new QiComponent();
        s = new StatsComponent();
        c.setRealmId("golden_core");
        c.setLevel(13);
        c.setQi(RealmLadder.costToAdvance(core, 13));
        c.setSense(RealmLadder.senseCost(core, 13));
        CultivationLogic.comprehend(c, "earth", 10);
        before = Snap.of(c, s);
        String kept = CultivationLogic.breakthrough(c, s);
        check(kept.startsWith("Breakthrough!"), "level 13 breakthrough failed: " + kept);
        if (kept.startsWith("Breakthrough!")) {
            row(">> golden_core -> nascent_soul", c, s);
            checkBreakthrough("golden_core(13) -> nascent_soul", before, Snap.of(c, s));
            check(c.getGrade("golden_core#tier").equals("mid_core"),
                    "the Mid-Grade core was not recorded: " + c.getGrade("golden_core#tier"));
            check(Math.abs(PowerRating.statAdvantage(s, c) - 1.5) < 1e-6,
                    "the kept core tier should still give x1.5, got " + PowerRating.statAdvantage(s, c));
        }

        // E: cloning keeps comprehension (a copy that forgets it would silently lose progress)
        QiComponent original = new QiComponent();
        CultivationLogic.comprehend(original, "metal", 25);
        QiComponent copy = (QiComponent) original.clone();
        check(original.getDao("metal") > 0 && copy.getDao("metal") == original.getDao("metal"),
                "clone lost Dao comprehension");
        CultivationLogic.comprehend(original, "metal", 25);
        check(copy.getDao("metal") == 2_500L, "the clone shares data with the original: " + copy.getDao("metal"));

        // F: the cap, and bad input
        c = new QiComponent();
        for (int i = 0; i < 12; i++) CultivationLogic.comprehend(c, "wood", 10_000);
        check(c.getDao("wood") == DaoStates.FULL, "comprehension should stop at 100%, got " + c.getDao("wood"));
        check(CultivationLogic.comprehend(c, "banana", 5).startsWith("Unknown Dao"), "unknown Dao accepted");
        check(CultivationLogic.comprehend(c, "fire", 0).startsWith("Amount"), "zero amount accepted");

        // G: adding a Dao is a data change, not a code change
        DaoRegistry.load(new DaoConfig(new DaoEntry[]{
                new DaoEntry("fire", "Fire"),
                new DaoEntry("time", "Time"),
                new DaoEntry(" Sword Dao! ", "Sword")}));
        try {
            check(DaoRegistry.find("time") != null, "a Dao added in data should be found");
            check(DaoRegistry.find("water") == null, "a Dao left out of the data should not exist");
            check(DaoRegistry.find("sword_dao_") != null, "ids should be cleaned: " + DaoRegistry.idList());
            c = new QiComponent();
            s = new StatsComponent();
            c.setRealmId("golden_core");
            c.setLevel(9);
            c.setQi(RealmLadder.costToAdvance(core, 9));
            c.setSense(RealmLadder.senseCost(core, 9));
            CultivationLogic.comprehend(c, "time", 10);
            check(CultivationLogic.breakthrough(c, s).startsWith("Breakthrough!"),
                    "a Dao added later should satisfy the gate");
            DaoRegistry.load(new DaoConfig(new DaoEntry[0]));
            check(DaoRegistry.find("fire") != null, "an empty Dao list should fall back to the defaults");
        } finally {
            DaoRegistry.load(new DaoConfig());   // never leave test data behind
        }
    }

    private static void numberTests() {
        System.out.println();
        System.out.println("=== NUMBERS ===");
        String[][] doubles = {
                {"0.0", Numbers.compact(0.0)}, {"1.2", Numbers.compact(1.2)},
                {"1,234.5", Numbers.compact(1234.5)}, {"12.34K", Numbers.compact(12_340.0)},
                {"263.98K", Numbers.compact(263_976.8)}, {"1.50M", Numbers.compact(1_500_000.0)},
                {"2.63B", Numbers.compact(2_631_600_000.0)}, {"4.20T", Numbers.compact(4.2e12)},
                {"1.00M", Numbers.compact(999_999.5)}, {"1.00e+15", Numbers.compact(1.0e15)},
                {"-12.34K", Numbers.compact(-12_340.0)}, {"9,999", Numbers.compact(9_999L)},
                {"238.05K", Numbers.compact(238_050L)}};
        for (String[] pair : doubles) {
            check(pair[0].equals(pair[1]), "expected " + pair[0] + " but got " + pair[1]);
        }
        check(Numbers.addSaturating(5, 7) == 12, "plain addition broke");
        check(Numbers.addSaturating(Long.MAX_VALUE - 5, 100) == Long.MAX_VALUE, "addition should clamp at the top");
        check(Numbers.addSaturating(Long.MIN_VALUE + 5, -100) == Long.MIN_VALUE, "addition should clamp at the bottom");

        // qi and sense must never wrap around to a negative number
        QiComponent c = freshFoundation();
        StatsComponent s = new StatsComponent();
        c.setSense(Long.MAX_VALUE - 5);
        CultivationLogic.addProgress(c, s, 0, 1_000);
        check(c.getSense() == Long.MAX_VALUE, "sense should clamp, got " + c.getSense());
        c.setQi(Long.MAX_VALUE - 5);
        CultivationLogic.addProgress(c, s, 1_000, 0);
        check(c.getQi() >= 0, "qi wrapped around to " + c.getQi());
    }

    private static void daoListTests() {
        System.out.println();
        System.out.println("=== DAO LIST ===");
        List<DaoDef> all = DaoRegistry.all();
        check(all.size() == 50, "expected 50 default Daos, got " + all.size());
        HashSet<String> ids = new HashSet<>();
        LinkedHashSet<String> groups = new LinkedHashSet<>();
        for (DaoDef d : all) {
            check(ids.add(d.id()), "duplicate Dao id: " + d.id());
            check(!d.group().isEmpty(), d.id() + " has no group");
            groups.add(d.group());
        }
        check(groups.size() == 5, "expected 5 groups, got " + groups);
        check(DaoRegistry.find("fire") != null && DaoRegistry.find("fire").equals(DaoRegistry.find("Flame")),
                "fire and Flame should be the same Dao");
        check(DaoRegistry.find("chaos") != null && DaoRegistry.find("chaos_origin") != null
                        && !DaoRegistry.find("chaos").equals(DaoRegistry.find("chaos_origin")),
                "Chaos and Chaos Origin must be separate Daos");
        check(DaoRegistry.find("Earthly Laws") != null, "names with spaces should be found");
        check(DaoRegistry.find("banana") == null, "an unknown Dao should not be found");
        String list = DaoRegistry.listText();
        check(list.contains("Elemental:") && list.contains("killing_intent"), "the Dao list text looks wrong: " + list);

        // every one of the 50 can actually be comprehended
        for (DaoDef d : all) {
            QiComponent c = new QiComponent();
            String msg = CultivationLogic.comprehend(c, d.id(), 10);
            check(msg.contains("First Insight") && c.getDao(d.id()) == 1_000L,
                    d.id() + ": comprehension did not register: " + msg);
        }
    }

    private static void growthTests() {
        System.out.println();
        System.out.println("=== GROWTH ===");
        RealmDef previous = null;
        for (RealmDef r : RealmLadder.all()) {
            if (previous != null && previous.baseCost() > 0 && r.baseCost() > 0) {
                check(r.baseCost() == 4L * previous.baseCost(),
                        r.id() + ": qi base cost should be 4x the previous realm ("
                                + previous.baseCost() + " -> " + r.baseCost() + ")");
            }
            previous = r;
        }
        RealmDef lastSense = null;
        for (RealmDef r : RealmLadder.all()) {
            if (r.senseBaseCost() > 0) {
                if (lastSense != null) {
                    check(r.senseBaseCost() == 4L * lastSense.senseBaseCost(),
                            r.id() + ": sense base cost should be 4x the previous sense realm");
                }
                lastSense = r;
            }
        }
        for (RealmDef r : RealmLadder.all()) {
            long top = RealmLadder.costToAdvance(r, r.hardCap());
            check(top > 0 && top < Long.MAX_VALUE / 1_000,
                    r.id() + ": the top-level qi cost is too close to the limit of long: " + top);
        }
    }

    private static QiComponent characterIn(String realmId) {
        QiComponent c = new QiComponent();
        c.setRealmId(realmId);
        c.setLevel(1);
        return c;
    }

    private static QiComponent divinityCharacter() {
        return characterIn("divinity_transformation");
    }

    private static void giveDaoFor(QiComponent c, DivineAbilityDef a, int extraHundredths) {
        CultivationLogic.comprehend(c, a.dao(), (int) (a.minComprehension() / 100L) + extraHundredths);
    }

    /** A realm's comprehension gate: every step but the last must be refused, the last must open it. */
    private static void gateTest(String fromId, String toId, int[] steps, String milestone) {
        RealmDef from = RealmLadder.byId(fromId);
        QiComponent c = new QiComponent();
        StatsComponent s = new StatsComponent();
        c.setRealmId(fromId);
        c.setLevel(9);
        c.setQi(RealmLadder.costToAdvance(from, 9));
        c.setSense(RealmLadder.senseCost(from, 9));
        for (int i = 0; i < steps.length - 1; i++) {
            CultivationLogic.comprehend(c, "fire", steps[i]);
            check(CultivationLogic.breakthrough(c, s).contains("comprehension"),
                    toId + ": should still be refused after step " + (i + 1));
            check(c.getRealmId().equals(fromId), "a refused breakthrough must not move the player");
        }
        String last = CultivationLogic.comprehend(c, "fire", steps[steps.length - 1]);
        check(last.contains(milestone), toId + ": expected the milestone " + milestone + ": " + last);
        Snap before = Snap.of(c, s);
        String msg = CultivationLogic.breakthrough(c, s);
        check(msg.startsWith("Breakthrough!"), toId + ": the breakthrough failed: " + msg);
        if (msg.startsWith("Breakthrough!")) {
            row(">> " + fromId + " -> " + toId, c, s);
            checkBreakthrough(fromId + " -> " + toId, before, Snap.of(c, s));
            check(c.getRealmId().equals(toId), "should now be in " + toId);
        }
    }

    private static void divineTests() {
        System.out.println();
        System.out.println("=== DIVINITY, VOID AND DIVINE ABILITIES ===");

        // A: the realms and their comprehension gates (1% and 10%)
        RealmDef nascent = RealmLadder.byId("nascent_soul");
        RealmDef divinity = RealmLadder.find("divinity_transformation");
        RealmDef voidRealm = RealmLadder.find("void_refinement");
        check(divinity != null && voidRealm != null, "Divinity Transformation and Void Refinement must exist");
        if (divinity == null || voidRealm == null) return;
        check(RealmLadder.indexOf(divinity) == RealmLadder.indexOf(nascent) + 1, "Divinity should follow Nascent Soul");
        check(RealmLadder.indexOf(voidRealm) == RealmLadder.indexOf(divinity) + 1, "Void Refinement should follow Divinity");
        check(divinity.entryComprehension() == 10_000L, "Divinity should need 1%, got " + divinity.entryComprehension());
        check(voidRealm.entryComprehension() == 100_000L, "Void should need 10%, got " + voidRealm.entryComprehension());
        gateTest("nascent_soul", "divinity_transformation", new int[]{10, 89, 1}, "Law Awakening");
        gateTest("divinity_transformation", "void_refinement", new int[]{999, 1}, "Law Manifestation");

        // B: the default abilities are consistent
        List<DivineAbilityDef> all = DivineRegistry.all();
        check(all.size() == 30, "expected the 30 default divine abilities, got " + all.size());
        HashSet<String> ids = new HashSet<>();
        HashSet<String> names = new HashSet<>();
        for (DivineAbilityDef a : all) {
            check(ids.add(a.id()), "duplicate ability id: " + a.id());
            check(names.add(a.name().toLowerCase()), "duplicate ability name: " + a.name());
            check(a.fragments() >= 1, a.id() + " needs at least one fragment");
            check(a.minRealm().isEmpty() || RealmLadder.find(a.minRealm()) != null
                            || FUTURE_REALMS.contains(a.minRealm()),
                    a.id() + " names a realm that does not exist: " + a.minRealm());
            check(a.dao().isEmpty() || DaoRegistry.find(a.dao()) != null,
                    a.id() + " names a Dao that does not exist: " + a.dao());
            check(!a.description().isEmpty(), a.id() + " has no description");
        }
        DivineAbilityDef tier1 = DivineRegistry.find("spirit_eye");
        DivineAbilityDef tier2 = DivineRegistry.find("time_concept");
        DivineAbilityDef tier3 = DivineRegistry.find("temporal_reversal");
        check(tier1 != null && tier2 != null && tier3 != null,
                "spirit_eye, time_concept and temporal_reversal should exist");
        if (tier1 == null || tier2 == null || tier3 == null) return;
        check(tier1.fragments() < tier2.fragments() && tier2.fragments() < tier3.fragments(),
                "later tiers should need more fragments");
        check(tier1.minComprehension() < tier2.minComprehension() && tier2.minComprehension() < tier3.minComprehension(),
                "later tiers should need deeper comprehension");
        check(tier1.statPercent() < tier2.statPercent() && tier2.statPercent() < tier3.statPercent(),
                "later tiers should give more");
        check(tier3.fragments() >= 5 * tier1.fragments(),
                "the rarest tier should need at least five times the fragments of the easiest");

        // C: forging three tier-one abilities, one after another
        String[] firstThree = {"spirit_eye", "karma_severing", "three_heads_six_arms"};
        QiComponent c = divinityCharacter();
        StatsComponent s = new StatsComponent();
        DivineAbilityDef first = DivineRegistry.find(firstThree[0]);
        check(DivineLogic.forge(c, "banana").startsWith("Unknown divine ability"), "an unknown ability was accepted");
        giveDaoFor(c, first, 0);
        String none = DivineLogic.forge(c, first.id());
        check(none.contains("fragments 0/" + first.fragments()),
                "forging without fragments should say how many are missing: " + none);
        DivineLogic.grantFragments(c, first.id(), first.fragments() - 1);
        check(DivineLogic.forge(c, first.id()).contains("fragments " + (first.fragments() - 1) + "/" + first.fragments()),
                "one fragment short should still refuse");
        check(c.getFragments(first.id()) == first.fragments() - 1, "a refused forge must not consume fragments");
        DivineLogic.grantFragments(c, first.id(), 1);
        double powerBefore = PowerRating.combatPower(s, c);
        String forged = DivineLogic.forge(c, first.id());
        check(forged.startsWith("You forge"), "the full fragment count should forge " + first.name() + ": " + forged);
        check(forged.contains(first.description()), "the forge message should include the description");
        check(c.hasDivine(first.id()) && c.getFragments(first.id()) == 0,
                "the fragments should be spent and the ability held");
        double expectedAdvantage = 1.0 + first.statPercent();
        check(Math.abs(PowerRating.statAdvantage(s, c) - expectedAdvantage) < 1e-6,
                first.name() + " should give x" + expectedAdvantage + ", got " + PowerRating.statAdvantage(s, c));
        check(PowerRating.combatPower(s, c) > powerBefore, "forging should raise combat power");
        row("forged " + first.name(), c, s);
        check(DivineLogic.forge(c, first.id()).contains("already"), "forging twice should be refused");
        for (int i = 1; i < firstThree.length; i++) {
            DivineAbilityDef next = DivineRegistry.find(firstThree[i]);
            giveDaoFor(c, next, 0);
            DivineLogic.grantFragments(c, next.id(), next.fragments());
            check(DivineLogic.forge(c, next.id()).startsWith("You forge"), next.name() + " should forge");
            expectedAdvantage += next.statPercent();
            row("forged " + next.name(), c, s);
        }
        check(Math.abs(PowerRating.statAdvantage(s, c) - expectedAdvantage) < 1e-6,
                "three abilities should add up to x" + expectedAdvantage + ", got " + PowerRating.statAdvantage(s, c));
        check(CultivationLogic.status(c).contains(first.name()), "status should list held abilities");
        check(DivineLogic.listText(c).contains("OWNED"), "the ability list should mark held abilities");

        // D: the realm gate, the Dao gate, and abilities for realms that do not exist yet
        QiComponent early = characterIn("nascent_soul");
        giveDaoFor(early, first, 0);
        DivineLogic.grantFragments(early, first.id(), first.fragments());
        check(DivineLogic.forge(early, first.id()).contains("realm"),
                "Nascent Soul should not be able to forge a tier-one ability");
        check(early.getFragments(first.id()) == first.fragments() && !early.hasDivine(first.id()),
                "a refused forge changed something");

        QiComponent shallow = divinityCharacter();
        CultivationLogic.comprehend(shallow, first.dao(), 50);                 // only 0.50%
        DivineLogic.grantFragments(shallow, first.id(), first.fragments());
        check(DivineLogic.forge(shallow, first.id()).contains("needs Dao of " + DaoRegistry.find(first.dao()).name()),
                "0.50% should not be enough for " + first.name());

        QiComponent tooEarly = divinityCharacter();
        giveDaoFor(tooEarly, tier2, 0);
        DivineLogic.grantFragments(tooEarly, tier2.id(), tier2.fragments());
        check(DivineLogic.forge(tooEarly, tier2.id()).contains("realm"),
                "Divinity Transformation should not be able to forge a Void Refinement ability");

        QiComponent voidChar = characterIn("void_refinement");
        DivineLogic.grantFragments(voidChar, tier2.id(), tier2.fragments());
        CultivationLogic.comprehend(voidChar, tier2.dao(), (int) (tier2.minComprehension() / 100L) - 1);
        check(DivineLogic.forge(voidChar, tier2.id()).contains("needs Dao of " + DaoRegistry.find(tier2.dao()).name()),
                "one hundredth of a percent short should still refuse");
        CultivationLogic.comprehend(voidChar, tier2.dao(), 1);
        check(DivineLogic.forge(voidChar, tier2.id()).startsWith("You forge"),
                "a Void Refinement character with enough should forge " + tier2.name());

        if (RealmLadder.find(tier3.minRealm()) == null) {
            QiComponent notYet = characterIn("void_refinement");
            giveDaoFor(notYet, tier3, 0);
            DivineLogic.grantFragments(notYet, tier3.id(), tier3.fragments());
            check(DivineLogic.forge(notYet, tier3.id()).contains("not in the ladder"),
                    "an ability for a realm that does not exist yet should stay locked");
        }

        // E: the list only shows what your realm can reach
        String seen = DivineLogic.listText(divinityCharacter());
        check(seen.contains(tier1.id()) && !seen.contains(tier2.id()) && !seen.contains(tier3.id()),
                "a Divinity character should only see tier one: " + seen);
        check(seen.contains("23 more unlock in later realms"), "23 abilities should be hidden: " + seen);
        String seenVoid = DivineLogic.listText(characterIn("void_refinement"));
        check(seenVoid.contains(tier1.id()) && seenVoid.contains(tier2.id()) && !seenVoid.contains(tier3.id()),
                "a Void Refinement character should see tiers one and two: " + seenVoid);
        check(seenVoid.contains("8 more unlock in later realms"), "8 abilities should be hidden: " + seenVoid);

        // F: copies keep abilities and fragments, and do not share them
        QiComponent original = divinityCharacter();
        DivineLogic.grantFragments(original, first.id(), 30);
        original.addDivine(tier1.id());
        QiComponent copy = (QiComponent) original.clone();
        check(copy.getFragments(first.id()) == 30 && copy.hasDivine(tier1.id()), "clone lost divine data");
        DivineLogic.grantFragments(original, first.id(), 5);
        check(copy.getFragments(first.id()) == 30, "the clone shares fragment counts with the original");

        // G: bad data fails safe
        DivineRegistry.load(new DivineConfig(new DivineAbilityEntry[]{
                new DivineAbilityEntry("ghost_blade", "Ghost Blade", "", 0.0f, 10, 0.2f, "no_such_realm"),
                new DivineAbilityEntry(" Soul Eater! ", "Soul Eater", "", 0.0f, 0, 0.0f, "")}));
        try {
            check(DivineRegistry.find("soul_eater_") != null, "ids should be cleaned: " + DivineRegistry.idList());
            check(DivineRegistry.find("soul_eater_").fragments() == 1, "fragments should be at least 1");
            QiComponent broken = divinityCharacter();
            DivineLogic.grantFragments(broken, "ghost_blade", 10);
            check(DivineLogic.forge(broken, "ghost_blade").contains("not in the ladder"),
                    "an unknown realm should lock the ability, not unlock it");
            DivineRegistry.load(new DivineConfig(new DivineAbilityEntry[0]));
            check(DivineRegistry.find("spirit_eye") != null, "an empty list should fall back to the defaults");
        } finally {
            DivineRegistry.load(new DivineConfig());   // never leave test data behind
        }
    }
}