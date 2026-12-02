package org.gratefulcoast.plugin.realm;

import java.util.List;

public record RealmDef(String id, String name, int hardCap, int breakthroughLevel,
                       long baseCost, boolean meridianBased, List<EntryOption> entryOptions,
                       long senseBaseCost, List<LevelTier> tiers, String extraLevelName,
                       long entryComprehension) {
}