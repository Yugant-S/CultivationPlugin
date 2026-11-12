package org.gratefulcoast.plugin.realm;

/** One realm's rules. Later this will be loaded from JSON instead of written in code. */
public record RealmDef(String id, String name, int hardCap, int breakthroughLevel,
                       long baseCost, boolean meridianBased) {
}