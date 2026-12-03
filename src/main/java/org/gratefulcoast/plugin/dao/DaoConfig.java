package org.gratefulcoast.plugin.dao;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

public class DaoConfig {

    public static final BuilderCodec<DaoConfig> CODEC =
            BuilderCodec.builder(DaoConfig.class, DaoConfig::new)
                    .append(new KeyedCodec<>("Daos",
                                    ArrayCodec.ofBuilderCodec(DaoEntry.CODEC, DaoEntry[]::new), false),
                            (c, v) -> c.daos = v, c -> c.daos).add()
                    .build();

    private DaoEntry[] daos = defaultDaos();

    public DaoConfig() {}

    public DaoConfig(DaoEntry[] daos) {
        this.daos = daos;
    }

    public DaoEntry[] getDaos() { return daos; }

    private static DaoEntry[] defaultDaos() {
        String el = "Elemental";
        String nc = "Natural & Cosmic";
        String cd = "Combat & Destruction";
        String ls = "Life, Soul & Existence";
        String pc = "Profound & Conceptual";
        return new DaoEntry[]{
                new DaoEntry("fire", "Flame", el), new DaoEntry("frost", "Frost", el),
                new DaoEntry("lightning", "Lightning", el), new DaoEntry("wind", "Wind", el),
                new DaoEntry("earth", "Earth", el), new DaoEntry("water", "Water", el),
                new DaoEntry("wood", "Wood", el), new DaoEntry("metal", "Metal", el),
                new DaoEntry("light", "Light", el), new DaoEntry("darkness", "Darkness", el),

                new DaoEntry("space", "Space", nc), new DaoEntry("time", "Time", nc),
                new DaoEntry("stars", "Stars", nc), new DaoEntry("heaven", "Heaven", nc),
                new DaoEntry("earthly_laws", "Earthly Laws", nc), new DaoEntry("chaos", "Chaos", nc),
                new DaoEntry("yin", "Yin", nc), new DaoEntry("yang", "Yang", nc),
                new DaoEntry("void", "Void", nc), new DaoEntry("creation", "Creation", nc),

                new DaoEntry("sword", "Sword", cd), new DaoEntry("saber", "Saber", cd),
                new DaoEntry("spear", "Spear", cd), new DaoEntry("fist", "Fist", cd),
                new DaoEntry("slaughter", "Slaughter", cd), new DaoEntry("destruction", "Destruction", cd),
                new DaoEntry("war", "War", cd), new DaoEntry("killing_intent", "Killing Intent", cd),
                new DaoEntry("devouring", "Devouring", cd), new DaoEntry("suppression", "Suppression", cd),

                new DaoEntry("life", "Life", ls), new DaoEntry("death", "Death", ls),
                new DaoEntry("reincarnation", "Reincarnation", ls), new DaoEntry("karma", "Karma", ls),
                new DaoEntry("fate", "Fate", ls), new DaoEntry("soul", "Soul", ls),
                new DaoEntry("blood", "Blood", ls), new DaoEntry("dreams", "Dreams", ls),
                new DaoEntry("illusion", "Illusion", ls), new DaoEntry("immortality", "Immortality", ls),

                new DaoEntry("destiny", "Destiny", pc), new DaoEntry("mirages", "Mirages", pc),
                new DaoEntry("order", "Order", pc), new DaoEntry("chaos_origin", "Chaos Origin", pc),
                new DaoEntry("balance", "Balance", pc), new DaoEntry("freedom", "Freedom", pc),
                new DaoEntry("severance", "Severance", pc), new DaoEntry("boundaries", "Boundaries", pc),
                new DaoEntry("truth", "Truth", pc), new DaoEntry("eternity", "Eternity", pc)
        };
    }
}