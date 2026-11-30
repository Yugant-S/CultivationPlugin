package org.gratefulcoast.plugin.realm;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class EntryOptionEntry {

    public static final BuilderCodec<EntryOptionEntry> CODEC =
            BuilderCodec.builder(EntryOptionEntry.class, EntryOptionEntry::new)
                    .append(new KeyedCodec<>("Id", Codec.STRING, false),
                            (e, v) -> e.id = v, e -> e.id).add()
                    .append(new KeyedCodec<>("Name", Codec.STRING, false),
                            (e, v) -> e.name = v, e -> e.name).add()
                    .append(new KeyedCodec<>("MinPreviousLevel", Codec.INTEGER, false),
                            (e, v) -> e.minPreviousLevel = v, e -> e.minPreviousLevel).add()
                    .append(new KeyedCodec<>("RequiresToken", Codec.STRING, false),
                            (e, v) -> e.requiresToken = v, e -> e.requiresToken).add()
                    .append(new KeyedCodec<>("StatPercent", Codec.FLOAT, false),
                            (e, v) -> e.statPercent = v, e -> e.statPercent).add()
                    .build();

    private String id = "option";
    private String name = "Option";
    private int minPreviousLevel = 1;
    private String requiresToken = "";
    private float statPercent = 0.0f;

    public EntryOptionEntry() {}

    public EntryOptionEntry(String id, String name, int minPreviousLevel,
                            String requiresToken, float statPercent) {
        this.id = id;
        this.name = name;
        this.minPreviousLevel = minPreviousLevel;
        this.requiresToken = requiresToken;
        this.statPercent = statPercent;
    }

    /** Turns file data into a safe option, fixing nonsense values. */
    public EntryOption toOption() {
        String safeId = clean(id, "option");
        String safeName = (name == null || name.isBlank()) ? safeId : name;
        String token = (requiresToken == null || requiresToken.isBlank()) ? "" : clean(requiresToken, "");
        return new EntryOption(safeId, safeName, Math.max(1, minPreviousLevel), token,
                Math.max(-0.9, statPercent));
    }

    /** Ids are saved inside strings, so they must not contain : ; , or spaces. */
    static String clean(String s, String fallback) {
        if (s == null || s.isBlank()) return fallback;
        return s.trim().replaceAll("[:;,\\s]", "_");
    }
}