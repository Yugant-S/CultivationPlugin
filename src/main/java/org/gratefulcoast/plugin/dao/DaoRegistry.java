package org.gratefulcoast.plugin.dao;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.Map;


public final class DaoRegistry {

    private static volatile List<DaoDef> daos = List.of();

    static {
        load(new DaoConfig());   // defaults until the real file is loaded
    }

    private DaoRegistry() {}

    public static void load(DaoConfig config) {
        List<DaoDef> loaded = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        DaoEntry[] entries = config.getDaos();
        if (entries != null) {
            for (DaoEntry e : entries) {
                if (e == null) continue;
                DaoDef def = e.toDef();
                if (seen.add(def.id())) loaded.add(def);   // duplicate ids are ignored
            }
        }
        if (loaded.isEmpty()) {   // an empty or broken list falls back to the defaults
            for (DaoEntry e : new DaoConfig().getDaos()) loaded.add(e.toDef());
        }
        daos = List.copyOf(loaded);
    }

    public static List<DaoDef> all() { return daos; }

    /** Finds a Dao by id or display name, ignoring capitals. Returns null if unknown. */
    public static DaoDef find(String input) {
        if (input == null) return null;
        for (DaoDef d : daos) {
            if (d.id().equalsIgnoreCase(input) || d.name().equalsIgnoreCase(input)) return d;
        }
        return null;
    }

    public static String idList() {
        StringBuilder sb = new StringBuilder();
        for (DaoDef d : daos) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(d.id());
        }
        return sb.toString();
    }

    /** One line per group, listing the ids. */
    public static String listText() {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (DaoDef d : daos) {
            String group = d.group().isEmpty() ? "Other" : d.group();
            groups.computeIfAbsent(group, k -> new ArrayList<>()).add(d.id());
        }
        StringBuilder sb = new StringBuilder("Daos you can comprehend (use the id):");
        for (Map.Entry<String, List<String>> e : groups.entrySet()) {
            sb.append("\n").append(e.getKey()).append(": ").append(String.join(", ", e.getValue()));
        }
        return sb.toString();
    }
}