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
import Exile.combat.Damageable;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.combat.FlaskCharges;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.combat.HolyArmament;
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

// The capture scenarios of spec 103-templar-playable:
// Make the Templar playable with her own sprites, Driftwood Sceptre, Holy Strike and Hallow Support.
public final class Spec103TemplarPlayable {
    private Spec103TemplarPlayable() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("g12_templar_creation", TemplarCreation::new);
        registry.register("g12_templar_strand", TemplarStrand::new);
        registry.register("g12_templar_tree", TemplarTree::new);
        registry.register("g12_holy_strike", G12HolyStrike::new);
        registry.register("g12_templar_frame_time", TemplarFrameTime::new);
    }

    // A Drowned that thinks as any (walks to the player and attacks) and counts at whom each blow is aimed.
    static class AimCountingDrowned extends Monster {
        private int atPlayer;
        private int atOther;

        AimCountingDrowned(double x, double y, long seed) {
            super(x, y, seed);
        }

        @Override
        public boolean rollsToHit(Damageable target) {
            if (target instanceof Player) {
                atPlayer++;
            } else {
                atOther++;
            }
            return super.rollsToHit(target);
        }
    }

    // AC1, AC2: the creation screen with the Templar picked and the name Aurelia; a click on the greyed Scion leaves
    // her picked.
    static class TemplarCreation extends TemplarScript {
        @Override
        protected String name() {
            return "g12_templar_creation";
        }

        @Override
        protected void script() {
            then(5, () -> note("scene = " + scene() + ", characters " + list() + " (empty temporary folder)"));
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> creation() != null, 2, () -> note("Create pressed: scene = " + scene() + ", picked at the start = "
                    + creation().getPicked().getDisplayName()));
            type(TEMPLAR_NAME);
            clickButton(() -> classButton(CharacterClass.TEMPLAR));
            then(1, () -> note("AC1 clicked the Templar: picked = " + creation().getPicked().getDisplayName()));
            for (CharacterClass each : CharacterCreationScreen.ORDER) {
                if (CharacterCreationScreen.isSelectable(each)) {
                    continue;
                }
                clickButton(() -> classButton(each));
                then(1, () -> note("AC1 click on " + each.getDisplayName() + " (greyed = " + !classButton(each).isEnabled()
                        + "): picked after the click = " + creation().getPicked().getDisplayName() + " (Templar kept = "
                        + (creation().getPicked() == CharacterClass.TEMPLAR) + ")"));
            }
            clickButton(() -> classButton(CharacterClass.TEMPLAR));
            then(10, () -> {
                FrameCapture.request("g12_templar_creation");
                CharacterCreationScreen screen = creation();
                ClassTexts.Text text = ClassTexts.of(screen.getPicked());
                java.util.List<String> entries = new java.util.ArrayList<>();
                for (CharacterClass each : CharacterCreationScreen.ORDER) {
                    entries.add(each.getDisplayName() + (classButton(each).isEnabled() ? " (selectable)" : " (greyed)"));
                }
                note("AC1 shot g12_templar_creation: picked " + screen.getPicked().getDisplayName() + " (framed in gold), "
                        + "name field \"" + screen.getNameField().getText() + "\", Create enabled = "
                        + screen.getCreateButton().isEnabled() + "; entries " + entries);
                java.util.List<String> lines = screen.getDescription().getLines();
                note("AC1 traits \"" + text.traits() + "\" (T:characters r6 TraitDescription \"Traits: Strength, "
                        + "Intelligence\": " + text.traits().equals("Traits: Strength, Intelligence") + "), attributes \""
                        + text.attributes() + "\" (\"Strength 23, Dexterity 14, Intelligence 23\": "
                        + text.attributes().equals("Strength 23, Dexterity 14, Intelligence 23") + "); description lines "
                        + lines + " (T:characters r6 Description, table row " + text.tableRow() + "; starts \"You swore, "
                        + "sinew and soul, to serve God\" = " + (!lines.isEmpty() && lines.get(0).startsWith(
                        "You swore, sinew and soul, to serve God")) + ")");
                java.awt.Rectangle sprite = screen.spriteBox();
                note("AC1 sprite beside the panel: " + CharacterClass.TEMPLAR.getIdleSheet() + " (the Templar's own idle "
                        + "sheet, rendered from art/models/characters/" + CharacterClass.TEMPLAR.getModelFolder()
                        + "/templar.sm), box " + box(sprite) + ", left of the info panel (x "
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

    // AC3-AC6, AC12, AC13: a new Templar on the Strand through the real start: her start, her bag, her sheets, the
    // corpse's gem, the chest's gem, Holy Strike's tooltip, the sceptre with both gems socketed; her texts, her save,
    // and a new Marauder's, Witch's, Ranger's, Duelist's and Shadow's start values.
    static class TemplarStrand extends TemplarScript {
        // The bag cells the two gems are put in for their tooltips (open cells right of the scrolls).
        private static final int GEM_COLUMN = 8;
        private static final int GEM_ROW = 2;
        private GroundItem ground;
        private Container chest;

        @Override
        protected String name() {
            return "g12_templar_strand";
        }

        @Override
        protected void script() {
            createCharacter(TEMPLAR_NAME, CharacterClass.TEMPLAR);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            then(4, this::noteStart);
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(6, () -> {
                FrameCapture.request("g12_templar_strand_inventory");
                Player player = player();
                note("AC3 shot g12_templar_strand_inventory: inventory open = " + zone().isInventoryOpen() + "; equipment "
                        + kitEquipment(player) + "; bag " + kitBag(player) + "; gems anywhere = " + gemsAnywhere(player));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_I, false));
            then(1, this::sheets);
            // The sceptre picked up by a click on its label (the real click path).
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
                sceptre = ground.item();
                note("AC3 the sceptre was picked up by its label: in the bag = true, " + kitSockets(sceptre));
                player.getInventory().remove(sceptre);
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, sceptre);
                player.refreshSkills();
                boolean equal = player.getAttackMinDamage() == 8 && player.getAttackMaxDamage() == 11
                        && player.getAttackTimeMillis() == 833 && sceptre.getBase().getCriticalChance() == 7
                        && player.getReachUnits() == 11;
                note(f("AC3 with the Driftwood Sceptre (%s, weapon class %s) the Templar shows %s, critical %.2f%%, range "
                                + "%d units (T:weapontypes r201 Sceptre1: DamageMin 8, DamageMax 11, Speed 833 ms, Critical "
                                + "700, RangeMax 11: equal = %b)", sceptre.getBase(), player.getWeaponClass(), kitAttack(player),
                        sceptre.getBase().getCriticalChance(), player.getReachUnits(), equal));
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
                note("AC12 the Dying Exile's speech to the Templar (the sceptre in her hand): key " + key + " (T:npctalk "
                        + "r175, text T:npctextaudio r154), class of the text = " + (NpcTalk.get().classOf(key) == null
                        ? "every class (the row's Characters list is empty)" : NpcTalk.get().classOf(key))
                        + "; shown text equals the table row = " + speech.getText().equals(NpcTalk.get().text(key))
                        + "; first line \"" + speech.getLines().getLine(1) + "\"; says \"Marauder\" = "
                        + speech.getText().contains("Marauder") + "; DyingExileScene.speechFor(" + bare + ", Templar) "
                        + "equals T:npctextaudio r156 = " + DyingExileScene.speechFor(bare, CharacterClass.TEMPLAR)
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
                FrameCapture.request("g12_templar_gem");
                GroundItem gem = zone().getExileScene().getGem();
                note(f("AC5 shot g12_templar_gem: the corpse dropped \"%s\" (%s, T:characters r6 StartSkillGem %d -> "
                                + "T:skillgems r744 SkillGemHolyStrike) at (%.0f, %.0f), %.0f px from the player, on the "
                                + "screen at (%d, %d)", gem.item().getName(), gem.item().getBase().getGem(),
                        ClassStartItems.rowsOf(CharacterClass.TEMPLAR).skillGemRow(), gem.x(), gem.y(),
                        Math.hypot(gem.x() - player().getFeetX(), gem.y() - player().getFeetY()),
                        zone().getCamera().toScreenX(gem.x()), zone().getCamera().toScreenY(gem.y())));
            });
            // The gem into the bag, then the Large Chest.
            then(1, () -> {
                GroundItem gem = zone().getExileScene().getGem();
                zone().getInstance().removeGroundItemNow(gem);
                holyGem = gem.item();
                player().getInventory().add(holyGem);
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
                FrameCapture.request("g12_templar_chest");
                java.util.List<String> lying = new java.util.ArrayList<>();
                for (GroundItem item : zone().getInstance().getGroundItems()) {
                    if (Math.hypot(item.x() - chest.getFootX(), item.y() - chest.getFootY()) < 200) {
                        lying.add(item.item().getName());
                    }
                }
                note("AC5 shot g12_templar_chest: the Large Chest opened by a click (state " + chest.getState() + "), items "
                        + "dropped = " + chest.getItemsDropped() + ", on the ground by it " + lying + " (T:characters r6 "
                        + "StartSupportGem " + ClassStartItems.rowsOf(CharacterClass.TEMPLAR).supportGemRow()
                        + " -> T:skillgems r854 SupportGemHallow, named Hallow Support)");
                note("AC5 gems dropped: the Templar's corpse " + DyingExileScene.startGem(CharacterClass.TEMPLAR)
                        + ", chest " + Container.startSupportGem(CharacterClass.TEMPLAR) + "; a new Marauder's corpse "
                        + DyingExileScene.startGem(CharacterClass.MARAUDER) + ", chest "
                        + Container.startSupportGem(CharacterClass.MARAUDER) + "; a new Witch's corpse "
                        + DyingExileScene.startGem(CharacterClass.WITCH) + ", chest "
                        + Container.startSupportGem(CharacterClass.WITCH) + "; a new Ranger's corpse "
                        + DyingExileScene.startGem(CharacterClass.RANGER) + ", chest "
                        + Container.startSupportGem(CharacterClass.RANGER) + "; a new Duelist's corpse "
                        + DyingExileScene.startGem(CharacterClass.DUELIST) + ", chest "
                        + Container.startSupportGem(CharacterClass.DUELIST) + "; a new Shadow's corpse "
                        + DyingExileScene.startGem(CharacterClass.SHADOW) + ", chest "
                        + Container.startSupportGem(CharacterClass.SHADOW) + ": the other five unchanged = "
                        + (DyingExileScene.startGem(CharacterClass.MARAUDER) == GemType.HEAVY_STRIKE
                        && Container.startSupportGem(CharacterClass.MARAUDER) == GemType.RUTHLESS
                        && DyingExileScene.startGem(CharacterClass.WITCH) == GemType.FIREBALL
                        && Container.startSupportGem(CharacterClass.WITCH) == GemType.ARCANE_SURGE
                        && DyingExileScene.startGem(CharacterClass.RANGER) == GemType.BURNING_ARROW
                        && Container.startSupportGem(CharacterClass.RANGER) == GemType.MOMENTUM
                        && DyingExileScene.startGem(CharacterClass.DUELIST) == GemType.DOUBLE_STRIKE
                        && Container.startSupportGem(CharacterClass.DUELIST) == GemType.CHANCE_TO_BLEED
                        && DyingExileScene.startGem(CharacterClass.SHADOW) == GemType.VIPER_STRIKE
                        && Container.startSupportGem(CharacterClass.SHADOW) == GemType.CHANCE_TO_POISON));
            });
            // Hallow picked up; both gems put side by side in the bag, the inventory opened on them.
            then(1, () -> {
                Player player = player();
                for (GroundItem item : new java.util.ArrayList<>(zone().getInstance().getGroundItems())) {
                    if (item.item().getBase().getGem() == GemType.HALLOW) {
                        zone().getInstance().removeGroundItemNow(item);
                        hallowGem = item.item();
                    }
                }
                player.getInventory().remove(holyGem);
                boolean placed = player.getInventory().place(holyGem, GEM_COLUMN, GEM_ROW)
                        && player.getInventory().place(hallowGem, GEM_COLUMN + 1, GEM_ROW);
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
            then(4, this::holyStrikeTooltip);
            // Holy Strike and Hallow in the worn sceptre's two linked sockets.
            then(1, () -> {
                Player player = player();
                player.getInventory().remove(holyGem);
                player.getInventory().remove(hallowGem);
                sceptre.getSockets().get(0).setGem(holyGem);
                sceptre.getSockets().get(1).setGem(hallowGem);
                player.refreshSkills();
                game.getMouse().placeAt(INVENTORY_MOUSE.x, INVENTORY_MOUSE.y);
                Skill skill = skillOf(GemType.HOLY_STRIKE);
                SkillStats stats = skill == null ? null : skill.computeStats(player);
                note(f("AC6 Holy Strike and Hallow socketed in the Driftwood Sceptre: %s; the link accepted = %b "
                                + "(supports \"%s\"); mana cost with the support %.2f (6 x %d%% = 6.6: equal = %b), shown "
                                + "\"%s\" (7 = %b: SkillStats.costText rounds it, as Ruthless's 7 x 1.2 = 8.4 -> 8; "
                                + "T:grantedeffectsperlevel r80961 CostMultiplier 110); flame %d ms on each hit",
                        kitSockets(sceptre), skill != null && skill.hasSupport(GemType.HALLOW),
                        skill == null ? "none" : skill.describeSupports(), stats == null ? 0 : stats.manaCost,
                        GemType.HALLOW.getCostMultiplier(), stats != null && Math.abs(stats.manaCost - 6.6) < 1e-9,
                        stats == null ? "-" : stats.costText(), stats != null && stats.shownManaCost() == 7,
                        stats == null ? 0 : stats.hallowingFlameMillis));
                note("AC6 Hallow Support's allowed types (T:grantedeffects r13080 AllowedActiveSkillTypes Melee; "
                        + "ExcludedActiveSkillTypes SummonsTotem, RemoteMined, OtherThingUsesSkill, Trapped; GemType.supports "
                        + "follows the Melee tag) -> link accepted for Holy Strike "
                        + GemType.HALLOW.supports(GemType.HOLY_STRIKE.getTags()) + ", Heavy Strike "
                        + GemType.HALLOW.supports(GemType.HEAVY_STRIKE.getTags()) + ", Double Strike "
                        + GemType.HALLOW.supports(GemType.DOUBLE_STRIKE.getTags()) + ", Viper Strike "
                        + GemType.HALLOW.supports(GemType.VIPER_STRIKE.getTags()) + ", Molten Strike "
                        + GemType.HALLOW.supports(GemType.MOLTEN_STRIKE.getTags()) + "; refused for Burning Arrow "
                        + GemType.HALLOW.supports(GemType.BURNING_ARROW.getTags()) + " (a bow attack: tags "
                        + GemType.BURNING_ARROW.getTags() + ", no Melee), Fireball "
                        + GemType.HALLOW.supports(GemType.FIREBALL.getTags()) + " (a spell), Decoy Totem "
                        + GemType.HALLOW.supports(GemType.DECOY_TOTEM.getTags()));
                linkedTo(GemType.HEAVY_STRIKE, CharacterClass.MARAUDER);
                linkedTo(GemType.DOUBLE_STRIKE, CharacterClass.DUELIST);
                linkedTo(GemType.BURNING_ARROW, CharacterClass.RANGER);
                linkedTo(GemType.FIREBALL, CharacterClass.WITCH);
            });
            then(3, () -> FrameCapture.request("g12_templar_sockets"));
            then(1, () -> note("AC6 shot g12_templar_sockets: the inventory open with the Driftwood Sceptre in the weapon "
                    + "slot, Holy Strike (red) and Hallow Support (red) in its linked sockets"));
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
                note("AC12 strings checked (character panel class line and rows, journal list and text, title list row): "
                        + checked + "; any says \"Marauder\" = " + marauder);
                zone().getCharacterPanel().toggle();
                zone().getJournalPanel().toggle();
            });
            then(2, this::save);
            then(1, () -> {
                compare(CharacterClass.MARAUDER, "class Marauder, base life 38, base mana 34, maximum life 66, maximum "
                        + "mana 47, attributes 32/14/14, ground weapon Driftwood Club (R-R), drop gems Heavy Strike and "
                        + "Ruthless Support, sheets poe/marauder/marauder_idle_unarmed...", "spec 019 / 083 / 099 / 101 / 102");
                compare(CharacterClass.WITCH, "class Witch, base life 38, base mana 34, maximum life 57, maximum mana 56, "
                        + "attributes 14/14/32, ground weapon Driftwood Wand (B-B), drop gems Fireball and Arcane Surge "
                        + "Support, sheets poe/witch/witch_idle_unarmed...", "spec 083 / 099 / 101 / 102");
                compare(CharacterClass.RANGER, "class Ranger, base life 38, base mana 34, maximum life 57, maximum mana 47, "
                        + "attributes 14/32/14, ground weapon Crude Bow (G-G), drop gems Burning Arrow and Momentum "
                        + "Support, sheets poe/ranger/ranger_idle_unarmed...", "spec 099 / 101 / 102");
                compare(CharacterClass.DUELIST, "class Duelist, base life 38, base mana 34, maximum life 61, maximum mana "
                        + "47, attributes 23/23/14, ground weapon Rusted Sword (G-R), drop gems Double Strike and Chance to "
                        + "Bleed Support, sheets poe/duelist/duelist_idle_unarmed...", "spec 101 / 102");
                compare(CharacterClass.SHADOW, "class Shadow, base life 38, base mana 34, maximum life 57, maximum mana "
                        + "51, attributes 14/23/23, ground weapon Glass Shank (G-G), drop gems Viper Strike and Chance to "
                        + "Poison Support, sheets poe/shadow/shadow_idle_unarmed...", "spec 102");
                otherSkills();
                SkillStats strike = G09bBurningArrow.startSkill(new Player(CharacterClass.DUELIST, 0, 0),
                        GemType.DOUBLE_STRIKE);
                Damage strikeHit = strike.rollHit(new java.util.Random(7));
                note(f("AC13 a new Duelist's Double Strike: mana %.2f, damage %.4f-%.4f physical per strike, one strike "
                                + "(seed 7) %.3f; spec 101's log: mana 7, 5.9821 to 13.4597: equal = %b", strike.manaCost,
                        strike.minPhysical, strike.maxPhysical, strikeHit.physical(), strike.manaCost == 7
                                && Math.abs(strike.minPhysical - 5.9821) < 0.0001
                                && Math.abs(strike.maxPhysical - 13.4597) < 0.0001));
                SkillStats viper = G09bBurningArrow.startSkill(new Player(CharacterClass.SHADOW, 0, 0),
                        GemType.VIPER_STRIKE);
                note(f("AC13 a new Shadow's Viper Strike: mana %.2f, damage %.4f-%.4f before its conversion; spec 102's "
                                + "log: mana 6, 9.5044 to 15.8406: equal = %b", viper.manaCost, viper.minPhysical,
                        viper.maxPhysical, viper.manaCost == 6 && Math.abs(viper.minPhysical - 9.5044) < 0.0001
                                && Math.abs(viper.maxPhysical - 15.8406) < 0.0001));
            });
        }

        // AC6: Hallow linked to another class's start skill (its beach weapon), the link logged.
        private void linkedTo(GemType type, CharacterClass characterClass) {
            Player other = new Player(characterClass, 0, 0);
            Item weapon = StartingKit.startWeapon(characterClass);
            // The second socket made red for the support (test set-up: in the game a socket's colour is random).
            weapon.setSockets(java.util.List.of(weapon.getSockets().get(0).getColour(), SocketColour.RED),
                    new boolean[]{true});
            weapon.getSockets().get(0).setGem(ItemGenerator.gem(type));
            weapon.getSockets().get(1).setGem(ItemGenerator.gem(GemType.HALLOW));
            other.getEquipment().equip(EquipmentSlot.MAIN_HAND, weapon);
            other.refreshSkills();
            for (Skill skill : other.getSkills()) {
                if (skill.getType() == type) {
                    SkillStats stats = skill.computeStats(other);
                    note(f("AC6 Hallow linked to %s (a %s's %s, sockets %s): link accepted = %b, flame %d ms, mana %.2f",
                            type.getDisplayName(), characterClass.getDisplayName(), weapon.getName(), sockets(weapon),
                            skill.hasSupport(GemType.HALLOW), stats.hallowingFlameMillis, stats.manaCost));
                }
            }
        }

        private void noteStart() {
            FrameCapture.request("g12_templar_strand_start");
            Player player = player();
            CharacterClass.Row row = CharacterClass.TEMPLAR.getRow();
            Stats stats = player.getStats();
            CharacterClass templar = player.getCharacterClass();
            boolean equal = templar.getBaseLife() == row.life() && templar.getBaseMana() == row.mana()
                    && stats.getInt(Stat.STRENGTH) == row.strength() && stats.getInt(Stat.DEXTERITY) == row.dexterity()
                    && stats.getInt(Stat.INTELLIGENCE) == row.intelligence();
            boolean table = row.life() == 38 && row.mana() == 34 && row.strength() == 23 && row.dexterity() == 14
                    && row.intelligence() == 23;
            note("AC3 shot g12_templar_strand_start: class " + templar.getDisplayName() + ", name " + player.getName()
                    + ", base life " + templar.getBaseLife() + ", base mana " + templar.getBaseMana() + ", Strength "
                    + stats.getInt(Stat.STRENGTH) + ", Dexterity " + stats.getInt(Stat.DEXTERITY) + ", Intelligence "
                    + stats.getInt(Stat.INTELLIGENCE) + " (character_classes.txt " + row.life() + "/" + row.mana() + "/"
                    + row.strength() + "/" + row.dexterity() + "/" + row.intelligence() + " = T:characters r6 BaseMaxLife "
                    + "38, BaseMaxMana 34, 23/14/23: " + table + "; equal = " + equal + "). Maximum life "
                    + player.getMaximumLife() + " and mana " + player.getMaximumMana() + " on the globes: the base plus the "
                    + "level 1 life and mana per level and the attributes' bonuses, as for the other classes");
            note("AC3 bare hands " + kitAttack(player) + " (T:characters r6 MinDamage 2, MaxDamage 6, WeaponSpeed 833 ms; "
                    + "character_classes.txt " + row.minDamage() + "-" + row.maxDamage() + " at " + row.attackTimeMillis()
                    + " ms; equal = " + (player.getAttackMinDamage() == 2 && player.getAttackMaxDamage() == 6
                    && player.getAttackTimeMillis() == 833) + "); weapon slot "
                    + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null ? "empty" : "FULL  <-- WRONG")
                    + "; sprite sheets " + java.util.Arrays.toString(player.getCharacterClass().getSheets()));
            for (GroundItem item : zone().getInstance().getGroundItems()) {
                note(f("AC3 on the ground: \"%s\" (%s), %.0f px from the player (within 300 = %b), %s (two red, linked: "
                                + "the project's fixed sockets, the colours of Holy Strike and Hallow, both red; random in "
                                + "the game)", item.item().getName(), item.item().getBase(),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()),
                        Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()) <= 300, kitSockets(item.item())));
            }
        }

        // AC4: each sheet's numbers, the height against the Marauder's, and the picture of them.
        private void sheets() {
            String[] templar = CharacterClass.TEMPLAR.getSheets();
            String[] marauder = CharacterClass.MARAUDER.getSheets();
            String[] clips = {"idle_relaxed_unarmed (the relaxed standing idle, as for the Witch, the Ranger, the Duelist "
                    + "and the Shadow)", "run_unarmed", "attack1_unarmed", "flinch_unarmed", "death (templar/rig.ast has a "
                    + "plain \"death\": no fallback)"};
            note("AC4 the Templar's sheets were rendered from art/models/characters/"
                    + CharacterClass.TEMPLAR.getModelFolder() + "/templar.sm, mesh rig_d67d34b6.smd, 12 parts, one of each: "
                    + "arms, body, book, cloth_bottom, cloth_top, feet, forearms, hands, head, lower_legs, neck, upper_legs; "
                    + "47 bones; texture templar_colour_dxt1.dds (named by the material colourcnormalnspeculars.mat); "
                    + "animations of templar/rig.ast (read with ast_tracks.py); make_sprites.py --step 3 --elevation 45 "
                    + "--pixels-per-metre 80, trim_sheet.py; the run sheet plays 3 updates per frame as the other classes'");
            for (int i = 0; i < templar.length; i++) {
                java.util.Properties settings = GameFiles.readProperties(templar[i] + ".properties");
                int frames = GameFiles.number(settings, "frameCount");
                note("AC4 " + sheetSettings(templar[i]) + "; animation " + clips[i] + "; facing DOWN frame 0: figure "
                        + figureHeight(templar[i], 0, 0) + " px tall, lowest pixel " + lowestBelowFeet(templar[i], 0, 0)
                        + " px below the feet line; last frame: " + figureHeight(templar[i], 0, frames - 1) + " px tall");
            }
            int templarHeight = figureHeight(templar[0], 0, 0);
            int marauderHeight = figureHeight(marauder[0], 0, 0);
            double ratio = templarHeight / (double) marauderHeight;
            int templarRun = tallestFigure(templar[1]);
            int marauderRun = tallestFigure(marauder[1]);
            note(f("AC4 templar_vs_marauder_height_ratio = %.3f (idle, facing DOWN, frame 0: figure %d px against %d px, "
                            + "top above the feet line); between 0.85 and 1.15 = %b. Same action check: run sheets, tallest "
                            + "figure facing DOWN %d px against %d px = %.3f. The models: templar's mesh bbox height 184.68 "
                            + "units, warrior.sm 190.5 (= %.3f)", ratio, templarHeight, marauderHeight,
                    ratio >= 0.85 && ratio <= 1.15, templarRun, marauderRun, templarRun / (double) marauderRun,
                    184.68 / 190.53));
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
                drawFrame(g, templar[0], facing.ordinal(), 0, facing.ordinal() * cell, 20, cell, "idle " + facing);
            }
            int x = 0;
            String[] labels = {"run", "attack", "flinch", "death"};
            for (int i = 1; i < templar.length; i++) {
                int frames = GameFiles.number(GameFiles.readProperties(templar[i] + ".properties"), "frameCount");
                for (int column : new int[]{0, frames / 2, frames - 1}) {
                    drawFrame(g, templar[i], 0, column, x, cell + 40, cell, labels[i - 1] + " " + column + "/" + frames);
                    x += cell;
                }
            }
            g.dispose();
            FrameCapture.save("g12_templar_sheets", picture);
            note("AC4 g12_templar_sheets.png: top row the idle sheet's eight facings (frame 0), bottom row run, attack, "
                    + "flinch and death facing DOWN (first, middle and last frame); the red line is each sheet's feet line");
        }

        private void holyStrikeTooltip() {
            FrameCapture.request("g12_templar_tooltip");
            Player player = player();
            GemType type = GemType.HOLY_STRIKE;
            java.util.List<String> lines = ItemTooltip.textOf(holyGem, player);
            note("AC6 shot g12_templar_tooltip: mouse on the gem = " + (zone().getInventoryPanel()
                    .itemAt(game.getMouse().getX(), game.getMouse().getY()) == holyGem) + "; tooltip lines " + lines
                    + "; red lines " + ItemTooltip.warningsOf(holyGem, player));
            note("AC6 Holy Strike level 1: name \"" + type.getDisplayName() + "\" (T:baseitemtypes r2393 Name), colour "
                    + type.getColour() + " (T:skillgems r744 GemColour 1, Strength 60% / Intelligence 40%), tag line \""
                    + type.tagLine() + "\" (T:gemeffects r1186 GemTags)");
            note("AC6 mana cost " + type.getManaCost(1) + " (T:grantedeffectsperlevel r76988 CostAmounts [6]: equal = "
                    + (type.getManaCost(1) == 6) + "; line \"Cost: 6 Mana\" shown = " + lines.contains("Cost: 6 Mana")
                    + "); attack speed change " + (int) type.getAttackSpeedChange(1) + "% (r76988 AttackSpeedMultiplier 15: "
                    + "equal = " + (type.getAttackSpeedChange(1) == 15) + "; line \"15% more Attack Speed\" shown = "
                    + lines.contains("15% more Attack Speed") + "); player level " + type.getPlayerLevelFor(1)
                    + " (r76988 PlayerLevelReq 1: equal = " + (type.getPlayerLevelFor(1) == 1) + ")");
            note("AC6 conversion " + GemType.HOLY_STRIKE_LIGHTNING_CONVERSION + "% (T:grantedeffectstatsets r11402 "
                    + "skill_physical_damage_%_to_convert_to_lightning = 50: equal = "
                    + (GemType.HOLY_STRIKE_LIGHTNING_CONVERSION == 50) + "; line shown = "
                    + lines.contains("50% of Physical Damage Converted to Lightning Damage") + "); duration "
                    + GemType.HOLY_STRIKE_DURATION_MILLIS + " ms (r11402 base_skill_effect_duration = 10000: equal = "
                    + (GemType.HOLY_STRIKE_DURATION_MILLIS == 10000) + "; line \"Base duration is 10.00 seconds\" shown = "
                    + lines.contains("Base duration is 10.00 seconds") + "); armaments " + type.getMinionMaximum(1)
                    + " (T:grantedeffectstatsetsperlevel r76322 base_holy_strike_maximum_number_of_animated_weapons = 2: "
                    + "equal = " + (type.getMinionMaximum(1) == 2) + "; line \"Maximum 2 Holy Armaments\" shown = "
                    + lines.contains("Maximum 2 Holy Armaments") + "); minion damage " + type.getMinionDamagePercent(1)
                    + "% (r76322 active_skill_minion_damage_+%_final = -60: equal = " + (type.getMinionDamagePercent(1)
                    == -60) + "); minion melee range +" + type.getMinionMeleeRangeUnits(1) + " (r76322 "
                    + "minion_melee_range_+ = 12: equal = " + (type.getMinionMeleeRangeUnits(1) == 12) + ")");
            note("AC6 description \"" + type.getDescription() + "\" (T:activeskills r1606: equal = "
                    + GemType.HOLY_STRIKE_DESCRIPTION.equals(type.getDescription()) + ", shown in "
                    + type.descriptionLines().size() + " lines)");
            note(f("AC6 damage line \"Attack Damage: %.1f%% of Base\" (T:grantedeffectstatsetsperlevel r76322 BaseMultiplier "
                            + "5530 read as 100%% + 55.3%%, unverified: equal = %b); gem levels 1-6 PlayerLevelReq "
                            + "%d/%d/%d/%d/%d/%d, mana %d/%d/%d/%d/%d/%d (1/2/4/7/11/16, 6/6/6/6/6/7)",
                    type.getEffectiveness(1), type.getEffectiveness(1) == 155.3, type.getPlayerLevelFor(1),
                    type.getPlayerLevelFor(2), type.getPlayerLevelFor(3), type.getPlayerLevelFor(4),
                    type.getPlayerLevelFor(5), type.getPlayerLevelFor(6), type.getManaCost(1), type.getManaCost(2),
                    type.getManaCost(3), type.getManaCost(4), type.getManaCost(5), type.getManaCost(6)));
            GemType support = GemType.HALLOW;
            note(f("AC6 Hallow Support level 1: cost multiplier %d (T:grantedeffectsperlevel r80961 CostMultiplier 110: "
                            + "equal = %b), flame duration %.0f ms (T:grantedeffectstatsets r13016 hallowing_flame_duration_ms "
                            + "6000: equal = %b), flame magnitude +%.0f%% (T:grantedeffectstatsetsperlevel r80257: 0 at level "
                            + "1); extra fire %d%% of the physical damage (the build's figure, unverified: the buff's text "
                            + "says \"a portion\"); tag line \"%s\"; its tooltip lines %s", support.getCostMultiplier(),
                    support.getCostMultiplier() == 110, support.getValue(1), support.getValue(1) == 6000,
                    support.getSecondValue(1), GemType.HALLOWING_FLAME_FIRE_PERCENT, support.tagLine(),
                    ItemTooltip.textOf(hallowGem, player)));
        }

        private void save() {
            CharacterSave.Written written = game.saveCharacter("g12 check");
            java.nio.file.Path file = game.getCharacters().fileOf(TEMPLAR_NAME);
            CharacterList list = new CharacterList(folder);
            CharacterList.Entry entry = list.find(TEMPLAR_NAME);
            String text = read(file);
            try {
                CharacterSave.Loaded loaded = CharacterSave.read(text);
                String lower = text.toLowerCase(java.util.Locale.ROOT);
                note("AC12 the Templar saved = " + (written != null) + " (" + file.getFileName() + ", \"class\": \""
                        + player().getCharacterClass().getDisplayName() + "\"); the list read again shows \""
                        + (entry == null ? "nothing" : entry.describe()) + "\" (= \"Level 1 Templar\": "
                        + (entry != null && entry.describe().equals("Level 1 Templar")) + "); the file loaded: class "
                        + loaded.player().getCharacterClass().getDisplayName() + ", sheets "
                        + java.util.Arrays.toString(loaded.player().getCharacterClass().getSheets())
                        + "; armaments and flames are the zone's (ZoneScene's list, a monster's state), not the "
                        + "player's: the save holds none (the file says \"armament\" = " + lower.contains("armament")
                        + ", \"hallowing\" = " + lower.contains("hallowing") + "), and a zone loaded again starts with no "
                        + "armament and new monsters, so none survives the load");
            } catch (CharacterSave.BadFile e) {
                note("AC12 the saved file could not be read back: " + e.getMessage() + "  <-- WRONG");
            }
        }
    }

    // AC11: the Templar's passive tree, opened with P on her start, then zoomed out on the whole tree; every class's
    // start.
    static class TemplarTree extends TemplarScript {
        @Override
        protected String name() {
            return "g12_templar_tree";
        }

        @Override
        protected void script() {
            createCharacter(TEMPLAR_NAME, CharacterClass.TEMPLAR);
            thenWhen(() -> inArea(STRAND, 60), 1, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(1, 1);
                java.util.Set<Integer> ids = new java.util.HashSet<>();
                for (String[] row : WitchTree.TABLE) {
                    CharacterClass each = CharacterClass.valueOf(row[0]);
                    PassiveTree.Node node = PassiveTree.get().getStart(each);
                    ids.add(node.getId());
                    note(f("AC11 %s: start node %d \"%s\" at (%.1f, %.1f); T:passiveskills %s PassiveSkillGraphId %s: id "
                                    + "matches = %b", each, node.getId(), node.getName(), node.getX(), node.getY(), row[3],
                            row[1], String.valueOf(node.getId()).equals(row[1])));
                }
                note("AC11 seven classes, " + ids.size() + " start nodes: distinct = " + (ids.size() == 7));
                PassiveTree.Node start = PassiveTree.get().getStart(CharacterClass.TEMPLAR);
                note(f("AC11 the Templar's start %d at (%.0f, %.0f): node 61525 at (-2837, -1629) of "
                                + "resources/tree/passive_tree.txt = %b", start.getId(), start.getX(), start.getY(),
                        start.getId() == 61525 && Math.round(start.getX()) == -2837 && Math.round(start.getY()) == -1629));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
            then(10, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree.Node start = player().getPassives().getStart();
                java.awt.Point at = tree.screenPoint(start);
                int centreX = Engine.Config.GAME_WIDTH / 2;
                int centreY = Engine.Config.GAME_HEIGHT / 2;
                FrameCapture.request("g12_templar_tree");
                note(f("AC11 shot g12_templar_tree: the tree opened with P: open = %b, zoom %.2f; the Templar's start %d "
                                + "(%s, tree position %.0f, %.0f) drawn at screen (%d, %d), the screen centre (%d, %d): "
                                + "within 2 px = %b; medallion piece StartNode_strint (resources/poe/ui/tree, "
                                + "PassiveTreeScreen: TEMPLAR -> strint); bubbles drawn %s on node %s (23, 14, 23 = %b)",
                        tree.isOpen(), tree.getZoom(), start.getId(), start.getName(), start.getX(), start.getY(), at.x,
                        at.y, centreX, centreY, Math.abs(at.x - centreX) <= 2 && Math.abs(at.y - centreY) <= 2,
                        java.util.Arrays.toString(tree.getLastBubbles()), tree.getLastBubbleNode() == null ? "none"
                                : tree.getLastBubbleNode().getId(), java.util.Arrays.equals(tree.getLastBubbles(),
                                new int[]{23, 14, 23})));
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
                PassiveTree.Node marauder = all.getStart(CharacterClass.MARAUDER);
                java.awt.Point at = tree.screenPoint(start);
                FrameCapture.request("g12_templar_tree_zoomed_out");
                PassiveTree.Node scion = all.getStart(CharacterClass.SCION);
                double templarAngle = Math.toDegrees(Math.atan2(start.getY() - scion.getY(), start.getX() - scion.getX()));
                double witchAngle = Math.toDegrees(Math.atan2(witch.getY() - scion.getY(), witch.getX() - scion.getX()));
                double marauderAngle = Math.toDegrees(Math.atan2(marauder.getY() - scion.getY(),
                        marauder.getX() - scion.getX()));
                // Angles on the left wrap past 180: measured from the top-left quarter they stay in order.
                double t = (templarAngle + 360) % 360;
                double w = (witchAngle + 360) % 360;
                double m = (marauderAngle + 360) % 360;
                note(f("AC11 shot g12_templar_tree_zoomed_out: zoomed out (%.2f) on the middle of the tree; the Templar's "
                                + "start at screen (%d, %d), tree position (%.0f, %.0f): upper left of the centre (the "
                                + "Scion's start); its angle around the centre %.0f degrees (0 = right, 270 = up), between the "
                                + "Marauder's %.0f (left) and the Witch's %.0f (top) = %b; bubbles %s",
                        tree.getZoom(), at.x, at.y, start.getX(), start.getY(), t, m, w,
                        t > Math.min(m, w) && t < Math.max(m, w), java.util.Arrays.toString(tree.getLastBubbles())));
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
        }
    }

    // AC7-AC10: Holy Strike in use. A new Templar on the Strand: first the gem in a red socket of gloves she wears
    // and no weapon, then a Rusted Sword (the rule's line), then the beach's sceptre with the gem (and Hallow) at a
    // Drowned 40 px inside the strike's reach; 1 000 uses simulated through the strike's hit path; the armaments
    // played (summon, limit, lifetime, attacks, a kill, a zone change); the flame played (inflicted, used up by an
    // armament's hit and by the player's, not by a spell or a bleed, not inflicted by an armament, its end).
    static class G12HolyStrike extends TemplarScript {
        private static final int SIMULATED = 1000;
        private static final int ARMAMENT_SIMULATED = 200;
        // Where the swing shot is taken: this many updates into an armament's swing (HolyArmament.SWING_UPDATES 18).
        private static final int SWING_SHOT_AT = 8;
        private Item gloves;
        private Item sword;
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
        // The armaments' attacks seen by the update hook: their count, the extra fire and the hit of the last, the
        // monster it hit and whether that one still had a flame after it.
        private int seenAttacks;
        private double seenExtra;
        private Damage seenHit;
        private Monster seenTarget;
        private boolean seenFlame;
        // The armament followed for its lifetime and its attack interval, and the update of each of its attacks.
        private HolyArmament followed;
        private int followedAttacks;
        private final java.util.List<Integer> followedTicks = new java.util.ArrayList<>();
        private int swingShotTick = -1;
        private boolean swingShotTaken;
        private boolean keepPlayerAlive;
        private Monster armTarget;
        private AimCountingDrowned counter;
        private Monster victim;
        private long experienceBefore;
        private double chargesBefore;
        private int playerRollsBefore;
        private int armamentAttacksBefore;
        private Monster flamed;
        private int flameTick;
        private ZoneScene oldZone;

        @Override
        protected String name() {
            return "g12_holy_strike";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            ticks++;
            if (game.getCurrentZone() == null) {
                return;
            }
            ZoneScene zone = zone();
            if (keepPlayerAlive) {
                player().setLifeForTesting(player().getMaximumLife());
            }
            if (zone.getCombat().getLog().getArmamentAttacks() != seenAttacks) {
                seenAttacks = zone.getCombat().getLog().getArmamentAttacks();
                seenExtra = zone.getCombat().getLog().getLastHallowExtraFire();
                seenHit = zone.getCombat().getLog().getLastArmamentHit();
                seenTarget = zone.getCombat().getHolyArmaments().getArmamentTarget();
                seenFlame = seenTarget != null && seenTarget.hasHallowingFlame();
            }
            if (followed != null && followed.getAttacks() != followedAttacks) {
                followedAttacks = followed.getAttacks();
                followedTicks.add(ticks);
                if (swingShotTick < 0 && !swingShotTaken) {
                    swingShotTick = ticks + SWING_SHOT_AT;
                }
            }
            if (ticks == swingShotTick) {
                FrameCapture.request("g12_armament_attack");
                note(f("AC9 shot g12_armament_attack: armament %d mid-swing (swinging = %b, %d updates into its %d-update "
                                + "swing, leaning %.0f degrees toward the target) at the Drowned %.0f px from it (reach %.0f px "
                                + "= (the sceptre's %d units + minion_melee_range_+ %d) x %.1f px per unit)",
                        followed.getId(), followed.isSwinging(), SWING_SHOT_AT, HolyArmament.SWING_UPDATES,
                        Math.toDegrees(followed.swingAngle()), Math.hypot(followed.getFeetX() - armTarget.getFeetX(),
                                followed.getFeetY() - armTarget.getFeetY()), followed.getReach(),
                        player().getReachUnits(), GemType.HOLY_STRIKE.getMinionMeleeRangeUnits(1), Player.PIXELS_PER_UNIT));
                swingShotTaken = true;
            }
            if (!tracking) {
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
            java.util.List<Integer> strikes = zone.getCombat().getLog().getLastUseStrikeUpdates();
            if (firstStrikeTick < 0 && attackStart >= 0 && !strikes.isEmpty() && strikes.get(0) != strikeMark) {
                firstStrikeTick = ticks;
            }
            if (picture && firstStrikeTick >= 0 && ticks == firstStrikeTick + 2) {
                FrameCapture.request("g12_holy_strike_shot");
                note(f("AC7 shot g12_holy_strike_shot: %d updates after the hit, state %s, sheet frame %d of %d; the "
                                + "Drowned %.0f px away (reach %.0f: 40 inside = %b), life %.1f of %.1f, armaments %d, "
                                + "floating numbers %d", ticks - firstStrikeTick, player.getState(),
                        player.getSprite(Creature.State.ATTACK).getCurrentFrame(),
                        player.getSprite(Creature.State.ATTACK).getFrameCount(), distance(target, player),
                        PlayerCombat.ATTACK_REACH, Math.abs(distance(target, player) - (PlayerCombat.ATTACK_REACH - 40)) < 1,
                        target.getLife(), target.getMaximumLife(), zone.getCombat().getHolyArmaments().countArmaments(), zone.getCombat().countDamageNumbers()));
                picture = false;
            }
        }

        @Override
        protected void script() {
            createCharacter(TEMPLAR_NAME, CharacterClass.TEMPLAR);
            thenWhen(() -> inArea(STRAND, 60), 10, this::setUp);
            refused("no weapon", true);
            then(1, () -> {
                sword = new Item(ItemBase.RUSTED_SWORD);
                player().getEquipment().equipUnchecked(EquipmentSlot.MAIN_HAND, sword);
                player().refreshSkills();
                game.getGamePad().watchSkillKeys(player().getSkillBar().getKeys());
            });
            refused("a Rusted Sword", false);
            then(1, () -> {
                player().getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                gloves.getSockets().get(0).setGem(null);
                player().getEquipment().unequip(EquipmentSlot.GLOVES);
                armSceptre(false);
                picture = true;
                Player player = player();
                note(f("AC7 the Driftwood Sceptre equipped (weapon class %s, %s), Holy Strike alone in its first socket: "
                                + "skill %s (supports \"%s\") on key %s; the Drowned %.0f px away", player.getWeaponClass(),
                        kitAttack(player), skillOf(GemType.HOLY_STRIKE).getType().getDisplayName(),
                        skillOf(GemType.HOLY_STRIKE).describeSupports(),
                        player.getSkillBar().getKeyName(slotOf(GemType.HOLY_STRIKE)), distance(target, player)));
            });
            use("without the support", 6);
            then(1, () -> armSceptre(true));
            use("with Hallow", 6.6);
            then(1, this::otherWeapon);
            then(1, this::simulated);
            armaments();
            killedByArmament();
            flame();
            zoneChange();
            then(SECOND, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
        }

        // The beach's sceptre into the bag; Holy Strike in the one red socket of gloves she wears (a skill comes from
        // a worn item's socket), so she has the skill with no weapon; a standing Drowned 40 px inside the reach.
        private void setUp() {
            ZoneScene zone = zone();
            Player player = player();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            takeSceptre();
            player.getInventory().add(sceptre);
            gloves = new Item(ItemBase.RAWHIDE_GLOVES);
            gloves.setSockets(java.util.List.of(SocketColour.RED), new boolean[0]);
            gloves.getSockets().get(0).setGem(holyGem);
            // Worn without their level 3 requirement (test set-up; the gloves only carry the socket).
            player.getEquipment().equipUnchecked(EquipmentSlot.GLOVES, gloves);
            player.refreshSkills();
            game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
            target = standing(PlayerCombat.ATTACK_REACH - 40, 3001, 1);
            target.setMaximumLife(100000);
            target.refillLife();
            game.getMouse().placeAt(AWAY.x, AWAY.y);
            note(f("setup: the beach's %s (%s, sockets %s) picked up into the bag (weapon slot empty = %b, weapon class "
                            + "%s); Holy Strike (level %d) in the one red socket of Rawhide Gloves she wears (put on by "
                            + "code without their level 3 requirement) (skill on key %s: %b); a standing Drowned (life "
                            + "100 000) %.0f px away, the strike's reach being %.0f px (the sceptre's own range: %d units)",
                    sceptre.getName(), sceptre.getBase(), sockets(sceptre),
                    player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null, player.getWeaponClass(),
                    holyGem.getGemLevel(), player.getSkillBar().getKeyName(slotOf(GemType.HOLY_STRIKE)),
                    skillOf(GemType.HOLY_STRIKE) != null, distance(target, player), PlayerCombat.ATTACK_REACH,
                    sceptre.getBase().getReach()));
        }

        // AC7: the key with no weapon (the shot), then with a sword: refused, nothing spent, no hit.
        private void refused(String label, boolean shot) {
            then(3, () -> {
                Player player = player();
                aimAt(target);
                player.setManaForTesting(player.getMaximumMana());
                mana[0] = player.getMana();
                rollsBefore = zone().getCombat().getLog().getStrikeRolls();
                lifeBefore = target.getLife();
                pressKey(game, holyKey(), true);
            });
            then(2, () -> pressKey(game, holyKey(), false));
            then(1, () -> {
                if (shot) {
                    FrameCapture.request("g12_holy_strike_unarmed");
                }
            });
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                String line = zone.getClosedLine();
                note(f("AC7 %s%s (weapon class %s), Holy Strike's key pressed with a Drowned %.0f px away: middle line "
                                + "\"%s\" (\"%s\" = %b; built by GemType.requiresLine from T:activeskills r1606 "
                                + "WeaponRestriction_ItemClassesKeys One Hand Mace, Two Hand Mace, Sceptre, Staff, Warstaff); "
                                + "mana before %.2f, after %.2f (equal = %b); hit rolls %d, the Drowned's life %.1f -> %.1f "
                                + "(no hit = %b); armaments %d; attacking = %b",
                        shot ? "shot g12_holy_strike_unarmed: " : "", label, player.getWeaponClass(),
                        distance(target, player), line, GemType.REQUIRES_HOLY_STRIKE_WEAPON,
                        GemType.REQUIRES_HOLY_STRIKE_WEAPON.equals(line), mana[0], player.getMana(),
                        mana[0] == player.getMana(), zone.getCombat().getLog().getStrikeRolls() - rollsBefore, lifeBefore, target.getLife(),
                        target.getLife() == lifeBefore, zone.getCombat().getHolyArmaments().countArmaments(), player.getState() == Creature.State.ATTACK));
                if (shot) {
                    note("AC7 the rule for the other skills unchanged: Viper Strike unarmed -> "
                            + GemType.VIPER_STRIKE.unmetWeaponLine(player) + ", Double Strike -> "
                            + GemType.DOUBLE_STRIKE.unmetWeaponLine(player) + "; Holy Strike allows Sceptre = "
                            + GemType.HOLY_STRIKE.allowsWeaponClass("Sceptre") + ", One Hand Mace = "
                            + GemType.HOLY_STRIKE.allowsWeaponClass("One Hand Mace") + ", Staff = "
                            + GemType.HOLY_STRIKE.allowsWeaponClass("Staff") + ", One Hand Sword = "
                            + GemType.HOLY_STRIKE.allowsWeaponClass("One Hand Sword") + ", Unarmed = "
                            + GemType.HOLY_STRIKE.allowsWeaponClass(Player.UNARMED_CLASS));
                }
            });
        }

        // AC7: one use of the key followed: the key pressed with mana full once she stands, let go once the swing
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
                pressKey(game, holyKey(), true);
            });
            thenWhen(() -> attackStart >= 0, 1, () -> pressKey(game, holyKey(), false));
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
                                + "sceptre's 833 ms / (1 + 15%%) = 724.3 ms (T:weapontypes r201 Speed 833, "
                                + "T:grantedeffectsperlevel r76988 AttackSpeedMultiplier 15): within 20 ms of 724 = %b",
                        label, attackTime, attackEnd - attackStart, measured,
                        Math.abs(attackTime - 724) <= 20 && Math.abs(measured - 724) <= 20));
                note(f("AC7 hits %s: at zone update %s, %d updates after the swing began; hit rolls by the player during "
                                + "the use %d (exactly one = %b); armaments standing now %d, the Drowned's flame %b",
                        label, zone().getCombat().getLog().getLastUseStrikeUpdates(), firstStrikeTick - attackStart,
                        zone().getCombat().getLog().getStrikeRolls() - rollsBefore, zone().getCombat().getLog().getStrikeRolls() - rollsBefore == 1,
                        zone().getCombat().getHolyArmaments().countArmaments(), target.hasHallowingFlame()));
            });
        }

        // AC7, AC8: the Marauder's Driftwood Club with Holy Strike: the same skill's time and its own range.
        private void otherWeapon() {
            Player marauder = new Player(CharacterClass.MARAUDER, 0, 0);
            SkillStats club = G09bBurningArrow.startSkill(marauder, GemType.HOLY_STRIKE);
            double more = marauder.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            double clubTime = 1000 / club.usesPerSecond;
            note(f("AC7 the Marauder's Driftwood Club (%s, %d ms, weapon class %s) with Holy Strike: attack time %.1f ms "
                            + "= the club's own time / 1.15 (%d / 1.15 = %.1f: the skill's speed applied to the weapon's = "
                            + "%b). The club's time is %d ms (item_bases.txt, T:weapontypes r173 OneHandMace1 Speed 690), "
                            + "not 833 as the spec says, so its Holy Strike takes %.0f ms, not 724",
                    marauder.getEquipment().get(EquipmentSlot.MAIN_HAND).getName(), marauder.getAttackTimeMillis(),
                    marauder.getWeaponClass(), clubTime, marauder.getAttackTimeMillis(),
                    marauder.getAttackTimeMillis() / 1.15, Math.abs(clubTime - marauder.getAttackTimeMillis() / 1.15) < 1,
                    marauder.getAttackTimeMillis(), clubTime));
            note(f("AC8 the Marauder's Driftwood Club with Holy Strike: %.4f to %.4f before conversion = club 6-8 "
                            + "(T:weapontypes r173 OneHandMace1: DamageMin 6, DamageMax 8) x 1.553 x his melee physical multiplier %.4f "
                            + "(Strength 32) = %.4f to %.4f: equal = %b", club.minPhysical, club.maxPhysical, more,
                    6 * 1.553 * more, 8 * 1.553 * more, Math.abs(club.minPhysical - 6 * 1.553 * more) < 1e-9
                            && Math.abs(club.maxPhysical - 8 * 1.553 * more) < 1e-9));
        }

        // AC8: 1 000 uses through the strike's hit path (ZoneScene.strikeUseOnce: the evasion roll, the damage roll and
        // hitMonster) on a level 1 Drowned that cannot die, without the support (and without armaments: their summon is
        // the played test's).
        private void simulated() {
            ZoneScene zone = zone();
            Player player = player();
            Monster dummy = standing(200, 3003, 1, 180);
            dummy.setMaximumLife(100000000);
            dummy.refillLife();
            SkillStats plain = plainHoly(false);
            int madeBefore = zone.getCombat().getLog().getArmamentsMade();
            zone.getCombat().seedDamageRandom(100);
            zone.getCombat().forceAttackRolls(true);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            int hits = 0;
            boolean one = true;
            boolean split = true;
            boolean parts = true;
            double lightningResistance = dummy.getResistances()[2];
            java.util.List<String> examples = new java.util.ArrayList<>();
            for (int i = 0; i < SIMULATED; i++) {
                java.util.List<PlayerCombat.StrikeHit> use = zone.getCombat().strikeUseOnce(dummy, plain, HOLY_TAGS);
                one &= use.size() == 1;
                PlayerCombat.StrikeHit hit = use.get(0);
                Damage rolled = hit.rolled();
                double total = rolled.physical() + rolled.lightning();
                lowest = Math.min(lowest, total);
                highest = Math.max(highest, total);
                split &= Math.abs(rolled.lightning() - 0.5 * total) < 1e-9 && rolled.fire() == 0;
                double physical = dummy.physicalAfterDefences(rolled);
                double lightning = rolled.lightning() * (1 - lightningResistance / 100);
                parts &= Math.abs(hit.lifeLost() - (physical + lightning)) < 1e-6;
                if (examples.size() < 3) {
                    examples.add(f("rolled %.3f = physical %.3f + lightning %.3f; physical after armour %.0f: %.3f, "
                                    + "lightning after resistance %.0f%%: %.3f; life lost %.3f", total, rolled.physical(),
                            rolled.lightning(), dummy.getArmour(), physical, lightningResistance, lightning,
                            hit.lifeLost()));
                }
                hits++;
            }
            zone.getCombat().forceAttackRolls(null);
            double sceptreMin = player.getExactAttackMinDamage();
            double sceptreMax = player.getExactAttackMaxDamage();
            double factor = GemType.HOLY_STRIKE.getEffectiveness(1) / 100;
            double more = player.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            double formulaMin = sceptreMin * factor * more;
            double formulaMax = sceptreMax * factor * more;
            note(f("AC8 %d uses (seed 100, every hit forced to land) of Holy Strike alone on a level %d Drowned (armour "
                            + "%.0f, resistances fire/cold/lightning %s: T:monstertypes r91 Zombie -> T:monsterresistances r2 "
                            + "Cold1 FireNormal 0, LightningNormal 0): %d hits (one per use = %b); armaments made by them 0 "
                            + "(their summon switched off in this copy of the numbers) = %b; each hit's roll before "
                            + "defences %.4f to %.4f", SIMULATED, dummy.getLevel(), dummy.getArmour(),
                    java.util.Arrays.toString(dummy.getResistances()), hits, one, zone.getCombat().getLog().getArmamentsMade() == madeBefore, lowest,
                    highest));
            note(f("AC8 formula: sceptre %.0f-%.0f (T:weapontypes r201 Sceptre1 DamageMin 8, DamageMax 11: equal = %b) x "
                            + "%.3f (T:grantedeffectstatsetsperlevel r76322 BaseMultiplier 5530 read as 100%% + 55.3%% = "
                            + "155.3%%, unverified: equal = %b) = %.2f to %.2f (the spec's 12.42 to 17.08), x the "
                            + "Templar's melee physical damage multiplier %.4f (Strength 23, the project's rule for every "
                            + "class, as the Shadow's and the Duelist's logs) = %.4f to %.4f; the use's numbers equal it = "
                            + "%b; the smallest and largest roll equal it (within 0.05) = %b",
                    sceptreMin, sceptreMax, sceptreMin == 8 && sceptreMax == 11, factor, Math.abs(factor - 1.553) < 1e-9,
                    sceptreMin * factor, sceptreMax * factor, more, formulaMin, formulaMax,
                    Math.abs(plain.minPhysical - formulaMin) < 1e-9 && Math.abs(plain.maxPhysical - formulaMax) < 1e-9,
                    Math.abs(lowest - formulaMin) < 0.05 && Math.abs(highest - formulaMax) < 0.05));
            note("AC8 split: every hit 50% physical and 50% lightning before defences, no fire (T:grantedeffectstatsets "
                    + "r11402 skill_physical_damage_%_to_convert_to_lightning 50) = " + split + "; the life each hit took "
                    + "equals its physical part after armour plus its lightning part after resistance = " + parts
                    + "; first hits " + examples);
            zone.getInstance().removeMonstersNowIf(monster -> monster == dummy);
        }

        // AC9: the armaments played: a miss summons none, three hits make 1, 2, 2 (the oldest gone), the newest followed
        // to its end (lifetime, attack interval, the swing shot), its hits' range, and a thinking Drowned's blows.
        private void armaments() {
            // (A step runs, then its wait passes before the next.)
            then(HolyArmament.FADE_OUT_UPDATES + 2, () -> {
                zone().getCombat().getHolyArmaments().removeArmaments();
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            then(SECOND, () -> {
                ZoneScene zone = zone();
                Player player = player();
                armTarget = standing(PlayerCombat.ATTACK_REACH - 40, 3101, 1, 0);
                armTarget.setMaximumLife(100000);
                armTarget.refillLife();
                SkillStats stats = plainHoly(true);
                int before = zone.getCombat().getLog().getArmamentsMade();
                zone.getCombat().forceAttackRolls(false);
                java.util.List<PlayerCombat.StrikeHit> missed = zone.getCombat().strikeUseOnce(armTarget, stats, HOLY_TAGS);
                note(f("AC9 the armaments cleared (standing %d, still drawn %d); a Holy Strike hit roll forced to miss: hit "
                                + "= %s; armaments made by it %d, standing %d (a miss summons none = %b)",
                        zone.getCombat().getHolyArmaments().countArmaments(), zone.getCombat().getHolyArmaments().getArmaments().size(), missed.get(0).rolled(),
                        zone.getCombat().getLog().getArmamentsMade() - before, zone.getCombat().getHolyArmaments().countArmaments(), zone.getCombat().getLog().getArmamentsMade() == before));
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(armTarget, stats, HOLY_TAGS);
                zone.getCombat().forceAttackRolls(null);
                HolyArmament first = zone.getCombat().getHolyArmaments().getArmaments().get(zone.getCombat().getHolyArmaments().getArmaments().size() - 1);
                note(f("AC9 the first hit (forced to land): armaments standing %d (1 = %b), id %d, %.0f px from the "
                                + "Drowned (next to it), reach %.0f px, attack time %.1f ms, %.2f s of time; its numbers "
                                + "%.4f-%.4f before conversion = 40%% of the player's %.4f-%.4f (active_skill_minion_damage_"
                                + "+%%_final -60): %b; flame inflicted by its numbers %d ms (none = %b), summons none = %b",
                        zone.getCombat().getHolyArmaments().countArmaments(), zone.getCombat().getHolyArmaments().countArmaments() == 1, first.getId(),
                        Math.hypot(first.getFeetX() - armTarget.getFeetX(), first.getFeetY() - armTarget.getFeetY()),
                        first.getReach(), first.getAttackMillis(), first.getSecondsLeft(), first.getStats().minPhysical,
                        first.getStats().maxPhysical, stats.minPhysical, stats.maxPhysical,
                        Math.abs(first.getStats().minPhysical - 0.4 * stats.minPhysical) < 1e-9
                                && Math.abs(first.getStats().maxPhysical - 0.4 * stats.maxPhysical) < 1e-9,
                        first.getStats().hallowingFlameMillis, first.getStats().hallowingFlameMillis == 0,
                        first.getStats().armamentLimit == 0));
                // A Drowned that thinks (walks to her and attacks), placed beside the armament.
                double[] spot = openSpot(player.getFeetX() - 150, player.getFeetY());
                counter = new AimCountingDrowned(spot[0], spot[1], 3103);
                counter.placeAt(spot[0], spot[1]);
                zone.prepare(counter);
                zone.getInstance().addMonsterNow(counter);
                keepPlayerAlive = true;
                followed = first;
                followedAttacks = 0;
                followedTicks.clear();
                note(f("AC9 a Drowned that thinks put %.0f px from her (it walks to her and attacks), her life kept full "
                        + "during the test", distance(counter, player)));
            });
            then(1, () -> {
                FrameCapture.request("g12_armament_summoned");
                HolyArmament first = followed;
                note(f("AC9 shot g12_armament_summoned: one second after the hit, armaments standing %d; armament %d at "
                                + "(%.0f, %.0f), %.0f px from the Drowned (within its reach %.0f = %b), opacity %.2f; drawn "
                                + "with the weapon's own item picture (poe/items/%s.png, the Driftwood Sceptre's 2D art: "
                                + "ItemArt) %d px tall, standing on its handle, with the pale blue-white glow around it "
                                + "(HolyArmament.pictureOf) and its soft light on the ground; its attacks so far %d",
                        zone().getCombat().getHolyArmaments().countArmaments(), first.getId(), first.getFeetX(), first.getFeetY(),
                        Math.hypot(first.getFeetX() - armTarget.getFeetX(), first.getFeetY() - armTarget.getFeetY()),
                        first.getReach(), first.reaches(armTarget), first.opacity(), first.getWeapon().getPicture(),
                        HolyArmament.PICTURE_HEIGHT, first.getAttacks()));
            });
            thenWhen(() -> swingShotTaken, 2, () -> {
                ZoneScene zone = zone();
                SkillStats stats = plainHoly(true);
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(armTarget, stats, HOLY_TAGS);
                int afterSecond = zone.getCombat().getHolyArmaments().countArmaments();
                java.util.List<HolyArmament> two = zone.getCombat().getHolyArmaments().getArmaments();
                zone.getCombat().strikeUseOnce(armTarget, stats, HOLY_TAGS);
                zone.getCombat().forceAttackRolls(null);
                java.util.List<String> ids = new java.util.ArrayList<>();
                for (HolyArmament each : zone.getCombat().getHolyArmaments().getArmaments()) {
                    ids.add(each.getId() + (each.isActive() ? " standing" : " fading"));
                }
                HolyArmament oldest = two.get(0);
                HolyArmament newest = zone.getCombat().getHolyArmaments().getArmaments().get(zone.getCombat().getHolyArmaments().getArmaments().size() - 1);
                note(f("AC9 the second hit: armaments standing %d (2 = %b), ids %s; the third hit: standing %d (2 = %b), "
                                + "ids %s (the oldest, %d, taken away = %b; base_holy_strike_maximum_number_of_animated_"
                                + "weapons 2, T:grantedeffectstatsetsperlevel r76322)", afterSecond, afterSecond == 2,
                        idsOf(two), zone.getCombat().getHolyArmaments().countArmaments(), zone.getCombat().getHolyArmaments().countArmaments() == 2, ids, oldest.getId(),
                        !oldest.isActive()));
                // The newest is followed from its summon to its end.
                followed = newest;
                followedAttacks = 0;
                followedTicks.clear();
                // Its hits' range: 200 rolls of its numbers (seeded).
                java.util.Random random = new java.util.Random(5);
                double lowest = Double.MAX_VALUE;
                double highest = 0;
                boolean split = true;
                for (int i = 0; i < ARMAMENT_SIMULATED; i++) {
                    Damage hit = newest.getStats().rollHit(random);
                    double total = hit.physical() + hit.lightning();
                    lowest = Math.min(lowest, total);
                    highest = Math.max(highest, total);
                    split &= Math.abs(hit.lightning() - 0.5 * total) < 1e-9;
                }
                note(f("AC9 %d simulated armament hits (seed 5): %.4f to %.4f before conversion; 40%% of the player's "
                                + "%.4f to %.4f = %.4f to %.4f (within 0.05: equal = %b; the spec's 4.97-6.83 is 40%% of "
                                + "12.42-17.08, without the project's Strength multiplier); 50%% lightning on each = %b",
                        ARMAMENT_SIMULATED, lowest, highest, stats.minPhysical, stats.maxPhysical, 0.4 * stats.minPhysical,
                        0.4 * stats.maxPhysical, Math.abs(lowest - 0.4 * stats.minPhysical) < 0.05
                                && Math.abs(highest - 0.4 * stats.maxPhysical) < 0.05, split));
            });
            thenWhen(() -> followed.hasExpired(), 1, () -> {
                HolyArmament newest = followed;
                double lifetime = newest.getEndAge() / (double) SECOND;
                java.util.List<Double> gaps = new java.util.ArrayList<>();
                for (int i = 1; i < followedTicks.size(); i++) {
                    gaps.add((followedTicks.get(i) - followedTicks.get(i - 1)) * 1000.0 / SECOND);
                }
                double sum = 0;
                boolean within = !gaps.isEmpty();
                for (double gap : gaps) {
                    sum += gap;
                    within &= Math.abs(gap - 724) <= 40;
                }
                double average = gaps.isEmpty() ? 0 : sum / gaps.size();
                note(f("AC9 armament %d followed: it stood %.2f s from its summon to its removal (10 s +- 0.2 = %b; "
                                + "base_skill_effect_duration 10000, T:grantedeffectstatsets r11402), standing now = %b; "
                                + "its %d attacks, the gaps between them %s ms, average %.1f ms (724 +- 40 each = %b; the "
                                + "player's Holy Strike time, unverified: the tables have no minion attack time)",
                        newest.getId(), lifetime, Math.abs(lifetime - 10) <= 0.2, newest.isActive(), newest.getAttacks(),
                        gaps, average, within));
                note(f("AC9 the thinking Drowned's blows during the test: %d aimed at the player, %d at anything else "
                                + "(an armament is not Damageable: Monster.think aims at the player or a taunting totem, so "
                                + "it is never the target: count 0 = %b); it stood %.0f px from the player at the end",
                        counter.atPlayer, counter.atOther, counter.atOther == 0, distance(counter, player())));
                keepPlayerAlive = false;
                followed = null;
            });
        }

        private static String idsOf(java.util.List<HolyArmament> armaments) {
            java.util.List<String> ids = new java.util.ArrayList<>();
            for (HolyArmament each : armaments) {
                ids.add(each.getId() + (each.isActive() ? " standing" : " fading"));
            }
            return ids.toString();
        }

        // AC9: a level 1 Drowned killed by an armament: the player's hit leaves it alive, the armament's kill it; the
        // kill's experience and flask charges are the player's, given once.
        private void killedByArmament() {
            then(HolyArmament.FADE_OUT_UPDATES + 2, () -> {
                zone().getCombat().getHolyArmaments().removeArmaments();
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            });
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                victim = standing(PlayerCombat.ATTACK_REACH - 40, 3201, 1, 90);
                victim.setMaximumLife(40);
                victim.refillLife();
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    Item flask = player.getEquipment().get(slot);
                    if (flask != null && flask.getKind() == Item.Kind.FLASK) {
                        flask.setCharges(0);
                    }
                }
                zone.getCombat().forceAttackRolls(true);
                double before = victim.getLife();
                zone.getCombat().strikeUseOnce(victim, plainHoly(true), HOLY_TAGS);
                experienceBefore = player.getExperience();
                chargesBefore = flaskCharges();
                playerRollsBefore = zone.getCombat().getLog().getStrikeRolls();
                armamentAttacksBefore = zone.getCombat().getLog().getArmamentAttacks();
                note(f("AC9 a level 1 Drowned (life set to 40) hit once by the player's Holy Strike (forced to land): life "
                                + "%.2f -> %.2f, alive = %b, armaments standing %d; from now on only the armament hits it "
                                + "(its hit rolls forced to land); experience %d, flask charges %.2f", before,
                        victim.getLife(), !victim.isDead(), zone.getCombat().getHolyArmaments().countArmaments(), experienceBefore, chargesBefore));
            });
            // Checked a second after the death, so a second reward would show.
            thenWhen(() -> victim.isDead(), SECOND, () -> {
                ZoneScene zone = zone();
                zone.getCombat().forceAttackRolls(null);
                Player player = player();
                long gained = player.getExperience() - experienceBefore;
                double charges = flaskCharges() - chargesBefore;
                long expected = Math.round(Experience.forKill(victim.getExperience(), victim.getLevel(), player.getLevel()));
                note(f("AC9 the Drowned died by the armament: dead = %b; armament attacks since the player's hit %d, the "
                                + "player's hit rolls since %d (killed by the armament = %b); experience gained %d (one "
                                + "kill's Experience.forKill = %d: given once = %b); flask charges gained %.2f (one kill's "
                                + "FlaskCharges.forKill per flask %.2f x %d flasks = %.2f: given once = %b); the armament "
                                + "now waits by the player (no living monster within 400 px of it): target %s",
                        victim.isDead(), zone.getCombat().getLog().getArmamentAttacks() - armamentAttacksBefore,
                        zone.getCombat().getLog().getStrikeRolls() - playerRollsBefore, zone.getCombat().getLog().getArmamentAttacks() > armamentAttacksBefore
                                && zone.getCombat().getLog().getStrikeRolls() == playerRollsBefore, gained, expected, gained == expected,
                        charges, FlaskCharges.forKill(victim), flaskCount(), FlaskCharges.forKill(victim) * flaskCount(),
                        Math.abs(charges - FlaskCharges.forKill(victim) * flaskCount()) < 1e-6,
                        zone.getCombat().getHolyArmaments().getArmamentTarget() == null || zone.getCombat().getHolyArmaments().getArmamentTarget().isDead() ? "none living" : "a monster"));
            });
        }

        // AC10: Hallowing Flame played on level 1 Drowned.
        private void flame() {
            then(HolyArmament.FADE_OUT_UPDATES + 2, () -> {
                zone().getCombat().getHolyArmaments().removeArmaments();
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            // Run 1: the player's hit inflicts it, the armament's next hit uses it up.
            then(3, () -> {
                ZoneScene zone = zone();
                flamed = standing(PlayerCombat.ATTACK_REACH - 40, 3301, 1, 0);
                flamed.setMaximumLife(100000);
                flamed.refillLife();
                SkillStats stats = hallowedHoly(true);
                zone.getCombat().forceAttackRolls(true);
                PlayerCombat.StrikeHit hit = zone.getCombat().strikeUseOnce(flamed, stats, HOLY_TAGS).get(0);
                armamentAttacksBefore = zone.getCombat().getLog().getArmamentAttacks();
                note(f("AC10 Hallow linked to Holy Strike (supports \"%s\", flame %d ms): the player's hit (forced to land) "
                                + "rolled physical %.3f + lightning %.3f + fire %.3f; the extra fire that hit gained %.3f (the "
                                + "hit that inflicted it had no extra fire = %b); flame present after it = %b, %.2f s left "
                                + "(6 s +- 0.2 = %b; T:grantedeffectstatsets r13016 hallowing_flame_duration_ms 6000); "
                                + "armaments standing %d; the armaments' hit rolls stay forced to land",
                        skillOf(GemType.HOLY_STRIKE).describeSupports(), stats.hallowingFlameMillis,
                        hit.rolled().physical(), hit.rolled().lightning(), hit.rolled().fire(), zone.getCombat().getLog().getLastHallowExtraFire(),
                        zone.getCombat().getLog().getLastHallowExtraFire() == 0 && hit.rolled().fire() == 0, flamed.hasHallowingFlame(),
                        flamed.getHallowingFlameSecondsLeft(), Math.abs(flamed.getHallowingFlameSecondsLeft() - 6) <= 0.2,
                        zone.getCombat().getHolyArmaments().countArmaments()));
            });
            then(1, () -> {
                FrameCapture.request("g12_hallowing_flame");
                note(f("AC10 shot g12_hallowing_flame: the Drowned %.0f px from the Templar carries the flame (%.2f s "
                                + "left): an orange haze over its body (Monster.draw, FLAME_ORANGE) and the flame's icon "
                                + "(T:buffvisuals r2344 Art/2DArt/BuffIcons/HallowingFlameDebuff.dds, "
                                + "poe/skills/hallowing_flame.png) right of its life bar (Hud.drawHallowingFlameMark)",
                        distance(flamed, player()), flamed.getHallowingFlameSecondsLeft()));
            });
            thenWhen(() -> seenAttacks > armamentAttacksBefore, 1, () -> {
                double expected = GemType.HALLOWING_FLAME_FIRE_PERCENT / 100.0 * flamed.physicalAfterDefences(seenHit);
                note(f("AC10 the next hit, the armament's: rolled physical %.3f + lightning %.3f; extra fire %.4f = 30%% of "
                                + "its physical part after armour (armour %.0f: %.4f) = %.4f: equal = %b; then lowered by the "
                                + "Drowned's fire resistance %.0f%% (T:monsterresistances r2 Cold1 FireNormal 0); the flame "
                                + "present after that hit = %b (gone = %b)", seenHit.physical(), seenHit.lightning(),
                        seenExtra, flamed.getArmour(), flamed.physicalAfterDefences(seenHit), expected,
                        Math.abs(seenExtra - expected) < 1e-9 && seenExtra > 0, flamed.getResistances()[0], seenFlame,
                        !seenFlame));
                armamentAttacksBefore = seenAttacks;
            });
            thenWhen(() -> seenAttacks > armamentAttacksBefore, 1, () -> {
                zone().getCombat().forceAttackRolls(null);
                note(f("AC10 the armament's hit after it: extra fire %.4f (none = %b); an armament's hit does not inflict "
                                + "the flame: present = %b", seenExtra, seenExtra == 0, flamed.hasHallowingFlame()));
            });
            // Run 2: the player inflicts it, then her own next hit (Holy Strike without the support) uses it up.
            then(SECOND / 2, () -> {
                ZoneScene zone = zone();
                zone.getCombat().getHolyArmaments().removeArmaments();
                Monster second = standing(PlayerCombat.ATTACK_REACH - 40, 3303, 1, 90);
                second.setMaximumLife(100000);
                second.refillLife();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(second, hallowedHoly(false), HOLY_TAGS);
                boolean present = second.hasHallowingFlame();
                PlayerCombat.StrikeHit next = zone.getCombat().strikeUseOnce(second, plainHoly(false), HOLY_TAGS).get(0);
                double extra = zone.getCombat().getLog().getLastHallowExtraFire();
                double expected = GemType.HALLOWING_FLAME_FIRE_PERCENT / 100.0 * second.physicalAfterDefences(next.rolled());
                boolean after = second.hasHallowingFlame();
                zone.getCombat().strikeUseOnce(second, plainHoly(false), HOLY_TAGS);
                double third = zone.getCombat().getLog().getLastHallowExtraFire();
                zone.getCombat().forceAttackRolls(null);
                note(f("AC10 second run, on another Drowned: the player's hit with Hallow inflicts the flame (present = %b); "
                                + "her next hit (Holy Strike without the support) gains extra fire %.4f = 30%% of its "
                                + "physical %.3f after armour (%.4f): equal = %b; the flame after it = %b (gone = %b); a "
                                + "second hit after it gains %.4f (none = %b)", present, extra, next.rolled().physical(),
                        expected, Math.abs(extra - expected) < 1e-9 && extra > 0, after, !after, third, third == 0));
                // A spell's hit (Fireball, through the same hitMonster) and a bleed's tick do not use it up.
                Monster third3 = standing(PlayerCombat.ATTACK_REACH - 40, 3305, 1, 180);
                third3.setMaximumLife(100000);
                third3.refillLife();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(third3, hallowedHoly(false), HOLY_TAGS);
                zone.getCombat().forceAttackRolls(null);
                SkillStats fireball = new ActiveSkill(ItemGenerator.gem(GemType.FIREBALL)).computeStats(player());
                zone.getCombat().hitOnce(third3, fireball);
                note(f("AC10 a spell: Fireball's hit (attack = %b) on a Drowned with the flame: extra fire %.4f (none = %b), "
                                + "the flame still present = %b", fireball.attack, zone.getCombat().getLog().getLastHallowExtraFire(),
                        zone.getCombat().getLog().getLastHallowExtraFire() == 0, third3.hasHallowingFlame()));
                third3.bleed(2);
                flamed = third3;
                lifeBefore = third3.getLife();
            });
            then(1, () -> note(f("AC10 a bleed (2/s) ran on it for half a second: life %.2f -> %.2f (it bled), "
                            + "the flame still present = %b", lifeBefore, flamed.getLife(), flamed.hasHallowingFlame())));
            // An armament's hit on a monster with no flame inflicts none.
            then(HolyArmament.FADE_OUT_UPDATES + 2, () -> {
                ZoneScene zone = zone();
                Monster fourth = standing(PlayerCombat.ATTACK_REACH - 40, 3307, 1, 270);
                fourth.setMaximumLife(100000);
                fourth.refillLife();
                Monster clean = standing(PlayerCombat.ATTACK_REACH + 60, 3309, 1, 270);
                clean.setMaximumLife(100000);
                clean.refillLife();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(fourth, hallowedHoly(true), HOLY_TAGS);
                HolyArmament armament = zone.getCombat().getHolyArmaments().getArmaments().get(zone.getCombat().getHolyArmaments().getArmaments().size() - 1);
                Damage hit = zone.getCombat().getHolyArmaments().armamentHitOnce(armament, clean);
                zone.getCombat().forceAttackRolls(null);
                note(f("AC10 an armament summoned by a Hallow-supported Holy Strike (its numbers' flame %d ms) hits a "
                                + "Drowned only it has hit: hit %s, that Drowned's flame = %b (an armament's hit does not "
                                + "inflict it: the support \"does not modify skills used by minions\", T:grantedeffects "
                                + "r13080)", armament.getStats().hallowingFlameMillis, hit == null ? "missed" : f("%.3f",
                                hit.physical() + hit.lightning()), clean.hasHallowingFlame()));
                zone.getCombat().getHolyArmaments().removeArmaments();
            });
            // Its end by itself: inflicted, then checked at 5.8 s and 6.3 s.
            then(348, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                flamed = standing(PlayerCombat.ATTACK_REACH - 40, 3311, 1, 0);
                flamed.setMaximumLife(100000);
                flamed.refillLife();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(flamed, hallowedHoly(false), HOLY_TAGS);
                zone.getCombat().forceAttackRolls(null);
                flameTick = ticks;
            });
            then(30, () -> note(f("AC10 the flame at %.2f s after the hit: present = %b (%.2f s left)",
                    (ticks - flameTick) / (double) SECOND, flamed.hasHallowingFlame(),
                    flamed.getHallowingFlameSecondsLeft())));
            then(1, () -> note(f("AC10 the flame at %.2f s after the hit: present = %b (gone by itself = %b)",
                    (ticks - flameTick) / (double) SECOND, flamed.hasHallowingFlame(), !flamed.hasHallowingFlame())));
        }

        // AC9: a zone change takes the armaments away.
        private void zoneChange() {
            then(1, () -> {
                ZoneScene zone = zone();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(flamed, plainHoly(true), HOLY_TAGS);
                zone.getCombat().forceAttackRolls(null);
            });
            then(2, () -> {
                oldZone = zone();
                note("AC9 before the zone change: armaments standing " + oldZone.getCombat().getHolyArmaments().countArmaments() + " in "
                        + oldZone.getInstance().getArea().getName());
                game.travelTo("1_1_town");
            });
            thenWhen(() -> game.getCurrentZone() != null && game.getCurrentZone() != oldZone
                    && "1_1_town".equals(game.getCurrentAreaId()), 2, () -> note(f("AC9 after the zone change to %s: the "
                            + "Strand's armaments standing %d, still drawn %d (count 0 = %b); the new zone's %d",
                    zone().getInstance().getArea().getName(), oldZone.getCombat().getHolyArmaments().countArmaments(), oldZone.getCombat().getHolyArmaments().getArmaments().size(),
                    oldZone.getCombat().getHolyArmaments().countArmaments() == 0 && oldZone.getCombat().getHolyArmaments().getArmaments().isEmpty(), zone().getCombat().getHolyArmaments().countArmaments())));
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

    // AC15: 300 updates of the Templar using Holy Strike (the key held, Hallow linked) at five standing Drowned around
    // her (life 100 000), the aim moving to the next one every EVERY updates; her armaments fight beside her.
    static class TemplarFrameTime extends TemplarScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int sheetsBefore;
        private int templarSheetsBefore;
        private int rollsBefore;
        private int mostFlamed;
        private int aimed;

        @Override
        protected String name() {
            return "g12_templar_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(TEMPLAR_NAME, CharacterClass.TEMPLAR);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                takeSceptre();
                armSceptre(true);
            });
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                for (int i = 0; i < 5; i++) {
                    // Each inside her reach, 72 degrees apart around her.
                    Monster drowned = standing(90, 3400 + i, 1, -90 + i * 72);
                    drowned.setMaximumLife(100000);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                // Two armaments from the start: two hits forced to land (the summon's own path; without the support, so
                // the flames counted are the run's own).
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(pack.get(0), plainHoly(true), HOLY_TAGS);
                zone.getCombat().strikeUseOnce(pack.get(1), plainHoly(true), HOLY_TAGS);
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().resetPeaks();
                sheetsBefore = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                templarSheetsBefore = templarSheetsLoaded();
                rollsBefore = zone.getCombat().getLog().getStrikeRolls();
                StringBuilder distances = new StringBuilder();
                for (Monster drowned : pack) {
                    distances.append(distances.length() == 0 ? "" : ", ").append(Math.round(distance(drowned, player)));
                }
                note("AC15 setup: the Driftwood Sceptre with Holy Strike and Hallow Support (\""
                        + skillOf(GemType.HOLY_STRIKE).describeSupports() + "\"), five standing Drowned (life 100 000) at "
                        + distances + " px; armaments standing " + zone.getCombat().getHolyArmaments().countArmaments() + " (two = "
                        + (zone.getCombat().getHolyArmaments().countArmaments() == 2) + "); the key held, the aim on the next Drowned every " + EVERY
                        + " updates, mana filled each time. Sheets in memory before = " + sheetsBefore
                        + ", the Templar's five loaded = " + templarSheetsBefore);
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                ZoneScene zone = zone();
                pressKey(game, holyKey(), false);
                note(frameTimeSummary("AC15 " + RUN + " updates, the Templar using Holy Strike (" + (zone.getCombat().getLog().getStrikeRolls()
                        - rollsBefore) + " strike hit rolls, " + zone.getCombat().getLog().getArmamentAttacks() + " armament attacks, "
                        + zone.getCombat().getLog().getFlamesInflicted() + " flames inflicted, " + zone.getCombat().getLog().getFlamesConsumed() + " used up)", frames));
                note(frameLimits("AC15", frames));
                note("AC15 peak armaments standing at once: " + zone.getCombat().getLog().getPeakArmaments() + " (2 = "
                        + (zone.getCombat().getLog().getPeakArmaments() == 2) + ", never above 4 = " + (zone.getCombat().getLog().getPeakArmaments() <= 4)
                        + "); armaments made " + zone.getCombat().getLog().getArmamentsMade() + "; peak monsters carrying a flame at once "
                        + zone.getCombat().getLog().getPeakFlamed() + " (seen by the scenario " + mostFlamed + "; under 5 = "
                        + (zone.getCombat().getLog().getPeakFlamed() < 5) + ")");
                int sheetsAfter = ActorSprite.countSheets(true) + ActorSprite.countSheets(false);
                note("AC15 sheets in memory: before " + sheetsBefore + ", after " + sheetsAfter + " (equal = "
                        + (sheetsBefore == sheetsAfter) + "); the Templar's five loaded before " + templarSheetsBefore
                        + ", after " + templarSheetsLoaded() + " (equal = " + (templarSheetsBefore == templarSheetsLoaded())
                        + ")");
            });
        }

        private void step(int update) {
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
            }
            int flamed = 0;
            for (Monster drowned : pack) {
                flamed += drowned.hasHallowingFlame() ? 1 : 0;
            }
            mostFlamed = Math.max(mostFlamed, flamed);
            if (update % EVERY == 0) {
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(aimed++ % pack.size()));
                if (update == 0) {
                    pressKey(game, holyKey(), true);
                }
            }
            if (update == 150) {
                FrameCapture.request("g12_templar_frame_time");
            }
        }

        private int templarSheetsLoaded() {
            int loaded = 0;
            java.awt.Color light = zone().getInstance().getMap().getAmbient();
            for (String sheet : CharacterClass.TEMPLAR.getSheets()) {
                loaded += ActorSprite.isLoaded(ActorSprite.sheetKey(sheet, light)) ? 1 : 0;
            }
            return loaded;
        }
    }
}
