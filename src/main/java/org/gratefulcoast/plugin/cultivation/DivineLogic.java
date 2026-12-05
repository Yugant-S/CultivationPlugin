package org.gratefulcoast.plugin.cultivation;

import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.dao.DaoDef;
import org.gratefulcoast.plugin.dao.DaoRegistry;
import org.gratefulcoast.plugin.dao.DaoStates;
import org.gratefulcoast.plugin.divine.DivineAbilityDef;
import org.gratefulcoast.plugin.divine.DivineRegistry;
import org.gratefulcoast.plugin.realm.RealmDef;
import org.gratefulcoast.plugin.realm.RealmLadder;

import java.util.ArrayList;
import java.util.List;

public final class DivineLogic {

    private DivineLogic() {}

    /** The player's realm must be at or past the required one. An unknown realm id locks the ability. */
    private static boolean realmOk(QiComponent c, DivineAbilityDef a) {
        if (a.minRealm().isEmpty()) return true;
        RealmDef required = RealmLadder.find(a.minRealm());
        if (required == null) return false;
        return RealmLadder.indexOf(RealmLadder.byId(c.getRealmId())) >= RealmLadder.indexOf(required);
    }

    private static String realmName(DivineAbilityDef a) {
        RealmDef r = RealmLadder.find(a.minRealm());
        return r == null ? a.minRealm() + " (not in the ladder)" : r.name();
    }

    /** What is still missing for this ability. Empty means it can be forged. */
    private static List<String> missing(QiComponent c, DivineAbilityDef a) {
        List<String> out = new ArrayList<>();
        if (!realmOk(c, a)) out.add("needs the " + realmName(a) + " realm");
        if (!a.dao().isEmpty() && a.minComprehension() > 0 && c.getDao(a.dao()) < a.minComprehension()) {
            DaoDef d = DaoRegistry.find(a.dao());
            String daoName = d == null ? a.dao() : "Dao of " + d.name();
            out.add("needs " + daoName + " at " + DaoStates.percent(a.minComprehension())
                    + " (you have " + DaoStates.percent(c.getDao(a.dao())) + ")");
        }
        long have = c.getFragments(a.id());
        if (have < a.fragments()) out.add("fragments " + have + "/" + a.fragments());
        return out;
    }

    public static String forge(QiComponent c, String input) {
        DivineAbilityDef a = DivineRegistry.find(input);
        if (a == null) return "Unknown divine ability. Use /cultivation divine to see the list.";
        if (c.hasDivine(a.id())) return "You already hold " + a.name() + ".";
        List<String> missing = missing(c, a);
        if (!missing.isEmpty()) {
            return "You cannot forge " + a.name() + " yet: " + String.join("; ", missing) + ".";
        }
        c.removeFragments(a.id(), a.fragments());
        c.addDivine(a.id());
        String bonus = a.statPercent() != 0 ? String.format(" (stats %+.0f%%)", a.statPercent() * 100) : "";
        String text = "You forge " + a.name() + " from the law you have comprehended!" + bonus;
        if (!a.description().isEmpty()) text += "\n" + a.description();
        return text;
    }

    public static String listText(QiComponent c) {
        StringBuilder sb = new StringBuilder("Divine abilities:");
        int owned = 0;
        int hidden = 0;
        for (DivineAbilityDef a : DivineRegistry.all()) {
            boolean has = c.hasDivine(a.id());
            if (!has && !realmOk(c, a)) {   // not reachable in your realm yet: only counted
                hidden++;
                continue;
            }
            sb.append("\n- ").append(a.id()).append(": ").append(a.name()).append(" - ");
            if (has) {
                owned++;
                sb.append("OWNED");
            } else {
                List<String> m = missing(c, a);
                sb.append(m.isEmpty() ? "READY to forge" : String.join("; ", m));
            }
            if (a.statPercent() != 0) {
                sb.append(String.format(" [stats %+.0f%%]", a.statPercent() * 100));
            }
        }
        if (hidden > 0) sb.append("\n").append(hidden).append(" more unlock in later realms.");
        sb.append("\nOwned: ").append(owned).append("/").append(DivineRegistry.all().size());
        return sb.toString();
    }

    /** TEST ONLY: stands in for farming. Real fragments will come from drops. */
    public static String grantFragments(QiComponent c, String input, int count) {
        DivineAbilityDef a = DivineRegistry.find(input);
        if (a == null) return "Unknown divine ability. Use /cultivation divine to see the list.";
        if (count <= 0 || count > 10_000) return "Amount must be between 1 and 10000.";
        c.addFragments(a.id(), count);
        return "Test fragments added: " + a.name() + " " + c.getFragments(a.id()) + "/" + a.fragments();
    }
}