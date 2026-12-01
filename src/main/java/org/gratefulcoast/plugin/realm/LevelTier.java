package org.gratefulcoast.plugin.realm;

/** A grade a realm earns from how far you push it, such as a Golden Core's revolutions. */
public record LevelTier(String id, String name, int minLevel, double statPercent) {
}