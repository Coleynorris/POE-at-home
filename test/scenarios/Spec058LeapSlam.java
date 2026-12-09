package scenarios;

import Exile.combat.MovementSkills;
import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.Dash;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.ui.NpcTalkPanel;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.world.QuestFlags;
import Exile.ui.QuestRewardWindow;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 058-leap-slam:
// Leap Slam jumps the player to the clicked point and slams the ground there.
public final class Spec058LeapSlam {
    private Spec058LeapSlam() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("leap_slam_numbers", LeapSlamNumbers::new);
        registry.register("leap_slam_use", LeapSlamUse::new);
    }

    // AC1, AC4 (damage), AC5, AC8 on players made for the numbers and through the reward window,
    // the melee blows in the air (Scope 1), then the gem's tooltip in the open inventory (AC6).
    static class LeapSlamNumbers extends LeapScript {
        private static final int[] PLAYER_LEVELS = {10, 13, 17, 21, 25, 29};
        private static final int[] MANA = {6, 6, 7, 7, 7, 7};
        private static final int[] BASE_MULTIPLIER = {3640, 4250, 4920, 5620, 6340, 7100};
        private static final int[] STUN = {20, 21, 22, 23, 24, 25};

        @Override
        protected String name() {
            return "leap_slam_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(10);
                levels();
                damage();
                airBlows();
                refusals();
                reward();
            });
            then(1, () -> {
                put(leapGem, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> {
                FrameCapture.request("leap_slam_tooltip");
                note("AC6 leap_slam_tooltip: " + gem(leapGem) + ", player level " + player.getLevel() + ", main hand "
                        + player.getWeaponClass() + ", mouse on the gem = " + (panel.itemAt(game.getMouse().getX(),
                        game.getMouse().getY()) == leapGem) + "; tooltip lines: " + ItemTooltip.textOf(leapGem, player)
                        + "; red lines: " + ItemTooltip.warningsOf(leapGem, player));
                note("AC6 GemType.describe(1) lines: " + GemType.LEAP_SLAM.describe(1) + "; tag line \""
                        + GemType.LEAP_SLAM.tagLine() + "\"");
            });
            then(1, () -> {
                bag.remove(leapGem);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
        }

        // AC1: the numbers of gem levels 1 to 6 against the table rows, and the constants.
        private void levels() {
            GemType type = GemType.LEAP_SLAM;
            note("AC1 Leap Slam: tags \"" + type.tagLine() + "\" (T:gemeffects r13 GemTags strength, grants_active_skill, "
                    + "attack, area, melee, movement, travel, slam), skill types " + type.getTags() + " (T:activeskills r24 "
                    + "ActiveSkillTypes: Attack, Area, Melee, Movement, Travel, Slam, Totemable; Totemable only listed), "
                    + "colour " + type.getColour() + ", movement skill = " + type.isMovement() + ", jump = " + type.isJump()
                    + ", experience type " + GemLevels.experienceType(type) + " (T:skillgems r5 SkillGemLeapSlam "
                    + "ItemExperienceType GemProgression10: " + "GemProgression10".equals(GemLevels.experienceType(type))
                    + "; T:itemexperienceperlevel r60-r65 " + GemLevels.experienceTable(type) + "), last level "
                    + GemLevels.lastLevel(type) + ", gem picture poe/gems/" + type.getPicture() + ".png (Art/2DItems/Gems/"
                    + "LeapSlam.dds: gem and ornament laid together, as the other gems), skill picture poe/skills/"
                    + type.getPicture() + ".png (Art/2DArt/SkillIcons/iconleapslam.dds as dumped)");
            boolean all = true;
            for (int level = 1; level <= 6; level++) {
                int i = level - 1;
                // The table's value back from the effectiveness the code reads (100% + value / 100).
                int baseMultiplier = (int) Math.round((type.getEffectiveness(level) - 100) * 100);
                boolean equal = type.getPlayerLevelFor(level) == PLAYER_LEVELS[i] && type.getManaCost(level) == MANA[i]
                        && baseMultiplier == BASE_MULTIPLIER[i] && type.getFullLifeStunBonus(level) == STUN[i]
                        && type.getCooldownMillis(level) == 0;
                all &= equal;
                note(String.format(java.util.Locale.ROOT, "AC1 level %d: player level %d / mana %d / BaseMultiplier %d "
                                + "(damage effectiveness %.1f%%, read as Ground Slam's 3230 = 132.3%%) / stun duration vs "
                                + "full-life enemies +%d%% (expected %d/%d/%d/+%d): equal = %b (T:grantedeffectsperlevel r%d, "
                                + "T:grantedeffectstatsetsperlevel r%d)", level, type.getPlayerLevelFor(level),
                        type.getManaCost(level), baseMultiplier, type.getEffectiveness(level),
                        type.getFullLifeStunBonus(level), PLAYER_LEVELS[i], MANA[i], BASE_MULTIPLIER[i], STUN[i], equal,
                        1591 + level, 1575 + level));
            }
            note("AC1 all six levels equal = " + all);
            GemLevels.CooldownRow cooldown = GemLevels.cooldown(type, 1);
            note(String.format(java.util.Locale.ROOT, "AC1 cooldown %d ms, stored uses %d (T:grantedeffectsperlevel r1592 "
                            + "Cooldown 0, StoredUses 0: no cooldown line in gem_levels.txt; CooldownGroup 36 is only stored "
                            + "there); cast time %d ms (T:grantedeffects r113 CastTime 1400; the tooltip's Attack Time, not "
                            + "used by the jump) and +%d ms weapon attack time (additional_weapon_base_attack_time_ms, "
                            + "T:grantedeffectstatsets r113; only logged); slam radius %d units (active_skill_base_area_of_"
                            + "effect_radius, same row) = %.1f px at %.1f px per unit -> %.0f px used; jump from %.0f px "
                            + "(leap_slam_minimum_distance exists, T:stats r11812, its value is not in the rows read: "
                            + "unverified) to %.0f px (%d units, unverified, as Shield Charge); jump duration %d ms = %d "
                            + "updates whatever the length (unverified); arc up to %.0f px; knock back to %.0f px past the "
                            + "radius; push out to %.0f px; landing moved back at least %.0f px (all unverified, spec 058)",
                    type.getCooldownMillis(1), cooldown == null ? 0 : cooldown.storedUses(), GemType.LEAP_CAST_TIME_MILLIS,
                    GemType.LEAP_EXTRA_ATTACK_TIME_MILLIS, GemType.LEAP_RADIUS_UNITS,
                    GemType.LEAP_RADIUS_UNITS * Player.PIXELS_PER_UNIT, Player.PIXELS_PER_UNIT, GemType.LEAP_RADIUS,
                    GemType.LEAP_SHORTEST, GemType.LEAP_LONGEST, GemType.LEAP_LONGEST_UNITS, GemType.LEAP_MILLIS,
                    MovementSkills.LEAP_UPDATES, GemType.LEAP_ARC, GemType.LEAP_KNOCKBACK_PAST, GemType.LEAP_PUSH_OUT,
                    GemType.LEAP_LANDING_BACK));
            note("AC1 the spec reads BaseMultiplier 3640 as 364% (x3.64); the code reads every attack's value as Ground "
                    + "Slam's (100% + 3640 / 100 = 136.4%), which is what poedb.tw/us/Leap_Slam shows for level 1 "
                    + "(\"Attack Damage: 136% of base\"; table 136.4%, 142.5%, 149.2%, 156.2%, 163.4%, 171% for levels "
                    + "1-6): 136.4% is used");
            note("AC1 supports that fit its tags: Faster Attacks " + GemType.FASTER_ATTACKS.supports(type.getTags())
                    + ", Added Fire Damage " + GemType.ADDED_FIRE_DAMAGE.supports(type.getTags()) + ", Increased Area of "
                    + "Effect " + GemType.INCREASED_AREA_OF_EFFECT.supports(type.getTags()) + ", Ruthless (slam) "
                    + GemType.RUTHLESS.supports(type.getTags()) + ", Chance to Bleed "
                    + GemType.CHANCE_TO_BLEED.supports(type.getTags()) + ", Momentum " + GemType.MOMENTUM.supports(type.getTags())
                    + ", Lifetap " + GemType.LIFETAP.supports(type.getTags()) + ", Melee Splash (strikes only) "
                    + GemType.MELEE_SPLASH.supports(type.getTags()) + ", Ancestral Call (strikes only) "
                    + GemType.ANCESTRAL_CALL.supports(type.getTags()));
            Item supported = ItemGenerator.gem(GemType.LEAP_SLAM);
            Player who = leapPlayer(supported, new Item(ItemBase.DRIFTWOOD_CLUB), null, 10);
            Item ruthless = ItemGenerator.gem(GemType.RUTHLESS);
            Item vest = who.getEquipment().get(EquipmentSlot.BODY_ARMOUR);
            vest.getSockets().get(1).setGem(ruthless);
            who.refreshSkills();
            Skill skill = skillOfGem(who, supported);
            note(String.format(java.util.Locale.ROOT, "AC1 linked to Ruthless (a Slam support, x%d%%): mana cost %.2f -> "
                            + "shown %d (6 x 1.2 = 7.2, rounded as every skill's cost); supports \"%s\"",
                    GemType.RUTHLESS.getCostMultiplier(), skill.computeStats(who).manaCost,
                    skill.computeStats(who).shownManaCost(), skill.describeSupports()));
        }

        // AC4: one hit's damage on a fixed target (a standing Drowned with no armour) at gem levels 1 and 6.
        private void damage() {
            Item gem = ItemGenerator.gem(GemType.LEAP_SLAM);
            Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
            Player who = leapPlayer(gem, club, null, 10);
            double clubMin = who.getExactAttackMinDamage();
            double clubMax = who.getExactAttackMaxDamage();
            double multiplier = who.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            Monster target = addDrowned(player.getFeetX() + 3000, player.getFeetY(), 5800, 1000000);
            target.setArmour(0);
            for (int level : new int[]{1, 6}) {
                gem.setGemLevelAndExperience(level, 0);
                who.refreshSkills();
                SkillStats stats = skillOfGem(who, gem).computeStats(who);
                double times = GemType.LEAP_SLAM.getEffectiveness(level) / 100;
                java.util.Random random = new java.util.Random(58);
                double low = Double.MAX_VALUE;
                double high = 0;
                for (int i = 0; i < 200; i++) {
                    double before = target.getLife();
                    zone.getCombat().hitOnce(target, stats);
                    double lost = before - target.getLife();
                    low = Math.min(low, lost);
                    high = Math.max(high, lost);
                }
                double expectedMin = clubMin * times;
                double expectedMax = clubMax * times;
                note(String.format(java.util.Locale.ROOT, "AC4 gem level %d: %s %s damage x %.3f (effectiveness %.1f%%) = "
                                + "%s before the player's own melee physical multiplier (%.4f, %.0f Strength); the skill's "
                                + "range %s (= %s x %.4f: %b); 200 hits on a fixed target with no armour lost %s life "
                                + "(inside the range = %b). The spec's x%.2f would make %s", level, club.getName(),
                        range(clubMin, clubMax), times, GemType.LEAP_SLAM.getEffectiveness(level),
                        range(expectedMin, expectedMax), multiplier, who.getStats().get(Stat.STRENGTH),
                        range(stats.minPhysical, stats.maxPhysical), range(expectedMin, expectedMax), multiplier,
                        Math.abs(stats.minPhysical - expectedMin * multiplier) < 0.01
                                && Math.abs(stats.maxPhysical - expectedMax * multiplier) < 0.01,
                        range(low, high), low >= stats.minPhysical - 0.01 && high <= stats.maxPhysical + 0.01,
                        level == 1 ? 3.64 : 7.10, range(clubMin * (level == 1 ? 3.64 : 7.10),
                                clubMax * (level == 1 ? 3.64 : 7.10))));
            }
            zone.getInstance().removeMonsterNow(target);
        }

        // Scope 1: a Drowned's melee blows at a player standing, then at one in the air.
        private void airBlows() {
            Item gem = ItemGenerator.gem(GemType.LEAP_SLAM);
            Player who = leapPlayer(gem, new Item(ItemBase.DRIFTWOOD_CLUB), null, 10);
            who.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 2000, "leap slam test"));
            who.respawn(0, 0);
            Monster drowned = new StandingMonster(30, 0, 5810);
            zone.prepare(drowned);
            drowned.face(Engine.Facing.LEFT);
            double before = who.getLife();
            for (int i = 0; i < 10; i++) {
                drowned.landBlow(who, -30, 0, 30);
            }
            double lostStanding = before - who.getLife();
            who.respawn(0, 0);
            who.startDash(Dash.jump(0, 0, 400, 0, 400, MovementSkills.LEAP_UPDATES, GemType.LEAP_ARC));
            before = who.getLife();
            for (int i = 0; i < 10; i++) {
                drowned.landBlow(who, -30, 0, 30);
            }
            note(String.format(java.util.Locale.ROOT, "Scope 1 (reference F6, unverified reading): 10 melee blows of a "
                            + "Drowned in reach at a standing player took %.1f life; 10 at a player in the air (in the "
                            + "air = %b) took %.1f life, blows passed in the air %d: not hit by melee in the air = %b "
                            + "(spits and other projectiles still hit; a hit in the air can't flinch the player)",
                    lostStanding, who.isInTheAir(), before - who.getLife(), who.getBlowsPassedInTheAir(),
                    before == who.getLife() && who.getBlowsPassedInTheAir() == 10));
        }

        // AC5: the refusals on players made for them.
        private void refusals() {
            Item bareGem = ItemGenerator.gem(GemType.LEAP_SLAM);
            Player bare = leapPlayer(bareGem, null, null, 10);
            double mana = bare.getMana();
            String line = GemType.LEAP_SLAM.unmetWeaponLine(bare);
            note(String.format(java.util.Locale.ROOT, "AC5 no weapon (main hand %s): the skill's refusal line \"%s\" "
                            + "(needs a weapon = %b, Ground Slam's refusal: GemType.unmetWeaponLine, checked by "
                            + "ZoneScene.useSkillFromBar before anything is spent): mana %.0f -> %.0f (unchanged = %b), in "
                            + "the air = %b", bare.getWeaponClass(), line, GemType.REQUIRES_LEAP_WEAPON.equals(line), mana,
                    bare.getMana(), mana == bare.getMana(), bare.isInTheAir()));
            Item shieldGem = ItemGenerator.gem(GemType.LEAP_SLAM);
            Player shielded = leapPlayer(shieldGem, null, new Item(ItemBase.SPLINTERED_TOWER_SHIELD), 10);
            line = GemType.LEAP_SLAM.unmetWeaponLine(shielded);
            note(String.format(java.util.Locale.ROOT, "AC5 a shield only (%s in the off hand, main hand %s): refusal "
                            + "line \"%s\" (refused the same way = %b); with a Driftwood Club (%s): %s",
                    shielded.getShield() == null ? "none" : shielded.getShield().getName(), shielded.getWeaponClass(), line,
                    GemType.REQUIRES_LEAP_WEAPON.equals(line), new Item(ItemBase.DRIFTWOOD_CLUB).getBase().name(),
                    GemType.LEAP_SLAM.unmetWeaponLine(leapPlayer(ItemGenerator.gem(GemType.LEAP_SLAM),
                            new Item(ItemBase.DRIFTWOOD_CLUB), null, 10))));
            Item lowGem = ItemGenerator.gem(GemType.LEAP_SLAM);
            Player low = leapPlayer(lowGem, new Item(ItemBase.DRIFTWOOD_CLUB), null, 9);
            mana = low.getMana();
            Player.SkillUse refused = use(low, lowGem);
            note(String.format(java.util.Locale.ROOT, "AC5 level too low: player level %d with the level 1 gem (needs %d; "
                            + "unmet: %s): use -> %s (level too low = %b), mana %.0f -> %.0f (unchanged = %b)",
                    low.getLevel(), GemType.LEAP_SLAM.getPlayerLevelFor(1), Requirements.of(lowGem).unmet(low), refused,
                    refused == Player.SkillUse.GEM_DISABLED, mana, low.getMana(), mana == low.getMana()));
            Item poorGem = ItemGenerator.gem(GemType.LEAP_SLAM);
            Player poor = leapPlayer(poorGem, new Item(ItemBase.DRIFTWOOD_CLUB), null, 10);
            poor.spendMana(poor.getMana() - 5);
            mana = poor.getMana();
            Player.SkillUse broke = use(poor, poorGem);
            note(String.format(java.util.Locale.ROOT, "AC5 not enough mana (%.0f of 6): use -> %s (refused = %b), mana "
                            + "after %.0f, in the air = %b, at (%.1f, %.1f) (no movement = %b)", mana, broke,
                    broke == Player.SkillUse.NO_MANA, poor.getMana(), poor.isInTheAir(), poor.getFeetX(), poor.getFeetY(),
                    !poor.isDashing() && poor.getFeetX() == 0 && poor.getFeetY() == 0));
            Item airGem = ItemGenerator.gem(GemType.LEAP_SLAM);
            Player flying = leapPlayer(airGem, new Item(ItemBase.DRIFTWOOD_CLUB), null, 10);
            flying.startDash(Dash.jump(0, 0, 400, 0, 400, MovementSkills.LEAP_UPDATES, GemType.LEAP_ARC));
            mana = flying.getMana();
            Player.SkillUse again = use(flying, airGem);
            note(String.format(java.util.Locale.ROOT, "AC5 a use while already in the air (in the air = %b, can act = "
                            + "%b): use -> %s (refused = %b), mana %.0f -> %.0f (unchanged = %b); in play the skill keys "
                            + "are not read at all while the player can't act (leap_slam_use)", flying.isInTheAir(),
                    flying.canAct(), again, again == Player.SkillUse.BUSY, mana, flying.getMana(), mana == flying.getMana()));
        }

        // AC8: The Caged Brute's reward from Tarkleigh (a1q2) taken through the reward window; the gem
        // goes into a Driftwood Club of a level 10 Marauder.
        private void reward() {
            QuestFlags flags = game.getQuestFlags();
            java.util.Set<String> kept = new java.util.TreeSet<>(flags.getFlags());
            NpcTalkPanel talk = zone.getTalkPanel();
            java.util.List<String> before = game.visibleOptionTitles(TARKLEIGH);
            flags.set("a1q2-KilledBrutus");
            java.util.List<String> killed = game.visibleOptionTitles(TARKLEIGH);
            boolean opened = talk.openReward("a1q2");
            QuestRewardWindow window = talk.getReward();
            int at = -1;
            StringBuilder cells = new StringBuilder();
            for (int i = 0; window != null && i < window.getCells().size(); i++) {
                QuestRewardWindow.Cell cell = window.getCells().get(i);
                cells.append(i == 0 ? "" : ", ").append(cell.getName()).append(cell.isAvailable() ? " (available)"
                        : " (not built)").append(" T:questrewards r").append(cell.getOffered().reward().row());
                at = cell.getOffered().gem() == GemType.LEAP_SLAM ? i : at;
            }
            QuestRewardWindow.Result result = window == null || at < 0 ? null : window.take(at);
            Item got = window == null ? null : window.getLastTaken();
            boolean inBag = false;
            for (Inventory.Placed placed : bag.getItems()) {
                inBag |= placed.item() == got;
            }
            note("AC8 Tarkleigh's options before " + before + ", with a1q2-KilledBrutus set " + killed + " (\"Brutus "
                    + "Reward\" shown = " + killed.contains("Brutus Reward") + "); the a1q2 window opened = " + opened
                    + ", it offers the Marauder " + cells + "; offers Leap Slam = " + (at >= 0) + " (T:questrewards r158 "
                    + "for Str/Str); take -> " + result + ", taken = " + (result == QuestRewardWindow.Result.TAKEN)
                    + ", item \"" + (got == null ? "none" : got.getName()) + "\" level " + (got == null ? 0 : got.getGemLevel())
                    + " in the inventory = " + inBag + ", flag a1q2-QuestRewardTaken set = " + flags.has("a1q2-QuestRewardTaken"));
            if (got != null) {
                bag.remove(got);
                Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
                club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
                club.getSockets().get(0).setGem(got);
                Player who = new Player(CharacterClass.MARAUDER, 0, 0);
                who.load();
                who.setLevel(10);
                who.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
                who.refreshSkills();
                who.respawn(0, 0);
                who.getSkillBar().refresh(who.getSkills());
                int slot = -1;
                for (int s = 0; s < SkillBar.SLOTS; s++) {
                    Skill skill = who.getSkillBar().skillIn(s, who.getSkills());
                    if (skill != null && skill.getGem() == got) {
                        slot = s;
                    }
                }
                double mana = who.getMana();
                Player.SkillUse used = use(who, got);
                note(String.format(java.util.Locale.ROOT, "AC8 the reward gem socketed in a Driftwood Club (%s) of a level 10 "
                                + "Marauder: socketed = %b, skill made = %b, on the skill bar in slot %d, enabled = %b, "
                                + "weapon refusal line %s; a use -> %s, mana spent %.0f", who.getWeaponClass(),
                        club.getSockets().get(0).getGem() == got, skillOfGem(who, got) != null, slot,
                        who.isGemEnabled(got), GemType.LEAP_SLAM.unmetWeaponLine(who), used, mana - who.getMana()));
            }
            talk.close();
            flags.clearAll();
            for (String flag : kept) {
                flags.set(flag);
            }
        }
    }

    // AC2, AC3, AC4, AC7, AC9 in The Twilight Strand: the Marauder at level 10 with the kit's Driftwood
    // Club (Heavy Strike in it) and Leap Slam (Plate Vest) on the skill bar.
    static class LeapSlamUse extends LeapScript {
        private static final double LIFE = 400;
        private static final double MAIN_DISTANCE = 400;
        private static final int SPEED_JUMPS = 5;
        private static final int LAND_SHOT_AFTER = 16;
        // The Drowned in a line on the way (px along the jump, px to the side), all further than the
        // slam's radius from the landing point; the one 50 px from the landing point, the one 200 px
        // from it, and the one right under it.
        private static final double[][] LINE = {{150, 0}, {205, 6}, {260, -6}};
        private static final double[] NEAR = {MAIN_DISTANCE, 50};
        private static final double[] FAR = {MAIN_DISTANCE, -200};
        private static final double[] UNDER = {MAIN_DISTANCE + 8, 0};
        private int phase;
        private int tick;
        private int releaseAt = -1;
        private int releaseKey;
        private int key;
        private int heavyKey;
        private double turn;
        private double standX;
        private double standY;
        private double cursorX;
        private double cursorY;
        private double fromX;
        private double fromY;
        private double manaBefore;
        private double manaAtStart;
        private int startedAt;
        private int pressedAt = -1;
        private int endedAt = -1;
        private int phaseAt;
        private PlayerCombat.Leap seen;
        private PlayerCombat.Leap watched;
        private boolean airShot;
        private int clicksBefore;
        private int clickReleaseAt = -1;
        private int swingsBefore;
        private double manaBeforeKey;
        private Creature.State middleState;
        private boolean keyDuringJump;
        private int refusedBefore;
        private double[] over;
        private double[] rock;
        private final java.util.List<Monster> line = new java.util.ArrayList<>();
        private Monster near;
        private Monster far;
        private Monster under;
        private int nearStunUpdates;
        private boolean nearStunCounting;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private int speedJumps;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private String slowest = "";

        @Override
        protected String name() {
            return "leap_slam_use";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(10);
                zone.getCombat().forceAttackRolls(true);
                wearVigilant(player, leapGem, null, null);
                placeForTheRun();
                buildMonsters();
                key = keyOf(GemType.LEAP_SLAM);
                heavyKey = keyOf(GemType.HEAVY_STRIKE);
                aimAt(MAIN_DISTANCE, turn);
                note(String.format(java.util.Locale.ROOT, "setup: Marauder level %d (life %.0f, mana %.0f), %s (%s) in the "
                                + "main hand, %s in a Plate Vest; skill bar: Heavy Strike in slot %d, Leap Slam in slot %d "
                                + "(key %s), enabled = %b; the player at (%.0f, %.0f), the jump's line at %.0f degrees; "
                                + "every attack roll forced to hit; the cursor %.0f px ahead at (%.0f, %.0f); %s",
                        player.getLevel(), player.getLife(), player.getMana(), club.getName(), player.getWeaponClass(),
                        gem(leapGem), slotOf(GemType.HEAVY_STRIKE), slotOf(GemType.LEAP_SLAM),
                        player.getSkillBar().getKeyName(slotOf(GemType.LEAP_SLAM)), player.isGemEnabled(leapGem),
                        standX, standY, Math.toDegrees(turn), MAIN_DISTANCE, cursorX, cursorY, monsterPlaces()));
            });
            then(20, () -> aimAt(MAIN_DISTANCE, turn));
            then(2, () -> {
                FrameCapture.request("leap_slam_use_ready");
                note(String.format(java.util.Locale.ROOT, "AC7 leap_slam_use_ready: the player at (%.1f, %.1f) with the %s, "
                                + "state %s, the cursor %.0f px away at (%.0f, %.0f), three Drowned between (%s)",
                        player.getFeetX(), player.getFeetY(), club.getName(), player.getState(),
                        Math.hypot(cursorX - player.getFeetX(), cursorY - player.getFeetY()), cursorX, cursorY,
                        lineLives()));
            });
            then(1, () -> {
                phase = 1;
                press(key);
            });
            // The rest follows the updates (everyUpdate) and stops the game itself.
            then(100000, () -> {
            });
        }

        // A spot of open sand where the whole set-up fits (the line, the monsters, the knock backs),
        // with the jump's line nearly level on the screen.
        private void placeForTheRun() {
            java.util.List<double[]> offsets = new java.util.ArrayList<>();
            for (double along = -40; along <= 580; along += 30) {
                for (double side : new double[]{-210, -100, 0, 100, 210}) {
                    offsets.add(new double[]{along, side});
                }
            }
            double[][] starts = {{0, 0}, {260, 120}, {-300, 200}, {300, -200}, {0, 400}, {-500, -150}, {500, 300},
                    {-700, 300}, {700, -100}, {0, -400}, {900, 200}, {-900, 0}};
            double[] turns = {0, Math.PI, Math.PI / 18, -Math.PI / 18, Math.PI - Math.PI / 18, Math.PI + Math.PI / 18,
                    Math.PI / 9, -Math.PI / 9, Math.PI - Math.PI / 9, Math.PI + Math.PI / 9};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            boolean found = false;
            search:
            for (double[] start : starts) {
                double x = startX + start[0];
                double y = startY + start[1];
                if (!zone.isOpenGround(x, y)) {
                    continue;
                }
                player.respawn(x, y);
                for (double candidate : turns) {
                    boolean open = true;
                    for (double[] offset : offsets) {
                        double[] at = turned(offset, candidate);
                        open &= zone.isOpenGround(at[0], at[1]);
                    }
                    if (open) {
                        turn = candidate;
                        found = true;
                        break search;
                    }
                }
            }
            if (!found) {
                note("setup: no open spot found for the whole set-up  <-- WRONG");
            }
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        private void buildMonsters() {
            for (int i = 0; i < LINE.length; i++) {
                line.add(addDrowned(turned(LINE[i], turn)[0], turned(LINE[i], turn)[1], 5820 + i, LIFE));
            }
            near = addDrowned(turned(NEAR, turn)[0], turned(NEAR, turn)[1], 5830, LIFE);
            far = addDrowned(turned(FAR, turn)[0], turned(FAR, turn)[1], 5831, LIFE);
            under = addDrowned(turned(UNDER, turn)[0], turned(UNDER, turn)[1], 5832, LIFE);
        }

        private String monsterPlaces() {
            StringBuilder text = new StringBuilder("standing Drowned (life " + (int) LIFE + "): ");
            for (int i = 0; i < line.size(); i++) {
                text.append("line ").append(i + 1).append(' ').append(alongAndSide(line.get(i))).append(String.format(
                        java.util.Locale.ROOT, " (%.0f px from the landing point); ", fromLanding(line.get(i))));
            }
            text.append("near ").append(alongAndSide(near)).append(String.format(java.util.Locale.ROOT, " (%.0f px from "
                    + "the landing point); far ", fromLanding(near))).append(alongAndSide(far))
                    .append(String.format(java.util.Locale.ROOT, " (%.0f px); under the landing point ", fromLanding(far)))
                    .append(alongAndSide(under)).append(String.format(java.util.Locale.ROOT, " (%.0f px)", fromLanding(under)));
            return text.toString();
        }

        // How far a monster stands from the main jump's landing point (the cursor 400 px ahead).
        private double fromLanding(Monster monster) {
            double[] landing = turnedFrom(standX, standY, MAIN_DISTANCE, 0);
            return Math.hypot(monster.getFeetX() - landing[0], monster.getFeetY() - landing[1]);
        }

        private double[] turnedFrom(double x, double y, double along, double side) {
            return new double[]{x + along * Math.cos(turn) - side * Math.sin(turn),
                    y + along * Math.sin(turn) + side * Math.cos(turn)};
        }

        private String alongAndSide(Monster monster) {
            double dx = monster.getFeetX() - standX;
            double dy = monster.getFeetY() - standY;
            return String.format(java.util.Locale.ROOT, "%.0f px along, %.0f px aside", dx * Math.cos(turn)
                    + dy * Math.sin(turn), -dx * Math.sin(turn) + dy * Math.cos(turn));
        }

        private String lineLives() {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < line.size(); i++) {
                text.append(i == 0 ? "" : ", ").append("line ").append(i + 1).append(" life ")
                        .append(f2(line.get(i).getLife()));
            }
            return text.toString();
        }

        // The cursor this far from the player along this angle.
        private void aimAt(double distance, double angle) {
            cursorX = player.getFeetX() + Math.cos(angle) * distance;
            cursorY = player.getFeetY() + Math.sin(angle) * distance;
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(cursorX), zone.getCamera().toScreenY(cursorY)));
        }

        private void press(int which) {
            if (which == key) {
                fromX = player.getFeetX();
                fromY = player.getFeetY();
                manaBefore = player.getMana();
                pressedAt = tick;
                endedAt = -1;
                watched = null;
            }
            pressKey(game, which, true);
            releaseKey = which;
            releaseAt = tick + 1;
        }

        private void jumpAt(double distance, double angle) {
            aimAt(distance, angle);
            press(key);
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, releaseKey, false);
                releaseAt = -1;
            }
            if (clickReleaseAt >= 0 && tick >= clickReleaseAt) {
                game.getMouse().setLeftPressed(false);
                clickReleaseAt = -1;
            }
            PlayerCombat.Leap now = zone.getCombat().getMovement().getLeap();
            boolean started = now != null && now != seen;
            if (started) {
                seen = now;
                watched = now;
                manaAtStart = player.getMana();
                startedAt = tick;
            }
            if (watched != null && watched.isFinished() && endedAt < 0) {
                endedAt = tick;
            }
            switch (phase) {
                case 1 -> mainRun(started);
                case 2 -> openRun();
                case 3 -> farRun();
                case 4 -> shortRun();
                case 5 -> overRun();
                case 6 -> rockRun();
                case 7 -> speedRun(started);
                default -> {
                }
            }
        }

        // Mana a use spent: the drop from the press to the jump's start, plus the regeneration between.
        private double spent() {
            double perUpdate = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
            return manaBefore - manaAtStart + perUpdate * Math.max(0, startedAt - pressedAt);
        }

        // Starts over at the stand point for the next phase.
        private void nextPhase(int next) {
            player.respawn(standX, standY);
            paintGroundAround(zone, player);
            phase = next;
            phaseAt = tick;
            endedAt = -1;
            watched = null;
        }

        // AC3, AC4, AC7: the jump over the line of Drowned, the slam at the landing point.
        private void mainRun(boolean started) {
            if (started) {
                note(String.format(java.util.Locale.ROOT, "AC2 main jump started %d update(s) after the press: mana %.2f -> "
                                + "%.2f (spent %.2f), length %.1f px, %.3f px per update", tick - pressedAt, manaBefore,
                        manaAtStart, spent(), watched.getDash().getLength(), watched.getDash().getSpeed()));
                // Off the monsters, so no name plate covers the shots (the jump's way is set).
                placeMouse(MOUSE_AWAY);
            }
            if (watched != null && !airShot && !watched.isFinished() && watched.getDash().getUpdates() == MovementSkills.LEAP_UPDATES / 2) {
                airShot = true;
                FrameCapture.request("leap_slam_use_air");
                note(String.format(java.util.Locale.ROOT, "AC7 leap_slam_use_air: %.1f px of %.1f (%d of %d updates), feet "
                                + "at (%.1f, %.1f), picture lifted %.1f px (state %s, drawn over the ground: depth %d vs "
                                + "feet %.0f), the Drowned below unhurt: %s", watched.getDash().getTravelled(),
                        watched.getDash().getLength(), watched.getDash().getUpdates(), MovementSkills.LEAP_UPDATES,
                        player.getFeetX(), player.getFeetY(), player.getLift(), player.getState(), player.getDepth(),
                        player.getFeetY(), lineLives()));
            }
            // The stun starts in the landing's update: counted from there.
            if (endedAt >= 0 && tick == endedAt) {
                nearStunCounting = near.getState() == Creature.State.FLINCH;
            }
            if (nearStunCounting) {
                if (near.getState() == Creature.State.FLINCH) {
                    nearStunUpdates++;
                } else {
                    nearStunCounting = false;
                }
            }
            if (endedAt >= 0 && tick == endedAt + LAND_SHOT_AFTER) {
                FrameCapture.request("leap_slam_use_land");
                boolean noneInRock = zone.isOpenGround(player.getFeetX(), player.getFeetY());
                for (Monster monster : allMonsters()) {
                    noneInRock &= zone.isOpenGround(monster.getFeetX(), monster.getFeetY());
                }
                note(String.format(java.util.Locale.ROOT, "AC7 leap_slam_use_land: the player at (%.1f, %.1f), %.1f px from "
                                + "the ready shot's place (~400 = %b), state %s, lift %.1f; no one standing in rock = %b; "
                                + "lives: %s", player.getFeetX(), player.getFeetY(),
                        Math.hypot(player.getFeetX() - standX, player.getFeetY() - standY),
                        Math.abs(Math.hypot(player.getFeetX() - standX, player.getFeetY() - standY) - 400) <= 6,
                        player.getState(), player.getLift(), noneInRock, lives()));
            }
            // Once the longer stun (about 80 updates) is over, so its length is known.
            if (endedAt >= 0 && tick == endedAt + 100) {
                reportMain();
                for (Monster monster : allMonsters()) {
                    zone.getInstance().removeMonsterNow(monster);
                }
                nextPhase(2);
            }
        }

        private void reportMain() {
            PlayerCombat.Leap done = watched;
            Dash dash = done.getDash();
            note(String.format(java.util.Locale.ROOT, "AC3 the jump over the line: ended by %s after %.1f px of %.1f in %d "
                            + "updates; monsters on the way blocked the jump = %b; landed %.2f px from the cursor (at the "
                            + "cursor = %b), landing moved = %b", dash.getEnd(), dash.getTravelled(), dash.getLength(),
                    dash.getUpdates(), dash.getEnd() != Dash.End.DISTANCE || dash.getTravelled() < dash.getLength() - 0.01,
                    Math.hypot(done.getEndX() - done.getTargetX(), done.getEndY() - done.getTargetY()),
                    Math.hypot(done.getEndX() - done.getTargetX(), done.getEndY() - done.getTargetY()) <= 6,
                    done.isLandingMoved()));
            boolean noneHit = true;
            for (int i = 0; i < line.size(); i++) {
                Monster monster = line.get(i);
                PlayerCombat.LeapHit hit = hitOf(done, monster);
                noneHit &= hit == null && monster.getLife() == monster.getMaximumLife();
                note(String.format(java.util.Locale.ROOT, "AC3 line %d (%.0f px from the landing point, further than %.0f): "
                                + "in the slam = %b, life %.1f of %.0f", i + 1, Math.hypot(monster.getFeetX() - done.getEndX(),
                        monster.getFeetY() - done.getEndY()), GemType.LEAP_RADIUS, hit != null, monster.getLife(),
                        monster.getMaximumLife()));
            }
            note("AC3 none of the three on the way hit = " + noneHit);
            PlayerCombat.LeapHit nearHit = hitOf(done, near);
            if (nearHit != null) {
                double after = Math.hypot(near.getFeetX() - done.getEndX(), near.getFeetY() - done.getEndY());
                int usual = near.getStateDuration(Creature.State.FLINCH);
                note(String.format(java.util.Locale.ROOT, "AC4 the Drowned %.1f px from the landing point, full life = %b: "
                                + "hit once (%s), stunned by full life rule = %b, stun lasted %d updates (the usual stun, "
                                + "B02's flinch, is %d updates; x (1 + %d / 100) = %.1f: %b); knocked back from %.1f to "
                                + "%.1f px from the landing point (150 +-10 = %b), life %.1f of %.0f",
                        nearHit.distance(), nearHit.fullLife(), nearHit.hit() == null ? "missed"
                                : f2(nearHit.hit().total()) + " damage", nearHit.stunned(), nearStunUpdates, usual,
                        GemType.LEAP_SLAM.getFullLifeStunBonus(1), usual * (1 + GemType.LEAP_SLAM.getFullLifeStunBonus(1)
                                / 100.0), Math.abs(nearStunUpdates - usual * 1.2) <= 2, nearHit.distance(), after,
                        Math.abs(after - 150) <= 10, near.getLife(), near.getMaximumLife()));
            } else {
                note("AC4 the Drowned near the landing point was not in the slam  <-- WRONG");
            }
            PlayerCombat.LeapHit farHit = hitOf(done, far);
            note(String.format(java.util.Locale.ROOT, "AC4 the Drowned %.1f px from the landing point: in the slam = %b "
                            + "(not hit = %b), life %.1f of %.0f", Math.hypot(far.getFeetX() - done.getEndX(),
                    far.getFeetY() - done.getEndY()), farHit != null, farHit == null && far.getLife() == far.getMaximumLife(),
                    far.getLife(), far.getMaximumLife()));
            PlayerCombat.LeapPush push = null;
            for (PlayerCombat.LeapPush each : done.getPushedOut()) {
                push = each.monster() == under ? each : push;
            }
            PlayerCombat.LeapHit underHit = hitOf(done, under);
            if (push != null) {
                double before = Math.hypot(push.fromX() - done.getEndX(), push.fromY() - done.getEndY());
                double outTo = Math.hypot(push.toX() - done.getEndX(), push.toY() - done.getEndY());
                double after = Math.hypot(under.getFeetX() - done.getEndX(), under.getFeetY() - done.getEndY());
                note(String.format(java.util.Locale.ROOT, "AC4 the Drowned under the landing point (%.1f px from it): pushed "
                                + "out = %b to %.1f px (30 = %b), then hit = %b (%s), stunned = %b; knocked back to %.1f px; "
                                + "the player overlaps a monster at the end = %b", before, outTo > before, outTo,
                        Math.abs(outTo - 30) < 0.5, underHit != null && underHit.hit() != null, underHit == null
                                || underHit.hit() == null ? "missed" : f2(underHit.hit().total()) + " damage",
                        underHit != null && underHit.stunned(), after, overlapsAny()));
            } else {
                note("AC4 the Drowned under the landing point was not pushed out  <-- WRONG");
            }
            note(String.format(java.util.Locale.ROOT, "AC4 slam: %d monsters in the radius %.0f px, %d pushed out; the "
                    + "damage of each hit is the skill's (Driftwood Club x 136.4%% x the player's melee multiplier: %s)",
                    done.getHits().size(), GemType.LEAP_RADIUS, done.getPushedOut().size(), statsRange()));
        }

        private String statsRange() {
            Skill skill = skillOf(GemType.LEAP_SLAM);
            SkillStats stats = skill.computeStats(player);
            return range(stats.minPhysical, stats.maxPhysical);
        }

        private boolean overlapsAny() {
            for (Monster monster : allMonsters()) {
                if (!monster.isDead() && Math.hypot(monster.getFeetX() - player.getFeetX(),
                        monster.getFeetY() - player.getFeetY()) < 24) {
                    return true;
                }
            }
            return false;
        }

        private static PlayerCombat.LeapHit hitOf(PlayerCombat.Leap leap, Monster monster) {
            for (PlayerCombat.LeapHit hit : leap.getHits()) {
                if (hit.monster() == monster) {
                    return hit;
                }
            }
            return null;
        }

        private java.util.List<Monster> allMonsters() {
            java.util.List<Monster> all = new java.util.ArrayList<>(line);
            all.add(near);
            all.add(far);
            all.add(under);
            return all;
        }

        private String lives() {
            String[] names = {"line 1", "line 2", "line 3", "near", "far", "under"};
            StringBuilder text = new StringBuilder();
            java.util.List<Monster> all = allMonsters();
            for (int i = 0; i < all.size(); i++) {
                text.append(i == 0 ? "" : ", ").append(names[i]).append(' ').append(f2(all.get(i).getLife()));
            }
            return text.toString();
        }

        // AC2: the cursor 400 px away on open ground; a click and the Heavy Strike key during the jump.
        private void openRun() {
            if (tick == phaseAt + 4) {
                jumpAt(400, turn);
                return;
            }
            if (watched == null || endedAt >= 0 && tick > endedAt + 20) {
                return;
            }
            int updates = watched.getDash().getUpdates();
            if (!watched.isFinished() && updates == 8 && clickReleaseAt < 0) {
                // A click on the ground 200 px to the side: it would walk the player there.
                clicksBefore = zone.getCombat().getMovement().getClicksDuringCharge();
                double x = player.getFeetX() - Math.sin(turn) * 200;
                double y = player.getFeetY() + Math.cos(turn) * 200;
                placeMouse(new java.awt.Point(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y)));
                game.getMouse().setLeftPressed(true);
                clickReleaseAt = tick + 2;
            }
            if (!watched.isFinished() && updates == 11) {
                // Heavy Strike's key: no swing and no mana while in the air.
                swingsBefore = player.getState() == Creature.State.ATTACK ? 1 : 0;
                manaBeforeKey = player.getMana();
                press(heavyKey);
            }
            if (!watched.isFinished() && updates == MovementSkills.LEAP_UPDATES / 2) {
                middleState = player.getState();
            }
            if (!watched.isFinished() && updates > 11 && updates < MovementSkills.LEAP_UPDATES) {
                keyDuringJump |= player.getState() == Creature.State.ATTACK || player.getMana() < manaBeforeKey - 1;
            }
            if (endedAt >= 0 && tick == endedAt + 20) {
                Dash dash = watched.getDash();
                double seconds = dash.getUpdates() / 60.0;
                double off = Math.hypot(watched.getEndX() - cursorX, watched.getEndY() - cursorY);
                boolean stayed = Math.hypot(player.getFeetX() - watched.getEndX(), player.getFeetY() - watched.getEndY()) < 0.5;
                note(String.format(java.util.Locale.ROOT, "AC2 cursor %.0f px away on open ground, gem level %d, player level "
                                + "%d, %s: used = %b, mana spent %.2f (6 = %b), final position %.2f px from the cursor "
                                + "(within 6 = %b), ended by %s; duration %d updates = %.3f s (0.5 +-0.05 = %b)",
                        Math.hypot(cursorX - fromX, cursorY - fromY), leapGem.getGemLevel(), player.getLevel(),
                        club.getName(), watched != null, spent(), Math.abs(spent() - 6) < 0.05, off, off <= 6,
                        dash.getEnd(), dash.getUpdates(), seconds, Math.abs(seconds - 0.5) <= 0.05));
                note(String.format(java.util.Locale.ROOT, "AC2 pose: state at the middle %s (the run pose, no jump "
                                + "animation: allowed difference), run pose in %d of %d updates; lift at middle %.1f px "
                                + "(lift at middle > 0 = %b), highest %.1f px, lift at the end %.1f (0 = %b)",
                        middleState, watched.getRunUpdates(), dash.getUpdates(), watched.getMiddleLift(),
                        watched.getMiddleLift() > 0, watched.getHighestLift(), player.getLift(), player.getLift() == 0));
                note(String.format(java.util.Locale.ROOT, "AC2 a left click on the ground 200 px to the side during the jump "
                                + "(update 8 of it): clicks taken by the jump %d, the player 20 updates after the end %.2f px "
                                + "from the end point, walking = %b; Heavy Strike's key pressed at update 11: swing or mana "
                                + "spent during the jump = %b (attacking before %d): input ignored = %b",
                        zone.getCombat().getMovement().getClicksDuringCharge() - clicksBefore,
                        Math.hypot(player.getFeetX() - watched.getEndX(), player.getFeetY() - watched.getEndY()),
                        player.getState() == Creature.State.WALK, keyDuringJump, swingsBefore,
                        zone.getCombat().getMovement().getClicksDuringCharge() > clicksBefore && stayed && !keyDuringJump));
                nextPhase(3);
            }
        }

        // AC2: the cursor 900 px away: the jump stops at its longest.
        private void farRun() {
            if (tick == phaseAt + 4) {
                jumpAt(900, turn);
                return;
            }
            if (endedAt >= 0 && tick == endedAt + 3) {
                double run = Math.hypot(watched.getEndX() - fromX, watched.getEndY() - fromY);
                note(String.format(java.util.Locale.ROOT, "AC2 cursor %.0f px away: final distance %.1f px from the start "
                                + "(520 +-10 = %b), in %d updates", Math.hypot(cursorX - fromX, cursorY - fromY), run,
                        Math.abs(run - 520) <= 10, watched.getDash().getUpdates()));
                nextPhase(4);
            }
        }

        // AC2: the cursor 30 px away: the jump goes to the shortest length.
        private void shortRun() {
            if (tick == phaseAt + 4) {
                jumpAt(30, turn);
                return;
            }
            if (endedAt >= 0 && tick == endedAt + 3) {
                double run = Math.hypot(watched.getEndX() - fromX, watched.getEndY() - fromY);
                note(String.format(java.util.Locale.ROOT, "AC2 cursor %.0f px away: lands %.1f px from the start (70 +-6 = "
                                + "%b), in %d updates", Math.hypot(cursorX - fromX, cursorY - fromY), run,
                        Math.abs(run - 70) <= 6, watched.getDash().getUpdates()));
                over = findOver();
                if (over != null) {
                    player.respawn(over[0], over[1]);
                    paintGroundAround(zone, player);
                } else {
                    note("AC3 no closed ground with open ground beyond found near the start  <-- WRONG");
                }
                phase = 5;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
            }
        }

        // A start on open ground and an angle with ground the player can't stand on (rock, water or a
        // standing object) on the way and open ground 200 to 480 px ahead:
        // {x, y, angle, landing length, first closed px along, tile there}.
        private double[] findOver() {
            ZoneMap map = zone.getInstance().getMap();
            double[] best = null;
            for (int ring = 0; ring <= 14; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dy = -ring; dy <= ring; dy++) {
                        if (Math.max(Math.abs(dx), Math.abs(dy)) != ring) {
                            continue;
                        }
                        double x = standX + dx * 200;
                        double y = standY + dy * 200;
                        if (!zone.isOpenGround(x, y)) {
                            continue;
                        }
                        for (int k = 0; k < 16; k++) {
                            double angle = k * Math.PI / 8;
                            double closedAt = -1;
                            for (double along = 40; along <= 480; along += 4) {
                                double px = x + Math.cos(angle) * along;
                                double py = y + Math.sin(angle) * along;
                                boolean open = zone.isOpenGround(px, py);
                                if (!open && closedAt < 0) {
                                    closedAt = along;
                                }
                                // Open ground well past the closed part, with room around the landing point.
                                if (open && closedAt > 0 && along >= closedAt + 60 && along >= 200
                                        && zone.isOpenGround(px + Math.cos(angle) * 12, py + Math.sin(angle) * 12)
                                        && zone.isOpenGround(px - Math.cos(angle) * 12, py - Math.sin(angle) * 12)) {
                                    // The closed stretch's tiles: rock or water if any of them is.
                                    char tile = ZoneMap.FLOOR;
                                    for (double on = closedAt; on < along; on += 4) {
                                        char here = map.tileAt(x + Math.cos(angle) * on, y + Math.sin(angle) * on);
                                        tile = here == ZoneMap.ROCK || here == ZoneMap.WATER ? here : tile;
                                    }
                                    double[] candidate = {x, y, angle, along, closedAt, tile};
                                    // Rock or water on the way first; any closed ground otherwise.
                                    if (tile == ZoneMap.ROCK || tile == ZoneMap.WATER) {
                                        return candidate;
                                    }
                                    best = best == null ? candidate : best;
                                    break;
                                }
                            }
                        }
                    }
                }
            }
            return best;
        }

        // AC3: a jump over rock, water or a standing object to open ground beyond: not stopped.
        private void overRun() {
            if (over == null) {
                rock = findRock();
                phase = 6;
                phaseAt = tick;
                return;
            }
            if (tick == phaseAt + 4) {
                jumpAt(over[3], over[2]);
                return;
            }
            if (endedAt >= 0 && tick == endedAt + 3) {
                Dash dash = watched.getDash();
                double off = Math.hypot(watched.getEndX() - cursorX, watched.getEndY() - cursorY);
                note(String.format(java.util.Locale.ROOT, "AC3 a jump from (%.0f, %.0f) at %.0f degrees, cursor %.0f px away "
                                + "on open ground, with ground the player can't stand on from %.0f px along (tile '%c': "
                                + "rock %b, water %b; else a standing object or the water's edge): ended by %s after %.1f "
                                + "of %.1f px; the closed ground stopped the jump = %b; landing moved = %b; final position "
                                + "%.2f px from the cursor, on open ground = %b", over[0], over[1], Math.toDegrees(over[2]),
                        over[3], over[4], (char) over[5], (char) over[5] == ZoneMap.ROCK, (char) over[5] == ZoneMap.WATER,
                        dash.getEnd(), dash.getTravelled(), dash.getLength(),
                        dash.getTravelled() < over[3] - 0.5, watched.isLandingMoved(), off,
                        zone.isOpenGround(player.getFeetX(), player.getFeetY())));
                rock = findRock();
                if (rock != null) {
                    player.respawn(rock[0], rock[1]);
                    paintGroundAround(zone, player);
                } else {
                    note("AC3 no rock face found near the start  <-- WRONG");
                }
                phase = 6;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
            }
        }

        // A start on open ground and an angle whose point 150 to 480 px ahead is on a rock tile the player
        // can't stand on: {x, y, angle, cursor distance}.
        private double[] findRock() {
            ZoneMap map = zone.getInstance().getMap();
            for (int ring = 0; ring <= 10; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dy = -ring; dy <= ring; dy++) {
                        if (Math.max(Math.abs(dx), Math.abs(dy)) != ring) {
                            continue;
                        }
                        double x = standX + dx * 200;
                        double y = standY + dy * 200;
                        if (!zone.isOpenGround(x, y)) {
                            continue;
                        }
                        for (int k = 0; k < 16; k++) {
                            double angle = k * Math.PI / 8;
                            for (double along = 150; along <= 480; along += 10) {
                                double px = x + Math.cos(angle) * along;
                                double py = y + Math.sin(angle) * along;
                                if (map.tileAt(px, py) == ZoneMap.ROCK && !zone.isOpenGround(px, py)
                                        && zone.isOpenGround(x + Math.cos(angle) * (along - 60),
                                        y + Math.sin(angle) * (along - 60))) {
                                    return new double[]{x, y, angle, along};
                                }
                            }
                        }
                    }
                }
            }
            return null;
        }

        // AC3: the cursor on a rock face: the landing point moves back to open ground.
        private void rockRun() {
            if (rock == null) {
                startSpeedRun();
                return;
            }
            if (tick == phaseAt + 4) {
                refusedBefore = zone.getCombat().getLog().getLeapsRefused();
                jumpAt(rock[3], rock[2]);
                return;
            }
            if (endedAt >= 0 && tick == endedAt + 3) {
                Dash dash = watched.getDash();
                double short_ = watched.getWanted() - dash.getLength();
                note(String.format(java.util.Locale.ROOT, "AC3 cursor on a rock face (start (%.0f, %.0f), %.0f degrees, "
                                + "cursor %.0f px away on tile '%c', open there = %b): landing moved = %b, jumped %.1f px, "
                                + "%.1f px short of the cursor (at least 40 = %b); the player at (%.1f, %.1f), not inside "
                                + "rock = %b; refused uses %d", rock[0], rock[1], Math.toDegrees(rock[2]), rock[3],
                        zone.getInstance().getMap().tileAt(cursorX, cursorY), zone.isOpenGround(cursorX, cursorY),
                        watched.isLandingMoved(), dash.getTravelled(), short_, short_ >= 40 - 1e-6, player.getFeetX(),
                        player.getFeetY(), zone.isOpenGround(player.getFeetX(), player.getFeetY()),
                        zone.getCombat().getLog().getLeapsRefused() - refusedBefore));
                startSpeedRun();
            }
        }

        private void startSpeedRun() {
            nextPhase(7);
            for (int i = 0; i < 8; i++) {
                double[] at = turned(new double[]{90 + (i % 4) * 100, i < 4 ? -30 : 30}, turn);
                pack.add(addDrowned(at[0], at[1], 5840 + i, 100000));
            }
        }

        // AC9: five jumps back and forth over eight Drowned; the frame times all along.
        private void speedRun(boolean started) {
            if (tick < phaseAt + 4) {
                return;
            }
            double millis = game.getLastFrameMillis();
            if (frames.isEmpty() || millis > java.util.Collections.max(frames)) {
                slowest = String.format(java.util.Locale.ROOT, "%.2f ms at update %d of the measure, jump %d, in the air = "
                        + "%b; its stages: %s", millis, frames.size() + 1, speedJumps, player.isInTheAir(),
                        zone.describeStages());
            }
            frames.add(millis);
            if (started) {
                speedJumps++;
            }
            boolean idle = !player.isDashing() && releaseAt < 0 && (watched == null || watched.isFinished());
            if (speedJumps < SPEED_JUMPS && idle && tick > pressedAt + 3) {
                // Out along the line, then back to the start.
                jumpAt(MAIN_DISTANCE, speedJumps % 2 == 0 ? turn : turn + Math.PI);
            }
            if (speedJumps >= SPEED_JUMPS && idle && frames.size() >= SAMPLE) {
                note(frameTimeSummary("AC9 all " + frames.size() + " updates, " + speedJumps + " jumps among 8 Drowned",
                        frames));
                note(frameLimits("AC9 all " + frames.size() + " updates", frames));
                java.util.List<Double> first = frames.subList(0, SAMPLE);
                note(frameTimeSummary("AC9 first " + first.size() + " updates", first));
                note(frameLimits("AC9 first " + first.size() + " updates", first));
                int hurt = 0;
                for (Monster monster : pack) {
                    hurt += monster.getLife() < monster.getMaximumLife() ? 1 : 0;
                }
                note("AC9 Drowned hurt by the slams: " + hurt + " of " + pack.size() + "; slowest frame " + slowest);
                zone.getCombat().forceAttackRolls(null);
                phase = 8;
                game.stop();
            }
        }
    }
}
