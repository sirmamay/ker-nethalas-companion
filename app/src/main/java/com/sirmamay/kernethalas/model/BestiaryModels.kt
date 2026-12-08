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

data class RolledActionResult(
    val dieRoll: Int,
    val action: CreatureAction?
)

data class ActiveEnemy(
    val instanceId: String = UUID.randomUUID().toString(),
    val creature: CreatureData,
    val label: String,
    val maxHp: Int,
    val currentHp: Int,
    val lastRoll: RolledActionResult? = null
) {
    val isAlive: Boolean get() = currentHp > 0
}

data class CombatLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val round: Int,
    val message: String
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