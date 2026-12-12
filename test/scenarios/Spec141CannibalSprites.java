package scenarios;

import static scenarios.CannibalSpriteCaptures.Compare;
import static scenarios.CannibalSpriteCaptures.Held;
import static scenarios.CannibalSpriteCaptures.Kind;
import static scenarios.CrabSpriteCaptures.Crab;

// The capture scenarios of spec 141-male-cannibal-sprites: sprites for the male Cannibal of The
// Coast with his club (the four first body parts of T:monstersegments r28, the club fixed to
// R_Weapon, the texture's alpha cut honoured). Only his values are here; the scenarios are the
// shared ones of CannibalSpriteCaptures.
public final class Spec141CannibalSprites {
    private Spec141CannibalSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_male_facings", () -> new CannibalSpriteCaptures.Facings(MALE));
        registry.register("cannibal_male_in_zone", () -> new CannibalSpriteCaptures.InZone(MALE));
    }

    // The six sheets: file name, the clip of malecannibal.act's default stance it was rendered
    // from (Idle = "idle", Run = "walk,walk1", Melee = "attack1,...", TakeHit = "flinch",
    // Death = "soul_suck, ...", Throw = "throw"), AC2's fewest frames, the make_sprites.py
    // --step, AC2's most frames.
    private static final String[][] CLIPS = {
            {"idle", "idle (Idle)", "25", "3", "35"},
            {"walk", "walk (Run)", "8", "3", "14"},
            {"attack", "attack1 (Melee)", "11", "3", "17"},
            {"flinch", "flinch (TakeHit)", "5", "3", "10"},
            {"death", "soul_suck (Death)", "15", "3", "23"},
            {"throw", "throw (Throw)", "9", "3", "16"},
    };

    // rig.amd's animation_time of those clips, in order (ms).
    private static final int[] CLIP_MILLIS = {3000, 1000, 1333, 666, 1833, 1166};

    static final String MODEL = "Art/Models/MONSTERS/Cannibals/male/";

    // T:monstervarieties r2964: Name "Cannibal", ModelSizeMultiplier 100, AOFiles Male_Cannibal.ao,
    // ACTFiles MaleCannibal.act. The .ao names rig.amd, rig.ast and male_cannibal.sm, with no
    // scale line; the .sm names rig_101b0b2d.smd and the material.
    static final Crab CANNIBAL = new Crab("Cannibal", "poe/cannibal/cannibal_male_",
            "T:monstervarieties r2964 Metadata/Monsters/Cannibal/CannibalMale", 100,
            CrabSpriteCaptures.PIXELS_PER_METRE, "out/m05_cannibal/", CLIPS,
            "Metadata/Monsters/Cannibal/Male_Cannibal.ao", "Metadata/Monsters/Cannibal/MaleCannibal.act",
            MODEL + "male_cannibal.sm", MODEL + "Rig_101b0b2d.smd", MODEL + "Rig.ast",
            "Art/Textures/Monsters/Cannibals/malemergecnmalemerge_specs.mat",
            "Art/Textures/Monsters/Cannibals/malemerge_colour.dds", CLIP_MILLIS, 1,
            new double[]{0, Double.MAX_VALUE});

    // The Strand's Drowned (T:monstervarieties r1207, ModelSizeMultiplier 100): only its walk
    // sheet is drawn next to the Cannibal.
    static final Crab DROWNED = Crab.sheetsOnly("Drowned", "poe/zombie/zombie_",
            "T:monstervarieties r1207 Metadata/Monsters/ZombieDismember/ZombieDrowned1");
    static final String DROWNED_WALK = "walk1";

    // The club: T:monstervarieties r2964 Weapon1_ItemVisualIdentityKeys CannibalMace_ =
    // T:itemvisualidentity r14873, whose AOFile2 is this fixed mesh.
    static final String CLUB = "Art/Models/Items/Weapons/Monsters/CannibalClub/CannibalClub.fmt";
    static final String[][] CLUB_FILES = {{"club .fmt", CLUB},
            {"club .mat", "Art/Models/Items/Weapons/Monsters/CannibalClub/Textures/CannibalClubc.mat"},
            {"club texture", "tex/art/models/items/weapons/monsters/cannibalclub/textures/cannibalclub_colour_dxt5.png"}};

    // The male Cannibal: the first choice of each group of T:monstersegments r28 CannibalMale and
    // the club on R_Weapon; the .ao's attack1 "contact" event at 0.766 s of the clip's 1333 ms;
    // measured against the Drowned (spec 141 AC5, AC6: 0.80 to 1.35).
    static final Kind MALE = Kind.of("cannibal_male", CANNIBAL)
            .words("Cannibal", "his", "Cannibal")
            .row("Weapon1_ItemVisualIdentityKeys CannibalMace_ (T:itemvisualidentity r14873, AOFile2 " + CLUB
                    + "), MonsterSegmentsKey CannibalMale (T:monstersegments r28)")
            .held(new Held("club", "R_Weapon", CLUB_FILES, 0))
            .parts("arms02Shape", "legs02Shape", "skirt02Shape", "torso02Shape", "club")
            .export("models/cannibal_male.gltf", "sprites/cannibal_male_")
            .contact(766, 1333)
            .compares(new Compare("Drowned", DROWNED, DROWNED_WALK, "the Strand's Drowned", 0.80, 1.35))
            .speed("AC8")
            .build();
}
