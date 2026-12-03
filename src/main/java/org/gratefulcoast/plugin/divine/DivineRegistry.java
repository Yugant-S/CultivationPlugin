package org.gratefulcoast.plugin.divine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class DivineRegistry {

    private static volatile List<DivineAbilityDef> abilities = List.of();

    static {
        load(new DivineConfig());   // defaults until the real file is loaded
    }

    private DivineRegistry() {}

    public static void load(DivineConfig config) {
        List<DivineAbilityDef> loaded = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        DivineAbilityEntry[] entries = config.getAbilities();
        if (entries != null) {
            for (DivineAbilityEntry e : entries) {
                if (e == null) continue;
                DivineAbilityDef def = e.toDef();
                if (seen.add(def.id())) loaded.add(def);   // duplicate ids are ignored
            }
        }
        if (loaded.isEmpty()) {   // an empty or broken list falls back to the defaults
            for (DivineAbilityEntry e : new DivineConfig().getAbilities()) loaded.add(e.toDef());
        }
        abilities = List.copyOf(loaded);
    }

    public static List<DivineAbilityDef> all() { return abilities; }

    /** Finds an ability by id or display name, ignoring capitals. Returns null if unknown. */
    public static DivineAbilityDef find(String input) {
        if (input == null) return null;
        for (DivineAbilityDef a : abilities) {
            if (a.id().equalsIgnoreCase(input) || a.name().equalsIgnoreCase(input)) return a;
        }
        return null;
    }

    public static String idList() {
        StringBuilder sb = new StringBuilder();
        for (DivineAbilityDef a : abilities) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(a.id());
        }
        return sb.toString();
    }
}