package org.gratefulcoast.plugin.component;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.gratefulcoast.plugin.dao.DaoProgress;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import org.gratefulcoast.plugin.util.IdCount;
import org.gratefulcoast.plugin.util.Numbers;

public class QiComponent implements Component<EntityStore> {

    public static final BuilderCodec<QiComponent> CODEC =
            BuilderCodec.builder(QiComponent.class, QiComponent::new)
                    .append(new KeyedCodec<>("RealmId", Codec.STRING),
                            (c, v) -> c.realmId = v, c -> c.realmId).add()
                    .append(new KeyedCodec<>("Level", Codec.INTEGER),
                            (c, v) -> c.level = v, c -> c.level).add()
                    .append(new KeyedCodec<>("QiPool", Codec.LONG),
                            (c, v) -> c.qi = v, c -> c.qi).add()
                    .append(new KeyedCodec<>("Meridians", Codec.INTEGER),
                            (c, v) -> c.meridians = v, c -> c.meridians).add()
                    .append(new KeyedCodec<>("ChosenOption", Codec.STRING, false),
                            (c, v) -> c.chosenOption = v, c -> c.chosenOption).add()
                    .append(new KeyedCodec<>("Grades", Codec.STRING, false),
                            (c, v) -> c.grades = v, c -> c.grades).add()
                    .append(new KeyedCodec<>("Tokens", Codec.STRING, false),
                            (c, v) -> c.tokens = v, c -> c.tokens).add()
                    .append(new KeyedCodec<>("Sense", Codec.LONG, false),
                            (c, v) -> c.sense = v, c -> c.sense).add()
                    .append(new KeyedCodec<>("Dao",
                                    ArrayCodec.ofBuilderCodec(DaoProgress.CODEC, DaoProgress[]::new), false),
                            (c, v) -> c.dao = v, c -> c.dao).add()
                    .append(new KeyedCodec<>("Fragments",
                                    ArrayCodec.ofBuilderCodec(IdCount.CODEC, IdCount[]::new), false),
                            (c, v) -> c.fragments = v, c -> c.fragments).add()
                    .append(new KeyedCodec<>("Divine", Codec.STRING, false),
                            (c, v) -> c.divine = v, c -> c.divine).add()
                    .build();

    private static ComponentType<EntityStore, QiComponent> type;

    private String realmId = "";        // empty means "the first realm"
    private int level = 1;
    private long qi = 0;
    private int meridians = 0;
    private String chosenOption = "";   // how the player intends to enter the next realm
    private String grades = "";         // "realmId:optionId;realmId:optionId"
    private String tokens = "";         // placeholder requirements, "a,b,c"
    private long sense = 0;
    private DaoProgress[] dao = new DaoProgress[0];   // comprehension per Dao, in millionths of a Dao
    private IdCount[] fragments = new IdCount[0];   // fragments collected per divine ability
    private String divine = "";                     // ids of forged divine abilities, "a,b,c"

    public static ComponentType<EntityStore, QiComponent> getComponentType() { return type; }
    public static void setComponentType(ComponentType<EntityStore, QiComponent> t) { type = t; }

    public String getRealmId() { return realmId; }
    public void setRealmId(String realmId) { this.realmId = realmId; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public long getQi() { return qi; }
    public void setQi(long qi) { this.qi = qi; }
    public int getMeridians() { return meridians; }
    public void setMeridians(int meridians) { this.meridians = meridians; }
    public String getChosenOption() { return chosenOption; }
    public void setChosenOption(String chosenOption) { this.chosenOption = chosenOption; }
    public String getTokens() { return tokens; }
    public long getSense() { return sense; }
    public void setSense(long sense) { this.sense = sense; }
    public long getDao(String id) {
        for (DaoProgress p : dao) {
            if (p != null && p.getId().equals(id)) return p.getUnits();
        }
        return 0L;
    }

    public void setDao(String id, long units) {
        for (DaoProgress p : dao) {
            if (p != null && p.getId().equals(id)) {
                p.setUnits(units);
                return;
            }
        }
        DaoProgress[] bigger = java.util.Arrays.copyOf(dao, dao.length + 1);
        bigger[dao.length] = new DaoProgress(id, units);
        dao = bigger;
    }

    public long getFragments(String id) {
        for (IdCount f : fragments) {
            if (f != null && f.getId().equals(id)) return f.getCount();
        }
        return 0L;
    }

    public void addFragments(String id, long amount) {
        for (IdCount f : fragments) {
            if (f != null && f.getId().equals(id)) {
                f.setCount(Numbers.addSaturating(f.getCount(), amount));
                return;
            }
        }
        IdCount[] bigger = java.util.Arrays.copyOf(fragments, fragments.length + 1);
        bigger[fragments.length] = new IdCount(id, amount);
        fragments = bigger;
    }

    /** Spends fragments if there are enough. Returns false and changes nothing otherwise. */
    public boolean removeFragments(String id, long amount) {
        for (IdCount f : fragments) {
            if (f != null && f.getId().equals(id) && f.getCount() >= amount) {
                f.setCount(f.getCount() - amount);
                return true;
            }
        }
        return false;
    }

    public boolean hasDivine(String id) {
        if (id == null || id.isEmpty() || divine.isEmpty()) return false;
        for (String d : divine.split(",")) {
            if (d.equals(id)) return true;
        }
        return false;
    }

    public void addDivine(String id) {
        if (id == null || id.isEmpty() || hasDivine(id)) return;
        divine = divine.isEmpty() ? id : divine + "," + id;
    }

    public String getDivine() { return divine; }

    // ----- grades: which option the player took when entering each realm -----

    public String getGrade(String realm) {
        if (grades.isEmpty()) return "";
        for (String part : grades.split(";")) {
            int i = part.indexOf(':');
            if (i > 0 && part.substring(0, i).equals(realm)) return part.substring(i + 1);
        }
        return "";
    }

    public void setGrade(String realm, String optionId) {
        StringBuilder sb = new StringBuilder();
        if (!grades.isEmpty()) {
            for (String part : grades.split(";")) {
                int i = part.indexOf(':');
                if (i > 0 && part.substring(0, i).equals(realm)) continue;   // replace the old entry
                if (sb.length() > 0) sb.append(';');
                sb.append(part);
            }
        }
        if (sb.length() > 0) sb.append(';');
        sb.append(realm).append(':').append(optionId);
        grades = sb.toString();
    }

    // ----- tokens: stand-ins for pills and treasures until items exist -----

    public boolean hasToken(String id) {
        if (id == null || id.isEmpty() || tokens.isEmpty()) return false;
        for (String t : tokens.split(",")) {
            if (t.equals(id)) return true;
        }
        return false;
    }

    public void addToken(String id) {
        if (id == null || id.isEmpty() || hasToken(id)) return;
        tokens = tokens.isEmpty() ? id : tokens + "," + id;
    }

    public boolean removeToken(String id) {
        if (!hasToken(id)) return false;
        StringBuilder sb = new StringBuilder();
        for (String t : tokens.split(",")) {
            if (t.equals(id)) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(t);
        }
        tokens = sb.toString();
        return true;
    }

    @Override
    public Component<EntityStore> clone() {
        QiComponent copy = new QiComponent();
        copy.realmId = this.realmId;
        copy.level = this.level;
        copy.qi = this.qi;
        copy.meridians = this.meridians;
        copy.chosenOption = this.chosenOption;
        copy.grades = this.grades;
        copy.tokens = this.tokens;
        copy.sense = this.sense;
        copy.dao = new DaoProgress[dao.length];
        for (int i = 0; i < dao.length; i++) {
            copy.dao[i] = new DaoProgress(dao[i].getId(), dao[i].getUnits());
        }
        copy.divine = this.divine;
        copy.fragments = new IdCount[fragments.length];
        for (int i = 0; i < fragments.length; i++) {
            copy.fragments[i] = new IdCount(fragments[i].getId(), fragments[i].getCount());
        }
        return copy;
    }
}