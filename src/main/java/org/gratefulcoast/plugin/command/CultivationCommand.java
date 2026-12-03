package org.gratefulcoast.plugin.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.cultivation.CultivationLogic;
import org.gratefulcoast.plugin.cultivation.DivineLogic;
import org.gratefulcoast.plugin.power.PowerRating;
import org.gratefulcoast.plugin.stats.Stat;
import org.gratefulcoast.plugin.stats.StatCalculator;
import org.gratefulcoast.plugin.util.Numbers;
import org.gratefulcoast.plugin.dao.DaoRegistry;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class CultivationCommand extends AbstractCommand {

    public CultivationCommand() {
        super("cultivation", "Cultivation commands.");
        this.addAliases(new String[]{"cult"});
        this.addSubCommand(new Status());
        this.addSubCommand(new Meditate());
        this.addSubCommand(new Deepen());
        this.addSubCommand(new Breakthrough());
        this.addSubCommand(new Stats());
        this.addSubCommand(new Breakdown());
        this.addSubCommand(new Allocate());
        this.addSubCommand(new GrantPoints());
        this.addSubCommand(new Power());
        this.addSubCommand(new Choose());
        this.addSubCommand(new Token());
        this.addSubCommand(new Comprehend());
        this.addSubCommand(new Daos());
        this.addSubCommand(new Divine());
        this.addSubCommand(new Forge());
        this.addSubCommand(new Fragment());
        this.setPermissionGroups(new String[]{"hytale:None"});
    }

    @Nonnull
    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
        context.sendMessage(Message.raw("Try: /cultivation status | meditate | deepen | breakthrough"
                + " | stats | breakdown | allocate <stat> <amount> | power"));
        return CompletableFuture.completedFuture(null);
    }

    private abstract static class PlayerSub extends AbstractPlayerCommand {
        PlayerSub(String name, String description, String alias) {
            super(name, description);
            this.addAliases(new String[]{alias});
            this.setPermissionGroups(new String[]{"hytale:None"});
        }

        protected abstract String run(CommandContext context, Store<EntityStore> store,
                                      Ref<EntityStore> ref, QiComponent c);

        @Override
        protected void execute(@Nonnull CommandContext context,
                               @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref,
                               @Nonnull PlayerRef playerRef,
                               @Nonnull World world) {
            QiComponent c = CultivationLogic.getOrCreate(store, ref);
            playerRef.sendMessage(Message.raw(run(context, store, ref, c)));
        }
    }

    private static final class Status extends PlayerSub {
        Status() { super("status", "Show your cultivation.", "st"); }
        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return CultivationLogic.status(c);
        }
    }

    private static final class Meditate extends PlayerSub {
        Meditate() { super("meditate", "Gather qi (test version).", "med"); }
        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            StatsComponent stats = CultivationLogic.getOrCreateStats(store, ref);
            int before = stats.getUnspent();
            CultivationLogic.testMeditate(c, stats);
            int gained = stats.getUnspent() - before;
            return CultivationLogic.status(c) + (gained > 0 ? "\n(+" + gained + " stat points)" : "");
        }
    }

    private static final class Deepen extends PlayerSub {
        Deepen() { super("deepen", "Push past the breakthrough level.", "dp"); }
        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return CultivationLogic.deepen(c, CultivationLogic.getOrCreateStats(store, ref));
        }
    }

    private static final class Breakthrough extends PlayerSub {
        Breakthrough() { super("breakthrough", "Attempt a breakthrough.", "bt"); }
        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return CultivationLogic.breakthrough(c, CultivationLogic.getOrCreateStats(store, ref));
        }
    }

    private static final class Stats extends PlayerSub {
        Stats() { super("stats", "Show your stats.", "sx"); }
        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            StatsComponent stats = CultivationLogic.getOrCreateStats(store, ref);
            Map<Stat, Double> values = StatCalculator.compute(stats, c);
            StringBuilder sb = new StringBuilder("Your stats:");
            for (Stat s : Stat.values()) {
                sb.append("\n").append(s.displayName()).append(": ")
                        .append(Numbers.compact(values.get(s)));
            }
            sb.append("\nUnspent points: ").append(stats.getUnspent());
            return sb.toString();
        }
    }

    private static final class Breakdown extends PlayerSub {
        Breakdown() { super("breakdown", "Show where your stats come from.", "bd"); }
        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return StatCalculator.describe(CultivationLogic.getOrCreateStats(store, ref), c);
        }
    }

    private static final class Allocate extends PlayerSub {
        private final RequiredArg<String> statArg =
                this.withRequiredArg("stat", "Which stat, e.g. might", ArgTypes.STRING);
        private final RequiredArg<Integer> amountArg =
                this.withRequiredArg("amount", "How many points to spend", ArgTypes.INTEGER);

        Allocate() { super("allocate", "Spend stat points.", "al"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            StatsComponent stats = CultivationLogic.getOrCreateStats(store, ref);
            String statName = this.statArg.get(ctx);
            int amount = this.amountArg.get(ctx);
            return CultivationLogic.allocate(stats, statName, amount);
        }
    }

    private static final class Choose extends PlayerSub {
        private final RequiredArg<String> optionArg = this.withRequiredArg(
                "option", "How to break through, e.g. human, earthly, heavenly", ArgTypes.STRING);

        Choose() { super("choose", "Choose how to attempt your next breakthrough.", "ch"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return CultivationLogic.choose(c, this.optionArg.get(ctx));
        }
    }

    /** TEST ONLY: remove before real players use the server. */
    private static final class Token extends PlayerSub {
        private final RequiredArg<String> idArg = this.withRequiredArg(
                "token", "Test requirement token to give yourself", ArgTypes.STRING);

        Token() { super("token", "Give yourself a test token.", "tk"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return CultivationLogic.grantToken(c, this.idArg.get(ctx));
        }
    }

    /** TEST ONLY: remove before real players use the server. */
    private static final class GrantPoints extends PlayerSub {
        private final RequiredArg<Integer> amountArg =
                this.withRequiredArg("amount", "Test points to give yourself", ArgTypes.INTEGER);

        GrantPoints() { super("grantpoints", "Give yourself test points.", "gp"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return CultivationLogic.grantPoints(
                    CultivationLogic.getOrCreateStats(store, ref), this.amountArg.get(ctx));
        }
    }

    private static final class Power extends PlayerSub {
        Power() { super("power", "Show your combat power.", "pw"); }
        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            StatsComponent stats = CultivationLogic.getOrCreateStats(store, ref);
            return "Power rating: " + PowerRating.rating(stats, c)
                    + "\nCombat power: " + Numbers.compact(PowerRating.combatPower(stats, c))
                    + "\nRealm progress: " + String.format("%.0f%%", PowerRating.fullness(c) * 100)
                    + "\nStat advantage: x" + String.format("%.2f", PowerRating.statAdvantage(stats, c))
                    + "\nOverreach: " + String.format("%+.2f", PowerRating.overreach(stats, c));
        }
    }

    /** TEST ONLY: remove before real players use the server. */
    private static final class Comprehend extends PlayerSub {
        private final RequiredArg<String> daoArg = this.withRequiredArg(
                "dao", "Dao id, e.g. fire", ArgTypes.STRING);
        private final RequiredArg<Integer> amountArg = this.withRequiredArg(
                "amount", "Hundredths of a percent, e.g. 10 means 0.10%", ArgTypes.INTEGER);

        Comprehend() { super("comprehend", "Gain Dao comprehension (test).", "comp"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return CultivationLogic.comprehend(c, this.daoArg.get(ctx), this.amountArg.get(ctx));
        }
    }

    private static final class Daos extends PlayerSub {
        Daos() { super("daos", "List the Daos you can comprehend.", "dl"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return DaoRegistry.listText();
        }
    }

    private static final class Divine extends PlayerSub {
        Divine() { super("divine", "List divine abilities and your progress.", "dv"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return DivineLogic.listText(c);
        }
    }

    private static final class Forge extends PlayerSub {
        private final RequiredArg<String> abilityArg = this.withRequiredArg(
                "ability", "Divine ability id, e.g. divine_flame", ArgTypes.STRING);

        Forge() { super("forge", "Forge a divine ability.", "fg"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return DivineLogic.forge(c, this.abilityArg.get(ctx));
        }
    }

    /** TEST ONLY: remove before real players use the server. */
    private static final class Fragment extends PlayerSub {
        private final RequiredArg<String> abilityArg = this.withRequiredArg(
                "ability", "Divine ability id, e.g. divine_flame", ArgTypes.STRING);
        private final RequiredArg<Integer> countArg = this.withRequiredArg(
                "count", "How many test fragments to give yourself", ArgTypes.INTEGER);

        Fragment() { super("fragment", "Give yourself test fragments.", "frag"); }

        @Override protected String run(CommandContext ctx, Store<EntityStore> store,
                                       Ref<EntityStore> ref, QiComponent c) {
            return DivineLogic.grantFragments(c, this.abilityArg.get(ctx), this.countArg.get(ctx));
        }
    }
}