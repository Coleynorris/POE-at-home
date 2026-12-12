package scenarios;

import Exile.combat.ActiveSkill;
import Exile.combat.Buff;
import Exile.combat.Damage;
import Exile.combat.Damageable;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.ui.NpcTalkPanel;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.world.QuestFlags;
import Exile.ui.QuestRewardWindow;
import Exile.items.Rarity;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillStats;
import Exile.combat.Stat;
import Exile.combat.Totem;
import Exile.combat.Warcry;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 060-warcries:
// Enduring Cry and Intimidating Cry are warcries that taunt nearby monsters and give a short buff.
public final class Spec060Warcries {
    private Spec060Warcries() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("warcry_numbers", WarcryNumbers::new);
        registry.register("warcry_use", WarcryUse::new);
    }

    // AC1-AC6 and AC9 on players and monsters made for the numbers (AC3 with Drowned in the zone), then
    // the tooltip of Enduring Cry in the open inventory (AC7).
    static class WarcryNumbers extends WarcryScript {
        private static final int[] PLAYER_LEVELS = {10, 13, 17, 21, 25, 29};
        private static final int[] MANA = {13, 13, 14, 14, 15, 15};
        private static final int[] SPEED = {0, 2, 4, 6, 8, 10};
        private static final int[] DURATION = {2500, 2500, 2600, 2600, 2700, 2700};
        private final java.util.List<Monster> drowned = new java.util.ArrayList<>();
        private Monster outside;
        private Totem totem;

        @Override
        protected String name() {
            return "warcry_numbers";
        }

        @Override
        protected void script() {
            // then(wait, step): the step runs, then the script waits that many updates.
            then(1, () -> {
                player.setLevel(10);
                levels();
                power();
                enduringBuff();
                intimidatingBuff();
                refusals();
                reward(GemType.ENDURING_CRY);
                reward(GemType.INTIMIDATING_CRY);
            });
            // AC3 in the zone: a totem, three Drowned near it inside the radius and one outside.
            then(10, this::tauntSetUp);
            then(60, () -> {
                note("AC3 before the warcry (10 updates after the totem): " + targets());
                Player.WarcryUse use = player.applyWarcry(enduring, zone.getInstance().getMonsters());
                note("AC3 the warcry's end (Player.applyWarcry, as ZoneScene.finishCast calls it): power " + use.power()
                        + ", taunted " + use.taunted().size() + " monsters; " + targets());
            });
            then(60, () -> note("AC3 1.0 s after: " + targets()));
            then(54, () -> note("AC3 2.0 s after: " + targets()));
            then(9, () -> note("AC3 2.9 s after (taunt still on = " + stillTaunted() + "): " + targets()));
            then(3, () -> {
                note("AC3 3.05 s after: " + targets());
            });
            then(1, () -> {
                note("AC3 3.1 s after: the taunt is over = " + !stillTaunted() + "; the monsters choose by the old rule "
                        + "(a standing totem within its radius taunts them, else the player): " + targets() + "; totem "
                        + "taunts them now = " + totemTaunts());
                zone.getInstance().removeMonstersNowIf(monster -> drowned.contains(monster) || monster == outside);
                player.removeTotems();
                player.respawn(player.getFeetX(), player.getFeetY());
            });
            then(3, () -> {
                put(enduring, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(2, () -> pressKey(game, KeyEvent.VK_I, false));
            then(3, () -> placeMouse(panel.cellCentre(3, 1)));
            then(1, () -> {
                FrameCapture.request("warcry_tooltip");
                note("AC7 warcry_tooltip: " + gem(enduring) + ", player level " + player.getLevel() + ", mouse on the gem = "
                        + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == enduring) + "; tooltip lines: "
                        + ItemTooltip.textOf(enduring, player) + "; red lines: " + ItemTooltip.warningsOf(enduring, player));
                note("AC7 Intimidating Cry's tooltip lines: " + ItemTooltip.textOf(intimidating, player));
                note("AC7 GemType.describe(1): Enduring Cry " + GemType.ENDURING_CRY.describe(1) + "; Intimidating Cry "
                        + GemType.INTIMIDATING_CRY.describe(1) + "; level 6: " + GemType.ENDURING_CRY.describe(6)
                        + "; descriptions from T:activeskills r20 / r1278, whole (not shortened, wrapped at 68)");
            });
            then(3, () -> {
                bag.remove(enduring);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(1, () -> pressKey(game, KeyEvent.VK_I, false));
            then(1, () -> game.stop());
        }

        // AC1: the numbers of gem levels 1 to 6 of both gems against the table rows.
        private void levels() {
            boolean all = true;
            for (GemType type : new GemType[]{GemType.ENDURING_CRY, GemType.INTIMIDATING_CRY}) {
                boolean enduringType = type == GemType.ENDURING_CRY;
                note("AC1 " + type.getDisplayName() + ": tags \"" + type.tagLine() + "\", skill types " + type.getTags()
                        + " (T:activeskills " + (enduringType ? "r20" : "r1278") + "), warcry = " + type.isWarcry()
                        + ", colour " + type.getColour() + ", experience type " + GemLevels.experienceType(type)
                        + " (T:skillgems " + (enduringType ? "r17 Gems/SkillGemEnduringCry" : "r487 Gems/SkillGemIntimidatingCry")
                        + " ItemExperienceType GemProgression10: " + "GemProgression10".equals(GemLevels.experienceType(type))
                        + "), last level " + GemLevels.lastLevel(type) + ", gem picture poe/gems/" + type.getPicture()
                        + ".png, skill picture poe/skills/" + type.getPicture() + ".png");
                for (int level = 1; level <= 6; level++) {
                    int i = level - 1;
                    GemLevels.CooldownRow cooldown = GemLevels.cooldown(type, level);
                    long cast = Math.round(type.getWarcryCastMillis(level));
                    long expectedCast = Math.round(800 / (1 + SPEED[i] / 100.0));
                    boolean equal = type.getPlayerLevelFor(level) == PLAYER_LEVELS[i] && type.getManaCost(level) == MANA[i]
                            && type.getCooldownMillis(level) == 8000 && type.getWarcrySpeed(level) == SPEED[i]
                            && type.getWarcryDurationMillis(level) == DURATION[i] && cast == expectedCast
                            && cooldown.storedUses() == 1;
                    all &= equal;
                    note(String.format(java.util.Locale.ROOT, "AC1 %s level %d: player level %d / mana cost %d / cooldown "
                                    + "%d ms / cast time %d ms / warcry_speed_+%% %d / buff duration %d ms (expected %d / %d / "
                                    + "8000 / %d / %d / %d), stored uses %d, cooldown group %d: equal = %b "
                                    + "(T:grantedeffectsperlevel r%d, T:grantedeffectstatsetsperlevel r%d)",
                            type.getDisplayName(), level, type.getPlayerLevelFor(level), type.getManaCost(level),
                            type.getCooldownMillis(level), cast, type.getWarcrySpeed(level),
                            type.getWarcryDurationMillis(level), PLAYER_LEVELS[i], MANA[i], expectedCast, SPEED[i],
                            DURATION[i], cooldown.storedUses(), cooldown.group(), equal,
                            (enduringType ? 2875 : 53890) + level, (enduringType ? 2853 : 53356) + level));
                }
            }
            note("AC1 all twelve rows equal = " + all + "; cast time at level 1 = "
                    + Math.round(GemType.ENDURING_CRY.getWarcryCastMillis(1)) + " ms (800), at level 6 = "
                    + f2(GemType.ENDURING_CRY.getWarcryCastMillis(6)) + " ms (800 / 1.10 = 727.27)");
            Skill skill = new ActiveSkill(enduring);
            SkillStats stats = skill.computeStats(player);
            note(String.format(java.util.Locale.ROOT, "AC1 a use's numbers (ActiveSkill.computeStats): mana %.0f, uses per "
                            + "second %.3f (1000 / 800 = 1.250), damage %.0f-%.0f (base_deal_no_attack_damage); supported by "
                            + "Added Fire Damage %b, Increased Area of Effect %b, Faster Attacks %b",
                    stats.manaCost, stats.usesPerSecond, stats.minPhysical + stats.minFire, stats.maxPhysical + stats.maxFire,
                    GemType.ADDED_FIRE_DAMAGE.supports(GemType.ENDURING_CRY.getTags()),
                    GemType.INCREASED_AREA_OF_EFFECT.supports(GemType.ENDURING_CRY.getTags()),
                    GemType.FASTER_ATTACKS.supports(GemType.ENDURING_CRY.getTags())));
        }

        // AC2: the power counted around a player as monsters are added, the radius's edge, a dead monster.
        private void power() {
            Player who = cryPlayer(ItemGenerator.gem(GemType.ENDURING_CRY), null, 10);
            java.util.List<Monster> monsters = new java.util.ArrayList<>();
            for (int i = 0; i < 5; i++) {
                monsters.add(cryMonster(60 + 40 * i, 30, 6000 + i, "normal"));
            }
            int five = Warcry.power(who, monsters);
            Monster magic = cryMonster(-100, 50, 6010, "magic");
            monsters.add(magic);
            int seven = Warcry.power(who, monsters);
            Monster rare = cryMonster(0, -200, 6011, "rare");
            monsters.add(rare);
            int seventeen = Warcry.power(who, monsters);
            Monster unique = cryMonster(-150, -150, 6012, "unique");
            monsters.add(unique);
            int thirtySeven = Warcry.power(who, monsters);
            note(String.format(java.util.Locale.ROOT, "AC2 power around a player at (0, 0): five normal Drowned %d, + one "
                            + "magic (rarity %s) %d, + one rare (rarity %s) %d, + one unique (isUnique %b) %d (expected 5, 7, "
                            + "17, 37: %b); powers normal %d / magic %d / rare %d / unique %d (W:Warcry, unverified)", five,
                    magic.getRarity(), seven, rare.getRarity(), seventeen, unique.isUnique(), thirtySeven,
                    five == 5 && seven == 7 && seventeen == 17 && thirtySeven == 37, Warcry.POWER_NORMAL,
                    Warcry.POWER_MAGIC, Warcry.POWER_RARE, Warcry.POWER_UNIQUE));
            Monster inside = cryMonster(Warcry.RADIUS - 1, 0, 6020, "normal");
            Monster outsideEdge = cryMonster(0, Warcry.RADIUS + 1, 6021, "normal");
            note(String.format(java.util.Locale.ROOT, "AC2 radius %d units x %.1f px = %.1f px (348); a normal Drowned 1 px "
                            + "inside (%.1f px away) counts = %b (power %d), one 1 px outside (%.1f px) counts = %b (power %d)",
                    Warcry.RADIUS_UNITS, Player.PIXELS_PER_UNIT, Warcry.RADIUS, Warcry.RADIUS - 1,
                    Warcry.reaches(who, inside), Warcry.power(who, java.util.List.of(inside)), Warcry.RADIUS + 1,
                    Warcry.reaches(who, outsideEdge), Warcry.power(who, java.util.List.of(outsideEdge))));
            zone.prepare(rare);
            rare.takeDamage(1e9);
            note(String.format(java.util.Locale.ROOT, "AC2 the rare killed (dead = %b): power %d (37 - 10 = 27: %b; corpses "
                    + "do not count)", rare.isDead(), Warcry.power(who, monsters), Warcry.power(who, monsters) == 27));
        }

        // AC4: Enduring Cry's charges, regeneration, the charges' damage reduction and time.
        private void enduringBuff() {
            int[] powers = {5, 17, 37, 100};
            for (int power : powers) {
                Item gem = ItemGenerator.gem(GemType.ENDURING_CRY);
                Player who = cryPlayer(gem, null, 10);
                java.util.List<Monster> monsters = monstersOfPower(power, 6100 + power);
                Player.WarcryUse use = who.applyWarcry(gem, monsters);
                note(String.format(java.util.Locale.ROOT, "AC4 Enduring Cry at power %d (counted %d): endurance charges "
                                + "+%d -> %d held (floor(%d / 5) = %d, at most %d), life regeneration +%.1f%% of maximum life "
                                + "a second (2%% per 5 power, power counted up to %d), buff %d updates; %s", power, use.power(),
                        use.charges(), who.getEnduranceCharges(), power, power / 5, Player.MAX_ENDURANCE_CHARGES,
                        use.regenerationPercent(), Warcry.ENDURING_POWER_CAP, use.buffUpdates(), cryState(who)));
            }
            note("AC4 note: the spec's AC4 writes \"two charges\" at power 17, but Scope 4's rule floor(power / 5) "
                    + "(endurance_charge_granted_per_X_monster_power_during_endurance_warcry = 5) gives floor(17 / 5) = 3, "
                    + "the same count of 5-power steps that gives AC4's own +6 % regeneration at 17: the table's rule is used");
            // The regeneration over the buff's time, measured on the life (a testing +2000 maximum life, half lost).
            for (int power : new int[]{5, 17, 37}) {
                Item gem = ItemGenerator.gem(GemType.ENDURING_CRY);
                Player who = cryPlayer(gem, null, 10);
                who.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 2000, "warcry test"));
                who.setLifeForTesting(who.getMaximumLife() / 2.0);
                double other = who.getStats().get(Stat.LIFE_REGENERATION)
                        + who.getMaximumLife() * who.getStats().get(Stat.LIFE_REGENERATION_PERCENT) / 100;
                who.applyWarcry(gem, monstersOfPower(power, 6200 + power));
                double start = who.getLife();
                double percentDuring = who.getStats().get(Stat.LIFE_REGENERATION_PERCENT);
                int ended = -1;
                double gainedDuring = 0;
                for (int update = 1; update <= 240; update++) {
                    double before = who.getLife();
                    who.update();
                    if (ended < 0 && who.getEnduringCryBuff() == null) {
                        ended = update;
                        gainedDuring = before - start;
                    }
                }
                double perSecondAfter = who.getStats().get(Stat.LIFE_REGENERATION_PERCENT);
                double expected = (other + who.getMaximumLife() * Warcry.enduringRegenerationPercent(power) / 100)
                        * (ended - 1) / 60.0;
                note(String.format(java.util.Locale.ROOT, "AC4 power %d: maximum life %d (testing +2000), regeneration %% "
                                + "during the buff %.1f%% a second (other regeneration %.2f life a second), buff over after "
                                + "%d updates = %.2f s (2.5 +-0.1 = %b); life gained during it %.1f (expected %.1f, within 1 %% "
                                + "= %b); regeneration %% after it %.1f (0 = %b)", power, who.getMaximumLife(), percentDuring,
                        other, ended, ended / 60.0, Math.abs(ended / 60.0 - 2.5) <= 0.1, gainedDuring, expected,
                        Math.abs(gainedDuring - expected) <= 0.01 * expected, perSecondAfter, perSecondAfter == 0));
            }
            // A 10 physical hit on a player with no armour: 3 charges, then none.
            Item gem = ItemGenerator.gem(GemType.ENDURING_CRY);
            Player who = cryPlayer(gem, null, 10);
            who.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 2000, "warcry test"));
            who.respawn(0, 0);
            who.applyWarcry(gem, monstersOfPower(37, 6300));
            double before = who.getLife();
            who.takeHit(Damage.physical(10), new java.util.Random(1));
            double withCharges = before - who.getLife();
            Player bare = cryPlayer(ItemGenerator.gem(GemType.ENDURING_CRY), null, 10);
            bare.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 2000, "warcry test"));
            bare.respawn(0, 0);
            double bareBefore = bare.getLife();
            bare.takeHit(Damage.physical(10), new java.util.Random(1));
            double without = bareBefore - bare.getLife();
            note(String.format(java.util.Locale.ROOT, "AC4 a 10 physical hit, armour %.0f: with %d charges life lost %.2f "
                            + "(10 x (1 - 3 x %d%%) = 8.80: %b); with %d charges %.2f (10: %b)", who.getArmour(),
                    who.getEnduranceCharges(), withCharges, Player.ENDURANCE_PHYSICAL_REDUCTION,
                    Math.abs(withCharges - 8.8) < 1e-6, bare.getEnduranceCharges(), without, Math.abs(without - 10) < 1e-6));
            // The charges' time: gone after 10 s; a new charge at 5 s renews it.
            Item timedGem = ItemGenerator.gem(GemType.ENDURING_CRY);
            Player timed = cryPlayer(timedGem, null, 10);
            timed.applyWarcry(timedGem, monstersOfPower(17, 6400));
            int gone = -1;
            for (int update = 1; update <= 700 && gone < 0; update++) {
                timed.update();
                if (timed.getEnduranceCharges() == 0) {
                    gone = update;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC4 charges gained at update 0 (%d held): gone at update %d = %.2f s "
                    + "(10.0 +-0.1 = %b)", 3, gone, gone / 60.0, Math.abs(gone / 60.0 - 10) <= 0.1));
            Player renewed = cryPlayer(timedGem, null, 10);
            renewed.applyWarcry(timedGem, monstersOfPower(5, 6500));
            int renewedGone = -1;
            for (int update = 1; update <= 1000 && renewedGone < 0; update++) {
                if (update == 300) {
                    renewed.gainEnduranceCharges(1);
                    note(String.format(java.util.Locale.ROOT, "AC4 one charge at update 0, one more gained at update 300 "
                            + "(5 s): %d held, %s", renewed.getEnduranceCharges(), buffState(renewed.getEnduranceBuff())));
                }
                renewed.update();
                if (renewed.getEnduranceCharges() == 0) {
                    renewedGone = update;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC4 the renewed charges are gone at update %d = %.2f s (5 + 10 = 15 "
                    + "+-0.1 = %b: the new charge renewed the timer)", renewedGone, renewedGone / 60.0,
                    Math.abs(renewedGone / 60.0 - 15) <= 0.1));
        }

        // AC5: Intimidating Cry's movement speed, the empowered attacks, and the intimidated monsters.
        private void intimidatingBuff() {
            for (int power : new int[]{5, 17, 25, 37}) {
                Item gem = ItemGenerator.gem(GemType.INTIMIDATING_CRY);
                Player who = cryPlayer(gem, null, 10);
                double speedBefore = who.getSpeed();
                Player.WarcryUse use = who.applyWarcry(gem, monstersOfPower(power, 6600 + power));
                double speedDuring = who.getSpeed();
                int ended = -1;
                for (int update = 1; update <= 200 && ended < 0; update++) {
                    who.update();
                    if (who.getIntimidatingCryBuff() == null) {
                        ended = update;
                    }
                }
                double speedAfter = who.getSpeed();
                double raised = (speedDuring / speedBefore - 1) * 100;
                note(String.format(java.util.Locale.ROOT, "AC5 Intimidating Cry at power %d: movement speed +%d%% (3%% per 5 "
                                + "power, counted up to %d); speed %.3f px a update before, %.3f during (+%.1f%%), %.3f after "
                                + "(back = %b); the buff ended after %d updates = %.2f s", power, use.speedPercent(),
                        Warcry.INTIMIDATING_POWER_CAP, speedBefore, speedDuring, raised, speedAfter,
                        Math.abs(speedAfter - speedBefore) < 1e-9, ended, ended / 60.0));
            }
            // The empowered attacks: Heavy Strike (the gem in the vest's first socket, Intimidating Cry in the
            // third), bare hands; the same roll of a use with and without the empower.
            Item heavy = ItemGenerator.gem(GemType.HEAVY_STRIKE);
            Item gem = ItemGenerator.gem(GemType.INTIMIDATING_CRY);
            Player who = cryPlayer(heavy, gem, 10);
            Skill strike = skillOfGem(who, heavy);
            SkillStats plain = strike.computeStats(who);
            double plainHit = plain.rollHit(new java.util.Random(42)).physical();
            who.applyWarcry(gem, monstersOfPower(5, 6700));
            note("AC5 after the cast: " + cryState(who) + "; the icon's count = " + who.getIntimidatingCryBuff().getStacks());
            for (int attack = 1; attack <= 3; attack++) {
                SkillStats stats = strike.computeStats(who);
                Player.SkillUse used = who.useSkill(strike, stats);
                double hit = stats.rollHit(new java.util.Random(42)).physical();
                note(String.format(java.util.Locale.ROOT, "AC5 Heavy Strike use %d (%s): damage %.2f-%.2f, the same roll "
                                + "%.3f against %.3f without the buff: x%.3f (%s); empowered attacks left %d, icon count %d",
                        attack, used, stats.minPhysical, stats.maxPhysical, hit, plainHit, hit / plainHit,
                        attack <= 2 ? "x2 expected" : "x1 expected", who.getEmpoweredAttacks(),
                        who.getIntimidatingCryBuff() == null ? -1 : who.getIntimidatingCryBuff().getStacks()));
            }
            // The average over 200 rolls of empowered uses against 200 plain ones.
            double plainSum = 0;
            double empoweredSum = 0;
            java.util.Random rolls = new java.util.Random(43);
            for (int i = 0; i < 200; i++) {
                plainSum += plain.rollHit(rolls).physical();
            }
            for (int i = 0; i < 100; i++) {
                who.applyWarcry(gem, java.util.List.of());
                for (int a = 0; a < 2; a++) {
                    who.refillInTown();
                    SkillStats stats = strike.computeStats(who);
                    who.useSkill(strike, stats);
                    empoweredSum += stats.rollHit(rolls).physical();
                }
            }
            double ratio = empoweredSum / plainSum;
            note(String.format(java.util.Locale.ROOT, "AC5 200 empowered Heavy Strike rolls average %.3f, 200 plain ones "
                    + "%.3f: x%.3f (within 5 %% of x2 = %b)", empoweredSum / 200, plainSum / 200, ratio,
                    Math.abs(ratio - 2) <= 0.1));
            // Lost after 10 s with no attack.
            Item lostGem = ItemGenerator.gem(GemType.INTIMIDATING_CRY);
            Player idle = cryPlayer(lostGem, null, 10);
            idle.applyWarcry(lostGem, monstersOfPower(5, 6800));
            int lost = -1;
            for (int update = 1; update <= 700 && lost < 0; update++) {
                idle.update();
                if (idle.getEmpoweredAttacks() == 0) {
                    lost = update;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC5 no attack after the cast: the %d empowered attacks are lost at "
                    + "update %d = %.2f s (10.0 +-0.1 = %b)", Warcry.EMPOWERED_ATTACKS, lost, lost / 60.0,
                    Math.abs(lost / 60.0 - 10) <= 0.1));
            // Intimidated: the same 10 physical hit on a taunted Drowned and an untaunted one.
            Item cryGem = ItemGenerator.gem(GemType.INTIMIDATING_CRY);
            Player crier = cryPlayer(cryGem, null, 10);
            Monster taunted = cryMonster(100, 0, 6900, "normal");
            Monster apart = cryMonster(Warcry.RADIUS + 100, 0, 6901, "normal");
            crier.applyWarcry(cryGem, java.util.List.of(taunted, apart));
            Damage hit = Damage.physical(10);
            note(String.format(java.util.Locale.ROOT, "AC5 a 10 physical hit after the cast: on the taunted Drowned "
                            + "(intimidated = %b, armour %.0f) %.2f, on the one outside the radius (intimidated = %b) %.2f: "
                            + "x%.3f (10 %% more = %b)", taunted.isIntimidated(), taunted.getArmour(),
                    taunted.afterDefences(hit), apart.isIntimidated(), apart.afterDefences(hit),
                    taunted.afterDefences(hit) / apart.afterDefences(hit),
                    Math.abs(taunted.afterDefences(hit) / apart.afterDefences(hit) - 1.1) < 1e-9));
            for (int i = 0; i < TAUNT_UPDATES; i++) {
                taunted.updateTaunt();
            }
            note(String.format(java.util.Locale.ROOT, "AC5 after the %d updates of the taunt: taunted = %b, intimidated = "
                    + "%b, the same hit %.2f (no more raised = %b)", TAUNT_UPDATES, taunted.isTauntedByWarcry(),
                    taunted.isIntimidated(), taunted.afterDefences(hit), Math.abs(taunted.afterDefences(hit) - 10) < 1e-9));
        }

        // AC6: the refusals and the cost, for Enduring Cry (the cast cut by death is in warcry_use).
        private void refusals() {
            Item gem = ItemGenerator.gem(GemType.ENDURING_CRY);
            Player who = cryPlayer(gem, null, 10);
            double before = who.getMana();
            Player.SkillUse first = use(who, gem);
            double after = who.getMana();
            note(String.format(java.util.Locale.ROOT, "AC6 a use: %s, mana %.2f -> %.2f (spent %.2f = 13: %b, once, at the "
                            + "start of the cast: ZoneScene plays the 800 ms cast after this), cooldown %d updates (480)",
                    first, before, after, before - after, Math.abs(before - after - 13) < 1e-9,
                    who.getCooldowns().getCooldown(gem).remaining()));
            String state = cryState(who);
            run(who, 120);
            double mana = who.getMana();
            String atTwo = cryState(who);
            Player.SkillUse again = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC6 a second use 2 s later (cooldown %.2f s left): %s (\"on "
                            + "cooldown\" = %b), mana %.2f -> %.2f (unchanged = %b), changes nothing = %b (state at the use: %s)",
                    who.getCooldowns().cooldownSecondsLeft(gem), again, again == Player.SkillUse.ON_COOLDOWN, mana, who.getMana(),
                    mana == who.getMana(), atTwo.equals(cryState(who)), state));
            int ready = -1;
            for (int update = 121; update <= 600 && ready < 0; update++) {
                who.update();
                if (!who.getCooldowns().isOnCooldown(gem)) {
                    ready = update;
                }
            }
            note("AC6 ready again at update " + ready + " (480 +-2 = " + (Math.abs(ready - 480) <= 2) + ")");
            Item poorGem = ItemGenerator.gem(GemType.ENDURING_CRY);
            Player poor = cryPlayer(poorGem, null, 10);
            poor.spendMana(poor.getMana() - 12);
            double poorMana = poor.getMana();
            Player.SkillUse broke = use(poor, poorGem);
            note(String.format(java.util.Locale.ROOT, "AC6 mana %.0f under the cost 13: %s (refused = %b), mana %.0f (as it "
                    + "was = %b), on cooldown = %b", poorMana, broke, broke == Player.SkillUse.NO_MANA, poor.getMana(),
                    poorMana == poor.getMana(), poor.getCooldowns().isOnCooldown(poorGem)));
            Item lowGem = ItemGenerator.gem(GemType.ENDURING_CRY);
            Player low = cryPlayer(lowGem, null, 9);
            double lowMana = low.getMana();
            Player.SkillUse tooLow = use(low, lowGem);
            note(String.format(java.util.Locale.ROOT, "AC6 player level %d with the level 1 gem (needs %d; unmet %s): %s "
                            + "(\"level too low\" = %b), mana unchanged = %b", low.getLevel(),
                    GemType.ENDURING_CRY.getPlayerLevelFor(1), Requirements.of(lowGem).unmet(low), tooLow,
                    tooLow == Player.SkillUse.GEM_DISABLED, lowMana == low.getMana()));
        }

        // AC9: The Caged Brute's reward window (a1q2) offers the gem; taking it gives a level 1 gem that goes in a
        // socket and on the skill bar.
        private void reward(GemType type) {
            QuestFlags flags = game.getQuestFlags();
            java.util.Set<String> kept = new java.util.TreeSet<>(flags.getFlags());
            NpcTalkPanel talk = zone.getTalkPanel();
            flags.set("a1q2-KilledBrutus");
            boolean opened = talk.openReward("a1q2");
            QuestRewardWindow window = talk.getReward();
            int at = -1;
            StringBuilder cells = new StringBuilder();
            for (int i = 0; window != null && i < window.getCells().size(); i++) {
                QuestRewardWindow.Cell cell = window.getCells().get(i);
                cells.append(i == 0 ? "" : ", ").append(cell.getName()).append(cell.isAvailable() ? " (available)"
                        : " (not built)").append(" T:questrewards r").append(cell.getOffered().reward().row());
                at = cell.getOffered().gem() == type ? i : at;
            }
            QuestRewardWindow.Result result = window == null || at < 0 ? null : window.take(at);
            Item got = window == null ? null : window.getLastTaken();
            boolean inBag = false;
            for (Inventory.Placed placed : bag.getItems()) {
                inBag |= placed.item() == got;
            }
            note("AC9 the a1q2 window (a1q2-KilledBrutus set) opened = " + opened + ", it offers the Marauder " + cells
                    + "; offers " + type.getDisplayName() + " = " + (at >= 0) + "; take -> " + result + ", taken = "
                    + (result == QuestRewardWindow.Result.TAKEN) + ", item \"" + (got == null ? "none" : got.getName())
                    + "\" level " + (got == null ? 0 : got.getGemLevel()) + " in the inventory = " + inBag);
            if (got != null) {
                bag.remove(got);
                Player who = cryPlayer(got, null, 10);
                int slot = -1;
                for (int s = 0; s < SkillBar.SLOTS; s++) {
                    Skill skill = who.getSkillBar().skillIn(s, who.getSkills());
                    slot = skill != null && skill.getGem() == got ? s : slot;
                }
                Player.SkillUse used = use(who, got);
                note("AC9 the reward gem socketed in a Plate Vest of a level 10 Marauder: socketed = "
                        + who.isSocketedInWornGear(got) + ", skill made = " + (skillOfGem(who, got) != null)
                        + ", on the skill bar in slot " + slot + " (key " + (slot < 0 ? "-" : who.getSkillBar().getKeyName(slot))
                        + "), enabled = " + who.isGemEnabled(got) + "; a use -> " + used);
            }
            talk.close();
            flags.clearAll();
            for (String flag : kept) {
                flags.set(flag);
            }
        }

        // AC3's set-up around the playing Marauder: a Decoy Totem 200 px away, three Drowned near it inside the
        // warcry's radius, one Drowned outside it on the other side.
        private void tauntSetUp() {
            double[][] offsets = {{200, 0}, {260, -60}, {280, 60}, {300, 0}, {-420, 0}, {100, 0}, {-200, 0}};
            double turn = openTurn(offsets);
            paintGroundAround(zone, player);
            double[] totemAt = turned(offsets[0], turn);
            totem = player.placeTotem(ItemGenerator.gem(GemType.DECOY_TOTEM), totemAt[0], totemAt[1]);
            for (int i = 1; i <= 3; i++) {
                double[] at = turned(offsets[i], turn);
                drowned.add(addWalker(new Monster(at[0], at[1], 6950 + i)));
            }
            double[] far = turned(offsets[4], turn);
            outside = addWalker(new Monster(far[0], far[1], 6960));
            StringBuilder places = new StringBuilder();
            for (Monster monster : allFour()) {
                places.append(String.format(java.util.Locale.ROOT, "%.0f px from the player, %.0f px from the totem; ",
                        distance(monster, player.getFeetX(), player.getFeetY()),
                        distance(monster, totem.getFeetX(), totem.getFeetY())));
            }
            note(String.format(java.util.Locale.ROOT, "AC3 set-up: the playing Marauder at (%.0f, %.0f); a Decoy Totem "
                            + "%.0f px away (taunt radius %.0f px); Drowned: %swarcry radius %.0f px",
                    player.getFeetX(), player.getFeetY(), distance(totem, player.getFeetX(), player.getFeetY()),
                    Totem.TAUNT_RADIUS, places, Warcry.RADIUS));
        }

        private Monster addWalker(Monster monster) {
            zone.prepare(monster);
            zone.getInstance().addMonsterNow(monster);
            return monster;
        }

        private java.util.List<Monster> allFour() {
            java.util.List<Monster> all = new java.util.ArrayList<>(drowned);
            all.add(outside);
            return all;
        }

        private String targets() {
            StringBuilder text = new StringBuilder();
            int i = 1;
            for (Monster monster : allFour()) {
                text.append(String.format(java.util.Locale.ROOT, "Drowned %d (%s, %.0f px away): taunted = %b, taunter = "
                                + "%s, target = %s, taunt %d updates left, chasing; ", i, monster == outside ? "outside"
                                : "inside", distance(monster, player.getFeetX(), player.getFeetY()),
                        monster.isTauntedByWarcry(), taunterName(monster, player), targetName(monster, player),
                        monster.getTauntUpdatesLeft()));
                i++;
            }
            return text.toString();
        }

        private boolean stillTaunted() {
            boolean any = false;
            for (Monster monster : drowned) {
                any |= monster.isTauntedByWarcry();
            }
            return any;
        }

        private String totemTaunts() {
            StringBuilder text = new StringBuilder();
            for (Monster monster : allFour()) {
                text.append(totem.taunts(monster)).append(' ');
            }
            return text.toString().trim();
        }

        private static double distance(Damageable thing, double x, double y) {
            return Math.hypot(thing.getFeetX() - x, thing.getFeetY() - y);
        }
    }

    // AC6 (the cast cut by death), AC8 and AC10 in The Twilight Strand: the Marauder at level 10 with Enduring
    // Cry (Plate Vest) and Heavy Strike (the kit's club) on the skill bar, five Drowned and a magic one around
    // him; then Intimidating Cry in Enduring Cry's place.
    static class WarcryUse extends WarcryScript {
        private static final double MONSTER_LIFE = 3000;
        private static final double[][] SIX = {{290, 0}, {250, -140}, {250, 140}, {-280, 60}, {-260, -110}, {0, 290}};
        private static final double[][] SIX_MORE = {{-120, 270}, {160, 250}, {-300, -10}, {120, -270}, {-140, -250},
                {300, 80}};
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private double turn;
        private int tick;
        private int castsSeen;
        private int buffShotAt = -1;
        private String buffShot;
        private String phase = "";
        private java.util.List<Double> frames;
        private int heavyKey;

        @Override
        protected String name() {
            return "warcry_use";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(10);
                wearVigilant(player, enduring, null, null);
                placeForTheRun();
                player.respawn(player.getFeetX(), player.getFeetY());
                for (int i = 0; i < SIX.length; i++) {
                    pack.add(addChaser(SIX[i], 7000 + i, i == SIX.length - 1 ? Rarity.MAGIC : Rarity.NORMAL));
                }
                heavyKey = keyOf(GemType.HEAVY_STRIKE);
                placeMouse(MOUSE_AWAY);
                note(String.format(java.util.Locale.ROOT, "setup: Marauder level %d in %s (life %.0f, mana %.0f), %s (%s) in "
                                + "the main hand, %s in a Plate Vest; skill bar: Heavy Strike in slot %d, Enduring Cry in "
                                + "slot %d (key %s), enabled = %b; %s", player.getLevel(), zone.getArea().getName(),
                        player.getLife(), player.getMana(), club.getName(), player.getWeaponClass(), gem(enduring),
                        slotOf(GemType.HEAVY_STRIKE), slotOf(GemType.ENDURING_CRY),
                        player.getSkillBar().getKeyName(slotOf(GemType.ENDURING_CRY)), player.isGemEnabled(enduring),
                        packPlaces()));
            });
            // then(wait, step): the step runs, then the script waits that many updates.
            then(1, () -> {
                FrameCapture.request("warcry_use_before");
                note("AC8 warcry_use_before: " + packPlaces() + "; markers drawn (taunted) = " + countTaunted()
                        + "; " + cryState(player));
            });
            then(2, () -> {
                phase = "enduring";
                note("AC8 the cast: key " + player.getSkillBar().getKeyName(slotOf(GemType.ENDURING_CRY)) + " pressed, mana "
                        + f2(player.getMana()));
                pressKey(game, keyOf(GemType.ENDURING_CRY), true);
            });
            // The ring and buff shots come from everyUpdate; then Intimidating Cry in the vest.
            then(240, () -> pressKey(game, keyOf(GemType.ENDURING_CRY), false));
            then(20, () -> {
                enduring.setGemLevelAndExperience(1, 0);
                player.getEquipment().get(EquipmentSlot.BODY_ARMOUR).getSockets().get(0).setGem(intimidating);
                player.refreshSkills();
                placePackAgain();
                note("AC8 Intimidating Cry now in the vest's first socket: slot " + slotOf(GemType.INTIMIDATING_CRY)
                        + " (key " + player.getSkillBar().getKeyName(slotOf(GemType.INTIMIDATING_CRY)) + "); the pack placed "
                        + "around the player again (test set-up): " + packPlaces() + "; " + cryState(player));
            });
            then(2, () -> {
                phase = "intimidating";
                pressKey(game, keyOf(GemType.INTIMIDATING_CRY), true);
            });
            then(120, () -> pressKey(game, keyOf(GemType.INTIMIDATING_CRY), false));
            then(1, () -> {
                // The empower check: Heavy Strike three times at a Drowned in reach.
                zone.getCombat().forceAttackRolls(true);
                pointAtMonster(nearest());
                note("AC5 in play, before the strikes: empowered attacks " + player.getEmpoweredAttacks()
                        + ", Heavy Strike's damage now " + range(skillOf(GemType.HEAVY_STRIKE)));
            });
            for (int i = 1; i <= 3; i++) {
                int strike = i;
                then(2, () -> {
                    Monster target = nearest();
                    player.placeAt(target.getFeetX() - 50, target.getFeetY());
                    pointAtMonster(target);
                    pressKey(game, heavyKey, true);
                });
                then(80, () -> pressKey(game, heavyKey, false));
                then(1, () -> {
                    java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                    PlayerCombat.Struck first = struck == null || struck.isEmpty() ? null : struck.get(0);
                    note(String.format(java.util.Locale.ROOT, "AC5 in play, Heavy Strike %d: hit %s; empowered attacks left "
                                    + "%d; plain range %s (an empowered hit is in twice that range)", strike,
                            first == null || first.hit() == null ? "none" : f2(first.hit().physical()),
                            player.getEmpoweredAttacks(), range(skillOf(GemType.HEAVY_STRIKE))));
                });
            }
            // AC10: both gems on the bar, six more Drowned (12), each warcry cast, then 300 updates measured.
            then(2, () -> {
                zone.getCombat().forceAttackRolls(null);
                player.getEquipment().get(EquipmentSlot.BODY_ARMOUR).getSockets().get(2).setGem(enduring);
                player.refreshSkills();
                for (int i = 0; i < SIX_MORE.length; i++) {
                    pack.add(addChaser(SIX_MORE[i], 7100 + i, Rarity.NORMAL));
                }
                placePackAgain();
                phase = "speed";
                note("AC10 speed run: Enduring Cry (slot " + slotOf(GemType.ENDURING_CRY) + ") and Intimidating Cry (slot "
                        + slotOf(GemType.INTIMIDATING_CRY) + ") on the bar, " + pack.size() + " Drowned around; cooldowns "
                        + f2(player.getCooldowns().cooldownSecondsLeft(enduring)) + " / " + f2(player.getCooldowns().cooldownSecondsLeft(intimidating))
                        + " s left");
            });
            then(2, () -> pressKey(game, keyOf(GemType.ENDURING_CRY), true));
            // Wait for Enduring Cry's cooldown, then cast it again and Intimidating Cry at once after.
            then(490, () -> pressKey(game, keyOf(GemType.ENDURING_CRY), false));
            then(2, () -> {
                placePackAgain();
                note("AC10 after Enduring Cry's 8 s cooldown: on cooldown = " + player.getCooldowns().isOnCooldown(enduring));
                pressKey(game, keyOf(GemType.ENDURING_CRY), true);
                frames = new java.util.ArrayList<>();
            });
            then(50, () -> pressKey(game, keyOf(GemType.ENDURING_CRY), false));
            then(2, () -> pressKey(game, keyOf(GemType.INTIMIDATING_CRY), true));
            then(60, () -> pressKey(game, keyOf(GemType.INTIMIDATING_CRY), false));
            then(186, () -> note("AC10 during the measure: " + countTaunted() + " of " + pack.size() + " Drowned taunted, "
                    + player.getBuffs().size() + " buffs (" + cryState(player) + ")"));
            then(200, () -> {
                note(frameTimeSummary("AC10 300 updates from the second Enduring Cry (then Intimidating Cry)", frames));
                note(frameLimits("AC10 300 updates", frames));
                double slowest = 0;
                double sum = 0;
                for (double frame : frames) {
                    slowest = Math.max(slowest, frame);
                    sum += frame;
                }
                note(String.format(java.util.Locale.ROOT, "AC10 %d frames: average %.2f ms (under 16.7 = %b), slowest %.2f "
                        + "ms (under 50 = %b)", frames.size(), sum / frames.size(), sum / frames.size() < 16.7, slowest,
                        slowest < 50));
                frames = null;
            });
            // AC6: a cast cut off by the player's death gives no buff and no taunt.
            then(2, () -> {
                placePackAgain();
                phase = "death";
                castsSeen = zone.getCombat().getLog().getWarcriesCast();
                note("AC6 before the cut cast: Enduring Cry on cooldown = " + player.getCooldowns().isOnCooldown(enduring) + ", warcries "
                        + "ended " + castsSeen + ", taunted " + countTaunted() + ", " + cryState(player));
                pressKey(game, keyOf(GemType.ENDURING_CRY), true);
            });
            then(18, () -> pressKey(game, keyOf(GemType.ENDURING_CRY), false));
            then(90, () -> {
                note("AC6 20 updates into the cast (state " + player.getState() + ", " + f2(player.getStateProgress())
                        + " done, mana " + f2(player.getMana()) + "): the player dies");
                player.takeDamage(1e9);
            });
            then(1, () -> note("AC6 1.5 s later: dead = " + player.isDead() + ", warcries ended " + zone.getCombat().getLog().getWarcriesCast()
                    + " (none more = " + (zone.getCombat().getLog().getWarcriesCast() == castsSeen) + "), taunted " + countTaunted()
                    + " (0 = " + (countTaunted() == 0) + "), buffs " + player.getBuffs().size() + "; " + cryState(player)));
            then(1, () -> game.stop());
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (frames != null) {
                frames.add(game.getLastFrameMillis());
            }
            if (zone == null) {
                return;
            }
            if (zone.getCombat().getLog().getWarcriesCast() > castsSeen) {
                castsSeen = zone.getCombat().getLog().getWarcriesCast();
                Player.WarcryUse use = zone.getCombat().getLog().getLastWarcry();
                String what = use.type() == GemType.INTIMIDATING_CRY ? "intimidating_" : "";
                if (phase.equals("enduring") || phase.equals("intimidating")) {
                    FrameCapture.request("warcry_use_" + what + "ring");
                    buffShotAt = tick + 60;
                    buffShot = "warcry_use_" + what + "buff";
                }
                note(String.format(java.util.Locale.ROOT, "AC8 %s's cast ended (warcries ended %d): power %d, %d Drowned "
                                + "taunted (markers drawn %d), ring of %.0f px radius on the ground (rings %d), %s; %s",
                        use.type().getDisplayName(), castsSeen, use.power(), use.taunted().size(), countTaunted(),
                        Warcry.RADIUS, zone.getEffects().countWarcryRings(), packPlaces(), cryState(player)));
            }
            if (tick == buffShotAt) {
                FrameCapture.request(buffShot);
                StringBuilder icons = new StringBuilder();
                for (int i = 0; i < player.getBuffs().size(); i++) {
                    Buff buff = player.getBuffs().get(i);
                    java.awt.Rectangle box = zone.getHud().buffFrameBox(i);
                    icons.append(String.format(java.util.Locale.ROOT, "[%d \"%s\" at (%d, %d, %d x %d), seconds shown %d, "
                                    + "count %d] ", i, buff.getName(), box.x, box.y, box.width, box.height,
                            buff.getSecondsShown(60), buff.getStacks()));
                }
                note("AC8 " + buffShot + " (1 s after the cast's end): icons at the top left " + icons + "; "
                        + cryState(player) + "; taunted " + countTaunted());
            }
        }

        // A spot of open sand where the player and all twelve Drowned fit.
        private void placeForTheRun() {
            java.util.List<double[]> offsets = new java.util.ArrayList<>();
            java.util.Collections.addAll(offsets, SIX);
            java.util.Collections.addAll(offsets, SIX_MORE);
            for (int a = 0; a < 16; a++) {
                offsets.add(new double[]{Math.cos(a * Math.PI / 8) * 360, Math.sin(a * Math.PI / 8) * 360});
            }
            double[][] starts = {{0, 0}, {260, 120}, {-300, 200}, {300, -200}, {0, 400}, {-500, -150}, {500, 300},
                    {-700, 300}, {700, -100}, {0, -400}};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            for (double[] start : starts) {
                double x = startX + start[0];
                double y = startY + start[1];
                if (!zone.isOpenGround(x, y)) {
                    continue;
                }
                player.respawn(x, y);
                boolean open = true;
                for (double[] offset : offsets) {
                    open &= zone.isOpenGround(x + offset[0], y + offset[1]);
                }
                if (open) {
                    break;
                }
            }
            turn = 0;
            paintGroundAround(zone, player);
        }

        private Monster addChaser(double[] offset, long seed, Rarity rarity) {
            double[] at = turned(offset, turn);
            Monster monster = new Monster(at[0], at[1], seed);
            if (rarity != Rarity.NORMAL) {
                MonsterModifiers.give(monster, rarity, new java.util.Random(seed));
            }
            zone.prepare(monster);
            monster.face(Engine.Facing.fromVector(player.getFeetX() - at[0], player.getFeetY() - at[1]));
            zone.getInstance().addMonsterNow(monster);
            monster.setMaximumLife(MONSTER_LIFE);
            monster.refillLife();
            return monster;
        }

        // Every Drowned back at its first place around the player (test set-up), so the casts are not cut by
        // their blows.
        private void placePackAgain() {
            for (int i = 0; i < pack.size(); i++) {
                double[] offset = i < SIX.length ? SIX[i] : SIX_MORE[i - SIX.length];
                double[] at = turned(offset, turn);
                pack.get(i).placeAt(at[0], at[1]);
            }
        }

        private String packPlaces() {
            StringBuilder text = new StringBuilder("Drowned at ");
            for (Monster monster : pack) {
                text.append(String.format(java.util.Locale.ROOT, "%.0f px (%s%s), ", Math.hypot(monster.getFeetX()
                                - player.getFeetX(), monster.getFeetY() - player.getFeetY()), monster.getRarity(),
                        monster.isTauntedByWarcry() ? ", taunted" : ""));
            }
            return text.toString();
        }

        private int countTaunted() {
            int count = 0;
            for (Monster monster : pack) {
                count += monster.isTauntedByWarcry() ? 1 : 0;
            }
            return count;
        }

        private Monster nearest() {
            Monster best = null;
            for (Monster monster : pack) {
                if (!monster.isDead() && (best == null || Math.hypot(monster.getFeetX() - player.getFeetX(),
                        monster.getFeetY() - player.getFeetY()) < Math.hypot(best.getFeetX() - player.getFeetX(),
                        best.getFeetY() - player.getFeetY()))) {
                    best = monster;
                }
            }
            return best;
        }

        private String range(Skill skill) {
            SkillStats stats = skill.computeStats(player);
            return f2(stats.minPhysical) + "-" + f2(stats.maxPhysical);
        }
    }
}
