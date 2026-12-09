package scenarios;

import Exile.actors.ActorSprite;
import Exile.actors.CharacterClass;
import Exile.ui.CharacterCreationScreen;
import Exile.items.ClassStartItems;
import Exile.actors.ClassTexts;
import Exile.world.Container;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.actors.HungryCorpse;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.actors.PassiveTree;
import Exile.ui.PassiveTreeScreen;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.combat.PrismaticBurst;
import Exile.effects.PrismaticBurstArt;
import Exile.combat.Skill;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.combat.SpectralThrow;
import Exile.items.StartingKit;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec083WitchPlayable.WitchTree;
import scenarios.Spec100BurningArrowInUse.G09bBurningArrow;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.gemsAnywhere;
import static scenarios.ScenarioSupport.kitAttack;
import static scenarios.ScenarioSupport.kitBag;
import static scenarios.ScenarioSupport.kitEquipment;
import static scenarios.ScenarioSupport.kitSockets;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 104-scion-playable:
// Make the Scion playable with her own sprites, Rusted Sword, Spectral Throw and Prismatic Burst Support.
public final class Spec104ScionPlayable {
    private Spec104ScionPlayable() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("g13_scion_creation", ScionCreation::new);
        registry.register("g13_scion_strand", ScionStrand::new);
        registry.register("g13_scion_tree", ScionTree::new);
        registry.register("g13_spectral_throw", G13SpectralThrow::new);
        registry.register("g13_scion_frame_time", ScionFrameTime::new);
    }

    // AC1, AC2: the creation screen with the Scion picked and the name Elara; all seven classes selectable.
    static class ScionCreation extends ScionScript {
        @Override
        protected String name() {
            return "g13_scion_creation";
        }

        @Override
        protected void script() {
            then(5, () -> note("scene = " + scene() + ", characters " + list() + " (empty temporary folder)"));
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> creation() != null, 2, () -> note("Create pressed: scene = " + scene() + ", picked at the start = "
                    + creation().getPicked().getDisplayName()));
            type(SCION_NAME);
            clickButton(() -> classButton(CharacterClass.SCION));
            then(10, () -> {
                FrameCapture.request("g13_scion_creation");
                CharacterCreationScreen screen = creation();
                ClassTexts.Text text = ClassTexts.of(screen.getPicked());
                java.util.List<String> entries = new java.util.ArrayList<>();
                int greyed = 0;
                for (CharacterClass each : CharacterCreationScreen.ORDER) {
                    entries.add(each.getDisplayName() + (classButton(each).isEnabled() ? " (selectable)" : " (greyed)"));
                    greyed += classButton(each).isEnabled() ? 0 : 1;
                }
                note("AC1 shot g13_scion_creation: picked " + screen.getPicked().getDisplayName() + " (framed in gold), "
                        + "name field \"" + screen.getNameField().getText() + "\", Create enabled = "
                        + screen.getCreateButton().isEnabled() + "; entries " + entries + "; none greyed = " + (greyed == 0));
                java.util.List<String> lines = screen.getDescription().getLines();
                note("AC1 traits \"" + text.traits() + "\" (T:characters r2 TraitDescription \"Traits: Strength, "
                        + "Dexterity, Intelligence\": " + text.traits().equals("Traits: Strength, Dexterity, Intelligence")
                        + "), attributes \"" + text.attributes() + "\" (\"Strength 20, Dexterity 20, Intelligence 20\": "
                        + text.attributes().equals("Strength 20, Dexterity 20, Intelligence 20") + "); description lines "
                        + lines + " (T:characters r2 Description, table row " + text.tableRow() + "; starts \"A Scion is "
                        + "perfection in mind, body, and grace\" = " + (!lines.isEmpty() && lines.get(0).startsWith(
                        "A Scion is perfection in mind, body, and grace")) + ")");
                java.awt.Rectangle sprite = screen.spriteBox();
                note("AC1 sprite beside the panel: " + CharacterClass.SCION.getIdleSheet() + " (the Scion's own idle "
                        + "sheet, rendered from art/models/characters/" + CharacterClass.SCION.getModelFolder()
                        + "/adventurer.sm), box " + box(sprite) + ", left of the info panel (x "
                        + screen.getInfoPanel().getLeft() + ") = " + (sprite.x + sprite.width <= screen.getInfoPanel().getLeft()));
                int fine = 0;
                for (CharacterClass each : CharacterClass.values()) {
                    java.util.List<String> found = new java.util.ArrayList<>();
                    for (String sheet : each.getSheets()) {
                        for (String file : new String[]{sheet + ".png", sheet + ".properties"}) {
                            if (GameFiles.exists(file)) {
                                found.add(file.substring(file.lastIndexOf('/') + 1));
                            }
                        }
                    }
                    boolean all = each.missingSheets().isEmpty();
                    boolean equal = CharacterCreationScreen.isSelectable(each) == all;
                    fine += equal && all ? 1 : 0;
                    note("AC2 " + each.getDisplayName() + ": selectable = " + CharacterCreationScreen.isSelectable(each)
                            + ", sheet files found " + found.size() + "/10 " + found + ", selectable == (all sheets exist) = "
                            + equal);
                }
                note("AC2 all seven classes selectable with all their sheets = " + (fine == 7));
            });
        }
    }

    // AC3-AC6, AC11, AC12: a new Scion on the Strand through the real start: her start, her bag, her sheets, the
    // corpse's gem, the chest's gem, Spectral Throw's tooltip, the sword with both gems socketed; her texts, her save,
    // and a new Marauder's, Witch's, Ranger's, Duelist's, Shadow's and Templar's start values.
    static class ScionStrand extends ScionScript {
        private static final int GEM_COLUMN = 8;
        private static final int GEM_ROW = 2;
        private GroundItem ground;
        private Container chest;

        @Override
        protected String name() {
            return "g13_scion_strand";
        }

        @Override
        protected void script() {
            createCharacter(SCION_NAME, CharacterClass.SCION);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            then(4, this::noteStart);
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(6, () -> {
                FrameCapture.request("g13_scion_strand_inventory");
                Player player = player();
                note("AC3 shot g13_scion_strand_inventory: inventory open = " + zone().isInventoryOpen() + "; equipment "
                        + kitEquipment(player) + "; bag " + kitBag(player) + "; gems anywhere = " + gemsAnywhere(player));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(1, this::sheets);
            then(1, () -> {
                ground = zone().getInstance().getGroundItems().get(0);
                int x = zone().getCamera().toScreenX(ground.x());
                int y = zone().getCamera().toScreenY(ground.y()) - 19;
                game.getMouse().placeAt(x, y);
                game.getMouse().setLeftPressed(true);
                note("AC3 click on the label of " + ground.item().getName() + " at screen (" + x + ", " + y + ")");
            });
            then(3, () -> {
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            thenWhen(() -> inBag(ground.item()), 2, () -> {
                Player player = player();
                sword = ground.item();
                note("AC3 the sword was picked up by its label: in the bag = true, " + kitSockets(sword));
                player.getInventory().remove(sword);
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, sword);
                player.refreshSkills();
                boolean equal = player.getAttackMinDamage() == 4 && player.getAttackMaxDamage() == 9
                        && player.getAttackTimeMillis() == 645 && sword.getBase().getCriticalChance() == 5
                        && player.getReachUnits() == 11;
                note(f("AC3 with the Rusted Sword (%s, weapon class %s) the Scion shows %s, critical %.2f%%, range %d units "
                                + "(T:weapontypes r119 OneHandSword1: DamageMin 4, DamageMax 9, Speed 645 ms, Critical 500, "
                                + "RangeMax 11: equal = %b)", sword.getBase(), player.getWeaponClass(), kitAttack(player),
                        sword.getBase().getCriticalChance(), player.getReachUnits(), equal));
            });
            then(1, () -> {
                Npc exile = zone().exileNpc();
                double[] spot = openSpot(exile.getFeetX(), exile.getFeetY() - 140);
                player().respawn(spot[0], spot[1]);
                paintGroundAround(zone(), player());
            });
            then(3, () -> {
                Npc exile = zone().exileNpc();
                game.getMouse().placeAt(zone().getCamera().toScreenX(exile.getFeetX()),
                        zone().getCamera().toScreenY(exile.getFeetY()));
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            thenWhen(() -> zone().getTalkPanel().getSpeech() != null, 1, () -> {
                NpcTalkPanel.Speech speech = zone().getTalkPanel().getSpeech();
                String key = DyingExileScene.WEAPON_TEXT;
                String bare = DyingExileScene.NO_WEAPON_TEXT;
                note("AC11 the Dying Exile's speech to the Scion (the sword in her hand): key " + key + " (T:npctalk "
                        + "r175, text T:npctextaudio r154), class of the text = " + (NpcTalk.get().classOf(key) == null
                        ? "every class (the row's Characters list is empty)" : NpcTalk.get().classOf(key))
                        + "; shown text equals the table row = " + speech.getText().equals(NpcTalk.get().text(key))
                        + "; first line \"" + speech.getLines().getLine(1) + "\"; says \"Marauder\" = "
                        + speech.getText().contains("Marauder") + "; DyingExileScene.speechFor(" + bare + ", Scion) "
                        + "equals T:npctextaudio r156 = " + DyingExileScene.speechFor(bare, CharacterClass.SCION)
                        .equals(NpcTalk.get().text(bare)) + " (no fallback needed for either)");
                player().setLifeForTesting(player().getMaximumLife());
            });
            thenWhen(() -> zone().getExileScene().isExileDead(), 2, () -> {
                HungryCorpse corpse = zone().getExileScene().getCorpse();
                zone().strike(corpse, Damage.physical(10000));
                note("AC5 the exile died; the corpse struck through the zone's hit path: dead = " + corpse.isDead());
            });
            thenWhen(() -> zone().getExileScene().getGem() != null, 20, () -> {
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                paintGroundAround(zone(), player());
            });
            then(3, () -> {
                FrameCapture.request("g13_scion_gem");
                GroundItem gem = zone().getExileScene().getGem();
                note(f("AC5 shot g13_scion_gem: the corpse dropped \"%s\" (%s, T:characters r2 StartSkillGem %d -> "
                                + "T:skillgems r209 SkillGemThrownWeapon) at (%.0f, %.0f), %.0f px from the player, on the "
                                + "screen at (%d, %d)", gem.item().getName(), gem.item().getBase().getGem(),
                        ClassStartItems.rowsOf(CharacterClass.SCION).skillGemRow(), gem.x(), gem.y(),
                        Math.hypot(gem.x() - player().getFeetX(), gem.y() - player().getFeetY()),
                        zone().getCamera().toScreenX(gem.x()), zone().getCamera().toScreenY(gem.y())));
            });
            then(1, () -> {
                GroundItem gem = zone().getExileScene().getGem();
                zone().getInstance().removeGroundItemNow(gem);
                throwGem = gem.item();
                player().getInventory().add(throwGem);
                for (Container container : zone().getInstance().getContainers()) {
                    if (container.getId().equals(Container.LARGE_CHEST_ID)) {
                        chest = container;
                    }
                }
                double[] spot = openSpot(chest.getFootX(), chest.getFootY() + 150);
                player().respawn(spot[0], spot[1]);
                paintGroundAround(zone(), player());
            });
            then(4, () -> {
                game.getMouse().placeAt(zone().getCamera().toScreenX(chest.getX() + chest.getWidth() / 2.0),
                        zone().getCamera().toScreenY(chest.getY() + chest.getHeight() / 2.0));
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            thenWhen(() -> chest.getState() == Container.State.OPEN, 40, () -> paintGroundAround(zone(), player()));
            then(3, () -> {
                FrameCapture.request("g13_scion_chest");
                java.util.List<String> lying = new java.util.ArrayList<>();
                for (GroundItem item : zone().getInstance().getGroundItems()) {
                    if (Math.hypot(item.x() - chest.getFootX(), item.y() - chest.getFootY()) < 200) {
                        lying.add(item.item().getName());
                    }
                }
                note("AC5 shot g13_scion_chest: the Large Chest opened by a click (state " + chest.getState() + "), items "
                        + "dropped = " + chest.getItemsDropped() + ", on the ground by it " + lying + " (T:characters r2 "
                        + "StartSupportGem " + ClassStartItems.rowsOf(CharacterClass.SCION).supportGemRow()
                        + " -> T:skillgems r735 SupportGemPrismaticBurst, named Prismatic Burst Support)");
                StringBuilder others = new StringBuilder();
                for (CharacterClass each : new CharacterClass[]{CharacterClass.MARAUDER, CharacterClass.WITCH,
                        CharacterClass.RANGER, CharacterClass.DUELIST, CharacterClass.SHADOW, CharacterClass.TEMPLAR}) {
                    others.append("; a new ").append(each.getDisplayName()).append("'s corpse ")
                            .append(DyingExileScene.startGem(each)).append(", chest ").append(Container.startSupportGem(each));
                }
                note("AC5 gems dropped: the Scion's corpse " + DyingExileScene.startGem(CharacterClass.SCION) + ", chest "
                        + Container.startSupportGem(CharacterClass.SCION) + others + ": the other six unchanged = "
                        + (DyingExileScene.startGem(CharacterClass.MARAUDER) == GemType.HEAVY_STRIKE
                        && Container.startSupportGem(CharacterClass.MARAUDER) == GemType.RUTHLESS
                        && DyingExileScene.startGem(CharacterClass.WITCH) == GemType.FIREBALL
                        && Container.startSupportGem(CharacterClass.WITCH) == GemType.ARCANE_SURGE
                        && DyingExileScene.startGem(CharacterClass.RANGER) == GemType.BURNING_ARROW
                        && Container.startSupportGem(CharacterClass.RANGER) == GemType.MOMENTUM
                        && DyingExileScene.startGem(CharacterClass.DUELIST) == GemType.DOUBLE_STRIKE
                        && Container.startSupportGem(CharacterClass.DUELIST) == GemType.CHANCE_TO_BLEED
                        && DyingExileScene.startGem(CharacterClass.SHADOW) == GemType.VIPER_STRIKE
                        && Container.startSupportGem(CharacterClass.SHADOW) == GemType.CHANCE_TO_POISON
                        && DyingExileScene.startGem(CharacterClass.TEMPLAR) == GemType.HOLY_STRIKE
                        && Container.startSupportGem(CharacterClass.TEMPLAR) == GemType.HALLOW));
            });
            then(1, () -> {
                Player player = player();
                for (GroundItem item : new java.util.ArrayList<>(zone().getInstance().getGroundItems())) {
                    if (item.item().getBase().getGem() == GemType.PRISMATIC_BURST) {
                        zone().getInstance().removeGroundItemNow(item);
                        burstGem = item.item();
                    }
                }
                player.getInventory().remove(throwGem);
                boolean placed = burstGem != null && player.getInventory().place(throwGem, GEM_COLUMN, GEM_ROW)
                        && player.getInventory().place(burstGem, GEM_COLUMN + 1, GEM_ROW);
                note("AC6 both gems picked up and put in the bag at (" + GEM_COLUMN + ", " + GEM_ROW + ") and ("
                        + (GEM_COLUMN + 1) + ", " + GEM_ROW + "): placed = " + placed + (placed ? "" : "  <-- WRONG")
                        + "; bag " + kitBag(player));
                pressKey(game, java.awt.event.KeyEvent.VK_I, true);
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(2, () -> {
                java.awt.Point at = zone().getInventoryPanel().cellCentre(GEM_COLUMN, GEM_ROW);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(4, this::throwTooltip);
            then(1, () -> {
                Player player = player();
                player.getInventory().remove(throwGem);
                player.getInventory().remove(burstGem);
                sword.getSockets().get(0).setGem(throwGem);
                sword.getSockets().get(1).setGem(burstGem);
                player.refreshSkills();
                game.getMouse().placeAt(INVENTORY_MOUSE.x, INVENTORY_MOUSE.y);
                Skill skill = skillOf(GemType.SPECTRAL_THROW);
                SkillStats stats = skill == null ? null : skill.computeStats(player);
                note(f("AC6 Spectral Throw and Prismatic Burst Support socketed in the Rusted Sword: %s; the link accepted "
                                + "= %b (supports \"%s\"); mana cost with the support %.2f (5 x %d%% = 6.5: equal = %b), "
                                + "shown \"%s\" (7 = %b: SkillStats.costText rounds it half up, the rule of spec 023, as "
                                + "Hallow's 6 x 1.1 = 6.6 -> 7; T:grantedeffectsperlevel r76148 CostMultiplier 130); burst level "
                                + "%d on each hit",
                        kitSockets(sword), skill != null && skill.hasSupport(GemType.PRISMATIC_BURST),
                        skill == null ? "none" : skill.describeSupports(), stats == null ? 0 : stats.manaCost,
                        GemType.PRISMATIC_BURST.getCostMultiplier(), stats != null && Math.abs(stats.manaCost - 6.5) < 1e-9,
                        stats == null ? "-" : stats.costText(), stats != null && stats.shownManaCost() == 7,
                        stats == null ? 0 : stats.prismaticBurstLevel));
                note("AC6 Prismatic Burst Support's allowed types (T:grantedeffects r12766 SupportPrismaticBurst, letter J: "
                        + "AllowedActiveSkillTypes Attack; ExcludedActiveSkillTypes Triggered, RemoteMined, Trapped, "
                        + "DisallowTriggerSupports; GemType.supports follows the Attack tag) -> link accepted for Spectral "
                        + "Throw " + GemType.PRISMATIC_BURST.supports(GemType.SPECTRAL_THROW.getTags()) + ", Heavy Strike "
                        + GemType.PRISMATIC_BURST.supports(GemType.HEAVY_STRIKE.getTags()) + ", Double Strike "
                        + GemType.PRISMATIC_BURST.supports(GemType.DOUBLE_STRIKE.getTags()) + ", Viper Strike "
                        + GemType.PRISMATIC_BURST.supports(GemType.VIPER_STRIKE.getTags()) + ", Holy Strike "
                        + GemType.PRISMATIC_BURST.supports(GemType.HOLY_STRIKE.getTags()) + ", Molten Strike "
                        + GemType.PRISMATIC_BURST.supports(GemType.MOLTEN_STRIKE.getTags()) + ", Burning Arrow "
                        + GemType.PRISMATIC_BURST.supports(GemType.BURNING_ARROW.getTags()) + "; refused for Fireball "
                        + GemType.PRISMATIC_BURST.supports(GemType.FIREBALL.getTags()) + " (a spell: tags "
                        + GemType.FIREBALL.getTags() + ", no Attack)");
                linkedTo(GemType.HEAVY_STRIKE, CharacterClass.MARAUDER);
                linkedTo(GemType.DOUBLE_STRIKE, CharacterClass.DUELIST);
                linkedTo(GemType.BURNING_ARROW, CharacterClass.RANGER);
                linkedTo(GemType.FIREBALL, CharacterClass.WITCH);
            });
            then(3, () -> FrameCapture.request("g13_scion_sockets"));
            then(1, () -> note("AC6 shot g13_scion_sockets: the inventory open with the Rusted Sword in the weapon slot, "
                    + "Spectral Throw (green) and Prismatic Burst Support (blue) in its linked sockets: " + kitSockets(sword)));
            then(2, () -> {
                pressKey(game, java.awt.event.KeyEvent.VK_I, true);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            then(2, () -> {
                pressKey(game, java.awt.event.KeyEvent.VK_I, false);
                zone().getCharacterPanel().toggle();
                zone().getJournalPanel().toggle();
            });
            then(3, () -> {
                java.util.List<String> checked = new java.util.ArrayList<>();
                checked.add(player().getCharacterClass().getDisplayName());
                checked.addAll(zone().getCharacterPanel().drawnTexts());
                checked.addAll(zone().getJournalPanel().getListLines());
                checked.addAll(zone().getJournalPanel().getTextLines());
                checked.add(new CharacterList.Entry(player().getName(), player().getCharacterClass(), player().getLevel())
                        .describe());
                boolean marauder = false;
                for (String text : checked) {
                    marauder |= text != null && text.contains("Marauder");
                }
                note("AC11 strings checked (character panel class line and rows, journal list and text, title list row): "
                        + checked + "; any says \"Marauder\" = " + marauder);
                zone().getCharacterPanel().toggle();
                zone().getJournalPanel().toggle();
            });
            then(2, this::save);
            then(1, () -> {
                compare(CharacterClass.MARAUDER, "class Marauder, base life 38, base mana 34, maximum life 66, maximum "
                        + "mana 47, attributes 32/14/14, ground weapon Driftwood Club (R-R), drop gems Heavy Strike and "
                        + "Ruthless Support, sheets poe/marauder/marauder_idle_unarmed...", "spec 019 / 083 / 099 / 101 / 102 / 103");
                compare(CharacterClass.WITCH, "class Witch, base life 38, base mana 34, maximum life 57, maximum mana 56, "
                        + "attributes 14/14/32, ground weapon Driftwood Wand (B-B), drop gems Fireball and Arcane Surge "
                        + "Support, sheets poe/witch/witch_idle_unarmed...", "spec 083 / 099 / 101 / 102 / 103");
                compare(CharacterClass.RANGER, "class Ranger, base life 38, base mana 34, maximum life 57, maximum mana 47, "
                        + "attributes 14/32/14, ground weapon Crude Bow (G-G), drop gems Burning Arrow and Momentum "
                        + "Support, sheets poe/ranger/ranger_idle_unarmed...", "spec 099 / 101 / 102 / 103");
                compare(CharacterClass.DUELIST, "class Duelist, base life 38, base mana 34, maximum life 61, maximum mana "
                        + "47, attributes 23/23/14, ground weapon Rusted Sword (G-R), drop gems Double Strike and Chance to "
                        + "Bleed Support, sheets poe/duelist/duelist_idle_unarmed...", "spec 101 / 102 / 103");
                compare(CharacterClass.SHADOW, "class Shadow, base life 38, base mana 34, maximum life 57, maximum mana "
                        + "51, attributes 14/23/23, ground weapon Glass Shank (G-G), drop gems Viper Strike and Chance to "
                        + "Poison Support, sheets poe/shadow/shadow_idle_unarmed...", "spec 102 / 103");
                compare(CharacterClass.TEMPLAR, "class Templar, base life 38, base mana 34, maximum life 61, maximum mana "
                        + "51, attributes 23/14/23, ground weapon Driftwood Sceptre (R-R), drop gems Holy Strike and Hallow "
                        + "Support, sheets poe/templar/templar_idle_unarmed...", "spec 103 (its character panel: life 61, "
                        + "mana 51)");
                otherSkills();
                SkillStats strike = G09bBurningArrow.startSkill(new Player(CharacterClass.DUELIST, 0, 0),
                        GemType.DOUBLE_STRIKE);
                Damage strikeHit = strike.rollHit(new java.util.Random(7));
                note(f("AC12 a new Duelist's Double Strike: mana %.2f, damage %.4f-%.4f physical per strike, one strike "
                                + "(seed 7) %.3f; spec 101's log: mana 7, 5.9821 to 13.4597: equal = %b", strike.manaCost,
                        strike.minPhysical, strike.maxPhysical, strikeHit.physical(), strike.manaCost == 7
                                && Math.abs(strike.minPhysical - 5.9821) < 0.0001
                                && Math.abs(strike.maxPhysical - 13.4597) < 0.0001));
                SkillStats viper = G09bBurningArrow.startSkill(new Player(CharacterClass.SHADOW, 0, 0),
                        GemType.VIPER_STRIKE);
                note(f("AC12 a new Shadow's Viper Strike: mana %.2f, damage %.4f-%.4f before its conversion; spec 102's "
                                + "log: mana 6, 9.5044 to 15.8406: equal = %b", viper.manaCost, viper.minPhysical,
                        viper.maxPhysical, viper.manaCost == 6 && Math.abs(viper.minPhysical - 9.5044) < 0.0001
                                && Math.abs(viper.maxPhysical - 15.8406) < 0.0001));
                SkillStats holy = G09bBurningArrow.startSkill(new Player(CharacterClass.TEMPLAR, 0, 0),
                        GemType.HOLY_STRIKE);
                note(f("AC12 a new Templar's Holy Strike: mana %.2f, damage %.4f-%.4f before its conversion; spec 103's "
                                + "log: mana 6, 12.9210 to 17.7663: equal = %b", holy.manaCost, holy.minPhysical,
                        holy.maxPhysical, holy.manaCost == 6 && Math.abs(holy.minPhysical - 12.9210) < 0.0001
                                && Math.abs(holy.maxPhysical - 17.7663) < 0.0001));
            });
        }

        // AC6: the support linked to another class's start skill (its beach weapon), the link logged.
        private void linkedTo(GemType type, CharacterClass characterClass) {
            Player other = new Player(characterClass, 0, 0);
            Item weapon = StartingKit.startWeapon(characterClass);
            // The second socket made blue for the support (test set-up: in the game a socket's colour is random).
            weapon.setSockets(java.util.List.of(weapon.getSockets().get(0).getColour(), SocketColour.BLUE),
                    new boolean[]{true});
            weapon.getSockets().get(0).setGem(ItemGenerator.gem(type));
            weapon.getSockets().get(1).setGem(ItemGenerator.gem(GemType.PRISMATIC_BURST));
            other.getEquipment().equip(EquipmentSlot.MAIN_HAND, weapon);
            other.refreshSkills();
            for (Skill skill : other.getSkills()) {
                if (skill.getType() == type) {
                    SkillStats stats = skill.computeStats(other);
                    note(f("AC6 Prismatic Burst linked to %s (a %s's %s, sockets %s): link accepted = %b, burst level %d, "
                                    + "mana %.2f", type.getDisplayName(), characterClass.getDisplayName(), weapon.getName(),
                            sockets(weapon), skill.hasSupport(GemType.PRISMATIC_BURST), stats.prismaticBurstLevel,
                            stats.manaCost));
                }
            }
        }

        private void noteStart() {
            FrameCapture.request("g13_scion_strand_start");
            Player player = player();
            CharacterClass.Row row = CharacterClass.SCION.getRow();
            Stats stats = player.getStats();
            CharacterClass scion = player.getCharacterClass();
            boolean equal = scion.getBaseLife() == row.life() && scion.getBaseMana() == row.mana()
                    && stats.getInt(Stat.STRENGTH) == row.strength() && stats.getInt(Stat.DEXTERITY) == row.dexterity()
                    && stats.getInt(Stat.INTELLIGENCE) == row.intelligence();
            boolean table = row.life() == 38 && row.mana() == 34 && row.strength() == 20 && row.dexterity() == 20
                    && row.intelligence() == 20;
            note("AC3 shot g13_scion_strand_start: class " + scion.getDisplayName() + ", name " + player.getName()
                    + ", base life " + scion.getBaseLife() + ", base mana " + scion.getBaseMana() + ", Strength "
                    + stats.getInt(Stat.STRENGTH) + ", Dexterity " + stats.getInt(Stat.DEXTERITY) + ", Intelligence "
                    + stats.getInt(Stat.INTELLIGENCE) + " (character_classes.txt " + row.life() + "/" + row.mana() + "/"
                    + row.strength() + "/" + row.dexterity() + "/" + row.intelligence() + " = T:characters r2 BaseMaxLife "
                    + "38, BaseMaxMana 34, 20/20/20: " + table + "; equal = " + equal + "). Maximum life "
                    + player.getMaximumLife() + " and mana " + player.getMaximumMana() + " on the globes");
            note("AC3 bare hands " + kitAttack(player) + " (T:characters r2 MinDamage 2, MaxDamage 6, WeaponSpeed 833 ms; "
                    + "character_classes.txt " + row.minDamage() + "-" + row.maxDamage() + " at " + row.attackTimeMillis()
                    + " ms; equal = " + (player.getAttackMinDamage() == 2 && player.getAttackMaxDamage() == 6
                    && player.getAttackTimeMillis() == 833) + "); weapon slot "
                    + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null ? "empty" : "FULL  <-- WRONG")
                    + "; sprite sheets " + java.util.Arrays.toString(scionSheets()));
            for (GroundItem item : zone().getInstance().getGroundItems()) {
                note(f("AC3 on the ground: \"%s\" (%s), %.0f px from the player (within 300 = %b), %s (one green, one "
                                + "blue, linked: the project's fixed sockets, the colours of Spectral Throw (T:skillgems r209 "
                                + "GemColour 2) and Prismatic Burst Support (r735 GemColour 3); random in the game)",
                        item.item().getName(), item.item().getBase(),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()) <= 300, kitSockets(item.item())));
            }
        }

        // AC4: each sheet's numbers, the height against the Marauder's, and the picture of them.
        private void sheets() {
            String[] scion = scionSheets();
            String[] marauder = CharacterClass.MARAUDER.getSheets();
            String[] clips = {"idle_relaxed_wand (fallback: adventurer/rig.ast has no idle_relaxed_unarmed, the relaxed "
                    + "idle the other classes use; its idle_unarmed is a crouched fighting stance, 80 px tall = 0.81 of "
                    + "the Marauder's, under the 0.85 limit; idle_relaxed_wand is the relaxed one-hand stance, drawn with "
                    + "the bare body so nothing is in her hand)", "run_unarmed", "attack1_unarmed", "flinch_unarmed", "death (a plain "
                    + "\"death\": no fallback)", "throwfast_sword (names considered: every clip with \"throw\" in "
                    + "adventurer/rig.ast: chain_throw_sword_01, fast_throwfast_sword, throw_dagger, throwfast_sword, "
                    + "throwfast_unarmed, throwfast_2hsword and the other throw*/throwfast* weapon variants; the one-hand "
                    + "sword throw taken, as the Rusted Sword is one; no fallback)"};
            note("AC4 the Scion's sheets were rendered from art/models/characters/"
                    + CharacterClass.SCION.getModelFolder() + "/adventurer.sm, mesh rig_7a64d652.smd, 12 parts, one of "
                    + "each; 51 bones; texture adventurer_colour_dxt1.dds; animations of adventurer/rig.ast (799 clips, "
                    + "read with ast_tracks.py); make_sprites.py --step 3 --elevation 45 --pixels-per-metre 80, "
                    + "trim_sheet.py; the run sheet plays 3 updates per frame as the other classes'. Folder: "
                    + "resources/poe/scion/scion_* (the build's rule for every class, poe/<class>/<class>_<animation>), "
                    + "not resources/poe/adventurer/adventurer_* as the spec says");
            for (int i = 0; i < scion.length; i++) {
                java.util.Properties settings = GameFiles.readProperties(scion[i] + ".properties");
                int frames = GameFiles.number(settings, "frameCount");
                note("AC4 " + sheetSettings(scion[i]) + "; animation " + clips[i] + "; facing DOWN frame 0: figure "
                        + figureHeight(scion[i], 0, 0) + " px tall, lowest pixel " + lowestBelowFeet(scion[i], 0, 0)
                        + " px below the feet line; last frame: " + figureHeight(scion[i], 0, frames - 1) + " px tall");
            }
            int scionHeight = figureHeight(scion[0], 0, 0);
            int marauderHeight = figureHeight(marauder[0], 0, 0);
            double ratio = scionHeight / (double) marauderHeight;
            int scionRun = tallestFigure(scion[1]);
            int marauderRun = tallestFigure(marauder[1]);
            note(f("AC4 scion_vs_marauder_height_ratio = %.3f (idle, facing DOWN, frame 0: figure %d px against %d px, "
                            + "top above the feet line); between 0.85 and 1.15 = %b. Same action check: run sheets, tallest "
                            + "figure facing DOWN %d px against %d px = %.3f. The models: adventurer's mesh bbox height "
                            + "159.92 units, warrior.sm 190.5 (= %.3f)", ratio, scionHeight, marauderHeight,
                    ratio >= 0.85 && ratio <= 1.15, scionRun, marauderRun, scionRun / (double) marauderRun,
                    159.923 / 190.53));
            int cell = 250;
            int columns = 15;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(cell * columns, cell * 2 + 40,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = picture.createGraphics();
            g.setColor(new java.awt.Color(150, 132, 104));
            g.fillRect(0, 0, picture.getWidth(), picture.getHeight());
            g.setColor(java.awt.Color.BLACK);
            g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 16));
            for (Engine.Facing facing : Engine.Facing.values()) {
                drawFrame(g, scion[0], facing.ordinal(), 0, facing.ordinal() * cell, 20, cell, "idle " + facing);
            }
            int x = 0;
            // Run, attack, throw, flinch, death.
            int[] order = {1, 2, 5, 3, 4};
            String[] labels = {"", "run", "attack", "flinch", "death", "throw"};
            for (int i : order) {
                int frames = GameFiles.number(GameFiles.readProperties(scion[i] + ".properties"), "frameCount");
                for (int column : new int[]{0, frames / 2, frames - 1}) {
                    drawFrame(g, scion[i], 0, column, x, cell + 40, cell, labels[i] + " " + column + "/" + frames);
                    x += cell;
                }
            }
            g.dispose();
            FrameCapture.save("g13_scion_sheets", picture);
            note("AC4 g13_scion_sheets.png: top row the idle sheet's eight facings (frame 0), bottom row run, attack, "
                    + "throw, flinch and death facing DOWN (first, middle and last frame); the red line is each sheet's "
                    + "feet line");
        }

        private void throwTooltip() {
            FrameCapture.request("g13_scion_tooltip");
            Player player = player();
            GemType type = GemType.SPECTRAL_THROW;
            java.util.List<String> lines = ItemTooltip.textOf(throwGem, player);
            note("AC6 shot g13_scion_tooltip: mouse on the gem = " + (zone().getInventoryPanel()
                    .itemAt(game.getMouse().getX(), game.getMouse().getY()) == throwGem) + "; tooltip lines " + lines
                    + "; red lines " + ItemTooltip.warningsOf(throwGem, player));
            note("AC6 Spectral Throw level 1: name \"" + type.getDisplayName() + "\", colour " + type.getColour()
                    + " (T:skillgems r209 GemColour 2, Strength 40% / Dexterity 60%), tag line \"" + type.tagLine()
                    + "\" (T:gemeffects SpectralThrow GemTags dexterity, grants_active_skill, attack, projectile; "
                    + "T:activeskills r367 ActiveSkillTypes Attack, RangedAttack, Projectile, ProjectilesFromUser)");
            note("AC6 mana cost " + type.getManaCost(1) + " (T:grantedeffectsperlevel r27124 CostAmounts [5]: equal = "
                    + (type.getManaCost(1) == 5) + "; line \"Cost: 5 Mana\" shown = " + lines.contains("Cost: 5 Mana")
                    + "); attack speed change " + (int) type.getAttackSpeedChange(1) + "% (r27124 AttackSpeedMultiplier 20: "
                    + "equal = " + (type.getAttackSpeedChange(1) == 20) + "; line \"20% more Attack Speed\" shown = "
                    + lines.contains("20% more Attack Speed") + "); player level " + type.getPlayerLevelFor(1)
                    + " (r27124 PlayerLevelReq 1: equal = " + (type.getPlayerLevelFor(1) == 1) + ")");
            note(f("AC6 damage line \"Attack Damage: %.1f%% of Base\" (T:grantedeffectstatsetsperlevel r26961 BaseMultiplier "
                            + "0 read as 100%% + 0%%, spec 028's reading, unverified: equal = %b); hit memory %d ms "
                            + "(T:grantedeffectstatsets r2889 spectral_throw_forget_hit_list_time_override 225: equal = %b); "
                            + "gem levels 1-6 PlayerLevelReq %d/%d/%d/%d/%d/%d, mana %d/%d/%d/%d/%d/%d (1/2/4/7/11/16, "
                            + "5/5/5/5/6/6: r27124-r27129)", type.getEffectiveness(1), type.getEffectiveness(1) == 100,
                    GemType.SPECTRAL_THROW_FORGET_HIT_MILLIS, GemType.SPECTRAL_THROW_FORGET_HIT_MILLIS == 225,
                    type.getPlayerLevelFor(1), type.getPlayerLevelFor(2), type.getPlayerLevelFor(3),
                    type.getPlayerLevelFor(4), type.getPlayerLevelFor(5), type.getPlayerLevelFor(6), type.getManaCost(1),
                    type.getManaCost(2), type.getManaCost(3), type.getManaCost(4), type.getManaCost(5), type.getManaCost(6)));
            note("AC6 description \"" + type.getDescription() + "\" (T:activeskills r367: equal = "
                    + GemType.SPECTRAL_THROW_DESCRIPTION.equals(type.getDescription()) + ", shown in "
                    + type.descriptionLines().size() + " lines); weapon rule line \"" + GemType.REQUIRES_SPECTRAL_THROW_WEAPON
                    + "\" (r367 WeaponRestriction_ItemClassesKeys)");
            GemType support = GemType.PRISMATIC_BURST;
            GemLevels.BurstRow burst = GemLevels.burst(support, 1);
            note(f("AC6 Prismatic Burst Support level 1: cost multiplier %d (T:grantedeffectsperlevel r76148 "
                            + "CostMultiplier 130: equal = %b), trigger chance %.0f%% (T:grantedeffectstatsets r12707 "
                            + "trigger_prismatic_burst_on_hit_%%_chance 100: equal = %b); the burst (T:grantedeffects r12767 "
                            + "PrismaticBurst) cooldown %d ms, stored uses %d (T:grantedeffectsperlevel r76188 Cooldown 800, "
                            + "StoredUses 1: equal = %b); damage cold %d-%d, fire %d-%d, lightning %d-%d "
                            + "(T:grantedeffectstatsetsperlevel r75482 BaseResolvedValues 3 5 3 5 1 7: equal = %b); radius "
                            + "%.0f px (unverified, the spec's figure); tag line \"%s\"; its tooltip lines %s",
                    support.getCostMultiplier(), support.getCostMultiplier() == 130, support.getValue(1),
                    support.getValue(1) == 100, burst.cooldownMillis(), burst.storedUses(),
                    burst.cooldownMillis() == 800 && burst.storedUses() == 1, burst.minCold(), burst.maxCold(),
                    burst.minFire(), burst.maxFire(), burst.minLightning(), burst.maxLightning(),
                    burst.minCold() == 3 && burst.maxCold() == 5 && burst.minFire() == 3 && burst.maxFire() == 5
                            && burst.minLightning() == 1 && burst.maxLightning() == 7, PrismaticBurst.radius(burst),
                    support.tagLine(), ItemTooltip.textOf(burstGem, player)));
        }

        private void save() {
            CharacterSave.Written written = game.saveCharacter("g13 check");
            java.nio.file.Path file = game.getCharacters().fileOf(SCION_NAME);
            CharacterList list = new CharacterList(folder);
            CharacterList.Entry entry = list.find(SCION_NAME);
            String text = read(file);
            try {
                CharacterSave.Loaded loaded = CharacterSave.read(text);
                String lower = text.toLowerCase(java.util.Locale.ROOT);
                note("AC11 the Scion saved = " + (written != null) + " (" + file.getFileName() + ", \"class\": \""
                        + player().getCharacterClass().getDisplayName() + "\"); the list read again shows \""
                        + (entry == null ? "nothing" : entry.describe()) + "\" (= \"Level 1 Scion\": "
                        + (entry != null && entry.describe().equals("Level 1 Scion")) + "); the file loaded: class "
                        + loaded.player().getCharacterClass().getDisplayName() + ", sheets "
                        + java.util.Arrays.toString(loaded.player().getCharacterClass().getSheets()) + " and "
                        + loaded.player().getCharacterClass().getThrowSheet() + "; thrown weapons and the burst's "
                        + "cooldown are the zone's (ZoneScene's list and clock), not the player's: the save holds none "
                        + "(the file says \"thrown\" = " + lower.contains("thrown") + ", \"burst\" = " + lower.contains(
                        "\"burst") + ", \"cooldown\" = " + lower.contains("cooldown") + "), and a zone loaded again starts "
                        + "with no thrown weapon and its burst ready, so none survives the load");
            } catch (CharacterSave.BadFile e) {
                note("AC11 the saved file could not be read back: " + e.getMessage() + "  <-- WRONG");
            }
        }
    }

    // AC10: the Scion's passive tree, opened with P on her start, then zoomed out on the whole tree; every class's
    // start.
    static class ScionTree extends ScionScript {
        @Override
        protected String name() {
            return "g13_scion_tree";
        }

        @Override
        protected void script() {
            createCharacter(SCION_NAME, CharacterClass.SCION);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(1, 1);
                java.util.Set<Integer> ids = new java.util.HashSet<>();
                for (String[] row : WitchTree.TABLE) {
                    CharacterClass each = CharacterClass.valueOf(row[0]);
                    PassiveTree.Node node = PassiveTree.get().getStart(each);
                    ids.add(node.getId());
                    note(f("AC10 %s: start node %d \"%s\" at (%.1f, %.1f); T:passiveskills %s PassiveSkillGraphId %s: id "
                                    + "matches = %b", each, node.getId(), node.getName(), node.getX(), node.getY(), row[3],
                            row[1], String.valueOf(node.getId()).equals(row[1])));
                }
                note("AC10 seven classes, " + ids.size() + " start nodes: distinct = " + (ids.size() == 7));
                PassiveTree.Node start = PassiveTree.get().getStart(CharacterClass.SCION);
                PassiveTree all = PassiveTree.get();
                note(f("AC10 the Scion's start %d at (%.1f, %.1f): node 58833 at (3.4, 6.8) of resources/tree/"
                                + "passive_tree.txt line 1645 = %b; the whole tree spans x %.0f..%.0f, y %.0f..%.0f (its "
                                + "middle %.1f, %.1f)", start.getId(), start.getX(), start.getY(),
                        start.getId() == 58833 && Math.abs(start.getX() - 3.4) < 0.05 && Math.abs(start.getY() - 6.8) < 0.05,
                        all.getMinX(), all.getMaxX(), all.getMinY(), all.getMaxY(), (all.getMinX() + all.getMaxX()) / 2,
                        (all.getMinY() + all.getMaxY()) / 2));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
            then(10, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree.Node start = player().getPassives().getStart();
                java.awt.Point at = tree.screenPoint(start);
                int centreX = Engine.Config.GAME_WIDTH / 2;
                int centreY = Engine.Config.GAME_HEIGHT / 2;
                FrameCapture.request("g13_scion_tree");
                note(f("AC10 shot g13_scion_tree: the tree opened with P: open = %b, zoom %.2f; the Scion's start %d "
                                + "(%s, tree position %.1f, %.1f) drawn at screen (%d, %d), the screen centre (%d, %d): "
                                + "within 2 px = %b; medallion piece StartNode_strdexint (resources/poe/ui/tree, "
                                + "PassiveTreeScreen: SCION -> strdexint); bubbles drawn %s on node %s (20, 20, 20 = %b)",
                        tree.isOpen(), tree.getZoom(), start.getId(), start.getName(), start.getX(), start.getY(), at.x,
                        at.y, centreX, centreY, Math.abs(at.x - centreX) <= 2 && Math.abs(at.y - centreY) <= 2,
                        java.util.Arrays.toString(tree.getLastBubbles()), tree.getLastBubbleNode() == null ? "none"
                                : tree.getLastBubbleNode().getId(), java.util.Arrays.equals(tree.getLastBubbles(),
                                new int[]{20, 20, 20})));
            });
            then(1, () -> {
                PassiveTree all = PassiveTree.get();
                zone().getTreeScreen().showAt(0, (all.getMinX() + all.getMaxX()) / 2, (all.getMinY() + all.getMaxY()) / 2);
            });
            then(5, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree.Node start = player().getPassives().getStart();
                java.awt.Point at = tree.screenPoint(start);
                FrameCapture.request("g13_scion_tree_zoomed_out");
                java.util.List<String> around = new java.util.ArrayList<>();
                for (String[] row : WitchTree.TABLE) {
                    CharacterClass each = CharacterClass.valueOf(row[0]);
                    if (each == CharacterClass.SCION) {
                        continue;
                    }
                    PassiveTree.Node other = PassiveTree.get().getStart(each);
                    around.add(f("%s %.0f px", each.getDisplayName(), Math.hypot(other.getX() - start.getX(),
                            other.getY() - start.getY())));
                }
                note(f("AC10 shot g13_scion_tree_zoomed_out: zoomed out (%.2f) on the middle of the tree; the Scion's "
                                + "start at screen (%d, %d) (screen centre %d, %d), tree position (%.1f, %.1f): at the centre "
                                + "of the tree, the six other starts around her at %s (tree units)", tree.getZoom(), at.x, at.y,
                        Engine.Config.GAME_WIDTH / 2, Engine.Config.GAME_HEIGHT / 2, start.getX(), start.getY(), around));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
        }
    }

    // AC7-AC9: Spectral Throw and Prismatic Burst in use. A new Scion on the Strand: the gem first in a green socket of
    // gloves she wears with no weapon, then with a Crude Bow (both refused), then the beach's Rusted Sword: played
    // throws (flight and return, a re-hit out and back, a pierce, the turning point, a miss), then with the support
    // linked (cost, the burst shot, the cooldown played), and the 1 000 hits and the bursts simulated through the
    // zone's hit path with a seeded random.
    static class G13SpectralThrow extends ScionScript {
        private static final int SIMULATED = 1000;
        private static final int BURSTS = 600;
        private static final int PER_ELEMENT = 300;
        // The throw's shot: this many updates into the thrown weapon's flight.
        private static final int SHOT_AT_AGE = 7;
        private Item gloves;
        private Item bow;
        private Monster target;
        private double angle;
        private final double[] mana = new double[2];
        private int ticks;
        private boolean tracking;
        private String shotName;
        private int attackStart;
        private int attackEnd;
        private double lastMana;
        private double manaSpent;
        private int throwsBefore;
        private int throwsAtEnd;
        private SpectralThrow followed;
        private double throwFromX;
        private double throwFromY;
        private int followedStartTick;
        private int returnedTick;
        private int burstShotTick = -1;
        private int burstsSeen;
        private double lifeBefore;
        private int numbersBefore;
        private double burstMillis;
        private int triggeredMark;
        private int cooldownMark;
        private Monster victim;
        private long experienceBefore;

        @Override
        protected String name() {
            return "g13_spectral_throw";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            ticks++;
            if (game.getCurrentZone() == null) {
                return;
            }
            ZoneScene zone = zone();
            Player player = player();
            if (zone.getCombat().getLog().getBurstsTriggered() != burstsSeen) {
                burstsSeen = zone.getCombat().getLog().getBurstsTriggered();
                if (burstShotTick == -1) {
                    burstShotTick = ticks + 3;
                }
            }
            if (ticks == burstShotTick) {
                PlayerCombat.Burst burst = zone.getCombat().getLog().getLastBurst();
                FrameCapture.request("g13_burst");
                note(f("AC9 shot g13_burst: 3 updates after a burst, burst effects playing %d; the burst centred on the "
                                + "Drowned hit (at %.0f, %.0f), element %s (colour %s), radius %.0f px; monsters it hit %d, "
                                + "the damage rolled %s", zone.getCombat().getThrown().countBurstPlays(), burst.centre().getFeetX(),
                        burst.centre().getFeetY(), burst.element().getWord(), burst.element().getColour(), burst.radius(),
                        burst.hit().size(), burst.rolled()));
                burstShotTick = -2;
            }
            if (followed == null && tracking && zone.getCombat().getLog().getThrowsMade() > throwsBefore) {
                java.util.List<SpectralThrow> flying = zone.getCombat().getThrown().getThrownWeapons();
                followed = flying.get(flying.size() - 1);
                throwFromX = player.getFeetX();
                throwFromY = player.getFeetY();
                followedStartTick = ticks;
            }
            if (followed != null && shotName != null && followed.getAge() == SHOT_AT_AGE) {
                FrameCapture.request(shotName);
                note(f("AC7 shot %s: the thrown Rusted Sword %d updates into its flight at (%.0f, %.0f), %.0f px from the "
                                + "throw point, %.0f px above the ground; the Scion %s, throw sheet frame %d of %d (the throw "
                                + "pose; throw sheet used = %b); the Drowned %.0f px from her", shotName, followed.getAge(),
                        followed.getX(), followed.getY(), Math.hypot(followed.getX() - throwFromX,
                                followed.getY() - throwFromY), followed.getLift(), player.getState(),
                        player.getSprite(Creature.State.ATTACK).getCurrentFrame(),
                        player.getSprite(Creature.State.ATTACK).getFrameCount(), player.isThrowShot(),
                        distance(target, player)));
                shotName = null;
            }
            if (followed != null && returnedTick < 0 && followed.isOver()) {
                returnedTick = ticks;
            }
            if (!tracking) {
                return;
            }
            if (attackStart < 0 && player.getState() == Creature.State.ATTACK) {
                attackStart = ticks;
                manaSpent = lastMana - player.getMana()
                        + player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
            }
            lastMana = player.getMana();
            if (attackStart >= 0 && attackEnd < 0 && player.getState() != Creature.State.ATTACK) {
                attackEnd = ticks;
                throwsAtEnd = zone.getCombat().getLog().getThrowsMade();
            }
        }

        @Override
        protected void script() {
            createCharacter(SCION_NAME, CharacterClass.SCION);
            thenWhen(() -> inArea(STRAND, 60), 10, this::setUp);
            refused("no weapon", true);
            then(1, () -> {
                bow = new Item(ItemBase.CRUDE_BOW);
                player().getEquipment().equipUnchecked(EquipmentSlot.MAIN_HAND, bow);
                player().refreshSkills();
                game.getGamePad().watchSkillKeys(player().getSkillBar().getKeys());
            });
            refused("a Crude Bow", false);
            then(1, () -> {
                player().getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                gloves.getSockets().get(0).setGem(null);
                player().getEquipment().unequip(EquipmentSlot.GLOVES);
                armSword(false);
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                angle = clearAngle(560, 0);
                target = drownedAt(angle, 200, 4001);
                Player player = player();
                note(f("AC7 the Rusted Sword equipped (weapon class %s, %s), Spectral Throw alone in its first socket: "
                                + "skill on key %s; a standing Drowned (life 100 000) %.0f px away along %.0f degrees (the "
                                + "line clear of anything that stops a projectile for 560 px); the cursor 600 px along the "
                                + "same line; every hit roll forced to land for the played tests (the miss test excepted)",
                        player.getWeaponClass(), kitAttack(player),
                        player.getSkillBar().getKeyName(slotOf(GemType.SPECTRAL_THROW)), distance(target, player),
                        Math.toDegrees(angle)));
            });
            use("g13_throw_shot", "without the support", 5);
            flightChecks();
            pierce();
            turningPoint();
            miss();
            then(1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                armSword(true);
                target = drownedAt(angle, 200, 4101);
                zone().getCombat().getThrown().readyPrismaticBurst();
                burstShotTick = -1;
                burstsSeen = zone().getCombat().getLog().getBurstsTriggered();
            });
            use(null, "with Prismatic Burst", 6.5);
            thenWhen(() -> returnedTick >= 0 && burstShotTick == -2, 2, () -> note(f("AC9 bursts triggered by that use "
                            + "%d (a throw hits the Drowned out and back; the second hit came %.0f ms after the first, inside "
                            + "the 800 ms cooldown: held back %d); mana spent by the use %.3f = the throw's shown cost (the "
                            + "burst costs none) = %b", zone().getCombat().getLog().getBurstsTriggered() - triggeredMark,
                    hitGapMillis(target), zone().getCombat().getLog().getBurstsOnCooldown() - cooldownMark, manaSpent,
                    Math.abs(manaSpent - 7) < 0.01)));
            then(1, this::simulatedHits);
            then(1, this::simulatedBursts);
            cooldown();
            killedByBurst();
            then(SECOND, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
        }

        private void setUp() {
            ZoneScene zone = zone();
            Player player = player();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            takeSword();
            player.getInventory().add(sword);
            gloves = new Item(ItemBase.RAWHIDE_GLOVES);
            gloves.setSockets(java.util.List.of(SocketColour.GREEN), new boolean[0]);
            gloves.getSockets().get(0).setGem(throwGem);
            player.getEquipment().equipUnchecked(EquipmentSlot.GLOVES, gloves);
            player.refreshSkills();
            game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
            target = standing(200, 4000, 1);
            target.setMaximumLife(100000);
            target.refillLife();
            game.getMouse().placeAt(AWAY.x, AWAY.y);
            note(f("setup: the beach's %s (%s, sockets %s) picked up into the bag (weapon slot empty = %b, weapon class "
                            + "%s); Spectral Throw (level %d) in the one green socket of Rawhide Gloves she wears (put on "
                            + "by code without their requirement) (skill on key %s: %b); a standing Drowned %.0f px away",
                    sword.getName(), sword.getBase(), sockets(sword),
                    player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null, player.getWeaponClass(),
                    throwGem.getGemLevel(), player.getSkillBar().getKeyName(slotOf(GemType.SPECTRAL_THROW)),
                    skillOf(GemType.SPECTRAL_THROW) != null, distance(target, player)));
        }

        // AC7: the key with no weapon (the shot), then with a bow: refused, nothing spent, nothing thrown.
        private void refused(String label, boolean shot) {
            then(3, () -> {
                Player player = player();
                aimAt(target);
                player.setManaForTesting(player.getMaximumMana());
                mana[0] = player.getMana();
                throwsBefore = zone().getCombat().getLog().getThrowsMade();
                lifeBefore = target.getLife();
                pressKey(game, throwKey(), true);
            });
            then(2, () -> pressKey(game, throwKey(), false));
            then(1, () -> {
                if (shot) {
                    FrameCapture.request("g13_throw_unarmed");
                }
            });
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                String line = zone.getClosedLine();
                note(f("AC7 %s%s (weapon class %s), Spectral Throw's key pressed with a Drowned %.0f px away: middle line "
                                + "\"%s\" (\"%s\" = %b; built by GemType.requiresLine from T:activeskills r367 "
                                + "WeaponRestriction_ItemClassesKeys); mana before %.2f, after %.2f (equal = %b); weapons "
                                + "thrown %d (none = %b), in the air %d; the Drowned's life %.1f -> %.1f; attacking = %b",
                        shot ? "shot g13_throw_unarmed: " : "", label, player.getWeaponClass(), distance(target, player),
                        line, GemType.REQUIRES_SPECTRAL_THROW_WEAPON, GemType.REQUIRES_SPECTRAL_THROW_WEAPON.equals(line),
                        mana[0], player.getMana(), mana[0] == player.getMana(), zone.getCombat().getLog().getThrowsMade() - throwsBefore,
                        zone.getCombat().getLog().getThrowsMade() == throwsBefore, zone.getCombat().getThrown().getThrownWeapons().size(), lifeBefore, target.getLife(),
                        player.getState() == Creature.State.ATTACK));
                if (shot) {
                    note("AC7 Spectral Throw allows One Hand Sword = " + GemType.SPECTRAL_THROW.allowsWeaponClass(
                            "One Hand Sword") + ", Dagger = " + GemType.SPECTRAL_THROW.allowsWeaponClass("Dagger")
                            + ", Sceptre = " + GemType.SPECTRAL_THROW.allowsWeaponClass("Sceptre") + ", Staff = "
                            + GemType.SPECTRAL_THROW.allowsWeaponClass("Staff") + ", Bow = "
                            + GemType.SPECTRAL_THROW.allowsWeaponClass("Bow") + ", Wand = "
                            + GemType.SPECTRAL_THROW.allowsWeaponClass("Wand") + ", Unarmed = "
                            + GemType.SPECTRAL_THROW.allowsWeaponClass(Player.UNARMED_CLASS)
                            + "; the other skills' rule unchanged: Holy Strike unarmed -> "
                            + GemType.HOLY_STRIKE.unmetWeaponLine(player));
                }
            });
        }

        // AC7: one use of the key followed: pressed with mana full, let go once the throw starts; the attack time, the
        // mana spent, the weapons thrown; then the flight followed until the weapon is back.
        private void use(String shot, String label, double cost) {
            thenWhen(() -> zone().getCombat().getThrown().getThrownWeapons().isEmpty() && player().getState() != Creature.State.ATTACK
                    && zone().getClosedLine() == null, 3, () -> aimAlong(angle, 600));
            then(1, () -> {
                Player player = player();
                ZoneScene zone = zone();
                aimAlong(angle, 600);
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().getThrown().resetThrowAndBurstLogs();
                player.setManaForTesting(player.getMaximumMana());
                mana[0] = player.getMana();
                lastMana = mana[0];
                attackStart = -1;
                attackEnd = -1;
                returnedTick = -1;
                followed = null;
                shotName = shot;
                throwsBefore = zone.getCombat().getLog().getThrowsMade();
                triggeredMark = zone.getCombat().getLog().getBurstsTriggered();
                cooldownMark = zone.getCombat().getLog().getBurstsOnCooldown();
                tracking = true;
                pressKey(game, throwKey(), true);
            });
            thenWhen(() -> attackStart >= 0, 1, () -> pressKey(game, throwKey(), false));
            thenWhen(() -> attackEnd >= 0, 1, () -> {
                tracking = false;
                Player player = player();
                SkillStats stats = zone().getCombat().getLastUseStats();
                mana[1] = player.getMana();
                double measured = (attackEnd - attackStart) * 1000.0 / SECOND;
                double attackTime = 1000 / stats.usesPerSecond;
                note(f("AC7 one use %s: mana %.2f before the press, %.2f after the throw (regeneration during it); spent "
                                + "in the update the throw started %.3f; the use's cost %.2f = %.1f: %b; shown \"%s\", the "
                                + "amount Player.useSkill pays (shownManaCost, the project's rule): spent = shown %b",
                        label, mana[0], mana[1], manaSpent, stats.manaCost, cost, Math.abs(stats.manaCost - cost) < 1e-9,
                        stats.costText(), Math.abs(manaSpent - stats.shownManaCost()) < 0.01));
                note(f("AC7 attack time %s: 1000 / uses per second = %.1f ms; the throw played %d updates = %.1f ms; the "
                                + "sword's 645 ms / (1 + 20%%) = 537.5 ms (T:weapontypes r119 Speed 645, "
                                + "T:grantedeffectsperlevel r27124 AttackSpeedMultiplier 20): within 40 ms of 537.5 = %b; "
                                + "weapons thrown by the use %d (exactly one = %b), the throw sheet played = %b",
                        label, attackTime, attackEnd - attackStart, measured,
                        Math.abs(attackTime - 537.5) <= 40 && Math.abs(measured - 537.5) <= 40,
                        throwsAtEnd - throwsBefore, throwsAtEnd - throwsBefore == 1, player.isThrowShot()));
            });
            thenWhen(() -> returnedTick >= 0, 1, () -> {
                SpectralThrow thrown = followed;
                double out = Math.hypot(thrown.getTurnX() - throwFromX, thrown.getTurnY() - throwFromY);
                int flight = returnedTick - followedStartTick;
                note(f("AC7 the weapon thrown %s (id %d): out %.1f px from the throw point to its turning point (500 +- 30 "
                                + "= %b; stopped by terrain = %b), turned at flight update %d, back at the player and "
                                + "removed after %d updates = %.2f s (within 3 s = %b; 500 px out and back at %.0f px per "
                                + "update is about 56); in the air now %d", label, thrown.getId(), out,
                        Math.abs(out - 500) <= 30, thrown.wasStoppedByTerrain(), thrown.getTurnAge(), flight,
                        flight / (double) SECOND, flight <= 3 * SECOND, SpectralThrow.SPEED, zone().getCombat().getThrown().getThrownWeapons().size()));
                zone().getCombat().forceAttackRolls(null);
            });
        }

        // The milliseconds between the first two rolls on a monster in the log (-1: fewer than two).
        private double hitGapMillis(Monster monster) {
            java.util.List<Integer> updates = new java.util.ArrayList<>();
            for (PlayerCombat.ThrowHit hit : zone().getCombat().getLog().getThrowHits()) {
                if (hit.monster() == monster) {
                    updates.add(hit.update());
                }
            }
            return updates.size() < 2 ? -1 : (updates.get(1) - updates.get(0)) * 1000.0 / SECOND;
        }

        private java.util.List<String> rollsOn(Monster monster) {
            java.util.List<String> rolls = new java.util.ArrayList<>();
            for (PlayerCombat.ThrowHit hit : zone().getCombat().getLog().getThrowHits()) {
                if (hit.monster() == monster) {
                    rolls.add(f("throw %d, zone update %d, flight update %d, %s, %s", hit.throwId(), hit.update(),
                            hit.age(), hit.returning() ? "on the way back" : "on the way out",
                            hit.hit() == null ? "missed" : f("hit %.3f physical", hit.hit().physical())));
                }
            }
            return rolls;
        }

        // AC8: the Drowned 200 px out hit on the way out and again on the way back.
        private void flightChecks() {
            then(1, () -> {
                java.util.List<String> rolls = rollsOn(target);
                int out = 0;
                int back = 0;
                for (PlayerCombat.ThrowHit hit : zone().getCombat().getLog().getThrowHits()) {
                    if (hit.monster() == target && hit.hit() != null) {
                        out += hit.returning() ? 0 : 1;
                        back += hit.returning() ? 1 : 0;
                    }
                }
                double gap = hitGapMillis(target);
                note(f("AC8 the Drowned 200 px out: rolls %s; hit on the way out %d and on the way back %d (two hits in one "
                                + "use = %b); the gap %.1f ms (more than %d ms = %b; "
                                + "spectral_throw_forget_hit_list_time_override, T:grantedeffectstatsets r2889)", rolls, out,
                        back, out == 1 && back == 1, gap, GemType.SPECTRAL_THROW_FORGET_HIT_MILLIS,
                        gap > GemType.SPECTRAL_THROW_FORGET_HIT_MILLIS));
            });
        }

        // AC8: two Drowned in line, both hit on the way out.
        private void pierce() {
            Monster[] pair = new Monster[2];
            then(1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                pair[0] = drownedAt(angle, 150, 4201);
                pair[1] = drownedAt(angle, 260, 4202);
                target = pair[0];
            });
            use(null, "at two Drowned in line (150 and 260 px)", 5);
            then(1, () -> {
                boolean first = false;
                boolean second = false;
                for (PlayerCombat.ThrowHit hit : zone().getCombat().getLog().getThrowHits()) {
                    first |= hit.monster() == pair[0] && !hit.returning() && hit.hit() != null;
                    second |= hit.monster() == pair[1] && !hit.returning() && hit.hit() != null;
                }
                note("AC8 pierce: the near Drowned's rolls " + rollsOn(pair[0]) + "; the far Drowned's rolls "
                        + rollsOn(pair[1]) + "; both hit on the way out = " + (first && second));
            });
        }

        // AC8: a Drowned beside the turning point: never hit twice inside 225 ms.
        private void turningPoint() {
            then(1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                target = drownedAt(angle, 500, 4301);
            });
            use(null, "at a Drowned beside the turning point (500 px)", 5);
            then(1, () -> {
                java.util.List<Integer> updates = new java.util.ArrayList<>();
                for (PlayerCombat.ThrowHit hit : zone().getCombat().getLog().getThrowHits()) {
                    if (hit.monster() == target) {
                        updates.add(hit.update());
                    }
                }
                double smallest = Double.MAX_VALUE;
                for (int i = 1; i < updates.size(); i++) {
                    smallest = Math.min(smallest, (updates.get(i) - updates.get(i - 1)) * 1000.0 / SECOND);
                }
                note(f("AC8 the Drowned beside the turning point: rolls %s; %d rolls, the smallest gap between two %s "
                                + "(never two inside %d ms = %b)", rollsOn(target), updates.size(),
                        updates.size() < 2 ? "none (one roll only)" : f("%.1f ms", smallest),
                        GemType.SPECTRAL_THROW_FORGET_HIT_MILLIS, updates.size() < 2
                                || smallest >= GemType.SPECTRAL_THROW_FORGET_HIT_MILLIS));
            });
        }

        // AC8: every hit roll forced to miss: no damage, no number, the weapon flies on and comes back.
        private void miss() {
            then(1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                target = drownedAt(angle, 200, 4401);
            });
            thenWhen(() -> zone().getCombat().getThrown().getThrownWeapons().isEmpty() && player().getState() != Creature.State.ATTACK, 3,
                    () -> aimAlong(angle, 600));
            then(1, () -> {
                ZoneScene zone = zone();
                aimAlong(angle, 600);
                zone.getCombat().getThrown().resetThrowAndBurstLogs();
                lifeBefore = target.getLife();
                numbersBefore = zone.getCombat().countDamageNumbers();
                player().setManaForTesting(player().getMaximumMana());
                pressKey(game, throwKey(), true);
                zone.getCombat().forceAttackRolls(false);
            });
            then(6, () -> pressKey(game, throwKey(), false));
            thenWhen(() -> !zone().getCombat().getLog().getThrowHits().isEmpty(), 1, () -> {
                ZoneScene zone = zone();
                java.util.List<SpectralThrow> flying = zone.getCombat().getThrown().getThrownWeapons();
                note(f("AC8 a miss (every hit roll forced to miss): rolls %s; the Drowned's life %.1f -> %.1f (no "
                                + "damage = %b); floating numbers %d -> %d (no number = %b); the weapon still flying "
                                + "after it = %b (it continued)", rollsOn(target), lifeBefore, target.getLife(),
                        target.getLife() == lifeBefore, numbersBefore, zone.getCombat().countDamageNumbers(),
                        zone.getCombat().countDamageNumbers() <= numbersBefore, !flying.isEmpty()));
            });
            thenWhen(() -> zone().getCombat().getThrown().getThrownWeapons().isEmpty(), 1, () -> {
                zone().getCombat().forceAttackRolls(null);
                java.util.List<int[]> back = zone().getCombat().getLog().getThrowsReturned();
                note("AC8 after the miss the weapon came back: returned " + back.size() + " (flight "
                        + (back.isEmpty() ? "-" : back.get(back.size() - 1)[1] + " updates") + ")");
            });
        }

        // AC8: 1 000 hits through the thrown weapon's hit path (attack roll forced to land, damage roll seeded) on a
        // level 1 Drowned that cannot die, without the support.
        private void simulatedHits() {
            ZoneScene zone = zone();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            Monster dummy = drownedAt(angle, 200, 4501);
            dummy.setMaximumLife(100000000);
            dummy.refillLife();
            SkillStats plain = plainThrow();
            zone.getCombat().seedDamageRandom(100);
            zone.getCombat().forceAttackRolls(true);
            int burstsBefore = zone.getCombat().getLog().getBurstsTriggered();
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            boolean armour = true;
            java.util.List<String> examples = new java.util.ArrayList<>();
            for (int i = 0; i < SIMULATED; i++) {
                double before = dummy.getLife();
                Damage hit = zone.getCombat().getThrown().throwHitOnce(dummy, plain);
                lowest = Math.min(lowest, hit.physical());
                highest = Math.max(highest, hit.physical());
                double after = dummy.physicalAfterDefences(hit);
                armour &= Math.abs((before - dummy.getLife()) - after) < 1e-6;
                if (examples.size() < 3) {
                    examples.add(f("rolled %.3f physical; after armour %.0f: %.3f; life lost %.3f", hit.physical(),
                            dummy.getArmour(), after, before - dummy.getLife()));
                }
            }
            zone.getCombat().forceAttackRolls(null);
            double factor = GemType.SPECTRAL_THROW.getEffectiveness(1) / 100;
            double more = player().getStats().multiplier(Stat.PHYSICAL_DAMAGE);
            note(f("AC8 %d hits (seed 100, every roll forced to land) of Spectral Throw alone on a level %d Drowned "
                            + "(armour %.0f): each hit's roll before defences %.4f to %.4f; formula: sword %d-%d "
                            + "(T:weapontypes r119) x %.3f (BaseMultiplier 0 read as 100%%, unverified) x the physical "
                            + "damage multiplier %.4f (not a melee skill: no Strength bonus) = %.4f to %.4f; the use's numbers "
                            + "%.4f to %.4f equal it = %b; the smallest and largest roll equal it (within 0.05) = %b; bursts "
                            + "made by them %d (none without the support = %b)", SIMULATED, dummy.getLevel(),
                    dummy.getArmour(), lowest, highest, player().getAttackMinDamage(), player().getAttackMaxDamage(),
                    factor, more, 4 * factor * more, 9 * factor * more, plain.minPhysical, plain.maxPhysical,
                    Math.abs(plain.minPhysical - 4 * factor * more) < 1e-9 && Math.abs(plain.maxPhysical - 9 * factor * more)
                            < 1e-9, Math.abs(lowest - 4) < 0.05 && Math.abs(highest - 9) < 0.05,
                    zone.getCombat().getLog().getBurstsTriggered() - burstsBefore, zone.getCombat().getLog().getBurstsTriggered() == burstsBefore));
            note("AC8 armour: the life each hit took equals its physical damage after the Drowned's armour "
                    + "(Monster.physicalAfterDefences) = " + armour + "; first hits " + examples);
            zone.getInstance().removeMonstersNowIf(monster -> monster == dummy);
        }

        // AC9: bursts through the zone's path (a supported hit forced to land, the cooldown made ready before each).
        // About 2 100 bursts in a few updates, a statistic no player can make (the 800 ms cooldown): their effects
        // (PrismaticBurstArt, spec 107) are switched off while they run, else thousands of plays draw at once.
        private void simulatedBursts() {
            PrismaticBurstArt.setShown(false);
            try {
                simulatedBurstsShown();
            } finally {
                PrismaticBurstArt.setShown(true);
            }
        }

        private void simulatedBurstsShown() {
            ZoneScene zone = zone();
            Player player = player();
            Monster dummy = drownedAt(angle, 200, 4601);
            dummy.setMaximumLife(100000000);
            dummy.refillLife();
            SkillStats supported = socketedThrow();
            zone.getCombat().seedDamageRandom(200);
            zone.getCombat().forceAttackRolls(true);
            double[] resistances = dummy.getResistances();
            note(f("AC9 the support linked (\"%s\", burst level %d); the Drowned's resistances fire/cold/lightning %s "
                            + "(T:monstertypes r91 Zombie -> T:monsterresistances r2 Cold1 FireNormal 0, LightningNormal "
                            + "0), armour %.0f", skillOf(GemType.SPECTRAL_THROW).describeSupports(),
                    supported.prismaticBurstLevel, java.util.Arrays.toString(resistances), dummy.getArmour()));
            int[] counts = burstCounts(dummy, supported, BURSTS);
            note(f("AC9 %d bursts at Strength %d, Dexterity %d, Intelligence %d: fire %d (%.3f), cold %d (%.3f), lightning "
                            + "%d (%.3f); each between 0.26 and 0.40 = %b", BURSTS, player.getStats().getInt(Stat.STRENGTH),
                    player.getStats().getInt(Stat.DEXTERITY), player.getStats().getInt(Stat.INTELLIGENCE), counts[0],
                    counts[0] / (double) BURSTS, counts[1], counts[1] / (double) BURSTS, counts[2],
                    counts[2] / (double) BURSTS, share(counts[0]) && share(counts[1]) && share(counts[2])));
            String source = "g13 attribute test";
            player.getStats().add(Modifier.flat(Stat.STRENGTH, 20, source));
            player.getStats().add(Modifier.flat(Stat.DEXTERITY, -10, source));
            player.getStats().add(Modifier.flat(Stat.INTELLIGENCE, -10, source));
            int[] weighted = burstCounts(dummy, supported, BURSTS);
            note(f("AC9 %d bursts with the attributes set to %d / %d / %d (test modifiers): fire %d (%.3f, above 0.55 = %b; "
                            + "0.67 expected with weights in proportion, the rule unverified), cold %d (%.3f), lightning %d "
                            + "(%.3f)", BURSTS, player.getStats().getInt(Stat.STRENGTH),
                    player.getStats().getInt(Stat.DEXTERITY), player.getStats().getInt(Stat.INTELLIGENCE), weighted[0],
                    weighted[0] / (double) BURSTS, weighted[0] / (double) BURSTS > 0.55, weighted[1],
                    weighted[1] / (double) BURSTS, weighted[2], weighted[2] / (double) BURSTS));
            player.getStats().removeSource(source);
            GemLevels.BurstRow row = GemLevels.burst(GemType.PRISMATIC_BURST, 1);
            for (PrismaticBurst.Element element : PrismaticBurst.Element.values()) {
                zone.getCombat().getThrown().forceBurstElement(element);
                int index = element.ordinal();
                int min = element == PrismaticBurst.Element.FIRE ? row.minFire() : element == PrismaticBurst.Element.COLD
                        ? row.minCold() : row.minLightning();
                int max = element == PrismaticBurst.Element.FIRE ? row.maxFire() : element == PrismaticBurst.Element.COLD
                        ? row.maxCold() : row.maxLightning();
                double resistance = resistances[index];
                double lowest = Double.MAX_VALUE;
                double highest = 0;
                double lowestLost = Double.MAX_VALUE;
                double highestLost = 0;
                boolean others = true;
                boolean lifeMatches = true;
                boolean noPhysical = true;
                for (int i = 0; i < PER_ELEMENT; i++) {
                    zone.getCombat().getThrown().readyPrismaticBurst();
                    zone.getCombat().getThrown().throwHitOnce(dummy, supported);
                    PlayerCombat.Burst burst = zone.getCombat().getLog().getLastBurst();
                    Damage rolled = burst.rolled().get(0);
                    double amount = element == PrismaticBurst.Element.FIRE ? rolled.fire()
                            : element == PrismaticBurst.Element.COLD ? rolled.cold() : rolled.lightning();
                    double rest = rolled.fire() + rolled.cold() + rolled.lightning() - amount;
                    others &= rest == 0;
                    noPhysical &= rolled.physical() == 0;
                    lowest = Math.min(lowest, amount);
                    highest = Math.max(highest, amount);
                    double lost = burst.lifeLost().get(0);
                    lowestLost = Math.min(lowestLost, lost);
                    highestLost = Math.max(highestLost, lost);
                    lifeMatches &= Math.abs(lost - amount * (1 - resistance / 100)) < 1e-6;
                }
                note(f("AC9 %d bursts forced to %s: rolled %.3f to %.3f before resistance (the table's %d-%d: inside = "
                                + "%b); life lost %.3f to %.3f after the Drowned's %.0f%% %s resistance (inside %.2f-%.2f = "
                                + "%b; each equals the roll x (1 - resistance), armour %.0f not applied = %b); the unchosen "
                                + "elements dealt 0 = %b, no physical part = %b", PER_ELEMENT, element.getWord(), lowest,
                        highest, min, max, lowest >= min - 1e-9 && highest <= max + 1e-9, lowestLost, highestLost,
                        resistance, element.getWord(), min * (1 - resistance / 100), max * (1 - resistance / 100),
                        lowestLost >= min * (1 - resistance / 100) - 1e-9 && highestLost <= max * (1 - resistance / 100)
                                + 1e-9, dummy.getArmour(), lifeMatches, others, noPhysical));
            }
            zone.getCombat().getThrown().forceBurstElement(null);
            // A burst never misses: hit rolls forced to miss do not touch it (the burst has no roll); a hit forced to
            // land with every later roll forced to miss still bursts.
            zone.getCombat().getThrown().readyPrismaticBurst();
            int before = zone.getCombat().getLog().getBurstsTriggered();
            zone.getCombat().getThrown().throwHitOnce(dummy, supported);
            zone.getCombat().forceAttackRolls(false);
            PlayerCombat.Burst landed = zone.getCombat().getLog().getLastBurst();
            note(f("AC9 a burst with the player's attack rolls forced to miss right after its trigger: it hit %d monster(s) "
                            + "(a spell, no accuracy roll: never misses = %b)", landed.hit().size(),
                    zone.getCombat().getLog().getBurstsTriggered() - before == 1 && !landed.hit().isEmpty()));
            zone.getCombat().getThrown().readyPrismaticBurst();
            int beforeMiss = zone.getCombat().getLog().getBurstsTriggered();
            Damage missed = zone.getCombat().getThrown().throwHitOnce(dummy, supported);
            note(f("AC9 a supported hit roll forced to miss: hit = %s; bursts triggered %d (a miss triggers none = %b)",
                    missed, zone.getCombat().getLog().getBurstsTriggered() - beforeMiss, zone.getCombat().getLog().getBurstsTriggered() == beforeMiss));
            zone.getCombat().forceAttackRolls(null);
            // Two monsters in the area: one hit makes one burst, which hits both, and makes no other.
            Monster beside = drownedAt(angle, 240, 4602);
            zone.getCombat().forceAttackRolls(true);
            zone.getCombat().getThrown().readyPrismaticBurst();
            int beforePair = zone.getCombat().getLog().getBurstsTriggered();
            zone.getCombat().getThrown().throwHitOnce(dummy, supported);
            zone.getCombat().forceAttackRolls(null);
            note(f("AC9 one supported hit with a second Drowned %.0f px from the first (inside the radius): bursts "
                            + "triggered %d (count 1 per hit = %b), monsters the burst hit %d (a burst's hit is not an "
                            + "attack hit and triggers nothing)", Math.hypot(beside.getFeetX() - dummy.getFeetX(),
                            beside.getFeetY() - dummy.getFeetY()), zone.getCombat().getLog().getBurstsTriggered() - beforePair,
                    zone.getCombat().getLog().getBurstsTriggered() - beforePair == 1, zone.getCombat().getLog().getLastBurst().hit().size()));
            zone.getInstance().removeMonstersNowIf(monster -> monster == dummy || monster == beside);
        }

        private boolean share(int count) {
            double share = count / (double) BURSTS;
            return share >= 0.26 && share <= 0.40;
        }

        private int[] burstCounts(Monster dummy, SkillStats supported, int bursts) {
            int[] counts = new int[3];
            for (int i = 0; i < bursts; i++) {
                zone().getCombat().getThrown().readyPrismaticBurst();
                zone().getCombat().getThrown().throwHitOnce(dummy, supported);
                counts[zone().getCombat().getLog().getLastBurst().element().ordinal()]++;
            }
            return counts;
        }

        // AC9: the cooldown played in real updates: a burst, a hit 300 ms after it (none), a hit 900 ms after it (one);
        // the mana around a burst.
        private void cooldown() {
            Monster[] dummy = new Monster[1];
            // (A step runs, then its wait passes before the next: 18 updates = 300 ms, then 36 more = 900 ms.)
            then(18, () -> {
                ZoneScene zone = zone();
                dummy[0] = drownedAt(angle, 200, 4701);
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().getThrown().readyPrismaticBurst();
                player().setManaForTesting(player().getMaximumMana() / 2);
                mana[0] = player().getMana();
                triggeredMark = zone.getCombat().getLog().getBurstsTriggered();
                zone.getCombat().getThrown().throwHitOnce(dummy[0], socketedThrow());
                burstMillis = zone.getCombat().getThrown().getLastBurstMillis();
                mana[1] = player().getMana();
                note(f("AC9 a supported hit at zone time %.1f ms: bursts %d; mana before %.3f, after %.3f (a triggered "
                                + "spell costs no mana: equal = %b)", zone.getCombat().getZoneMillis(),
                        zone.getCombat().getLog().getBurstsTriggered() - triggeredMark, mana[0], mana[1], mana[0] == mana[1]));
            });
            then(36, () -> {
                ZoneScene zone = zone();
                int before = zone.getCombat().getLog().getBurstsTriggered();
                int held = zone.getCombat().getLog().getBurstsOnCooldown();
                zone.getCombat().getThrown().throwHitOnce(dummy[0], socketedThrow());
                note(f("AC9 a second hit at %.1f ms, %.1f ms after the burst: bursts %d (none = %b), held back by the "
                                + "cooldown %d", zone.getCombat().getZoneMillis(), zone.getCombat().getZoneMillis() - burstMillis,
                        zone.getCombat().getLog().getBurstsTriggered() - before, zone.getCombat().getLog().getBurstsTriggered() == before,
                        zone.getCombat().getLog().getBurstsOnCooldown() - held));
            });
            then(1, () -> {
                ZoneScene zone = zone();
                int before = zone.getCombat().getLog().getBurstsTriggered();
                zone.getCombat().getThrown().throwHitOnce(dummy[0], socketedThrow());
                zone.getCombat().forceAttackRolls(null);
                note(f("AC9 a third hit at %.1f ms, %.1f ms after the first burst: bursts %d (one = %b; cooldown %d ms, "
                                + "stored uses %d, T:grantedeffectsperlevel r76188)", zone.getCombat().getZoneMillis(),
                        zone.getCombat().getZoneMillis() - burstMillis, zone.getCombat().getLog().getBurstsTriggered() - before,
                        zone.getCombat().getLog().getBurstsTriggered() - before == 1,
                        GemLevels.burst(GemType.PRISMATIC_BURST, 1).cooldownMillis(),
                        GemLevels.burst(GemType.PRISMATIC_BURST, 1).storedUses()));
                zone.getInstance().removeMonstersNowIf(monster -> monster == dummy[0]);
            });
        }

        // AC9: a Drowned killed by a burst gives the player its experience once.
        private void killedByBurst() {
            Monster[] struck = new Monster[1];
            then(1, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                struck[0] = drownedAt(angle, 200, 4801);
                victim = drownedAt(angle, 240, 4802);
                victim.setMaximumLife(1);
                victim.refillLife();
                experienceBefore = player().getExperience();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().getThrown().readyPrismaticBurst();
                zone.getCombat().getThrown().throwHitOnce(struck[0], socketedThrow());
                zone.getCombat().forceAttackRolls(null);
            });
            then(SECOND, () -> {
                long gained = player().getExperience() - experienceBefore;
                long expected = Math.round(Experience.forKill(victim.getExperience(), victim.getLevel(),
                        player().getLevel()));
                note(f("AC9 a Drowned (life 1) %.0f px from the one hit, killed by the burst only (the throw's hit was on "
                                + "the other): dead = %b; experience gained %d (one kill's Experience.forKill = %d: given "
                                + "once = %b)", distance(struck[0], victim), victim.isDead(), gained, expected,
                        gained == expected));
            });
        }
    }

    // AC14: 300 updates of the Scion throwing (the key held, Prismatic Burst linked) at five standing Drowned around
    // her (life 100 000), the aim moving to the next one every EVERY updates.
    static class ScionFrameTime extends ScionScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int sheetsBefore;
        private int scionSheetsBefore;
        private int throwsBefore;
        private int burstsBefore;
        private int aimed;

        @Override
        protected String name() {
            return "g13_scion_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(SCION_NAME, CharacterClass.SCION);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                takeSword();
                armSword(true);
            });
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                for (int i = 0; i < 5; i++) {
                    Monster drowned = standing(250, 4900 + i, 1, -90 + i * 72);
                    drowned.setMaximumLife(100000);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                zone.getCombat().getThrown().resetThrowAndBurstLogs();
                sheetsBefore = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                scionSheetsBefore = scionSheetsLoaded();
                throwsBefore = zone.getCombat().getLog().getThrowsMade();
                burstsBefore = zone.getCombat().getLog().getBurstsTriggered();
                StringBuilder distances = new StringBuilder();
                for (Monster drowned : pack) {
                    distances.append(distances.length() == 0 ? "" : ", ").append(Math.round(distance(drowned, player)));
                }
                note("AC14 setup: the Rusted Sword with Spectral Throw and Prismatic Burst Support (\""
                        + skillOf(GemType.SPECTRAL_THROW).describeSupports() + "\"), five standing Drowned (life 100 000) "
                        + "at " + distances + " px; the key held, the aim on the next Drowned every " + EVERY
                        + " updates, mana filled each time. Sheets in memory before = " + sheetsBefore
                        + ", the Scion's six loaded = " + scionSheetsBefore);
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                ZoneScene zone = zone();
                pressKey(game, throwKey(), false);
                note(frameTimeSummary("AC14 " + RUN + " updates, the Scion using Spectral Throw (" + (zone.getCombat().getLog().getThrowsMade()
                        - throwsBefore) + " weapons thrown, " + zone.getCombat().getLog().getThrowHits().size() + " hit rolls, "
                        + (zone.getCombat().getLog().getBurstsTriggered() - burstsBefore) + " bursts)", frames));
                note(frameLimits("AC14", frames));
                note("AC14 peak thrown weapons in the air at once: " + zone.getCombat().getLog().getPeakThrown() + " (2 or below = "
                        + (zone.getCombat().getLog().getPeakThrown() <= 2) + ", never above 4 = " + (zone.getCombat().getLog().getPeakThrown() <= 4)
                        + "); peak burst effects at once " + zone.getCombat().getLog().getPeakBurstPlays() + " (under 10 = "
                        + (zone.getCombat().getLog().getPeakBurstPlays() < 10) + ")");
                int sheetsAfter = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                note("AC14 sheets in memory: before " + sheetsBefore + ", after " + sheetsAfter + " (equal = "
                        + (sheetsBefore == sheetsAfter) + "); the Scion's six loaded before " + scionSheetsBefore
                        + ", after " + scionSheetsLoaded() + " (equal = " + (scionSheetsBefore == scionSheetsLoaded())
                        + ")");
            });
        }

        private void step(int update) {
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
            }
            if (update % EVERY == 0) {
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(aimed++ % pack.size()));
                if (update == 0) {
                    pressKey(game, throwKey(), true);
                }
            }
            if (update == 150) {
                FrameCapture.request("g13_scion_frame_time");
            }
        }
    }
}
