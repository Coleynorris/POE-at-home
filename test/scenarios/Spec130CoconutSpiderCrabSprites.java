package scenarios;

import static scenarios.CrabSpriteCaptures.Crab;
import static scenarios.CrabSpriteCaptures.Lineup;

// The capture scenarios of spec 130-coconut-spider-crab-sprites:
// Sprites for the Coconut Crab and the Spider Crab of The Coast (scenarios shared with spec 129
// in CrabSpriteCaptures).
public final class Spec130CoconutSpiderCrabSprites {
    private Spec130CoconutSpiderCrabSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("coconut_spider_crab_facings", () -> new CrabSpriteCaptures.Facings(PAIR));
        registry.register("coconut_spider_crab_in_zone", () -> new CrabSpriteCaptures.InZone(PAIR));
    }

    // T:monstervarieties r6588 / r6589 (ModelSizeMultiplier 100 each); the files crabcoconut.ao /
    // crabspider.ao, the two .sm and the two .mat name; the clip lengths are each rig.amd's
    // animation_time (idle_01, run_01, attack_01, flinch_01, death_01). AC3's grey share: 75 % for
    // both. AC4's widest walk frame: 0.55 x the .sm box's longer side to 1.5 x its diagonal, x 0.8 px
    // per unit (spec 130).
    static final Crab COCONUT = new Crab("Coconut Crab", "poe/coconutcrab/coconutcrab_",
            "T:monstervarieties r6588 Metadata/Monsters/CrabMonsters/CrabCoconutCoast",
            "Metadata/Monsters/CrabMonsters/CrabCoconut.ao", "Metadata/Monsters/CrabMonsters/CrabCoconut.act",
            "Art/Models/Pet/CRAB-Coconut/coconutCrab.sm", "Art/Models/Pet/CRAB-Coconut/rig_b1317d78.smd",
            "Art/Models/Pet/CRAB-Coconut/rig.ast",
            "Art/Textures/Pet/Crabs/CoconutcrabcsCoconutcrab_nomaln.mat",
            "Art/Textures/Pet/Crabs/Coconutcrab_colour.dds", new int[]{2000, 1000, 1000, 700, 1300}, 0.75,
            new double[]{49.3, 173.5});
    static final Crab SPIDER = new Crab("Spider Crab", "poe/spidercrab/spidercrab_",
            "T:monstervarieties r6589 Metadata/Monsters/CrabMonsters/CrabSpiderCoast",
            "Metadata/Monsters/CrabMonsters/CrabSpider.ao", "Metadata/Monsters/CrabMonsters/CrabSpider.act",
            "Art/Models/Pet/CRAB-Spider/spiderCrab.sm", "Art/Models/Pet/CRAB-Spider/rig_13616337.smd",
            "Art/Models/Pet/CRAB-Spider/rig.ast",
            "Art/Textures/Pet/Crabs/SpidercrabcsSpidercrab_nomaln.mat",
            "Art/Textures/Pet/Crabs/Spidercrab_colour.dds", new int[]{2000, 2000, 1000, 500, 1333}, 0.75,
            new double[]{74.9, 244.3});

    // The small Coconut Crab nearer the player; the wide Spider Crab last, far enough that its
    // long legs clear the Coconut Crab, plays the attack and death. AC5: 0.30..1.60 of the
    // Drowned's height. The row stands clear of weeds and driftwood, which hid the Spider Crab's
    // thin legs.
    static final Lineup PAIR = Lineup.pair("coconut_spider_crab", COCONUT, SPIDER, 200, 348, SPIDER, 0.30, 1.60, false,
            150, 290, true);
}
