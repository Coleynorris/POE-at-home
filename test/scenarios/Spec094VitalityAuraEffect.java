package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.ActorSprite;
import Exile.combat.Buff;
import Exile.effects.BuffArt;
import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.SkillEffects;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec093SteelskinFortifyBuffEffect.BuffEffect;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 094-vitality-aura-effect:
// Play Vitality's aura effect from the game's particle data.
public final class Spec094VitalityAuraEffect {
    private Spec094VitalityAuraEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("aura_effect", AuraEffect::new);
        registry.register("aura_effect_frame_time", AuraEffectFrameTime::new);
    }

    // Spec 094: Vitality's aura effect on the player (BuffArt VITALITY). Two runs on the Strand sand from the same
    // seed, the Marauder with Vitality in a Plate Vest (as vitality_use) and two standing Drowned near her: run 1 with
    // the effect shown (vitality_effect_a..d), run 2 with it off (vitality_no_effect); each run switches the aura on,
    // off, on and off again through its key. The file lines (AC1, AC2, AC3, AC4) reuse spec 093's BuffEffect notes;
    // death, a gem taken out, a zone change and the same-seed check are played headless (AC7, AC8).
    static class AuraEffect extends BuffEffect {
        private static final long AURA_SEED = 94;
        private static final double UPDATE = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double SCALE = ParticlePlayer.PX_PER_WORLD_UNIT;
        private static final double DROWNED_LIFE = 100000;
        // Shot times in updates after the aura goes on (150 ms, 1 s, 3 s) and after it goes off (300 ms).
        private static final int ON_150 = 9;
        private static final int ON_1S = 60;
        private static final int ON_3S = 180;
        private static final int OFF_300 = 18;
        private static final int TITLE_WAIT = 360;
        // Just outside the red band's ring (radius 77 px), so they stand near her without covering it.
        private static final double[] FIRST_AT = {105, -15};
        private static final double[] SECOND_AT = {-90, 55};
        private int auraRun = -1;
        private int auraTick;
        private int auraStep;
        private int releaseTick = -1;
        private int auraKey;
        private boolean onSeen;
        private int switchesOn;
        private int onAt = -1;
        private int offAt = -1;
        private int on2At = -1;
        private int off2At = -1;
        private int goneAt = -1;
        private int drawsAtOn;
        private double aroundX;
        private double aroundY;
        private Monster first;
        private Monster second;
        private StringBuilder auraTrace;
        private StringBuilder auraEvents;
        private final String[] auraTraces = new String[2];
        private final String[] auraSummaries = new String[2];
        private final java.util.Set<String> shotsTaken = new java.util.HashSet<>();
        private java.util.List<ParticlePlayer.Play> lastPlays = java.util.List.of();

        @Override
        protected String name() {
            return "aura_effect";
        }

        private static String fmt(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(9000);
                player.setLevel(10);
                wearVigilant(player, vitality, null, null);
                standOnSand();
                auraKey = keyOf(GemType.VITALITY);
                BuffArt art = zone.getEffects().getBuffEffects().vitalityArt();
                note(fmt("setup: the Strand, Marauder level %d (life %d, mana %.0f), %s in a Plate Vest (skill slot %d, "
                                + "key %s, as vitality_use sets it up); the player at (%.0f, %.0f) on open sand; two standing "
                                + "Drowned (life %.0f) %s and %s px away (seeds 9401, 9402 every run); skill effects and damage "
                                + "rolls seeded with %d at each run's start; run 1 with the effect shown, run 2 the same with "
                                + "it off (BuffArt.setShown(false))", player.getLevel(), player.getMaximumLife(),
                        player.getMana(), gem(vitality), slotOf(GemType.VITALITY),
                        player.getSkillBar().getKeyName(slotOf(GemType.VITALITY)), aroundX, aroundY, DROWNED_LIFE,
                        java.util.Arrays.toString(FIRST_AT), java.util.Arrays.toString(SECOND_AT), AURA_SEED));
                fileLines(art);
                emitterLines(art);
                lifetimes(art);
                sizes(art);
                auraFileNotes(art);
                auraSizes(art);
                auraConstants(art);
                auraEndings();
                auraSameSeed();
            });
            then(TITLE_WAIT, () -> { });
            then(1, () -> startAuraRun(0));
            then(100000, () -> { });
        }

        // Open sand with room for the player and both Drowned, away from the Dying Exile.
        private void standOnSand() {
            double[][] offsets = {{420, 120}, {380, -160}, {300, 260}, {-380, 200}, {260, 0}, {0, 0}};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            for (double[] offset : offsets) {
                double x = startX + offset[0];
                double y = startY + offset[1];
                if (zone.isOpenGround(x, y) && zone.isOpenGround(x + FIRST_AT[0], y + FIRST_AT[1])
                        && zone.isOpenGround(x + SECOND_AT[0], y + SECOND_AT[1]) && zone.isOpenGround(x + 170, y)
                        && zone.isOpenGround(x - 170, y)) {
                    player.respawn(x, y);
                    break;
                }
            }
            aroundX = player.getFeetX();
            aroundY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        private void startAuraRun(int which) {
            auraRun = which;
            BuffArt.setShown(auraRun == 0);
            player.respawn(aroundX, aroundY);
            paintGroundAround(zone, player);
            if (first != null) {
                zone.getInstance().removeMonsterNow(first);
            }
            if (second != null) {
                zone.getInstance().removeMonsterNow(second);
            }
            first = addDrowned(aroundX + FIRST_AT[0], aroundY + FIRST_AT[1], 9401, DROWNED_LIFE);
            second = addDrowned(aroundX + SECOND_AT[0], aroundY + SECOND_AT[1], 9402, DROWNED_LIFE);
            placeMouse(MOUSE_AWAY);
            zone.getCombat().seedSkillEffects(AURA_SEED);
            zone.getCombat().seedDamageRandom(AURA_SEED);
            auraTick = 0;
            auraStep = 0;
            switchesOn = 0;
            onAt = offAt = on2At = off2At = goneAt = -1;
            onSeen = player.isAuraOn(vitality);
            auraTrace = new StringBuilder();
            auraEvents = new StringBuilder();
            note(fmt("run %d: effect %s; aura on at the start %b (false expected); on cooldown %b (false expected)",
                    auraRun + 1, auraRun == 0 ? "shown" : "off", player.isAuraOn(vitality),
                    player.getCooldowns().isOnCooldown(vitality)));
        }

        private String auraCooldown() {
            Engine.Cooldown cooldown = player.getCooldowns().getCooldown(vitality);
            return cooldown == null ? "0" : String.valueOf(cooldown.remaining());
        }

        private void pressAura() {
            pressKey(game, auraKey, true);
            releaseTick = auraTick + 1;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (zone == null || auraRun < 0 || auraStep >= 6) {
                return;
            }
            auraTick++;
            if (releaseTick >= 0 && auraTick >= releaseTick) {
                pressKey(game, auraKey, false);
                releaseTick = -1;
            }
            SkillEffects effects = zone.getEffects();
            boolean on = player.isAuraOn(vitality);
            if (on != onSeen) {
                if (on) {
                    switchesOn++;
                    if (switchesOn == 1) {
                        onAt = auraTick;
                        drawsAtOn = effects.getBuffEffects().getAuraModelDraws();
                    } else {
                        on2At = auraTick;
                    }
                    lastPlays = effects.getBuffEffects().getLiveAuraPlays();
                    auraEvent("Vitality on (switch " + switchesOn + ")");
                    note(fmt("AC7 run %d: the aura went on (switch %d) at update %d: live aura plays %d (%s expected), "
                                    + "aura plays started %d, plays of its parts going on %d", auraRun + 1, switchesOn,
                            auraTick, effects.getBuffEffects().countLiveAuraPlays(), BuffArt.isShown() ? "1" : "0: effect off",
                            effects.getBuffEffects().countAuraPlaysStarted(), effects.getBuffEffects().getAuraPlays().size()));
                } else {
                    if (switchesOn == 1) {
                        offAt = auraTick;
                    } else {
                        off2At = auraTick;
                    }
                    auraEvent("Vitality off (used again)");
                    boolean stopped = true;
                    for (ParticlePlayer.Play play : lastPlays) {
                        stopped &= play.isStopped();
                    }
                    note(fmt("AC7 run %d: the aura went off (used again) at update %d: its plays stopped = %b, live "
                                    + "aura plays %d (0 expected), live aura particles %d", auraRun + 1, auraTick, stopped,
                            effects.getBuffEffects().countLiveAuraPlays(), effects.getBuffEffects().countAuraParticles()));
                }
                onSeen = on;
            }
            auraTrace.append(fmt("%d %.4f %.4f %d %d %.4f %b %s %d;", auraTick, player.getLife(), player.getMana(),
                    player.getReservedMana(), player.getUnreservedMaximumMana(),
                    player.getStats().get(Stat.LIFE_REGENERATION), on, auraCooldown(), zone.getCombat().getLog().getAuraRefusedNoMana()));
            if (offAt >= 0 && goneAt < 0 && effects.getBuffEffects().countAuraParticles() == 0) {
                goneAt = auraTick;
            }
            auraShots(effects);
            auraSteps(effects);
        }

        private void auraEvent(String what) {
            auraEvents.append(fmt("%s at update %d (life %.4f, mana %.4f, reserved %d, life regeneration %.4f per "
                            + "second, cooldown %s, refusals %d); ", what, auraTick, player.getLife(), player.getMana(),
                    player.getReservedMana(), player.getStats().get(Stat.LIFE_REGENERATION), auraCooldown(),
                    zone.getCombat().getLog().getAuraRefusedNoMana()));
        }

        private void auraSteps(SkillEffects effects) {
            switch (auraStep) {
                case 0 -> {
                    if (auraTick == 2) {
                        pressAura();
                        auraStep = 1;
                    }
                }
                case 1 -> {
                    if (onAt >= 0 && auraTick == onAt + ON_3S + 1 && !player.getCooldowns().isOnCooldown(vitality)) {
                        pressAura();
                        auraStep = 2;
                    }
                }
                case 2 -> {
                    // On again once the shot after the end is taken and the cooldown is over.
                    if (offAt >= 0 && auraTick >= offAt + OFF_300 + 2 && !player.getCooldowns().isOnCooldown(vitality)) {
                        pressAura();
                        auraStep = 3;
                    }
                }
                case 3 -> {
                    if (on2At >= 0 && auraTick >= on2At + ON_1S && !player.getCooldowns().isOnCooldown(vitality)) {
                        pressAura();
                        auraStep = 4;
                    }
                }
                case 4 -> {
                    // The next run starts as this one did: the cooldown over.
                    if (off2At >= 0 && auraTick >= off2At + 30 && !player.getCooldowns().isOnCooldown(vitality)) {
                        endAuraRun(effects);
                        auraStep = 5;
                    }
                }
                case 5 -> {
                    if (auraRun == 0) {
                        startAuraRun(1);
                    } else {
                        BuffArt.setShown(true);
                        note("AC6 the per-update gameplay trace (life, mana, reserved mana, unreserved maximum, life "
                                + "regeneration per second, aura on, Vitality's cooldown, refusals for lack of mana) is the "
                                + "same with the effect shown and off = " + auraTraces[0].equals(auraTraces[1]) + " ("
                                + auraTraces[0].split(";").length + " updates compared)");
                        note("AC6 the switch updates, life, mana, reservation, regeneration, cooldowns and refusals at each "
                                + "switch are the same with the effect shown and off = "
                                + auraSummaries[0].equals(auraSummaries[1]));
                        auraStep = 6;
                        game.stop();
                    }
                }
                default -> {
                }
            }
        }

        private void endAuraRun(SkillEffects effects) {
            auraTraces[auraRun] = auraTrace.toString();
            auraSummaries[auraRun] = fmt("switches on %d: on at %d, off at %d, on again at %d, off again at %d; "
                    + "events: %s", switchesOn, onAt, offAt, on2At, off2At, auraEvents);
            note(fmt("AC6 run %d (effect %s): %s", auraRun + 1, auraRun == 0 ? "shown" : "off", auraSummaries[auraRun]));
            note(fmt("AC6 run %d: %d updates after the last switch off: live aura particles %d, aura plays going on %d, "
                            + "live aura plays %d: 0 = %b", auraRun + 1, auraTick - off2At, effects.getBuffEffects().countAuraParticles(),
                    effects.getBuffEffects().getAuraPlays().size(), effects.getBuffEffects().countLiveAuraPlays(), effects.getBuffEffects().countAuraParticles() == 0
                            && effects.getBuffEffects().getAuraPlays().isEmpty() && effects.getBuffEffects().countLiveAuraPlays() == 0));
            if (auraRun == 0) {
                note(fmt("AC7 run 1: off then on again (update %d, %d after it went off): aura plays started in the run %d "
                                + "(2 expected: a new play for each switch on), never two live at once for one aura",
                        on2At, on2At - offAt, effects.getBuffEffects().countAuraPlaysStarted()));
                note(fmt("AC3 in play: the aura went off at update %d; its last particle was gone at update %d, %d "
                                + "updates after (the file has no particle emitter: none is ever born, so 0; the longest "
                                + "lifetime + 2 updates = 2 updates: within = %b); its models are drawn only while the "
                                + "aura is on (vitality_effect_d)", offAt, goneAt, Math.max(0, goneAt - offAt),
                        goneAt >= 0 && goneAt - offAt <= 2));
            }
        }

        private void auraShots(SkillEffects effects) {
            if (auraRun == 0) {
                if (onAt >= 0 && switchesOn == 1) {
                    auraShot(effects, "vitality_effect_a", onAt + ON_150, "150 ms after the aura went on");
                    auraShot(effects, "vitality_effect_b", onAt + ON_1S, "1 s after the aura went on");
                    auraShot(effects, "vitality_effect_c", onAt + ON_3S, "3 s after the aura went on");
                }
                if (offAt >= 0 && switchesOn == 1) {
                    auraShot(effects, "vitality_effect_d", offAt + OFF_300, "300 ms after the aura went off");
                }
            } else if (onAt >= 0 && switchesOn == 1) {
                auraShot(effects, "vitality_no_effect", onAt + ON_150, "the effect off (BuffArt.setShown(false)), the "
                        + "aura on: 150 ms after it went on");
            }
        }

        private void auraShot(SkillEffects effects, String shot, int at, String when) {
            if (auraTick != at || !shotsTaken.add(shot)) {
                return;
            }
            FrameCapture.request(shot);
            StringBuilder icons = new StringBuilder();
            for (Buff buff : player.getBuffs()) {
                icons.append(icons.length() == 0 ? "" : ", ").append(buff.getName());
            }
            int[] lit = auraLit(effects);
            int draws = effects.getBuffEffects().getAuraModelDraws() - drawsAtOn;
            note(fmt("AC5 %s: %s (update %d of run %d); the player at (%.0f, %.0f); aura on %b, reserved mana %d (the "
                            + "grey band on the mana globe: %d px drawn); buff icons: %s; Drowned near her %d; lit pixels of "
                            + "the effect drawn alone round the player: %d (farthest %d px); live aura plays %d, live "
                            + "particles %d; frames SkillEffects.drawGround drew the aura's models in since it went on: %d",
                    shot, when, auraTick, auraRun + 1, player.getFeetX(), player.getFeetY(), player.isAuraOn(vitality),
                    player.getReservedMana(), zone.getHud().getLastReservedHeight(), icons, nearby(), lit[0], lit[1],
                    effects.getBuffEffects().countLiveAuraPlays(), effects.getBuffEffects().countAuraParticles(), draws));
            // The aura on with its effect shown but nothing lit fails the spec (AC5), as do model draws that do not
            // match the effect being shown.
            if (BuffArt.isShown() && player.isAuraOn(vitality) && (lit[0] == 0 || draws == 0)) {
                note("AC5 " + shot + ": the aura is on and its effect is not lit  <-- WRONG");
                throw new IllegalStateException("spec 094 AC5: " + shot + ": the aura is on and its effect is not lit");
            }
            if (!BuffArt.isShown() && draws != 0) {
                note("AC5 " + shot + ": the effect is off but its models were drawn  <-- WRONG");
                throw new IllegalStateException("spec 094 AC5: " + shot + ": models drawn with the effect off");
            }
        }

        // The effect alone round the player on a grey probe (BuffArt.measure): the plays of the aura on (or the last
        // ones, stopped, after it went off) and the models while it is on, as SkillEffects.drawGround draws them.
        private int[] auraLit(SkillEffects effects) {
            BuffArt art = effects.getBuffEffects().vitalityArt();
            java.util.List<ParticlePlayer.Play> live = effects.getBuffEffects().getLiveAuraPlays();
            java.util.List<ParticlePlayer.Play> plays = live.isEmpty() ? lastPlays : live;
            if (!BuffArt.isShown() || plays.isEmpty()) {
                return new int[]{0, 0};
            }
            boolean withModels = !live.isEmpty();
            int[] m = art.measure(plays.get(0), withModels, plays.get(0).getX(), plays.get(0).getY());
            for (int i = 1; i < plays.size(); i++) {
                int[] more = art.measure(plays.get(i), false, plays.get(i).getX(), plays.get(i).getY());
                m = new int[]{m[0] + more[0], Math.max(m[1], more[1])};
            }
            return m;
        }

        private int nearby() {
            int count = 0;
            for (Monster monster : zone.getInstance().getMonsters()) {
                count += Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY()) < 200
                        ? 1 : 0;
            }
            return count;
        }

        // AC1: what the two files hold, the files left out, the cast flash looked for.
        private void auraFileNotes(BuffArt art) {
            note("AC1 vitality: what the files hold: life_regen.epk only attaches aura_in.ao (attachment point `*`), and "
                    + "affected_player.epk only attaches affected_player.ao (`*`); each .ao is a skinned model "
                    + "(AnimationController: metadata liferegen.amd / affected_player.amd, default_animation `animate`; "
                    + "ClientAnimationController skeleton .ast; SkinMesh skin liferegen.sm / affected_player.sm; an empty "
                    + "Lights list) and names no .pet, .trl or other effect: emitters 0, trails 0, meshes 0 in the "
                    + "particle file (the exporter visited the 4 files and found no particle). The models' flat shapes are "
                    + "drawn as Fortify's model is (BuffArt.Model, spec 093), from the game's own .ao (translated), .sm, "
                    + ".amd, .mat, translated mesh (.smd.json) and texture copies kept beside the particle file (extracted "
                    + "with poe_data_tools extract / translate / dump-art: art/models/effects/monster_effects/auras_2013/"
                    + "life_regen/*, .../affected/player/*, art/particles/monster_particles/aura_2013/liferegen/*, "
                    + ".../affective/player/*)");
            for (BuffArt.Model model : art.getModels()) {
                note("AC1 vitality model " + model.getAo() + " (part " + model.getPart() + "): skin " + model.getSkin()
                        + ", mesh " + model.getMesh() + ", animation " + model.getAnimation() + " (not played)");
                for (String line : model.getLog()) {
                    note("AC1 vitality model " + model.getAo() + ": " + line);
                }
                note(fmt("AC2 vitality model %s: part %s, given by its .ao's name (%s); started with the aura on "
                                + "(Player.switchAuraOn), %s, gone on the update it goes off (a model has no particles to "
                                + "live out)", model.getAo(),
                        model.getPart(), model.getPart().equals(BuffArt.AURA) ? "attached by life_regen.epk, "
                                + "T:buffvisuals r172 EPKFiles2" : "attached by affected_player.epk, T:buffvisuals r172 "
                                + "EPKFiles1",
                        BuffArt.ON_CASTER.contains(model.getPart()) ? "drawn under the creatures at the player's feet "
                                + "while it is on" : "not drawn on the caster (the look of a character the aura reaches; "
                                + "see the rune circle line)"));
            }
            note("AC2 vitality: no emitter is played: the file names none (both .ao files are models). The parts are "
                    + "given by the file a model's .ao is: aura for " + BuffArt.AURA_FILES + ", affected for "
                    + BuffArt.AFFECTED_FILES + " (which list is the caster's look is unverified); both start on the "
                    + "update the aura goes on and end on the update it goes off; no `start` line names an animation or "
                    + "bone group (the .epk files attach their .ao at `*`, the whole player)");
            note("AC1 vitality: aura_in.ao's three shapes pCylinderShape2..4 (materials testc.mat alpha-tested `test.png`, "
                    + "adac.mat added `ada.png`, multic.mat multiplied `multi.png`, each picture a red strip that "
                    + "ScaleMoveUV scrolls along the band) are open bands round the centre, from radius 60.6 units (about "
                    + "29.5 units up) out to 96 units (about 17.7 units up): a red ring round the player's feet, sloping "
                    + "down outwards. They are drawn as that ring seen from above (BuffArt.bandLayer), flat at the mean "
                    + "of the two edges' heights, each of their triangles laid with the mesh's own texture coordinates. "
                    + "The poe_data_tools translation garbles tex_coord0 (it climbs by 0.00046 per vertex whatever the "
                    + "vertex); the true ones are the raw .smd's half floats at byte 20 of each vertex, decoded by "
                    + "poe-extract's smd_to_gltf.py into liferegen.gltf / liferegen.bin (kept beside the particle file). "
                    + "They say: u runs once round the ring (1.00 per turn, the same for all three shapes) and v covers "
                    + "0.242..0.756 of the strip, so each band shows its strip's one slash once round the feet; the three "
                    + "bands carry the same u, so their slashes lie on each other (the alpha-tested body, the added glow "
                    + "and the multiplied shade of one slash). The game's own picture of the aura (poewiki "
                    + "Life_Regen_Aura_screenshot.png, the monster version of this aura) shows the same: one red crescent "
                    + "slash round each character, not a full ring. They turn as ScaleMoveUV moves u (UV_move -0.5 "
                    + "per second over 1 u per turn: 0.5 turns per second; the direction from the sign of u against the "
                    + "angle). The model's own animation does not move them: liferegen.ast's one animation `animate` "
                    + "(unpacked with poe-extract's ast_tracks.py) has one track, the root bone, with scale 1 1 1, an "
                    + "unturned rotation and position 0 at frames 0 and 23. Not drawn of them: the slope between the two "
                    + "edges (12 units of height: one mean height), the Muddle graph's wobble");
            note("AC1 vitality: the blue rune circle (affected_player.epk, T:buffvisuals EPKFiles1) is not Vitality's "
                    + "own: the same file is EPKFiles1 of every player aura row (r149 armour, r150 evasion, r151 resists, "
                    + "r152..154 fire / cold / lightning resist, r155 energy shield, r157 / r161 / r165 fire / cold / "
                    + "lightning damage, the talisman rows), while each row's EPKFiles2 is the aura's own folder "
                    + "(player_auras/life_regen/life_regen.epk here); monster auras split the same way (EPKFiles1 "
                    + "monster_buffed/... on the monsters reached, EPKFiles2 monster_auras/... the aura's own). So the red "
                    + "band is Vitality's look and the blue circle the look every aura gives a character it reaches. It is "
                    + "loaded, its part played and logged, but not drawn on the caster (BuffArt.ON_CASTER = "
                    + BuffArt.ON_CASTER + "): the game's Life Regen Aura picture shows only red slashes round the "
                    + "characters, and a blue circle under the caster reads as another aura (Grace, Clarity). It would be "
                    + "drawn on an ally the aura reaches; the game has none here. Whether the game draws EPKFiles1 on the "
                    + "caster is unverified");
            note("AC1 vitality: the colour of each shape is its picture's own times the material's DarkenTex `scale` "
                    + "(Metadata/Effects/Graphs/General/DarkenTex.fxgraph, extracted: ConstantPixel `scale` x the albedo's "
                    + "rgb, Multiply3, Texturing stage), worked in linear light: BasicColour marks the pictures `\"srgb\": "
                    + "true`, so the shader samples them as linear, scales, and the screen shows the result back in sRGB "
                    + "(the standard sRGB curve, MoltenStrikeArt.linear / srgb, as Molten Strike's glow). DarkenTex 0.333 "
                    + "thus keeps a mid red at about 0.6 of its sRGB value, not 0.333 (BuffArt.Colouring). The "
                    + "material's Ambient value is not a colour: Ambient.fxgraph (extracted) is one AddAmbientLighting "
                    + "node on the albedo at the Lighting_Calc stage, the scene's ambient light (the game's lighting is "
                    + "out of scope). The same rule holds for Fortify's model (DarkenTex 0.75 on fortify_buffc.mat; "
                    + "fortify_buff_multic.mat has no DarkenTex: 1)");
            note("AC1 vitality: testc.mat's ForceAlphaTest (Metadata/Effects/Graphs/General/ForceAlphaTest.fxgraph, "
                    + "extracted: only `overriden_blend_mode: AlphaTest`) makes the slash's body solid: a pixel is drawn "
                    + "whole or not at all, cut at alpha " + ParticlePlayer.ALPHA_TEST + " as the particle player cuts "
                    + "AlphaTest (ParticlePlayer.ALPHA_TEST, spec 087; the graph names no threshold of its own)");
            note("AC1 vitality: lines of the model files the code does not use: the .ao's ClientAnimationController "
                    + "skeleton (.ast, its keyframes: the animation `animate` is not played, the shapes stand still), the "
                    + "empty Lights list, the .sm's BoundingBox (the shapes' own boxes are read from the mesh), the "
                    + "materials' texture formats and source names, the translation's tex_coord0 (garbled: the glTF copy "
                    + "is read instead), and these shader graphs (by name): Ambient (lighting), Muddle, DisableLighting. "
                    + "Read: BasicColour (the picture and its sRGB flag), ForceAdditive / ForceMultiply (the blend), "
                    + "ForceAlphaTest (the cut), DarkenTex (the colour scale), ScaleMoveUV (the band's turn)");
            note("AC1 left out (not exported): metadata/effects/spells/monsters_effects/microtransactions/.../"
                    + "player_auras/vitality/* (a paid cosmetic for the aura), metadata/effects/spells/monsters_effects/"
                    + "aura/vaal_auras/caster/vitality_caster.epk (Vaal Vitality's, a monster's and another gem's), "
                    + "monster_buff/life_regen/* (monsters' aura), supports/divine_sentinel/* (another skill), "
                    + "totems/spells/life_regen/* (a totem's): not named by T:buffvisuals r172 player_aura_life_regen; "
                    + "art/models/effects/monster_effects/auras_2013/affected/life_regen/* (liferegen.sm of the "
                    + "affected folder) is not attached by either start file and is left out too");
            note("AC1 the cast flash (out of scope): no `*_cast` file in metadata/effects/spells/monsters_effects/aura/"
                    + "player_auras/life_regen/ (it holds life_regen.epk and aura_in.ao only, poe_data_tools list); "
                    + "aura_in.ao is the lasting look attached by life_regen.epk, played here as the aura part");
        }

        // Scope 6: the largest picture drawn (a model layer: the file has no emitter) next to the player's height.
        private void auraSizes(BuffArt art) {
            ActorSprite sprite = player.getSprite(Creature.State.IDLE);
            int frameHeight = sprite.getFrameHeight();
            int body = sprite.getTallestHeadHeight();
            BuffArt.Layer biggest = null;
            for (BuffArt.Model model : art.getModels()) {
                boolean drawn = BuffArt.ON_CASTER.contains(model.getPart());
                for (BuffArt.Layer layer : model.getLayers()) {
                    note(fmt("AC4 scope 6 vitality model layer %s (%s): material %s, picture %s, blend %s, DarkenTex %s, "
                                    + "square %.2f x %.2f units at %.2f units up x %.4f = %.1f px across (squashed to %.1f px), "
                                    + "%.1f px above the feet; %s", layer.shape(), model.getAo(), layer.material(),
                            layer.picture(), layer.blend().getMode(), java.util.Arrays.toString(layer.tint()),
                            layer.width(), layer.depth(), layer.height(), SCALE, layer.width() * SCALE,
                            layer.depth() * SCALE * ParticlePlayer.FLAT, layer.height() * SCALE,
                            drawn ? "drawn on the player" : "not drawn on the caster (part " + model.getPart() + ")"));
                    if (!drawn) {
                        continue;
                    }
                    if (biggest == null || Math.max(layer.width(), layer.depth())
                            > Math.max(biggest.width(), biggest.depth())) {
                        biggest = layer;
                    }
                }
            }
            if (biggest == null) {
                note(fmt("AC4 scope 6 vitality: no emitter and no model layer drawn; the player's sprite frame is %d px "
                        + "high (her body %d px)  <-- WRONG", frameHeight, body));
                return;
            }
            double px = Math.max(biggest.width(), biggest.depth()) * SCALE;
            note(fmt("AC4 scope 6 vitality: no emitter in the file; the biggest thing drawn is the model layer %s, %.1f "
                            + "px across (%.2f units x %.4f); the player's sprite frame height %d px: ratio %.2f (her drawn "
                            + "body, feet to head, %d px: ratio %.2f); the picture is not resized", biggest.shape(), px,
                    Math.max(biggest.width(), biggest.depth()), SCALE, frameHeight, px / frameHeight, body, px / body));
        }

        private void auraConstants(BuffArt art) {
            note(fmt("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the files' sizes", Player.PIXELS_PER_UNIT, SCALE));
            note(fmt("AC4 constants the change adds: none that change the effect. BuffArt: the names VITALITY, AURA, "
                            + "AFFECTED and the effect file names that pick a part (AURA_FILES = %s, AFFECTED_FILES = %s: "
                            + "T:buffvisuals r172 EPKFiles2 / EPKFiles1 and the .ao each attaches); the aura's parent length "
                            + "is unbounded (Double.MAX_VALUE: an aura lasts until switched off, no number of the effect). "
                            + "BuffArt.band: a shape counts as a band round the centre when its box's centre is within a "
                            + "hundredth of its width of the origin (a test of the shape, no number of the effect); its "
                            + "radii, heights, turn speed and colour come from the mesh and the material. "
                            + "BuffArt.Colouring adds no number: it reuses the sRGB curve of MoltenStrikeArt.linear / srgb "
                            + "(the published standard, made package-visible) and ParticlePlayer.ALPHA_TEST 0.5 (spec 087, "
                            + "made package-visible); ON_CASTER is a list of part names. "
                            + "SkillEffects: none (seeds from nextPlaySeed). Player: getAurasOn (no number). ZoneScene: "
                            + "SLAM_HALF_ANGLE_DEGREES made package-visible for the frame-time scenario (unchanged). Warm-up "
                            + "at loading took %.0f ms. The models are drawn at the player's feet, each shape at its own "
                            + "height from the mesh", BuffArt.AURA_FILES, BuffArt.AFFECTED_FILES, art.getWarmUpMillis()));
        }

        // AC7 headless: each way the aura ends (used again, death, its gem taken out), and a zone change (a new
        // ZoneScene makes a new SkillEffects, ZoneScene.effects: the aura, still on, starts its play on that
        // SkillEffects' first update).
        private void auraEndings() {
            BuffArt.setShown(true);
            for (String way : new String[]{"used again", "the player died", "its gem taken out"}) {
                Item gem = ItemGenerator.gem(GemType.VITALITY);
                Player who = auraPlayer(gem, null, 10);
                SkillEffects effects = new SkillEffects();
                effects.seed(4242);
                effects.getBuffEffects().updateBuffEffects(who);
                use(who, gem);
                effects.getBuffEffects().updateBuffEffects(who);
                int liveOn = effects.getBuffEffects().countLiveAuraPlays();
                switch (way) {
                    case "used again" -> {
                        Engine.Cooldown cooldown = who.getCooldowns().getCooldown(gem);
                        if (cooldown != null) {
                            cooldown.reset();
                        }
                        use(who, gem);
                    }
                    case "the player died" -> who.die();
                    default -> {
                        who.getEquipment().get(EquipmentSlot.BODY_ARMOUR).getSockets().get(0).setGem(null);
                        who.refreshSkills();
                        who.update();
                    }
                }
                effects.getBuffEffects().updateBuffEffects(who);
                note(fmt("AC7 headless, the aura ended by %s: on before %b, live aura plays while on %d; after: aura on "
                                + "%b, live aura plays %d (0 expected), plays still going %d, live particles %d", way, liveOn > 0,
                        liveOn, who.isAuraOn(gem), effects.getBuffEffects().countLiveAuraPlays(), effects.getBuffEffects().getAuraPlays().size(),
                        effects.getBuffEffects().countAuraParticles()));
            }
            Item gem = ItemGenerator.gem(GemType.VITALITY);
            Player who = auraPlayer(gem, null, 10);
            use(who, gem);
            SkillEffects oldZone = new SkillEffects();
            oldZone.getBuffEffects().updateBuffEffects(who);
            SkillEffects newZone = new SkillEffects();
            int before = newZone.getBuffEffects().countLiveAuraPlays();
            newZone.getBuffEffects().updateBuffEffects(who);
            note(fmt("AC7 headless zone change: the aura on (%b) before the change; the old zone's effects had %d live "
                            + "aura play; the new zone's SkillEffects (a new ZoneScene makes its own) had %d before its first "
                            + "update and %d after it: the effect plays in the new zone from its first update (the log line "
                            + "\"Aura effect: Vitality started (the aura was already on at this zone's first update)\")",
                    who.isAuraOn(gem), oldZone.getBuffEffects().countLiveAuraPlays(), before, newZone.getBuffEffects().countLiveAuraPlays()));
            int switches = 0;
            int mostLive = 0;
            SkillEffects effects = new SkillEffects();
            Item again = ItemGenerator.gem(GemType.VITALITY);
            Player switcher = auraPlayer(again, null, 10);
            StringBuilder counts = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                Engine.Cooldown cooldown = switcher.getCooldowns().getCooldown(again);
                if (cooldown != null) {
                    cooldown.reset();
                }
                use(switcher, again);
                switches++;
                effects.getBuffEffects().updateBuffEffects(switcher);
                mostLive = Math.max(mostLive, effects.getBuffEffects().countLiveAuraPlays());
                counts.append(counts.length() == 0 ? "" : ", ").append(switcher.isAuraOn(again) ? "on" : "off")
                        .append(' ').append(effects.getBuffEffects().countLiveAuraPlays());
            }
            note(fmt("AC7 headless: %d switches in a row (on, off, ...), the live aura plays after each: %s; most live at "
                    + "once %d (never two for one aura = %b); plays started %d", switches, counts, mostLive, mostLive <= 1,
                    effects.getBuffEffects().countAuraPlaysStarted()));
        }

        // AC8: two headless plays from the same seed, 1 s after the aura went on.
        private void auraSameSeed() {
            int[] one = headlessAt1s(4242);
            java.util.List<double[]> onePositions = lastPositions;
            int[] oneSamples = lastSamples;
            int[] two = headlessAt1s(4242);
            java.util.List<double[]> twoPositions = lastPositions;
            int[] twoSamples = lastSamples;
            int[] early = headlessSamples(30);
            int equalPixels = 0;
            int changedLater = 0;
            int lit = 0;
            for (int i = 0; i < oneSamples.length; i++) {
                equalPixels += oneSamples[i] == twoSamples[i] ? 1 : 0;
                changedLater += oneSamples[i] != early[i] ? 1 : 0;
                lit += oneSamples[i] != 0x808080 ? 1 : 0;
            }
            note(fmt("AC8 the drawn effect, two headless runs from seed 4242, 1 s (60 updates) after the aura went on: "
                            + "32 pixels sampled on a circle through the middle of the red band (radius %.1f px, every "
                            + "11.25 degrees, on the grey probe of BuffArt.measure): %d of 32 equal (all equal %b), %d of 32 "
                            + "lit; at 0.5 s instead %d of 32 differ (the band turns, so the samples do depend on the time)",
                    bandMiddlePx(), equalPixels, equalPixels == 32, lit, changedLater));
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(onePositions.size(), twoPositions.size()) && sampled < 32; i++) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += onePositions.get(i)[c] == twoPositions.get(i)[c] ? 1 : 0;
                }
            }
            note(fmt("AC8 headless from seed 4242 twice, 1 s (60 updates) after the aura went on: live particles %d and "
                            + "%d (the file has no particle emitter: there are no particle positions to sample, %d of %d "
                            + "sampled values equal); the drawn effect instead (its models at the feet, BuffArt.measure): "
                            + "lit pixels %d and %d, farthest %d and %d px: the same = %b", onePositions.size(),
                    twoPositions.size(), equal, sampled, one[0], two[0], one[1], two[1],
                    one[0] == two[0] && one[1] == two[1]));
        }

        private java.util.List<double[]> lastPositions = java.util.List.of();
        private int[] lastSamples = new int[32];

        private int[] headlessAt1s(long seed) {
            return headless(seed, 60);
        }

        // The samples of a headless run of that many updates (seed 4242).
        private int[] headlessSamples(int updates) {
            headless(4242, updates);
            return lastSamples;
        }

        private int[] headless(long seed, int updates) {
            BuffArt.setShown(true);
            Item gem = ItemGenerator.gem(GemType.VITALITY);
            Player who = auraPlayer(gem, null, 10);
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            effects.getBuffEffects().updateBuffEffects(who);
            use(who, gem);
            for (int update = 1; update <= updates; update++) {
                effects.getBuffEffects().updateBuffEffects(who);
            }
            lastPositions = effects.getBuffEffects().buffPositions();
            java.util.List<ParticlePlayer.Play> plays = effects.getBuffEffects().getLiveAuraPlays();
            if (plays.isEmpty()) {
                lastSamples = new int[32];
                return new int[]{0, 0};
            }
            BuffArt art = effects.getBuffEffects().vitalityArt();
            int[] m = art.measure(plays.get(0), true, plays.get(0).getX(), plays.get(0).getY());
            // 32 pixels round the band's middle, where it is drawn on the probe (centre = the feet, raised by the
            // band's height, the ring squashed as drawn).
            java.awt.image.BufferedImage probe = art.getLastProbe();
            BuffArt.Layer band = firstBand(art);
            double radius = bandMiddlePx();
            double centreY = probe.getHeight() / 2.0 - (band == null ? 0 : band.height() * SCALE);
            int[] samples = new int[32];
            for (int i = 0; i < 32; i++) {
                double a = i * 2 * Math.PI / 32;
                int px = (int) Math.round(probe.getWidth() / 2.0 + Math.cos(a) * radius);
                int py = (int) Math.round(centreY + Math.sin(a) * radius * ParticlePlayer.FLAT);
                samples[i] = probe.getRGB(px, py) & 0xFFFFFF;
            }
            lastSamples = samples;
            return m;
        }

        private static BuffArt.Layer firstBand(BuffArt art) {
            for (BuffArt.Model model : art.getModels()) {
                for (BuffArt.Layer layer : model.getLayers()) {
                    if (layer.turnsPerSecond() != 0) {
                        return layer;
                    }
                }
            }
            return null;
        }

        // The middle of the red band's ring, in pixels: the mean of its inner and outer radii.
        private double bandMiddlePx() {
            BuffArt.Layer band = firstBand(zone.getEffects().getBuffEffects().vitalityArt());
            return band == null ? 0 : (band.inner() + band.width() / 2) / 2 * SCALE;
        }
    }

    // Spec 094 AC9: Vitality on, Steelskin's guard and Fortify up and a Ground Slam playing (each slam started again
    // when the last is over, the guard used again when it ends, Fortify given again: test set-up), 300 updates.
    static class AuraEffectFrameTime extends WarcryScript {
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<String> slow = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int peak;
        private int lastMade;
        private int slams;
        private double slamRadius;

        @Override
        protected String name() {
            return "aura_effect_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                BuffArt.setShown(true);
                player.setLevel(10);
                wearVigilant(player, vitality, null, steel);
                moveAwayFromSpawn();
                paintGroundAround(zone, player);
                placeMouse(MOUSE_AWAY);
                zone.getCombat().seedSkillEffects(94);
                slamRadius = PlayerCombat.slamRadius(new ActiveSkill(ItemGenerator.gem(GemType.GROUND_SLAM))
                        .computeStats(player));
            });
            then(5, () -> {
                Player.SkillUse used = use(player, vitality);
                player.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
                guard();
                slam();
                lastMade = ParticlePlayer.getImagesMade();
                note(String.format(java.util.Locale.ROOT, "setup: Vitality used -> %s (aura on %b), Steelskin used, "
                                + "Fortify given for 8 s, a Ground Slam effect (radius %.0f px) started again each time the "
                                + "last is over (test set-up); pictures made by the particle player before %d", used,
                        player.isAuraOn(vitality), slamRadius, lastMade));
                counting = true;
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, this::report);
            then(1, () -> game.stop());
        }

        private void guard() {
            Engine.Cooldown cooldown = player.getCooldowns().getCooldown(steel);
            if (cooldown != null) {
                cooldown.reset();
            }
            use(player, steel);
        }

        private void slam() {
            zone.getEffects().addSlam(player.getFeetX() + 60, player.getFeetY(), slamRadius, 0,
                    Math.toRadians(PlayerCombat.SLAM_HALF_ANGLE_DEGREES));
            slams++;
        }

        private int live(SkillEffects effects) {
            return effects.getBuffEffects().countBuffParticles() + effects.countSlamParticles();
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!counting || counted >= SAMPLE) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            int made = ParticlePlayer.getImagesMade();
            madePerFrame.add(made - lastMade);
            lastMade = made;
            SkillEffects effects = zone.getEffects();
            peak = Math.max(peak, live(effects));
            if (game.getLastFrameMillis() > 33) {
                slow.add(String.format(java.util.Locale.ROOT, "update %d: %.1f ms, %d live", counted,
                        game.getLastFrameMillis(), live(effects)));
            }
            counted++;
            if (counted == 9) {
                FrameCapture.request("aura_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC9 shot aura_effect_frame_time 150 ms in: aura on %b, "
                                + "guarded %b, fortified %b, live aura plays %d, buff plays %d, slams playing %d, live "
                                + "particles %d", player.isAuraOn(vitality), player.isGuarded(), player.isFortified(),
                        effects.getBuffEffects().countLiveAuraPlays(), effects.getBuffEffects().countBuffPlays(), effects.countSlams(), live(effects)));
            }
            if (!player.isGuarded()) {
                guard();
            }
            if (!player.isFortified()) {
                player.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
            }
            if (effects.countSlams() == 0) {
                slam();
            }
        }

        private void report() {
            java.util.List<Double> measured = frames.subList(1, frames.size());
            double average = measured.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double worst = measured.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            int madeAfterFirst = 0;
            for (int i = 1; i < madePerFrame.size(); i++) {
                madeAfterFirst += madePerFrame.get(i);
            }
            note(frameTimeSummary("AC9 Vitality, both buffs and a Ground Slam", measured));
            note("AC9 frames over 33 ms: " + (slow.isEmpty() ? "none" : String.join("; ", slow)));
            note(String.format(java.util.Locale.ROOT, "AC9 %d updates measured (the first left out); aura on all through "
                            + "%b, slams started %d: average %.2f ms (under 16.7 = %b), slowest %.2f ms (no frame over 50 "
                            + "= %b); peak live particles %d (under 700 = %b); Vitality's warm-up at loading %.0f ms",
                    measured.size(), player.isAuraOn(vitality), slams, average, average < 16.7, worst, worst <= 50, peak,
                    peak < 700, zone.getEffects().getBuffEffects().vitalityArt().getWarmUpMillis()));
            note(String.format(java.util.Locale.ROOT, "AC9 new BufferedImages made by the particle player: %d on the first "
                            + "frame, %d on the %d frames after it: 0 per frame after the first = %b", madePerFrame.get(0),
                    madeAfterFirst, madePerFrame.size() - 1, madeAfterFirst == 0));
        }
    }
}
