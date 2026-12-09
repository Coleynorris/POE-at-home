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
import Exile.combat.Defences;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.actors.HungryCorpse;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.actors.PassiveTree;
import Exile.ui.PassiveTreeScreen;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.items.Rarity;
import Exile.combat.Skill;
import Exile.combat.SkillStats;
import Exile.combat.SkillTag;
import Exile.items.SocketColour;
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

// The capture scenarios of spec 101-duelist-playable:
// Make the Duelist playable with her own sprites, Rusted Sword, Double Strike and Chance to Bleed Support.
public final class Spec101DuelistPlayable {
    private Spec101DuelistPlayable() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("g10_duelist_creation", DuelistCreation::new);
        registry.register("g10_duelist_strand", DuelistStrand::new);
        registry.register("g10_duelist_tree", DuelistTree::new);
        registry.register("g10_double_strike", G10DoubleStrike::new);
        registry.register("g10_duelist_frame_time", DuelistFrameTime::new);
    }

    // AC1, AC2: the creation screen with the Duelist picked and the name Maximus; a click on each greyed class
    // leaves him picked.
    static class DuelistCreation extends DuelistScript {
        @Override
        protected String name() {
            return "g10_duelist_creation";
        }

        @Override
        protected void script() {
            then(5, () -> note("scene = " + scene() + ", characters " + list() + " (empty temporary folder)"));
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> creation() != null, 2, () -> note("Create pressed: scene = " + scene() + ", picked at the start = "
                    + creation().getPicked().getDisplayName()));
            type(DUELIST_NAME);
            clickButton(() -> classButton(CharacterClass.DUELIST));
            then(1, () -> note("AC1 clicked the Duelist: picked = " + creation().getPicked().getDisplayName()));
            for (CharacterClass each : CharacterCreationScreen.ORDER) {
                if (CharacterCreationScreen.isSelectable(each)) {
                    continue;
                }
                clickButton(() -> classButton(each));
                then(1, () -> note("AC1 click on " + each.getDisplayName() + " (greyed = " + !classButton(each).isEnabled()
                        + "): picked after the click = " + creation().getPicked().getDisplayName() + " (Duelist kept = "
                        + (creation().getPicked() == CharacterClass.DUELIST) + ")"));
            }
            clickButton(() -> classButton(CharacterClass.DUELIST));
            then(10, () -> {
                FrameCapture.request("g10_duelist_creation");
                CharacterCreationScreen screen = creation();
                ClassTexts.Text text = ClassTexts.of(screen.getPicked());
                java.util.List<String> entries = new java.util.ArrayList<>();
                for (CharacterClass each : CharacterCreationScreen.ORDER) {
                    entries.add(each.getDisplayName() + (classButton(each).isEnabled() ? " (selectable)" : " (greyed)"));
                }
                note("AC1 shot g10_duelist_creation: picked " + screen.getPicked().getDisplayName() + " (framed in gold), "
                        + "name field \"" + screen.getNameField().getText() + "\", Create enabled = "
                        + screen.getCreateButton().isEnabled() + "; entries " + entries);
                java.util.List<String> lines = screen.getDescription().getLines();
                note("AC1 traits \"" + text.traits() + "\" (T:characters r4 TraitDescription \"Traits: Strength, "
                        + "Dexterity\": " + text.traits().equals("Traits: Strength, Dexterity") + "), attributes \""
                        + text.attributes() + "\" (\"Strength 23, Dexterity 23, Intelligence 14\": "
                        + text.attributes().equals("Strength 23, Dexterity 23, Intelligence 14") + "); description lines "
                        + lines + " (T:characters r4 Description, table row " + text.tableRow() + "; starts \"You were born "
                        + "to be swift and strong.\" = " + (!lines.isEmpty() && lines.get(0).startsWith(
                        "You were born to be swift and strong.")) + ")");
                java.awt.Rectangle sprite = screen.spriteBox();
                note("AC1 sprite beside the panel: " + CharacterClass.DUELIST.getIdleSheet() + " (the Duelist's own idle "
                        + "sheet, rendered from art/models/characters/" + CharacterClass.DUELIST.getModelFolder()
                        + "/swordsman.sm), box " + box(sprite) + ", left of the info panel (x "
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

    // AC3-AC6, AC10, AC11: a new Duelist on the Strand through the real start: his start, his bag, his sheets, the
    // corpse's gem, the chest's gem, Double Strike's tooltip, the sword with both gems socketed; his texts, his save,
    // and a new Marauder's, Witch's and Ranger's start values.
    static class DuelistStrand extends DuelistScript {
        // The bag cells the two gems are put in for their tooltips (open cells right of the scrolls).
        private static final int GEM_COLUMN = 8;
        private static final int GEM_ROW = 2;
        private GroundItem ground;
        private Container chest;

        @Override
        protected String name() {
            return "g10_duelist_strand";
        }

        @Override
        protected void script() {
            createCharacter(DUELIST_NAME, CharacterClass.DUELIST);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            then(4, this::noteStart);
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(6, () -> {
                FrameCapture.request("g10_duelist_strand_inventory");
                Player player = player();
                note("AC3 shot g10_duelist_strand_inventory: inventory open = " + zone().isInventoryOpen() + "; equipment "
                        + kitEquipment(player) + "; bag " + kitBag(player) + "; gems anywhere = " + gemsAnywhere(player));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(1, this::sheets);
            // The sword picked up by a click on its label (the real click path).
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
            // The sword into the weapon slot, as a player does before the exile (he dies once the player is armed).
            thenWhen(() -> inBag(ground.item()), 2, () -> {
                Player player = player();
                sword = ground.item();
                note("AC3 the sword was picked up by its label: in the bag = true, " + kitSockets(sword));
                player.getInventory().remove(sword);
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, sword);
                player.refreshSkills();
                note("AC3 with the Rusted Sword (" + sword.getBase() + ", weapon class " + player.getWeaponClass()
                        + ") the Duelist shows " + kitAttack(player) + " (T:weapontypes r119 OneHandSword1: DamageMin 4, "
                        + "DamageMax 9, Speed 645 ms, Critical 500, RangeMax 11)");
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
                note("AC10 the Dying Exile's speech to the Duelist (the sword in his hand): key " + key + " (T:npctalk "
                        + "r175, text T:npctextaudio r154), class of the text = " + (NpcTalk.get().classOf(key) == null
                        ? "every class (the row's Characters list is empty)" : NpcTalk.get().classOf(key))
                        + "; shown text equals the table row = " + speech.getText().equals(NpcTalk.get().text(key))
                        + "; first line \"" + speech.getLines().getLine(1) + "\"; says \"Marauder\" = "
                        + speech.getText().contains("Marauder") + "; DyingExileScene.speechFor(" + bare + ", Duelist) "
                        + "equals T:npctextaudio r156 = " + DyingExileScene.speechFor(bare, CharacterClass.DUELIST)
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
                FrameCapture.request("g10_duelist_gem");
                GroundItem gem = zone().getExileScene().getGem();
                note(f("AC5 shot g10_duelist_gem: the corpse dropped \"%s\" (%s, T:characters r4 StartSkillGem %d -> "
                                + "T:skillgems r18 SkillGemDoubleStrike) at (%.0f, %.0f), %.0f px from the player, on the "
                                + "screen at (%d, %d)", gem.item().getName(), gem.item().getBase().getGem(),
                        ClassStartItems.rowsOf(CharacterClass.DUELIST).skillGemRow(), gem.x(), gem.y(),
                        Math.hypot(gem.x() - player().getFeetX(), gem.y() - player().getFeetY()),
                        zone().getCamera().toScreenX(gem.x()), zone().getCamera().toScreenY(gem.y())));
            });
            // The gem into the bag, then the Large Chest.
            then(1, () -> {
                GroundItem gem = zone().getExileScene().getGem();
                zone().getInstance().removeGroundItemNow(gem);
                strikeGem = gem.item();
                player().getInventory().add(strikeGem);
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
                FrameCapture.request("g10_duelist_chest");
                java.util.List<String> lying = new java.util.ArrayList<>();
                for (GroundItem item : zone().getInstance().getGroundItems()) {
                    if (Math.hypot(item.x() - chest.getFootX(), item.y() - chest.getFootY()) < 200) {
                        lying.add(item.item().getName());
                    }
                }
                note("AC5 shot g10_duelist_chest: the Large Chest opened by a click (state " + chest.getState() + "), items "
                        + "dropped = " + chest.getItemsDropped() + ", on the ground by it " + lying + " (T:characters r4 "
                        + "StartSupportGem " + ClassStartItems.rowsOf(CharacterClass.DUELIST).supportGemRow()
                        + " -> T:skillgems r329 SupportGemChanceToBleed)");
                note("AC5 gems dropped: the Duelist's corpse " + DyingExileScene.startGem(CharacterClass.DUELIST)
                        + ", chest " + Container.startSupportGem(CharacterClass.DUELIST) + "; a new Marauder's corpse "
                        + DyingExileScene.startGem(CharacterClass.MARAUDER) + ", chest "
                        + Container.startSupportGem(CharacterClass.MARAUDER) + "; a new Witch's corpse "
                        + DyingExileScene.startGem(CharacterClass.WITCH) + ", chest "
                        + Container.startSupportGem(CharacterClass.WITCH) + "; a new Ranger's corpse "
                        + DyingExileScene.startGem(CharacterClass.RANGER) + ", chest "
                        + Container.startSupportGem(CharacterClass.RANGER) + ": the other three unchanged = "
                        + (DyingExileScene.startGem(CharacterClass.MARAUDER) == GemType.HEAVY_STRIKE
                        && Container.startSupportGem(CharacterClass.MARAUDER) == GemType.RUTHLESS
                        && DyingExileScene.startGem(CharacterClass.WITCH) == GemType.FIREBALL
                        && Container.startSupportGem(CharacterClass.WITCH) == GemType.ARCANE_SURGE
                        && DyingExileScene.startGem(CharacterClass.RANGER) == GemType.BURNING_ARROW
                        && Container.startSupportGem(CharacterClass.RANGER) == GemType.MOMENTUM));
            });
            // Chance to Bleed picked up; both gems put side by side in the bag, the inventory opened on them.
            then(1, () -> {
                Player player = player();
                for (GroundItem item : new java.util.ArrayList<>(zone().getInstance().getGroundItems())) {
                    if (item.item().getBase().getGem() == GemType.CHANCE_TO_BLEED) {
                        zone().getInstance().removeGroundItemNow(item);
                        bleedGem = item.item();
                    }
                }
                player.getInventory().remove(strikeGem);
                boolean placed = player.getInventory().place(strikeGem, GEM_COLUMN, GEM_ROW)
                        && player.getInventory().place(bleedGem, GEM_COLUMN + 1, GEM_ROW);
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
            then(4, this::doubleStrikeTooltip);
            // Double Strike and Chance to Bleed in the worn sword's two linked sockets.
            then(1, () -> {
                Player player = player();
                player.getInventory().remove(strikeGem);
                player.getInventory().remove(bleedGem);
                sword.getSockets().get(0).setGem(strikeGem);
                sword.getSockets().get(1).setGem(bleedGem);
                player.refreshSkills();
                game.getMouse().placeAt(INVENTORY_MOUSE.x, INVENTORY_MOUSE.y);
                Skill skill = skillOf(GemType.DOUBLE_STRIKE);
                SkillStats stats = skill == null ? null : skill.computeStats(player);
                note(f("AC6 Double Strike and Chance to Bleed socketed in the Rusted Sword: %s; the link accepted = %b "
                                + "(supports \"%s\"); mana cost with the support %.2f (7 x %d%% = 8.4: equal = %b), shown \"%s\" "
                                + "(8 = %b: SkillStats.costText rounds it, the rule Ruthless's 7 x 1.2 = 8.4 follows; "
                                + "T:grantedeffectsperlevel r48564 CostMultiplier 120)", kitSockets(sword),
                        skill != null && skill.hasSupport(GemType.CHANCE_TO_BLEED),
                        skill == null ? "none" : skill.describeSupports(), stats == null ? 0 : stats.manaCost,
                        GemType.CHANCE_TO_BLEED.getCostMultiplier(), stats != null && Math.abs(stats.manaCost - 8.4) < 1e-9,
                        stats == null ? "-" : stats.costText(), stats != null && stats.shownManaCost() == 8));
            });
            then(3, () -> FrameCapture.request("g10_duelist_sockets"));
            then(1, () -> note("AC6 shot g10_duelist_sockets: the inventory open with the Rusted Sword in the weapon slot, "
                    + "Double Strike (green) and Chance to Bleed Support (red) in its linked sockets"));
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
                note("AC10 strings checked (character panel class line and rows, journal list and text, title list row): "
                        + checked + "; any says \"Marauder\" = " + marauder);
                zone().getCharacterPanel().toggle();
                zone().getJournalPanel().toggle();
            });
            then(2, this::save);
            then(1, () -> {
                compare(CharacterClass.MARAUDER, "class Marauder, base life 38, base mana 34, maximum life 66, maximum "
                        + "mana 47, attributes 32/14/14, ground weapon Driftwood Club (R-R), drop gems Heavy Strike and "
                        + "Ruthless Support, sheets poe/marauder/marauder_idle_unarmed...", "spec 019 / 083 / 099");
                compare(CharacterClass.WITCH, "class Witch, base life 38, base mana 34, maximum life 57, maximum mana 56, "
                        + "attributes 14/14/32, ground weapon Driftwood Wand (B-B), drop gems Fireball and Arcane Surge "
                        + "Support, sheets poe/witch/witch_idle_unarmed...", "spec 083 / 099");
                compare(CharacterClass.RANGER, "class Ranger, base life 38, base mana 34, maximum life 57, maximum mana 47, "
                        + "attributes 14/32/14, ground weapon Crude Bow (G-G), drop gems Burning Arrow and Momentum "
                        + "Support, sheets poe/ranger/ranger_idle_unarmed...", "spec 099");
                otherSkills();
            });
        }

        private void noteStart() {
            FrameCapture.request("g10_duelist_strand_start");
            Player player = player();
            CharacterClass.Row row = CharacterClass.DUELIST.getRow();
            Stats stats = player.getStats();
            CharacterClass duelist = player.getCharacterClass();
            boolean equal = duelist.getBaseLife() == row.life() && duelist.getBaseMana() == row.mana()
                    && stats.getInt(Stat.STRENGTH) == row.strength() && stats.getInt(Stat.DEXTERITY) == row.dexterity()
                    && stats.getInt(Stat.INTELLIGENCE) == row.intelligence();
            boolean table = row.life() == 38 && row.mana() == 34 && row.strength() == 23 && row.dexterity() == 23
                    && row.intelligence() == 14;
            note("AC3 shot g10_duelist_strand_start: class " + duelist.getDisplayName() + ", name " + player.getName()
                    + ", base life " + duelist.getBaseLife() + ", base mana " + duelist.getBaseMana() + ", Strength "
                    + stats.getInt(Stat.STRENGTH) + ", Dexterity " + stats.getInt(Stat.DEXTERITY) + ", Intelligence "
                    + stats.getInt(Stat.INTELLIGENCE) + " (character_classes.txt " + row.life() + "/" + row.mana() + "/"
                    + row.strength() + "/" + row.dexterity() + "/" + row.intelligence() + " = T:characters r4 BaseMaxLife "
                    + "38, BaseMaxMana 34, 23/23/14: " + table + "; equal = " + equal + "). Maximum life "
                    + player.getMaximumLife() + " and mana " + player.getMaximumMana() + " on the globes: the base plus the "
                    + "level 1 life and mana per level and the attributes' bonuses, as for the other classes");
            note("AC3 bare hands " + kitAttack(player) + " (T:characters r4 MinDamage 2, MaxDamage 6, WeaponSpeed 833 ms; "
                    + "character_classes.txt " + row.minDamage() + "-" + row.maxDamage() + " at " + row.attackTimeMillis()
                    + " ms; equal = " + (player.getAttackMinDamage() == 2 && player.getAttackMaxDamage() == 6
                    && player.getAttackTimeMillis() == 833) + "); weapon slot "
                    + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null ? "empty" : "FULL  <-- WRONG")
                    + "; sprite sheets " + java.util.Arrays.toString(player.getCharacterClass().getSheets()));
            for (GroundItem item : zone().getInstance().getGroundItems()) {
                note(f("AC3 on the ground: \"%s\" (%s), %.0f px from the player (within 300 = %b), %s (one green and one "
                                + "red, linked: the project's fixed sockets, the colours of Double Strike and Chance to Bleed; "
                                + "random in the game)", item.item().getName(), item.item().getBase(),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()) <= 300, kitSockets(item.item())));
            }
        }

        // AC4: each sheet's numbers, the height against the Marauder's, and the picture of them.
        private void sheets() {
            String[] duelist = CharacterClass.DUELIST.getSheets();
            String[] marauder = CharacterClass.MARAUDER.getSheets();
            String[] clips = {"idle_relaxed_unarmed (idle_unarmed is in rig.ast too, but it is the crouched combat "
                    + "stance; the relaxed standing idle is used, as for the Witch and the Ranger: the one fallback)",
                    "run_unarmed", "attack1_unarmed", "flinch_unarmed", "death"};
            note("AC4 the Duelist's sheets were rendered from art/models/characters/"
                    + CharacterClass.DUELIST.getModelFolder() + "/swordsman.sm (its smd rig_92e4094f.smd, 10 parts, one of "
                    + "each: arms, body, feet, forearms, hair, hands, head, lower legs, neck, upper legs; rigwald.sm and "
                    + "masterstrdex.sm not used), texture colour.dds (the one swordsman.sm's material "
                    + "colourcnormalnspeculars.mat names), animations of swordsman/rig.ast (read with ast_tracks.py), "
                    + "make_sprites.py --step 3 --elevation 45 --pixels-per-metre 80, trim_sheet.py; the run sheet plays 3 "
                    + "updates per frame as the other classes'");
            for (int i = 0; i < duelist.length; i++) {
                java.util.Properties settings = GameFiles.readProperties(duelist[i] + ".properties");
                int frames = GameFiles.number(settings, "frameCount");
                note("AC4 " + sheetSettings(duelist[i]) + "; animation " + clips[i] + "; facing DOWN frame 0: figure "
                        + figureHeight(duelist[i], 0, 0) + " px tall, lowest pixel " + lowestBelowFeet(duelist[i], 0, 0)
                        + " px below the feet line; last frame: " + figureHeight(duelist[i], 0, frames - 1) + " px tall");
            }
            int duelistHeight = figureHeight(duelist[0], 0, 0);
            int marauderHeight = figureHeight(marauder[0], 0, 0);
            double ratio = duelistHeight / (double) marauderHeight;
            int duelistRun = tallestFigure(duelist[1]);
            int marauderRun = tallestFigure(marauder[1]);
            note(f("AC4 duelist_vs_marauder_height_ratio = %.3f (idle, facing DOWN, frame 0: figure %d px against %d px, "
                            + "top above the feet line); between 0.85 and 1.15 = %b. Same action check: run sheets, tallest "
                            + "figure facing DOWN %d px against %d px = %.3f. The models: swordsman.sm bbox height 191.5 units "
                            + "(-191.459 to 0.075), warrior.sm 190.5 (= %.3f)", ratio, duelistHeight, marauderHeight,
                    ratio >= 0.85 && ratio <= 1.15, duelistRun, marauderRun, duelistRun / (double) marauderRun,
                    191.534 / 190.53));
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
                drawFrame(g, duelist[0], facing.ordinal(), 0, facing.ordinal() * cell, 20, cell, "idle " + facing);
            }
            int x = 0;
            String[] labels = {"run", "attack", "flinch", "death"};
            for (int i = 1; i < duelist.length; i++) {
                int frames = GameFiles.number(GameFiles.readProperties(duelist[i] + ".properties"), "frameCount");
                for (int column : new int[]{0, frames / 2, frames - 1}) {
                    drawFrame(g, duelist[i], 0, column, x, cell + 40, cell, labels[i - 1] + " " + column + "/" + frames);
                    x += cell;
                }
            }
            g.dispose();
            FrameCapture.save("g10_duelist_sheets", picture);
            note("AC4 g10_duelist_sheets.png: top row the idle sheet's eight facings (frame 0), bottom row run, attack, "
                    + "flinch and death facing DOWN (first, middle and last frame); the red line is each sheet's feet line");
        }

        private void doubleStrikeTooltip() {
            FrameCapture.request("g10_duelist_tooltip");
            Player player = player();
            GemType type = GemType.DOUBLE_STRIKE;
            java.util.List<String> lines = ItemTooltip.textOf(strikeGem, player);
            note("AC6 shot g10_duelist_tooltip: mouse on the gem = " + (zone().getInventoryPanel()
                    .itemAt(game.getMouse().getX(), game.getMouse().getY()) == strikeGem) + "; tooltip lines " + lines
                    + "; red lines " + ItemTooltip.warningsOf(strikeGem, player));
            note("AC6 Double Strike level 1: name \"" + type.getDisplayName() + "\" (T:baseitemtypes r1662 Name), colour "
                    + type.getColour() + " (T:skillgems r18 GemColour 2, Dexterity 100%), tag line \"" + type.tagLine()
                    + "\" (T:gemeffects r42 GemTags attack, melee, strike, physical)");
            note("AC6 mana cost " + type.getManaCost(1) + " (T:grantedeffectsperlevel r3103 CostAmounts [7]: equal = "
                    + (type.getManaCost(1) == 7) + "; tooltip line \"Cost: 7 Mana\" shown = " + lines.contains("Cost: 7 Mana")
                    + "); attack speed " + (int) type.getAttackSpeedChange(1) + "% (r3103 AttackSpeedMultiplier -20: equal = "
                    + (type.getAttackSpeedChange(1) == -20) + "; line \"20% less Attack Speed\" shown = "
                    + lines.contains("20% less Attack Speed") + "); player level " + type.getPlayerLevelFor(1)
                    + " (r3103 PlayerLevelReq 1: equal = " + (type.getPlayerLevelFor(1) == 1) + ")");
            note("AC6 chance to bleed " + GemType.DOUBLE_STRIKE_BLEED_CHANCE + "% (T:grantedeffectstatsets r280 "
                    + "bleed_on_hit_with_attacks_% = 25: equal = " + (GemType.DOUBLE_STRIKE_BLEED_CHANCE == 25)
                    + "; line \"25% chance to cause Bleeding\" shown = " + lines.contains("25% chance to cause Bleeding")
                    + ", the game's text of the stat in skill_stat_descriptions.csd); additional hits "
                    + GemType.DOUBLE_STRIKE_ADDITIONAL_HITS + " (r280 base_skill_number_of_additional_hits = 1: equal = "
                    + (GemType.DOUBLE_STRIKE_ADDITIONAL_HITS == 1) + "; no stat text in the game: no line); description \""
                    + type.getDescription() + "\" (T:activeskills r29: equal = "
                    + "Performs two fast strikes with a melee weapon.".equals(type.getDescription()) + ", shown = "
                    + lines.contains("Performs two fast strikes with a melee weapon.") + ")");
            note(f("AC6 damage line \"Attack Damage: %.1f%% of Base\" (T:grantedeffectstatsetsperlevel r3081 BaseMultiplier "
                            + "4380 read as 100%% + 43.8%%, unverified: equal = %b); gem levels 1-6 PlayerLevelReq "
                            + "%d/%d/%d/%d/%d/%d, mana %d/%d/%d/%d/%d/%d (r3103-r3108: 1/2/4/7/11/16, 7/7/7/7/8/8)",
                    type.getEffectiveness(1), type.getEffectiveness(1) == 143.8, type.getPlayerLevelFor(1),
                    type.getPlayerLevelFor(2), type.getPlayerLevelFor(3), type.getPlayerLevelFor(4),
                    type.getPlayerLevelFor(5), type.getPlayerLevelFor(6), type.getManaCost(1), type.getManaCost(2),
                    type.getManaCost(3), type.getManaCost(4), type.getManaCost(5), type.getManaCost(6)));
        }

        private void save() {
            CharacterSave.Written written = game.saveCharacter("g10 check");
            java.nio.file.Path file = game.getCharacters().fileOf(DUELIST_NAME);
            CharacterList list = new CharacterList(folder);
            CharacterList.Entry entry = list.find(DUELIST_NAME);
            String text = read(file);
            try {
                CharacterSave.Loaded loaded = CharacterSave.read(text);
                note("AC10 the Duelist saved = " + (written != null) + " (" + file.getFileName() + ", \"class\": \""
                        + player().getCharacterClass().getDisplayName() + "\"); the list read again shows \""
                        + (entry == null ? "nothing" : entry.describe()) + "\" (= \"Level 1 Duelist\": "
                        + (entry != null && entry.describe().equals("Level 1 Duelist")) + "); the file loaded: class "
                        + loaded.player().getCharacterClass().getDisplayName() + ", sheets "
                        + java.util.Arrays.toString(loaded.player().getCharacterClass().getSheets()));
            } catch (CharacterSave.BadFile e) {
                note("AC10 the saved file could not be read back: " + e.getMessage() + "  <-- WRONG");
            }
        }
    }

    // AC9: the Duelist's passive tree, opened with P on his start, then zoomed out on the whole tree; every class's
    // start.
    static class DuelistTree extends DuelistScript {
        @Override
        protected String name() {
            return "g10_duelist_tree";
        }

        @Override
        protected void script() {
            createCharacter(DUELIST_NAME, CharacterClass.DUELIST);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(1, 1);
                java.util.Set<Integer> ids = new java.util.HashSet<>();
                for (String[] row : WitchTree.TABLE) {
                    CharacterClass each = CharacterClass.valueOf(row[0]);
                    PassiveTree.Node node = PassiveTree.get().getStart(each);
                    ids.add(node.getId());
                    note(f("AC9 %s: start node %d \"%s\" at (%.1f, %.1f); T:passiveskills %s PassiveSkillGraphId %s: id "
                                    + "matches = %b", each, node.getId(), node.getName(), node.getX(), node.getY(), row[3],
                            row[1], String.valueOf(node.getId()).equals(row[1])));
                }
                note("AC9 seven classes, " + ids.size() + " start nodes: distinct = " + (ids.size() == 7));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
            then(10, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree.Node start = player().getPassives().getStart();
                java.awt.Point at = tree.screenPoint(start);
                int centreX = Engine.Config.GAME_WIDTH / 2;
                int centreY = Engine.Config.GAME_HEIGHT / 2;
                FrameCapture.request("g10_duelist_tree");
                note(f("AC9 shot g10_duelist_tree: the tree opened with P: open = %b, zoom %.2f; the Duelist's start %d "
                                + "(%s) drawn at screen (%d, %d), the screen centre (%d, %d): within 2 px = %b; medallion piece "
                                + "StartNode_strdex (resources/poe/ui/tree, PassiveTreeScreen: DUELIST -> strdex); bubbles "
                                + "drawn %s on node %s (23, 23, 14 = %b)", tree.isOpen(), tree.getZoom(), start.getId(),
                        start.getName(), at.x, at.y, centreX, centreY,
                        Math.abs(at.x - centreX) <= 2 && Math.abs(at.y - centreY) <= 2,
                        java.util.Arrays.toString(tree.getLastBubbles()), tree.getLastBubbleNode() == null ? "none"
                                : tree.getLastBubbleNode().getId(), java.util.Arrays.equals(tree.getLastBubbles(),
                                new int[]{23, 23, 14})));
            });
            then(1, () -> {
                PassiveTree all = PassiveTree.get();
                zone().getTreeScreen().showAt(0, (all.getMinX() + all.getMaxX()) / 2, (all.getMinY() + all.getMaxY()) / 2);
            });
            then(5, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree all = PassiveTree.get();
                PassiveTree.Node start = player().getPassives().getStart();
                PassiveTree.Node marauder = all.getStart(CharacterClass.MARAUDER);
                PassiveTree.Node ranger = all.getStart(CharacterClass.RANGER);
                java.awt.Point at = tree.screenPoint(start);
                FrameCapture.request("g10_duelist_tree_zoomed_out");
                boolean lowest = true;
                for (CharacterClass each : CharacterClass.values()) {
                    lowest &= all.getStart(each).getY() <= start.getY();
                }
                note(f("AC9 shot g10_duelist_tree_zoomed_out: zoomed out (%.2f) on the middle of the tree; the Duelist's "
                                + "start at screen (%d, %d): its x %.0f is %.0f%% of the way from the tree's left to its right "
                                + "and its y %.0f %.0f%% from the top to the bottom; the lowest of the seven starts = %b, "
                                + "between the Marauder's x %.0f and the Ranger's x %.0f = %b (bottom, between them); bubbles %s",
                        tree.getZoom(), at.x, at.y, start.getX(),
                        100 * (start.getX() - all.getMinX()) / (all.getMaxX() - all.getMinX()), start.getY(),
                        100 * (start.getY() - all.getMinY()) / (all.getMaxY() - all.getMinY()), lowest, marauder.getX(),
                        ranger.getX(), start.getX() > Math.min(marauder.getX(), ranger.getX())
                                && start.getX() < Math.max(marauder.getX(), ranger.getX()),
                        java.util.Arrays.toString(tree.getLastBubbles())));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
        }
    }

    // AC7, AC8: Double Strike in use. A new Duelist on the Strand: first the gem in a green socket of gloves he
    // wears and no weapon (the rule's line), then the beach's sword with the gem (and Chance to Bleed) at a Drowned
    // 40 px inside his reach; 1 000 uses simulated through the strike's hit path; one bleed followed.
    static class G10DoubleStrike extends DuelistScript {
        private static final int SIMULATED = 1000;
        private static final int FOLLOW = 5 * SECOND;
        private static final int WEAKER_AT = 2 * SECOND;
        private Item gloves;
        private Monster target;
        private final double[] mana = new double[2];
        private int ticks;
        private boolean tracking;
        private boolean picture;
        private int pressTick;
        private int attackStart;
        private int attackEnd;
        private int firstStrikeTick;
        private int strikeMark;
        private double lastMana;
        private double manaSpent;
        private int rollsBefore;
        private double lifeBefore;
        // AC8: the bleed followed.
        private Monster rare;
        private double strongest;
        private double lifeAfterHit;
        private double weakerTaken;
        private int lastBleeding;

        @Override
        protected String name() {
            return "g10_double_strike";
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
            if (picture && firstStrikeTick >= 0 && ticks == firstStrikeTick + 5) {
                // Mid-attack, between the two strikes: the first one's number up, the swing still playing.
                FrameCapture.request("g10_double_strike_shot");
                note(f("AC7 shot g10_double_strike_shot: %d updates after the first strike (the second comes %d after "
                                + "it), state %s, sheet frame %d of %d; the Drowned %.0f px away (reach %.0f: 40 inside = %b), "
                                + "life %.1f of %.1f, floating numbers %d", ticks - firstStrikeTick,
                        PlayerCombat.strikeGapUpdates(), player.getState(),
                        player.getSprite(Creature.State.ATTACK).getCurrentFrame(),
                        player.getSprite(Creature.State.ATTACK).getFrameCount(), distance(target, player),
                        PlayerCombat.ATTACK_REACH, Math.abs(distance(target, player) - (PlayerCombat.ATTACK_REACH - 40)) < 1,
                        target.getLife(), target.getMaximumLife(), zone().getCombat().countDamageNumbers()));
                picture = false;
            }
        }

        @Override
        protected void script() {
            createCharacter(DUELIST_NAME, CharacterClass.DUELIST);
            thenWhen(() -> inArea(STRAND, 60), 10, this::setUp);
            unarmed();
            then(1, () -> {
                gloves.getSockets().get(0).setGem(null);
                player().getEquipment().unequip(EquipmentSlot.GLOVES);
                armSword(false);
                picture = true;
                Player player = player();
                note(f("AC7 the Rusted Sword equipped (weapon class %s, %s), Double Strike alone in its first socket: "
                                + "skill %s (supports \"%s\") on key %s; the Drowned %.0f px away", player.getWeaponClass(),
                        kitAttack(player), skillOf(GemType.DOUBLE_STRIKE).getType().getDisplayName(),
                        skillOf(GemType.DOUBLE_STRIKE).describeSupports(),
                        player.getSkillBar().getKeyName(slotOf(GemType.DOUBLE_STRIKE)), distance(target, player)));
            });
            use("without the support", 7);
            then(1, () -> armSword(true));
            use("with Chance to Bleed", 8.4);
            then(1, this::simulated);
            followBleed();
            then(SECOND, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
        }

        // The beach's sword into the bag; Double Strike in the one green socket of gloves he wears (a skill comes from
        // a worn item's socket), so he has the skill with no weapon; a standing Drowned 40 px inside his reach.
        private void setUp() {
            ZoneScene zone = zone();
            Player player = player();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            GroundItem ground = zone.getInstance().getGroundItems().get(0);
            zone.getInstance().removeGroundItemNow(ground);
            sword = ground.item();
            player.getInventory().add(sword);
            strikeGem = ItemGenerator.gem(GemType.DOUBLE_STRIKE);
            bleedGem = ItemGenerator.gem(GemType.CHANCE_TO_BLEED);
            gloves = new Item(ItemBase.RAWHIDE_GLOVES);
            gloves.setSockets(java.util.List.of(SocketColour.GREEN), new boolean[0]);
            gloves.getSockets().get(0).setGem(strikeGem);
            // Worn without their level 3 requirement (test set-up; the gloves only carry the socket).
            player.getEquipment().equipUnchecked(EquipmentSlot.GLOVES, gloves);
            player.refreshSkills();
            game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
            target = standing(PlayerCombat.ATTACK_REACH - 40, 2001, 1);
            target.setMaximumLife(100000);
            target.refillLife();
            game.getMouse().placeAt(AWAY.x, AWAY.y);
            note(f("setup: the beach's %s (%s, sockets %s) picked up into the bag (weapon slot empty = %b, weapon class "
                            + "%s); Double Strike (level %d) in the one green socket of Rawhide Gloves he wears (put on by "
                            + "code without their level 3 requirement) (skill on key %s: %b, gem enabled = %b); a standing "
                            + "Drowned (life 100 000) %.0f px away, the strike's reach being %.0f px",
                    sword.getName(), sword.getBase(), sockets(sword),
                    player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null, player.getWeaponClass(),
                    strikeGem.getGemLevel(), player.getSkillBar().getKeyName(slotOf(GemType.DOUBLE_STRIKE)),
                    skillOf(GemType.DOUBLE_STRIKE) != null, player.isGemEnabled(strikeGem), distance(target, player),
                    PlayerCombat.ATTACK_REACH));
        }

        // AC7: the key with no weapon.
        private void unarmed() {
            then(3, () -> {
                Player player = player();
                aimAt(target);
                player.setManaForTesting(player.getMaximumMana());
                mana[0] = player.getMana();
                rollsBefore = zone().getCombat().getLog().getStrikeRolls();
                lifeBefore = target.getLife();
                pressKey(game, strikeKey(), true);
            });
            then(2, () -> pressKey(game, strikeKey(), false));
            then(1, () -> FrameCapture.request("g10_double_strike_unarmed"));
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                String line = zone.getClosedLine();
                note(f("AC7 shot g10_double_strike_unarmed: no weapon (weapon class %s), Double Strike's key pressed with "
                                + "a Drowned %.0f px away: middle line \"%s\" (\"Requires a Melee Weapon\" = %b; built by "
                                + "GemType.requiresLine from T:activeskills r29 WeaponRestriction_ItemClassesKeys, 13 melee "
                                + "classes and no Unarmed, the path of Burning Arrow's \"%s\"); mana before %.2f, after %.2f "
                                + "(equal = %b); hit rolls %d, the Drowned's life %.1f -> %.1f (no hit = %b); attacking = %b",
                        player.getWeaponClass(), distance(target, player), line, "Requires a Melee Weapon".equals(line),
                        GemType.REQUIRES_BOW, mana[0], player.getMana(), mana[0] == player.getMana(),
                        zone.getCombat().getLog().getStrikeRolls() - rollsBefore, lifeBefore, target.getLife(), target.getLife() == lifeBefore,
                        player.getState() == Creature.State.ATTACK));
                note("AC7 the rule for the other skills unchanged: Heavy Strike unarmed -> "
                        + GemType.HEAVY_STRIKE.unmetWeaponLine(player) + ", Burning Arrow -> "
                        + GemType.BURNING_ARROW.unmetWeaponLine(player) + "; Double Strike allows One Hand Sword = "
                        + GemType.DOUBLE_STRIKE.allowsWeaponClass("One Hand Sword") + ", Bow = "
                        + GemType.DOUBLE_STRIKE.allowsWeaponClass("Bow") + ", Wand = "
                        + GemType.DOUBLE_STRIKE.allowsWeaponClass("Wand") + ", Unarmed = "
                        + GemType.DOUBLE_STRIKE.allowsWeaponClass(Player.UNARMED_CLASS));
            });
        }

        // AC7: one use of the key followed: the key pressed with mana full once he stands, let go once the swing
        // starts; the update of each strike, the swing's length, the mana spent and the hit rolls.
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
                // The first strike of this use is the first one listed that is not the last use's.
                java.util.List<Integer> strikes = zone().getCombat().getLog().getLastUseStrikeUpdates();
                strikeMark = strikes.isEmpty() ? -1 : strikes.get(0);
                pressTick = ticks;
                tracking = true;
                pressKey(game, strikeKey(), true);
            });
            thenWhen(() -> attackStart >= 0, 1, () -> pressKey(game, strikeKey(), false));
            thenWhen(() -> attackEnd >= 0, 1, () -> {
                tracking = false;
                Player player = player();
                SkillStats stats = zone().getCombat().getLastUseStats();
                mana[1] = player.getMana();
                java.util.List<Integer> strikes = zone().getCombat().getLog().getLastUseStrikeUpdates();
                int gap = strikes.size() < 2 ? -1 : strikes.get(1) - strikes.get(0);
                double measured = (attackEnd - attackStart) * 1000.0 / SECOND;
                double attackTime = 1000 / stats.usesPerSecond;
                note(f("AC7 one use %s: mana %.2f before the press, %.2f after the swing (regeneration during it); "
                                + "spent in the update the swing started %.3f (its drop plus that update's regeneration); "
                                + "the use's cost %.2f = %.1f: %b; shown \"%s\", the amount Player.useSkill pays "
                                + "(shownManaCost, the project's rule): spent = shown %b",
                        label, mana[0], mana[1], manaSpent, stats.manaCost, cost,
                        Math.abs(stats.manaCost - cost) < 1e-9, stats.costText(),
                        Math.abs(manaSpent - stats.shownManaCost()) < 0.01));
                note(f("AC7 attack time %s: 1000 / uses per second = %.1f ms; the swing played %d updates = %.1f ms; "
                                + "645 / (1 - 0.20) = 806.25 (T:weapontypes r119 Speed 645, T:grantedeffectsperlevel r3103 "
                                + "AttackSpeedMultiplier -20): within 20 ms of 806 = %b", label, attackTime,
                        attackEnd - attackStart, measured, Math.abs(attackTime - 806.25) <= 20
                                && Math.abs(measured - 806.25) <= 20));
                note(f("AC7 strikes %s: at zone updates %s (%d strikes), the first %d updates after the swing began (the "
                                + "swing's hit moment, half of it), the second %d updates after the first = %.1f ms (150 +- 33 = "
                                + "%b); hit rolls during the use %d (exactly two = %b)", label, strikes, strikes.size(),
                        firstStrikeTick - attackStart, gap, gap * 1000.0 / SECOND, gap >= 0
                                && Math.abs(gap * 1000.0 / SECOND - 150) <= 33, zone().getCombat().getLog().getStrikeRolls() - rollsBefore,
                        zone().getCombat().getLog().getStrikeRolls() - rollsBefore == 2));
            });
        }

        // AC8: 1 000 uses through the strike's hit path (ZoneScene.strikeUseOnce: each hit's evasion roll, damage
        // roll and hitMonster with its bleed roll) on a level 1 Drowned that cannot die, without and with the support.
        private void simulated() {
            ZoneScene zone = zone();
            Player player = player();
            Monster dummy = standing(200, 2003, 1);
            dummy.setMaximumLife(100000000);
            dummy.refillLife();
            SkillStats plain = new ActiveSkill(strikeGem).computeStats(player);
            SkillStats supported = skillOf(GemType.DOUBLE_STRIKE).computeStats(player);
            java.util.Set<SkillTag> tags = GemType.DOUBLE_STRIKE.getTags();
            zone.getCombat().seedDamageRandom(100);
            zone.getCombat().forceAttackRolls(true);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            double rawLowest = Double.MAX_VALUE;
            double rawHighest = 0;
            int hits = 0;
            int bled = 0;
            boolean two = true;
            for (int i = 0; i < SIMULATED; i++) {
                java.util.List<PlayerCombat.StrikeHit> use = zone.getCombat().strikeUseOnce(dummy, plain, tags);
                two &= use.size() == 2;
                for (PlayerCombat.StrikeHit hit : use) {
                    lowest = Math.min(lowest, hit.lifeLost());
                    highest = Math.max(highest, hit.lifeLost());
                    rawLowest = Math.min(rawLowest, hit.rolled().physical());
                    rawHighest = Math.max(rawHighest, hit.rolled().physical());
                    hits++;
                    bled += hit.bled() ? 1 : 0;
                }
            }
            int supportedHits = 0;
            int supportedBled = 0;
            for (int i = 0; i < SIMULATED; i++) {
                for (PlayerCombat.StrikeHit hit : zone.getCombat().strikeUseOnce(dummy, supported, tags)) {
                    supportedHits++;
                    supportedBled += hit.bled() ? 1 : 0;
                }
            }
            zone.getCombat().forceAttackRolls(null);
            int rolls = 0;
            int misses = 0;
            for (int i = 0; i < SIMULATED; i++) {
                java.util.List<PlayerCombat.StrikeHit> use = zone.getCombat().strikeUseOnce(dummy, plain, tags);
                two &= use.size() == 2;
                for (PlayerCombat.StrikeHit hit : use) {
                    rolls++;
                    misses += hit.rolled() == null ? 1 : 0;
                }
            }
            double swordMin = player.getExactAttackMinDamage();
            double swordMax = player.getExactAttackMaxDamage();
            double factor = GemType.DOUBLE_STRIKE.getEffectiveness(1) / 100;
            double more = player.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            double formulaMin = swordMin * factor * more;
            double formulaMax = swordMax * factor * more;
            double takenMin = dummy.afterDefences(Damage.physical(formulaMin));
            double takenMax = dummy.afterDefences(Damage.physical(formulaMax));
            note(f("AC8 %d uses (seed 100, every hit forced to land) of Double Strike alone on a level %d Drowned: %d hits "
                            + "(two per use = %b); each strike's roll %.3f to %.3f physical, life lost %.3f to %.3f",
                    SIMULATED, dummy.getLevel(), hits, two, rawLowest, rawHighest, lowest, highest));
            note(f("AC8 formula: sword %.0f-%.0f (T:weapontypes r119 OneHandSword1 DamageMin 4, DamageMax 9: equal = %b) x "
                            + "%.3f (T:grantedeffectstatsetsperlevel r3081 BaseMultiplier 4380 read as 100%% + 43.8%% = "
                            + "143.8%%, spec 028's reading, unverified: equal = %b) x the Duelist's melee physical damage "
                            + "multiplier %.4f (Strength 23) = %.4f to %.4f; the use's numbers equal it = %b; after the "
                            + "Drowned's armour %.0f (Defences.armourReduction: armour / (armour + 5 x hit), the project's "
                            + "rule; T:defaultmonsterstats level 1 Armour scaled by T:monstertypes ZombieStrand) and its "
                            + "physical reduction %.0f%%: %.4f to %.4f; the smallest and largest strike inside it = %b "
                            + "(smallest within 0.1 of %.4f = %b, largest within 0.1 of %.4f = %b)", swordMin, swordMax,
                    swordMin == 4 && swordMax == 9, factor, Math.abs(factor - 1.438) < 1e-9, more, formulaMin, formulaMax,
                    Math.abs(plain.minPhysical - formulaMin) < 1e-9 && Math.abs(plain.maxPhysical - formulaMax) < 1e-9,
                    dummy.getArmour(), dummy.getPhysicalReduction(), takenMin, takenMax,
                    lowest >= takenMin - 1e-9 && highest <= takenMax + 1e-9, takenMin, Math.abs(lowest - takenMin) < 0.1,
                    takenMax, Math.abs(highest - takenMax) < 0.1));
            note(f("AC8 bleed share per landing hit: alone %d of %d = %.1f%% (the build's chance %.0f%%: T:grantedeffectstatsets "
                            + "r280 bleed_on_hit_with_attacks_%% 25; within 5 points of 25 = %b); with Chance to Bleed %d of "
                            + "%d = %.1f%% (the build's chance %.0f%% = the skill's 25 + the support's 25, added: "
                            + "SupportedSkill.ChanceToBleed adds its T:grantedeffectstatsets r6976 25 to the skill's own, the "
                            + "additive reading, unverified; within 5 points of 50 = %b)", bled, hits, 100.0 * bled / hits,
                    plain.bleedChance, Math.abs(100.0 * bled / hits - 25) <= 5, supportedBled, supportedHits,
                    100.0 * supportedBled / supportedHits, supported.bleedChance,
                    Math.abs(100.0 * supportedBled / supportedHits - 50) <= 5));
            double accuracy = player.getStats().get(Stat.ACCURACY);
            double chance = Defences.chanceToHit(accuracy, dummy.getEvasion());
            double measured = 100.0 * misses / rolls;
            note(f("AC8 %d normal uses (rolled): %d hit rolls, %d missed = %.1f%%; R2 (Defences.chanceToHit): accuracy %.0f "
                            + "against evasion %.0f -> hit chance %.4f, miss share %.1f%%; within 3 points = %b; two hit "
                            + "rolls per use in all %d uses = %b", SIMULATED, rolls, misses, measured, accuracy,
                    dummy.getEvasion(), chance, 100 * (1 - chance), Math.abs(measured - 100 * (1 - chance)) <= 3,
                    3 * SIMULATED, two));
            zone.getInstance().removeMonstersNowIf(monster -> monster == dummy);
        }

        // AC8: the bleed of one use followed for 5 s on a rare level 5 Drowned; a weaker bleed at 2 s.
        private void followBleed() {
            then(10, () -> {
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                // The first modifier roll with no energy shield (it would take the damage before the life) and no
                // extra life (Fecund), so the life read is the bleed's work.
                int seed = 1;
                while (seed < 500) {
                    Monster probe = new StandingDrowned(0, 0, 2005, 5);
                    MonsterModifiers.give(probe, Rarity.RARE, new java.util.Random(seed));
                    if (probe.getMaximumEnergyShield() == 0 && !probe.getModifierNames().contains("Fecund")) {
                        break;
                    }
                    seed++;
                }
                rare = standing(220, 2005, 5);
                MonsterModifiers.give(rare, Rarity.RARE, new java.util.Random(seed));
                rare.refillLife();
                note(f("AC8 a rare level %d Drowned (modifier roll seed %d: %s; no energy shield = %b), life %.1f, %.0f px "
                                + "away", rare.getLevel(), seed, rare.getModifierNames(), rare.getMaximumEnergyShield() == 0,
                        rare.getMaximumLife(), distance(rare, player())));
            });
            then(1, () -> {
                ZoneScene zone = zone();
                SkillStats plain = new ActiveSkill(strikeGem).computeStats(player());
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forceBleedRolls(true);
                double before = rare.getLife();
                java.util.List<PlayerCombat.StrikeHit> use = zone.getCombat().strikeUseOnce(rare, plain, GemType.DOUBLE_STRIKE.getTags());
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forceBleedRolls(null);
                lifeAfterHit = rare.getLife();
                java.util.List<String> parts = new java.util.ArrayList<>();
                for (PlayerCombat.StrikeHit hit : use) {
                    strongest = Math.max(strongest, hit.rolled().physical());
                    parts.add(f("physical %.3f (bled = %b)", hit.rolled().physical(), hit.bled()));
                }
                double perSecond = rare.getBleedBasePerSecond();
                note(f("AC8 one use, both strikes forced to land and bleed: %s; life %.1f -> %.1f; the bleed running %.4f "
                                + "per second = 70%% of the stronger hit's physical %.4f (Monster.BLEED_SHARE_PER_SECOND 0.70, "
                                + "spec 031; the weaker strike's bleed did not replace it): equal = %b; %.2f s left",
                        parts, before, lifeAfterHit, perSecond, Monster.BLEED_SHARE_PER_SECOND * strongest,
                        Math.abs(perSecond - Monster.BLEED_SHARE_PER_SECOND * strongest) < 1e-9, rare.getBleedSecondsLeft()));
            });
            for (int update = 1; update <= FOLLOW + 10; update++) {
                int at = update;
                then(1, () -> followed(at));
            }
        }

        private void followed(int update) {
            ZoneScene zone = zone();
            if (rare.isBleeding()) {
                lastBleeding = update;
            }
            if (update == WEAKER_AT) {
                double before = rare.getBleedBasePerSecond();
                double life = rare.getLife();
                zone.getCombat().forceBleedRolls(true);
                boolean rolled = zone.getCombat().hitOnce(rare, new ActiveSkill(strikeGem).computeStats(player()).withDamageTimes(0.25));
                zone.getCombat().forceBleedRolls(null);
                weakerTaken = life - rare.getLife();
                note(f("AC8 a weaker hit at %.1f s (the use's numbers x 0.25, its bleed below %.4f/s): roll bled = %b; the "
                                + "first bleed stays: %.4f/s (unchanged = %b), %.2f s left (not renewed = %b)",
                        update / (double) SECOND, before, rolled, rare.getBleedBasePerSecond(),
                        rare.getBleedBasePerSecond() == before, rare.getBleedSecondsLeft(),
                        rare.getBleedSecondsLeft() < Monster.BLEED_SECONDS - 1));
            } else if (update == FOLLOW + 10) {
                double total = lifeAfterHit - rare.getLife() - weakerTaken;
                double perSecond = Monster.BLEED_SHARE_PER_SECOND * strongest;
                double expected = perSecond * Monster.BLEED_SECONDS;
                note(f("AC8 the bleed: running until %.2f s after the use (5 s = %b), bleeding now = %b; life lost to it "
                                + "%.3f over its %.0f s (life %.1f after the use, %.1f now, minus the weaker hit's %.3f) = "
                                + "%.4f per second; 70%% of the hit = %.4f per second: equal (within 1%%) = %b",
                        lastBleeding / (double) SECOND, Math.abs(lastBleeding / (double) SECOND - 5) <= 0.05,
                        rare.isBleeding(), total, Monster.BLEED_SECONDS, lifeAfterHit, rare.getLife(), weakerTaken,
                        total / Monster.BLEED_SECONDS, perSecond, Math.abs(total / expected - 1) <= 0.01));
            }
        }
    }

    // AC13: 300 updates of the Duelist using Double Strike (the key held, Chance to Bleed linked) at five standing
    // Drowned around him (life 100 000), two of them bleeding, the aim moving to the next one every EVERY updates.
    static class DuelistFrameTime extends DuelistScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int sheetsBefore;
        private int duelistSheetsBefore;
        private int rollsBefore;
        private int mostBleeding;
        private int aimed;

        @Override
        protected String name() {
            return "g10_duelist_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(DUELIST_NAME, CharacterClass.DUELIST);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                GroundItem ground = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(ground);
                sword = ground.item();
                strikeGem = ItemGenerator.gem(GemType.DOUBLE_STRIKE);
                bleedGem = ItemGenerator.gem(GemType.CHANCE_TO_BLEED);
                armSword(true);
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
                // Two of them bleeding from the start (the bleed lasts the whole run: 5 s = 300 updates).
                SkillStats stats = skillOf(GemType.DOUBLE_STRIKE).computeStats(player);
                zone.getCombat().forceBleedRolls(true);
                zone.getCombat().hitOnce(pack.get(3), stats);
                zone.getCombat().hitOnce(pack.get(4), stats);
                zone.getCombat().forceBleedRolls(null);
                sheetsBefore = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                duelistSheetsBefore = duelistSheetsLoaded();
                rollsBefore = zone.getCombat().getLog().getStrikeRolls();
                StringBuilder distances = new StringBuilder();
                for (Monster drowned : pack) {
                    distances.append(distances.length() == 0 ? "" : ", ").append(Math.round(distance(drowned, player)));
                }
                note("AC13 setup: the Rusted Sword with Double Strike and Chance to Bleed Support (\""
                        + skillOf(GemType.DOUBLE_STRIKE).describeSupports() + "\"), five standing Drowned (life 100 000) "
                        + "at " + distances + " px, two of them bleeding (" + pack.get(3).isBleeding() + ", "
                        + pack.get(4).isBleeding() + "); the key held, the aim on the next Drowned every " + EVERY
                        + " updates, mana filled each time. Sheets in memory before = " + sheetsBefore
                        + ", the Duelist's five loaded = " + duelistSheetsBefore);
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                ZoneScene zone = zone();
                pressKey(game, strikeKey(), false);
                note(frameTimeSummary("AC13 " + RUN + " updates, the Duelist using Double Strike (" + (zone.getCombat().getLog().getStrikeRolls()
                        - rollsBefore) + " strike hit rolls), at most " + mostBleeding + " Drowned bleeding at once (two or "
                        + "more = " + (mostBleeding >= 2) + ")", frames));
                note(frameLimits("AC13", frames));
                int sheetsAfter = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                note("AC13 sheets in memory: before " + sheetsBefore + ", after " + sheetsAfter + " (equal = "
                        + (sheetsBefore == sheetsAfter) + "); the Duelist's five loaded before " + duelistSheetsBefore
                        + ", after " + duelistSheetsLoaded() + " (equal = " + (duelistSheetsBefore == duelistSheetsLoaded())
                        + ")");
            });
        }

        private void step(int update) {
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
            }
            int bleeding = 0;
            for (Monster drowned : pack) {
                bleeding += drowned.isBleeding() ? 1 : 0;
            }
            mostBleeding = Math.max(mostBleeding, bleeding);
            if (update % EVERY == 0) {
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(aimed++ % pack.size()));
                if (update == 0) {
                    pressKey(game, strikeKey(), true);
                }
            }
            if (update == 150) {
                FrameCapture.request("g10_duelist_frame_time");
            }
        }

        private int duelistSheetsLoaded() {
            int loaded = 0;
            java.awt.Color light = zone().getInstance().getMap().getAmbient();
            for (String sheet : CharacterClass.DUELIST.getSheets()) {
                loaded += ActorSprite.isLoaded(ActorSprite.sheetKey(sheet, light)) ? 1 : 0;
            }
            return loaded;
        }
    }
}
