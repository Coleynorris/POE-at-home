package Exile.effects;

import Exile.combat.Buff;
import Exile.world.CollisionRules;
import Exile.world.Container;
import Exile.combat.Damage;
import Exile.GameRandom;
import Exile.combat.GemType;
import Exile.combat.HolyArmament;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.PrismaticBurst;
import Exile.combat.SkillStats;
import Exile.combat.SpectralThrow;
import Exile.combat.Totem;
import Exile.world.ZoneMap;
import Engine.Camera;
import Engine.Canvas;
import Engine.ChangeList;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

// What skills leave in the world: projectiles that fly until they hit an enemy or a wall
// (Fireball), balls of magma that arc to the ground and burst there (Molten Strike), waves
// sent out one after the other (Shield Crush), and short-lived area flashes (Ground Slam, the
// magma bursts). The player's Fireball, Molten Strike, Leap Slam's, Shield Charge's, Shield Crush's and the
// warcries' effects, Steelskin's and Fortify's buffs, Vitality's aura, Melee Splash's splash and Flamewood's Avenging
// Flame are played from the game's own particle files (FireballArt, MoltenStrikeArt, LeapSlamArt, ShieldChargeArt,
// ShieldCrushArt, WarcryArt, BuffArt, MeleeSplashArt, FlamewoodArt); the others keep placeholder
// looks (a fading wedge, band or disc) until their effects are extracted.
public class SkillEffects {
    // World pixels per update, and how far a projectile flies.
    public static final double PROJECTILE_SPEED = 13;
    private static final double PROJECTILE_RANGE = 1100;
    private static final double PROJECTILE_HIT = 34;
    // Projectiles are drawn this high above the ground (chest height).
    private static final int FLIGHT_HEIGHT = 55;
    // The glow and its bright core: in PoE the Fireball's head is about half a Drowned's
    // height (https://www.poewiki.net/wiki/Fireball screenshot).
    private static final int BALL_SIZE = 60;
    private static final int CORE_SIZE = 30;
    private static final int FLASH_UPDATES = 14;
    private static final Color FIRE_OUTER = new Color(255, 120, 20, 120);
    private static final Color FIRE_INNER = new Color(255, 220, 120);

    // The Fireball's particle effects (FireballArt: the game's particle file, played by ParticlePlayer),
    // loaded once for the whole game; the impacts playing where a Fireball ended, the flights of ended
    // Fireballs whose particles and trail live out their lives, and what the last Fireball drawn used.
    private final FireballArt fireballArt = FireballArt.get();
    // Loaded with the zone, not on the first slam or hit: their pictures take a while to prepare, which made the
    // first use's frame slow (40 ms in qa_skill_frame_time).
    private final GroundSlamArt groundSlamArt = GroundSlamArt.get();
    private final HeavyStrikeArt heavyStrikeArt = HeavyStrikeArt.get();

    // Molten Strike's effects (MoltenStrikeArt): the hits playing on struck monsters, the flights of landed balls
    // whose particles and trail live out their lives, the landings; the next play's seed (seed() sets it, so a
    // seeded run plays the same particles; the plays never draw from `random`, which carries the gameplay).
    private final MoltenStrikeArt moltenArt = MoltenStrikeArt.get();
    private final List<ParticlePlayer.Play> moltenHits = new ArrayList<>();
    private final List<ParticlePlayer.Play> moltenFading = new ArrayList<>();
    private final List<ParticlePlayer.Play> moltenLandings = new ArrayList<>();
    private final List<List<ParticlePlayer.Play>> moltenPlays = List.of(moltenFading, moltenHits, moltenLandings);
    private ParticlePlayer.Play lastMoltenHit;
    private ParticlePlayer.Play lastMoltenLanding;
    // Unseeded play starts from the clock, so each zone's first strike does not play the same particles.
    private long playSeed = GameRandom.seedFor("effect plays");

    // Leap Slam's effect (LeapSlamArt): the takeoffs and landings playing, and the newest of each (kept after it
    // ends). Seeded as Molten Strike's plays (nextPlaySeed).
    private final LeapSlamArt leapArt = LeapSlamArt.get();
    private final List<ParticlePlayer.Play> leapPlays = new ArrayList<>();
    private ParticlePlayer.Play lastLeapTakeoff;
    private ParticlePlayer.Play lastLeapLanding;

    // Shield Charge's effect (ShieldChargeArt): the dashes and ends playing, and the newest of each (kept after it
    // ends). Seeded as the others (nextPlaySeed).
    private final ShieldChargeArt chargeArt = ShieldChargeArt.get();
    private final List<ParticlePlayer.Play> chargePlays = new ArrayList<>();
    private ParticlePlayer.Play lastChargeDash;
    private ParticlePlayer.Play lastChargeEnd;
    // The most live particles Shield Charge's plays hold together (spec 091 AC8: under 600). One charge (its dash and
    // its end, under 400 together) is under it and plays every particle the file gives; several charges at once share
    // it, and the particles past it are not born. A cap for drawing speed, not a number of the effect.
    public static final int CHARGE_PARTICLE_BUDGET = 599;
    private final ParticlePlayer.Budget chargeBudget = new ParticlePlayer.Budget(CHARGE_PARTICLE_BUDGET);

    // Shield Crush's effect (ShieldCrushArt, spec 095): the swipe played when the skill is used and one wave play
    // per wave, started on the update that wave hits; the plays going on, the newest of each (kept after it ends),
    // and how many of each were started. Seeded as the others (nextPlaySeed).
    private final ShieldCrushArt crushArt = ShieldCrushArt.get();
    private final List<ParticlePlayer.Play> crushPlays = new ArrayList<>();
    private ParticlePlayer.Play lastCrushSwipe;
    private ParticlePlayer.Play lastCrushWave;
    private int crushUses;
    private int crushSwipesStarted;
    private int crushWavesStarted;

    // The warcries' cast effects (WarcryArt, one per warcry): the plays going on and the newest (kept after it
    // ends). Seeded as the others (nextPlaySeed).
    private final WarcryArt enduringArt = WarcryArt.get(GemType.ENDURING_CRY);
    private final WarcryArt intimidatingArt = WarcryArt.get(GemType.INTIMIDATING_CRY);
    private final List<ParticlePlayer.Play> warcryPlays = new ArrayList<>();
    private ParticlePlayer.Play lastWarcryCast;

    // The buffs' looks on the player (BuffArt, spec 093): Steelskin's guard and Fortify. A buff play starts on the
    // update its buff is gained and follows the player's feet; on the update the buff ends its emitters stop and
    // its particles live their life out. One play per buff up: a Fortify renewed while up keeps its play, a new
    // guard (Steelskin used again after its cooldown) is a new play. Fortify's hit flash plays at the player's
    // feet on the update a hit is taken while Fortified. Seeded as the others (nextPlaySeed).
    private final BuffArt steelskinArt = BuffArt.get(BuffArt.STEELSKIN);
    private final BuffArt fortifyArt = BuffArt.get(BuffArt.FORTIFY);
    private final List<ParticlePlayer.Play> guardPlays = new ArrayList<>();
    private final List<ParticlePlayer.Play> fortifyPlays = new ArrayList<>();
    private final List<ParticlePlayer.Play> fortifyHitPlays = new ArrayList<>();
    // The buff each play shows (the guard's own Buff), and whether Fortify was up, as seen last update.
    private Buff guardSeen;
    private boolean fortifiedSeen;
    private int fortifiedHitsSeen = -1;
    private ParticlePlayer.Play guardPlay;
    private ParticlePlayer.Play fortifyPlay;
    private ParticlePlayer.Play lastGuardPlay;
    private ParticlePlayer.Play lastFortifyPlay;
    private ParticlePlayer.Play lastFortifyHit;
    private int guardPlaysStarted;
    private int fortifyPlaysStarted;
    // Arcane Surge Support's buff (spec 110), played as Steelskin's guard is: a play from the update the buff is
    // gained, following the feet, stopped on the update it ends (or the player dies). A renewal keeps the same Buff
    // (Player.startArcaneSurge), so it keeps its play.
    private final BuffArt arcaneSurgeArt = BuffArt.get(BuffArt.ARCANE_SURGE);
    private final List<ParticlePlayer.Play> arcaneSurgePlays = new ArrayList<>();
    private Buff arcaneSurgeSeen;
    private ParticlePlayer.Play arcaneSurgePlay;
    private ParticlePlayer.Play lastArcaneSurgePlay;
    private int arcaneSurgePlaysStarted;
    // Frames its rune circle (RigModel) was drawn under the creatures (test hook).
    private int arcaneSurgeModelDraws;

    // Vitality's aura on the player (BuffArt VITALITY, spec 094): its plays (one per lasting part) start on the
    // update the aura goes on and follow the player's feet while it is on; on the update it goes off (used again,
    // death, its gem taken out: whatever ends it) they stop and their particles live their life out. Keyed by the
    // aura's gem, so a level change that remakes its buff keeps the same plays. A new zone's effects start them on
    // their first update when the aura is already on (it stays on through a zone change, spec 059).
    private final BuffArt vitalityArt = BuffArt.get(BuffArt.VITALITY);
    private final java.util.Map<Item, List<ParticlePlayer.Play>> auraOn = new java.util.LinkedHashMap<>();
    private final List<ParticlePlayer.Play> auraPlays = new ArrayList<>();
    // Every list of buff plays, in the order they are drawn (made once: nothing made per frame).
    private final List<List<ParticlePlayer.Play>> allBuffPlays = List.of(guardPlays, fortifyPlays, arcaneSurgePlays,
            auraPlays, fortifyHitPlays);
    private boolean auraSeenOnce;
    private int auraPlaysStarted;
    private int auraModelDraws;

    private final List<ParticlePlayer.Play> fireballImpacts = new ArrayList<>();
    private final List<ParticlePlayer.Play> fireballFading = new ArrayList<>();
    private ParticlePlayer.Play lastFireballImpact;
    private ParticlePlayer.Play lastFireballFlight;
    private String lastFireballArt = "none drawn yet";
    private double[] lastFireballDraw;
    private int explosionsStarted;

    // speed: world pixels per update. shooter: the monster whose attack it is (its hit and hit
    // chance are rolled when it reaches the player), or null for a skill's projectile (stats).
    // flight: the Fireball's (or the arrow's) particles following it (null for a monster's shot, or without the
    // art). arrow: Burning Arrow's own state, null for any other projectile.
    private record Projectile(double[] position, double dx, double dy, SkillStats stats, double[] left,
                              CollisionRules.Side side, double speed, Monster shooter, ParticlePlayer.Play flight,
                              Arrow arrow) {
    }

    // Burning Arrow (spec 100). Its speed and range are not in the build's reading of the tables (spec 100 scope 3,
    // unverified): 18 px an update (1080 px a second, about 1.4 times the Fireball's 13), and the Fireball's 1100 px.
    // T:projectiles r64 ProjectileSpeed 3260 (the Fireball's r0: 1040) is logged by the capture scenario, not used.
    public static final double ARROW_SPEED = 18;
    public static final double ARROW_RANGE = PROJECTILE_RANGE;
    // Without its particle file (or with the effect off): a plain orange streak this long and wide (px), a fallback,
    // not the game's art.
    private static final int STREAK_LENGTH = 46;
    private static final float STREAK_WIDTH = 4f;
    private static final Color STREAK = new Color(255, 150, 40);

    // One arrow's own state: how high above the ground it flies (the bow's height at the release, px), the monsters
    // whose evasion it missed (it flies on past them: never rolled twice), and whether it struck something.
    private static final class Arrow {
        final double lift;
        final List<Monster> missed = new ArrayList<>(2);
        boolean struck;

        Arrow(double lift) {
            this.lift = lift;
        }
    }

    // Burning Arrow's effect (BurningArrowArt): the flights of ended arrows living out their particles, the impacts,
    // the muzzle flashes, and the burns on ignited monsters (one play per burning monster, in `burning`'s order;
    // stopped burns live out their particles in burnFading). Seeded as the others (nextPlaySeed).
    private final BurningArrowArt arrowArt = BurningArrowArt.get();
    private final List<ParticlePlayer.Play> arrowFading = new ArrayList<>();
    private final List<ParticlePlayer.Play> arrowImpacts = new ArrayList<>();
    private final List<ParticlePlayer.Play> muzzleFlashes = new ArrayList<>();
    private final List<Monster> burning = new ArrayList<>();
    private final List<ParticlePlayer.Play> burnPlays = new ArrayList<>();
    private final List<ParticlePlayer.Play> burnFading = new ArrayList<>();
    private ParticlePlayer.Play lastArrowFlight;
    private ParticlePlayer.Play lastArrowImpact;
    private ParticlePlayer.Play lastMuzzleFlash;
    private ParticlePlayer.Play lastBurn;
    private int burnPlaysStarted;
    private double[] lastArrowDraw;
    private String lastArrowArt = "none drawn yet";
    // An arrow reaching a monster: an attack's hit roll and its effects (ZoneScene.hitByArrow); false: it missed and
    // flies on. Null: the plain hit (hitMonster) always lands.
    private SkillHit arrowHit;
    // Any other projectile of the player reaching a monster (a spell's: it always lands): the hit with its skill's
    // numbers, so its ailment rolls (a linked Chance to Poison) are made (ZoneScene.hitMonster). Null: the plain hit.
    private SkillHit spellHit;

    // A monster's spit (the Sand Spitter's): a small ball of sand at about mouth height, with
    // its shadow on the ground under it so it reads as in the air (placeholder look).
    private static final int SAND_FLIGHT_HEIGHT = 30;
    private static final int SAND_SIZE = 20;
    private static final int SAND_CORE_SIZE = 12;
    private static final Color SAND_OUTER = new Color(140, 105, 60);
    private static final Color SAND_INNER = new Color(205, 170, 115);
    private static final Color SAND_SHADOW = new Color(0, 0, 0, 70);

    // What became of a monster's shot that reached the player: hit (with its rolled damage,
    // before the player's defences, and the life it took) or missed (evaded).
    public record MonsterShot(Monster shooter, boolean hit, Damage damage, double lifeLost) {
    }

    private record Flash(double x, double y, double radius, double angle, double halfAngle, int[] left) {
    }

    // A filled fire burst on the ground (a ball of magma landing, the strike's hit).
    private record Burst(double x, double y, double radius, int[] left) {
    }

    // Molten Strike's balls of magma. Not in the game's tables (reference F7); from the wiki
    // (https://pathofexile.fandom.com/wiki/Molten_Strike, unverified against the data): they
    // land at random over a 270 degree arc, 5 to 20 units from the struck enemy (uniform in
    // angle and distance), and explode with a radius of 9 units, so the struck enemy can be
    // hit by its own balls. Units to pixels as the melee reach (Player.PIXELS_PER_UNIT).
    public static final double BALL_MIN_DISTANCE = 5 * Player.PIXELS_PER_UNIT;
    public static final double BALL_MAX_DISTANCE = 20 * Player.PIXELS_PER_UNIT;
    public static final double BALL_RADIUS = 9 * Player.PIXELS_PER_UNIT;
    public static final double BALL_ARC_DEGREES = 270;
    // Flight time, about 0.4 s (unverified).
    public static final int BALL_FLIGHT_UPDATES = 24;
    // How high the arc goes, and the steps along the way checked for walls.
    public static final double BALL_ARC_HEIGHT = 90;
    private static final double BALL_STEP = 4;
    // The old look, drawn only when Molten Strike's particle file can't be played or is switched off
    // (MoltenStrikeArt.setShown(false)): a ball about 60 px across, a dark molten core with a bright rim, and a
    // trail; a plain fire burst for the hit and each landing.
    private static final int MAGMA_SIZE = 56;
    private static final int MAGMA_GLOW_SIZE = 76;
    private static final double[] TRAIL_STEPS = {0.05, 0.1, 0.15};
    private static final Color MAGMA_GLOW = new Color(255, 100, 10, 90);
    private static final Color[] MAGMA_COLOURS = {new Color(110, 15, 0), new Color(200, 50, 5),
            new Color(255, 150, 30), new Color(255, 230, 140)};
    private static final float[] MAGMA_STOPS = {0f, 0.45f, 0.8f, 1f};
    // The strike's old fire splash on the monster it hits (without the art).
    public static final double STRIKE_BURST_RADIUS = 60;
    private static final int BURST_UPDATES = 14;

    // One ball of magma: where it leaves and lands, the hit it deals, and (filled in when it
    // lands) the monsters it hurt and each hit, for the capture scenarios.
    public static final class MagmaBall {
        private final double fromX;
        private final double fromY;
        private final double toX;
        private final double toY;
        private final double radius;
        private final SkillStats stats;
        private int updatesLeft = BALL_FLIGHT_UPDATES;
        private final List<Monster> hurt = new ArrayList<>();
        private final List<Damage> hits = new ArrayList<>();
        // The file's ball effect riding on it (chunks.ao), and its landing once it lands; null without the art.
        private ParticlePlayer.Play flight;
        private ParticlePlayer.Play landing;

        MagmaBall(double fromX, double fromY, double toX, double toY, double radius, SkillStats stats) {
            this.fromX = fromX;
            this.fromY = fromY;
            this.toX = toX;
            this.toY = toY;
            this.radius = radius;
            this.stats = stats;
        }

        public double getLandX() {
            return toX;
        }

        public double getLandY() {
            return toY;
        }

        public double getRadius() {
            return radius;
        }

        // Its hit's numbers: the strike's, times the balls' damage factor.
        public SkillStats getStats() {
            return stats;
        }

        public boolean hasLanded() {
            return updatesLeft <= 0;
        }

        public List<Monster> getHurt() {
            return hurt;
        }

        public List<Damage> getHits() {
            return hits;
        }

        public ParticlePlayer.Play getFlight() {
            return flight;
        }

        public ParticlePlayer.Play getLanding() {
            return landing;
        }

        // Where it is drawn now (x, y on the screen's world: the ground point lifted by the arc).
        public double[] drawnAt() {
            return ballAt(this, progress());
        }

        // Share of the flight done (0 at the strike, 1 on landing).
        public double progress() {
            return 1 - (double) updatesLeft / BALL_FLIGHT_UPDATES;
        }
    }

    // Flamewood Support's Avenging Flame: a ball of fire lobbed from the totem's head high into the air,
    // landing on the point the attacker stood on at launch after GemType.FLAMEWOOD_FLIGHT_MILLIS (500 ms,
    // not in the tables), where it burns every living monster within its radius. Its look is the game's
    // (FlamewoodArt, spec 097): the surge at the totem's feet, the flight riding on the bolt along this arc (with
    // a fire head standing in for the bolt's body), the impact and one round of the aura's ground ring where it
    // lands. The arc's height and the launch height
    // over the totem's head are the build's (spec 061), not the game's.
    public static final int FLAME_FLIGHT_UPDATES = GemType.FLAMEWOOD_FLIGHT_MILLIS * 60 / 1000;
    public static final double FLAME_ARC_HEIGHT = 220;
    public static final int FLAME_LAUNCH_HEIGHT = 120;

    // One bolt: where it leaves and lands, its radius and fire damage, the totem it came from, the
    // monster that set it off, and (filled in when it lands) each monster it burned with the life lost; its
    // effect's plays (null without the art, or with it switched off).
    public static final class AvengingFlame {
        private final double fromX;
        private final double fromY;
        private final double toX;
        private final double toY;
        private final double radius;
        private final double fireDamage;
        private final Totem totem;
        private final Monster attacker;
        private int updatesLeft = FLAME_FLIGHT_UPDATES;
        private final List<Monster> burned = new ArrayList<>();
        private final List<Double> lifeLost = new ArrayList<>();
        private ParticlePlayer.Play surge;
        private ParticlePlayer.Play flight;
        private ParticlePlayer.Play impact;
        private ParticlePlayer.Play aura;

        AvengingFlame(double fromX, double fromY, double toX, double toY, double radius, double fireDamage,
                      Totem totem, Monster attacker) {
            this.fromX = fromX;
            this.fromY = fromY;
            this.toX = toX;
            this.toY = toY;
            this.radius = radius;
            this.fireDamage = fireDamage;
            this.totem = totem;
            this.attacker = attacker;
        }

        public double getLandX() {
            return toX;
        }

        public double getLandY() {
            return toY;
        }

        public double getRadius() {
            return radius;
        }

        public double getFireDamage() {
            return fireDamage;
        }

        public Totem getTotem() {
            return totem;
        }

        public Monster getAttacker() {
            return attacker;
        }

        public boolean hasLanded() {
            return updatesLeft <= 0;
        }

        public List<Monster> getBurned() {
            return burned;
        }

        public List<Double> getLifeLost() {
            return lifeLost;
        }

        public double progress() {
            return 1 - (double) updatesLeft / FLAME_FLIGHT_UPDATES;
        }

        // Where it is drawn at a share of its flight: from over the totem's head down to the ground,
        // lifted by a high arc.
        public double[] at(double t) {
            return new double[]{fromX + (toX - fromX) * t,
                    fromY - FLAME_LAUNCH_HEIGHT * (1 - t) + (toY - fromY) * t - FLAME_ARC_HEIGHT * 4 * t * (1 - t)};
        }

        // Its effect's plays: the surge at the totem's feet, the flight riding on it, the impact where it landed
        // (null when not started).
        public ParticlePlayer.Play getSurge() {
            return surge;
        }

        public ParticlePlayer.Play getFlight() {
            return flight;
        }

        public ParticlePlayer.Play getImpact() {
            return impact;
        }

        // The aura's round on the ground where it landed (null when not started).
        public ParticlePlayer.Play getAura() {
            return aura;
        }

        // The point the bolt leaves from on the ground (the totem's feet).
        public double getFromX() {
            return fromX;
        }

        public double getFromY() {
            return fromY;
        }
    }

    private final List<AvengingFlame> flames = new ArrayList<>();

    // Flamewood's effect (FlamewoodArt, spec 097). The surges, landed bolts' fading flights, impacts and aura
    // rounds (one round of the aura's ring on the ground where a bolt landed) playing; a bolt in the air carries its
    // own flight. Seeded as the others (nextPlaySeed). Nothing is drawn when the effect is switched off or its file
    // gives nothing to draw.
    private final FlamewoodArt flamewoodArt = FlamewoodArt.get();
    private final List<ParticlePlayer.Play> flameSurges = new ArrayList<>();
    private final List<ParticlePlayer.Play> flameFading = new ArrayList<>();
    private final List<ParticlePlayer.Play> flameImpacts = new ArrayList<>();
    private final List<ParticlePlayer.Play> flameAuras = new ArrayList<>();
    // The flights of the bolts that landed on the last update: the bolt is at its landing point then, so its head
    // is drawn there that frame (and no more).
    private final List<ParticlePlayer.Play> flightsJustLanded = new ArrayList<>();
    private int flameSurgesStarted;
    private int flameFlightsStarted;
    private int flameImpactsStarted;
    private int flameAurasStarted;

    // A flamewood totem launches a bolt at (toX, toY). The surge starts at the totem's feet and the flight at the
    // bolt's first point (over the totem's head), both aimed along the bolt's way; this runs after the update's
    // updateFlames (a monster's blow), so each takes its first update here and the frame shows it.
    public AvengingFlame launchFlame(Totem totem, double toX, double toY, double radius, double fireDamage,
                                     Monster attacker) {
        AvengingFlame flame = new AvengingFlame(totem.getFeetX(), totem.getFeetY(), toX, toY, radius, fireDamage,
                totem, attacker);
        flames.add(flame);
        double aim = Math.atan2(toY - flame.fromY, toX - flame.fromX);
        if (flamewoodArt.plays(FlamewoodArt.SURGE)) {
            flame.surge = flamewoodArt.start(FlamewoodArt.SURGE, flame.fromX, flame.fromY, aim, nextPlaySeed());
            flame.surge.update();
            flameSurges.add(flame.surge);
            flameSurgesStarted++;
        }
        if (flamewoodArt.plays(FlamewoodArt.FLIGHT)) {
            double[] at = flame.at(0);
            flame.flight = flamewoodArt.start(FlamewoodArt.FLIGHT, at[0], at[1], aim, nextPlaySeed());
            flame.flight.update();
            flameFlightsStarted++;
        }
        return flame;
    }

    // Moves the bolts; one landing burns each living monster whose feet are within its radius once,
    // for its fixed fire damage (a spell: it always hits; hitMonster deals it through the monster's
    // defences). The player and the totems are never hit. The bolt's flight rides on it along its arc; on the
    // update it lands the flight stops emitting there (its trails and sparks live their lives out) and the
    // impact and one round of the aura start at the landing point (their first update here, so the frame shows
    // them).
    public void updateFlames(List<Monster> monsters, BiConsumer<Monster, Damage> hitMonster) {
        updatePlays(flameSurges);
        updatePlays(flameFading);
        updatePlays(flameImpacts);
        updatePlays(flameAuras);
        flightsJustLanded.clear();
        for (int i = flames.size() - 1; i >= 0; i--) {
            AvengingFlame flame = flames.get(i);
            if (--flame.updatesLeft > 0) {
                if (flame.flight != null) {
                    double[] at = flame.at(flame.progress());
                    flame.flight.moveTo(at[0], at[1]);
                    flame.flight.update();
                }
                continue;
            }
            flames.remove(i);
            if (flame.flight != null) {
                flame.flight.moveTo(flame.toX, flame.toY);
                flame.flight.update();
                flame.flight.stop();
                flameFading.add(flame.flight);
                flightsJustLanded.add(flame.flight);
            }
            if (flamewoodArt.plays(FlamewoodArt.IMPACT)) {
                flame.impact = flamewoodArt.start(FlamewoodArt.IMPACT, flame.toX, flame.toY,
                        Math.atan2(flame.toY - flame.fromY, flame.toX - flame.fromX), nextPlaySeed());
                flame.impact.update();
                flameImpacts.add(flame.impact);
                flameImpactsStarted++;
            }
            if (flamewoodArt.plays(FlamewoodArt.AURA)) {
                // One round of its file (emitter_duration), aimed nowhere in particular (0): the fiery ring on
                // the ground where the bolt fell (FlamewoodArt says why it is read so).
                flame.aura = flamewoodArt.start(FlamewoodArt.AURA, flame.toX, flame.toY, 0, nextPlaySeed());
                flame.aura.update();
                flameAuras.add(flame.aura);
                flameAurasStarted++;
            }
            for (Monster monster : monsters) {
                if (monster.isDead()
                        || Math.hypot(monster.getFeetX() - flame.toX, monster.getFeetY() - flame.toY) > flame.radius) {
                    continue;
                }
                double before = monster.getLife();
                hitMonster.accept(monster, new Damage(0, flame.fireDamage, 0, 0));
                flame.burned.add(monster);
                flame.lifeLost.add(before - monster.getLife());
            }
        }
    }

    public int countFlames() {
        return flames.size();
    }

    // Test hooks for Flamewood's effect: the plays started of each moment, the plays going on (surges, landed
    // bolts' fading flights, impacts, aura rounds, and the flights of the bolts in the air), their live particles,
    // where each is drawn now, the art.
    public int countFlameSurgesStarted() {
        return flameSurgesStarted;
    }

    public int countFlameFlightsStarted() {
        return flameFlightsStarted;
    }

    public int countFlameImpactsStarted() {
        return flameImpactsStarted;
    }

    public int countFlameAurasStarted() {
        return flameAurasStarted;
    }

    public List<ParticlePlayer.Play> flamePlays() {
        List<ParticlePlayer.Play> all = new ArrayList<>(flameSurges);
        for (AvengingFlame flame : flames) {
            if (flame.flight != null) {
                all.add(flame.flight);
            }
        }
        all.addAll(flameFading);
        all.addAll(flameImpacts);
        all.addAll(flameAuras);
        return all;
    }

    // The same (every play now belongs to a bolt: the aura's round is started by its landing).
    public List<ParticlePlayer.Play> boltPlays() {
        return flamePlays();
    }

    public List<ParticlePlayer.Play> getFlameAuras() {
        return flameAuras;
    }

    public int countFlameParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : flamePlays()) {
            count += play.countParticles() + play.countTrailPoints();
        }
        return count;
    }

    public FlamewoodArt getFlamewoodArt() {
        return flamewoodArt;
    }

    // Whether a bolt's fire head is drawn this frame: its bolt in the air, or landed on the last update.
    public boolean isHeadDrawn(ParticlePlayer.Play flight) {
        if (flightsJustLanded.contains(flight)) {
            return true;
        }
        for (AvengingFlame flame : flames) {
            if (flame.flight == flight) {
                return true;
            }
        }
        return false;
    }

    // Shield Crush's waves. Not in the game's tables (reference F7): the spec's guesses. Three
    // waves leave the player one after the other, 0.15 s apart, each a band of the same 100
    // degree arc, reaching 90, 150 and 210 px. Each band starts this far out (0, 60, 120), so
    // waves 1 and 2 overlap from 60 to 90 px and waves 2 and 3 from 120 to 150 px: a monster
    // there is hit twice, as the gem's text says. The level's extra radius lengthens each
    // reach by units x Player.PIXELS_PER_UNIT; a bigger area scales both edges by its root.
    public static final double[] WAVE_REACH = {90, 150, 210};
    public static final double[] WAVE_INNER = {0, 60, 120};
    public static final double WAVE_ANGLE_DEGREES = 100;
    public static final int WAVE_GAP_UPDATES = 9;

    // One wave: where it starts, its band, when it hits, and (filled in when it hits) the
    // monsters it hurt and each hit, for the capture scenarios; its look is the play of the
    // game's wave effect started when it hits (ShieldCrushArt), null when none plays.
    public static final class Wave {
        private final int number;
        private final double x;
        private final double y;
        private final double angle;
        private final double inner;
        private final double reach;
        private final SkillStats stats;
        private int delay;
        private ParticlePlayer.Play play;
        private final List<Monster> hurt = new ArrayList<>();
        private final List<Damage> hits = new ArrayList<>();

        Wave(int number, double x, double y, double angle, double inner, double reach, int delay, SkillStats stats) {
            this.number = number;
            this.x = x;
            this.y = y;
            this.angle = angle;
            this.inner = inner;
            this.reach = reach;
            this.delay = delay;
            this.stats = stats;
        }

        public int getNumber() {
            return number;
        }

        public double getInner() {
            return inner;
        }

        public double getReach() {
            return reach;
        }

        // Its direction (radians, x right, y down).
        public double getAngle() {
            return angle;
        }

        public boolean hasHit() {
            return delay < 0;
        }

        public List<Monster> getHurt() {
            return hurt;
        }

        public List<Damage> getHits() {
            return hits;
        }

        // The play of its effect (started when it hits), or null.
        public ParticlePlayer.Play getPlay() {
            return play;
        }

        // True if a point lies inside this wave's band and arc.
        public boolean covers(double px, double py) {
            double dx = px - x;
            double dy = py - y;
            double distance = Math.hypot(dx, dy);
            double off = Math.abs(Math.atan2(Math.sin(Math.atan2(dy, dx) - angle), Math.cos(Math.atan2(dy, dx) - angle)));
            return distance >= inner && distance <= reach && off <= Math.toRadians(WAVE_ANGLE_DEGREES) / 2;
        }
    }

    // A hit of a skill on a monster, with the skill's numbers (its chance to cause bleeding);
    // true if it hit (the hit chance is rolled by the receiver).
    public interface SkillHit {
        boolean hit(Monster monster, Damage damage, SkillStats stats);
    }

    // A strike's mark over the monster it hit: Ancestral Call's strikes show where they land,
    // the extra (spirit) ones as a pale copy of the main one.
    private record StrikeMark(double x, double y, boolean spirit, int[] left) {
    }

    // A drop of blood falling from a bleeding monster.
    private record Drip(double x, double[] y, double groundY, int[] left) {
    }

    // A floating damage number rising over a monster (bleeding) or the player, in its colour.
    private record DamageNumber(double x, double y, String text, Color colour, int[] left) {
    }

    private static final int STRIKE_MARK_UPDATES = 16;
    // The mark sits on the monster's body, this high above its feet.
    private static final int STRIKE_MARK_HEIGHT = 45;
    private static final int STRIKE_MARK_SIZE = 70;
    private static final Color STRIKE_GLOW = new Color(255, 210, 140);
    private static final Color STRIKE_CORE = new Color(255, 250, 230);
    // Ancestral Call's spirit strikes: a pale, cold copy of the same mark.
    private static final Color SPIRIT_GLOW = new Color(150, 215, 255);
    private static final Color SPIRIT_CORE = new Color(230, 245, 255);
    private static final int DRIP_UPDATES = 30;
    private static final double DRIP_SPEED = 2.2;
    private static final int DRIP_SIZE = 7;
    private static final Color BLOOD = new Color(150, 0, 0);
    private static final Color BLOOD_LIGHT = new Color(205, 25, 25);
    private static final int NUMBER_UPDATES = 50;
    private static final double NUMBER_RISE = 45;
    private static final int NUMBER_SIZE = 22;
    // Physical damage's colour for the numbers (the off-white of PoE's physical damage).
    private static final Color PHYSICAL_TEXT = new Color(235, 230, 215);

    private final List<StrikeMark> strikeMarks = new ArrayList<>();
    private final List<Drip> drips = new ArrayList<>();
    private final List<DamageNumber> numbers = new ArrayList<>();

    // Melee Splash's effect (MeleeSplashArt, spec 096): one play per splash centre, at the struck monster's feet,
    // started on the update the splash hits (ZoneScene.splash, before this update's update(): the play takes its
    // first update there, so the first frame shows its first particles). The plays going on, the newest (kept after
    // it ends), and how many were started. Seeded as the others (nextPlaySeed). Nothing is drawn when the effect is
    // switched off or its file gives nothing to draw.
    private final MeleeSplashArt splashArt = MeleeSplashArt.get();
    private final List<ParticlePlayer.Play> splashPlays = new ArrayList<>();
    private ParticlePlayer.Play lastSplash;
    private int splashesStarted;

    public ParticlePlayer.Play addSplash(double feetX, double feetY) {
        if (!splashArt.playsSplash()) {
            return null;
        }
        lastSplash = splashArt.start(feetX, feetY, nextPlaySeed());
        splashPlays.add(lastSplash);
        splashesStarted++;
        return lastSplash;
    }

    // Test hooks: the plays going on, their live particles, the newest play, how many were started, the art.
    public int countSplashPlays() {
        return splashPlays.size();
    }

    public int countSplashParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : splashPlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<ParticlePlayer.Play> getSplashPlays() {
        return splashPlays;
    }

    public ParticlePlayer.Play getLastSplash() {
        return lastSplash;
    }

    public int getSplashesStarted() {
        return splashesStarted;
    }

    public MeleeSplashArt getSplashArt() {
        return splashArt;
    }

    // Double Strike's hits (DoubleStrikeArt, spec 105): one play per strike that lands, at the struck monster's feet,
    // along the blow, started on the update the strike hits (ZoneScene.release, before this update's update(): the play
    // takes its first update there, so the first frame shows its first particles). The plays going on, the newest (kept
    // after it ends), and how many were started. Seeded as the others (nextPlaySeed).
    private final DoubleStrikeArt doubleArt = DoubleStrikeArt.get();
    private final List<ParticlePlayer.Play> doublePlays = new ArrayList<>();
    private ParticlePlayer.Play lastDouble;
    private int doublesStarted;

    // `strike`: 0 the first strike of the use, 1 the second; `bleeding`: the struck monster bled as it landed.
    public ParticlePlayer.Play addDoubleStrikeHit(double feetX, double feetY, double angle, int strike,
                                                  boolean bleeding) {
        int part = DoubleStrikeArt.partOf(strike, bleeding);
        if (!doubleArt.plays(part)) {
            return null;
        }
        lastDouble = doubleArt.start(part, feetX, feetY, angle, nextPlaySeed());
        doublePlays.add(lastDouble);
        doublesStarted++;
        return lastDouble;
    }

    // Test hooks: the plays going on, their live particles, the newest play, how many were started, the art.
    public List<ParticlePlayer.Play> getDoublePlays() {
        return doublePlays;
    }

    public int countDoubleParticles() {
        return countParticles(doublePlays);
    }

    public ParticlePlayer.Play getLastDouble() {
        return lastDouble;
    }

    public int getDoublesStarted() {
        return doublesStarted;
    }

    public DoubleStrikeArt getDoubleArt() {
        return doubleArt;
    }

    // Viper Strike (ViperStrikeArt, spec 105): the hit, one play per landing strike at the struck monster's feet,
    // started as Double Strike's; the poison orb, one per monster the strike poisoned, playing at its feet while its
    // poison ticks (updateViperOrbs), then the orb's end where it was. The hits and ends going on, the orbs, the newest
    // of each, and how many were started.
    private final ViperStrikeArt viperArt = ViperStrikeArt.get();
    private final List<ParticlePlayer.Play> viperPlays = new ArrayList<>();
    private final List<ViperOrb> viperOrbs = new ArrayList<>();
    // An orb whose poison ended lives out its particles here.
    private final List<ParticlePlayer.Play> viperOrbsFading = new ArrayList<>();
    private ParticlePlayer.Play lastViperHit;
    private ParticlePlayer.Play lastViperOrb;
    private ParticlePlayer.Play lastViperOrbEnd;
    private int viperHitsStarted;
    private int viperOrbsStarted;
    private int viperOrbEndsStarted;

    // A poisoned monster's orb play.
    private record ViperOrb(Monster monster, ParticlePlayer.Play play) {
    }

    public ParticlePlayer.Play addViperHit(double feetX, double feetY, double angle) {
        if (!viperArt.plays(0)) {
            return null;
        }
        lastViperHit = viperArt.start(0, feetX, feetY, angle, nextPlaySeed());
        viperPlays.add(lastViperHit);
        viperHitsStarted++;
        return lastViperHit;
    }

    // The orb on a monster the strike poisoned; none when it has one already (its poison only lasts longer).
    public ParticlePlayer.Play addViperOrb(Monster monster, double angle) {
        if (!viperArt.plays(1)) {
            return null;
        }
        for (ViperOrb orb : viperOrbs) {
            if (orb.monster() == monster) {
                return orb.play();
            }
        }
        lastViperOrb = viperArt.start(1, monster.getFeetX(), monster.getFeetY(), angle, nextPlaySeed());
        viperOrbs.add(new ViperOrb(monster, lastViperOrb));
        viperOrbsStarted++;
        return lastViperOrb;
    }

    // Each orb follows its monster; once its poison is over (or it died), the orb's emitters stop, its particles live
    // out their life, and the orb's end plays there. Called by ZoneScene once a update after the monsters' poison has
    // ticked (not in update(), which runs before it), so the orb ends on the update the poison ends.
    public void updateViperOrbs() {
        for (int i = viperOrbs.size() - 1; i >= 0; i--) {
            ViperOrb orb = viperOrbs.get(i);
            Monster monster = orb.monster();
            orb.play().moveTo(monster.getFeetX(), monster.getFeetY());
            if (monster.isPoisoned() && !monster.isDead()) {
                orb.play().update();
                continue;
            }
            orb.play().stop();
            orb.play().update();
            viperOrbs.remove(i);
            viperOrbsFading.add(orb.play());
            if (viperArt.plays(2)) {
                lastViperOrbEnd = viperArt.start(2, monster.getFeetX(), monster.getFeetY(), 0, nextPlaySeed());
                lastViperOrbEnd.update();
                viperPlays.add(lastViperOrbEnd);
                viperOrbEndsStarted++;
            }
        }
    }

    // Test hooks: the hit and end plays going on, the orbs going on and fading, their live particles, the newest of
    // each, how many were started, the art.
    public List<ParticlePlayer.Play> getViperPlays() {
        return viperPlays;
    }

    public List<ParticlePlayer.Play> getViperOrbPlays() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (ViperOrb orb : viperOrbs) {
            plays.add(orb.play());
        }
        plays.addAll(viperOrbsFading);
        return plays;
    }

    public int countViperParticles() {
        int count = countParticles(viperPlays) + countParticles(viperOrbsFading);
        for (ViperOrb orb : viperOrbs) {
            count += orb.play().countParticles();
        }
        return count;
    }

    public int countViperOrbs() {
        return viperOrbs.size();
    }

    public ParticlePlayer.Play getLastViperHit() {
        return lastViperHit;
    }

    public ParticlePlayer.Play getLastViperOrb() {
        return lastViperOrb;
    }

    public ParticlePlayer.Play getLastViperOrbEnd() {
        return lastViperOrbEnd;
    }

    public int getViperHitsStarted() {
        return viperHitsStarted;
    }

    public int getViperOrbsStarted() {
        return viperOrbsStarted;
    }

    public int getViperOrbEndsStarted() {
        return viperOrbEndsStarted;
    }

    public ViperStrikeArt getViperArt() {
        return viperArt;
    }

    // Holy Strike (HolyStrikeArt, spec 106): the strike's trails along the swing, drawn from the update its hit lands
    // (started as Double Strike's); at a new armament's summon the refresh file's burst at its feet (SUMMON) and
    // holy_mace.ao's `fadein` burst on it (ARMAMENT), and when its fade begins holy_mace.ao's `fadeout` burst on it;
    // the armament's plays follow it until it is gone (updateArmamentPlays). The moments reached (counted whether or
    // not a part has anything to play), the plays started, the newest of each.
    private final HolyStrikeArt holyArt = HolyStrikeArt.get();
    private final List<ParticlePlayer.Play> holyPlays = new ArrayList<>();
    private final List<ArmamentPlay> armamentPlays = new ArrayList<>();
    // An armament's play whose armament is gone lives out its particles here.
    private final List<ParticlePlayer.Play> armamentPlaysFading = new ArrayList<>();
    private ParticlePlayer.Play lastHolyStrike;
    private ParticlePlayer.Play lastSummon;
    private ParticlePlayer.Play lastArmamentPlay;
    private ParticlePlayer.Play lastFadeOutPlay;
    private int holyHitMoments;
    private int summonMoments;
    private int fadeOutMoments;
    private int holyStrikesStarted;
    private int summonsStarted;
    private int armamentPlaysStarted;
    private int fadeOutPlaysStarted;

    // An armament's play: its `fadein` burst (which notes when the armament's fade began), or its `fadeout` one.
    private static final class ArmamentPlay {
        private final HolyArmament armament;
        private final ParticlePlayer.Play play;
        private final boolean fadeOut;
        private boolean fadeSeen;

        ArmamentPlay(HolyArmament armament, ParticlePlayer.Play play, boolean fadeOut) {
            this.armament = armament;
            this.play = play;
            this.fadeOut = fadeOut;
        }

        HolyArmament armament() {
            return armament;
        }

        ParticlePlayer.Play play() {
            return play;
        }

        boolean fadeOut() {
            return fadeOut;
        }
    }

    // The strike's hit: its trails swept along the swing that just ended, from the player's feet (`fromX`, `fromY`)
    // to the struck monster's (`feetX`, `feetY`) over `swingSeconds` (HolyStrikeArt.start).
    public ParticlePlayer.Play addHolyStrikeHit(double fromX, double fromY, double feetX, double feetY, double angle,
                                                double swingSeconds) {
        holyHitMoments++;
        if (!holyArt.plays(HolyStrikeArt.STRIKE)) {
            return null;
        }
        lastHolyStrike = holyArt.startStrike(fromX, fromY, feetX, feetY, angle, swingSeconds, nextPlaySeed());
        holyPlays.add(lastHolyStrike);
        holyStrikesStarted++;
        return lastHolyStrike;
    }

    // A new armament: the refresh file's burst at its feet, and holy_mace.ao's fade-in burst on it.
    public void addArmamentSummon(HolyArmament armament) {
        summonMoments++;
        if (holyArt.plays(HolyStrikeArt.SUMMON)) {
            lastSummon = holyArt.start(HolyStrikeArt.SUMMON, armament.getFeetX(), armament.getFeetY(), 0,
                    nextPlaySeed());
            holyPlays.add(lastSummon);
            summonsStarted++;
        }
        if (holyArt.plays(HolyStrikeArt.ARMAMENT)) {
            lastArmamentPlay = holyArt.start(HolyStrikeArt.ARMAMENT, armament.getFeetX(), armament.getFeetY(), 0,
                    nextPlaySeed());
            armamentPlays.add(new ArmamentPlay(armament, lastArmamentPlay, false));
            armamentPlaysStarted++;
        }
    }

    // Each armament's plays follow it; on the update its fade begins (its end age set) holy_mace.ao's fade-out burst
    // starts on it; once it is gone its plays stop and their particles live out their life. Called by ZoneScene once
    // an update after the armaments have moved (not in update(), which runs before).
    public void updateArmamentPlays() {
        for (int i = armamentPlays.size() - 1; i >= 0; i--) {
            ArmamentPlay each = armamentPlays.get(i);
            HolyArmament armament = each.armament();
            if (!each.fadeOut() && !armament.isActive() && !each.fadeSeen) {
                // Its fade began (on this update: this runs every update after the armaments have moved).
                each.fadeSeen = true;
                fadeOutMoments++;
                if (holyArt.plays(HolyStrikeArt.ARMAMENT)) {
                    lastFadeOutPlay = holyArt.start(HolyStrikeArt.ARMAMENT, armament.getFeetX(), armament.getFeetY(),
                            0, nextPlaySeed());
                    lastFadeOutPlay.update();
                    armamentPlays.add(new ArmamentPlay(armament, lastFadeOutPlay, true));
                    fadeOutPlaysStarted++;
                }
            }
            each.play().moveTo(armament.getFeetX(), armament.getFeetY());
            if (armament.isGone()) {
                // No longer following it; its emitters run out as the file gives them (SkillEffects.update).
                armamentPlays.remove(i);
                armamentPlaysFading.add(each.play());
                continue;
            }
            each.play().update();
        }
    }


    // The area is left: the armaments go with it (ZoneScene.unload), so do their plays.
    public void clearArmamentPlays() {
        armamentPlays.clear();
        armamentPlaysFading.clear();
    }

    // Test hooks: holy_mace.ao's fade-out moments reached and plays started, the newest.
    public int getFadeOutMoments() {
        return fadeOutMoments;
    }

    public int getFadeOutPlaysStarted() {
        return fadeOutPlaysStarted;
    }

    public ParticlePlayer.Play getLastFadeOutPlay() {
        return lastFadeOutPlay;
    }

    // Test hooks: the strike and summon plays going on, the armaments' plays (standing and fading), their live
    // particles, the newest of each, the moments reached and the plays started, the art.
    public List<ParticlePlayer.Play> getHolyPlays() {
        return holyPlays;
    }

    public List<ParticlePlayer.Play> getArmamentPlays() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (ArmamentPlay each : armamentPlays) {
            plays.add(each.play());
        }
        plays.addAll(armamentPlaysFading);
        return plays;
    }

    public int countHolyParticles() {
        int count = countParticles(holyPlays) + countParticles(armamentPlaysFading);
        for (ArmamentPlay each : armamentPlays) {
            count += each.play().countParticles();
        }
        return count;
    }

    public ParticlePlayer.Play getLastHolyStrike() {
        return lastHolyStrike;
    }

    public ParticlePlayer.Play getLastSummon() {
        return lastSummon;
    }

    public ParticlePlayer.Play getLastArmamentPlay() {
        return lastArmamentPlay;
    }

    public int getHolyHitMoments() {
        return holyHitMoments;
    }

    public int getSummonMoments() {
        return summonMoments;
    }

    public int getHolyStrikesStarted() {
        return holyStrikesStarted;
    }

    public int getSummonsStarted() {
        return summonsStarted;
    }

    public int getArmamentPlaysStarted() {
        return armamentPlaysStarted;
    }

    public HolyStrikeArt getHolyArt() {
        return holyArt;
    }

    // Prismatic Burst (PrismaticBurstArt, spec 107): the chosen element's burst at the hit monster's feet, started on
    // the update ZoneScene.triggerPrismaticBurst places it and updated by ZoneScene after the bursts of that update are
    // placed (updateBurstPlays), so the first frame shows its first particles. The plays going on, the newest, how many
    // bursts asked for one and how many plays were started.
    private final PrismaticBurstArt burstArt = PrismaticBurstArt.get();
    private final List<ParticlePlayer.Play> burstPlays = new ArrayList<>();
    private ParticlePlayer.Play lastBurstPlay;
    private int burstMoments;
    private int burstPlaysStarted;

    public ParticlePlayer.Play addPrismaticBurst(PrismaticBurst.Element element, double feetX, double feetY) {
        burstMoments++;
        if (!burstArt.plays(element)) {
            return null;
        }
        lastBurstPlay = burstArt.start(element, feetX, feetY, nextPlaySeed());
        burstPlays.add(lastBurstPlay);
        burstPlaysStarted++;
        return lastBurstPlay;
    }

    public void updateBurstPlays() {
        updatePlays(burstPlays);
    }

    // The area is left: its bursts' effects go with it.
    public void clearBurstPlays() {
        burstPlays.clear();
    }

    // Test hooks: the plays going on, their live particles, the newest, the bursts and plays counted, the art.
    public List<ParticlePlayer.Play> getBurstPlays() {
        return burstPlays;
    }

    public int countBurstParticles() {
        return countParticles(burstPlays);
    }

    public ParticlePlayer.Play getLastBurstPlay() {
        return lastBurstPlay;
    }

    public int getBurstMoments() {
        return burstMoments;
    }

    public int getBurstPlaysStarted() {
        return burstPlaysStarted;
    }

    public PrismaticBurstArt getBurstArt() {
        return burstArt;
    }

    // Spectral Throw (SpectralThrowArt, spec 112): one flight play per thrown weapon, started on the update the weapon
    // leaves the hand (ZoneScene.throwWeapons) and moved to its ground point every update, out and back
    // (updateThrowPlays), its particles born at the weapon's height; on the update the weapon vanishes at the player it
    // stops emitting and its particles live out their life (throwFading). An impact play at a monster's feet on each
    // hit that lands (ZoneScene.throwHit). Each weapon's play is its own: the plays share nothing. The plays started
    // and the newest of each, for the scenarios.
    private record ThrowPlay(SpectralThrow thrown, ParticlePlayer.Play play) {
    }

    private final SpectralThrowArt throwArt = SpectralThrowArt.get();
    private final List<ThrowPlay> throwFlights = new ArrayList<>();
    private final List<ParticlePlayer.Play> throwFading = new ArrayList<>();
    private final List<ParticlePlayer.Play> throwImpacts = new ArrayList<>();
    private ParticlePlayer.Play lastThrowFlight;
    private ParticlePlayer.Play lastThrowImpact;
    private int throwFlightsStarted;
    private int throwImpactsStarted;

    public ParticlePlayer.Play addThrowFlight(SpectralThrow thrown) {
        if (!throwArt.plays(SpectralThrowArt.FLIGHT)) {
            return null;
        }
        lastThrowFlight = throwArt.start(SpectralThrowArt.FLIGHT, thrown.getX(), thrown.getY(), thrown.getHeading(),
                nextPlaySeed());
        lastThrowFlight.setLift(thrown.getLift());
        throwFlights.add(new ThrowPlay(thrown, lastThrowFlight));
        throwFlightsStarted++;
        return lastThrowFlight;
    }

    // At the feet of the monster hit, along the way the weapon flies.
    public ParticlePlayer.Play addThrowImpact(double feetX, double feetY, double angle) {
        if (!throwArt.plays(SpectralThrowArt.IMPACT)) {
            return null;
        }
        lastThrowImpact = throwArt.start(SpectralThrowArt.IMPACT, feetX, feetY, angle, nextPlaySeed());
        throwImpacts.add(lastThrowImpact);
        throwImpactsStarted++;
        return lastThrowImpact;
    }

    // After the weapons have flown this update: each flight follows its weapon's ground point; a weapon gone (back at
    // the player, or no longer among `inFlight`: taken away without returning, as on the player's death) stops its
    // play's emitters on this update, and its particles live out their life.
    public void updateThrowPlays(List<SpectralThrow> inFlight) {
        for (int i = throwFlights.size() - 1; i >= 0; i--) {
            ThrowPlay each = throwFlights.get(i);
            each.play().moveTo(each.thrown().getX(), each.thrown().getY());
            if (each.thrown().isOver() || !inFlight.contains(each.thrown())) {
                each.play().stop();
                throwFlights.remove(i);
                throwFading.add(each.play());
                continue;
            }
            each.play().update();
        }
        updatePlays(throwFading);
        updatePlays(throwImpacts);
    }

    // Every weapon in the air vanished at once (the player died): their flights stop emitting now and their particles
    // live out their life where they are.
    public void endThrowFlights() {
        for (ThrowPlay each : throwFlights) {
            each.play().stop();
            throwFading.add(each.play());
        }
        throwFlights.clear();
    }

    // The area is left: the throws' effects go with it.
    public void clearThrowPlays() {
        throwFlights.clear();
        throwFading.clear();
        throwImpacts.clear();
    }

    // Test hooks: the flights of the weapons in the air (in the order thrown), the plays living out their particles,
    // the impacts, the live particles of all, the newest of each, the plays started, the art.
    public List<ParticlePlayer.Play> getThrowFlights() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (ThrowPlay each : throwFlights) {
            plays.add(each.play());
        }
        return plays;
    }

    public List<ParticlePlayer.Play> getThrowFading() {
        return throwFading;
    }

    public List<ParticlePlayer.Play> getThrowImpacts() {
        return throwImpacts;
    }

    public int countThrowParticles() {
        int count = countParticles(throwFading) + countParticles(throwImpacts);
        for (ThrowPlay each : throwFlights) {
            count += each.play().countParticles();
        }
        return count;
    }

    public ParticlePlayer.Play getLastThrowFlight() {
        return lastThrowFlight;
    }

    public ParticlePlayer.Play getLastThrowImpact() {
        return lastThrowImpact;
    }

    public int getThrowFlightsStarted() {
        return throwFlightsStarted;
    }

    public int getThrowImpactsStarted() {
        return throwImpactsStarted;
    }

    public SpectralThrowArt getThrowArt() {
        return throwArt;
    }

    // Hallowing Flame (HallowingFlameArt, spec 108): one play per flamed monster, started on the update the flame is
    // inflicted (ZoneScene.afterStrikeHit), following its feet while the flame lasts (updateHallowingFlames); once the
    // flame is gone (its time over, used up by a hit, the monster dead or no longer in the zone) the play stops emitting
    // and its particles live out their life. A hit renewing the flame starts no second play. The moments reached
    // (counted whether or not the effect is shown), the plays started, the renewals, the newest play.
    private final HallowingFlameArt hallowArt = HallowingFlameArt.get();
    private final List<HallowPlay> hallowPlays = new ArrayList<>();
    private final List<ParticlePlayer.Play> hallowPlaysFading = new ArrayList<>();
    private ParticlePlayer.Play lastHallowPlay;
    private int hallowMoments;
    private int hallowPlaysStarted;
    private int hallowRenewals;

    // A flamed monster's play.
    private record HallowPlay(Monster monster, ParticlePlayer.Play play) {
    }

    public ParticlePlayer.Play addHallowingFlame(Monster monster) {
        hallowMoments++;
        for (HallowPlay each : hallowPlays) {
            if (each.monster() == monster) {
                hallowRenewals++;
                return each.play();
            }
        }
        if (!hallowArt.plays()) {
            return null;
        }
        lastHallowPlay = hallowArt.start(monster.getFeetX(), monster.getFeetY(), nextPlaySeed());
        hallowPlays.add(new HallowPlay(monster, lastHallowPlay));
        hallowPlaysStarted++;
        return lastHallowPlay;
    }

    // Each play follows its monster's feet; on the update its flame is gone it stops emitting. Called by ZoneScene once
    // an update after the flames' time has run down (updateBleeding), with the zone's monsters.
    public void updateHallowingFlames(List<Monster> inZone) {
        for (int i = hallowPlays.size() - 1; i >= 0; i--) {
            HallowPlay each = hallowPlays.get(i);
            Monster monster = each.monster();
            each.play().moveTo(monster.getFeetX(), monster.getFeetY());
            if (monster.hasHallowingFlame() && inZone.contains(monster)) {
                each.play().update();
                continue;
            }
            each.play().stop();
            each.play().update();
            hallowPlays.remove(i);
            hallowPlaysFading.add(each.play());
        }
    }

    // The area is left: its monsters' flames go with it.
    public void clearHallowingFlames() {
        hallowPlays.clear();
        hallowPlaysFading.clear();
    }

    // Test hooks: the plays (following and fading), their live particles, the newest, the counts, the art.
    public List<ParticlePlayer.Play> getHallowPlays() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (HallowPlay each : hallowPlays) {
            plays.add(each.play());
        }
        plays.addAll(hallowPlaysFading);
        return plays;
    }

    public int countHallowParticles() {
        int count = countParticles(hallowPlaysFading);
        for (HallowPlay each : hallowPlays) {
            count += each.play().countParticles();
        }
        return count;
    }

    // The plays still following a flamed monster.
    public int countHallowsFollowed() {
        return hallowPlays.size();
    }

    public ParticlePlayer.Play getLastHallowPlay() {
        return lastHallowPlay;
    }

    public int getHallowMoments() {
        return hallowMoments;
    }

    public int getHallowPlaysStarted() {
        return hallowPlaysStarted;
    }

    public int getHallowRenewals() {
        return hallowRenewals;
    }

    public HallowingFlameArt getHallowArt() {
        return hallowArt;
    }

    // The bleeding and poisoned looks (AilmentArt, spec 109): one look per ailment per monster, started on the update the
    // ailment starts (startAilments: ZoneScene's hits come before updateAilments in its update), following its feet
    // while the ailment lasts (updateAilments). A bleed plays its standing or its walking posture as the monster stands
    // or moves (Monster.isMovingNow); a switch, or a stronger bleed replacing it, stops the old plays and starts new
    // ones. A second poison stack starts nothing (counted). The ignite's look (spec 111) plays as the poison's, one per
    // ignited monster: a stronger ignite replacing the burning one renews its time and starts no second play (counted).
    // Once the ailment is gone (its time over, the monster dead or no longer in the zone) the plays stop emitting and
    // their particles live out their life in ailmentFading.
    private static final int BLEED_LOOK = 0;
    private static final int POISON_LOOK = 1;
    private static final int IGNITE_LOOK = 2;
    private final AilmentArt ailmentArt = AilmentArt.get();
    private final List<AilmentLook> ailmentLooks = new ArrayList<>();
    private final List<ParticlePlayer.Play> ailmentFading = new ArrayList<>();
    private AilmentLook lastBleedLook;
    private AilmentLook lastPoisonLook;
    private AilmentLook lastIgniteLook;
    private int bleedLooksStarted;
    private int poisonLooksStarted;
    private int igniteLooksStarted;
    private int bleedSwitches;
    private int bleedsReplaced;
    private int poisonStacksJoined;
    private int ignitesReplaced;

    // One ailment's look on a monster: which ailment (BLEED_LOOK, POISON_LOOK, IGNITE_LOOK), its posture (AilmentArt.
    // BLEED_STANDING, BLEED_WALKING, POISON, IGNITE), the steady play and the one-shot round playing (either null when
    // the posture has none), and the monster's bleeds taken, poison stacks added or ignites taken when last seen.
    public static final class AilmentLook {
        private final Monster monster;
        private final int ailment;
        private int posture;
        private ParticlePlayer.Play steady;
        private ParticlePlayer.Play round;
        private int seen;

        private AilmentLook(Monster monster, int ailment) {
            this.monster = monster;
            this.ailment = ailment;
        }

        public Monster getMonster() {
            return monster;
        }

        public boolean isPoison() {
            return ailment == POISON_LOOK;
        }

        public boolean isIgnite() {
            return ailment == IGNITE_LOOK;
        }

        public int getPosture() {
            return posture;
        }

        public ParticlePlayer.Play getSteady() {
            return steady;
        }

        public ParticlePlayer.Play getRound() {
            return round;
        }
    }

    // Starts the looks a monster's ailments lack (each given its first update). Called by updateAilments for every
    // monster of the zone; a scenario hitting between the zone's updates calls it after its hit.
    public void startAilments(Monster monster) {
        if (monster.isBleeding() && findLook(monster, BLEED_LOOK) == null) {
            int posture = monster.isMovingNow() ? AilmentArt.BLEED_WALKING : AilmentArt.BLEED_STANDING;
            if (ailmentArt.plays(posture)) {
                AilmentLook look = new AilmentLook(monster, BLEED_LOOK);
                look.seen = monster.getBleedsTaken();
                startPosture(look, posture);
                updateLook(look);
                ailmentLooks.add(look);
                lastBleedLook = look;
                bleedLooksStarted++;
            }
        }
        if (monster.isPoisoned() && findLook(monster, POISON_LOOK) == null && ailmentArt.plays(AilmentArt.POISON)) {
            AilmentLook look = new AilmentLook(monster, POISON_LOOK);
            look.seen = monster.getPoisonStacksAdded();
            startPosture(look, AilmentArt.POISON);
            updateLook(look);
            ailmentLooks.add(look);
            lastPoisonLook = look;
            poisonLooksStarted++;
        }
        if (monster.isIgnited() && findLook(monster, IGNITE_LOOK) == null && ailmentArt.plays(AilmentArt.IGNITE)) {
            AilmentLook look = new AilmentLook(monster, IGNITE_LOOK);
            look.seen = monster.getIgnitesTaken();
            startPosture(look, AilmentArt.IGNITE);
            updateLook(look);
            ailmentLooks.add(look);
            lastIgniteLook = look;
            igniteLooksStarted++;
        }
    }

    // Each look follows its monster's feet; a bleed's posture follows its moving; on the update the ailment is gone the
    // look stops emitting. Called by ZoneScene once an update after the ailments have ticked (updateBleeding), with the
    // zone's monsters.
    public void updateAilments(List<Monster> inZone) {
        updatePlays(ailmentFading);
        for (int i = ailmentLooks.size() - 1; i >= 0; i--) {
            AilmentLook look = ailmentLooks.get(i);
            Monster monster = look.monster;
            boolean ails = look.ailment == POISON_LOOK ? monster.isPoisoned()
                    : look.ailment == IGNITE_LOOK ? monster.isIgnited() : monster.isBleeding();
            boolean lasts = ails && inZone.contains(monster) && ailmentArt.plays(look.posture);
            if (!lasts) {
                stopLook(look);
                ailmentLooks.remove(i);
                continue;
            }
            if (look.ailment == POISON_LOOK) {
                poisonStacksJoined += monster.getPoisonStacksAdded() - look.seen;
                look.seen = monster.getPoisonStacksAdded();
            } else if (look.ailment == IGNITE_LOOK) {
                // A stronger ignite took the burning one's place: the same play goes on.
                ignitesReplaced += monster.getIgnitesTaken() - look.seen;
                look.seen = monster.getIgnitesTaken();
            } else {
                int posture = monster.isMovingNow() ? AilmentArt.BLEED_WALKING : AilmentArt.BLEED_STANDING;
                if (monster.getBleedsTaken() != look.seen) {
                    bleedsReplaced++;
                    look.seen = monster.getBleedsTaken();
                    stopLook(look);
                    startPosture(look, posture);
                } else if (posture != look.posture && ailmentArt.plays(posture)) {
                    bleedSwitches++;
                    stopLook(look);
                    startPosture(look, posture);
                }
            }
            // A one-shot part is played again once its round is over.
            if (look.round != null && look.round.getAge() >= ailmentArt.getRoundUpdates(look.posture)) {
                look.round.stop();
                ailmentFading.add(look.round);
                look.round = ailmentArt.startRound(look.posture, monster.getFeetX(), monster.getFeetY(), nextPlaySeed());
            }
            updateLook(look);
        }
        for (int i = 0; i < inZone.size(); i++) {
            startAilments(inZone.get(i));
        }
    }

    private AilmentLook findLook(Monster monster, int ailment) {
        for (AilmentLook look : ailmentLooks) {
            if (look.monster == monster && look.ailment == ailment) {
                return look;
            }
        }
        return null;
    }

    private void startPosture(AilmentLook look, int posture) {
        Monster monster = look.monster;
        look.posture = posture;
        look.steady = ailmentArt.startSteady(posture, monster.getFeetX(), monster.getFeetY(), nextPlaySeed());
        look.round = ailmentArt.startRound(posture, monster.getFeetX(), monster.getFeetY(), nextPlaySeed());
    }

    private static void updateLook(AilmentLook look) {
        updateAt(look.steady, look.monster);
        updateAt(look.round, look.monster);
    }

    private static void updateAt(ParticlePlayer.Play play, Monster monster) {
        if (play != null) {
            play.moveTo(monster.getFeetX(), monster.getFeetY());
            play.update();
        }
    }

    // The look's plays stop emitting (on this update) and live out their particles.
    private void stopLook(AilmentLook look) {
        if (look.steady != null) {
            look.steady.stop();
            look.steady.update();
            ailmentFading.add(look.steady);
        }
        if (look.round != null) {
            look.round.stop();
            look.round.update();
            ailmentFading.add(look.round);
        }
        look.steady = null;
        look.round = null;
    }

    // The area is left: its monsters' ailments go with it.
    public void clearAilments() {
        ailmentLooks.clear();
        ailmentFading.clear();
    }

    // All the looks in one batch of the canvas (the same pictures in the same order): the screen's rows are shared out
    // to the cores once for the layer, not twice per play (spec 111 AC9: ten ignited monsters at once).
    private void drawAilments(Canvas canvas, boolean onGround) {
        canvas.beginBlended();
        try {
            for (AilmentLook look : ailmentLooks) {
                if (look.steady != null) {
                    look.steady.draw(canvas, onGround);
                }
                if (look.round != null) {
                    look.round.draw(canvas, onGround);
                }
            }
        } finally {
            canvas.endBlended();
        }
    }

    // Test hooks: the looks following a monster, every play (following and fading), their live particles, the newest
    // looks, the counts, the art.
    public List<AilmentLook> getAilmentLooks() {
        return ailmentLooks;
    }

    public List<ParticlePlayer.Play> getAilmentPlays() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (AilmentLook look : ailmentLooks) {
            if (look.steady != null) {
                plays.add(look.steady);
            }
            if (look.round != null) {
                plays.add(look.round);
            }
        }
        plays.addAll(ailmentFading);
        return plays;
    }

    public int countAilmentParticles() {
        return countParticles(getAilmentPlays());
    }

    public AilmentLook getLastBleedLook() {
        return lastBleedLook;
    }

    public AilmentLook getLastPoisonLook() {
        return lastPoisonLook;
    }

    public AilmentLook getLastIgniteLook() {
        return lastIgniteLook;
    }

    public int getIgniteLooksStarted() {
        return igniteLooksStarted;
    }

    public int getIgnitesReplaced() {
        return ignitesReplaced;
    }

    // The live particles of the ignite's looks only (following and fading), for its own counts.
    public int countIgniteParticles() {
        int count = 0;
        for (AilmentLook look : ailmentLooks) {
            if (look.ailment == IGNITE_LOOK) {
                count += look.steady == null ? 0 : look.steady.countParticles();
                count += look.round == null ? 0 : look.round.countParticles();
            }
        }
        for (ParticlePlayer.Play play : ailmentFading) {
            ParticlePlayer.Phase part = play.getPhase();
            boolean ignite = part == ailmentArt.getSteady(AilmentArt.IGNITE) || part == ailmentArt.getRounds(AilmentArt.IGNITE);
            count += ignite ? play.countParticles() : 0;
        }
        return count;
    }

    public int getBleedLooksStarted() {
        return bleedLooksStarted;
    }

    public int getPoisonLooksStarted() {
        return poisonLooksStarted;
    }

    public int getBleedSwitches() {
        return bleedSwitches;
    }

    public int getBleedsReplaced() {
        return bleedsReplaced;
    }

    public int getPoisonStacksJoined() {
        return poisonStacksJoined;
    }

    public AilmentArt getAilmentArt() {
        return ailmentArt;
    }

    private static int countParticles(List<ParticlePlayer.Play> plays) {
        int count = 0;
        for (ParticlePlayer.Play play : plays) {
            count += play.countParticles();
        }
        return count;
    }

    // The strikes' lists of plays that are drawn alike (made once: drawing makes no new list).
    private final List<List<ParticlePlayer.Play>> strikePlays = List.of(doublePlays, viperPlays, viperOrbsFading,
            holyPlays, armamentPlaysFading, burstPlays, hallowPlaysFading, ailmentFading, throwFading, throwImpacts);

    // Both strikes' plays drawn in one layer (flat ones under the creatures, the others over them).
    private void drawStrikePlays(Canvas canvas, boolean onGround) {
        for (List<ParticlePlayer.Play> plays : strikePlays) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, onGround);
            }
        }
        for (ViperOrb orb : viperOrbs) {
            orb.play().draw(canvas, onGround);
        }
        for (ArmamentPlay each : armamentPlays) {
            each.play().draw(canvas, onGround);
        }
        for (HallowPlay each : hallowPlays) {
            each.play().draw(canvas, onGround);
        }
        for (ThrowPlay each : throwFlights) {
            each.play().draw(canvas, onGround);
        }
        // The bleeding, poisoned and ignited looks (specs 109, 111).
        drawAilments(canvas, onGround);
    }

    // A warcry's old ring on the ground at the end of its cast: a faint disc of the skill's colour with a
    // bright rim at the warcry's radius, fading out over about 400 ms. Drawn only when the game's cast effect
    // (WarcryArt) is switched off or its file gives the cast nothing to draw (addWarcryCast).
    private record WarcryRing(double x, double y, double radius, Color colour, int[] left) {
    }

    public static final int WARCRY_RING_UPDATES = 24;
    private final List<WarcryRing> warcryRings = new ArrayList<>();

    public void addWarcryRing(double feetX, double feetY, double radius, Color colour) {
        warcryRings.add(new WarcryRing(feetX, feetY, radius, colour, new int[]{WARCRY_RING_UPDATES}));
    }

    public int countWarcryRings() {
        return warcryRings.size();
    }

    // A strike's mark over a monster's body (spirit: Ancestral Call's extra strikes).
    public void addStrikeMark(double feetX, double feetY, boolean spirit) {
        strikeMarks.add(new StrikeMark(feetX, feetY - STRIKE_MARK_HEIGHT, spirit, new int[]{STRIKE_MARK_UPDATES}));
    }

    // A drop of blood falling from a point of a monster's body to its feet.
    public void addDrip(double x, double y, double groundY) {
        drips.add(new Drip(x, new double[]{y}, groundY, new int[]{DRIP_UPDATES}));
    }

    // A damage number rising from over a monster's head.
    public void addNumber(double x, double y, String text) {
        addNumber(x, y, text, PHYSICAL_TEXT);
    }

    // The same in a colour of its own (the player's life lost and a guard's absorbed part).
    public void addNumber(double x, double y, String text, Color colour) {
        numbers.add(new DamageNumber(x, y, text, colour, new int[]{NUMBER_UPDATES}));
    }

    public int countStrikeMarks() {
        return strikeMarks.size();
    }

    public int countSpiritMarks() {
        int count = 0;
        for (StrikeMark mark : strikeMarks) {
            count += mark.spirit() ? 1 : 0;
        }
        return count;
    }

    public int countDrips() {
        return drips.size();
    }

    public int countNumbers() {
        return numbers.size();
    }

    // The marks, drips and numbers age one update.
    public void updateMarks() {
        for (int i = slams.size() - 1; i >= 0; i--) {
            slams.get(i).age();
            if (slams.get(i).isOver()) {
                slams.remove(i);
            }
        }
        for (int i = impacts.size() - 1; i >= 0; i--) {
            impacts.get(i).age();
            if (impacts.get(i).isOver()) {
                impacts.remove(i);
            }
        }
        for (int i = warcryRings.size() - 1; i >= 0; i--) {
            if (--warcryRings.get(i).left()[0] <= 0) {
                warcryRings.remove(i);
            }
        }
        for (int i = strikeMarks.size() - 1; i >= 0; i--) {
            if (--strikeMarks.get(i).left()[0] <= 0) {
                strikeMarks.remove(i);
            }
        }
        for (int i = drips.size() - 1; i >= 0; i--) {
            Drip drip = drips.get(i);
            drip.y()[0] = Math.min(drip.groundY(), drip.y()[0] + DRIP_SPEED);
            if (--drip.left()[0] <= 0) {
                drips.remove(i);
            }
        }
        for (int i = numbers.size() - 1; i >= 0; i--) {
            if (--numbers.get(i).left()[0] <= 0) {
                numbers.remove(i);
            }
        }
    }

    // Drawn over the creatures (world coordinates): the strike marks, the drops of blood.
    private void drawMarks(Canvas canvas) {
        for (StrikeMark mark : strikeMarks) {
            double share = (double) mark.left()[0] / STRIKE_MARK_UPDATES;
            int alpha = (int) ((mark.spirit() ? 170 : 230) * share);
            Color glow = mark.spirit() ? SPIRIT_GLOW : STRIKE_GLOW;
            Color core = mark.spirit() ? SPIRIT_CORE : STRIKE_CORE;
            int size = (int) (STRIKE_MARK_SIZE * (1.15 - 0.3 * share));
            int x = (int) mark.x();
            int y = (int) mark.y();
            canvas.drawCircle(x - size / 2, y - size / 2, size, withAlpha(glow, alpha / 3));
            // A downward blow: one long slash, a shorter one across it.
            canvas.drawLine(x - size / 2, y - size / 3, x + size / 2, y + size / 3, 9f, withAlpha(glow, alpha));
            canvas.drawLine(x - size / 2, y - size / 3, x + size / 2, y + size / 3, 3f, withAlpha(core, alpha));
            canvas.drawLine(x - size / 3, y + size / 4, x + size / 3, y - size / 4, 6f, withAlpha(glow, alpha * 2 / 3));
        }
        for (Drip drip : drips) {
            int alpha = Math.min(255, 255 * drip.left()[0] / (DRIP_UPDATES / 2));
            int x = (int) drip.x();
            int y = (int) drip.y()[0];
            canvas.drawLine(x, y - DRIP_SIZE, x, y, 3f, withAlpha(BLOOD_LIGHT, alpha));
            canvas.drawCircle(x - DRIP_SIZE / 2, y - DRIP_SIZE / 2, DRIP_SIZE, withAlpha(BLOOD, alpha));
        }
    }

    // The floating numbers (world coordinates), over everything else of the world.
    // Each number keeps its own size under the camera's zoom, hung from where it was hit.
    public void drawNumbers(Canvas canvas, Camera camera) {
        if (numbers.isEmpty()) {
            return;
        }
        canvas.setFontSize(NUMBER_SIZE);
        for (DamageNumber number : numbers) {
            double share = 1 - (double) number.left()[0] / NUMBER_UPDATES;
            int alpha = Math.min(255, 255 * number.left()[0] / (NUMBER_UPDATES / 3));
            int x = (int) number.x() - canvas.getTextWidth(number.text()) / 2;
            int y = (int) (number.y() - NUMBER_RISE * share);
            camera.pinAt(canvas, number.x(), number.y());
            canvas.drawString(x + 2, y + 2, number.text(), new Color(0, 0, 0, alpha));
            canvas.drawString(x, y, number.text(), withAlpha(number.colour(), alpha));
            camera.unpin(canvas);
        }
    }

    private static Color withAlpha(Color colour, int alpha) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    // Fired and ended projectiles join or leave at the end of the zone's update (applyChanges),
    // so a hit that fires another one (a split, a summon) can't break the loop in update.
    private final ChangeList<Projectile> projectiles = new ChangeList<>();
    private final List<Flash> flashes = new ArrayList<>();
    private final List<MagmaBall> balls = new ArrayList<>();
    private final List<Burst> bursts = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final Random random = GameRandom.create("skill effects");
    // Projectiles ended by rock, a cliff or the map's edge since the zone began.
    private int stoppedByTerrain;
    // Where the last projectile to end was at that moment, or null.
    private double[] lastEnd;
    private MonsterShot lastMonsterShot;
    private List<Totem> totems = List.of();
    private MonsterShot lastTotemShot;
    private int totemShots;

    // Asked during an update (from a hit: a split, a chain): the projectile joins at
    // applyChanges and flies from the next update on.
    public void addProjectile(double x, double y, double angle, SkillStats stats) {
        projectiles.add(make(x, y, angle, stats, CollisionRules.Side.PLAYER));
    }

    // Joins at once: only for code that runs while no loop over the projectiles is going
    // on (the player's skill, released before update moves them), so it flies this update.
    public void addProjectileNow(double x, double y, double angle, SkillStats stats) {
        addProjectileNow(x, y, angle, stats, CollisionRules.Side.PLAYER);
    }

    // The same for a projectile of either side (a monster's shot hits only the player).
    public void addProjectileNow(double x, double y, double angle, SkillStats stats, CollisionRules.Side side) {
        projectiles.addNow(make(x, y, angle, stats, side));
    }

    // A monster's attack fired as a projectile (side MONSTER: it hits only the player, and is
    // stopped by terrain like any other). speed in world pixels per update, range in pixels.
    // Its hit is the shooter's (Monster.rollHit), rolled against the player's evasion when it
    // gets there.
    public void addProjectileNow(double x, double y, double angle, Monster shooter, double speed, double range) {
        projectiles.addNow(new Projectile(new double[]{x, y}, Math.cos(angle), Math.sin(angle), null,
                new double[]{range}, CollisionRules.Side.MONSTER, speed, shooter, null, null));
    }

    // Burning Arrow's arrow, released at once (the player's skill, before update moves the projectiles): it flies
    // from (x, y) on the ground toward `angle` at ARROW_SPEED, drawn `lift` px up (the bow's height), with its
    // flight's particles riding on it.
    public void addArrowNow(double x, double y, double angle, SkillStats stats, double lift) {
        ParticlePlayer.Play flight = arrowArt.plays(BurningArrowArt.FLIGHT)
                ? arrowArt.start(BurningArrowArt.FLIGHT, x, y - lift, angle, nextPlaySeed()) : null;
        if (flight != null) {
            lastArrowFlight = flight;
        }
        projectiles.addNow(new Projectile(new double[]{x, y}, Math.cos(angle), Math.sin(angle), stats,
                new double[]{ARROW_RANGE}, CollisionRules.Side.PLAYER, ARROW_SPEED, null, flight, new Arrow(lift)));
    }

    // The muzzle flash at the bow (x, y on the ground, `lift` px up), on the update the arrow leaves.
    public void addMuzzleFlash(double x, double y, double lift, double angle) {
        if (!arrowArt.plays(BurningArrowArt.FLASH)) {
            return;
        }
        lastMuzzleFlash = arrowArt.start(BurningArrowArt.FLASH, x, y - lift, angle, nextPlaySeed());
        // Played once at once, so the flash is drawn on the update of the release.
        lastMuzzleFlash.update();
        muzzleFlashes.add(lastMuzzleFlash);
    }

    public void setSpellHit(SkillHit spellHit) {
        this.spellHit = spellHit;
    }

    public void setArrowHit(SkillHit arrowHit) {
        this.arrowHit = arrowHit;
    }

    // The burn on each ignited monster (ZoneScene, every update after the monsters moved): one starts on the update a
    // monster is ignited and follows it (at its body: HeavyStrikeArt.BODY_SHARE of its height) while it burns, started
    // again each round of its emitter; on the update the ignite ends (or the monster dies) it stops and its particles
    // live out their life.
    public void updateBurns(List<Monster> monsters) {
        updatePlays(burnFading);
        for (int i = burning.size() - 1; i >= 0; i--) {
            Monster monster = burning.get(i);
            ParticlePlayer.Play play = burnPlays.get(i);
            if (!monster.isIgnited() || !arrowArt.plays(BurningArrowArt.BURN)) {
                play.stop();
                burnFading.add(play);
                burning.remove(i);
                burnPlays.remove(i);
                continue;
            }
            if (play.getAge() >= arrowArt.getBurnCycleUpdates()) {
                play.stop();
                burnFading.add(play);
                play = startBurn(monster);
                burnPlays.set(i, play);
            }
            play.moveTo(monster.getFeetX(), burnY(monster));
            play.update();
        }
        if (!arrowArt.plays(BurningArrowArt.BURN)) {
            return;
        }
        for (int i = 0; i < monsters.size(); i++) {
            Monster monster = monsters.get(i);
            if (monster.isIgnited() && !burning.contains(monster)) {
                ParticlePlayer.Play play = startBurn(monster);
                play.update();
                burning.add(monster);
                burnPlays.add(play);
            }
        }
    }

    private ParticlePlayer.Play startBurn(Monster monster) {
        lastBurn = arrowArt.start(BurningArrowArt.BURN, monster.getFeetX(), burnY(monster), 0, nextPlaySeed());
        burnPlaysStarted++;
        return lastBurn;
    }

    private static double burnY(Monster monster) {
        return monster.getFeetY() - HeavyStrikeArt.BODY_SHARE * monster.getHeadHeight();
    }

    // A skill's projectile (the Fireball): its flight's particles start where it leaves.
    private Projectile make(double x, double y, double angle, SkillStats stats, CollisionRules.Side side) {
        ParticlePlayer.Play flight = fireballArt.hasFlight() ? fireballArt.startFlight(x, y, angle) : null;
        if (flight != null) {
            lastFireballFlight = flight;
        }
        return new Projectile(new double[]{x, y}, Math.cos(angle), Math.sin(angle), stats,
                new double[]{PROJECTILE_RANGE}, side, PROJECTILE_SPEED, null, flight, null);
    }

    // Does the projectile changes asked during the update (end of ZoneScene.update).
    public void applyChanges() {
        projectiles.apply();
    }

    public void addFlash(double x, double y, double radius, double angle, double halfAngle) {
        flashes.add(new Flash(x, y, radius, angle, halfAngle, new int[]{FLASH_UPDATES}));
    }

    // Ground Slam's effect from the game's textures (GroundSlamArt, spec 082): the shock wave, dust and
    // rubble from the feet towards `angle`, out to the slam's radius. Without its pictures, the old flash.
    private final List<GroundSlamArt.Slam> slams = new ArrayList<>();
    private GroundSlamArt.Slam lastSlam;
    private final List<HeavyStrikeArt.Impact> impacts = new ArrayList<>();
    private HeavyStrikeArt.Impact lastImpact;

    public void addSlam(double x, double y, double radius, double angle, double halfAngle) {
        GroundSlamArt art = groundSlamArt;
        if (!art.isLoaded()) {
            addFlash(x, y, radius, angle, halfAngle);
            return;
        }
        lastSlam = art.start(x, y, angle, radius);
        slams.add(lastSlam);
    }

    // Heavy Strike's hit on a monster (HeavyStrikeArt): at (x, y) on its body, the blow going `blowAngle`.
    public void addStrikeImpact(double x, double y, double blowAngle) {
        HeavyStrikeArt art = heavyStrikeArt;
        if (!art.isLoaded()) {
            return;
        }
        lastImpact = art.start(x, y, blowAngle);
        impacts.add(lastImpact);
    }

    // Test hooks: whether a slam or a strike's hit is playing, the newest of each (or null), and how many
    // pictures the two effects hold.
    public boolean isSlamPlaying() {
        return !slams.isEmpty();
    }

    public GroundSlamArt.Slam getLastSlam() {
        return lastSlam;
    }

    // The slams playing and their live particles, all together.
    public int countSlams() {
        return slams.size();
    }

    public int countSlamParticles() {
        int live = 0;
        for (GroundSlamArt.Slam slam : slams) {
            live += slam.countLive();
        }
        return live;
    }

    public boolean isStrikeImpactPlaying() {
        return !impacts.isEmpty();
    }

    public HeavyStrikeArt.Impact getLastImpact() {
        return lastImpact;
    }

    public int countSkillPictures() {
        return groundSlamArt.countPictures() + heavyStrikeArt.countPictures();
    }

    // Leap Slam's takeoff at the player's feet (x, y), the jump going `angle`: the file's takeoff part (LeapSlamArt;
    // for rig.ao the whole effect), or nothing without it. The jump starts in ZoneScene's update, after this
    // update's update(): the takeoff plays its first update here, so the first frame shows its first particles.
    // The play started, for addLeapSlam to end (null when nothing plays).
    public ParticlePlayer.Play addLeapTakeoff(double x, double y, double angle) {
        if (!leapArt.playsTakeoff()) {
            return null;
        }
        lastLeapTakeoff = leapArt.start(LeapSlamArt.TAKEOFF, x, y, angle, nextPlaySeed());
        lastLeapTakeoff.update();
        leapPlays.add(lastLeapTakeoff);
        return lastLeapTakeoff;
    }

    // Leap Slam's landing at (x, y), the jump going `angle`: the file's landing part (LeapSlamArt; for rig.ao the
    // whole effect again), or the old flash of the slam's radius when the file gives the landing nothing or the
    // effect is off. Its first update is played here too. The jump's `takeoff` play (null: none) ends here: its
    // effect is the landing's too, and its dust left at the old feet read as a stain after the slam.
    public void addLeapSlam(double x, double y, double radius, double angle, ParticlePlayer.Play takeoff) {
        if (takeoff != null) {
            leapPlays.remove(takeoff);
        }
        if (!leapArt.playsLanding()) {
            addFlash(x, y, radius, 0, Math.PI);
            return;
        }
        lastLeapLanding = leapArt.start(LeapSlamArt.LANDING, x, y, angle, nextPlaySeed());
        lastLeapLanding.update();
        leapPlays.add(lastLeapLanding);
    }

    // Test hooks: the newest Leap Slam takeoff and landing played (kept after they end), the plays going on and
    // their live particles, where each is drawn now (in birth order, oldest play first), the art.
    public ParticlePlayer.Play getLastLeapTakeoff() {
        return lastLeapTakeoff;
    }

    public ParticlePlayer.Play getLastLeapLanding() {
        return lastLeapLanding;
    }

    public boolean isLeapPlaying(ParticlePlayer.Play play) {
        return leapPlays.contains(play);
    }

    public int countLeapPlays() {
        return leapPlays.size();
    }

    public int countLeapParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : leapPlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<double[]> leapPositions() {
        List<double[]> at = new ArrayList<>();
        for (ParticlePlayer.Play play : leapPlays) {
            at.addAll(play.positions());
        }
        return at;
    }

    // Shield Charge's dash part at the player's feet (x, y), the charge going `angle`, or nothing without it. The
    // charge starts in ZoneScene's update, after this update's update(): the play takes its first update here, so the
    // first frame shows its first particles. The play, for the charge to move (Play.moveTo, each of its updates) and
    // to end (addChargeEnd); null when nothing plays.
    public ParticlePlayer.Play addChargeDash(double x, double y, double angle) {
        if (!chargeArt.playsDash()) {
            return null;
        }
        lastChargeDash = chargeArt.start(ShieldChargeArt.DASH, x, y, angle, nextPlaySeed());
        lastChargeDash.setBudget(chargeBudget);
        lastChargeDash.update();
        chargePlays.add(lastChargeDash);
        return lastChargeDash;
    }

    // The charge is over at (x, y): its `dash` play (null: none) stops emitting, what it kicked up lives out its
    // lifetime. With the slam (`slam`), the file's end part plays there, or the old flash of the slam's radius when
    // the effect is off or the file gives the end nothing; its first update is played here too.
    public void addChargeEnd(double x, double y, double radius, double angle, boolean slam,
                             ParticlePlayer.Play dash) {
        if (dash != null) {
            dash.stop();
        }
        if (!slam) {
            return;
        }
        if (!chargeArt.playsEnd()) {
            addFlash(x, y, radius, 0, Math.PI);
            return;
        }
        lastChargeEnd = chargeArt.start(ShieldChargeArt.END, x, y, angle, nextPlaySeed());
        lastChargeEnd.setBudget(chargeBudget);
        lastChargeEnd.update();
        chargePlays.add(lastChargeEnd);
    }

    // Test hooks: the newest Shield Charge dash and end played (kept after they end), the plays going on and their
    // live particles, where each is drawn now (in birth order, oldest play first), the art.
    public ParticlePlayer.Play getLastChargeDash() {
        return lastChargeDash;
    }

    public ParticlePlayer.Play getLastChargeEnd() {
        return lastChargeEnd;
    }

    public int countChargePlays() {
        return chargePlays.size();
    }

    public int countChargeParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : chargePlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<double[]> chargePositions() {
        List<double[]> at = new ArrayList<>();
        for (ParticlePlayer.Play play : chargePlays) {
            at.addAll(play.positions());
        }
        return at;
    }

    public ParticlePlayer.Budget getChargeBudget() {
        return chargeBudget;
    }

    public ShieldChargeArt getChargeArt() {
        return chargeArt;
    }

    // A warcry let out at the player's feet (x, y): the file's cast effect (WarcryArt) plays there, or, when it is
    // switched off or its file gives the cast nothing to draw, the old ring of `radius` in `ringColour`. The cast
    // ends in ZoneScene.updateAttack, before this update's update(): the play takes its first update there, so the
    // first frame shows its first particles. The play, or null for the ring.
    public ParticlePlayer.Play addWarcryCast(GemType type, double x, double y, double radius, Color ringColour) {
        WarcryArt art = warcryArt(type);
        if (!art.playsCast()) {
            addWarcryRing(x, y, radius, ringColour);
            return null;
        }
        lastWarcryCast = art.start(x, y, nextPlaySeed());
        warcryPlays.add(lastWarcryCast);
        return lastWarcryCast;
    }

    public WarcryArt warcryArt(GemType type) {
        return type == GemType.INTIMIDATING_CRY ? intimidatingArt : enduringArt;
    }

    // Test hooks: the newest warcry cast played (kept after it ends), the plays going on, their live particles,
    // where each is drawn now (oldest play first).
    public ParticlePlayer.Play getLastWarcryCast() {
        return lastWarcryCast;
    }

    public int countWarcryPlays() {
        return warcryPlays.size();
    }

    public int countWarcryParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : warcryPlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<double[]> warcryPositions() {
        List<double[]> at = new ArrayList<>();
        for (ParticlePlayer.Play play : warcryPlays) {
            at.addAll(play.positions());
        }
        return at;
    }

    // Once an update, after the player and the monsters (ZoneScene.update): a buff gained this update starts its
    // play, one that ended stops it, a hit taken while Fortified starts the hit flash; then every buff play takes
    // its update (a new one its first, so the next frame shows its first particles). The look only: it reads the
    // player and changes nothing of it.
    public void updateBuffEffects(Player player) {
        double x = player.getFeetX();
        double y = player.getFeetY();
        // Steelskin: a guard is its own Buff, so a new guard is a new play.
        Buff guard = player.getGuardBuff();
        if (guard != null && !player.getBuffs().contains(guard)) {
            guard = null;
        }
        if (guard != guardSeen) {
            if (guardPlay != null) {
                guardPlay.stop();
                guardPlay = null;
            }
            if (guard != null && steelskinArt.plays()) {
                guardPlay = steelskinArt.startBuff(x, y, nextPlaySeed(), guard.getUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
                guardPlays.add(guardPlay);
                lastGuardPlay = guardPlay;
                guardPlaysStarted++;
            }
            guardSeen = guard;
        }
        // Fortify: a renewal replaces the buff while it is up (spec 054), so only being up or not counts.
        boolean fortified = player.isFortified();
        if (fortified != fortifiedSeen) {
            if (fortifyPlay != null) {
                fortifyPlay.stop();
                fortifyPlay = null;
            }
            if (fortified && fortifyArt.plays()) {
                fortifyPlay = fortifyArt.startBuff(x, y, nextPlaySeed(),
                        player.getFortifyBuff().getUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
                fortifyPlays.add(fortifyPlay);
                lastFortifyPlay = fortifyPlay;
                fortifyPlaysStarted++;
            }
            fortifiedSeen = fortified;
        }
        // Arcane Surge: a renewal keeps its Buff, so only a buff gained anew (or gone) changes the play.
        Buff surge = player.getArcaneSurgeBuff();
        if (surge != arcaneSurgeSeen) {
            if (arcaneSurgePlay != null) {
                arcaneSurgePlay.stop();
                arcaneSurgePlay = null;
            }
            if (surge != null && arcaneSurgeArt.plays()) {
                arcaneSurgePlay = arcaneSurgeArt.startBuff(x, y, nextPlaySeed(),
                        surge.getUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
                arcaneSurgePlays.add(arcaneSurgePlay);
                lastArcaneSurgePlay = arcaneSurgePlay;
                arcaneSurgePlaysStarted++;
            }
            arcaneSurgeSeen = surge;
        }
        // The hits taken while Fortified since last update (counted from the first look, not from the game's start).
        int hits = player.getFortifiedHits();
        if (fortifiedHitsSeen >= 0 && fortifyArt.playsHit()) {
            for (int i = fortifiedHitsSeen; i < hits; i++) {
                lastFortifyHit = fortifyArt.startHit(x, y, nextPlaySeed());
                fortifyHitPlays.add(lastFortifyHit);
            }
        }
        fortifiedHitsSeen = hits;
        if (guardPlay != null) {
            guardPlay.moveTo(x, y);
        }
        if (fortifyPlay != null) {
            fortifyPlay.moveTo(x, y);
        }
        if (arcaneSurgePlay != null) {
            arcaneSurgePlay.moveTo(x, y);
        }
        for (ParticlePlayer.Play play : fortifyHitPlays) {
            play.moveTo(x, y);
        }
        updateAuraEffects(player, x, y);
        updateBuffPlays(guardPlays);
        updateBuffPlays(fortifyPlays);
        updateBuffPlays(arcaneSurgePlays);
        updateBuffPlays(auraPlays);
        updatePlays(fortifyHitPlays);
    }

    // Vitality: an aura gone off stops its plays, one gone on starts them; then they move to the feet.
    private void updateAuraEffects(Player player, double x, double y) {
        for (Item gem : new ArrayList<>(auraOn.keySet())) {
            if (!player.isAuraOn(gem)) {
                for (ParticlePlayer.Play play : auraOn.remove(gem)) {
                    play.stop();
                }
                System.out.println("Aura effect: " + gem.getBase().getGem().getDisplayName()
                        + " stopped (the aura went off), live plays " + countLiveAuraPlays());
            }
        }
        for (Item gem : player.getAurasOn()) {
            if (auraOn.containsKey(gem) || gem.getBase().getGem() != GemType.VITALITY || !vitalityArt.plays()) {
                continue;
            }
            List<ParticlePlayer.Play> plays = vitalityArt.startAura(x, y, nextPlaySeed());
            auraOn.put(gem, plays);
            auraPlays.addAll(plays);
            auraPlaysStarted++;
            System.out.println("Aura effect: " + gem.getBase().getGem().getDisplayName() + " started ("
                    + (auraSeenOnce ? "the aura went on" : "the aura was already on at this zone's first update")
                    + "), live plays " + countLiveAuraPlays());
        }
        auraSeenOnce = true;
        for (List<ParticlePlayer.Play> plays : auraOn.values()) {
            for (ParticlePlayer.Play play : plays) {
                play.moveTo(x, y);
            }
        }
    }

    public BuffArt vitalityArt() {
        return vitalityArt;
    }

    // Test hooks: the auras whose effect plays now (one per aura on), the plays started, the frames drawGround drew
    // the aura's models in.
    public int countLiveAuraPlays() {
        return auraOn.size();
    }

    public int countAuraPlaysStarted() {
        return auraPlaysStarted;
    }

    public int getAuraModelDraws() {
        return auraModelDraws;
    }

    public int countAuraParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : auraPlays) {
            count += play.countParticles();
        }
        return count;
    }

    // The plays of the aura on (empty while off), and all aura plays still going (also those finishing).
    public List<ParticlePlayer.Play> getLiveAuraPlays() {
        List<ParticlePlayer.Play> live = new ArrayList<>();
        for (List<ParticlePlayer.Play> plays : auraOn.values()) {
            live.addAll(plays);
        }
        return live;
    }

    public List<ParticlePlayer.Play> getAuraPlays() {
        return auraPlays;
    }

    // A buff play stays while its buff is up (not stopped), even with nothing alive (an emitter played once at the
    // start, or none drawable); once stopped, until its last particle is gone.
    private static void updateBuffPlays(List<ParticlePlayer.Play> plays) {
        for (int i = plays.size() - 1; i >= 0; i--) {
            ParticlePlayer.Play play = plays.get(i);
            play.update();
            if (play.isStopped() && play.isOver()) {
                plays.remove(i);
            }
        }
    }

    public BuffArt steelskinArt() {
        return steelskinArt;
    }

    public BuffArt fortifyArt() {
        return fortifyArt;
    }

    // Test hooks: the newest play of each (kept after it ends); the buff plays whose buff is up now; all the plays
    // going on (also those finishing); the plays started; live particles; where each is drawn now.
    public ParticlePlayer.Play getLastGuardPlay() {
        return lastGuardPlay;
    }

    public ParticlePlayer.Play getLastFortifyPlay() {
        return lastFortifyPlay;
    }

    public ParticlePlayer.Play getLastFortifyHit() {
        return lastFortifyHit;
    }

    public int countLiveBuffPlays(String skill) {
        int count = 0;
        for (ParticlePlayer.Play play : skill.equals(BuffArt.STEELSKIN) ? guardPlays : fortifyPlays) {
            count += play.isStopped() ? 0 : 1;
        }
        return count;
    }

    public int countBuffPlays() {
        int count = 0;
        for (List<ParticlePlayer.Play> plays : allBuffPlays) {
            count += plays.size();
        }
        return count;
    }

    public int countBuffPlaysStarted(String skill) {
        return skill.equals(BuffArt.STEELSKIN) ? guardPlaysStarted : fortifyPlaysStarted;
    }

    public BuffArt arcaneSurgeArt() {
        return arcaneSurgeArt;
    }

    // Test hooks for Arcane Surge (spec 110): its newest play (kept after it ends), the plays started, its plays
    // still going (also one finishing), the plays whose buff is up now, its live particles.
    public ParticlePlayer.Play getLastArcaneSurgePlay() {
        return lastArcaneSurgePlay;
    }

    public int countArcaneSurgePlaysStarted() {
        return arcaneSurgePlaysStarted;
    }

    // Frames drawGround drew the rune circle in (the real draw path), and whether it is drawn now (the buff up).
    public int countArcaneSurgeModelDraws() {
        return arcaneSurgeModelDraws;
    }

    public boolean drawsArcaneSurgeModel() {
        return arcaneSurgePlay != null && !arcaneSurgeArt.getRigModels().isEmpty();
    }

    public List<ParticlePlayer.Play> getArcaneSurgePlays() {
        return arcaneSurgePlays;
    }

    public int countLiveArcaneSurgePlays() {
        int count = 0;
        for (ParticlePlayer.Play play : arcaneSurgePlays) {
            count += play.isStopped() ? 0 : 1;
        }
        return count;
    }

    public int countArcaneSurgeParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : arcaneSurgePlays) {
            count += play.countParticles();
        }
        return count;
    }

    // Test hook: how many frames drawGround has drawn Fortify's model in (the real draw path, not a test probe).
    private int fortifyModelDraws;

    public int getFortifyModelDraws() {
        return fortifyModelDraws;
    }

    public int countBuffParticles() {
        int count = 0;
        for (List<ParticlePlayer.Play> plays : allBuffPlays) {
            for (ParticlePlayer.Play play : plays) {
                count += play.countParticles();
            }
        }
        return count;
    }

    public List<double[]> buffPositions() {
        List<double[]> at = new ArrayList<>();
        for (List<ParticlePlayer.Play> plays : allBuffPlays) {
            for (ParticlePlayer.Play play : plays) {
                at.addAll(play.positions());
            }
        }
        return at;
    }

    private void drawBuffPlays(Canvas canvas, boolean onGround) {
        for (List<ParticlePlayer.Play> plays : allBuffPlays) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, onGround);
            }
        }
    }

    public int countFlashes() {
        return flashes.size();
    }

    public LeapSlamArt getLeapArt() {
        return leapArt;
    }

    // A filled fire burst on the ground, fading over 14 updates.
    public void addBurst(double x, double y, double radius) {
        bursts.add(new Burst(x, y, radius, new int[]{BURST_UPDATES}));
    }

    // Molten Strike's hit on a monster: the file's hit effect at its feet, facing along the swing (`angle`), or
    // the old fire burst without the art. The strike lands in ZoneScene.updateAttack, before updateBalls: the hit
    // plays its first update there in the same update, so the first frame shows its first particles.
    public void addMoltenHit(double feetX, double feetY, double angle) {
        if (!moltenArt.playsHit()) {
            addBurst(feetX, feetY, STRIKE_BURST_RADIUS);
            return;
        }
        lastMoltenHit = moltenArt.startHit(feetX, feetY, angle, nextPlaySeed());
        moltenHits.add(lastMoltenHit);
    }

    // Seeds 7919 apart (as DecoyTotemArt's): java.util.Random's first draws of neighbouring seeds are nearly equal,
    // which made the balls of a strike roll alike.
    private long nextPlaySeed() {
        return 7919L * playSeed++;
    }

    // Molten Strike: throws `count` balls from the struck monster's feet. Each lands at its
    // own random point of a 270 degree arc (one random facing for the throw), at a random
    // distance between the inner and outer landing radius. As in the game, a bigger area
    // widens the outer landing radius and each burst by the square root of the area
    // multiplier; the inner radius stays. A ball whose way crosses rock or the map's edge
    // (CollisionRules, TERRAIN layer) lands at the last open point before it. Each ball hits
    // with the strike's numbers times `damageFactor`.
    public List<MagmaBall> throwBalls(double x, double y, int count, SkillStats stats, double damageFactor, ZoneMap map) {
        List<MagmaBall> thrown = new ArrayList<>();
        double facing = random.nextDouble() * Math.PI * 2;
        double halfArc = Math.toRadians(BALL_ARC_DEGREES) / 2;
        double scale = Math.sqrt(stats.areaMultiplier);
        double radius = BALL_RADIUS * scale;
        double outer = BALL_MAX_DISTANCE * scale;
        SkillStats ballStats = stats.withDamageTimes(damageFactor);
        for (int i = 0; i < count; i++) {
            double angle = facing + (random.nextDouble() * 2 - 1) * halfArc;
            double distance = BALL_MIN_DISTANCE + random.nextDouble() * (outer - BALL_MIN_DISTANCE);
            double[] land = lastOpenPoint(map, x, y, Math.cos(angle), Math.sin(angle), distance);
            MagmaBall ball = new MagmaBall(x, y, land[0], land[1], radius, ballStats);
            if (moltenArt.playsFlight()) {
                // The ball's effect rides on it from the struck monster's feet, toward where it lands.
                ball.flight = moltenArt.startFlight(x, y, Math.atan2(land[1] - y, land[0] - x), nextPlaySeed());
            }
            thrown.add(ball);
        }
        balls.addAll(thrown);
        return thrown;
    }

    // Shield Crush: three waves from (x, y) toward `angle`. The first hits at once (in this
    // update, through updateWaves), the others WAVE_GAP_UPDATES apart. The swipe's effect starts
    // here, at (x, y) facing `angle`; the use is released in ZoneScene.updateAttack, before this
    // update's update(), which plays its first update.
    public List<Wave> sendWaves(double x, double y, double angle, SkillStats stats) {
        crushUses++;
        if (crushArt.playsSwipe()) {
            lastCrushSwipe = crushArt.start(ShieldCrushArt.SWIPE, x, y, angle, nextPlaySeed());
            crushPlays.add(lastCrushSwipe);
            crushSwipesStarted++;
        }
        List<Wave> sent = new ArrayList<>();
        double scale = Math.sqrt(stats.areaMultiplier);
        double extra = stats.extraRadiusUnits * Player.PIXELS_PER_UNIT;
        for (int i = 0; i < WAVE_REACH.length; i++) {
            sent.add(new Wave(i + 1, x, y, angle, WAVE_INNER[i] * scale, (WAVE_REACH[i] + extra) * scale,
                    i * WAVE_GAP_UPDATES, stats));
        }
        waves.addAll(sent);
        return sent;
    }

    // A wave whose time has come hurts each living monster in its band once (through
    // hitMonster, which rolls the hit chance and says whether it hit). Waves never hurt the
    // player. On the update it hits, the wave's effect starts where the skill was used, facing
    // its angle (this runs after update(): the play takes its first update here, so the frame
    // shows its first update); the wave leaves the list as it hits, its play stays in crushPlays.
    public void updateWaves(List<Monster> monsters, SkillHit hitMonster) {
        for (int i = waves.size() - 1; i >= 0; i--) {
            Wave wave = waves.get(i);
            if (wave.delay > 0) {
                wave.delay--;
                continue;
            }
            if (wave.delay == 0) {
                wave.delay = -1;
                for (Monster monster : monsters) {
                    if (monster.isDead() || !wave.covers(monster.getFeetX(), monster.getFeetY())) {
                        continue;
                    }
                    Damage hit = wave.stats.rollHit(random);
                    if (hitMonster.hit(monster, hit, wave.stats)) {
                        wave.hurt.add(monster);
                        wave.hits.add(hit);
                    }
                }
                if (crushArt.playsWave()) {
                    wave.play = crushArt.start(ShieldCrushArt.WAVE, wave.x, wave.y, wave.angle, nextPlaySeed());
                    // The wave's rig laid out to its band: the rig's reach at the wave's.
                    wave.play.setPathScale(crushArt.pathScale(wave.reach));
                    wave.play.update();
                    crushPlays.add(wave.play);
                    lastCrushWave = wave.play;
                    crushWavesStarted++;
                }
                // Its gameplay is done: it leaves the list (its effect plays on in crushPlays).
                waves.remove(i);
            }
        }
    }

    // Test hooks for Shield Crush's effect: uses (sendWaves calls), swipe and wave plays started, the newest of
    // each (kept after it ends), the plays going on and their live particles, where each is drawn now (in birth
    // order, oldest play first), the plays themselves, the art.
    public int countCrushUses() {
        return crushUses;
    }

    public int countCrushSwipesStarted() {
        return crushSwipesStarted;
    }

    public int countCrushWavesStarted() {
        return crushWavesStarted;
    }

    public ParticlePlayer.Play getLastCrushSwipe() {
        return lastCrushSwipe;
    }

    public ParticlePlayer.Play getLastCrushWave() {
        return lastCrushWave;
    }

    public int countCrushPlays() {
        return crushPlays.size();
    }

    public int countCrushParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : crushPlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<double[]> crushPositions() {
        List<double[]> at = new ArrayList<>();
        for (ParticlePlayer.Play play : crushPlays) {
            at.addAll(play.positions());
        }
        return at;
    }

    public List<ParticlePlayer.Play> getCrushPlays() {
        return crushPlays;
    }

    public ShieldCrushArt getCrushArt() {
        return crushArt;
    }

    // Waves sent and not yet hit (a wave leaves the list on the update it hits).
    public int countWaves() {
        return waves.size();
    }

    // Waves drawn now: the wave plays still going on (each started on its wave's hit).
    public int countWavesShown() {
        int count = 0;
        ParticlePlayer.Phase wavePhase = crushArt.getPhase(ShieldCrushArt.WAVE);
        for (ParticlePlayer.Play play : crushPlays) {
            count += play.getPhase() == wavePhase && !play.isOver() ? 1 : 0;
        }
        return count;
    }

    // The outer landing radius for an area multiplier.
    public static double outerLandingRadius(double areaMultiplier) {
        return BALL_MAX_DISTANCE * Math.sqrt(areaMultiplier);
    }

    // The point `distance` away along a direction, or the last point before terrain stops it.
    private static double[] lastOpenPoint(ZoneMap map, double x, double y, double dx, double dy, double distance) {
        double[] open = {x, y};
        for (double along = BALL_STEP; along < distance + BALL_STEP; along += BALL_STEP) {
            double step = Math.min(along, distance);
            double px = x + dx * step;
            double py = y + dy * step;
            if (CollisionRules.blocksAt(CollisionRules.Layer.TERRAIN, map, px, py)) {
                break;
            }
            open[0] = px;
            open[1] = py;
        }
        return open;
    }

    // Moves the balls; one landing hurts each living monster within its radius once (through
    // hitMonster, which rolls the hit chance and says whether it hit) and leaves a fire
    // flash. Balls never hurt the player.
    public void updateBalls(List<Monster> monsters, SkillHit hitMonster) {
        for (int i = bursts.size() - 1; i >= 0; i--) {
            if (--bursts.get(i).left()[0] <= 0) {
                bursts.remove(i);
            }
        }
        updatePlays(moltenHits);
        updatePlays(moltenFading);
        updatePlays(moltenLandings);
        for (int i = balls.size() - 1; i >= 0; i--) {
            MagmaBall ball = balls.get(i);
            if (--ball.updatesLeft > 0) {
                if (ball.flight != null) {
                    // The emitters ride on the ball along its arc.
                    double[] at = ball.drawnAt();
                    ball.flight.moveTo(at[0], at[1]);
                    ball.flight.update();
                }
                continue;
            }
            balls.remove(i);
            if (ball.flight != null) {
                // Its sparks and trail stop coming at the landing point and live their lives out.
                ball.flight.moveTo(ball.toX, ball.toY);
                ball.flight.update();
                ball.flight.stop();
                moltenFading.add(ball.flight);
            }
            if (moltenArt.playsLanding(ball.stats.areaMultiplier)) {
                ball.landing = moltenArt.startLanding(ball.toX, ball.toY,
                        Math.atan2(ball.toY - ball.fromY, ball.toX - ball.fromX), ball.stats.areaMultiplier,
                        nextPlaySeed());
                ball.landing.update();
                moltenLandings.add(ball.landing);
                lastMoltenLanding = ball.landing;
            } else {
                addBurst(ball.toX, ball.toY, ball.radius);
            }
            for (Monster monster : monsters) {
                if (monster.isDead() || Math.hypot(monster.getFeetX() - ball.toX, monster.getFeetY() - ball.toY) > ball.radius) {
                    continue;
                }
                Damage hit = ball.stats.rollHit(random);
                if (hitMonster.hit(monster, hit, ball.stats)) {
                    ball.hurt.add(monster);
                    ball.hits.add(hit);
                }
            }
        }
    }

    public int countBalls() {
        return balls.size();
    }

    public int countBursts() {
        return bursts.size();
    }

    // Test hooks: the newest Molten Strike hit and landing played (kept after they end), the plays going on, and
    // their live particles (hits, balls in flight, landed balls' fading flights, landings).
    public ParticlePlayer.Play getLastMoltenHit() {
        return lastMoltenHit;
    }

    public ParticlePlayer.Play getLastMoltenLanding() {
        return lastMoltenLanding;
    }

    public int countMoltenPlays() {
        int flying = 0;
        for (MagmaBall ball : balls) {
            flying += ball.flight == null ? 0 : 1;
        }
        return moltenHits.size() + moltenFading.size() + moltenLandings.size() + flying;
    }

    public int countMoltenParticles() {
        return countMolten(false);
    }

    // Where every live Molten Strike particle is drawn now ({x, y}): balls in flight in throw order, then the
    // fading flights, the hits and the landings, each in birth order.
    public List<double[]> moltenPositions() {
        List<double[]> at = new ArrayList<>();
        for (MagmaBall ball : balls) {
            if (ball.flight != null) {
                at.addAll(ball.flight.positions());
            }
        }
        for (List<ParticlePlayer.Play> plays : moltenPlays) {
            for (ParticlePlayer.Play play : plays) {
                at.addAll(play.positions());
            }
        }
        return at;
    }

    public int countMoltenTrailPoints() {
        return countMolten(true);
    }

    private int countMolten(boolean trailPoints) {
        List<ParticlePlayer.Play> all = new ArrayList<>();
        for (MagmaBall ball : balls) {
            if (ball.flight != null) {
                all.add(ball.flight);
            }
        }
        all.addAll(moltenHits);
        all.addAll(moltenFading);
        all.addAll(moltenLandings);
        int count = 0;
        for (ParticlePlayer.Play play : all) {
            count += trailPoints ? play.countTrailPoints() : play.countParticles();
        }
        return count;
    }

    public MoltenStrikeArt getMoltenArt() {
        return moltenArt;
    }

    // Test hook: the random source of the landing points and rolls starts over from a seed,
    // so a capture scenario's run can be repeated (and Molten Strike's effects play the same particles).
    public void seed(long seed) {
        random.setSeed(seed);
        playSeed = seed;
    }

    // Where a ball is drawn at a share of its flight: along the line, lifted by the arc.
    private static double[] ballAt(MagmaBall ball, double t) {
        return new double[]{ball.fromX + (ball.toX - ball.fromX) * t,
                ball.fromY + (ball.toY - ball.fromY) * t - BALL_ARC_HEIGHT * 4 * t * (1 - t)};
    }

    // Moves projectiles. One reaching a tile that stops projectiles (CollisionRules: rock,
    // a cliff, the map's edge) or the end of its range is gone; water and low ground don't
    // stop it. One touching a living creature of the other side deals its damage (through
    // hitMonster or hitPlayer) and is gone; its own side is passed through.
    public void update(List<Monster> monsters, Player player, ZoneMap map, BiConsumer<Monster, Damage> hitMonster,
                       Consumer<Damage> hitPlayer) {
        update(monsters, List.of(), player, map, hitMonster, hitPlayer, (container, damage) -> { });
    }

    // The same, where the player's projectiles also break the standing barrels they touch
    // (after the monsters: a monster met on the way takes the hit).
    public void update(List<Monster> monsters, List<Container> containers, Player player, ZoneMap map,
                       BiConsumer<Monster, Damage> hitMonster, Consumer<Damage> hitPlayer,
                       BiConsumer<Container, Damage> hitContainer) {
        // The impacts and the ended flights play on first; one started in this update has played its first
        // update when it starts (end), so it is drawn from its first particles.
        updatePlays(fireballImpacts);
        updatePlays(fireballFading);
        updatePlays(leapPlays);
        updatePlays(chargePlays);
        updatePlays(crushPlays);
        updatePlays(warcryPlays);
        updatePlays(splashPlays);
        updatePlays(doublePlays);
        updatePlays(viperPlays);
        updatePlays(viperOrbsFading);
        updatePlays(holyPlays);
        updatePlays(armamentPlaysFading);
        updatePlays(hallowPlaysFading);
        updatePlays(arrowFading);
        // An impact emits for its own length (BurningArrowArt.getImpactUpdates), then lives out its particles.
        for (int i = 0; i < arrowImpacts.size(); i++) {
            ParticlePlayer.Play impact = arrowImpacts.get(i);
            if (!impact.isStopped() && impact.getAge() >= arrowArt.getImpactUpdates()) {
                impact.stop();
            }
        }
        updatePlays(arrowImpacts);
        updatePlays(muzzleFlashes);
        // Newest first, as before: it decides which of two projectiles reaching a monster in
        // the same update hits it.
        List<Projectile> flying = projectiles.items();
        for (int i = flying.size() - 1; i >= 0; i--) {
            Projectile p = flying.get(i);
            double fromX = p.position()[0];
            double fromY = p.position()[1];
            boolean stopped = moveUntilStopped(p, map);
            if (p.flight() != null) {
                // The flight's emitters and trails follow the head (an arrow's at the bow's height).
                p.flight().moveTo(p.position()[0], p.position()[1] - (p.arrow() == null ? 0 : p.arrow().lift));
                p.flight().update();
            }
            if (stopped) {
                stoppedByTerrain++;
                if (p.arrow() != null) {
                    p.arrow().struck = true;
                }
                end(p);
                continue;
            }
            p.left()[0] -= p.speed();
            if (p.left()[0] <= 0) {
                end(p);
                continue;
            }
            Monster monster = firstMonsterOnPath(p, monsters, fromX, fromY);
            Container barrel = monster == null ? barrelOnPath(p, containers) : null;
            if (monster != null && p.arrow() != null && arrowHit != null) {
                // An arrow is an attack: it may miss (and flies on past that monster), or hit and end there.
                if (arrowHit.hit(monster, p.stats().rollHit(random), p.stats())) {
                    p.arrow().struck = true;
                    end(p);
                } else {
                    p.arrow().missed.add(monster);
                }
            } else if (monster != null && spellHit != null) {
                spellHit.hit(monster, p.stats().rollHit(random), p.stats());
                if (p.arrow() != null) {
                    p.arrow().struck = true;
                }
                end(p);
            } else if (monster != null) {
                hitMonster.accept(monster, p.stats().rollHit(random));
                if (p.arrow() != null) {
                    p.arrow().struck = true;
                }
                end(p);
            } else if (barrel != null) {
                if (p.arrow() != null) {
                    p.arrow().struck = true;
                }
                hitContainer.accept(barrel, p.stats().rollHit(random));
                end(p);
            } else if (CollisionRules.hits(p.side(), CollisionRules.Side.PLAYER) && p.shooter() != null
                    && totemOnPath(p) != null) {
                // The player's totem stands on the player's side: a monster's shot reaching it hits it
                // (always: totems_cannot_evade) and is used up there.
                hitTotemWith(p.shooter(), totemOnPath(p));
                end(p);
            } else if (CollisionRules.hits(p.side(), CollisionRules.Side.PLAYER) && !player.isDead()
                    && Math.hypot(player.getFeetX() - p.position()[0], player.getFeetY() - p.position()[1])
                    <= PROJECTILE_HIT) {
                if (p.shooter() != null) {
                    hitPlayerWith(p.shooter(), player);
                } else {
                    hitPlayer.accept(p.stats().rollHit(random));
                }
                end(p);
            }
        }
        for (int i = flashes.size() - 1; i >= 0; i--) {
            if (--flashes.get(i).left()[0] <= 0) {
                flashes.remove(i);
            }
        }
    }

    // Plays one update of each play; those over (no particle or trail point left, emitters done) leave.
    private static void updatePlays(List<ParticlePlayer.Play> plays) {
        for (int i = plays.size() - 1; i >= 0; i--) {
            plays.get(i).update();
            if (plays.get(i).isOver()) {
                plays.remove(i);
            }
        }
    }

    // A monster's shot reaching the player is an attack of that monster, as its melee blow is:
    // it may miss (its accuracy against the player's evasion), and a miss does nothing and shows
    // no number. A hit is the monster's own roll, through the player's armour and stun.
    private void hitPlayerWith(Monster shooter, Player player) {
        if (!shooter.rollsToHit(player)) {
            lastMonsterShot = new MonsterShot(shooter, false, null, 0);
            return;
        }
        Damage hit = shooter.rollHit();
        double before = player.getLife();
        player.takeHit(hit, shooter.getRandom());
        double lost = before - player.getLife();
        lastMonsterShot = new MonsterShot(shooter, true, hit, lost);
        // A hit a guard took part of gets its two numbers from ZoneScene (showGuardedHits).
        if (lost > 0 && player.getLastHitAbsorbed() <= 0) {
            addNumber(player.getFeetX(), player.getFeetY() - player.getHeadHeight() - 30,
                    String.valueOf(Math.max(1, Math.round(lost))));
        }
    }

    // The player's totems standing now, for the monsters' shots (ZoneScene sets them each update).
    public void setTotems(List<Totem> totems) {
        this.totems = totems;
    }

    private Totem totemOnPath(Projectile p) {
        for (Totem totem : totems) {
            if (!totem.isDead() && Math.hypot(totem.getFeetX() - p.position()[0], totem.getFeetY() - p.position()[1])
                    <= PROJECTILE_HIT) {
                return totem;
            }
        }
        return null;
    }

    private void hitTotemWith(Monster shooter, Totem totem) {
        Damage hit = shooter.rollHit();
        double before = totem.getLife();
        totem.countBlow(true);
        totem.takeHit(hit, shooter.getRandom());
        totem.struckBy(shooter);
        lastTotemShot = new MonsterShot(shooter, true, hit, before - totem.getLife());
        totemShots++;
    }

    // The last monster shot that hit a totem, or null, and how many have.
    public MonsterShot getLastTotemShot() {
        return lastTotemShot;
    }

    public int getTotemShots() {
        return totemShots;
    }

    // The last monster shot that reached the player (hit or missed), or null.
    public MonsterShot getLastMonsterShot() {
        return lastMonsterShot;
    }

    // Drawn in world coordinates (after camera.apply).
    public void draw(Canvas canvas, Camera camera) {
        for (Flash f : flashes) {
            int alpha = 150 * f.left()[0] / FLASH_UPDATES;
            int size = (int) Math.round(f.radius() * 2);
            int start = (int) Math.round(-Math.toDegrees(f.angle() + f.halfAngle()));
            canvas.drawArc((int) (f.x() - f.radius()), (int) (f.y() - f.radius()), size, size, start,
                    (int) Math.round(Math.toDegrees(2 * f.halfAngle())), new Color(230, 190, 120, alpha));
        }
        for (GroundSlamArt.Slam slam : slams) {
            groundSlamArt.drawAir(canvas, slam);
        }
        for (HeavyStrikeArt.Impact impact : impacts) {
            heavyStrikeArt.draw(canvas, impact);
        }
        // A ball of magma rises and falls on its way (a parabola over the straight line): the file's ball effect
        // riding on it (or the old ball without the art); then the hits' and landings' particles that face the
        // camera, over the creatures (their flat ones are drawn by drawGround).
        for (MagmaBall ball : balls) {
            if (ball.flight != null) {
                // The rock itself (chunks.ao's mesh), its sparks and trail around it.
                double[] at = ball.drawnAt();
                moltenArt.drawRock(canvas, at[0], at[1]);
                ball.flight.draw(canvas, false);
            } else {
                drawBall(canvas, ball);
            }
        }
        for (List<ParticlePlayer.Play> plays : moltenPlays) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, false);
            }
        }
        // Flamewood's camera-facing parts over the creatures (the impact's sparks; the surge and aura have none
        // today), then the bolts in the air over everything, as the old ball was: each flight's trails and launch
        // flames, the ones in the air and the landed bolts' fading ones, both layers, and the fire head of each
        // bolt in the air.
        for (List<ParticlePlayer.Play> plays : List.of(flameAuras, flameSurges, flameImpacts)) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, false);
            }
        }
        for (ParticlePlayer.Play play : flameFading) {
            play.draw(canvas, true);
            play.draw(canvas, false);
        }
        for (AvengingFlame flame : flames) {
            if (flame.flight != null) {
                flame.flight.draw(canvas, true);
                flame.flight.draw(canvas, false);
                // The bolt's body (a 3D model the player cannot draw), stood in for at its head.
                flamewoodArt.drawHead(canvas, flame.flight);
            }
        }
        for (ParticlePlayer.Play flight : flightsJustLanded) {
            flamewoodArt.drawHead(canvas, flight);
        }
        for (Projectile p : projectiles.items()) {
            int x = (int) p.position()[0];
            if (p.shooter() != null) {
                int groundY = (int) p.position()[1];
                canvas.drawArc(x - SAND_SIZE / 2, groundY - SAND_SIZE / 4, SAND_SIZE, SAND_SIZE / 2, 0, 360, SAND_SHADOW);
                int y = groundY - SAND_FLIGHT_HEIGHT;
                canvas.drawCircle(x - SAND_SIZE / 2, y - SAND_SIZE / 2, SAND_SIZE, SAND_OUTER);
                canvas.drawCircle(x - SAND_CORE_SIZE / 2 - 2, y - SAND_CORE_SIZE / 2 - 2, SAND_CORE_SIZE, SAND_INNER);
                continue;
            }
            if (p.arrow() != null) {
                drawArrow(canvas, p);
                continue;
            }
            int y = (int) p.position()[1] - FLIGHT_HEIGHT;
            drawFireball(canvas, p, x, y);
        }
        // The ended Fireballs' last flame bits and trail, then the impacts' flash, smoke and sparks in the air
        // (their ring and shock wave are on the ground: drawGround).
        for (ParticlePlayer.Play play : fireballFading) {
            play.draw(canvas, false);
        }
        for (ParticlePlayer.Play play : fireballImpacts) {
            play.draw(canvas, false);
        }
        // Leap Slam's effects: the dust cloud and the standing (ZLock) pictures, over the creatures.
        for (ParticlePlayer.Play play : leapPlays) {
            play.draw(canvas, false);
        }
        // Shield Charge's effects facing the camera (its dust, flash and sparks), over the creatures.
        for (ParticlePlayer.Play play : chargePlays) {
            play.draw(canvas, false);
        }
        // Shield Crush's swipe and waves facing the camera (the waves' dust, ring, glow and sparks), over the
        // creatures.
        for (ParticlePlayer.Play play : crushPlays) {
            play.draw(canvas, false);
        }
        // The warcries' camera-facing parts (none in the cast of either file today), over the creatures.
        for (ParticlePlayer.Play play : warcryPlays) {
            play.draw(canvas, false);
        }
        // Melee Splash's camera-facing parts (none in its file today), over the creatures.
        for (ParticlePlayer.Play play : splashPlays) {
            play.draw(canvas, false);
        }
        // Double Strike's and Viper Strike's camera-facing parts, over the creatures.
        drawStrikePlays(canvas, false);
        // Burning Arrow's ended flights, impacts, muzzle flashes and the burns on ignited monsters, over the creatures.
        for (List<ParticlePlayer.Play> plays : arrowPlays) {
            for (int i = 0; i < plays.size(); i++) {
                plays.get(i).draw(canvas, true);
                plays.get(i).draw(canvas, false);
            }
        }
        // The buffs' and Fortify's hit camera-facing parts, over the creatures.
        drawBuffPlays(canvas, false);
        // Arcane Surge's rune circle where it passes in front of the feet, over the creatures.
        if (arcaneSurgePlay != null) {
            arcaneSurgeArt.drawFrontModels(canvas, arcaneSurgePlay.getX(), arcaneSurgePlay.getY(),
                    arcaneSurgePlay.getAge() * ParticlePlayer.SECONDS_PER_UPDATE);
        }
        drawMarks(canvas);
    }

    // Every list of Burning Arrow's plays that live apart from a flying arrow (drawn and counted together).
    private final List<List<ParticlePlayer.Play>> arrowPlays = List.of(arrowFading, arrowImpacts, muzzleFlashes,
            burnPlays, burnFading);

    // An arrow in flight: its flight's particles and trail as the game's file plays them (BurningArrowArt), riding at
    // the bow's height; without the art, the plain orange streak along its way (a fallback).
    private void drawArrow(Canvas canvas, Projectile p) {
        double x = p.position()[0];
        double y = p.position()[1] - p.arrow().lift;
        if (p.flight() != null) {
            p.flight().draw(canvas, true);
            p.flight().draw(canvas, false);
            lastArrowArt = "particles";
        } else {
            canvas.drawLine((int) Math.round(x - p.dx() * STREAK_LENGTH), (int) Math.round(y - p.dy() * STREAK_LENGTH),
                    (int) Math.round(x), (int) Math.round(y), STREAK_WIDTH, STREAK);
            lastArrowArt = "fallback streak";
        }
        if (lastArrowDraw == null) {
            lastArrowDraw = new double[2];
        }
        lastArrowDraw[0] = x;
        lastArrowDraw[1] = y;
    }

    // Test hooks: what the last arrow drawn was drawn with ("particles" or the fallback streak) and where (x, y on
    // screen's plane, its height taken off), the newest arrow plays (kept after they end), and the live particles.
    public String getLastArrowArt() {
        return lastArrowArt;
    }

    public double[] getLastArrowDraw() {
        return lastArrowDraw == null ? null : lastArrowDraw.clone();
    }

    public ParticlePlayer.Play getLastArrowFlight() {
        return lastArrowFlight;
    }

    public ParticlePlayer.Play getLastArrowImpact() {
        return lastArrowImpact;
    }

    public ParticlePlayer.Play getLastMuzzleFlash() {
        return lastMuzzleFlash;
    }

    public ParticlePlayer.Play getLastBurn() {
        return lastBurn;
    }

    public int getBurnPlaysStarted() {
        return burnPlaysStarted;
    }

    // The monsters burning now (one burn play each).
    public int countBurns() {
        return burning.size();
    }

    // Burning Arrow's burn plays' live particles (following and fading).
    public int countBurnParticles() {
        return countParticles(burnPlays) + countParticles(burnFading);
    }

    public BurningArrowArt getArrowArt() {
        return arrowArt;
    }

    // Burning Arrow's live particles: the arrows in the air and every play apart from them.
    public int countArrowParticles() {
        int count = 0;
        for (Projectile p : projectiles.items()) {
            count += p.arrow() != null && p.flight() != null ? p.flight().countParticles() : 0;
        }
        for (List<ParticlePlayer.Play> plays : arrowPlays) {
            for (ParticlePlayer.Play play : plays) {
                count += play.countParticles();
            }
        }
        return count;
    }

    // Arrows in the air now.
    public int countArrows() {
        int count = 0;
        for (Projectile p : projectiles.items()) {
            count += p.arrow() != null ? 1 : 0;
        }
        return count;
    }

    // A Fireball in flight: its particles and trails as the game's particle file plays them (FireballArt,
    // ParticlePlayer), the head at the projectile, or the placeholder glow when the art is missing.
    private void drawFireball(Canvas canvas, Projectile p, int x, int y) {
        double angle = Math.atan2(p.dy(), p.dx());
        if (p.flight() == null) {
            canvas.drawCircle(x - BALL_SIZE / 2, y - BALL_SIZE / 2, BALL_SIZE, FIRE_OUTER);
            canvas.drawCircle(x - CORE_SIZE / 2, y - CORE_SIZE / 2, CORE_SIZE, FIRE_INNER);
            lastFireballArt = "placeholder";
        } else {
            p.flight().draw(canvas, true);
            p.flight().draw(canvas, false);
            lastFireballArt = fireballArt.flightFiles();
            lastFireballFlight = p.flight();
        }
        // The particles follow the exact direction (no prepared directions any more): both angles equal.
        lastFireballDraw = new double[]{x, y, Math.toDegrees(angle), Math.toDegrees(angle)};
    }

    // Test hooks: the pictures the last Fireball drawn used (texture names, or "placeholder"), where its
    // head was drawn (x, y at FLIGHT_HEIGHT, its direction twice, degrees), whether an impact is playing,
    // and how many Fireball explosions have started.
    public String getLastFireballArt() {
        return lastFireballArt;
    }

    public double[] getLastFireballDraw() {
        return lastFireballDraw == null ? null : lastFireballDraw.clone();
    }

    public boolean isExplosionPlaying() {
        return !fireballImpacts.isEmpty();
    }

    public int countExplosions() {
        return fireballImpacts.size();
    }

    public int getExplosionsStarted() {
        return explosionsStarted;
    }

    // The newest impact's age in updates (1 on the update it started), or -1, and where it plays (x, y on the
    // ground), or null.
    public int getExplosionAge() {
        return fireballImpacts.isEmpty() ? -1 : fireballImpacts.get(fireballImpacts.size() - 1).getAge();
    }

    public double[] getExplosionAt() {
        if (fireballImpacts.isEmpty()) {
            return null;
        }
        ParticlePlayer.Play newest = fireballImpacts.get(fireballImpacts.size() - 1);
        return new double[]{newest.getX(), newest.getY()};
    }

    // The newest Fireball impact and flight played (kept after they end, for their measurements), or null.
    public ParticlePlayer.Play getLastFireballImpact() {
        return lastFireballImpact;
    }

    public ParticlePlayer.Play getLastFireballFlight() {
        return lastFireballFlight;
    }

    // Fireball particles alive now (flights, ended flights and impacts), and trail points.
    public int countFireballParticles() {
        int count = 0;
        for (Projectile p : projectiles.items()) {
            count += p.flight() == null ? 0 : p.flight().countParticles();
        }
        for (ParticlePlayer.Play play : fireballFading) {
            count += play.countParticles();
        }
        for (ParticlePlayer.Play play : fireballImpacts) {
            count += play.countParticles();
        }
        return count;
    }

    public int countFireballTrailPoints() {
        int count = 0;
        for (Projectile p : projectiles.items()) {
            count += p.flight() == null ? 0 : p.flight().countTrailPoints();
        }
        for (ParticlePlayer.Play play : fireballFading) {
            count += play.countTrailPoints();
        }
        return count;
    }

    public FireballArt getFireballArt() {
        return fireballArt;
    }

    public static int getFlightHeight() {
        return FLIGHT_HEIGHT;
    }

    // What lies on the ground, drawn before the creatures so they stand in it: the fire
    // bursts, bright in the middle, orange, then a red edge fading out; the whole burst fades
    // as it ends.
    public void drawGround(Canvas canvas) {
        for (GroundSlamArt.Slam slam : slams) {
            groundSlamArt.drawGround(canvas, slam);
        }
        // Shield Crush's flat (XYLock) parts, under the creatures (the waves are drawn by their particles only).
        for (ParticlePlayer.Play play : crushPlays) {
            play.draw(canvas, true);
        }
        for (WarcryRing ring : warcryRings) {
            // Full for the first half of its time, then fading; the rim a little inside the radius so its
            // outer edge is the radius.
            double fade = Math.min(1, 2.0 * ring.left()[0] / WARCRY_RING_UPDATES);
            Color c = ring.colour();
            int size = (int) Math.round(ring.radius() * 2);
            canvas.drawArc((int) Math.round(ring.x() - ring.radius()), (int) Math.round(ring.y() - ring.radius()), size,
                    size, 0, 360, new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (45 * fade)));
            canvas.drawArcOutline(ring.x(), ring.y(), ring.radius() - 7, 0, 360, 14f,
                    new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (150 * fade)));
            canvas.drawArcOutline(ring.x(), ring.y(), ring.radius() - 4, 0, 360, 5f,
                    new Color(Math.min(255, c.getRed() + 30), Math.min(255, c.getGreen() + 60),
                            Math.min(255, c.getBlue() + 60), (int) (235 * fade)));
        }
        // Melee Splash's flat (XYLock) shock waves and ring (all its emitters), under the creatures.
        for (ParticlePlayer.Play play : splashPlays) {
            play.draw(canvas, true);
        }
        // Double Strike's and Viper Strike's flat (XYLock) parts, under the creatures.
        drawStrikePlays(canvas, true);
        // Flamewood's flat (XYLock) rings, under the creatures: the aura's round where a bolt landed, the surge at a
        // totem's feet as it fires (the impact has no flat emitter it can draw).
        for (List<ParticlePlayer.Play> plays : List.of(flameAuras, flameSurges, flameImpacts)) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, true);
            }
        }
        // A Fireball impact's ring of fire and shock wave, flat on the ground.
        for (ParticlePlayer.Play play : fireballImpacts) {
            play.draw(canvas, true);
        }
        // Molten Strike's flat (XYLock) particles: the landings' ring of light, under the creatures.
        for (MagmaBall ball : balls) {
            if (ball.flight != null) {
                ball.flight.draw(canvas, true);
            }
        }
        for (List<ParticlePlayer.Play> plays : moltenPlays) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, true);
            }
        }
        // Leap Slam's flat (XYLock) parts: its rings, shock waves and light, under the creatures.
        for (ParticlePlayer.Play play : leapPlays) {
            play.draw(canvas, true);
        }
        // Shield Charge's flat (XYLock) parts, under the creatures.
        for (ParticlePlayer.Play play : chargePlays) {
            play.draw(canvas, true);
        }
        // The warcries' flat (XYLock) shock wave, under the creatures.
        for (ParticlePlayer.Play play : warcryPlays) {
            play.draw(canvas, true);
        }
        // The buffs' flat models (Fortify's star ring) while their buff is up, and the buffs' and Fortify's hit flat
        // (XYLock) parts, under the creatures.
        if (guardPlay != null) {
            steelskinArt.drawModels(canvas, guardPlay.getX(), guardPlay.getY());
        }
        if (fortifyPlay != null) {
            fortifyArt.drawModels(canvas, fortifyPlay.getX(), fortifyPlay.getY());
            fortifyModelDraws++;
        }
        // Arcane Surge's rune circle while the buff is up: its part behind the feet (the part in front is drawn
        // over the creatures, in draw).
        if (arcaneSurgePlay != null) {
            arcaneSurgeArt.drawModels(canvas, arcaneSurgePlay.getX(), arcaneSurgePlay.getY(),
                    arcaneSurgePlay.getAge() * ParticlePlayer.SECONDS_PER_UPDATE);
            arcaneSurgeModelDraws++;
        }
        // Vitality's flat models while the aura is on (they go with it at once: a model has no particles to live
        // out).
        for (List<ParticlePlayer.Play> plays : auraOn.values()) {
            if (!plays.isEmpty()) {
                vitalityArt.drawModels(canvas, plays.get(0).getX(), plays.get(0).getY(),
                        plays.get(0).getAge() * ParticlePlayer.SECONDS_PER_UPDATE);
                auraModelDraws++;
            }
        }
        drawBuffPlays(canvas, true);
        for (Burst b : bursts) {
            int alpha = 220 * b.left()[0] / BURST_UPDATES;
            float r = (float) b.radius();
            Paint paint = new RadialGradientPaint((float) b.x(), (float) b.y(), r, new float[]{0f, 0.35f, 0.75f, 1f},
                    new Color[]{new Color(255, 235, 150, alpha), new Color(255, 140, 20, alpha),
                            new Color(200, 40, 0, alpha * 2 / 3), new Color(120, 10, 0, 0)});
            int size = Math.round(r * 2);
            canvas.drawCircle((int) (b.x() - r), (int) (b.y() - r), size, paint);
        }
    }

    // The old ball (only without the art, or with it switched off): the trail's glows at earlier
    // points of the flight, then the ball's glow and its body, a dark molten core with a bright rim.
    private static void drawBall(Canvas canvas, MagmaBall ball) {
        double t = ball.progress();
        for (int i = TRAIL_STEPS.length - 1; i >= 0; i--) {
            double[] at = ballAt(ball, Math.max(0, t - TRAIL_STEPS[i]));
            int size = (int) (MAGMA_SIZE * (0.8 - 0.15 * i));
            canvas.drawCircle((int) at[0] - size / 2, (int) at[1] - size / 2, size,
                    new Color(255, 110 - 20 * i, 10, 110 - 30 * i));
        }
        double[] at = ballAt(ball, t);
        int x = (int) at[0];
        int y = (int) at[1];
        canvas.drawCircle(x - MAGMA_GLOW_SIZE / 2, y - MAGMA_GLOW_SIZE / 2, MAGMA_GLOW_SIZE, MAGMA_GLOW);
        canvas.drawCircle(x - MAGMA_SIZE / 2, y - MAGMA_SIZE / 2, MAGMA_SIZE,
                new RadialGradientPaint(x, y, MAGMA_SIZE / 2f, MAGMA_STOPS, MAGMA_COLOURS));
    }

    // One step (13 px for a skill's projectile), tested at its middle and its end so a thin
    // wall corner isn't skipped. When stopped (true) the projectile stays at the first point
    // inside the wall.
    private static boolean moveUntilStopped(Projectile p, ZoneMap map) {
        double[] at = p.position();
        for (double share : new double[]{0.5, 1}) {
            double x = at[0] + p.dx() * p.speed() * share;
            double y = at[1] + p.dy() * p.speed() * share;
            if (CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, x, y)) {
                at[0] = x;
                at[1] = y;
                return true;
            }
        }
        at[0] += p.dx() * p.speed();
        at[1] += p.dy() * p.speed();
        return false;
    }

    // Of the living monsters in reach of a shot that can hit them, the one met first:
    // nearest to where the projectile was before this step, measured along its direction
    // (not the first in the list). Null if none.
    private static Monster firstMonsterOnPath(Projectile p, List<Monster> monsters, double fromX, double fromY) {
        if (!CollisionRules.hits(p.side(), CollisionRules.Side.MONSTER)) {
            return null;
        }
        Monster first = null;
        double best = Double.MAX_VALUE;
        for (Monster monster : monsters) {
            if (monster.isDead() || Math.hypot(monster.getFeetX() - p.position()[0],
                    monster.getFeetY() - p.position()[1]) > PROJECTILE_HIT) {
                continue;
            }
            // An arrow that missed this monster has passed it.
            if (p.arrow() != null && p.arrow().missed.contains(monster)) {
                continue;
            }
            double along = (monster.getFeetX() - fromX) * p.dx() + (monster.getFeetY() - fromY) * p.dy();
            // Behind where the projectile was before this step: already passed (or behind
            // the caster at the first step), so not on its path.
            if (along < 0) {
                continue;
            }
            if (along < best) {
                best = along;
                first = monster;
            }
        }
        return first;
    }

    // A standing barrel the player's projectile touches, or null.
    private static Container barrelOnPath(Projectile p, List<Container> containers) {
        if (!CollisionRules.hits(p.side(), CollisionRules.Side.MONSTER)) {
            return null;
        }
        for (Container container : containers) {
            if (container.getKind() == Container.Kind.BARREL && container.isSolid()
                    && container.edgeDistance(p.position()[0], p.position()[1]) <= PROJECTILE_HIT / 2.0) {
                return container;
            }
        }
        return null;
    }

    // Gone at the end of the update (applyChanges), so the loop over them goes on safely.
    private void end(Projectile p) {
        lastEnd = p.position().clone();
        projectiles.remove(p);
        if (p.arrow() != null) {
            // An arrow: its flame bits and trail live out their lives; where it struck (a monster, a barrel, a wall,
            // not the end of its range) the impact's sparks and burst play, at its height.
            if (p.flight() != null) {
                p.flight().stop();
                arrowFading.add(p.flight());
            }
            if (p.arrow().struck && arrowArt.plays(BurningArrowArt.IMPACT)) {
                lastArrowImpact = arrowArt.start(BurningArrowArt.IMPACT, lastEnd[0], lastEnd[1] - p.arrow().lift,
                        Math.atan2(p.dy(), p.dx()), nextPlaySeed());
                lastArrowImpact.update();
                arrowImpacts.add(lastArrowImpact);
            }
            return;
        }
        // A Fireball bursts where it ends (a monster, a wall, or the end of its range); a monster's
        // spit just stops.
        if (p.flight() != null) {
            // Its flame bits and trail stop coming and live their lives out.
            p.flight().stop();
            fireballFading.add(p.flight());
        }
        if (p.shooter() == null) {
            if (fireballArt.hasExplosion()) {
                lastFireballImpact = fireballArt.startImpact(lastEnd[0], lastEnd[1], Math.atan2(p.dy(), p.dx()));
                lastFireballImpact.update();
                fireballImpacts.add(lastFireballImpact);
            } else {
                // No explosion picture: the placeholder fire burst.
                addBurst(lastEnd[0], lastEnd[1], FireballArt.AREA_DIAMETER / 2.0);
            }
            explosionsStarted++;
        }
    }

    public int countProjectiles() {
        return projectiles.size();
    }

    // How many projectiles rock, a cliff or the map's edge has ended.
    public int getStoppedByTerrain() {
        return stoppedByTerrain;
    }

    // Where the last projectile to end was then (x, y), or null if none has ended.
    public double[] getLastEnd() {
        return lastEnd == null ? null : lastEnd.clone();
    }

    // Where each flying projectile is (copies of x, y), oldest first.
    public List<double[]> getProjectilePositions() {
        List<double[]> positions = new ArrayList<>();
        for (Projectile p : projectiles.items()) {
            positions.add(p.position().clone());
        }
        return positions;
    }
}
