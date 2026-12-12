package scenarios;

import Exile.combat.ActiveSkill;
import Exile.combat.Buff;
import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.items.QuestRewards;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillCooldowns;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.COMBAT_SOURCE;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.setStat;

// The capture scenarios of spec 053-steelskin-cooldown-skills:
// Skills can have a cooldown with a sweep on the skill bar, and Steelskin absorbs damage.
public final class Spec053SteelskinCooldownSkills {
    private Spec053SteelskinCooldownSkills() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("steelskin_numbers", SteelskinNumbers::new);
        registry.register("steelskin_use", SteelskinUse::new);
    }

    // AC1-AC4, AC9 on players made for the numbers, then the tooltip at levels 1 and 4 (AC8).
    static class SteelskinNumbers extends SteelskinScript {
        @Override
        protected String name() {
            return "steelskin_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                levels();
                reward();
                guardTest();
                cooldownTiming();
                otherSkills();
                levelCheck();
            });
            then(1, () -> {
                put(steel, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> shoot("steelskin_tooltip"));
            then(1, () -> steel.setGemLevelAndExperience(4, GemLevels.experienceFor(GemType.STEELSKIN, 4)));
            then(3, () -> shoot("steelskin_tooltip_l4"));
            then(1, () -> {
                bag.remove(steel);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
        }

        private void levels() {
            GemType type = GemType.STEELSKIN;
            int[] mana = {4, 5, 5, 6};
            int[] limit = {54, 66, 86, 109};
            int[] playerLevels = {4, 6, 9, 12};
            note("AC1 Steelskin: tags \"" + type.tagLine() + "\", colour " + type.getColour() + ", instant = "
                    + type.isInstant() + ", experience type " + GemLevels.experienceType(type) + " (T:skillgems r395 "
                    + "GemProgression4), last level " + GemLevels.lastLevel(type) + ", gem picture poe/gems/"
                    + type.getPicture() + ".png, skill and buff picture poe/skills/" + type.getPicture() + ".png");
            for (int level = 1; level <= 4; level++) {
                int i = level - 1;
                boolean equal = type.getManaCost(level) == mana[i] && type.getCooldownMillis(level) == 3000
                        && type.getGuardLimit(level) == limit[i] && type.getPlayerLevelFor(level) == playerLevels[i];
                note(String.format(java.util.Locale.ROOT, "AC1 level %d: mana cost %d / cooldown %d ms / absorb limit "
                                + "%d / player level %d (expected %d / 3000 / %d / %d), cooldown group %d: equal = %b "
                                + "(T:grantedeffectsperlevel r%d, T:grantedeffectstatsetsperlevel r%d)",
                        level, type.getManaCost(level), type.getCooldownMillis(level), type.getGuardLimit(level),
                        type.getPlayerLevelFor(level), mana[i], limit[i], playerLevels[i], type.getCooldownGroup(level),
                        equal, 61259 + level, 60628 + level));
            }
            note("AC1 buff duration " + GemType.STEELSKIN_DURATION_MILLIS + " ms ("
                    + Engine.Cooldown.seconds(GemType.STEELSKIN_DURATION_MILLIS / 1000.0) + " updates), absorbed share "
                    + GemType.STEELSKIN_ABSORBED_PERCENT + " (T:grantedeffectstatsets r10932 QuickGuard)");
        }

        // Scope 6: the gem the reward window of Breaking Some Eggs gives the Marauder.
        private void reward() {
            QuestRewards.Offer offer = QuestRewards.get().offer("a1q4");
            for (QuestRewards.Offered offered : offer.itemsFor(CharacterClass.MARAUDER)) {
                Item item = offered.makeItem();
                note("Scope 6 reward a1q4 (T:questrewards r" + offered.reward().row() + "): " + offered.name()
                        + ", built = " + offered.isBuilt() + (item == null ? "" : ", gem " + item.getName() + " level "
                        + item.getGemLevel() + ", picture poe/" + item.getBase().getPicture() + ".png"));
                if (offered.gem() == GemType.STEELSKIN) {
                    Player who = new Player(CharacterClass.MARAUDER, 0, 0);
                    who.setLevel(4);
                    wearSteelskin(who, item);
                    who.getSkillBar().refresh(who.getSkills());
                    int slot = -1;
                    for (int s = 0; s < SkillBar.SLOTS; s++) {
                        Skill skill = who.getSkillBar().skillIn(s, who.getSkills());
                        if (skill != null && skill.getGem() == item) {
                            slot = s;
                        }
                    }
                    note("Scope 6 the reward gem socketed in a Plate Vest: skill made = " + (skillOfGem(who, item) != null)
                            + ", on the skill bar in slot " + slot + ", enabled at player level 4 = "
                            + who.isGemEnabled(item) + ", use -> " + use(who, item));
                }
            }
        }

        private void guardTest() {
            Item gem = ItemGenerator.gem(GemType.STEELSKIN);
            Player who = guardPlayer(gem);
            java.util.Random random = new java.util.Random(7);
            Player.SkillUse used = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC2 guard test: Marauder level %d, life %.1f, armour %.0f (20 "
                            + "physical after defences = %.1f); Steelskin level 1 used -> %s, guard up = %b, limit %.0f",
                    who.getLevel(), who.getLife(), who.getArmour(), who.afterDefences(Damage.physical(20)), used,
                    who.isGuarded(), who.getGuardLeft()));
            double life = who.getLife();
            double limit = who.getGuardLeft();
            who.takeHit(Damage.physical(20), random);
            note(String.format(java.util.Locale.ROOT, "AC2 hit of 20 while guarded: life %.1f -> %.1f (lost %.1f, "
                            + "expected 6 = %b), absorbed %.1f, guard limit left %.1f -> %.1f (expected 54 -> 40 = %b)",
                    life, who.getLife(), life - who.getLife(), Math.abs(life - who.getLife() - 6) < 1e-6,
                    who.getLastHitAbsorbed(), limit, who.getGuardLeft(),
                    limit == 54 && Math.abs(who.getGuardLeft() - 40) < 1e-6));
            life = who.getLife();
            who.takeHit(Damage.physical(100), random);
            note(String.format(java.util.Locale.ROOT, "AC2 second hit of 100: absorbed %.1f (expected 40, the rest of "
                            + "the limit, not 70 = %b), life %.1f -> %.1f (lost %.1f, expected 60 = %b), guard ended = %b, "
                            + "buff icons now %d",
                    who.getLastHitAbsorbed(), Math.abs(who.getLastHitAbsorbed() - 40) < 1e-6, life, who.getLife(),
                    life - who.getLife(), Math.abs(life - who.getLife() - 60) < 1e-6, !who.isGuarded(),
                    who.getBuffs().size()));

            Item later = ItemGenerator.gem(GemType.STEELSKIN);
            Player waiting = guardPlayer(later);
            use(waiting, later);
            for (int i = 0; i < 60; i++) {
                waiting.update();
            }
            life = waiting.getLife();
            waiting.takeHit(Damage.physical(20), random);
            note(String.format(java.util.Locale.ROOT, "AC2 hit of 20 taken 60 updates after the use (guard up = %b): "
                            + "absorbed %.1f = %.0f%% of the hit (expected 70), life lost %.1f",
                    waiting.getLastHitAbsorbed() > 0, waiting.getLastHitAbsorbed(), waiting.getLastHitAbsorbed() / 20 * 100,
                    life - waiting.getLife()));

            Item ended = ItemGenerator.gem(GemType.STEELSKIN);
            Player after = guardPlayer(ended);
            use(after, ended);
            for (int i = 0; i < 91; i++) {
                after.update();
            }
            life = after.getLife();
            boolean guarded = after.isGuarded();
            after.takeHit(Damage.physical(20), random);
            note(String.format(java.util.Locale.ROOT, "AC2 hit of 20 taken 91 updates after the use (the 90-update "
                            + "guard over, guard up = %b): absorbed %.1f (no absorb = %b), life lost %.1f",
                    guarded, after.getLastHitAbsorbed(), after.getLastHitAbsorbed() == 0, life - after.getLife()));
        }

        // AC3: the cooldown with the updates ticked here, one by one.
        private void cooldownTiming() {
            Item gem = ItemGenerator.gem(GemType.STEELSKIN);
            Player who = guardPlayer(gem);
            double before = who.getMana();
            Player.SkillUse first = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC3 update 0: use -> %s, used = %b, mana %.2f -> %.2f "
                            + "(mana spent = %.0f), buff %d updates, cooldown %d updates",
                    first, first == Player.SkillUse.USED, before, who.getMana(), before - who.getMana(),
                    who.getGuardBuff().getUpdatesLeft(), who.getCooldowns().getCooldown(gem).remaining()));
            int ready = -1;
            for (int update = 1; update <= 300; update++) {
                who.update();
                if (update == 30) {
                    double mana = who.getMana();
                    Player.SkillUse second = use(who, gem);
                    note(String.format(java.util.Locale.ROOT, "AC3 update 30: use -> %s, used = %b, mana %.2f -> %.2f "
                                    + "(unchanged = %b), message \"%s\"", second, second == Player.SkillUse.USED, mana,
                            who.getMana(), mana == who.getMana(),
                            second == Player.SkillUse.ON_COOLDOWN ? SkillCooldowns.ON_COOLDOWN : "-"));
                }
                if (update == 60 || update == 89 || update == 90 || update == 91 || update == 120 || update == 268) {
                    note(String.format(java.util.Locale.ROOT, "AC3 update %d: guard up %b, cooldown left %d updates, "
                                    + "on cooldown %b, sweep cover %.3f, seconds shown %s", update, who.isGuarded(),
                            who.getCooldowns().getCooldown(gem).remaining(), who.getCooldowns().isOnCooldown(gem), who.getCooldowns().cooldownShare(gem),
                            f1(who.getCooldowns().cooldownSecondsLeft(gem))));
                }
                if (ready < 0 && !who.getCooldowns().isOnCooldown(gem)) {
                    ready = update;
                    note("AC3 ready at update " + ready + " (expected 90 + 180 = 270, within 268-272 = "
                            + (ready >= 268 && ready <= 272) + "); flash on the slot for "
                            + who.getCooldowns().readyFlashLeft(gem) + " updates");
                }
                if (update == 271) {
                    double mana = who.getMana();
                    Player.SkillUse again = use(who, gem);
                    note(String.format(java.util.Locale.ROOT, "AC3 used at 271 = %b (%s, mana spent %.0f, guard up %b)",
                            again == Player.SkillUse.USED, again, mana - who.getMana(), who.isGuarded()));
                    break;
                }
            }
        }

        // AC4: skills without a cooldown are used twice in a row as before.
        private void otherSkills() {
            for (GemType type : new GemType[]{GemType.HEAVY_STRIKE, GemType.GROUND_SLAM, GemType.SHIELD_CRUSH,
                    GemType.FIREBALL}) {
                Player who = new Player(CharacterClass.MARAUDER, 0, 0);
                who.setLevel(4);
                Item gem = ItemGenerator.gem(type);
                Skill skill = new ActiveSkill(gem);
                double mana = who.getMana();
                Player.SkillUse first = who.useSkill(skill, skill.computeStats(who));
                Player.SkillUse second = who.useSkill(skill, skill.computeStats(who));
                boolean message = first == Player.SkillUse.ON_COOLDOWN || second == Player.SkillUse.ON_COOLDOWN;
                note(String.format(java.util.Locale.ROOT, "AC4 %s: cooldown = %d, two uses in a row -> %s, %s (mana "
                                + "%.0f -> %.0f, cost %d each), on cooldown after = %b, \"on cooldown\" message = %b",
                        type.getDisplayName(), type.getCooldownMillis(1), first, second, mana, who.getMana(),
                        skill.computeStats(who).shownManaCost(), who.getCooldowns().isOnCooldown(gem), message));
            }
        }

        // AC9: the gem's player level requirement (4).
        private void levelCheck() {
            Item gem = ItemGenerator.gem(GemType.STEELSKIN);
            Player who = new Player(CharacterClass.MARAUDER, 0, 0);
            who.setLevel(3);
            wearSteelskin(who, gem);
            double mana = who.getMana();
            Player.SkillUse low = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC9 level too low: player level %d, the gem needs %d (unmet: "
                            + "%s): use -> %s, refused = %b, mana %.2f -> %.2f (spent %.0f), guard up %b",
                    who.getLevel(), GemType.STEELSKIN.getPlayerLevelFor(1), Requirements.of(gem).unmet(who), low,
                    low != Player.SkillUse.USED, mana, who.getMana(), mana - who.getMana(), who.isGuarded()));
            who.setLevel(4);
            mana = who.getMana();
            Player.SkillUse enough = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC9 the same player at level 4: use -> %s, used = %b, mana "
                            + "spent %.0f, guard up %b", enough, enough == Player.SkillUse.USED, mana - who.getMana(),
                    who.isGuarded()));
        }

        private void shoot(String shot) {
            FrameCapture.request(shot);
            note("AC8 " + shot + ": " + gem(steel) + ", player level " + player.getLevel() + ", mouse on the gem = "
                    + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == steel) + "; tooltip lines: "
                    + ItemTooltip.textOf(steel, player) + "; red lines: " + ItemTooltip.warningsOf(steel, player));
        }
    }

    // AC5-AC7, AC10: Steelskin on the skill bar in The Twilight Strand: ready, 60 and 120
    // updates after a use, a Drowned's hit on the guard (a second use), then five uses in a row
    // with eight standing Drowned around for the frame times.
    static class SteelskinUse extends SteelskinScript {
        private static final int SPEED_USES = 5;
        private static final int HIT_TEST_LEVEL = 8;
        private int phase;
        private int tick;
        private int releaseAt = -1;
        private int removeDrownedAt = -1;
        private int lastInstant;
        private int sinceUse = -1;
        private int slot;
        private int key;
        private double manaBefore;
        private double manaAtRefusal;
        private int refusedBefore;
        private int usesAtRefusal;
        private Monster drowned;
        private double guardAtUse;
        private int hitTries;
        private int speedUses;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "steelskin_use";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                wearSteelskin(player, steel);
                standOnOpenSand();
                placeMouse(MOUSE_AWAY);
                slot = slotOf(GemType.STEELSKIN);
                key = keyOf(GemType.STEELSKIN);
                note(String.format(java.util.Locale.ROOT, "setup: Marauder level %d (life %.0f, mana %.0f), %s in a "
                                + "Plate Vest; skill bar: Heavy Strike in slot %d, Steelskin in slot %d (key %s), enabled "
                                + "= %b; player at %s", player.getLevel(), player.getLife(), player.getMana(), gem(steel),
                        slotOf(GemType.HEAVY_STRIKE), slot, player.getSkillBar().getKeyName(slot),
                        player.isGemEnabled(steel), place()));
            });
            then(20, () -> {
                FrameCapture.request("steelskin_use_ready");
                note("AC5 steelskin_use_ready: on cooldown = " + player.getCooldowns().isOnCooldown(steel) + ", sweep cover "
                        + player.getCooldowns().cooldownShare(steel) + " (no sweep), buff icons " + player.getBuffs().size());
            });
            then(1, () -> {
                lastInstant = zone.getCombat().getLog().getUsedInstant();
                manaBefore = player.getMana();
                phase = 1;
                press();
            });
            // The rest follows the updates since the use (everyUpdate), and stops the game itself.
            then(100000, () -> {
            });
        }

        private void press() {
            pressKey(game, key, true);
            releaseAt = tick + 1;
        }

        // The player on open sand well away from the Dying Exile (whose name label would hide
        // the floating numbers over the player's head), with open sand all round for the Drowned.
        private void standOnOpenSand() {
            double[][] offsets = {{420, 120}, {380, -160}, {300, 260}, {-380, 200}, {260, 0}};
            for (double[] offset : offsets) {
                double x = player.getFeetX() + offset[0];
                double y = player.getFeetY() + offset[1];
                if (zone.isOpenGround(x, y) && zone.isOpenGround(x + 170, y) && zone.isOpenGround(x - 170, y)
                        && zone.isOpenGround(x, y + 120) && zone.isOpenGround(x, y - 120)) {
                    player.respawn(x, y);
                    paintGroundAround(zone, player);
                    return;
                }
            }
            moveAwayFromSpawn();
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, key, false);
                releaseAt = -1;
            }
            boolean used = zone.getCombat().getLog().getUsedInstant() != lastInstant;
            lastInstant = zone.getCombat().getLog().getUsedInstant();
            if (removeDrownedAt >= 0 && tick >= removeDrownedAt) {
                endHitTest();
                removeDrownedAt = -1;
            }
            if (sinceUse >= 0) {
                sinceUse++;
            }
            switch (phase) {
                case 1 -> firstUse(used);
                case 2 -> hitTest(used);
                case 3 -> speedRun(used);
                default -> {
                }
            }
        }

        // AC5, AC6 and the in-game refusal: the shots at 60 and 120 updates after the use.
        private void firstUse(boolean used) {
            if (used) {
                sinceUse = 0;
                note(String.format(java.util.Locale.ROOT, "use: Steelskin used through key %s: mana %.2f -> %.2f "
                                + "(spent about %.0f), guard up %b (limit %.0f), playing an attack = %b (instant: none), "
                                + "buff \"%s\" %d updates, cooldown on hold = %b",
                        player.getSkillBar().getKeyName(slot), manaBefore, player.getMana(), manaBefore - player.getMana(),
                        player.isGuarded(), player.getGuardLeft(), player.getState() == Creature.State.ATTACK,
                        player.getGuardBuff().getName(), player.getGuardBuff().getUpdatesLeft(),
                        player.getCooldowns().getCooldown(steel).remaining() == 180));
                return;
            }
            if (sinceUse == 60) {
                FrameCapture.request("steelskin_use_active");
                Buff buff = player.getGuardBuff();
                note(String.format(java.util.Locale.ROOT, "AC5 steelskin_use_active (60 updates after the use): sweep "
                                + "cover %.3f (not the whole icon = %b; buff left %d + cooldown %d over 90 + 180), seconds "
                                + "shown %s; buff icon \"%s\" picture %s, number under it %d; guard left %.0f",
                        player.getCooldowns().cooldownShare(steel), player.getCooldowns().cooldownShare(steel) < 1, buff.getUpdatesLeft(),
                        player.getCooldowns().getCooldown(steel).remaining(), f1(player.getCooldowns().cooldownSecondsLeft(steel)), buff.getName(),
                        buff.getPicture(), buff.getSecondsShown(Player.getUpdatesPerSecond()), player.getGuardLeft()));
            } else if (sinceUse == 62) {
                note(String.format(java.util.Locale.ROOT, "AC5 sweep cover drawn on slot %d in the shot's frame: %.3f",
                        slot, zone.getHud().sweepDrawnOn(slot)));
            } else if (sinceUse == 120) {
                FrameCapture.request("steelskin_use_cooldown");
                double share = player.getCooldowns().cooldownShare(steel);
                note(String.format(java.util.Locale.ROOT, "AC6 steelskin_use_cooldown (120 updates after the use): "
                                + "guard up %b, buff icons %d; cooldown left %d of 180 updates, sweep fraction %.3f "
                                + "(1 - 30/180 = 0.833, within 0.03 = %b), seconds shown %s",
                        player.isGuarded(), player.getBuffs().size(), player.getCooldowns().getCooldown(steel).remaining(), share,
                        Math.abs(share - (1 - 30.0 / 180)) <= 0.03, f1(player.getCooldowns().cooldownSecondsLeft(steel))));
            } else if (sinceUse == 122) {
                note(String.format(java.util.Locale.ROOT, "AC6 sweep fraction drawn on slot %d in the shot's frame: %.3f",
                        slot, zone.getHud().sweepDrawnOn(slot)));
            } else if (sinceUse == 125) {
                manaAtRefusal = player.getMana();
                refusedBefore = zone.getCombat().getLog().getRefusedOnCooldown();
                usesAtRefusal = zone.getCombat().getLog().getUsedInstant();
                press();
            } else if (sinceUse == 128) {
                FrameCapture.request("steelskin_use_refused");
                note(String.format(java.util.Locale.ROOT, "in-game refusal: key pressed 125 updates after the use -> "
                                + "refused %d time(s), used again = %b, mana %.2f -> %.2f (regeneration only), line \"%s\"",
                        zone.getCombat().getLog().getRefusedOnCooldown() - refusedBefore, usesAtRefusal != zone.getCombat().getLog().getUsedInstant(),
                        manaAtRefusal, player.getMana(), zone.getClosedLine()));
            } else if (sinceUse > 128 && !player.getCooldowns().isOnCooldown(steel)) {
                note("ready again " + sinceUse + " updates after the use (expected about 270); the slot flashes for "
                        + player.getCooldowns().readyFlashLeft(steel) + " updates");
                startHitTest();
            }
        }

        // AC7: a second use, a Drowned next to the player; the shot right after its first hit on the guard.
        private void startHitTest() {
            phase = 2;
            hitTries++;
            manaBefore = player.getMana();
            press();
        }

        private void hitTest(boolean used) {
            if (used) {
                sinceUse = 0;
                guardAtUse = player.getGuardLeft();
                // The Drowned can't miss (no evasion), so its first blow lands during the 1.5 s guard.
                // A level 8 one (the Strand's are level 1): its blow is big enough for both numbers
                // to read clearly after the Plate Vest's armour.
                setStat(player, Stat.EVASION, 0);
                double[] at = openNear(70);
                drowned = new Monster(at[0], at[1], 300 + hitTries, HIT_TEST_LEVEL);
                zone.prepare(drowned);
                drowned.face(Engine.Facing.fromVector(player.getFeetX() - at[0], player.getFeetY() - at[1]));
                zone.getInstance().addMonsterNow(drowned);
                note(String.format(java.util.Locale.ROOT, "AC7 try %d: Steelskin used again, guard limit %.0f; a Drowned "
                                + "(attacks; level %d, life %.0f) put %.0f px from the player; player evasion %.0f, armour %.0f",
                        hitTries, guardAtUse, drowned.getLevel(), drowned.getMaximumLife(),
                        Math.hypot(at[0] - player.getFeetX(), at[1] - player.getFeetY()), player.getEvasion(),
                        player.getArmour()));
                return;
            }
            if (drowned == null) {
                return;
            }
            if (player.getGuardLeft() < guardAtUse - 1e-9 || (!player.isGuarded() && player.getLastHitAbsorbed() > 0)) {
                FrameCapture.request("steelskin_hit");
                double absorbed = player.getLastHitAbsorbed();
                double lost = player.getLastHitLifeLost();
                note(String.format(java.util.Locale.ROOT, "AC7 steelskin_hit, %d updates after the use: the Drowned's "
                                + "hit after the player's armour %.1f, absorbed %.1f (%.0f%%, blue-grey number), life lost "
                                + "%.1f (red number), guard left %.1f, guard up %b; floating numbers now %d; the Drowned "
                                + "at (%.0f, %.0f), %.0f px from the player, state %s, in the zone = %b",
                        sinceUse, absorbed + lost, absorbed, absorbed / (absorbed + lost) * 100, lost,
                        player.getGuardLeft(), player.isGuarded(), zone.getCombat().countDamageNumbers(), drowned.getFeetX(),
                        drowned.getFeetY(), Math.hypot(drowned.getFeetX() - player.getFeetX(),
                                drowned.getFeetY() - player.getFeetY()), drowned.getState(),
                        zone.getInstance().getMonsters().contains(drowned)));
                // The Drowned stays a few updates, so the shot's frame still has it.
                removeDrownedAt = tick + 5;
                phase = 3;
                return;
            }
            if (!player.isGuarded()) {
                note("AC7 try " + hitTries + ": the guard ended with no hit on it; trying again once the skill is ready");
                endHitTest();
                phase = hitTries < 4 ? 4 : 3;
            }
        }

        private void endHitTest() {
            zone.getInstance().removeMonsterNow(drowned);
            drowned = null;
            player.getStats().removeSource(COMBAT_SOURCE);
        }

        // An open spot at that distance from the player, or the player's own feet.
        private double[] openNear(double distance) {
            for (int step = 0; step < 16; step++) {
                double angle = step * Math.PI / 8;
                double x = player.getFeetX() + distance * Math.cos(angle);
                double y = player.getFeetY() + distance * Math.sin(angle);
                if (zone.isOpenGround(x, y)) {
                    return new double[]{x, y};
                }
            }
            return new double[]{player.getFeetX(), player.getFeetY()};
        }

        // AC10: eight standing Drowned around; five uses, each once the last cooldown is over.
        private void speedRun(boolean used) {
            if (frames.isEmpty() && speedUses == 0 && !used) {
                if (player.getCooldowns().isOnCooldown(steel) || player.isGuarded() || drowned != null) {
                    return;
                }
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4;
                    addDrowned(player.getFeetX() + 170 * Math.cos(angle), player.getFeetY() + 120 * Math.sin(angle),
                            400 + i, 100);
                }
                note("AC10 speed run: 8 standing Drowned around the player, Steelskin used " + SPEED_USES
                        + " times, each once the last cooldown is over");
            }
            frames.add(game.getLastFrameMillis());
            if (used) {
                speedUses++;
            }
            if (speedUses < SPEED_USES && releaseAt < 0 && !player.getCooldowns().isOnCooldown(steel)) {
                press();
            }
            if (speedUses >= SPEED_USES && !player.getCooldowns().isOnCooldown(steel)) {
                note(frameTimeSummary("AC10 all " + speedUses + " uses", frames));
                note(frameLimits("AC10 all " + speedUses + " uses", frames));
                java.util.List<Double> first = frames.subList(0, Math.min(SAMPLE, frames.size()));
                note(frameTimeSummary("AC10 first " + first.size() + " updates", first));
                note(frameLimits("AC10 first " + first.size() + " updates", first));
                phase = 5;
                game.stop();
            }
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            // Between two tries of the hit test: wait for the cooldown, then use again.
            if (phase == 4 && !player.getCooldowns().isOnCooldown(steel)) {
                startHitTest();
            }
        }
    }
}
