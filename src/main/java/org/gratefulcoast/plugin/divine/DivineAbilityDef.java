package org.gratefulcoast.plugin.divine;

/** dao may be empty (no Dao needed); minRealm may be empty (no realm needed). */
public record DivineAbilityDef(String id, String name, String dao, long minComprehension,
                               int fragments, double statPercent, String minRealm,
                               String description) {
}