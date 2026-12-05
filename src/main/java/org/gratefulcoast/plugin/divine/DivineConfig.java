package org.gratefulcoast.plugin.divine;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

public class DivineConfig {

    public static final BuilderCodec<DivineConfig> CODEC =
            BuilderCodec.builder(DivineConfig.class, DivineConfig::new)
                    .append(new KeyedCodec<>("Abilities",
                                    ArrayCodec.ofBuilderCodec(DivineAbilityEntry.CODEC, DivineAbilityEntry[]::new), false),
                            (c, v) -> c.abilities = v, c -> c.abilities).add()
                    .build();

    private DivineAbilityEntry[] abilities = defaults();

    public DivineConfig() {}

    public DivineConfig(DivineAbilityEntry[] abilities) {
        this.abilities = abilities;
    }

    public DivineAbilityEntry[] getAbilities() { return abilities; }

    /** Placeholder content: replace with your own. */
    private static DivineAbilityEntry[] defaults() {
        return new DivineAbilityEntry[]{
                // Tier 1: Divinity Transformation, 1% of the Dao, 100 fragments, +10%
                t1("five_elements_extinction_light", "Great Five Elements Extinction Light", "suppression",
                        "Nullifies treasures, formations and spells of the five elements."),
                t1("spirit_eye", "Spirit Eye", "truth",
                        "Passive sight that pierces illusions, formation flaws and hidden space."),
                t1("true_devil_qi", "True Devil Qi", "suppression",
                        "A demonic presence that warps space and crushes weaker souls."),
                t1("three_heads_six_arms", "Three Heads, Six Arms", "soul",
                        "Body and soul fuse into a giant idol, multiplying physical and spiritual might."),
                t1("karma_severing", "Karma Severing", "karma",
                        "Cuts the threads of cause and effect that bind an enemy to the world."),
                t1("demon_sealing_hexes", "Demon Sealing Hexes", "boundaries",
                        "Nine sealing arts: lock body and soul, sever karma, bind past and future."),
                t1("soul_sea_deterrence", "Soul Sea Deterrence", "soul",
                        "The weight of your soul sea shatters weaker consciousness."),

                // Tier 2: Void Refinement, 5% of the Dao, 300 fragments, +20%
                t2("time_stop_domain", "Time-Stop Domain", "time",
                        "Freezes an area in time while you move freely inside it."),
                t2("space_concept", "Concept of Space", "space",
                        "Direct authority over coordinates: lock space, fold distance, collapse a pocket of reality."),
                t2("time_concept", "Concept of Time", "time",
                        "Slow or hasten the flow of time around yourself or an enemy."),
                t2("spatial_domain", "Law of Space", "space",
                        "A dimensional zone where teleportation fails and trajectories bend at will."),
                t2("dimensional_folding", "Spatial Lock", "space",
                        "Command space itself: freeze a region, or fold a thousand miles into one step."),
                t2("bridge_of_immortality", "Bridge of Immortality", "death",
                        "Summon the Yellow Springs to wash away lifespan and drag souls into reincarnation."),
                t2("life_death_tribulation_aura", "Life-and-Death Tribulation Aura", "immortality",
                        "Nearby enemies are forced to suffer your own Heavenly Tribulation."),
                t2("karmic_curse_authority", "Karmic Curse Authority", "destiny",
                        "Bend the thread of misfortune on a target's destiny from across worlds."),
                t2("all_seeing_dao_eye", "All-Seeing Dao Eye", "fate",
                        "Passive sight that traces karma, glimpses the future and finds hidden realms."),
                t2("myriad_laws_untouchable", "Myriad Laws Untouchable", "earthly_laws",
                        "Deep law comprehension lets elemental, curse and soul attacks slide off you."),
                t2("grand_dao_resonance", "Grand Dao Resonance", "light",
                        "Speaking or meditating stirs real Dao phenomena: golden lotuses, calmed storms, enlightened souls."),
                t2("heavenly_mandate_voice", "Mouth Contains Heavenly Mandate", "order",
                        "Your voice becomes decree: 'Freeze' locks motion, 'Dissipate' unravels spells."),
                t2("sacred_law_of_destruction", "Sacred Law of Destruction", "slaughter",
                        "An aura that erodes vitality, weapons and defences by presence alone."),
                t2("law_of_asura", "Law of Asura", "war",
                        "Asura authority suppresses outside laws and dominates space, time and combat intent."),
                t2("emperor_aura", "Emperor Aura", "suppression",
                        "A transcendent presence that makes ambient energy and lesser flames submit."),

                // Tier 3: Body Integration (not in the ladder yet), 25% of the Dao, 800 fragments, +40%
                t3("temporal_reversal", "Law of Time", "time",
                        "Command the law of time: rewind the timeline or age an enemy."),
                t3("law_of_death", "Law of Death", "death",
                        "Extinguish life force and snuff out soul flames straight through armour."),
                t3("six_paths_of_reincarnation", "Six Paths of Reincarnation", "reincarnation",
                        "Manifest the six realms of existence to crush a soul across many lifetimes."),
                t3("grand_dao_dharma_body", "Grand Dao Dharma Body", "destruction",
                        "Fuse your spirit with a great Dao so reality rejects the enemy's existence."),
                t3("one_thought_creates_a_world", "One Thought Creates a World", "creation",
                        "A single thought creates a pocket reality ruled only by your laws."),
                t3("my_will_is_the_heavens", "My Will is the Heavens", "heaven",
                        "Impose your Dao so natural laws obey you instead of Heaven."),
                t3("chaos_world_extinguishing", "Great Chaos World-Extinguishing Authority", "chaos",
                        "Condense chaos and collapse into one point to erase space, matter and defences."),
                t3("samsara_authority", "Samsara Authority", "life",
                        "Control the cycle of life and death: strip vitality or rebuild a shattered soul.")
        };
    }

    private static DivineAbilityEntry t1(String id, String name, String dao, String description) {
        return new DivineAbilityEntry(id, name, dao, 1.0f, 100, 0.10f, "divinity_transformation", description);
    }

    private static DivineAbilityEntry t2(String id, String name, String dao, String description) {
        return new DivineAbilityEntry(id, name, dao, 5.0f, 300, 0.20f, "void_refinement", description);
    }

    private static DivineAbilityEntry t3(String id, String name, String dao, String description) {
        return new DivineAbilityEntry(id, name, dao, 25.0f, 800, 0.40f, "body_integration", description);
    }
}