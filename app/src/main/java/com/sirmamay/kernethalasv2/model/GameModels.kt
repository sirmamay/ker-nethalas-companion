package com.sirmamay.kernethalasv2.model

import kotlinx.serialization.Serializable
import java.util.UUID

// ============================================================================
// 1. ASSETS CATALOG MODELS (exact match with assets/*.json)
// ============================================================================

@Serializable
data class BestiaryDatabase(val creatures: List<CreatureData> = emptyList())

@Serializable
data class CreatureAction(
    val roll: String = "",
    val min: Int = 1,
    val max: Int = 6,
    val name: String = "",
    val kind: String = "Physical",
    val description: String = ""
)

@Serializable
data class CreatureData(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val types: List<String> = emptyList(),
    val health: Int = 1,
    val combatSkill: Int = 0,
    val awareness: Int = 0,
    val athletics: Int = 0,
    val endurance: Int = 0,
    val magicResistance: Int = 0,
    val number: String = "1",
    val hitLocation: String = "Humanoid (Head)",
    val hitLocationTable: String = "Humanoid",
    val weakSpot: String? = null,
    val armorRaw: String = "–",
    val armorDefault: Int = 0,
    val armorByZone: Map<String, Int> = emptyMap(),
    val traits: List<String> = emptyList(),
    val vulnerabilities: List<String> = emptyList(),
    val resistances: List<String> = emptyList(),
    val immunities: List<String> = emptyList(),
    val restoredBy: List<String> = emptyList(),
    val penetrating: Int = 0,
    val ruthlessness: Int = 0,
    val isOverseer: Boolean = false,
    val isUndead: Boolean = false,
    val isAlert: Boolean = false,
    val isSwift: Boolean = false,
    val isPack: Boolean = false,
    val isSavage: Boolean = false,
    val isVenomous: Boolean = false,
    val isFrightening: Boolean = false,
    val isHorrifying: Boolean = false,
    val spoils: String = "",
    val levelAdaptationRaw: String = "",
    val hpPerLevel: Int = 0,
    val actions: List<CreatureAction> = emptyList(),
    val pageRef: String = ""
) {
    fun armorForZone(zoneKey: String): Int =
        armorByZone[zoneKey.lowercase()] ?: armorDefault

    fun scaledBaseHp(heroLevel: Int): Int =
        (health + (heroLevel - 1).coerceAtLeast(0) * hpPerLevel).coerceAtLeast(1)
}

@Serializable
data class TableEntry(
    val min: Int,
    val max: Int,
    val title: String = "",
    val effect: String = "",
    val quickAction: String? = null
) {
    fun matches(roll: Int): Boolean = roll in min..max
    val rangeLabel: String get() = if (min == max) "$min" else "$min–$max"
}

@Serializable
data class LookupTable(
    val id: String,
    val name: String,
    val dieType: String,
    val maxRoll: Int,
    val pageRef: String = "",
    val entries: List<TableEntry> = emptyList()
)

@Serializable
data class TraitReference(val name: String, val description: String)

@Serializable
data class ConditionReference(
    val id: String,
    val name: String,
    val esName: String,
    val pageRef: String,
    val stackable: Boolean = false,
    val effect: String
)

@Serializable
data class ReferenceDatabase(
    val tables: List<LookupTable> = emptyList(),
    val creatureTraits: List<TraitReference> = emptyList(),
    val conditions: List<ConditionReference> = emptyList()
)

@Serializable
data class OverseerEntry(val roll: Int, val id: String, val name: String)

@Serializable
data class OverseerInfluenceEntry(
    val roll: Int,
    val id: String,
    val name: String,
    val description: String,
    val pageRef: String = "p. 87",
    val hook: String = ""
)

@Serializable
data class MadnessEntry(val roll: Int, val effect: String, val pageRef: String = "p. 79")

@Serializable
data class RotStageEntry(val stage: Int, val effect: String, val pageRef: String = "p. 74-75")

@Serializable
data class PersonalGoalTemplate(
    val id: String,
    val name: String,
    val objective: String,
    val target: Int,
    val reward: String,
    val trackType: String = "",
    val pageRef: String = ""
)

@Serializable
data class CampaignTablesDatabase(
    val overseers: List<OverseerEntry> = emptyList(),
    val overseerInfluences: List<OverseerInfluenceEntry> = emptyList(),
    val madnessTable: List<MadnessEntry> = emptyList(),
    val rotStages: List<RotStageEntry> = emptyList(),
    val personalGoals: List<PersonalGoalTemplate> = emptyList()
)

@Serializable
data class WeaponTemplate(
    val name: String,
    val enName: String = "",
    val cost: Int = 0,
    val damageDie: String = "D6",
    val damageType: String = "Slashing",
    val skillName: String = "Bladed Weapons",
    val speed: Int = 0,
    val twoHanded: Boolean = false,
    val notes: String = ""
)

@Serializable
data class ShieldTemplate(
    val name: String,
    val cost: Int = 0,
    val parryBonus: Int = 0,
    val integrityDie: String = "D6",
    val maxIntegrity: Int = 6,
    val weight: String = "NORMAL"
)

@Serializable
data class ArmorTemplate(
    val name: String,
    val cost: Int = 0,
    val protection: Int = 0,
    val integrityDie: String = "D6",
    val maxIntegrity: Int = 6,
    val maneuverabilityPenalty: Int = 0,
    val perceptionPenalty: Int = 0,
    val zones: List<String> = emptyList(),
    val isFullSuit: Boolean = false,
    val weight: String = "NORMAL"
)

@Serializable
data class CommonGearTemplate(
    val name: String,
    val cost: Int = 0,
    val weight: String = "NORMAL",
    val description: String = "",
    val pageRef: String = "p. 195"
)

@Serializable
data class TraderRules(
    val sellNormalPct: Int = 50,
    val sellMagicPrices: Map<String, Int> = emptyMap(),
    val pageRef: String = "p. 206, 221"
)

@Serializable
data class GearCatalogDatabase(
    val weapons: List<WeaponTemplate> = emptyList(),
    val shields: List<ShieldTemplate> = emptyList(),
    val helmets: List<ArmorTemplate> = emptyList(),
    val fullSuits: List<ArmorTemplate> = emptyList(),
    val torsoArmors: List<ArmorTemplate> = emptyList(),
    val vambraces: List<ArmorTemplate> = emptyList(),
    val greaves: List<ArmorTemplate> = emptyList(),
    val commonGear: List<CommonGearTemplate> = emptyList(),
    val traderRules: TraderRules = TraderRules()
)

@Serializable
data class MasteryPassiveModifiers(
    val extraDamageDie: String? = null,
    val extraDamageType: String? = null,
    val skillBonus: Int = 0,
    val rerollsPerDomain: Int = 0,
    val description: String = ""
)

@Serializable
data class AbilityModifiers(
    val actionType: String = "STANDARD",
    val requiresMeleeCheck: Boolean = false,
    val nextDefenseBonusOnHit: Int = 0,
    val unblockableOnPass: Boolean = false,
    val targetCsPenalty: Int = 0,
    val oncePerTarget: Boolean = false,
    val aoeEngaged: Boolean = false,
    val appliesCondition: String? = null,
    val addsDamageType: String? = null,
    val unbreakableWeapon: Boolean = false,
    val extraDamageDie: String? = null,
    val extraDamageType: String? = null,
    val spellDamageDie: String? = null,
    val spellDamageType: String? = null,
    val healHealth: Int = 0,
    val healSanity: Int = 0,
    val healSanityEqualDamage: Boolean = false,
    val magicResistanceBonus: Int = 0
)

@Serializable
data class MasteryAbility(
    val rank: Int = 1,
    val name: String = "",
    val aetherCost: Int = 0,
    val sustained: Boolean = false,
    val description: String = "",
    val modifiers: AbilityModifiers = AbilityModifiers()
)

@Serializable
data class MasteryEntry(
    val id: String = "",
    val name: String = "",
    val summary: String = "",
    val pageRef: String = "",
    val passiveModifiers: MasteryPassiveModifiers = MasteryPassiveModifiers(),
    val abilities: List<MasteryAbility> = emptyList()
)

@Serializable
data class MasteriesDatabase(val masteries: List<MasteryEntry> = emptyList())

@Serializable
data class RuleIndexEntry(
    val id: String,
    val title: String,
    val pages: List<Int> = emptyList(),
    val category: String = "",
    val tableId: String? = null,
    val keywords: List<String> = emptyList(),
    val summary: String = ""
)

@Serializable
data class RulesIndexDatabase(val rules: List<RuleIndexEntry> = emptyList())

@Serializable
data class ManualChunk(val page: Int, val text: String)

// ============================================================================
// 2. CHARACTER, GEAR & HOUSE RULES STATE
// ============================================================================

@Serializable
enum class UsageDie(val label: String) {
    D12("D12"), D10("D10"), D8("D8"), D6("D6"), D4("D4");

    fun stepDown(): UsageDie? = when (this) {
        D12 -> D10
        D10 -> D8
        D8 -> D6
        D6 -> D4
        D4 -> null
    }
}

@Serializable
enum class ArmorZone(val label: String) {
    HEAD("Cabeza"), TORSO("Torso"), ARMS("Brazos"), LEGS("Piernas")
}

@Serializable
data class EquippedArmorPiece(
    val zone: ArmorZone,
    val name: String,
    val protection: Int,
    val integrityDie: UsageDie = UsageDie.D6,
    val maneuverabilityPenalty: Int = 0,
    val perceptionPenalty: Int = 0
)

@Serializable
data class EquippedWeapon(
    val name: String,
    val damageDieSides: Int = 6,
    val damageType: String = "Slashing",
    val skillId: String = "bladed",
    val speed: Int = 0,
    val parryBonus: Int = 0,
    val isMagical: Boolean = false
)

@Serializable
data class ActiveGoalProgress(
    val id: String,
    val name: String,
    val trackType: String,
    val current: Int = 0,
    val target: Int = 50
) {
    val isCompleted: Boolean get() = current >= target
}

@Serializable
data class ExtraDamageSlot(
    val label: String,
    val dieSides: Int,
    val damageType: String,
    val isMagicSource: Boolean = false,
    val enabled: Boolean = true,
    val sustainedCost: Int = 0
)

@Serializable
data class CharacterState(
    val name: String = "Sirmamay",
    val level: Int = 1,
    val xp: Int = 0,
    val health: Int = 5,
    val maxHealth: Int = 5,
    val toughness: Int = 18,
    val maxToughness: Int = 18,
    val aether: Int = 14,
    val maxAether: Int = 14,
    val sustainedAether: Int = 5,
    val sanity: Int = 4,
    val maxSanity: Int = 12,
    val magicResistance: Int = 20,
    val exhaustion: Int = 0,
    val exhaustionResistance: Int = 0,
    val lightsource: Int = 15,
    val tensionDie: UsageDie = UsageDie.D8,
    val domainDie: UsageDie = UsageDie.D8,
    val domainOverseerName: String = "Infernal Archon",
    val domainInfluenceHook: String = "ON_DEATH_ARCANE_D8",
    val domainInfluenceName: String = "Unstable",
    val rerollsRemaining: Int = 2,
    val skills: Map<String, Int> = defaultSkills(),
    val mainWeapon: EquippedWeapon = EquippedWeapon(name = "Longsword", damageDieSides = 6, damageType = "Slashing", skillId = "bladed"),
    val offHandShieldParry: Int = 0,
    val armorPieces: List<EquippedArmorPiece> = emptyList(),
    val activeExtraDamageSlots: List<ExtraDamageSlot> = emptyList(),
    val activeConditions: List<String> = emptyList(),
    val personalGoals: List<ActiveGoalProgress> = emptyList()
) {
    val effectiveMaxAether: Int get() = (maxAether - sustainedAether).coerceAtLeast(0)

    val maneuverabilityPenalty: Int
        get() = armorPieces.distinctBy { it.name }.sumOf { it.maneuverabilityPenalty }

    val perceptionPenalty: Int
        get() = armorPieces.distinctBy { it.name }.sumOf { it.perceptionPenalty }

    fun skillValue(skillId: String): Int {
        val base = skills[skillId] ?: 0
        return when (skillId) {
            "dodge", "acrobatics", "stealth" -> (base - maneuverabilityPenalty).coerceAtLeast(0)
            "perception" -> (base - perceptionPenalty).coerceAtLeast(0)
            else -> base
        }
    }

    fun armorForHitZone(zoneKey: String): Int {
        val mapped = when (zoneKey.lowercase()) {
            "head" -> ArmorZone.HEAD
            "chest", "abdomen", "torso" -> ArmorZone.TORSO
            "arms", "left_arm", "right_arm" -> ArmorZone.ARMS
            "legs", "left_leg", "right_leg" -> ArmorZone.LEGS
            else -> ArmorZone.TORSO
        }
        return armorPieces.filter { it.zone == mapped }.maxOfOrNull { it.protection } ?: 0
    }

    companion object {
        fun defaultSkills(): Map<String, Int> = mapOf(
            "acrobatics" to 10,
            "athletics" to 40,
            "bladed" to 70,
            "bludgeoning" to 0,
            "dodge" to 10,
            "endurance" to 30,
            "medicine" to 30,
            "perception" to 40,
            "reason" to 20,
            "resolve" to 20,
            "scavenging" to 10,
            "shafted" to 0,
            "stealth" to 10,
            "thievery" to 10,
            "unarmed" to 20
        )

        /** Preset calibrado de Sirmamay (Zealot / Weapon Master) listo para pruebas y juego. */
        fun sirmamayPreset(): CharacterState = CharacterState(
            name = "Sirmamay",
            level = 1,
            xp = 230,
            health = 5,
            maxHealth = 5,
            toughness = 18,
            maxToughness = 18,
            aether = 9,
            maxAether = 14,
            sustainedAether = 5,
            sanity = 4,
            maxSanity = 12,
            magicResistance = 20,
            rerollsRemaining = 2,
            mainWeapon = EquippedWeapon(
                name = "Longsword",
                damageDieSides = 6,
                damageType = "Slashing",
                skillId = "bladed",
                speed = 0
            ),
            armorPieces = listOf(
                EquippedArmorPiece(ArmorZone.TORSO, "Heavy Cloth (Completa)", 1, UsageDie.D6, maneuverabilityPenalty = 10),
                EquippedArmorPiece(ArmorZone.ARMS, "Heavy Cloth (Completa)", 1, UsageDie.D6, maneuverabilityPenalty = 10),
                EquippedArmorPiece(ArmorZone.LEGS, "Heavy Cloth (Completa)", 1, UsageDie.D6, maneuverabilityPenalty = 10)
            ),
            activeExtraDamageSlots = listOf(
                ExtraDamageSlot("Weapon Master", 4, "Slashing", isMagicSource = false, enabled = true, sustainedCost = 0),
                ExtraDamageSlot("Arma Sagrada", 4, "Holy", isMagicSource = true, enabled = true, sustainedCost = 5)
            ),
            personalGoals = listOf(
                ActiveGoalProgress("bladed_weapon_master", "Bladed Weapon Master", "KILL_SKILL:Bladed Weapons", 2, 50),
                ActiveGoalProgress("holy_damage_expert", "Holy Damage Expert", "DAMAGE_TYPE:Holy", 13, 200)
            )
        )
    }
}

@Serializable
enum class UnstableMrRule {
    NONE_LITERAL,   // Manual p. 87: daño Arcano directo sin salvación
    HALVE_ON_PASS,  // Regla de mesa: pasar MR divide el daño a la mitad (redondeo abajo)
    NEGATE_ON_PASS  // Regla de mesa: pasar MR anula el daño de Unstable
}

@Serializable
data class HouseRulesConfig(
    /** false = Manual literal (pp. 64, 67, 73: mayor sin pasarse gana). true = regla de casa (menor gana). */
    val opposedLowerWins: Boolean = false,
    /** Regla de mesa para chequeo de Resistencia Mágica ante Unstable (p. 87). */
    val unstableMrRule: UnstableMrRule = UnstableMrRule.NONE_LITERAL,
    /** Si true, Holy Damage Expert suma el daño Holy ya duplicado contra Undead; si false, solo el base post-armadura. */
    val holyGoalCountsDoubled: Boolean = true,
    /** Manual p. 71: armas Slashing añaden +1 al dado más bajo en zonas sin armadura. */
    val applySlashingUnarmoredBonus: Boolean = true,
    /** false = Toda defensa exitosa contra ataque fallido dispara D10 Defensive Move. true = Solo si ambos pasan. */
    val defensiveMoveOnlyWhenBothPass: Boolean = false
)

// ============================================================================
// 3. COMBAT FSM STATE & TYPED DAMAGE MODELS (A1)
// ============================================================================

@Serializable
enum class CombatPhase {
    INITIATIVE,
    PLAYER_TURN,
    ENEMY_ACTION_ROLL,
    ENEMY_ATTACK_CHECK,
    PLAYER_ATTACK_CHECK,
    DEFENSIVE_MOVE,
    DAMAGE_RESOLUTION,
    ON_DEATH_HOOK,
    VICTORY,
    DEFEAT
}

@Serializable
enum class RollModifierMode { NORMAL, ADVANTAGE, DISADVANTAGE }

@Serializable
data class ActiveEnemy(
    val instanceId: String = UUID.randomUUID().toString(),
    val label: String,
    val creature: CreatureData,
    val maxHp: Int,
    val currentHp: Int,
    val reactionsUsedThisRound: Int = 0,
    val armorPenaltiesByZone: Map<String, Int> = emptyMap(),
    val nextAttackBonus: Int = 0,
    val nextDefensePenalty: Int = 0,
    val combatSkillPenalty: Int = 0,
    val activeConditions: List<String> = emptyList(),
    val rolledAction: CreatureAction? = null
) {
    val isAlive: Boolean get() = currentHp > 0

    fun effectiveArmor(zoneKey: String): Int {
        val base = creature.armorForZone(zoneKey)
        val penalty = armorPenaltiesByZone[zoneKey.lowercase()] ?: 0
        return (base - penalty).coerceAtLeast(0)
    }
}

@Serializable
data class DamageDieInput(
    val label: String,
    val dieSides: Int,
    val rawRoll: Int,
    val damageType: String,
    val isMagicSource: Boolean = false
)

@Serializable
data class DamageBreakdown(
    val zoneName: String,
    val zoneKey: String,
    val isWeakSpot: Boolean,
    val effectiveArmor: Int,
    val rawDamageByType: Map<String, Int>,
    val postArmorByType: Map<String, Int>,
    val finalDamageByType: Map<String, Int>,
    val totalFinalDamage: Int,
    val healedAmount: Int,
    val formulaText: String
)

@Serializable
data class CombatLogItem(
    val round: Int,
    val summary: String,
    val formula: String = "",
    val ruleRefs: List<String> = emptyList()
)

@Serializable
data class PendingCombatContext(
    val attackerIsPlayer: Boolean = true,
    val enemyId: String? = null,
    val actionName: String = "",
    val isEvasiveStrike: Boolean = false,
    val isCriticalHit: Boolean = false,
    val defenderWonForPlayer: Boolean = false,
    val enemyRoll: Int? = null,
    val playerRoll: Int? = null,
    val pendingDeathEnemyIds: List<String> = emptyList()
)

@Serializable
data class CombatState(
    val round: Int = 1,
    val phase: CombatPhase = CombatPhase.INITIATIVE,
    val playerActsFirst: Boolean = true,
    val player: CharacterState,
    val enemies: List<ActiveEnemy> = emptyList(),
    val playerReactionsThisRound: Int = 0,
    val playerNextDefenseBonus: Int = 0,
    val playerNextAttackBonus: Int = 0,
    val playerNextAttackAdvantage: Boolean = false,
    val playerNextAttackExtraD10: Boolean = false,
    val playerIgnoreAimPenalty: Boolean = false,
    val currentEnemyTurnIndex: Int = 0,
    val playerActedThisRound: Boolean = false,
    val actedEnemyIdsThisRound: List<String> = emptyList(),
    val pending: PendingCombatContext = PendingCombatContext(),
    val houseRules: HouseRulesConfig = HouseRulesConfig(),
    val log: List<CombatLogItem> = emptyList(),
    val undoStack: List<CombatState> = emptyList()
) {
    val aliveEnemies: List<ActiveEnemy> get() = enemies.filter { it.isAlive }
    val canUndo: Boolean get() = undoStack.isNotEmpty()
}
@Serializable
enum class ExplorationPhase {
    ROOM_ROLL,
    ROOM_FEATURES,
    TENSION_CHECK,
    ENCOUNTER_TRIGGERED
}

@Serializable
data class MapTileEntry(
    val id: String = "",
    val name: String = "",
    val exits: Int = 1,
    val notes: String = ""
)

@Serializable
data class ExplorationState(
    val depth: Int = 1,
    val roomNumber: Int = 1,
    val phase: ExplorationPhase = ExplorationPhase.ROOM_ROLL,
    val currentTileId: String = "",
    val currentTileName: String = "Entrada / Tile inicial",
    val currentTileFile: String? = null,
    val recentTileFiles: List<String> = emptyList(),
    val tensionDie: UsageDie = UsageDie.D8,
    val tensionSteps: Int = 0,
    val pendingEncounterCreatureId: String? = null,
    val pendingEncounterCount: Int = 1,
    val log: List<CombatLogItem> = emptyList()
)
@Serializable
data class TileIndexFile(
    val tiles: List<TileEntry> = emptyList()
)

@Serializable
data class TileEntry(
    val roll: Int,
    val file: String,
    val category: String = ""
) {
    val id: String get() = "tile_%03d".format(roll)
    val label: String get() = if (category.isBlank()) "Tile #$roll" else "Tile #$roll · $category"
}