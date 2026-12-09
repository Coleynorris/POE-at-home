package scenarios;

import Exile.combat.Buff;
import Exile.actors.CharacterClass;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.items.StartingKit;
import Exile.combat.Stat;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.effectsOf;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 098-arcane-surge-effect:
// Give Arcane Surge Support its buff: more spell damage, faster casting and mana regeneration.
public final class Spec098ArcaneSurgeEffect {
    private Spec098ArcaneSurgeEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("g08_arcane_surge_numbers", ArcaneSurgeNumbers::new);
        registry.register("g08_arcane_surge_cast", ArcaneSurgeCast::new);
        registry.register("g08_arcane_surge_frame_time", ArcaneSurgeFrameTime::new);
    }

    // G08 (spec 098): a new Witch on the Strand with the beach's wand, Fireball (level 1) in its first socket
    // and Arcane Surge Support (level 1) in the linked second one (both from ItemGenerator.gem, as in the g07
    // scenarios), and standing Drowned (they never attack, life 100 000) to cast at.
    abstract static class ArcaneSurgeScript extends WitchScript {
        protected static final int SECOND = 60;
        protected Item wand;
        protected Item fireball;
        protected Item surge;
        protected SkillEffects effects;
        protected final java.util.List<Monster> pack = new java.util.ArrayList<>();

        // Steps: the Witch made and in the Strand, armed, with `count` Drowned `distance` px (and up to
        // `spread` px more) to her left and below.
        protected void setUp(int count, double distance, double spread) {
            createCharacter(NAME, CharacterClass.WITCH);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                GroundItem ground = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(ground);
                wand = ground.item();
                fireball = ItemGenerator.gem(GemType.FIREBALL);
                surge = ItemGenerator.gem(GemType.ARCANE_SURGE);
                wand.getSockets().get(0).setGem(fireball);
                wand.getSockets().get(1).setGem(surge);
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, wand);
                player.refreshSkills();
                game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
                effects = effectsOf(zone);
                for (int i = 0; i < count; i++) {
                    double reach = distance + (count == 1 ? 0 : spread * i / (count - 1));
                    double[] at = ring(player, reach);
                    Monster drowned = new StandingMonster(at[0], at[1], 980 + i);
                    drowned.placeAt(at[0], at[1]);
                    zone.prepare(drowned);
                    zone.getInstance().addMonsterNow(drowned);
                    drowned.setMaximumLife(100000);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                StringBuilder distances = new StringBuilder();
                for (Monster drowned : pack) {
                    distances.append(distances.length() == 0 ? "" : ", ").append(Math.round(Math.hypot(
                            drowned.getFeetX() - player.getFeetX(), drowned.getFeetY() - player.getFeetY())));
                }
                note("setup: the Witch's wand " + wand.getName() + " with Fireball (level " + fireball.getGemLevel()
                        + ") linked to Arcane Surge Support (level " + surge.getGemLevel() + "); skill \""
                        + supported().describeSupports() + "\" on key " + player.getSkillBar().getKeyName(slotOf(fireball))
                        + "; " + pack.size() + " standing Drowned (no attack, life 100 000) at " + distances + " px");
            });
        }

        // Open ground exactly `reach` px from the player, turning from her left through below her (every 10
        // degrees) to the first spot at least 80 px from the Drowned already placed.
        private double[] ring(Player player, double reach) {
            for (int step = 0; step < 36; step++) {
                double angle = Math.toRadians(180 - step * 10);
                double x = player.getFeetX() + Math.cos(angle) * reach;
                double y = player.getFeetY() + Math.sin(angle) * reach;
                boolean apart = true;
                for (Monster other : pack) {
                    apart &= Math.hypot(other.getFeetX() - x, other.getFeetY() - y) >= 80;
                }
                if (apart && zone().isOpenGround(x, y)) {
                    return new double[]{x, y};
                }
            }
            return open(player.getFeetX() - reach, player.getFeetY());
        }

        protected Skill supported() {
            for (Skill skill : player().getSkills()) {
                if (skill.getGem() == fireball) {
                    return skill;
                }
            }
            return null;
        }

        protected int slotOf(Item gem) {
            for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                Skill skill = player().getSkillBar().skillIn(slot, player().getSkills());
                if (skill != null && skill.getGem() == gem) {
                    return slot;
                }
            }
            return 0;
        }

        protected int fireballKey() {
            return player().getSkillBar().getKey(slotOf(fireball));
        }

        protected void aimAt(Monster target) {
            ZoneScene zone = zone();
            game.getMouse().placeAt(zone.getCamera().toScreenX(target.getFeetX()),
                    zone.getCamera().toScreenY(target.getFeetY() - 40));
        }

        // The Arcane Surge icons on the player (one buff: 1 while on).
        protected int surgeIcons() {
            int icons = 0;
            for (Buff buff : player().getBuffs()) {
                icons += buff.getName().equals("Arcane Surge") ? 1 : 0;
            }
            return icons;
        }

        protected Buff surgeBuff() {
            for (Buff buff : player().getBuffs()) {
                if (buff.getName().equals("Arcane Surge")) {
                    return buff;
                }
            }
            return null;
        }

        protected String state() {
            Player player = player();
            Buff buff = surgeBuff();
            return String.format(java.util.Locale.ROOT, "mana count %.2f, buff %s, %d ms left (%d updates), damage "
                            + "multiplier x%.2f, icon %s", player.getArcaneSurgeSpent(), player.hasArcaneSurge() ? "on" : "off",
                    player.getArcaneSurgeUpdatesLeft() * 1000 / SECOND, player.getArcaneSurgeUpdatesLeft(),
                    player.getArcaneSurgeMultiplier(), buff == null ? "none" : "\"" + buff.getName() + "\" "
                            + buff.getSecondsShown(SECOND) + " s shown (" + buff.getPicture() + ", harmful = "
                            + buff.isHarmful() + ", text \"" + buff.getDescription() + "\")");
        }

        protected static String range(SkillStats stats) {
            return String.format(java.util.Locale.ROOT, "%.2f to %.2f", stats.minPhysical + stats.minFire,
                    stats.maxPhysical + stats.maxFire);
        }

        protected double[] open(double x, double y) {
            for (double distance : new double[]{0, 30, 60, 90, 120}) {
                for (int step = 0; step < 16; step++) {
                    double angle = step * Math.PI / 8;
                    if (zone().isOpenGround(x + Math.cos(angle) * distance, y + Math.sin(angle) * distance)) {
                        return new double[]{x + Math.cos(angle) * distance, y + Math.sin(angle) * distance};
                    }
                }
            }
            return new double[]{x, y};
        }
    }

    // AC1-AC5, AC7, AC8: Arcane Surge's numbers, its count over three casts, the damage, cast time and
    // mana regeneration with and without the buff, its duration and renewal, a Marauder, and death.
    static class ArcaneSurgeNumbers extends ArcaneSurgeScript {
        private SkillStats lastStats;
        private SkillStats plainStats;
        private double plainCastTime;
        private double plainRegeneration;
        private double plainGain;
        private double buffedGain;
        // The update the buff of cast 3 started (-1: not watched); its elapsed seconds are logged.
        private int watchStart = -1;
        private boolean onBeforeThird;
        private final double[] was = new double[2];

        @Override
        protected String name() {
            return "g08_arcane_surge_numbers";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (watchStart < 0) {
                return;
            }
            int elapsed = updates - watchStart;
            if (elapsed > 0 && (elapsed % SECOND == 0 || elapsed == 234 || elapsed == 246)) {
                note(String.format(java.util.Locale.ROOT, "AC5 %.2f s after the buff started: on = %b, updates left %d "
                        + "(%d ms)", elapsed / (double) SECOND, player().hasArcaneSurge(),
                        player().getArcaneSurgeUpdatesLeft(), player().getArcaneSurgeUpdatesLeft() * 1000 / SECOND));
            }
            if (elapsed >= 246) {
                watchStart = -1;
            }
        }

        @Override
        protected void script() {
            setUp(1, 280, 0);
            then(1, this::gemNumbers);
            // (A step's wait comes after it: the mana set to 0 here is read SECOND updates later.)
            then(SECOND, () -> {
                Player player = player();
                SkillStats stats = supported().computeStats(player);
                plainCastTime = 1 / stats.usesPerSecond;
                plainRegeneration = player.getStats().get(Stat.MANA_REGENERATION_PERCENT);
                player.setManaForTesting(0);
            });
            then(1, () -> plainGain = player().getMana());
            // AC2: three casts, mana reset to the maximum before the run only.
            then(1, () -> {
                player().setManaForTesting(player().getMaximumMana());
                note(String.format(java.util.Locale.ROOT, "AC2 before the casts: mana %.2f / %d (full; the spec's 34 is the "
                                + "Witch's base mana, T:characters r1 BaseMaxMana %d: her level 1 maximum adds the mana per "
                                + "level and her Intelligence's bonus); %s", player().getMana(), player().getMaximumMana(),
                        CharacterClass.WITCH.getBaseMana(), state()));
            });
            for (int cast = 1; cast <= 3; cast++) {
                cast(cast);
            }
            ac3AndAc4();
            then(SECOND * 4, () -> {
            });
            restored();
            renewal();
            then(1, this::marauder);
            then(1, this::death);
        }

        // AC1: the gem's numbers in the code beside the values the planner read from the game files.
        private void gemNumbers() {
            GemType gem = GemType.ARCANE_SURGE;
            SkillStats stats = supported().computeStats(player());
            Object[][] rows = {
                    {"mana cost multiplier %", gem.getCostMultiplier(), 130, "T:grantedeffectsperlevel r51210 CostMultiplier"},
                    {"mana threshold", gem.arcaneSurgeThreshold(1), 15, "T:grantedeffectstatsetsperlevel r50819 "
                            + "support_arcane_surge_gain_buff_on_mana_use_threshold (gem_levels.txt support ARCANE_SURGE 1)"},
                    {"duration ms", GemType.ARCANE_SURGE_DURATION_MILLIS, 4000, "T:grantedeffectstatsets r8759 "
                            + "support_arcane_surge_base_duration_ms"},
                    {"cast speed +%", GemType.ARCANE_SURGE_CAST_SPEED, 20, "T:grantedeffectstatsets r8759 "
                            + "support_arcane_surge_cast_speed_+%"},
                    {"mana regeneration +%", GemType.ARCANE_SURGE_MANA_REGENERATION, 30, "T:grantedeffectstatsets r8759 "
                            + "support_arcane_surge_mana_regeneration_rate_+%"},
                    {"more spell damage %", (int) gem.getValue(1), 14, "T:grantedeffectstatsetsperlevel r50819 "
                            + "support_arcane_surge_spell_damage_+%_final_while_you_have_arcane_surge"}};
            for (Object[] row : rows) {
                note("AC1 " + row[0] + ": code " + row[1] + ", game file (reference) " + row[2] + " [" + row[3] + "]; equal = "
                        + row[1].equals(row[2]));
            }
            note(String.format(java.util.Locale.ROOT, "AC1 supported Fireball level 1: mana cost %d x %d%% = %.2f (6.5: "
                            + "equal = %b), shown \"%s\" (rounded as the tooltip does); the buff: T:buffdefinitions r895 "
                            + "arcane_surge, icon T:buffvisuals r744 Art/2DArt/BuffIcons/ArcaneSurge.dds -> "
                            + "resources/poe/skills/arcane_surge.png", GemType.FIREBALL.getManaCost(1),
                    gem.getCostMultiplier(), stats.manaCost, Math.abs(stats.manaCost - 6.5) < 1e-9, stats.costText()));
        }

        // AC2: one cast of the supported Fireball at the Drowned; its count and buff after it.
        private void cast(int number) {
            then(1, () -> {
                lastStats = zone().getCombat().getLastUseStats();
                was[0] = player().getMana();
                was[1] = player().getArcaneSurgeSpent();
                if (number == 3) {
                    onBeforeThird = player().hasArcaneSurge();
                }
                aimAt(pack.get(0));
                pressKey(game, fireballKey(), true);
            });
            thenWhen(() -> zone().getCombat().getLastUseStats() != lastStats, 1, () -> {
                pressKey(game, fireballKey(), false);
                Player player = player();
                SkillStats stats = zone().getCombat().getLastUseStats();
                note(String.format(java.util.Locale.ROOT, "AC2 after cast %d: mana %.2f -> %.2f (paid the shown cost %d), "
                                + "count %.2f -> %s; hit range of this cast %s", number, was[0], player.getMana(),
                        stats.shownManaCost(), was[1], state(), range(stats)));
                if (number == 1) {
                    plainStats = stats;
                }
                if (number == 3) {
                    FrameCapture.request("g08_arcane_surge_numbers");
                    watchStart = updates -(GemType.ARCANE_SURGE_DURATION_MILLIS * SECOND / 1000
                            - player.getArcaneSurgeUpdatesLeft());
                    note(String.format(java.util.Locale.ROOT, "AC2 buff on before cast 3 = %b; after cast 3: count %.2f "
                                    + "(19.5 - 15 = 4.5, within 4 to 5 = %b), buff on = %b, %d ms left (4000 +- 100 = %b)",
                            onBeforeThird, player.getArcaneSurgeSpent(), player.getArcaneSurgeSpent() >= 4
                                    && player.getArcaneSurgeSpent() <= 5, player.hasArcaneSurge(),
                            player.getArcaneSurgeUpdatesLeft() * 1000 / SECOND,
                            Math.abs(player.getArcaneSurgeUpdatesLeft() * 1000 / SECOND - 4000) <= 100));
                    note(String.format(java.util.Locale.ROOT, "AC3 one Fireball's range before rolling: without the buff "
                                    + "(cast 1) %s, with it (cast 3, the cast that reached the threshold) %s; x%.4f on the "
                                    + "minimum and x%.4f on the maximum (x1.14 both = %b); 9 to 14 = %b, 10.26 to 15.96 "
                                    + "+-0.05 = %b", range(plainStats), range(stats), total(stats, true) / total(plainStats, true),
                            total(stats, false) / total(plainStats, false),
                            Math.abs(total(stats, true) / total(plainStats, true) - 1.14) < 1e-6
                                    && Math.abs(total(stats, false) / total(plainStats, false) - 1.14) < 1e-6,
                            Math.abs(total(plainStats, true) - 9) < 0.05 && Math.abs(total(plainStats, false) - 14) < 0.05,
                            Math.abs(total(stats, true) - 10.26) < 0.05 && Math.abs(total(stats, false) - 15.96) < 0.05));
                }
            });
            then(SECOND, () -> {
            });
        }

        private static double total(SkillStats stats, boolean minimum) {
            return minimum ? stats.minPhysical + stats.minFire : stats.maxPhysical + stats.maxFire;
        }

        // AC3 (Fireball without Arcane Surge, cast during the buff) and AC4 (cast time and regeneration).
        private void ac3AndAc4() {
            then(1, () -> {
                // Arcane Surge taken out of the wand: the same Fireball, no support.
                wand.getSockets().get(1).setGem(null);
                player().refreshSkills();
                lastStats = zone().getCombat().getLastUseStats();
                was[1] = player().getArcaneSurgeSpent();
                aimAt(pack.get(0));
                pressKey(game, fireballKey(), true);
            });
            thenWhen(() -> zone().getCombat().getLastUseStats() != lastStats, SECOND, () -> {
                pressKey(game, fireballKey(), false);
                Player player = player();
                SkillStats stats = zone().getCombat().getLastUseStats();
                note(String.format(java.util.Locale.ROOT, "AC3 Fireball with no Arcane Surge linked (supports \"%s\"), cast "
                                + "while the buff is on (%b): range %s (the plain range %s: equal = %b), cast time %.4f s "
                                + "(0.625 +-0.005 = %b: the faster casting is the player's), count %.2f -> %.2f (no count = %b)",
                        supported().describeSupports(), player.hasArcaneSurge(), range(stats), range(plainStats),
                        Math.abs(total(stats, true) - total(plainStats, true)) < 1e-9
                                && Math.abs(total(stats, false) - total(plainStats, false)) < 1e-9,
                        1 / stats.usesPerSecond, Math.abs(1 / stats.usesPerSecond - 0.625) <= 0.005, was[1],
                        player.getArcaneSurgeSpent(), player.getArcaneSurgeSpent() == was[1]));
                wand.getSockets().get(1).setGem(surge);
                player.refreshSkills();
                SkillStats supportedNow = supported().computeStats(player);
                double regeneration = player.getStats().get(Stat.MANA_REGENERATION_PERCENT);
                note(String.format(java.util.Locale.ROOT, "AC4 supported Fireball's cast time without the buff %.4f s "
                                + "(0.75 +-0.005 = %b), with it %.4f s (0.75 / 1.2 = 0.625 +-0.005 = %b); the tooltip's damage "
                                + "line keeps the unbuffed numbers: %.0f-%.0f", plainCastTime,
                        Math.abs(plainCastTime - 0.75) <= 0.005, 1 / supportedNow.usesPerSecond,
                        Math.abs(1 / supportedNow.usesPerSecond - 0.625) <= 0.005, supportedNow.minFire, supportedNow.maxFire));
                note(String.format(java.util.Locale.ROOT, "AC4 mana regeneration stat without the buff %.3f %% a second "
                                + "(1.75 = %b), with it %.3f (1.75 x 1.30 = 2.275 +-0.01 = %b); player cast speed stat %.0f",
                        plainRegeneration, Math.abs(plainRegeneration - 1.75) < 1e-9, regeneration,
                        Math.abs(regeneration - 2.275) <= 0.01, player.getStats().get(Stat.CAST_SPEED)));
                player.setManaForTesting(0);
            });
            then(1, () -> {
                buffedGain = player().getMana();
                note(String.format(java.util.Locale.ROOT, "AC4 mana gained over %d updates idle from 0: without the buff "
                                + "%.4f, with it %.4f (buff on through it = %b): share %.4f (1.30 +-0.05 = %b)", SECOND,
                        plainGain, buffedGain, player().hasArcaneSurge(), buffedGain / plainGain,
                        Math.abs(buffedGain / plainGain - 1.3) <= 0.05));
            });
        }

        // AC4: after the buff ended, the three values are the plain ones again.
        private void restored() {
            double[] values = new double[2];
            then(SECOND, () -> {
                Player player = player();
                values[0] = 1 / supported().computeStats(player).usesPerSecond;
                values[1] = player.getStats().get(Stat.MANA_REGENERATION_PERCENT);
                player.setManaForTesting(0);
            });
            then(1, () -> {
                double gain = player().getMana();
                boolean restored = !player().hasArcaneSurge() && Math.abs(values[0] - plainCastTime) < 1e-9
                        && Math.abs(values[1] - plainRegeneration) < 1e-9 && Math.abs(gain - plainGain) < 1e-6;
                note(String.format(java.util.Locale.ROOT, "AC4 after the buff ended (on = %b): cast time %.4f s, mana "
                                + "regeneration %.3f, mana gained over %d updates %.4f; restored = %b; %s",
                        player().hasArcaneSurge(), values[0], values[1], SECOND, gain, restored, state()));
            });
        }

        // AC5: two casts give the buff again; a cast below the threshold leaves its time; one that reaches it
        // renews it to the full 4000 ms, with one icon.
        private void renewal() {
            String[] labels = {"AC5 renewal cast A (below the threshold, buff off)", "AC5 renewal cast B (reaches the "
                    + "threshold: the buff starts)", "AC5 renewal cast C (below the threshold, buff on: not renewed)",
                    "AC5 renewal cast D (reaches the threshold while on: renewed)"};
            for (String label : labels) {
                int[] left = new int[1];
                then(1, () -> {
                    player().setManaForTesting(player().getMaximumMana());
                    lastStats = zone().getCombat().getLastUseStats();
                    was[1] = player().getArcaneSurgeSpent();
                    left[0] = player().getArcaneSurgeUpdatesLeft();
                    aimAt(pack.get(0));
                    pressKey(game, fireballKey(), true);
                });
                thenWhen(() -> zone().getCombat().getLastUseStats() != lastStats, 1, () -> {
                    pressKey(game, fireballKey(), false);
                    note(String.format(java.util.Locale.ROOT, "%s: count %.2f -> %.2f; updates left before %d (%d ms), "
                                    + "after %d (%d ms); buffs with Arcane Surge = %d", label, was[1],
                            player().getArcaneSurgeSpent(), left[0], left[0] * 1000 / SECOND,
                            player().getArcaneSurgeUpdatesLeft(), player().getArcaneSurgeUpdatesLeft() * 1000 / SECOND,
                            surgeIcons()));
                });
                then(SECOND, () -> {
                });
            }
        }

        // AC7: a new Marauder's Heavy Strike with Ruthless, then Arcane Surge put in Ruthless's place.
        private void marauder() {
            Player marauder = new Player(CharacterClass.MARAUDER, 0, 0);
            Item club = StartingKit.startWeapon(CharacterClass.MARAUDER);
            Item heavy = ItemGenerator.gem(GemType.HEAVY_STRIKE);
            club.getSockets().get(0).setGem(heavy);
            club.getSockets().get(1).setGem(ItemGenerator.gem(GemType.RUTHLESS));
            marauder.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
            marauder.refreshSkills();
            Skill strike = null;
            for (Skill skill : marauder.getSkills()) {
                strike = skill.getGem() == heavy ? skill : strike;
            }
            SkillStats stats = strike.computeStats(marauder);
            boolean unchanged = strike.hasSupport(GemType.RUTHLESS) && !marauder.hasArcaneSurge()
                    && Math.abs(stats.manaCost - 8.4) < 1e-9 && stats.shownManaCost() == 8 && stats.arcaneSurgeThreshold == 0
                    && marauder.getStats().get(Stat.CAST_SPEED) == 100;
            note(String.format(java.util.Locale.ROOT, "AC7 a new Marauder: %s supported by \"%s\", mana cost %d x 1.2 = %.2f, "
                            + "shown \"%s\"; Arcane Surge buff on = %b, count %.2f; cast speed %.0f; marauder unchanged = %b",
                    strike.getType().getDisplayName(), strike.describeSupports(), GemType.HEAVY_STRIKE.getManaCost(1),
                    stats.manaCost, stats.costText(), marauder.hasArcaneSurge(), marauder.getArcaneSurgeSpent(),
                    marauder.getStats().get(Stat.CAST_SPEED), unchanged));
            // Test set-up: the club's second socket made blue for the blue gem, still linked to the first.
            club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.BLUE), new boolean[]{true, false});
            club.getSockets().get(0).setGem(heavy);
            club.getSockets().get(1).setGem(ItemGenerator.gem(GemType.ARCANE_SURGE));
            marauder.refreshSkills();
            for (Skill skill : marauder.getSkills()) {
                strike = skill.getGem() == heavy ? skill : strike;
            }
            SkillStats linked = strike.computeStats(marauder);
            note(String.format(java.util.Locale.ROOT, "AC7 Arcane Surge linked to Heavy Strike (an attack): the gem supports "
                            + "it = %b (T:grantedeffects r8771 allows Spell only), the skill has it = %b, its count threshold "
                            + "%d: refused as before (no count)", GemType.ARCANE_SURGE.supports(strike.getTags()),
                    strike.hasSupport(GemType.ARCANE_SURGE), linked.arcaneSurgeThreshold));
        }

        // AC8: the buff and the count are cleared by death (T:buffdefinitions r895 CancelOnDeath true).
        private void death() {
            Player player = player();
            note("AC8 before death: " + state());
            player.die();
            note(String.format(java.util.Locale.ROOT, "AC8 the player died: buff on after death = %b, count = %.0f, "
                    + "buffs with Arcane Surge = %d", player.hasArcaneSurge(), player.getArcaneSurgeSpent(), surgeIcons()));
        }
    }

    // AC6: three casts at five idle Drowned; the shot at the third (the buff starts), one a second later and one
    // after the buff ended.
    static class ArcaneSurgeCast extends ArcaneSurgeScript {
        private SkillStats lastStats;
        private double manaBefore;

        @Override
        protected String name() {
            return "g08_arcane_surge_cast";
        }

        @Override
        protected void script() {
            setUp(5, 250, 100);
            then(10, () -> {
                player().setManaForTesting(player().getMaximumMana());
                manaBefore = player().getMana();
                note(String.format(java.util.Locale.ROOT, "AC6 mana before the three casts %.2f / %d; %s", manaBefore,
                        player().getMaximumMana(), state()));
            });
            for (int cast = 1; cast <= 3; cast++) {
                int number = cast;
                // Each cast once the last Fireball is gone: the first shot shows the third cast's.
                thenWhen(() -> effects.countProjectiles() == 0, 1, () -> {
                    lastStats = zone().getCombat().getLastUseStats();
                    aimAt(pack.get(number - 1));
                    pressKey(game, fireballKey(), true);
                });
                thenWhen(() -> zone().getCombat().getLastUseStats() != lastStats, 1, () -> {
                    pressKey(game, fireballKey(), false);
                    note("AC6 cast " + number + " at Drowned " + number + ": " + state());
                });
                if (number < 3) {
                    then(70, () -> {
                    });
                }
            }
            // The third cast's Fireball launched; the shot a few updates later, on its way to the Drowned.
            thenWhen(() -> player().hasArcaneSurge() && effects.countProjectiles() > 0, 12, () -> {
            });
            then(1, () -> {
                FrameCapture.request("g08_arcane_surge_cast");
                note(String.format(java.util.Locale.ROOT, "AC6 shot g08_arcane_surge_cast: Fireballs in the air %d, the "
                                + "Witch's state %s, mana %.2f (before the casts %.2f: lower = %b); %s",
                        effects.countProjectiles(), player().getState(), player().getMana(), manaBefore,
                        player().getMana() < manaBefore, state()));
            });
            then(SECOND, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
            then(1, () -> {
                FrameCapture.request("g08_arcane_surge_cast_1s");
                note("AC6 shot g08_arcane_surge_cast_1s (one second later): " + state());
            });
            thenWhen(() -> !player().hasArcaneSurge(), 10, () -> note("AC6 the buff ended: " + state()));
            then(1, () -> {
                FrameCapture.request("g08_arcane_surge_off");
                note("AC6 shot g08_arcane_surge_off: Arcane Surge icons = " + surgeIcons() + "; " + state());
            });
        }
    }

    // AC10: 300 updates in the Strand, the supported Fireball cast every 30 updates at five Drowned.
    static class ArcaneSurgeFrameTime extends ArcaneSurgeScript {
        private static final int RUN = 300;
        private static final int EVERY = 30;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private SkillStats lastStats;
        private int presses;
        private int casts;
        private int buffedUpdates;

        @Override
        protected String name() {
            return "g08_arcane_surge_frame_time";
        }

        @Override
        protected void script() {
            setUp(5, 250, 100);
            then(10, () -> lastStats = zone().getCombat().getLastUseStats());
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                pressKey(game, fireballKey(), false);
                note(frameTimeSummary("AC10 " + RUN + " updates, the Witch casting the supported Fireball with its key held, "
                        + "aimed at the next Drowned every " + EVERY + " updates (" + presses + " aims, " + casts
                        + " casts paid; the buff on " + buffedUpdates
                        + " of " + RUN + " updates)", frames));
                note(frameLimits("AC10", frames));
            });
        }

        private void step(int update) {
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
            }
            Player player = player();
            if (zone().getCombat().getLastUseStats() != lastStats) {
                lastStats = zone().getCombat().getLastUseStats();
                casts++;
            }
            buffedUpdates += player.hasArcaneSurge() ? 1 : 0;
            // The key stays held (a cast lasts 37 to 45 updates, longer than EVERY: a short press during a
            // cast would be lost), so casts follow each other; the aim moves to the next Drowned every EVERY
            // updates. The mana is filled each time (test set-up: a full globe pays eight casts).
            if (update % EVERY == 0) {
                player.setManaForTesting(player.getMaximumMana());
                aimAt(pack.get(presses % pack.size()));
                presses++;
            }
            if (update == 0) {
                pressKey(game, fireballKey(), true);
            }
            if (update == 150) {
                FrameCapture.request("g08_arcane_surge_frame_time");
            }
        }
    }
}
