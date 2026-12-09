package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.ActorSprite;
import Exile.effects.BurningArrowArt;
import Exile.actors.CharacterClass;
import Exile.world.CollisionRules;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.combat.Defences;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.effects.ParticleFile;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.combat.Skill;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.items.StartingKit;
import Exile.combat.Stat;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.findRun;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.kitAttack;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.xy;

// The capture scenarios of spec 100-burning-arrow-in-use:
// Let the Ranger fire Burning Arrow from her bow, with its fire arrow, ignite and bow rule.
public final class Spec100BurningArrowInUse {
    private Spec100BurningArrowInUse() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("g09b_burning_arrow", G09bBurningArrow::new);
        registry.register("g09b_burning_arrow_frame_time", G09bBurningArrowFrameTime::new);
    }

    // AC1-AC8 of spec 100, in one run.
    static class G09bBurningArrow extends BurningArrowScript {
        private static final int SIMULATED = 1000;
        // AC5: the updates the ignite is followed (the second picture is 5 s after the first).
        private static final int IGNITED_SHOT = 62;
        private static final int FOLLOW = IGNITED_SHOT + 5 * SECOND;
        private static final int WEAKER_AT = 2 * SECOND;
        private Item gloves;
        private Monster target;
        private SkillEffects effects;
        private double startX;
        private double startY;
        private final double[] mana = new double[2];
        // The shot being followed (update override): counts since the key press, the first positions of the arrow.
        private boolean tracking;
        private int ticks;
        private int pressTick;
        private int releaseTick = -1;
        private int hitTick = -1;
        private int stopTick = -1;
        private int endTick = -1;
        private int launchedBefore;
        private int hitsBefore;
        private int missesBefore;
        private int stoppedBefore;
        private double lifeBefore;
        private double playerLifeBefore;
        private int releaseFrame = -1;
        private int arrowsAtRelease;
        private final java.util.List<double[]> positions = new java.util.ArrayList<>();
        private final java.util.Set<String> crossed = new java.util.LinkedHashSet<>();
        private SkillStats shot;
        // AC2: the pictures are taken during the first armed shot, their notes written when it ends.
        private static final int SHOT_AFTER_RELEASE = 8;
        private boolean pictures;
        private String muzzleNote;
        private String shotNote;
        // AC5.
        private Monster rare;
        private Damage firstHit;
        private double lifeAfterHit;
        private double weakerTaken;
        private int lastBurning = -1;
        private int mostBurns;
        // AC6.
        private Monster victim;
        private long experienceBefore;
        private long experienceAtDeath;
        private int deathTick = -1;
        private int igniteTick;

        @Override
        protected String name() {
            return "g09b_burning_arrow";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            ticks++;
            if (tracking && game.getCurrentZone() != null) {
                track();
            }
            if (victim != null && deathTick < 0 && victim.isDead()) {
                deathTick = ticks;
                experienceAtDeath = player().getExperience();
            }
        }

        private void track() {
            ZoneScene zone = zone();
            if (releaseTick < 0 && zone.getCombat().getLog().getArrowsLaunched() > launchedBefore) {
                releaseTick = ticks;
                releaseFrame = player().getSprite(Creature.State.ATTACK).getCurrentFrame();
                arrowsAtRelease = effects.countArrows();
                if (pictures) {
                    // The flash at the bow, on the update the arrow leaves.
                    FrameCapture.request("g09b_burning_arrow_muzzle");
                    muzzleNote = f("AC2 shot g09b_burning_arrow_muzzle: the update of release; flash play live = %b "
                                    + "(%d particles), arrows in the air %d, sheet frame %d", effects.getLastMuzzleFlash() != null
                                    && !effects.getLastMuzzleFlash().isOver(), effects.getLastMuzzleFlash() == null ? 0
                                    : effects.getLastMuzzleFlash().countParticles(), arrowsAtRelease, releaseFrame);
                }
            }
            if (pictures && releaseTick >= 0 && ticks == releaseTick + SHOT_AFTER_RELEASE) {
                // Mid-shot: the arrow between her and the Drowned, the bow-shot sheet still playing.
                FrameCapture.request("g09b_burning_arrow_shot");
                double[] at = effects.getProjectilePositions().isEmpty() ? null : effects.getProjectilePositions().get(0);
                Player player = player();
                shotNote = f("AC2 shot g09b_burning_arrow_shot: %d updates after the release, state %s, bow shot = %b, "
                                + "sheet frame %d of %d; the arrow at %s, %.0f px from her feet, the Drowned %.0f px away "
                                + "(between them = %b); arrow particles live %d (art drawn = %s)", SHOT_AFTER_RELEASE,
                        player.getState(), player.isBowShot(), player.getSprite(Creature.State.ATTACK).getCurrentFrame(),
                        player.getSprite(Creature.State.ATTACK).getFrameCount(), xy(at), at == null ? 0
                                : Math.hypot(at[0] - player.getFeetX(), at[1] - player.getFeetY()), distance(target, player),
                        at != null && Math.hypot(at[0] - player.getFeetX(), at[1] - player.getFeetY())
                                < distance(target, player), effects.countArrowParticles(), effects.getLastArrowArt());
            }
            if (releaseTick >= 0 && endTick < 0) {
                for (double[] at : effects.getProjectilePositions()) {
                    if (positions.size() < 3) {
                        positions.add(at);
                    }
                    crossed.add(CollisionRules.kindName(CollisionRules.kindAt(zone.getInstance().getMap(), at[0], at[1])));
                }
            }
            if (hitTick < 0 && zone.getCombat().getLog().getArrowHits() > hitsBefore) {
                hitTick = ticks;
            }
            if (stopTick < 0 && effects.getStoppedByTerrain() > stoppedBefore) {
                stopTick = ticks;
            }
            if (releaseTick >= 0 && endTick < 0 && effects.countArrows() == 0) {
                endTick = ticks;
            }
        }

        // Steps: aim at the target, the key pressed (mana full first) and let go 2 updates later; the shot followed
        // until its arrow is gone.
        private void shoot(Runnable report) {
            // A press during a shot still playing would be lost: the key is pressed once she stands, and held until
            // the arrow leaves.
            thenWhen(() -> player().getState() != Creature.State.ATTACK, 3, () -> aimAt(target));
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                aimAt(target);
                player.setManaForTesting(player.getMaximumMana());
                mana[0] = player.getMana();
                launchedBefore = zone.getCombat().getLog().getArrowsLaunched();
                hitsBefore = zone.getCombat().getLog().getArrowHits();
                missesBefore = zone.getCombat().getLog().getArrowMisses();
                stoppedBefore = effects.getStoppedByTerrain();
                lifeBefore = target.getLife();
                playerLifeBefore = player.getLife();
                releaseTick = -1;
                hitTick = -1;
                stopTick = -1;
                endTick = -1;
                releaseFrame = -1;
                positions.clear();
                crossed.clear();
                pressTick = ticks;
                tracking = true;
                pressKey(game, arrowKey(), true);
            });
            thenWhen(() -> releaseTick >= 0, 1, () -> pressKey(game, arrowKey(), false));
            thenWhen(() -> endTick >= 0, 1, () -> {
                tracking = false;
                shot = zone().getCombat().getLastUseStats();
                mana[1] = player().getMana();
                report.run();
            });
        }

        @Override
        protected void script() {
            createCharacter(RANGER_NAME, CharacterClass.RANGER);
            thenWhen(() -> inArea(STRAND, 60), 10, this::setUp);
            unarmed();
            armed();
            then(1, this::simulated);
            followIgnite();
            then(1, this::stronger);
            igniteKill();
            water();
            cliff();
            flight400();
            // Two seconds for the last arrow's impact to play out before the end checks.
            then(2 * SECOND, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
            then(1, this::others);
        }

        // The bow taken from the beach into the bag; the gem in a green socket of gloves she wears (a skill comes from
        // a worn item's socket), so she has the skill without a bow.
        private void setUp() {
            ZoneScene zone = zone();
            Player player = player();
            effects = zone.getEffects();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            GroundItem ground = zone.getInstance().getGroundItems().get(0);
            zone.getInstance().removeGroundItemNow(ground);
            bow = ground.item();
            player.getInventory().add(bow);
            arrowGem = ItemGenerator.gem(GemType.BURNING_ARROW);
            momentumGem = ItemGenerator.gem(GemType.MOMENTUM);
            gloves = new Item(ItemBase.RAWHIDE_GLOVES);
            gloves.setSockets(java.util.List.of(SocketColour.GREEN), new boolean[0]);
            gloves.getSockets().get(0).setGem(arrowGem);
            // Worn without its level 3 requirement (test set-up; the gloves only carry the socket).
            player.getEquipment().equipUnchecked(EquipmentSlot.GLOVES, gloves);
            player.refreshSkills();
            game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
            startX = player.getFeetX();
            startY = player.getFeetY();
            target = standing(300, 1001, 1);
            game.getMouse().placeAt(AWAY.x, AWAY.y);
            note(f("setup: the beach's %s (%s) picked up into the bag (in the bag = %b, weapon slot empty = %b, weapon "
                                + "class %s); Burning Arrow (level %d) in the one green socket of Rawhide Gloves she wears "
                            + "(put on by code without their level 3 requirement: a skill comes from a worn item's socket) "
                            + "(skill on key %s: %b, gem enabled = %b); a standing Drowned %.0f px away",
                    bow.getName(), bow.getBase(), inBag(bow), player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null,
                    player.getWeaponClass(), arrowGem.getGemLevel(),
                    player.getSkillBar().getKeyName(slotOf(GemType.BURNING_ARROW)), skillOf(GemType.BURNING_ARROW) != null,
                    player.isGemEnabled(arrowGem), distance(target, player)));
            BurningArrowArt art = effects.getArrowArt();
            note(f("art: %s read (%d blocks); BurningArrowArt loaded %d time(s), %d pictures, warm-up %.1f ms; pictures "
                            + "missing %s", BurningArrowArt.PARTICLE_FILE, art.getGiven().size() + art.ungiven().size(),
                    BurningArrowArt.countLoads(), art.countPictures(), art.getWarmUpMillis(), art.getMissing()));
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("art: " + each.getKey().label() + ": " + each.getValue());
            }
            note("art: blocks in no moment " + art.ungiven().size() + "; burn round " + art.getBurnCycleUpdates()
                    + " updates (burning_debuff.ao's emitter_duration, started again while the ignite lasts). Not played "
                    + "(out of scope): burning_arrow_stuck.ao (the arrow stuck in the ground), burning_arrow_bounce.ao "
                    + "(T:projectiles r64 Bounce_AOFile), the Vaal version, pierce, fork and chain");
        }

        // AC1: the key with no bow.
        private void unarmed() {
            then(3, () -> {
                Player player = player();
                aimAt(target);
                player.setManaForTesting(player.getMaximumMana());
                mana[0] = player.getMana();
                launchedBefore = zone().getCombat().getLog().getArrowsLaunched();
                pressKey(game, arrowKey(), true);
            });
            then(2, () -> pressKey(game, arrowKey(), false));
            then(1, () -> FrameCapture.request("g09b_burning_arrow_unarmed"));
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                String line = zone.getClosedLine();
                note(f("AC1 shot g09b_burning_arrow_unarmed: no bow (weapon class %s), Burning Arrow's key pressed with "
                                + "a Drowned %.0f px away: middle line \"%s\" (\"Requires a Bow\" = %b; GemType.requiresLine(\"Bow\") "
                                + "built from T:activeskills r254 WeaponRestriction_ItemClassesKeys = Bow, the path of Shield "
                                + "Crush's \"%s\"); mana %.2f -> %.2f (equal = %b); arrows launched %d, in the air %d; "
                                + "attacking = %b", player.getWeaponClass(), distance(target, player), line,
                        "Requires a Bow".equals(line), GemType.REQUIRES_SHIELD, mana[0], player.getMana(),
                        mana[0] == player.getMana(), zone.getCombat().getLog().getArrowsLaunched() - launchedBefore, effects.countArrows(),
                        player.getState() == Creature.State.ATTACK));
                note("AC1 the same rule for the other classes' skills unchanged: Heavy Strike unarmed -> "
                        + GemType.HEAVY_STRIKE.unmetWeaponLine(player) + ", Fireball -> "
                        + GemType.FIREBALL.unmetWeaponLine(player) + ", Burning Arrow allows Bow = "
                        + GemType.BURNING_ARROW.allowsWeaponClass("Bow") + ", Wand = "
                        + GemType.BURNING_ARROW.allowsWeaponClass("Wand"));
            });
        }

        // AC2, AC3: the bow armed, a Drowned at 400 px, one shot followed.
        private void armed() {
            // The AC1 line gone first, so the shots show none.
            thenWhen(() -> zone().getClosedLine() == null, 1, () -> {
                gloves.getSockets().get(0).setGem(null);
                player().getEquipment().unequip(EquipmentSlot.GLOVES);
                armBow();
                zone().getInstance().removeMonstersNowIf(monster -> monster == target);
                target = standing(400, 1002, 1);
                Player player = player();
                Skill skill = skillOf(GemType.BURNING_ARROW);
                note(f("AC2 the Crude Bow equipped (weapon class %s, %s), Burning Arrow and Momentum Support in its "
                                + "linked sockets: skill \"%s\" on key %s, Momentum linked = %b; a standing Drowned %.0f px "
                                + "away", player.getWeaponClass(), kitAttack(player), skill.describeSupports(),
                        player.getSkillBar().getKeyName(slotOf(GemType.BURNING_ARROW)), skill.hasSupport(GemType.MOMENTUM),
                        distance(target, player)));
                String sheet = player.getCharacterClass().getBowShotSheet();
                note("AC2 bow-shot sheet: " + sheetSettings(sheet) + "; animation attack1_bow of hunter/rig.ast (the "
                        + "names considered, read with ast_tracks.py: attack1_bow, barrage_bow, channel_bow, puncture_bow, "
                        + "idle_bow, run_bow and the other *_bow tracks; attack1_bow is the plain bow attack, no fallback "
                        + "used); release on frame " + Player.BOW_RELEASE_FRAME + " at share "
                        + f("%.3f", Player.BOW_RELEASE_SHARE) + " of the shot (rig.amd attack1_bow: contact at "
                        + (int) Player.BOW_RELEASE_MILLIS + " of " + (int) Player.BOW_SHOT_MILLIS + " ms)");
                pictures = true;
            });
            shoot(this::reportShot);
        }

        private void reportShot() {
            pictures = false;
            note(muzzleNote);
            note(shotNote);
            Player player = player();
            Skill skill = skillOf(GemType.BURNING_ARROW);
            SkillStats plain = new ActiveSkill(arrowGem).computeStats(player);
            note(f("AC2 the update of release: %d updates after the key press (ZoneScene.release at the bow shot's "
                            + "share %.3f), the ATTACK sheet's frame then %d (bow shot playing = %b); arrows in the air at "
                            + "release %d (1 = %b)", releaseTick - pressTick, Player.BOW_RELEASE_SHARE, releaseFrame,
                    player.isBowShot(), arrowsAtRelease, arrowsAtRelease == 1));
            note(f("AC3 mana spent %.2f -> %.2f = %.2f; the use's cost %.2f (8 x 1.10 = 8.8: equal = %b), shown \"%s\"; "
                            + "without the support %.2f (8 = %b; T:grantedeffectsperlevel r18238 CostAmounts 8, Momentum "
                            + "T:grantedeffectsperlevel r51170 CostMultiplier 110). The cost is paid as the shot starts "
                            + "(the skill bar's one path for every skill), not at the release",
                    mana[0], mana[1], mana[0] - mana[1], shot.manaCost, Math.abs(shot.manaCost - 8.8) < 1e-9,
                    shot.costText(), plain.manaCost, plain.manaCost == 8));
            double with = 1000 / shot.usesPerSecond;
            double without = 1000 / plain.usesPerSecond;
            note(f("AC3 attack time of one shot: with Momentum %.1f ms (%d stacks, +%.0f%% per stack), without %.1f ms; "
                            + "714 / 0.70 = 1020 (T:weapontypes r229 Bow1 Speed 714, r18238 AttackSpeedMultiplier -30): "
                            + "without within 20 ms of 1020 = %b", with, shot.momentumStacks, shot.momentumSpeedPerStack,
                    without, Math.abs(without - 1020) <= 20));
            double[] first = positions.isEmpty() ? null : positions.get(0);
            double step = positions.size() < 2 ? 0 : Math.hypot(positions.get(1)[0] - first[0],
                    positions.get(1)[1] - first[1]);
            note(f("AC3 the arrow: first position seen %s (her feet %.1f,%.1f; drawn %.1f px up, at the bow's height: "
                            + "Player.getBowReleaseLift), %.1f px per update between the first two positions (speed "
                            + "SkillEffects.ARROW_SPEED %.0f = 18: %b), range %.0f px (ARROW_RANGE, the Fireball's 1100: %b; "
                            + "the build's numbers, unverified: T:projectiles r64 BurningArrow has ProjectileSpeed 3260, "
                            + "not read)", xy(first), player.getFeetX(), player.getFeetY(), player.getBowReleaseLift(), step,
                    SkillEffects.ARROW_SPEED, SkillEffects.ARROW_SPEED == 18 && Math.abs(step - 18) < 0.01,
                    SkillEffects.ARROW_RANGE, SkillEffects.ARROW_RANGE == 1100));
            note(f("AC3 the shot's end: hit %b, missed %b, the Drowned's life %.1f -> %.1f; tiles crossed %s; skill "
                            + "\"%s\"", hitTick >= 0, zone().getCombat().getLog().getArrowMisses() > missesBefore, lifeBefore, target.getLife(),
                    crossed, skill.describeSupports()));
        }

        // AC4 and AC5's share: 1 000 hits of the shot's numbers through the arrow's own hit path
        // (ZoneScene.arrowHitOnce: the evasion roll, then hitMonster), on a level 1 Drowned that cannot die.
        private void simulated() {
            ZoneScene zone = zone();
            Player player = player();
            Monster dummy = standing(200, 1003, 1);
            dummy.setMaximumLife(10000000);
            dummy.refillLife();
            double resistance = dummy.getResistances()[0];
            zone.getCombat().seedDamageRandom(100);
            zone.getCombat().forceAttackRolls(true);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            double physical = 0;
            int ignites = 0;
            for (int i = 0; i < SIMULATED; i++) {
                Damage hit = zone.getCombat().arrowHitOnce(dummy, shot);
                lowest = Math.min(lowest, hit.fire());
                highest = Math.max(highest, hit.fire());
                physical = Math.max(physical, Math.abs(hit.physical()));
                ignites += zone.getCombat().getLog().didLastHitIgnite() ? 1 : 0;
            }
            zone.getCombat().forceAttackRolls(null);
            int misses = 0;
            for (int i = 0; i < SIMULATED; i++) {
                misses += zone.getCombat().arrowHitOnce(dummy, shot) == null ? 1 : 0;
            }
            double bowMin = player.getExactAttackMinDamage();
            double bowMax = player.getExactAttackMaxDamage();
            double factor = GemType.BURNING_ARROW.getEffectiveness(1) / 100;
            double more = player.getStats().multiplier(Stat.PHYSICAL_DAMAGE);
            double formulaMin = bowMin * factor * more * (1 - resistance / 100);
            double formulaMax = bowMax * factor * more * (1 - resistance / 100);
            note(f("AC4 %d forced hits (seed 100) of the shot's numbers on a level %d Drowned: physical part at most "
                            + "%.6f (0 = %b), fire %.3f to %.3f; the shot's range %.4f to %.4f physical before its 100%% "
                            + "conversion (T:grantedeffectstatsets r2065 skill_physical_damage_%%_to_convert_to_fire 100)",
                    SIMULATED, dummy.getLevel(), physical, physical == 0, lowest, highest, shot.minPhysical,
                    shot.maxPhysical));
            note(f("AC4 formula: bow %.0f-%.0f (T:weapontypes r229 Bow1 DamageMin 5, DamageMax 13: equal = %b) x %.2f "
                            + "(T:grantedeffectstatsetsperlevel r18081 BaseMultiplier 18000 read as 100%% + 180%% = 280%%, "
                            + "unverified: equal = %b) x the player's physical damage multiplier %.4f, then the Drowned's "
                            + "fire resistance %.0f%% (T:monstervarieties r1219 -> T:monstertypes r97 ZombieStrand, "
                            + "Resistances Cold1 -> T:monsterresistances r2 FireNormal 0) = %.4f to %.4f; the shot's "
                            + "numbers equal it = %b; every hit inside it = %b (smallest %.3f, largest %.3f of 1 000 rolls)",
                    bowMin, bowMax, bowMin == 5 && bowMax == 13, factor, factor == 2.8, more, resistance, formulaMin,
                    formulaMax, Math.abs(shot.minPhysical * (1 - resistance / 100) - formulaMin) < 1e-9
                            && Math.abs(shot.maxPhysical * (1 - resistance / 100) - formulaMax) < 1e-9,
                    lowest >= formulaMin - 1e-9 && highest <= formulaMax + 1e-9, lowest, highest));
            double accuracy = player.getStats().get(Stat.ACCURACY);
            double chance = Defences.chanceToHit(accuracy, dummy.getEvasion());
            double measured = 100.0 * misses / SIMULATED;
            note(f("AC4 %d normal shots (rolled): %d missed = %.1f%%; R2 (Defences.chanceToHit): accuracy %.0f against "
                            + "evasion %.0f (67 at level 1 = %b) -> hit chance %.4f, miss share %.1f%%; within 3 points = %b",
                    SIMULATED, misses, measured, accuracy, dummy.getEvasion(), dummy.getEvasion() == 67, chance,
                    100 * (1 - chance), Math.abs(measured - 100 * (1 - chance)) <= 3));
            note(f("AC5 ignite share of the %d forced hits: %d = %.1f%% (25%%, T:grantedeffectstatsets r2065 "
                            + "base_chance_to_ignite_%% 25: within 5 points = %b)", SIMULATED, ignites,
                    100.0 * ignites / SIMULATED, Math.abs(100.0 * ignites / SIMULATED - 25) <= 5));
            zone.getInstance().removeMonstersNowIf(monster -> monster == dummy);
        }

        // AC5: one ignite followed on a rare level 5 Drowned 220 px away, then the picture 5 s later.
        private void followIgnite() {
            then(10, () -> {
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                // The first modifier roll with no energy shield (it would take the damage before the life), no extra
                // life (Fecund) and no fire resistance, so the life read is the ignite's work.
                int seed = 1;
                while (seed < 500) {
                    Monster probe = new StandingDrowned(0, 0, 1005, 5);
                    MonsterModifiers.give(probe, Rarity.RARE, new java.util.Random(seed));
                    if (probe.getMaximumEnergyShield() == 0 && !probe.getModifierNames().contains("Fecund")
                            && probe.getResistances()[0] == 0) {
                        break;
                    }
                    seed++;
                }
                rare = standing(220, 1005, 5);
                MonsterModifiers.give(rare, Rarity.RARE, new java.util.Random(seed));
                rare.refillLife();
                note(f("AC5 a rare level %d Drowned (modifier roll seed %d: %s; no energy shield = %b), life %.1f "
                                + "(42 x 1.08 x 4.90 = 222 in the spec), resistances %s, %.0f px away", rare.getLevel(),
                        seed, rare.getModifierNames(), rare.getMaximumEnergyShield() == 0, rare.getMaximumLife(),
                        java.util.Arrays.toString(rare.getResistances()), distance(rare, player())));
            });
            then(1, () -> {
                ZoneScene zone = zone();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forceIgniteRolls(true);
                firstHit = zone.getCombat().arrowHitOnce(rare, shot);
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forceIgniteRolls(null);
                lifeAfterHit = rare.getLife();
                double resistance = rare.getResistances()[0];
                note(f("AC5 the hit: fire %.3f (physical %.3f), taken after its fire resistance %.0f%%: %.3f; life "
                                + "%.1f -> %.1f; ignited = %b; ignite per second %.4f = 90%% of the hit's fire %.4f: equal = "
                                + "%b (W:Ignite base 90%%/s for 4 s, unverified); %.2f s left; burn plays %d",
                        firstHit.fire(), firstHit.physical(), resistance, firstHit.fire() * (1 - resistance / 100),
                        rare.getMaximumLife(), lifeAfterHit, rare.isIgnited(), rare.getIgniteBasePerSecond(),
                        0.9 * firstHit.fire(), Math.abs(rare.getIgniteBasePerSecond() - 0.9 * firstHit.fire()) < 1e-9,
                        rare.getIgniteSecondsLeft(), effects.countBurns()));
            });
            for (int update = 1; update <= FOLLOW; update++) {
                int at = update;
                then(1, () -> followed(at));
            }
        }

        private void followed(int update) {
            ZoneScene zone = zone();
            if (rare.isIgnited()) {
                lastBurning = update;
            }
            mostBurns = Math.max(mostBurns, effects.countBurns());
            if (update == IGNITED_SHOT) {
                FrameCapture.request("g09b_burning_arrow_ignited");
                note(f("AC5 shot g09b_burning_arrow_ignited (%.2f s after the hit): ignited = %b, %.2f s left, burn "
                                + "plays on monsters %d (art shown = %b, burn moment drawn = %b), floating numbers %d (the "
                                + "ignite's orange sum of its first second among them)", update / (double) SECOND,
                        rare.isIgnited(), rare.getIgniteSecondsLeft(), effects.countBurns(), BurningArrowArt.isShown(),
                        effects.getArrowArt().plays(BurningArrowArt.BURN), zone.getCombat().countDamageNumbers()));
            } else if (update == WEAKER_AT) {
                double before = rare.getIgniteBasePerSecond();
                double life = rare.getLife();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forceIgniteRolls(true);
                Damage weak = zone.getCombat().arrowHitOnce(rare, shot.withDamageTimes(0.25));
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forceIgniteRolls(null);
                weakerTaken = life - rare.getLife();
                note(f("AC5 a weaker hit at %.1f s (the shot's numbers x 0.25: fire %.3f, its ignite %.4f/s < %.4f/s): "
                                + "roll ignited = %b, weaker ignite ignored = %b; the first stays: %.4f/s (unchanged = %b), "
                                + "%.2f s left", update / (double) SECOND, weak.fire(), 0.9 * weak.fire(), before,
                        zone.getCombat().getLog().didLastHitIgnite(), !zone.getCombat().getLog().didLastIgniteTake(), rare.getIgniteBasePerSecond(),
                        rare.getIgniteBasePerSecond() == before, rare.getIgniteSecondsLeft()));
            } else if (update == 5 * SECOND) {
                double resistance = rare.getResistances()[0];
                double total = lifeAfterHit - rare.getLife() - weakerTaken;
                double expected = 3.6 * firstHit.fire() * (1 - resistance / 100);
                double ended = lastBurning / (double) SECOND;
                note(f("AC5 the ignite: burning until %.2f s after the hit (4 s +- 0.2 = %b), ignited now = %b; damage "
                                + "taken from it %.3f (life %.1f after the hit, %.1f now, minus the weaker hit's %.3f); 3.6 x "
                                + "the hit's %.3f = %.3f; within 5%% = %b (it is taken each update, shown summed once a "
                                + "second)", ended, Math.abs(ended - 4) <= 0.2, rare.isIgnited(), total, lifeAfterHit,
                        rare.getLife(), weakerTaken, firstHit.fire() * (1 - resistance / 100), expected,
                        Math.abs(total / expected - 1) <= 0.05));
            } else if (update == FOLLOW) {
                FrameCapture.request("g09b_burning_arrow_ignite_gone");
                note(f("AC5 shot g09b_burning_arrow_ignite_gone (5 s after g09b_burning_arrow_ignited): ignited = %b, "
                                + "burn plays %d, alive = %b (life %.1f); burn plays seen at once while followed: %d",
                        rare.isIgnited(), effects.countBurns(), !rare.isDead(), rare.getLife(), mostBurns));
            }
        }

        // AC5: a stronger ignite replaces a weaker one (a Drowned that cannot die, both through the arrow's hit path).
        private void stronger() {
            ZoneScene zone = zone();
            Monster drowned = standing(260, 1006, 1);
            drowned.setMaximumLife(100000);
            drowned.refillLife();
            zone.getCombat().forceAttackRolls(true);
            zone.getCombat().forceIgniteRolls(true);
            Damage weak = zone.getCombat().arrowHitOnce(drowned, shot.withDamageTimes(0.3));
            boolean weakTook = zone.getCombat().getLog().didLastIgniteTake();
            double weakPerSecond = drowned.getIgniteBasePerSecond();
            Damage strong = zone.getCombat().arrowHitOnce(drowned, shot);
            boolean strongTook = zone.getCombat().getLog().didLastIgniteTake();
            zone.getCombat().forceAttackRolls(null);
            zone.getCombat().forceIgniteRolls(null);
            note(f("AC5 a stronger one replaces it: a hit of fire %.3f ignites (took = %b, %.4f/s), then a hit of fire "
                            + "%.3f: took = %b, now %.4f/s (= 90%% of it: %b), %.2f s left (renewed to 4 = %b)",
                    weak.fire(), weakTook, weakPerSecond, strong.fire(), strongTook, drowned.getIgniteBasePerSecond(),
                    Math.abs(drowned.getIgniteBasePerSecond() - 0.9 * strong.fire()) < 1e-9,
                    drowned.getIgniteSecondsLeft(), Math.abs(drowned.getIgniteSecondsLeft() - 4) < 0.05));
            zone.getInstance().removeMonstersNowIf(monster -> monster == drowned || monster == rare);
        }

        // AC6: a Drowned killed by an ignite alone (no hit): its experience given once, its burn stopped.
        private void igniteKill() {
            then(1, () -> {
                victim = standing(200, 1007, 1);
                experienceBefore = player().getExperience();
                double perSecond = 0.9 * shot.maxPhysical;
                boolean took = victim.ignite(perSecond);
                igniteTick = ticks;
                note(f("AC6 a level 1 Drowned (life %.1f, experience %.1f) ignited with no hit: %.3f/s (90%% of the "
                                + "shot's largest hit), took = %b; the player's experience %d", victim.getLife(),
                        victim.getExperience(), perSecond, took, experienceBefore));
            });
            thenWhen(() -> deathTick >= 0, 2 * SECOND, () -> note(f("AC6 it died of the ignite %.2f s after it started; "
                            + "experience %d -> %d at its death (+%d)", (deathTick - igniteTick) / (double) SECOND,
                    experienceBefore, experienceAtDeath, experienceAtDeath - experienceBefore)));
            then(1, () -> {
                long now = player().getExperience();
                note(f("AC6 two seconds later: experience %d (given once: %b, gained > 0 = %b); the Drowned ignited = "
                                + "%b, dead = %b; burn plays on monsters %d (stopped burning = %b)", now,
                        now == experienceAtDeath, experienceAtDeath > experienceBefore, victim.isIgnited(),
                        victim.isDead(), effects.countBurns(), effects.countBurns() == 0 && !victim.isIgnited()));
                victim = null;
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            });
        }

        // AC7: over a run of water tiles to a Drowned 200 px past it.
        private void water() {
            final TileRun[] run = new TileRun[1];
            then(1, () -> {
                ZoneMap map = zone().getInstance().getMap();
                run[0] = findRun(map, ZoneMap.WATER, 4, 16, 3, 8);
                if (run[0] == null) {
                    note("AC7 water: no run of 4 water tiles between floor on " + map.getName());
                    target = standing(300, 1008, 1);
                    return;
                }
                placeAcross(map, run[0], 200, 1008);
                note(f("AC7 water: run on row %d, columns %d to %d (%d WATER tiles: shallow water, walked around, flown "
                                + "over: CollisionRules PROJECTILE blocks WATER = %b); the player on %s before it, the Drowned "
                                + "%.0f px away on %s", run[0].row(), run[0].column(), run[0].column() + run[0].length() - 1,
                        run[0].length(), CollisionRules.blocks(CollisionRules.Layer.PROJECTILE, ZoneMap.WATER),
                        kindUnder(player()), distance(target, player()), kindUnder(target)));
                zone().getCombat().forceAttackRolls(true);
            });
            shoot(() -> {
                note(f("AC7 water: tiles under the arrow %s; it hit the Drowned past the water = %b (life %.1f -> %.1f); "
                                + "stopped by terrain = %b; the player's life %.1f -> %.1f (not hit by her own arrow = %b; "
                                + "CollisionRules.hits(PLAYER, PLAYER) = %b)", crossed, hitTick >= 0, lifeBefore,
                        target.getLife(), stopTick >= 0, playerLifeBefore, player().getLife(),
                        player().getLife() == playerLifeBefore,
                        CollisionRules.hits(CollisionRules.Side.PLAYER, CollisionRules.Side.PLAYER)));
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            });
        }

        // AC7: into a cliff (rock tiles) with a Drowned 100 px past it.
        private void cliff() {
            final TileRun[] run = new TileRun[1];
            then(1, () -> {
                ZoneMap map = zone().getInstance().getMap();
                run[0] = findRun(map, ZoneMap.ROCK, 2, 16, 3, 5);
                if (run[0] == null) {
                    note("AC7 cliff: no run of 2 rock tiles between floor on " + map.getName());
                    target = standing(300, 1009, 1);
                    return;
                }
                placeAcross(map, run[0], 100, 1009);
                note(f("AC7 cliff: run on row %d, columns %d to %d (%d ROCK tiles); the Drowned %.0f px away behind it",
                        run[0].row(), run[0].column(), run[0].column() + run[0].length() - 1, run[0].length(),
                        distance(target, player())));
            });
            shoot(() -> {
                double[] end = effects.getLastEnd();
                note(f("AC7 cliff: tiles under the arrow %s; stopped by terrain = %b (SkillEffects stopped count +%d), "
                                + "ended at %s (%s); hits %d (no hit = %b), the Drowned's life %.1f -> %.1f",
                        crossed, stopTick >= 0, effects.getStoppedByTerrain() - stoppedBefore, xy(end),
                        end == null ? "-" : CollisionRules.kindName(CollisionRules.kindAt(zone().getInstance().getMap(),
                                end[0], end[1])), zone().getCombat().getLog().getArrowHits() - hitsBefore, hitTick < 0, lifeBefore,
                        target.getLife()));
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            });
        }

        // AC7: the flight to a Drowned 400 px away on open ground, counted in updates.
        private void flight400() {
            then(10, () -> {
                player().placeAt(startX, startY);
                paintGroundAround(zone(), player());
                target = standing(400, 1010, 1);
            });
            shoot(() -> {
                note(f("AC7 400 px: the Drowned %.0f px away; the arrow left %d updates after the key press and hit it "
                                + "%d updates later (400 / 18 = 22 +- 3 = %b; it stops at the Drowned's body, not its "
                                + "feet); hit = %b, life %.1f -> %.1f", distance(target, player()), releaseTick - pressTick,
                        hitTick - releaseTick, hitTick >= 0 && Math.abs(hitTick - releaseTick - 22) <= 3, hitTick >= 0,
                        lifeBefore, target.getLife()));
                zone().getCombat().forceAttackRolls(null);
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            });
        }

        // The player on the middle of the third floor tile before the run, facing it; the Drowned `past` px after it.
        private void placeAcross(ZoneMap map, TileRun run, double past, long seed) {
            int size = map.getTileSize();
            double y = (run.row() + 0.5) * size;
            double runStart = run.column() * size;
            double runEnd = (run.column() + run.length()) * size;
            Player player = player();
            player.placeAt(runStart - 2.5 * size, y);
            player.face(Engine.Facing.RIGHT);
            paintGroundAround(zone(), player);
            target = new StandingMonster(runEnd + past, y, seed);
            target.placeAt(runEnd + past, y);
            zone().prepare(target);
            zone().getInstance().addMonsterNow(target);
        }

        private String kindUnder(Creature creature) {
            return CollisionRules.kindName(CollisionRules.kindAt(zone().getInstance().getMap(), creature.getFeetX(),
                    creature.getFeetY()));
        }

        // AC8: a new Marauder's Heavy Strike and a new Witch's Fireball (their start weapons, the gem in the first
        // socket), and every class's start gem.
        private void others() {
            Player marauder = new Player(CharacterClass.MARAUDER, 0, 0);
            SkillStats heavy = startSkill(marauder, GemType.HEAVY_STRIKE);
            Damage heavyHit = heavy.rollHit(new java.util.Random(7));
            note(f("AC8 a new Marauder's Heavy Strike: mana %.2f, damage %.3f-%.3f physical, %.3f uses/s; one hit (seed "
                            + "7) %.3f; spec 028/099's values: mana 7, 14.265-19.021, 1.232 uses/s: equal = %b",
                    heavy.manaCost, heavy.minPhysical, heavy.maxPhysical, heavy.usesPerSecond, heavyHit.physical(),
                    heavy.manaCost == 7 && Math.abs(heavy.minPhysical - 14.265) < 0.001
                            && Math.abs(heavy.maxPhysical - 19.021) < 0.001 && Math.abs(heavy.usesPerSecond - 1.232) < 0.001));
            Player witch = new Player(CharacterClass.WITCH, 0, 0);
            SkillStats fireball = startSkill(witch, GemType.FIREBALL);
            Damage fireHit = fireball.rollHit(new java.util.Random(7));
            note(f("AC8 a new Witch's Fireball: mana %.2f, damage %.3f-%.3f fire, one hit (seed 7) %.3f; spec 083/098's "
                            + "values: mana 5, 9 to 14: equal = %b", fireball.manaCost, fireball.minFire, fireball.maxFire,
                    fireHit.fire(), fireball.manaCost == 5 && Math.abs(fireball.minFire - 9) < 0.05
                            && Math.abs(fireball.maxFire - 14) < 0.05));
            java.util.List<String> gems = new java.util.ArrayList<>();
            boolean all = true;
            for (CharacterClass each : CharacterClass.values()) {
                GemType gem = DyingExileScene.startGem(each);
                if (gem == null) {
                    gems.add(each.getDisplayName() + ": none");
                    continue;
                }
                gems.add(each.getDisplayName() + ": " + gem.getDisplayName() + " hasEffect " + gem.hasEffect());
                all &= gem.hasEffect();
            }
            note("AC8 the classes' start gems: " + gems + "; all have an effect = " + all);
            note(f("plays left at the end: Burning Arrow particles live %d, arrows in the air %d, burns %d (every play "
                            + "ended = %b; an impact emits %d updates, its emitters' longest emitter_duration, then fades)",
                    effects.countArrowParticles(), effects.countArrows(), effects.countBurns(),
                    effects.countArrowParticles() == 0 && effects.countArrows() == 0 && effects.countBurns() == 0,
                    effects.getArrowArt().getImpactUpdates()));
        }

        static SkillStats startSkill(Player player, GemType type) {
            Item weapon = StartingKit.startWeapon(player.getCharacterClass());
            weapon.getSockets().get(0).setGem(ItemGenerator.gem(type));
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, weapon);
            player.refreshSkills();
            for (Skill skill : player.getSkills()) {
                if (skill.getType() == type) {
                    return skill.computeStats(player);
                }
            }
            throw new IllegalStateException("no " + type + " skill");
        }
    }

    // AC10: 300 updates of the Ranger shooting Burning Arrow (the key held, Momentum linked) at five standing Drowned
    // (life 100 000, every hit forced to land and to ignite so several burn at once), the aim moving to the next one
    // every EVERY updates; frame times, loads and the largest number of live particles.
    static class G09bBurningArrowFrameTime extends BurningArrowScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int sheetsBefore;
        private int artLoadsBefore;
        private int launchedBefore;
        private int mostParticles;
        private int mostBurning;
        private int aimed;

        @Override
        protected String name() {
            return "g09b_burning_arrow_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(RANGER_NAME, CharacterClass.RANGER);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                GroundItem ground = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(ground);
                bow = ground.item();
                arrowGem = ItemGenerator.gem(GemType.BURNING_ARROW);
                momentumGem = ItemGenerator.gem(GemType.MOMENTUM);
                armBow();
            });
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                for (int i = 0; i < 5; i++) {
                    // Each on its own line from her (36 degrees apart), so each arrow reaches the one aimed at.
                    Monster drowned = standing(260 + i * 25, 1100 + i, 1, -72 + i * 36);
                    drowned.setMaximumLife(100000);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forceIgniteRolls(true);
                sheetsBefore = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                artLoadsBefore = BurningArrowArt.countLoads();
                launchedBefore = zone.getCombat().getLog().getArrowsLaunched();
                StringBuilder distances = new StringBuilder();
                for (Monster drowned : pack) {
                    distances.append(distances.length() == 0 ? "" : ", ").append(Math.round(distance(drowned, player)));
                }
                note("AC10 setup: the Crude Bow with Burning Arrow and Momentum Support (\""
                        + skillOf(GemType.BURNING_ARROW).describeSupports() + "\"), five standing Drowned (life 100 000) at "
                        + distances + " px; the key held, the aim on the next Drowned every " + EVERY + " updates, mana "
                        + "filled each time; every hit forced to land and ignite (test set-up). Sheets in memory before = "
                        + sheetsBefore + " (bow-shot sheet loaded = " + bowSheetLoaded() + "), BurningArrowArt loads "
                        + artLoadsBefore);
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                ZoneScene zone = zone();
                pressKey(game, arrowKey(), false);
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forceIgniteRolls(null);
                note(frameTimeSummary("AC10 " + RUN + " updates, the Ranger shooting Burning Arrow "
                        + (zone.getCombat().getLog().getArrowsLaunched() - launchedBefore) + " arrows (hits " + zone.getCombat().getLog().getArrowHits()
                        + "), at most " + mostBurning + " Drowned burning at once (three or more = " + (mostBurning >= 3)
                        + ")", frames));
                note(frameLimits("AC10", frames));
                int sheetsAfter = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                note("AC10 sheets in memory: before " + sheetsBefore + ", after " + sheetsAfter + " (equal = "
                        + (sheetsBefore == sheetsAfter) + "); BurningArrowArt loads before " + artLoadsBefore + ", after "
                        + BurningArrowArt.countLoads() + " (equal = " + (artLoadsBefore == BurningArrowArt.countLoads())
                        + "); the largest number of live Burning Arrow particles in one update: " + mostParticles
                        + " (no limit)");
            });
        }

        private void step(int update) {
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
            }
            SkillEffects effects = zone().getEffects();
            mostParticles = Math.max(mostParticles, effects.countArrowParticles());
            int burning = 0;
            for (Monster drowned : pack) {
                burning += drowned.isIgnited() ? 1 : 0;
            }
            mostBurning = Math.max(mostBurning, burning);
            if (update % EVERY == 0) {
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(aimed++ % pack.size()));
                if (update == 0) {
                    pressKey(game, arrowKey(), true);
                }
            }
            if (update == 200) {
                FrameCapture.request("g09b_burning_arrow_frame_time");
            }
        }

        private boolean bowSheetLoaded() {
            return ActorSprite.isLoaded(ActorSprite.sheetKey(CharacterClass.RANGER.getBowShotSheet(),
                    zone().getInstance().getMap().getAmbient()));
        }
    }
}
