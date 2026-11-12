package org.gratefulcoast.plugin.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.cultivation.CultivationLogic;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;

public class CultivationCommand extends AbstractCommand {

    public CultivationCommand() {
        super("cultivation", "Cultivation commands.");
        this.addAliases(new String[]{"cult"});
        this.addSubCommand(new Status());
        this.addSubCommand(new Meditate());
        this.addSubCommand(new Deepen());
        this.addSubCommand(new Breakthrough());
        this.setPermissionGroups(new String[]{"hytale:None"});
    }

    @Nonnull
    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
        context.sendMessage(Message.raw("Try: /cultivation status | meditate | deepen | breakthrough"));
        return CompletableFuture.completedFuture(null);
    }

    /** Shared setup for every player subcommand. */
    private abstract static class PlayerSub extends AbstractPlayerCommand {
        PlayerSub(String name, String description, String alias) {
            super(name, description);
            this.addAliases(new String[]{alias});
            this.setPermissionGroups(new String[]{"hytale:None"});
        }

        protected abstract String run(QiComponent c);

        @Override
        protected void execute(@Nonnull CommandContext context,
                               @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref,
                               @Nonnull PlayerRef playerRef,
                               @Nonnull World world) {
            QiComponent c = CultivationLogic.getOrCreate(store, ref);
            playerRef.sendMessage(Message.raw(run(c)));
        }
    }

    private static final class Status extends PlayerSub {
        Status() { super("status", "Show your cultivation.", "st"); }
        @Override protected String run(QiComponent c) { return CultivationLogic.status(c); }
    }

    private static final class Meditate extends PlayerSub {
        Meditate() { super("meditate", "Gather qi (test version).", "med"); }
        @Override protected String run(QiComponent c) {
            CultivationLogic.addProgress(c, CultivationLogic.testGain(c));
            return CultivationLogic.status(c);
        }
    }

    private static final class Deepen extends PlayerSub {
        Deepen() { super("deepen", "Push past the breakthrough level.", "dp"); }
        @Override protected String run(QiComponent c) { return CultivationLogic.deepen(c); }
    }

    private static final class Breakthrough extends PlayerSub {
        Breakthrough() { super("breakthrough", "Attempt a breakthrough.", "bt"); }
        @Override protected String run(QiComponent c) { return CultivationLogic.breakthrough(c); }
    }
}