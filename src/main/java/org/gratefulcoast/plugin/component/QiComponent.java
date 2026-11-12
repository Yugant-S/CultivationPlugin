package org.gratefulcoast.plugin.component;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class QiComponent implements Component<EntityStore> {

    public static final BuilderCodec<QiComponent> CODEC =
            BuilderCodec.builder(QiComponent.class, QiComponent::new)
                    .append(new KeyedCodec<>("RealmId", Codec.STRING),
                            (c, v) -> c.realmId = v, c -> c.realmId).add()
                    .append(new KeyedCodec<>("Level", Codec.INTEGER),
                            (c, v) -> c.level = v, c -> c.level).add()
                    .append(new KeyedCodec<>("QiPool", Codec.LONG),
                            (c, v) -> c.qi = v, c -> c.qi).add()
                    .append(new KeyedCodec<>("Meridians", Codec.INTEGER),
                            (c, v) -> c.meridians = v, c -> c.meridians).add()
                    .build();

    private static ComponentType<EntityStore, QiComponent> type;

    private String realmId = "";      // index into RealmLadder
    private int level = 1;
    private long qi = 0;        // long, so the huge upper-realm numbers fit
    private int meridians = 0;

    public static ComponentType<EntityStore, QiComponent> getComponentType() { return type; }
    public static void setComponentType(ComponentType<EntityStore, QiComponent> t) { type = t; }

    public String getRealmId() { return realmId; }
    public void setRealmId(String realmId) { this.realmId = realmId; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public long getQi() { return qi; }
    public void setQi(long qi) { this.qi = qi; }
    public int getMeridians() { return meridians; }
    public void setMeridians(int meridians) { this.meridians = meridians; }

    @Override
    public Component<EntityStore> clone() {
        QiComponent copy = new QiComponent();
        copy.realmId = this.realmId;
        copy.level = this.level;
        copy.qi = this.qi;
        copy.meridians = this.meridians;
        return copy;
    }
}