package org.gratefulcoast.plugin;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import org.gratefulcoast.plugin.command.CultivationCommand;
import org.gratefulcoast.plugin.component.QiComponent;
import com.hypixel.hytale.server.core.util.Config;
import org.gratefulcoast.plugin.component.StatsComponent;
import org.gratefulcoast.plugin.realm.RealmLadder;
import org.gratefulcoast.plugin.realm.RealmLadderConfig;
import javax.annotation.Nonnull;

/**
 * This class serves as the entrypoint for plugin. setup method to register into game registries or add
 * event listeners.
 */
public class ExamplePlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private final Config<RealmLadderConfig> ladderConfig;

    public ExamplePlugin(@Nonnull JavaPluginInit init) {
        super(init);
        this.ladderConfig = this.withConfig("RealmLadder", RealmLadderConfig.CODEC);
        LOGGER.atInfo().log("Hello from " + this.getName() + " version "
                + this.getManifest().getVersion().toString());
    }

    @Override
    protected void setup() {
        this.ladderConfig.save();                      // writes the file with defaults if it isn't there yet
        RealmLadder.load(this.ladderConfig.get());     // use whatever the file says

        LOGGER.atInfo().log("Setting up plugin " + this.getName());

        QiComponent.setComponentType(
                this.getEntityStoreRegistry().registerComponent(
                        QiComponent.class, "GratefulCoastQi", QiComponent.CODEC));
        StatsComponent.setComponentType(
                this.getEntityStoreRegistry().registerComponent(
                        StatsComponent.class, "GratefulCoastStats", StatsComponent.CODEC));

        this.getCommandRegistry().registerCommand(new CultivationCommand());
        this.getCommandRegistry().registerCommand(new ExampleCommand(
                this.getName(), this.getManifest().getVersion().toString()));
    }
}