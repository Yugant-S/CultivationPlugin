package org.gratefulcoast.plugin.realm;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class RealmEntry {

    public static final BuilderCodec<RealmEntry> CODEC =
            BuilderCodec.builder(RealmEntry.class, RealmEntry::new)
                    .append(new KeyedCodec<>("Id", Codec.STRING, false),
                            (e, v) -> e.id = v, e -> e.id).add()
                    .append(new KeyedCodec<>("Name", Codec.STRING, false),
                            (e, v) -> e.name = v, e -> e.name).add()
                    .append(new KeyedCodec<>("HardCap", Codec.INTEGER, false),
                            (e, v) -> e.hardCap = v, e -> e.hardCap).add()
                    .append(new KeyedCodec<>("BreakthroughLevel", Codec.INTEGER, false),
                            (e, v) -> e.breakthroughLevel = v, e -> e.breakthroughLevel).add()
                    .append(new KeyedCodec<>("BaseCost", Codec.LONG, false),
                            (e, v) -> e.baseCost = v, e -> e.baseCost).add()
                    .append(new KeyedCodec<>("MeridianBased", Codec.BOOLEAN, false),
                            (e, v) -> e.meridianBased = v, e -> e.meridianBased).add()
                    .build();

    private String id = "unnamed";
    private String name = "Unnamed Realm";
    private int hardCap = 9;
    private int breakthroughLevel = 9;
    private long baseCost = 1000;
    private boolean meridianBased = false;

    public RealmEntry() {}

    public RealmEntry(String id, String name, int hardCap, int breakthroughLevel,
                      long baseCost, boolean meridianBased) {
        this.id = id;
        this.name = name;
        this.hardCap = hardCap;
        this.breakthroughLevel = breakthroughLevel;
        this.baseCost = baseCost;
        this.meridianBased = meridianBased;
    }

    /** Turns file data into a safe, immutable realm, fixing nonsense values. */
    public RealmDef toDef() {
        int cap = Math.max(1, hardCap);
        int bt = Math.max(1, Math.min(breakthroughLevel, cap));
        String safeId = (id == null || id.isBlank()) ? "unnamed" : id;
        String safeName = (name == null || name.isBlank()) ? safeId : name;
        return new RealmDef(safeId, safeName, cap, bt, Math.max(0L, baseCost), meridianBased);
    }
}