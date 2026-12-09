package scenarios;

import Exile.world.AreaInstance;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.actors.HungryCorpse;
import Exile.world.InstanceCache;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.actors.MonsterStats;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.items.Rarity;
import Exile.ui.UiList;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 022-dying-exile-hungry-corpse:
// The Dying Exile talks, a Hungry Corpse kills him and drops the class skill gem.
public final class Spec022DyingExileHungryCorpse {
    private Spec022DyingExileHungryCorpse() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("exile_no_weapon", ExileNoWeapon::new);
        registry.register("exile_weapon_corpse", ExileWeaponCorpse::new);
        registry.register("exile_gem_drop", ExileGemDrop::new);
    }

    // The Dying Exile's scene (spec 022): a new game with the real kit (C03), the monsters
    // cleared, the exile clicked through the zone's real click path. The moments of the
    // scene (his speech opening, the corpse rising, his death) are caught as they happen.
    abstract static class ExileScript extends NpcScript {
        // Where the mouse rests for the shots: open sand, away from the windows, the HUD
        // and the exile's label.
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1500, 700);
        // The player walks up from the north, so the exile and his label end up below the
        // talk window (a label the window covers isn't drawn).
        protected static final double[] FROM_ABOVE = {270, 250, 290, 230, 310, 210, 330};
        protected DyingExileScene scene;
        // Update at which the speech first opened, the corpse appeared, the exile died (-1: not yet).
        protected int speechAt = -1;
        protected int corpseAt = -1;
        protected int diedAt = -1;
        protected boolean listEverShown;
        private java.util.List<Double> frames;
        private String framesLabel;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected boolean clearsBag() {
            return false;
        }

        @Override
        protected void script() {
            scene = zone.getExileScene();
            exileScript();
        }

        protected abstract void exileScript();

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            listEverShown |= talk.getList() != null;
            if (speechAt < 0 && talk.getSpeech() != null) {
                speechAt = updates;
                onSpeech();
            }
            if (corpseAt < 0 && scene.getCorpse() != null && zone.getInstance().getMonsters().contains(scene.getCorpse())) {
                corpseAt = updates;
            }
            if (diedAt < 0 && scene.isExileDead()) {
                diedAt = updates;
            }
            if (frames != null) {
                frames.add(game.getLastFrameMillis());
                if (frames.size() == SAMPLE) {
                    FrameCapture.note(frameTimeSummary(name() + ": AC8 " + framesLabel, frames));
                    FrameCapture.note(frameLimits(name() + ": AC8 " + framesLabel, frames));
                    frames = null;
                }
            }
        }

        protected void onSpeech() {
        }

        // SAMPLE frame times from the next update on, noted when done.
        protected void startMeasuring(String label) {
            frames = new java.util.ArrayList<>();
            framesLabel = label;
        }

        protected boolean isMeasuring() {
            return frames != null;
        }

        // The C03 club lying by the spawn, picked up and put in the weapon slot (test set-up:
        // the player can do the same with a click on its label and the inventory).
        protected void equipGroundClub() {
            for (GroundItem item : zone.getInstance().getGroundItems()) {
                if (item.item().getBase() == ItemBase.DRIFTWOOD_CLUB) {
                    zone.getInstance().removeGroundItemNow(item);
                    player.getEquipment().equip(EquipmentSlot.MAIN_HAND, item.item());
                    player.refreshSkills();
                    return;
                }
            }
            throw new IllegalStateException("No Driftwood Club on the ground");
        }

        protected String weaponNote() {
            Item hand = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            return "weapon equipped = " + DyingExileScene.hasWeapon(player) + " (" + (hand == null ? "empty weapon slot"
                    : hand.getName()) + ")";
        }

        // The speech's text as its list shows it (lines joined, a blank line read back as the
        // table's paragraph break), against the table's text.
        protected static boolean showsText(NpcTalkPanel.Speech speech, String table) {
            StringBuilder shown = new StringBuilder();
            for (String line : speech.getLines().getLines()) {
                shown.append(shown.length() == 0 ? "" : line.isEmpty() ? "\n" : " ").append(line);
            }
            String fromList = shown.toString().replace(" \n ", NpcTalk.PARAGRAPH_BREAK).replace("\n ", NpcTalk.PARAGRAPH_BREAK);
            return fromList.equals(table) && speech.getText().equals(table);
        }

        protected void noteSpeech(String key, String source) {
            NpcTalkPanel.Speech speech = talk.getSpeech();
            String table = NpcTalk.get().text(key);
            FrameCapture.note(name() + ": speech open = " + (speech != null) + ", title \"" + (speech == null ? ""
                    : speech.getTitle()) + "\", option list shown = " + listEverShown + ", text key " + key + " (" + source
                    + ")");
            if (speech == null) {
                return;
            }
            FrameCapture.note(name() + ": speech text equals table = " + showsText(speech, table) + "; rows under it: "
                    + (speech.getContinueButton() == null ? "" : "\"Continue\" ") + "\"" + speech.getGoodbyeButton().getLabel()
                    + "\"; panel " + speech.getLeft() + ", " + speech.getTop() + " size " + speech.getWidth() + " x "
                    + speech.getHeight() + " (bottom y = " + (speech.getTop() + speech.getHeight()) + "); scrollbar shown = "
                    + speech.getLines().isBarShown() + " (" + speech.getLines().getLineCount() + " lines, "
                    + speech.getLines().getVisibleLines() + " shown)");
            FrameCapture.note(name() + ": text shown (resources/npc_talk.txt, copied from the game's row; a line break "
                    + "written \\n): \"" + table.replace("\n", "\\n") + "\"");
            java.awt.Rectangle label = exile.labelBounds();
            int labelTop = zone.getCamera().toScreenY(label.y);
            FrameCapture.note(name() + ": exile's name label on the screen from y = " + labelTop + " to "
                    + (labelTop + label.height) + ", below the window's bottom (" + (speech.getTop() + speech.getHeight())
                    + ") so it is drawn = " + (labelTop >= speech.getTop() + speech.getHeight() && !exile.isDead()));
            UiList lines = speech.getLines();
            for (int i = 1; i <= lines.getLineCount(); i++) {
                FrameCapture.note(name() + ":   line " + i + ": \"" + lines.getLine(i) + "\"");
            }
        }

        protected double distance(double x1, double y1, double x2, double y2) {
            return Math.hypot(x2 - x1, y2 - y1);
        }

        protected String exileState() {
            return "exile alive = " + !exile.isDead() + ", exile clickable = " + exile.isClickable() + ", label drawn = "
                    + !exile.isDead() + ", flag " + DyingExileScene.TALKED_FLAG + " = " + scene.hasFlag(DyingExileScene.TALKED_FLAG)
                    + ", flag " + DyingExileScene.DIED_FLAG + " = " + scene.hasFlag(DyingExileScene.DIED_FLAG)
                    + ", state sequence = " + scene.getHistory();
        }

        // The weapon speech, the corpse and the exile's death: the club equipped, the player
        // that far from the exile, a click on him. True once his speech has been shown.
        protected void startWeaponScene(double distance) {
            then(1, () -> {
                equipGroundClub();
                standAt(exile, distance, FROM_ABOVE);
            });
            then(4, () -> FrameCapture.note(name() + ": " + weaponNote() + "; player at " + playerPlace() + ", "
                    + distance(exile) + " px from the exile"));
            click(() -> onNpc(exile));
            then(1, () -> placeMouse(MOUSE_AWAY));
        }
    }

    // AC1, AC2: no weapon; the exile clicked from 300 px (the player walks up), his no-weapon
    // speech at once (no list), the flag; Goodbye, then a second click: the same text.
    static class ExileNoWeapon extends ExileScript {
        private String firstText;

        @Override
        protected String name() {
            return "exile_no_weapon";
        }

        @Override
        protected void exileScript() {
            then(1, () -> {
                ZoneMap map = zone.getInstance().getMap();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "exile_no_weapon: AC2 exile at (%.0f, %.0f), spawn point (%.0f, %.0f): distance from the spawn = "
                                + "%.0f px (100..350: %b); lying = %b",
                        exile.getFeetX(), exile.getFeetY(), map.getSpawnX(), map.getSpawnY(),
                        distance(exile.getFeetX(), exile.getFeetY(), map.getSpawnX(), map.getSpawnY()),
                        distance(exile.getFeetX(), exile.getFeetY(), map.getSpawnX(), map.getSpawnY()) >= 100
                                && distance(exile.getFeetX(), exile.getFeetY(), map.getSpawnX(), map.getSpawnY()) <= 350,
                        exile.isLying()));
                for (GroundItem item : zone.getInstance().getGroundItems()) {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "exile_no_weapon: on the ground: %s, %.0f px from the exile", item.item().getName(),
                            distance(item.x(), item.y(), exile.getFeetX(), exile.getFeetY())));
                }
                standAt(exile, 300, FROM_ABOVE);
            });
            then(4, () -> FrameCapture.note("exile_no_weapon: " + weaponNote() + "; player at " + playerPlace() + ", "
                    + distance(exile) + " px from the exile; flag " + DyingExileScene.TALKED_FLAG + " before = "
                    + scene.hasFlag(DyingExileScene.TALKED_FLAG)));
            click(() -> onNpc(exile));
            then(1, () -> {
                FrameCapture.note("exile_no_weapon: clicked the exile at (" + game.getMouse().getX() + ", "
                        + game.getMouse().getY() + "): walking to him = " + (zone.getTalkTarget() == exile)
                        + ", talk window open = " + talk.isOpen());
                placeMouse(MOUSE_AWAY);
            });
            then(180, () -> {
            });
            then(1, () -> {
                FrameCapture.request("exile_no_weapon");
                FrameCapture.note("exile_no_weapon: AC1 after the walk: player " + playerPlace() + ", " + distance(exile)
                        + " px from the exile; " + weaponNote() + "; option list shown = " + listEverShown);
                noteSpeech(DyingExileScene.NO_WEAPON_TEXT, "T:npctextaudio r156, T:npctalk r174");
                FrameCapture.note("exile_no_weapon: exile's label drawn = " + !exile.isDead() + " (\"" + exile.getName()
                        + "\" at " + exile.labelBounds() + "); AC2 flag " + DyingExileScene.TALKED_FLAG + " = "
                        + scene.hasFlag(DyingExileScene.TALKED_FLAG) + "; scene state " + scene.getState()
                        + ", sequence " + scene.getHistory());
                firstText = talk.getSpeech() == null ? null : talk.getSpeech().getText();
            });
            click(() -> centre(talk.getSpeech().getGoodbyeButton().bounds()));
            then(2, () -> FrameCapture.note("exile_no_weapon: Goodbye clicked: talk window open = " + talk.isOpen()));
            click(() -> onNpc(exile));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                placeMouse(MOUSE_AWAY);
                FrameCapture.note("exile_no_weapon: AC2 clicked again: speech open = " + (speech != null)
                        + ", option list shown = " + listEverShown + ", second talk text equals first = "
                        + (speech != null && speech.getText().equals(firstText)) + ", corpse risen = "
                        + (scene.getCorpse() != null));
                pressKey(game, KeyEvent.VK_ESCAPE, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_ESCAPE, false));
            then(2, () -> FrameCapture.note("exile_no_weapon: Escape: talk window open = " + talk.isOpen()
                    + "; flag " + DyingExileScene.TALKED_FLAG + " = " + scene.hasFlag(DyingExileScene.TALKED_FLAG)
                    + ", exile alive = " + !exile.isDead() + ", state " + scene.getState()));
        }
    }

    // AC3-AC5, AC8: the club equipped, the weapon speech; the corpse rising 2 s later, its
    // numbers; the exile dead and the corpse after the player.
    static class ExileWeaponCorpse extends ExileScript {
        private double playerLifeAtDeath;
        private double corpseToPlayerAtDeath;

        @Override
        protected String name() {
            return "exile_weapon_corpse";
        }

        @Override
        protected void onSpeech() {
            startMeasuring("300 updates from the weapon speech opening (speech open, corpse rising, killing the exile, "
                    + "then fighting the player)");
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (speechAt >= 0 && updates == speechAt + 10) {
                FrameCapture.request("exile_weapon_corpse_1");
                FrameCapture.note("exile_weapon_corpse: AC3 " + weaponNote() + "; shot 10 updates after the speech opened");
                noteSpeech(DyingExileScene.WEAPON_TEXT, "T:npctextaudio r154, T:npctalk r175");
                String text = talk.getSpeech() == null ? "" : talk.getSpeech().getText();
                FrameCapture.note("exile_weapon_corpse: AC3 ends on \"...if there's-\" = " + text.endsWith("if there's-")
                        + ", Continue offered = " + (talk.getSpeech() != null && talk.getSpeech().getContinueButton() != null));
            }
            if (corpseAt >= 0 && updates == corpseAt) {
                FrameCapture.note("exile_weapon_corpse: corpse appeared " + (corpseAt - speechAt)
                        + " updates after the speech opened (" + DyingExileScene.RISE_AFTER_UPDATES / 60.0
                        + " s); speech still open = " + (talk.getSpeech() != null));
            }
            if (corpseAt >= 0 && updates == corpseAt + 30) {
                noteCorpse();
            }
            if (diedAt >= 0 && updates == diedAt) {
                HungryCorpse corpse = scene.getCorpse();
                playerLifeAtDeath = player.getLife();
                corpseToPlayerAtDeath = distance(corpse.getFeetX(), corpse.getFeetY(), player.getFeetX(), player.getFeetY());
                FrameCapture.note("exile_weapon_corpse: exile died " + (diedAt - corpseAt) + " updates after the corpse "
                        + "appeared (rise " + HungryCorpse.RISE_UPDATES + " + attack " + HungryCorpse.KILL_UPDATES
                        + " updates); talk window open = " + talk.isOpen());
            }
            if (diedAt >= 0 && updates == diedAt + 25) {
                HungryCorpse corpse = scene.getCorpse();
                FrameCapture.request("exile_weapon_corpse_3");
                double toPlayer = distance(corpse.getFeetX(), corpse.getFeetY(), player.getFeetX(), player.getFeetY());
                FrameCapture.note("exile_weapon_corpse: AC5 " + exileState());
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "exile_weapon_corpse: AC5 corpse %s, facing %s, state %s, distance to the player %.0f px (%.0f px when "
                                + "the exile died: moving to the player = %b); corpse life %.0f / %.0f (life was 16 = %b); "
                                + "player life %.0f / %d (still full = %b)",
                        corpse.getName(), corpse.getFacing(), corpse.getState(), toPlayer, corpseToPlayerAtDeath,
                        toPlayer < corpseToPlayerAtDeath, corpse.getLife(), corpse.getMaximumLife(),
                        corpse.getMaximumLife() == 16, player.getLife(), player.getMaximumLife(),
                        player.getLife() >= player.getMaximumLife() && playerLifeAtDeath >= player.getMaximumLife()));
            }
        }

        private void noteCorpse() {
            HungryCorpse corpse = scene.getCorpse();
            MonsterStats stats = MonsterStats.of(corpse.getTypeName(), corpse.getLevel(), Rarity.NORMAL);
            FrameCapture.request("exile_weapon_corpse_2");
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "exile_weapon_corpse: AC4 %d updates (%.2f s) after the corpse appeared: %s (MonsterVarieties %s), level %d, "
                            + "drawn with the Drowned's sheets (%s), rise opacity %.2f (idle sheet fading in over %.1f s), state %s",
                    updates - corpseAt, (updates - corpseAt) / 60.0, corpse.getName(), stats.kind().variety(), corpse.getLevel(),
                    String.join(", ", Creature.ZOMBIE_SHEETS), corpse.riseOpacity(), HungryCorpse.RISE_UPDATES / 60.0,
                    corpse.getState()));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "exile_weapon_corpse: AC4 life = %.0f (22 x 72%% = %.2f), hit range %.2f-%.2f (mean %.2f = 4.99 x 90%%, "
                            + "+/- %.0f%%; rolled hits kept to a tenth: %.1f-%.1f), attack time %.0f ms (%d updates), reach %.0f, "
                            + "speed %.0f, experience %.0f (level 1, 20 x 90%%), armour %.0f, evasion %.0f, accuracy %.0f",
                    corpse.getMaximumLife(), stats.baseLife(), stats.minHit(), stats.maxHit(), stats.baseHit(),
                    stats.kind().damageSpread(), MonsterStats.roundHit(stats.minHit()), MonsterStats.roundHit(stats.maxHit()),
                    stats.attackTimeMillis(), corpse.getAttackTime(), stats.kind().attackDistance(), stats.kind().movementSpeed(),
                    corpse.getExperience(), corpse.getArmour(), corpse.getEvasion(), corpse.getAccuracy()));
            NpcTalkPanel.Speech speech = talk.getSpeech();
            if (speech != null) {
                int labelTop = zone.getCamera().toScreenY(exile.labelBounds().y);
                FrameCapture.note("exile_weapon_corpse: AC4 speech still open (bottom y = " + (speech.getTop() + speech.getHeight())
                        + "), exile's label from y = " + labelTop + ": drawn = "
                        + (labelTop >= speech.getTop() + speech.getHeight() && !exile.isDead()));
            }
            double toExile = distance(corpse.getFeetX(), corpse.getFeetY(), exile.getFeetX(), exile.getFeetY());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "exile_weapon_corpse: AC4 corpse at (%.0f, %.0f), distance to the exile = %.0f px (40..90: %b); exile alive = %b",
                    corpse.getFeetX(), corpse.getFeetY(), toExile, toExile >= 40 && toExile <= 90, !exile.isDead()));
        }

        @Override
        protected void exileScript() {
            startWeaponScene(300);
            then(600, () -> {
            });
            then(1, () -> FrameCapture.note("exile_weapon_corpse: end: " + exileState() + "; measuring done = "
                    + !isMeasuring()));
        }
    }

    // AC6-AC8: the scene played through, the corpse killed by holding the left button on it
    // (the real attack path), the gem on the ground; a second Drowned killed; then the Strand
    // left and entered again within 10 minutes (the cache's clock moved by hand).
    static class ExileGemDrop extends ExileScript {
        private static final long MINUTE = 60 * 1000;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private boolean attacking;
        private int hits;
        private double lastLife;
        private long experienceBefore;
        private double deathX;
        private double deathY;
        private int killedAt = -1;
        private int roundTrip;
        private int wait;
        private AreaInstance first;

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        protected String name() {
            return "exile_gem_drop";
        }

        @Override
        protected void onSpeech() {
            startMeasuring("300 updates from the weapon speech opening (speech, corpse, the player's fight with it)");
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (roundTrip == 0) {
                super.update(game, updatesInZone);
                return;
            }
            ZoneScene current = game.getCurrentZone();
            if (roundTrip == 1) {
                if (current == null && wait++ > 10) {
                    game.travelTo("1_1_1");
                    roundTrip = 2;
                }
                return;
            }
            if (current == null || updatesInZone < 5) {
                return;
            }
            if (updatesInZone == 5) {
                DyingExileScene again = current.getExileScene();
                Npc exileAgain = current.exileNpc();
                long corpses = current.getInstance().getMonsters().stream().filter(m -> m instanceof HungryCorpse).count();
                FrameCapture.note("exile_gem_drop: AC7 back after 2 min (fake clock): same instance = "
                        + (current.getInstance() == first) + ", exile alive = " + !exileAgain.isDead() + ", exile clickable = "
                        + exileAgain.isClickable() + ", gems dropped = " + again.getGemsDropped() + ", Hungry Corpses in the "
                        + "zone = " + corpses + " (dead: " + current.getInstance().getMonsters().stream()
                        .filter(m -> m instanceof HungryCorpse && m.isDead()).count() + "), Heavy Strike gems on the ground = "
                        + heavyStrikesOn(current.getInstance()) + ", state " + again.getState());
            }
            if (updatesInZone == 70) {
                DyingExileScene again = current.getExileScene();
                FrameCapture.request("exile_gem_drop_return");
                FrameCapture.note("exile_gem_drop: AC7 one second later: gems dropped = " + again.getGemsDropped()
                        + ", Hungry Corpses = " + current.getInstance().getMonsters().stream()
                        .filter(m -> m instanceof HungryCorpse).count() + ", state sequence = " + again.getHistory());
            }
            if (updatesInZone == 75) {
                game.stop();
            }
        }

        private static long heavyStrikesOn(AreaInstance instance) {
            return instance.getGroundItems().stream().filter(g -> g.item().getBase().getGem() == GemType.HEAVY_STRIKE).count();
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            HungryCorpse corpse = scene.getCorpse();
            if (diedAt >= 0 && updates == diedAt + 5 && !attacking && killedAt < 0) {
                // The left button held on the corpse: the click attacks it and the name lock
                // keeps swinging at it while the button is down.
                attacking = true;
                lastLife = corpse.getLife();
                experienceBefore = player.getExperience();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "exile_gem_drop: the exile died; the left button held on the corpse (life %.0f / %.0f), %.0f px "
                                + "from the player; player experience before = %d",
                        corpse.getLife(), corpse.getMaximumLife(), distance(corpse.getFeetX(), corpse.getFeetY(),
                                player.getFeetX(), player.getFeetY()), experienceBefore));
            }
            if (attacking) {
                if (corpse.getLife() < lastLife) {
                    hits++;
                    FrameCapture.note(String.format(java.util.Locale.ROOT, "exile_gem_drop: hit %d: corpse life %.1f -> %.1f",
                            hits, lastLife, corpse.getLife()));
                    lastLife = corpse.getLife();
                }
                if (corpse.isDead()) {
                    attacking = false;
                    killedAt = updates;
                    deathX = corpse.getFeetX();
                    deathY = corpse.getFeetY();
                    game.getMouse().setLeftPressed(false);
                    placeMouse(MOUSE_AWAY);
                } else {
                    placeMouse(new java.awt.Point(zone.getCamera().toScreenX(corpse.getFeetX()),
                            zone.getCamera().toScreenY(corpse.getFeetY() - 50)));
                    game.getMouse().setLeftPressed(true);
                }
            }
            if (killedAt >= 0 && updates == killedAt + 20) {
                noteGem();
            }
            if (killedAt >= 0 && updates == killedAt + 21) {
                // A second, ordinary Drowned by the player, killed through the zone's own hit path.
                Monster drowned = new Monster(player.getFeetX() + 120, player.getFeetY(), 7);
                zone.prepare(drowned);
                zone.getInstance().addMonsterNow(drowned);
                zone.strike(drowned, Damage.physical(1000));
                FrameCapture.note("exile_gem_drop: AC6 a second ordinary " + drowned.getName() + " killed: dead = "
                        + drowned.isDead());
            }
            if (killedAt >= 0 && updates == killedAt + 24) {
                java.util.List<String> lying = new java.util.ArrayList<>();
                for (GroundItem item : zone.getInstance().getGroundItems()) {
                    lying.add(item.item().getName() + (item == scene.getGem() ? " (the scene's gem)" : ""));
                }
                FrameCapture.note("exile_gem_drop: AC6 after the second Drowned: gems dropped = " + scene.getGemsDropped()
                        + "; ground items = " + lying + " (the Drowned's own random drop, if any, is an ordinary loot roll)");
            }
            // Once the frame times are noted.
            if (killedAt >= 0 && updates >= killedAt + 30 && !isMeasuring() && roundTrip == 0) {
                leaveForRoundTrip();
            }
        }

        private void noteGem() {
            GroundItem gem = scene.getGem();
            FrameCapture.request("exile_gem_drop");
            FrameCapture.note("exile_gem_drop: AC6 corpse killed with " + hits + " hits (3 or fewer = " + (hits <= 3)
                    + ") by the left button held on it; experience gained = " + (player.getExperience() - experienceBefore)
                    + "; player life " + Math.round(player.getLife()) + " / " + player.getMaximumLife());
            if (gem == null) {
                FrameCapture.note("exile_gem_drop: AC6 no gem dropped  <-- WRONG");
                return;
            }
            GemType type = gem.item().getBase().getGem();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "exile_gem_drop: AC6 gems dropped = %d: \"%s\" at (%.0f, %.0f), %.0f px from where the corpse died "
                            + "(%.0f, %.0f) (within 60 = %b); %s, mana cost %d; ground label text \"%s\"; state %s, sequence %s",
                    scene.getGemsDropped(), gem.item().getName(), gem.x(), gem.y(), distance(gem.x(), gem.y(), deathX, deathY),
                    deathX, deathY, distance(gem.x(), gem.y(), deathX, deathY) <= 60, type.describe().get(0),
                    type.getManaCost(), gem.item().getName(), scene.getState(), scene.getHistory()));
        }

        private void leaveForRoundTrip() {
            first = zone.getInstance();
            FrameCapture.note("exile_gem_drop: AC7 leaving the Strand (kept by the cache), the clock moved 2 minutes");
            game.leaveToBlankScreen();
            now[0] += 2 * MINUTE;
            roundTrip = 1;
        }

        @Override
        protected void exileScript() {
            startWeaponScene(120);
            // The scene and the round trip run from everyUpdate; this only stops a run that hangs.
            then(3000, () -> {
            });
            then(1, () -> FrameCapture.note("exile_gem_drop: timed out  <-- WRONG"));
        }
    }
}
