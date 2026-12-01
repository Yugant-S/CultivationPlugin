package org.gratefulcoast.plugin.realm;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class LevelTierEntry {

    public static final BuilderCodec<LevelTierEntry> CODEC =
            BuilderCodec.builder(LevelTierEntry.class, LevelTierEntry::new)
                    .append(new KeyedCodec<>("Id", Codec.STRING, false),
                            (e, v) -> e.id = v, e -> e.id).add()
                    .append(new KeyedCodec<>("Name", Codec.STRING, false),
                            (e, v) -> e.name = v, e -> e.name).add()
                    .append(new KeyedCodec<>("MinLevel", Codec.INTEGER, false),
                            (e, v) -> e.minLevel = v, e -> e.minLevel).add()
                    .append(new KeyedCodec<>("StatPercent", Codec.FLOAT, false),
                            (e, v) -> e.statPercent = v, e -> e.statPercent).add()
                    .build();

    private String id = "tier";
    private String name = "Tier";
    private int minLevel = 1;
    private float statPercent = 0.0f;

    public LevelTierEntry() {}

    public LevelTierEntry(String id, String name, int minLevel, float statPercent) {
        this.id = id;
        this.name = name;
        this.minLevel = minLevel;
        this.statPercent = statPercent;
    }

    public LevelTier toTier() {
        String safeId = EntryOptionEntry.clean(id, "tier");
        String safeName = (name == null || name.isBlank()) ? safeId : name;
        return new LevelTier(safeId, safeName, Math.max(1, minLevel), Math.max(-0.9, statPercent));
    }
}