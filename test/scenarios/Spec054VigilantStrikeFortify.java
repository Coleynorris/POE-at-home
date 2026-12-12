package scenarios;

import Exile.combat.ActiveSkill;
import Exile.combat.Buff;
import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.combat.Defences;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.items.QuestRewards;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillCooldowns;
import Exile.combat.SkillStats;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.setStat;

// The capture scenarios of spec 054-vigilant-strike-fortify:
// Vigilant Strike hits hard, has a cooldown and gives Fortify, a buff that lowers the damage you take.
public final class Spec054VigilantStrikeFortify {
    private Spec054VigilantStrikeFortify() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("vigilant_strike_numbers", VigilantStrikeNumbers::new);
        registry.register("vigilant_strike_use", VigilantStrikeUse::new);
    }

    // AC1, AC2, AC4-AC7, AC10 and Scope 5 on players made for the numbers (the weapon check through
    // the real player's skill bar), then the tooltip at levels 1 and 4 (AC8).
    static class VigilantStrikeNumbers extends VigilantScript {
        private static final int[] MANA = {7, 7, 7, 7};
        private static final int[] PLAYER_LEVELS = {4, 6, 9, 12};
        private static final int[] TABLE = {19020, 20430, 21970, 23570};

        @Override
        protected String name() {
            return "vigilant_strike_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                levels();
                reward();
                damage();
                fortifyHits();
                cooldownTiming();
                otherSkills();
                levelCheck();
            });
            then(1, () -> {
                put(vigil, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> shoot("vigilant_strike_tooltip"));
            then(1, () -> vigil.setGemLevelAndExperience(4, GemLevels.experienceFor(GemType.VIGILANT_STRIKE, 4)));
            then(3, () -> shoot("vigilant_strike_tooltip_l4"));
            then(1, () -> {
                vigil.setGemLevelAndExperience(1, 0);
                bag.remove(vigil);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            weaponCheck(new Item(ItemBase.CRUDE_BOW), "Crude Bow");
            weaponCheck(new Item(ItemBase.DRIFTWOOD_WAND), "Driftwood Wand");
            weaponCheck(null, "bare hands");
            then(1, () -> {
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
                player.refreshSkills();
            });
        }

        private void levels() {
            GemType type = GemType.VIGILANT_STRIKE;
            note("AC1 Vigilant Strike: tags \"" + type.tagLine() + "\", colour " + type.getColour() + ", experience type "
                    + GemLevels.experienceType(type) + " (T:skillgems r280 GemProgression4), last level "
                    + GemLevels.lastLevel(type) + ", gem picture poe/gems/" + type.getPicture() + ".png, skill picture "
                    + "poe/skills/" + type.getPicture() + ".png, Fortify picture " + Player.FORTIFY_PICTURE);
            for (int level = 1; level <= 4; level++) {
                int i = level - 1;
                double reading = TABLE[i] / 100.0;
                boolean equal = type.getManaCost(level) == MANA[i] && type.getCooldownMillis(level) == 4000
                        && type.getPlayerLevelFor(level) == PLAYER_LEVELS[i] && type.getAttackSpeedChange(level) == -15
                        && Math.abs(type.getEffectiveness(level) - reading) < 1e-9 && type.getCooldownGroup(level) == 36;
                note(String.format(java.util.Locale.ROOT, "AC1 level %d: mana cost %d / cooldown %d ms / player level %d "
                                + "/ damage effectiveness %.1f%% / attack speed change %.0f%% (table %d / 4000 / %d / "
                                + "BaseMultiplier %d read as %d / 100 = %.1f%% / -15), cooldown group %d, stored uses %d: "
                                + "equal = %b (T:grantedeffectsperlevel r%d, T:grantedeffectstatsetsperlevel r%d)",
                        level, type.getManaCost(level), type.getCooldownMillis(level), type.getPlayerLevelFor(level),
                        type.getEffectiveness(level), type.getAttackSpeedChange(level), MANA[i], PLAYER_LEVELS[i],
                        TABLE[i], TABLE[i], reading, type.getCooldownGroup(level),
                        GemLevels.cooldown(type, level).storedUses(), equal, 38751 + level, 38525 + level));
            }
            note(String.format(java.util.Locale.ROOT, "AC1 spec issue (kept as the spec says): the spec reads "
                            + "BaseMultiplier / 100 (190.2%%). The same column of Heavy Strike holds 12430 at level 1 "
                            + "(T:grantedeffectstatsetsperlevel r13094), which this game reads as 100 + 12430 / 100 = "
                            + "%.1f%% (Heavy Strike unchanged); read that way Vigilant Strike would deal 290.2%%. Poewiki "
                            + "gives 222%% (a reviewer's reading). A human should settle the reading",
                    GemType.HEAVY_STRIKE.getEffectiveness(1)));
            note(String.format(java.util.Locale.ROOT, "AC1 Fortify duration %d ms (%d updates; T:grantedeffectstatsets "
                            + "r5094 gain_fortify_on_melee_hit_ms), damage taken multiplier %.2f (20%% less, poewiki, "
                            + "unverified); buff name \"%s\", description \"%s\" (T:buffdefinitions r407)",
                    GemType.VIGILANT_STRIKE_FORTIFY_MILLIS, FORTIFY_UPDATES, Player.FORTIFY_DAMAGE_TAKEN,
                    Player.FORTIFY_NAME, Player.FORTIFY_DESCRIPTION));
        }

        // Scope 5: the gem the reward window of Breaking Some Eggs gives the Marauder.
        private void reward() {
            QuestRewards.Offer offer = QuestRewards.get().offer("a1q4");
            for (QuestRewards.Offered offered : offer.itemsFor(CharacterClass.MARAUDER)) {
                Item item = offered.makeItem();
                note("Scope 5 reward a1q4 (T:questrewards r" + offered.reward().row() + "): " + offered.name()
                        + ", built = " + offered.isBuilt() + (item == null ? "" : ", gem " + item.getName() + " level "
                        + item.getGemLevel() + ", picture poe/" + item.getBase().getPicture() + ".png"));
                if (offered.gem() == GemType.VIGILANT_STRIKE) {
                    Player who = new Player(CharacterClass.MARAUDER, 0, 0);
                    who.setLevel(4);
                    wearVigilant(who, item, null, null);
                    who.getSkillBar().refresh(who.getSkills());
                    int slot = -1;
                    for (int s = 0; s < SkillBar.SLOTS; s++) {
                        Skill skill = who.getSkillBar().skillIn(s, who.getSkills());
                        if (skill != null && skill.getGem() == item) {
                            slot = s;
                        }
                    }
                    note("Scope 5 the reward gem socketed in a Plate Vest: skill made = " + (skillOfGem(who, item) != null)
                            + ", on the skill bar in slot " + slot + ", enabled at player level 4 = "
                            + who.isGemEnabled(item) + ", use -> " + use(who, item));
                }
            }
        }

        // AC2: the strike's numbers with the club next to Heavy Strike's.
        private void damage() {
            heavyStrike.setGemLevelAndExperience(1, 0);
            SkillStats strike = new ActiveSkill(vigil).computeStats(player);
            SkillStats heavy = new ActiveSkill(heavyStrike).computeStats(player);
            double normal = player.getAttacksPerSecond();
            double mods = player.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            double min = player.getExactAttackMinDamage();
            double max = player.getExactAttackMaxDamage();
            note(String.format(java.util.Locale.ROOT, "AC2 weapon %s (%.1f-%.1f physical, attack time %d ms = %.3f "
                            + "attacks per second), the player's start physical modifiers x%.3f, no supports (SkillStats): "
                            + "Vigilant Strike level 1 %.2f-%.2f (expected %.1f x 1.902 x %.3f = %.2f to %.1f x 1.902 x %.3f "
                            + "= %.2f: equal = %b; before the modifiers %.2f-%.2f, the spec's 11.4-15.2), %.3f uses/s; "
                            + "Heavy Strike level 1 %.2f-%.2f (x2.243), %.3f uses/s; strike rate / normal rate = %.4f "
                            + "(0.85 = %b, 1.23 +-0.02 = %b); Fortify on hit %d ms",
                    club.getName(), min, max, player.getAttackTimeMillis(), normal, mods, strike.minPhysical,
                    strike.maxPhysical, min, mods, min * 1.902 * mods, max, mods, max * 1.902 * mods,
                    Math.abs(strike.minPhysical - min * 1.902 * mods) < 1e-6
                            && Math.abs(strike.maxPhysical - max * 1.902 * mods) < 1e-6,
                    min * 1.902, max * 1.902, strike.usesPerSecond, heavy.minPhysical, heavy.maxPhysical,
                    heavy.usesPerSecond, strike.usesPerSecond / normal, Math.abs(strike.usesPerSecond / normal - 0.85) < 1e-9,
                    Math.abs(strike.usesPerSecond - 1.23) <= 0.02, strike.fortifyMillis));
        }

        // AC5, AC6: Fortify's effect on hits taken, with and without Steelskin's guard, its end and its renewal.
        private void fortifyHits() {
            java.util.Random random = new java.util.Random(11);
            Item steelGem = ItemGenerator.gem(GemType.STEELSKIN);
            Item gem = ItemGenerator.gem(GemType.VIGILANT_STRIKE);
            Player who = fortifyPlayer(gem, steelGem);
            double life = who.getLife();
            who.takeHit(Damage.physical(10), random);
            double plain = life - who.getLife();
            note(String.format(java.util.Locale.ROOT, "AC5 a Drowned's hit of 10 after armour (armour %.0f: %.1f) without "
                            + "Fortify: life %.1f -> %.1f, lost %.1f (10 = %b), multiplier %.2f",
                    who.getArmour(), who.afterDefences(Damage.physical(10)), life, who.getLife(), plain,
                    Math.abs(plain - 10) < 1e-9, who.hitDamageTakenMultiplier()));
            who.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
            life = who.getLife();
            who.takeHit(Damage.physical(10), random);
            double fortified = life - who.getLife();
            note(String.format(java.util.Locale.ROOT, "AC5 the same hit Fortified (%s): life %.1f -> %.1f, lost %.1f "
                            + "(8 = %b), multiplier = %.2f", fortifyState(who), life, who.getLife(), fortified,
                    Math.abs(fortified - 8) < 1e-9, who.hitDamageTakenMultiplier()));
            Player.SkillUse guard = use(who, steelGem);
            life = who.getLife();
            double limit = who.getGuardLeft();
            who.takeHit(Damage.physical(10), random);
            note(String.format(java.util.Locale.ROOT, "AC5 Fortified with Steelskin's guard up (use -> %s, limit %.0f): "
                            + "the guard took %.2f (70%% of 8 = 5.6: %b), life lost %.2f (2.4 = %b), guard left %.1f",
                    guard, limit, who.getLastHitAbsorbed(), Math.abs(who.getLastHitAbsorbed() - 5.6) < 1e-9,
                    life - who.getLife(), Math.abs(life - who.getLife() - 2.4) < 1e-9, who.getGuardLeft()));

            // AC6: the stun roll's chance from what is lost, and the damage dealt unchanged.
            // AC6: Player.loseLife rolls Defences.stunChance(life actually lost, maximum life). A
            // player of 60 maximum life, so a 10 damage hit is above the 20% floor.
            Player small = fortifyPlayer(ItemGenerator.gem(GemType.VIGILANT_STRIKE), null);
            // Its own source: setStat's would take off the armour of 0 set the same way.
            small.getStats().removeSource("vigilant strike test");
            double without = small.getStats().get(Stat.MAXIMUM_LIFE);
            small.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 1000, "small life"));
            double perPoint = (small.getStats().get(Stat.MAXIMUM_LIFE) - without) / 1000;
            small.getStats().removeSource("small life");
            small.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, (60 - without) / perPoint, "small life"));
            small.respawn(0, 0);
            double max = small.getMaximumLife();
            life = small.getLife();
            small.takeHit(Damage.physical(10), random);
            double smallPlain = life - small.getLife();
            small.respawn(0, 0);
            small.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
            life = small.getLife();
            small.takeHit(Damage.physical(10), random);
            double smallFortified = life - small.getLife();
            note(String.format(java.util.Locale.ROOT, "AC6 stun chance of a 10 damage hit on a player of %.0f maximum "
                            + "life (Player.takeHit -> loseLife, chance = 2 x life lost / maximum life): without Fortify "
                            + "life lost %.1f, chance %.4f; Fortified life lost %.1f, chance %.4f (computed from the "
                            + "damage actually lost: 2 x 8 / 60 = 0.2667 = %b). At the 302 life above both are 0 (under "
                            + "the 20%% floor)", max, smallPlain, Defences.stunChance(smallPlain, max), smallFortified,
                    Defences.stunChance(smallFortified, max),
                    Math.abs(Defences.stunChance(smallFortified, max) - 16.0 / 60) < 1e-9));
            Player bare = fortifyPlayer(ItemGenerator.gem(GemType.VIGILANT_STRIKE), null);
            Skill skill = skillOfGem(bare, bare.getEquipment().get(EquipmentSlot.BODY_ARMOUR).getSockets().get(0).getGem());
            SkillStats before = skill.computeStats(bare);
            bare.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
            SkillStats after = skill.computeStats(bare);
            note(String.format(java.util.Locale.ROOT, "AC6 damage the player deals (Vigilant Strike, bare hands): without "
                            + "Fortify %.3f-%.3f, Fortified %.3f-%.3f: unchanged = %b",
                    before.minPhysical, before.maxPhysical, after.minPhysical, after.maxPhysical,
                    before.minPhysical == after.minPhysical && before.maxPhysical == after.maxPhysical));

            // Its end: 480 updates.
            Player timed = fortifyPlayer(ItemGenerator.gem(GemType.VIGILANT_STRIKE), null);
            timed.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
            int ended = -1;
            for (int update = 1; update <= 485; update++) {
                timed.update();
                if (ended < 0 && !timed.isFortified()) {
                    ended = update;
                }
                if (update == 240) {
                    note("AC5 update 240 of a Fortify: " + fortifyState(timed));
                }
            }
            life = timed.getLife();
            timed.takeHit(Damage.physical(10), random);
            note(String.format(java.util.Locale.ROOT, "AC5 Fortify ended at update %d (480 +-2 = %b); a hit of 10 at "
                            + "update 485: lost %.1f (10 again = %b)", ended, Math.abs(ended - 480) <= 2,
                    life - timed.getLife(), Math.abs(life - timed.getLife() - 10) < 1e-9));

            // Renewed by a second use at update 240.
            Player renewed = fortifyPlayer(ItemGenerator.gem(GemType.VIGILANT_STRIKE), null);
            renewed.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
            int renewedEnd = -1;
            for (int update = 1; update <= 800; update++) {
                renewed.update();
                if (update == 240) {
                    String was = fortifyState(renewed);
                    renewed.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
                    note("AC5 second Fortify at update 240: before " + was + "; after " + fortifyState(renewed)
                            + " (renewed to 8.0 s = " + (renewed.getFortifyBuff().getUpdatesLeft() == FORTIFY_UPDATES)
                            + ", stacks = " + fortifyCount(renewed) + ", buff icons " + renewed.getBuffs().size() + ")");
                }
                if (renewedEnd < 0 && update > 240 && !renewed.isFortified()) {
                    renewedEnd = update;
                }
            }
            note("AC5 the renewed Fortify ended at update " + renewedEnd + " (240 + 480 = 720)");
        }

        // AC4: the cooldown with the updates ticked here, Fortified the whole time, then after Fortify ended.
        private void cooldownTiming() {
            for (boolean fortifiedRun : new boolean[]{true, false}) {
                Item gem = ItemGenerator.gem(GemType.VIGILANT_STRIKE);
                Player who = fortifyPlayer(gem, null);
                String label = fortifiedRun ? "Fortified" : "Fortify over";
                if (fortifiedRun) {
                    who.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
                } else {
                    who.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
                    for (int i = 0; i < FORTIFY_UPDATES + 1; i++) {
                        who.update();
                    }
                    who.respawn(0, 0);
                }
                double before = who.getMana();
                Player.SkillUse first = use(who, gem);
                note(String.format(java.util.Locale.ROOT, "AC4 (%s) update 0: use -> %s, used = %b, mana spent %.0f, "
                                + "cooldown %d updates, Fortify %s", label, first, first == Player.SkillUse.USED,
                        before - who.getMana(), who.getCooldowns().getCooldown(gem).remaining(), who.isFortified() ? "up" : "not up"));
                int ready = -1;
                for (int update = 1; update <= 300; update++) {
                    who.update();
                    if (update == 120) {
                        double mana = who.getMana();
                        Player.SkillUse second = use(who, gem);
                        note(String.format(java.util.Locale.ROOT, "AC4 (%s) update 120: use -> %s, used = %b, mana "
                                        + "%.2f -> %.2f (unchanged = %b), message \"%s\", sweep cover %.3f, seconds shown %s, "
                                        + "Fortify %s", label, second, second == Player.SkillUse.USED, mana, who.getMana(),
                                mana == who.getMana(), second == Player.SkillUse.ON_COOLDOWN ? SkillCooldowns.ON_COOLDOWN : "-",
                                who.getCooldowns().cooldownShare(gem), f1(who.getCooldowns().cooldownSecondsLeft(gem)), who.isFortified() ? "up" : "not up"));
                    }
                    if (ready < 0 && !who.getCooldowns().isOnCooldown(gem)) {
                        ready = update;
                        note("AC4 (" + label + ") ready at update " + ready + " (240 +-2 = " + (Math.abs(ready - 240) <= 2)
                                + "), Fortify " + (who.isFortified() ? "up" : "not up"));
                    }
                    if (update == 241) {
                        double mana = who.getMana();
                        Player.SkillUse again = use(who, gem);
                        note(String.format(java.util.Locale.ROOT, "AC4 (%s) used at 241 = %b (%s, mana spent %.0f)",
                                label, again == Player.SkillUse.USED, again, mana - who.getMana()));
                        break;
                    }
                }
            }
        }

        // AC7: the other skills' costs and cooldowns, used twice in a row as before.
        private void otherSkills() {
            for (GemType type : new GemType[]{GemType.HEAVY_STRIKE, GemType.GROUND_SLAM, GemType.MOLTEN_STRIKE,
                    GemType.SHIELD_CRUSH, GemType.FIREBALL, GemType.STEELSKIN}) {
                Player who = new Player(CharacterClass.MARAUDER, 0, 0);
                who.setLevel(4);
                Item gem = ItemGenerator.gem(type);
                Skill skill = new ActiveSkill(gem);
                double mana = who.getMana();
                Player.SkillUse first = who.useSkill(skill, skill.computeStats(who));
                Player.SkillUse second = who.useSkill(skill, skill.computeStats(who));
                note(String.format(java.util.Locale.ROOT, "AC7 %s: mana cost %d, cooldown %d ms, two uses in a row -> "
                                + "%s, %s (mana %.0f -> %.0f), on cooldown after = %b",
                        type.getDisplayName(), skill.computeStats(who).shownManaCost(), type.getCooldownMillis(1), first,
                        second, mana, who.getMana(), who.getCooldowns().isOnCooldown(gem)));
            }
        }

        // AC10: the gem's player level requirement (4).
        private void levelCheck() {
            Item gem = ItemGenerator.gem(GemType.VIGILANT_STRIKE);
            Player who = new Player(CharacterClass.MARAUDER, 0, 0);
            who.setLevel(3);
            wearVigilant(who, gem, null, null);
            double mana = who.getMana();
            Player.SkillUse low = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC10 level too low: player level %d, the gem needs %d (unmet: "
                            + "%s): use -> %s, refused = %b, mana %.2f -> %.2f (spent %.0f)",
                    who.getLevel(), GemType.VIGILANT_STRIKE.getPlayerLevelFor(1), Requirements.of(gem).unmet(who), low,
                    low != Player.SkillUse.USED, mana, who.getMana(), mana - who.getMana()));
            who.setLevel(4);
            mana = who.getMana();
            Player.SkillUse enough = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC10 the same player at level 4: use -> %s, used = %b, mana spent %.0f",
                    enough, enough == Player.SkillUse.USED, mana - who.getMana()));
        }

        // AC10: one use through the skill bar key with this main hand (null: bare hands).
        private void weaponCheck(Item weapon, String label) {
            double[] mana = new double[2];
            boolean[] attacking = new boolean[1];
            then(1, () -> {
                if (weapon == null) {
                    player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                } else {
                    player.getEquipment().equip(EquipmentSlot.MAIN_HAND, weapon);
                }
                wearVigilant(player, vigil, null, null);
                player.respawn(player.getFeetX(), player.getFeetY());
                zone.getCombat().getLog().clearUseNeededShield();
                player.spendMana(10);
                mana[0] = player.getMana();
                placeMouse(MOUSE_AWAY);
                pressKey(game, keyOf(GemType.VIGILANT_STRIKE), true);
            });
            then(1, () -> {
                mana[1] = player.getMana();
                attacking[0] = player.getState() == Creature.State.ATTACK;
                pressKey(game, keyOf(GemType.VIGILANT_STRIKE), false);
            });
            then(60, () -> {
                boolean refused = zone.getCombat().getLog().didUseRefuseWeapon();
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                note(String.format(java.util.Locale.ROOT, "AC10 %s: weapon class \"%s\", allowed = %b; key pressed -> %s; "
                                + "mana before %.3f, one update later %.3f (spent %.2f, the cost is 7); attacking = %b%s",
                        label, player.getWeaponClass(), GemType.VIGILANT_STRIKE.allowsWeaponClass(player.getWeaponClass()),
                        refused ? "refused" : "used", mana[0], mana[1], mana[0] - mana[1] + regen, attacking[0],
                        refused ? "; refusal line \"" + zone.getClosedLine() + "\"" : ""));
            });
        }

        private void shoot(String shot) {
            FrameCapture.request(shot);
            note("AC8 " + shot + ": " + gem(vigil) + ", player level " + player.getLevel() + ", mouse on the gem = "
                    + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == vigil) + "; tooltip lines: "
                    + ItemTooltip.textOf(vigil, player) + "; red lines: " + ItemTooltip.warningsOf(vigil, player));
        }
    }

    // AC3, AC9, AC11: Vigilant Strike next to Heavy Strike on the skill bar in The Twilight Strand,
    // used on a Drowned (ready, the hit, 120 updates later), then a use at nothing, a miss, a hit on
    // two monsters (Ancestral Call), and four uses among eight Drowned for the frame times.
    static class VigilantStrikeUse extends VigilantScript {
        private static final int SPEED_USES = 4;
        private static final double LIFE = 5000;
        private int phase;
        private int tick;
        private int releaseAt = -1;
        private int key;
        private int slot;
        private int sinceUse = -1;
        private boolean wasOnCooldown;
        private Buff lastFortify;
        private double manaBefore;
        private double lifeBefore;
        private double standX;
        private double standY;
        private Monster target;
        private Monster second;
        private Item ancestral;
        private int speedUses;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "vigilant_strike_use";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                wearVigilant(player, vigil, null, null);
                standOnOpenSand();
                standX = player.getFeetX();
                standY = player.getFeetY();
                setStat(player, Stat.ACCURACY, 100000);
                double[] at = openNear(75);
                target = addDrowned(at[0], at[1], 541, LIFE);
                pointAtMonster(target);
                slot = slotOf(GemType.VIGILANT_STRIKE);
                key = keyOf(GemType.VIGILANT_STRIKE);
                note(String.format(java.util.Locale.ROOT, "setup: Marauder level %d (life %.0f, mana %.0f), %s in a "
                                + "Plate Vest, %s in the main hand; skill bar: Heavy Strike in slot %d, Vigilant Strike in "
                                + "slot %d (key %s), enabled = %b; a standing Drowned (life set to %.0f) %.0f px from the "
                                + "player (reach %.0f), the mouse on it; accuracy raised so the attack rolls hit",
                        player.getLevel(), player.getLife(), player.getMana(), gem(vigil), player.getWeaponClass(),
                        slotOf(GemType.HEAVY_STRIKE), slot, player.getSkillBar().getKeyName(slot),
                        player.isGemEnabled(vigil), LIFE, distanceTo(target), 130.0));
            });
            then(20, () -> {
                FrameCapture.request("vigilant_strike_use_ready");
                note("AC9 vigilant_strike_use_ready: on cooldown = " + player.getCooldowns().isOnCooldown(vigil) + ", sweep cover "
                        + player.getCooldowns().cooldownShare(vigil) + " (no sweep), Fortify " + fortifyState(player));
            });
            then(1, () -> {
                manaBefore = player.getMana();
                lifeBefore = target.getLife();
                phase = 1;
                press();
            });
            // The rest follows the updates (everyUpdate) and stops the game itself.
            then(100000, () -> {
            });
        }

        private void press() {
            pressKey(game, key, true);
            releaseAt = tick + 1;
        }

        private double distanceTo(Monster monster) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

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

        private double[] openNear(double distance) {
            for (int step = 0; step < 16; step++) {
                double angle = step * Math.PI / 8;
                double x = player.getFeetX() + distance * Math.cos(angle);
                double y = player.getFeetY() + distance * Math.sin(angle);
                if (zone.isOpenGround(x, y)) {
                    return new double[]{x, y};
                }
            }
            return new double[]{player.getFeetX() + distance, player.getFeetY()};
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, key, false);
                releaseAt = -1;
            }
            boolean onCooldown = player.getCooldowns().isOnCooldown(vigil);
            boolean used = onCooldown && !wasOnCooldown;
            wasOnCooldown = onCooldown;
            Buff fortify = player.getFortifyBuff();
            boolean granted = fortify != null && fortify != lastFortify;
            lastFortify = fortify;
            if (used) {
                sinceUse = 0;
            } else if (sinceUse >= 0) {
                sinceUse++;
            }
            switch (phase) {
                case 1 -> firstUse(used, granted);
                case 2 -> nothingInReach(used);
                case 3 -> miss(used);
                case 4 -> twoMonsters(used, granted);
                case 5 -> speedRun(used);
                default -> {
                }
            }
        }

        // AC3, AC9: the hit, its shot, and the shot 120 updates after the use.
        private void firstUse(boolean used, boolean granted) {
            if (used) {
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                note(String.format(java.util.Locale.ROOT, "AC3 use through key %s: used = true, mana %.2f -> %.2f "
                                + "(spent %.2f with this update's regeneration %.3f added back), cooldown %d updates, "
                                + "playing an attack = %b", player.getSkillBar().getKeyName(slot), manaBefore,
                        player.getMana(), manaBefore - player.getMana() + regen, regen,
                        player.getCooldowns().getCooldown(vigil).remaining(), player.getState() == Creature.State.ATTACK));
            }
            if (granted) {
                FrameCapture.request("vigilant_strike_use_hit");
                PlayerCombat.Struck struck = zone.getCombat().getLog().getLastStruck().isEmpty() ? null : zone.getCombat().getLog().getLastStruck().get(0);
                SkillStats stats = new ActiveSkill(vigil).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC3 vigilant_strike_use_hit, %d updates after the use: the "
                                + "hit landed = %b on the Drowned, rolled %.2f (inside %.2f-%.2f = %b), its life %.2f -> "
                                + "%.2f (lost %.2f after its armour %.0f); Fortify %s; Fortify granted by this use = %b",
                        sinceUse, zone.getCombat().getLog().didLastStrikeLand(), struck == null ? 0 : struck.hit().total(), stats.minPhysical,
                        stats.maxPhysical, struck != null && struck.hit().total() >= stats.minPhysical - 1e-9
                                && struck.hit().total() <= stats.maxPhysical + 1e-9,
                        lifeBefore, target.getLife(), lifeBefore - target.getLife(), target.getArmour(),
                        fortifyState(player), zone.getCombat().getLog().didLastUseFortify()));
                note(String.format(java.util.Locale.ROOT, "AC9 at the hit shot: sweep cover %.3f, seconds shown %s",
                        player.getCooldowns().cooldownShare(vigil), f1(player.getCooldowns().cooldownSecondsLeft(vigil))));
            }
            if (sinceUse == 2) {
                note(String.format(java.util.Locale.ROOT, "AC9 sweep cover drawn on slot %d just after the use: %.3f",
                        slot, zone.getHud().sweepDrawnOn(slot)));
            } else if (sinceUse == 120) {
                FrameCapture.request("vigilant_strike_use_cooldown");
                double share = player.getCooldowns().cooldownShare(vigil);
                note(String.format(java.util.Locale.ROOT, "AC9 vigilant_strike_use_cooldown (120 updates after the use): "
                                + "cooldown left %d of 240 updates, sweep fraction %.3f (0.50 +-0.04 = %b), seconds "
                                + "shown %s; Fortify %s", player.getCooldowns().getCooldown(vigil).remaining(), share,
                        Math.abs(share - 0.5) <= 0.04, f1(player.getCooldowns().cooldownSecondsLeft(vigil)), fortifyState(player)));
            } else if (sinceUse == 122) {
                note(String.format(java.util.Locale.ROOT, "AC9 sweep fraction drawn on slot %d in the shot's frame: %.3f",
                        slot, zone.getHud().sweepDrawnOn(slot)));
                // Scope 4: the mouse on the Fortify icon shows its name and the game's description.
                java.awt.Rectangle box = zone.getHud().buffFrameBox(player.getBuffs().indexOf(player.getFortifyBuff()));
                placeMouse(new java.awt.Point(box.x + box.width / 2, box.y + box.height / 2));
            } else if (sinceUse == 126) {
                FrameCapture.request("vigilant_strike_use_fortify_tooltip");
                Buff hovered = zone.getHud().buffAt(player, game.getMouse().getX(), game.getMouse().getY());
                note("Scope 4 vigilant_strike_use_fortify_tooltip: mouse on the buff icon at (" + game.getMouse().getX()
                        + ", " + game.getMouse().getY() + "), buff under it \"" + (hovered == null ? "none" : hovered.getName())
                        + "\", tooltip title \"" + (hovered == null ? "-" : hovered.getName()) + "\", line \""
                        + (hovered == null ? "-" : hovered.getDescription()) + "\"");
            } else if (sinceUse == 130) {
                pointAtMonster(target);
            } else if (sinceUse > 130 && !player.getCooldowns().isOnCooldown(vigil)) {
                note("ready again " + sinceUse + " updates after the use");
                // A use with nothing in reach: the Drowned moved far away.
                target.placeAt(standX + 500, standY);
                pointAtMonster(target);
                player.respawn(standX, standY);
                phase = 2;
                sinceUse = -1;
                press();
            }
        }

        // AC3: a use at nothing in reach gives no Fortify.
        private void nothingInReach(boolean used) {
            if (sinceUse == 70) {
                note(String.format(java.util.Locale.ROOT, "AC3 a use with no monster in reach (the Drowned %.0f px away): "
                                + "used = %b, strike hit = %b, fortify = %b (%s)", distanceTo(target),
                        player.getCooldowns().getCooldown(vigil) != null && player.getCooldowns().isOnCooldown(vigil), zone.getCombat().getLog().didLastStrikeLand(),
                        zone.getCombat().getLog().didLastUseFortify(), fortifyState(player)));
            } else if (sinceUse > 70 && !player.getCooldowns().isOnCooldown(vigil)) {
                player.respawn(standX, standY);
                double[] at = openNear(75);
                target.placeAt(at[0], at[1]);
                pointAtMonster(target);
                zone.getCombat().forceAttackRolls(false);
                lifeBefore = target.getLife();
                phase = 3;
                sinceUse = -1;
                press();
            }
        }

        // AC3: a use whose attack roll misses gives no Fortify.
        private void miss(boolean used) {
            if (sinceUse == 70) {
                note(String.format(java.util.Locale.ROOT, "AC3 a use that misses the Drowned %.0f px away "
                                + "(ZoneScene.forceAttackRolls(false)): used = true, strike hit = %b, its life %.1f -> "
                                + "%.1f, fortify = %b (%s)", distanceTo(target), zone.getCombat().getLog().didLastStrikeLand(), lifeBefore,
                        target.getLife(), zone.getCombat().getLog().didLastUseFortify(), fortifyState(player)));
                zone.getCombat().forceAttackRolls(true);
            } else if (sinceUse > 70 && !player.getCooldowns().isOnCooldown(vigil)) {
                // Two monsters at once: Ancestral Call linked to the strike, a second Drowned near.
                ancestral = ItemGenerator.gem(GemType.ANCESTRAL_CALL);
                wearVigilant(player, vigil, ancestral, null);
                player.respawn(standX, standY);
                double angle = Math.atan2(target.getFeetY() - standY, target.getFeetX() - standX) + Math.PI;
                double x = standX + 150 * Math.cos(angle);
                double y = standY + 150 * Math.sin(angle);
                if (!zone.isOpenGround(x, y)) {
                    x = standX + 150 * Math.cos(angle + Math.PI / 2);
                    y = standY + 150 * Math.sin(angle + Math.PI / 2);
                }
                second = addDrowned(x, y, 542, LIFE);
                pointAtMonster(target);
                phase = 4;
                sinceUse = -1;
                note("AC3 two monsters: " + gemsOf(player.getEquipment().get(EquipmentSlot.BODY_ARMOUR))
                        + " (Ancestral Call linked: its spirit strike hits a second monster with the same swing); "
                        + String.format(java.util.Locale.ROOT, "second Drowned %.0f px from the player", distanceTo(second))
                        + "; Fortify before the use: " + fortifyState(player));
                press();
            }
        }

        private void twoMonsters(boolean used, boolean granted) {
            if (granted) {
                int hits = 0;
                for (PlayerCombat.Struck struck : zone.getCombat().getLog().getLastStruck()) {
                    hits += struck.hit() != null ? 1 : 0;
                }
                note(String.format(java.util.Locale.ROOT, "AC3 a hit on two monsters at once: monsters struck %d, hits "
                                + "landed %d; Fortify %s; Fortify buffs %d (a single one = %b), %.1f s",
                        zone.getCombat().getLog().getLastStruck().size(), hits, fortifyState(player), fortifyCount(player),
                        fortifyCount(player) == 1, player.getFortifyBuff().getUpdatesLeft() / 60.0));
            }
            if (sinceUse > 70 && !player.getCooldowns().isOnCooldown(vigil)) {
                zone.getInstance().removeMonsterNow(second);
                wearVigilant(player, vigil, null, null);
                player.respawn(standX, standY);
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4 + Math.PI / 8;
                    addDrowned(standX + 170 * Math.cos(angle), standY + 120 * Math.sin(angle), 600 + i, LIFE);
                }
                pointAtMonster(target);
                note("AC11 speed run: 9 standing Drowned around the player (8 in a ring and the struck one), Vigilant "
                        + "Strike used " + SPEED_USES + " times, each once the last cooldown is over");
                phase = 5;
                sinceUse = -1;
            }
        }

        // AC11: four uses, each once the cooldown is over; the frame times all along.
        private void speedRun(boolean used) {
            frames.add(game.getLastFrameMillis());
            if (used) {
                speedUses++;
            }
            if (speedUses < SPEED_USES && releaseAt < 0 && !player.getCooldowns().isOnCooldown(vigil) && player.canAct()) {
                pointAtMonster(target);
                press();
            }
            if (speedUses >= SPEED_USES && !player.getCooldowns().isOnCooldown(vigil) && frames.size() >= SAMPLE) {
                note(frameTimeSummary("AC11 all " + speedUses + " uses", frames));
                note(frameLimits("AC11 all " + speedUses + " uses", frames));
                java.util.List<Double> first = frames.subList(0, SAMPLE);
                note(frameTimeSummary("AC11 first " + first.size() + " updates", first));
                note(frameLimits("AC11 first " + first.size() + " updates", first));
                note("AC11 Fortify at the end: " + fortifyState(player) + "; the struck Drowned's life "
                        + Math.round(target.getLife()));
                phase = 6;
                zone.getCombat().forceAttackRolls(null);
                game.stop();
            }
        }
    }
}
