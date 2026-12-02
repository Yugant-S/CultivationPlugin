package org.gratefulcoast.plugin.component;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.gratefulcoast.plugin.dao.Dao;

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
                    .append(new KeyedCodec<>("DaoFire",  Codec.LONG, false), (c, v) -> c.daoFire = v,  c -> c.daoFire).add()
                    .append(new KeyedCodec<>("DaoWater", Codec.LONG, false), (c, v) -> c.daoWater = v, c -> c.daoWater).add()
                    .append(new KeyedCodec<>("DaoWood",  Codec.LONG, false), (c, v) -> c.daoWood = v,  c -> c.daoWood).add()
                    .append(new KeyedCodec<>("DaoMetal", Codec.LONG, false), (c, v) -> c.daoMetal = v, c -> c.daoMetal).add()
                    .append(new KeyedCodec<>("DaoEarth", Codec.LONG, false), (c, v) -> c.daoEarth = v, c -> c.daoEarth).add()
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
    private long daoFire, daoWater, daoWood, daoMetal, daoEarth;   // millionths of a Dao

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
    public long getDao(Dao dao) {
        return switch (dao) {
            case FIRE -> daoFire;
            case WATER -> daoWater;
            case WOOD -> daoWood;
            case METAL -> daoMetal;
            case EARTH -> daoEarth;
        };
    }

    public void setDao(Dao dao, long units) {
        switch (dao) {
            case FIRE -> daoFire = units;
            case WATER -> daoWater = units;
            case WOOD -> daoWood = units;
            case METAL -> daoMetal = units;
            case EARTH -> daoEarth = units;
        }
    }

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
        copy.daoFire = this.daoFire;
        copy.daoWater = this.daoWater;
        copy.daoWood = this.daoWood;
        copy.daoMetal = this.daoMetal;
        copy.daoEarth = this.daoEarth;

        return copy;
    }
}