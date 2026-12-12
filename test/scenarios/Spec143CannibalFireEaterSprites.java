package scenarios;

import static scenarios.CannibalSpriteCaptures.Compare;
import static scenarios.CannibalSpriteCaptures.Held;
import static scenarios.CannibalSpriteCaptures.Kind;
import static scenarios.CrabSpriteCaptures.Crab;

// The capture scenarios of spec 143-cannibal-fire-eater-sprites: sprites for the Cannibal
// Fire-eater of The Coast, the male Cannibal's mesh and rig with its own recoloured texture, the
// club in his right hand and a torch in his left. Only his values are here; the scenarios are the
// shared ones of CannibalSpriteCaptures.
public final class Spec143CannibalFireEaterSprites {
    private Spec143CannibalFireEaterSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_fireeater_facings", () -> new CannibalSpriteCaptures.Facings(FIRE_EATER));
        registry.register("cannibal_fireeater_in_zone", () -> new CannibalSpriteCaptures.InZone(FIRE_EATER));
    }

    // The six sheets: file name, the clip of malecannibalchampion.act's one stance it was rendered
    // from (Idle = "idle", Run = "run_torch", Melee = "attack_torch_01,...", TakeHit = "flinch",
    // Death = "soul_suck, ...", SpellProjectileFire = "channel": the flame breath's pose), AC2's
    // fewest frames, the make_sprites.py --step, AC2's most frames, and whether it loops (the
    // breath plays over and over while he breathes fire).
    private static final String[][] CLIPS = {
            {"idle", "idle (Idle)", "25", "3", "35", "loop"},
            {"walk", "run_torch (Run)", "4", "3", "10", "loop"},
            {"attack", "attack_torch_01 (Melee)", "11", "3", "17", "once"},
            {"flinch", "flinch (TakeHit)", "5", "3", "10", "once"},
            {"death", "soul_suck (Death)", "15", "3", "23", "once"},
            {"breath", "channel (SpellProjectileFire)", "8", "1", "14", "loop"},
    };

    // The male rig.amd's animation_time of those clips, in order (ms).
    private static final int[] CLIP_MILLIS = {3000, 633, 1333, 666, 1833, 333};

    private static final String MODEL = Spec141CannibalSprites.MODEL;

    // T:monstervarieties r2992: Name "Cannibal Fire-eater", ModelSizeMultiplier 115, AOFiles
    // CannibalMaleChampion.ao, ACTFiles MaleCannibalChampion.act. The .ao names the male's Rig.amd,
    // Rig.ast and male_cannibal02.sm, with no scale line; the .sm names the male's mesh and the
    // recoloured material. Rendered at 80 x 115 / 100 = 92 px per metre.
    private static final Crab CANNIBAL = new Crab("Cannibal Fire-eater", "poe/cannibal/cannibal_fireeater_",
            "T:monstervarieties r2992 Metadata/Monsters/Cannibal/CannibalMaleChampion", 115,
            CrabSpriteCaptures.PIXELS_PER_METRE * 115 / 100, "out/m05_cannibal/", CLIPS,
            "Metadata/Monsters/Cannibal/CannibalMaleChampion.ao", "Metadata/Monsters/Cannibal/MaleCannibalChampion.act",
            MODEL + "male_cannibal02.sm", MODEL + "Rig_101b0b2d.smd", MODEL + "Rig.ast",
            "Art/Textures/Monsters/Cannibals/malemergeRecolourcmalemergenmalemerge_specs.mat",
            "Art/Textures/Monsters/Cannibals/malemergeRecolour_colour.dds", CLIP_MILLIS, 1,
            new double[]{0, Double.MAX_VALUE});

    // The torch: T:monstervarieties r2992 Weapon2_ItemVisualIdentityKeys ScavengerThrowTorch =
    // T:itemvisualidentity r10000, whose AOFile2 is this .ao; it names the fixed mesh, whose
    // material is woodburncns.mat. Its one shape is 270 indices = 90 triangles (.fmt.json).
    static final String TORCH_AO = "Metadata/Items/Weapons/OneHandWeapons/throw/monster/scavthrowtourch.ao";
    private static final String TORCH = "Art/Models/Items/Weapons/OneHandWeapons/throw/monsters/scavthrowtourch.fmt";
    static final String[][] TORCH_FILES = {{"torch .ao", TORCH_AO}, {"torch .fmt", TORCH},
            {"torch .fmt.json", "json/" + TORCH + ".json"},
            {"torch .mat", "Art/Textures/Environment/beach/woodburncns.mat"},
            {"torch texture", "tex/art/textures/environment/beach/woodburn_colour_dxt1.png"}};

    // The Fire-eater: the second choice of each group of T:monstersegments r28 CannibalMale (his
    // .ao hides none), the club (Weapon1, main hand: the .ao's attack sounds play on R_Weapon; 264
    // triangles, cannibalclub.fmt.json lod_extents) and the torch (Weapon2: the throws' sounds play
    // on L_Weapon). The .ao's attack_torch_01 "contact" event is at 0.766 s of the clip's 1333 ms.
    // Measured against the male Cannibal (walk 0.90 to 1.40, idle 1.05 to 1.27) and the Drowned
    // (0.90 to 1.55); his recoloured skin and cloth read bluer than the male's.
    static final Kind FIRE_EATER = Kind.of("cannibal_fireeater", CANNIBAL)
            .words("Cannibal Fire-eater", "his", "Cannibal Fire-eater")
            .row("MonsterSegmentsKey CannibalMale (T:monstersegments r28), Weapon1_ItemVisualIdentityKeys CannibalMace_ "
                    + "(T:itemvisualidentity r14873, AOFile2 " + Spec141CannibalSprites.CLUB
                    + "), Weapon2_ItemVisualIdentityKeys ScavengerThrowTorch (T:itemvisualidentity r10000, AOFile2 "
                    + TORCH_AO + ")")
            .held(new Held("club", "R_Weapon", Spec141CannibalSprites.CLUB_FILES, 264),
                    new Held("torch", "L_Weapon", TORCH_FILES, 90))
            .parts("arms03Shape", "legs03Shape", "pants03Shape", "torso03Shape", "club", "torch")
            .export("models/cannibal_fireeater.gltf", "sprites/cannibal_fireeater_")
            .contact(766, 1333)
            .compares(
                    new Compare("male Cannibal", Spec141CannibalSprites.CANNIBAL, "walk", "the male Cannibal", 0.90,
                            1.40),
                    new Compare("Drowned", Spec141CannibalSprites.DROWNED, Spec141CannibalSprites.DROWNED_WALK,
                            "the Strand's Drowned", 0.90, 1.55),
                    new Compare("male Cannibal", Spec141CannibalSprites.CANNIBAL, "idle", "the male Cannibal", 1.05,
                            1.27, "idle"))
            .cast("breath")
            .redAbove(Spec141CannibalSprites.CANNIBAL)
            .speed("AC7")
            .build();
}
