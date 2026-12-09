package scenarios;

import Exile.combat.ActiveSkill;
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
import Exile.combat.FlaskCharges;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.actors.HungryCorpse;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.actors.PassiveTree;
import Exile.ui.PassiveTreeScreen;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.combat.Skill;
import Exile.combat.SkillStats;
import Exile.combat.SkillTag;
import Exile.items.SocketColour;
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

// The capture scenarios of spec 102-shadow-playable:
// Make the Shadow playable with his own sprites, Glass Shank, Viper Strike and Chance to Poison Support.
public final class Spec102ShadowPlayable {
    private Spec102ShadowPlayable() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("g11_shadow_creation", ShadowCreation::new);
        registry.register("g11_shadow_strand", ShadowStrand::new);
        registry.register("g11_shadow_tree", ShadowTree::new);
        registry.register("g11_viper_strike", G11ViperStrike::new);
        registry.register("g11_shadow_frame_time", ShadowFrameTime::new);
    }

    // AC1, AC2: the creation screen with the Shadow picked and the name Garrett; a click on each greyed class
    // leaves him picked.
    static class ShadowCreation extends ShadowScript {
        @Override
        protected String name() {
            return "g11_shadow_creation";
        }

        @Override
        protected void script() {
            then(5, () -> note("scene = " + scene() + ", characters " + list() + " (empty temporary folder)"));
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> creation() != null, 2, () -> note("Create pressed: scene = " + scene() + ", picked at the start = "
                    + creation().getPicked().getDisplayName()));
            type(SHADOW_NAME);
            clickButton(() -> classButton(CharacterClass.SHADOW));
            then(1, () -> note("AC1 clicked the Shadow: picked = " + creation().getPicked().getDisplayName()));
            for (CharacterClass each : CharacterCreationScreen.ORDER) {
                if (CharacterCreationScreen.isSelectable(each)) {
                    continue;
                }
                clickButton(() -> classButton(each));
                then(1, () -> note("AC1 click on " + each.getDisplayName() + " (greyed = " + !classButton(each).isEnabled()
                        + "): picked after the click = " + creation().getPicked().getDisplayName() + " (Shadow kept = "
                        + (creation().getPicked() == CharacterClass.SHADOW) + ")"));
            }
            clickButton(() -> classButton(CharacterClass.SHADOW));
            then(10, () -> {
                FrameCapture.request("g11_shadow_creation");
                CharacterCreationScreen screen = creation();
                ClassTexts.Text text = ClassTexts.of(screen.getPicked());
                java.util.List<String> entries = new java.util.ArrayList<>();
                for (CharacterClass each : CharacterCreationScreen.ORDER) {
                    entries.add(each.getDisplayName() + (classButton(each).isEnabled() ? " (selectable)" : " (greyed)"));
                }
                note("AC1 shot g11_shadow_creation: picked " + screen.getPicked().getDisplayName() + " (framed in gold), "
                        + "name field \"" + screen.getNameField().getText() + "\", Create enabled = "
                        + screen.getCreateButton().isEnabled() + "; entries " + entries);
                java.util.List<String> lines = screen.getDescription().getLines();
                note("AC1 traits \"" + text.traits() + "\" (T:characters r5 TraitDescription \"Traits: Dexterity, "
                        + "Intelligence\": " + text.traits().equals("Traits: Dexterity, Intelligence") + "), attributes \""
                        + text.attributes() + "\" (\"Strength 14, Dexterity 23, Intelligence 23\": "
                        + text.attributes().equals("Strength 14, Dexterity 23, Intelligence 23") + "); description lines "
                        + lines + " (T:characters r5 Description, table row " + text.tableRow() + "; starts \"You were born "
                        + "with quickness of body and sharpness of mind.\" = " + (!lines.isEmpty() && lines.get(0).startsWith(
                        "You were born with quickness of body and sharpness of mind.")) + ")");
                java.awt.Rectangle sprite = screen.spriteBox();
                note("AC1 sprite beside the panel: " + CharacterClass.SHADOW.getIdleSheet() + " (the Shadow's own idle "
                        + "sheet, rendered from art/models/characters/" + CharacterClass.SHADOW.getModelFolder()
                        + "/trickster.sm), box " + box(sprite) + ", left of the info panel (x "
                        + screen.getInfoPanel().getLeft() + ") = " + (sprite.x + sprite.width <= screen.getInfoPanel().getLeft()));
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
                    note("AC2 " + each.getDisplayName() + ": selectable = " + CharacterCreationScreen.isSelectable(each)
                            + ", sheet files found " + found.size() + "/10 " + found + ", selectable == (all sheets exist) = "
                            + (CharacterCreationScreen.isSelectable(each) == all));
                }
            });
        }
    }

    // AC3-AC6, AC11, AC12: a new Shadow on the Strand through the real start: his start, his bag, his sheets, the
    // corpse's gem, the chest's gem, Viper Strike's tooltip, the dagger with both gems socketed; his texts, his save,
    // and a new Marauder's, Witch's, Ranger's and Duelist's start values.
    static class ShadowStrand extends ShadowScript {
        // The bag cells the two gems are put in for their tooltips (open cells right of the scrolls).
        private static final int GEM_COLUMN = 8;
        private static final int GEM_ROW = 2;
        private GroundItem ground;
        private Container chest;

        @Override
        protected String name() {
            return "g11_shadow_strand";
        }

        @Override
        protected void script() {
            createCharacter(SHADOW_NAME, CharacterClass.SHADOW);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            then(4, this::noteStart);
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(6, () -> {
                FrameCapture.request("g11_shadow_strand_inventory");
                Player player = player();
                note("AC3 shot g11_shadow_strand_inventory: inventory open = " + zone().isInventoryOpen() + "; equipment "
                        + kitEquipment(player) + "; bag " + kitBag(player) + "; gems anywhere = " + gemsAnywhere(player));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(1, this::sheets);
            // The dagger picked up by a click on its label (the real click path).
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
                dagger = ground.item();
                note("AC3 the dagger was picked up by its label: in the bag = true, " + kitSockets(dagger));
                player.getInventory().remove(dagger);
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, dagger);
                player.refreshSkills();
                boolean equal = player.getAttackMinDamage() == 6 && player.getAttackMaxDamage() == 10
                        && player.getAttackTimeMillis() == 667 && dagger.getBase().getCriticalChance() == 8
                        && player.getReachUnits() == 10;
                note(f("AC3 with the Glass Shank (%s, weapon class %s) the Shadow shows %s, critical %.2f%%, range %d "
                                + "units (T:weapontypes r30 Dagger1: DamageMin 6, DamageMax 10, Speed 667 ms, Critical 800, "
                                + "RangeMax 10: equal = %b)", dagger.getBase(), player.getWeaponClass(), kitAttack(player),
                        dagger.getBase().getCriticalChance(), player.getReachUnits(), equal));
            });
            // The Dying Exile: the player beside him; the corpse kills him, then it is killed (test set-up: one
            // strong hit through the zone's hit path).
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
                note("AC11 the Dying Exile's speech to the Shadow (the dagger in his hand): key " + key + " (T:npctalk "
                        + "r175, text T:npctextaudio r154), class of the text = " + (NpcTalk.get().classOf(key) == null
                        ? "every class (the row's Characters list is empty)" : NpcTalk.get().classOf(key))
                        + "; shown text equals the table row = " + speech.getText().equals(NpcTalk.get().text(key))
                        + "; first line \"" + speech.getLines().getLine(1) + "\"; says \"Marauder\" = "
                        + speech.getText().contains("Marauder") + "; DyingExileScene.speechFor(" + bare + ", Shadow) "
                        + "equals T:npctextaudio r156 = " + DyingExileScene.speechFor(bare, CharacterClass.SHADOW)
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
                FrameCapture.request("g11_shadow_gem");
                GroundItem gem = zone().getExileScene().getGem();
                note(f("AC5 shot g11_shadow_gem: the corpse dropped \"%s\" (%s, T:characters r5 StartSkillGem %d -> "
                                + "T:skillgems r80 SkillGemViperStrike) at (%.0f, %.0f), %.0f px from the player, on the "
                                + "screen at (%d, %d)", gem.item().getName(), gem.item().getBase().getGem(),
                        ClassStartItems.rowsOf(CharacterClass.SHADOW).skillGemRow(), gem.x(), gem.y(),
                        Math.hypot(gem.x() - player().getFeetX(), gem.y() - player().getFeetY()),
                        zone().getCamera().toScreenX(gem.x()), zone().getCamera().toScreenY(gem.y())));
            });
            // The gem into the bag, then the Large Chest.
            then(1, () -> {
                GroundItem gem = zone().getExileScene().getGem();
                zone().getInstance().removeGroundItemNow(gem);
                viperGem = gem.item();
                player().getInventory().add(viperGem);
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
                FrameCapture.request("g11_shadow_chest");
                java.util.List<String> lying = new java.util.ArrayList<>();
                for (GroundItem item : zone().getInstance().getGroundItems()) {
                    if (Math.hypot(item.x() - chest.getFootX(), item.y() - chest.getFootY()) < 200) {
                        lying.add(item.item().getName());
                    }
                }
                note("AC5 shot g11_shadow_chest: the Large Chest opened by a click (state " + chest.getState() + "), items "
                        + "dropped = " + chest.getItemsDropped() + ", on the ground by it " + lying + " (T:characters r5 "
                        + "StartSupportGem " + ClassStartItems.rowsOf(CharacterClass.SHADOW).supportGemRow()
                        + " -> T:skillgems r330 SupportGemLesserPoison, named Chance to Poison Support)");
                note("AC5 gems dropped: the Shadow's corpse " + DyingExileScene.startGem(CharacterClass.SHADOW)
                        + ", chest " + Container.startSupportGem(CharacterClass.SHADOW) + "; a new Marauder's corpse "
                        + DyingExileScene.startGem(CharacterClass.MARAUDER) + ", chest "
                        + Container.startSupportGem(CharacterClass.MARAUDER) + "; a new Witch's corpse "
                        + DyingExileScene.startGem(CharacterClass.WITCH) + ", chest "
                        + Container.startSupportGem(CharacterClass.WITCH) + "; a new Ranger's corpse "
                        + DyingExileScene.startGem(CharacterClass.RANGER) + ", chest "
                        + Container.startSupportGem(CharacterClass.RANGER) + "; a new Duelist's corpse "
                        + DyingExileScene.startGem(CharacterClass.DUELIST) + ", chest "
                        + Container.startSupportGem(CharacterClass.DUELIST) + ": the other four unchanged = "
                        + (DyingExileScene.startGem(CharacterClass.MARAUDER) == GemType.HEAVY_STRIKE
                        && Container.startSupportGem(CharacterClass.MARAUDER) == GemType.RUTHLESS
                        && DyingExileScene.startGem(CharacterClass.WITCH) == GemType.FIREBALL
                        && Container.startSupportGem(CharacterClass.WITCH) == GemType.ARCANE_SURGE
                        && DyingExileScene.startGem(CharacterClass.RANGER) == GemType.BURNING_ARROW
                        && Container.startSupportGem(CharacterClass.RANGER) == GemType.MOMENTUM
                        && DyingExileScene.startGem(CharacterClass.DUELIST) == GemType.DOUBLE_STRIKE
                        && Container.startSupportGem(CharacterClass.DUELIST) == GemType.CHANCE_TO_BLEED));
            });
            // Chance to Poison picked up; both gems put side by side in the bag, the inventory opened on them.
            then(1, () -> {
                Player player = player();
                for (GroundItem item : new java.util.ArrayList<>(zone().getInstance().getGroundItems())) {
                    if (item.item().getBase().getGem() == GemType.CHANCE_TO_POISON) {
                        zone().getInstance().removeGroundItemNow(item);
                        poisonGem = item.item();
                    }
                }
                player.getInventory().remove(viperGem);
                boolean placed = player.getInventory().place(viperGem, GEM_COLUMN, GEM_ROW)
                        && player.getInventory().place(poisonGem, GEM_COLUMN + 1, GEM_ROW);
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
            then(4, this::viperStrikeTooltip);
            // Viper Strike and Chance to Poison in the worn dagger's two linked sockets.
            then(1, () -> {
                Player player = player();
                player.getInventory().remove(viperGem);
                player.getInventory().remove(poisonGem);
                dagger.getSockets().get(0).setGem(viperGem);
                dagger.getSockets().get(1).setGem(poisonGem);
                player.refreshSkills();
                game.getMouse().placeAt(INVENTORY_MOUSE.x, INVENTORY_MOUSE.y);
                Skill skill = skillOf(GemType.VIPER_STRIKE);
                SkillStats stats = skill == null ? null : skill.computeStats(player);
                note(f("AC6 Viper Strike and Chance to Poison socketed in the Glass Shank: %s; the link accepted = %b "
                                + "(supports \"%s\"); mana cost with the support %.2f (6 x %d%% = 7.2: equal = %b), shown \"%s\" "
                                + "(7 = %b: SkillStats.costText rounds it, as Ruthless's 7 x 1.2 = 8.4 -> 8; "
                                + "T:grantedeffectsperlevel r48614 CostMultiplier 120); poison chance %.0f%%, added chaos "
                                + "%.0f-%.0f, poison duration %.2f s", kitSockets(dagger),
                        skill != null && skill.hasSupport(GemType.CHANCE_TO_POISON),
                        skill == null ? "none" : skill.describeSupports(), stats == null ? 0 : stats.manaCost,
                        GemType.CHANCE_TO_POISON.getCostMultiplier(), stats != null && Math.abs(stats.manaCost - 7.2) < 1e-9,
                        stats == null ? "-" : stats.costText(), stats != null && stats.shownManaCost() == 7,
                        stats == null ? 0 : stats.poisonChance, stats == null ? 0 : stats.minChaos,
                        stats == null ? 0 : stats.maxChaos, stats == null ? 0 : stats.poisonSeconds));
                note("AC6 Chance to Poison Support's allowed types (T:grantedeffects r6974 AllowedActiveSkillTypes Damage, "
                        + "Attack; GemType.supports: every attack, and the spells that deal damage) -> link accepted for "
                        + "Viper Strike " + GemType.CHANCE_TO_POISON.supports(GemType.VIPER_STRIKE.getTags())
                        + ", Heavy Strike " + GemType.CHANCE_TO_POISON.supports(GemType.HEAVY_STRIKE.getTags())
                        + ", Double Strike " + GemType.CHANCE_TO_POISON.supports(GemType.DOUBLE_STRIKE.getTags())
                        + ", Burning Arrow " + GemType.CHANCE_TO_POISON.supports(GemType.BURNING_ARROW.getTags())
                        + ", Fireball " + GemType.CHANCE_TO_POISON.supports(GemType.FIREBALL.getTags())
                        + " (T:activeskills r84 fireball has the Damage type); refused for Steelskin "
                        + GemType.CHANCE_TO_POISON.supports(GemType.STEELSKIN.getTags()) + ", Decoy Totem "
                        + GemType.CHANCE_TO_POISON.supports(GemType.DECOY_TOTEM.getTags()) + ", Vitality "
                        + GemType.CHANCE_TO_POISON.supports(GemType.VITALITY.getTags()) + " (no damage)");
                linkedTo(GemType.HEAVY_STRIKE, CharacterClass.MARAUDER);
                linkedTo(GemType.BURNING_ARROW, CharacterClass.RANGER);
                linkedTo(GemType.FIREBALL, CharacterClass.WITCH);
                linkedTo(GemType.DOUBLE_STRIKE, CharacterClass.DUELIST);
            });
            then(3, () -> FrameCapture.request("g11_shadow_sockets"));
            then(1, () -> note("AC6 shot g11_shadow_sockets: the inventory open with the Glass Shank in the weapon slot, "
                    + "Viper Strike (green) and Chance to Poison Support (green) in its linked sockets"));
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
                        + "Ruthless Support, sheets poe/marauder/marauder_idle_unarmed...", "spec 019 / 083 / 099 / 101");
                compare(CharacterClass.WITCH, "class Witch, base life 38, base mana 34, maximum life 57, maximum mana 56, "
                        + "attributes 14/14/32, ground weapon Driftwood Wand (B-B), drop gems Fireball and Arcane Surge "
                        + "Support, sheets poe/witch/witch_idle_unarmed...", "spec 083 / 099 / 101");
                compare(CharacterClass.RANGER, "class Ranger, base life 38, base mana 34, maximum life 57, maximum mana 47, "
                        + "attributes 14/32/14, ground weapon Crude Bow (G-G), drop gems Burning Arrow and Momentum "
                        + "Support, sheets poe/ranger/ranger_idle_unarmed...", "spec 099 / 101");
                compare(CharacterClass.DUELIST, "class Duelist, base life 38, base mana 34, maximum life 61, maximum mana "
                        + "47, attributes 23/23/14, ground weapon Rusted Sword (G-R), drop gems Double Strike and Chance to "
                        + "Bleed Support, sheets poe/duelist/duelist_idle_unarmed...", "spec 101");
                otherSkills();
                SkillStats strike = G09bBurningArrow.startSkill(new Player(CharacterClass.DUELIST, 0, 0),
                        GemType.DOUBLE_STRIKE);
                Damage strikeHit = strike.rollHit(new java.util.Random(7));
                note(f("AC12 a new Duelist's Double Strike: mana %.2f, damage %.4f-%.4f physical per strike, one strike "
                                + "(seed 7) %.3f; spec 101's log: mana 7, 5.9821 to 13.4597: equal = %b", strike.manaCost,
                        strike.minPhysical, strike.maxPhysical, strikeHit.physical(), strike.manaCost == 7
                                && Math.abs(strike.minPhysical - 5.9821) < 0.0001
                                && Math.abs(strike.maxPhysical - 13.4597) < 0.0001));
            });
        }

        // AC6: Chance to Poison linked to another class's start skill (its beach weapon), the numbers logged.
        private void linkedTo(GemType type, CharacterClass characterClass) {
            Player other = new Player(characterClass, 0, 0);
            Item weapon = StartingKit.startWeapon(characterClass);
            // The second socket made green for the support (test set-up: in the game a socket's colour is random).
            weapon.setSockets(java.util.List.of(weapon.getSockets().get(0).getColour(), SocketColour.GREEN),
                    new boolean[]{true});
            weapon.getSockets().get(0).setGem(ItemGenerator.gem(type));
            weapon.getSockets().get(1).setGem(ItemGenerator.gem(GemType.CHANCE_TO_POISON));
            other.getEquipment().equip(EquipmentSlot.MAIN_HAND, weapon);
            other.refreshSkills();
            for (Skill skill : other.getSkills()) {
                if (skill.getType() == type) {
                    SkillStats stats = skill.computeStats(other);
                    note(f("AC6 Chance to Poison linked to %s (a %s's %s, sockets %s): link accepted = %b, poison chance "
                                    + "%.0f%%, duration %.2f s (the support has no duration stat: Monster.POISON_BASE_SECONDS, "
                                    + "the game's base for a skill with none, unverified), added chaos %.0f-%.0f, mana %.2f",
                            type.getDisplayName(), characterClass.getDisplayName(), weapon.getName(), sockets(weapon),
                            skill.hasSupport(GemType.CHANCE_TO_POISON), stats.poisonChance, stats.poisonSeconds,
                            stats.minChaos, stats.maxChaos, stats.manaCost));
                }
            }
        }

        private void noteStart() {
            FrameCapture.request("g11_shadow_strand_start");
            Player player = player();
            CharacterClass.Row row = CharacterClass.SHADOW.getRow();
            Stats stats = player.getStats();
            CharacterClass shadow = player.getCharacterClass();
            boolean equal = shadow.getBaseLife() == row.life() && shadow.getBaseMana() == row.mana()
                    && stats.getInt(Stat.STRENGTH) == row.strength() && stats.getInt(Stat.DEXTERITY) == row.dexterity()
                    && stats.getInt(Stat.INTELLIGENCE) == row.intelligence();
            boolean table = row.life() == 38 && row.mana() == 34 && row.strength() == 14 && row.dexterity() == 23
                    && row.intelligence() == 23;
            note("AC3 shot g11_shadow_strand_start: class " + shadow.getDisplayName() + ", name " + player.getName()
                    + ", base life " + shadow.getBaseLife() + ", base mana " + shadow.getBaseMana() + ", Strength "
                    + stats.getInt(Stat.STRENGTH) + ", Dexterity " + stats.getInt(Stat.DEXTERITY) + ", Intelligence "
                    + stats.getInt(Stat.INTELLIGENCE) + " (character_classes.txt " + row.life() + "/" + row.mana() + "/"
                    + row.strength() + "/" + row.dexterity() + "/" + row.intelligence() + " = T:characters r5 BaseMaxLife "
                    + "38, BaseMaxMana 34, 14/23/23: " + table + "; equal = " + equal + "). Maximum life "
                    + player.getMaximumLife() + " and mana " + player.getMaximumMana() + " on the globes: the base plus the "
                    + "level 1 life and mana per level and the attributes' bonuses, as for the other classes");
            note("AC3 bare hands " + kitAttack(player) + " (T:characters r5 MinDamage 2, MaxDamage 5, WeaponSpeed 833 ms; "
                    + "character_classes.txt " + row.minDamage() + "-" + row.maxDamage() + " at " + row.attackTimeMillis()
                    + " ms; equal = " + (player.getAttackMinDamage() == 2 && player.getAttackMaxDamage() == 5
                    && player.getAttackTimeMillis() == 833) + "); weapon slot "
                    + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null ? "empty" : "FULL  <-- WRONG")
                    + "; sprite sheets " + java.util.Arrays.toString(player.getCharacterClass().getSheets()));
            for (GroundItem item : zone().getInstance().getGroundItems()) {
                note(f("AC3 on the ground: \"%s\" (%s), %.0f px from the player (within 300 = %b), %s (two green, "
                                + "linked: the project's fixed sockets, the colours of Viper Strike and Chance to Poison, both "
                                + "green; random in the game)", item.item().getName(), item.item().getBase(),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()) <= 300, kitSockets(item.item())));
            }
        }

        // AC4: each sheet's numbers, the height against the Marauder's, and the picture of them.
        private void sheets() {
            String[] shadow = CharacterClass.SHADOW.getSheets();
            String[] marauder = CharacterClass.MARAUDER.getSheets();
            String[] clips = {"idle_relaxed_unarmed (idle_unarmed is in rig.ast too, the crouched combat stance; the "
                    + "relaxed standing idle is used, as for the Witch, the Ranger and the Duelist)",
                    "run_unarmed", "attack1_unarmed", "flinch_unarmed", "death_sword_shield (FALLBACK: trickster/rig.ast "
                    + "has no plain \"death\"; its only other death clip is Mannequin_death, the mannequin's)"};
            note("AC4 the Shadow's sheets were rendered from art/models/characters/"
                    + CharacterClass.SHADOW.getModelFolder() + "/trickster.sm, whose mesh rig_3222e74a.smd is in the newer "
                    + "V3 format (vertex_format 60) smd_to_gltf.py does not read; FALLBACK: rig_9854bdf1.smd of the same "
                    + "folder, the same mesh in the older format (the same 2341 vertices, 3332 triangles, 11 parts and bounding "
                    + "box), 11 parts, one of each: apron, arms, body, feet, forearms, hair, hands, head, lower legs, neck, "
                    + "upper legs (masterdexint.sm, mannequin*.sm, nameless* and tricksterpalid not used); texture "
                    + "trickster_colour_dxt1.dds; animations of trickster/rig.ast (read with ast_tracks.py); make_sprites.py "
                    + "--step 3 --elevation 45 --pixels-per-metre 80, trim_sheet.py; the run sheet plays 3 updates per frame "
                    + "as the other classes'");
            for (int i = 0; i < shadow.length; i++) {
                java.util.Properties settings = GameFiles.readProperties(shadow[i] + ".properties");
                int frames = GameFiles.number(settings, "frameCount");
                note("AC4 " + sheetSettings(shadow[i]) + "; animation " + clips[i] + "; facing DOWN frame 0: figure "
                        + figureHeight(shadow[i], 0, 0) + " px tall, lowest pixel " + lowestBelowFeet(shadow[i], 0, 0)
                        + " px below the feet line; last frame: " + figureHeight(shadow[i], 0, frames - 1) + " px tall");
            }
            int shadowHeight = figureHeight(shadow[0], 0, 0);
            int marauderHeight = figureHeight(marauder[0], 0, 0);
            double ratio = shadowHeight / (double) marauderHeight;
            int shadowRun = tallestFigure(shadow[1]);
            int marauderRun = tallestFigure(marauder[1]);
            note(f("AC4 shadow_vs_marauder_height_ratio = %.3f (idle, facing DOWN, frame 0: figure %d px against %d px, "
                            + "top above the feet line); between 0.85 and 1.15 = %b. Same action check: run sheets, tallest "
                            + "figure facing DOWN %d px against %d px = %.3f. The models: trickster's mesh bbox height 170.6 "
                            + "units (-170.598 to -0.036), warrior.sm 190.5 (= %.3f)", ratio, shadowHeight, marauderHeight,
                    ratio >= 0.85 && ratio <= 1.15, shadowRun, marauderRun, shadowRun / (double) marauderRun,
                    170.561 / 190.53));
            // The picture: the idle sheet's eight facings, then run, attack, flinch and death facing DOWN (first,
            // middle and last frame of each), each cell with its feet line.
            int cell = 250;
            int columns = 12;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(cell * columns, cell * 2 + 40,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = picture.createGraphics();
            g.setColor(new java.awt.Color(150, 132, 104));
            g.fillRect(0, 0, picture.getWidth(), picture.getHeight());
            g.setColor(java.awt.Color.BLACK);
            g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 16));
            for (Engine.Facing facing : Engine.Facing.values()) {
                drawFrame(g, shadow[0], facing.ordinal(), 0, facing.ordinal() * cell, 20, cell, "idle " + facing);
            }
            int x = 0;
            String[] labels = {"run", "attack", "flinch", "death"};
            for (int i = 1; i < shadow.length; i++) {
                int frames = GameFiles.number(GameFiles.readProperties(shadow[i] + ".properties"), "frameCount");
                for (int column : new int[]{0, frames / 2, frames - 1}) {
                    drawFrame(g, shadow[i], 0, column, x, cell + 40, cell, labels[i - 1] + " " + column + "/" + frames);
                    x += cell;
                }
            }
            g.dispose();
            FrameCapture.save("g11_shadow_sheets", picture);
            note("AC4 g11_shadow_sheets.png: top row the idle sheet's eight facings (frame 0), bottom row run, attack, "
                    + "flinch and death facing DOWN (first, middle and last frame); the red line is each sheet's feet line");
        }

        private void viperStrikeTooltip() {
            FrameCapture.request("g11_shadow_tooltip");
            Player player = player();
            GemType type = GemType.VIPER_STRIKE;
            java.util.List<String> lines = ItemTooltip.textOf(viperGem, player);
            note("AC6 shot g11_shadow_tooltip: mouse on the gem = " + (zone().getInventoryPanel()
                    .itemAt(game.getMouse().getX(), game.getMouse().getY()) == viperGem) + "; tooltip lines " + lines
                    + "; red lines " + ItemTooltip.warningsOf(viperGem, player));
            note("AC6 Viper Strike level 1: name \"" + type.getDisplayName() + "\" (T:baseitemtypes r1720 Name), colour "
                    + type.getColour() + " (T:skillgems r80 GemColour 2, Dexterity 100%), tag line \"" + type.tagLine()
                    + "\" (T:gemeffects r164 GemTags attack, duration, melee, strike, chaos)");
            note("AC6 mana cost " + type.getManaCost(1) + " (T:grantedeffectsperlevel r10095 CostAmounts [6]: equal = "
                    + (type.getManaCost(1) == 6) + "; line \"Cost: 6 Mana\" shown = " + lines.contains("Cost: 6 Mana")
                    + "); attack speed change " + (int) type.getAttackSpeedChange(1) + "% (r10095 AttackSpeedMultiplier 0: "
                    + "equal = " + (type.getAttackSpeedChange(1) == 0) + "); player level " + type.getPlayerLevelFor(1)
                    + " (r10095 PlayerLevelReq 1: equal = " + (type.getPlayerLevelFor(1) == 1) + ")");
            note("AC6 poison chance " + GemType.VIPER_STRIKE_POISON_CHANCE + "% (T:grantedeffectstatsets r1103 "
                    + "base_chance_to_poison_on_hit_% = 60: equal = " + (GemType.VIPER_STRIKE_POISON_CHANCE == 60)
                    + "; line \"60% chance to Poison on Hit\" shown = " + lines.contains("60% chance to Poison on Hit")
                    + ", the game's text of the stat in skill_stat_descriptions.csd); conversion "
                    + GemType.VIPER_STRIKE_CHAOS_CONVERSION + "% (r1103 skill_physical_damage_%_to_convert_to_chaos = 60: "
                    + "equal = " + (GemType.VIPER_STRIKE_CHAOS_CONVERSION == 60) + "; line shown = "
                    + lines.contains("60% of Physical Damage Converted to Chaos Damage") + "); duration "
                    + GemType.VIPER_STRIKE_DURATION_MILLIS + " ms (r1103 base_skill_effect_duration = 4000: equal = "
                    + (GemType.VIPER_STRIKE_DURATION_MILLIS == 4000) + "; line \"Base duration is 4.00 seconds\" shown = "
                    + lines.contains("Base duration is 4.00 seconds") + ")");
            note("AC6 description \"" + type.getDescription() + "\" (T:activeskills r149: equal = "
                    + GemType.VIPER_STRIKE_DESCRIPTION.equals(type.getDescription()) + ", shown whole in "
                    + type.descriptionLines().size() + " lines, the dual-wield sentence kept: it fits the panel)");
            note(f("AC6 damage line \"Attack Damage: %.1f%% of Base\" (T:grantedeffectstatsetsperlevel r9972 BaseMultiplier "
                            + "5530 read as 100%% + 55.3%%, unverified: equal = %b); gem levels 1-6 PlayerLevelReq "
                            + "%d/%d/%d/%d/%d/%d, mana %d/%d/%d/%d/%d/%d (r10095-r10100: 1/2/4/7/11/16, 6/6/6/6/6/7)",
                    type.getEffectiveness(1), type.getEffectiveness(1) == 155.3, type.getPlayerLevelFor(1),
                    type.getPlayerLevelFor(2), type.getPlayerLevelFor(3), type.getPlayerLevelFor(4),
                    type.getPlayerLevelFor(5), type.getPlayerLevelFor(6), type.getManaCost(1), type.getManaCost(2),
                    type.getManaCost(3), type.getManaCost(4), type.getManaCost(5), type.getManaCost(6)));
            GemType support = GemType.CHANCE_TO_POISON;
            note(f("AC6 Chance to Poison Support level 1: cost multiplier %d (T:grantedeffectsperlevel r48614 "
                            + "CostMultiplier 120: equal = %b), chance %.0f (T:grantedeffectstatsets r6978 "
                            + "base_chance_to_poison_on_hit_%% 40: equal = %b), added chaos %.0f-%.0f "
                            + "(T:grantedeffectstatsetsperlevel r48364 BaseResolvedValues [1, 2]: equal = %b); tag line \"%s\"; "
                            + "its tooltip lines %s", support.getCostMultiplier(), support.getCostMultiplier() == 120,
                    support.getValue(1), support.getValue(1) == 40, support.getSecondValue(1), support.getThirdValue(1),
                    support.getSecondValue(1) == 1 && support.getThirdValue(1) == 2, support.tagLine(),
                    ItemTooltip.textOf(poisonGem, player)));
        }

        private void save() {
            CharacterSave.Written written = game.saveCharacter("g11 check");
            java.nio.file.Path file = game.getCharacters().fileOf(SHADOW_NAME);
            CharacterList list = new CharacterList(folder);
            CharacterList.Entry entry = list.find(SHADOW_NAME);
            String text = read(file);
            try {
                CharacterSave.Loaded loaded = CharacterSave.read(text);
                note("AC11 the Shadow saved = " + (written != null) + " (" + file.getFileName() + ", \"class\": \""
                        + player().getCharacterClass().getDisplayName() + "\"); the list read again shows \""
                        + (entry == null ? "nothing" : entry.describe()) + "\" (= \"Level 1 Shadow\": "
                        + (entry != null && entry.describe().equals("Level 1 Shadow")) + "); the file loaded: class "
                        + loaded.player().getCharacterClass().getDisplayName() + ", sheets "
                        + java.util.Arrays.toString(loaded.player().getCharacterClass().getSheets())
                        + "; poison is a monster's state, not the player's: the save holds none, and a zone loaded again "
                        + "has new monsters, so a running poison ends on loading (the file says \"poison\" other than in "
                        + "the gem's name Chance to Poison = " + text.toLowerCase(java.util.Locale.ROOT)
                        .replace("chance_to_poison", "").replace("chance to poison", "").contains("poison") + ")");
            } catch (CharacterSave.BadFile e) {
                note("AC11 the saved file could not be read back: " + e.getMessage() + "  <-- WRONG");
            }
        }
    }

    // AC10: the Shadow's passive tree, opened with P on his start, then zoomed out on the whole tree; every class's
    // start.
    static class ShadowTree extends ShadowScript {
        @Override
        protected String name() {
            return "g11_shadow_tree";
        }

        @Override
        protected void script() {
            createCharacter(SHADOW_NAME, CharacterClass.SHADOW);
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
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
            then(10, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree.Node start = player().getPassives().getStart();
                java.awt.Point at = tree.screenPoint(start);
                int centreX = Engine.Config.GAME_WIDTH / 2;
                int centreY = Engine.Config.GAME_HEIGHT / 2;
                FrameCapture.request("g11_shadow_tree");
                note(f("AC10 shot g11_shadow_tree: the tree opened with P: open = %b, zoom %.2f; the Shadow's start %d "
                                + "(%s) drawn at screen (%d, %d), the screen centre (%d, %d): within 2 px = %b; medallion piece "
                                + "StartNode_dexint (resources/poe/ui/tree, PassiveTreeScreen: SHADOW -> dexint); bubbles "
                                + "drawn %s on node %s (14, 23, 23 = %b)", tree.isOpen(), tree.getZoom(), start.getId(),
                        start.getName(), at.x, at.y, centreX, centreY,
                        Math.abs(at.x - centreX) <= 2 && Math.abs(at.y - centreY) <= 2,
                        java.util.Arrays.toString(tree.getLastBubbles()), tree.getLastBubbleNode() == null ? "none"
                                : tree.getLastBubbleNode().getId(), java.util.Arrays.equals(tree.getLastBubbles(),
                                new int[]{14, 23, 23})));
            });
            then(1, () -> {
                PassiveTree all = PassiveTree.get();
                zone().getTreeScreen().showAt(0, (all.getMinX() + all.getMaxX()) / 2, (all.getMinY() + all.getMaxY()) / 2);
            });
            then(5, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree all = PassiveTree.get();
                PassiveTree.Node start = player().getPassives().getStart();
                PassiveTree.Node witch = all.getStart(CharacterClass.WITCH);
                PassiveTree.Node ranger = all.getStart(CharacterClass.RANGER);
                java.awt.Point at = tree.screenPoint(start);
                FrameCapture.request("g11_shadow_tree_zoomed_out");
                PassiveTree.Node scion = all.getStart(CharacterClass.SCION);
                double shadowAngle = Math.toDegrees(Math.atan2(start.getY() - scion.getY(), start.getX() - scion.getX()));
                double witchAngle = Math.toDegrees(Math.atan2(witch.getY() - scion.getY(), witch.getX() - scion.getX()));
                double rangerAngle = Math.toDegrees(Math.atan2(ranger.getY() - scion.getY(), ranger.getX() - scion.getX()));
                note(f("AC10 shot g11_shadow_tree_zoomed_out: zoomed out (%.2f) on the middle of the tree; the Shadow's "
                                + "start at screen (%d, %d), tree position (%.0f, %.0f): upper right of the centre (the "
                                + "Scion's start); its angle around the centre %.0f degrees (0 = right, -90 = up), between the "
                                + "Witch's %.0f (top) and the Ranger's %.0f (lower right) = %b; bubbles %s",
                        tree.getZoom(), at.x, at.y, start.getX(), start.getY(), shadowAngle, witchAngle, rangerAngle,
                        shadowAngle > Math.min(witchAngle, rangerAngle) && shadowAngle < Math.max(witchAngle, rangerAngle),
                        java.util.Arrays.toString(tree.getLastBubbles())));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
        }
    }

    // AC7-AC9: Viper Strike in use. A new Shadow on the Strand: first the gem in a green socket of gloves he wears
    // and no weapon, then a Driftwood Club (the rule's line), then the beach's dagger with the gem (and Chance to
    // Poison) at a Drowned 40 px inside the strike's reach; 1 000 uses simulated through the strike's hit path; one
    // poison followed; three stacks on a rare; a Drowned killed by poison alone.
    static class G11ViperStrike extends ShadowScript {
        private static final int SIMULATED = 1000;
        private static final int FOLLOW = 5 * SECOND;
        // Three hits 100 ms apart (6 updates at 60 a second).
        private static final int STACK_GAP = 6;
        private Item gloves;
        private Item club;
        private Monster target;
        private final double[] mana = new double[2];
        private int ticks;
        private boolean tracking;
        private boolean picture;
        private int attackStart;
        private int attackEnd;
        private int firstStrikeTick;
        private int strikeMark;
        private double lastMana;
        private double manaSpent;
        private int rollsBefore;
        private double lifeBefore;
        // AC8: the poison followed.
        private Monster rare;
        private double dealt;
        private double lifeAfterHit;
        private int lastPoisoned;
        // AC9: the stacks and the kill.
        private Monster stacked;
        private double bleedBefore;
        private Monster victim;
        private long experienceBefore;
        private double chargesBefore;
        private int killedAt;

        @Override
        protected String name() {
            return "g11_viper_strike";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            ticks++;
            if (!tracking || game.getCurrentZone() == null) {
                return;
            }
            Player player = player();
            if (attackStart < 0 && player.getState() == Creature.State.ATTACK) {
                attackStart = ticks;
                // The cost is paid in the update the swing starts: the drop over it plus what it regenerated.
                manaSpent = lastMana - player.getMana()
                        + player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
            }
            lastMana = player.getMana();
            if (attackStart >= 0 && attackEnd < 0 && player.getState() != Creature.State.ATTACK) {
                attackEnd = ticks;
            }
            java.util.List<Integer> strikes = zone().getCombat().getLog().getLastUseStrikeUpdates();
            if (firstStrikeTick < 0 && attackStart >= 0 && !strikes.isEmpty() && strikes.get(0) != strikeMark) {
                firstStrikeTick = ticks;
            }
            if (picture && firstStrikeTick >= 0 && ticks == firstStrikeTick + 2) {
                // Mid-stab: the hit's number up, the swing still playing.
                FrameCapture.request("g11_viper_strike_shot");
                note(f("AC7 shot g11_viper_strike_shot: %d updates after the hit, state %s, sheet frame %d of %d; the "
                                + "Drowned %.0f px away (reach %.0f: 40 inside = %b), life %.1f of %.1f, poison stacks %d, "
                                + "floating numbers %d", ticks - firstStrikeTick, player.getState(),
                        player.getSprite(Creature.State.ATTACK).getCurrentFrame(),
                        player.getSprite(Creature.State.ATTACK).getFrameCount(), distance(target, player),
                        PlayerCombat.ATTACK_REACH, Math.abs(distance(target, player) - (PlayerCombat.ATTACK_REACH - 40)) < 1,
                        target.getLife(), target.getMaximumLife(), target.getPoisonStacks(), zone().getCombat().countDamageNumbers()));
                picture = false;
            }
        }

        @Override
        protected void script() {
            createCharacter(SHADOW_NAME, CharacterClass.SHADOW);
            thenWhen(() -> inArea(STRAND, 60), 10, this::setUp);
            refused("no weapon", true);
            then(1, () -> {
                club = new Item(ItemBase.DRIFTWOOD_CLUB);
                player().getEquipment().equipUnchecked(EquipmentSlot.MAIN_HAND, club);
                player().refreshSkills();
                game.getGamePad().watchSkillKeys(player().getSkillBar().getKeys());
            });
            refused("a Driftwood Club", false);
            then(1, () -> {
                player().getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                gloves.getSockets().get(0).setGem(null);
                player().getEquipment().unequip(EquipmentSlot.GLOVES);
                armDagger(false);
                picture = true;
                Player player = player();
                note(f("AC7 the Glass Shank equipped (weapon class %s, %s), Viper Strike alone in its first socket: "
                                + "skill %s (supports \"%s\") on key %s; the Drowned %.0f px away", player.getWeaponClass(),
                        kitAttack(player), skillOf(GemType.VIPER_STRIKE).getType().getDisplayName(),
                        skillOf(GemType.VIPER_STRIKE).describeSupports(),
                        player.getSkillBar().getKeyName(slotOf(GemType.VIPER_STRIKE)), distance(target, player)));
            });
            use("without the support", 6);
            then(1, () -> armDagger(true));
            use("with Chance to Poison", 7.2);
            then(1, this::simulated);
            followPoison();
            stacks();
            killedByPoison();
            then(SECOND, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
        }

        // The beach's dagger into the bag; Viper Strike in the one green socket of gloves he wears (a skill comes from
        // a worn item's socket), so he has the skill with no weapon; a standing Drowned 40 px inside the reach.
        private void setUp() {
            ZoneScene zone = zone();
            Player player = player();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            GroundItem ground = zone.getInstance().getGroundItems().get(0);
            zone.getInstance().removeGroundItemNow(ground);
            dagger = ground.item();
            player.getInventory().add(dagger);
            viperGem = ItemGenerator.gem(GemType.VIPER_STRIKE);
            poisonGem = ItemGenerator.gem(GemType.CHANCE_TO_POISON);
            gloves = new Item(ItemBase.RAWHIDE_GLOVES);
            gloves.setSockets(java.util.List.of(SocketColour.GREEN), new boolean[0]);
            gloves.getSockets().get(0).setGem(viperGem);
            // Worn without their level 3 requirement (test set-up; the gloves only carry the socket).
            player.getEquipment().equipUnchecked(EquipmentSlot.GLOVES, gloves);
            player.refreshSkills();
            game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
            target = standing(PlayerCombat.ATTACK_REACH - 40, 2001, 1);
            target.setMaximumLife(100000);
            target.refillLife();
            game.getMouse().placeAt(AWAY.x, AWAY.y);
            note(f("setup: the beach's %s (%s, sockets %s) picked up into the bag (weapon slot empty = %b, weapon class "
                            + "%s); Viper Strike (level %d) in the one green socket of Rawhide Gloves he wears (put on by "
                            + "code without their level 3 requirement) (skill on key %s: %b); a standing Drowned (life "
                            + "100 000) %.0f px away, the strike's reach being %.0f px (the dagger's own range: %.0f px)",
                    dagger.getName(), dagger.getBase(), sockets(dagger),
                    player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null, player.getWeaponClass(),
                    viperGem.getGemLevel(), player.getSkillBar().getKeyName(slotOf(GemType.VIPER_STRIKE)),
                    skillOf(GemType.VIPER_STRIKE) != null, distance(target, player), PlayerCombat.ATTACK_REACH,
                    player.getReach()));
        }

        // AC7: the key with no weapon (the shot), then with a club: refused, nothing spent, no hit.
        private void refused(String label, boolean shot) {
            then(3, () -> {
                Player player = player();
                aimAt(target);
                player.setManaForTesting(player.getMaximumMana());
                mana[0] = player.getMana();
                rollsBefore = zone().getCombat().getLog().getStrikeRolls();
                lifeBefore = target.getLife();
                pressKey(game, viperKey(), true);
            });
            then(2, () -> pressKey(game, viperKey(), false));
            then(1, () -> {
                if (shot) {
                    FrameCapture.request("g11_viper_strike_unarmed");
                }
            });
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                String line = zone.getClosedLine();
                note(f("AC7 %s%s (weapon class %s), Viper Strike's key pressed with a Drowned %.0f px away: middle line "
                                + "\"%s\" (\"%s\" = %b; built by GemType.requiresLine from T:activeskills r149 "
                                + "WeaponRestriction_ItemClassesKeys Claw, Dagger, One Hand Sword, Thrusting One Hand Sword, "
                                + "Two Hand Sword, Rune Dagger, the Duelist's path; the game's description ends \"Requires a "
                                + "claw, dagger or sword.\"); mana before %.2f, after %.2f (equal = %b); hit rolls %d, the "
                                + "Drowned's life %.1f -> %.1f (no hit = %b); attacking = %b",
                        shot ? "shot g11_viper_strike_unarmed: " : "", label, player.getWeaponClass(),
                        distance(target, player), line, GemType.REQUIRES_VIPER_STRIKE_WEAPON,
                        GemType.REQUIRES_VIPER_STRIKE_WEAPON.equals(line), mana[0], player.getMana(),
                        mana[0] == player.getMana(), zone.getCombat().getLog().getStrikeRolls() - rollsBefore, lifeBefore, target.getLife(),
                        target.getLife() == lifeBefore, player.getState() == Creature.State.ATTACK));
                if (shot) {
                    note("AC7 the rule for the other skills unchanged: Double Strike unarmed -> "
                            + GemType.DOUBLE_STRIKE.unmetWeaponLine(player) + ", Burning Arrow -> "
                            + GemType.BURNING_ARROW.unmetWeaponLine(player) + "; Viper Strike allows Dagger = "
                            + GemType.VIPER_STRIKE.allowsWeaponClass("Dagger") + ", One Hand Mace = "
                            + GemType.VIPER_STRIKE.allowsWeaponClass("One Hand Mace") + ", Bow = "
                            + GemType.VIPER_STRIKE.allowsWeaponClass("Bow") + ", Unarmed = "
                            + GemType.VIPER_STRIKE.allowsWeaponClass(Player.UNARMED_CLASS));
                }
            });
        }

        // AC7: one use of the key followed: the key pressed with mana full once he stands, let go once the swing
        // starts; the update of the hit, the swing's length, the mana spent and the hit rolls.
        private void use(String label, double cost) {
            thenWhen(() -> zone().getClosedLine() == null && player().getState() != Creature.State.ATTACK, 3,
                    () -> aimAt(target));
            then(1, () -> {
                Player player = player();
                aimAt(target);
                player.setManaForTesting(player.getMaximumMana());
                mana[0] = player.getMana();
                rollsBefore = zone().getCombat().getLog().getStrikeRolls();
                attackStart = -1;
                attackEnd = -1;
                firstStrikeTick = -1;
                java.util.List<Integer> strikes = zone().getCombat().getLog().getLastUseStrikeUpdates();
                strikeMark = strikes.isEmpty() ? -1 : strikes.get(0);
                tracking = true;
                pressKey(game, viperKey(), true);
            });
            thenWhen(() -> attackStart >= 0, 1, () -> pressKey(game, viperKey(), false));
            thenWhen(() -> attackEnd >= 0, 1, () -> {
                tracking = false;
                Player player = player();
                SkillStats stats = zone().getCombat().getLastUseStats();
                mana[1] = player.getMana();
                double measured = (attackEnd - attackStart) * 1000.0 / SECOND;
                double attackTime = 1000 / stats.usesPerSecond;
                note(f("AC7 one use %s: mana %.2f before the press, %.2f after the swing (regeneration during it); "
                                + "spent in the update the swing started %.3f (its drop plus that update's regeneration); "
                                + "the use's cost %.2f = %.1f: %b; shown \"%s\", the amount Player.useSkill pays "
                                + "(shownManaCost, the project's rule): spent = shown %b",
                        label, mana[0], mana[1], manaSpent, stats.manaCost, cost,
                        Math.abs(stats.manaCost - cost) < 1e-9, stats.costText(),
                        Math.abs(manaSpent - stats.shownManaCost()) < 0.01));
                note(f("AC7 attack time %s: 1000 / uses per second = %.1f ms; the swing played %d updates = %.1f ms; the "
                                + "dagger's 667 ms (T:weapontypes r30 Speed 667, T:grantedeffectsperlevel r10095 "
                                + "AttackSpeedMultiplier 0): within 20 ms of 667 = %b", label, attackTime,
                        attackEnd - attackStart, measured, Math.abs(attackTime - 667) <= 20 && Math.abs(measured - 667) <= 20));
                note(f("AC7 hits %s: at zone update %s, %d updates after the swing began; hit rolls during the use %d "
                                + "(exactly one = %b)", label, zone().getCombat().getLog().getLastUseStrikeUpdates(), firstStrikeTick - attackStart,
                        zone().getCombat().getLog().getStrikeRolls() - rollsBefore, zone().getCombat().getLog().getStrikeRolls() - rollsBefore == 1));
            });
        }

        // AC8: 1 000 uses through the strike's hit path (ZoneScene.strikeUseOnce: the evasion roll, the damage roll and
        // hitMonster with its poison roll) on a level 1 Drowned that cannot die, without and with the support.
        private void simulated() {
            ZoneScene zone = zone();
            Player player = player();
            Monster dummy = standing(200, 2003, 1);
            dummy.setMaximumLife(100000000);
            dummy.refillLife();
            SkillStats plain = new ActiveSkill(viperGem).computeStats(player);
            SkillStats supported = skillOf(GemType.VIPER_STRIKE).computeStats(player);
            java.util.Set<SkillTag> tags = GemType.VIPER_STRIKE.getTags();
            zone.getCombat().seedDamageRandom(100);
            zone.getCombat().forceAttackRolls(true);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            int hits = 0;
            int poisoned = 0;
            boolean one = true;
            boolean split = true;
            boolean parts = true;
            java.util.List<String> examples = new java.util.ArrayList<>();
            for (int i = 0; i < SIMULATED; i++) {
                java.util.List<PlayerCombat.StrikeHit> use = zone.getCombat().strikeUseOnce(dummy, plain, tags);
                one &= use.size() == 1;
                PlayerCombat.StrikeHit hit = use.get(0);
                Damage rolled = hit.rolled();
                double total = rolled.physical() + rolled.chaos();
                lowest = Math.min(lowest, total);
                highest = Math.max(highest, total);
                split &= Math.abs(rolled.chaos() - 0.6 * total) < 1e-9;
                double physical = dummy.physicalAfterDefences(rolled);
                double chaos = dummy.chaosAfterResistance(rolled);
                parts &= Math.abs(hit.lifeLost() - (physical + chaos)) < 1e-6;
                if (examples.size() < 3) {
                    examples.add(f("rolled %.3f = physical %.3f + chaos %.3f; physical after armour %.0f: %.3f, chaos "
                                    + "after resistance %.0f%%: %.3f; life lost %.3f", total, rolled.physical(),
                            rolled.chaos(), dummy.getArmour(), physical, dummy.getChaosResistance(), chaos, hit.lifeLost()));
                }
                hits++;
                poisoned += zone.getCombat().getLog().didLastHitPoison() ? 1 : 0;
            }
            int supportedHits = 0;
            int supportedPoisoned = 0;
            double supportedLowest = Double.MAX_VALUE;
            double supportedHighest = 0;
            for (int i = 0; i < SIMULATED; i++) {
                for (PlayerCombat.StrikeHit hit : zone.getCombat().strikeUseOnce(dummy, supported, tags)) {
                    supportedHits++;
                    supportedPoisoned += zone.getCombat().getLog().didLastHitPoison() ? 1 : 0;
                    supportedLowest = Math.min(supportedLowest, hit.rolled().chaos() - 0.6 * (hit.rolled().physical()
                            / 0.4));
                    supportedHighest = Math.max(supportedHighest, hit.rolled().chaos() - 0.6 * (hit.rolled().physical()
                            / 0.4));
                }
            }
            zone.getCombat().forceAttackRolls(null);
            double daggerMin = player.getExactAttackMinDamage();
            double daggerMax = player.getExactAttackMaxDamage();
            double factor = GemType.VIPER_STRIKE.getEffectiveness(1) / 100;
            double more = player.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            double formulaMin = daggerMin * factor * more;
            double formulaMax = daggerMax * factor * more;
            note(f("AC8 %d uses (seed 100, every hit forced to land) of Viper Strike alone on a level %d Drowned (armour "
                            + "%.0f, chaos resistance %.0f%%: T:monstertypes r91 Zombie -> T:monsterresistances r2 Cold1 "
                            + "ChaosNormal 0): %d hits (one per use = %b); each hit's roll before defences %.4f to %.4f",
                    SIMULATED, dummy.getLevel(), dummy.getArmour(), dummy.getChaosResistance(), hits, one, lowest, highest));
            note(f("AC8 formula: dagger %.0f-%.0f (T:weapontypes r30 Dagger1 DamageMin 6, DamageMax 10: equal = %b) x "
                            + "%.3f (T:grantedeffectstatsetsperlevel r9972 BaseMultiplier 5530 read as 100%% + 55.3%% = "
                            + "155.3%%, spec 028's reading, unverified: equal = %b) x the Shadow's melee physical damage "
                            + "multiplier %.4f (Strength 14, the project's rule for every class) = %.4f to %.4f; the use's "
                            + "numbers equal it = %b; the smallest and largest roll equal it (within 0.05) = %b",
                    daggerMin, daggerMax, daggerMin == 6 && daggerMax == 10, factor, Math.abs(factor - 1.553) < 1e-9, more,
                    formulaMin, formulaMax,
                    Math.abs(plain.minPhysical - formulaMin) < 1e-9 && Math.abs(plain.maxPhysical - formulaMax) < 1e-9,
                    Math.abs(lowest - formulaMin) < 0.05 && Math.abs(highest - formulaMax) < 0.05));
            note("AC8 split: every hit 40% physical and 60% chaos before defences (T:grantedeffectstatsets r1103 "
                    + "skill_physical_damage_%_to_convert_to_chaos 60) = " + split + "; the life each hit took equals its "
                    + "physical part after armour plus its chaos part after resistance = " + parts + "; first hits "
                    + examples);
            note(f("AC8 poison share per landing hit: alone %d of %d = %.1f%% (the build's chance %.0f%%: r1103 "
                            + "base_chance_to_poison_on_hit_%% 60; within 5 points of 60 = %b); with Chance to Poison %d of "
                            + "%d = %.1f%% (the build's chance %.0f%% = the skill's 60 + the support's 40, added: "
                            + "SupportedSkill.ChanceToPoison adds its T:grantedeffectstatsets r6978 40, the additive reading, "
                            + "unverified; 100%% = %b); the support's added chaos per hit (the chaos part beyond 60%% of the "
                            + "roll) %.3f to %.3f (1-2 = %b)", poisoned, hits, 100.0 * poisoned / hits, plain.poisonChance,
                    Math.abs(100.0 * poisoned / hits - 60) <= 5, supportedPoisoned, supportedHits,
                    100.0 * supportedPoisoned / supportedHits, supported.poisonChance, supportedPoisoned == supportedHits,
                    supportedLowest, supportedHighest, supportedLowest >= 1 - 1e-9 && supportedHighest <= 2 + 1e-9));
            zone.getInstance().removeMonstersNowIf(monster -> monster == dummy);
        }

        // AC8: the poison of one hit followed for 5 s on a rare level 5 Drowned.
        private void followPoison() {
            then(10, () -> {
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                rare = plainRare(220, 2005, 5, 0);
            });
            then(1, () -> {
                ZoneScene zone = zone();
                SkillStats plain = new ActiveSkill(viperGem).computeStats(player());
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forcePoisonRolls(true);
                double before = rare.getLife();
                PlayerCombat.StrikeHit hit = zone.getCombat().strikeUseOnce(rare, plain, GemType.VIPER_STRIKE.getTags()).get(0);
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forcePoisonRolls(null);
                lifeAfterHit = rare.getLife();
                dealt = before - lifeAfterHit;
                double perSecond = rare.getPoisonDamagePerSecond();
                note(f("AC8 one hit forced to land and poison: physical %.3f + chaos %.3f rolled; life %.2f -> %.2f, dealt "
                                + "%.4f (physical after armour %.4f + chaos after resistance %.0f%%: %.4f); the poison: %d "
                                + "stack, %.4f per second = 20%% of the dealt %.4f (Monster.POISON_SHARE_PER_SECOND 0.20, "
                                + "W:Poison, unverified): equal = %b; %.2f s left",
                        hit.rolled().physical(), hit.rolled().chaos(), before, lifeAfterHit, dealt,
                        rare.physicalAfterDefences(hit.rolled()), rare.getChaosResistance(),
                        rare.chaosAfterResistance(hit.rolled()), rare.getPoisonStacks(), perSecond,
                        Monster.POISON_SHARE_PER_SECOND * dealt,
                        Math.abs(perSecond - Monster.POISON_SHARE_PER_SECOND * dealt) < 1e-9,
                        rare.getPoisonStackSecondsLeft(0)));
            });
            for (int update = 1; update <= FOLLOW + 10; update++) {
                int at = update;
                then(1, () -> {
                    if (rare.isPoisoned()) {
                        lastPoisoned = at;
                    }
                    if (at == FOLLOW + 10) {
                        double total = lifeAfterHit - rare.getLife();
                        double expected = Monster.POISON_SHARE_PER_SECOND * dealt * GemType.VIPER_STRIKE_DURATION_MILLIS
                                / 1000.0;
                        note(f("AC8 the poison followed 5 s: it ran %.3f s (4 s +- 0.1 = %b), poisoned now = %b; life lost "
                                        + "to it %.4f (life %.2f after the hit, %.2f now) = %.1f%% of the hit's %.4f; 80%% of "
                                        + "the hit = %.4f: within 5%% = %b", lastPoisoned / (double) SECOND,
                                Math.abs(lastPoisoned / (double) SECOND - 4) <= 0.1, rare.isPoisoned(), total, lifeAfterHit,
                                rare.getLife(), 100 * total / dealt, dealt, expected, Math.abs(total / expected - 1) <= 0.05));
                    }
                });
            }
        }

        // AC9: three hits 100 ms apart on a rare level 5 Drowned (poison forced), with a bleed running.
        private void stacks() {
            then(1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> monster == rare);
                stacked = plainRare(PlayerCombat.ATTACK_REACH - 40, 2007, 5, 0);
                // A bleed of its own, as a Chance to Bleed hit would give (Monster.bleed, test set-up).
                stacked.bleed(2);
                bleedBefore = stacked.getBleedBasePerSecond();
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            for (int hit = 0; hit < 3; hit++) {
                int number = hit + 1;
                // A step's wait counts after it runs: the gap goes on the hit before the next.
                then(hit < 2 ? STACK_GAP : 1, () -> {
                    ZoneScene zone = zone();
                    zone.getCombat().forceAttackRolls(true);
                    zone.getCombat().forcePoisonRolls(true);
                    double before = stacked.getLife();
                    zone.getCombat().strikeUseOnce(stacked, skillOf(GemType.VIPER_STRIKE).computeStats(player()),
                            GemType.VIPER_STRIKE.getTags());
                    zone.getCombat().forceAttackRolls(null);
                    zone.getCombat().forcePoisonRolls(null);
                    note(f("AC9 hit %d (poison forced): dealt %.3f, stacks now %d", number, before - stacked.getLife(),
                            stacked.getPoisonStacks()));
                });
            }
            then(1, () -> {
                double sum = 0;
                java.util.List<String> each = new java.util.ArrayList<>();
                for (int i = 0; i < stacked.getPoisonStacks(); i++) {
                    sum += stacked.getPoisonStackPerSecond(i);
                    each.add(f("%.4f/s, %.2f s left", stacked.getPoisonStackPerSecond(i),
                            stacked.getPoisonStackSecondsLeft(i)));
                }
                double life = stacked.getLife();
                double poison = stacked.getPoisonDamagePerSecond();
                double bleed = stacked.getBleedDamagePerSecond();
                note(f("AC9 after three hits 100 ms apart: %d stacks (three = %b) %s; damage per second %.4f = their sum "
                                + "%.4f: %b; the first ends before the third = %b; the bleed %.4f/s before the hits, %.4f/s "
                                + "now (unchanged = %b)", stacked.getPoisonStacks(), stacked.getPoisonStacks() == 3, each,
                        poison, sum, Math.abs(poison - sum) < 1e-9,
                        stacked.getPoisonStackSecondsLeft(0) < stacked.getPoisonStackSecondsLeft(2), bleedBefore,
                        stacked.getBleedBasePerSecond(), stacked.getBleedBasePerSecond() == bleedBefore));
                lifeBefore = life;
                lastMana = poison + bleed;
            });
            // The shot about 64 updates after the first stack: the poison number has come up once.
            then(64 - 2 * STACK_GAP - 2, () -> note(f("AC9 the next update: life lost %.5f = (poison %.4f + bleed) / 60 = %.5f: the two add = %b",
                    lifeBefore - stacked.getLife(), stacked.getPoisonDamagePerSecond(), lastMana / SECOND,
                    Math.abs(lifeBefore - stacked.getLife() - lastMana / SECOND) < 1e-6)));
            then(1, () -> {
                FrameCapture.request("g11_poison_stacks");
                note(f("AC9 shot g11_poison_stacks: the rare Drowned %.0f px from the Shadow with %d poison stacks "
                                + "(%.3f/s) and a bleed: the green haze over its body (Monster.draw) and the green poison "
                                + "number left of the red bleed number (ZoneScene.POISON_TEXT, once a second); floating numbers "
                                + "%d", distance(stacked, player()), stacked.getPoisonStacks(),
                        stacked.getPoisonDamagePerSecond(), zone().getCombat().countDamageNumbers()));
            });
        }

        // AC9: a level 1 Drowned killed by poison alone: the hits leave it alive, the stacks kill it; the kill's
        // experience and flask charges are given once.
        private void killedByPoison() {
            then(1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> monster == stacked);
                victim = standing(PlayerCombat.ATTACK_REACH - 40, 2009, 1);
                victim.setMaximumLife(100);
                victim.refillLife();
                Player player = player();
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    Item flask = player.getEquipment().get(slot);
                    if (flask != null && flask.getKind() == Item.Kind.FLASK) {
                        flask.setCharges(0);
                    }
                }
                ZoneScene zone = zone();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forcePoisonRolls(true);
                for (int i = 0; i < 6; i++) {
                    zone.getCombat().strikeUseOnce(victim, skillOf(GemType.VIPER_STRIKE).computeStats(player),
                            GemType.VIPER_STRIKE.getTags());
                }
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forcePoisonRolls(null);
                experienceBefore = player.getExperience();
                chargesBefore = flaskCharges();
                note(f("AC9 a level 1 Drowned (life set to 100) struck six times, every hit poisoning: alive = %b, life "
                                + "%.2f, %d stacks, %.3f/s: it can only die of the poison now; experience %d, flask charges "
                                + "%.2f", !victim.isDead(), victim.getLife(), victim.getPoisonStacks(),
                        victim.getPoisonDamagePerSecond(), experienceBefore, chargesBefore));
            });
            // Checked a second after the death, so a second reward would show.
            thenWhen(() -> victim.isDead(), SECOND, () -> killedAt = updates);
            then(1, () -> {
                Player player = player();
                long gained = player.getExperience() - experienceBefore;
                double charges = flaskCharges() - chargesBefore;
                long expected = Math.round(Experience.forKill(victim.getExperience(), victim.getLevel(), player.getLevel()));
                note(f("AC9 the Drowned died of poison alone: dead = %b, poisoned now = %b; experience gained %d (one "
                                + "kill's Experience.forKill = %d: given once = %b); flask charges gained %.2f (one kill's "
                                + "FlaskCharges.forKill per flask %.2f x %d flasks = %.2f: given once = %b)", victim.isDead(),
                        victim.isPoisoned(), gained, expected, gained == expected, charges, FlaskCharges.forKill(victim),
                        flaskCount(), FlaskCharges.forKill(victim) * flaskCount(),
                        Math.abs(charges - FlaskCharges.forKill(victim) * flaskCount()) < 1e-6));
            });
        }

        private double flaskCharges() {
            double sum = 0;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                Item flask = player().getEquipment().get(slot);
                if (flask != null && flask.getKind() == Item.Kind.FLASK) {
                    sum += flask.getExactCharges();
                }
            }
            return sum;
        }

        private int flaskCount() {
            int count = 0;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                Item flask = player().getEquipment().get(slot);
                count += flask != null && flask.getKind() == Item.Kind.FLASK ? 1 : 0;
            }
            return count;
        }
    }

    // AC14: 300 updates of the Shadow using Viper Strike (the key held, Chance to Poison linked) at five standing
    // Drowned around him (life 100 000), each carrying two poison stacks from the start, the aim moving to the next
    // one every EVERY updates.
    static class ShadowFrameTime extends ShadowScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int sheetsBefore;
        private int shadowSheetsBefore;
        private int rollsBefore;
        private int mostStacks;
        private int fewestAtStart = Integer.MAX_VALUE;
        private int aimed;

        @Override
        protected String name() {
            return "g11_shadow_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(SHADOW_NAME, CharacterClass.SHADOW);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                GroundItem ground = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(ground);
                dagger = ground.item();
                viperGem = ItemGenerator.gem(GemType.VIPER_STRIKE);
                poisonGem = ItemGenerator.gem(GemType.CHANCE_TO_POISON);
                armDagger(true);
            });
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                for (int i = 0; i < 5; i++) {
                    // Each inside his reach, 72 degrees apart around him.
                    Monster drowned = standing(90, 2100 + i, 1, -90 + i * 72);
                    drowned.setMaximumLife(100000);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                // Two poison stacks on each from the start (they last 4 s).
                SkillStats stats = skillOf(GemType.VIPER_STRIKE).computeStats(player);
                zone.getCombat().forcePoisonRolls(true);
                for (Monster drowned : pack) {
                    zone.getCombat().hitOnce(drowned, stats);
                    zone.getCombat().hitOnce(drowned, stats);
                    fewestAtStart = Math.min(fewestAtStart, drowned.getPoisonStacks());
                }
                zone.getCombat().forcePoisonRolls(null);
                sheetsBefore = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                shadowSheetsBefore = shadowSheetsLoaded();
                rollsBefore = zone.getCombat().getLog().getStrikeRolls();
                StringBuilder distances = new StringBuilder();
                for (Monster drowned : pack) {
                    distances.append(distances.length() == 0 ? "" : ", ").append(Math.round(distance(drowned, player)));
                }
                note("AC14 setup: the Glass Shank with Viper Strike and Chance to Poison Support (\""
                        + skillOf(GemType.VIPER_STRIKE).describeSupports() + "\"), five standing Drowned (life 100 000) "
                        + "at " + distances + " px, each with at least two poison stacks (fewest " + fewestAtStart
                        + ": two or more = " + (fewestAtStart >= 2) + "); the key held, the aim on the next Drowned every "
                        + EVERY + " updates, mana filled each time. Sheets in memory before = " + sheetsBefore
                        + ", the Shadow's five loaded = " + shadowSheetsBefore);
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                ZoneScene zone = zone();
                pressKey(game, viperKey(), false);
                note(frameTimeSummary("AC14 " + RUN + " updates, the Shadow using Viper Strike (" + (zone.getCombat().getLog().getStrikeRolls()
                        - rollsBefore) + " strike hit rolls), five Drowned poisoned", frames));
                note(frameLimits("AC14", frames));
                note("AC14 peak poison stacks alive at once on the five: " + mostStacks + " (under 5 x 12 = 60 = "
                        + (mostStacks < 60) + ")");
                int sheetsAfter = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                note("AC14 sheets in memory: before " + sheetsBefore + ", after " + sheetsAfter + " (equal = "
                        + (sheetsBefore == sheetsAfter) + "); the Shadow's five loaded before " + shadowSheetsBefore
                        + ", after " + shadowSheetsLoaded() + " (equal = " + (shadowSheetsBefore == shadowSheetsLoaded())
                        + ")");
            });
        }

        private void step(int update) {
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
            }
            int stacks = 0;
            for (Monster drowned : pack) {
                stacks += drowned.getPoisonStacks();
            }
            mostStacks = Math.max(mostStacks, stacks);
            if (update % EVERY == 0) {
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(aimed++ % pack.size()));
                if (update == 0) {
                    pressKey(game, viperKey(), true);
                }
            }
            if (update == 150) {
                FrameCapture.request("g11_shadow_frame_time");
            }
        }

        private int shadowSheetsLoaded() {
            int loaded = 0;
            java.awt.Color light = zone().getInstance().getMap().getAmbient();
            for (String sheet : CharacterClass.SHADOW.getSheets()) {
                loaded += ActorSprite.isLoaded(ActorSprite.sheetKey(sheet, light)) ? 1 : 0;
            }
            return loaded;
        }
    }
}
