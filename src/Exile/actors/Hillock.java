package Exile.actors;

import Exile.world.AreaInstance;
import Exile.combat.Damage;
import Exile.world.Ground;
import Exile.world.PathFinder;
import Exile.audio.SoundEffects;
import Engine.Facing;

import java.util.List;

// Hillock, the boss of The Twilight Strand, with his own model and animations from the
// game files (art/models/monsters/zombieboss): a big zombie with arrows in his back and a
// sword stuck in his shoulder. He fights with his fists, alternating his two punches as
// the game's ZombieBoss.act does (attack1 then attack2); once hurt enough he pulls the
// sword out ("extract", 3 s in the game) and from then on swings it (the WithSword set).
//
// His life, hit range, attack time and experience come from the tables (MonsterStats, kind
// "Hillock": MonsterVarieties ZombieBossHillockNormal, with the unique-monster bonus).
// At half life he pulls the sword out: the first second of it no hit hurts him, and when
// the sword is out his life is full again (as players see in the game; the tables don't
// say, and the stat set of the extract skill is empty). It happens once.
public class Hillock extends Monster {
    private static final String KIND = "Hillock";
    private static final String ART = "poe/hillock/hillock_";
    private static final String[] UNARMED = {ART + "idle_unarmed", ART + "run_unarmed", ART + "attack1_unarmed",
            ART + "flinch_unarmed", ART + "death_unarmed", ART + "extract"};
    private static final String[] SWORD = {ART + "idle_sword", ART + "run_sword", ART + "attack1_sword",
            ART + "flinch_sword", ART + "death_sword", ART + "extract"};
    // Contact moment of each attack (event "contact" in ZombieBoss.ao / its length).
    private static final double[] UNARMED_HITS = {0.70, 0.70};
    private static final double[] SWORD_HITS = {0.68, 0.59};
    private static final double EXTRACT_AT_LIFE = 0.5;
    // The extract takes 3 s (GrantedEffects ZombieBossExtract, row 2632, CastTime 3000 ms);
    // its animation from the files is shorter, so it plays slower.
    private static final double EXTRACT_MILLIS = 3000;
    // No hit hurts him for this long from the start of the extract (about one second, as
    // seen in the game; not in the tables).
    private static final int UNHURT_UPDATES = 60;
    // With the sword each attack takes 80% of the time (20% faster). An assumption: the
    // tables have no value for it.
    private static final double SWORD_ATTACK_TIME = 0.8;
    private static final double UPDATES_PER_SECOND = 60;
    // The extract's two sounds (ZombieBoss.ao SoundEvents, animation "extract"): the vocal at
    // 0.2227 s and the sword pulled out at 0.5105 s of the animation. The animation lasts 44
    // frames at 24 per second (art/models/monsters/zombieboss/rig.ast: animation "extract",
    // framerate 24; its tracks' last key at 1.8333 s in the glTF export, models/zombieboss/
    // hillock_unarmed.gltf accessor 924), so they come at these shares of it, whatever its
    // played length (the 3 s cast time stretches it).
    private static final double EXTRACT_ANIMATION_SECONDS = 44 / 24.0;
    private static final double VOCAL_SHARE = 0.2227 / EXTRACT_ANIMATION_SECONDS;
    private static final double SWORD_SHARE = 0.5105 / EXTRACT_ANIMATION_SECONDS;
    // Name of the thread that loads the sword sheets (capture scenarios wait for it).
    public static final String LOADER_NAME = "Hillock sword sprites";

    private enum Form { UNARMED, EXTRACTING, SWORD }

    // The two guesses above, for the table audit's list of values no table gives.
    public static double swordAttackTimeShare() {
        return SWORD_ATTACK_TIME;
    }

    public static int unhurtUpdates() {
        return UNHURT_UPDATES;
    }

    private Form form = Form.UNARMED;
    private boolean swordLoading;
    private int nextAttack;
    private int extracts;
    private int hitsIgnored;
    // The extract's sounds already played (each once).
    private boolean vocalPlayed;
    private boolean swordPlayed;

    // level: the area's level.
    public Hillock(double feetX, double feetY, long seed, int level) {
        super(feetX, feetY, seed, level, UNARMED);
        useStats(MonsterStats.unique(KIND, level));
        noticeRange = 600;
        giveUpRange = 1600;
        attackReach = 105;
        hitReach = 140;
        hitMoment = UNARMED_HITS[0];
        spacing = 62;
        setSpeed(0.85);
    }

    // From the start of one attack to the next: his table's AttackSpeed (1650 ms), and 20%
    // less with the sword. His swings (1.1 to 1.3 s) fit in both, then he rests.
    @Override
    protected int attackRestUpdates() {
        return form == Form.SWORD ? (int) Math.round(attackTime * SWORD_ATTACK_TIME) : attackTime;
    }

    @Override
    public void think(Player player, Ground ground, PathFinder paths, List<Monster> crowd) {
        if (!swordLoading && isChasing()) {
            // The sword pictures are only needed later in the fight: load them in the
            // background now, so the change of form doesn't stop the game.
            swordLoading = true;
            java.awt.Color light = getLight();
            AreaInstance home = getHome();
            Thread loader = new Thread(() -> {
                java.util.List<String> keys = new java.util.ArrayList<>();
                for (String sheet : SWORD) {
                    ActorSprite.preload(sheet, light);
                    keys.add(ActorSprite.sheetKey(sheet, light));
                }
                ActorSprite.preload(ART + "attack2_sword", light);
                keys.add(ActorSprite.sheetKey(ART + "attack2_sword", light));
                // If his instance was dropped while this ran, what loaded after the drop
                // would stay forever: let it go now (unless a kept instance uses it).
                if (home != null) {
                    home.releaseLateSheets(keys);
                }
            }, LOADER_NAME);
            loader.setDaemon(true);
            // Below the frame loop's priority, which the thread would inherit from it.
            loader.setPriority(Thread.NORM_PRIORITY);
            loader.start();
        }
        if (form == Form.UNARMED && canAct() && isChasing() && getLife() <= getMaximumLife() * EXTRACT_AT_LIFE) {
            form = Form.EXTRACTING;
            extracts++;
            face(Facing.fromVector(player.getFeetX() - getFeetX(), player.getFeetY() - getFeetY()));
            special(getStateDuration(State.SPECIAL) / (EXTRACT_MILLIS / 1000 * UPDATES_PER_SECOND));
            return;
        }
        super.think(player, ground, paths, crowd);
    }

    @Override
    public void load(java.awt.Color light) {
        super.load(light);
        ActorSprite.preload(ART + "attack2_unarmed", light);
    }

    // His second punch and the whole sword set too, which load later in the fight.
    @Override
    public java.util.Set<String> getSheetKeys() {
        java.util.Set<String> keys = super.getSheetKeys();
        for (String sheet : SWORD) {
            keys.add(ActorSprite.sheetKey(sheet, getLight()));
        }
        keys.add(ActorSprite.sheetKey(ART + "attack2_unarmed", getLight()));
        keys.add(ActorSprite.sheetKey(ART + "attack2_sword", getLight()));
        return keys;
    }

    // The moment the extract animation ends, every animation switches to the sword set
    // (in the same update, so no frame of the old idle shows), and his life is full again.
    @Override
    public void update() {
        super.update();
        if (isExtracting()) {
            double progress = getStateProgress();
            if (!vocalPlayed && progress >= VOCAL_SHARE) {
                vocalPlayed = true;
                SoundEffects.fire("hillock_extract_vocal", getFeetX(), getFeetY());
            }
            if (!swordPlayed && progress >= SWORD_SHARE) {
                swordPlayed = true;
                SoundEffects.fire("hillock_extract_sword", getFeetX(), getFeetY());
            }
        }
        if (form == Form.EXTRACTING && getState() != State.SPECIAL && !isDead()) {
            // The sword is in his hand now: every animation from the sword set.
            form = Form.SWORD;
            refillLife();
            for (State state : new State[]{State.IDLE, State.WALK, State.ATTACK, State.FLINCH, State.DEATH}) {
                useSheet(state, SWORD[state.ordinal()]);
            }
            nextAttack = 0;
            hitReach = 160;
            attackReach = 115;
        }
    }

    // Alternates his two attacks, as the game's action file does.
    @Override
    protected void chooseAttack() {
        boolean sword = form == Form.SWORD;
        String sheet = ART + "attack" + (nextAttack + 1) + (sword ? "_sword" : "_unarmed");
        useSheet(State.ATTACK, sheet);
        hitMoment = (sword ? SWORD_HITS : UNARMED_HITS)[nextAttack];
        nextAttack = 1 - nextAttack;
    }

    // While pulling the sword out he doesn't flinch, and the first second of it no hit
    // hurts him.
    @Override
    public void takeHit(Damage damage, java.util.Random random) {
        if (isUnhurtable()) {
            hitsIgnored++;
        } else {
            super.takeHit(damage, random);
        }
    }

    @Override
    protected boolean canBeStunned() {
        return getState() != State.SPECIAL;
    }

    @Override
    public String getName() {
        return "Hillock";
    }

    @Override
    public String getTypeName() {
        return "Hillock";
    }

    @Override
    public boolean isUnique() {
        return true;
    }

    public boolean hasSword() {
        return form == Form.SWORD;
    }

    public boolean isExtracting() {
        return form == Form.EXTRACTING && getState() == State.SPECIAL;
    }

    // True in the first second of the extract, when hits do nothing.
    public boolean isUnhurtable() {
        return isExtracting() && getStateUpdates() < UNHURT_UPDATES;
    }

    // How many times he has started pulling the sword out (once at most).
    public int getExtracts() {
        return extracts;
    }

    // Hits that did nothing because he was pulling the sword out.
    public int getHitsIgnored() {
        return hitsIgnored;
    }
}
