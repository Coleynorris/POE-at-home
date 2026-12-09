package Exile.combat;

// What an active skill does at the moment its swing or cast takes effect (PlayerCombat.release):
// one class per kind of skill, chosen by SkillBehaviours. A new active skill is a new class here
// and one line in SkillBehaviours, not a new branch in PlayerCombat.
interface SkillBehaviour {

    // `angle` is the direction of the aim, in radians.
    void release(PlayerCombat combat, Skill skill, SkillStats stats, double angle);
}
