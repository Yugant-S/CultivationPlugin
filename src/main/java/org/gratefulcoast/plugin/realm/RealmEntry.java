package org.gratefulcoast.plugin.realm;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

import java.util.ArrayList;
import java.util.List;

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
                    .append(new KeyedCodec<>("EntryOptions",
                                    ArrayCodec.ofBuilderCodec(EntryOptionEntry.CODEC, EntryOptionEntry[]::new), false),
                            (e, v) -> e.entryOptions = v, e -> e.entryOptions).add()
                    .append(new KeyedCodec<>("SenseBaseCost", Codec.LONG, false),
                            (e, v) -> e.senseBaseCost = v, e -> e.senseBaseCost).add()
                    .append(new KeyedCodec<>("Tiers",
                                    ArrayCodec.ofBuilderCodec(LevelTierEntry.CODEC, LevelTierEntry[]::new), false),
                            (e, v) -> e.tiers = v, e -> e.tiers).add()
                    .append(new KeyedCodec<>("ExtraLevelName", Codec.STRING, false),
                            (e, v) -> e.extraLevelName = v, e -> e.extraLevelName).add()
                    .append(new KeyedCodec<>("EntryComprehension", Codec.FLOAT, false),
                            (e, v) -> e.entryComprehension = v, e -> e.entryComprehension).add()
                    .build();

    private String id = "unnamed";
    private String name = "Unnamed Realm";
    private int hardCap = 9;
    private int breakthroughLevel = 9;
    private long baseCost = 1000;
    private boolean meridianBased = false;
    private EntryOptionEntry[] entryOptions = new EntryOptionEntry[0];
    private long senseBaseCost = 0;   // 0 means this realm does not use spiritual sense
    private LevelTierEntry[] tiers = new LevelTierEntry[0];
    private String extraLevelName = "";   // e.g. "Revolution": names the levels above the breakthrough level
    private float entryComprehension = 0.0f;   // percent of one Dao needed to enter this realm

    public RealmEntry() {}

    public RealmEntry(String id, String name, int hardCap, int breakthroughLevel,
                      long baseCost, boolean meridianBased) {
        this(id, name, hardCap, breakthroughLevel, baseCost, meridianBased, new EntryOptionEntry[0]);
    }

    public RealmEntry(String id, String name, int hardCap, int breakthroughLevel,
                      long baseCost, boolean meridianBased, EntryOptionEntry[] entryOptions) {
        this.id = id;
        this.name = name;
        this.hardCap = hardCap;
        this.breakthroughLevel = breakthroughLevel;
        this.baseCost = baseCost;
        this.meridianBased = meridianBased;
        this.entryOptions = entryOptions;
    }

    public RealmEntry withSense(long baseCost) {
        this.senseBaseCost = baseCost;
        return this;
    }

    public RealmEntry withTiers(LevelTierEntry[] tiers) {
        this.tiers = tiers;
        return this;
    }

    public RealmEntry withExtraLevelName(String name) {
        this.extraLevelName = name;
        return this;
    }

    public RealmEntry withEntryComprehension(float percent) {
        this.entryComprehension = percent;
        return this;
    }

    /** Turns file data into a safe, immutable realm, fixing nonsense values. */
    public RealmDef toDef() {
        int cap = Math.max(1, hardCap);
        int bt = Math.max(1, Math.min(breakthroughLevel, cap));
        String safeId = EntryOptionEntry.clean(id, "unnamed");
        String safeName = (name == null || name.isBlank()) ? safeId : name;

        List<EntryOption> options = new ArrayList<>();
        if (entryOptions != null) {
            for (EntryOptionEntry o : entryOptions) {
                if (o != null) options.add(o.toOption());
            }
        }

        List<LevelTier> tierList = new ArrayList<>();
        if (tiers != null) {
            for (LevelTierEntry t : tiers) {
                if (t != null) tierList.add(t.toTier());
            }
        }
        tierList.sort(java.util.Comparator.comparingInt(LevelTier::minLevel));

        return new RealmDef(safeId, safeName, cap, bt, Math.max(0L, baseCost), meridianBased,
                List.copyOf(options), Math.max(0L, senseBaseCost), List.copyOf(tierList),
                extraLevelName == null ? "" : extraLevelName,
                Math.max(0L, Math.round(entryComprehension * 10_000.0)));
    }
}