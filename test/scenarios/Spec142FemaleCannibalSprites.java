package scenarios;

import static scenarios.CannibalSpriteCaptures.Compare;
import static scenarios.CannibalSpriteCaptures.Held;
import static scenarios.CannibalSpriteCaptures.Kind;
import static scenarios.CrabSpriteCaptures.Crab;

// The capture scenarios of spec 142-female-cannibal-sprites: sprites for the female Cannibal of The
// Coast with her dagger. Only her values are here; the scenarios are the shared ones of
// CannibalSpriteCaptures.
public final class Spec142FemaleCannibalSprites {
    private Spec142FemaleCannibalSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_female_facings", () -> new CannibalSpriteCaptures.Facings(FEMALE));
        registry.register("cannibal_female_in_zone", () -> new CannibalSpriteCaptures.InZone(FEMALE));
    }

    // The six sheets: file name, the clip of femalecannibal.act's default stance it was rendered
    // from (Idle = "idle", Run = "walk,walk1", Melee = "attack1,...", TakeHit = "flinch",
    // Death = "soul_suck, ...", Throw = "throw"), AC2's fewest frames, the make_sprites.py
    // --step, AC2's most frames.
    private static final String[][] CLIPS = {
            {"idle", "idle (Idle)", "22", "3", "34"},
            {"walk", "walk (Run)", "6", "3", "12"},
            {"attack", "attack1 (Melee)", "11", "3", "17"},
            {"flinch", "flinch (TakeHit)", "5", "3", "10"},
            {"death", "soul_suck (Death)", "14", "3", "22"},
            {"throw", "throw (Throw)", "9", "3", "16"},
    };

    // The female rig.amd's animation_time of those clips, in order (ms).
    private static final int[] CLIP_MILLIS = {2866, 800, 1333, 666, 1766, 1166};

    private static final String MODEL = "Art/Models/MONSTERS/Cannibals/female/";

    // T:monstervarieties r2924: Name "Cannibal", ModelSizeMultiplier 100, AOFiles Female_Cannibal.ao,
    // ACTFiles FemaleCannibal.act. The .ao names Rig.amd, Rig.ast and female_cannibal.sm, with no
    // scale line; the .sm names Rig_c4833359.smd and the material.
    private static final Crab CANNIBAL = new Crab("female Cannibal", "poe/cannibal/cannibal_female_",
            "T:monstervarieties r2924 Metadata/Monsters/Cannibal/CannibalFemale", 100,
            CrabSpriteCaptures.PIXELS_PER_METRE, "out/m05_cannibal/", CLIPS,
            "Metadata/Monsters/Cannibal/Female_Cannibal.ao", "Metadata/Monsters/Cannibal/FemaleCannibal.act",
            MODEL + "female_cannibal.sm", MODEL + "Rig_c4833359.smd", MODEL + "Rig.ast",
            "Art/Textures/Monsters/Cannibals/femalemergecnfemalemerge_specs.mat",
            "Art/Textures/Monsters/Cannibals/femalemerge_colour.dds", CLIP_MILLIS, 1,
            new double[]{0, Double.MAX_VALUE});

    // The dagger: T:monstervarieties r2924 Weapon1_ItemVisualIdentityKeys Dagger1 =
    // T:itemvisualidentity r7793, whose AOFile2 is this .ao; it names Dagger1.sm, which names the
    // skinned mesh and the material.
    private static final String DAGGER = "Art/Models/Items/Weapons/OneHandWeapons/Daggers/Basetypes/Dagger1/";
    private static final String DAGGER_AO = "Metadata/Items/Weapons/OneHandWeapons/Daggers/Basetypes/Dagger1/"
            + "Dagger1Held.ao";

    // The visible parts of female_cannibal.ao's hide_segments (one of each group of
    // T:monstersegments r25 CannibalFemale) and the dagger; its first LOD's 87 indices are 29
    // triangles (rig_b13a384e.smd.json lod_extents). The .ao's attack1 "contact" event is at
    // 0.699 s of the clip's 1333 ms. Measured against the male Cannibal (AC5, AC6: 0.65 to 1.05)
    // and the Drowned (AC5: 0.70 to 1.25).
    static final Kind FEMALE = Kind.of("cannibal_female", CANNIBAL)
            .words("female Cannibal", "her", "Cannibal")
            .row("Weapon1_ItemVisualIdentityKeys Dagger1 (T:itemvisualidentity r7793, AOFile2 " + DAGGER_AO
                    + "), MonsterSegmentsKey CannibalFemale (T:monstersegments r25)")
            .held(new Held("dagger", "R_Weapon", new String[][]{{"dagger .ao", DAGGER_AO},
                    {"dagger .sm", DAGGER + "Dagger1.sm"}, {"dagger .smd", DAGGER + "rig_b13a384e.smd"},
                    {"dagger .mat", "Art/Textures/Items/weapon/daggers/shardglasscns.mat"},
                    {"dagger texture", "tex/art/textures/items/weapon/daggers/shardglass_colour.png"}}, 29))
            .parts("arms03Shape", "legs03Shape", "skirt03Shape", "torso03Shape", "dagger")
            .export("models/cannibal_female.gltf", "sprites/cannibal_female_")
            .contact(699, 1333)
            .compares(
                    new Compare("male Cannibal", Spec141CannibalSprites.CANNIBAL, "walk", "the male Cannibal", 0.65,
                            1.05),
                    new Compare("Drowned", Spec141CannibalSprites.DROWNED, Spec141CannibalSprites.DROWNED_WALK,
                            "the Strand's Drowned", 0.70, 1.25))
            .speed("AC8")
            .build();
}
