package scenarios;

import static scenarios.CrabSpriteCaptures.Crab;
import static scenarios.CrabSpriteCaptures.Lineup;

// The capture scenarios of spec 132-savage-crab-sprites:
// Sprites for the Savage Crab of The Coast in its three sizes (scenarios shared with specs 129 and
// 130 in CrabSpriteCaptures).
public final class Spec132SavageCrabSprites {
    private Spec132SavageCrabSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("savage_crab_facings", () -> new CrabSpriteCaptures.Facings(LINEUP));
        registry.register("savage_crab_in_zone", () -> new CrabSpriteCaptures.InZone(LINEUP));
    }

    // The five sheets of each size: the clips the .act names (Idle = "idle", Run = "run", Melee =
    // "attack", TakeHit = "flinch", Death = "death, death1, ..."), AC2's fewest frames, and the
    // --step: 6 for the 2666 ms death, 3 for the others (spec 132, Scope 2).
    private static final String[][] CLIPS = {
            {"idle", "idle (Idle)", "1", "3"},
            {"walk", "run (Run)", "5", "3"},
            {"attack", "attack (Melee)", "6", "3"},
            {"flinch", "flinch (TakeHit)", "3", "3"},
            {"death", "death (Death)", "8", "6"},
    };

    // rig.amd's animation_time of those clips, in order (ms).
    private static final int[] CLIP_MILLIS = {2000, 700, 1000, 500, 2666};

    // T:monstervarieties r4607 / r4614 / r4621: ModelSizeMultiplier 60 / 80 / 110 and the AO and ACT
    // files. The three .ao files name one rig.amd, rig.ast and CrabMinusParasite.sm, with no scale
    // line, so the sizes are one mesh rendered at 80 x ModelSizeMultiplier / 100 px per metre. AC3's
    // grey share: 75 %. AC4's widest walk frame: 0.55 x the .sm box's longer side (283.8) to 1.5 x
    // its diagonal (314.6), x the px per unit (reference 132, "Limits worked out").
    static final Crab SMALL = savageCrab("small", "r4607 Metadata/Monsters/CrabParasite/CrabParasiteSmallCoast_",
            60, 48, "CrabNoParasite.ao", "CrabNoParasite.act", new double[]{74.9, 226.5});
    static final Crab MEDIUM = savageCrab("medium", "r4614 Metadata/Monsters/CrabParasite/CrabParasiteMediumCoast",
            80, 64, "CrabNoParasiteMedium.ao", "CrabNoParasite.act", new double[]{99.9, 302.0});
    static final Crab LARGE = savageCrab("large", "r4621 Metadata/Monsters/CrabParasite/CrabParasiteLargeCoast",
            110, 88, "CrabNoParasiteLarge.ao", "CrabNoParasiteLarge.act", new double[]{137.4, 415.3});

    private static Crab savageCrab(String size, String row, int modelSize, double pixelsPerMetre, String ao,
                                   String act, double[] widest) {
        String metadata = "Metadata/Monsters/CrabParasite/CrabNoParasite/";
        String model = "Art/Models/MONSTERS/CrabParasite/";
        return new Crab("Savage Crab (" + size + ")", "poe/savagecrab/savagecrab_" + size + "_",
                "T:monstervarieties " + row, modelSize, pixelsPerMetre, "out/m02_savagecrab/", CLIPS,
                metadata + ao, metadata + act, model + "CrabMinusParasite.sm", model + "rig_cb2f6b37.smd",
                model + "rig.ast", "Art/Textures/Monsters/CrabParasite/CrabParasitecns.mat",
                "Art/Textures/Monsters/CrabParasite/CrabParasite_colour_DXT1.dds", CLIP_MILLIS, 0.75, widest);
    }

    // On one line through the player (the Strand's open sand is a narrow band), 200-450 px away and
    // clear of each other's frames (the three side by side would not fit in that band of distance):
    // the medium crab left of the player, where its attack and death frames (282 px wide) have room;
    // the small crab right of the Drowned and the large one past it. AC5's heights over the
    // Drowned's per size; AC4's size ratios are the scales' 64 / 48 and 88 / 48. The speed test's
    // rings: the small crabs above the player, the medium and large below. Open sand 150 px left
    // and right of each crab, 100 px above, 30 below.
    static final Lineup LINEUP = new Lineup("savage_crab", new Crab[]{SMALL, MEDIUM, LARGE},
            new double[][]{{240, 0}, {-260, 0}, {435, 0}}, MEDIUM,
            new double[][]{{0.25, 1.29}, {0.33, 1.71}, {0.46, 2.36}}, false,
            new double[]{1, 64 / 48.0, 88 / 48.0}, new double[]{-400, 250, 390}, new int[]{150, 100, 150, 30});
}
