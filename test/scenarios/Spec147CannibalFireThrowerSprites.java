package scenarios;

import static scenarios.CannibalSpriteCaptures.Compare;
import static scenarios.CannibalSpriteCaptures.Held;
import static scenarios.CannibalSpriteCaptures.Kind;
import static scenarios.CrabSpriteCaptures.Crab;

// The capture scenarios of spec 147-cannibal-firethrower-male-sprites: sprites for the male
// fire-throwing Cannibal of The Coast, the plain male's body in the torch stance with the club in
// his right hand and a torch in his left. Only his values are here; the scenarios are the shared
// ones of CannibalSpriteCaptures.
public final class Spec147CannibalFireThrowerSprites {
    private Spec147CannibalFireThrowerSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_firethrower_male_facings", () -> new CannibalSpriteCaptures.Facings(FIRE_THROWER));
        registry.register("cannibal_firethrower_male_in_zone", () -> new CannibalSpriteCaptures.InZone(FIRE_THROWER));
    }

    // The six sheets: file name, the clip of malecannibal.act's stance3 (the row's Stance) it was
    // rendered from (Idle = "idle_torch_01", Run = "walk_torch_01", Melee = "attack_torch_01,...",
    // TakeHit = "flinch_torch_01", Throw = "throw_torch"; stance3 sets no Death, so the default
    // stance's Death = "soul_suck, ..." plays), AC2's fewest frames, the make_sprites.py --step,
    // AC2's most frames.
    private static final String[][] CLIPS = {
            {"idle", "idle_torch_01 (Idle)", "25", "3", "35"},
            {"walk", "walk_torch_01 (Run)", "8", "3", "14"},
            {"attack", "attack_torch_01 (Melee)", "11", "3", "17"},
            {"flinch", "flinch_torch_01 (TakeHit)", "5", "3", "10"},
            {"death", "soul_suck (Death)", "15", "3", "23"},
            {"throw", "throw_torch (Throw)", "9", "3", "16"},
    };

    // The male rig.amd's animation_time of those clips, in order (ms).
    private static final int[] CLIP_MILLIS = {3000, 1000, 1333, 666, 1833, 1166};

    private static final String MODEL = Spec141CannibalSprites.MODEL;

    // T:monstervarieties r2967: Name "Cannibal", ModelSizeMultiplier 100, Stance stance3, AOFiles
    // Male_Cannibal.ao and ACTFiles MaleCannibal.act (the plain male's, r2964), so the same mesh,
    // material and texture. Rendered at 80 px per metre.
    private static final Crab CANNIBAL = new Crab("Cannibal fire-thrower", "poe/cannibal/cannibal_firethrower_male_",
            "T:monstervarieties r2967 Metadata/Monsters/Cannibal/CannibalMaleThrowFire", 100,
            CrabSpriteCaptures.PIXELS_PER_METRE, "out/m05_cannibal/", CLIPS,
            "Metadata/Monsters/Cannibal/Male_Cannibal.ao", "Metadata/Monsters/Cannibal/MaleCannibal.act",
            MODEL + "male_cannibal.sm", MODEL + "Rig_101b0b2d.smd", MODEL + "Rig.ast",
            "Art/Textures/Monsters/Cannibals/malemergecnmalemerge_specs.mat",
            "Art/Textures/Monsters/Cannibals/malemerge_colour.dds", CLIP_MILLIS, 1,
            new double[]{0, Double.MAX_VALUE});

    // The commands that make the no-torch renders (scripts in C:\Projects\poe-extract\scripts, run
    // from the extract folder out/m05_cannibal): the export of the sheets' glTF without the torch's
    // --attach and --part-texture, then the walk and attack clips rendered with the sheets' settings:
    //   python -X utf8 smd_to_gltf.py json/art/models/monsters/cannibals/male/rig_101b0b2d.smd.json
    //     art/models/monsters/cannibals/male/rig_101b0b2d.smd json/art/models/monsters/cannibals/male/rig.ast.json
    //     models cannibal_firethrower_male_notorch --texture tex/art/textures/monsters/cannibals/malemerge_colour.png
    //     --alpha-clip 0.5 --mirror --tracks cannibal.tracks.bin --parts "^(arms02|legs02|skirt02|torso02)Shape"
    //     --part-texture "^club=tex/art/models/items/weapons/monsters/cannibalclub/textures/cannibalclub_colour_dxt5.png"
    //     --attach json/art/models/items/weapons/monsters/cannibalclub/cannibalclub.fmt.json
    //     art/models/items/weapons/monsters/cannibalclub/cannibalclub.fmt R_Weapon club
    //   python -X utf8 make_sprites.py models/cannibal_firethrower_male_notorch.gltf sprites
    //     cannibal_firethrower_male_notorch walk_torch_01 --once attack_torch_01 --step 3 --elevation 45
    //     --pixels-per-metre 80
    // The same commands on one line, written in the notes when a render is missing.
    private static final String NO_TORCH_COMMANDS = "in out/m05_cannibal, python -X utf8 smd_to_gltf.py "
            + "json/art/models/monsters/cannibals/male/rig_101b0b2d.smd.json "
            + "art/models/monsters/cannibals/male/rig_101b0b2d.smd json/art/models/monsters/cannibals/male/rig.ast.json "
            + "models cannibal_firethrower_male_notorch --texture tex/art/textures/monsters/cannibals/malemerge_colour.png "
            + "--alpha-clip 0.5 --mirror --tracks cannibal.tracks.bin --parts \"^(arms02|legs02|skirt02|torso02)Shape\" "
            + "--part-texture \"^club=tex/art/models/items/weapons/monsters/cannibalclub/textures/"
            + "cannibalclub_colour_dxt5.png\" --attach json/art/models/items/weapons/monsters/cannibalclub/"
            + "cannibalclub.fmt.json art/models/items/weapons/monsters/cannibalclub/cannibalclub.fmt R_Weapon club; "
            + "then python -X utf8 make_sprites.py models/cannibal_firethrower_male_notorch.gltf sprites "
            + "cannibal_firethrower_male_notorch walk_torch_01 --once attack_torch_01 --step 3 --elevation 45 "
            + "--pixels-per-metre 80";

    // Spec 141's four body parts, the club (Weapon1, main hand: Male_Cannibal.ao's attack_torch_01
    // swing sound plays on R_hand; 264 triangles) and the torch (Weapon2: its throw_torch sound
    // plays on L_Weapon; 90 triangles). The .ao's attack_torch_01 "contact" event is at 0.766 s of
    // the clip's 1333 ms. Measured against the male Cannibal and the Drowned, 0.90 to 1.60 each
    // (the torch may be held over the head). The walk and attack clips were also rendered without
    // the torch (same export and settings, the club only), so the facings picture can show where
    // the torch's pixels are.
    static final Kind FIRE_THROWER = Kind.of("cannibal_firethrower_male", CANNIBAL)
            .words("Cannibal fire-thrower", "his", "Cannibal")
            .row("Stance stance3, MonsterSegmentsKey CannibalMale (T:monstersegments r28), "
                    + "Weapon1_ItemVisualIdentityKeys CannibalMace_ (T:itemvisualidentity r14873, AOFile2 "
                    + Spec141CannibalSprites.CLUB + "), Weapon2_ItemVisualIdentityKeys ScavengerThrowTorch "
                    + "(T:itemvisualidentity r10000, AOFile2 " + Spec143CannibalFireEaterSprites.TORCH_AO + ")")
            .held(new Held("club", "R_Weapon", Spec141CannibalSprites.CLUB_FILES, 264),
                    new Held("torch", "L_Weapon", Spec143CannibalFireEaterSprites.TORCH_FILES, 90))
            .parts("arms02Shape", "legs02Shape", "skirt02Shape", "torso02Shape", "club", "torch")
            .export("models/cannibal_firethrower_male.gltf", "sprites/cannibal_firethrower_male_")
            .contact(766, 1333)
            .compares(
                    new Compare("male Cannibal", Spec141CannibalSprites.CANNIBAL, "walk", "the male Cannibal", 0.90,
                            1.60),
                    new Compare("Drowned", Spec141CannibalSprites.DROWNED, Spec141CannibalSprites.DROWNED_WALK,
                            "the Strand's Drowned", 0.90, 1.60),
                    new Compare("male Cannibal", Spec141CannibalSprites.CANNIBAL, "idle", "the male Cannibal", 0.90,
                            1.60, "idle"))
            .speed("AC7")
            .without("torch", "sprites/cannibal_firethrower_male_notorch_",
                    "tex/art/textures/environment/beach/woodburn_colour_dxt1.png", NO_TORCH_COMMANDS)
            .build();
}
