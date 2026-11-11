package org.gratefulcoast.plugin;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

public class QiCommand extends AbstractPlayerCommand {

    public QiCommand() {
        super("qi", "Gather a little qi and show your total.");
    }

    @Override
    protected void execute(@Nonnull CommandContext context,
                           @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref,
                           @Nonnull PlayerRef playerRef,
                           @Nonnull World world) {

        QiComponent qi = store.getComponent(ref, QiComponent.getComponentType());

        if (qi == null) {
            qi = new QiComponent();
            store.addComponent(ref, QiComponent.getComponentType(), qi); // <-- verify this line
        }

        qi.addQi(10);
        playerRef.sendMessage(Message.raw("Your qi: " + qi.getQi()));
    }
}