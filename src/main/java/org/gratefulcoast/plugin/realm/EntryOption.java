package org.gratefulcoast.plugin.realm;

/** One way of entering a realm, such as a Foundation grade. */
public record EntryOption(String id, String name, int minPreviousLevel,
                          String requiresToken, double statPercent) {
}