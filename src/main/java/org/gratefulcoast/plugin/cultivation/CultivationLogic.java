package org.gratefulcoast.plugin.cultivation;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.gratefulcoast.plugin.component.QiComponent;
import org.gratefulcoast.plugin.realm.RealmDef;
import org.gratefulcoast.plugin.realm.RealmLadder;

public final class CultivationLogic {

    public static final int MERIDIAN_MIN = 36;
    public static final int MERIDIAN_MAX = 108;
    public static final int MERIDIAN_COST = 100;
    public static final int MERIDIANS_PER_LEVEL = 12;

    private CultivationLogic() {}

    public static QiComponent getOrCreate(Store<EntityStore> store, Ref<EntityStore> ref) {
        QiComponent c = store.getComponent(ref, QiComponent.getComponentType());
        if (c == null) {
            c = new QiComponent();
            store.addComponent(ref, QiComponent.getComponentType(), c);
        }
        return c;
    }

    public static void addProgress(QiComponent c, long amount) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        c.setQi(c.getQi() + amount);

        if (realm.meridianBased()) {
            while (c.getQi() >= MERIDIAN_COST && c.getMeridians() < MERIDIAN_MAX) {
                c.setQi(c.getQi() - MERIDIAN_COST);
                c.setMeridians(c.getMeridians() + 1);
            }
            if (c.getMeridians() >= MERIDIAN_MAX) c.setQi(0);
            c.setLevel(Math.min(realm.hardCap(), c.getMeridians() / MERIDIANS_PER_LEVEL + 1));
            return;
        }

        while (c.getLevel() < realm.breakthroughLevel()
                && c.getQi() >= RealmLadder.costToAdvance(realm, c.getLevel())) {
            c.setQi(c.getQi() - RealmLadder.costToAdvance(realm, c.getLevel()));
            c.setLevel(c.getLevel() + 1);
        }
        long cap = RealmLadder.costToAdvance(realm, c.getLevel());
        if (c.getQi() > cap) c.setQi(cap);
    }

    public static long testGain(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        if (realm.meridianBased()) return 1000;
        return RealmLadder.costToAdvance(realm, c.getLevel());
    }

    public static String deepen(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        if (realm.meridianBased() || c.getLevel() < realm.breakthroughLevel()) {
            return "You can only deepen once your qi is full at the breakthrough level.";
        }
        if (c.getLevel() >= realm.hardCap()) {
            return "You have reached the limit of this realm.";
        }
        long need = RealmLadder.costToAdvance(realm, c.getLevel());
        if (c.getQi() < need) {
            return "Your qi is not full yet (" + fmt(c.getQi()) + " / " + fmt(need) + ").";
        }
        c.setQi(0);
        c.setLevel(c.getLevel() + 1);
        return "You deepen your cultivation to level " + c.getLevel() + ".";
    }

    public static String breakthrough(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());

        if (realm.meridianBased()) {
            if (c.getMeridians() < MERIDIAN_MIN) {
                return "You need at least " + MERIDIAN_MIN + " open meridians (you have "
                        + c.getMeridians() + ").";
            }
        } else {
            if (c.getLevel() < realm.breakthroughLevel()) {
                return "You must reach level " + realm.breakthroughLevel() + " first.";
            }
            long need = RealmLadder.costToAdvance(realm, c.getLevel());
            if (c.getQi() < need) {
                return "Your qi is not full yet (" + fmt(c.getQi()) + " / " + fmt(need) + ").";
            }
        }

        RealmDef next = RealmLadder.next(realm);
        if (next == null) {
            String extra = realm.id().equals("qi_refining")
                    ? " At level " + c.getLevel() + " you could attempt a "
                    + RealmLadder.maxFoundationGrade(c.getLevel()) + " Foundation."
                    : "";
            return "The next realm is not implemented yet." + extra;
        }

        c.setRealmId(next.id());
        c.setLevel(1);
        c.setQi(0);
        return "Breakthrough! You enter " + next.name() + ".";
    }

    public static String status(QiComponent c) {
        RealmDef realm = RealmLadder.byId(c.getRealmId());
        StringBuilder sb = new StringBuilder();
        sb.append("Realm: ").append(realm.name()).append(" - ")
                .append(RealmLadder.stageLabel(c.getLevel()))
                .append(" (level ").append(c.getLevel()).append("/").append(realm.hardCap()).append(")\n");
        if (realm.meridianBased()) {
            sb.append("Meridians: ").append(c.getMeridians()).append("/").append(MERIDIAN_MAX)
                    .append(" (breakthrough at ").append(MERIDIAN_MIN).append(")\n");
            sb.append("Progress to next meridian: ").append(c.getQi()).append("/").append(MERIDIAN_COST);
        } else {
            sb.append("Qi: ").append(fmt(c.getQi())).append(" / ")
                    .append(fmt(RealmLadder.costToAdvance(realm, c.getLevel()))).append("\n");
            sb.append("Meridians kept: ").append(c.getMeridians());
        }
        return sb.toString();
    }

    private static String fmt(long n) { return String.format("%,d", n); }
}