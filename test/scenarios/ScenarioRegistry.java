package scenarios;

import Exile.CaptureScenario;
import Exile.effects.MeleeSplashArt;
import Exile.effects.ShieldCrushArt;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Every scripted screenshot run, by name (-Dcapture.scenario=<name>). Each feature's class
// registers its own scenarios here (its register method); a new feature adds one line below.
public final class ScenarioRegistry {
    private final Map<String, Supplier<CaptureScenario>> scenarios = new TreeMap<>();

    public ScenarioRegistry() {
        SpecMisc.register(this);
        Spec001MagicRareMonsters.register(this);
        Spec007MonsterValuesFromTables.register(this);
        Spec004CooldownClass.register(this);
        Spec002Minimap.register(this);
        Spec010GroundPiecesOffThread.register(this);
        Spec003KeyBindingScreen.register(this);
        Spec006FreeZoneResources.register(this);
        Spec008PlayerBaseValues.register(this);
        Spec014BuffIcons.register(this);
        Spec024QuestStatesJournal.register(this);
        Spec005SafeActorChanges.register(this);
        Spec009MonsterLifeBars.register(this);
        Spec011HillockTableNumbers.register(this);
        Spec012DeathScreen.register(this);
        Spec013FlaskChargesByRarity.register(this);
        Spec015DamagePathHitArmourStun.register(this);
        Spec017ProjectileCollisionLayers.register(this);
        Spec016AttackByClicking.register(this);
        Spec018StackableCurrency.register(this);
        Spec040UnidentifiedItems.register(this);
        Spec019RealStartingKit.register(this);
        Spec020UiKit.register(this);
        Spec021NpcTalk.register(this);
        Spec034TownNpcSprites.register(this);
        Spec037SandSpitterSprites.register(this);
        Spec038SandSpitterMonster.register(this);
        Spec032Act1DialogueFlags.register(this);
        Spec033QuestRewardWindow.register(this);
        Spec022DyingExileHungryCorpse.register(this);
        Spec023ChestsBarrelsRuthless.register(this);
        Spec073ChestsStashGameArt.register(this);
        Spec025QuestTrackerHud.register(this);
        Spec026ZoneExits.register(this);
        Spec074WalkBackToTheStrand.register(this);
        Spec075ZoneExitsInWorld.register(this);
        Spec035LioneyesWatchMap.register(this);
        Spec036TownNpcsPlaced.register(this);
        Spec027GemLevelExperience.register(this);
        Spec028MoltenStrike.register(this);
        Spec089MoltenStrikeParticleEffect.register(this);
        Spec030ShieldCrush.register(this);
        Spec095ShieldCrushParticleEffect.register(this);
        Spec052GroundSlamRows.register(this);
        Spec082SkillEffectsVsRealGame.register(this);
        Spec087GroundSlamParticlePlayer.register(this);
        Spec053SteelskinCooldownSkills.register(this);
        Spec054VigilantStrikeFortify.register(this);
        Spec055DecoyTotem.register(this);
        Spec084DecoyTotemGameModel.register(this);
        Spec088DecoyTotemGroundEffect.register(this);
        Spec056ShieldCharge.register(this);
        Spec090LeapSlamParticleEffect.register(this);
        Spec091ShieldChargeParticleEffect.register(this);
        Spec058LeapSlam.register(this);
        Spec059VitalityAura.register(this);
        Spec060Warcries.register(this);
        Spec092WarcryParticleEffect.register(this);
        Spec093SteelskinFortifyBuffEffect.register(this);
        Spec094VitalityAuraEffect.register(this);
        Spec031AttackSupportsBleedMomentumAncestral.register(this);
        Spec057MeleeSplashLifetap.register(this);
        Spec096MeleeSplashParticleEffect.register(this);
        Spec061FlamewoodSupport.register(this);
        Spec097FlamewoodInfernalBoltEffect.register(this);
        Spec029ItemBasesDataFile.register(this);
        Spec047ModifierTiersByItemLevel.register(this);
        Spec048LocalModifiersAndQuality.register(this);
        Spec078TownLookVsRealGame.register(this);
        Spec039TwilightStrandLook.register(this);
        Spec041VendorSell.register(this);
        Spec045VendorBuy.register(this);
        Spec042WorldPanel.register(this);
        Spec043TownPortal.register(this);
        Spec044Stash.register(this);
        Spec076TownWaypoint.register(this);
        Spec046QuestBooks.register(this);
        Spec068PassiveTreeLinkArt.register(this);
        Spec049MonsterDrops.register(this);
        Spec050EquipRequirements.register(this);
        Spec051CharacterPanelStats.register(this);
        Spec062FireballEffectArt.register(this);
        Spec086FireballParticlePlayer.register(this);
        Spec063OverlayMap.register(this);
        Spec064AreaNameBanner.register(this);
        Spec065EscapeMenu.register(this);
        Spec066SkillBarTooltips.register(this);
        Spec067TitleScreenCharacterCreation.register(this);
        Spec069SaveAndLoadCharacter.register(this);
        PlayerSessions.register(this);
        Spec070MusicPerArea.register(this);
        Spec071SoundEffects.register(this);
        Spec072TableAudit.register(this);
        Spec079MarauderDrownedVsRealGame.register(this);
        Spec080HudVsRealGame.register(this);
        Spec081InventoryPanelVsRealGame.register(this);
        Spec083WitchPlayable.register(this);
        Spec099RangerPlayable.register(this);
        Spec100BurningArrowInUse.register(this);
        Spec101DuelistPlayable.register(this);
        Spec102ShadowPlayable.register(this);
        Spec103TemplarPlayable.register(this);
        Spec104ScionPlayable.register(this);
        Spec098ArcaneSurgeEffect.register(this);
        Spec110ArcaneSurgeBuffEffect.register(this);
        Spec085ParticleFileExport.register(this);
        Spec105DoubleViperStrikeEffects.register(this);
        Spec106HolyStrikeEffects.register(this);
        Spec108HallowingFlameEffect.register(this);
        Spec109BleedPoisonAilmentEffects.register(this);
        Spec111IgnitedAilmentEffect.register(this);
        Spec107PrismaticBurstEffects.register(this);
        Spec112SpectralThrowEffect.register(this);
        Spec113FirstRunStrandLegVsRealGame.register(this);
        Spec115InvisibleWalls.register(this);
        Spec116VendorWindowsVsRealGame.register(this);
        Spec117VendorSellWindowLook.register(this);
        Spec118VendorSellWindowOffers.register(this);
        Spec119CharacterPanelVsRealGame.register(this);
        Spec120StashAndMenuVsRealGame.register(this);
        Spec121WorldPanelVsRealGame.register(this);
        Spec122NpcTalkWindowVsRealGame.register(this);
        Spec123PassiveTreeScreenVsRealGame.register(this);
        Spec124MeleeSkillEffectsVsRealGame.register(this);
        Spec125MapIcons.register(this);
        Spec127ShieldChargeEffectVsRealGame.register(this);
        Spec129KelpShoreCrabSprites.register(this);
        Spec130CoconutSpiderCrabSprites.register(this);
        Spec131CoastDrowned.register(this);
        Spec132SavageCrabSprites.register(this);
        Spec133SavageCrabMonster.register(this);
        Spec134KelpShoreCrabMonsters.register(this);
        Spec135CoconutSpiderCrabMonsters.register(this);
        Spec136CoastCrabPacks.register(this);
        Spec137GravelEaterSprites.register(this);
        Spec139GravelEaterMonster.register(this);
        Spec144CannibalMonsters.register(this);
        Spec140GravelEaterPacks.register(this);
        Spec141CannibalSprites.register(this);
        Spec142FemaleCannibalSprites.register(this);
        Spec143CannibalFireEaterSprites.register(this);
        Spec145CannibalFireEaterMonster.register(this);
        Spec146CannibalRockThrow.register(this);
        Spec147CannibalFireThrowerSprites.register(this);
        Spec148CoastMap.register(this);
        Spec150CannibalFireThrowerFemaleSprites.register(this);
        Spec151CannibalFireThrowerMonsters.register(this);
        Spec152CannibalFireThrow.register(this);
        Spec153CannibalFireEaterBreath.register(this);
        Spec154TidalIslandMap.register(this);
    }

    void register(String name, Supplier<CaptureScenario> scenario) {
        if (scenarios.put(name, scenario) != null) {
            throw new IllegalStateException("Two capture scenarios are named " + name);
        }
    }

    public CaptureScenario get(String name) {
        Supplier<CaptureScenario> scenario = scenarios.get(name);
        if (scenario == null) {
            throw new IllegalArgumentException("Unknown capture scenario: " + name
                    + " (known: " + scenarios.keySet() + ")");
        }
        // Every scenario starts with Shield Crush's effect on (shield_crush_effect switches it off for its second
        // run; a scenario run after it in the same process must not inherit that).
        ShieldCrushArt.setShown(true);
        MeleeSplashArt.setShown(true);
        return scenario.get();
    }
}
