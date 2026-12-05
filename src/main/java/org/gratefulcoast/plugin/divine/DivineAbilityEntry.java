package org.gratefulcoast.plugin.divine;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

import java.util.Locale;

public class DivineAbilityEntry {

    public static final BuilderCodec<DivineAbilityEntry> CODEC =
            BuilderCodec.builder(DivineAbilityEntry.class, DivineAbilityEntry::new)
                    .append(new KeyedCodec<>("Id", Codec.STRING, false),
                            (e, v) -> e.id = v, e -> e.id).add()
                    .append(new KeyedCodec<>("Name", Codec.STRING, false),
                            (e, v) -> e.name = v, e -> e.name).add()
                    .append(new KeyedCodec<>("Dao", Codec.STRING, false),
                            (e, v) -> e.dao = v, e -> e.dao).add()
                    .append(new KeyedCodec<>("MinComprehension", Codec.FLOAT, false),
                            (e, v) -> e.minComprehension = v, e -> e.minComprehension).add()
                    .append(new KeyedCodec<>("Fragments", Codec.INTEGER, false),
                            (e, v) -> e.fragments = v, e -> e.fragments).add()
                    .append(new KeyedCodec<>("StatPercent", Codec.FLOAT, false),
                            (e, v) -> e.statPercent = v, e -> e.statPercent).add()
                    .append(new KeyedCodec<>("MinRealm", Codec.STRING, false),
                            (e, v) -> e.minRealm = v, e -> e.minRealm).add()
                    .append(new KeyedCodec<>("Description", Codec.STRING, false),
                            (e, v) -> e.description = v, e -> e.description).add()
                    .build();

    private String id = "ability";
    private String name = "Ability";
    private String dao = "";                      // Dao id, or empty for none
    private float minComprehension = 1.0f;        // percent of that Dao
    private int fragments = 50;
    private float statPercent = 0.0f;
    private String minRealm = "divinity_transformation";   // realm id, or empty for none
    private String description = "";

    public DivineAbilityEntry() {}

    public DivineAbilityEntry(String id, String name, String dao, float minComprehension,
                              int fragments, float statPercent, String minRealm) {
        this(id, name, dao, minComprehension, fragments, statPercent, minRealm, "");
    }

    public DivineAbilityEntry(String id, String name, String dao, float minComprehension,
                              int fragments, float statPercent, String minRealm, String description) {
        this.id = id;
        this.name = name;
        this.dao = dao;
        this.minComprehension = minComprehension;
        this.fragments = fragments;
        this.statPercent = statPercent;
        this.minRealm = minRealm;
        this.description = description;
    }

    public DivineAbilityDef toDef() {
        String safeId = clean(id, "ability");
        String safeName = (name == null || name.isBlank()) ? safeId : name;
        String safeDao = (dao == null || dao.isBlank()) ? "" : clean(dao, "");
        String safeRealm = (minRealm == null || minRealm.isBlank()) ? "" : minRealm.trim();
        return new DivineAbilityDef(safeId, safeName, safeDao,
                Math.max(0L, Math.round(minComprehension * 10_000.0)),
                Math.max(1, fragments), Math.max(-0.9, statPercent), safeRealm,
                description == null ? "" : description.trim());
    }

    private static String clean(String s, String fallback) {
        if (s == null || s.isBlank()) return fallback;
        return s.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
    }
}