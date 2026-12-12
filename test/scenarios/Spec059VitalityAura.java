package scenarios;

import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.combat.Modifier;
import Exile.ui.NpcTalkPanel;
import Exile.actors.Player;
import Exile.world.QuestFlags;
import Exile.ui.QuestRewardWindow;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.Stat;
import Exile.world.ZoneScene;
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

// The capture scenarios of spec 059-vitality-aura:
// Vitality is an aura that reserves mana and regenerates life while it is on.
public final class Spec059VitalityAura {
    private Spec059VitalityAura() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("vitality_numbers", VitalityNumbers::new);
        registry.register("vitality_use", VitalityUse::new);
    }

    // AC1, AC2, AC4, AC5, AC8 on players made for the numbers and through the reward window, the gem's
    // tooltip in the open inventory (AC6), then the zone change of AC5 with the playing Marauder.
    static class VitalityNumbers extends VitalityScript {
        private static final int[] PLAYER_LEVELS = {10, 13, 17, 21, 25, 29};
        private static final int[] RESERVED = {28, 40, 51, 63, 74, 85};
        private static final int[] PER_MINUTE = {600, 725, 977, 1184, 1370, 1760};
        private static final String[] PER_SECOND = {"10.0", "12.1", "16.3", "19.7", "22.8", "29.3"};
        private boolean travelled;

        @Override
        protected String name() {
            return "vitality_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(10);
                levels();
                reservation();
                refusals();
                cutShort();
                reward();
            });
            then(1, () -> {
                put(vitality, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> {
                FrameCapture.request("vitality_tooltip");
                note("AC6 vitality_tooltip: " + gem(vitality) + ", player level " + player.getLevel()
                        + ", mouse on the gem = " + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == vitality)
                        + "; tooltip lines: " + ItemTooltip.textOf(vitality, player) + "; red lines: "
                        + ItemTooltip.warningsOf(vitality, player));
                note("AC6 GemType.describe(1) lines: " + GemType.VITALITY.describe(1) + "; tag line \""
                        + GemType.VITALITY.tagLine() + "\" (T:gemeffects r245: aura, spell, area); description from "
                        + "T:activeskills r241, whole (not shortened)");
            });
            then(1, () -> {
                bag.remove(vitality);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            // AC5 zone change: the playing Marauder switches Vitality on in the Strand and walks into
            // Lioneye's Watch (everyUpdate notes it there, then stops the game).
            then(3, () -> {
                wearVigilant(player, vitality, null, null);
                player.respawn(player.getFeetX(), player.getFeetY());
                Player.SkillUse used = use(player, vitality);
                note("AC5 the playing Marauder in " + zone.getArea().getName() + ": use -> " + used + ", "
                        + auraState(player, vitality));
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(60, () -> pressKey(game, KeyEvent.VK_I, false));
            then(3, () -> {
                note("AC5 the inventory opened (open = " + panel.isOpen() + ") for 1 s: " + auraState(player, vitality)
                        + " (still on = " + player.isAuraOn(vitality) + ")");
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> {
                pressKey(game, KeyEvent.VK_I, false);
                note("AC5 before the zone change: " + auraState(player, vitality));
                travelled = true;
                game.travelTo(TOWN);
            });
            then(100000, () -> {
            });
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            ZoneScene current = game.getCurrentZone();
            if (travelled && current != null && current != zone) {
                travelled = false;
                note("AC5 zone change (Twilight Strand to " + current.getArea().getName() + "): "
                        + auraState(player, vitality) + "; on = " + player.isAuraOn(vitality) + ", reserved "
                        + player.getReservedMana() + " (still on after the zone change = "
                        + (player.isAuraOn(vitality) && player.getReservedMana() == 28) + ", mana not above the "
                        + "unreserved maximum = " + (player.getMana() <= player.getUnreservedMaximumMana()) + ")");
                game.stop();
            }
        }

        // AC1: the numbers of gem levels 1 to 6 against the table rows.
        private void levels() {
            GemType type = GemType.VITALITY;
            note("AC1 Vitality: tags \"" + type.tagLine() + "\", skill types " + type.getTags() + " (T:activeskills r241 "
                    + "ActiveSkillTypes Spell, Area, Buff, HasReservation, Aura, Instant, AreaSpell, Cooldown, Totemable; "
                    + "Totemable and AreaSpell only listed), colour " + type.getColour() + ", aura = " + type.isAura()
                    + ", instant = " + type.isInstant() + ", experience type " + GemLevels.experienceType(type)
                    + " (T:skillgems r130 Gems/SkillGemVitality ItemExperienceType GemProgression10: "
                    + "GemProgression10".equals(GemLevels.experienceType(type)) + "; T:itemexperienceperlevel r60-r65 "
                    + GemLevels.experienceTable(type) + "), last level " + GemLevels.lastLevel(type)
                    + ", gem picture poe/gems/" + type.getPicture() + ".png (Art/2DItems/Gems/Vitality.dds, gem and ornament "
                    + "laid together as the other gems), skill picture poe/skills/" + type.getPicture()
                    + ".png (Art/2DArt/SkillIcons/auraregen.dds as dumped)");
            boolean all = true;
            for (int level = 1; level <= 6; level++) {
                int i = level - 1;
                String perSecond = String.format(java.util.Locale.ROOT, "%.1f", type.getLifeRegenerationPerSecond(level));
                boolean equal = type.getPlayerLevelFor(level) == PLAYER_LEVELS[i]
                        && type.getManaReservation(level) == RESERVED[i]
                        && type.getLifeRegenerationPerMinute(level) == PER_MINUTE[i] && perSecond.equals(PER_SECOND[i])
                        && type.getAuraRadiusBonus(level) == i && type.getCooldownMillis(level) == 1200
                        && type.getManaCost(level) == 0;
                all &= equal;
                note(String.format(java.util.Locale.ROOT, "AC1 level %d: player level %d / mana reserved %d / life "
                                + "regeneration %d per minute (%s per second) / radius +%d / cooldown %d ms / mana cost %d "
                                + "(expected %d / %d / %d (%s) / +%d / 1200 / 0): equal = %b (T:grantedeffectsperlevel r%d, "
                                + "T:grantedeffectstatsetsperlevel r%d)", level, type.getPlayerLevelFor(level),
                        type.getManaReservation(level), type.getLifeRegenerationPerMinute(level), perSecond,
                        type.getAuraRadiusBonus(level), type.getCooldownMillis(level), type.getManaCost(level),
                        PLAYER_LEVELS[i], RESERVED[i], PER_MINUTE[i], PER_SECOND[i], i, equal, 17222 + level,
                        17065 + level));
            }
            note("AC1 all six levels equal = " + all);
            GemLevels.CooldownRow cooldown = GemLevels.cooldown(type, 1);
            note("AC1 stored uses " + (cooldown == null ? 0 : cooldown.storedUses()) + " (StoredUses 1), cooldown group "
                    + (cooldown == null ? 0 : cooldown.group()) + " (none), cast time " + type.getCastTime()
                    + " (T:grantedeffects r1990 CastTime 0: instant); the radius bonus is only logged (no allies)");
            note("AC1 supports that fit it: Added Fire Damage " + GemType.ADDED_FIRE_DAMAGE.supports(type.getTags())
                    + ", Increased Area of Effect " + GemType.INCREASED_AREA_OF_EFFECT.supports(type.getTags())
                    + ", Lifetap " + GemType.LIFETAP.supports(type.getTags()) + ", Faster Attacks "
                    + GemType.FASTER_ATTACKS.supports(type.getTags()) + " (an aura takes none: no damage, no cost)");
        }

        // AC2: switching on and off a level 10 Marauder's level 1 Vitality, mana full.
        private void reservation() {
            Item gem = ItemGenerator.gem(GemType.VITALITY);
            Player who = auraPlayer(gem, null, 10);
            int maximum = who.getMaximumMana();
            note(String.format(java.util.Locale.ROOT, "AC2 Marauder level %d, %s, maximum mana M = %d, mana %.0f (full = "
                            + "%b): unreserved max = %d (= M: %b)", who.getLevel(), gem(gem), maximum, who.getMana(),
                    who.getMana() == maximum, who.getUnreservedMaximumMana(), who.getUnreservedMaximumMana() == maximum));
            double before = who.getMana();
            Player.SkillUse used = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC2 switched on: used = %b (%s), reserved %d, unreserved max = %d "
                            + "(= M - 28 = %d: %b), mana %.2f -> %.2f (not above it = %b; the full mana is cut to the "
                            + "unreserved maximum, nothing is spent), getMaximumMana %d (unchanged = %b), buff \"%s\" "
                            + "shown = %b", used == Player.SkillUse.USED, used, who.getReservedMana(),
                    who.getUnreservedMaximumMana(), maximum - 28, who.getUnreservedMaximumMana() == maximum - 28, before,
                    who.getMana(), who.getMana() <= who.getUnreservedMaximumMana(), who.getMaximumMana(),
                    who.getMaximumMana() == maximum, who.getAuraBuff(gem) == null ? "none" : who.getAuraBuff(gem).getName(),
                    who.getBuffs().contains(who.getAuraBuff(gem))));
            // Mana spent by a switch on with the mana under the unreserved maximum: none.
            Item low = ItemGenerator.gem(GemType.VITALITY);
            Player spender = auraPlayer(low, null, 10);
            spender.spendMana(40);
            double lowBefore = spender.getMana();
            use(spender, low);
            note(String.format(java.util.Locale.ROOT, "AC2 mana spent by switching on with %.0f mana (under the unreserved "
                            + "maximum %d): %.2f -> %.2f, spent %.2f (0 = %b)", lowBefore,
                    spender.getUnreservedMaximumMana(), lowBefore, spender.getMana(), lowBefore - spender.getMana(),
                    lowBefore == spender.getMana()));
            // A flat reservation does not change with the maximum mana.
            who.getStats().add(Modifier.flat(Stat.MAXIMUM_MANA, 50, "vitality test"));
            note(String.format(java.util.Locale.ROOT, "AC2 maximum mana +50 while on: maximum %d, reserved %d (flat, "
                            + "unchanged = %b), unreserved max %d", who.getMaximumMana(), who.getReservedMana(),
                    who.getReservedMana() == 28, who.getUnreservedMaximumMana()));
            who.getStats().removeSource("vitality test");
            run(who, 78);
            double regenerated = who.getMana();
            used = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC2 after 1.3 s, switched off: used = %b, reserved %d, unreserved "
                            + "max = %d (= M: %b), mana %.2f -> %.2f (released at once, nothing given back), "
                            + "getMaximumMana %d (unchanged = %b), buff gone = %b", used == Player.SkillUse.USED,
                    who.getReservedMana(), who.getUnreservedMaximumMana(), who.getUnreservedMaximumMana() == maximum,
                    regenerated, who.getMana(), who.getMaximumMana(), who.getMaximumMana() == maximum,
                    who.getBuffs().isEmpty()));
            run(who, 600);
            note(String.format(java.util.Locale.ROOT, "AC2 10 s later (off): mana %.2f regenerates back up to M = %d: %b",
                    who.getMana(), maximum, who.getMana() > maximum - 28));
        }

        // AC4: the switching rules.
        private void refusals() {
            Item poorGem = ItemGenerator.gem(GemType.VITALITY);
            Player poor = auraPlayer(poorGem, null, 10);
            poor.spendMana(poor.getMana() - 27);
            double mana = poor.getMana();
            Player.SkillUse refused = use(poor, poorGem);
            note(String.format(java.util.Locale.ROOT, "AC4 unreserved mana %.0f with a 28 reservation: use -> %s (\"%s\" = "
                            + "%b), %s, mana unchanged = %b", mana, refused, Player.NOT_ENOUGH_MANA,
                    refused == Player.SkillUse.NO_MANA, auraState(poor, poorGem), mana == poor.getMana()));
            Item gem = ItemGenerator.gem(GemType.VITALITY);
            Player who = auraPlayer(gem, null, 10);
            double full = who.getMana();
            Player.SkillUse on = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC4 switched on with full mana %.0f: %s; mana cut = %b (%.0f -> "
                            + "%.0f, the unreserved maximum %d)", full, on, who.getMana() < full && who.getMana()
                            == who.getUnreservedMaximumMana(), full, who.getMana(), who.getUnreservedMaximumMana()));
            run(who, 30);
            String state = auraState(who, gem);
            double left = who.getCooldowns().cooldownSecondsLeft(gem);
            Player.SkillUse again = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC4 a second use 0.5 s later (cooldown %.2f s left): use -> %s "
                            + "(\"on cooldown\" = %b), still %s (changes nothing = %b)", left, again,
                    again == Player.SkillUse.ON_COOLDOWN, auraState(who, gem), state.equals(auraState(who, gem))));
            run(who, 48);
            Player.SkillUse off = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC4 after 1.3 s in all: use -> %s, switched off = %b, %s", off,
                    !who.isAuraOn(gem), auraState(who, gem)));
            Item lowGem = ItemGenerator.gem(GemType.VITALITY);
            Player low = auraPlayer(lowGem, null, 9);
            Player.SkillUse tooLow = use(low, lowGem);
            note(String.format(java.util.Locale.ROOT, "AC4 player level %d with the level 1 gem (needs %d; unmet: %s): use "
                            + "-> %s (\"level too low\" = %b), %s", low.getLevel(), GemType.VITALITY.getPlayerLevelFor(1),
                    Requirements.of(lowGem).unmet(low), tooLow, tooLow == Player.SkillUse.GEM_DISABLED,
                    auraState(low, lowGem)));
            // A skill costing more than the unreserved mana: maximum mana brought down to 34, so the
            // aura leaves 6, and Heavy Strike costs 7.
            Item auraGem = ItemGenerator.gem(GemType.VITALITY);
            Item strike = ItemGenerator.gem(GemType.HEAVY_STRIKE);
            Player small = auraPlayer(auraGem, strike, 10);
            small.getStats().add(Modifier.flat(Stat.MAXIMUM_MANA, 34 - small.getMaximumMana(), "vitality test"));
            small.respawn(0, 0);
            double fullSmall = small.getMana();
            use(small, auraGem);
            double cut = small.getMana();
            Skill heavy = skillOfGem(small, strike);
            int cost = heavy.computeStats(small).shownManaCost();
            Player.SkillUse strikeUse = use(small, strike);
            note(String.format(java.util.Locale.ROOT, "AC4 maximum mana %d (testing), full %.0f: Vitality on -> mana cut = "
                            + "%b (%.0f -> %.0f, unreserved %d); Heavy Strike costing %d (more than the unreserved mana): "
                            + "use -> %s (refused = %b), mana %.0f -> %.0f (as it was = %b)", small.getMaximumMana(),
                    fullSmall, cut < fullSmall, fullSmall, cut, small.getUnreservedMaximumMana(), cost, strikeUse,
                    strikeUse == Player.SkillUse.NO_MANA, cut, small.getMana(), cut == small.getMana()));
        }

        // AC5: the aura goes off when its gem leaves its socket, its skill leaves the bar, or the player dies.
        private void cutShort() {
            Item gem = ItemGenerator.gem(GemType.VITALITY);
            Player who = auraPlayer(gem, null, 10);
            use(who, gem);
            String before = auraState(who, gem);
            who.getEquipment().get(EquipmentSlot.BODY_ARMOUR).getSockets().get(0).setGem(null);
            who.refreshSkills();
            note("AC5 gem taken out of its socket (" + before + "): aura off = " + !who.isAuraOn(gem) + ", reserved "
                    + who.getReservedMana() + ", buff gone = " + who.getBuffs().isEmpty());
            Item barGem = ItemGenerator.gem(GemType.VITALITY);
            Player bar = auraPlayer(barGem, null, 10);
            use(bar, barGem);
            before = auraState(bar, barGem);
            int slot = -1;
            for (int s = 0; s < SkillBar.SLOTS; s++) {
                Skill skill = bar.getSkillBar().skillIn(s, bar.getSkills());
                slot = skill != null && skill.getGem() == barGem ? s : slot;
            }
            bar.getSkillBar().clear(slot);
            bar.update();
            note("AC5 skill taken off the bar (slot " + slot + ", " + before + "): aura off = " + !bar.isAuraOn(barGem)
                    + ", reserved " + bar.getReservedMana() + ", buff gone = " + bar.getBuffs().isEmpty());
            Item deadGem = ItemGenerator.gem(GemType.VITALITY);
            Player dying = auraPlayer(deadGem, null, 10);
            use(dying, deadGem);
            before = auraState(dying, deadGem);
            dying.takeDamage(100000);
            note("AC5 the player died (dead = " + dying.isDead() + ", " + before + "): aura off = "
                    + !dying.isAuraOn(deadGem) + ", reserved " + dying.getReservedMana() + ", buff gone = "
                    + dying.getBuffs().isEmpty());
            Item keptGem = ItemGenerator.gem(GemType.VITALITY);
            Player keeper = auraPlayer(keptGem, null, 10);
            use(keeper, keptGem);
            run(keeper, 120);
            note("AC5 2 s of updates later (nothing cut it short): " + auraState(keeper, keptGem));
        }

        // AC8: The Caged Brute's reward from Tarkleigh (a1q2) taken through the reward window; the gem goes
        // into a Plate Vest of a level 10 Marauder.
        private void reward() {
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
                at = cell.getOffered().gem() == GemType.VITALITY ? i : at;
            }
            QuestRewardWindow.Result result = window == null || at < 0 ? null : window.take(at);
            Item got = window == null ? null : window.getLastTaken();
            boolean inBag = false;
            for (Inventory.Placed placed : bag.getItems()) {
                inBag |= placed.item() == got;
            }
            note("AC8 the a1q2 window (a1q2-KilledBrutus set) opened = " + opened + ", it offers the Marauder " + cells
                    + "; offers Vitality = " + (at >= 0) + " (T:questrewards r159 for Str/Str); take -> " + result
                    + ", taken = " + (result == QuestRewardWindow.Result.TAKEN) + ", item \""
                    + (got == null ? "none" : got.getName()) + "\" level " + (got == null ? 0 : got.getGemLevel())
                    + " in the inventory = " + inBag + ", flag a1q2-QuestRewardTaken set = " + flags.has("a1q2-QuestRewardTaken"));
            if (got != null) {
                bag.remove(got);
                Player who = auraPlayer(got, null, 10);
                int slot = -1;
                for (int s = 0; s < SkillBar.SLOTS; s++) {
                    Skill skill = who.getSkillBar().skillIn(s, who.getSkills());
                    slot = skill != null && skill.getGem() == got ? s : slot;
                }
                Player.SkillUse used = use(who, got);
                note("AC8 the reward gem socketed in a Plate Vest of a level 10 Marauder: socketed = "
                        + who.isSocketedInWornGear(got) + ", skill made = " + (skillOfGem(who, got) != null)
                        + ", on the skill bar in slot " + slot + ", enabled = " + who.isGemEnabled(got) + "; a use -> "
                        + used + ", " + auraState(who, got));
            }
            talk.close();
            flags.clearAll();
            for (String flag : kept) {
                flags.set(flag);
            }
        }
    }

    // AC3, AC7, AC9 in The Twilight Strand: the Marauder at level 10 with the kit's Driftwood Club
    // (Heavy Strike in it) and Vitality (Plate Vest) on the skill bar.
    static class VitalityUse extends VitalityScript {
        private static final String TEST_SOURCE = "vitality use test";
        private static final int MEASURE = 300;
        private static final int SWITCHES = 10;
        private static final int SWITCH_GAP = 80;
        private int key;
        private int heavyKey;
        private int expectedBand;
        private java.util.List<Double> frames;
        private double lifeBefore;
        private double otherOn;
        private double gainedOn;
        private int refusedBefore;
        private double manaBefore;

        @Override
        protected String name() {
            return "vitality_use";
        }

        // Each step's wait is the updates after it, before the next step.
        @Override
        protected void script() {
            then(20, () -> {
                player.setLevel(10);
                wearVigilant(player, vitality, null, null);
                moveAwayFromSpawn();
                paintGroundAround(zone, player);
                player.respawn(player.getFeetX(), player.getFeetY());
                key = keyOf(GemType.VITALITY);
                heavyKey = keyOf(GemType.HEAVY_STRIKE);
                placeMouse(MOUSE_AWAY);
                note(String.format(java.util.Locale.ROOT, "setup: Marauder level %d in %s (life %.0f / %d, mana %.0f / %d, "
                                + "full = %b), %s (%s) in the main hand, %s in a Plate Vest; skill bar: Heavy Strike in "
                                + "slot %d, Vitality in slot %d (key %s), enabled = %b", player.getLevel(),
                        zone.getArea().getName(), player.getLife(), player.getMaximumLife(), player.getMana(),
                        player.getMaximumMana(), player.getMana() == player.getMaximumMana(), club.getName(),
                        player.getWeaponClass(), gem(vitality), slotOf(GemType.HEAVY_STRIKE), slotOf(GemType.VITALITY),
                        player.getSkillBar().getKeyName(slotOf(GemType.VITALITY)), player.isGemEnabled(vitality)));
            });
            then(1, () -> FrameCapture.request("vitality_use_off"));
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC7 vitality_use_off: %s; reserved band drawn %d px "
                            + "(none = %b), mana globe at %s; buffs %d; slot lit = %b", auraState(player, vitality),
                    zone.getHud().getLastReservedHeight(), zone.getHud().getLastReservedHeight() == 0,
                    box(zone.getHud().manaGlobeBox()), player.getBuffs().size(), player.isAuraOn(vitality))));
            then(3, () -> pressKey(game, key, true));
            // The on shot after the 1.2 s cooldown, so its sweep does not cover the lit slot.
            then(80, () -> pressKey(game, key, false));
            then(1, () -> FrameCapture.request("vitality_use_on"));
            then(720, () -> {
                java.awt.Rectangle globe = zone.getHud().manaGlobeBox();
                expectedBand = (int) Math.round(globe.height * 28.0 / player.getMaximumMana());
                int band = zone.getHud().getLastReservedHeight();
                int buffIndex = player.getBuffs().indexOf(player.getAuraBuff(vitality));
                note(String.format(java.util.Locale.ROOT, "AC7 vitality_use_on (switched through the key %s, switches "
                                + "%d): %s; reserved band drawn %d px from the globe's top y %d to y %d (expected 28 / %d x "
                                + "%d px = %d px, within 2 px = %b), the blue under it up to the mana; slot %d lit (aura on "
                                + "= %b, box %s); buff \"%s\" icon %d at %s (top left); no mana spent, %d skill uses refused",
                        player.getSkillBar().getKeyName(slotOf(GemType.VITALITY)), zone.getCombat().getLog().getAuraSwitches(),
                        auraState(player, vitality), band, globe.y, globe.y + band, player.getMaximumMana(),
                        globe.height, expectedBand, Math.abs(band - expectedBand) <= 2, slotOf(GemType.VITALITY),
                        player.isAuraOn(vitality), box(slotBox(slotOf(GemType.VITALITY))),
                        buffIndex < 0 ? "none" : player.getBuffs().get(buffIndex).getName(), buffIndex,
                        buffIndex < 0 ? "-" : box(zone.getHud().buffFrameBox(buffIndex)), zone.getCombat().getLog().getAuraRefusedNoMana()));
                // The mana is spent by Heavy Strike only: no regeneration while it is (testing).
                player.getStats().add(Modifier.flat(Stat.MANA_REGENERATION_PERCENT,
                        -player.getStats().get(Stat.MANA_REGENERATION_PERCENT), TEST_SOURCE));
                note(String.format(java.util.Locale.ROOT, "AC7 spending: Heavy Strike's key %s held (cost %d), mana "
                                + "regeneration taken off while it is (testing), mana %.2f",
                        player.getSkillBar().getKeyName(slotOf(GemType.HEAVY_STRIKE)),
                        skillOf(GemType.HEAVY_STRIKE).computeStats(player).shownManaCost(), player.getMana()));
                pressKey(game, heavyKey, true);
            });
            then(5, () -> {
                pressKey(game, heavyKey, false);
                double left = player.getMana();
                int cost = skillOf(GemType.HEAVY_STRIKE).computeStats(player).shownManaCost();
                // What is left is less than one more strike: taken too, so the blue is empty.
                player.spendMana(left);
                note(String.format(java.util.Locale.ROOT, "AC7 after the strikes: %.2f mana left (less than one more "
                                + "strike's %d = %b; that rest also taken, testing), mana now %.2f", left, cost, left < cost,
                        player.getMana()));
            });
            then(1, () -> FrameCapture.request("vitality_use_spent"));
            then(MEASURE, () -> {
                int band = zone.getHud().getLastReservedHeight();
                note(String.format(java.util.Locale.ROOT, "AC7 vitality_use_spent: %s; reserved band drawn %d px (unchanged "
                                + "from the on shot's %d px within 2 px = %b), blue empty = %b", auraState(player, vitality),
                        band, expectedBand, Math.abs(band - expectedBand) <= 2, player.getMana() < 0.5));
                player.getStats().removeSource(TEST_SOURCE);
                startLife();
            });
            then(3, () -> {
                otherOn = otherRegeneration(player);
                gainedOn = player.getLife() - lifeBefore;
                measureNote(true, gainedOn, otherOn);
                frames = null;
                pressKey(game, key, true);
            });
            then(MEASURE, () -> {
                pressKey(game, key, false);
                startLife();
            });
            then(3, () -> {
                double other = otherRegeneration(player);
                double gained = player.getLife() - lifeBefore;
                measureNote(false, gained, other);
                double difference = (gainedOn - gained) / (MEASURE / 60.0);
                note(String.format(java.util.Locale.ROOT, "AC3 difference on - off: %.3f life per second (10.0 +-0.5 = "
                        + "%b)", difference, Math.abs(difference - 10.0) <= 0.5));
                // The mana is under the reservation now: a press through the key is refused.
                refusedBefore = zone.getCombat().getLog().getAuraRefusedNoMana();
                manaBefore = player.getMana();
                pressKey(game, key, true);
            });
            then(3, () -> {
                pressKey(game, key, false);
                note(String.format(java.util.Locale.ROOT, "AC4 in play: the key pressed with %.2f mana (under the 28 "
                                + "reserved): refused for want of mana = %b (\"%s\" shown in the middle of the screen), %s",
                        manaBefore, zone.getCombat().getLog().getAuraRefusedNoMana() > refusedBefore, Player.NOT_ENOUGH_MANA,
                        auraState(player, vitality)));
                // Full life and mana again (the testing life taken off) for the switches.
                player.getStats().removeSource(TEST_SOURCE);
                player.respawn(player.getFeetX(), player.getFeetY());
            });
            then(1, () -> frames = new java.util.ArrayList<>());
            // AC9: switched on and off 5 times through the key.
            for (int i = 0; i < SWITCHES; i++) {
                then(3, () -> pressKey(game, key, true));
                then(SWITCH_GAP - 3, () -> pressKey(game, key, false));
            }
            then(1, () -> {
                note(frameTimeSummary("AC9 " + SWITCHES + " switches (5 on, 5 off)", frames));
                note(frameLimits("AC9 " + SWITCHES + " switches", frames));
                double slowest = 0;
                for (double frame : frames) {
                    slowest = Math.max(slowest, frame);
                }
                note(String.format(java.util.Locale.ROOT, "AC9 switches made through the key %d in all, slowest frame "
                                + "%.2f ms (under 50 ms = %b); last %s", zone.getCombat().getLog().getAuraSwitches(), slowest, slowest < 50,
                        auraState(player, vitality)));
                frames = null;
                player.getStats().removeSource(TEST_SOURCE);
            });
        }

        // AC3: 300 life lost (a testing +500 maximum life, so 5 s of regeneration never fills it), and
        // the frame times of the measure with the aura on (AC9).
        private void startLife() {
            player.getStats().removeSource(TEST_SOURCE);
            player.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 500, TEST_SOURCE));
            player.setLifeForTesting(player.getMaximumLife() - 300);
            lifeBefore = player.getLife();
            frames = player.isAuraOn(vitality) ? new java.util.ArrayList<>() : null;
        }

        private void measureNote(boolean on, double gained, double other) {
            double expected = (other + (on ? 10.0 : 0)) * MEASURE / 60.0;
            note(String.format(java.util.Locale.ROOT, "AC3 aura %s over %d updates (5 s), life lost at the start %.0f: "
                            + "life gained %.2f; other regeneration %.3f per second; expected (%.3f%s) x 5 s = %.2f; within "
                            + "5%% = %b; %s", on ? "on" : "off", MEASURE, 300.0, gained, other, other, on ? " + 10.0" : "",
                    expected, Math.abs(gained - expected) <= 0.05 * expected, auraState(player, vitality)));
            if (on) {
                note(frameTimeSummary("AC9 " + MEASURE + " updates with the aura on", frames));
                note(frameLimits("AC9 " + MEASURE + " updates with the aura on", frames));
            }
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (frames != null) {
                frames.add(game.getLastFrameMillis());
            }
        }

        private java.awt.Rectangle slotBox(int slot) {
            java.awt.Point centre = zone.getHud().skillSlotCentre(slot);
            return new java.awt.Rectangle(centre.x - 24, centre.y - 24, 49, 49);
        }

        private static String box(java.awt.Rectangle box) {
            return "(" + box.x + ", " + box.y + ", " + box.width + " x " + box.height + ")";
        }
    }
}
