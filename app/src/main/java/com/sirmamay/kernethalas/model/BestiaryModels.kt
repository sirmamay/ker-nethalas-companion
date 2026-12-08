package com.sirmamay.kernethalas.model

import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.random.Random

@Serializable
data class BestiaryDatabase(
    val creatures: List<CreatureData> = emptyList()
)

@Serializable
data class CreatureData(
    val id: String = "",
    val name: String = "",
    val type: String = "Unknown",
    val health: Int = 1,
    val combatSkill: Int = 0,
    val awareness: Int = 0,
    val athletics: Int = 0,
    val endurance: Int = 0,
    val magicResistance: Int = 0,
    val number: String = "1",
    val hitLocation: String = "Humanoid",
    val armor: String = "–",
    val traits: List<String> = emptyList(),
    val spoils: String = "",
    val levelAdaptationRaw: String = "",
    val hpPerLevel: Int = 0,
    val actions: List<CreatureAction> = emptyList(),
    val pageRef: String = ""
) {
    val isOverseer: Boolean
        get() = actions.size >= 6 || pageRef.contains("-")

    val hasVariableNumber: Boolean
        get() = number.contains("d", ignoreCase = true) ||
                number.contains("-") ||
                number.contains("–")

    fun scaledBaseHp(heroLevel: Int): Int {
        val extraLevels = (heroLevel - 1).coerceAtLeast(0)
        return (health + extraLevels * hpPerLevel).coerceAtLeast(1)
    }
}

@Serializable
data class CreatureAction(
    val roll: String = "",
    val min: Int = 1,
    val max: Int = 6,
    val name: String = "",
    val kind: String = "",
    val description: String = ""
)

@Serializable
data class RolledActionResult(
    val dieRoll: Int,
    val action: CreatureAction? = null
)

@Serializable
data class HitLocationResult(
    val dieRoll: Int,
    val bodyPart: String,
    val isWeakSpot: Boolean
)

@Serializable
data class ActiveEnemy(
    val instanceId: String = UUID.randomUUID().toString(),
    val creature: CreatureData,
    val label: String,
    val maxHp: Int,
    val currentHp: Int,
    val lastRoll: RolledActionResult? = null,
    val lastHitLocation: HitLocationResult? = null
) {
    val isAlive: Boolean get() = currentHp > 0
}

@Serializable
data class CombatLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val round: Int,
    val message: String
)

@Serializable
data class CombatSavedState(
    val activeEnemies: List<ActiveEnemy> = emptyList(),
    val round: Int = 1,
    val combatLog: List<CombatLogEntry> = emptyList()
)

data class CombatUiState(
    val catalog: List<CreatureData> = emptyList(),
    val activeEnemies: List<ActiveEnemy> = emptyList(),
    val heroLevel: Int = 1,
    val round: Int = 1,
    val searchQuery: String = "",
    val selectedFilter: String = "Todos",
    val combatLog: List<CombatLogEntry> = emptyList(),
    val loadError: String? = null
) {
    val filteredCatalog: List<CreatureData>
        get() = catalog.filter { c ->
            val matchesFilter = when (selectedFilter) {
                "Todos" -> true
                "Overseers" -> c.isOverseer
                else -> c.type.contains(selectedFilter, ignoreCase = true)
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                    c.name.contains(q, ignoreCase = true) ||
                    c.type.contains(q, ignoreCase = true) ||
                    c.traits.any { it.contains(q, ignoreCase = true) }
            matchesFilter && matchesQuery
        }

    val defeatedSpoils: List<Pair<String, String>>
        get() = activeEnemies
            .filter { !it.isAlive && it.creature.spoils.isNotBlank() && it.creature.spoils != "–" }
            .map { it.label to it.creature.spoils }
}

object HitLocationTables {
    private val weakSpotRegex = Regex("""\(([^)]+)\)""")

    private val arachnid = listOf(
        1..2 to "Right Rear Leg", 3..4 to "Left Rear Leg",
        5..6 to "Mid Right Leg", 7..8 to "Mid Left Leg",
        9..10 to "Fore Right Leg", 11..12 to "Fore Left Leg",
        13..14 to "Abdomen", 15..16 to "Front Right Leg",
        17..18 to "Front Left Leg", 19..20 to "Cephalothorax"
    )

    private val wingedBiped = listOf(
        1..1 to "Right Leg", 2..2 to "Left Leg",
        3..3 to "Abdomen", 4..4 to "Chest",
        5..9 to "Right Wing", 10..13 to "Left Wing",
        14..14 to "Right Arm", 15..15 to "Left Arm",
        16..20 to "Head"
    )

    private val insectoid = listOf(
        1..1 to "Right Rear Leg", 2..2 to "Left Rear Leg",
        3..3 to "Right Middle Leg", 4..4 to "Left Middle Leg",
        5..9 to "Abdomen", 10..13 to "Thorax",
        14..14 to "Right Front Leg", 15..15 to "Left Front Leg",
        16..20 to "Head"
    )

    private val quadruped = listOf(
        1..3 to "Right Hind Leg", 4..6 to "Left Hind Leg",
        7..9 to "Hindquarters", 10..12 to "Forequarters",
        13..15 to "Right Front Leg", 16..18 to "Left Front Leg",
        19..20 to "Head"
    )

    private val serpentoid = listOf(
        1..17 to "Body", 18..20 to "Head"
    )

    private val humanoid = listOf(
        1..3 to "Right Leg", 4..6 to "Left Leg",
        7..9 to "Abdomen", 10..12 to "Chest",
        13..15 to "Left Arm", 16..18 to "Right Arm",
        19..20 to "Head"
    )

    fun rollFor(hitLocationSpec: String): HitLocationResult {
        val roll = Random.nextInt(1, 21)
        val table = when {
            hitLocationSpec.contains("Arachnid", ignoreCase = true) -> arachnid
            hitLocationSpec.contains("Winged", ignoreCase = true) -> wingedBiped
            hitLocationSpec.contains("Insectoid", ignoreCase = true) -> insectoid
            hitLocationSpec.contains("Quadruped", ignoreCase = true) -> quadruped
            hitLocationSpec.contains("Serpentoid", ignoreCase = true) -> serpentoid
            else -> humanoid
        }
        val bodyPart = table.firstOrNull { roll in it.first }?.second ?: "Body"
        val weakSpot = weakSpotRegex.find(hitLocationSpec)?.groupValues?.getOrNull(1)?.trim()
        val isWeakSpot = !weakSpot.isNullOrBlank() && bodyPart.equals(weakSpot, ignoreCase = true)
        return HitLocationResult(dieRoll = roll, bodyPart = bodyPart, isWeakSpot = isWeakSpot)
    }
}

object CombatDice {
    private val diceRegex = Regex("""^(\d*)[dD](\d+)(?:\s*([+-])\s*(\d+))?$""")
    private val rangeRegex = Regex("""^(\d+)\s*[-–—]\s*(\d+)$""")

    fun rollD6(): Int = Random.nextInt(1, 7)

    fun rollNumberExpression(expr: String): Pair<Int, String> {
        val clean = expr.trim()
        clean.toIntOrNull()?.let { fixed ->
            val safe = fixed.coerceAtLeast(1)
            return safe to "$safe"
        }

        diceRegex.matchEntire(clean)?.let { m ->
            val count = m.groupValues[1].toIntOrNull() ?: 1
            val sides = m.groupValues[2].toInt().coerceAtLeast(2)
            val sign = m.groupValues[3]
            val mod = m.groupValues[4].toIntOrNull() ?: 0
            val rolls = List(count) { Random.nextInt(1, sides + 1) }
            val signedMod = if (sign == "-") -mod else mod
            val total = (rolls.sum() + signedMod).coerceAtLeast(1)
            val modText = if (mod != 0) "$sign$mod" else ""
            return total to "$clean → ${rolls.joinToString("+")}$modText = $total"
        }

        rangeRegex.matchEntire(clean)?.let { m ->
            val lo = m.groupValues[1].toInt()
            val hi = m.groupValues[2].toInt().coerceAtLeast(lo)
            val total = Random.nextInt(lo, hi + 1).coerceAtLeast(1)
            return total to "$clean → $total"
        }

        return 1 to "1"
    }
}