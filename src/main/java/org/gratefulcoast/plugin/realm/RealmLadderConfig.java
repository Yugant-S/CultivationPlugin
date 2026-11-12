package org.gratefulcoast.plugin.realm;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

public class RealmLadderConfig {

    public static final BuilderCodec<RealmLadderConfig> CODEC =
            BuilderCodec.builder(RealmLadderConfig.class, RealmLadderConfig::new)
                    .append(new KeyedCodec<>("StepGrowth", Codec.FLOAT, false),
                            (c, v) -> c.stepGrowth = v, c -> c.stepGrowth).add()
                    .append(new KeyedCodec<>("GroupMultiplier", Codec.FLOAT, false),
                            (c, v) -> c.groupMultiplier = v, c -> c.groupMultiplier).add()
                    .append(new KeyedCodec<>("Realms",
                                    ArrayCodec.ofBuilderCodec(RealmEntry.CODEC, RealmEntry[]::new), false),
                            (c, v) -> c.realms = v, c -> c.realms).add()
                    .build();

    private float stepGrowth = 1.15f;
    private float groupMultiplier = 3.0f;
    private RealmEntry[] realms = defaultRealms();

    public float getStepGrowth() { return stepGrowth; }
    public float getGroupMultiplier() { return groupMultiplier; }
    public RealmEntry[] getRealms() { return realms; }

    /** Used the first time, to write the starting file. */
    private static RealmEntry[] defaultRealms() {
        return new RealmEntry[]{
                new RealmEntry("houtian",     "Houtian (Acquired)", 9,  9, 0,    true),
                new RealmEntry("xiantian",    "Xiantian (Innate)",  9,  9, 200,  false),
                new RealmEntry("qi_refining", "Qi Refining",        13, 9, 2000, false)
        };
    }
}