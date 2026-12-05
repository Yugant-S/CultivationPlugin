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
                new RealmEntry("qi_refining", "Qi Refining",        13, 9, 800,  false),
                new RealmEntry("foundation",  "Foundation Establishment", 9, 9, 3200, false,
                        new EntryOptionEntry[]{
                                new EntryOptionEntry("human",    "Human Foundation",    9,  "",                     0.0f),
                                new EntryOptionEntry("earthly",  "Earthly Foundation",  11, "foundation_pill_high", 0.5f),
                                new EntryOptionEntry("heavenly", "Heavenly Foundation", 13, "heavenly_treasure",    1.5f)
                        }).withSense(100),
                new RealmEntry("golden_core", "Golden Core", 18, 9, 12800, false)
                        .withSense(400)
                        .withExtraLevelName("Revolution")
                        .withTiers(new LevelTierEntry[]{
                        new LevelTierEntry("low_core",       "Low-Grade Core",  10, 0.2f),
                        new LevelTierEntry("mid_core",       "Mid-Grade Core",  13, 0.5f),
                        new LevelTierEntry("high_core",      "High-Grade Core", 16, 1.0f),
                        new LevelTierEntry("legendary_core", "Legendary Core",  18, 2.0f)
                }),
                new RealmEntry("nascent_soul", "Nascent Soul", 9, 9, 51200, false)
                        .withSense(1600)
                        .withEntryComprehension(0.1f),
                new RealmEntry("divinity_transformation", "Divinity Transformation", 9, 9, 204800, false)
                        .withSense(6400)
                        .withEntryComprehension(1.0f),
                new RealmEntry("void_refinement", "Void Refinement", 9, 9, 819200, false)
                        .withSense(25600)
                        .withEntryComprehension(10.0f)
        };
    }
}