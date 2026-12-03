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
        return new DaoEntry[]{
                new DaoEntry("fire", "Fire"),
                new DaoEntry("water", "Water"),
                new DaoEntry("wood", "Wood"),
                new DaoEntry("metal", "Metal"),
                new DaoEntry("earth", "Earth")
        };
    }
}