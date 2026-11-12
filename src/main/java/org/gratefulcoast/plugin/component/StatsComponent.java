package org.gratefulcoast.plugin.component;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.gratefulcoast.plugin.stats.Stat;

public class StatsComponent implements Component<EntityStore> {

    public static final BuilderCodec<StatsComponent> CODEC =
            BuilderCodec.builder(StatsComponent.class, StatsComponent::new)
                    .append(new KeyedCodec<>("Vitality", Codec.INTEGER),
                            (c, v) -> c.vitality = v, c -> c.vitality).add()
                    .append(new KeyedCodec<>("Might", Codec.INTEGER),
                            (c, v) -> c.might = v, c -> c.might).add()
                    .append(new KeyedCodec<>("Resilience", Codec.INTEGER),
                            (c, v) -> c.resilience = v, c -> c.resilience).add()
                    .append(new KeyedCodec<>("Swiftness", Codec.INTEGER),
                            (c, v) -> c.swiftness = v, c -> c.swiftness).add()
                    .append(new KeyedCodec<>("Spirit", Codec.INTEGER),
                            (c, v) -> c.spirit = v, c -> c.spirit).add()
                    .append(new KeyedCodec<>("Insight", Codec.INTEGER),
                            (c, v) -> c.insight = v, c -> c.insight).add()
                    .append(new KeyedCodec<>("Unspent", Codec.INTEGER, false),
                            (c, v) -> c.unspent = v, c -> c.unspent).add()
                    .build();

    private static ComponentType<EntityStore, StatsComponent> type;

    private int vitality, might, resilience, swiftness, spirit, insight;
    private int unspent = 0;

    public static ComponentType<EntityStore, StatsComponent> getComponentType() { return type; }
    public static void setComponentType(ComponentType<EntityStore, StatsComponent> t) { type = t; }

    public int getUnspent() { return unspent; }
    public void addUnspent(int amount) { unspent += amount; }

    public int getAllocated(Stat stat) {
        return switch (stat) {
            case VITALITY -> vitality;
            case MIGHT -> might;
            case RESILIENCE -> resilience;
            case SWIFTNESS -> swiftness;
            case SPIRIT -> spirit;
            case INSIGHT -> insight;
        };
    }

    public void addAllocated(Stat stat, int amount) {
        switch (stat) {
            case VITALITY -> vitality += amount;
            case MIGHT -> might += amount;
            case RESILIENCE -> resilience += amount;
            case SWIFTNESS -> swiftness += amount;
            case SPIRIT -> spirit += amount;
            case INSIGHT -> insight += amount;
        }
    }

    @Override
    public Component<EntityStore> clone() {
        StatsComponent copy = new StatsComponent();
        copy.vitality = vitality;
        copy.might = might;
        copy.resilience = resilience;
        copy.swiftness = swiftness;
        copy.spirit = spirit;
        copy.insight = insight;
        copy.unspent = unspent;
        return copy;
    }
}