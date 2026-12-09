package scenarios;

import Exile.actors.ActorSprite;
import Exile.actors.CharacterClass;
import Exile.ui.CharacterCreationScreen;
import Exile.items.ClassStartItems;
import Exile.actors.ClassTexts;
import Exile.world.Container;
import Exile.combat.Damage;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.actors.HungryCorpse;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.actors.PassiveTree;
import Exile.ui.PassiveTreeScreen;
import Exile.actors.Player;
import Exile.combat.Skill;
import Exile.combat.SkillStats;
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

// The capture scenarios of spec 099-ranger-playable:
// Make the Ranger playable with her own sprites, start bow, and her two start gems.
public final class Spec099RangerPlayable {
    private Spec099RangerPlayable() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("g09_ranger_creation", RangerCreation::new);
        registry.register("g09_ranger_strand", RangerStrand::new);
        registry.register("g09_ranger_tree", RangerTree::new);
        registry.register("g09_ranger_frame_time", RangerFrameTime::new);
    }

    // AC1, AC2: the creation screen with the Ranger picked and the name Sylva; a click on each greyed
    // class leaves her picked.
    static class RangerCreation extends RangerScript {
        @Override
        protected String name() {
            return "g09_ranger_creation";
        }

        @Override
        protected void script() {
            then(5, () -> note("scene = " + scene() + ", characters " + list() + " (empty temporary folder)"));
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> creation() != null, 2, () -> note("Create pressed: scene = " + scene() + ", picked at the start = "
                    + creation().getPicked().getDisplayName()));
            type(RANGER_NAME);
            clickButton(() -> classButton(CharacterClass.RANGER));
            then(1, () -> note("AC1 clicked the Ranger: picked = " + creation().getPicked().getDisplayName()));
            for (CharacterClass each : CharacterCreationScreen.ORDER) {
                if (CharacterCreationScreen.isSelectable(each)) {
                    continue;
                }
                clickButton(() -> classButton(each));
                then(1, () -> note("AC1 click on " + each.getDisplayName() + " (greyed = " + !classButton(each).isEnabled()
                        + "): picked after the click = " + creation().getPicked().getDisplayName() + " (Ranger kept = "
                        + (creation().getPicked() == CharacterClass.RANGER) + ")"));
            }
            clickButton(() -> classButton(CharacterClass.RANGER));
            then(10, () -> {
                FrameCapture.request("g09_ranger_creation");
                CharacterCreationScreen screen = creation();
                ClassTexts.Text text = ClassTexts.of(screen.getPicked());
                java.util.List<String> entries = new java.util.ArrayList<>();
                for (CharacterClass each : CharacterCreationScreen.ORDER) {
                    entries.add(each.getDisplayName() + (classButton(each).isEnabled() ? " (selectable)" : " (greyed)"));
                }
                note("AC1 shot g09_ranger_creation: picked " + screen.getPicked().getDisplayName() + " (framed in gold), name "
                        + "field \"" + screen.getNameField().getText() + "\", Create enabled = "
                        + screen.getCreateButton().isEnabled() + "; entries " + entries);
                note("AC1 traits \"" + text.traits() + "\" (T:characters r3 TraitDescription \"Traits: Dexterity, Ranged\": "
                        + text.traits().equals("Traits: Dexterity, Ranged") + "), attributes \"" + text.attributes()
                        + "\"; description lines " + screen.getDescription().getLines() + " (T:characters r3 Description, "
                        + "table row " + text.tableRow() + ")");
                java.awt.Rectangle sprite = screen.spriteBox();
                note("AC1 sprite beside the panel: " + CharacterClass.RANGER.getIdleSheet() + " (the Ranger's own idle sheet, "
                        + "rendered from art/models/characters/" + CharacterClass.RANGER.getModelFolder() + "), box "
                        + box(sprite) + ", left of the info panel (x " + screen.getInfoPanel().getLeft() + ") = "
                        + (sprite.x + sprite.width <= screen.getInfoPanel().getLeft()));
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

    // AC3-AC7, AC9, AC10: a new Ranger on the Strand through the real start: her start, her bag, her
    // sheets, the corpse's gem, the chest's gem, both tooltips, the bow with both gems socketed, one click
    // at a Drowned with the bow; her texts, her save, and a new Marauder's and Witch's start values.
    static class RangerStrand extends RangerScript {
        // The bag cells the two gems are put in for their tooltips (open cells right of the scrolls).
        private static final int GEM_COLUMN = 8;
        private static final int GEM_ROW = 2;
        private GroundItem bow;
        private Container chest;
        private Item arrow;
        private Item momentum;
        private Monster target;
        private final double[] targetLife = new double[2];

        @Override
        protected String name() {
            return "g09_ranger_strand";
        }

        @Override
        protected void script() {
            createCharacter(RANGER_NAME, CharacterClass.RANGER);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            then(4, this::noteStart);
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(6, () -> {
                FrameCapture.request("g09_ranger_strand_inventory");
                Player player = player();
                note("AC3 shot g09_ranger_strand_inventory: inventory open = " + zone().isInventoryOpen() + "; equipment "
                        + kitEquipment(player) + "; bag " + kitBag(player) + "; gems anywhere = " + gemsAnywhere(player));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(1, this::sheets);
            // The bow picked up by a click on its label (the real click path); it stays in the bag until AC7.
            then(1, () -> {
                bow = zone().getInstance().getGroundItems().get(0);
                int x = zone().getCamera().toScreenX(bow.x());
                int y = zone().getCamera().toScreenY(bow.y()) - 19;
                game.getMouse().placeAt(x, y);
                game.getMouse().setLeftPressed(true);
                note("AC3 click on the label of " + bow.item().getName() + " at screen (" + x + ", " + y + ")");
            });
            then(3, () -> {
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            // The bow into the weapon slot, as a player does before the exile (he dies once she is armed).
            thenWhen(() -> inBag(bow.item()), 2, () -> {
                Player player = player();
                note("AC3 the bow was picked up by its label: in the bag = true, " + kitSockets(bow.item()));
                player.getInventory().remove(bow.item());
                boolean fits = player.getEquipment().canEquip(EquipmentSlot.MAIN_HAND, bow.item());
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, bow.item());
                player.refreshSkills();
                note("AC7 the Crude Bow (" + bow.item().getBase() + ", " + bow.item().getKind() + ") fits the weapon slot = "
                        + fits + ", equipped = " + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == bow.item())
                        + "; the shield slot then: empty = " + (player.getEquipment().get(EquipmentSlot.OFF_HAND) == null)
                        + ", a Splintered Tower Shield fits it = " + player.getEquipment().fitsSlot(EquipmentSlot.OFF_HAND,
                        new Item(ItemBase.SPLINTERED_TOWER_SHIELD)) + " (blocked, as for any two-hander: Equipment.fitsSlot)");
                note("AC7 with the bow the Ranger shows " + kitAttack(player) + " (T:weapontypes r229 Bow1: DamageMin 5, "
                        + "DamageMax 13, Speed 714 ms; weapon class " + player.getWeaponClass() + "); without it "
                        + "2-5 at 833 ms (AC3)");
            });
            // The Dying Exile: the player beside him; the corpse kills him, then it is killed (test set-up:
            // one strong hit through the zone's hit path).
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
                note("AC9 the Dying Exile's speech to the Ranger (the bow in her hand): key " + key + " (T:npctalk r175, "
                        + "text T:npctextaudio r154), class of the text = " + (NpcTalk.get().classOf(key) == null
                        ? "every class (the row's Characters list is empty)" : NpcTalk.get().classOf(key))
                        + "; shown text equals the table row = " + speech.getText().equals(NpcTalk.get().text(key))
                        + "; first line \"" + speech.getLines().getLine(1) + "\"; says \"Marauder\" = "
                        + speech.getText().contains("Marauder") + "; DyingExileScene.speechFor(" + bare + ", Ranger) "
                        + "equals T:npctextaudio r156 = " + DyingExileScene.speechFor(bare, CharacterClass.RANGER)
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
                FrameCapture.request("g09_ranger_gem");
                GroundItem gem = zone().getExileScene().getGem();
                note(String.format(java.util.Locale.ROOT, "AC5 shot g09_ranger_gem: the corpse dropped \"%s\" (%s, T:characters "
                                + "r3 StartSkillGem %d -> T:skillgems r139 SkillGemBurningArrow) at (%.0f, %.0f), %.0f px from "
                                + "the player, on the screen at (%d, %d)", gem.item().getName(), gem.item().getBase().getGem(),
                        ClassStartItems.rowsOf(CharacterClass.RANGER).skillGemRow(), gem.x(), gem.y(),
                        Math.hypot(gem.x() - player().getFeetX(), gem.y() - player().getFeetY()),
                        zone().getCamera().toScreenX(gem.x()), zone().getCamera().toScreenY(gem.y())));
            });
            // The gem into the bag (the label click is the bow's above), then the Large Chest.
            then(1, () -> {
                GroundItem gem = zone().getExileScene().getGem();
                zone().getInstance().removeGroundItemNow(gem);
                arrow = gem.item();
                player().getInventory().add(arrow);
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
                FrameCapture.request("g09_ranger_chest");
                java.util.List<String> lying = new java.util.ArrayList<>();
                for (GroundItem item : zone().getInstance().getGroundItems()) {
                    if (Math.hypot(item.x() - chest.getFootX(), item.y() - chest.getFootY()) < 200) {
                        lying.add(item.item().getName());
                    }
                }
                note("AC5 shot g09_ranger_chest: the Large Chest opened by a click (state " + chest.getState() + "), items "
                        + "dropped = " + chest.getItemsDropped() + ", on the ground by it " + lying + " (T:characters r3 "
                        + "StartSupportGem " + ClassStartItems.rowsOf(CharacterClass.RANGER).supportGemRow()
                        + " -> T:skillgems r341 SupportGemOnslaught, named Momentum Support)");
                note("AC5 gems dropped: the Ranger's corpse " + DyingExileScene.startGem(CharacterClass.RANGER) + ", chest "
                        + Container.startSupportGem(CharacterClass.RANGER) + "; a new Marauder's corpse "
                        + DyingExileScene.startGem(CharacterClass.MARAUDER) + ", chest "
                        + Container.startSupportGem(CharacterClass.MARAUDER) + "; a new Witch's corpse "
                        + DyingExileScene.startGem(CharacterClass.WITCH) + ", chest "
                        + Container.startSupportGem(CharacterClass.WITCH) + ": the other two unchanged = "
                        + (DyingExileScene.startGem(CharacterClass.MARAUDER) == GemType.HEAVY_STRIKE
                        && Container.startSupportGem(CharacterClass.MARAUDER) == GemType.RUTHLESS
                        && DyingExileScene.startGem(CharacterClass.WITCH) == GemType.FIREBALL
                        && Container.startSupportGem(CharacterClass.WITCH) == GemType.ARCANE_SURGE));
            });
            // Momentum picked up; both gems put side by side in the bag, the inventory opened on them.
            then(1, () -> {
                Player player = player();
                for (GroundItem item : new java.util.ArrayList<>(zone().getInstance().getGroundItems())) {
                    if (item.item().getBase().getGem() == GemType.MOMENTUM) {
                        zone().getInstance().removeGroundItemNow(item);
                        momentum = item.item();
                    }
                }
                player.getInventory().remove(arrow);
                boolean placed = player.getInventory().place(arrow, GEM_COLUMN, GEM_ROW)
                        && player.getInventory().place(momentum, GEM_COLUMN + 1, GEM_ROW);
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
            then(4, this::burningArrowTooltip);
            then(1, () -> {
                java.awt.Point at = zone().getInventoryPanel().cellCentre(GEM_COLUMN + 1, GEM_ROW);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(4, () -> {
                FrameCapture.request("g09_ranger_momentum_tooltip");
                Player player = player();
                note("AC6 shot g09_ranger_momentum_tooltip: mouse on the gem = " + (zone().getInventoryPanel()
                        .itemAt(game.getMouse().getX(), game.getMouse().getY()) == momentum) + "; tooltip lines "
                        + ItemTooltip.textOf(momentum, player) + "; GemType.MOMENTUM.describe(1) " + GemType.MOMENTUM.describe(1)
                        + " (unchanged since spec 031: cost multiplier " + GemType.MOMENTUM.getCostMultiplier()
                        + "%, T:grantedeffectsperlevel r51170 CostMultiplier 110)");
            });
            // Burning Arrow and Momentum in the worn bow's two linked sockets.
            then(1, () -> {
                Player player = player();
                player.getInventory().remove(arrow);
                player.getInventory().remove(momentum);
                bow.item().getSockets().get(0).setGem(arrow);
                bow.item().getSockets().get(1).setGem(momentum);
                player.refreshSkills();
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                Skill skill = skillOf(GemType.BURNING_ARROW);
                SkillStats stats = skill == null ? null : skill.computeStats(player);
                note("AC6 Burning Arrow and Momentum socketed in the Crude Bow: " + kitSockets(bow.item()) + "; the link "
                        + "accepted = " + (skill != null && skill.hasSupport(GemType.MOMENTUM)) + " (supports \""
                        + (skill == null ? "none" : skill.describeSupports()) + "\"); mana cost with the support "
                        + (stats == null ? "-" : stats.costText()) + String.format(java.util.Locale.ROOT, " (8 x %d%% = %.2f; "
                        + "the cost is shown as SkillStats.costText rounds it, the rule Ruthless's 7 x 1.2 = 8.4 follows)",
                        GemType.MOMENTUM.getCostMultiplier(), stats == null ? 0 : stats.manaCost));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(3, () -> FrameCapture.request("g09_ranger_sockets"));
            then(1, () -> note("AC6 shot g09_ranger_sockets: the inventory open with the Crude Bow in the weapon slot, "
                    + "Burning Arrow (green) and Momentum Support (green) in its linked sockets"));
            // AC7: one left click on a Drowned with the bow, inventory closed (what it does today).
            then(1, () -> {
                pressKey(game, java.awt.event.KeyEvent.VK_I, true);
                Player player = player();
                double[] spot = openSpot(player.getFeetX() - 90, player.getFeetY());
                target = new StandingMonster(spot[0], spot[1], 99);
                target.placeAt(spot[0], spot[1]);
                zone().prepare(target);
                zone().getInstance().addMonsterNow(target);
                targetLife[0] = target.getLife();
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(2, () -> {
                game.getMouse().placeAt(zone().getCamera().toScreenX(target.getFeetX()),
                        zone().getCamera().toScreenY(target.getFeetY() - 30));
                game.getMouse().setLeftPressed(true);
            });
            // Each step's number is the updates waited after it: one second for the swing to land.
            then(60, () -> game.getMouse().setLeftPressed(false));
            then(60, () -> {
                targetLife[1] = target.getLife();
                Player player = player();
                note(String.format(java.util.Locale.ROOT, "AC7 one left click on a %s %.0f px away with the bow (today's "
                                + "behaviour, only described): the Drowned's life %.0f -> %.0f (hit = %b); the Ranger played "
                                + "her attack sheet and her weapon's numbers are used for the click (the same attack as any "
                                + "weapon's, no arrow: arrows are the next slice); state now %s",
                        target.getName(), Math.hypot(target.getFeetX() - player.getFeetX(), target.getFeetY() - player.getFeetY()),
                        targetLife[0], targetLife[1], targetLife[1] < targetLife[0], player.getState()));
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                // Burning Arrow used from the skill bar (built by spec 100: a shot, its mana spent).
                game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
                player.setManaForTesting(player.getMaximumMana());
                targetLife[0] = player.getMana();
                pressKey(game, player.getSkillBar().getKey(slotOf(GemType.BURNING_ARROW)), true);
            });
            then(3, () -> {
                Player player = player();
                pressKey(game, player.getSkillBar().getKey(slotOf(GemType.BURNING_ARROW)), false);
                note(String.format(java.util.Locale.ROOT, "Burning Arrow's key (%s) pressed: mana %.1f -> %.1f (spec 100 "
                                + "built the shot: its cost is spent), arrows launched %d",
                        player.getSkillBar().getKeyName(slotOf(GemType.BURNING_ARROW)), targetLife[0], player.getMana(),
                        zone().getCombat().getLog().getArrowsLaunched()));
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
                note("AC9 strings checked (character panel class line and rows, journal list and text, title list row): "
                        + checked + "; any says \"Marauder\" = " + marauder);
                zone().getCharacterPanel().toggle();
                zone().getJournalPanel().toggle();
            });
            then(2, this::save);
            then(1, this::others);
        }

        private void noteStart() {
            FrameCapture.request("g09_ranger_strand_start");
            Player player = player();
            CharacterClass.Row row = CharacterClass.RANGER.getRow();
            Stats stats = player.getStats();
            CharacterClass ranger = player.getCharacterClass();
            boolean equal = ranger.getBaseLife() == row.life() && ranger.getBaseMana() == row.mana()
                    && stats.getInt(Stat.STRENGTH) == row.strength() && stats.getInt(Stat.DEXTERITY) == row.dexterity()
                    && stats.getInt(Stat.INTELLIGENCE) == row.intelligence();
            note("AC3 shot g09_ranger_strand_start: class " + ranger.getDisplayName() + ", name " + player.getName()
                    + ", base life " + ranger.getBaseLife() + ", base mana " + ranger.getBaseMana() + ", Strength "
                    + stats.getInt(Stat.STRENGTH) + ", Dexterity " + stats.getInt(Stat.DEXTERITY) + ", Intelligence "
                    + stats.getInt(Stat.INTELLIGENCE) + " (T:characters r3 BaseMaxLife " + row.life() + ", BaseMaxMana "
                    + row.mana() + ", " + row.strength() + "/" + row.dexterity() + "/" + row.intelligence() + "; equal = "
                    + equal + "). Maximum life " + player.getMaximumLife() + " and mana " + player.getMaximumMana()
                    + " on the globes: the base plus the level 1 life and mana per level and the attributes' bonuses, as "
                    + "for the other classes");
            note("AC3 bare hands " + kitAttack(player) + " (T:characters r3 MinDamage " + row.minDamage() + ", MaxDamage "
                    + row.maxDamage() + ", WeaponSpeed " + row.attackTimeMillis() + " ms; equal = "
                    + (player.getAttackMinDamage() == row.minDamage() && player.getAttackMaxDamage() == row.maxDamage()
                    && player.getAttackTimeMillis() == row.attackTimeMillis()) + "); weapon slot "
                    + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null ? "empty" : "FULL  <-- WRONG")
                    + "; sprite sheets " + java.util.Arrays.toString(player.getCharacterClass().getSheets()));
            for (GroundItem item : zone().getInstance().getGroundItems()) {
                note(String.format(java.util.Locale.ROOT, "AC3 on the ground: \"%s\" (%s), %.0f px from the player (within "
                                + "300 = %b), %s (two linked green: the project's fixed sockets, random in the game)",
                        item.item().getName(), item.item().getBase(),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()) <= 300, kitSockets(item.item())));
            }
        }

        // AC4: each sheet's numbers, the height against the Marauder's, and the picture of them.
        private void sheets() {
            String[] ranger = CharacterClass.RANGER.getSheets();
            String[] marauder = CharacterClass.MARAUDER.getSheets();
            String[] clips = {"idle_relaxed_unarmed (idle_unarmed is in rig.ast too, but it is her crouched combat "
                    + "stance; the relaxed standing idle is used, as for the Witch)", "run_unarmed", "attack1_unarmed",
                    "flinch_unarmed", "death"};
            note("AC4 the Ranger's sheets were rendered from art/models/characters/" + CharacterClass.RANGER.getModelFolder()
                    + "/hunter.sm (rig_1aaf498c.smd, 11 parts, none doubled), texture ranger_colour_dxt1, animations of "
                    + "hunter/rig.ast (read with ast_tracks.py), make_sprites.py --step 3 --elevation 45 "
                    + "--pixels-per-metre 80; the run sheet plays 3 updates per frame as the Marauder's and Witch's");
            for (int i = 0; i < ranger.length; i++) {
                java.util.Properties settings = GameFiles.readProperties(ranger[i] + ".properties");
                int frames = GameFiles.number(settings, "frameCount");
                note("AC4 " + sheetSettings(ranger[i]) + "; animation " + clips[i] + "; facing DOWN frame 0: figure "
                        + figureHeight(ranger[i], 0, 0) + " px tall, lowest pixel " + lowestBelowFeet(ranger[i], 0, 0)
                        + " px below the feet line; last frame: " + figureHeight(ranger[i], 0, frames - 1) + " px tall");
            }
            int rangerHeight = figureHeight(ranger[0], 0, 0);
            int marauderHeight = figureHeight(marauder[0], 0, 0);
            double ratio = rangerHeight / (double) marauderHeight;
            int rangerRun = tallestFigure(ranger[1]);
            int marauderRun = tallestFigure(marauder[1]);
            note(String.format(java.util.Locale.ROOT, "AC4 ranger_vs_marauder_height_ratio = %.3f (idle, facing DOWN, frame "
                            + "0: figure %d px against %d px, top above the feet line); between 0.85 and 1.15 = %b. Same action "
                            + "check: run sheets, tallest figure facing DOWN %d px against %d px = %.3f. The models: hunter.sm "
                            + "bbox height 157.3 units (-156.733 to 0.552), warrior.sm 190.5 (= %.3f)", ratio, rangerHeight,
                    marauderHeight, ratio >= 0.85 && ratio <= 1.15, rangerRun, marauderRun, rangerRun / (double) marauderRun,
                    157.285 / 190.53));
            // The picture: the idle sheet's eight facings, then run, attack, flinch and death facing
            // DOWN (first, middle and last frame of each), each cell with its feet line.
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
                drawFrame(g, ranger[0], facing.ordinal(), 0, facing.ordinal() * cell, 20, cell, "idle " + facing);
            }
            int x = 0;
            String[] labels = {"run", "attack", "flinch", "death"};
            for (int i = 1; i < ranger.length; i++) {
                int frames = GameFiles.number(GameFiles.readProperties(ranger[i] + ".properties"), "frameCount");
                for (int column : new int[]{0, frames / 2, frames - 1}) {
                    drawFrame(g, ranger[i], 0, column, x, cell + 40, cell, labels[i - 1] + " " + column + "/" + frames);
                    x += cell;
                }
            }
            g.dispose();
            FrameCapture.save("g09_ranger_sheets", picture);
            note("AC4 g09_ranger_sheets.png: top row the idle sheet's eight facings (frame 0), bottom row run, attack, "
                    + "flinch and death facing DOWN (first, middle and last frame); the red line is each sheet's feet line");
        }

        private void burningArrowTooltip() {
            FrameCapture.request("g09_ranger_tooltip");
            Player player = player();
            GemType type = GemType.BURNING_ARROW;
            note("AC6 shot g09_ranger_tooltip: mouse on the gem = " + (zone().getInventoryPanel()
                    .itemAt(game.getMouse().getX(), game.getMouse().getY()) == arrow) + "; tooltip lines "
                    + ItemTooltip.textOf(arrow, player) + "; red lines " + ItemTooltip.warningsOf(arrow, player));
            note("AC6 Burning Arrow level 1: name \"" + type.getDisplayName() + "\" (T:baseitemtypes r1776 Name), colour "
                    + type.getColour() + " (T:skillgems r139 GemColour 2, Dexterity 100%), tag line \"" + type.tagLine()
                    + "\" (T:gemeffects r254 GemTags attack, projectile, fire, bow; the BOW tag exists: SkillTag.BOW)");
            note("AC6 mana cost " + type.getManaCost(1) + " (T:grantedeffectsperlevel r18238 CostAmounts [8]: equal = "
                    + (type.getManaCost(1) == 8) + "); attack speed " + (int) type.getAttackSpeedChange(1) + "% (r18238 "
                    + "AttackSpeedMultiplier -30: equal = " + (type.getAttackSpeedChange(1) == -30) + "); player level "
                    + type.getPlayerLevelFor(1) + " (r18238 PlayerLevelReq 1: equal = " + (type.getPlayerLevelFor(1) == 1)
                    + ")");
            note("AC6 chance to ignite " + GemType.BURNING_ARROW_IGNITE_CHANCE + "% (T:grantedeffectstatsets r2065 "
                    + "base_chance_to_ignite_% = 25: equal = " + (GemType.BURNING_ARROW_IGNITE_CHANCE == 25) + "); "
                    + GemType.BURNING_ARROW_FIRE_CONVERSION + "% of physical converted to fire (r2065 "
                    + "skill_physical_damage_%_to_convert_to_fire = 100: equal = " + (GemType.BURNING_ARROW_FIRE_CONVERSION == 100)
                    + "); description \"" + type.getDescription() + "\" (T:activeskills r254: equal = "
                    + "Fires a burning arrow that deals fire damage and has a chance to ignite.".equals(type.getDescription())
                    + "); per-level statset r18081 BaseMultiplier 18000, DamageEffectiveness 18000, AttackCritChance 0 "
                    + "(raw, only logged: the reading is the next slice's); gem levels 1-6 PlayerLevelReq "
                    + type.getPlayerLevelFor(1) + "/" + type.getPlayerLevelFor(2) + "/" + type.getPlayerLevelFor(3) + "/"
                    + type.getPlayerLevelFor(4) + "/" + type.getPlayerLevelFor(5) + "/" + type.getPlayerLevelFor(6)
                    + ", mana " + type.getManaCost(1) + "/" + type.getManaCost(2) + "/" + type.getManaCost(3) + "/"
                    + type.getManaCost(4) + "/" + type.getManaCost(5) + "/" + type.getManaCost(6)
                    + " (r18238-r18243: 1/2/4/7/11/16, 8/8/8/9/9/9)");
        }

        private void save() {
            CharacterSave.Written written = game.saveCharacter("g09 check");
            java.nio.file.Path file = game.getCharacters().fileOf(RANGER_NAME);
            CharacterList list = new CharacterList(folder);
            CharacterList.Entry entry = list.find(RANGER_NAME);
            String text = read(file);
            try {
                CharacterSave.Loaded loaded = CharacterSave.read(text);
                note("AC9 the Ranger saved = " + (written != null) + " (" + file.getFileName() + ", \"class\": \""
                        + player().getCharacterClass().getDisplayName() + "\"); the list read again shows \""
                        + (entry == null ? "nothing" : entry.describe()) + "\" (= \"Level 1 Ranger\": "
                        + (entry != null && entry.describe().equals("Level 1 Ranger")) + "); the file loaded: class "
                        + loaded.player().getCharacterClass().getDisplayName() + ", sheets "
                        + java.util.Arrays.toString(loaded.player().getCharacterClass().getSheets()));
            } catch (CharacterSave.BadFile e) {
                note("AC9 the saved file could not be read back: " + e.getMessage() + "  <-- WRONG");
            }
        }

        // AC10: a new Marauder and a new Witch made in the same run, their first values against the old ones.
        private void others() {
            compare(CharacterClass.MARAUDER, "class Marauder, base life 38, base mana 34, maximum life 66, maximum mana "
                    + "47, attributes 32/14/14, ground weapon Driftwood Club (R-R), drop gems Heavy Strike and Ruthless "
                    + "Support, sheets poe/marauder/marauder_idle_unarmed...", "spec 019 / 083");
            compare(CharacterClass.WITCH, "class Witch, base life 38, base mana 34, maximum life 57, maximum mana 56, "
                    + "attributes 14/14/32, ground weapon Driftwood Wand (B-B), drop gems Fireball and Arcane Surge "
                    + "Support, sheets poe/witch/witch_idle_unarmed...", "spec 083");
        }

        private void compare(CharacterClass characterClass, String old, String source) {
            Player other = new Player(characterClass, 0, 0);
            StartingKit.give(other);
            Item weapon = StartingKit.startWeapon(characterClass);
            Stats stats = other.getStats();
            String now = "class " + characterClass.getDisplayName() + ", base life " + characterClass.getBaseLife()
                    + ", base mana " + characterClass.getBaseMana() + ", maximum life " + other.getMaximumLife()
                    + ", maximum mana " + other.getMaximumMana() + ", attributes " + stats.getInt(Stat.STRENGTH) + "/"
                    + stats.getInt(Stat.DEXTERITY) + "/" + stats.getInt(Stat.INTELLIGENCE) + ", ground weapon "
                    + weapon.getName() + " (" + sockets(weapon) + "), drop gems "
                    + DyingExileScene.startGem(characterClass).getDisplayName() + " and "
                    + Container.startSupportGem(characterClass).getDisplayName() + ", sheets "
                    + characterClass.getSheets()[0] + "...";
            note("AC10 a new " + characterClass.getDisplayName() + " now: " + now);
            note("AC10 as " + source + " logged: " + old + "; equal = " + now.equals(old) + "; equipment "
                    + kitEquipment(other) + ", bag " + kitBag(other));
        }
    }

    // AC8: the Ranger's passive tree, zoomed out on the whole tree, then opened with P on her start;
    // every class's start.
    static class RangerTree extends RangerScript {
        @Override
        protected String name() {
            return "g09_ranger_tree";
        }

        @Override
        protected void script() {
            createCharacter(RANGER_NAME, CharacterClass.RANGER);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(1, 1);
                noteStarts();
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
            then(10, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree.Node start = player().getPassives().getStart();
                java.awt.Point at = tree.screenPoint(start);
                int centreX = Engine.Config.GAME_WIDTH / 2;
                int centreY = Engine.Config.GAME_HEIGHT / 2;
                FrameCapture.request("g09_ranger_tree");
                note(String.format(java.util.Locale.ROOT, "AC8 shot g09_ranger_tree: the tree opened with P: open = %b, "
                                + "zoom %.2f; the Ranger's start %d (%s) drawn at screen (%d, %d), the screen centre (%d, %d): "
                                + "within 2 px = %b; medallion piece StartNode_dex (resources/poe/ui/tree); bubbles drawn %s "
                                + "on node %s (14, 32, 14 = %b)", tree.isOpen(), tree.getZoom(), start.getId(), start.getName(),
                        at.x, at.y, centreX, centreY, Math.abs(at.x - centreX) <= 2 && Math.abs(at.y - centreY) <= 2,
                        java.util.Arrays.toString(tree.getLastBubbles()), tree.getLastBubbleNode() == null ? "none"
                                : tree.getLastBubbleNode().getId(), java.util.Arrays.equals(tree.getLastBubbles(),
                                new int[]{14, 32, 14})));
            });
            then(1, () -> {
                PassiveTree all = PassiveTree.get();
                zone().getTreeScreen().showAt(0, (all.getMinX() + all.getMaxX()) / 2, (all.getMinY() + all.getMaxY()) / 2);
            });
            then(5, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree all = PassiveTree.get();
                PassiveTree.Node start = player().getPassives().getStart();
                java.awt.Point at = tree.screenPoint(start);
                FrameCapture.request("g09_ranger_tree_zoomed_out");
                note(String.format(java.util.Locale.ROOT, "AC8 shot g09_ranger_tree_zoomed_out: zoomed out (%.2f) on the "
                                + "middle of the tree; the Ranger's start at screen (%d, %d): its x %.0f is %.0f%% of the way "
                                + "from the tree's left to its right and its y %.0f %.0f%% from the top to the bottom (bottom "
                                + "right = %b); bubbles %s", tree.getZoom(), at.x, at.y, start.getX(),
                        100 * (start.getX() - all.getMinX()) / (all.getMaxX() - all.getMinX()), start.getY(),
                        100 * (start.getY() - all.getMinY()) / (all.getMaxY() - all.getMinY()),
                        start.getX() > (all.getMinX() + all.getMaxX()) / 2 && start.getY() > (all.getMinY() + all.getMaxY()) / 2,
                        java.util.Arrays.toString(tree.getLastBubbles())));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
        }

        private void noteStarts() {
            java.util.Set<Integer> ids = new java.util.HashSet<>();
            for (String[] row : WitchTree.TABLE) {
                CharacterClass each = CharacterClass.valueOf(row[0]);
                PassiveTree.Node node = PassiveTree.get().getStart(each);
                ids.add(node.getId());
                note(String.format(java.util.Locale.ROOT, "AC8 %s: start node %d \"%s\" at (%.1f, %.1f); T:passiveskills %s "
                                + "PassiveSkillGraphId %s: id matches = %b", each, node.getId(), node.getName(), node.getX(),
                        node.getY(), row[3], row[1], String.valueOf(node.getId()).equals(row[1])));
            }
            note("AC8 seven classes, " + ids.size() + " start nodes: distinct = " + (ids.size() == 7));
        }
    }

    // AC12: the Ranger walks back and forth on the Strand for 300 updates and attacks the five Drowned
    // unarmed (a held left click on one) between her walks; her five sheets are loaded once.
    static class RangerFrameTime extends RangerScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private double[] walkA;
        private double[] walkB;
        private int attacks;
        private int sheetsBefore;
        private int rangerSheetsBefore;

        @Override
        protected String name() {
            return "g09_ranger_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(RANGER_NAME, CharacterClass.RANGER);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                walkA = openSpot(player.getFeetX() - 150, player.getFeetY());
                walkB = openSpot(player.getFeetX() + 150, player.getFeetY());
                for (int i = 0; i < 5; i++) {
                    double[] at = openSpot(player.getFeetX() - 160 + i * 80, player.getFeetY() + 90);
                    Monster drowned = new StandingMonster(at[0], at[1], 90 + i);
                    drowned.placeAt(at[0], at[1]);
                    zone.prepare(drowned);
                    zone.getInstance().addMonsterNow(drowned);
                    drowned.setMaximumLife(100000);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                sheetsBefore = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                rangerSheetsBefore = rangerSheetsLoaded();
                note("AC12 setup: the Ranger unarmed, five standing Drowned (life 100 000) about 90 px below; every "
                        + EVERY + " updates she attacks the next one (left click held 20 updates) then walks to one of two "
                        + "points 300 px apart. Sheets in memory before = " + sheetsBefore + ", the Ranger's five loaded = "
                        + rangerSheetsBefore);
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                game.getMouse().setLeftPressed(false);
                double damage = 0;
                for (Monster drowned : pack) {
                    damage += drowned.getMaximumLife() - drowned.getLife();
                }
                note(frameTimeSummary("AC12 " + RUN + " updates, the Ranger walking and attacking unarmed " + attacks
                        + " times (damage dealt to the Drowned " + Math.round(damage) + ")", frames));
                note(frameLimits("AC12", frames));
                int sheetsAfter = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                note("AC12 sheets in memory: before " + sheetsBefore + ", after " + sheetsAfter + " (equal = "
                        + (sheetsBefore == sheetsAfter) + "); the Ranger's five loaded before " + rangerSheetsBefore
                        + ", after " + rangerSheetsLoaded());
            });
        }

        private void step(int update) {
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
            }
            ZoneScene zone = zone();
            int phase = update % EVERY;
            if (phase == 0) {
                Monster target = pack.get(attacks % pack.size());
                game.getMouse().placeAt(zone.getCamera().toScreenX(target.getFeetX()),
                        zone.getCamera().toScreenY(target.getFeetY() - 30));
                game.getMouse().setLeftPressed(true);
                attacks++;
            } else if (phase == 20) {
                double[] to = (update / EVERY) % 2 == 0 ? walkA : walkB;
                game.getMouse().placeAt(zone.getCamera().toScreenX(to[0]), zone.getCamera().toScreenY(to[1]));
            }
            if (update == 150) {
                FrameCapture.request("g09_ranger_frame_time");
            }
        }

        private int rangerSheetsLoaded() {
            int loaded = 0;
            java.awt.Color light = zone().getInstance().getMap().getAmbient();
            for (String sheet : CharacterClass.RANGER.getSheets()) {
                loaded += ActorSprite.isLoaded(ActorSprite.sheetKey(sheet, light)) ? 1 : 0;
            }
            return loaded;
        }
    }
}
