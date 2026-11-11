package org.gratefulcoast.plugin;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class QiComponent implements Component<EntityStore> {

    // The codec tells Hytale how to save and load this data.
    public static final BuilderCodec<QiComponent> CODEC =
            BuilderCodec.builder(QiComponent.class, QiComponent::new)
                    .append(new KeyedCodec<>("Qi", Codec.INTEGER),
                            (comp, value) -> comp.qi = value,   // how to load it
                            comp -> comp.qi)                    // how to save it
                    .add()
                    .build();

    private static ComponentType<EntityStore, QiComponent> type;

    private int qi = 0;

    public static ComponentType<EntityStore, QiComponent> getComponentType() {
        return type;
    }

    public static void setComponentType(ComponentType<EntityStore, QiComponent> t) {
        type = t;
    }

    public int getQi() {
        return qi;
    }

    public void addQi(int amount) {
        qi += amount;
    }

    // Hytale needs to be able to copy a component.
    @Override
    public Component<EntityStore> clone() {
        QiComponent copy = new QiComponent();
        copy.qi = this.qi;
        return copy;
    }
}