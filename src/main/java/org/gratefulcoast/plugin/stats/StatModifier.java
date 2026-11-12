package org.gratefulcoast.plugin.stats;

/**
 * One contribution to one stat, tagged with where it came from.
 * baseline = true means "expected for your realm position", so it does NOT count as overreach.
 */
public record StatModifier(String source, Stat stat, double flat, double percent, boolean baseline) {
}