package org.gratefulcoast.plugin.dao;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

import java.util.Locale;

public class DaoEntry {

    public static final BuilderCodec<DaoEntry> CODEC =
            BuilderCodec.builder(DaoEntry.class, DaoEntry::new)
                    .append(new KeyedCodec<>("Id", Codec.STRING, false),
                            (e, v) -> e.id = v, e -> e.id).add()
                    .append(new KeyedCodec<>("Name", Codec.STRING, false),
                            (e, v) -> e.name = v, e -> e.name).add()
                    .build();

    private String id = "dao";
    private String name = "Dao";

    public DaoEntry() {}

    public DaoEntry(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public DaoDef toDef() {
        String safeId = clean(id);
        String safeName = (name == null || name.isBlank()) ? safeId : name;
        return new DaoDef(safeId, safeName);
    }

    /** Ids are lower case letters, digits and underscores only. */
    static String clean(String s) {
        if (s == null || s.isBlank()) return "dao";
        return s.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
    }
}