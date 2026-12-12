package scenarios;

import static scenarios.CannibalSpriteCaptures.Compare;
import static scenarios.CannibalSpriteCaptures.Held;
import static scenarios.CannibalSpriteCaptures.Kind;
import static scenarios.CrabSpriteCaptures.Crab;

// The capture scenarios of spec 150-cannibal-firethrower-female-sprites: sprites for the female
// fire-throwing Cannibal of The Coast, the plain female's body in the torch stance with the dagger
// in her right hand and a torch in her left. Only her values are here; the scenarios are the
// shared ones of CannibalSpriteCaptures.
public final class Spec150CannibalFireThrowerFemaleSprites {
    private Spec150CannibalFireThrowerFemaleSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_firethrower_female_facings",
                () -> new CannibalSpriteCaptures.Facings(FIRE_THROWER));
        registry.register("cannibal_firethrower_female_in_zone",
                () -> new CannibalSpriteCaptures.InZone(FIRE_THROWER));
    }

    // The six sheets: file name, the clip of femalecannibal.act's stance3 (the row's Stance) it was
    // rendered from (Idle = "idle_torch_01", Run = "walk_torch_01", Melee = "attack_torch_01,...",
    // TakeHit = "flinch_torch_01", Throw = "throw_torch"; stance3 sets no Death, so the default
    // stance's Death = "soul_suck, ..." plays), AC2's fewest frames, the make_sprites.py --step,
    // AC2's most frames.
    private static final String[][] CLIPS = {
            {"idle", "idle_torch_01 (Idle)", "22", "3", "34"},
            {"walk", "walk_torch_01 (Run)", "6", "3", "12"},
            {"attack", "attack_torch_01 (Melee)", "11", "3", "17"},
            {"flinch", "flinch_torch_01 (TakeHit)", "5", "3", "10"},
            {"death", "soul_suck (Death)", "14", "3", "22"},
            {"throw", "throw_torch (Throw)", "9", "3", "16"},
    };

    // The female rig.amd's animation_time of those clips, in order (ms).
    private static final int[] CLIP_MILLIS = {2866, 800, 1333, 666, 1766, 1166};

    private static final String MODEL = Spec142FemaleCannibalSprites.MODEL;

    // T:monstervarieties r2931: Name "Cannibal", ModelSizeMultiplier 100, Stance stance3, AOFiles
    // Female_Cannibal.ao and ACTFiles FemaleCannibal.act (the plain female's, r2924), so the same
    // mesh, material and texture. Rendered at 80 px per metre.
    private static final Crab CANNIBAL = new Crab("female Cannibal fire-thrower",
            "poe/cannibal/cannibal_firethrower_female_",
            "T:monstervarieties r2931 Metadata/Monsters/Cannibal/CannibalFemaleThrowFire", 100,
            CrabSpriteCaptures.PIXELS_PER_METRE, "out/m05_cannibal/", CLIPS,
            "Metadata/Monsters/Cannibal/Female_Cannibal.ao", "Metadata/Monsters/Cannibal/FemaleCannibal.act",
            MODEL + "female_cannibal.sm", MODEL + "Rig_c4833359.smd", MODEL + "Rig.ast",
            "Art/Textures/Monsters/Cannibals/femalemergecnfemalemerge_specs.mat",
            "Art/Textures/Monsters/Cannibals/femalemerge_colour.dds", CLIP_MILLIS, 1,
            new double[]{0, Double.MAX_VALUE});

    // The commands that make the no-torch renders (scripts in C:\Projects\poe-extract\scripts, run
    // from the extract folder out/m05_cannibal): the export of the sheets' glTF without the torch's
    // --attach and --part-texture, then the walk and attack clips rendered with the sheets' settings:
    //   python -X utf8 smd_to_gltf.py json/art/models/monsters/cannibals/female/rig_c4833359.smd.json
    //     art/models/monsters/cannibals/female/rig_c4833359.smd json/art/models/monsters/cannibals/female/rig.ast.json
    //     models cannibal_firethrower_female_notorch --texture tex/art/textures/monsters/cannibals/femalemerge_colour.png
    //     --alpha-clip 0.5 --mirror --tracks cannibal_female.tracks.bin --parts "^(arms03|legs03|skirt03|torso03)Shape"
    //     --part-texture "^dagger=tex/art/textures/items/weapon/daggers/shardglass_colour.png"
    //     --attach json/art/models/items/weapons/onehandweapons/daggers/basetypes/dagger1/rig_b13a384e.smd.json
    //     art/models/items/weapons/onehandweapons/daggers/basetypes/dagger1/rig_b13a384e.smd R_Weapon dagger
    //   python -X utf8 make_sprites.py models/cannibal_firethrower_female_notorch.gltf sprites
    //     cannibal_firethrower_female_notorch walk_torch_01 --once attack_torch_01 --step 3 --elevation 45
    //     --pixels-per-metre 80
    // The same commands on one line, written in the notes when a render is missing.
    private static final String NO_TORCH_COMMANDS = "in out/m05_cannibal, python -X utf8 smd_to_gltf.py "
            + "json/art/models/monsters/cannibals/female/rig_c4833359.smd.json "
            + "art/models/monsters/cannibals/female/rig_c4833359.smd "
            + "json/art/models/monsters/cannibals/female/rig.ast.json models cannibal_firethrower_female_notorch "
            + "--texture tex/art/textures/monsters/cannibals/femalemerge_colour.png --alpha-clip 0.5 --mirror "
            + "--tracks cannibal_female.tracks.bin --parts \"^(arms03|legs03|skirt03|torso03)Shape\" "
            + "--part-texture \"^dagger=tex/art/textures/items/weapon/daggers/shardglass_colour.png\" "
            + "--attach json/art/models/items/weapons/onehandweapons/daggers/basetypes/dagger1/rig_b13a384e.smd.json "
            + "art/models/items/weapons/onehandweapons/daggers/basetypes/dagger1/rig_b13a384e.smd R_Weapon dagger; "
            + "then python -X utf8 make_sprites.py models/cannibal_firethrower_female_notorch.gltf sprites "
            + "cannibal_firethrower_female_notorch walk_torch_01 --once attack_torch_01 --step 3 --elevation 45 "
            + "--pixels-per-metre 80";

    // Her look was checked against real PoE 1 footage of Hailrake's Tidal Island pack
    // (T:monsterpackentries r8 1_1_2-bosspack, which holds her row), video Aa77oOxjd2I at 30 s
    // and 32 s: female Cannibals with long dark hair, blood-painted skin, a red-brown fringed skirt
    // and the pale glass dagger in the outstretched hand, dying on their backs with the arms spread
    // as soul_suck's last frame does. No frame shows the torch held up close enough to compare.
    // Spec 142's four body parts, the dagger (Weapon1, main hand: Female_Cannibal.ao's
    // attack_torch_01 swing sound plays on R_wrist; 29 triangles) and the torch (Weapon2: its
    // throw_torch sound plays on L_Weapon; 90 triangles). The .ao's attack_torch_01 "contact" event
    // is at 0.699 s of the clip's 1333 ms. Measured against the plain female (walk and idle, 0.90
    // to 1.60: the torch may be held over the head) and the Drowned (0.75 to 1.40). The walk and
    // attack clips were also rendered without the torch (NO_TORCH_COMMANDS), so the facings picture
    // can show where the torch's pixels are.
    static final Kind FIRE_THROWER = Kind.of("cannibal_firethrower_female", CANNIBAL)
            .words("female Cannibal fire-thrower", "her", "Cannibal")
            .row("Stance stance3, MonsterSegmentsKey CannibalFemale (T:monstersegments r25), "
                    + "Weapon1_ItemVisualIdentityKeys Dagger1 (T:itemvisualidentity r7793, AOFile2 "
                    + Spec142FemaleCannibalSprites.DAGGER_AO + "), Weapon2_ItemVisualIdentityKeys ScavengerThrowTorch "
                    + "(T:itemvisualidentity r10000, AOFile2 " + Spec143CannibalFireEaterSprites.TORCH_AO + ")")
            .held(new Held("dagger", "R_Weapon", Spec142FemaleCannibalSprites.DAGGER_FILES, 29),
                    new Held("torch", "L_Weapon", Spec143CannibalFireEaterSprites.TORCH_FILES, 90))
            .parts("arms03Shape", "legs03Shape", "skirt03Shape", "torso03Shape", "dagger", "torch")
            .export("models/cannibal_firethrower_female.gltf", "sprites/cannibal_firethrower_female_")
            .contact(699, 1333)
            .compares(
                    new Compare("female Cannibal", Spec142FemaleCannibalSprites.CANNIBAL, "walk",
                            "the female Cannibal", 0.90, 1.60),
                    new Compare("Drowned", Spec141CannibalSprites.DROWNED, Spec141CannibalSprites.DROWNED_WALK,
                            "the Strand's Drowned", 0.75, 1.40),
                    new Compare("female Cannibal", Spec142FemaleCannibalSprites.CANNIBAL, "idle",
                            "the female Cannibal", 0.90, 1.60, "idle"))
            .speed("AC8")
            .without("torch", "sprites/cannibal_firethrower_female_notorch_",
                    "tex/art/textures/environment/beach/woodburn_colour_dxt1.png", NO_TORCH_COMMANDS)
            .build();
}
