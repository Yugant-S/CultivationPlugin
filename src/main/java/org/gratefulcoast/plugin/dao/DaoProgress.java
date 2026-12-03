package org.gratefulcoast.plugin.dao;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class DaoProgress {

    public static final BuilderCodec<DaoProgress> CODEC =
            BuilderCodec.builder(DaoProgress.class, DaoProgress::new)
                    .append(new KeyedCodec<>("Id", Codec.STRING, false),
                            (p, v) -> p.id = v, p -> p.id).add()
                    .append(new KeyedCodec<>("Units", Codec.LONG, false),
                            (p, v) -> p.units = v, p -> p.units).add()
                    .build();

    private String id = "";
    private long units = 0L;

    public DaoProgress() {}

    public DaoProgress(String id, long units) {
        this.id = id;
        this.units = units;
    }

    public String getId() { return id; }
    public long getUnits() { return units; }
    public void setUnits(long units) { this.units = units; }
}