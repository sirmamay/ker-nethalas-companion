package com.sirmamay.kernethalas.model

import kotlinx.serialization.Serializable

@Serializable
enum class UsageDie(val label: String) {
    D12("D12"),
    D10("D10"),
    D8("D8"),
    D6("D6"),
    D4("D4");

    fun stepDown(): UsageDie? = when (this) {
        D12 -> D10
        D10 -> D8
        D8 -> D6
        D6 -> D4
        D4 -> null
    }
}

@Serializable
enum class TileType {
    ROOM,
    CORRIDOR,
    CAMP,
    TRAP,
    LOCKED,
    LAIR
}

@Serializable
data class MapCell(
    val type: TileType = TileType.ROOM,
    val note: String = "",
    val tileId: Int? = null,
    val rotation: Int = 0
)

@Serializable
data class DungeonMapState(
    val domainName: String = "Dominio 1",
    val gridSize: Int = 15,
    val playerRow: Int = 7,
    val playerCol: Int = 7,
    val cells: Map<String, MapCell> = mapOf("7,7" to MapCell(TileType.ROOM, "Inicio"))) {
    companion object {
        fun key(row: Int, col: Int): String = "$row,$col"
    }
}

@Serializable
data class SkillEntry(
    val id: String,
    val name: String,
    val value: Int,
    val markedForImprovement: Boolean = false
)

@Serializable
data class ActivePersonalGoal(
    val id: String,
    val name: String,
    val target: Int,
    val current: Int = 0,
    val reward: String = "",
    val completed: Boolean = false
)

@Serializable
data class CampSupplies(
    val rations: Int = 3,
    val craftingSupplies: Int = 5,
    val cookingIngredients: Int = 2,
    val bandages: Int = 2,
    val torches: Int = 2,
    val lampOil: Int = 1,
    val ritualIngredients: Int = 0
)

@Serializable
data class CharacterState(
    val name: String = "Sobreviviente",
    val level: Int = 1,
    val xp: Int = 0,

    val health: Int = 12,
    val maxHealth: Int = 12,

    val toughness: Int = 18,
    val maxToughness: Int = 18,

    val aether: Int = 11,
    val maxAether: Int = 11,
    val sustainedAether: Int = 0,

    val sanity: Int = 11,
    val maxSanity: Int = 11,

    val magicResistance: Int = 20,
    val exhaustion: Int = 0,
    val exhaustionResistance: Int = 0,

    val lightsource: Int = 20,
    val maxLightsource: Int = 20,
    val thickDarknessActive: Boolean = false,

    val tensionDie: UsageDie = UsageDie.D8,
    val defaultTensionDie: UsageDie = UsageDie.D8,
    val domainDie: UsageDie = UsageDie.D12,
    val lairFound: Boolean = false,
    val domainEventAlert: String? = null,
    val growingDarknessAlert: Boolean = false,

    val activeConditions: List<String> = emptyList(),
    val supplies: CampSupplies = CampSupplies(),
    val skills: List<SkillEntry> = defaultSkills(),
    val dungeonMap: DungeonMapState = DungeonMapState(),
    val gear: GearState = GearState(),
    val masteries: List<CharacterMasteryState> = emptyList(),
    val abilityPoints: Int = 0,
    val perks: List<String> = emptyList(),
    val campaignNotes: String = "",
    val domainOverseerName: String = "",
    val domainInfluence: String = "",
    val overseerDefeated: Boolean = false,
    val rotStage: Int = 0,
    val madnessHistory: List<String> = emptyList(),
    val personalGoals: List<ActivePersonalGoal> = emptyList()
) {
    val effectiveMaxAether: Int
        get() = (maxAether - sustainedAether).coerceAtLeast(0)

    companion object {
        val standardConditions = listOf(
            "Bleeding", "Poisoned", "Burning", "Blinded", "Dazed",
            "Entangled", "Frightened", "Paralyzed", "Prone", "Stunned", "Diseased"
        )

        fun defaultSkills(): List<SkillEntry> = listOf(
            SkillEntry("acrobatics", "Acrobatics", 10),
            SkillEntry("athletics", "Athletics", 10),
            SkillEntry("bladed", "Bladed Weapons", 0),
            SkillEntry("bludgeoning", "Bludgeoning Weapons", 0),
            SkillEntry("dodge", "Dodge", 10),
            SkillEntry("endurance", "Endurance", 0),
            SkillEntry("medicine", "Medicine", 0),
            SkillEntry("perception", "Perception", 20),
            SkillEntry("reason", "Reason", 0),
            SkillEntry("resolve", "Resolve", 10),
            SkillEntry("scavenging", "Scavenging", 0),
            SkillEntry("shafted", "Shafted Weapons", 0),
            SkillEntry("stealth", "Stealth", 0),
            SkillEntry("thievery", "Thievery", 0),
            SkillEntry("unarmed", "Unarmed & Fist Weapons", 20)
        )
    }
}

data class CampPlan(
    val spendRation: Boolean = true,
    val restOnly: Boolean = false,
    val barricadeCount: Int = 0,
    val cookCount: Int = 0,
    val craftBandagesCount: Int = 0,
    val craftLampOilCount: Int = 0,
    val craftTorchesCount: Int = 0,
    val craftRitualCount: Int = 0,
    val healConditionsCount: Int = 0,
    val repairCount: Int = 0,
    val attuneCount: Int = 0
) {
    val checkModifier: Int
        get() {
            if (restOnly) return 2
            var mod = 0
            mod += barricadeCount * 5
            if (cookCount > 0) mod -= 1
            if (craftBandagesCount > 0) mod -= 1
            if (craftLampOilCount > 0) mod -= 2
            if (craftTorchesCount > 0) mod -= 2
            if (craftRitualCount > 0) mod -= 2
            if (repairCount > 0) mod -= 2
            return mod
        }

    val exhaustionDelta: Int
        get() {
            if (restOnly) return -5
            var exh = 0
            exh += barricadeCount
            if (cookCount > 0) exh += 1
            if (craftBandagesCount > 0) exh += 1
            if (craftLampOilCount > 0) exh += 1
            if (craftTorchesCount > 0) exh += 1
            if (craftRitualCount > 0) exh += 1
            exh += healConditionsCount
            if (repairCount > 0) exh += 2
            exh += attuneCount
            return exh
        }

    val requiredCraftingSupplies: Int
        get() = if (restOnly) 0 else {
            barricadeCount +
                    craftBandagesCount +
                    (craftLampOilCount * 2) +
                    craftTorchesCount +
                    (craftRitualCount * 5) +
                    (repairCount * 2)
        }
}