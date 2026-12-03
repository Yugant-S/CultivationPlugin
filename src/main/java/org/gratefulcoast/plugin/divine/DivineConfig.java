package org.gratefulcoast.plugin.divine;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

public class DivineConfig {

    public static final BuilderCodec<DivineConfig> CODEC =
            BuilderCodec.builder(DivineConfig.class, DivineConfig::new)
                    .append(new KeyedCodec<>("Abilities",
                                    ArrayCodec.ofBuilderCodec(DivineAbilityEntry.CODEC, DivineAbilityEntry[]::new), false),
                            (c, v) -> c.abilities = v, c -> c.abilities).add()
                    .build();

    private DivineAbilityEntry[] abilities = defaults();

    public DivineConfig() {}

    public DivineConfig(DivineAbilityEntry[] abilities) {
        this.abilities = abilities;
    }

    public DivineAbilityEntry[] getAbilities() { return abilities; }

    /** Placeholder content: replace with your own. */
    private static DivineAbilityEntry[] defaults() {
        String realm = "divinity_transformation";
        return new DivineAbilityEntry[]{
                new DivineAbilityEntry("divine_flame",   "Divine Flame",   "fire",      1.0f, 50,  0.10f, realm),
                new DivineAbilityEntry("divine_frost",   "Divine Frost",   "frost",     1.0f, 50,  0.10f, realm),
                new DivineAbilityEntry("divine_thunder", "Divine Thunder", "lightning", 1.0f, 100, 0.15f, realm),
                new DivineAbilityEntry("divine_sword",   "Divine Sword",   "sword",     1.0f, 100, 0.15f, realm),
                new DivineAbilityEntry("divine_space",   "Divine Space",   "space",     2.0f, 250, 0.30f, realm),
                new DivineAbilityEntry("divine_time",    "Divine Time",    "time",      5.0f, 500, 0.50f, realm)
        };
    }
}