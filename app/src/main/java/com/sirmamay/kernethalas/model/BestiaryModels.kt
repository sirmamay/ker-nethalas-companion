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
    val type: String = "Desconocido",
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
    val coopScaling: Boolean = false,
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

    private data class BodyZone(
        val range: IntRange,
        val englishKey: String,
        val spanishLabel: String
    )

    private val arachnid = listOf(
        BodyZone(1..2, "Right Rear Leg", "Pata trasera derecha"),
        BodyZone(3..4, "Left Rear Leg", "Pata trasera izquierda"),
        BodyZone(5..6, "Mid Right Leg", "Pata media derecha"),
        BodyZone(7..8, "Mid Left Leg", "Pata media izquierda"),
        BodyZone(9..10, "Fore Right Leg", "Pata delantera media derecha"),
        BodyZone(11..12, "Fore Left Leg", "Pata delantera media izquierda"),
        BodyZone(13..14, "Abdomen", "Abdomen"),
        BodyZone(15..16, "Front Right Leg", "Pata frontal derecha"),
        BodyZone(17..18, "Front Left Leg", "Pata frontal izquierda"),
        BodyZone(19..20, "Cephalothorax", "Cefalotórax")
    )

    private val wingedBiped = listOf(
        BodyZone(1..1, "Right Leg", "Pierna derecha"),
        BodyZone(2..2, "Left Leg", "Pierna izquierda"),
        BodyZone(3..3, "Abdomen", "Abdomen"),
        BodyZone(4..4, "Chest", "Pecho"),
        BodyZone(5..9, "Right Wing", "Ala derecha"),
        BodyZone(10..13, "Left Wing", "Ala izquierda"),
        BodyZone(14..14, "Right Arm", "Brazo derecho"),
        BodyZone(15..15, "Left Arm", "Brazo izquierdo"),
        BodyZone(16..20, "Head", "Cabeza")
    )

    private val insectoid = listOf(
        BodyZone(1..1, "Right Rear Leg", "Pata trasera derecha"),
        BodyZone(2..2, "Left Rear Leg", "Pata trasera izquierda"),
        BodyZone(3..3, "Right Middle Leg", "Pata media derecha"),
        BodyZone(4..4, "Left Middle Leg", "Pata media izquierda"),
        BodyZone(5..9, "Abdomen", "Abdomen"),
        BodyZone(10..13, "Thorax", "Tórax"),
        BodyZone(14..14, "Right Front Leg", "Pata frontal derecha"),
        BodyZone(15..15, "Left Front Leg", "Pata frontal izquierda"),
        BodyZone(16..20, "Head", "Cabeza")
    )

    private val quadruped = listOf(
        BodyZone(1..3, "Right Hind Leg", "Pata trasera derecha"),
        BodyZone(4..6, "Left Hind Leg", "Pata trasera izquierda"),
        BodyZone(7..9, "Hindquarters", "Cuartos traseros"),
        BodyZone(10..12, "Forequarters", "Cuartos delanteros"),
        BodyZone(13..15, "Right Front Leg", "Pata delantera derecha"),
        BodyZone(16..18, "Left Front Leg", "Pata delantera izquierda"),
        BodyZone(19..20, "Head", "Cabeza")
    )

    private val serpentoid = listOf(
        BodyZone(1..17, "Body", "Cuerpo"),
        BodyZone(18..20, "Head", "Cabeza")
    )

    private val humanoid = listOf(
        BodyZone(1..3, "Right Leg", "Pierna derecha"),
        BodyZone(4..6, "Left Leg", "Pierna izquierda"),
        BodyZone(7..9, "Abdomen", "Abdomen"),
        BodyZone(10..12, "Chest", "Pecho"),
        BodyZone(13..15, "Left Arm", "Brazo izquierdo"),
        BodyZone(16..18, "Right Arm", "Brazo derecho"),
        BodyZone(19..20, "Head", "Cabeza")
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
        val zone = table.firstOrNull { roll in it.range }
        val bodyPart = zone?.spanishLabel ?: "Cuerpo"
        val weakSpot = weakSpotRegex.find(hitLocationSpec)?.groupValues?.getOrNull(1)?.trim()
        val isWeakSpot = !weakSpot.isNullOrBlank() && (
                zone?.englishKey.equals(weakSpot, ignoreCase = true) ||
                        bodyPart.equals(weakSpot, ignoreCase = true)
                )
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

    fun damageTableValue(dieRoll: Int): Int = when {
        dieRoll <= 1 -> 0
        dieRoll <= 4 -> 1
        dieRoll <= 7 -> 2
        dieRoll <= 9 -> 3
        else -> 4
    }

    fun rollDamageTable(expr: String, isCritical: Boolean = false): Pair<Int, String> {
        val clean = expr.trim().ifBlank { "1D6" }
        val m = diceRegex.matchEntire(clean)
        val baseCount = m?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val sides = m?.groupValues?.get(2)?.toIntOrNull()?.coerceAtLeast(2) ?: 6
        val sign = m?.groupValues?.get(3).orEmpty()
        val baseMod = m?.groupValues?.get(4)?.toIntOrNull() ?: 0
        val signedBaseMod = if (sign == "-") -baseMod else baseMod

        val count = if (isCritical) baseCount * 2 else baseCount
        val totalMod = if (isCritical) signedBaseMod * 2 else signedBaseMod

        val rolls = MutableList(count) { Random.nextInt(1, sides + 1) }
        val rawStr = rolls.joinToString(", ")
        if (totalMod != 0 && rolls.isNotEmpty()) {
            val minIdx = rolls.indices.minByOrNull { rolls[it] } ?: 0
            rolls[minIdx] = (rolls[minIdx] + totalMod).coerceAtLeast(1)
        }
        val woundsPerDie = rolls.map { damageTableValue(it) }
        val totalWounds = woundsPerDie.sum()
        val critLabel = if (isCritical) " CRÍT" else ""
        val modLabel = when {
            totalMod > 0 -> " (+$totalMod al menor)"
            totalMod < 0 -> " ($totalMod al menor)"
            else -> ""
        }
        return totalWounds to "${count}D$sides$critLabel → [$rawStr]$modLabel ⇒ $totalWounds daño"
    }

    val defensiveMoves: List<Pair<Int, String>> = listOf(
        1 to "Tu próximo ataque recibe +10 adicional.",
        2 to "Reduces la Armadura del rival en 1 en una zona al azar hasta el fin del combate.",
        3 to "Tu oponente sufre Sangrado (1) (Bleeding 1).",
        4 to "Te recuperas de Derribado, Paralizado, Aturdido o similar; si no, +10 a tu próximo ataque.",
        5 to "Tu oponente sufre inmediatamente 1D4 de daño que ignora armadura.",
        6 to "Tu próximo ataque inflige +1D10 de daño.",
        7 to "Ganas Ventaja en tu próximo ataque.",
        8 to "El próximo chequeo defensivo de tu oponente recibe -20.",
        9 to "Recuperas 2 de Aguante (o 2 de Salud si es un enemigo).",
        10 to "Tu próximo ataque ignora el -30 al apuntar a una zona (los enemigos apuntan a Punto Débil)."
    )

    fun rollDefensiveMove(): Pair<Int, String> {
        val roll = Random.nextInt(1, 11)
        val effect = defensiveMoves.firstOrNull { it.first == roll }?.second.orEmpty()
        return roll to effect
    }
}