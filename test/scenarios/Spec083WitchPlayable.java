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
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.actors.PassiveTree;
import Exile.ui.PassiveTreeScreen;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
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
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.effectsOf;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.gemsAnywhere;
import static scenarios.ScenarioSupport.kitAttack;
import static scenarios.ScenarioSupport.kitBag;
import static scenarios.ScenarioSupport.kitEquipment;
import static scenarios.ScenarioSupport.kitSockets;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 083-witch-playable:
// Make the Witch playable with her own sprites, start kit, start gem and place on the passive tree.
public final class Spec083WitchPlayable {
    private Spec083WitchPlayable() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("g07_witch_creation", WitchCreation::new);
        registry.register("g07_witch_strand", WitchStrand::new);
        registry.register("g07_witch_tree", WitchTree::new);
        registry.register("g07_witch_frame_time", WitchFrameTime::new);
    }

    // AC1, AC2: the creation screen with the Witch picked and the name Morwen; a click on each
    // greyed class leaves her picked.
    static class WitchCreation extends WitchScript {
        @Override
        protected String name() {
            return "g07_witch_creation";
        }

        @Override
        protected void script() {
            then(5, () -> note("scene = " + scene() + ", characters " + list() + " (empty temporary folder)"));
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> creation() != null, 2, () -> note("Create pressed: scene = " + scene() + ", picked at the start = "
                    + creation().getPicked().getDisplayName()));
            type(NAME);
            clickButton(() -> classButton(CharacterClass.WITCH));
            then(1, () -> note("AC1 clicked the Witch: picked = " + creation().getPicked().getDisplayName()));
            for (CharacterClass each : CharacterCreationScreen.ORDER) {
                if (each == CharacterClass.MARAUDER || each == CharacterClass.WITCH) {
                    continue;
                }
                clickButton(() -> classButton(each));
                then(1, () -> note("AC1 click on " + each.getDisplayName() + " (greyed = " + !classButton(each).isEnabled()
                        + "): picked after the click = " + creation().getPicked().getDisplayName() + " (Witch kept = "
                        + (creation().getPicked() == CharacterClass.WITCH) + ")"));
            }
            clickButton(() -> classButton(CharacterClass.WITCH));
            then(10, () -> {
                FrameCapture.request("g07_witch_creation");
                CharacterCreationScreen screen = creation();
                ClassTexts.Text text = ClassTexts.of(screen.getPicked());
                java.util.List<String> entries = new java.util.ArrayList<>();
                for (CharacterClass each : CharacterCreationScreen.ORDER) {
                    entries.add(each.getDisplayName() + (classButton(each).isEnabled() ? " (selectable)" : " (greyed)"));
                }
                note("AC1 shot g07_witch_creation: picked " + screen.getPicked().getDisplayName() + " (framed in gold), name "
                        + "field \"" + screen.getNameField().getText() + "\", Create enabled = "
                        + screen.getCreateButton().isEnabled() + "; entries " + entries);
                note("AC1 traits \"" + text.traits() + "\" (T:characters r1 TraitDescription), attributes \""
                        + text.attributes() + "\"; description lines " + screen.getDescription().getLines()
                        + " (T:characters r1 Description, table row " + text.tableRow() + ")");
                java.awt.Rectangle sprite = screen.spriteBox();
                note("AC1 sprite beside the panel: " + CharacterClass.WITCH.getIdleSheet() + " (the Witch's own idle sheet), box "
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

    // AC3-AC6, AC8-AC10: a new Witch on the Strand through the real start: her start, her bag, her
    // sheets, the corpse's gem, the chest's gem, Fireball used at a Drowned; her texts, her save,
    // and a new Marauder's start values beside the old ones.
    static class WitchStrand extends WitchScript {
        private GroundItem wand;
        private Container chest;
        private Monster target;
        private SkillEffects effects;
        private final double[] mana = new double[2];
        private String speechNote = "the speech never opened  <-- WRONG";

        @Override
        protected String name() {
            return "g07_witch_strand";
        }

        @Override
        protected void script() {
            createCharacter(NAME, CharacterClass.WITCH);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            then(4, this::noteStart);
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(6, () -> {
                FrameCapture.request("g07_witch_strand_inventory");
                Player player = player();
                note("AC3 shot g07_witch_strand_inventory: inventory open = " + zone().isInventoryOpen() + "; equipment "
                        + kitEquipment(player) + "; bag " + kitBag(player) + "; gems anywhere = " + gemsAnywhere(player));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(1, this::sheets);
            // The wand picked up by a click on its label (the real click path).
            then(1, () -> {
                wand = zone().getInstance().getGroundItems().get(0);
                int x = zone().getCamera().toScreenX(wand.x());
                int y = zone().getCamera().toScreenY(wand.y()) - 19;
                game.getMouse().placeAt(x, y);
                game.getMouse().setLeftPressed(true);
                note("AC6 click on the label of " + wand.item().getName() + " at screen (" + x + ", " + y + ")");
            });
            then(3, () -> {
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            thenWhen(() -> inBag(wand.item()), 2, () -> {
                Player player = player();
                player.getInventory().remove(wand.item());
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, wand.item());
                player.refreshSkills();
                note("AC6 the wand was picked up by its label (in the bag = true) and put in the weapon slot: "
                        + kitSockets(wand.item()) + "; " + kitAttack(player));
            });
            // The Dying Exile: the player beside him, a click on him (his weapon speech).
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
                speechNote = "AC8 the Dying Exile's speech to the Witch: key " + key + " (T:npctalk r175, text "
                        + "T:npctextaudio r154), class of the text = " + (NpcTalk.get().classOf(key) == null
                        ? "every class (the row's Characters list is empty)" : NpcTalk.get().classOf(key))
                        + "; shown text equals the table row = " + speech.getText().equals(NpcTalk.get().text(key))
                        + "; DyingExileScene.speechFor(" + DyingExileScene.NO_WEAPON_TEXT + ", Witch) equals T:npctextaudio "
                        + "r156 = " + DyingExileScene.speechFor(DyingExileScene.NO_WEAPON_TEXT, CharacterClass.WITCH)
                        .equals(NpcTalk.get().text(DyingExileScene.NO_WEAPON_TEXT)) + " (no fallback needed); first "
                        + "line \"" + speech.getLines().getLine(1) + "\"";
                player().setLifeForTesting(player().getMaximumLife());
            });
            // The corpse kills him; then it is killed (test set-up: one strong hit through the zone's hit path).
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
                FrameCapture.request("g07_witch_gem");
                GroundItem gem = zone().getExileScene().getGem();
                note(String.format(java.util.Locale.ROOT, "AC5 shot g07_witch_gem: the corpse dropped \"%s\" (%s, T:characters "
                                + "r1 StartSkillGem %d -> T:skillgems r0 SkillGemFireball) at (%.0f, %.0f), %.0f px from the "
                                + "player, on the screen at (%d, %d)", gem.item().getName(), gem.item().getBase().getGem(),
                        ClassStartItems.rowsOf(CharacterClass.WITCH).skillGemRow(), gem.x(), gem.y(),
                        Math.hypot(gem.x() - player().getFeetX(), gem.y() - player().getFeetY()),
                        zone().getCamera().toScreenX(gem.x()), zone().getCamera().toScreenY(gem.y())));
            });
            // The gem into the bag (the label click is the wand's above), then the Large Chest.
            then(1, () -> {
                GroundItem gem = zone().getExileScene().getGem();
                zone().getInstance().removeGroundItemNow(gem);
                player().getInventory().add(gem.item());
                for (Container container : zone().getInstance().getContainers()) {
                    if (container.getId().equals(Container.LARGE_CHEST_ID)) {
                        chest = container;
                    }
                }
                double[] spot = openSpot(chest.getFootX(), chest.getFootY() + 150);
                player().respawn(spot[0], spot[1]);
                paintGroundAround(zone(), player());
                note("AC6 the Fireball gem put in the bag: " + kitBag(player()));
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
                FrameCapture.request("g07_witch_chest");
                java.util.List<String> lying = new java.util.ArrayList<>();
                for (GroundItem item : zone().getInstance().getGroundItems()) {
                    if (Math.hypot(item.x() - chest.getFootX(), item.y() - chest.getFootY()) < 200) {
                        lying.add(item.item().getName());
                    }
                }
                note("AC5 shot g07_witch_chest: the Large Chest opened by a click (state " + chest.getState() + "), items "
                        + "dropped = " + chest.getItemsDropped() + ", on the ground by it " + lying + " (T:characters r1 "
                        + "StartSupportGem " + ClassStartItems.rowsOf(CharacterClass.WITCH).supportGemRow()
                        + " -> T:skillgems r342 SupportGemArcaneSurge)");
                GemType surge = GemType.ARCANE_SURGE;
                note("AC5 Arcane Surge Support level 1: name \"" + surge.getDisplayName() + "\" (T:baseitemtypes r1989 Name), "
                        + "colour " + surge.getColour() + " (T:skillgems r342 GemColour 3, Intelligence 100%), mana multiplier "
                        + surge.getCostMultiplier() + "% (T:grantedeffectsperlevel r51210 CostMultiplier 130), level "
                        + "requirement " + surge.getPlayerLevelFor(1) + " (r51210 PlayerLevelReq 1), mana threshold "
                        + surge.arcaneSurgeThreshold(1) + " and " + (int) surge.getValue(1) + "% more spell damage "
                        + "(T:grantedeffectstatsetsperlevel r50819 AdditionalStatsValues [15, 14]); tooltip "
                        + surge.tagLine() + " | " + surge.describe(1) + " (the value 14 is the table's; the wording of the "
                        + "\"more spell damage\" line is UNVERIFIED: skill_stat_descriptions.csd has no text for that stat, "
                        + "so it follows poewiki)");
            });
            // Arcane Surge picked up; Fireball socketed in the wand, used at a Drowned on open sand
            // away from the chest.
            then(1, () -> {
                Player player = player();
                for (GroundItem item : new java.util.ArrayList<>(zone().getInstance().getGroundItems())) {
                    if (item.item().getBase().getGem() == GemType.ARCANE_SURGE) {
                        zone().getInstance().removeGroundItemNow(item);
                        player.getInventory().add(item.item());
                    }
                }
                double[] clear = openSpot(chest.getFootX() - 350, chest.getFootY() + 200);
                player.respawn(clear[0], clear[1]);
                paintGroundAround(zone(), player);
            });
            then(3, () -> {
                Player player = player();
                Item fireball = null;
                for (Inventory.Placed placed : player.getInventory().getItems()) {
                    if (placed.item().getBase().getGem() == GemType.FIREBALL) {
                        fireball = placed.item();
                    }
                }
                player.getInventory().remove(fireball);
                wand.item().getSockets().get(0).setGem(fireball);
                player.refreshSkills();
                game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
                effects = effectsOf(zone());
                double[] spot = openSpot(player.getFeetX() - 280, player.getFeetY());
                target = new StandingMonster(spot[0], spot[1], 83);
                target.placeAt(spot[0], spot[1]);
                zone().prepare(target);
                zone().getInstance().addMonsterNow(target);
                player.setManaForTesting(player.getMaximumMana());
                note("AC6 Fireball socketed in the wand (" + kitSockets(wand.item()) + "); skill bar slot "
                        + slotOf(GemType.FIREBALL) + " key " + player.getSkillBar().getKeyName(slotOf(GemType.FIREBALL))
                        + "; a " + target.getName() + " placed at " + Math.round(Math.hypot(spot[0] - player.getFeetX(),
                        spot[1] - player.getFeetY())) + " px, life " + Math.round(target.getLife()));
            });
            then(3, () -> {
                zone().getCamera().centerOn(player().getFeetX(), player().getFeetY());
                game.getMouse().placeAt(zone().getCamera().toScreenX(target.getFeetX()),
                        zone().getCamera().toScreenY(target.getFeetY()));
                mana[0] = player().getMana();
                pressKey(game, player().getSkillBar().getKey(slotOf(GemType.FIREBALL)), true);
            });
            thenWhen(() -> effects.countProjectiles() > 0, 1, () -> {
                FrameCapture.request("g07_witch_fireball");
                pressKey(game, player().getSkillBar().getKey(slotOf(GemType.FIREBALL)), false);
                mana[1] = player().getMana();
                note("AC6 shot g07_witch_fireball: Fireballs in the air = " + effects.countProjectiles() + ", the Witch's "
                        + "state " + player().getState() + " (sheet " + player().getCharacterClass().getSheets()[2] + ")");
            });
            then(60, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
            then(1, () -> {
                Player player = player();
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                note(String.format(java.util.Locale.ROOT, "AC6 mana before %.2f, after the cast %.2f: spent %.2f with the "
                                + "regeneration of the cast's updates (%.3f an update); Fireball's level 1 cost %d (gem_levels.txt "
                                + "active FIREBALL 1, T:grantedeffectsperlevel); the Drowned hit = %b (life %.0f / %.0f, dead = %b)",
                        mana[0], mana[1], mana[0] - mana[1], regen, GemType.FIREBALL.getManaCost(1),
                        target.getLife() < target.getMaximumLife(), target.getLife(), target.getMaximumLife(), target.isDead()));
                note("AC6 Fireball explosions started = " + effects.getExplosionsStarted() + ", still flying "
                        + effects.countProjectiles() + ", zone effects now the same = " + (effects == effectsOf(zone()))
                        + ", player at " + Math.round(player.getFeetX()) + "," + Math.round(player.getFeetY())
                        + ", Drowned at " + Math.round(target.getFeetX()) + "," + Math.round(target.getFeetY()));
                // Arcane Surge linked: only the cost changes in the numbers (its buff is off; spec 098).
                Item surge = null;
                for (Inventory.Placed placed : player.getInventory().getItems()) {
                    if (placed.item().getBase().getGem() == GemType.ARCANE_SURGE) {
                        surge = placed.item();
                    }
                }
                player.getInventory().remove(surge);
                SkillStats alone = skillOf(GemType.FIREBALL).computeStats(player);
                wand.item().getSockets().get(1).setGem(surge);
                player.refreshSkills();
                SkillStats linked = skillOf(GemType.FIREBALL).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC5 Arcane Surge Support picked up and linked to Fireball: supports "
                                + "\"%s\", mana cost %.2f -> %.2f (x %d%%), damage %.0f-%.0f -> %.0f-%.0f (unchanged: the "
                                + "Arcane Surge buff is off)", skillOf(GemType.FIREBALL).describeSupports(), alone.manaCost, linked.manaCost,
                        GemType.ARCANE_SURGE.getCostMultiplier(), alone.minFire, alone.maxFire, linked.minFire, linked.maxFire));
            });
            then(1, () -> {
                note("AC5 gems for the Witch: corpse " + DyingExileScene.startGem(CharacterClass.WITCH) + ", chest "
                        + Container.startSupportGem(CharacterClass.WITCH) + "; for a Marauder: corpse "
                        + DyingExileScene.startGem(CharacterClass.MARAUDER) + " (T:skillgems r101), chest "
                        + Container.startSupportGem(CharacterClass.MARAUDER) + " (r340): unchanged = "
                        + (DyingExileScene.startGem(CharacterClass.MARAUDER) == GemType.HEAVY_STRIKE
                        && Container.startSupportGem(CharacterClass.MARAUDER) == GemType.RUTHLESS));
                note(speechNote);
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
                note("AC8 strings checked (character panel class line and rows, journal list and text, title list row): "
                        + checked + "; any says \"Marauder\" = " + marauder);
                zone().getCharacterPanel().toggle();
                zone().getJournalPanel().toggle();
            });
            then(2, this::save);
            then(1, this::marauder);
        }

        private void noteStart() {
            FrameCapture.request("g07_witch_strand_start");
            Player player = player();
            CharacterClass.Row row = CharacterClass.WITCH.getRow();
            Stats stats = player.getStats();
            CharacterClass witch = player.getCharacterClass();
            boolean equal = witch.getBaseLife() == row.life() && witch.getBaseMana() == row.mana()
                    && stats.getInt(Stat.STRENGTH) == row.strength() && stats.getInt(Stat.DEXTERITY) == row.dexterity()
                    && stats.getInt(Stat.INTELLIGENCE) == row.intelligence();
            note("AC3 shot g07_witch_strand_start: class " + witch.getDisplayName() + ", name " + player.getName()
                    + ", base life " + witch.getBaseLife() + ", base mana " + witch.getBaseMana() + ", Strength "
                    + stats.getInt(Stat.STRENGTH) + ", Dexterity " + stats.getInt(Stat.DEXTERITY) + ", Intelligence "
                    + stats.getInt(Stat.INTELLIGENCE) + " (T:characters r1 BaseMaxLife " + row.life() + ", BaseMaxMana "
                    + row.mana() + ", " + row.strength() + "/" + row.dexterity() + "/" + row.intelligence() + "; equal = "
                    + equal + "). Maximum life " + player.getMaximumLife() + " and mana " + player.getMaximumMana()
                    + " on the globes: the base plus the level 1 life and mana per level and the attributes' bonuses "
                    + "(Strength: life, Intelligence: mana), as for the Marauder");
            note("AC3 bare hands " + kitAttack(player) + " (T:characters r1 MinDamage " + row.minDamage() + ", MaxDamage "
                    + row.maxDamage() + ", WeaponSpeed " + row.attackTimeMillis() + " ms); weapon slot "
                    + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null ? "empty" : "FULL  <-- WRONG")
                    + "; sprite sheets " + java.util.Arrays.toString(player.getCharacterClass().getSheets()));
            for (GroundItem item : zone().getInstance().getGroundItems()) {
                note(String.format(java.util.Locale.ROOT, "AC3 on the ground: \"%s\" (%s), %.0f px from the player (within "
                                + "300 = %b), %s", item.item().getName(), item.item().getBase(),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()) <= 300, kitSockets(item.item())));
            }
            // Measured as in AC4: the idle figure's top above the feet line, facing DOWN, frame 0.
            int witchFigure = figureHeight(CharacterClass.WITCH.getIdleSheet(), 0, 0);
            int marauderFigure = figureHeight(CharacterClass.MARAUDER.getIdleSheet(), 0, 0);
            note(String.format(java.util.Locale.ROOT, "AC3 the Witch's idle figure %d px tall on the screen, the Marauder's "
                            + "%d px (idle, facing DOWN, frame 0, top above the feet line): ratio %.3f, same height +-10%% = %b",
                    witchFigure, marauderFigure, witchFigure / (double) marauderFigure,
                    Math.abs(witchFigure / (double) marauderFigure - 1) <= 0.10));
        }

        // AC4: each sheet's numbers, the heights against the Marauder's, and the picture of them.
        private void sheets() {
            String[] witch = CharacterClass.WITCH.getSheets();
            String[] marauder = CharacterClass.MARAUDER.getSheets();
            for (int i = 0; i < witch.length; i++) {
                java.util.Properties settings = GameFiles.readProperties(witch[i] + ".properties");
                int frames = GameFiles.number(settings, "frameCount");
                note("AC4 " + sheetSettings(witch[i]) + "; facing DOWN frame 0: figure " + figureHeight(witch[i], 0, 0)
                        + " px tall, lowest pixel " + lowestBelowFeet(witch[i], 0, 0) + " px below the feet line; last frame: "
                        + figureHeight(witch[i], 0, frames - 1) + " px tall");
            }
            for (int i = 0; i < 3; i++) {
                note("AC4 for comparison, the Marauder's " + marauder[i] + " facing DOWN frame 0: figure "
                        + figureHeight(marauder[i], 0, 0) + " px tall, lowest pixel " + lowestBelowFeet(marauder[i], 0, 0)
                        + " px below the feet line (the same renderer: a foot set forward of the origin shows below it "
                        + "at the 45 degree camera)");
            }
            int witchHeight = figureHeight(witch[0], 0, 0);
            int marauderHeight = figureHeight(marauder[0], 0, 0);
            int witchFrame = GameFiles.number(GameFiles.readProperties(witch[0] + ".properties"), "frameHeight");
            int marauderFrame = GameFiles.number(GameFiles.readProperties(marauder[0] + ".properties"), "frameHeight");
            double ratio = witchHeight / (double) marauderHeight;
            // The same action for both: the run sheets, every frame facing DOWN, tallest figure.
            int witchRun = tallestFigure(witch[1]);
            int marauderRun = tallestFigure(marauder[1]);
            note(String.format(java.util.Locale.ROOT, "AC4 witch_vs_marauder_height_ratio = %.3f (idle, facing DOWN, frame 0: "
                            + "figure %d px against %d px, top above the feet line); within 10%% = %b. Same action check: run "
                            + "sheets, tallest figure facing DOWN %d px against %d px = %.3f (the models' ratio 0.846 within 5%% "
                            + "= %b). Frame heights "
                            + "%d against %d = %.3f (a frame is sized to hold the whole clip's motion, so it is not the "
                            + "figure's height). The models: witch.sm bbox height 161.1 units, warrior.sm 190.5 (= %.3f), "
                            + "both at size 100 in int.ao / str.ao", ratio, witchHeight, marauderHeight,
                    Math.abs(ratio - 1) <= 0.10, witchRun, marauderRun, witchRun / (double) marauderRun,
                    Math.abs(witchRun / (double) marauderRun / (161.12 / 190.53) - 1) <= 0.05, witchFrame, marauderFrame,
                    witchFrame / (double) marauderFrame, 161.12 / 190.53));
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
                drawFrame(g, witch[0], facing.ordinal(), 0, facing.ordinal() * cell, 20, cell, "idle " + facing);
            }
            int x = 0;
            String[] labels = {"run", "attack", "flinch", "death"};
            for (int i = 1; i < witch.length; i++) {
                int frames = GameFiles.number(GameFiles.readProperties(witch[i] + ".properties"), "frameCount");
                for (int column : new int[]{0, frames / 2, frames - 1}) {
                    drawFrame(g, witch[i], 0, column, x, cell + 40, cell, labels[i - 1] + " " + column + "/" + frames);
                    x += cell;
                }
            }
            g.dispose();
            FrameCapture.save("g07_witch_sheets", picture);
            note("AC4 g07_witch_sheets.png: top row the idle sheet's eight facings (frame 0), bottom row run, attack, "
                    + "flinch and death facing DOWN (first, middle and last frame); the red line is each sheet's feet line");
        }

        private void save() {
            CharacterSave.Written written = game.saveCharacter("g07 check");
            java.nio.file.Path file = game.getCharacters().fileOf(NAME);
            CharacterList list = new CharacterList(folder);
            CharacterList.Entry entry = list.find(NAME);
            String text = read(file);
            try {
                CharacterSave.Loaded loaded = CharacterSave.read(text);
                note("AC9 the Witch saved = " + (written != null) + " (" + file.getFileName() + ", \"class\": \""
                        + player().getCharacterClass().getDisplayName() + "\"); the list read again shows \""
                        + (entry == null ? "nothing" : entry.describe()) + "\" (= \"Level 1 Witch\": "
                        + (entry != null && entry.describe().equals("Level 1 Witch")) + "); the file loaded: class "
                        + loaded.player().getCharacterClass().getDisplayName() + ", sheets "
                        + java.util.Arrays.toString(loaded.player().getCharacterClass().getSheets()));
            } catch (CharacterSave.BadFile e) {
                note("AC9 the saved file could not be read back: " + e.getMessage() + "  <-- WRONG");
            }
        }

        // AC10: a new Marauder made in the same run, his first values against the old ones.
        private void marauder() {
            Player marauder = new Player(CharacterClass.MARAUDER, 0, 0);
            StartingKit.give(marauder);
            Item weapon = StartingKit.startWeapon(CharacterClass.MARAUDER);
            Stats stats = marauder.getStats();
            String now = "class " + marauder.getCharacterClass().getDisplayName() + ", base life "
                    + marauder.getCharacterClass().getBaseLife() + ", base mana " + marauder.getCharacterClass().getBaseMana()
                    + ", maximum life " + marauder.getMaximumLife() + ", maximum mana " + marauder.getMaximumMana()
                    + ", attributes " + stats.getInt(Stat.STRENGTH) + "/"
                    + stats.getInt(Stat.DEXTERITY) + "/" + stats.getInt(Stat.INTELLIGENCE) + ", ground weapon "
                    + weapon.getName() + " (" + sockets(weapon) + "), drop gems "
                    + DyingExileScene.startGem(CharacterClass.MARAUDER).getDisplayName() + " and "
                    + Container.startSupportGem(CharacterClass.MARAUDER).getDisplayName() + ", sheets "
                    + marauder.getCharacterClass().getSheets()[0] + "...";
            String old = "class Marauder, base life 38, base mana 34, maximum life 66, maximum mana 47, attributes 32/14/14, ground weapon Driftwood Club (R-R), drop "
                    + "gems Heavy Strike and Ruthless Support, sheets poe/marauder/marauder_idle_unarmed...";
            note("AC10 a new Marauder now: " + now);
            note("AC10 before this item:  " + old + "; equal = " + now.equals(old) + "; equipment " + kitEquipment(marauder)
                    + ", bag " + kitBag(marauder));
        }

    }

    // AC7: the Witch's passive tree, opened with P on her start, then zoomed out; every class's start.
    static class WitchTree extends WitchScript {
        // T:passiveskills rows of the class starts (Id, PassiveSkillGraphId, Name, Characters).
        static final String[][] TABLE = {
                {"MARAUDER", "47175", "MARAUDER", "r323 marauder594"}, {"WITCH", "54447", "WITCH", "r324 witch595"},
                {"RANGER", "50459", "RANGER", "r325 ranger596"}, {"DUELIST", "50986", "DUELIST", "r326 duelist597"},
                {"TEMPLAR", "61525", "TEMPLAR", "r327 templar598"}, {"SHADOW", "44683", "SIX", "r391 six704"},
                {"SCION", "58833", "Seven", "r881 seven1490"}};

        @Override
        protected String name() {
            return "g07_witch_tree";
        }

        @Override
        protected void script() {
            createCharacter(NAME, CharacterClass.WITCH);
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
                FrameCapture.request("g07_witch_tree_start");
                note(String.format(java.util.Locale.ROOT, "AC7 shot g07_witch_tree_start: the tree opened with P: open = %b, "
                                + "zoom %.2f; the Witch's start %d (%s) drawn at screen (%d, %d), the screen centre (%d, %d): "
                                + "within 2 px = %b; medallion piece StartNode_int (resources/poe/ui/tree, G06); bubbles drawn %s "
                                + "on node %s (14, 14, 32 = %b)", tree.isOpen(), tree.getZoom(), start.getId(), start.getName(),
                        at.x, at.y, centreX, centreY, Math.abs(at.x - centreX) <= 2 && Math.abs(at.y - centreY) <= 2,
                        java.util.Arrays.toString(tree.getLastBubbles()), tree.getLastBubbleNode() == null ? "none"
                                : tree.getLastBubbleNode().getId(), java.util.Arrays.equals(tree.getLastBubbles(),
                                new int[]{14, 14, 32})));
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
                FrameCapture.request("g07_witch_tree");
                note(String.format(java.util.Locale.ROOT, "AC7 shot g07_witch_tree: zoomed out (%.2f) on the middle of the "
                                + "tree (y %.0f to %.0f); the Witch's start at screen (%d, %d): its y %.0f is %.0f%% of the way "
                                + "from the tree's top to its bottom (near the top); bubbles %s", tree.getZoom(), all.getMinY(),
                        all.getMaxY(), at.x, at.y, start.getY(), 100 * (start.getY() - all.getMinY())
                                / (all.getMaxY() - all.getMinY()), java.util.Arrays.toString(tree.getLastBubbles())));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
        }

        private void noteStarts() {
            java.util.Set<Integer> ids = new java.util.HashSet<>();
            for (String[] row : TABLE) {
                CharacterClass each = CharacterClass.valueOf(row[0]);
                PassiveTree.Node node = PassiveTree.get().getStart(each);
                ids.add(node.getId());
                PassiveTree.Group group = PassiveTree.get().getGroup(node.getGroup());
                note(String.format(java.util.Locale.ROOT, "AC7 %s: start node %d \"%s\" at (%.1f, %.1f), group %d at (%.1f, "
                                + "%.1f); T:passiveskills %s PassiveSkillGraphId %s Name %s: id and name match = %b", each,
                        node.getId(), node.getName(), node.getX(), node.getY(), group.id(), group.x(), group.y(), row[3],
                        row[1], row[2], String.valueOf(node.getId()).equals(row[1]) && node.getName().equalsIgnoreCase(row[2])));
            }
            note("AC7 seven classes, " + ids.size() + " start nodes: distinct = " + (ids.size() == 7));
        }
    }

    // AC12: the Witch walks back and forth on the Strand for 300 updates and casts Fireball at five
    // Drowned every 40 updates; her five sheets are loaded once.
    static class WitchFrameTime extends WitchScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private SkillEffects effects;
        private Item fireball;
        private double[] walkA;
        private double[] walkB;
        private int casts;
        private int sheetsBefore;
        private int witchSheetsBefore;

        @Override
        protected String name() {
            return "g07_witch_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(NAME, CharacterClass.WITCH);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                // The wand off the beach (test set-up), Fireball in its first socket.
                GroundItem wand = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(wand);
                fireball = ItemGenerator.gem(GemType.FIREBALL);
                wand.item().getSockets().get(0).setGem(fireball);
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, wand.item());
                player.refreshSkills();
                game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
                effects = effectsOf(zone);
                walkA = open(player.getFeetX() - 150, player.getFeetY());
                walkB = open(player.getFeetX() + 150, player.getFeetY());
                for (int i = 0; i < 5; i++) {
                    double[] at = open(player.getFeetX() - 200 + i * 100, player.getFeetY() + 300);
                    Monster drowned = new StandingMonster(at[0], at[1], 90 + i);
                    drowned.placeAt(at[0], at[1]);
                    zone.prepare(drowned);
                    zone.getInstance().addMonsterNow(drowned);
                    drowned.setMaximumLife(100000);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                sheetsBefore = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                witchSheetsBefore = witchSheetsLoaded();
                note("AC12 setup: the Witch with Fireball in the wand, five standing Drowned (life 100 000) about 300 px "
                        + "below; she walks between two points 300 px apart and casts at the next Drowned every " + EVERY
                        + " updates (mana filled before each cast: test set-up). Sheets in memory before = " + sheetsBefore
                        + ", the Witch's five loaded = " + witchSheetsBefore);
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                game.getMouse().setLeftPressed(false);
                note(frameTimeSummary("AC12 " + RUN + " updates, the Witch walking and casting " + casts + " Fireballs",
                        frames));
                note(frameLimits("AC12", frames));
                int sheetsAfter = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                note("AC12 sheets in memory: before " + sheetsBefore + ", after " + sheetsAfter + " (equal = "
                        + (sheetsBefore == sheetsAfter) + "); the Witch's five loaded before " + witchSheetsBefore
                        + ", after " + witchSheetsLoaded() + "; explosions started " + effects.getExplosionsStarted());
            });
        }

        private void step(int update) {
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
            }
            Player player = player();
            ZoneScene zone = zone();
            int key = player.getSkillBar().getKey(0);
            int phase = update % EVERY;
            if (phase == 0) {
                game.getMouse().setLeftPressed(false);
                Monster target = pack.get(casts % pack.size());
                player.setManaForTesting(player.getMaximumMana());
                game.getMouse().placeAt(zone.getCamera().toScreenX(target.getFeetX()),
                        zone.getCamera().toScreenY(target.getFeetY() - 40));
                pressKey(game, key, true);
                casts++;
            } else if (phase == 2) {
                pressKey(game, key, false);
            } else if (phase == 20) {
                double[] to = (update / EVERY) % 2 == 0 ? walkA : walkB;
                game.getMouse().placeAt(zone.getCamera().toScreenX(to[0]), zone.getCamera().toScreenY(to[1]));
                game.getMouse().setLeftPressed(true);
            }
            if (update == 150) {
                FrameCapture.request("g07_witch_frame_time");
            }
        }

        private int witchSheetsLoaded() {
            int loaded = 0;
            java.awt.Color light = zone().getInstance().getMap().getAmbient();
            for (String sheet : CharacterClass.WITCH.getSheets()) {
                loaded += ActorSprite.isLoaded(ActorSprite.sheetKey(sheet, light)) ? 1 : 0;
            }
            return loaded;
        }

        private double[] open(double x, double y) {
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
}
