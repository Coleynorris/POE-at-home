package Exile;

import Engine.Facing;

import java.util.List;

// Hillock, the boss of The Twilight Strand, with his own model and animations from the
// game files (art/models/monsters/zombieboss): a big zombie with arrows in his back and a
// sword stuck in his shoulder. He fights with his fists, alternating his two punches as
// the game's ZombieBoss.act does (attack1 then attack2); once hurt enough he pulls the
// sword out ("extract", 3 s in the game) and from then on swings it (the WithSword set).
//
// From the game tables (MonsterVarieties, ZombieBossHillockNormal): 180% life and 101%
// damage of a normal monster of his level, one attack every 1.65 s (a Drowned: 2.4 s),
// 150% experience, 30% bigger. When he pulls the sword is not in the files: half life is
// an estimate. Life and damage include an estimated unique-monster bonus.
public class Hillock extends Monster {
    private static final String ART = "poe/hillock/hillock_";
    private static final String[] UNARMED = {ART + "idle_unarmed", ART + "run_unarmed", ART + "attack1_unarmed",
            ART + "flinch_unarmed", ART + "death_unarmed", ART + "extract"};
    private static final String[] SWORD = {ART + "idle_sword", ART + "run_sword", ART + "attack1_sword",
            ART + "flinch_sword", ART + "death_sword", ART + "extract"};
    // Contact moment of each attack (event "contact" in ZombieBoss.ao / its length).
    private static final double[] UNARMED_HITS = {0.70, 0.70};
    private static final double[] SWORD_HITS = {0.68, 0.59};
    private static final double EXTRACT_AT_LIFE = 0.5;
    // MonsterVarieties ZombieBossHillockNormal ExperienceMultiplier.
    private static final double EXPERIENCE_PERCENT = 150;
    private static final int REST_AFTER_SWING = 20;
    // Name of the thread that loads the sword sheets (capture scenarios wait for it).
    static final String LOADER_NAME = "Hillock sword sprites";

    private enum Form { UNARMED, EXTRACTING, SWORD }

    private Form form = Form.UNARMED;
    private boolean swordLoading;
    private int nextAttack;

    // level: the area's level (his life and damage stay his own until his table values are used).
    public Hillock(double feetX, double feetY, long seed, int level) {
        super(feetX, feetY, seed, level, UNARMED);
        maximumLife = 160;
        minDamage = 5;
        maxDamage = 9;
        noticeRange = 600;
        giveUpRange = 1600;
        attackReach = 105;
        hitReach = 140;
        hitMoment = UNARMED_HITS[0];
        spacing = 62;
        stunShare = 0.4;
        experience = MonsterStats.experience(level, EXPERIENCE_PERCENT);
        setSpeed(0.85);
    }

    // 1.65 s per attack: the swing (~1.3 s) and a short rest.
    @Override
    protected int attackRestUpdates() {
        return REST_AFTER_SWING + getStateDuration(State.ATTACK);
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
            loader.start();
        }
        if (form == Form.UNARMED && canAct() && isChasing() && getLife() <= getMaximumLife() * EXTRACT_AT_LIFE) {
            form = Form.EXTRACTING;
            face(Facing.fromVector(player.getFeetX() - getFeetX(), player.getFeetY() - getFeetY()));
            special();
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
    // (in the same update, so no frame of the old idle shows).
    @Override
    public void update() {
        super.update();
        if (form == Form.EXTRACTING && getState() != State.SPECIAL && !isDead()) {
            // The sword is in his hand now: every animation from the sword set.
            form = Form.SWORD;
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

    // While pulling the sword out he doesn't flinch.
    @Override
    public void takeHit(Damage damage) {
        if (getState() == State.SPECIAL) {
            double flinchProof = stunShare;
            stunShare = Double.MAX_VALUE;
            super.takeHit(damage);
            stunShare = flinchProof;
        } else {
            super.takeHit(damage);
        }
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
}
