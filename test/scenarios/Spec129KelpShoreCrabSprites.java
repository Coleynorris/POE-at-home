package scenarios;

import static scenarios.CrabSpriteCaptures.Crab;
import static scenarios.CrabSpriteCaptures.Lineup;

// The capture scenarios of spec 129-kelp-shore-crab-sprites:
// Sprites for the Kelp Crab and the Shore Crab of The Coast. The scenarios themselves are shared
// with spec 130 in CrabSpriteCaptures.
public final class Spec129KelpShoreCrabSprites {
    private Spec129KelpShoreCrabSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("kelp_shore_crab_facings", () -> new CrabSpriteCaptures.Facings(PAIR));
        registry.register("kelp_shore_crab_in_zone", () -> new CrabSpriteCaptures.InZone(PAIR));
    }

    // T:monstervarieties r6586 / r6587 (ModelSizeMultiplier 100 each); the files the .ao, .sm and
    // .mat name; the clip lengths are the .amd's animation_time. AC3's grey share is 75 % for the
    // Shore Crab, whose own texture is a dark brown (spec 129, changed 2026-12-11). AC4's widths
    // are the spec's.
    static final Crab KELP = new Crab("Kelp Crab", "poe/kelpcrab/kelpcrab_",
            "T:monstervarieties r6586 Metadata/Monsters/CrabMonsters/CrabKelpCoast",
            "Metadata/Monsters/CrabMonsters/CrabKelp.ao", "Metadata/Monsters/CrabMonsters/CrabKelp.act",
            "Art/Models/Pet/CRAB-Kelp/kelpCrab.sm", "Art/Models/Pet/CRAB-Kelp/rig_4ced6757.smd",
            "Art/Models/Pet/CRAB-Kelp/rig.ast",
            "Art/Textures/Pet/Crabs/KelpcrabcKelpcrab_nomalnKelpcrab_specolars.mat",
            "Art/Textures/Pet/Crabs/Kelpcrab_colour.dds", new int[]{2000, 1000, 1000, 700, 1300}, 0.30,
            new double[]{44.6, 134.9});
    static final Crab SHORE = new Crab("Shore Crab", "poe/shorecrab/shorecrab_",
            "T:monstervarieties r6587 Metadata/Monsters/CrabMonsters/CrabNimbleCoast",
            "Metadata/Monsters/CrabMonsters/CrabNimble.ao", "Metadata/Monsters/CrabMonsters/CrabNimble.act",
            "Art/Models/Pet/CRAB-Nimble/nimbleSprayCrab.sm", "Art/Models/Pet/CRAB-Nimble/rig_a5c5c2c1.smd",
            "Art/Models/Pet/CRAB-Nimble/rig.ast", "Art/Textures/Pet/Crabs/NimblespraycrabcNS.mat",
            "Art/Textures/Pet/Crabs/Nimblespraycrab_colour.dds", new int[]{2000, 800, 1000, 700, 1200}, 0.75,
            new double[]{74.8, 180.5});

    // The dark Shore Crab nearer the player, on bare sand, plays the attack and death; the Kelp
    // Crab last in the row. AC5: 0.25..1.2 of the Drowned's height.
    static final Lineup PAIR = Lineup.pair("kelp_shore_crab", KELP, SHORE, 295, 200, SHORE, 0.25, 1.2, true, 150, 270,
            false);
}
